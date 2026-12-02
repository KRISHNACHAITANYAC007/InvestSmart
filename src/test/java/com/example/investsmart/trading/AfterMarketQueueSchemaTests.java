package com.example.investsmart.trading;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class AfterMarketQueueSchemaTests {
    final java.util.List<SingleConnectionDataSource> sources=new java.util.ArrayList<>();
    @org.junit.jupiter.api.AfterEach void close(){sources.forEach(SingleConnectionDataSource::destroy);}
    String ddl() throws Exception {return Files.readString(Path.of("src/main/resources/db/migrations/20261129_amo_queue.sql")).trim();}
    JdbcTemplate db() throws Exception {
        var source=new SingleConnectionDataSource("jdbc:h2:mem:amo-"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1","sa","",true);
        sources.add(source);var db=new JdbcTemplate(source);
        db.execute(ddl());return db;
    }
    void insert(JdbcTemplate db,String id,long owner,String key,String status,String cash,String execution) {
        db.update("INSERT INTO paper_amo_queue(id,user_id,request_id,payload_sha256,stock_id,instrument_key,quantity,limit_price,fee_rate,fee_cap,policy_version,session_version,session_open,session_close,reserved_cash,status,execution_ticket_id,created_at,updated_at) VALUES(?,?,?, ?,1,'SYNTHETIC',1,100,0.001,20,'policy-v1','synthetic-session',TIMESTAMP '2026-11-30 03:45:00',TIMESTAMP '2026-11-30 09:45:00',?,?,?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)",id,owner,key,"a".repeat(64),cash,status,execution);
    }
    @Test void newTableMatchesBothShippingBaselines() throws Exception {
        // The original migration stays immutable; fresh schemas also include the forward expiry index.
        String expected=ddl().replace("INDEX ix_amo_owner(user_id,created_at,id)","INDEX ix_amo_owner(user_id,created_at,id),\n INDEX ix_amo_expiry(status,session_close,id)");
        expected=expected.replace("policy_version VARCHAR(120) NOT NULL,","policy_version VARCHAR(120) NOT NULL,eligibility_version VARCHAR(120) NULL,");
        expected=expected.replace("eligibility_version VARCHAR(120) NULL,","eligibility_version VARCHAR(120) NULL,contract_version VARCHAR(80) NULL,tick_unit VARCHAR(8) NULL,price_tick DECIMAL(19,2) NULL,quantity_step INT NULL,maximum_quantity INT NULL,");
        String contract=Files.readString(Path.of("src/main/resources/db/migrations/20261202_amo_contract_terms.sql"));
        String check=contract.substring(contract.indexOf("CONSTRAINT ck_amo_contract"),contract.lastIndexOf(';'));
        expected=expected.replace("INDEX ix_amo_dispatch",check+",\n INDEX ix_amo_dispatch");
        for(String path:new String[]{"src/main/resources/db/security-schema.sql","deploy/mysql-init/002-security-schema.sql"}) {
            var baseline=Files.readString(Path.of(path)).replace("\r\n","\n");
            assertTrue(baseline.contains(expected.replace("\r\n","\n")));
        }
    }
    @Test void contractUpgradePreservesUnknownRowsAndRejectsPartialTerms()throws Exception{
        var db=db();insert(db,"old",1,"old-request","QUEUED","101.00",null);
        db.execute(Files.readString(Path.of("src/main/resources/db/migrations/20261130_amo_listing_eligibility.sql")));
        var before=db.queryForMap("SELECT * FROM paper_amo_queue WHERE id='old'");
        // H2 lacks MySQL's multi-clause ALTER syntax. Actual unchanged SQL is exercised on MySQL.
        var clauses=Files.readAllLines(Path.of("src/main/resources/db/migrations/20261202_amo_contract_terms.sql")).stream().filter(line->line.startsWith(" ADD ")).toList();assertEquals(6,clauses.size());
        for(String line:clauses){String clause=line.strip();db.execute("ALTER TABLE paper_amo_queue "+clause.substring(0,clause.length()-1));}
        var after=db.queryForMap("SELECT * FROM paper_amo_queue WHERE id='old'");for(String key:java.util.List.of("CONTRACT_VERSION","TICK_UNIT","PRICE_TICK","QUANTITY_STEP","MAXIMUM_QUANTITY")){assertTrue(after.containsKey(key));assertNull(after.remove(key));}assertEquals(before,after);
        assertThrows(org.springframework.dao.DataAccessException.class,()->db.update("UPDATE paper_amo_queue SET tick_unit='PAISE' WHERE id='old'"));
        db.update("UPDATE paper_amo_queue SET eligibility_version=?,contract_version=?,tick_unit='PAISE',price_tick=0.05,quantity_step=1,maximum_quantity=10 WHERE id='old'","amo-listing-v1:"+"a".repeat(64),"amo-contract-v1:"+"b".repeat(64));
        assertThrows(org.springframework.dao.DataAccessException.class,()->db.update("UPDATE paper_amo_queue SET maximum_quantity=0 WHERE id='old'"));
    }
    @Test void forwardEligibilityMigrationPreservesExistingUnknownRows()throws Exception{
        var db=db();insert(db,"old",1,"old-request","QUEUED","101.00",null);
        var before=db.queryForMap("SELECT * FROM paper_amo_queue WHERE id='old'");
        db.execute(Files.readString(Path.of("src/main/resources/db/migrations/20261130_amo_listing_eligibility.sql")));
        var after=db.queryForMap("SELECT * FROM paper_amo_queue WHERE id='old'");assertTrue(after.containsKey("ELIGIBILITY_VERSION"));assertNull(after.remove("ELIGIBILITY_VERSION"));assertEquals(before,after);
    }
    @Test void replayPreservesQueuedAndUnrelatedSyntheticMoneyRecords() throws Exception {
        var db=db();db.execute("CREATE TABLE legacy_money(id INT PRIMARY KEY,amount DECIMAL(19,2))");
        db.update("INSERT INTO legacy_money VALUES(1,123.45)");insert(db,"one",1,"request-one","QUEUED","101.00",null);
        db.execute(ddl());assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_amo_queue",Integer.class));
        assertEquals("123.45",db.queryForObject("SELECT amount FROM legacy_money",java.math.BigDecimal.class).toPlainString());
    }
    @Test void requestIdsAreUniquePerOwnerAndExecutionReferencesCannotDuplicate() throws Exception {
        var db=db();insert(db,"one",1,"same-key","QUEUED","101.00",null);
        assertThrows(org.springframework.dao.DataAccessException.class,()->insert(db,"two",1,"same-key","QUEUED","101.00",null));
        insert(db,"three",2,"same-key","QUEUED","101.00",null);
        insert(db,"four",1,"filled-one","FILLED","0.00","execution-one");
        assertThrows(org.springframework.dao.DataAccessException.class,()->insert(db,"five",2,"filled-two","FILLED","0.00","execution-one"));
    }
    @Test void invalidTerminalReservationsAndFalseFillStatesAreRejected() throws Exception {
        var db=db();
        assertThrows(org.springframework.dao.DataAccessException.class,()->insert(db,"one",1,"one","CANCELLED","101.00",null));
        assertThrows(org.springframework.dao.DataAccessException.class,()->insert(db,"two",1,"two","QUEUED","0.00",null));
        assertThrows(org.springframework.dao.DataAccessException.class,()->insert(db,"three",1,"three","FILLED","0.00",null));
        insert(db,"four",1,"four","CANCELLED","0.00",null);
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_amo_queue",Integer.class));
    }
}
