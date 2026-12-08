package com.example.investsmart.investment;

import com.example.investsmart.security.*;
import com.example.investsmart.trading.FuturesEarlyClosure;
import com.example.investsmart.trading.SecuredOptionEarlyClosure;
import com.example.investsmart.trading.SecuredOptionEarlyClosure.Kind;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Separately opt-in paper full-position closure; clients never supply execution evidence. */
@RestController @RequestMapping("/portfolio/saved-derivatives")
@ConditionalOnProperty(name={"investsmart.paper.derivatives.saved-api-enabled","investsmart.paper.derivatives.closure-api-enabled"},havingValue="true")
public class DerivativeClosureController {
    private final SavedDerivativeService saved;
    private final ObjectProvider<FuturesEarlyClosure> futures;
    private final ObjectProvider<SecuredOptionEarlyClosure> options;
    private final SecurityAccounts accounts;
    private final SecurityEvents events;
    public DerivativeClosureController(SavedDerivativeService saved,ObjectProvider<FuturesEarlyClosure> futures,
            ObjectProvider<SecuredOptionEarlyClosure> options,SecurityAccounts accounts,SecurityEvents events){
        this.saved=saved;this.futures=futures;this.options=options;this.accounts=accounts;this.events=events;
    }
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Closure accepts only the saved position identity.");}
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed paper closure is unavailable.");}
    private static ResponseStatusException terminal(){return new ResponseStatusException(HttpStatus.CONFLICT,"Position already terminal.");}
    private String authorize(Principal principal,HttpServletRequest request,String body){
        if(principal==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var user=accounts.user(principal.getName());user.requireActive();
        events.limit("SAVED_DERIVATIVE_CLOSE",user.getEmail(),request,15,60,user.getId());
        if(!request.getParameterMap().isEmpty()||(body!=null&&!body.isBlank()))throw invalid();
        return user.getEmail();
    }
    @PostMapping("/futures/{id}/close")
    public SavedDerivativeService.FutureDetail future(Principal principal,HttpServletRequest request,@PathVariable String id,@RequestBody(required=false) String body){
        String email=authorize(principal,request,body);
        var prior=saved.future(email,id);
        if("CLOSED".equals(prior.position().state()))return prior;
        if(!Set.of("OPEN","MARGIN_DEFICIT").contains(prior.position().state()))throw terminal();
        var service=futures.getIfAvailable();if(service==null)throw unavailable();
        service.close(email,id);
        var result=saved.future(email,id);
        if(!"CLOSED".equals(result.position().state()))throw unavailable();
        return result;
    }
    @PostMapping("/options/{kind}/{id}/close")
    public SavedDerivativeService.Option option(Principal principal,HttpServletRequest request,@PathVariable String kind,@PathVariable String id,@RequestBody(required=false) String body){
        String email=authorize(principal,request,body);
        Kind selected;try{selected=Kind.valueOf(kind);}catch(IllegalArgumentException rejected){throw invalid();}
        var prior=saved.option(email,selected,id);
        if("BOUGHT_BACK".equals(prior.state()))return prior;
        if(!"OPEN".equals(prior.state()))throw terminal();
        var service=options.getIfAvailable();if(service==null)throw unavailable();
        service.close(email,selected,id);
        var result=saved.option(email,selected,id);
        if(!"BOUGHT_BACK".equals(result.state()))throw unavailable();
        return result;
    }
}
