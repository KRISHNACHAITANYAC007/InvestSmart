package com.example.investsmart.investment;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.time.Clock;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

/** Explicit opt-in, no worker, NAV provider, execution source or scheduler registration. */
@Configuration(proxyBeanMethods=false)
@ConditionalOnProperty(name="investsmart.paper.sips.recovery-enabled",havingValue="true")
public class SipRecoveryConfiguration {
    @Bean SipSchedules recoverySipSchedules(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,
            SettlementStatus settlement,Clock clock,PlatformTransactionManager tx){
        var readOnlyFunds=new FundExecutions(users,db,accounting,settlement,clock,(owner,request,now)->Optional.empty());
        return new SipSchedules(users,db,readOnlyFunds,clock,(schedule,now)->Optional.empty(),tx);
    }
}
