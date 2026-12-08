package com.example.investsmart.investment;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

/** Test-only bridge for measuring the owner-scoped reader on the same MySQL session. */
public final class SavedEquityEvidenceTestAccess {
    private SavedEquityEvidenceTestAccess(){}
    public static SavedEquityPortfolioEvidence read(JdbcTemplate db,long owner){
        return SavedEquityPortfolioEvidence.read(db,owner,new SavedSecuredOptionPortfolioEvidence("VERIFIED_SAVED_POSITIONS",10,List.of()));
    }
}
