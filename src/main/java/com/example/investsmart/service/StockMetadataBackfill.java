package com.example.investsmart.service;

import com.example.investsmart.repository.StockRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Idempotently fills metadata from existing keys without replacing any stock or account records. */
@org.springframework.context.annotation.Profile("!sec03-acceptance")
@Component
public class StockMetadataBackfill {
    private final StockRepository stocks;
    private final com.example.investsmart.investment.ListedIdentityBoundary identity;
    public StockMetadataBackfill(StockRepository stocks,com.example.investsmart.investment.ListedIdentityBoundary identity) {
        this.stocks = stocks; this.identity = identity;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void backfill() {
        identity.lockCatalog();
        stocks.findAll().forEach(stock -> {
            String key = stock.getInstrumentKey();
            if (key != null && key.startsWith("NSE_EQ|")) {
                // Never silently normalize a contradictory explicit identity.
                // A legacy numeric key is not evidence of an ISIN.
                if ("NSE".equals(stock.getExchange()) &&
                    key.matches("NSE_EQ\\|IN[A-Z0-9]{10}") &&
                    key.substring(7).equals(stock.getIsin())) {
                    stock.setExchange("NSE"); stock.setIsin(key.substring(7));
                }
            } else if (key != null && key.startsWith("BSE_EQ|") && "BSE".equals(stock.getExchange())) {
                stock.setExchange("BSE");
            }
        });
    }
}
