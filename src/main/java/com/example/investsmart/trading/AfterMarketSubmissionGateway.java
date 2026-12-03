package com.example.investsmart.trading;

import com.example.investsmart.market.MarketInstrument;
import com.example.investsmart.repository.StockRepository;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

/** Source preparation outside money transactions; final authorization remains in AfterMarketOrders.
 * Unregistered until a complete reviewed runtime is supplied. No account identity from request data. */
public final class AfterMarketSubmissionGateway {
    @FunctionalInterface public interface Preparation { void prepare(MarketInstrument instrument); }
    private final AfterMarketOrders orders;private final StockRepository stocks;private final Preparation preparation;
    public AfterMarketSubmissionGateway(AfterMarketOrders orders,StockRepository stocks,Preparation preparation){
        this.orders=Objects.requireNonNull(orders);this.stocks=Objects.requireNonNull(stocks);this.preparation=Objects.requireNonNull(preparation);
    }
    public AfterMarketOrders.View submit(String email,AfterMarketSubmission request){
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("After-market source preparation must run outside a transaction.");
        if(orders.replay(email,request).isPresent())return orders.submit(email,request);
        var stock=stocks.findById(request.stockId()).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Listing unavailable."));
        if(!request.instrumentKey().equals(stock.getInstrumentKey())||!("NSE".equals(stock.getExchange())||"BSE".equals(stock.getExchange()))
                ||!request.instrumentKey().matches(stock.getExchange()+"_EQ\\|[A-Z0-9]{1,100}")||stock.getIsin()==null||!stock.getIsin().matches("[A-Z]{2}[A-Z0-9]{9}[0-9]"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Listing identity is inconsistent.");
        try{
            preparation.prepare(new MarketInstrument(stock.getInstrumentKey(),stock.getSymbol(),stock.getCompanyName(),stock.getExchange(),stock.getIsin()));
        }catch(RuntimeException unavailable){
            // Another identical request may have committed while this source request failed.
            if(orders.replay(email,request).isPresent())return orders.submit(email,request);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Fresh paper listing evidence is unavailable; no new reservation was made.");
        }
        return orders.submit(email,request);
    }
}
