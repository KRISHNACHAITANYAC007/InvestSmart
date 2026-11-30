package com.example.investsmart.trading;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AfterMarketExpiryRecoveryTests {
    static final Instant NOW=Instant.parse("2026-11-30T10:00:00Z");
    JdbcTemplate db;AfterMarketOrders orders;AfterMarketExpiryRecovery recovery;
    @BeforeEach void setup(){
        // Keep this isolated reader fixture alive across JDBC connections.
        db=new JdbcTemplate(new DriverManagerDataSource("jdbc:h2:mem:amo-expiry-"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1","sa",""));
        db.execute("CREATE TABLE paper_amo_queue(id VARCHAR(36) PRIMARY KEY,user_id BIGINT,status VARCHAR(24),session_close TIMESTAMP)");
        db.execute("CREATE INDEX ix_amo_expiry ON paper_amo_queue(status,session_close,id)");
        orders=mock(AfterMarketOrders.class);recovery=new AfterMarketExpiryRecovery(db,orders,Clock.fixed(NOW,ZoneOffset.UTC));
    }
    @AfterEach void close(){db.execute("DROP ALL OBJECTS");}
    void row(String id,long owner,String state,Instant close){db.update("INSERT INTO paper_amo_queue VALUES(?,?,?,?)",id,owner,state,Timestamp.from(close));}
    AfterMarketOrders.View result(String id,String status){return new AfterMarketOrders.View(id,"internal-request",status,new BigDecimal("0.00"));}
    void succeeds(){when(orders.expire(anyLong(),anyString())).thenAnswer(call->{String id=call.getArgument(1);db.update("UPDATE paper_amo_queue SET status='EXPIRED' WHERE id=?",id);return result(id,"EXPIRED");});}
    @Test void invalidBoundOrCursorNeverQueriesOrExpires(){
        var untouched=mock(JdbcTemplate.class);var reader=new AfterMarketExpiryRecovery(untouched,orders,Clock.fixed(NOW,ZoneOffset.UTC));
        for(int limit:new int[]{Integer.MIN_VALUE,-1,0,101,Integer.MAX_VALUE})assertThrows(IllegalArgumentException.class,()->reader.run(limit,null));
        for(String id:Arrays.asList(null,""," ","x".repeat(37),"bad\nvalue"))assertThrows(IllegalArgumentException.class,()->new AfterMarketExpiryRecovery.Cursor(NOW,id));
        assertThrows(IllegalArgumentException.class,()->new AfterMarketExpiryRecovery.Cursor(null,"a"));
        assertThrows(IllegalArgumentException.class,()->new AfterMarketExpiryRecovery.Cursor(NOW.plusNanos(1),"a"));verifyNoInteractions(untouched,orders);
    }
    @Test void onlyDueQueuedRowsAreSelectedAtInclusiveClose(){
        row("due",7,"QUEUED",NOW);row("future",7,"QUEUED",NOW.plusSeconds(1));
        for(String state:List.of("CANCELLED","EXPIRED","FILLED","REJECTED"))row(state,8,state,NOW.minusSeconds(1));
        succeeds();var batch=recovery.run(100,null);assertEquals(new AfterMarketExpiryRecovery.Batch(1,1,0,0,0,null),batch);
        verify(orders).expire(7,"due");verifyNoMoreInteractions(orders);assertEquals(0,recovery.run(100,null).selected());
    }
    @Test void keysetPagesOrderByCloseThenIdWithoutSkippingTies(){
        row("c",3,"QUEUED",NOW);row("a",1,"QUEUED",NOW.minusSeconds(1));row("b",2,"QUEUED",NOW);succeeds();
        var first=recovery.run(1,null);assertEquals(new AfterMarketExpiryRecovery.Cursor(NOW.minusSeconds(1),"a"),first.next());
        var second=recovery.run(1,first.next());assertEquals(new AfterMarketExpiryRecovery.Cursor(NOW,"b"),second.next());
        var third=recovery.run(1,second.next());assertNull(third.next());assertEquals(3,first.expired()+second.expired()+third.expired());
        var ordered=inOrder(orders);ordered.verify(orders).expire(1,"a");ordered.verify(orders).expire(2,"b");ordered.verify(orders).expire(3,"c");
    }
    @Test void failedHeadDoesNotStarveLaterPagesAndNextPassRetriesIt(){
        row("a",1,"QUEUED",NOW);row("b",2,"QUEUED",NOW);row("c",3,"QUEUED",NOW);succeeds();
        doThrow(new IllegalStateException("synthetic-private-detail")).when(orders).expire(1,"a");
        var first=recovery.run(1,null);assertEquals(1,first.failed());assertNotNull(first.next());
        var second=recovery.run(1,first.next());var third=recovery.run(1,second.next());assertNull(third.next());assertEquals(2,second.expired()+third.expired());
        doAnswer(call->{db.update("UPDATE paper_amo_queue SET status='EXPIRED' WHERE id='a'");return result("a","EXPIRED");}).when(orders).expire(1,"a");
        assertEquals(new AfterMarketExpiryRecovery.Batch(1,1,0,0,0,null),recovery.run(100,null));
    }
    @Test void staleCandidateOutcomeIsReportedWithoutPretendingToExpire(){
        row("a",1,"QUEUED",NOW);row("b",2,"QUEUED",NOW);
        when(orders.expire(1,"a")).thenReturn(result("a","CANCELLED"));when(orders.expire(2,"b")).thenReturn(result("b","QUEUED"));
        assertEquals(new AfterMarketExpiryRecovery.Batch(2,0,1,1,0,null),recovery.run(100,null));
    }
}
