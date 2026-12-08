package com.example.investsmart.investment;

import org.springframework.jdbc.core.JdbcTemplate;

/** Test-only access to the saved cash reader on a single measured session. */
public final class SavedCashEvidenceTestAccess {
    private SavedCashEvidenceTestAccess(){}
    public static SavedCashPortfolioEvidence read(JdbcTemplate db,long owner){
        return SavedCashPortfolioEvidence.read(db,owner);
    }
}
