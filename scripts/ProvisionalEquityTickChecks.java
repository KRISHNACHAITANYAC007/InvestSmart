import com.example.investsmart.market.EquityListingClassification;
import com.example.investsmart.market.ProvisionalEquityTickPolicy;
import java.math.BigDecimal;

/** Generated fixture checks, never contact a broker or enable a financial source. */
public final class ProvisionalEquityTickChecks {
    private static int checks;
    private static BigDecimal d(String s) { return s == null ? null : new BigDecimal(s); }
    private static void check(boolean ok) { if (!ok) throw new AssertionError("Tick check " + (checks + 1)); checks++; }
    private static EquityListingClassification fixture(String exchange, String segment, String type, String tick, String hash) {
        return new EquityListingClassification(exchange, exchange+"_EQ|SYNTHETIC", "INE000000001", segment,
            type, "NORMAL", 1, 1, 100, d(tick), hash);
    }
    public static void main(String[] args) {
        var mode = ProvisionalEquityTickPolicy.Mode.ASSUME_PAISE_FOR_PREVIEW;
        String endpoint = ProvisionalEquityTickPolicy.SEARCH_V2, hash = "a".repeat(64);
        for (String exchange : new String[]{"NSE", "BSE"}) {
            String segment = exchange+"_EQ", key=segment+"|SYNTHETIC";
            var config = new ProvisionalEquityTickPolicy.Configuration(segment, mode);
            for (String[] pair : new String[][]{{"1","0.01"},{"5","0.05"},{"5.0","0.05"},{"10","0.10"},{"50","0.50"},{"100","1.00"}}) {
                var result = ProvisionalEquityTickPolicy.preview(config, endpoint, key, fixture(exchange,segment,"EQ",pair[0],hash), null).orElseThrow();
                check(result.inrTick().equals(d(pair[1])));
                check(!result.trustedForExecution() && result.authority().equals("PROVISIONAL_SYNTHETIC_ONLY"));
                check(result.instrumentKey().equals(key) && result.segment().equals(segment) && result.sourceSha256().equals(hash));
            }
            var sample = fixture(exchange,segment,"EQ","5",hash);
            check(ProvisionalEquityTickPolicy.preview(config,endpoint,key,sample,d("0.050")).isPresent());
            check(ProvisionalEquityTickPolicy.preview(config,endpoint,key,sample,d("5")).isEmpty());
            check(ProvisionalEquityTickPolicy.preview(new ProvisionalEquityTickPolicy.Configuration(segment,ProvisionalEquityTickPolicy.Mode.DISABLED),endpoint,key,sample,null).isEmpty());
            check(ProvisionalEquityTickPolicy.preview(config,"BOD",key,sample,null).isEmpty());
            check(ProvisionalEquityTickPolicy.preview(config,endpoint,key+"2",sample,null).isEmpty());
            check(ProvisionalEquityTickPolicy.preview(config,endpoint,key,null,null).isEmpty());
            check(ProvisionalEquityTickPolicy.preview(config,endpoint,key,fixture(exchange,segment,"FO","5",hash),null).isEmpty());
            check(ProvisionalEquityTickPolicy.preview(config,endpoint,key,fixture(exchange,"NSE_FO","EQ","5",hash),null).isEmpty());
            check(ProvisionalEquityTickPolicy.preview(config,endpoint,key,fixture(exchange,segment,"EQ","5","bad"),null).isEmpty());
            for (String raw : new String[]{null,"0","-5","0.5","5.01","1000000001","1E+100000","1E-100000","1234567890123456789"})
                check(ProvisionalEquityTickPolicy.preview(config,endpoint,key,fixture(exchange,segment,"EQ",raw,hash),null).isEmpty());
        }
        try { new ProvisionalEquityTickPolicy.Configuration("NSE_FO",mode); throw new AssertionError("unsupported scope"); }
        catch (IllegalArgumentException expected) { checks++; }
        System.out.println("Provisional tick checks: " + checks + " passed; no trusted execution permission");
    }
}
