package com.example.investsmart.trading;

import com.example.investsmart.market.MarketInstrument;
import com.example.investsmart.repository.StockRepository;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

/** Unregistered source gateway; reuses broker classification preparation, then revalidates inside BasketOrders. */
public final class BasketSubmissionGateway {
    private final BasketOrders orders;
    private final StockRepository stocks;
    private final AfterMarketSubmissionGateway.Preparation preparation;
    public BasketSubmissionGateway(BasketOrders orders,StockRepository stocks,AfterMarketSubmissionGateway.Preparation preparation){
        this.orders=Objects.requireNonNull(orders);this.stocks=Objects.requireNonNull(stocks);this.preparation=Objects.requireNonNull(preparation);
    }
    public BasketOrders.View submit(String email,BasketSubmission request){
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("Basket source preparation must run outside a transaction.");
        if(orders.replay(email,request).isPresent())return orders.submit(email,request);
        // Resolve every identity before contacting the provider; no caller-supplied source/owner facts.
        var instruments=new ArrayList<MarketInstrument>();
        for(var leg:request.legs()){
            var stock=stocks.findById(leg.stockId()).orElseThrow(BasketSubmissionGateway::invalid);
            if(!leg.instrumentKey().equals(stock.getInstrumentKey())||leg.instrumentKey().length()>100||
                    !("NSE".equals(stock.getExchange())||"BSE".equals(stock.getExchange()))||
                    !leg.instrumentKey().matches(stock.getExchange()+"_EQ\\|[A-Z0-9]{1,100}")||
                    stock.getIsin()==null||!stock.getIsin().matches("[A-Z]{2}[A-Z0-9]{9}[0-9]"))throw invalid();
            instruments.add(new MarketInstrument(stock.getInstrumentKey(),stock.getSymbol(),stock.getCompanyName(),stock.getExchange(),stock.getIsin()));
        }
        try{for(var instrument:instruments)preparation.prepare(instrument);}
        catch(RuntimeException unavailable){
            if(orders.replay(email,request).isPresent())return orders.submit(email,request);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Fresh basket listing evidence unavailable; no new reservation was made.");
        }
        return orders.submit(email,request);
    }
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Listing identity is inconsistent.");}
}
