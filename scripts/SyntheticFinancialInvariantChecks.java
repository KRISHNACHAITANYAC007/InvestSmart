import com.example.investsmart.trading.FuturesMarkPolicy;
import com.example.investsmart.trading.SecuredOptionCoverage;
import com.example.investsmart.investment.FundPurchasePolicy;
import com.example.investsmart.investment.ListedInvestmentPreview;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Random;

/** Offline property checks on explicitly synthetic data. No provider, DB or runtime activation. */
public final class SyntheticFinancialInvariantChecks {
    private static int checks;
    private static final LocalDate DAY=LocalDate.of(2000,1,3);
    private static final String ISIN="IN0000000000", KEY="NSE_EQ|"+ISIN, CONTRACT="NSE_FO|123";
    private static void check(boolean value,String name){checks++;if(!value)throw new AssertionError(name+" at check "+checks);}
    private static boolean equal(BigDecimal a,BigDecimal b){return a.compareTo(b)==0;}
    private static BigDecimal cents(long value){return BigDecimal.valueOf(value,2);}
    public static void main(String[] args){
        var random=new Random(20261211L);
        for(int i=0;i<1000;i++){
            int units=1+random.nextInt(1000000);
            var from=cents(1+random.nextInt(1000000000));var to=cents(1+random.nextInt(1000000000));
            var expiry=DAY.plusDays(30);var mark=new FuturesMarkPolicy.Settlement(CONTRACT,DAY,to,false);
            var lp=new FuturesMarkPolicy.Position(1,CONTRACT,FuturesMarkPolicy.Side.LONG,units,expiry,DAY.minusDays(1),from);
            var sp=new FuturesMarkPolicy.Position(1,CONTRACT,FuturesMarkPolicy.Side.SHORT,units,expiry,DAY.minusDays(1),from);
            var l=FuturesMarkPolicy.calculate(1,lp,DAY,mark,true);var s=FuturesMarkPolicy.calculate(1,sp,DAY,mark,true);
            check(l!=null&&s!=null,"valid synthetic futures pair");
            check(equal(l.variation(),to.subtract(from).multiply(BigDecimal.valueOf(units))),"long variation");
            check(equal(l.variation(),s.variation().negate()),"long/short symmetry");
            check(equal(l.cashCredit().subtract(l.cashDebit()),l.variation()),"long cash identity");
            check(equal(s.cashCredit().subtract(s.cashDebit()),s.variation()),"short cash identity");
            check(l.cashCredit().signum()>=0&&l.cashDebit().signum()>=0&&l.cashCredit().multiply(l.cashDebit()).signum()==0,"exclusive nonnegative cash flows");
            check(FuturesMarkPolicy.calculate(2,lp,DAY,mark,true)==null&&FuturesMarkPolicy.calculate(1,lp,DAY,mark,false)==null,"futures owner/evidence denial");

            var nav=BigDecimal.valueOf(1+random.nextInt(10000000),6);var budget=cents(100000+random.nextInt(10000000));var fee=cents(random.nextInt(10000));
            int scale=random.nextInt(7);var n=new FundPurchasePolicy.Nav("SYNTHETIC",DAY,nav,scale);
            var preview=FundPurchasePolicy.preview("SYNTHETIC",budget,fee,DAY,n,true);
            check(preview!=null,"valid synthetic fund preview");
            check(equal(preview.units().multiply(nav),preview.exactUnitValue()),"unit value identity");
            check(equal(preview.exactUnitValue().add(preview.residual()).add(preview.fees()),budget),"fund cash conservation");
            check(preview.residual().signum()>=0&&preview.residual().compareTo(nav.scaleByPowerOfTen(-scale))<0,"fund residual bound");
            check(preview.units().scale()==scale,"fund unit scale");
            check(FundPurchasePolicy.preview("SYNTHETIC",budget,fee,DAY,n,false)==null,"fund evidence denial");

            var price=cents(1+random.nextInt(10000000));var fees=cents(random.nextInt(100000));
            for(var product:ListedInvestmentPreview.Product.values()){
                var basis=product==ListedInvestmentPreview.Product.ETF?ListedInvestmentPreview.Basis.INR_PER_UNIT:ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT;
                var e=new ListedInvestmentPreview.Evidence(product,KEY,ISIN,true,1,1000000,basis,price,DAY,DAY.plusDays(1),product==ListedInvestmentPreview.Product.BOND?expiry:null);
                var estimate=ListedInvestmentPreview.preview(product,KEY,units,fees,DAY,e,true);
                check(estimate!=null,"valid synthetic listed preview");
                check(equal(estimate.consideration(),price.multiply(BigDecimal.valueOf(units))),"listed consideration");
                check(equal(estimate.requiredCash(),estimate.consideration().add(fees)),"listed cash conservation");
                check(ListedInvestmentPreview.preview(product,KEY,units,fees,DAY,e,false)==null,"listed evidence denial");
            }

            int lots=1+random.nextInt(100), lotSize=1+random.nextInt(1000);long quantity=(long)lots*lotSize;
            var strike=cents(1+random.nextInt(10000000));var required=strike.multiply(BigDecimal.valueOf(quantity));
            for(var type:SecuredOptionCoverage.Type.values()){
                var c=new SecuredOptionCoverage.Contract(CONTRACT,KEY,type,lotSize,1000000,strike,expiry,true);
                var exact=new SecuredOptionCoverage.Snapshot(1,KEY,quantity,required);
                var result=SecuredOptionCoverage.preview(1,c,lots,exact,DAY,true);
                check(result.status()==SecuredOptionCoverage.Status.FITS_SNAPSHOT,"exact collateral boundary");
                check(result.requiredUnits()==(type==SecuredOptionCoverage.Type.COVERED_CALL?quantity:0),"covered-call units");
                check(equal(result.requiredCash(),type==SecuredOptionCoverage.Type.CASH_SECURED_PUT?required:BigDecimal.ZERO),"put strike collateral");
                var shortfall=new SecuredOptionCoverage.Snapshot(1,KEY,quantity-1,required.subtract(cents(1)));
                check(SecuredOptionCoverage.preview(1,c,lots,shortfall,DAY,true).status()==SecuredOptionCoverage.Status.INSUFFICIENT,"collateral shortfall");
                check(SecuredOptionCoverage.preview(2,c,lots,exact,DAY,true).status()==SecuredOptionCoverage.Status.UNAVAILABLE,"collateral owner denial");
            }
        }
        System.out.println("PASS: 1000 deterministic synthetic iterations; "+checks+" invariant assertions (four policy classes)");
    }
}
