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

class SecuredOptionAssignmentSchemaTests {
    static final String MIGRATION="db/migrations/20261207_secured_option_assignments.sql";
    @Test void migrationMatchesFreshAndRuntime()throws Exception{
        String sql=Files.readString(Path.of("src/main/resources/"+MIGRATION)).replace("\r\n","\n").strip();
        for(String p:new String[]{"src/main/resources/db/security-schema.sql","deploy/mysql-init/002-security-schema.sql"})
            assertTrue(Files.readString(Path.of(p)).replace("\r\n","\n").contains(sql));
    }
    @Test void replayAndReconciliationConstraintsPreserveLegacy()throws Exception{
        try(var c=DriverManager.getConnection("jdbc:h2:mem:secured-assignment-schema-"+UUID.randomUUID()+";MODE=MySQL","sa","")){
            var db=new JdbcTemplate(new SingleConnectionDataSource(c,true));
            db.execute("CREATE TABLE legacy_data(id INT PRIMARY KEY)");db.update("INSERT INTO legacy_data VALUES(7)");
            var m=new ResourceDatabasePopulator(new ClassPathResource(MIGRATION));m.populate(c);
            String insert="INSERT INTO paper_secured_option_assignments VALUES(?,?,'COVERED_CALL',5,10,DATE '2026-12-17',DATE '2026-12-17',50,500,25,2,23,0,500,2,15,?,10,0,?,'contract','calendar','execution','fee',?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)";
            db.update(insert,"a",1,"share-a",1,"transfer-a");db.update(insert,"b",2,"share-b",2,"transfer-b");
            assertThrows(DataAccessException.class,()->db.update(insert,"c",1,"share-c",3,"transfer-c"));
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_secured_option_assignments SET shares_delivered=5 WHERE position_id='a'"));
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_secured_option_assignments SET cash_received=499 WHERE position_id='a'"));
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_secured_option_assignments SET cash_released=24 WHERE position_id='a'"));
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_secured_option_assignments SET equity_order_id=2 WHERE position_id='a'"));
            m.populate(c);assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM paper_secured_option_assignments",Integer.class));assertEquals(7,db.queryForObject("SELECT id FROM legacy_data",Integer.class));
        }
    }
}
