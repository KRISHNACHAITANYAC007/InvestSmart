package com.example.investsmart.investment;

import com.example.investsmart.security.*;
import com.example.investsmart.trading.SecuredOptionEarlyClosure.Kind;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.Set;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Guarded reviewed paper opening and source-free owner recovery. No client collateral or execution evidence. */
@RestController @RequestMapping("/portfolio/saved-derivatives/options/openings")
@ConditionalOnProperty(name={"investsmart.paper.derivatives.saved-api-enabled","investsmart.paper.derivatives.option-opening-api-enabled"},havingValue="true")
public class OptionOpeningController {
    private final SavedDerivativeService saved;private final ReviewedOptionOpening opening;
    private final SecurityAccounts accounts;private final SecurityEvents events;
    public OptionOpeningController(SavedDerivativeService saved,ReviewedOptionOpening opening,SecurityAccounts accounts,SecurityEvents events){
        this.saved=saved;this.opening=opening;this.accounts=accounts;this.events=events;
    }
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid secured paper option intent.");}
    private String account(Principal p,HttpServletRequest r,boolean write){
        if(p==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var u=accounts.user(p.getName());u.requireActive();
        events.limit(write?"OPTION_OPEN":"OPTION_OPEN_READ",u.getEmail(),r,write?10:30,100,u.getId());
        if(!r.getParameterMap().isEmpty())throw invalid();
        return u.getEmail();
    }
    static ReviewedOptionOpening.Intent parse(String body){
        var v=SipScheduleController.input(body,Set.of("requestId","kind","contractKey","units"));
        try{
            String units=v.get("units").asText();
            if(!units.matches("[1-9][0-9]{0,6}"))throw invalid();
            return new ReviewedOptionOpening.Intent(Kind.valueOf(v.get("kind").asText()),v.get("requestId").asText(),v.get("contractKey").asText(),Integer.parseInt(units));
        }catch(IllegalArgumentException rejected){throw invalid();}
    }
    @GetMapping("/{kind}/{requestId}") public SavedDerivativeService.OptionOpening inspect(Principal p,HttpServletRequest r,@PathVariable String kind,@PathVariable String requestId){
        String email=account(p,r,false);Kind selected;try{selected=Kind.valueOf(kind);}catch(IllegalArgumentException e){throw invalid();}
        return saved.optionRequest(email,selected,requestId);
    }
    @PostMapping(consumes="application/json") public SavedDerivativeService.OptionOpening open(Principal p,HttpServletRequest r,@RequestBody String body){
        String email=account(p,r,true);var intent=parse(body);opening.open(email,intent);
        return saved.optionRequest(email,intent.kind(),intent.requestId());
    }
}
