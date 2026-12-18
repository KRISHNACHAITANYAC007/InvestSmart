package com.example.investsmart.investment;

import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.time.Clock;

@Configuration
public class InvestmentConfiguration {
    @Configuration
    @Profile("!sec03-acceptance")
    @EnableScheduling
    static class ScheduledRuntime {}
    @Bean public Clock investmentClock() { return Clock.systemUTC(); }
}
