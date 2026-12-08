package com.example.investsmart.settlement;

import com.example.investsmart.deployment.MigrationLedger;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.core.io.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.dao.DataAccessException;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="V3_LISTED_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle")
class ListedSchemaMySqlTests {
    static final String FILE="20261208_paper_listed_executions.sql";
    @BeforeEach void start()throws Exception{SettlementJournalMySqlTests.start();}
    @AfterEach void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    void apply(DataSource source)throws Exception{
        try(var c=source.getConnection()){
            MigrationLedger.run(c,new String[]{"--apply",FILE,"--backup-confirmed","--writes-stopped"});
            MigrationLedger.run(c,new String[]{"--apply","20261208_paper_listed_z_identity_mutex.sql","--backup-confirmed","--writes-stopped"});
            MigrationLedger.run(c,new String[]{"--apply","20261208_paper_listed_zz_pending.sql","--backup-confirmed","--writes-stopped"});
            MigrationLedger.run(c,new String[]{"--apply","20261208_paper_listed_zzz_pending_origin.sql","--backup-confirmed","--writes-stopped"});
            MigrationLedger.run(c,new String[]{"--apply","20261208_paper_listed_zzzz_pending_sales.sql","--backup-confirmed","--writes-stopped"});
            MigrationLedger.run(c,new String[]{"--apply","20261208_paper_listed_zzzzz_bond_coupons.sql","--backup-confirmed","--writes-stopped"});
            MigrationLedger.run(c,new String[]{"--apply","20261208_paper_listed_zzzzzz_bond_redemptions.sql","--backup-confirmed","--writes-stopped"});
        }
    }
    void verify(JdbcTemplate db){
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_listed_identity_mutex WHERE id=1",Integer.class));
        db.update("""
            INSERT INTO paper_bond_coupons(id,user_id,isin,event_id,record_cutoff,payment_date,maturity,units,rate_per_unit,amount,
                terms_version,record_version,entitlement_fingerprint,created_at,status)
            VALUES('coupon-a',1,'INE000000001','coupon-event','2026-12-08 05:00:00','2026-12-09','2028-12-07',2,5.25,10.50,
                'terms','record','synthetic','2026-12-08 05:00:00','ENTITLED')
            """);
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_bond_coupons SET amount=10 WHERE id='coupon-a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_bond_coupons SET status='PAID' WHERE id='coupon-a'"));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_bond_coupons WHERE user_id=1",Integer.class));
        db.update("""
            INSERT INTO paper_bond_redemptions(id,user_id,isin,event_id,maturity,units,rate_per_unit,amount,terms_version,review_version,
                payment_id,coupon_count,coupon_fingerprint,paid_at,posted_at,fingerprint)
            VALUES('redemption-a',1,'INE000000004','maturity-event','2026-12-09',2,100,200,'terms','review','payment',0,
                'coupon-digest','2026-12-09 05:00:00','2026-12-09 05:00:00','synthetic')
            """);
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_bond_redemptions SET amount=199 WHERE id='redemption-a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_bond_redemptions SET coupon_count=101 WHERE id='redemption-a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_bond_redemptions SET posted_at='2026-12-08 05:00:00' WHERE id='redemption-a'"));
        assertThrows(DataAccessException.class,()->db.update("""
            INSERT INTO paper_bond_redemptions(id,user_id,isin,event_id,maturity,units,rate_per_unit,amount,terms_version,review_version,
                payment_id,coupon_count,coupon_fingerprint,paid_at,posted_at,fingerprint)
            SELECT 'redemption-b',user_id,isin,'alternate',maturity,units,rate_per_unit,amount,terms_version,review_version,
                'other-payment',coupon_count,coupon_fingerprint,paid_at,posted_at,fingerprint FROM paper_bond_redemptions WHERE id='redemption-a'
            """));
        db.update("""
            INSERT INTO paper_listed_pending(id,user_id,request_id,execution_id,product,instrument_key,isin,units,lot_size,max_units,basis,price,fees,cash,
                trade_date,settlement_date,terms_version,execution_version,calendar_version,executed_at,created_at,updated_at,status)
            VALUES('pending-a',1,'pending-request','pending-exec','ETF','NSE_EQ|INE000000003','INE000000003',2,1,100,'INR_PER_UNIT',100,1,201,
                '2026-12-07','2026-12-09','terms','execution','calendar','2026-12-07 05:00:00','2026-12-07 05:00:00','2026-12-07 05:00:00','PENDING')
            """);
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_listed_pending SET cash=200 WHERE id='pending-a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_listed_pending SET status='CANCELLED' WHERE id='pending-a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_listed_pending SET units=0 WHERE id='pending-a'"));
        assertEquals(201,db.queryForObject("SELECT cash FROM paper_listed_pending WHERE id='pending-a'",Integer.class));
        assertEquals("BUY",db.queryForObject("SELECT side_code FROM paper_listed_pending WHERE id='pending-a'",String.class));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_listed_pending SET side_code='SELL' WHERE id='pending-a'"));
        db.update("UPDATE paper_listed_pending SET side_code='SELL',cash=199 WHERE id='pending-a'");
        db.update("INSERT INTO paper_listed_sale_reservations(id,user_id,units,status) VALUES('pending-a',1,2,'PENDING')");
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_listed_sale_reservations SET units=0 WHERE id='pending-a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_listed_sale_reservations SET status='INVALID' WHERE id='pending-a'"));
        assertEquals(199,db.queryForObject("SELECT cash FROM paper_listed_pending WHERE id='pending-a'",Integer.class));
        String insert="INSERT INTO paper_listed_executions(id,user_id,request_id,execution_id,product,instrument_key,isin,side_code,units,lot_size,max_units,basis,price,gross,fees,cash,trade_date,settlement_date,maturity,terms_version,execution_version,calendar_version,executed_at,settled_at,applied_at) VALUES(?,?,?,?,'ETF','NSE_EQ|INE000000001','INE000000001','BUY',4,1,100,'INR_PER_UNIT',100,400,2,402,'2026-12-07','2026-12-09',NULL,'terms','execution','calendar','2026-12-07 05:00:00','2026-12-09 05:00:00','2026-12-09 05:00:00')";
        db.update(insert,"a",1,"same","posted");db.update(insert,"b",2,"same","posted");
        assertThrows(DataAccessException.class,()->db.update(insert,"c",1,"same","other"));
        assertThrows(DataAccessException.class,()->db.update(insert,"c",1,"other","posted"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_listed_executions SET cash=401 WHERE id='a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_listed_executions SET lot_size=3 WHERE id='a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_listed_executions SET product='BOND' WHERE id='a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_listed_executions SET settlement_date=trade_date WHERE id='a'"));
        assertEquals(4,db.queryForObject("SELECT units FROM paper_listed_executions WHERE user_id=1",Integer.class));
        assertNull(db.queryForObject("SELECT pending_id FROM paper_listed_executions WHERE id='a'",String.class));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_listed_executions SET pending_id='unrelated' WHERE id='a'"));
    }
    @Test @Timeout(180) void managedUpgradePreservesExistingFinancialRows()throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        try(var f=new JournalReportFixture(source,true)){
            ReportingIndexTestSupport.seed(f);var legacy=ReportingIndexTestSupport.rows(f.db);var reports=ReportingIndexTestSupport.reports(f);
            apply(source);verify(f.db);var rows=f.db.queryForList("SELECT * FROM paper_listed_executions ORDER BY id");
            apply(source);assertEquals(rows,f.db.queryForList("SELECT * FROM paper_listed_executions ORDER BY id"));
            assertEquals(legacy,ReportingIndexTestSupport.rows(f.db));assertEquals(reports,ReportingIndexTestSupport.reports(f));
            assertEquals("APPLIED",f.db.queryForObject("SELECT state FROM investsmart_migrations WHERE version_name=?",String.class,FILE));
        }
    }
    @Test @Timeout(120) void freshSchema()throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        new ResourceDatabasePopulator(new FileSystemResource("deploy/mysql-init/001-app-schema.sql"),new FileSystemResource("deploy/mysql-init/002-security-schema.sql")).execute(source);
        verify(new JdbcTemplate(source));
    }
    @Test @Timeout(120) void runtimeSchema()throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        new ResourceDatabasePopulator(new FileSystemResource("deploy/mysql-init/001-app-schema.sql"),new ClassPathResource("db/security-schema.sql")).execute(source);
        verify(new JdbcTemplate(source));
    }
    @Test @Timeout(180) void pendingOriginUpgradeBackfillsOnlyExactPostedIdentity()throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        try(var f=new JournalReportFixture(source,true)){
            try(var c=source.getConnection()){
                for(String file:new String[]{FILE,"20261208_paper_listed_z_identity_mutex.sql","20261208_paper_listed_zz_pending.sql"})
                    MigrationLedger.run(c,new String[]{"--apply",file,"--backup-confirmed","--writes-stopped"});
            }
            String pending="""
                INSERT INTO paper_listed_pending(id,user_id,request_id,execution_id,product,instrument_key,isin,units,lot_size,max_units,basis,price,fees,cash,
                    trade_date,settlement_date,terms_version,execution_version,calendar_version,executed_at,created_at,updated_at,status)
                VALUES(?,?,?,?,'ETF','NSE_EQ|INE000000003','INE000000003',2,1,100,'INR_PER_UNIT',100,1,201,
                    '2026-12-07','2026-12-09','terms','execution','calendar','2026-12-07 05:00:00','2026-12-07 05:00:00','2026-12-09 05:00:00',?)
                """;
            String executed="""
                INSERT INTO paper_listed_executions(id,user_id,request_id,execution_id,product,instrument_key,isin,side_code,units,lot_size,max_units,basis,
                    price,gross,fees,cash,trade_date,settlement_date,terms_version,execution_version,calendar_version,executed_at,settled_at,applied_at)
                VALUES(?,?,?,?,'ETF','NSE_EQ|INE000000003','INE000000003','BUY',2,1,100,'INR_PER_UNIT',100,200,1,201,
                    '2026-12-07','2026-12-09','terms','execution','calendar','2026-12-07 05:00:00','2026-12-09 05:00:00','2026-12-09 05:00:00')
                """;
            f.db.update(pending,"matched",1,"request-a","execution-a","POSTED");
            f.db.update(pending,"open",1,"request-b","execution-b","PENDING");
            f.db.update(pending,"foreign",2,"request-c","execution-c","POSTED");
            f.db.update(executed,"matched",1,"request-a","execution-a");
            f.db.update(executed,"direct",1,"request-d","execution-d");
            f.db.update(executed,"foreign",1,"request-c","execution-c");
            var before=f.db.queryForList("SELECT * FROM paper_listed_pending ORDER BY id");
            var financial=ReportingIndexTestSupport.rows(f.db);
            apply(source);
            assertEquals("matched",f.db.queryForObject("SELECT pending_id FROM paper_listed_executions WHERE id='matched'",String.class));
            assertNull(f.db.queryForObject("SELECT pending_id FROM paper_listed_executions WHERE id='direct'",String.class));
            assertNull(f.db.queryForObject("SELECT pending_id FROM paper_listed_executions WHERE id='foreign'",String.class));
            var upgraded=f.db.queryForList("SELECT id,user_id,request_id,execution_id,product,instrument_key,isin,units,lot_size,max_units,basis,price,fees,cash,trade_date,settlement_date,maturity,terms_version,execution_version,calendar_version,executed_at,created_at,updated_at,status,cancel_version,cancelled_at FROM paper_listed_pending ORDER BY id");
            assertEquals(before,upgraded);
            assertEquals(3,f.db.queryForObject("SELECT COUNT(*) FROM paper_listed_pending WHERE side_code='BUY'",Integer.class));
            assertEquals(financial,ReportingIndexTestSupport.rows(f.db));
            var after=f.db.queryForList("SELECT * FROM paper_listed_executions ORDER BY id");
            apply(source);assertEquals(after,f.db.queryForList("SELECT * FROM paper_listed_executions ORDER BY id"));
        }
    }
}
