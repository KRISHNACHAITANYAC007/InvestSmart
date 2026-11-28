package com.example.investsmart.quant;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/** Offline decoding only: no HTTP, credentials, Spring registration or data-rights grant. */
public final class UpstoxResearchCandleImporter {
    public static final String VERSION = "upstox-v3-intraday-import-v1";
    public static final int MAX_PAYLOAD_BYTES = 2_000_000;
    private static final JsonMapper JSON = JsonMapper.builder(JsonFactory.builder()
            .streamReadConstraints(StreamReadConstraints.builder()
                    .maxNestingDepth(8).maxNumberLength(64).maxStringLength(256).build())
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();

    public enum Unit { MINUTES, HOURS }
    /** Caller-supplied descriptive label; never an authorization decision. */
    public enum Origin { SYNTHETIC_FIXTURE, UPSTOX_RESPONSE_UNVERIFIED }

    public record Snapshot(QuantCandleSeries series, Instant fetchedAt, Origin origin,
                           String rawPayloadSha256) {
        public Snapshot {
            Objects.requireNonNull(series);
            Objects.requireNonNull(fetchedAt);
            Objects.requireNonNull(origin);
            if (fetchedAt.isBefore(series.asOf()) || rawPayloadSha256 == null
                    || !rawPayloadSha256.matches("[0-9a-f]{64}")) throw invalid();
        }

        public String parserVersion() { return VERSION; }
        /** Retrieval time is not historical publication/availability time. */
        public List<String> limitations() {
            return List.of("DATA_RIGHTS_UNVERIFIED", "ADJUSTMENTS_UNKNOWN", "SESSION_CALENDAR_UNVERIFIED",
                    "HISTORICAL_AVAILABILITY_UNKNOWN", "COVERAGE_UNCERTIFIED", "OPEN_INTEREST_NOT_IMPORTED");
        }
        public boolean researchReady() { return false; }
        public String snapshotSha256() {
            return sha256(VERSION + "\n" + origin.name() + "\n" + fetchedAt + "\n"
                    + rawPayloadSha256 + "\n" + series.contentSha256());
        }
    }

    /** Accepts one exact successful V3 candle response, not chart-cache entities or arbitrary URLs. */
    public Snapshot decode(String payload, String instrumentKey, Unit unit, int count,
                           Instant asOf, Instant fetchedAt, Origin origin) {
        if (payload == null || payload.length() > MAX_PAYLOAD_BYTES || unit == null
                || count < 1 || count > (unit == Unit.MINUTES ? 300 : 5)
                || asOf == null || fetchedAt == null || fetchedAt.isBefore(asOf) || origin == null) throw invalid();
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_PAYLOAD_BYTES) throw invalid();
        Duration interval = unit == Unit.MINUTES ? Duration.ofMinutes(count) : Duration.ofHours(count);
        try {
            JsonNode root = JSON.readTree(bytes);
            if (root == null || !root.isObject() || !root.path("status").isTextual()
                    || !"success".equals(root.path("status").textValue())) throw invalid();
            JsonNode candles = root.path("data").path("candles");
            if (!candles.isArray() || candles.isEmpty() || candles.size() > 10_000) throw invalid();
            var bars = new ArrayList<QuantCandleSeries.Bar>(candles.size());
            int direction = 0;
            Instant previous = null;
            for (JsonNode row : candles) {
                if (!row.isArray() || row.size() != 7 || !row.get(0).isTextual()) throw invalid();
                Instant start = OffsetDateTime.parse(row.get(0).textValue()).toInstant();
                BigDecimal open = number(row.get(1)), high = number(row.get(2)), low = number(row.get(3));
                BigDecimal close = number(row.get(4)), volume = number(row.get(5)), interest = number(row.get(6));
                if (interest.signum() < 0) throw invalid();
                if (previous != null) {
                    int step = Integer.signum(start.compareTo(previous));
                    if (step == 0 || direction != 0 && direction != step) throw invalid();
                    direction = step;
                }
                bars.add(new QuantCandleSeries.Bar(start, start.plus(interval), open, high, low, close, volume));
                previous = start;
            }
            // Provider responses may be newest-first. Never silently repair mixed order or duplicates.
            if (direction < 0) Collections.reverse(bars);
            return new Snapshot(new QuantCandleSeries(instrumentKey, interval, asOf, bars),
                    fetchedAt, origin, sha256(payload));
        } catch (Exception failure) {
            // Do not retain raw provider data, credentials or parser source snippets in errors.
            throw invalid();
        }
    }

    private static BigDecimal number(JsonNode node) {
        if (!node.isNumber()) throw invalid();
        BigDecimal value = node.decimalValue();
        if (value.precision() > 24 || value.scale() < -12 || value.scale() > 12) throw invalid();
        return value;
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Invalid or unsupported bounded research candle response.");
    }
}
