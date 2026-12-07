package com.example.investsmart.trading;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.SettlementStatus;
import java.time.Clock;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

/** Internal read-only basket source; no controller, worker, reservation or submission. */
@Service
@ConditionalOnProperty(prefix="investsmart.basket",name="preview-enabled",havingValue="true")
public class BasketPreviewService {
    private final UserRepository users;
    private final SettlementStatus settlement;
    private final PaperTrading paper;
    private final Clock clock;

    public BasketPreviewService(UserRepository users,SettlementStatus settlement,PaperTrading paper,Clock clock){
        this.users=users;this.settlement=settlement;this.paper=paper;this.clock=clock;
    }

    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ,propagation=Propagation.REQUIRES_NEW)
    public PaperBasketPreview.Result preview(String authenticatedEmail,List<PaperBasketPreview.Leg> legs){
        var definition=PaperBasketPreview.definition(legs);
        if(authenticatedEmail==null||authenticatedEmail.isBlank())return unavailable();
        var user=users.findByEmailIgnoreCase(authenticatedEmail).orElse(null);
        if(user==null||user.getId()==null||user.getId()<1||!"ACTIVE".equals(user.getAccountStatus()))return unavailable();
        return new BasketPreviewAdapter((owner,requested)->{
            var balances=settlement.summary(owner);
            // Do not initialize the ledger, guess historical funding or use the legacy wallet projection.
            if(balances==null||!balances.initialized()||balances.purchasable()==null)return null;
            var tickets=requested.stream().map(paper::prepareBasketLeg).toList();
            return new BasketPreviewAdapter.OwnedSnapshot(owner,true,balances.purchasable(),tickets);
        },clock).preview(user.getId(),definition);
    }

    private static PaperBasketPreview.Result unavailable(){
        return new PaperBasketPreview.Result(PaperBasketPreview.Status.UNAVAILABLE,null,null);
    }
}
