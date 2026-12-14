import com.example.investsmart.trading.FuturesMarkPolicy;
import static com.example.investsmart.trading.FuturesMarkPolicy.*;
import java.time.LocalDate;
import java.math.BigDecimal;
public class FuturesMarkStandaloneChecks {
 static int count;
 static BigDecimal n(String v){return new BigDecimal(v);}
 static void check(boolean b){if(!b)throw new AssertionError("check "+(count+1));count++;}
 public static void main(String[] args){
  var d=LocalDate.of(2026,12,14); var e=d.plusDays(2); var k="NSE_FO|123";
  var p=new Position(7,k,Side.LONG,25,e,d,n("100.00")); var s=new Position(7,k,Side.SHORT,25,e,d,n("100.00"));
  var m=new Settlement(k,d.plusDays(1),n("102.40"),false);
  var a=calculate(7,p,d.plusDays(1),m,true); var b=calculate(7,s,d.plusDays(1),m,true);
  check(a.variation().equals(n("60.00"))); check(a.cashCredit().equals(n("60.00"))); check(a.cashDebit().equals(n("0.00")));
  check(b.variation().equals(n("-60.00"))); check(b.cashDebit().equals(n("60.00"))); check(b.cashCredit().equals(n("0.00"))); check(a.variation().add(b.variation()).signum()==0);
  check(calculate(8,p,d.plusDays(1),m,true)==null);check(calculate(7,p,d.plusDays(1),m,false)==null);
  check(calculate(7,p,d,m,true)==null);check(calculate(7,p,d.plusDays(1),new Settlement("BSE_FO|123",d.plusDays(1),n("102.40"),false),true)==null);
  check(calculate(7,p,d.plusDays(1),new Settlement(k,d.plusDays(1),n("102.40"),true),true)==null);
  check(calculate(7,p,e,new Settlement(k,e,n("102.40"),false),true)==null);
  check(calculate(7,p,e,new Settlement(k,e,n("102.40"),true),true).finalSettlement());
  check(calculate(7,p,d.plusDays(1),new Settlement(k,d.plusDays(1),n("102.401"),false),true)==null);
  var opening=calculateOpening(7,p,d,new Settlement(k,d,n("99.00"),false),true);check(opening.cashDebit().equals(n("25.00")));
  check(calculateOpening(7,p,d,new Settlement(k,d,n("99.00"),true),true)==null);
  var p2=new Position(7,k,Side.LONG,25,e,d.plusDays(1),m.price());var fin=calculate(7,p2,e,new Settlement(k,e,n("101.00"),true),true);
  check(fin.variation().equals(n("-35.00")));check(a.variation().add(fin.variation()).equals(n("25.00")));
  System.out.println("FuturesMarkStandaloneChecks: "+count+"/"+count+" PASS");
 }
}
