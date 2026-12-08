package com.example.investsmart.investment;

/** Separate saved product scopes from one database snapshot; never an account total. */
public record SavedCombinedPortfolioEvidence(String format,boolean completeAccountPortfolio,
    FundPortfolioEvidence funds,ListedPortfolioEvidence listed,SavedFuturesPortfolioEvidence futures,SavedSecuredOptionPortfolioEvidence securedOptions) {
    static SavedCombinedPortfolioEvidence of(FundPortfolioEvidence funds,ListedPortfolioEvidence listed,SavedFuturesPortfolioEvidence futures,SavedSecuredOptionPortfolioEvidence securedOptions){
        return new SavedCombinedPortfolioEvidence("investsmart-saved-combined-portfolio-v1",false,funds,listed,futures,securedOptions);
    }
}
