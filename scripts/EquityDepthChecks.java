import com.example.investsmart.market.EquityDepthPolicy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

public final class EquityDepthChecks {
    private static final Instant NOW=Instant.parse("2026-12-07T04:00:00Z");
    private static final String KEY="NSE_EQ|INE000000001";
    private static int count;
    private static EquityDepthPolicy.Level level(String price,long quantity){return new EquityDepthPolicy.Level(new BigDecimal(price),quantity);}
    private static void check(boolean pass){if(!pass)throw new AssertionError("depth check "+(count+1));count++;}
    private static EquityDepthPolicy.Observation obs(List<EquityDepthPolicy.Level> bids,List<EquityDepthPolicy.Level> asks){return new EquityDepthPolicy.Observation(KEY,NOW,bids,asks);}
    private static void unavailable(EquityDepthPolicy.Result result){check(result.status()==EquityDepthPolicy.Status.UNAVAILABLE&&result.bids().isEmpty()&&result.asks().isEmpty()&&result.observedAt()==null);}
    public static void main(String[] args){
        var bids=new ArrayList<>(List.of(level("100",10),level("99.95",20)));var asks=new ArrayList<>(List.of(level("100.05",15),level("100.10",25)));
        var snapshot=obs(bids,asks);var valid=EquityDepthPolicy.validate(KEY,true,true,snapshot,NOW);
        check(valid.status()==EquityDepthPolicy.Status.AVAILABLE);check(valid.bids().getFirst().price().equals(new BigDecimal("100.00")));check(valid.asks().getFirst().quantity()==15);check(valid.observedAt().equals(NOW));
        unavailable(EquityDepthPolicy.validate(KEY,false,true,snapshot,NOW));unavailable(EquityDepthPolicy.validate(KEY,true,false,snapshot,NOW));unavailable(EquityDepthPolicy.validate("BSE_EQ|INE000000001",true,true,snapshot,NOW));unavailable(EquityDepthPolicy.validate(KEY,true,true,null,NOW));
        for(var time:List.of(NOW.minusSeconds(60).minusNanos(1),NOW.plusNanos(1)))unavailable(EquityDepthPolicy.validate(KEY,true,true,new EquityDepthPolicy.Observation(KEY,time,bids,asks),NOW));
        unavailable(EquityDepthPolicy.validate(KEY,true,true,new EquityDepthPolicy.Observation(KEY,NOW.minusSeconds(60),bids,asks),NOW));
        check(EquityDepthPolicy.validate(KEY,true,true,new EquityDepthPolicy.Observation(KEY,NOW.minusSeconds(60).plusNanos(1),bids,asks),NOW).status()==EquityDepthPolicy.Status.AVAILABLE);
        for(var bad:List.of(List.of(level("100",10),level("100.00",20)),List.of(level("99",10),level("100",20)),List.of(level("100",0)),List.of(level("100",-1)),List.of(level("100.001",1)),List.of(level("0",1)),List.of(level("10000001",1)),List.of(level("100.05",1)),List.of(level("101",1)),Collections.<EquityDepthPolicy.Level>emptyList(),Collections.nCopies(21,level("100",1))))unavailable(EquityDepthPolicy.validate(KEY,true,true,obs(bad,asks),NOW));
        unavailable(EquityDepthPolicy.validate(KEY,true,true,obs(bids,List.of(level("100.10",1),level("100.05",1))),NOW));
        unavailable(EquityDepthPolicy.validate(KEY,true,true,obs(bids,null),NOW));
        bids.clear();asks.clear();check(valid.bids().size()==2&&valid.asks().size()==2);
        System.out.printf("Depth checks: %d; all passed%n",count);
    }
}
