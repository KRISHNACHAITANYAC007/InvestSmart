package com.example.investsmart.settlement;

import com.example.investsmart.trading.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Captures actual recovery SQL on synthetic data; not a production capacity certificate. */
@EnabledIfEnvironmentVariable(named="V3_AMO_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle")
class AfterMarketExpiryQueryMySqlTests {
    @BeforeEach void start()throws Exception{SettlementJournalMySqlTests.start();}
    @AfterEach void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    @Test @Timeout(180) void firstAndContinuationQueriesUseExpiryIndexWithoutSorting()throws Exception{
        var source=SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120));
        new ResourceDatabasePopulator(new ClassPathResource("db/migrations/20261129_amo_queue.sql"),new ClassPathResource("db/migrations/20261130_amo_expiry_index.sql")).execute(source);
        var db=new JdbcTemplate(source);var now=Instant.parse("2026-11-30T10:00:00Z");var seed=new ArrayList<Object[]>();
        for(int i=0;i<11000;i++)seed.add(new Object[]{String.format(Locale.ROOT,"%036d",i),"synthetic-"+i,i<10000?"QUEUED":"CANCELLED",i<10000?BigDecimal.ONE:BigDecimal.ZERO,Timestamp.from(i<1000||i>=10000?now:now.plusSeconds(3600))});
        new org.springframework.transaction.support.TransactionTemplate(new org.springframework.jdbc.datasource.DataSourceTransactionManager(source)).executeWithoutResult(tx->db.batchUpdate("INSERT INTO paper_amo_queue(id,user_id,request_id,payload_sha256,stock_id,instrument_key,quantity,limit_price,fee_rate,fee_cap,policy_version,session_version,session_open,reserved_cash,status,session_close,created_at,updated_at) VALUES(?,1,?,'"+"a".repeat(64)+"',1,'SYNTHETIC',1,1,0,0,'synthetic','synthetic','2026-11-30 03:45:00',?,?,?,'2026-11-29 05:00:00','2026-11-29 05:00:00')",seed.stream().map(r->new Object[]{r[0],r[1],r[3],r[2],r[4]}).toList()));
        db.execute("ANALYZE TABLE paper_amo_queue");
        var capture=new ReportingQueryCapture(source);var orders=mock(AfterMarketOrders.class);
        when(orders.expire(anyLong(),anyString())).thenAnswer(call->new AfterMarketOrders.View(call.getArgument(1),"synthetic","QUEUED",BigDecimal.ONE));
        var recovery=new AfterMarketExpiryRecovery(new JdbcTemplate(capture),orders,Clock.fixed(now,ZoneOffset.UTC));
        var observations=new ArrayList<Map<String,Object>>();AfterMarketExpiryRecovery.Cursor cursor=null;
        for(int page=0;page<2;page++){
            capture.clear();var batch=recovery.run(100,cursor);assertEquals(100,batch.selected());assertEquals(100,batch.deferred());assertEquals(0,batch.failed());assertNotNull(batch.next());
            assertEquals(String.format(Locale.ROOT,"%036d",page*100+99),batch.next().id());cursor=batch.next();
            var queries=capture.snapshot();assertEquals(1,queries.size());var query=queries.getFirst();
            Object[] args=query.parameters().stream().map(v->v instanceof Instant at?Timestamp.from(at):v).toArray();
            var plan=db.queryForObject("EXPLAIN ANALYZE "+query.sql(),String.class,args);assertNotNull(plan);
            assertTrue(plan.contains("ix_amo_expiry"),plan);assertFalse(plan.toLowerCase(Locale.ROOT).contains("sort:"),plan);
            assertEquals(101,query.parameters().getLast());
            observations.add(Map.of("page",page,"sql",query.sql(),"parameters",query.parameters().stream().map(Object::toString).toList(),"actualPlan",plan,"selected",batch.selected()));
        }
        assertEquals(11000,db.queryForObject("SELECT COUNT(*) FROM paper_amo_queue",Integer.class));
        assertEquals(10000,db.queryForObject("SELECT COUNT(*) FROM paper_amo_queue WHERE status='QUEUED'",Integer.class));
        Files.writeString(Path.of("target/amo-expiry-query-evidence.json"),new tools.jackson.databind.ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(Map.of("scope","synthetic MySQL expiry reader only; no financial transitions or SLA","rows",11000,"observations",observations)));
    }
}
