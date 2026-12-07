package com.example.investsmart.settlement;

import com.example.investsmart.deployment.MigrationLedger;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.core.io.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.dao.DataAccessException;
import static org.junit.jupiter.api.Assertions.*;

/** Isolated MySQL 8.4 container only; no operator URL, password or retained database. */
@EnabledIfEnvironmentVariable(named="V3_BASKET_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle")
class BasketSchemaMySqlTests {
    static final String FILE="20261207_basket_orders.sql";
    @BeforeEach void start()throws Exception{SettlementJournalMySqlTests.start();}
    @AfterEach void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    void apply(DataSource source)throws Exception{
        try(var c=source.getConnection()){MigrationLedger.run(c,new String[]{"--apply",FILE,"--backup-confirmed","--writes-stopped"});}
    }
    void parent(JdbcTemplate db,String id,long owner,String request){
        db.update("INSERT INTO paper_baskets(id,user_id,request_id,payload_sha256,leg_count,created_at) VALUES(?,?,?,?,2,CURRENT_TIMESTAMP)",id,owner,request,"a".repeat(64));
    }
    void leg(JdbcTemplate db,String id,String parent,long owner,int ordinal,long stock,String listing,String status,String cash,String receipt){
        db.update("""
            INSERT INTO paper_basket_legs(id,basket_id,user_id,leg_number,stock_id,instrument_key,quantity,limit_price,
            fee_rate,fee_cap,policy_version,eligibility_version,contract_version,tick_unit,price_tick,quantity_step,maximum_quantity,
            session_version,session_open,session_close,initial_cash,reserved_cash,status,execution_ticket_id,updated_at)
            VALUES(?,?,?,?,?,?,2,100,0.001,20,'policy',?,?,'PAISE',0.05,1,100,'session',
            '2026-12-07 03:45:00','2026-12-07 10:00:00',200.20,?,?,?,CURRENT_TIMESTAMP)
            """,id,parent,owner,ordinal,stock,listing,"amo-listing-v1:"+"a".repeat(64),"amo-contract-v1:"+"b".repeat(64),new BigDecimal(cash),status,receipt);
    }
    String columns(JdbcTemplate db,String table,String index){
        return String.join(",",db.queryForList("SELECT COLUMN_NAME FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND INDEX_NAME=? ORDER BY SEQ_IN_INDEX",String.class,table,index));
    }
    void verify(JdbcTemplate db){
        parent(db,"basket-a",1,"same-request");parent(db,"basket-b",2,"same-request");
        assertThrows(DataAccessException.class,()->parent(db,"duplicate",1,"same-request"));
        leg(db,"leg-a","basket-a",1,0,10,"NSE_EQ|A","RESERVED","200.20",null);
        assertThrows(DataAccessException.class,()->leg(db,"foreign","basket-a",2,1,11,"NSE_EQ|B","RESERVED","200.20",null));
        assertThrows(DataAccessException.class,()->leg(db,"ordinal","basket-a",1,0,11,"NSE_EQ|B","RESERVED","200.20",null));
        assertThrows(DataAccessException.class,()->leg(db,"stock","basket-a",1,1,10,"NSE_EQ|B","RESERVED","200.20",null));
        assertThrows(DataAccessException.class,()->leg(db,"listing","basket-a",1,1,11,"NSE_EQ|A","RESERVED","200.20",null));
        assertThrows(DataAccessException.class,()->leg(db,"bad-reserve","basket-a",1,1,11,"NSE_EQ|B","RESERVED","200.00",null));
        assertThrows(DataAccessException.class,()->leg(db,"bad-terminal","basket-a",1,1,11,"NSE_EQ|B","CANCELLED","200.20",null));
        assertThrows(DataAccessException.class,()->leg(db,"bad-fill","basket-a",1,1,11,"NSE_EQ|B","FILLED","0.00",null));
        assertThrows(DataAccessException.class,()->leg(db,"foreign-fill","basket-a",1,1,11,"NSE_EQ|B","FILLED","0.00","leg-a"));
        leg(db,"leg-b","basket-a",1,1,11,"NSE_EQ|B","FILLED","0.00","leg-b");
        leg(db,"leg-c","basket-b",2,0,10,"NSE_EQ|A","RESERVED","200.20",null);
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_basket_legs SET price_tick=0.03 WHERE id='leg-a'"));
        assertEquals("user_id,created_at,id",columns(db,"paper_baskets","ix_basket_owner"));
        assertEquals("user_id,basket_id,leg_number",columns(db,"paper_basket_legs","ix_basket_leg_owner"));
        assertEquals("status,session_close,id",columns(db,"paper_basket_legs","ix_basket_leg_expiry"));
        assertEquals(1,db.update("UPDATE paper_basket_legs SET status='CANCELLED',reserved_cash=0 WHERE id='leg-a' AND user_id=1"));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_basket_legs WHERE user_id=2 AND status='RESERVED'",Integer.class));
    }
    @Test @Timeout(180) void managedUpgradePreservesExistingRowsAndReportsAndReplays()throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        try(var f=new JournalReportFixture(source,true)){
            ReportingIndexTestSupport.seed(f);
            var legacy=ReportingIndexTestSupport.rows(f.db);var reports=ReportingIndexTestSupport.reports(f);
            assertEquals(0,f.db.queryForObject("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='paper_baskets'",Integer.class));
            apply(source);verify(f.db);
            var parents=f.db.queryForList("SELECT * FROM paper_baskets ORDER BY id");
            var legs=f.db.queryForList("SELECT * FROM paper_basket_legs ORDER BY id");
            apply(source);
            assertEquals(parents,f.db.queryForList("SELECT * FROM paper_baskets ORDER BY id"));
            assertEquals(legs,f.db.queryForList("SELECT * FROM paper_basket_legs ORDER BY id"));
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
        new ResourceDatabasePopulator(new FileSystemResource("deploy/mysql-init/001-app-schema.sql"),runtime?new ClassPathResource("db/security-schema.sql"):new FileSystemResource("deploy/mysql-init/002-security-schema.sql")).execute(source);
        verify(new JdbcTemplate(source));
    }
    @Test @Timeout(120) void freshSchemaContract()throws Exception{fresh(false);}
    @Test @Timeout(120) void runtimeSchemaContract()throws Exception{fresh(true);}
}
