package com.example.investsmart.trading;

import com.example.investsmart.repository.*;
import com.example.investsmart.settlement.*;
import java.time.Clock;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;

/** Explicit opt-in saved basket management only; no source, execution bean, scheduler or provider. */
@Configuration(proxyBeanMethods=false)
@ConditionalOnProperty(name="investsmart.paper.baskets.recovery-enabled",havingValue="true")
public class BasketRecoveryConfiguration {
    @Bean BasketOrders recoveryBasketOrders(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting accounting,
            SettlementStatus settlement,PaperPolicy policy,Clock clock){
        return new BasketOrders(users,stocks,db,accounting,settlement,policy,clock,(exchange,key)->Optional.empty(),(exchange,now)->Optional.empty());
    }
}
