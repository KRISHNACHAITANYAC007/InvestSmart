package com.example.investsmart.investment;

import java.math.*;
import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FundExecutionPolicyTests {
    static final String SCHEME="synthetic-1";
    static final LocalDate DATE=LocalDate.of(2026,12,7),SETTLED=DATE.plusDays(2);
    static final Instant PUBLISHED=Instant.parse("2026-12-07T15:00:00Z"),POSTED=Instant.parse("2026-12-09T05:00:00Z");
    static BigDecimal n(String value){return new BigDecimal(value);}
    static FundExecutionPolicy.Evidence evidence(FundExecutionPolicy.Action action,String units,String gross,String fees,RoundingMode rounding,boolean posted){
        return new FundExecutionPolicy.Evidence(action,SCHEME,new FundPurchasePolicy.Nav(SCHEME,DATE,n("12.345678"),3),true,
            "reviewed-nav","reviewed-terms","reviewed-execution",n(units),rounding,n(gross),n(fees),SETTLED,PUBLISHED,POSTED,posted);
    }
    static FundExecutionPolicy.Execution buy(FundExecutionPolicy.Evidence e){
        return FundExecutionPolicy.purchase(SCHEME,n("100.00"),DATE,SETTLED,e,POSTED,true);
    }
    static FundExecutionPolicy.Execution sell(FundExecutionPolicy.Evidence e){
        return FundExecutionPolicy.redemption(SCHEME,n("1.001"),n("2.000"),DATE,SETTLED,e,POSTED,true);
    }
    @Test void purchaseUsesReviewedCashRoundingAndConservesBudget(){
        var p=buy(evidence(FundExecutionPolicy.Action.PURCHASE,"8.019","99.00","1.00",RoundingMode.HALF_UP,true));
        assertNotNull(p);assertEquals(n("8.019"),p.units());assertEquals(n("98.999991882"),p.exactNavValue());
        assertEquals(n("100.00"),p.cash());assertEquals(n("0.00"),p.unusedBudget());
        var down=buy(evidence(FundExecutionPolicy.Action.PURCHASE,"8.019","98.99","1.00",RoundingMode.DOWN,true));
        assertNotNull(down);assertEquals(n("99.99"),down.cash());assertEquals(n("0.01"),down.unusedBudget());
        assertEquals(n("100.00"),down.cash().add(down.unusedBudget()));
        assertNull(buy(evidence(FundExecutionPolicy.Action.PURCHASE,"8.019","98.99","1.00",RoundingMode.HALF_UP,true)));
        assertNull(buy(evidence(FundExecutionPolicy.Action.PURCHASE,"8.018","98.99","1.00",RoundingMode.HALF_UP,true)));
        assertNull(buy(evidence(FundExecutionPolicy.Action.PURCHASE,"8.019","99.00","1.00",RoundingMode.UNNECESSARY,true)));
    }
    @Test void redemptionRequiresExactSettledOwnedUnitsAndNetCash(){
        var e=evidence(FundExecutionPolicy.Action.REDEMPTION,"1.001","12.36","0.36",RoundingMode.HALF_UP,true);
        var r=sell(e);assertNotNull(r);assertEquals(n("1.001"),r.units());assertEquals(n("12.00"),r.cash());
        assertEquals(r.gross(),r.cash().add(r.fees()));
        assertNull(FundExecutionPolicy.redemption(SCHEME,n("1.001"),n("1.000"),DATE,SETTLED,e,POSTED,true));
        assertNull(FundExecutionPolicy.redemption(SCHEME,n("1.000"),n("2.000"),DATE,SETTLED,e,POSTED,true));
        assertNull(FundExecutionPolicy.redemption(SCHEME,n("1.001"),n("2.0001"),DATE,SETTLED,e,POSTED,true));
        assertNull(sell(evidence(FundExecutionPolicy.Action.REDEMPTION,"1.001","12.35","0.36",RoundingMode.HALF_UP,true)));
        assertNull(sell(evidence(FundExecutionPolicy.Action.REDEMPTION,"1.001","12.36","12.36",RoundingMode.HALF_UP,true)));
        assertNull(sell(evidence(FundExecutionPolicy.Action.REDEMPTION,"1.001","12.36","0.36",RoundingMode.HALF_UP,false)));
    }
    @Test void missingOrWrongEvidenceNeverProducesCashPosting(){
        var e=evidence(FundExecutionPolicy.Action.PURCHASE,"8.019","99.00","1.00",RoundingMode.HALF_UP,true);
        assertNull(FundExecutionPolicy.purchase(SCHEME,n("100.00"),DATE,SETTLED,e,POSTED.minusSeconds(1),true));
        assertNull(FundExecutionPolicy.purchase(SCHEME,n("100.00"),DATE,SETTLED,e,POSTED,false));
        assertNull(FundExecutionPolicy.purchase("other",n("100.00"),DATE,SETTLED,e,POSTED,true));
        assertNull(FundExecutionPolicy.purchase(SCHEME,n("100.00"),DATE,SETTLED.plusDays(1),e,POSTED,true));
        assertNull(FundExecutionPolicy.purchase(SCHEME,n("100.00"),DATE.minusDays(1),SETTLED,e,POSTED,true));
        assertNull(buy(evidence(FundExecutionPolicy.Action.PURCHASE,"8.019","99.00","1.00",RoundingMode.HALF_UP,false)));
        assertNull(sell(e));
    }
}
