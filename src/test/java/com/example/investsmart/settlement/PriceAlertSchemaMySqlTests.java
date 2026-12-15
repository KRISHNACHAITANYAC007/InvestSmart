package com.example.investsmart.settlement;

import com.example.investsmart.deployment.MigrationLedger;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.core.io.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.dao.DataAccessException;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="V3_ALERT_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle")
class PriceAlertSchemaMySqlTests {
    static final String FILE="20261207_price_alerts.sql";
    @BeforeEach void start()throws Exception{SettlementJournalMySqlTests.start();}
    @AfterEach void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    void apply(DataSource source)throws Exception{try(var c=source.getConnection()){MigrationLedger.run(c,new String[]{"--apply",FILE,"--backup-confirmed","--writes-stopped"});}}
    // All fixture wall-clock values use the same server session interpretation.
    // Do not mix SQL timestamp literals with JVM-default-zone Timestamp.valueOf().
    void alert(JdbcTemplate db,String id,long owner,String request,String state,String accepted){
        db.update("INSERT INTO paper_price_alerts(id,user_id,request_id,stock_id,instrument_key,condition_code,threshold,created_at,expires_at,state,revision,last_accepted_at,updated_at) VALUES(?,?,?,1,'NSE_EQ|SYNTHETIC','AT_OR_ABOVE',100,'2026-12-07 05:00:00.123456','2026-12-08 05:00:00.123456',?,1,CAST(? AS DATETIME(6)),'2026-12-07 05:00:01.123456')",id,owner,request,state,accepted);
    }
    void history(JdbcTemplate db,String id,long owner){
        db.update("INSERT INTO paper_price_alert_history VALUES(?,?,1,100,'2026-12-07 05:00:01.123456','2026-12-07 05:00:01.123456')",id,owner);
    }
    String columns(JdbcTemplate db,String table,String index){return String.join(",",db.queryForList("SELECT COLUMN_NAME FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND INDEX_NAME=? ORDER BY SEQ_IN_INDEX",String.class,table,index));}
    void verify(JdbcTemplate db){
        alert(db,"a",1,"same","TRIGGERED","2026-12-07 05:00:01.123456");alert(db,"b",2,"same","ACTIVE",null);
        assertThrows(DataAccessException.class,()->alert(db,"c",1,"same","ACTIVE",null));
        assertThrows(DataAccessException.class,()->alert(db,"d",1,"different","TRIGGERED",null));
        assertThrows(DataAccessException.class,()->alert(db,"early",1,"early","TRIGGERED","2026-12-07 04:59:59.123456"));
        assertThrows(DataAccessException.class,()->alert(db,"late",1,"late","TRIGGERED","2026-12-08 05:00:00.123456"));
        assertThrows(DataAccessException.class,()->history(db,"a",2));history(db,"a",1);
        assertThrows(DataAccessException.class,()->history(db,"a",1));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_price_alerts SET threshold=0 WHERE id='b'"));
        assertThrows(DataAccessException.class,()->db.update("DELETE FROM paper_price_alerts WHERE id='a'"));
        assertEquals("state,expires_at,id",columns(db,"paper_price_alerts","ix_price_alert_due"));
        assertEquals("user_id,triggered_at,alert_id",columns(db,"paper_price_alert_history","ix_price_alert_history_owner"));
        assertEquals(123456000,db.queryForObject("SELECT last_accepted_at FROM paper_price_alerts WHERE id='a'",java.sql.Timestamp.class).getNanos());
    }
    @Test @Timeout(180) void managedUpgradePreservesExistingFinancialRowsAndReplays()throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        try(var f=new JournalReportFixture(source,true)){
            ReportingIndexTestSupport.seed(f);var legacy=ReportingIndexTestSupport.rows(f.db);var reports=ReportingIndexTestSupport.reports(f);
            assertEquals(0,f.db.queryForObject("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='paper_price_alerts'",Integer.class));
            apply(source);verify(f.db);var alerts=f.db.queryForList("SELECT * FROM paper_price_alerts ORDER BY id");var notices=f.db.queryForList("SELECT * FROM paper_price_alert_history ORDER BY alert_id");
            apply(source);assertEquals(alerts,f.db.queryForList("SELECT * FROM paper_price_alerts ORDER BY id"));assertEquals(notices,f.db.queryForList("SELECT * FROM paper_price_alert_history ORDER BY alert_id"));
            assertEquals(legacy,ReportingIndexTestSupport.rows(f.db));assertEquals(reports,ReportingIndexTestSupport.reports(f));
            var sql=Files.readString(Path.of("src/main/resources/db/migrations",FILE)).replace("\r\n","\n");
            var hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(sql.getBytes(StandardCharsets.UTF_8)));
            assertEquals(hash,f.db.queryForObject("SELECT checksum_sha256 FROM investsmart_migrations WHERE version_name=?",String.class,FILE));
            assertEquals("APPLIED",f.db.queryForObject("SELECT state FROM investsmart_migrations WHERE version_name=?",String.class,FILE));
            assertEquals(1,f.db.queryForObject("SELECT COUNT(*) FROM investsmart_migrations WHERE version_name=?",Integer.class,FILE));
        }
    }
    void fresh(boolean runtime)throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        new ResourceDatabasePopulator(new FileSystemResource("deploy/mysql-init/001-app-schema.sql"),runtime?new ClassPathResource("db/security-schema.sql"):new FileSystemResource("deploy/mysql-init/002-security-schema.sql")).execute(source);verify(new JdbcTemplate(source));
    }
    @Test @Timeout(120) void freshSchema()throws Exception{fresh(false);}
    @Test @Timeout(120) void runtimeSchema()throws Exception{fresh(true);}
}
