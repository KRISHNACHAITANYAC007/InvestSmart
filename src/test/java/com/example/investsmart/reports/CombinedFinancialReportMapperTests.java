package com.example.investsmart.reports;

import com.example.investsmart.dto.*;
import com.example.investsmart.dto.CombinedTradeEvidence.*;
import com.example.investsmart.dto.CombinedFinancialEvidence.*;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CombinedFinancialReportMapperTests {
    private static final BigDecimal Z=new BigDecimal("0.00");
    private static BigDecimal m(String value){return new BigDecimal(value);}
    private final JournalPeriodReportMapper journal=mock(JournalPeriodReportMapper.class);
    private final JournalPeriodEvidence period=mock(JournalPeriodEvidence.class);
    private final CombinedFinancialReportMapper mapper=new CombinedFinancialReportMapper(journal);
    private CombinedFinancialReport map(CombinedTradeEvidence trades,FuturesSummary futures){
        return mapper.map(new CombinedFinancialEvidence(period,trades,futures,true,List.of("private-raw-limitation")));
    }
    private static CombinedTradeEvidence trade(AssignmentFinancialSummary summary){
        var key=new Key(Source.SECURED_OPTION_ASSIGNMENT,"private-position");
        return new CombinedTradeEvidence(Status.COMBINED_SUPPLIED_RECORDS,List.of(new Group(key,List.of(key,new Key(Source.EQUITY_ORDER,"private-order")))),List.of("private-trade"),summary);
    }
    private static AssignmentFinancialSummary assignment(BigDecimal gross,BigDecimal net){
        return new AssignmentFinancialSummary(1,gross,m("3"),m("2"),net,m("500"),Z,m("525"),m("502"),m("23"),Z,Z);
    }
    private static FuturesSummary futures(BigDecimal variation,BigDecimal fees,BigDecimal net){
        return new FuturesSummary(FuturesStatus.VERIFIED_SELECTED_LIFECYCLES,1,3,variation,fees,net,Z);
    }
    @Test void allowlistPreservesSignedExactAmountsAndSeparateScopes(){
        var report=map(trade(assignment(m("4"),m("-1"))),futures(m("-500"),m("24"),m("-524")));
        assertFalse(report.completeAccountFinancialHistory());assertEquals("INR",report.currency());
        assertEquals("VERIFIED_SELECTED_LIFECYCLES",report.assignment().status());
        assertEquals("-1.00",report.assignment().amounts().netPremium());assertEquals("500.00",report.assignment().amounts().equityPurchaseNotional());
        assertEquals("-524.00",report.futures().amounts().postedVariationLessFees());assertEquals("24.00",report.futures().amounts().recordedFees());
        assertFalse(report.toString().contains("private-"));verify(journal).map(period);
    }
    @Test void malformedAmountsAndArithmeticWithholdWholeProductSection(){
        for(var bad:List.of(m("4.001"),m("-4"),m("100000000000000000000.00"))){
            var report=map(trade(assignment(bad,bad.subtract(m("5")))),futures(m("10"),m("2"),m("9")));
            assertEquals("INVALID_EVIDENCE",report.assignment().status());assertNull(report.assignment().amounts());
            assertEquals("INVALID_EVIDENCE",report.futures().status());assertNull(report.futures().amounts());
        }
        assertNull(map(trade(assignment(m("4"),Z)),futures(m("10"),m("-2"),m("12"))).assignment().amounts());
        assertNull(map(trade(assignment(null,Z)),futures(null,Z,Z)).futures().amounts());
    }
    @Test void listedCashIsSeparateAndInvalidEvidenceWithholdsAmounts(){
        var etf=new ListedAmounts(1,1,m("402.00"),m("329.00"),m("3.00"));
        var empty=new ListedAmounts(0,0,Z,Z,Z);
        var valid=new ListedSummary("VERIFIED_SAVED_EXECUTIONS",etf,empty);
        var report=mapper.map(new CombinedFinancialEvidence(period,null,null,null,null,null,null,valid,false,List.of()));
        assertEquals("VERIFIED_SAVED_EXECUTIONS",report.listed().status());
        assertEquals("402.00",report.listed().amounts().etf().purchaseCash());
        assertEquals("329.00",report.listed().amounts().etf().saleProceeds());
        assertEquals("0.00",report.listed().amounts().bond().recordedFees());
        var invalid=new ListedSummary("VERIFIED_SAVED_EXECUTIONS",new ListedAmounts(0,0,Z,Z,m("1.00")),empty);
        assertNull(mapper.map(new CombinedFinancialEvidence(period,null,null,null,null,null,null,invalid,false,List.of())).listed().amounts());
    }
    @Test void assignmentCashConservationIsRequiredForPublicReport(){
        var valid=assignment(m("4"),m("-1"));
        var f=futures(Z,Z,Z);
        assertEquals("VERIFIED_SELECTED_LIFECYCLES",map(trade(valid),f).assignment().status());
        for(var bad:List.of(
            new AssignmentFinancialSummary(1,m("4"),m("3"),m("2"),m("-1"),m("500"),Z,m("526"),m("502"),m("23"),Z,Z),
            new AssignmentFinancialSummary(1,m("4"),m("3"),m("2"),m("-1"),m("501"),Z,m("525"),m("502"),m("23"),Z,Z),
            new AssignmentFinancialSummary(1,m("4"),m("3"),m("2"),m("-1"),m("500"),m("1"),m("525"),m("502"),m("23"),Z,Z),
            new AssignmentFinancialSummary(1,m("4"),m("3"),m("2"),m("-1"),Z,Z,m("2"),m("2"),Z,Z,Z))){
            var report=map(trade(bad),f);
            assertEquals("INVALID_EVIDENCE",report.assignment().status());assertNull(report.assignment().amounts());
            assertEquals("VERIFIED_SELECTED_LIFECYCLES",report.futures().status());
        }
    }
    @Test void couponIncomeIsSeparateExactAndUnavailableOnMalformedEvidence(){
        var t=trade(assignment(m("4"),m("-1")));var f=futures(m("10"),m("2"),m("8"));
        var report=mapper.map(new CombinedFinancialEvidence(period,t,f,
            new CouponSummary(CouponStatus.VERIFIED_SAVED_PAYMENTS,2,m("21.00")),false,List.of()));
        assertEquals("SAVED_COUPON_CREDITS_IN_POSTING_PERIOD",report.coupons().scope());
        assertEquals("21.00",report.coupons().amounts().postedIncome());
        assertEquals(2,report.coupons().amounts().paymentCount());
        for(var bad:List.of(new CouponSummary(CouponStatus.VERIFIED_SAVED_PAYMENTS,0,m("21")),
            new CouponSummary(CouponStatus.VERIFIED_SAVED_PAYMENTS,1,m("0")),
            new CouponSummary(CouponStatus.VERIFIED_SAVED_PAYMENTS,1,m("1.001")),
            new CouponSummary(CouponStatus.COUPON_LIMIT_EXCEEDED,21,m("21")))){
            assertNull(mapper.map(new CombinedFinancialEvidence(period,t,f,bad,false,List.of())).coupons().amounts());
        }
    }
    @Test void redemptionProceedsAreNotProfitAndMissingAcquisitionCostStaysUnknown(){
        var t=trade(assignment(m("4"),m("-1")));var f=futures(m("10"),m("2"),m("8"));
        var report=mapper.map(new CombinedFinancialEvidence(period,t,f,null,
            new RedemptionSummary(RedemptionStatus.VERIFIED_SAVED_REDEMPTIONS,1,2L,m("200"),null),false,List.of()));
        assertEquals("SAVED_REDEMPTION_CREDITS_IN_POSTING_PERIOD",report.redemptions().scope());
        assertEquals("200.00",report.redemptions().amounts().proceeds());
        assertNull(report.redemptions().amounts().acquisitionCash());
        for(var bad:List.of(new RedemptionSummary(RedemptionStatus.VERIFIED_SAVED_REDEMPTIONS,0,2L,m("200"),Z),
            new RedemptionSummary(RedemptionStatus.VERIFIED_SAVED_REDEMPTIONS,1,0L,m("200"),Z),
            new RedemptionSummary(RedemptionStatus.VERIFIED_SAVED_REDEMPTIONS,1,2L,m("200.001"),null),
            new RedemptionSummary(RedemptionStatus.REDEMPTION_LIMIT_EXCEEDED,21,42L,m("200"),null))){
            assertNull(mapper.map(new CombinedFinancialEvidence(period,t,f,null,bad,false,List.of())).redemptions().amounts());
        }
    }
    @Test void optionTerminalResultsRemainSeparateAndRequireExactArithmetic(){
        var t=trade(assignment(m("4"),m("-1")));var f=futures(Z,Z,Z);
        var valid=new OptionTerminalSummary(OptionTerminalStatus.VERIFIED_SELECTED_LIFECYCLES,1,1,m("40"),m("6"),m("4"),m("40"),m("-10"));
        var report=mapper.map(new CombinedFinancialEvidence(period,t,f,null,null,valid,false,List.of()));
        assertEquals("STORED_OPTION_BUYBACK_AND_EXPIRY_LIFECYCLES",report.optionTerminals().scope());
        assertEquals("-10.00",report.optionTerminals().amounts().netOptionPnl());
        for(var bad:List.of(new OptionTerminalSummary(OptionTerminalStatus.VERIFIED_SELECTED_LIFECYCLES,1,1,m("40"),m("6"),m("4"),m("40"),m("-9")),
            new OptionTerminalSummary(OptionTerminalStatus.VERIFIED_SELECTED_LIFECYCLES,0,1,m("40"),m("6"),m("4"),m("40"),m("-10")),
            new OptionTerminalSummary(OptionTerminalStatus.OPTION_TERMINAL_LIMIT_EXCEEDED,11,0,m("40"),m("6"),m("4"),m("40"),m("-10"))))
            assertNull(mapper.map(new CombinedFinancialEvidence(period,t,f,null,null,bad,false,List.of())).optionTerminals().amounts());
    }
    @Test void fundPeriodCashUsesExplicitAllowlistAndRejectsContradictions(){
        var valid=new FundSummary("VERIFIED_SAVED_EXECUTIONS",1,1,1,m("100"),m("100"),m("61"),m("2.73"));
        var report=mapper.map(new CombinedFinancialEvidence(period,null,null,null,null,null,valid,false,List.of()));
        assertEquals("SAVED_FUND_EXECUTIONS_IN_APPLICATION_PERIOD",report.funds().scope());
        assertEquals("61.00",report.funds().amounts().redemptionProceeds());
        assertEquals("2.73",report.funds().amounts().recordedFees());
        var bad=new FundSummary("VERIFIED_SAVED_EXECUTIONS",0,1,1,m("100"),m("100"),m("61"),m("2.73"));
        assertNull(mapper.map(new CombinedFinancialEvidence(period,null,null,null,null,null,bad,false,List.of())).funds().amounts());
        assertNull(map(null,null).funds().amounts());
    }
    @Test void incompleteStatusesNeverExposeSuppliedAmounts(){
        var t=new CombinedTradeEvidence(Status.INCOMPLETE,List.of(),List.of(),assignment(m("4"),m("-1")));
        var f=new FuturesSummary(FuturesStatus.POSITION_LIMIT_EXCEEDED,11,1,m("10"),Z,m("10"),Z);
        var report=map(t,f);assertEquals("INCOMPLETE_EVIDENCE",report.assignment().status());assertNull(report.assignment().amounts());
        assertEquals("POSITION_LIMIT_EXCEEDED",report.futures().status());assertNull(report.futures().amounts());
        var invalidCount=new FuturesSummary(FuturesStatus.VERIFIED_SELECTED_LIFECYCLES,0,1,Z,Z,Z,Z);
        assertNull(map(t,invalidCount).futures().amounts());
    }
}
