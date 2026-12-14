package com.example.investsmart.trading;

import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

/** Futures openings and top-ups reserve settled cash only. Validate the saved allocation,
 * not just its aggregate remainder. Existing user locks or read-only snapshots are required. */
final class FuturesMarginAllocation {
    private FuturesMarginAllocation(){}
    private record Row(String source,BigDecimal amount,BigDecimal remaining,String status){}
    static BigDecimal read(JdbcTemplate db,long owner,String id){
        return read(db,owner,id,false);
    }
    static BigDecimal read(JdbcTemplate db,long owner,String id,boolean locked){
        var rows=db.query("SELECT source_key,amount,remaining_amount,status FROM settlement_allocations WHERE user_id=? AND reference_kind=? AND reference_id=? LIMIT 2"+(locked?" FOR UPDATE":""),
            (rs,n)->new Row(rs.getString(1),rs.getBigDecimal(2),rs.getBigDecimal(3),rs.getString(4)),owner,FuturesPositions.KIND,id);
        // Positive initial margin and all subsequent top-ups share one SETTLED allocation.
        if(rows.size()!=1)throw unavailable();
        var r=rows.getFirst();
        if(!"SETTLED".equals(r.source())||r.amount()==null||r.remaining()==null||
            r.amount().signum()<=0||r.remaining().signum()<0||r.remaining().compareTo(r.amount())>0||
            !(r.remaining().signum()==0?"CLOSED":"RESERVED").equals(r.status()))throw unavailable();
        return r.remaining().setScale(2);
    }
    private static ResponseStatusException unavailable(){
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Saved futures margin allocation unavailable or inconsistent.");
    }
}
