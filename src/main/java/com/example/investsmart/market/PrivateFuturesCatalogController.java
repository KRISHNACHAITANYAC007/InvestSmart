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
    public PrivateFuturesCatalogController(UpstoxMarketDataProvider provider,SecurityAccounts accounts,SecurityEvents events,Environment environment){
        this.provider=provider;this.accounts=accounts;this.events=events;this.environment=environment;
    }
    record View(String source,Instant receivedAt,String priceStatus,List<PrivateFuturesCatalog.Contract> contracts){}
    @GetMapping public ResponseEntity<View> search(Principal principal,HttpServletRequest request,@RequestParam String symbol){
        if(principal==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if(!LocalFuturesAccess.allowed(environment,request,principal))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var user=accounts.user(principal.getName());user.requireActive();
        events.limit("PRIVATE_FUTURES_CATALOG_READ",user.getEmail(),request,6,30,user.getId());
        if(!PrivateFuturesCatalog.validSymbol(symbol)||request.getParameterMap().size()!=1
            ||request.getParameterValues("symbol").length!=1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var contracts=provider.privateFuturesContracts(symbol);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .body(new View("UPSTOX_INSTRUMENT_SEARCH",Instant.now(),"UNAVAILABLE",contracts));
    }
}
