package com.example.investsmart.trading;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

/** Initial CASH equity LIMIT BUY/DAY request only. No account, fee, calendar or state selectors. */
public record AfterMarketSubmission(String requestId, long stockId, String instrumentKey, int quantity,
                                    BigDecimal limitPrice) {
    public static final String VERSION="amo-cash-equity-limit-buy-day-v1";
    public AfterMarketSubmission {
        if(requestId==null || !requestId.matches("[A-Za-z0-9-]{16,80}") || stockId<1
                || instrumentKey==null || !instrumentKey.matches("(NSE|BSE)_EQ\\|[A-Za-z0-9._:-]{1,100}")
                || quantity<1 || quantity>1_000_000 || limitPrice==null || limitPrice.signum()<=0
                || limitPrice.precision()>19 || limitPrice.scale()<0 || limitPrice.scale()>2
                || limitPrice.compareTo(new BigDecimal("10000000"))>0) {
            throw new IllegalArgumentException("Invalid bounded after-market limit-buy request.");
        }
        // Stable ASCII request keys across case-insensitive database collations.
        requestId=requestId.toLowerCase(Locale.ROOT);
        limitPrice=limitPrice.setScale(2);
    }
    /** Request ID identifies the attempt; fingerprint identifies its immutable economic payload. */
    public String payloadSha256() {
        String payload=String.join("\n",VERSION,Long.toString(stockId),instrumentKey,
                Integer.toString(quantity),limitPrice.toPlainString());
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(payload.getBytes(StandardCharsets.UTF_8)));}
        catch(NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
}
