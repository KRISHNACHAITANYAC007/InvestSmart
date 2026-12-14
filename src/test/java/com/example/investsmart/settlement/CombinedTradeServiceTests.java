package com.example.investsmart.settlement;

import com.example.investsmart.dto.CombinedTradeEvidence.*;
import com.example.investsmart.exception.ResourceNotFoundException;
import java.sql.Timestamp;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CombinedTradeServiceTests {
    JournalReportFixture f;CombinedTradeService service;
    @BeforeEach void setup(){
        f=new JournalReportFixture(new DriverManagerDataSource("jdbc:h2:mem:combined-"+UUID.randomUUID()+";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa",""),true);
        service=f.context.getBean(CombinedTradeService.class);
        f.db.execute("CREATE TABLE orders(id BIGINT PRIMARY KEY,user_id BIGINT,stock_id BIGINT,order_type VARCHAR(10),quantity INT,price DECIMAL(19,2),total_amount DECIMAL(19,2),status VARCHAR(20),source VARCHAR(40) DEFAULT 'MARKET')");
        f.db.execute("CREATE TABLE paper_secured_option_assignments(position_id VARCHAR(36) PRIMARY KEY,user_id BIGINT,kind VARCHAR(20),equity_order_id BIGINT UNIQUE)");
        f.db.execute("CREATE TABLE option_orders(id VARCHAR(36) PRIMARY KEY,user_id BIGINT,instrument_key VARCHAR(100),expiry DATE,side VARCHAR(10),units INT,lot_size INT,fill_price DECIMAL(19,2),status VARCHAR(20),order_kind VARCHAR(20))");
        f.db.execute("CREATE TABLE paper_futures_positions(id VARCHAR(36) PRIMARY KEY,user_id BIGINT)");
        f.db.execute("CREATE TABLE paper_covered_call_openings(id VARCHAR(36) PRIMARY KEY,user_id BIGINT)");
        f.db.execute("CREATE TABLE paper_secured_put_openings(id VARCHAR(36) PRIMARY KEY,user_id BIGINT)");
        new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(new org.springframework.core.io.ClassPathResource("db/migrations/20261207_share_collateral.sql")).execute(f.db.getDataSource());
        new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(new org.springframework.core.io.ClassPathResource(
            "db/migrations/20261207_secured_option_closures.sql"),new org.springframework.core.io.ClassPathResource(
            "db/migrations/20261207_secured_option_expiries.sql"),new org.springframework.core.io.ClassPathResource(
            "db/migrations/20261208_paper_listed_zzzzz_bond_coupons.sql"),new org.springframework.core.io.ClassPathResource(
            "db/migrations/20261208_paper_listed_zzzzzz_bond_redemptions.sql"),new org.springframework.core.io.ClassPathResource(
            "db/migrations/20261208_paper_listed_executions.sql"),new org.springframework.core.io.ClassPathResource(
            "db/migrations/20261208_paper_listed_zz_pending.sql"),new org.springframework.core.io.ClassPathResource(
            "db/migrations/20261208_paper_listed_zzz_pending_origin.sql"),new org.springframework.core.io.ClassPathResource(
            "db/migrations/20261208_paper_fund_executions.sql"),new org.springframework.core.io.ClassPathResource(
            "db/migrations/20261208_paper_sip_schedules.sql")).execute(f.db.getDataSource());
        // H2 uses DROP CONSTRAINT for the two MySQL DROP CHECK statements in the sale migration.
        f.db.execute("ALTER TABLE paper_listed_pending ADD COLUMN side_code VARCHAR(4) NOT NULL DEFAULT 'BUY'");
        f.db.execute("ALTER TABLE paper_listed_pending DROP CONSTRAINT ck_listed_pending_cash");
        f.db.execute("ALTER TABLE paper_listed_pending ADD CONSTRAINT ck_listed_pending_cash CHECK(price>0 AND price<=10000000 AND fees>=0 AND cash>0 AND ((side_code='BUY' AND cash=price*units+fees) OR (side_code='SELL' AND cash=price*units-fees)))");
        f.db.execute("ALTER TABLE paper_listed_executions DROP CONSTRAINT ck_listed_pending_origin");
        f.db.execute("ALTER TABLE paper_listed_executions ADD CONSTRAINT ck_listed_pending_origin CHECK(pending_id IS NULL OR pending_id=id)");
        f.db.execute("CREATE TABLE paper_listed_sale_reservations(id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,units INT NOT NULL,status VARCHAR(12) NOT NULL)");
    }
    @AfterEach void close(){f.close();}
    void ticket(String id,long user,boolean equity){
        var at=Timestamp.from(JournalReportFixture.AT);
        f.db.update("""
            INSERT INTO paper_tickets(id,user_id,request_id,stock_id,instrument_key,expiry,side,product,variety,order_kind,validity,quantity,
            filled_units,legs,filled_legs,lot_size,ceiling_price,reserved_cash,status,fees,policy_version,expires_at,created_at)
            VALUES(?,?,?,?,?,'2026-12-31','BUY','CASH','REGULAR','MARKET','DAY',2,2,1,1,2,10,0,'FILLED',0,'test',?,?)
            """,id,user,id,equity?1L:null,"contract",at,at);
    }
    void fill(String id,String ticket,long user,String link){
        f.db.update("INSERT INTO paper_fills VALUES(?,?,?,0,2,10,0,?,?)",id,ticket,user,link,Timestamp.from(JournalReportFixture.AT));
    }
    void equity(long id,long user){f.db.update("INSERT INTO orders(id,user_id,stock_id,order_type,quantity,price,total_amount,status) VALUES(?,?,1,'BUY',2,10,20,'COMPLETED')",id,user);}
    @Test void combinesBothNamespacesAndRetainsLegacyOnlyWithoutFinancialWrites(){
        ticket("eq",1,true);ticket("op",1,false);fill("ef","eq",1,"100");fill("of","op",1,"100");equity(100,1);equity(101,1);
        f.db.update("INSERT INTO option_orders VALUES('100',1,'contract','2026-12-31','BUY',2,2,10,'FILLED','MARKET')");
        var before=f.db.queryForList("SELECT * FROM users ORDER BY id");
        var result=service.read(f.owner.getEmail());
        assertEquals(Status.COMBINED_SUPPLIED_RECORDS,result.status());assertEquals(3,result.groups().size());
        assertEquals(5,result.groups().stream().mapToInt(g->g.records().size()).sum());
        assertEquals(0,result.assignmentSummary().assignments());
        assertEquals(new java.math.BigDecimal("0.00"),result.assignmentSummary().netPremium());
        assertEquals(2,result.groups().stream().filter(g->g.records().size()==2).count());
        assertEquals(before,f.db.queryForList("SELECT * FROM users ORDER BY id"));
        assertEquals(0,f.db.queryForObject("SELECT COUNT(*) FROM settlement_accounts",Integer.class));
    }
    @Test void retainsMissingAndCrossOwnerTicketsAndUnmatchedOrders(){
        ticket("foreign",2,true);fill("orphan","missing",1,"100");fill("cross","foreign",1,"100");equity(100,1);
        var result=service.read(f.owner.getEmail());
        assertEquals(Status.INCOMPLETE,result.status());assertEquals(3,result.groups().size());
        assertTrue(result.groups().stream().allMatch(g->g.records().size()==1));
    }
    @Test void foreignCompetitorBlocksCollapseWithoutLeakingItsIdentity(){
        ticket("owned",1,true);ticket("foreign",2,true);fill("visible","owned",1,"100");fill("private","foreign",2,"100");equity(100,1);
        var result=service.read(f.owner.getEmail());assertEquals(Status.INCOMPLETE,result.status());assertEquals(2,result.groups().size());
        assertFalse(result.toString().contains("private"));
        f.db.update("DELETE FROM paper_tickets WHERE id='foreign'");
        assertEquals(Status.INCOMPLETE,service.read(f.owner.getEmail()).status());
    }
    @Test void conflictingMetadataRetainsBothRecordsAndUnexecutedOrdersStayVisible(){
        ticket("owned",1,true);fill("visible","owned",1,"100");equity(100,1);
        f.db.update("UPDATE orders SET price=11,total_amount=22 WHERE id=100");
        var result=service.read(f.owner.getEmail());assertEquals(Status.INCOMPLETE,result.status());assertEquals(2,result.groups().size());
        f.db.update("UPDATE orders SET status='PENDING' WHERE id=100");
        assertEquals(2,service.read(f.owner.getEmail()).groups().size());
    }
    @Test void excludesForeignOrdersAndRejectsInactiveOrUnknownIdentity(){
        equity(100,2);assertTrue(service.read(f.owner.getEmail()).groups().isEmpty());
        assertThrows(ResourceNotFoundException.class,()->service.read(null));
        assertThrows(ResourceNotFoundException.class,()->service.read("unknown@example.invalid"));
        f.owner.setAccountStatus("SUSPENDED");
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.read(f.owner.getEmail()));
    }
    @Test void orphanAssignmentOrderCannotBeHiddenByMatchingPaperFill(){
        equity(100,1);f.db.update("UPDATE orders SET source='OPTION_ASSIGNMENT' WHERE id=100");
        ticket("owned",1,true);fill("visible","owned",1,"100");
        var result=service.read(f.owner.getEmail());
        assertEquals(Status.INCOMPLETE,result.status());assertEquals(2,result.groups().size());
        assertTrue(result.groups().stream().allMatch(g->g.records().size()==1));
        assertTrue(result.limitations().contains("UNVERIFIED_ASSIGNMENT_ORDER_RETAINED"));
        assertNull(result.assignmentSummary());
    }
    @Test void foreignAssignmentReferenceBlocksOrdinaryCollapseWithoutLeakingIdentity(){
        equity(100,1);ticket("owned",1,true);fill("visible","owned",1,"100");
        f.db.update("INSERT INTO paper_secured_option_assignments VALUES('foreign-position',2,'COVERED_CALL',100)");
        var result=service.read(f.owner.getEmail());assertEquals(Status.INCOMPLETE,result.status());
        assertEquals(2,result.groups().size());assertFalse(result.toString().contains("foreign-position"));
    }
    @Test void assignmentSentinelWithholdsPartialEvidence(){
        for(int i=1;i<=101;i++)f.db.update("INSERT INTO paper_secured_option_assignments VALUES(?,1,'COVERED_CALL',?)","a-"+i,i);
        var result=service.read(f.owner.getEmail());assertEquals(Status.INCOMPLETE,result.status());
        assertTrue(result.groups().isEmpty());assertTrue(result.limitations().contains("ASSIGNMENT_EVIDENCE_LIMIT_EXCEEDED"));
        assertNull(result.assignmentSummary());
    }
    @Test void exactGlobalLimitRetainsAllAndOverflowWithholdsPartialGroups(){
        f.db.batchUpdate("INSERT INTO orders(id,user_id,stock_id,order_type,quantity,price,total_amount,status) VALUES(?,1,1,'BUY',2,10,20,'COMPLETED')",new org.springframework.jdbc.core.BatchPreparedStatementSetter(){
            public int getBatchSize(){return 1000;}public void setValues(java.sql.PreparedStatement p,int i)throws java.sql.SQLException{p.setInt(1,i+1);}
        });
        assertEquals(1000,service.read(f.owner.getEmail()).groups().size());
        fill("extra","missing",1,null);var result=service.read(f.owner.getEmail());
        assertEquals(Status.INCOMPLETE,result.status());assertTrue(result.groups().isEmpty());
        assertTrue(result.limitations().contains("OWNED_RECORD_LIMIT_EXCEEDED"));assertNull(result.assignmentSummary());
    }
    @Test void readsOnceWithinIndependentReadOnlyRepeatableSnapshot(){
        ticket("owned",1,true);fill("visible","owned",1,"100");equity(100,1);
        var source=f.context.getBean(javax.sql.DataSource.class);
        var outer=new org.springframework.transaction.support.TransactionTemplate(f.context.getBean(org.springframework.transaction.PlatformTransactionManager.class));
        outer.execute(status->{
            Object outerResource=TransactionSynchronizationManager.getResource(source);
            doAnswer(call->{
                assertNotSame(outerResource,TransactionSynchronizationManager.getResource(source));
                assertTrue(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
                assertEquals(TransactionDefinition.ISOLATION_REPEATABLE_READ,TransactionSynchronizationManager.getCurrentTransactionIsolationLevel());
                return call.callRealMethod();
            }).when(f.combinedRepository).fills(1L);
            assertEquals(1,service.read(f.owner.getEmail()).groups().size());
            assertSame(outerResource,TransactionSynchronizationManager.getResource(source));return null;
        });
        verify(f.combinedRepository,times(1)).fills(1L);verify(f.combinedRepository,times(1)).equities(1L);
        verify(f.combinedRepository,times(1)).options(1L);verify(f.combinedRepository,times(1)).assignments(1L);verify(f.combinedRepository,times(1)).references(Set.of("100"),true);
        verify(f.combinedRepository,times(1)).references(Set.of(),false);
        verifyNoInteractions(f.legacyRepository,f.optionLegacyRepository);

    }
    @Test void combinedFinancialReadUsesOneSnapshotAndKeepsScopesSeparate(){
        var combined=f.context.getBean(CombinedFinancialService.class);
        var from=JournalReportFixture.AT;var to=from.plusSeconds(60);
        f.account(1);f.entry(1,"owned-credit","SETTLED_CREDIT","9",from);
        f.entry(2,"foreign-credit","SETTLED_CREDIT","90",from);
        equity(101,1);equity(102,2);
        var source=f.context.getBean(javax.sql.DataSource.class);var resource=new Object[1];
        f.write.execute(status->{
            var outer=TransactionSynchronizationManager.getResource(source);
            doAnswer(call->{resource[0]=TransactionSynchronizationManager.getResource(source);
                assertNotSame(outer,resource[0]);assertTrue(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
                assertEquals(TransactionDefinition.ISOLATION_REPEATABLE_READ,TransactionSynchronizationManager.getCurrentTransactionIsolationLevel());
                return call.callRealMethod();}).when(f.periodRepository).entries(1L,from,to);
            doAnswer(call->{assertSame(resource[0],TransactionSynchronizationManager.getResource(source));
                return call.callRealMethod();}).when(f.combinedRepository).fills(1L);
            var result=combined.read(f.owner.getEmail(),from,to);
            assertEquals(1,result.journal().entries().size());assertEquals("owned-credit",result.journal().entries().getFirst().raw().eventKey());
            assertEquals(1,result.trades().groups().size());assertEquals(0,result.trades().assignmentSummary().assignments());
            assertEquals(0,result.futures().positionCount());assertEquals(new java.math.BigDecimal("0.00"),result.futures().postedVariation());
            assertEquals(0,result.optionTerminals().buybackCount());assertEquals(0,result.optionTerminals().expiryCount());
            assertEquals(new java.math.BigDecimal("0.00"),result.optionTerminals().netOptionPnl());
            assertEquals("VERIFIED_SAVED_EXECUTIONS",result.listed().status());assertEquals(0,result.listed().etf().purchaseCount());assertEquals(0,result.listed().bond().saleCount());
            assertEquals(0,result.funds().directPurchaseCount());assertEquals(new java.math.BigDecimal("0.00"),result.funds().recordedFees());
            assertFalse(result.completeAccountFinancialHistory());
            assertSame(outer,TransactionSynchronizationManager.getResource(source));return null;
        });
        assertThrows(IllegalStateException.class,()->CombinedFinancialService.requireSnapshot());
        assertThrows(ResourceNotFoundException.class,()->combined.read("missing@example.invalid",from,to));
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->combined.read(f.owner.getEmail(),to,from));
    }
    @Test void orphanOptionTerminalJournalWithholdsOnlyOwnedTerminalAmounts(){
        var combined=f.context.getBean(CombinedFinancialService.class);
        var from=JournalReportFixture.AT;var to=from.plusSeconds(60);
        String id=UUID.randomUUID().toString();
        f.account(1);f.account(2);
        f.entry(2,"RELEASE:SECURED_PUT:"+id+":EXPIRY:FINAL","RELEASE","10",from);
        f.db.update("UPDATE settlement_journal SET reference_kind='SECURED_PUT',reference_id=? WHERE user_id=2",id);
        assertEquals(0,combined.read(f.owner.getEmail(),from,to).optionTerminals().expiryCount());
        f.entry(1,"SPEND:PAYMENT:SECURED_CLOSE:"+id+":FULL","SPEND","10",from);
        f.db.update("UPDATE settlement_journal SET reference_kind='PAYMENT',reference_id=? WHERE user_id=1","SECURED_CLOSE:"+id);
        var report=combined.read(f.owner.getEmail(),from,to);
        assertEquals("INCOMPLETE_EVIDENCE",report.optionTerminals().status().name());
        assertNull(report.optionTerminals().buybackCount());assertNull(report.optionTerminals().netOptionPnl());
        assertNotNull(report.journal());assertEquals(0,report.futures().positionCount());
        f.db.update("DELETE FROM settlement_journal WHERE user_id=1");
        f.entry(1,"RELEASE:COVERED_CALL:"+id+":EXPIRY:FINAL","RELEASE","10",from);
        f.db.update("UPDATE settlement_journal SET reference_kind='COVERED_CALL',reference_id=? WHERE user_id=1",id);
        assertEquals("INCOMPLETE_EVIDENCE",combined.read(f.owner.getEmail(),from,to).optionTerminals().status().name());
    }
    @Test void orphanSecuredPremiumWithholdsOwnedOptionSummaryWithoutInventingPosition(){
        var combined=f.context.getBean(CombinedFinancialService.class);
        var from=JournalReportFixture.AT;var to=from.plusSeconds(60);
        String id=UUID.randomUUID().toString();
        f.account(1);f.account(2);
        f.entry(2,"PENDING:SECURED_PUT_PREMIUM:"+id,"PENDING_CREDIT","10",from);
        assertEquals(0,combined.read(f.owner.getEmail(),from,to).optionTerminals().expiryCount());
        f.entry(1,"PENDING:COVERED_CALL_PREMIUM:"+id,"PENDING_CREDIT","10",from);
        var report=combined.read(f.owner.getEmail(),from,to);
        assertEquals("INCOMPLETE_EVIDENCE",report.optionTerminals().status().name());
        assertNull(report.optionTerminals().netOptionPnl());
        assertEquals(0,report.futures().positionCount());
    }
    @Test void futuresLimitWithholdsOnlyFuturesAmountsWithoutReadingForeignPositions(){
        var combined=f.context.getBean(CombinedFinancialService.class);
        var from=JournalReportFixture.AT;var to=from.plusSeconds(60);
        for(int i=0;i<11;i++)f.db.update("INSERT INTO paper_futures_positions VALUES(?,2)",UUID.randomUUID().toString());
        assertEquals(0,combined.read(f.owner.getEmail(),from,to).futures().positionCount());
        for(int i=0;i<11;i++)f.db.update("INSERT INTO paper_futures_positions VALUES(?,1)",UUID.randomUUID().toString());
        var result=combined.read(f.owner.getEmail(),from,to);
        assertNull(result.futures().positionCount());assertNull(result.futures().postedVariation());
        assertEquals("POSITION_LIMIT_EXCEEDED",result.futures().status().name());
        assertNotNull(result.journal());assertNotNull(result.trades().assignmentSummary());
        assertFalse(result.completeAccountFinancialHistory());
    }
}
