package com.example.investsmart.market;

import com.example.investsmart.repository.WatchlistRepository;
import com.example.investsmart.security.SecurityAccounts;
import com.example.investsmart.security.SecurityEvents;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Default-off, display-only depth for one active owner's saved watchlist instrument. */
@RestController @RequestMapping("/market/depth")
@ConditionalOnProperty(name="investsmart.paper.depth.api-enabled",havingValue="true")
public class OwnedEquityDepthController {
    /** Unregistered adapter boundary. Permission and normal-session evidence must be established server-side. */
    public interface Source { Evidence observation(String instrumentKey,Instant now); }
    public record Evidence(boolean authorized,boolean normalSession,EquityDepthPolicy.Observation observation){}
    public record Level(String price,String quantity){}
    public record View(String instrumentKey,String status,Instant observedAt,List<Level> bids,List<Level> asks){}
    private final WatchlistRepository watchlists;private final SecurityAccounts accounts;private final SecurityEvents events;
    private final ObjectProvider<Source> source;private final boolean sourceEnabled;
    public OwnedEquityDepthController(WatchlistRepository watchlists,SecurityAccounts accounts,SecurityEvents events,
            ObjectProvider<Source> source,@Value("${investsmart.paper.depth.source-enabled:false}") boolean sourceEnabled){
        this.watchlists=watchlists;this.accounts=accounts;this.events=events;this.source=source;this.sourceEnabled=sourceEnabled;
    }
    private static View empty(String key,String status){return new View(key,status,null,List.of(),List.of());}
    private static Level level(EquityDepthPolicy.Level level){return new Level(level.price().toPlainString(),Long.toString(level.quantity()));}
    static boolean supported(String key){return key!=null&&key.matches("(?:NSE_EQ\\|IN[A-Z0-9]{10}|BSE_EQ\\|(?:IN[A-Z0-9]{10}|[0-9]{6}))");}
    static View evaluate(String key,Evidence evidence,Instant now){
        if(!supported(key))return empty(key,"UNSUPPORTED");
        if(evidence==null||!evidence.authorized()||!evidence.normalSession()||evidence.observation()==null||now==null)return empty(key,"UNAVAILABLE");
        var observation=evidence.observation();
        if(!key.equals(observation.instrumentKey())||observation.observedAt()==null||observation.observedAt().isAfter(now))return empty(key,"UNAVAILABLE");
        if(!observation.observedAt().isAfter(now.minusSeconds(60)))return empty(key,"STALE");
        var result=EquityDepthPolicy.validate(key,true,true,observation,now);
        if(result.status()!=EquityDepthPolicy.Status.AVAILABLE)return empty(key,"UNAVAILABLE");
        return new View(key,"AVAILABLE",result.observedAt(),result.bids().stream().map(OwnedEquityDepthController::level).toList(),
            result.asks().stream().map(OwnedEquityDepthController::level).toList());
    }
    @GetMapping("/{stockId}") public View read(Principal principal,HttpServletRequest request,@PathVariable long stockId){
        if(principal==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var user=accounts.user(principal.getName());user.requireActive();
        events.limit("EQUITY_DEPTH_READ",user.getEmail(),request,20,100,user.getId());
        if(stockId<1||!request.getParameterMap().isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var item=watchlists.findByUserIdAndStockId(user.getId(),stockId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        var stock=item.getStock();
        if(stock==null||!Long.valueOf(stockId).equals(stock.getId()))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        String key=stock.getInstrumentKey();
        if(!supported(key))return empty(key,"UNSUPPORTED");
        if(!sourceEnabled)return empty(key,"UNAVAILABLE");
        try{
            var adapter=source.getIfAvailable();
            if(adapter==null)return empty(key,"UNAVAILABLE");
            return evaluate(key,adapter.observation(key,Instant.now()),Instant.now());
        }catch(RuntimeException unavailable){return empty(key,"UNAVAILABLE");}
    }
}
