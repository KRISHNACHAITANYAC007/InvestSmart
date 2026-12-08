package com.example.investsmart.service;

import com.example.investsmart.entity.Stock;
import com.example.investsmart.exception.ResourceNotFoundException;
import com.example.investsmart.exception.BadRequestException;
import com.example.investsmart.market.MarketDataService;
import com.example.investsmart.market.MarketInstrument;
import com.example.investsmart.market.MarketQuote;
import com.example.investsmart.market.EquityCatalogService;
import com.example.investsmart.repository.StockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.investsmart.investment.ListedIdentityBoundary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@Service
public class StockService {
     private static final Logger log = LoggerFactory.getLogger(StockService.class);
     private final StockRepository stockRepository;
     private final MarketDataService marketDataService;
     private final EquityCatalogService catalog;
     private final ListedIdentityBoundary identity;

     public StockService(
             StockRepository stockRepository,
             MarketDataService marketDataService, EquityCatalogService catalog, ListedIdentityBoundary identity)
     {
        this.stockRepository = stockRepository;
        this.marketDataService = marketDataService;
        this.catalog = catalog;
        this.identity = identity;
     }

     public List<Stock> getStocks()
     {
         return stockRepository.findAll();
     }

     @Transactional
     public Stock createStock(Stock stock)
     {
         if(stock.getId()!=null)throw new BadRequestException("New stocks cannot supply an existing ID.");
         identity.lockCatalog();
         identity.requireCatalogWrite(stock.getInstrumentKey(),stock.getIsin());
         return stockRepository.save(stock);
     }

    @Transactional
    public Stock importNseStock(String instrumentKey, String symbol) {
        MarketInstrument instrument = catalog.resolve(instrumentKey);
        if (!instrument.getSymbol().equalsIgnoreCase(symbol))
            throw new BadRequestException("Stock symbol does not match the selected listing.");

        // Fetch optional quotes before the global catalog identity mutex is acquired.
        MarketQuote quote = null;
        try {
            quote = marketDataService.getQuote(instrument);
        } catch (RuntimeException quoteFailure) {
            log.info("Quote unavailable while adding {} instrument {}; retaining saved prices", instrument.getExchange(), symbol);
        }
        identity.lockCatalog();
        identity.requireCatalogWrite(instrument.getInstrumentKey(),instrument.getIsin());
        Stock stock = stockRepository.findByInstrumentKey(instrumentKey)
                .or(() -> "NSE".equals(instrument.getExchange())
                        ? stockRepository.findBySymbolIgnoreCaseAndInstrumentKeyIsNull(symbol) : java.util.Optional.empty())
                .orElseGet(Stock::new);

        if (stock.getId() != null) {
            if (stock.getInstrumentKey() == null) {
                identity.requireAliasAttachment(stock.getId(), stock.getSymbol(), null, stock.getIsin(),
                        instrumentKey, instrument.getIsin());
            } else {
                identity.requireExistingCatalogIdentity(stock.getId(), instrumentKey,
                        instrument.getExchange(), instrument.getIsin());
            }
        }
        stock.setInstrumentKey(instrumentKey);
        stock.setSymbol(instrument.getSymbol());
        stock.setCompanyName(instrument.getCompanyName());
        stock.setExchange(instrument.getExchange());
        stock.setIsin(instrument.getIsin());
        if (quote != null && quote.getCurrentPrice() != null) {
            stock.setCurrentPrice(quote.getCurrentPrice());
            stock.setPreviousClose(quote.getPreviousClose());
            stock.setDayHigh(quote.getDayHigh());
            stock.setDayLow(quote.getDayLow());
            stock.setMarketDataUpdatedAt(quote.getLastUpdated());
        }
        return stockRepository.save(stock);
    }

    public Stock getStockById(Long id) {

        return stockRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Stock not found"
                        )
                );
    }
     @Transactional
     public Stock updateStock(Long id, Stock stock)
     {
         identity.lockCatalog();
         Stock existingStock =
                 stockRepository.findById(id)
                         .orElseThrow(() ->
                                 new ResourceNotFoundException(
                                         "Stock not found"
                                 )
                         );
         existingStock.setSymbol(stock.getSymbol());
         existingStock.setCompanyName(stock.getCompanyName());
         existingStock.setSector(stock.getSector());
         existingStock.setCurrentPrice(stock.getCurrentPrice());
         existingStock.setPreviousClose(stock.getPreviousClose());
         existingStock.setDayHigh(stock.getDayHigh());
         existingStock.setDayLow(stock.getDayLow());

         return stockRepository.save(existingStock);
     }

    @Transactional
    public void deleteStock(Long id) {
        identity.lockCatalog();
        stockRepository.deleteById(id);
    }
}
