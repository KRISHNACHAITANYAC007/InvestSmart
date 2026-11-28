package com.example.investsmart.quant;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Offline Wilder RSI; a zero-gain/zero-loss state is explicitly undefined, never invented as 50. */
public final class RelativeStrengthIndex {
    public static final String POLICY = "rsi-wilder-reset-gap-state24-output12-flat-unavailable-v1";
    public enum Status { WARMUP, AVAILABLE, FLAT_WINDOW }
    public record Point(Instant availableAt, Status status, BigDecimal value) {
        public Point {
            if (availableAt == null || status == null || (status == Status.AVAILABLE
                    ? value == null || value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0
                    : value != null)) throw new IllegalArgumentException("Invalid RSI point.");
        }
    }

    private RelativeStrengthIndex() {}

    public static List<Point> calculate(QuantCandleSeries series, int period) {
        if (series == null || period < 1 || period > 1000) {
            throw new IllegalArgumentException("RSI requires a series and period 1-1000.");
        }
        var result = new ArrayList<Point>(series.bars().size());
        BigDecimal previousClose = null, averageGain = null, averageLoss = null;
        BigDecimal seedGain = BigDecimal.ZERO, seedLoss = BigDecimal.ZERO;
        Instant previousEnd = null;
        int changes = 0;
        var divisor = BigDecimal.valueOf(period);
        var retained = BigDecimal.valueOf(period - 1L);
        for (var bar : series.bars()) {
            if (previousEnd != null && !previousEnd.equals(bar.start())) {
                previousClose = null; averageGain = null; averageLoss = null;
                seedGain = BigDecimal.ZERO; seedLoss = BigDecimal.ZERO; changes = 0;
            }
            if (previousClose != null) {
                var delta = bar.close().subtract(previousClose);
                var gain = delta.max(BigDecimal.ZERO);
                var loss = delta.negate().max(BigDecimal.ZERO);
                if (averageGain == null) {
                    seedGain = seedGain.add(gain); seedLoss = seedLoss.add(loss);
                    if (++changes == period) {
                        averageGain = seedGain.divide(divisor,24,RoundingMode.HALF_EVEN);
                        averageLoss = seedLoss.divide(divisor,24,RoundingMode.HALF_EVEN);
                    }
                } else {
                    averageGain = averageGain.multiply(retained).add(gain).divide(divisor,24,RoundingMode.HALF_EVEN);
                    averageLoss = averageLoss.multiply(retained).add(loss).divide(divisor,24,RoundingMode.HALF_EVEN);
                }
            }
            Status status = Status.WARMUP;
            BigDecimal value = null;
            if (averageGain != null) {
                var total = averageGain.add(averageLoss);
                if (total.signum() == 0) status = Status.FLAT_WINDOW;
                else {
                    status = Status.AVAILABLE;
                    // Equivalent to 100-100/(1+RS), without dividing by zero average loss.
                    value = averageGain.multiply(BigDecimal.valueOf(100)).divide(total,12,RoundingMode.HALF_EVEN);
                }
            }
            result.add(new Point(bar.end(),status,value));
            previousClose = bar.close(); previousEnd = bar.end();
        }
        return List.copyOf(result);
    }
}
