package com.example.investsmart.trading;

import com.example.investsmart.entity.User;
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

/** Internal paper-only opening boundary. No registered bean, API, job or provider access.
 * Evidence source must supply previously reviewed local facts; never perform remote I/O under the user lock.
 * Do not register before the durable marking/expiry/risk lifecycle and authorized data acceptance are complete.
 */
@Transactional
public class FuturesPositions {
    public static final String KIND="PAPER_FUTURES";
    private final UserRepository users;
    private final JdbcTemplate db;
    private final SettlementAccounting accounting;
    private final SettlementStatus settlement;
    private final Clock clock;
    private final EvidenceSource source;
    public FuturesPositions(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,
            SettlementStatus settlement,Clock clock,EvidenceSource source){
        this.users=Objects.requireNonNull(users);this.db=Objects.requireNonNull(db);this.accounting=Objects.requireNonNull(accounting);
        this.settlement=Objects.requireNonNull(settlement);this.clock=Objects.requireNonNull(clock);this.source=Objects.requireNonNull(source);
    }
    public record Request(String requestId,String contractKey,FuturesMarkPolicy.Side side,int units){
        public Request{
            if(requestId==null||!requestId.matches("[A-Za-z0-9-]{16,80}")||contractKey==null||
                !contractKey.matches("(NSE|BSE)_FO\\|[0-9]{1,30}")||side==null||units<1||units>1000000)
                throw new IllegalArgumentException("Invalid futures request.");
            requestId=requestId.toLowerCase(Locale.ROOT);
        }
    }
    public record Evidence(String contractKey,FuturesMarkPolicy.Side side,int units,int lotSize,
            LocalDate sessionDate,LocalDate expiry,BigDecimal price,BigDecimal tick,
            BigDecimal requiredMargin,BigDecimal openingFee,String contractVersion,String sessionVersion,
            String marginVersion,boolean cashSettled,Instant observedAt,Instant sessionOpen,Instant sessionClose){}
    @FunctionalInterface public interface EvidenceSource {
        Optional<Evidence> current(Request request,Instant now);
    }
    public record Position(String id,long ownerId,String requestId,String contractKey,FuturesMarkPolicy.Side side,int units,
            LocalDate expiry,LocalDate lastMarkDate,BigDecimal lastPrice,BigDecimal reservedMargin,String status){}
    private static ResponseStatusException fail(HttpStatus status,String message){return new ResponseStatusException(status,message);}
    private User owner(String email,boolean lock){
        if(email==null||email.isBlank())throw fail(HttpStatus.UNAUTHORIZED,"Authenticated account required.");
        var user=(lock?users.findByEmailForUpdate(email):users.findByEmailIgnoreCase(email)).orElseThrow(()->fail(HttpStatus.UNAUTHORIZED,"Authenticated account required."));
        user.requireActive();return user;
    }
    // The terminal child is authoritative for early closure; the parent preserves the last daily-mark snapshot.
    private static final String VIEW="SELECT p.*,CASE WHEN c.position_id IS NULL THEN p.status ELSE 'CLOSED' END AS effective_status,"+
        "CASE WHEN c.position_id IS NULL THEN p.reserved_margin ELSE 0.00 END AS effective_margin FROM paper_futures_positions p "+
        "LEFT JOIN paper_futures_closures c ON c.position_id=p.id AND c.user_id=p.user_id ";
    private static Position map(java.sql.ResultSet rs,int n)throws java.sql.SQLException{
        return new Position(rs.getString("id"),rs.getLong("user_id"),rs.getString("request_id"),rs.getString("contract_key"),
            FuturesMarkPolicy.Side.valueOf(rs.getString("side_code")),rs.getInt("units"),rs.getDate("expiry_date").toLocalDate(),
            rs.getDate("last_mark_date").toLocalDate(),rs.getBigDecimal("last_price"),rs.getBigDecimal("effective_margin"),rs.getString("effective_status"));
    }
    private Optional<Position> replay(long uid,Request request){
        var prior=db.query(VIEW+"WHERE p.user_id=? AND p.request_id=? FOR UPDATE",FuturesPositions::map,uid,request.requestId());
        if(prior.isEmpty())return Optional.empty();
        var p=prior.getFirst();
        if(!p.contractKey().equals(request.contractKey())||p.side()!=request.side()||p.units()!=request.units())
            throw fail(HttpStatus.CONFLICT,"Request ID already used for different futures details.");
        return Optional.of(p);
    }
    @Transactional(readOnly=true)
    public Position inspect(String email,String id){
        long uid=owner(email,false).getId();
        var rows=db.query(VIEW+"WHERE p.user_id=? AND p.id=?",FuturesPositions::map,uid,id);
        if(rows.isEmpty())throw fail(HttpStatus.NOT_FOUND,"Futures position not found.");
        return rows.getFirst();
    }
    public Position open(String email,Request request){
        if(request==null)throw fail(HttpStatus.BAD_REQUEST,"Futures request required.");
        var user=owner(email,true);long uid=user.getId();
        var prior=replay(uid,request);if(prior.isPresent())return prior.get();
        if(db.queryForObject("SELECT COUNT(*) FROM paper_futures_positions p WHERE p.user_id=? AND p.status='MARGIN_DEFICIT' AND NOT EXISTS (SELECT 1 FROM paper_futures_closures c WHERE c.position_id=p.id AND c.user_id=p.user_id)",Integer.class,uid)>0)
            throw fail(HttpStatus.BAD_REQUEST,"Existing futures margin deficit blocks new futures positions.");
        Instant now=clock.instant();
        var e=source.current(request,now).orElseThrow(()->fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed futures evidence unavailable."));
        validate(request,e,now);
        BigDecimal total=e.requiredMargin().add(e.openingFee());
        var snapshot=settlement.summary(uid);
        if(!snapshot.initialized()||snapshot.settled()==null)throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Initialized settlement account required.");
        if(snapshot.settled().compareTo(total)<0)throw fail(HttpStatus.BAD_REQUEST,"Insufficient settled cash for futures margin and fee.");
        Instant checked=clock.instant();
        if(checked.isBefore(now)||!e.equals(source.current(request,checked).orElse(null)))throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed futures evidence changed.");
        validate(request,e,checked);
        String id=UUID.randomUUID().toString();
        Timestamp at=Timestamp.from(checked.truncatedTo(java.time.temporal.ChronoUnit.MICROS));
        accounting.prepare(user);
        accounting.reserve(user,KIND,id,e.requiredMargin(),false);
        accounting.pay(user,"FUTURES_OPEN:"+id,e.openingFee(),true);
        db.update("""
            INSERT INTO paper_futures_positions(id,user_id,request_id,contract_key,side_code,units,lot_size,
            expiry_date,opened_date,last_mark_date,entry_price,last_price,price_tick,initial_margin,reserved_margin,opening_fee,
            contract_version,session_version,margin_version,observed_at,opened_at,updated_at,status)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'OPEN')
            """,id,uid,request.requestId(),request.contractKey(),request.side().name(),request.units(),e.lotSize(),
            e.expiry(),e.sessionDate(),e.sessionDate(),e.price(),e.price(),e.tick(),e.requiredMargin(),e.requiredMargin(),e.openingFee(),
            e.contractVersion(),e.sessionVersion(),e.marginVersion(),Timestamp.from(e.observedAt().truncatedTo(java.time.temporal.ChronoUnit.MICROS)),at,at);
        return replay(uid,request).orElseThrow();
    }
    private static boolean exact(BigDecimal v,boolean positive){
        return v!=null&&v.scale()>=0&&v.scale()<=2&&v.precision()<=19&&v.setScale(2).precision()<=19&&(positive?v.signum()>0:v.signum()>=0);
    }
    private static boolean version(String s){return s!=null&&s.matches("[A-Za-z0-9_.:-]{1,120}");}
    private static void validate(Request r,Evidence e,Instant now){
        if(e==null||!e.cashSettled()||!r.contractKey().equals(e.contractKey())||r.side()!=e.side()||r.units()!=e.units()||e.lotSize()<1||r.units()%e.lotSize()!=0||
            e.sessionDate()==null||e.expiry()==null||!e.sessionDate().equals(now.atZone(SettlementCalendar.INDIA).toLocalDate())||!e.expiry().isAfter(e.sessionDate())||
            !exact(e.price(),true)||!exact(e.tick(),true)||e.price().compareTo(new BigDecimal("10000000"))>0||e.price().remainder(e.tick()).signum()!=0||
            !exact(e.requiredMargin(),true)||!exact(e.openingFee(),false)||e.requiredMargin().add(e.openingFee()).setScale(2).precision()>19||
            !version(e.contractVersion())||!version(e.sessionVersion())||!version(e.marginVersion())||
            e.observedAt()==null||e.observedAt().isAfter(now)||e.observedAt().isBefore(now.minusSeconds(60))||
            e.sessionOpen()==null||e.sessionClose()==null||now.isBefore(e.sessionOpen())||!now.isBefore(e.sessionClose())||e.observedAt().isBefore(e.sessionOpen())||
            !e.sessionOpen().atZone(SettlementCalendar.INDIA).toLocalDate().equals(e.sessionDate())||!e.sessionClose().atZone(SettlementCalendar.INDIA).toLocalDate().equals(e.sessionDate()))
            throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed futures evidence unavailable or inconsistent.");
    }
}
