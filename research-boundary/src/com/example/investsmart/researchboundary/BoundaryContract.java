package com.example.investsmart.researchboundary;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;

/** Input governance only. No strategy, ledger, provider, application or database API. */
public final class BoundaryContract {
    private BoundaryContract() {}
    static final Set<String> KEYS = Set.of("schema", "sourceKind", "sourceId", "rights", "generatedAt",
            "asOf", "initialVirtualCapital", "seed", "adjustments", "universe", "sha256");
    public record Validated(String sha256, int rows, String capital, int seed) {}
    public static String digest(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (Exception unavailable) { throw new IllegalStateException("DIGEST_UNAVAILABLE"); }
    }
    public static Validated validate(byte[] manifest, byte[] data) {
        if (manifest.length > 4096 || data.length > 65536) throw invalid();
        Map<String,String> values = new HashMap<>();
        for (String line : new String(manifest, StandardCharsets.US_ASCII).split("\n")) {
            int at = line.indexOf('=');
            if (at <= 0 || at != line.lastIndexOf('=') || line.length() > 256) throw invalid();
            String key = line.substring(0, at), value = line.substring(at + 1);
            if (!KEYS.contains(key) || value.isBlank() || values.putIfAbsent(key, value) != null) throw invalid();
        }
        if (!values.keySet().equals(KEYS) || !"boundary-v1".equals(values.get("schema"))
                || !"SYNTHETIC".equals(values.get("sourceKind"))
                || !"generated-fixture-v1".equals(values.get("sourceId"))
                || !"SYNTHETIC_NO_MARKET_DATA".equals(values.get("rights"))
                || !"NONE_SYNTHETIC".equals(values.get("adjustments"))
                || !"SYNTHETIC_FIXED".equals(values.get("universe"))) throw invalid();
        String sha = digest(data);
        if (!sha.equals(values.get("sha256"))) throw invalid();
        Instant asOf = utc(values.get("asOf"));
        if (utc(values.get("generatedAt")).isAfter(asOf)) throw invalid();
        String capital = values.get("initialVirtualCapital");
        if (!capital.matches("[0-9]{1,12}\\.[0-9]{2}") || new BigDecimal(capital).signum() <= 0) throw invalid();
        String seedText = values.get("seed");
        if (!seedText.matches("[0-9]{1,9}")) throw invalid();
        int seed = Integer.parseInt(seedText);
        String[] lines = new String(data, StandardCharsets.US_ASCII).split("\n");
        if (lines.length < 2 || lines.length > 1001 || !lines[0].equals("event_time,available_at,value")) throw invalid();
        Instant previous = null;
        for (int i = 1; i < lines.length; i++) {
            String[] fields = lines[i].split(",", -1);
            if (fields.length != 3 || !fields[2].matches("[0-9]{1,12}\\.[0-9]{2}")) throw invalid();
            Instant event = utc(fields[0]), available = utc(fields[1]);
            if ((previous != null && !event.isAfter(previous)) || available.isBefore(event)
                    || available.isAfter(asOf)) throw invalid();
            previous = event;
        }
        return new Validated(sha, lines.length - 1, capital, seed);
    }
    private static Instant utc(String text) {
        if (!text.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z")) throw invalid();
        try { return Instant.parse(text); } catch (RuntimeException bad) { throw invalid(); }
    }
    private static IllegalArgumentException invalid() { return new IllegalArgumentException("RESEARCH_INPUT_REJECTED"); }
}
