package com.example.investsmart.investment;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.trading.FuturesPositionReport;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

/** Active positions from bounded reconciled saved lifecycles, not live prices or account P&L. */
public record SavedFuturesPortfolioEvidence(String status,int positionLimit,int markLimit,List<Position> positions) {
    public SavedFuturesPortfolioEvidence {positions=List.copyOf(positions);}
    public record Position(String contractKey,String side,int units,String expiry,String status,
        String reservedMargin,String postedVariation,String recordedFees){}
    private record Identity(String id,String key,String side,int units,LocalDate expiry){}
    private static SavedFuturesPortfolioEvidence unavailable(String status){
        return new SavedFuturesPortfolioEvidence(status,10,1000,List.of());
    }
    static SavedFuturesPortfolioEvidence read(JdbcTemplate db,UserRepository users,long owner,String email){
        if(FuturesPositionReport.hasOrphanFinancialEvidence(db,owner))return unavailable("INCOMPLETE_EVIDENCE");
        var ids=db.query("""
            SELECT id,contract_key,side_code,units,expiry_date FROM paper_futures_positions
            WHERE user_id=? ORDER BY contract_key,side_code,id LIMIT 11
            """,(rs,n)->new Identity(rs.getString(1),rs.getString(2),rs.getString(3),rs.getInt(4),
                rs.getDate(5).toLocalDate()),owner);
        if(ids.size()>10)return unavailable("POSITION_LIMIT_EXCEEDED");
        var reader=new FuturesPositionReport(users,db);
        var result=new ArrayList<Position>();int marks=0;
        try{
            for(var id:ids){
                if(id.key()==null||!id.key().matches("(NSE|BSE)_FO\\|[0-9]{1,30}")||
                    !List.of("LONG","SHORT").contains(id.side())||id.units()<1||id.units()>1000000)
                    return unavailable("INCOMPLETE_EVIDENCE");
                // Direct, unregistered reader deliberately shares the surrounding repeatable-read snapshot.
                var report=reader.read(email,id.id());
                marks+=report.marks().size();
                if(marks>1000)return unavailable("MARK_LIMIT_EXCEEDED");
                if(List.of("CLOSED","SETTLED").contains(report.status()))continue;
                if(!List.of("OPEN","MARGIN_DEFICIT").contains(report.status())||
                    report.reservedMargin().signum()<0||report.recordedFees().signum()<0)
                    return unavailable("INCOMPLETE_EVIDENCE");
                result.add(new Position(id.key(),id.side(),id.units(),id.expiry().toString(),report.status(),
                    money(report.reservedMargin()),money(report.postedVariation()),money(report.recordedFees())));
            }
        }catch(ResponseStatusException invalid){
            if(invalid.getStatusCode().value()!=404&&invalid.getStatusCode().value()!=503)throw invalid;
            return unavailable("INCOMPLETE_EVIDENCE");
        }catch(ArithmeticException|IllegalArgumentException invalid){
            return unavailable("INCOMPLETE_EVIDENCE");
        }
        return new SavedFuturesPortfolioEvidence("VERIFIED_SAVED_POSITIONS",10,1000,result);
    }
    private static String money(BigDecimal value){return value.setScale(2).toPlainString();}
}
