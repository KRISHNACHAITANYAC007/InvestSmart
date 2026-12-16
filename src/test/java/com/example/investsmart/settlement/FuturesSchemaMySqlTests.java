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

@EnabledIfEnvironmentVariable(named="V3_FUTURES_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle")
class FuturesSchemaMySqlTests {
    static final String[] FILES={"20261207_futures_positions.sql","20261207_futures_marks.sql","20261207_futures_terminal_closures.sql","20261208_futures_decision_provenance.sql","20261208_futures_event_review_marker.sql","20261216_local_futures_limits.sql"};
    @BeforeEach void start()throws Exception{SettlementJournalMySqlTests.start();}
    @AfterEach void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    void apply(DataSource source)throws Exception{
        try(var c=source.getConnection()){
            for(String file:FILES)MigrationLedger.run(c,new String[]{"--apply",file,"--backup-confirmed","--writes-stopped"});
        }
    }
    void position(JdbcTemplate db,String id,long owner){
        db.update("INSERT INTO paper_futures_positions VALUES(?,?,'same','NSE_FO|12345','LONG',10,5,'2026-12-17','2026-12-07','2026-12-07',100,100,0.05,600,600,2,'contract','session','margin','2026-12-07 05:00:00.123456','2026-12-07 05:00:00.123456','2026-12-07 05:00:00.123456','OPEN')",id,owner);
    }
    void mark(JdbcTemplate db,String id,long owner){
        db.update("INSERT INTO paper_futures_marks(position_id,user_id,mark_date,previous_price,mark_price,variation,margin_before,margin_spent,uncovered_loss,margin_added,margin_released,margin_after,required_margin,mark_fee,final_settlement,position_status,calendar_version,mark_version,margin_version,published_at,applied_at) VALUES(?,?,'2026-12-07',100,110,100,600,0,0,0,0,600,600,0,FALSE,'OPEN','calendar','mark','margin','2026-12-07 10:01:00.123456','2026-12-07 10:02:00.123456')",id,owner);
    }
    void close(JdbcTemplate db,String id,long owner){
        db.update("INSERT INTO paper_futures_closures(position_id,user_id,close_date,previous_price,close_price,variation,margin_before,margin_spent,uncovered_loss,margin_released,close_fee,calendar_version,execution_version,executed_at,published_at,applied_at) VALUES(?,?,'2026-12-07',100,110,100,600,0,0,600,3,'calendar','execution','2026-12-07 05:45:00.123456','2026-12-07 05:46:00.123456','2026-12-07 05:47:00.123456')",id,owner);
    }
    String columns(JdbcTemplate db,String table,String index){
        return String.join(",",db.queryForList("SELECT COLUMN_NAME FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND INDEX_NAME=? ORDER BY SEQ_IN_INDEX",String.class,table,index));
    }
    void verify(JdbcTemplate db){
        position(db,"a",1);position(db,"b",2);
        assertThrows(DataAccessException.class,()->position(db,"c",1));
        assertThrows(DataAccessException.class,()->mark(db,"a",2));
        mark(db,"a",1);
        assertThrows(DataAccessException.class,()->mark(db,"a",1));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_futures_positions SET units=11 WHERE id='a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_futures_positions SET status='SETTLED' WHERE id='a'"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_futures_marks SET margin_after=601 WHERE position_id='a'"));
        assertThrows(DataAccessException.class,()->db.update("DELETE FROM paper_futures_positions WHERE id='a'"));
        assertThrows(DataAccessException.class,()->close(db,"b",1));close(db,"b",2);
        assertThrows(DataAccessException.class,()->close(db,"b",2));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_futures_closures SET margin_released=601 WHERE position_id='b'"));
        // Existing rows have no fabricated review; a decision cannot bind another owner or duplicate a session.
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_decisions WHERE position_id IN ('a','b')",Integer.class));
        String decision="INSERT INTO paper_futures_decisions VALUES(?,?,'2026-12-07',?,'review','2026-12-07 10:01:30','2026-12-07 10:01:00','2026-12-07 10:02:00','synthetic',?)";
        assertThrows(DataAccessException.class,()->db.update(decision,"a",2,"MARK","a".repeat(64)));
        db.update(decision,"a",1,"MARK","a".repeat(64));
        assertThrows(DataAccessException.class,()->db.update(decision,"a",1,"CLOSE","a".repeat(64)));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_futures_decisions SET reviewed_at=applied_at+INTERVAL 1 SECOND WHERE position_id='a'"));
        db.update(decision,"b",2,"CLOSE","b".repeat(64));
        db.update("DELETE FROM paper_futures_positions WHERE id='b'");
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_decisions WHERE position_id='b'",Integer.class));
        assertEquals("user_id,opened_at,id",columns(db,"paper_futures_positions","ix_futures_owner"));
        assertEquals("status,last_mark_date,id",columns(db,"paper_futures_positions","ix_futures_due"));
        assertEquals("user_id,mark_date,position_id",columns(db,"paper_futures_marks","ix_futures_mark_owner"));
        assertEquals(123456000,db.queryForObject("SELECT applied_at FROM paper_futures_marks WHERE position_id='a'",java.sql.Timestamp.class).getNanos());
        String intent="INSERT INTO paper_local_futures_limits(request_id,user_id,contract_key,side_code,units,lot_size,limit_price,session_date,expiry_date,created_at,expires_at,status) VALUES(?,?,'NSE_FO|12345','LONG',10,5,100,'2026-12-07','2026-12-17','2026-12-07 05:00:00','2026-12-07 10:00:00','PENDING')";
        db.update(intent,"limit-schema",1);db.update(intent,"limit-schema",2);
        assertThrows(DataAccessException.class,()->db.update(intent,"limit-schema",1));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_local_futures_limits SET status='FILLED',ended_at='2026-12-07 05:10:00' WHERE user_id=1"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_local_futures_limits SET status='FILLED',position_id='a',ended_at='2026-12-07 05:10:00' WHERE user_id=2"));
        assertThrows(DataAccessException.class,()->db.update("UPDATE paper_local_futures_limits SET status='EXPIRED',ended_at='2026-12-07 05:10:00' WHERE user_id=1"));
        db.update("UPDATE paper_local_futures_limits SET status='FILLED',position_id='a',ended_at='2026-12-07 05:10:00' WHERE user_id=1");
        db.update("UPDATE paper_local_futures_limits SET status='EXPIRED',ended_at='2026-12-07 10:00:00' WHERE user_id=2");
        assertEquals("user_id,created_at,request_id",columns(db,"paper_local_futures_limits","ix_local_future_limit_owner"));
    }
    @Test @Timeout(180) void managedUpgradePreservesFinancialRowsAndReplays()throws Exception{
        var source=SettlementJournalMySqlTests.readySource();
        try(var f=new JournalReportFixture(source,true)){
            ReportingIndexTestSupport.seed(f);var legacy=ReportingIndexTestSupport.rows(f.db);var reports=ReportingIndexTestSupport.reports(f);
            assertEquals(0,f.db.queryForObject("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN ('paper_futures_positions','paper_futures_marks','paper_futures_closures')",Integer.class));
            // Apply the original migrations and commit real pre-provenance lifecycle rows first.
            try(var c=source.getConnection()){
                for(int i=0;i<3;i++)MigrationLedger.run(c,new String[]{"--apply",FILES[i],"--backup-confirmed","--writes-stopped"});
            }
            position(f.db,"legacy-mark",3);mark(f.db,"legacy-mark",3);
            position(f.db,"legacy-close",4);close(f.db,"legacy-close",4);
            var oldPositions=f.db.queryForList("SELECT * FROM paper_futures_positions ORDER BY id");
            var oldMarks=f.db.queryForList("SELECT * FROM paper_futures_marks ORDER BY position_id");
            var oldClosures=f.db.queryForList("SELECT * FROM paper_futures_closures ORDER BY position_id");
            // Upgrade a database with both legacy history and an already persisted review.
            try(var c=source.getConnection()){
                MigrationLedger.run(c,new String[]{"--apply",FILES[3],"--backup-confirmed","--writes-stopped"});
            }
            f.db.update("INSERT INTO paper_futures_decisions VALUES('legacy-mark',3,'2026-12-07','MARK','review','2026-12-07 10:01:30','2026-12-07 10:01:00','2026-12-07 10:02:00','synthetic',?)","c".repeat(64));
            apply(source);
            assertEquals("c".repeat(64),f.db.queryForObject("SELECT decision_sha256 FROM paper_futures_marks WHERE position_id='legacy-mark'",String.class));
            assertNull(f.db.queryForObject("SELECT decision_sha256 FROM paper_futures_closures WHERE position_id='legacy-close'",String.class));
            assertEquals(oldPositions,f.db.queryForList("SELECT * FROM paper_futures_positions ORDER BY id"));
            assertEquals(oldMarks,f.db.queryForList("SELECT position_id,user_id,mark_date,previous_price,mark_price,variation,margin_before,margin_spent,uncovered_loss,margin_added,margin_released,margin_after,required_margin,mark_fee,final_settlement,position_status,calendar_version,mark_version,margin_version,published_at,applied_at FROM paper_futures_marks ORDER BY position_id"));
            assertEquals(oldClosures,f.db.queryForList("SELECT position_id,user_id,close_date,previous_price,close_price,variation,margin_before,margin_spent,uncovered_loss,margin_released,close_fee,calendar_version,execution_version,executed_at,published_at,applied_at FROM paper_futures_closures ORDER BY position_id"));
            assertEquals(1,f.db.queryForObject("SELECT COUNT(*) FROM paper_futures_decisions",Integer.class));
            verify(f.db);
            var positions=f.db.queryForList("SELECT * FROM paper_futures_positions ORDER BY id");
            var marks=f.db.queryForList("SELECT * FROM paper_futures_marks ORDER BY position_id,mark_date");
            var closures=f.db.queryForList("SELECT * FROM paper_futures_closures ORDER BY position_id");
            var decisions=f.db.queryForList("SELECT * FROM paper_futures_decisions ORDER BY position_id,session_date");
            var limits=f.db.queryForList("SELECT * FROM paper_local_futures_limits ORDER BY user_id,request_id");
            apply(source);assertEquals(limits,f.db.queryForList("SELECT * FROM paper_local_futures_limits ORDER BY user_id,request_id"));assertEquals(decisions,f.db.queryForList("SELECT * FROM paper_futures_decisions ORDER BY position_id,session_date"));assertEquals(positions,f.db.queryForList("SELECT * FROM paper_futures_positions ORDER BY id"));assertEquals(marks,f.db.queryForList("SELECT * FROM paper_futures_marks ORDER BY position_id,mark_date"));
            assertEquals(closures,f.db.queryForList("SELECT * FROM paper_futures_closures ORDER BY position_id"));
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
