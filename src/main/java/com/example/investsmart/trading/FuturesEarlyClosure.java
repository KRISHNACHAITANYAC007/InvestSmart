package com.example.investsmart.trading;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Full position early closure only, using locally reviewed executed and posted cash-settlement evidence.
 * The immutable terminal child overlays the last daily-mark snapshot without rewriting it.
 * Unregistered: no endpoint, scheduler, liquidation assumptions or provider calls.
 */
@Transactional
public class FuturesEarlyClosure {
    private static final BigDecimal ZERO=new BigDecimal("0.00");
    private final UserRepository users;private final JdbcTemplate db;private final SettlementAccounting accounting;
    private final SettlementStatus settlement;private final Clock clock;private final Source source;private final FuturesTransitionReview.Source reviews;
    public FuturesEarlyClosure(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,Clock clock,Source source,FuturesTransitionReview.Source reviews){
        this.users=users;this.db=db;this.accounting=accounting;this.settlement=settlement;this.clock=clock;this.source=source;this.reviews=Objects.requireNonNull(reviews);
    }
    public record Evidence(String positionId,String contractKey,String contractVersion,FuturesMarkPolicy.Side closingSide,int units,
            LocalDate date,BigDecimal price,BigDecimal fee,String calendarVersion,String executionVersion,
            boolean cashSettlementPosted,Instant sessionOpen,Instant sessionClose,Instant executedAt,Instant publishedAt){}
    @FunctionalInterface public interface Source {Optional<Evidence> current(String positionId,Instant now);}
    public record Closed(String positionId,LocalDate date,BigDecimal price,BigDecimal variation,BigDecimal fee,BigDecimal releasedMargin){}
    private record Position(String key,String version,FuturesMarkPolicy.Side side,int units,LocalDate opened,LocalDate expiry,
            LocalDate last,BigDecimal lastPrice,BigDecimal tick,BigDecimal margin,String status,Instant openedAt,Instant updatedAt){}
    private static ResponseStatusException missing(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"Futures position unavailable.");}
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed full-position early closure evidence unavailable or inconsistent.");}
    private static boolean exact(BigDecimal x,boolean positive){return x!=null&&x.scale()>=0&&x.scale()<=2&&x.setScale(2).precision()<=19&&(positive?x.signum()>0:x.signum()>=0);}
    private static boolean version(String x){return x!=null&&x.matches("[A-Za-z0-9_.:-]{1,120}");}
    private static Timestamp stamp(Instant x){return Timestamp.from(x.truncatedTo(ChronoUnit.MICROS));}
    private Optional<Closed> history(long owner,String id){
        return db.query("SELECT * FROM paper_futures_closures WHERE user_id=? AND position_id=? FOR UPDATE",(rs,n)->new Closed(id,
            rs.getDate("close_date").toLocalDate(),rs.getBigDecimal("close_price"),rs.getBigDecimal("variation"),
            rs.getBigDecimal("close_fee"),rs.getBigDecimal("margin_released")),owner,id).stream().findFirst();
    }
    public Closed close(String email,String id){
        if(email==null||email.isBlank()||id==null)throw missing();
        var user=users.findByEmailForUpdate(email).orElseThrow(FuturesEarlyClosure::missing);user.requireActive();long owner=user.getId();
        var rows=db.query("SELECT * FROM paper_futures_positions WHERE user_id=? AND id=? FOR UPDATE",(rs,n)->new Position(
            rs.getString("contract_key"),rs.getString("contract_version"),FuturesMarkPolicy.Side.valueOf(rs.getString("side_code")),rs.getInt("units"),
            rs.getDate("opened_date").toLocalDate(),rs.getDate("expiry_date").toLocalDate(),rs.getDate("last_mark_date").toLocalDate(),
            rs.getBigDecimal("last_price"),rs.getBigDecimal("price_tick"),rs.getBigDecimal("reserved_margin"),rs.getString("status"),
            rs.getTimestamp("opened_at").toInstant(),rs.getTimestamp("updated_at").toInstant()),owner,id);
        if(rows.size()!=1)throw missing();var p=rows.getFirst();
        FuturesDecisionReconciliation.verifyLockedHistory(db,owner,id,p.key(),p.version(),p.side().name(),p.units());
        var prior=history(owner,id);if(prior.isPresent())return prior.get();
        if(!Set.of("OPEN","MARGIN_DEFICIT").contains(p.status()))throw unavailable();
        int count=db.queryForObject("SELECT COUNT(*) FROM paper_futures_marks WHERE user_id=? AND position_id=?",Integer.class,owner,id);
        boolean first=count==0;if(first&&!p.last().equals(p.opened()))throw unavailable();
        var versions=db.queryForList("SELECT version_id FROM settlement_calendar_active WHERE exchange_code=? AND segment_code='FNO' FOR UPDATE",String.class,p.key().substring(0,3));
        if(versions.size()!=1)throw unavailable();String calendar=versions.getFirst();
        Instant now=clock.instant();var e=source.current(id,now).orElseThrow(FuturesEarlyClosure::unavailable);
        validate(id,p,e,calendar,now);
        var proposal=FuturesTransitionReview.Proposal.close(owner,id,e);
        var review=FuturesTransitionReview.require(reviews,proposal,now);
        var coverage=db.queryForObject("SELECT COUNT(*) FROM settlement_calendar_versions WHERE id=? AND first_date<=? AND last_date>=?",Integer.class,calendar,p.last(),e.date());
        var next=db.query("SELECT calendar_date FROM settlement_calendar_days WHERE version_id=? AND calendar_date "+(first?">=":">")+" ? AND trading_open=TRUE AND calendar_date<? ORDER BY calendar_date LIMIT 1",
            (rs,n)->rs.getDate(1).toLocalDate(),calendar,p.last(),p.expiry());
        if(coverage!=1||next.size()!=1||!next.getFirst().equals(e.date())||(first&&!p.opened().equals(e.date())))throw unavailable();
        if(!settlement.summary(owner).initialized()||allocation(owner,id).compareTo(p.margin())!=0)throw unavailable();
        Instant checked=clock.instant();if(checked.isBefore(now)||!e.equals(source.current(id,checked).orElse(null)))throw unavailable();
        validate(id,p,e,calendar,checked);
        FuturesTransitionReview.recheck(reviews,proposal,review,checked);
        BigDecimal variation=e.price().subtract(p.lastPrice()).multiply(BigDecimal.valueOf(p.units())).setScale(2);
        if(p.side()==FuturesMarkPolicy.Side.SHORT)variation=variation.negate();
        BigDecimal loss=variation.negate().max(ZERO),spent=p.margin().min(loss),uncovered=loss.subtract(spent),released=p.margin().subtract(spent);
        String event="FUTURES:"+id+":CLOSE";
        accounting.prepare(user);
        accounting.spend(user,FuturesPositions.KIND,id,spent,"CLOSE:LOSS");
        accounting.fee(user,event+":UNCOVERED",uncovered);
        accounting.credit(user,event+":GAIN",variation.max(ZERO));
        accounting.fee(user,event+":FEE",e.fee());
        accounting.release(user,FuturesPositions.KIND,id,released,"CLOSE:FINAL");
        if(allocation(owner,id).signum()!=0)throw new IllegalStateException("Futures close allocation did not reconcile.");
        db.update("""
            INSERT INTO paper_futures_closures(position_id,user_id,close_date,previous_price,close_price,variation,margin_before,margin_spent,
            uncovered_loss,margin_released,close_fee,calendar_version,execution_version,executed_at,published_at,applied_at,decision_sha256)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,id,owner,e.date(),p.lastPrice(),e.price(),variation,p.margin(),spent,uncovered,released,e.fee(),calendar,e.executionVersion(),
            stamp(e.executedAt()),stamp(e.publishedAt()),stamp(checked),FuturesTransitionReview.digest(FuturesTransitionReview.payload(review)));
        FuturesTransitionReview.persist(db,review,checked);
        return history(owner,id).orElseThrow();
    }
    private BigDecimal allocation(long owner,String id){
        return db.queryForObject("SELECT COALESCE(SUM(remaining_amount),0) FROM settlement_allocations WHERE user_id=? AND reference_kind=? AND reference_id=?",
            BigDecimal.class,owner,FuturesPositions.KIND,id).setScale(2);
    }
    private static void validate(String id,Position p,Evidence e,String calendar,Instant now){
        if(!id.equals(e.positionId())||!p.key().equals(e.contractKey())||!p.version().equals(e.contractVersion())||
            e.closingSide()==null||e.closingSide()==p.side()||e.units()!=p.units()||!e.cashSettlementPosted()||e.date()==null||!e.date().isBefore(p.expiry())||
            !calendar.equals(e.calendarVersion())||!version(e.executionVersion())||!exact(e.price(),true)||e.price().compareTo(new BigDecimal("10000000"))>0||
            e.price().remainder(p.tick()).signum()!=0||!exact(e.fee(),false)||e.sessionOpen()==null||e.sessionClose()==null||e.executedAt()==null||e.publishedAt()==null||
            !e.sessionOpen().isBefore(e.sessionClose())||e.executedAt().isBefore(e.sessionOpen())||!e.executedAt().isBefore(e.sessionClose())||
            e.executedAt().isBefore(p.openedAt())||e.executedAt().isBefore(p.updatedAt())||e.publishedAt().isBefore(e.executedAt())||e.publishedAt().isAfter(now)||
            !e.sessionOpen().atZone(SettlementCalendar.INDIA).toLocalDate().equals(e.date())||!e.sessionClose().atZone(SettlementCalendar.INDIA).toLocalDate().equals(e.date()))
            throw unavailable();
    }
}
