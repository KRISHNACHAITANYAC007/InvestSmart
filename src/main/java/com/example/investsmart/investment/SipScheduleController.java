package com.example.investsmart.investment;

import com.example.investsmart.security.*;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** Schedule intent and management only: no execution, payment, recurrence inference or NAV input. */
@RestController @RequestMapping("/investments/sip-schedules")
@ConditionalOnProperty(name="investsmart.paper.sips.api-enabled",havingValue="true")
public class SipScheduleController {
    private static final ObjectMapper JSON=JsonMapper.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
        .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    private final ObjectProvider<SipSchedules> schedules;
    private final SecurityAccounts accounts;private final SecurityEvents events;
    public SipScheduleController(ObjectProvider<SipSchedules> schedules,SecurityAccounts accounts,SecurityEvents events){
        this.schedules=schedules;this.accounts=accounts;this.events=events;
    }
    public record View(UUID id,String scheme,String amount,String revision,boolean active,LocalDate nextDue){}
    public record Page(List<View> schedules,UUID nextCursor){}
    private static View view(SipSchedules.Schedule s){return new View(s.id(),s.scheme(),s.amount().toPlainString(),Long.toString(s.revision()),s.active(),s.nextDue());}
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid SIP management request.");}
    private SipSchedules service(){var s=schedules.getIfAvailable();if(s==null)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"SIP management unavailable.");return s;}
    private String account(Principal p,HttpServletRequest r,boolean write,Set<String> allowed){
        if(p==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var user=accounts.user(p.getName());user.requireActive();
        events.limit(write?"SIP_MANAGE":"SIP_READ",user.getEmail(),r,write?15:30,100,user.getId());
        if(!allowed.containsAll(r.getParameterMap().keySet())||r.getParameterMap().values().stream().anyMatch(v->v.length!=1))throw invalid();
        return user.getEmail();
    }
    static UUID id(String v){if(v==null||!v.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw invalid();return UUID.fromString(v);}
    static JsonNode input(String body,Set<String> keys){
        if(body==null||body.length()>2048)throw invalid();
        try{var v=JSON.readTree(body);if(v==null||!v.isObject()||v.size()!=keys.size())throw invalid();
            for(String key:keys)if(!v.hasNonNull(key)||!v.get(key).isTextual())throw invalid();
            return v;
        }catch(RuntimeException rejected){throw invalid();}
    }
    static BigDecimal amount(String v){if(v==null||!v.matches("(0|[1-9][0-9]{0,16})([.][0-9]{1,2})?"))throw invalid();var n=new BigDecimal(v);if(n.signum()<=0)throw invalid();return n;}
    static long revision(String v){if(v==null||!v.matches("0|[1-9][0-9]{0,18}"))throw invalid();try{return Long.parseLong(v);}catch(NumberFormatException rejected){throw invalid();}}
    static LocalDate date(String v){if(v==null||!v.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw invalid();try{return LocalDate.parse(v);}catch(java.time.DateTimeException rejected){throw invalid();}}
    @GetMapping public Page list(Principal p,HttpServletRequest r){
        var email=account(p,r,false,Set.of("after","limit"));String after=r.getParameter("after"),limit=r.getParameter("limit");
        if(limit!=null&&!limit.matches("[0-9]{1,2}"))throw invalid();
        var page=service().list(email,after==null?null:id(after),limit==null?25:Integer.parseInt(limit));
        return new Page(page.schedules().stream().map(SipScheduleController::view).toList(),page.nextCursor());
    }
    @GetMapping("/{id}") public View inspect(Principal p,HttpServletRequest r,@PathVariable String id){return view(service().inspect(account(p,r,false,Set.of()),id(id)));}
    public record OccurrenceView(UUID scheduleId,LocalDate due,String revision,String scheme,String amount,String requestId,
        LocalDate navDate,LocalDate nextDue,String status,String fundId,Integer lastFailure){}
    public record OccurrencePage(List<OccurrenceView> occurrences,LocalDate nextCursor){}
    private static OccurrenceView view(SipSchedules.Occurrence o){
        return new OccurrenceView(o.scheduleId(),o.due(),Long.toString(o.revision()),o.scheme(),o.amount().toPlainString(),o.requestId(),
            o.navDate(),o.nextDue(),o.status(),o.fundId(),o.lastFailure());
    }
    @GetMapping("/{id}/occurrences") public OccurrencePage occurrences(Principal p,HttpServletRequest r,@PathVariable String id){
        var email=account(p,r,false,Set.of("before","limit"));String before=r.getParameter("before"),limit=r.getParameter("limit");
        if(limit!=null&&!limit.matches("[1-9][0-9]?"))throw invalid();
        var page=service().occurrences(email,id(id),before==null?null:date(before),limit==null?25:Integer.parseInt(limit));
        return new OccurrencePage(page.occurrences().stream().map(SipScheduleController::view).toList(),page.nextCursor());
    }
    @GetMapping("/{id}/occurrences/{due}") public OccurrenceView occurrence(Principal p,HttpServletRequest r,@PathVariable String id,@PathVariable String due){
        return view(service().inspectOccurrence(account(p,r,false,Set.of()),id(id),date(due)));
    }
    @PostMapping(consumes="application/json") public View create(Principal p,HttpServletRequest r,@RequestBody String body){
        var email=account(p,r,true,Set.of());var v=input(body,Set.of("id","scheme","amount","firstDue"));
        return view(service().create(email,id(v.get("id").asText()),v.get("scheme").asText(),amount(v.get("amount").asText()),date(v.get("firstDue").asText())));
    }
    @PostMapping(value="/{id}/revise",consumes="application/json") public View revise(Principal p,HttpServletRequest r,@PathVariable String id,@RequestBody String body){
        var email=account(p,r,true,Set.of());var v=input(body,Set.of("revision","amount","nextDue"));
        return view(service().revise(email,id(id),revision(v.get("revision").asText()),amount(v.get("amount").asText()),date(v.get("nextDue").asText())));
    }
    @PostMapping(value="/{id}/cancel",consumes="application/json") public View cancel(Principal p,HttpServletRequest r,@PathVariable String id,@RequestBody String body){
        var email=account(p,r,true,Set.of());var v=input(body,Set.of("revision"));
        return view(service().cancel(email,id(id),revision(v.get("revision").asText())));
    }
}
