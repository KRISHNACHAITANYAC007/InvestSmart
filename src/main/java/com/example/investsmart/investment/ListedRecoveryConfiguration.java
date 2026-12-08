package com.example.investsmart.investment;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.time.Clock;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;

/** Opt-in recovery/replay only; no provider, cancellation authority or scheduled worker. */
@Configuration(proxyBeanMethods=false)
@ConditionalOnProperty(name="investsmart.paper.listed.recovery-enabled",havingValue="true")
public class ListedRecoveryConfiguration {
    @Bean @ConditionalOnMissingBean(ListedExecutions.class)
    ListedExecutions recoveryListedExecutions(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,Clock clock){
        return new ListedExecutions(users,db,accounting,settlement,clock,(owner,request,now)->Optional.empty());
    }
}
