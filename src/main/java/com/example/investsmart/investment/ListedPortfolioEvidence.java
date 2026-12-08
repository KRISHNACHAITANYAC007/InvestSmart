package com.example.investsmart.investment;

import java.util.List;

/** Separate saved ETF/bond evidence, not a combined account valuation. */
public record ListedPortfolioEvidence(String format,String status,boolean completeAccountPortfolio,int instrumentLimit,List<Position> positions) {
    public ListedPortfolioEvidence {positions=List.copyOf(positions);}
    static ListedPortfolioEvidence unavailable(String status){
        return new ListedPortfolioEvidence("investsmart-listed-portfolio-v1",status,false,20,List.of());
    }
    public record Position(String product,String isin,long ownedUnits,long reservedUnits,long availableUnits,
        long pendingPurchaseUnits,String pendingPurchaseCash,String acquisitionCash){}
}
