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

@EnabledIfEnvironmentVariable(named="V3_SHARE_COLLATERAL_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle")
class ShareCollateralSchemaMySqlTests {
    static final String[] FILES={"20261207_share_collateral.sql"};
    @BeforeEach void start()throws Exception{SettlementJournalMySqlTests.start();}
    @AfterEach void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    void apply(DataSource source)throws Exception{
        try(var c=source.getConnection()){
            for(String file:FILES)MigrationLedger.run(c,new String[]{"--apply",file,"--backup-confirmed","--writes-stopped"});
        }
    }
    void opening(JdbcTemplate db,String id,long owner,String ref){
        db.update("INSERT INTO paper_share_collateral VALUES(?,?,5,?,7,'2026-12-07 05:00:00.123456')",id,owner,ref);
    }
    String columns(JdbcTemplate db,String index){
        return String.join(",",db.queryForList("SELECT COLUMN_NAME FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='paper_share_collateral' AND INDEX_NAME=? ORDER BY SEQ_IN_INDEX",String.class,index));
    }
    void verify(JdbcTemplate db){
        opening(db,"a",1,"same");opening(db,"b",2,"same");
        assertThrows(DataAccessException.class,()->opening(db,"c",1,"same"));
        for(String mutation:new String[]{"units=0","units=1000001","stock_id=0","user_id=0"})
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_share_collateral SET "+mutation+" WHERE id='a'"));
        assertEquals("user_id,reference_id",columns(db,"uq_share_collateral_reference"));
        assertEquals("user_id,stock_id,id",columns(db,"ix_share_collateral_listing"));
        assertEquals(123456000,db.queryForObject("SELECT created_at FROM paper_share_collateral WHERE id='a'",java.sql.Timestamp.class).getNanos());
    }
    @Test @Timeout(180) void managedUpgradePreservesFinancialRowsAndReplays()throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        try(var f=new JournalReportFixture(source,true)){
            ReportingIndexTestSupport.seed(f);var legacy=ReportingIndexTestSupport.rows(f.db);var reports=ReportingIndexTestSupport.reports(f);
            assertEquals(0,f.db.queryForObject("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='paper_share_collateral'",Integer.class));
            apply(source);verify(f.db);
            var openings=f.db.queryForList("SELECT * FROM paper_share_collateral ORDER BY id");
            apply(source);assertEquals(openings,f.db.queryForList("SELECT * FROM paper_share_collateral ORDER BY id"));
            assertEquals(legacy,ReportingIndexTestSupport.rows(f.db));assertEquals(reports,ReportingIndexTestSupport.reports(f));
            for(String file:FILES){
                var sql=Files.readString(Path.of("src/main/resources/db/migrations",file)).replace("\r\n","\n");
                var hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(sql.getBytes(StandardCharsets.UTF_8)));
                assertEquals(hash,f.db.queryForObject("SELECT checksum_sha256 FROM investsmart_migrations WHERE version_name=?",String.class,file));
                assertEquals("APPLIED",f.db.queryForObject("SELECT state FROM investsmart_migrations WHERE version_name=?",String.class,file));
                assertEquals(1,f.db.queryForObject("SELECT COUNT(*) FROM investsmart_migrations WHERE version_name=?",Integer.class,file));
            }
        }
    }
    void fresh(boolean runtime)throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        new ResourceDatabasePopulator(new FileSystemResource("deploy/mysql-init/001-app-schema.sql"),runtime?new ClassPathResource("db/security-schema.sql"):new FileSystemResource("deploy/mysql-init/002-security-schema.sql")).execute(source);
        verify(new JdbcTemplate(source));
    }
    @Test @Timeout(120) void freshSchema()throws Exception{fresh(false);}
    @Test @Timeout(120) void runtimeSchema()throws Exception{fresh(true);}
}
