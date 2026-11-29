package com.example.investsmart.quant;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Candidate timing only: no fills, holdings, cash, user orders or affordability decisions. */
public final class NextBarExecutionPlan {
    public static final String POLICY = "next-contiguous-open-zero-latency-gap-cancel-v1";
    public enum Status { CANDIDATE_NEXT_OPEN, NO_NEXT_BAR, GAP_CANCELLED }
    public record Intent(int signalBarIndex, Instant signalAt, ResearchExecutionSettings.Side side,
                         Status status, Instant candidateAt, BigDecimal referenceOpen) {}
    public record Plan(String policyVersion, String requestSha256, List<Intent> intents) {
        public Plan { intents = List.copyOf(intents); }
        public boolean researchReady() { return false; }
    }
    private NextBarExecutionPlan() {}
    public static Plan prepare(OfflineResearchRequest request) {
        if (request == null) throw new IllegalArgumentException("An offline research request is required.");
        var signals = MovingAverageCrossoverSignals.calculate(request.series(),request.strategy());
        var bars = request.series().bars();
        var intents = new ArrayList<Intent>();
        for (int i = 0; i < signals.size(); i++) {
            var signal = signals.get(i);
            if (signal.kind() != MovingAverageCrossoverSignals.Kind.CROSS_UP
                    && signal.kind() != MovingAverageCrossoverSignals.Kind.CROSS_DOWN) continue;
            var side = signal.kind() == MovingAverageCrossoverSignals.Kind.CROSS_UP
                    ? ResearchExecutionSettings.Side.BUY : ResearchExecutionSettings.Side.SELL;
            if (i + 1 == bars.size()) {
                intents.add(new Intent(i,signal.signalAt(),side,Status.NO_NEXT_BAR,null,null));
            } else if (!bars.get(i).end().equals(bars.get(i+1).start())) {
                intents.add(new Intent(i,signal.signalAt(),side,Status.GAP_CANCELLED,null,null));
            } else {
                var next = bars.get(i+1);
                // At the shared timestamp, prior-bar close is ordered before next-bar open.
                // Zero latency is an explicit simulation assumption, not market-execution realism.
                intents.add(new Intent(i,signal.signalAt(),side,Status.CANDIDATE_NEXT_OPEN,next.start(),next.open()));
            }
        }
        return new Plan(POLICY,request.contentSha256(),intents);
    }
}
