package com.example.investsmart.trading;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

/** Consistency validation of stored decisions, not authentication of the original review authority. */
final class FuturesDecisionReconciliation {
    private final Map<LocalDate,Stored> decisions=new HashMap<>();
    private final long owner;
    private final String id,key,version,side;
    private final int units;
    private int reviewed,unknown;
    private record Stored(String action,String version,Instant reviewed,Instant published,Instant applied,String payload,String digest){}
    FuturesDecisionReconciliation(JdbcTemplate db,long owner,String id,String key,String version,String side,int units){
        this(db,owner,id,key,version,side,units,false);
    }
    private FuturesDecisionReconciliation(JdbcTemplate db,long owner,String id,String key,String version,String side,int units,boolean locked){
        this.owner=owner;this.id=id;this.key=key;this.version=version;this.side=side;this.units=units;
        db.query("""
            SELECT * FROM paper_futures_decisions WHERE user_id=? AND position_id=? ORDER BY session_date LIMIT 1002
            """+(locked?" FOR UPDATE":""),row->{
                LocalDate date=row.getDate("session_date").toLocalDate();
                require(decisions.put(date,new Stored(row.getString("selected_action"),row.getString("review_version"),
                    instant(row,"reviewed_at"),instant(row,"published_at"),instant(row,"applied_at"),
                    row.getString("evidence_payload"),row.getString("evidence_sha256")))==null);
            },owner,id);
        require(decisions.size()<=1001);
    }
    /** Called only after acquiring the shared user and owned position write locks.
     * Use current locking reads, not a possibly older repeatable-read snapshot.
     * Validate the entire bounded stored decision chain before replay or new financial writes.
     * No current provider, calendar pointer, or review authority is consulted.
     */
    static void verifyLockedHistory(JdbcTemplate db,long owner,String id,String key,String version,String side,int units){
        var evidence=new FuturesDecisionReconciliation(db,owner,id,key,version,side,units,true);
        var marks=db.query("SELECT * FROM paper_futures_marks WHERE user_id=? AND position_id=? ORDER BY mark_date LIMIT 1001 FOR UPDATE",
            (row,n)->{evidence.verify(row,true);return n;},owner,id);
        require(marks.size()<=1000);
        var closures=db.query("SELECT * FROM paper_futures_closures WHERE user_id=? AND position_id=? LIMIT 2 FOR UPDATE",
            (row,n)->{evidence.verify(row,false);return n;},owner,id);
        require(closures.size()<=1);
        evidence.finish();
    }
    private static void require(boolean ok){
        if(!ok)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Stored futures decision evidence unavailable or inconsistent.");
    }
    private static Instant instant(ResultSet r,String field)throws SQLException{return r.getTimestamp(field).toInstant();}
    private static Instant micros(String value){return Instant.parse(value).truncatedTo(ChronoUnit.MICROS);}
    private static boolean money(String value,ResultSet r,String name)throws SQLException{
        return new BigDecimal(value).compareTo(r.getBigDecimal(name))==0;
    }
    private static List<String> fields(String payload){
        require(payload!=null&&payload.length()<=2048);
        var result=new ArrayList<String>();
        int start=0;
        while(start<payload.length()){
            int colon=payload.indexOf(':',start);
            require(colon>start&&colon-start<=4&&result.size()<23);
            String n=payload.substring(start,colon);
            require(n.matches("0|[1-9][0-9]*"));
            int len=Integer.parseInt(n);
            require(len<=payload.length()-colon-1);
            start=colon+1+len;
            result.add(payload.substring(colon+1,start));
        }
        return result;
    }
    void verify(ResultSet row,boolean mark)throws SQLException{
        LocalDate date=row.getDate(mark?"mark_date":"close_date").toLocalDate();
        Stored d=decisions.remove(date);
        String expected=row.getString("decision_sha256");
        // Unmarked pre-upgrade history is unknown, not an invented or certified review.
        // A marked event requires its independent matching decision, even on restored databases.
        if(expected==null){require(d==null);unknown++;return;}
        require(expected.matches("[0-9a-f]{64}")&&d!=null&&expected.equals(d.digest()));
        String action=mark?"MARK":"CLOSE";
        require(action.equals(d.action())&&d.version()!=null&&d.version().matches("[A-Za-z0-9_.:-]{1,120}"));
        require(d.payload()!=null&&FuturesTransitionReview.digest(d.payload()).equals(d.digest()));
        var f=fields(d.payload());
        require(f.size()==(mark?21:23));
        require(List.of("futures-decision-v1",Long.toString(owner),id,date.toString(),action,action,d.version()).equals(f.subList(0,7)));
        try{
            Instant reviewedAt=Instant.parse(f.get(7));
            require(micros(f.get(7)).equals(d.reviewed())&&d.published().equals(instant(row,"published_at"))&&d.applied().equals(instant(row,"applied_at")));
            require(!d.reviewed().isBefore(d.published())&&!d.reviewed().isAfter(d.applied()));
            if(mark){
                require(key.equals(f.get(8))&&version.equals(f.get(9))&&date.toString().equals(f.get(10)));
                require(money(f.get(11),row,"mark_price")&&Boolean.toString(row.getBoolean("final_settlement")).equals(f.get(12))&&"true".equals(f.get(13)));
                require(money(f.get(14),row,"required_margin")&&money(f.get(15),row,"mark_fee"));
                require(row.getString("calendar_version").equals(f.get(16))&&row.getString("mark_version").equals(f.get(17))&&row.getString("margin_version").equals(f.get(18)));
                Instant close=Instant.parse(f.get(19)),published=Instant.parse(f.get(20));
                require(close.atZone(com.example.investsmart.settlement.SettlementCalendar.INDIA).toLocalDate().equals(date)&&!published.isBefore(close)&&!reviewedAt.isBefore(published)&&micros(f.get(20)).equals(d.published()));
            }else{
                require(id.equals(f.get(8))&&key.equals(f.get(9))&&version.equals(f.get(10))&&("LONG".equals(side)?"SHORT":"LONG").equals(f.get(11))&&Integer.toString(units).equals(f.get(12))&&date.toString().equals(f.get(13)));
                require(money(f.get(14),row,"close_price")&&money(f.get(15),row,"close_fee")&&row.getString("calendar_version").equals(f.get(16))&&row.getString("execution_version").equals(f.get(17))&&"true".equals(f.get(18)));
                Instant open=Instant.parse(f.get(19)),close=Instant.parse(f.get(20)),execution=Instant.parse(f.get(21)),published=Instant.parse(f.get(22));
                require(open.isBefore(close)&&!execution.isBefore(open)&&execution.isBefore(close)&&!published.isBefore(execution)&&!reviewedAt.isBefore(published));
                require(open.atZone(com.example.investsmart.settlement.SettlementCalendar.INDIA).toLocalDate().equals(date)&&close.atZone(com.example.investsmart.settlement.SettlementCalendar.INDIA).toLocalDate().equals(date));
                require(micros(f.get(21)).equals(instant(row,"executed_at"))&&micros(f.get(22)).equals(d.published()));
            }
        }catch(DateTimeException|NumberFormatException invalid){require(false);}
        reviewed++;
    }
    String finish(){
        require(decisions.isEmpty());
        return " Decision provenance: "+reviewed+" reconciled, "+unknown+" unknown (unmarked pre-upgrade history).";
    }
}
