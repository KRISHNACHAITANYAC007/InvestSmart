package com.example.investsmart.trading;
import com.example.investsmart.entity.Stock;
import com.example.investsmart.market.*;
import com.example.investsmart.repository.StockRepository;
import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BrokerPriceAlertSourcesTests{
    final String key="NSE_EQ|INE000000001";final Instant now=Instant.parse("2026-12-07T05:00:00Z");
    final StockRepository stocks=mock(StockRepository.class);final MarketDataProvider provider=mock(MarketDataProvider.class);
    final BrokerPriceAlertSources source=new BrokerPriceAlertSources(stocks,provider,Clock.fixed(now,ZoneOffset.UTC));
    @BeforeEach void setup(){var stock=new Stock();stock.setId(1L);stock.setExchange("NSE");stock.setInstrumentKey(key);stock.setSymbol("SYNTHETIC");when(stocks.findById(1L)).thenReturn(Optional.of(stock));}
    @Test void sourceUsesOnlyExactFreshProviderTrade(){
        var at=now.minusSeconds(30);when(provider.verifiedEquityLastTrade(any(MarketInstrument.class))).thenReturn(Optional.of(new EquityLastTrade("NSE",key,new BigDecimal("100.05"),at)));
        var result=source.prepare(1,key);assertEquals(at,result.observedAt());assertEquals(key,result.instrumentKey());assertEquals(new BigDecimal("100.05"),result.price());
        verify(provider,never()).getQuote(any(MarketInstrument.class));
    }
    @Test void rejectsMissingForeignFutureAndStaleEvidence(){
        when(provider.verifiedEquityLastTrade(any(MarketInstrument.class))).thenReturn(Optional.empty());assertNull(source.prepare(1,key));
        for(var trade:java.util.List.of(new EquityLastTrade("BSE","BSE_EQ|OTHER",new BigDecimal("100"),now),new EquityLastTrade("NSE",key,new BigDecimal("100"),now.minusSeconds(61)),new EquityLastTrade("NSE",key,new BigDecimal("100"),now.plusMillis(1)))){
            when(provider.verifiedEquityLastTrade(any(MarketInstrument.class))).thenReturn(Optional.of(trade));assertNull(source.prepare(1,key));
        }
        assertNull(source.prepare(1,"NSE_EQ|CHANGED"));verify(provider,never()).getQuote(any(MarketInstrument.class));
    }
}
