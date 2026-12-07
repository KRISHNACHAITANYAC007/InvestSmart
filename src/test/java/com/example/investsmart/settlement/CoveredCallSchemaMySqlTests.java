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

@EnabledIfEnvironmentVariable(named="V3_COVERED_CALL_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle")
class CoveredCallSchemaMySqlTests {
    static final String[] FILES={"20261207_covered_call_openings.sql"};
    @BeforeEach void start()throws Exception{SettlementJournalMySqlTests.start();}
    @AfterEach void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    void apply(DataSource source)throws Exception{
        try(var c=source.getConnection()){
            for(String file:FILES)MigrationLedger.run(c,new String[]{"--apply",file,"--backup-confirmed","--writes-stopped"});
        }
    }
    void opening(JdbcTemplate db,String id,long owner,String request,String execution){
        db.update("INSERT INTO paper_covered_call_openings VALUES(?,?,?,'NSE_FO|12345','NSE_EQ|INE123',5,?,10,10,5,100,'2026-12-17','2026-12-07',50,2,0.05,600,3,'contract','session','collateral',?,'calendar','2026-12-07 05:00:00.123456','2026-12-07 05:00:00.123456')",id,owner,request,"share-"+id,execution);
    }
    String columns(JdbcTemplate db,String index){
        return String.join(",",db.queryForList("SELECT COLUMN_NAME FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='paper_covered_call_openings' AND INDEX_NAME=? ORDER BY SEQ_IN_INDEX",String.class,index));
    }
    void verify(JdbcTemplate db){
        opening(db,"a",1,"same","same");opening(db,"b",2,"same","same");
        assertThrows(DataAccessException.class,()->opening(db,"c",1,"same","different"));
        assertThrows(DataAccessException.class,()->opening(db,"d",1,"different","same"));
        for(String mutation:new String[]{"units=11","units=105","collateral_cash=-1","collateral_units=5","stock_id=0","premium_price=2.01","opening_fee=-1","expiry_date=opened_date"})
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_covered_call_openings SET "+mutation+" WHERE id='a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_covered_call_openings SET share_collateral_id='share-b' WHERE id='a'"));
        assertEquals("share_collateral_id",columns(db,"uq_covered_call_share"));
        assertEquals("user_id,request_id",columns(db,"uq_covered_call_request"));
        assertEquals("user_id,execution_version",columns(db,"uq_covered_call_execution"));
        assertEquals("user_id,opened_at,id",columns(db,"ix_covered_call_owner"));
        assertEquals(123456000,db.queryForObject("SELECT opened_at FROM paper_covered_call_openings WHERE id='a'",java.sql.Timestamp.class).getNanos());
    }
    @Test @Timeout(180) void managedUpgradePreservesFinancialRowsAndReplays()throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        try(var f=new JournalReportFixture(source,true)){
            ReportingIndexTestSupport.seed(f);var legacy=ReportingIndexTestSupport.rows(f.db);var reports=ReportingIndexTestSupport.reports(f);
            assertEquals(0,f.db.queryForObject("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='paper_covered_call_openings'",Integer.class));
            apply(source);verify(f.db);
            var openings=f.db.queryForList("SELECT * FROM paper_covered_call_openings ORDER BY id");
            apply(source);assertEquals(openings,f.db.queryForList("SELECT * FROM paper_covered_call_openings ORDER BY id"));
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
