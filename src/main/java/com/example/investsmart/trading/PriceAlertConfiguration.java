package com.example.investsmart.trading;

import com.example.investsmart.market.MarketDataProvider;
import com.example.investsmart.repository.*;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;

/** Default off. No scheduler or provider call is registered by this configuration. */
@Configuration(proxyBeanMethods=false)
@ConditionalOnProperty(name="investsmart.paper.alerts.runtime-enabled",havingValue="true")
public class PriceAlertConfiguration {
    @Bean PriceAlerts priceAlerts(UserRepository users,StockRepository stocks,JdbcTemplate db,Clock clock){return new PriceAlerts(users,stocks,db,clock);}
    @Bean PriceAlertWorker priceAlertWorker(JdbcTemplate db,PriceAlerts alerts,StockRepository stocks,MarketDataProvider provider,Clock clock){
        return new PriceAlertWorker(db,alerts,new BrokerPriceAlertSources(stocks,provider,clock),clock);
    }
}
