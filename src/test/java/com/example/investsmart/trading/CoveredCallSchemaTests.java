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

class CoveredCallSchemaTests {
    static final String MIGRATION="db/migrations/20261207_covered_call_openings.sql";
    @Test void migrationMatchesFreshAndRuntime()throws Exception{
        String sql=Files.readString(Path.of("src/main/resources/"+MIGRATION)).replace("\r\n","\n").strip();
        for(String p:new String[]{"src/main/resources/db/security-schema.sql","deploy/mysql-init/002-security-schema.sql"})
            assertTrue(Files.readString(Path.of(p)).replace("\r\n","\n").contains(sql));
    }
    @Test void replayAndCoverageConstraintsPreserveLegacy()throws Exception{
        try(var c=DriverManager.getConnection("jdbc:h2:mem:covered-call-schema-"+UUID.randomUUID()+";MODE=MySQL","sa","")){
            var db=new JdbcTemplate(new SingleConnectionDataSource(c,true));
            db.execute("CREATE TABLE legacy_data(id INT PRIMARY KEY)");db.update("INSERT INTO legacy_data VALUES(7)");
            var m=new ResourceDatabasePopulator(new ClassPathResource(MIGRATION));m.populate(c);
            String insert="INSERT INTO paper_covered_call_openings VALUES(?,?,?,'NSE_FO|12345','NSE_EQ|INE123',5,?,10,10,5,100,DATE '2026-12-17',DATE '2026-12-07',50,2,0.05,600,3,'contract','session','collateral','execution','calendar',TIMESTAMP '2026-12-07 05:00:00',TIMESTAMP '2026-12-07 05:00:00')";
            db.update(insert,"a",1,"same","share-a");db.update(insert,"b",2,"same","share-b");
            assertThrows(DataAccessException.class,()->db.update(insert,"c",1,"same","share-c"));
            assertThrows(DataAccessException.class,()->db.update(insert,"d",1,"different-request-same-execution","share-d"));
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_covered_call_openings SET collateral_cash=-1 WHERE id='a'"));
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_covered_call_openings SET units=11 WHERE id='a'"));
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_covered_call_openings SET collateral_units=5 WHERE id='a'"));
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_covered_call_openings SET share_collateral_id='share-b' WHERE id='a'"));
            m.populate(c);assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM paper_covered_call_openings",Integer.class));assertEquals(7,db.queryForObject("SELECT id FROM legacy_data",Integer.class));
        }
    }
}
