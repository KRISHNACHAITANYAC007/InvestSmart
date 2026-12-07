import com.example.investsmart.trading.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class DerivativeOfflineChecks {
    private static int futures,options;
    private static BigDecimal n(String v){return new BigDecimal(v);}
    private static void f(boolean pass){if(!pass)throw new AssertionError("futures "+(futures+1));futures++;}
    private static void o(boolean pass){if(!pass)throw new AssertionError("options "+(options+1));options++;}
    public static void main(String[] args){
        var prior=LocalDate.of(2026,12,4);var next=prior.plusDays(3);var expiry=next.plusDays(1);String key="NSE_FO|12345", equity="NSE_EQ|INE000000001";
        for(var side:FuturesMarkPolicy.Side.values()){
            var p=new FuturesMarkPolicy.Position(7,key,side,50,expiry,prior,n("100.25"));
            for(String price:new String[]{"99.25","100.25","101.25"}){
                var mark=new FuturesMarkPolicy.Settlement(key,next,n(price),false);var result=FuturesMarkPolicy.calculate(7,p,next,mark,true);
                var delta=n(price).subtract(p.lastPrice()).multiply(n("50"));if(side==FuturesMarkPolicy.Side.SHORT)delta=delta.negate();
                f(result.variation().compareTo(delta)==0);f(result.cashCredit().subtract(result.cashDebit()).compareTo(delta)==0&&result.cashCredit().multiply(result.cashDebit()).signum()==0);
            }
            var mark=new FuturesMarkPolicy.Settlement(key,next,n("101.25"),false);
            f(FuturesMarkPolicy.calculate(8,p,next,mark,true)==null);f(FuturesMarkPolicy.calculate(7,p,next,mark,false)==null);f(FuturesMarkPolicy.calculate(7,p,null,mark,true)==null);f(FuturesMarkPolicy.calculate(7,p,prior,mark,true)==null);
            f(FuturesMarkPolicy.calculate(7,p,next,new FuturesMarkPolicy.Settlement("NSE_FO|54321",next,n("101"),false),true)==null);
            f(FuturesMarkPolicy.calculate(7,p,next,new FuturesMarkPolicy.Settlement(key,next,n("100.001"),false),true)==null);
            f(FuturesMarkPolicy.calculate(7,p,next,new FuturesMarkPolicy.Settlement(key,next,n("100"),true),true)==null);
            f(FuturesMarkPolicy.calculate(7,p,expiry,new FuturesMarkPolicy.Settlement(key,expiry,n("100"),false),true)==null);
            var finalPosition=new FuturesMarkPolicy.Position(7,key,side,50,expiry,next,n("101.25"));
            f(FuturesMarkPolicy.calculate(7,finalPosition,expiry,new FuturesMarkPolicy.Settlement(key,expiry,n("100"),true),true).finalSettlement());
            f(FuturesMarkPolicy.calculate(7,finalPosition,next,mark,true)==null);
        }
        for(var type:SecuredOptionCoverage.Type.values()){
            var c=new SecuredOptionCoverage.Contract(key,equity,type,50,100,n("100.25"),expiry,true);
            var s=new SecuredOptionCoverage.Snapshot(7,equity,100,n("10025.00"));
            var fit=SecuredOptionCoverage.preview(7,c,2,s,next,true);o(fit.status()==SecuredOptionCoverage.Status.FITS_SNAPSHOT);o(fit.requiredUnits()==(type==SecuredOptionCoverage.Type.COVERED_CALL?100:0));o(fit.requiredCash().compareTo(type==SecuredOptionCoverage.Type.CASH_SECURED_PUT?n("10025.00"):n("0.00"))==0);
            var low=new SecuredOptionCoverage.Snapshot(7,equity,99,n("10024.99"));o(SecuredOptionCoverage.preview(7,c,2,low,next,true).status()==SecuredOptionCoverage.Status.INSUFFICIENT);
            o(SecuredOptionCoverage.preview(8,c,2,s,next,true).status()==SecuredOptionCoverage.Status.UNAVAILABLE);o(SecuredOptionCoverage.preview(7,c,2,s,next,false).status()==SecuredOptionCoverage.Status.UNAVAILABLE);o(SecuredOptionCoverage.preview(7,c,3,s,next,true).status()==SecuredOptionCoverage.Status.UNAVAILABLE);o(SecuredOptionCoverage.preview(7,c,2,s,expiry,true).status()==SecuredOptionCoverage.Status.UNAVAILABLE);
            o(SecuredOptionCoverage.preview(7,c,2,new SecuredOptionCoverage.Snapshot(7,"NSE_EQ|INE000000002",100,n("10025")),next,true).status()==SecuredOptionCoverage.Status.UNAVAILABLE);
            o(SecuredOptionCoverage.preview(7,new SecuredOptionCoverage.Contract(key,equity,type,50,100,n("100"),expiry,false),2,s,next,true).status()==SecuredOptionCoverage.Status.UNAVAILABLE);
            o(SecuredOptionCoverage.preview(7,c,2,new SecuredOptionCoverage.Snapshot(7,equity,100,n("-1")),next,true).status()==SecuredOptionCoverage.Status.UNAVAILABLE);
        }
        System.out.printf("Futures: %d; secured options: %d; all passed%n",futures,options);
    }
}
