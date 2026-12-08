package com.example.investsmart.trading;

import com.example.investsmart.security.*;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** Default-off owned API. Neither quote injection nor worker invocation is exposed. */
@RestController @RequestMapping("/alerts/price")
@ConditionalOnProperty(name="investsmart.paper.alerts.api-enabled",havingValue="true")
public class PriceAlertController {
    private static final ObjectMapper JSON=JsonMapper.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
        .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();
    public record Alert(UUID id,String requestId,long stockId,String instrumentKey,String condition,String threshold,Instant createdAt,Instant expiresAt,String state,long revision,Instant lastAccepted){}
    public record Notice(UUID alertId,String instrumentKey,String condition,String threshold,String price,Instant observedAt,Instant triggeredAt){}
    private record Create(String requestId,long stockId,PriceAlertPolicy.Condition condition,BigDecimal threshold,Instant expiry){}
    private final ObjectProvider<PriceAlerts> alerts;private final SecurityAccounts accounts;private final SecurityEvents events;
    public PriceAlertController(ObjectProvider<PriceAlerts> alerts,SecurityAccounts accounts,SecurityEvents events){this.alerts=alerts;this.accounts=accounts;this.events=events;}
    private String account(Principal principal,HttpServletRequest request,String action,int limit){
        if(principal==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var user=accounts.user(principal.getName());user.requireActive();events.limit(action,user.getEmail(),request,limit,200,user.getId());return user.getEmail();
    }
    private PriceAlerts service(){var value=alerts.getIfAvailable();if(value==null)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Price alerts are unavailable.");return value;}
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Supply supported bounded alert fields only.");}
    private static void params(HttpServletRequest request,Set<String> allowed){if(!allowed.containsAll(request.getParameterMap().keySet())||request.getParameterMap().values().stream().anyMatch(v->v.length!=1))throw invalid();}
    private static int number(String value,int fallback,int max){if(value==null)return fallback;if(!value.matches("[0-9]{1,6}"))throw invalid();int n=Integer.parseInt(value);if(n>max)throw invalid();return n;}
    private static UUID id(String value){if(value==null||!value.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"))throw invalid();return UUID.fromString(value);}
    private static Alert view(PriceAlerts.View v){var s=v.snapshot();var d=s.definition();return new Alert(d.id(),v.requestId(),v.stockId(),d.instrumentKey(),d.condition().name(),d.threshold().toPlainString(),d.createdAt(),d.expiresAt(),s.state().name(),s.revision(),s.lastAccepted());}
    private static Notice notice(PriceAlerts.Notification n){return new Notice(n.alertId(),n.instrumentKey(),n.condition().name(),n.threshold().toPlainString(),n.price().toPlainString(),n.observedAt(),n.triggeredAt());}
    @GetMapping public List<Alert> list(Principal principal,HttpServletRequest request){
        var email=account(principal,request,"PRICE_ALERT_READ",60);params(request,Set.of("limit","offset"));
        int limit=number(request.getParameter("limit"),25,100);if(limit<1)throw invalid();
        return service().list(email,limit,number(request.getParameter("offset"),0,100000)).stream().map(PriceAlertController::view).toList();
    }
    @GetMapping("/notifications") public List<Notice> notifications(Principal principal,HttpServletRequest request){
        var email=account(principal,request,"PRICE_ALERT_READ",60);params(request,Set.of("limit","offset"));
        int limit=number(request.getParameter("limit"),25,100);if(limit<1)throw invalid();
        return service().notifications(email,limit,number(request.getParameter("offset"),0,100000)).stream().map(PriceAlertController::notice).toList();
    }
    @GetMapping("/requests/{requestId}") public Alert inspectRequest(Principal principal,HttpServletRequest request,@PathVariable String requestId){
        var email=account(principal,request,"PRICE_ALERT_READ",60);params(request,Set.of());return view(service().inspectRequest(email,requestId));
    }
    @GetMapping("/{id}") public Alert inspect(Principal principal,HttpServletRequest request,@PathVariable String id){
        var email=account(principal,request,"PRICE_ALERT_READ",60);params(request,Set.of());return view(service().inspect(email,id(id)));
    }
    @PostMapping public Alert create(Principal principal,HttpServletRequest request,@RequestBody String body){
        var email=account(principal,request,"PRICE_ALERT_CREATE",30);params(request,Set.of());var c=input(body);
        return view(service().create(email,c.requestId(),c.stockId(),c.condition(),c.threshold(),c.expiry()));
    }
    @DeleteMapping("/{id}") public Alert cancel(Principal principal,HttpServletRequest request,@PathVariable String id){
        var email=account(principal,request,"PRICE_ALERT_CANCEL",30);params(request,Set.of());return view(service().cancel(email,id(id)));
    }
    private static Create input(String body){
        if(body==null||body.length()>2048)throw invalid();
        try{
            var v=JSON.readTree(body);if(v==null||!v.isObject()||v.size()!=5)throw invalid();
            for(var field:Set.of("requestId","stockId","condition","threshold","expiresAt"))if(!v.hasNonNull(field))throw invalid();
            if(!v.get("requestId").isString()||!v.get("stockId").isIntegralNumber()||!v.get("stockId").canConvertToLong()||
                !v.get("condition").isString()||!v.get("threshold").isNumber()||!v.get("expiresAt").isString())throw invalid();
            String time=v.get("expiresAt").asText();if(!time.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z"))throw invalid();
            Instant expiry=Instant.parse(time);if(!expiry.toString().equals(time))throw invalid();
            return new Create(v.get("requestId").asText(),v.get("stockId").longValue(),PriceAlertPolicy.Condition.valueOf(v.get("condition").asText()),v.get("threshold").decimalValue(),expiry);
        }catch(RuntimeException failure){throw invalid();}
    }
}
