import com.example.investsmart.trading.FuturesMarkPolicy;
import com.example.investsmart.trading.SecuredOptionCoverage;
import com.example.investsmart.investment.ListedInvestmentPreview;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Synthetic boundary complement to SyntheticFinancialInvariantChecks; no external data or posting. */
public final class FinancialPolicyBoundaryChecks {
    private static int checks;
    private static final LocalDate D=LocalDate.of(2000,1,3), X=D.plusDays(4);
    private static final String FO="NSE_FO|123", ISIN="IN0000000000", EQ="NSE_EQ|"+ISIN;
    private static BigDecimal m(String x){return new BigDecimal(x);}
    private static void ok(boolean x,String label){if(!x)throw new AssertionError(label);checks++;}
    public static void main(String[] args){
        var p=new FuturesMarkPolicy.Position(1,FO,FuturesMarkPolicy.Side.LONG,25,X,D,m("100.00"));
        var same=new FuturesMarkPolicy.Settlement(FO,D,m("101.00"),false);
        ok(FuturesMarkPolicy.calculate(1,p,D,same,true)==null,"normal same-day replay denied");
        var opening=FuturesMarkPolicy.calculateOpening(1,p,D,same,true);
        ok(opening!=null&&opening.cashCredit().equals(m("25.00")),"opening-session mark");
        var next=new FuturesMarkPolicy.Settlement(FO,D.plusDays(2),m("98.00"),false);
        ok(FuturesMarkPolicy.calculateOpening(1,p,D.plusDays(2),next,true)==null,"opening not later session");
        var mark=FuturesMarkPolicy.calculate(1,p,D.plusDays(2),next,true);
        ok(mark!=null&&mark.cashDebit().equals(m("50.00")),"explicit reviewed session may skip calendar day");
        ok(FuturesMarkPolicy.calculate(1,p,D.plusDays(1),next,true)==null,"mark/review date mismatch");
        ok(FuturesMarkPolicy.calculate(1,p,X,new FuturesMarkPolicy.Settlement(FO,X,m("100.00"),false),true)==null,"expiry requires final flag");
        ok(FuturesMarkPolicy.calculate(1,p,D.plusDays(1),new FuturesMarkPolicy.Settlement(FO,D.plusDays(1),m("100.00"),true),true)==null,"early final flag denied");
        var finalMark=FuturesMarkPolicy.calculate(1,p,X,new FuturesMarkPolicy.Settlement(FO,X,m("100.00"),true),true);
        ok(finalMark!=null&&finalMark.finalSettlement()&&finalMark.variation().signum()==0&&finalMark.cashCredit().signum()==0&&finalMark.cashDebit().signum()==0,"zero variation final");
        ok(FuturesMarkPolicy.calculate(1,p,X.plusDays(1),new FuturesMarkPolicy.Settlement(FO,X.plusDays(1),m("100.00"),true),true)==null,"post-expiry mark denied");
        ok(FuturesMarkPolicy.calculate(1,p,D.plusDays(1),new FuturesMarkPolicy.Settlement("NSE_FO|124",D.plusDays(1),m("100.00"),false),true)==null,"wrong contract");
        ok(FuturesMarkPolicy.calculate(1,p,D.plusDays(1),new FuturesMarkPolicy.Settlement(FO,D.plusDays(1),m("100.001"),false),true)==null,"sub-paise mark refused");
        var c=new SecuredOptionCoverage.Contract(FO,EQ,SecuredOptionCoverage.Type.CASH_SECURED_PUT,25,50,m("100.00"),X,true);
        var s=new SecuredOptionCoverage.Snapshot(1,EQ,0,m("5000.00"));
        var fit=SecuredOptionCoverage.preview(1,c,2,s,D,true);
        ok(fit.status()==SecuredOptionCoverage.Status.FITS_SNAPSHOT&&fit.requiredCash().equals(m("5000.00"))&&fit.requiredUnits()==0,"freeze and cash exact boundary");
        ok(SecuredOptionCoverage.preview(1,c,3,s,D,true).status()==SecuredOptionCoverage.Status.UNAVAILABLE,"above freeze denied");
        ok(SecuredOptionCoverage.preview(1,c,2,s,X,true).status()==SecuredOptionCoverage.Status.UNAVAILABLE,"expiry day opening excluded by policy");
        ok(SecuredOptionCoverage.preview(1,c,2,s,D,false).status()==SecuredOptionCoverage.Status.UNAVAILABLE,"unreviewed collateral denied");
        var cashSettled=new SecuredOptionCoverage.Contract(FO,EQ,c.type(),25,50,c.strike(),X,false);
        ok(SecuredOptionCoverage.preview(1,cashSettled,2,s,D,true).status()==SecuredOptionCoverage.Status.UNAVAILABLE,"cash-settled outside scope");
        var crossVenue=new SecuredOptionCoverage.Contract("BSE_FO|123",EQ,c.type(),25,50,c.strike(),X,true);
        ok(SecuredOptionCoverage.preview(1,crossVenue,2,s,D,true).status()==SecuredOptionCoverage.Status.UNAVAILABLE,"cross-venue collateral denied");
        var otherStock=new SecuredOptionCoverage.Snapshot(1,"NSE_EQ|IN0000000001",0,m("5000.00"));
        ok(SecuredOptionCoverage.preview(1,c,2,otherStock,D,true).status()==SecuredOptionCoverage.Status.UNAVAILABLE,"wrong deliverable snapshot");
        var bond=ListedInvestmentPreview.Product.BOND;var etf=ListedInvestmentPreview.Product.ETF;
        var dirty=ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT;var per=ListedInvestmentPreview.Basis.INR_PER_UNIT;
        var e=new ListedInvestmentPreview.Evidence(bond,EQ,ISIN,true,5,100,dirty,m("101.23"),D,D.plusDays(2),X);
        var est=ListedInvestmentPreview.preview(bond,EQ,10,m("1.20"),D,e,true);
        ok(est!=null&&est.consideration().equals(m("1012.30"))&&est.requiredCash().equals(m("1013.50")),"dirty per-unit consideration and fee");
        ok(ListedInvestmentPreview.preview(bond,EQ,9,m("0.00"),D,e,true)==null,"off-lot units");
        ok(ListedInvestmentPreview.preview(bond,"BSE_EQ|"+ISIN,10,m("0.00"),D,e,true)==null,"venue mismatch");
        ok(ListedInvestmentPreview.preview(bond,EQ,10,m("0.001"),D,e,true)==null,"sub-paise fee");
        ok(ListedInvestmentPreview.preview(bond,EQ,10,m("0.00"),D.plusDays(1),e,true)==null,"reviewed trade date mismatch");
        var clean=new ListedInvestmentPreview.Evidence(bond,EQ,ISIN,true,5,100,per,e.price(),D,D.plusDays(2),X);
        ok(ListedInvestmentPreview.preview(bond,EQ,10,m("0.00"),D,clean,true)==null,"unadjusted bond basis denied");
        var mat=new ListedInvestmentPreview.Evidence(bond,EQ,ISIN,true,5,100,dirty,e.price(),D,X,X);
        ok(ListedInvestmentPreview.preview(bond,EQ,10,m("0.00"),D,mat,true)==null,"settlement at maturity denied");
        var wrongEtf=new ListedInvestmentPreview.Evidence(etf,EQ,ISIN,true,5,100,dirty,e.price(),D,D.plusDays(2),null);
        ok(ListedInvestmentPreview.preview(etf,EQ,10,m("0.00"),D,wrongEtf,true)==null,"ETF dirty-price basis denied");
        var sameDay=new ListedInvestmentPreview.Evidence(etf,EQ,ISIN,true,5,100,per,e.price(),D,D,null);
        ok(ListedInvestmentPreview.preview(etf,EQ,10,m("0.00"),D,sameDay,true)==null,"same-day listed settlement outside current preview scope");
        System.out.println("PASS: "+checks+" synthetic financial policy boundary checks");
    }
}
