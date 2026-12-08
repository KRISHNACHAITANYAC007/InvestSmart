package com.example.investsmart.investment;

import com.example.investsmart.security.*;
import com.example.investsmart.trading.SecuredOptionEarlyClosure.Kind;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Default-off API for saved lifecycle inspection only. No provider or mutation endpoint. */
@RestController @RequestMapping("/portfolio/saved-derivatives")
@ConditionalOnProperty(name="investsmart.paper.derivatives.saved-api-enabled",havingValue="true")
public class SavedDerivativeController {
    private final SavedDerivativeService service;private final SecurityAccounts accounts;private final SecurityEvents events;
    public SavedDerivativeController(SavedDerivativeService service,SecurityAccounts accounts,SecurityEvents events){this.service=service;this.accounts=accounts;this.events=events;}
    private String account(Principal principal,HttpServletRequest request){
        if(principal==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var user=accounts.user(principal.getName());user.requireActive();
        events.limit("SAVED_DERIVATIVE_READ",user.getEmail(),request,10,30,user.getId());return user.getEmail();
    }
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid saved derivative request.");}
    private static void params(HttpServletRequest request,Set<String> allowed){
        if(!allowed.containsAll(request.getParameterMap().keySet())||request.getParameterMap().values().stream().anyMatch(v->v.length!=1))throw invalid();
    }
    private static int number(String text,int fallback){if(text==null)return fallback;if(!text.matches("[0-9]{1,5}"))throw invalid();return Integer.parseInt(text);}
    @GetMapping("/futures") public List<SavedDerivativeService.Future> futures(Principal p,HttpServletRequest r){
        String email=account(p,r);params(r,Set.of("limit","offset"));return service.futures(email,number(r.getParameter("limit"),10),number(r.getParameter("offset"),0));
    }
    @GetMapping("/futures/{id}") public SavedDerivativeService.FutureDetail future(Principal p,HttpServletRequest r,@PathVariable String id){
        String email=account(p,r);params(r,Set.of());return service.future(email,id);
    }
    @GetMapping("/options") public List<SavedDerivativeService.Option> options(Principal p,HttpServletRequest r){
        String email=account(p,r);params(r,Set.of("limit","offset"));return service.options(email,number(r.getParameter("limit"),10),number(r.getParameter("offset"),0));
    }
    @GetMapping("/options/{kind}/{id}") public SavedDerivativeService.Option option(Principal p,HttpServletRequest r,@PathVariable String kind,@PathVariable String id){
        String email=account(p,r);params(r,Set.of());Kind value;try{value=Kind.valueOf(kind);}catch(IllegalArgumentException rejected){throw invalid();}
        return service.option(email,value,id);
    }
}
