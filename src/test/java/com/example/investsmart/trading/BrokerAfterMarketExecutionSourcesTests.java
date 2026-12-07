package com.example.investsmart.trading;
import com.example.investsmart.entity.Stock;
import com.example.investsmart.market.*;
import com.example.investsmart.repository.StockRepository;
import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class BrokerAfterMarketExecutionSourcesTests {
    final StockRepository stocks=mock(StockRepository.class);final BrokerAfterMarketListings listings=mock(BrokerAfterMarketListings.class);final MarketDataProvider provider=mock(MarketDataProvider.class);
    final Instant now=Instant.parse("2026-12-03T04:00:00Z");final Stock stock=new Stock();BrokerAfterMarketExecutionSources sources;
    @BeforeEach void setup(){stock.setId(1L);stock.setSymbol("SYNTHETIC");stock.setExchange("NSE");stock.setInstrumentKey("NSE_EQ|INE000000001");stock.setIsin("INE000000001");when(stocks.findById(1L)).thenReturn(Optional.of(stock));when(provider.getExchangeStatus("NSE")).thenReturn("NORMAL_OPEN");sources=new BrokerAfterMarketExecutionSources(stocks,listings,provider,Clock.fixed(now,ZoneOffset.UTC));}
    MarketInstrument instrument(String key){return new MarketInstrument(key,"SYNTHETIC","Synthetic fixture","NSE","INE000000001");}
    @Test void exactIdentityAndProviderTimestampArePreservedOutsideTransaction(){
        doAnswer(call->{assertFalse(TransactionSynchronizationManager.isActualTransactionActive());var i=(MarketInstrument)call.getArgument(0);assertEquals(stock.getInstrumentKey(),i.getInstrumentKey());assertEquals(stock.getIsin(),i.getIsin());return null;}).when(listings).prepare(any());
        var at=now.minusSeconds(30);when(provider.verifiedEquityLastTrade(any(MarketInstrument.class))).thenReturn(Optional.of(new EquityLastTrade("NSE",stock.getInstrumentKey(),new BigDecimal("90.00"),at)));
        var evidence=sources.prepare(1,stock.getInstrumentKey());assertEquals(at,evidence.quoteAt());assertEquals(now,evidence.sessionObservedAt());assertEquals(new BigDecimal("90.00"),evidence.price());assertEquals(AfterMarketDispatchPolicy.LiveSession.OPEN,evidence.liveSession());verify(listings).prepare(any());
    }
    @Test void closedAndUnknownStatusNeverFetchQuote(){for(String status:new String[]{"CLOSED","PRE_OPEN"}){when(provider.getExchangeStatus("NSE")).thenReturn(status);var evidence=sources.prepare(1,stock.getInstrumentKey());assertNotEquals(AfterMarketDispatchPolicy.LiveSession.OPEN,evidence.liveSession());assertNull(evidence.price());}verify(provider,never()).verifiedEquityLastTrade(any(MarketInstrument.class));verify(provider,never()).getQuote(any(MarketInstrument.class));}
    @Test void mismatchedQuoteIdentityCannotAuthorizeExecution(){when(provider.verifiedEquityLastTrade(any(MarketInstrument.class))).thenReturn(Optional.of(new EquityLastTrade("NSE","NSE_EQ|OTHER",new BigDecimal("90"),now)));assertThrows(IllegalStateException.class,()->sources.prepare(1,stock.getInstrumentKey()));}
    @Test void missingTrustedTradeNeverFallsBackToDisplayQuote(){
        when(provider.verifiedEquityLastTrade(any(MarketInstrument.class))).thenReturn(Optional.empty());
        var evidence=sources.prepare(1,stock.getInstrumentKey());assertNull(evidence.price());assertNull(evidence.quoteAt());verify(provider,never()).getQuote(any(MarketInstrument.class));
    }
    @Test void staleActualTradeTimeIsNotReplacedByReceiptTime(){
        var stale=now.minusSeconds(61);when(provider.verifiedEquityLastTrade(any(MarketInstrument.class))).thenReturn(Optional.of(new EquityLastTrade("NSE",stock.getInstrumentKey(),new BigDecimal("90"),stale)));
        var evidence=sources.prepare(1,stock.getInstrumentKey());assertEquals(stale,evidence.quoteAt());
        assertEquals(AfterMarketDispatchPolicy.Decision.WAIT_FRESH_QUOTE,AfterMarketDispatchPolicy.decide(AfterMarketDispatchPolicy.State.QUEUED,now,new AfterMarketDispatchPolicy.Window(now.minusSeconds(300),now.plusSeconds(300)),evidence.liveSession(),evidence.quoteAt()));
    }
    @Test void changedStockAndAmbientTransactionPreventRemotePreparation(){assertThrows(IllegalStateException.class,()->sources.prepare(1,"NSE_EQ|OTHER"));verifyNoInteractions(listings,provider);TransactionSynchronizationManager.setActualTransactionActive(true);try{assertThrows(IllegalStateException.class,()->sources.prepare(1,stock.getInstrumentKey()));}finally{TransactionSynchronizationManager.clear();}verifyNoInteractions(listings,provider);}
}
