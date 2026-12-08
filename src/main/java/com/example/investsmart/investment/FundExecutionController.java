package com.example.investsmart.investment;

import com.example.investsmart.security.*;
import jakarta.servlet.http.HttpServletRequest;
import java.math.*;
import java.security.Principal;
import java.time.LocalDate;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** Applies only independently reviewed, already settled paper executions. Never submits an order or accepts NAV evidence. */
@RestController @RequestMapping("/investments/fund-executions")
@ConditionalOnProperty(name="investsmart.paper.funds.api-enabled",havingValue="true")
public class FundExecutionController {
    private static final ObjectMapper JSON=JsonMapper.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
        .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    private final ObjectProvider<FundExecutions> funds;private final SecurityAccounts accounts;private final SecurityEvents events;
    public FundExecutionController(ObjectProvider<FundExecutions> funds,SecurityAccounts accounts,SecurityEvents events){
        this.funds=funds;this.accounts=accounts;this.events=events;
    }
    public record View(String id,String requestId,String scheme,String action,String requested,String units,String gross,String fees,String cash,String unusedBudget,LocalDate navDate,LocalDate settlementDate){}
    private static View view(FundExecutions.Posted p){
        return new View(p.id(),p.requestId(),p.scheme(),p.action().name(),
            p.requested().setScale(p.action()==FundExecutionPolicy.Action.PURCHASE?2:6,RoundingMode.UNNECESSARY).toPlainString(),
            p.units().setScale(6,RoundingMode.UNNECESSARY).toPlainString(),p.gross().setScale(2,RoundingMode.UNNECESSARY).toPlainString(),
            p.fees().setScale(2,RoundingMode.UNNECESSARY).toPlainString(),p.cash().setScale(2,RoundingMode.UNNECESSARY).toPlainString(),
            p.unusedBudget().setScale(2,RoundingMode.UNNECESSARY).toPlainString(),p.navDate(),p.settlementDate());
    }
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid paper fund request.");}
    private FundExecutions service(){var s=funds.getIfAvailable();if(s==null)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed paper fund execution unavailable.");return s;}
    private String authorize(Principal principal,HttpServletRequest request,boolean write){return authorize(principal,request,write,Set.of());}
    private String authorize(Principal principal,HttpServletRequest request,boolean write,Set<String> allowed){
        if(principal==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var u=accounts.user(principal.getName());u.requireActive();
        events.limit(write?"FUND_APPLY":"FUND_READ",u.getEmail(),request,write?10:30,100,u.getId());
        if(!allowed.containsAll(request.getParameterMap().keySet())||request.getParameterMap().values().stream().anyMatch(v->v.length!=1))throw invalid();
        return u.getEmail();
    }
    static String directKey(String key){if(key==null||!key.matches("[a-z0-9-]{16,80}")||key.startsWith("sip-"))throw invalid();return key;}
    static FundExecutions.Request parse(String body){
        if(body==null||body.length()>2048)throw invalid();
        try{
            var v=JSON.readTree(body);var keys=Set.of("requestId","scheme","action","amount");
            if(v==null||!v.isObject()||v.size()!=keys.size())throw invalid();
            for(String key:keys)if(!v.hasNonNull(key)||!v.get(key).isTextual())throw invalid();
            var action=FundExecutionPolicy.Action.valueOf(v.get("action").asText());String amount=v.get("amount").asText();
            String pattern=action==FundExecutionPolicy.Action.PURCHASE?"(0|[1-9][0-9]{0,16})([.][0-9]{1,2})?":"(0|[1-9][0-9]{0,12})([.][0-9]{1,6})?";
            if(!amount.matches(pattern))throw invalid();
            return new FundExecutions.Request(directKey(v.get("requestId").asText()),v.get("scheme").asText(),action,new BigDecimal(amount));
        }catch(RuntimeException rejected){throw invalid();}
    }
    public record Page(java.util.List<View> executions,boolean hasMore){}
    private static int pageNumber(String value,int fallback){
        if(value==null)return fallback;
        if(!value.matches("[0-9]{1,5}"))throw invalid();
        return Integer.parseInt(value);
    }
    @GetMapping public Page history(Principal p,HttpServletRequest r){
        String email=authorize(p,r,false,Set.of("scheme","offset","limit"));
        var page=service().history(email,r.getParameter("scheme"),pageNumber(r.getParameter("offset"),0),pageNumber(r.getParameter("limit"),25));
        return new Page(page.executions().stream().map(FundExecutionController::view).toList(),page.hasMore());
    }
    @GetMapping("/{id}") public View inspect(Principal p,HttpServletRequest r,@PathVariable String id){
        String email=authorize(p,r,false);if(id==null||!id.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw invalid();
        return view(service().inspect(email,id));
    }
    @GetMapping("/requests/{requestId}") public View inspectRequest(Principal p,HttpServletRequest r,@PathVariable String requestId){
        String email=authorize(p,r,false);return view(service().inspectRequest(email,directKey(requestId)));
    }
    @PostMapping(consumes="application/json") public View apply(Principal p,HttpServletRequest r,@RequestBody String body){
        String email=authorize(p,r,true);var request=parse(body);return view(service().apply(email,request));
    }
}
