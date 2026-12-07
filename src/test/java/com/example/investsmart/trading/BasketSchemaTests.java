package com.example.investsmart.trading;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import static org.junit.jupiter.api.Assertions.*;

class BasketSchemaTests {
    private static final String MIGRATION="db/migrations/20261207_basket_orders.sql";
    private void parent(JdbcTemplate db,String id,long owner,String key){
        db.update("INSERT INTO paper_baskets(id,user_id,request_id,payload_sha256,leg_count,created_at) VALUES(?,?,?,?,2,CURRENT_TIMESTAMP)",id,owner,key,"a".repeat(64));
    }
    private void leg(JdbcTemplate db,String id,String parent,long owner,int ordinal,long stock,String listing,String status,String cash,String execution){
        db.update("""
            INSERT INTO paper_basket_legs(id,basket_id,user_id,leg_number,stock_id,instrument_key,quantity,limit_price,
            fee_rate,fee_cap,policy_version,eligibility_version,contract_version,tick_unit,price_tick,quantity_step,maximum_quantity,
            session_version,session_open,session_close,initial_cash,reserved_cash,status,execution_ticket_id,updated_at)
            VALUES(?,?,?,?,?,?,2,100,0.001,20,'policy',?,?,'PAISE',0.05,1,100,'session',
            TIMESTAMP '2026-12-07 03:45:00',TIMESTAMP '2026-12-07 10:00:00',200.20,?,?,?,CURRENT_TIMESTAMP)
            """,id,parent,owner,ordinal,stock,listing,"amo-listing-v1:"+"a".repeat(64),"amo-contract-v1:"+"b".repeat(64),new java.math.BigDecimal(cash),status,execution);
    }
    @Test void managedMigrationMatchesBothBaselines() throws Exception {
        String migration=Files.readString(Path.of("src/main/resources/"+MIGRATION)).replace("\r\n","\n").strip();
        for(String path:new String[]{"src/main/resources/db/security-schema.sql","deploy/mysql-init/002-security-schema.sql"})
            assertTrue(Files.readString(Path.of(path)).replace("\r\n","\n").contains(migration));
    }
    @Test void migrationPreservesExistingDataAndEnforcesOwnedUniqueLegsAndTerminalCash() throws Exception {
        try(var connection=DriverManager.getConnection("jdbc:h2:mem:basket-"+UUID.randomUUID()+";MODE=MySQL","sa","")){
            var source=new SingleConnectionDataSource(connection,true);
            var db=new JdbcTemplate(source);
            db.execute("CREATE TABLE legacy_money(id INT PRIMARY KEY,amount DECIMAL(19,2))");
            db.update("INSERT INTO legacy_money VALUES(1,123.45)");
            var migration=new ResourceDatabasePopulator(new ClassPathResource(MIGRATION));
            migration.populate(connection);
            parent(db,"basket-a",1,"request-one");parent(db,"basket-b",2,"request-one");
            assertThrows(DataAccessException.class,()->parent(db,"duplicate",1,"request-one"));
            leg(db,"leg-a","basket-a",1,0,10,"NSE_EQ|A","RESERVED","200.20",null);
            assertThrows(DataAccessException.class,()->leg(db,"foreign","basket-a",2,1,11,"NSE_EQ|B","RESERVED","200.20",null));
            assertThrows(DataAccessException.class,()->leg(db,"ordinal","basket-a",1,0,11,"NSE_EQ|B","RESERVED","200.20",null));
            assertThrows(DataAccessException.class,()->leg(db,"stock","basket-a",1,1,10,"NSE_EQ|B","RESERVED","200.20",null));
            assertThrows(DataAccessException.class,()->leg(db,"listing","basket-a",1,1,11,"NSE_EQ|A","RESERVED","200.20",null));
            assertThrows(DataAccessException.class,()->leg(db,"underfunded","basket-a",1,1,11,"NSE_EQ|B","RESERVED","200.00",null));
            assertThrows(DataAccessException.class,()->leg(db,"terminal","basket-a",1,1,11,"NSE_EQ|B","CANCELLED","200.20",null));
            assertThrows(DataAccessException.class,()->leg(db,"fake-fill","basket-a",1,1,11,"NSE_EQ|B","FILLED","0.00",null));
            assertThrows(DataAccessException.class,()->leg(db,"wrong-fill","basket-a",1,1,11,"NSE_EQ|B","FILLED","0.00","other"));
            leg(db,"leg-b","basket-a",1,1,11,"NSE_EQ|B","FILLED","0.00","leg-b");
            leg(db,"leg-c","basket-b",2,0,10,"NSE_EQ|A","RESERVED","200.20",null);
            migration.populate(connection);
            assertEquals(3,db.queryForObject("SELECT COUNT(*) FROM paper_basket_legs",Integer.class));
            assertEquals("123.45",db.queryForObject("SELECT amount FROM legacy_money",java.math.BigDecimal.class).toPlainString());
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_basket_legs SET price_tick=0.03 WHERE id='leg-a'"));
            assertEquals(1,db.update("UPDATE paper_basket_legs SET status='CANCELLED',reserved_cash=0 WHERE id='leg-a' AND user_id=1"));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_basket_legs WHERE user_id=2 AND status='RESERVED'",Integer.class));
        }
    }
}
