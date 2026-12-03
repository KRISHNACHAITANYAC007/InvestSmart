package com.example.investsmart.trading;
import com.example.investsmart.market.MarketDataProvider;
import com.example.investsmart.repository.*;
import com.example.investsmart.settlement.*;
import java.time.Clock;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
/** Off by default; merely enabling HTTP never supplies a money/source/worker runtime. */
@Configuration(proxyBeanMethods=false)
@ConditionalOnProperty(name="investsmart.paper.amo.runtime-enabled",havingValue="true")
@EnableConfigurationProperties(AfterMarketSettings.class)
public class AfterMarketConfiguration {
    @Bean ReviewedEquitySessionFiles amoSessions(AfterMarketSettings settings,Clock clock){return ReviewedEquitySessionFiles.load(settings.sessions().stream().map(s->new ReviewedEquitySessionFiles.ReviewedFile(s.exchange(),s.path()==null?null:Path.of(s.path()),s.source(),s.expectedVersion(),s.reviewed())).toList(),clock);}
    @Bean BrokerListingObservationRepository amoObservations(JdbcTemplate db,PlatformTransactionManager transactions){return new BrokerListingObservationRepository(db,transactions);}
    @Bean BrokerAfterMarketListings amoListings(MarketDataProvider provider,Clock clock,BrokerListingObservationRepository observations,AfterMarketSettings settings){return new BrokerAfterMarketListings(provider,clock,observations,settings.verifiedUnits()?settings.tickUnit():BrokerOrderRules.TickUnit.UNVERIFIED);}
    @Bean AfterMarketOrders amoOrders(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting accounting,PaperPolicy policy,Clock clock,ReviewedEquitySessionFiles sessions,BrokerAfterMarketListings listings){return new AfterMarketOrders(users,stocks,db,accounting,policy,clock,sessions,listings);}
    @Bean AfterMarketSubmissionGateway amoSubmissionGateway(AfterMarketOrders orders,StockRepository stocks,BrokerAfterMarketListings listings,AfterMarketSettings settings){return new AfterMarketSubmissionGateway(orders,stocks,instrument->{requireUnits(settings);listings.prepare(instrument);});}
    @Bean AfterMarketExecution amoExecution(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementCalendar calendar,BrokerAfterMarketListings listings,ReviewedEquitySessionFiles sessions,Clock clock,AfterMarketOrders orders){return new AfterMarketExecution(users,db,accounting,calendar,listings,sessions,clock,orders);}
    @Bean AfterMarketWorker amoWorker(JdbcTemplate db,AfterMarketExecution execution,StockRepository stocks,BrokerAfterMarketListings listings,MarketDataProvider provider,Clock clock,AfterMarketSettings settings){var sources=new BrokerAfterMarketExecutionSources(stocks,listings,provider,clock);return new AfterMarketWorker(db,execution,(stock,key)->{requireUnits(settings);return sources.prepare(stock,key);},clock);}
    @Bean AfterMarketJobs amoJobs(AfterMarketWorker worker,@Value("${investsmart.paper.amo.scheduler-enabled:false}")boolean enabled){return new AfterMarketJobs(worker,enabled);}
    private static void requireUnits(AfterMarketSettings settings){if(!settings.verifiedUnits())throw new IllegalStateException("Verified broker contract units unavailable.");}
}
