package com.example.investsmart.market;

import com.example.investsmart.security.SecurityAccounts;
import com.example.investsmart.security.SecurityEvents;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.time.Instant;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Read-only owner catalog, restricted to explicit private or ordinary local preview. */
@RestController
@Profile({"private-market","local-market-preview & !prod & !production & !test"})
@ConditionalOnProperty(name="investsmart.private-market.futures-catalog-enabled",havingValue="true")
@RequestMapping("/market/private/futures")
public class PrivateFuturesCatalogController {
    private final UpstoxMarketDataProvider provider;
    private final SecurityAccounts accounts;
    private final SecurityEvents events;
    private final Environment environment;
    private record Catalog(String owner,Instant receivedAt,List<PrivateFuturesCatalog.Contract> contracts){}
    private volatile Catalog latest;
    public PrivateFuturesCatalogController(UpstoxMarketDataProvider provider,SecurityAccounts accounts,SecurityEvents events,Environment environment){
        this.provider=provider;this.accounts=accounts;this.events=events;this.environment=environment;
    }
    record View(String source,Instant receivedAt,String priceStatus,List<PrivateFuturesCatalog.Contract> contracts){}
    record Chart(String instrumentKey,String period,List<PrivateFuturesDisplay.Candle> history){}
    @GetMapping public ResponseEntity<View> search(Principal principal,HttpServletRequest request,@RequestParam String symbol){
        if(principal==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if(!LocalFuturesAccess.allowed(environment,request,principal))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var user=accounts.user(principal.getName());user.requireActive();
        events.limit("PRIVATE_FUTURES_CATALOG_READ",user.getEmail(),request,6,30,user.getId());
        if(!PrivateFuturesCatalog.validSymbol(symbol)||request.getParameterMap().size()!=1
            ||request.getParameterValues("symbol").length!=1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var contracts=provider.privateFuturesContracts(symbol);
        Instant now=Instant.now();latest=new Catalog(user.getEmail(),now,contracts);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .body(new View("UPSTOX_INSTRUMENT_SEARCH",now,"ON_DEMAND",contracts));
    }
    private void requireSelected(Principal principal,HttpServletRequest request,String key,int parameterCount){
        if(principal==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if(!LocalFuturesAccess.allowed(environment,request,principal))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var user=accounts.user(principal.getName());user.requireActive();
        events.limit("PRIVATE_FUTURES_DISPLAY_READ",user.getEmail(),request,20,60,user.getId());
        if(request.getParameterMap().size()!=parameterCount||request.getParameterMap().values().stream().anyMatch(v->v.length!=1)
            ||!PrivateFuturesDisplay.validKey(key))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        selectedForOwner(user.getEmail(),key);
    }
    PrivateFuturesCatalog.Contract selectedForOwner(String email,String key){
        var snapshot=latest;
        if(snapshot==null||!snapshot.owner().equals(email)||snapshot.receivedAt().isBefore(Instant.now().minusSeconds(900)))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Search the contract again.");
        return snapshot.contracts().stream().filter(v->v.instrumentKey().equals(key)&&!v.expiry().isBefore(java.time.LocalDate.now(PrivateFuturesDisplay.INDIA)))
            .findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.CONFLICT,"Search the contract again."));
    }
    @GetMapping("/quote") public ResponseEntity<PrivateFuturesDisplay.Quote> quote(Principal principal,HttpServletRequest request,@RequestParam String instrumentKey){
        requireSelected(principal,request,instrumentKey,1);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(provider.privateFuturesQuote(instrumentKey));
    }
    @GetMapping("/chart") public ResponseEntity<Chart> chart(Principal principal,HttpServletRequest request,@RequestParam String instrumentKey,@RequestParam String period){
        requireSelected(principal,request,instrumentKey,2);
        if(!PrivateFuturesDisplay.validPeriod(period))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Chart(instrumentKey,period,provider.privateFuturesCandles(instrumentKey,period)));
    }
    @GetMapping("/depth") public ResponseEntity<PrivateFuturesDepth.View> depth(Principal principal,HttpServletRequest request,@RequestParam String instrumentKey){
        requireSelected(principal,request,instrumentKey,1);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(provider.privateFuturesDepth(instrumentKey));
    }
}
