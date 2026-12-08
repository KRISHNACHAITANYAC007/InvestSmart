package com.example.investsmart.investment;

import com.example.investsmart.repository.UserRepository;
import java.time.Clock;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ListedPortfolioService {
    private final UserRepository users;
    private final JdbcTemplate db;
    private final Clock clock;
    public ListedPortfolioService(UserRepository users,JdbcTemplate db,Clock clock){
        this.users=users;this.db=db;this.clock=clock;
    }
    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ,propagation=Propagation.REQUIRES_NEW)
    public FundPortfolioEvidence readFunds(String email){
        return FundExecutions.readPortfolio(db,owner(email).getId());
    }
    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ,propagation=Propagation.REQUIRES_NEW)
    public ListedPortfolioEvidence read(String email){
        return ListedExecutions.readPortfolio(db,owner(email).getId(),clock.instant());
    }
    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ,propagation=Propagation.REQUIRES_NEW)
    public SavedCombinedPortfolioEvidence readCombined(String email){
        var user=owner(email);long uid=user.getId();
        var now=clock.instant();
        var securedOptions=SavedSecuredOptionPortfolioEvidence.read(db,users,uid,user.getEmail());
        return SavedCombinedPortfolioEvidence.of(FundExecutions.readPortfolio(db,uid),
            ListedExecutions.readPortfolio(db,uid,now),SavedFuturesPortfolioEvidence.read(db,users,uid,user.getEmail()),
            securedOptions,SavedEquityPortfolioEvidence.read(db,uid,securedOptions),SavedCashPortfolioEvidence.read(db,uid));
    }
    private com.example.investsmart.entity.User owner(String email){
        if(email==null||email.isBlank())throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var user=users.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        user.requireActive();
        return user;
    }
}
