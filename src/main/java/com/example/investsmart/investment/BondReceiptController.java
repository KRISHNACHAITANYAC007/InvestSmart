package com.example.investsmart.investment;

import com.example.investsmart.security.*;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.time.*;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Saved paper evidence only; covered by the existing listed no-store filter. */
@RestController
@RequestMapping("/investments/listed-executions/bonds/{isin}")
@ConditionalOnProperty(name="investsmart.paper.listed.api-enabled",havingValue="true")
public class BondReceiptController {
    private final ListedPortfolioService portfolio;
    private final SecurityAccounts accounts;
    private final SecurityEvents events;
    public BondReceiptController(ListedPortfolioService portfolio,SecurityAccounts accounts,SecurityEvents events){
        this.portfolio=portfolio;this.accounts=accounts;this.events=events;
    }
    private String account(Principal principal,HttpServletRequest request,String isin){
        return account(principal,request,isin,false);
    }
    private String account(Principal principal,HttpServletRequest request,String isin,boolean exactCoupon){
        if(principal==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var user=accounts.user(principal.getName());user.requireActive();
        events.limit("LISTED_READ",user.getEmail(),request,30,100,user.getId());
        var params=request.getParameterMap();
        if(exactCoupon?(params.size()!=1||!params.containsKey("eventId")||params.get("eventId").length!=1):!params.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        ListedPortfolioService.requireBondIsin(isin);
        return user.getEmail();
    }
    public record CouponView(String id,String eventId,String isin,String status,Instant recordCutoff,
        LocalDate paymentDate,LocalDate maturity,long units,String rate,String amount,Instant paidAt,Instant postedAt){}
    public record RedemptionView(String id,String eventId,String isin,LocalDate maturity,long units,String rate,
        String amount,int couponCount,Instant paidAt,Instant postedAt){}
    @GetMapping("/coupons")
    public List<CouponView> coupons(Principal p,HttpServletRequest r,@PathVariable String isin){
        return portfolio.readCoupons(account(p,r,isin),isin).stream().map(BondReceiptController::couponView).toList();
    }
    private static CouponView couponView(BondCoupons.Coupon c){
        return new CouponView(c.id(),c.request().eventId(),c.request().isin(),c.status(),c.recordCutoff(),
            c.paymentDate(),c.maturity(),c.eligibleUnits(),c.ratePerUnit().toPlainString(),c.amount().toPlainString(),
            c.paidAt(),c.postedAt());
    }
    @GetMapping("/coupon-receipt")
    public CouponView coupon(Principal p,HttpServletRequest r,@PathVariable String isin){
        return couponView(portfolio.readCoupon(account(p,r,isin,true),isin,r.getParameter("eventId")));
    }
    @GetMapping("/redemption")
    public RedemptionView redemption(Principal p,HttpServletRequest r,@PathVariable String isin){
        var c=portfolio.readRedemption(account(p,r,isin),isin).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new RedemptionView(c.id(),c.request().eventId(),c.request().isin(),c.maturity(),c.units(),
            c.ratePerUnit().toPlainString(),c.amount().toPlainString(),c.couponCount(),c.paidAt(),c.postedAt());
    }
}
