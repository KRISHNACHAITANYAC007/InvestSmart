package com.example.investsmart.investment;

import com.example.investsmart.security.*;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.time.LocalDate;
import java.util.Set;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Default-off paper request management. No client evidence, broker order, coupon or maturity execution. */
@RestController @RequestMapping("/investments/listed-executions")
@ConditionalOnProperty(name="investsmart.paper.listed.api-enabled",havingValue="true")
public class ListedExecutionController {
    private final ObjectProvider<ListedExecutions> executions;
    private final SecurityAccounts accounts;private final SecurityEvents events;private final boolean writeEnabled;
    public ListedExecutionController(ObjectProvider<ListedExecutions> executions,SecurityAccounts accounts,SecurityEvents events,
            @Value("${investsmart.paper.listed.write-enabled:false}") boolean writeEnabled){
        this.executions=executions;this.accounts=accounts;this.events=events;this.writeEnabled=writeEnabled;
    }
    public record View(String id,String requestId,String product,String instrumentKey,String side,String units,String status,
        String price,String gross,String fees,String cash,LocalDate tradeDate,LocalDate settlementDate,LocalDate maturity){}
    static View posted(ListedExecutions.Posted p){
        var r=p.request();return new View(p.id(),r.requestId(),r.product().name(),r.key(),r.side().name(),Integer.toString(r.units()),"POSTED",
            p.price().toPlainString(),p.gross().toPlainString(),p.fees().toPlainString(),p.cash().toPlainString(),p.tradeDate(),p.settlementDate(),p.maturity());
    }
    static View pending(ListedExecutions.Pending p){
        var r=p.review().request();var e=p.review().evidence();
        return new View(p.id(),r.requestId(),r.product().name(),r.key(),r.side().name(),Integer.toString(r.units()),p.status(),
            e.price().toPlainString(),null,p.review().fees().toPlainString(),p.cash().toPlainString(),e.tradeDate(),e.settlementDate(),e.maturity());
    }
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid listed paper request.");}
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed listed paper operation unavailable.");}
    private ListedExecutions service(){var s=executions.getIfAvailable();if(s==null)throw unavailable();return s;}
    private String account(Principal p,HttpServletRequest r,boolean write){return account(p,r,write,Set.of());}
    private String account(Principal p,HttpServletRequest r,boolean write,Set<String> allowed){
        if(p==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var u=accounts.user(p.getName());u.requireActive();
        events.limit(write?"LISTED_MANAGE":"LISTED_READ",u.getEmail(),r,write?10:30,100,u.getId());
        if(r.getParameterMap().entrySet().stream().anyMatch(e->!allowed.contains(e.getKey())||e.getValue().length!=1))throw invalid();if(write&&!writeEnabled)throw unavailable();
        return u.getEmail();
    }
    static ListedExecutions.Request parse(String body){
        var v=SipScheduleController.input(body,Set.of("requestId","product","instrumentKey","side","units"));
        try{
            String units=v.get("units").asText();
            if(!units.matches("[1-9][0-9]{0,6}"))throw invalid();
            return new ListedExecutions.Request(v.get("requestId").asText(),ListedInvestmentPreview.Product.valueOf(v.get("product").asText()),
                v.get("instrumentKey").asText(),ListedExecutions.Side.valueOf(v.get("side").asText()),Integer.parseInt(units));
        }catch(IllegalArgumentException e){throw invalid();}
    }
    public record Page(List<View> rows,String next){}
    @GetMapping public Page savedHistory(Principal p,HttpServletRequest r){
        var email=account(p,r,false,Set.of("product","isin","after","limit"));
        ListedInvestmentPreview.Product type;
        try{type=ListedInvestmentPreview.Product.valueOf(r.getParameter("product"));}catch(IllegalArgumentException|NullPointerException e){throw invalid();}
        String limit=r.getParameter("limit");if(limit==null)limit="25";
        if(!limit.matches("[1-9][0-9]?"))throw invalid();
        var page=service().savedHistory(email,type,r.getParameter("isin"),r.getParameter("after"),Integer.parseInt(limit));
        return new Page(page.rows().stream().map(saved->saved.posted()!=null?posted(saved.posted()):pending(saved.pending())).toList(),page.next());
    }
    @GetMapping("/requests/{requestId}") public View inspectRequest(Principal p,HttpServletRequest r,@PathVariable String requestId){
        var email=account(p,r,false);var saved=service().inspectRequest(email,requestId);
        return saved.posted()!=null?posted(saved.posted()):pending(saved.pending());
    }
    @GetMapping("/{id}") public View inspect(Principal p,HttpServletRequest r,@PathVariable String id){
        var email=account(p,r,false);return posted(service().inspect(email,SipScheduleController.id(id).toString()));
    }
    @PostMapping(value="/stage",consumes="application/json") public View stage(Principal p,HttpServletRequest r,@RequestBody String body){
        var email=account(p,r,true);var req=parse(body);var s=service();s.stage(email,req);
        var saved=s.inspectRequest(email,req.requestId());return saved.posted()!=null?posted(saved.posted()):pending(saved.pending());
    }
    @PostMapping(value="/apply",consumes="application/json") public View apply(Principal p,HttpServletRequest r,@RequestBody String body){
        var email=account(p,r,true);return posted(service().apply(email,parse(body)));
    }
    @PostMapping(value="/cancel",consumes="application/json") public View cancel(Principal p,HttpServletRequest r,@RequestBody String body){
        var email=account(p,r,true);return pending(service().cancel(email,parse(body)));
    }
}
