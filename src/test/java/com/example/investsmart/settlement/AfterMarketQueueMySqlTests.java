package com.example.investsmart.settlement;

import com.example.investsmart.deployment.MigrationLedger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.core.io.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import static org.junit.jupiter.api.Assertions.*;

/** Opt-in synthetic container only. Never reads an operator database URL or password. */
@EnabledIfEnvironmentVariable(named="V3_AMO_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle")
class AfterMarketQueueMySqlTests {
    static final String FILE="20261129_amo_queue.sql";
    static final String EXPIRY_INDEX="20261130_amo_expiry_index.sql";
    static final String ELIGIBILITY="20261130_amo_listing_eligibility.sql";
    static final String CONTRACT="20261202_amo_contract_terms.sql";
    @BeforeEach void start() throws Exception {SettlementJournalMySqlTests.start();}
    @AfterEach void stop() throws Exception {SettlementJournalMySqlTests.cleanup();}
    void apply(DataSource source) throws Exception {
        apply(source,true);
    }
    void apply(DataSource source,boolean eligibility) throws Exception {
        try(var c=source.getConnection()){for(String file:eligibility?java.util.List.of(FILE,EXPIRY_INDEX,ELIGIBILITY,CONTRACT):java.util.List.of(FILE,EXPIRY_INDEX))MigrationLedger.run(c,new String[]{"--apply",file,"--backup-confirmed","--writes-stopped"});}
    }
    void seed(JdbcTemplate db,String id,long owner,String request) {
        db.update("INSERT INTO paper_amo_queue(id,user_id,request_id,payload_sha256,stock_id,instrument_key,quantity,limit_price,fee_rate,fee_cap,policy_version,session_version,session_open,session_close,reserved_cash,status,created_at,updated_at) VALUES(?,?,?, ?,1,'SYNTHETIC',1,100,0.001,20,'policy-v1','fixture-session','2026-11-30 03:45:00','2026-11-30 09:45:00',101,'QUEUED','2026-11-29 05:00:00','2026-11-29 05:00:00')",id,owner,request,"a".repeat(64));
    }
    void verifyConstraintsAndIndexes(JdbcTemplate db) {
        seed(db,"owned",1,"same-request");
        assertThrows(org.springframework.dao.DataAccessException.class,()->seed(db,"duplicate",1,"same-request"));
        seed(db,"other",2,"same-request");
        assertThrows(org.springframework.dao.DataAccessException.class,()->db.update("UPDATE paper_amo_queue SET quantity=0 WHERE id='owned'"));
        assertThrows(org.springframework.dao.DataAccessException.class,()->db.update("UPDATE paper_amo_queue SET status='CANCELLED' WHERE id='owned'"));
        assertThrows(org.springframework.dao.DataAccessException.class,()->db.update("UPDATE paper_amo_queue SET status='FILLED',reserved_cash=0 WHERE id='owned'"));
        assertEquals("QUEUED",db.queryForObject("SELECT status FROM paper_amo_queue WHERE id='owned'",String.class));
        assertEquals("status,session_open,id",columns(db,"ix_amo_dispatch"));
        assertEquals("user_id,created_at,id",columns(db,"ix_amo_owner"));
        assertEquals("status,session_close,id",columns(db,"ix_amo_expiry"));
        assertEquals("YES",db.queryForObject("SELECT IS_NULLABLE FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='paper_amo_queue' AND COLUMN_NAME='eligibility_version'",String.class));
        assertThrows(org.springframework.dao.DataAccessException.class,()->db.update("UPDATE paper_amo_queue SET tick_unit='PAISE' WHERE id='owned'"));
    }
    String columns(JdbcTemplate db,String index) {
        return String.join(",",db.queryForList("SELECT COLUMN_NAME FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='paper_amo_queue' AND INDEX_NAME=? ORDER BY SEQ_IN_INDEX",String.class,index));
    }
    @Test @Timeout(240) void populatedManagedUpgradeSurvivesReplayRestartAndRestore() throws Exception {
        var source=SettlementJournalMySqlTests.readySource();
        Map<String,Object> legacy;java.util.List<Map<String,Object>> queued;java.util.List<Object> reports;
        try(var f=new JournalReportFixture(source,true)) {
            ReportingIndexTestSupport.seed(f);legacy=ReportingIndexTestSupport.rows(f.db);reports=ReportingIndexTestSupport.reports(f);
            assertEquals(0,f.db.queryForObject("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='paper_amo_queue'",Integer.class));
            apply(source,false);seed(f.db,"legacy-unknown",1,"legacy-unknown-request");var old=f.db.queryForMap("SELECT * FROM paper_amo_queue WHERE id='legacy-unknown'");
            apply(source);var upgraded=f.db.queryForMap("SELECT * FROM paper_amo_queue WHERE id='legacy-unknown'");for(String column:java.util.List.of("eligibility_version","contract_version","tick_unit","price_tick","quantity_step","maximum_quantity")){assertTrue(upgraded.containsKey(column));assertNull(upgraded.remove(column));}assertEquals(old,upgraded);
            assertEquals(legacy,ReportingIndexTestSupport.rows(f.db));assertEquals(reports,ReportingIndexTestSupport.reports(f));
            verifyConstraintsAndIndexes(f.db);queued=f.db.queryForList("SELECT * FROM paper_amo_queue ORDER BY id");
            apply(source);assertEquals(queued,f.db.queryForList("SELECT * FROM paper_amo_queue ORDER BY id"));
            var sql=Files.readString(Path.of("src/main/resources/db/migrations",FILE)).replace("\r\n","\n");
            var hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(sql.getBytes(StandardCharsets.UTF_8)));
            assertEquals(hash,f.db.queryForObject("SELECT checksum_sha256 FROM investsmart_migrations WHERE version_name=?",String.class,FILE));
            assertEquals("APPLIED",f.db.queryForObject("SELECT state FROM investsmart_migrations WHERE version_name=?",String.class,FILE));
            var indexSql=Files.readString(Path.of("src/main/resources/db/migrations",EXPIRY_INDEX)).replace("\r\n","\n");
            var indexHash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(indexSql.getBytes(StandardCharsets.UTF_8)));
            assertEquals(indexHash,f.db.queryForObject("SELECT checksum_sha256 FROM investsmart_migrations WHERE version_name=?",String.class,EXPIRY_INDEX));
            var eligibilitySql=Files.readString(Path.of("src/main/resources/db/migrations",ELIGIBILITY)).replace("\r\n","\n");
            var eligibilityHash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(eligibilitySql.getBytes(StandardCharsets.UTF_8)));
            assertEquals(eligibilityHash,f.db.queryForObject("SELECT checksum_sha256 FROM investsmart_migrations WHERE version_name=?",String.class,ELIGIBILITY));
            var contractSql=Files.readString(Path.of("src/main/resources/db/migrations",CONTRACT)).replace("\r\n","\n");
            assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contractSql.getBytes(StandardCharsets.UTF_8))),f.db.queryForObject("SELECT checksum_sha256 FROM investsmart_migrations WHERE version_name=?",String.class,CONTRACT));
        }
        byte[] dump=SettlementJournalMySqlTests.docker(Map.of(),null,"exec",SettlementJournalMySqlTests.NAME,"sh","-c",
                "MYSQL_PWD=\"$MYSQL_PASSWORD\" exec mysqldump --user=journal_test --single-transaction --skip-comments --no-tablespaces "+SettlementJournalMySqlTests.DATABASE).getBytes(StandardCharsets.UTF_8);
        assertTrue(dump.length>1000);
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        source=SettlementJournalMySqlTests.readySource();
        try(var f=new JournalReportFixture(source,false)) {
            assertEquals(queued,f.db.queryForList("SELECT * FROM paper_amo_queue ORDER BY id"));assertEquals(legacy,ReportingIndexTestSupport.rows(f.db));
            f.db.update("DELETE FROM paper_amo_queue"); // Only this owned, uniquely labelled synthetic container.
            SettlementJournalMySqlTests.docker(Map.of(),dump,"exec","--interactive",SettlementJournalMySqlTests.NAME,"sh","-c",
                    "MYSQL_PWD=\"$MYSQL_PASSWORD\" exec mysql --user=journal_test "+SettlementJournalMySqlTests.DATABASE);
            apply(source);assertEquals(queued,f.db.queryForList("SELECT * FROM paper_amo_queue ORDER BY id"));
            assertEquals(legacy,ReportingIndexTestSupport.rows(f.db));assertEquals(reports,ReportingIndexTestSupport.reports(f));
            assertEquals(1,f.db.queryForObject("SELECT COUNT(*) FROM investsmart_migrations WHERE version_name=?",Integer.class,FILE));
            assertEquals(1,f.db.queryForObject("SELECT COUNT(*) FROM investsmart_migrations WHERE version_name=?",Integer.class,EXPIRY_INDEX));
            assertEquals(1,f.db.queryForObject("SELECT COUNT(*) FROM investsmart_migrations WHERE version_name=?",Integer.class,ELIGIBILITY));
            assertEquals(1,f.db.queryForObject("SELECT COUNT(*) FROM investsmart_migrations WHERE version_name=?",Integer.class,CONTRACT));
        }
    }
    void fresh(boolean runtime) throws Exception {
        var source=SettlementJournalMySqlTests.readySource();
        new ResourceDatabasePopulator(new FileSystemResource("deploy/mysql-init/001-app-schema.sql"),runtime?new ClassPathResource("db/security-schema.sql"):new FileSystemResource("deploy/mysql-init/002-security-schema.sql")).execute(source);
        verifyConstraintsAndIndexes(new JdbcTemplate(source));
    }
    @Test @Timeout(120) void freshBaselineMatchesQueueContract() throws Exception {fresh(false);}
    @Test @Timeout(120) void runtimeBaselineMatchesQueueContract() throws Exception {fresh(true);}
}
