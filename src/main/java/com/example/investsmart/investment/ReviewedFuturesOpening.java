package com.example.investsmart.investment;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import com.example.investsmart.trading.*;
import java.time.*;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Opt-in paper opening adapter; no production evidence source is registered.
 * Source implementations must read independently reviewed owner/request-bound local facts only.
 */
@Service
@ConditionalOnProperty(name={"investsmart.paper.derivatives.saved-api-enabled","investsmart.paper.derivatives.opening-api-enabled"},havingValue="true")
public class ReviewedFuturesOpening {
    @FunctionalInterface public interface Source {
        Optional<FuturesPositions.Evidence> current(long ownerId,FuturesPositions.Request request,Instant now);
    }
    private final UserRepository users;
    private final JdbcTemplate db;
    private final SettlementAccounting accounting;
    private final SettlementStatus settlement;
    private final Clock clock;
    private final ObjectProvider<Source> sources;
    public ReviewedFuturesOpening(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,
            Clock clock,ObjectProvider<Source> sources){
        this.users=users;this.db=db;this.accounting=accounting;this.settlement=settlement;this.clock=clock;this.sources=sources;
    }
    @Transactional
    public void open(String email,FuturesPositions.Request request){
        var user=users.findByEmailForUpdate(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        user.requireActive();
        var positions=new FuturesPositions(users,db,accounting,settlement,clock,(r,now)->{
            var source=sources.getIfAvailable();
            return source==null?Optional.empty():source.current(user.getId(),r,now);
        });
        var result=positions.open(user.getEmail(),request);
        // Reconcile inside the same transaction so corrupt evidence rolls back a new opening.
        new FuturesPositionReport(users,db).read(user.getEmail(),result.id());
    }
}
