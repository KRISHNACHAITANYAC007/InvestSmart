package com.example.investsmart.investment;

import com.example.investsmart.security.*;
import com.example.investsmart.trading.*;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.Set;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Strict paper intent only; no price, owner, margin, date or execution evidence accepted. */
@RestController @RequestMapping("/portfolio/saved-derivatives/futures/openings")
@ConditionalOnProperty(name={"investsmart.paper.derivatives.saved-api-enabled","investsmart.paper.derivatives.opening-api-enabled"},havingValue="true")
public class FuturesOpeningController {
    private final SavedDerivativeService saved;
    private final ReviewedFuturesOpening opening;
    private final SecurityAccounts accounts;
    private final SecurityEvents events;
    public FuturesOpeningController(SavedDerivativeService saved,ReviewedFuturesOpening opening,SecurityAccounts accounts,SecurityEvents events){
        this.saved=saved;this.opening=opening;this.accounts=accounts;this.events=events;
    }
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid paper futures opening intent.");}
    private String account(Principal p,HttpServletRequest r,boolean write){
        if(p==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var u=accounts.user(p.getName());u.requireActive();
        events.limit(write?"FUTURES_OPEN":"FUTURES_OPEN_READ",u.getEmail(),r,write?10:30,100,u.getId());
        if(!r.getParameterMap().isEmpty())throw invalid();
        return u.getEmail();
    }
    static FuturesPositions.Request parse(String body){
        var v=SipScheduleController.input(body,Set.of("requestId","contractKey","side","units"));
        try{
            String requestId=v.get("requestId").asText(),units=v.get("units").asText();
            if(!requestId.matches("[a-z0-9-]{16,80}")||!units.matches("[1-9][0-9]{0,6}"))throw invalid();
            return new FuturesPositions.Request(requestId,v.get("contractKey").asText(),FuturesMarkPolicy.Side.valueOf(v.get("side").asText()),Integer.parseInt(units));
        }catch(IllegalArgumentException rejected){throw invalid();}
    }
    @GetMapping("/{requestId}") public SavedDerivativeService.FutureOpening inspect(Principal p,HttpServletRequest r,@PathVariable String requestId){
        return saved.futureRequest(account(p,r,false),requestId);
    }
    @PostMapping(consumes="application/json") public SavedDerivativeService.FutureOpening open(Principal p,HttpServletRequest r,@RequestBody String body){
        String email=account(p,r,true);var request=parse(body);
        opening.open(email,request);
        return saved.futureRequest(email,request.requestId());
    }
}
