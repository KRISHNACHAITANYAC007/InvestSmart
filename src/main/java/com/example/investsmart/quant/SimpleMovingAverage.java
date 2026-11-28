package com.example.investsmart.quant;

import java.math.*;
import java.time.Instant;
import java.util.*;

/** Offline close-price SMA. Conservative gap reset; no signal, order or data-rights assertion. */
public final class SimpleMovingAverage {
    public static final String POLICY="sma-close-reset-gap-scale12-half-even-v1";
    public enum Status { WARMUP, AVAILABLE }
    public record Point(Instant availableAt,Status status,BigDecimal value) {
        public Point {if(availableAt==null||status==null||(status==Status.AVAILABLE?value==null:value!=null))throw new IllegalArgumentException("Invalid indicator point");}
    }
    private SimpleMovingAverage(){}
    public static List<Point> calculate(QuantCandleSeries series,int period){
        if(series==null||period<1||period>1000)throw new IllegalArgumentException("SMA requires a series and period 1–1000");
        var result=new ArrayList<Point>();var window=new ArrayDeque<BigDecimal>();var sum=BigDecimal.ZERO;Instant previousEnd=null;
        for(var bar:series.bars()){
            if(previousEnd!=null&&!previousEnd.equals(bar.start())){window.clear();sum=BigDecimal.ZERO;}
            window.addLast(bar.close());sum=sum.add(bar.close());if(window.size()>period)sum=sum.subtract(window.removeFirst());
            boolean ready=window.size()==period;
            result.add(new Point(bar.end(),ready?Status.AVAILABLE:Status.WARMUP,ready?sum.divide(BigDecimal.valueOf(period),12,RoundingMode.HALF_EVEN):null));
            previousEnd=bar.end();
        }
        return List.copyOf(result);
    }
}
