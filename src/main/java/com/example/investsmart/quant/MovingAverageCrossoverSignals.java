package com.example.investsmart.quant;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Typed offline signal kernel. A crossing is neither an order nor evidence of a profitable strategy. */
public final class MovingAverageCrossoverSignals {
    public static final String POLICY = "ma-cross-strict-current-inclusive-previous-baseline-gap-v1";
    public enum Average { SMA, EMA }
    public enum Kind { WARMUP, BASELINE, NO_CROSS, CROSS_UP, CROSS_DOWN }
    public record Config(Average average, int fastPeriod, int slowPeriod) {
        public Config {
            if (average == null || fastPeriod < 1 || slowPeriod > 1000 || fastPeriod >= slowPeriod) {
                throw new IllegalArgumentException("Select SMA/EMA periods with 1 <= fast < slow <= 1000.");
            }
        }
        public String indicatorPolicy() {
            return average == Average.SMA ? SimpleMovingAverage.POLICY : ExponentialMovingAverage.POLICY;
        }
    }
    public record Point(Instant signalAt, Kind kind, BigDecimal fastValue, BigDecimal slowValue,
                        BigDecimal previousFastValue, BigDecimal previousSlowValue) {}

    private MovingAverageCrossoverSignals() {}

    public static List<Point> calculate(QuantCandleSeries series, Config config) {
        if (series == null || config == null) throw new IllegalArgumentException("A series and crossover configuration are required.");
        var fast = values(series,config.average(),config.fastPeriod());
        var slow = values(series,config.average(),config.slowPeriod());
        var output = new ArrayList<Point>(series.bars().size());
        BigDecimal previousFast = null, previousSlow = null;
        Instant previousEnd = null;
        for (int i = 0; i < series.bars().size(); i++) {
            var bar = series.bars().get(i);
            if (previousEnd != null && !previousEnd.equals(bar.start())) { previousFast = null; previousSlow = null; }
            var f = fast.get(i); var s = slow.get(i);
            Kind kind;
            if (f == null || s == null) kind = Kind.WARMUP;
            else if (previousFast == null || previousSlow == null) kind = Kind.BASELINE;
            else if (previousFast.compareTo(previousSlow) <= 0 && f.compareTo(s) > 0) kind = Kind.CROSS_UP;
            else if (previousFast.compareTo(previousSlow) >= 0 && f.compareTo(s) < 0) kind = Kind.CROSS_DOWN;
            else kind = Kind.NO_CROSS;
            output.add(new Point(bar.end(),kind,f,s,previousFast,previousSlow));
            if (f == null || s == null) { previousFast = null; previousSlow = null; }
            else { previousFast = f; previousSlow = s; }
            previousEnd = bar.end();
        }
        return List.copyOf(output);
    }

    private static List<BigDecimal> values(QuantCandleSeries series, Average average, int period) {
        // Stream.toList preserves null warmup entries; do not replace them with zero prices.
        return average == Average.SMA ? SimpleMovingAverage.calculate(series,period).stream().map(SimpleMovingAverage.Point::value).toList()
                : ExponentialMovingAverage.calculate(series,period).stream().map(ExponentialMovingAverage.Point::value).toList();
    }
}
