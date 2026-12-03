package com.example.investsmart.trading;
import com.example.investsmart.market.*;
import com.example.investsmart.repository.StockRepository;
import java.time.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
/** Source adapter only; no runtime bean and no remote call under financial locks. */
public final class BrokerAfterMarketExecutionSources implements AfterMarketWorker.Sources {
    private final StockRepository stocks;private final BrokerAfterMarketListings listings;private final MarketDataProvider provider;private final Clock clock;
    public BrokerAfterMarketExecutionSources(StockRepository stocks,BrokerAfterMarketListings listings,MarketDataProvider provider,Clock clock){this.stocks=stocks;this.listings=listings;this.provider=provider;this.clock=clock;}
    public AfterMarketExecution.Evidence prepare(long stockId,String key){
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("AMO execution source fetch must run outside a transaction.");
        var stock=stocks.findById(stockId).orElseThrow(()->new IllegalStateException("AMO listing unavailable."));
        if(key==null||!key.equals(stock.getInstrumentKey()))throw new IllegalStateException("AMO listing changed.");
        var instrument=new MarketInstrument(key,stock.getSymbol(),stock.getCompanyName(),stock.getExchange(),stock.getIsin());listings.prepare(instrument);
        String status=provider.getExchangeStatus(stock.getExchange());Instant observed=clock.instant();
        var live="NORMAL_OPEN".equals(status)?AfterMarketDispatchPolicy.LiveSession.OPEN:"CLOSED".equals(status)?AfterMarketDispatchPolicy.LiveSession.CLOSED:AfterMarketDispatchPolicy.LiveSession.UNKNOWN;
        if(live!=AfterMarketDispatchPolicy.LiveSession.OPEN)return new AfterMarketExecution.Evidence(stock.getExchange(),key,live,observed,null,null);
        var quote=provider.getQuote(instrument);
        if(quote==null||!key.equals(quote.getInstrumentKey())||!stock.getExchange().equals(quote.getExchange()))throw new IllegalStateException("AMO quote identity unavailable.");
        return new AfterMarketExecution.Evidence(quote.getExchange(),quote.getInstrumentKey(),live,observed,quote.getCurrentPrice(),quote.getLastUpdated()==null?null:quote.getLastUpdated().atZone(ZoneId.of("Asia/Kolkata")).toInstant());
    }
}
