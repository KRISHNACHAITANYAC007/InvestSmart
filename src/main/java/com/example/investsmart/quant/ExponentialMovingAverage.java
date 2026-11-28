package com.example.investsmart.quant;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Offline EMA kernel. Bar-end time is not a claim of original historical publication time. */
public final class ExponentialMovingAverage {
    public static final String POLICY = "ema-close-sma-seed-reset-gap-state24-output12-half-even-v1";
    public enum Status { WARMUP, AVAILABLE }
    public record Point(Instant availableAt, Status status, BigDecimal value) {
        public Point {
            if (availableAt == null || status == null || (status == Status.AVAILABLE ? value == null : value != null)) {
                throw new IllegalArgumentException("Invalid EMA point.");
            }
        }
    }

    private ExponentialMovingAverage() {}

    public static List<Point> calculate(QuantCandleSeries series, int period) {
        if (series == null || period < 1 || period > 1000) {
            throw new IllegalArgumentException("EMA requires a series and period 1-1000.");
        }
        var output = new ArrayList<Point>(series.bars().size());
        var seedSum = BigDecimal.ZERO;
        BigDecimal ema = null;
        int count = 0;
        Instant previousEnd = null;
        var divisor = BigDecimal.valueOf(period + 1L);
        var retainedWeight = BigDecimal.valueOf(period - 1L);
        for (var bar : series.bars()) {
            if (previousEnd != null && !previousEnd.equals(bar.start())) {
                seedSum = BigDecimal.ZERO; ema = null; count = 0;
            }
            if (ema == null) {
                seedSum = seedSum.add(bar.close());
                if (++count == period) ema = seedSum.divide(BigDecimal.valueOf(period),24,RoundingMode.HALF_EVEN);
            } else {
                // Algebraically alpha=2/(period+1), without prematurely rounding alpha.
                ema = bar.close().multiply(BigDecimal.TWO).add(ema.multiply(retainedWeight))
                        .divide(divisor,24,RoundingMode.HALF_EVEN);
            }
            output.add(new Point(bar.end(), ema == null ? Status.WARMUP : Status.AVAILABLE,
                    ema == null ? null : ema.setScale(12,RoundingMode.HALF_EVEN)));
            previousEnd = bar.end();
        }
        return List.copyOf(output);
    }
}
