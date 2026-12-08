package com.example.investsmart.investment;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.time.Clock;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;

/** Optional recovery/replay only. New execution has no reviewed evidence and fails unavailable. */
@Configuration(proxyBeanMethods=false)
@ConditionalOnProperty(name="investsmart.paper.funds.recovery-enabled",havingValue="true")
public class FundRecoveryConfiguration {
    @Bean @ConditionalOnMissingBean(FundExecutions.class)
    FundExecutions recoveryFundExecutions(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,Clock clock){
        return new FundExecutions(users,db,accounting,settlement,clock,(owner,request,now)->Optional.empty());
    }
}
