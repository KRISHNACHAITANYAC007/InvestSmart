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

class FuturesSchemaTests {
    static final String MIGRATION="db/migrations/20261207_futures_positions.sql";
    @Test void migrationMatchesFreshAndRuntime()throws Exception{
        for(String migration:new String[]{MIGRATION,"db/migrations/20261208_futures_decision_provenance.sql"}){
        String sql=Files.readString(Path.of("src/main/resources/"+migration)).replace("\r\n","\n").strip();
        for(String p:new String[]{"src/main/resources/db/security-schema.sql","deploy/mysql-init/002-security-schema.sql"})
            assertTrue(Files.readString(Path.of(p)).replace("\r\n","\n").contains(sql));
        }
    }
    @Test void ownerRequestAndMarginConstraintsPreserveLegacy()throws Exception{
        try(var c=DriverManager.getConnection("jdbc:h2:mem:futures-schema-"+UUID.randomUUID()+";MODE=MySQL","sa","")){
            var db=new JdbcTemplate(new SingleConnectionDataSource(c,true));
            db.execute("CREATE TABLE legacy_data(id INT PRIMARY KEY)");db.update("INSERT INTO legacy_data VALUES(7)");
            var m=new ResourceDatabasePopulator(new ClassPathResource(MIGRATION));m.populate(c);
            String insert="INSERT INTO paper_futures_positions VALUES(?,?,?,'NSE_FO|12345','LONG',10,5,DATE '2026-12-17',DATE '2026-12-07',DATE '2026-12-07',100,100,0.05,600,600,2,'contract','session','margin',TIMESTAMP '2026-12-07 05:00:00',TIMESTAMP '2026-12-07 05:00:00',TIMESTAMP '2026-12-07 05:00:00','OPEN')";
            db.update(insert,"a",1,"same");db.update(insert,"b",2,"same");
            assertThrows(DataAccessException.class,()->db.update(insert,"c",1,"same"));
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_futures_positions SET units=11 WHERE id='a'"));
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_futures_positions SET reserved_margin=-1 WHERE id='a'"));
            assertThrows(DataAccessException.class,()->db.update("UPDATE paper_futures_positions SET status='SETTLED' WHERE id='a'"));
            m.populate(c);assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM paper_futures_positions",Integer.class));assertEquals(7,db.queryForObject("SELECT id FROM legacy_data",Integer.class));
        }
    }
}
