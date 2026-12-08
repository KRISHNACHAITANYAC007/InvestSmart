package com.example.investsmart.investment;

import com.example.investsmart.repository.*;
import com.example.investsmart.settlement.*;
import com.example.investsmart.trading.*;
import com.example.investsmart.trading.SecuredOptionEarlyClosure.Kind;
import java.time.Clock;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Default-off paper adapter. No reviewed production source or scheduler is registered. */
@Service
@ConditionalOnProperty(name={"investsmart.paper.derivatives.saved-api-enabled","investsmart.paper.derivatives.option-opening-api-enabled"},havingValue="true")
public class ReviewedOptionOpening {
    public record Intent(Kind kind,String requestId,String contractKey,int units){
        public Intent{
            if(kind==null||requestId==null||!requestId.matches("[a-z0-9-]{16,80}")||
                !SavedDerivativeService.contractKey(contractKey)||units<1||units>1000000)throw new IllegalArgumentException("Invalid secured option intent.");
        }
    }
    private final UserRepository users;private final StockRepository stocks;
    private final JdbcTemplate db;private final SettlementAccounting accounting;private final SettlementStatus settlement;
    private final SettlementCalendar calendar;private final SettlementLots lots;private final Clock clock;
    private final ObjectProvider<SecuredPutPositions.EvidenceSource> puts;
    private final ObjectProvider<CoveredCallPositions.EvidenceSource> calls;
    public ReviewedOptionOpening(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting accounting,
            SettlementStatus settlement,SettlementCalendar calendar,SettlementLots lots,Clock clock,
            ObjectProvider<SecuredPutPositions.EvidenceSource> puts,ObjectProvider<CoveredCallPositions.EvidenceSource> calls){
        this.users=users;this.stocks=stocks;this.db=db;this.accounting=accounting;this.settlement=settlement;
        this.calendar=calendar;this.lots=lots;this.clock=clock;this.puts=puts;this.calls=calls;
    }
    @Transactional
    public void open(String email,Intent intent){
        if(intent==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Secured option intent required.");
        var user=users.findByEmailForUpdate(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        user.requireActive();
        boolean call=intent.kind()==Kind.COVERED_CALL;
        String own=call?"paper_covered_call_openings":"paper_secured_put_openings";
        String other=call?"paper_secured_put_openings":"paper_covered_call_openings";
        // Existing same-kind replay remains possible even for legacy request IDs reused across kinds.
        if(db.queryForObject("SELECT COUNT(*) FROM "+own+" WHERE user_id=? AND request_id=?",Integer.class,user.getId(),intent.requestId())==0&&
           db.queryForObject("SELECT COUNT(*) FROM "+other+" WHERE user_id=? AND request_id=?",Integer.class,user.getId(),intent.requestId())!=0)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Request ID already used for another secured option kind.");
        String id;
        if(call){
            var service=new CoveredCallPositions(users,db,accounting,settlement,calendar,clock,(uid,r,now)->{
                var source=calls.getIfAvailable();return source==null?Optional.empty():source.current(uid,r,now);
            },stocks,lots);
            id=service.open(user.getEmail(),new CoveredCallPositions.Request(intent.requestId(),intent.contractKey(),intent.units())).id();
        }else{
            var service=new SecuredPutPositions(users,db,accounting,settlement,calendar,clock,(uid,r,now)->{
                var source=puts.getIfAvailable();return source==null?Optional.empty():source.current(uid,r,now);
            });
            id=service.open(user.getEmail(),new SecuredPutPositions.Request(intent.requestId(),intent.contractKey(),intent.units())).id();
        }
        new SecuredOptionStatus(users,db).inspect(user.getEmail(),intent.kind(),id);
    }
}
