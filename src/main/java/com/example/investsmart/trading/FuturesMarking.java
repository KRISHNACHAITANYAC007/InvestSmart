package com.example.investsmart.trading;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Internal cash-settled paper lifecycle. No runtime registration or remote provider access.
 * Source must supply locally reviewed, already posted cash settlement facts, not indicative quotes.
 */
@Transactional
public class FuturesMarking {
    private static final BigDecimal ZERO=new BigDecimal("0.00");
    private final UserRepository users;
    private final JdbcTemplate db;
    private final SettlementAccounting accounting;
    private final SettlementFunds funds;
    private final SettlementStatus settlement;
    private final Clock clock;
    private final Source source;
    private final FuturesTransitionReview.Source reviews;
    public FuturesMarking(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementFunds funds,
            SettlementStatus settlement,Clock clock,Source source,FuturesTransitionReview.Source reviews){
        this.users=users;this.db=db;this.accounting=accounting;this.funds=funds;this.settlement=settlement;this.clock=clock;this.source=source;this.reviews=Objects.requireNonNull(reviews);
    }
    public record Evidence(String contractKey,String contractVersion,LocalDate date,BigDecimal price,
            boolean finalSettlement,boolean cashSettlementPosted,BigDecimal requiredMargin,BigDecimal fee,
            String calendarVersion,String markVersion,String marginVersion,Instant sessionClose,Instant publishedAt){}
    @FunctionalInterface public interface Source {Optional<Evidence> current(String contractKey,LocalDate date,Instant now);}
    public record Mark(String positionId,LocalDate date,BigDecimal price,BigDecimal variation,BigDecimal marginAfter,String status){}
    private record Position(String id,String key,String contractVersion,FuturesMarkPolicy.Side side,int units,LocalDate opened,
            LocalDate expiry,LocalDate last,BigDecimal lastPrice,BigDecimal tick,BigDecimal margin,String status){}
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed futures settlement evidence unavailable or inconsistent.");}
    private static ResponseStatusException missing(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"Futures position unavailable.");}
    private static Mark map(java.sql.ResultSet rs,int n)throws java.sql.SQLException{
        return new Mark(rs.getString("position_id"),rs.getDate("mark_date").toLocalDate(),rs.getBigDecimal("mark_price"),rs.getBigDecimal("variation"),rs.getBigDecimal("margin_after"),rs.getString("position_status"));
    }
    private Optional<Mark> history(long owner,String id,LocalDate date){
        return db.query("SELECT * FROM paper_futures_marks WHERE user_id=? AND position_id=? AND mark_date=? FOR UPDATE",FuturesMarking::map,owner,id,date).stream().findFirst();
    }
    public Mark apply(long owner,String id,LocalDate date){
        if(owner<1||id==null||date==null)throw missing();
        // A suspended account still owes existing paper obligations. No new opening is allowed here.
        var user=users.findByIdForUpdate(owner).orElseThrow(FuturesMarking::missing);
        var rows=db.query("SELECT * FROM paper_futures_positions WHERE user_id=? AND id=? FOR UPDATE",(rs,n)->new Position(
            rs.getString("id"),rs.getString("contract_key"),rs.getString("contract_version"),FuturesMarkPolicy.Side.valueOf(rs.getString("side_code")),
            rs.getInt("units"),rs.getDate("opened_date").toLocalDate(),rs.getDate("expiry_date").toLocalDate(),rs.getDate("last_mark_date").toLocalDate(),
            rs.getBigDecimal("last_price"),rs.getBigDecimal("price_tick"),rs.getBigDecimal("reserved_margin"),rs.getString("status")),owner,id);
        if(rows.isEmpty())throw missing();
        var p=rows.getFirst();
        FuturesDecisionReconciliation.verifyLockedHistory(db,owner,id,p.key(),p.contractVersion(),p.side().name(),p.units());
        var prior=history(owner,id,date);if(prior.isPresent())return prior.get();
        if("SETTLED".equals(p.status())||db.queryForObject("SELECT COUNT(*) FROM paper_futures_closures WHERE user_id=? AND position_id=?",Integer.class,owner,id)>0)throw unavailable();
        int markCount=db.queryForObject("SELECT COUNT(*) FROM paper_futures_marks WHERE user_id=? AND position_id=?",Integer.class,owner,id);
        boolean first=markCount==0;
        if(first&&!p.last().equals(p.opened()))throw unavailable();
        String exchange=p.key().substring(0,3);
        // Lock the reviewed calendar pointer so one atomic mark cannot mix active versions.
        var versions=db.queryForList("SELECT version_id FROM settlement_calendar_active WHERE exchange_code=? AND segment_code='FNO' FOR UPDATE",String.class,exchange);
        if(versions.size()!=1)throw unavailable();String version=versions.getFirst();
        var coverage=db.queryForObject("SELECT COUNT(*) FROM settlement_calendar_versions WHERE id=? AND first_date<=? AND last_date>=?",Integer.class,version,p.last(),date);
        if(coverage!=1)throw unavailable();
        var next=db.query("SELECT calendar_date FROM settlement_calendar_days WHERE version_id=? AND calendar_date "+(first?">=":">")+" ? AND trading_open=TRUE AND calendar_date<=? ORDER BY calendar_date LIMIT 1",
            (rs,n)->rs.getDate(1).toLocalDate(),version,p.last(),p.expiry());
        if(next.size()!=1||!date.equals(next.getFirst())||(first&&!date.equals(p.opened())))throw unavailable();
        Instant now=clock.instant();var e=source.current(p.key(),date,now).orElseThrow(FuturesMarking::unavailable);
        validate(p,date,version,e,now);
        var proposal=FuturesTransitionReview.Proposal.mark(owner,id,e);
        var review=FuturesTransitionReview.require(reviews,proposal,now);
        var pos=new FuturesMarkPolicy.Position(owner,p.key(),p.side(),p.units(),p.expiry(),p.last(),p.lastPrice());
        var observation=new FuturesMarkPolicy.Settlement(p.key(),date,e.price(),e.finalSettlement());
        var result=first?FuturesMarkPolicy.calculateOpening(owner,pos,date,observation,true):FuturesMarkPolicy.calculate(owner,pos,date,observation,true);
        if(result==null||!settlement.summary(owner).initialized()||allocation(owner,id).compareTo(p.margin())!=0)throw unavailable();
        Instant checked=clock.instant();
        if(checked.isBefore(now)||!e.equals(source.current(p.key(),date,checked).orElse(null)))throw unavailable();
        validate(p,date,version,e,checked);
        FuturesTransitionReview.recheck(reviews,proposal,review,checked);
        String event="FUTURES:"+id+":"+date;
        accounting.prepare(user);
        BigDecimal spent=p.margin().min(result.cashDebit()),uncovered=result.cashDebit().subtract(spent);
        BigDecimal remaining=p.margin().subtract(spent),added=ZERO,released=ZERO;
        accounting.spend(user,FuturesPositions.KIND,id,spent,date+":LOSS");
        accounting.fee(user,event+":UNCOVERED",uncovered);
        accounting.credit(user,event+":GAIN",result.cashCredit());
        accounting.fee(user,event+":FEE",e.fee());
        String status;
        if(result.finalSettlement()){
            released=remaining;accounting.release(user,FuturesPositions.KIND,id,released,date+":FINAL");remaining=ZERO;status="SETTLED";
        }else{
            var cash=settlement.summary(owner).settled();
            added=e.requiredMargin().subtract(remaining).max(ZERO).min(cash.max(ZERO));
            if(added.signum()>0){
                funds.reserve(owner,"RESERVE:"+event+":TOPUP",FuturesPositions.KIND,id,added,false);accounting.project(user);remaining=remaining.add(added);
            }
            status=remaining.compareTo(e.requiredMargin())<0||settlement.summary(owner).settled().signum()<0?"MARGIN_DEFICIT":"OPEN";
        }
        if(allocation(owner,id).compareTo(remaining)!=0)throw new IllegalStateException("Futures margin did not reconcile.");
        Timestamp at=Timestamp.from(checked.truncatedTo(java.time.temporal.ChronoUnit.MICROS));
        db.update("""
            INSERT INTO paper_futures_marks(position_id,user_id,mark_date,previous_price,mark_price,variation,margin_before,margin_spent,
            uncovered_loss,margin_added,margin_released,margin_after,required_margin,mark_fee,final_settlement,position_status,calendar_version,
            mark_version,margin_version,published_at,applied_at,decision_sha256) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,id,owner,date,p.lastPrice(),e.price(),result.variation(),p.margin(),spent,uncovered,added,released,remaining,e.requiredMargin(),e.fee(),
            result.finalSettlement(),status,version,e.markVersion(),e.marginVersion(),Timestamp.from(e.publishedAt().truncatedTo(java.time.temporal.ChronoUnit.MICROS)),at,FuturesTransitionReview.digest(FuturesTransitionReview.payload(review)));
        FuturesTransitionReview.persist(db,review,checked);
        if(db.update("UPDATE paper_futures_positions SET last_mark_date=?,last_price=?,reserved_margin=?,status=?,updated_at=? WHERE id=? AND user_id=? AND last_mark_date=? AND status=?",
            date,e.price(),remaining,status,at,id,owner,p.last(),p.status())!=1)throw new IllegalStateException("Futures mark claim changed.");
        return history(owner,id,date).orElseThrow();
    }
    private BigDecimal allocation(long owner,String id){
        return db.queryForObject("SELECT COALESCE(SUM(remaining_amount),0) FROM settlement_allocations WHERE user_id=? AND reference_kind=? AND reference_id=?",
            BigDecimal.class,owner,FuturesPositions.KIND,id).setScale(2);
    }
    private static boolean exact(BigDecimal x,boolean positive){return x!=null&&x.scale()>=0&&x.scale()<=2&&x.setScale(2).precision()<=19&&(positive?x.signum()>0:x.signum()>=0);}
    private static boolean version(String v){return v!=null&&v.matches("[A-Za-z0-9_.:-]{1,120}");}
    private static void validate(Position p,LocalDate date,String calendar,Evidence e,Instant now){
        if(!p.key().equals(e.contractKey())||!p.contractVersion().equals(e.contractVersion())||!date.equals(e.date())||
            !calendar.equals(e.calendarVersion())||!e.cashSettlementPosted()||e.finalSettlement()!=date.equals(p.expiry())||
            !exact(e.price(),true)||e.price().compareTo(new BigDecimal("10000000"))>0||e.price().remainder(p.tick()).signum()!=0||
            !exact(e.requiredMargin(),!e.finalSettlement())||(e.finalSettlement()&&e.requiredMargin().signum()!=0)||!exact(e.fee(),false)||
            !version(e.markVersion())||!version(e.marginVersion())||e.sessionClose()==null||e.publishedAt()==null||
            !e.sessionClose().atZone(SettlementCalendar.INDIA).toLocalDate().equals(date)||e.publishedAt().isBefore(e.sessionClose())||e.publishedAt().isAfter(now))
            throw unavailable();
    }
}
