package com.example.investsmart.trading;

import com.example.investsmart.market.*;
import com.example.investsmart.repository.StockRepository;
import java.time.Clock;
import java.util.Objects;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Source capability only. No automatic polling, public endpoint or runtime activation. */
public final class BrokerPriceAlertSources implements PriceAlertWorker.Sources {
    private final StockRepository stocks;private final MarketDataProvider provider;private final Clock clock;
    public BrokerPriceAlertSources(StockRepository stocks,MarketDataProvider provider,Clock clock){
        this.stocks=Objects.requireNonNull(stocks);this.provider=Objects.requireNonNull(provider);this.clock=Objects.requireNonNull(clock);
    }
    @Override public PriceAlertPolicy.Observation prepare(long stockId,String key){
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("Alert quote fetch must run outside a transaction.");
        var stock=stocks.findById(stockId).orElse(null);
        if(stock==null||!EquityLastTrade.validListing(stock.getExchange(),key)||!key.equals(stock.getInstrumentKey()))return null;
        var instrument=new MarketInstrument(key,stock.getSymbol(),stock.getCompanyName(),stock.getExchange(),stock.getIsin());
        var trade=provider.verifiedEquityLastTrade(instrument).orElse(null);var now=clock.instant();
        if(trade==null||!key.equals(trade.instrumentKey())||!stock.getExchange().equals(trade.exchange())||
            trade.observedAt().isAfter(now)||trade.observedAt().isBefore(now.minusSeconds(60)))return null;
        return new PriceAlertPolicy.Observation(key,trade.price(),trade.observedAt());
    }
}
