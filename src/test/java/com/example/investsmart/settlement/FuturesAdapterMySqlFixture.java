package com.example.investsmart.settlement;

import java.time.Duration;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Test-only facade over the repository's existing disposable, loopback-only MySQL harness.
 * Never consumes owner datasource settings, credentials, or container names.
 */
public final class FuturesAdapterMySqlFixture {
    private FuturesAdapterMySqlFixture(){}
    public static DriverManagerDataSource start()throws Exception{
        SettlementJournalMySqlTests.startStable();
        return SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120));
    }
    public static void cleanup()throws Exception{
        SettlementJournalMySqlTests.cleanup();
    }
}
