package com.example.investsmart.trading;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

/** Immutable initial CASH limit-buy basket request; no source, fee, owner or balance selectors. */
public record BasketSubmission(String requestId, List<PaperBasketPreview.Leg> legs) {
    public static final String VERSION = "basket-cash-equity-limit-buy-day-v1";

    public BasketSubmission {
        if (requestId == null || !requestId.matches("[A-Za-z0-9-]{16,80}")) {
            throw new IllegalArgumentException("Invalid basket request ID.");
        }
        requestId = requestId.toLowerCase(Locale.ROOT);
        legs = PaperBasketPreview.definition(legs);
    }

    /** Order is intentional: persisted leg ordinals and retry payloads must agree. */
    public String payloadSha256() {
        var payload = new StringBuilder(VERSION).append('\n').append(legs.size());
        for (var leg : legs) {
            payload.append('\n').append(leg.stockId()).append('\n').append(leg.instrumentKey())
                    .append('\n').append(leg.quantity()).append('\n').append(leg.limitPrice().toPlainString());
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(payload.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
