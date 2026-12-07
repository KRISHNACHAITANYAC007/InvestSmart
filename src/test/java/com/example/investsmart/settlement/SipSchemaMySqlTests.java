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

@EnabledIfEnvironmentVariable(named="V3_FUND_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle")
class SipSchemaMySqlTests {
    static final String FILE="20261208_paper_sip_schedules.sql";
    @BeforeEach void start()throws Exception{SettlementJournalMySqlTests.start();}
    @AfterEach void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    void apply(DataSource source)throws Exception{
        try(var c=source.getConnection()){MigrationLedger.run(c,new String[]{"--apply",FILE,"--backup-confirmed","--writes-stopped"});}
    }
    void verify(JdbcTemplate db){
        db.update("INSERT INTO paper_sip_schedules VALUES('a',1,'synthetic-1',100,0,TRUE,'2026-12-09',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        String insert="INSERT INTO paper_sip_occurrences(schedule_id,user_id,due_date,revision,scheme,amount,request_id,nav_date,next_due,review_version,status,created_at,updated_at) VALUES('a',?,'2026-12-09',0,'synthetic-1',100,'sip-test','2026-12-09','2027-01-09','review','PENDING',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)";
        assertThrows(DataAccessException.class,()->db.update(insert,2));db.update(insert,1);
        assertThrows(DataAccessException.class,()->db.update(insert,1));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_sip_occurrences SET status='POSTED' WHERE schedule_id='a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_sip_schedules SET active=FALSE WHERE id='a'"));
        assertThrows(DataAccessException.class,()->db.update("DELETE FROM paper_sip_schedules WHERE id='a'"));
        db.update("UPDATE paper_sip_occurrences SET status='CANCELLED' WHERE schedule_id='a'");
        assertEquals("CANCELLED",db.queryForObject("SELECT status FROM paper_sip_occurrences WHERE schedule_id='a'",String.class));
    }
    @Test @Timeout(180) void managedUpgradePreservesExistingFinancialRows()throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        try(var f=new JournalReportFixture(source,true)){
            ReportingIndexTestSupport.seed(f);var legacy=ReportingIndexTestSupport.rows(f.db);var reports=ReportingIndexTestSupport.reports(f);
            apply(source);verify(f.db);
            var rows=f.db.queryForList("SELECT * FROM paper_sip_occurrences");apply(source);
            assertEquals(rows,f.db.queryForList("SELECT * FROM paper_sip_occurrences"));assertEquals(legacy,ReportingIndexTestSupport.rows(f.db));assertEquals(reports,ReportingIndexTestSupport.reports(f));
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
}
