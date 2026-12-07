package com.example.investsmart.settlement;

import com.example.investsmart.deployment.MigrationLedger;
import java.nio.file.*;
import java.math.BigDecimal;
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
class FundSchemaMySqlTests {
    static final String FILE="20261208_paper_fund_executions.sql";
    @BeforeEach void start()throws Exception{SettlementJournalMySqlTests.start();}
    @AfterEach void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    void apply(DataSource source)throws Exception{
        try(var c=source.getConnection()){MigrationLedger.run(c,new String[]{"--apply",FILE,"--backup-confirmed","--writes-stopped"});}
    }
    void purchase(JdbcTemplate db,String id,long owner,String request,String execution){
        db.update("""
            INSERT INTO paper_fund_executions VALUES(?,?,?,?,'synthetic-1','PURCHASE',100,8.019,3,12.345678,99,1,100,0,
            '2026-12-07','2026-12-09','nav','terms','execution','HALF_UP','2026-12-07 15:00:00','2026-12-09 05:00:00','2026-12-09 05:00:00')
            """,id,owner,request,execution);
    }
    void verify(JdbcTemplate db){
        purchase(db,"a",1,"same","posted");purchase(db,"b",2,"same","posted");
        assertThrows(DataAccessException.class,()->purchase(db,"c",1,"same","other"));
        assertThrows(DataAccessException.class,()->purchase(db,"c",1,"other","posted"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_fund_executions SET cash=99 WHERE id='a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_fund_executions SET units=8.0191 WHERE id='a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_fund_executions SET posted_at='2026-12-10 05:00:00' WHERE id='a'"));
        assertEquals(new BigDecimal("8.019000"),db.queryForObject("SELECT units FROM paper_fund_executions WHERE user_id=1",BigDecimal.class));
    }
    @Test @Timeout(180) void managedUpgradePreservesExistingFinancialRows()throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        try(var f=new JournalReportFixture(source,true)){
            ReportingIndexTestSupport.seed(f);var legacy=ReportingIndexTestSupport.rows(f.db);var reports=ReportingIndexTestSupport.reports(f);
            apply(source);verify(f.db);
            var rows=f.db.queryForList("SELECT * FROM paper_fund_executions ORDER BY id");
            apply(source);assertEquals(rows,f.db.queryForList("SELECT * FROM paper_fund_executions ORDER BY id"));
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
}
