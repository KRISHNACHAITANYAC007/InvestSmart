package com.example.investsmart.investment;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.trading.SecuredOptionStatus;
import com.example.investsmart.trading.SecuredOptionEarlyClosure.Kind;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

/** Bounded saved openings reconciled through their existing terminal and collateral reader. */
public record SavedSecuredOptionPortfolioEvidence(String status,int positionLimit,List<Position> positions) {
    public SavedSecuredOptionPortfolioEvidence {positions=List.copyOf(positions);}
    public record Position(String kind,String contractKey,String deliverableKey,int units,String expiry,
        String strike,String outstandingCashCollateral,int outstandingShareCollateral,String grossPremium,String openingFee){}
    private record Identity(String id,String kind){}
    private static SavedSecuredOptionPortfolioEvidence unavailable(String status){
        return new SavedSecuredOptionPortfolioEvidence(status,10,List.of());
    }
    static SavedSecuredOptionPortfolioEvidence read(JdbcTemplate db,UserRepository users,long owner,String email){
        if(com.example.investsmart.trading.SecuredOptionOrphanEvidence.exists(db,owner))return unavailable("INCOMPLETE_EVIDENCE");
        var ids=db.query("""
            SELECT id,kind FROM (
                SELECT id,'COVERED_CALL' AS kind FROM paper_covered_call_openings WHERE user_id=?
                UNION ALL
                SELECT id,'SECURED_PUT' AS kind FROM paper_secured_put_openings WHERE user_id=?
            ) owned ORDER BY kind,id LIMIT 11
            """,(rs,n)->new Identity(rs.getString(1),rs.getString(2)),owner,owner);
        if(ids.size()>10)return unavailable("POSITION_LIMIT_EXCEEDED");
        var reader=new SecuredOptionStatus(users,db);
        var result=new ArrayList<Position>();
        try{
            for(var id:ids){
                // Direct unregistered reader participates in the outer repeatable-read snapshot.
                var view=reader.inspect(email,Kind.valueOf(id.kind()),id.id());
                if(view.state()!=SecuredOptionStatus.State.OPEN)continue;
                boolean call=view.kind()==Kind.COVERED_CALL;
                if(view.contractKey()==null||!view.contractKey().matches("(NSE|BSE)_FO\\|[0-9]{1,30}")||
                    view.deliverableKey()==null||!view.deliverableKey().matches("(NSE|BSE)_EQ\\|[A-Z0-9]{1,100}")||
                    !view.contractKey().substring(0,3).equals(view.deliverableKey().substring(0,3))||
                    view.units()<1||view.units()>1000000||view.expiry()==null||
                    view.outstandingShareCollateral()!=(call?view.units():0)||
                    view.strike().signum()<=0||view.outstandingCashCollateral().signum()<0||
                    (!call&&view.outstandingCashCollateral().compareTo(view.strike().multiply(BigDecimal.valueOf(view.units())))<0)||
                    view.grossPremium().signum()<0||view.openingFee().signum()<0)
                    return unavailable("INCOMPLETE_EVIDENCE");
                result.add(new Position(view.kind().name(),view.contractKey(),view.deliverableKey(),view.units(),
                    view.expiry().toString(),money(view.strike()),money(view.outstandingCashCollateral()),
                    view.outstandingShareCollateral(),money(view.grossPremium()),money(view.openingFee())));
            }
        }catch(ResponseStatusException invalid){
            if(invalid.getStatusCode().value()!=404&&invalid.getStatusCode().value()!=503)throw invalid;
            return unavailable("INCOMPLETE_EVIDENCE");
        }catch(ArithmeticException|IllegalArgumentException invalid){
            return unavailable("INCOMPLETE_EVIDENCE");
        }
        return new SavedSecuredOptionPortfolioEvidence("VERIFIED_SAVED_POSITIONS",10,result);
    }
    private static String money(BigDecimal value){return value.setScale(2).toPlainString();}
}
