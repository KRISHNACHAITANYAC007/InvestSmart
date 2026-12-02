package com.example.investsmart.trading;

import com.example.investsmart.market.EquityListingClassification;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

class BrokerListingObservationRepositoryTests {
    com.zaxxer.hikari.HikariDataSource source;JdbcTemplate db;DataSourceTransactionManager transactions;BrokerListingObservationRepository repository;
    static final Path MIGRATION=Path.of("src/main/resources/db/migrations/20261202_amo_listing_observations.sql");
    @BeforeEach void setup()throws Exception{source=new com.zaxxer.hikari.HikariDataSource();source.setJdbcUrl("jdbc:h2:mem:observations-"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");source.setUsername("sa");source.setMaximumPoolSize(4);source.setMinimumIdle(1);db=new JdbcTemplate(source);db.execute(Files.readString(MIGRATION));transactions=new DataSourceTransactionManager(source);repository=new BrokerListingObservationRepository(db,transactions);}
    @AfterEach void close(){try{db.execute("DROP ALL OBJECTS");}finally{source.close();}}
    BrokerListingObservation observation(){return new BrokerListingObservation(new EquityListingClassification("NSE","NSE_EQ|INE009A01021","INE009A01021","NSE_EQ","EQ","NORMAL",1,1,100000,new BigDecimal("5.0"),"a".repeat(64)),"b".repeat(64),Instant.parse("2026-12-02T05:00:00Z"),Instant.parse("2026-12-02T04:59:00Z"),false);}
    @Test void exactVersionRoundTripAndReplayNeverOverwriteFacts(){
        var value=observation();repository.save(value);var saved=repository.find(value.decision().version()).orElseThrow();assertEquals(value.decision(),saved.decision());assertEquals(0,value.classification().rawTickSize().compareTo(saved.classification().rawTickSize()));
        var before=db.queryForList("SELECT * FROM paper_amo_listing_observations");repository.save(value);assertEquals(before,db.queryForList("SELECT * FROM paper_amo_listing_observations"));assertEquals(1,before.size());
    }
    @Test void tamperedFactCannotBeReadOrReplacedByRetry(){
        var value=observation();repository.save(value);db.update("UPDATE paper_amo_listing_observations SET security_type='SME'");
        assertThrows(IllegalStateException.class,()->repository.find(value.decision().version()));assertThrows(IllegalStateException.class,()->repository.save(value));assertEquals("SME",db.queryForObject("SELECT security_type FROM paper_amo_listing_observations",String.class));
    }
    @Test void concurrentDuplicateWritesConvergeAfterSeparateTransactions()throws Exception{
        var value=observation();var gate=new CyclicBarrier(2);var pool=Executors.newFixedThreadPool(2);
        try{Callable<Void> task=()->{gate.await(5,TimeUnit.SECONDS);repository.save(value);return null;};var a=pool.submit(task);var b=pool.submit(task);a.get(10,TimeUnit.SECONDS);b.get(10,TimeUnit.SECONDS);assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_amo_listing_observations",Integer.class));}finally{pool.shutdownNow();}
    }
    @Test void financialTransactionCannotWriteSourceObservations(){
        assertThrows(IllegalStateException.class,()->new TransactionTemplate(transactions).execute(tx->{repository.save(observation());return null;}));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_amo_listing_observations",Integer.class));
    }
    @Test void missingVersionDoesNotCreateRowsAndMalformedSelectorIsRejected(){
        assertTrue(repository.find(observation().decision().version()).isEmpty());assertThrows(IllegalArgumentException.class,()->repository.find("bad"));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_amo_listing_observations",Integer.class));
    }
    @Test void migrationReplayPreservesOtherMoneyAndMatchesBothBaselines()throws Exception{
        repository.save(observation());db.execute("CREATE TABLE retained_money(id INT PRIMARY KEY,amount DECIMAL(19,2))");db.update("INSERT INTO retained_money VALUES(1,123.45)");var before=db.queryForList("SELECT * FROM paper_amo_listing_observations");db.execute(Files.readString(MIGRATION));assertEquals(before,db.queryForList("SELECT * FROM paper_amo_listing_observations"));assertEquals(new BigDecimal("123.45"),db.queryForObject("SELECT amount FROM retained_money",BigDecimal.class));
        String ddl=Files.readString(MIGRATION).replace("\r\n","\n").trim();for(String path:List.of("src/main/resources/db/security-schema.sql","deploy/mysql-init/002-security-schema.sql"))assertTrue(Files.readString(Path.of(path)).replace("\r\n","\n").contains(ddl));
    }
}
