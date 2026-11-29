package com.example.investsmart.quant;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Pure offline input, not an owned API request or research-data authorization. */
public record OfflineResearchRequest(QuantCandleSeries series, MovingAverageCrossoverSignals.Config strategy,
                                     ResearchExecutionSettings execution, int units) {
    public static final String POLICY = "offline-fixed-unit-crossover-request-v1";
    public OfflineResearchRequest {
        if (series == null || strategy == null || execution == null || units < 1 || units > 1_000_000) {
            throw new IllegalArgumentException("Invalid bounded offline research request.");
        }
    }
    public boolean researchReady() { return false; }
    public String contentSha256() {
        String text = String.join("\n",POLICY,series.contentSha256(),MovingAverageCrossoverSignals.POLICY,
                strategy.indicatorPolicy(),strategy.average().name(),Integer.toString(strategy.fastPeriod()),
                Integer.toString(strategy.slowPeriod()),ResearchExecutionSettings.POLICY,
                execution.initialCapital().toPlainString(),Integer.toString(execution.maxPositionBps()),
                Integer.toString(execution.slippageBps()),Integer.toString(execution.feeBps()),
                execution.feeCap().toPlainString(),Integer.toString(units));
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
}
