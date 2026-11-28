package com.example.investsmart.quant;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

import static com.example.investsmart.quant.UpstoxResearchCandleImporter.*;
import static org.junit.jupiter.api.Assertions.*;

class UpstoxResearchCandleImporterTests {
    private final UpstoxResearchCandleImporter importer = new UpstoxResearchCandleImporter();
    private final Instant asOf = Instant.parse("2026-11-25T04:00:00Z");
    private String row(String time) { return "[\"" + time + "\",10.123456789012,12,9,11,0,0]"; }
    private String response(String... rows) { return "{\"status\":\"success\",\"data\":{\"candles\":[" + String.join(",", rows) + "]}}"; }
    private Snapshot decode(String body) {
        return importer.decode(body, "NSE_EQ|SYNTHETIC", Unit.MINUTES, 1, asOf,
                asOf.plusSeconds(10), Origin.SYNTHETIC_FIXTURE);
    }
    private String first() { return row("2026-11-25T09:15:00+05:30"); }
    private String second() { return row("2026-11-25T09:16:00+05:30"); }

    @Test void preservesOffsetExactPricesAndBarEndInsteadOfFetchTime() {
        var result = decode(response(first()));
        var bar = result.series().bars().getFirst();
        assertEquals(Instant.parse("2026-11-25T03:45:00Z"), bar.start());
        assertEquals(Instant.parse("2026-11-25T03:46:00Z"), bar.end());
        assertEquals(new BigDecimal("10.123456789012"), bar.open());
        assertEquals(0, bar.volume().signum());
        assertEquals(asOf.plusSeconds(10), result.fetchedAt());
        assertFalse(result.researchReady());
        assertTrue(result.limitations().contains("HISTORICAL_AVAILABILITY_UNKNOWN"));
        assertTrue(result.limitations().contains("DATA_RIGHTS_UNVERIFIED"));
        assertThrows(UnsupportedOperationException.class, () -> result.limitations().clear());
    }

    @Test void permitsOnlyMonotoneOrderAndNormalizesNewestFirstWithoutChangingContent() {
        var ascending = decode(response(first(), second()));
        var descending = decode(response(second(), first()));
        assertEquals(ascending.series(), descending.series());
        assertEquals(ascending.series().contentSha256(), descending.series().contentSha256());
        assertNotEquals(ascending.rawPayloadSha256(), descending.rawPayloadSha256());
        for (String body : List.of(response(first(), first()), response(first(), second(), first()),
                response(first(), row("2026-11-25T03:45:00Z")))) {
            assertThrows(IllegalArgumentException.class, () -> decode(body));
        }
    }

    @Test void doesNotInventPricesOrRepairMissingAndInvalidFields() {
        for (String body : List.of(response(), "{}", "null", response(first()).replace("success", "error"),
                response(first()).replace("10.123456789012", "\"10\""),
                response(first()).replace("10.123456789012", "null"),
                response(first()).replace(",0,0]", ",-1,0]"),
                response(first()).replace(",0,0]", ",0,-1]"),
                response(first()).replace(",0,0]", ",0]"),
                response(first()).replace(",12,9,11", ",9,9,11"),
                response(first()).replace("10.123456789012", "1e1000000"))) {
            assertThrows(IllegalArgumentException.class, () -> decode(body));
        }
    }

    @Test void rejectsOffsetlessOpenOverlappingAndFutureBars() {
        for (String body : List.of(response(row("2026-11-25T09:15:00")),
                response(row("2026-11-25T03:59:30Z")), response(row("2026-11-25T04:00:00Z")),
                response(first(), row("2026-11-25T03:45:30Z")))) {
            assertThrows(IllegalArgumentException.class, () -> decode(body));
        }
    }

    @Test void gapsRemainVisibleAndNoCalendarOrCoverageIsCertified() {
        var result = decode(response(first(), row("2026-11-25T09:20:00+05:30")));
        assertEquals(2, result.series().bars().size());
        assertEquals(1, result.series().noncontiguousTransitions());
        assertFalse(result.series().historicalCoverageCertified());
        assertFalse(result.researchReady());
    }

    @Test void bindsRawBytesAndMetadataSeparatelyFromCanonicalNumericContent() throws Exception {
        String body = response(first());
        var original = decode(body);
        assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(body.getBytes(StandardCharsets.UTF_8))), original.rawPayloadSha256());
        assertEquals(original.snapshotSha256(), decode(body).snapshotSha256());
        var whitespace = decode(" " + body);
        assertEquals(original.series(), whitespace.series());
        assertNotEquals(original.snapshotSha256(), whitespace.snapshotSha256());
        var relabeled = importer.decode(body, "NSE_EQ|SYNTHETIC", Unit.MINUTES, 1, asOf,
                asOf.plusSeconds(10), Origin.UPSTOX_RESPONSE_UNVERIFIED);
        assertNotEquals(original.snapshotSha256(), relabeled.snapshotSha256());
        assertFalse(relabeled.researchReady());
        var laterFetch = new Snapshot(original.series(), asOf.plusSeconds(20), original.origin(), original.rawPayloadSha256());
        assertNotEquals(original.snapshotSha256(), laterFetch.snapshotSha256());
    }

    @Test void boundsPayloadRowsJsonComplexityAndDuplicateKeysAndSanitizesErrors() {
        for (String body : List.of("x".repeat(MAX_PAYLOAD_BYTES + 1),
                response(first()).replace("\"status\":", "\"status\":\"error\",\"status\":"),
                response(first()) + "{}", "[".repeat(10) + "0" + "]".repeat(10),
                response(first()).replace("10.123456789012", "1".repeat(65)),
                response(java.util.Collections.nCopies(10_001, first()).toArray(String[]::new)),
                "{\"private\":\"SECRET_FIXTURE_MARKER")) {
            var error = assertThrows(IllegalArgumentException.class, () -> decode(body));
            assertFalse(error.getMessage().contains("SECRET_FIXTURE_MARKER"));
            assertNull(error.getCause());
        }
    }

    @Test void validatesIntervalAndMetadataBeforeImport() {
        for (int count : new int[]{0, -1, 301}) {
            assertThrows(IllegalArgumentException.class, () -> importer.decode(response(first()), "x",
                    Unit.MINUTES, count, asOf, asOf, Origin.SYNTHETIC_FIXTURE));
        }
        assertThrows(IllegalArgumentException.class, () -> importer.decode(response(first()), "x",
                Unit.HOURS, 6, asOf, asOf, Origin.SYNTHETIC_FIXTURE));
        assertThrows(IllegalArgumentException.class, () -> importer.decode(response(first()), "x",
                Unit.MINUTES, 1, asOf, asOf.minusSeconds(1), Origin.SYNTHETIC_FIXTURE));
        assertThrows(IllegalArgumentException.class, () -> decode(null));
        assertThrows(IllegalArgumentException.class, () -> importer.decode(response(first()), "x",
                null, 1, asOf, asOf, Origin.SYNTHETIC_FIXTURE));
        assertThrows(IllegalArgumentException.class, () -> importer.decode(response(first()), "x",
                Unit.MINUTES, 1, asOf, asOf, null));
    }
}
