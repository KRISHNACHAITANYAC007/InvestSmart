package com.example.investsmart.market;

import com.example.investsmart.entity.Stock;
import com.example.investsmart.repository.StockRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockQuoteRefreshServiceTests {
    @Mock private StockRepository stockRepository;
    @Mock private MarketDataService marketDataService;
    @Mock private com.example.investsmart.investment.ListedIdentityBoundary identity;
    @InjectMocks private StockQuoteRefreshService refreshService;

    @Test
    void forceRefreshStoresLatestQuoteAndTimestamp() {
        Stock stock = stock("INFY", "NSE_EQ|INE009A01021", new BigDecimal("1400"));
        when(stockRepository.findAll()).thenReturn(List.of(stock));
        when(marketDataService.getQuotes(anyList())).thenReturn(List.of(
                new MarketQuote("INFY", new BigDecimal("1500.25"), new BigDecimal("1490.00"),
                        new BigDecimal("1510.00"), new BigDecimal("1485.00"), LocalDateTime.now(ZoneId.of("Asia/Kolkata")))
        ));

        QuoteRefreshResponse response = refreshService.refreshAll(true);

        assertEquals(1, response.getUpdatedCount());
        assertTrue(response.getStaleSymbols().isEmpty());
        assertEquals(0, stock.getCurrentPrice().compareTo(new BigDecimal("1500.25")));
        assertEquals(0, stock.getPreviousClose().compareTo(new BigDecimal("1490.00")));
        assertTrue(stock.getMarketDataUpdatedAt() != null);
        verify(stockRepository).saveAll(List.of(stock));
    }

    @Test
    void skipsQuotesUpdatedWithinTheCacheWindow() {
        Stock stock = stock("INFY", "NSE_EQ|INE009A01021", new BigDecimal("1400"));
        stock.setMarketDataUpdatedAt(LocalDateTime.now(ZoneId.of("Asia/Kolkata")));
        when(stockRepository.findAll()).thenReturn(List.of(stock));

        QuoteRefreshResponse response = refreshService.refreshAll(false);

        assertEquals(0, response.getUpdatedCount());
        verify(marketDataService, never()).getQuotes(anyList());
    }

    @Test
    void preservesSavedPriceAndReportsSymbolWhenProviderOmitsIt() {
        Stock stock = stock("INFY", "NSE_EQ|INE009A01021", new BigDecimal("1400"));
        when(stockRepository.findAll()).thenReturn(List.of(stock));
        when(marketDataService.getQuotes(anyList())).thenReturn(List.of());

        QuoteRefreshResponse response = refreshService.refreshAll(true);

        assertEquals(0, response.getUpdatedCount());
        assertEquals(List.of("INFY"), response.getStaleSymbols());
        assertEquals(0, stock.getCurrentPrice().compareTo(new BigDecimal("1400")));
    }

    @Test
    void legacyQuoteAliasCannotAttachConflictingListedIdentity() {
        Stock stock = stock("LEGACY", null, new BigDecimal("1400"));
        String key = "NSE_EQ|INE000000091", isin = "INE000000091";
        when(stockRepository.findAll()).thenReturn(List.of(stock));
        when(marketDataService.searchInstruments("LEGACY", 1)).thenReturn(new MarketInstrumentSearchResult(
                List.of(new MarketInstrument(key, "LEGACY", "Synthetic", "NSE", isin)), 1, 1));
        org.mockito.Mockito.doThrow(new com.example.investsmart.exception.BadRequestException("Listed conflict"))
                .when(identity).requireAliasAttachment(null, "LEGACY", null, null, key, isin);
        QuoteRefreshResponse result = refreshService.refreshAll(true);
        assertEquals(0, result.getUpdatedCount());
        assertEquals(List.of("LEGACY"), result.getStaleSymbols());
        org.junit.jupiter.api.Assertions.assertNull(stock.getInstrumentKey());
        org.junit.jupiter.api.Assertions.assertNull(stock.getIsin());
        assertEquals(new BigDecimal("1400"), stock.getCurrentPrice());
        var order = org.mockito.Mockito.inOrder(marketDataService, identity);
        order.verify(marketDataService).getQuotes(anyList());
        order.verify(identity).requireAliasAttachment(null, "LEGACY", null, null, key, isin);
    }

    @Test
    void legacyQuoteAliasRejectsInconsistentProviderIsin() {
        Stock stock = stock("LEGACY", null, new BigDecimal("1400"));
        when(stockRepository.findAll()).thenReturn(List.of(stock));
        when(marketDataService.searchInstruments("LEGACY", 1)).thenReturn(new MarketInstrumentSearchResult(
                List.of(new MarketInstrument("NSE_EQ|INE000000091", "LEGACY", "Synthetic", "NSE", "INE000000092")), 1, 1));
        assertEquals(List.of("LEGACY"), refreshService.refreshAll(true).getStaleSymbols());
        org.junit.jupiter.api.Assertions.assertNull(stock.getInstrumentKey());
        org.mockito.Mockito.verifyNoInteractions(identity);
    }

    @Test
    void ambiguousLegacyRowsCannotAttachTheSameProviderListing() {
        Stock first = stock("LEGACY", null, new BigDecimal("100"));
        Stock second = stock("legacy", null, new BigDecimal("200"));
        first.setId(1L);
        second.setId(2L);
        String isin = "INE000000091";
        var result = new MarketInstrumentSearchResult(List.of(
                new MarketInstrument("NSE_EQ|" + isin, "LEGACY", "Synthetic", "NSE", isin)), 1, 1);
        when(stockRepository.findAll()).thenReturn(List.of(first, second));
        when(marketDataService.searchInstruments("LEGACY", 1)).thenReturn(result);
        when(marketDataService.searchInstruments("legacy", 1)).thenReturn(result);
        var response = refreshService.refreshAll(true);
        assertEquals(0, response.getUpdatedCount());
        assertEquals(List.of("LEGACY", "legacy"), response.getStaleSymbols());
        org.junit.jupiter.api.Assertions.assertNull(first.getInstrumentKey());
        org.junit.jupiter.api.Assertions.assertNull(second.getInstrumentKey());
        verify(marketDataService, never()).getQuotes(anyList());
        org.mockito.Mockito.verifyNoInteractions(identity);
    }

    private Stock stock(String symbol, String key, BigDecimal price) {
        Stock stock = new Stock();
        stock.setSymbol(symbol);
        stock.setInstrumentKey(key);
        stock.setCompanyName(symbol);
        stock.setCurrentPrice(price);
        return stock;
    }
}
