package com.example.investsmart.market;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/** Upstox confirmed NSE_EQ/BSE_EQ tick_size is paise (17 Dec 2026; raw 5 = INR 0.05).
 * Unit conversion is verified, but the input remains an untrusted/offline preview.
 * Not a source adapter, bean, or financial order contract. No F&O extrapolation.
 * Existing mode name is retained to avoid changing private feature gating. */
public final class ProvisionalEquityTickPolicy {
    public static final String SEARCH_V2 = "/v2/instruments/search";
    public enum Mode { DISABLED, ASSUME_PAISE_FOR_PREVIEW }
    public record Configuration(String segment, Mode mode) {
        public Configuration {
            if (!("NSE_EQ".equals(segment) || "BSE_EQ".equals(segment)) || mode == null)
                throw new IllegalArgumentException("Unsupported provisional equity tick configuration.");
        }
    }
    /** Distinct type from trusted BrokerOrderRules.Terms; never use to authorize orders. */
    public record Preview(String segment, String instrumentKey, BigDecimal inrTick, String sourceSha256) {
        public String authority() { return "PROVISIONAL_SYNTHETIC_ONLY"; }
        public boolean trustedForExecution() { return false; }
    }
    private ProvisionalEquityTickPolicy() {}

    public static Optional<Preview> preview(Configuration config, String endpoint, String expectedKey,
                                            EquityListingClassification observation, BigDecimal reviewedInrTick) {
        if (config == null || config.mode() != Mode.ASSUME_PAISE_FOR_PREVIEW || !SEARCH_V2.equals(endpoint)
                || observation == null || expectedKey == null || !expectedKey.equals(observation.instrumentKey())
                || !config.segment().equals(observation.segment()) || !"EQ".equals(observation.instrumentType())
                || !(observation.exchange() + "_EQ").equals(config.segment())
                || !expectedKey.matches(config.segment() + "\\|[A-Z0-9]{1,100}")
                || observation.sourceSha256() == null || !observation.sourceSha256().matches("[0-9a-f]{64}"))
            return Optional.empty();
        BigDecimal raw = observation.rawTickSize();
        if (raw == null || raw.signum() <= 0 || raw.precision() > 18 || raw.scale() < -8 || raw.scale() > 8)
            return Optional.empty();
        try {
            BigDecimal tick = raw.movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY);
            if (tick.signum() <= 0 || tick.compareTo(new BigDecimal("10000000")) > 0
                    || (reviewedInrTick != null && tick.compareTo(reviewedInrTick) != 0)) return Optional.empty();
            return Optional.of(new Preview(config.segment(), expectedKey, tick, observation.sourceSha256()));
        } catch (ArithmeticException invalid) {
            return Optional.empty();
        }
    }
}
