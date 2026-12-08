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

/** Default-off HTTP boundary; no production service/source/worker registration. */
@RestController @RequestMapping("/orders/after-market")
@ConditionalOnProperty(name="investsmart.paper.amo.api-enabled",havingValue="true")
public class AfterMarketOrderController {
    private static final ObjectMapper JSON=JsonMapper.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();
    private final ObjectProvider<AfterMarketSubmissionGateway> submissions;private final ObjectProvider<AfterMarketOrders> orders;private final SecurityAccounts accounts;private final SecurityEvents events;
    public AfterMarketOrderController(ObjectProvider<AfterMarketOrders> orders,ObjectProvider<AfterMarketSubmissionGateway> submissions,SecurityAccounts accounts,SecurityEvents events){this.orders=orders;this.submissions=submissions;this.accounts=accounts;this.events=events;}
    private String account(Principal principal,HttpServletRequest request,String action,int limit){
        if(principal==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var user=accounts.user(principal.getName());user.requireActive();events.limit(action,user.getEmail(),request,limit,200,user.getId());return user.getEmail();
    }
    private AfterMarketOrders service(){var value=orders.getIfAvailable();if(value==null)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Paper after-market orders are unavailable.");return value;}
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Supply only the supported bounded order fields.");}
    private static void parameters(HttpServletRequest request,Set<String> allowed){if(!allowed.containsAll(request.getParameterMap().keySet())||request.getParameterMap().values().stream().anyMatch(v->v.length!=1))throw invalid();}
    private static int number(String text,int fallback){if(text==null)return fallback;if(!text.matches("[0-9]{1,5}"))throw invalid();return Integer.parseInt(text);}
    @GetMapping public List<AfterMarketOrders.Detail> list(Principal principal,HttpServletRequest request){
        String email=account(principal,request,"AMO_READ",60);parameters(request,Set.of("limit","offset"));
        int limit=number(request.getParameter("limit"),25),offset=number(request.getParameter("offset"),0);
        if(limit<1||limit>100||offset>10000)throw invalid();return service().list(email,limit,offset);
    }
    @GetMapping("/requests/{requestId}") public AfterMarketOrders.Detail inspectRequest(Principal principal,HttpServletRequest request,@PathVariable String requestId){
        String email=account(principal,request,"AMO_READ",60);parameters(request,Set.of());return service().inspectRequest(email,requestId);
    }
    @GetMapping("/{id}") public AfterMarketOrders.Detail inspect(Principal principal,HttpServletRequest request,@PathVariable String id){
        String email=account(principal,request,"AMO_READ",60);parameters(request,Set.of());return service().inspect(email,id);
    }
    @PostMapping public AfterMarketOrders.View submit(Principal principal,HttpServletRequest request,@RequestBody String body){
        String email=account(principal,request,"AMO_SUBMIT",30);parameters(request,Set.of());var input=submission(body);var gateway=submissions.getIfAvailable();return gateway==null?service().submit(email,input):gateway.submit(email,input);
    }
    @DeleteMapping("/{id}") public AfterMarketOrders.View cancel(Principal principal,HttpServletRequest request,@PathVariable String id){
        String email=account(principal,request,"AMO_CANCEL",30);parameters(request,Set.of());return service().cancel(email,id);
    }
    private static AfterMarketSubmission submission(String body){
        if(body==null||body.length()>2048)throw invalid();
        try{
            JsonNode value=JSON.readTree(body);if(value==null||!value.isObject()||value.size()!=5)throw invalid();
            var fields=Set.of("requestId","stockId","instrumentKey","quantity","limitPrice");
            for(String field:fields)if(!value.hasNonNull(field))throw invalid();
            if(!value.get("requestId").isTextual()||!value.get("instrumentKey").isTextual()||!value.get("stockId").isIntegralNumber()
                ||!value.get("stockId").canConvertToLong()||!value.get("quantity").isIntegralNumber()||!value.get("quantity").canConvertToInt()||!value.get("limitPrice").isNumber())throw invalid();
            return new AfterMarketSubmission(value.get("requestId").asText(),value.get("stockId").longValue(),value.get("instrumentKey").asText(),value.get("quantity").intValue(),value.get("limitPrice").decimalValue());
        }catch(ResponseStatusException failure){throw failure;}catch(RuntimeException failure){throw invalid();}
    }
}
