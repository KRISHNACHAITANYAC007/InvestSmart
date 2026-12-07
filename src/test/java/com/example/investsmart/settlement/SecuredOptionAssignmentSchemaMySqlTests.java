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

@EnabledIfEnvironmentVariable(named="V3_SECURED_ASSIGN_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle")
class SecuredOptionAssignmentSchemaMySqlTests {
    static final String[] FILES={"20261207_secured_option_assignments.sql"};
    @BeforeEach void start()throws Exception{SettlementJournalMySqlTests.start();}
    @AfterEach void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    void apply(DataSource source)throws Exception{
        try(var c=source.getConnection()){
            for(String file:FILES)MigrationLedger.run(c,new String[]{"--apply",file,"--backup-confirmed","--writes-stopped"});
        }
    }
    void closing(JdbcTemplate db,String id,long owner,String execution,String transfer,String share,long order){
        db.update("INSERT INTO paper_secured_option_assignments VALUES(?,?,'COVERED_CALL',5,10,'2026-12-17','2026-12-17',50,500,25,2,23,0,500,2,15,?,10,0,?,'contract','calendar',?,'fee',?,'2026-12-17 05:00:00.123456','2026-12-17 05:00:00.123456','2026-12-17 05:00:00.123456','2026-12-17 05:00:00.123456','2026-12-17 05:00:00.123456')",id,owner,share,order,execution,transfer);
    }
    String columns(JdbcTemplate db,String index){
        return String.join(",",db.queryForList("SELECT COLUMN_NAME FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='paper_secured_option_assignments' AND INDEX_NAME=? ORDER BY SEQ_IN_INDEX",String.class,index));
    }
    void verify(JdbcTemplate db){
        closing(db,"a",1,"same","transfer-a","share-a",1);
        closing(db,"b",2,"same","transfer-a","share-b",2);
        assertThrows(DataAccessException.class,()->closing(db,"c",1,"same","transfer-c","share-c",3));
        assertThrows(DataAccessException.class,()->closing(db,"d",1,"other","transfer-a","share-d",4));
        assertThrows(DataAccessException.class,()->closing(db,"e",2,"other","transfer-e","share-a",5));
        assertThrows(DataAccessException.class,()->closing(db,"f",2,"other","transfer-f","share-f",1));
        for(String mutation:new String[]{"units=11","cash_spent=3","cash_released=24","additional_paid=1","shares_delivered=5","assignment_fee=-1","cash_received=499","kind='SECURED_PUT'"})
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_secured_option_assignments SET "+mutation+" WHERE position_id='a'"));
        assertEquals("share_collateral_id",columns(db,"uq_secured_assign_share"));
        assertEquals("user_id,execution_version",columns(db,"uq_secured_assign_execution"));
        assertEquals("user_id,transfer_version",columns(db,"uq_secured_assign_transfer"));
        assertEquals("equity_order_id",columns(db,"uq_secured_assign_order"));
        assertEquals("user_id,settlement_date,position_id",columns(db,"ix_secured_assign_owner"));
        assertEquals(123456000,db.queryForObject("SELECT applied_at FROM paper_secured_option_assignments WHERE position_id='a'",java.sql.Timestamp.class).getNanos());
    }
    @Test @Timeout(180) void managedUpgradePreservesFinancialRowsAndReplays()throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        try(var f=new JournalReportFixture(source,true)){
            ReportingIndexTestSupport.seed(f);var legacy=ReportingIndexTestSupport.rows(f.db);var reports=ReportingIndexTestSupport.reports(f);
            assertEquals(0,f.db.queryForObject("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='paper_secured_option_assignments'",Integer.class));
            apply(source);verify(f.db);
            var openings=f.db.queryForList("SELECT * FROM paper_secured_option_assignments ORDER BY position_id");
            apply(source);assertEquals(openings,f.db.queryForList("SELECT * FROM paper_secured_option_assignments ORDER BY position_id"));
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
