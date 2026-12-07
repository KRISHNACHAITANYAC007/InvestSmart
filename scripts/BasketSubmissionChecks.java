import com.example.investsmart.trading.BasketSubmission;
import com.example.investsmart.trading.PaperBasketPreview;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class BasketSubmissionChecks {
    private static int checks;
    private static void check(boolean ok) { if (!ok) throw new AssertionError("Basket request check " + (checks+1)); checks++; }
    private static void invalid(Runnable action) {
        try { action.run(); } catch (IllegalArgumentException expected) { checks++; return; }
        throw new AssertionError("Invalid request accepted");
    }
    private static PaperBasketPreview.Leg leg(long id, String key, int qty, String price) {
        return new PaperBasketPreview.Leg(id, key, qty, new BigDecimal(price));
    }
    public static void main(String[] args) {
        String key = "BASKET-REQUEST-0001";
        var a = leg(1,"NSE_EQ|ONE",2,"100");
        var b = leg(2,"BSE_EQ|TWO",1,"40.00");
        var input = new ArrayList<>(List.of(a,b));
        var request = new BasketSubmission(key,input);
        input.clear();
        check(request.legs().size()==2);
        check(request.requestId().equals("basket-request-0001"));
        check(request.payloadSha256().matches("[0-9a-f]{64}"));
        check(request.payloadSha256().equals(new BasketSubmission(key.toLowerCase(java.util.Locale.ROOT),List.of(leg(1,"NSE_EQ|ONE",2,"100.00"),b)).payloadSha256()));
        check(request.payloadSha256().equals(new BasketSubmission("basket-request-0002",List.of(a,b)).payloadSha256()));
        check(!request.payloadSha256().equals(new BasketSubmission(key,List.of(b,a)).payloadSha256()));
        check(!request.payloadSha256().equals(new BasketSubmission(key,List.of(leg(1,"NSE_EQ|ONE",3,"100"),b)).payloadSha256()));
        check(!request.payloadSha256().equals(new BasketSubmission(key,List.of(leg(1,"NSE_EQ|ONE",2,"100.01"),b)).payloadSha256()));
        check(!request.payloadSha256().equals(new BasketSubmission(key,List.of(leg(3,"NSE_EQ|ONE",2,"100"),b)).payloadSha256()));
        check(!request.payloadSha256().equals(new BasketSubmission(key,List.of(leg(1,"NSE_EQ|OTHER",2,"100"),b)).payloadSha256()));
        check(!request.payloadSha256().equals(new BasketSubmission(key,List.of(a)).payloadSha256()));
        invalid(()->new BasketSubmission("short",List.of(a)));
        invalid(()->new BasketSubmission(key,List.of()));
        invalid(()->new BasketSubmission(key,List.of(a,a)));
        invalid(()->new BasketSubmission(key,List.of(a,leg(2,"NSE_EQ|ONE",1,"10"))));
        invalid(()->new BasketSubmission(key,null));
        System.out.println("Basket submission checks passed: " + checks);
    }
}
