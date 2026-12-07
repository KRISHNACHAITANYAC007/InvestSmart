import com.example.investsmart.investment.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public final class InvestmentOfflineChecks {
    private static int fund,sip,listed;
    private static BigDecimal n(String v){return new BigDecimal(v);}
    private static void f(boolean pass){if(!pass)throw new AssertionError("fund "+(fund+1));fund++;}
    private static void s(boolean pass){if(!pass)throw new AssertionError("sip "+(sip+1));sip++;}
    private static void l(boolean pass){if(!pass)throw new AssertionError("listed "+(listed+1));listed++;}
    public static void main(String[] args){
        var date=LocalDate.of(2026,12,7);var nav=new FundPurchasePolicy.Nav("synthetic-1",date,n("12.345678"),3);
        var p=FundPurchasePolicy.preview("synthetic-1",n("100.00"),n("1.00"),date,nav,true);
        f(p.units().equals(n("8.019")));f(p.exactUnitValue().add(p.residual()).add(p.fees()).compareTo(n("100.00"))==0);f(p.residual().signum()>=0&&p.residual().compareTo(nav.price().movePointLeft(3))<0);
        f(FundPurchasePolicy.preview("synthetic-2",n("100"),n("0"),date,nav,true)==null);f(FundPurchasePolicy.preview("synthetic-1",n("100"),n("0"),date.minusDays(1),nav,true)==null);f(FundPurchasePolicy.preview("synthetic-1",n("100"),n("0"),date,nav,false)==null);
        f(FundPurchasePolicy.preview("synthetic-1",n("100"),n("100"),date,nav,true)==null);f(FundPurchasePolicy.preview("synthetic-1",n("100.001"),n("0"),date,nav,true)==null);f(FundPurchasePolicy.preview("synthetic-1",n("0.01"),n("0"),date,nav,true)==null);
        var id=UUID.fromString("00000000-0000-0000-0000-000000000001");var schedule=new FundPurchasePolicy.Schedule(id,7,"synthetic-1",n("500"),1,true);
        var occurrence=FundPurchasePolicy.occurrence(7,schedule,date,date,true);s(occurrence!=null);s(occurrence.equals(FundPurchasePolicy.occurrence(7,schedule,date,date,true)));s(occurrence.expectedRevision()==1);
        var edited=new FundPurchasePolicy.Schedule(id,7,"synthetic-1",n("600"),2,true);var revised=FundPurchasePolicy.occurrence(7,edited,date,date,true);s(revised.key().equals(occurrence.key())&&revised.expectedRevision()==2);s(!FundPurchasePolicy.occurrence(7,schedule,date.plusDays(1),date.plusDays(1),true).key().equals(occurrence.key()));
        s(FundPurchasePolicy.occurrence(8,schedule,date,date,true)==null);s(FundPurchasePolicy.occurrence(7,schedule,date,date.plusDays(1),true)==null);s(FundPurchasePolicy.occurrence(7,schedule,date,date,false)==null);s(FundPurchasePolicy.occurrence(7,new FundPurchasePolicy.Schedule(id,7,"synthetic-1",n("500"),2,false),date,date,true)==null);
        String isin="INF000000001",key="NSE_EQ|"+isin;
        for(var product:ListedInvestmentPreview.Product.values()){
            var basis=product==ListedInvestmentPreview.Product.ETF?ListedInvestmentPreview.Basis.INR_PER_UNIT:ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT;var maturity=product==ListedInvestmentPreview.Product.ETF?null:date.plusYears(1);
            var e=new ListedInvestmentPreview.Evidence(product,key,isin,true,5,100,basis,n("100.05"),date,date.plusDays(1),maturity);
            var result=ListedInvestmentPreview.preview(product,key,10,n("1.23"),date,e,true);l(result!=null&&result.requiredCash().equals(n("1001.73")));l(result.consideration().add(result.fees()).equals(result.requiredCash()));
            l(ListedInvestmentPreview.preview(product,key,11,n("0"),date,e,true)==null);l(ListedInvestmentPreview.preview(product,key,105,n("0"),date,e,true)==null);l(ListedInvestmentPreview.preview(product,key,10,n("0"),date,e,false)==null);l(ListedInvestmentPreview.preview(product,"BSE_EQ|"+isin,10,n("0"),date,e,true)==null);l(ListedInvestmentPreview.preview(product,key,10,n("0"),date.plusDays(1),e,true)==null);
            var wrongBasis=product==ListedInvestmentPreview.Product.ETF?ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT:ListedInvestmentPreview.Basis.INR_PER_UNIT;l(ListedInvestmentPreview.preview(product,key,10,n("0"),date,new ListedInvestmentPreview.Evidence(product,key,isin,true,5,100,wrongBasis,n("100"),date,date.plusDays(1),maturity),true)==null);
            l(ListedInvestmentPreview.preview(product,key,10,n("0"),date,new ListedInvestmentPreview.Evidence(product,key,isin,false,5,100,basis,n("100"),date,date.plusDays(1),maturity),true)==null);
        }
        System.out.printf("Fund: %d; SIP: %d; listed investments: %d; all passed%n",fund,sip,listed);
    }
}
