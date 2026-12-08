package com.example.investsmart.investment;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.security.SecurityEvents;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ListedPortfolioController {
    private final UserRepository users;
    private final SecurityEvents events;
    private final ListedPortfolioService service;
    public ListedPortfolioController(UserRepository users,SecurityEvents events,ListedPortfolioService service){
        this.users=users;this.events=events;this.service=service;
    }
    @GetMapping("/portfolio/saved-listed")
    public ListedPortfolioEvidence read(Principal principal,HttpServletRequest request){
        return service.read(authorize(principal,request,"REPORT_LISTED_PORTFOLIO"));
    }
    @GetMapping("/portfolio/saved-funds")
    public FundPortfolioEvidence readFunds(Principal principal,HttpServletRequest request){
        return service.readFunds(authorize(principal,request,"REPORT_FUND_PORTFOLIO"));
    }
    @GetMapping("/portfolio/saved-combined")
    public SavedCombinedPortfolioEvidence readCombined(Principal principal,HttpServletRequest request){
        // A combined read consumes both existing product quotas, not a separate bypass quota.
        String email=authorize(principal,request,"REPORT_FUND_PORTFOLIO");
        authorize(principal,request,"REPORT_LISTED_PORTFOLIO");
        return service.readCombined(email);
    }
    private String authorize(Principal principal,HttpServletRequest request,String event){
        if(principal==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if(!request.getParameterMap().isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"No query parameters are supported.");
        var user=users.findByEmailIgnoreCase(principal.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        user.requireActive();
        events.limit(event,user.getEmail(),request,10,30,user.getId());
        return user.getEmail();
    }
}
