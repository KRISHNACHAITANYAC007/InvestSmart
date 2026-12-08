package com.example.investsmart.investment;

import java.util.List;

/** Saved fractional fund units including posted SIP purchases; no market valuation. */
public record FundPortfolioEvidence(String format,String status,boolean completeAccountPortfolio,int schemeLimit,List<Position> positions) {
    public FundPortfolioEvidence {positions=List.copyOf(positions);}
    static FundPortfolioEvidence unavailable(String status){
        return new FundPortfolioEvidence("investsmart-fund-portfolio-v1",status,false,20,List.of());
    }
    public record Position(String scheme,String ownedUnits,String acquisitionCash){}
}
