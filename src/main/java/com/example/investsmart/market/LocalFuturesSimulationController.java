package com.example.investsmart.market;

import com.example.investsmart.security.*;
import com.example.investsmart.trading.*;
import jakarta.servlet.http.HttpServletRequest;
import java.math.*;
import java.security.Principal;
import java.time.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** Only explicit local owner scenario actions. No broker order endpoints. */
@RestController
@Profile("local-market-preview & !private-market & !prod & !production & !test")
@ConditionalOnProperty(name={"investsmart.local-futures.simulation-enabled","investsmart.private-market.futures-catalog-enabled"},havingValue="true")
@RequestMapping("/market/private/futures/simulation")
public class LocalFuturesSimulationController {
    private static final ObjectMapper JSON=JsonMapper.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
        .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    private final LocalFuturesSimulation simulation;private final PrivateFuturesCatalogController catalog;
    private final UpstoxMarketDataProvider provider;private final SecurityAccounts accounts;private final SecurityEvents events;
    private final Environment environment;
    public LocalFuturesSimulationController(LocalFuturesSimulation simulation,PrivateFuturesCatalogController catalog,
        UpstoxMarketDataProvider provider,SecurityAccounts accounts,SecurityEvents events,Environment environment){
        this.simulation=simulation;this.catalog=catalog;this.provider=provider;this.accounts=accounts;this.events=events;this.environment=environment;
    }
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid local futures simulation intent.");}
    private String owner(Principal p,HttpServletRequest r,boolean write,Set<String> allowed){
        if(p==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if(!LocalFuturesAccess.allowed(environment,r,p))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var u=accounts.user(p.getName());u.requireActive();
        events.limit(write?"LOCAL_FUTURES_SIM_WRITE":"LOCAL_FUTURES_SIM_READ",u.getEmail(),r,write?10:30,60,u.getId());
        if(!allowed.containsAll(r.getParameterMap().keySet())||r.getParameterMap().values().stream().anyMatch(v->v.length!=1))throw invalid();
        return u.getEmail();
    }
    static JsonNode input(String body,Set<String> keys){
        if(body==null||body.length()>2048)throw invalid();
        try{
            var n=JSON.readTree(body);if(n==null||!n.isObject()||n.size()!=keys.size())throw invalid();
            for(var k:keys)if(!n.path(k).isString())throw invalid();
            return n;
        }catch(RuntimeException rejected){throw invalid();}
    }
    static FuturesPositions.Request intent(JsonNode n){
        try{
            String id=n.path("requestId").asText(),units=n.path("units").asText(),key=n.path("instrumentKey").asText();
            if(!id.matches("[a-z0-9-]{16,80}")||!units.matches("[1-9][0-9]{0,6}")||!PrivateFuturesDisplay.validKey(key))throw invalid();
            return new FuturesPositions.Request(id,key,FuturesMarkPolicy.Side.valueOf(n.path("side").asText()),Integer.parseInt(units));
        }catch(IllegalArgumentException rejected){throw invalid();}
    }
    static BigDecimal decimal(String v){
        if(v==null||!v.matches("(0|[1-9][0-9]{0,16})([.][0-9]{1,2})?"))throw invalid();
        try{var amount=new BigDecimal(v).setScale(2);if(amount.signum()<=0)throw invalid();return amount;}
        catch(ArithmeticException rejected){throw invalid();}
    }
    private static LocalDate date(String v){try{if(!v.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw invalid();return LocalDate.parse(v);}catch(DateTimeException rejected){throw invalid();}}
    private static <T> ResponseEntity<T> view(T data){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(data);}
    @GetMapping public ResponseEntity<LocalFuturesSimulation.History> history(Principal p,HttpServletRequest r,@RequestParam(defaultValue="0") int offset){
        return view(simulation.history(owner(p,r,false,Set.of("offset")),offset));
    }
    @PostMapping(value="/preview",consumes="application/json") public ResponseEntity<LocalFuturesSimulation.Preview> preview(Principal p,HttpServletRequest r,@RequestBody String body){
        String email=owner(p,r,false,Set.of());var intent=intent(input(body,Set.of("requestId","instrumentKey","side","units")));
        var c=catalog.selectedForOwner(email,intent.contractKey());
        return view(simulation.preview(email,c,intent,provider.privateFuturesQuote(intent.contractKey())));
    }
    @PostMapping(value="/open",consumes="application/json") public ResponseEntity<LocalFuturesSimulation.View> open(Principal p,HttpServletRequest r,@RequestBody String body){
        String email=owner(p,r,true,Set.of());var n=input(body,Set.of("requestId","instrumentKey","side","units","confirmedPrice","confirmedTotal","policy"));
        var intent=intent(n);var price=decimal(n.path("confirmedPrice").asText());var total=decimal(n.path("confirmedTotal").asText());
        var recovered=simulation.recover(email,intent,price,total,n.path("policy").asText());if(recovered.isPresent())return view(recovered.get());
        var c=catalog.selectedForOwner(email,intent.contractKey());
        return view(simulation.open(email,c,intent,provider.privateFuturesQuote(intent.contractKey()),price,total,n.path("policy").asText()));
    }
    @PostMapping(value="/lots/preview",consumes="application/json")
    public ResponseEntity<LocalFuturesSimulation.Preview> previewLots(Principal p,HttpServletRequest r,@RequestBody String body){
        String email=owner(p,r,false,Set.of());var intent=intent(input(body,Set.of("requestId","instrumentKey","side","units")));
        var c=catalog.selectedForOwner(email,intent.contractKey());
        return view(simulation.previewLots(email,c,intent,provider.privateFuturesQuote(intent.contractKey())));
    }
    @PostMapping(value="/lots/open",consumes="application/json")
    public ResponseEntity<LocalFuturesSimulation.LotBatch> openLots(Principal p,HttpServletRequest r,@RequestBody String body){
        String email=owner(p,r,true,Set.of());var n=input(body,Set.of("requestId","instrumentKey","side","units","confirmedPrice","confirmedTotal","policy"));
        var intent=intent(n);var price=decimal(n.path("confirmedPrice").asText());var total=decimal(n.path("confirmedTotal").asText());String policy=n.path("policy").asText();
        var recovered=simulation.recoverLots(email,intent,price,total,policy);if(recovered.isPresent())return view(recovered.get());
        var c=catalog.selectedForOwner(email,intent.contractKey());
        return view(simulation.openLots(email,c,intent,provider.privateFuturesQuote(intent.contractKey()),price,total,policy));
    }
    @GetMapping("/lots/requests/{requestId}")
    public ResponseEntity<LocalFuturesSimulation.LotBatch> lotBatch(Principal p,HttpServletRequest r,@PathVariable String requestId){
        return view(simulation.lotBatch(owner(p,r,false,Set.of()),requestId));
    }
    @GetMapping("/limits")
    public ResponseEntity<List<LocalFuturesSimulation.LimitView>> limits(Principal p,HttpServletRequest r,@RequestParam(defaultValue="0") int offset){
        return view(simulation.limits(owner(p,r,false,Set.of("offset")),offset));
    }
    @PostMapping(value="/limits/create",consumes="application/json")
    public ResponseEntity<LocalFuturesSimulation.LimitView> createLimit(Principal p,HttpServletRequest r,@RequestBody String body){
        String email=owner(p,r,true,Set.of());var n=input(body,Set.of("requestId","instrumentKey","side","units","limitPrice"));
        var intent=intent(n);var price=decimal(n.path("limitPrice").asText());
        var saved=simulation.recoverLimitCreation(email,intent,price);if(saved.isPresent())return view(saved.get());
        return view(simulation.createLimit(email,catalog.selectedForOwner(email,intent.contractKey()),intent,price));
    }
    @GetMapping("/limits/{id}")
    public ResponseEntity<LocalFuturesSimulation.LimitView> limit(Principal p,HttpServletRequest r,@PathVariable String id){
        return view(simulation.limit(owner(p,r,false,Set.of()),id));
    }
    @GetMapping("/limits/{id}/preview")
    public ResponseEntity<LocalFuturesSimulation.Preview> previewLimit(Principal p,HttpServletRequest r,@PathVariable String id){
        String email=owner(p,r,false,Set.of());var saved=simulation.limit(email,id);
        if(!"PENDING".equals(saved.status()))throw invalid();
        return view(simulation.previewLimit(email,id,catalog.selectedForOwner(email,saved.instrumentKey()),provider.privateFuturesQuote(saved.instrumentKey())));
    }
    @PostMapping(value="/limits/{id}/fill",consumes="application/json")
    public ResponseEntity<LocalFuturesSimulation.LimitView> fillLimit(Principal p,HttpServletRequest r,@PathVariable String id,@RequestBody String body){
        String email=owner(p,r,true,Set.of());var n=input(body,Set.of("confirmedPrice","confirmedTotal","policy"));
        var price=decimal(n.path("confirmedPrice").asText());var total=decimal(n.path("confirmedTotal").asText());String policy=n.path("policy").asText();
        var recovered=simulation.recoverLimitFill(email,id,price,total,policy);if(recovered.isPresent())return view(recovered.get());
        var saved=simulation.limit(email,id);if(!"PENDING".equals(saved.status()))throw invalid();
        return view(simulation.fillLimit(email,id,catalog.selectedForOwner(email,saved.instrumentKey()),provider.privateFuturesQuote(saved.instrumentKey()),price,total,policy));
    }
    @PostMapping(value="/limits/{id}/cancel",consumes="application/json")
    public ResponseEntity<LocalFuturesSimulation.LimitView> cancelLimit(Principal p,HttpServletRequest r,@PathVariable String id,@RequestBody String body){
        String email=owner(p,r,true,Set.of());var n=input(body,Set.of("acknowledgement"));
        if(!"CANCEL_SIMULATED_LIMIT".equals(n.path("acknowledgement").asText()))throw invalid();
        return view(simulation.cancelLimit(email,id));
    }
    @GetMapping("/requests/{requestId}")
    public ResponseEntity<LocalFuturesSimulation.View> request(Principal p,HttpServletRequest r,@PathVariable String requestId){
        return view(simulation.positionByRequest(owner(p,r,false,Set.of()),requestId));
    }
    @GetMapping("/{id}") public ResponseEntity<LocalFuturesSimulation.View> position(Principal p,HttpServletRequest r,@PathVariable String id){
        return view(simulation.position(owner(p,r,false,Set.of()),id));
    }
    @GetMapping("/{id}/quote") public ResponseEntity<PrivateFuturesDisplay.Quote> quote(Principal p,HttpServletRequest r,@PathVariable String id){
        var position=simulation.position(owner(p,r,false,Set.of()),id);
        if(!Set.of("OPEN","MARGIN_DEFICIT").contains(position.status()))throw invalid();
        return view(provider.privateFuturesQuote(position.instrumentKey()));
    }
    @PostMapping(value="/{id}/close",consumes="application/json") public ResponseEntity<LocalFuturesSimulation.View> close(Principal p,HttpServletRequest r,@PathVariable String id,@RequestBody String body){
        String email=owner(p,r,true,Set.of());var price=decimal(input(body,Set.of("confirmedPrice")).path("confirmedPrice").asText());
        var position=simulation.position(email,id);
        if(position.closure()!=null)return view(simulation.close(email,id,null,price));
        return view(simulation.close(email,id,provider.privateFuturesQuote(position.instrumentKey()),price));
    }
    @PostMapping(value="/{id}/scenario-mark",consumes="application/json") public ResponseEntity<LocalFuturesSimulation.View> mark(Principal p,HttpServletRequest r,@PathVariable String id,@RequestBody String body){
        String email=owner(p,r,true,Set.of());var n=input(body,Set.of("date","scenarioPrice","acknowledgement"));
        if(!"SIMULATION_NOT_EXCHANGE_SETTLEMENT".equals(n.path("acknowledgement").asText()))throw invalid();
        return view(simulation.mark(email,id,date(n.path("date").asText()),decimal(n.path("scenarioPrice").asText())));
    }
}
