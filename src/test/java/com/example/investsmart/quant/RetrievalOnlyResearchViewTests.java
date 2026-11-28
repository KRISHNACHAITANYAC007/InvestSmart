package com.example.investsmart.quant;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static com.example.investsmart.quant.RetrievalOnlyResearchView.*;
import static org.junit.jupiter.api.Assertions.*;

class RetrievalOnlyResearchViewTests {
    private final Instant open = Instant.parse("2026-11-25T03:45:00Z");
    private final Instant fetched = Instant.parse("2026-11-28T03:45:00Z");
    private UpstoxResearchCandleImporter.Snapshot snapshot(String close, Instant observedAt,
                                                          UpstoxResearchCandleImporter.Origin origin) {
        var value = new BigDecimal(close);
        var bar = new QuantCandleSeries.Bar(open,open.plusSeconds(60),value,value,value,value,BigDecimal.ONE);
        var series = new QuantCandleSeries("SYNTHETIC",Duration.ofMinutes(1),open.plusSeconds(600),List.of(bar));
        return new UpstoxResearchCandleImporter.Snapshot(series,observedAt,origin,"a".repeat(64));
    }
    private UpstoxResearchCandleImporter.Snapshot snapshot() {
        return snapshot("10.00",fetched,UpstoxResearchCandleImporter.Origin.SYNTHETIC_FIXTURE);
    }

    @Test void historicalCloseAndSeriesAsOfCannotBackdateObservedAvailability() {
        var data=snapshot();
        for (Instant cutoff : List.of(open.minusSeconds(1),open.plusSeconds(60),data.series().asOf(),fetched.minusNanos(1))) {
            var view=at(data,cutoff);
            assertEquals(Status.NOT_YET_OBSERVED,view.status());assertEquals(List.of(),view.bars());
            assertEquals(fetched,view.firstObservedAt());assertEquals(cutoff,view.knowledgeCutoff());
        }
    }

    @Test void inclusiveRetrievalBoundaryReleasesOnlyTheSuppliedImmutableRevision() {
        var data=snapshot();var view=at(data,fetched);
        assertEquals(Status.OBSERVED_AT_RETRIEVAL,view.status());
        assertEquals(data.series().bars(),view.bars());
        assertEquals(data.snapshotSha256(),view.snapshotSha256());
        assertEquals(data.series().contentSha256(),view.seriesSha256());
        assertEquals(new BigDecimal("10.00"),view.bars().getFirst().close());
        assertThrows(UnsupportedOperationException.class,()->view.bars().clear());
        assertEquals(view.bars(),at(data,fetched.plusSeconds(1)).bars());
    }

    @Test void laterRevisionCannotChangeEarlierSnapshotOrAppearBeforeItsOwnRetrieval() {
        var original=snapshot();
        var revised=snapshot("100.00",fetched.plusSeconds(3600),original.origin());
        var first=at(original,fetched);
        assertEquals(List.of(),at(revised,fetched).bars());
        assertNotEquals(first.snapshotSha256(),at(revised,fetched.plusSeconds(3600)).snapshotSha256());
        assertEquals(new BigDecimal("10.00"),first.bars().getFirst().close());
        assertEquals(first,at(original,fetched));
    }

    @Test void originLabelsCannotUpgradeRightsAdjustmentsOrPublicationEvidence() {
        for (var origin : UpstoxResearchCandleImporter.Origin.values()) {
            var data=snapshot("10.00",fetched,origin);
            assertEquals(Status.NOT_YET_OBSERVED,at(data,fetched.minusSeconds(1)).status());
            var view=at(data,fetched);
            assertEquals(origin,view.origin());assertFalse(view.researchReady());
            assertFalse(view.originalPublicationTimesVerified());assertEquals(AdjustmentBasis.UNKNOWN,view.adjustmentBasis());
            assertTrue(view.limitations().contains("DATA_RIGHTS_UNVERIFIED"));
            assertTrue(view.limitations().contains("SOURCE_AUTHENTICITY_UNVERIFIED"));
            assertThrows(UnsupportedOperationException.class,()->view.limitations().clear());
        }
    }

    @Test void rejectsInvalidViewsAndNullInputsInsteadOfTreatingThemAsAvailable() {
        var data=snapshot();
        assertThrows(IllegalArgumentException.class,()->at(null,fetched));
        assertThrows(IllegalArgumentException.class,()->at(data,null));
        assertThrows(IllegalArgumentException.class,()->new View(Status.OBSERVED_AT_RETRIEVAL,fetched.minusSeconds(1),fetched,
                data.snapshotSha256(),data.series().contentSha256(),data.origin(),data.series().bars()));
        assertThrows(IllegalArgumentException.class,()->new View(Status.NOT_YET_OBSERVED,fetched.minusSeconds(1),fetched,
                data.snapshotSha256(),data.series().contentSha256(),data.origin(),data.series().bars()));
        assertThrows(IllegalArgumentException.class,()->new View(Status.OBSERVED_AT_RETRIEVAL,fetched,fetched,
                "bad-hash",data.series().contentSha256(),data.origin(),data.series().bars()));
        assertThrows(IllegalArgumentException.class,()->new View(Status.OBSERVED_AT_RETRIEVAL,open,open,
                data.snapshotSha256(),data.series().contentSha256(),data.origin(),data.series().bars()));
    }
}
