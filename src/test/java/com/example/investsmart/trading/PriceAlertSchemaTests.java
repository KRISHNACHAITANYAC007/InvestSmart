package com.example.investsmart.trading;

import java.nio.file.*;
import java.sql.DriverManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import static org.junit.jupiter.api.Assertions.*;

class PriceAlertSchemaTests {
    private static final String MIGRATION="db/migrations/20261207_price_alerts.sql";
    private void alert(JdbcTemplate db,String id,long uid,String key,String state,String accepted){
        db.update("INSERT INTO paper_price_alerts(id,user_id,request_id,stock_id,instrument_key,condition_code,threshold,created_at,expires_at,state,revision,last_accepted_at,updated_at) VALUES(?,?,?,1,'NSE_EQ|SYNTHETIC','AT_OR_ABOVE',100,TIMESTAMP '2026-12-07 05:00:00',TIMESTAMP '2026-12-08 05:00:00',?,1,?,TIMESTAMP '2026-12-07 05:00:01')",
                id,uid,key,state,accepted==null?null:java.sql.Timestamp.valueOf(accepted));
    }
    private void history(JdbcTemplate db,String id,long uid){
        db.update("INSERT INTO paper_price_alert_history VALUES(?,?,1,100,TIMESTAMP '2026-12-07 05:00:01',TIMESTAMP '2026-12-07 05:00:01')",id,uid);
    }
    @Test void managedMigrationMatchesBothBaselines() throws Exception{
        String sql=Files.readString(Path.of("src/main/resources/"+MIGRATION)).replace("\r\n","\n").strip();
        for(String p:new String[]{"src/main/resources/db/security-schema.sql","deploy/mysql-init/002-security-schema.sql"})
            assertTrue(Files.readString(Path.of(p)).replace("\r\n","\n").contains(sql));
    }
    @Test void migrationPreservesLegacyDataAndConstrainsOwnedUniqueHistory() throws Exception{
        try(var connection=DriverManager.getConnection("jdbc:h2:mem:alert-schema-"+UUID.randomUUID()+";MODE=MySQL","sa","")){
            var db=new JdbcTemplate(new SingleConnectionDataSource(connection,true));
            db.execute("CREATE TABLE legacy_data(id INT PRIMARY KEY)");db.update("INSERT INTO legacy_data VALUES(7)");
            var migration=new ResourceDatabasePopulator(new ClassPathResource(MIGRATION));migration.populate(connection);
            alert(db,"a",1,"same","TRIGGERED","2026-12-07 05:00:01");
            alert(db,"b",2,"same","ACTIVE",null);
            assertThrows(DataAccessException.class,()->alert(db,"c",1,"same","ACTIVE",null));
            assertThrows(DataAccessException.class,()->alert(db,"d",1,"different","TRIGGERED",null));
            assertThrows(DataAccessException.class,()->history(db,"a",2));
            history(db,"a",1);assertThrows(DataAccessException.class,()->history(db,"a",1));
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_price_alerts SET threshold=0 WHERE id='b'"));
            assertThrows(DataAccessException.class,()->db.update("DELETE FROM paper_price_alerts WHERE id='a'"));
            migration.populate(connection);
            assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM paper_price_alerts",Integer.class));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_price_alert_history",Integer.class));
            assertEquals(7,db.queryForObject("SELECT id FROM legacy_data",Integer.class));
        }
    }
}
