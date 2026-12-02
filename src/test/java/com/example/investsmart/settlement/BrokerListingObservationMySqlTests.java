package com.example.investsmart.settlement;

import com.example.investsmart.deployment.MigrationLedger;
import com.example.investsmart.market.EquityListingClassification;
import com.example.investsmart.trading.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.core.io.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="V3_AMO_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle")
class BrokerListingObservationMySqlTests {
    static final String FILE="20261202_amo_listing_observations.sql";
    @BeforeEach void start()throws Exception{SettlementJournalMySqlTests.start();}
    @AfterEach void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    BrokerListingObservationRepository repository(DataSource source){return new BrokerListingObservationRepository(new JdbcTemplate(source),new DataSourceTransactionManager(source));}
    BrokerListingObservation value(){return new BrokerListingObservation(new EquityListingClassification("NSE","NSE_EQ|INE009A01021","INE009A01021","NSE_EQ","EQ","NORMAL",1,1,100000,new BigDecimal("5.0"),"a".repeat(64)),"b".repeat(64),Instant.parse("2026-12-02T05:00:00Z"),Instant.parse("2026-12-02T04:59:00Z"),false);}
    void apply(DataSource source)throws Exception{try(var connection=source.getConnection()){MigrationLedger.run(connection,new String[]{"--apply",FILE,"--backup-confirmed","--writes-stopped"});}}
    @Test @Timeout(240) void managedUpgradeConcurrentReplayRestartAndRestorePreserveEvidenceAndMoney()throws Exception{
        var source=SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120));Map<String,Object> money;List<Object> reports;
        var value=value();com.example.investsmart.trading.AfterMarketListingEligibility.Evidence cachedDecision;
        try(var fixture=new JournalReportFixture(source,true)){
            ReportingIndexTestSupport.seed(fixture);money=ReportingIndexTestSupport.rows(fixture.db);reports=ReportingIndexTestSupport.reports(fixture);apply(source);
            var repository=repository(source);var pool=Executors.newFixedThreadPool(2);var gate=new CyclicBarrier(2);
            try{Callable<Void> task=()->{gate.await(5,TimeUnit.SECONDS);repository.save(value);return null;};var a=pool.submit(task);var b=pool.submit(task);a.get(20,TimeUnit.SECONDS);b.get(20,TimeUnit.SECONDS);}finally{pool.shutdownNow();}
            assertEquals(value.decision(),repository.find(value.decision().version()).orElseThrow().decision());apply(source);
            assertEquals(1,fixture.db.queryForObject("SELECT COUNT(*) FROM paper_amo_listing_observations",Integer.class));assertEquals(money,ReportingIndexTestSupport.rows(fixture.db));assertEquals(reports,ReportingIndexTestSupport.reports(fixture));
            var provider=org.mockito.Mockito.mock(com.example.investsmart.market.MarketDataProvider.class);
            org.mockito.Mockito.when(provider.classifyEquity(org.mockito.ArgumentMatchers.any())).thenReturn(Optional.of(value.classification()));
            org.mockito.Mockito.when(provider.suspendedInstruments()).thenReturn(Optional.of(new com.example.investsmart.market.SuspendedInstrumentSnapshot(Set.of(),"b".repeat(64))));
            var cache=new BrokerAfterMarketListings(provider,Clock.fixed(value.classificationAt(),ZoneOffset.UTC),repository);
            var target=new com.example.investsmart.market.MarketInstrument(value.classification().instrumentKey(),"SYNTHETIC","Synthetic fixture","NSE",value.classification().isin());
            cache.prepare(target);cachedDecision=cache.current("NSE",target.getInstrumentKey()).orElseThrow();assertEquals(cachedDecision,repository.find(cachedDecision.version()).orElseThrow().decision());
        }
        byte[] dump=SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),null,"exec","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysqldump","--user=journal_test","--single-transaction","--skip-lock-tables","--no-tablespaces","--set-gtid-purged=OFF",SettlementJournalMySqlTests.DATABASE).getBytes(StandardCharsets.UTF_8);
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);source=SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120));
        assertEquals(value.decision(),repository(source).find(value.decision().version()).orElseThrow().decision());
        assertEquals(cachedDecision,repository(source).find(cachedDecision.version()).orElseThrow().decision());
        // Restore only this uniquely labelled disposable container, never a configured/retained database.
        SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),dump,"exec","--interactive","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysql","--user=journal_test",SettlementJournalMySqlTests.DATABASE);
        apply(source);repository(source).save(value);assertEquals(value.decision(),repository(source).find(value.decision().version()).orElseThrow().decision());
        assertEquals(cachedDecision,repository(source).find(cachedDecision.version()).orElseThrow().decision());
        try(var fixture=new JournalReportFixture(source,false)){assertEquals(money,ReportingIndexTestSupport.rows(fixture.db));assertEquals(reports,ReportingIndexTestSupport.reports(fixture));assertEquals(1,fixture.db.queryForObject("SELECT COUNT(*) FROM investsmart_migrations WHERE version_name=?",Integer.class,FILE));}
    }
    void baseline(boolean runtime)throws Exception{
        var source=SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120));
        new ResourceDatabasePopulator(new FileSystemResource("deploy/mysql-init/001-app-schema.sql"),runtime?new ClassPathResource("db/security-schema.sql"):new FileSystemResource("deploy/mysql-init/002-security-schema.sql")).execute(source);
        var value=value();repository(source).save(value);repository(source).save(value);assertEquals(value.decision(),repository(source).find(value.decision().version()).orElseThrow().decision());
    }
    @Test @Timeout(180) void freshBaselineStoresSameContract()throws Exception{baseline(false);}
    @Test @Timeout(180) void runtimeBaselineStoresSameContract()throws Exception{baseline(true);}
}
