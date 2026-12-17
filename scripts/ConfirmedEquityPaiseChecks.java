import com.example.investsmart.market.EquityListingClassification;
import com.example.investsmart.market.ProvisionalEquityTickPolicy;
import java.math.BigDecimal;

/** Developer-confirmed paise conversion for NSE_EQ/BSE_EQ; strictly offline and never order authority. */
public final class ConfirmedEquityPaiseChecks {
    private static int total;
    private static void test(boolean ok) {
        if (!ok) throw new AssertionError("Equity paise check " + (total + 1));
        total++;
    }
    public static void main(String[] args) {
        for (String segment : new String[]{"NSE_EQ", "BSE_EQ"}) {
            String exchange = segment.substring(0, 3), key = segment + "|SYNTHETIC";
            var config = new ProvisionalEquityTickPolicy.Configuration(
                    segment, ProvisionalEquityTickPolicy.Mode.ASSUME_PAISE_FOR_PREVIEW);
            for (String raw : new String[]{"1", "5", "10", "50", "100"}) {
                var listing = new EquityListingClassification(exchange, key, "INE000000001",
                        segment, "EQ", "NORMAL", 1, 1, 100, new BigDecimal(raw), "a".repeat(64));
                var preview = ProvisionalEquityTickPolicy.preview(
                        config, ProvisionalEquityTickPolicy.SEARCH_V2, key, listing, null).orElseThrow();
                test(preview.inrTick().compareTo(new BigDecimal(raw).movePointLeft(2)) == 0);
                test(!preview.trustedForExecution());
                test("PROVISIONAL_SYNTHETIC_ONLY".equals(preview.authority()));
            }
            var fno = new EquityListingClassification(exchange, key, "INE000000001",
                    segment, "FO", "NORMAL", 1, 1, 100, new BigDecimal("5"), "a".repeat(64));
            test(ProvisionalEquityTickPolicy.preview(config,
                    ProvisionalEquityTickPolicy.SEARCH_V2, key, fno, null).isEmpty());
        }
        System.out.println("PASS: " + total + " offline paise conversion, execution denial, and F&O rejection checks");
    }
}
