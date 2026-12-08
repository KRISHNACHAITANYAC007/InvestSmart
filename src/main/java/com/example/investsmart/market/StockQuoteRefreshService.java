package com.example.investsmart.market;

import com.example.investsmart.entity.Stock;
import com.example.investsmart.investment.ListedIdentityBoundary;
import com.example.investsmart.repository.StockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Service
public class StockQuoteRefreshService {
    private static final int BATCH_SIZE = 500;
    private static final long FRESH_FOR_SECONDS = 60;
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    private final StockRepository stockRepository;
    private final MarketDataService marketDataService;
    private final ListedIdentityBoundary identity;

    public StockQuoteRefreshService(StockRepository stockRepository, MarketDataService marketDataService, ListedIdentityBoundary identity) {
        this.stockRepository = stockRepository;
        this.marketDataService = marketDataService;
        this.identity = identity;
    }

    private record Candidate(Stock stock, MarketInstrument instrument, boolean attach) {}
    @Transactional
    public QuoteRefreshResponse refreshAll(boolean force) {
        LocalDateTime now = LocalDateTime.now(INDIA);
        List<Stock> stocks = stockRepository.findAll();
        List<Candidate> candidates = new ArrayList<>();
        List<String> stale = new ArrayList<>();
        for (Stock stock : stocks) {
            if (!force && stock.getMarketDataUpdatedAt() != null
                    && stock.getMarketDataUpdatedAt().isAfter(now.minusSeconds(FRESH_FOR_SECONDS))) continue;
            if (stock.getInstrumentKey() == null || stock.getInstrumentKey().isBlank()) {
                try {
                    List<MarketInstrument> matches = marketDataService.searchInstruments(stock.getSymbol(), 1)
                            .getInstruments().stream()
                            .filter(i -> i.getSymbol().equalsIgnoreCase(stock.getSymbol()))
                            .filter(i -> "NSE".equals(i.getExchange()))
                            .toList();
                    if (matches.size() != 1) { stale.add(stock.getSymbol()); continue; }
                    MarketInstrument found = matches.getFirst();
                    if (found.getIsin() == null || !found.getIsin().matches("IN[A-Z0-9]{10}")
                            || !("NSE_EQ|" + found.getIsin()).equals(found.getInstrumentKey())
                            || (stock.getIsin() != null && !stock.getIsin().equalsIgnoreCase(found.getIsin()))) {
                        stale.add(stock.getSymbol()); continue;
                    }
                    // Gather provider evidence before taking any identity mutex or changing entities.
                    candidates.add(new Candidate(stock, found, true));
                    continue;
                } catch (RuntimeException e) {
                    stale.add(stock.getSymbol());
                    continue;
                }
            }
            candidates.add(new Candidate(stock, new MarketInstrument(stock.getInstrumentKey(), stock.getSymbol(), stock.getCompanyName(), stock.getExchange(), stock.getIsin()), false));
        }

        // Reject all ambiguous legacy rows resolving to the same provider key.
        Map<String, Long> aliasCounts = candidates.stream().filter(Candidate::attach)
                .collect(java.util.stream.Collectors.groupingBy(c -> c.instrument().getInstrumentKey(),
                        java.util.stream.Collectors.counting()));
        candidates.removeIf(candidate -> {
            if (!candidate.attach() || aliasCounts.getOrDefault(candidate.instrument().getInstrumentKey(), 0L) < 2) return false;
            stale.add(candidate.stock().getSymbol());
            return true;
        });
        Map<Candidate, MarketQuote> fetched = new HashMap<>();
        // Complete every provider call before attaching any identity, including later batches.
        for (int start = 0; start < candidates.size(); start += BATCH_SIZE) {
            List<Candidate> batch = candidates.subList(start, Math.min(start + BATCH_SIZE, candidates.size()));
            List<MarketInstrument> instruments = batch.stream().map(Candidate::instrument).toList();
            Map<String, MarketQuote> quotes = new HashMap<>();
            try {
                for (MarketQuote quote : marketDataService.getQuotes(instruments)) {
                    if (quote.getInstrumentKey() != null) quotes.put(quote.getInstrumentKey(), quote);
                    else if (instruments.stream().filter(i -> i.getSymbol().equalsIgnoreCase(quote.getSymbol())).count() == 1)
                        instruments.stream().filter(i -> i.getSymbol().equalsIgnoreCase(quote.getSymbol()))
                                .filter(i -> "NSE".equals(i.getExchange()))
                                .forEach(i -> quotes.put(i.getInstrumentKey(), quote));
                }
                for (Candidate candidate : batch) fetched.put(candidate, quotes.get(candidate.instrument().getInstrumentKey()));
            } catch (RuntimeException e) {
                batch.forEach(candidate -> stale.add(candidate.stock().getSymbol()));
            }
        }
        int updated = 0;
        List<Candidate> writable = candidates.stream().filter(candidate -> {
            MarketQuote quote = fetched.get(candidate);
            return candidate.attach() || (quote != null && quote.getCurrentPrice() != null && quote.getCurrentPrice().signum() > 0);
        }).toList();
        Set<Long> changed = Set.of();
        if (!writable.isEmpty()) {
            identity.lockCatalog();
            changed = identity.changedQuoteSnapshots(writable.stream().map(Candidate::stock).toList());
        }
        for (Candidate candidate : candidates) {
            Stock stock = candidate.stock();
            MarketInstrument instrument = candidate.instrument();
            MarketQuote quote = fetched.get(candidate);
            if (!candidate.attach() && (quote == null || quote.getCurrentPrice() == null || quote.getCurrentPrice().signum() <= 0)) {
                stale.add(stock.getSymbol()); continue;
            }
            if (stock.getId() != null && changed.contains(stock.getId())) {
                stale.add(stock.getSymbol()); continue;
            }
            try {
                if (candidate.attach()) identity.requireAliasAttachment(stock.getId(), stock.getSymbol(), stock.getInstrumentKey(), stock.getIsin(),
                        instrument.getInstrumentKey(), instrument.getIsin());
            } catch (com.example.investsmart.exception.BadRequestException rejected) {
                stale.add(stock.getSymbol()); continue;
            }
            if (candidate.attach()) {
                stock.setInstrumentKey(instrument.getInstrumentKey());
                stock.setExchange(instrument.getExchange());
                stock.setIsin(instrument.getIsin());
            }
            if (quote == null || quote.getCurrentPrice() == null || quote.getCurrentPrice().signum() <= 0) {
                stale.add(stock.getSymbol()); continue;
            }
            stock.setCurrentPrice(quote.getCurrentPrice());
            if (quote.getPreviousClose() != null) stock.setPreviousClose(quote.getPreviousClose());
            if (quote.getDayHigh() != null) stock.setDayHigh(quote.getDayHigh());
            if (quote.getDayLow() != null) stock.setDayLow(quote.getDayLow());
            stock.setMarketDataUpdatedAt(quote.getLastUpdated() == null ? now : quote.getLastUpdated());
            updated++;
        }
        stockRepository.saveAll(stocks);
        LocalDateTime asOf = stocks.stream().map(Stock::getMarketDataUpdatedAt)
                .filter(Objects::nonNull).max(LocalDateTime::compareTo).orElse(null);
        return new QuoteRefreshResponse(updated, asOf, stale.stream().distinct().sorted().toList());
    }
}
