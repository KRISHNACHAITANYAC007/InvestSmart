package com.example.investsmart.trading;

import com.example.investsmart.security.*;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** Opt-in owned basket boundary; source preparation is never supplied by a client. */
@RestController @RequestMapping("/orders/baskets")
@ConditionalOnProperty(name="investsmart.paper.baskets.api-enabled",havingValue="true")
public class BasketOrderController {
    private static final ObjectMapper JSON=JsonMapper.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
        .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();
    private final ObjectProvider<BasketOrders> orders;
    private final ObjectProvider<BasketSubmissionGateway> gateway;
    private final SecurityAccounts accounts;private final SecurityEvents events;
    public BasketOrderController(ObjectProvider<BasketOrders> orders,ObjectProvider<BasketSubmissionGateway> gateway,SecurityAccounts accounts,SecurityEvents events){
        this.orders=orders;this.gateway=gateway;this.accounts=accounts;this.events=events;
    }
    private String account(Principal principal,HttpServletRequest request,String action,int limit){
        if(principal==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var user=accounts.user(principal.getName());user.requireActive();
        events.limit(action,user.getEmail(),request,limit,200,user.getId());return user.getEmail();
    }
    private BasketOrders service(){var value=orders.getIfAvailable();if(value==null)throw unavailable();return value;}
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed basket execution is unavailable.");}
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Supply only supported basket fields.");}
    private static void params(HttpServletRequest request,Set<String> allowed){
        if(!allowed.containsAll(request.getParameterMap().keySet())||request.getParameterMap().values().stream().anyMatch(v->v.length!=1))throw invalid();
    }
    private static int number(String value,int fallback){if(value==null)return fallback;if(!value.matches("[0-9]{1,5}"))throw invalid();return Integer.parseInt(value);}
    private static String id(String value){if(value==null||!value.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw invalid();return value;}
    @GetMapping public List<BasketOrders.SavedBasket> list(Principal principal,HttpServletRequest request){
        var email=account(principal,request,"BASKET_READ",60);params(request,Set.of("limit","offset"));
        int limit=number(request.getParameter("limit"),25),offset=number(request.getParameter("offset"),0);
        if(limit<1||limit>25||offset>10000)throw invalid();return service().list(email,limit,offset);
    }
    @GetMapping("/requests/{requestId}") public BasketOrders.SavedBasket inspectRequest(Principal principal,HttpServletRequest request,@PathVariable String requestId){
        var email=account(principal,request,"BASKET_READ",60);params(request,Set.of());return service().inspectRequest(email,requestId);
    }
    @GetMapping("/{id}") public BasketOrders.SavedBasket inspect(Principal principal,HttpServletRequest request,@PathVariable String id){
        var email=account(principal,request,"BASKET_READ",60);params(request,Set.of());return service().inspect(email,id(id));
    }
    @PostMapping(consumes="application/json") public BasketOrders.SavedBasket submit(Principal principal,HttpServletRequest request,@RequestBody String body){
        var email=account(principal,request,"BASKET_SUBMIT",30);params(request,Set.of());var input=submission(body);
        var service=service();var prior=service.replay(email,input);if(prior.isPresent())return service.inspect(email,prior.get().id());
        var source=gateway.getIfAvailable();if(source==null)throw unavailable();
        return service.inspect(email,source.submit(email,input).id());
    }
    @DeleteMapping("/{id}") public BasketOrders.SavedBasket cancel(Principal principal,HttpServletRequest request,@PathVariable String id){
        var email=account(principal,request,"BASKET_CANCEL",30);params(request,Set.of());var service=service();
        return service.inspect(email,service.cancel(email,id(id)).id());
    }
    static BasketSubmission submission(String body){
        if(body==null||body.length()>8192)throw invalid();
        try{
            var v=JSON.readTree(body);
            if(v==null||!v.isObject()||v.size()!=2||!v.hasNonNull("requestId")||!v.get("requestId").isTextual()||!v.hasNonNull("legs")||!v.get("legs").isArray()||v.get("legs").size()<1||v.get("legs").size()>10)throw invalid();
            var legs=new ArrayList<PaperBasketPreview.Leg>();
            for(var l:v.get("legs")){
                if(!l.isObject()||l.size()!=4)throw invalid();
                for(String key:Set.of("stockId","instrumentKey","quantity","limitPrice"))if(!l.hasNonNull(key))throw invalid();
                if(!l.get("stockId").isIntegralNumber()||!l.get("stockId").canConvertToLong()||!l.get("instrumentKey").isTextual()||
                    !l.get("quantity").isIntegralNumber()||!l.get("quantity").canConvertToInt()||!l.get("limitPrice").isNumber())throw invalid();
                legs.add(new PaperBasketPreview.Leg(l.get("stockId").longValue(),l.get("instrumentKey").asText(),l.get("quantity").intValue(),l.get("limitPrice").decimalValue()));
            }
            return new BasketSubmission(v.get("requestId").asText(),legs);
        }catch(RuntimeException rejected){throw invalid();}
    }
}
