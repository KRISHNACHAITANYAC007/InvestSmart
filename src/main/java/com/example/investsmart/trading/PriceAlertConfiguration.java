package com.example.investsmart.trading;

import com.example.investsmart.market.MarketDataProvider;
import com.example.investsmart.repository.*;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;

/** Default off. Expiry maintenance is separately gated; no scheduled quote calls. */
@Configuration(proxyBeanMethods=false)
@ConditionalOnProperty(name="investsmart.paper.alerts.runtime-enabled",havingValue="true")
public class PriceAlertConfiguration {
    @Bean PriceAlerts priceAlerts(UserRepository users,StockRepository stocks,JdbcTemplate db,Clock clock){return new PriceAlerts(users,stocks,db,clock);}
    @Bean PriceAlertWorker priceAlertWorker(JdbcTemplate db,PriceAlerts alerts,StockRepository stocks,MarketDataProvider provider,Clock clock){
        return new PriceAlertWorker(db,alerts,new BrokerPriceAlertSources(stocks,provider,clock),clock);
    }
    @Bean @ConditionalOnProperty(name="investsmart.paper.alerts.expiry-scheduler-enabled",havingValue="true")
    PriceAlertExpiryJobs priceAlertExpiryJobs(PriceAlertWorker worker){return new PriceAlertExpiryJobs(worker);}
}
