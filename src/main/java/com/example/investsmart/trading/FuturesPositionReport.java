package com.example.investsmart.trading;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.SettlementFunds;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Owned, bounded, read-only reconciliation of the selected durable futures position.
 * No registration, provider calls, account-wide balance, unrealized P&L or cash-debt attribution.
 * Composite charge magnitude is not an additional reserve/spend cash delta.
 */
public class FuturesPositionReport {
    private static final BigDecimal ZERO=new BigDecimal("0.00");
    private static final int MAX_MARKS=1000;
    private final UserRepository users;
    private final JdbcTemplate db;
    public FuturesPositionReport(UserRepository users,JdbcTemplate db){this.users=users;this.db=db;}
    public record Mark(LocalDate date,BigDecimal price,BigDecimal variation,BigDecimal fee,BigDecimal marginSpent,
            BigDecimal uncoveredLoss,BigDecimal marginAdded,BigDecimal marginReleased,BigDecimal marginAfter,String status){}
    public record Closure(LocalDate date,BigDecimal price,BigDecimal variation,BigDecimal fee,BigDecimal marginSpent,BigDecimal uncoveredLoss,BigDecimal marginReleased){}
    public record Report(String positionId,String status,BigDecimal openingFee,List<Mark> marks,Closure closure,BigDecimal postedVariation,
            BigDecimal recordedFees,BigDecimal postedVariationLessFees,BigDecimal reservedMargin,
            boolean completeFinancialHistory,String limitation){
        public Report{marks=List.copyOf(marks);}
    }
    private record Position(String key,String version,String side,int units,LocalDate opened,LocalDate expiry,LocalDate last,BigDecimal entry,
            BigDecimal price,BigDecimal initialMargin,BigDecimal margin,BigDecimal openingFee,String status){}
    private record StoredMark(LocalDate date,BigDecimal previous,BigDecimal price,BigDecimal variation,BigDecimal before,
            BigDecimal spent,BigDecimal uncovered,BigDecimal added,BigDecimal released,BigDecimal after,BigDecimal required,
            BigDecimal fee,boolean finalSettlement,String status){}
    private record StoredClosure(LocalDate date,BigDecimal previous,BigDecimal price,BigDecimal variation,BigDecimal before,
            BigDecimal spent,BigDecimal uncovered,BigDecimal released,BigDecimal fee){}
    private record Event(String action,BigDecimal amount,String kind,String reference,String fingerprint){}
    private static ResponseStatusException missing(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"Futures position unavailable.");}
    private static ResponseStatusException inconsistent(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Selected futures evidence unavailable or inconsistent.");}
    private static void require(boolean condition){if(!condition)throw inconsistent();}
    private static boolean eq(BigDecimal a,BigDecimal b){return a!=null&&b!=null&&a.compareTo(b)==0;}
    private static LocalDate date(java.sql.ResultSet row,String name)throws java.sql.SQLException{return row.getDate(name).toLocalDate();}
    private static BigDecimal amount(java.sql.ResultSet row,String name)throws java.sql.SQLException{return row.getBigDecimal(name);}
    private static void event(Map<String,Event> events,String key,String action,BigDecimal amount,String kind,String reference){
        require(amount!=null&&amount.signum()>=0);
        Event actual=events.remove(key);
        if(amount.signum()==0){require(actual==null);return;}
        require(actual!=null&&action.equals(actual.action())&&eq(amount,actual.amount())&&Objects.equals(kind,actual.kind())&&Objects.equals(reference,actual.reference()));
        String fingerprint="RESERVE".equals(action)?SettlementFunds.journalFingerprint(action,amount.setScale(2),kind,reference,"false"):
            SettlementFunds.journalFingerprint(action,amount.setScale(2),kind,reference);
        require(fingerprint.equals(actual.fingerprint()));
    }
    /** Shared owner-wide preflight for bounded futures summaries. Closed funding is still financial evidence. */
    public static boolean hasOrphanFinancialEvidence(JdbcTemplate db,long owner){
        return Boolean.TRUE.equals(db.queryForObject("""
            SELECT CASE WHEN EXISTS(
                SELECT 1 FROM settlement_allocations a WHERE a.user_id=? AND (
                    (a.reference_kind='PAPER_FUTURES' AND NOT EXISTS(
                        SELECT 1 FROM paper_futures_positions p WHERE p.user_id=a.user_id AND p.id=a.reference_id))
                    OR (a.reference_kind='PAYMENT' AND LEFT(a.reference_id,13)='FUTURES_OPEN:' AND NOT EXISTS(
                        SELECT 1 FROM paper_futures_positions p WHERE p.user_id=a.user_id AND p.id=SUBSTRING(a.reference_id,14)))
                )
            ) OR EXISTS(
                SELECT 1 FROM settlement_journal j WHERE j.user_id=? AND (
                    (j.reference_kind='PAPER_FUTURES' AND NOT EXISTS(
                        SELECT 1 FROM paper_futures_positions p WHERE p.user_id=j.user_id AND p.id=j.reference_id))
                    OR (j.reference_kind='PAYMENT' AND LEFT(j.reference_id,13)='FUTURES_OPEN:' AND NOT EXISTS(
                        SELECT 1 FROM paper_futures_positions p WHERE p.user_id=j.user_id AND p.id=SUBSTRING(j.reference_id,14)))
                    OR ((LEFT(j.event_key,15) IN ('CHARGE:FUTURES:','CREDIT:FUTURES:')) AND
                        (SUBSTRING(j.event_key,52,1)<>':' OR NOT EXISTS(
                            SELECT 1 FROM paper_futures_positions p WHERE p.user_id=j.user_id AND p.id=SUBSTRING(j.event_key,16,36))))
                    OR (LEFT(j.event_key,16)='RESERVE:FUTURES:' AND
                        (SUBSTRING(j.event_key,53,1)<>':' OR NOT EXISTS(
                            SELECT 1 FROM paper_futures_positions p WHERE p.user_id=j.user_id AND p.id=SUBSTRING(j.event_key,17,36))))
                )
            ) THEN TRUE ELSE FALSE END
            """,Boolean.class,owner,owner));
    }
    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ,propagation=Propagation.REQUIRES_NEW)
    public Report read(String email,String id){
        if(email==null||email.isBlank()||id==null||!id.matches("[0-9a-f-]{36}"))throw missing();
        var user=users.findByEmailIgnoreCase(email).orElseThrow(FuturesPositionReport::missing);user.requireActive();
        return readOwned(db,user.getId(),id,false);
    }
    /** Called only after the shared user and position locks. Current locking reads
     * ensure a caller's earlier repeatable-read snapshot cannot certify stale history. */
    static void verifyLocked(JdbcTemplate db,long owner,String id){
        readOwned(db,owner,id,true);
    }
    /** Internal adapter: caller must already hold the shared owner and selected position locks. */
    public static Report readUnderOwnerLock(JdbcTemplate db,long owner,String id){
        if(!org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("Transaction required.");
        return readOwned(db,owner,id,true);
    }
    private static Report readOwned(JdbcTemplate db,long uid,String id,boolean locked){
        if(id==null||!id.matches("[0-9a-f-]{36}"))throw inconsistent();
        String lock=locked?" FOR UPDATE":"";
        var positions=db.query("SELECT * FROM paper_futures_positions WHERE user_id=? AND id=?"+lock,(row,n)->new Position(
            row.getString("contract_key"),row.getString("contract_version"),row.getString("side_code"),row.getInt("units"),date(row,"opened_date"),date(row,"expiry_date"),date(row,"last_mark_date"),
            amount(row,"entry_price"),amount(row,"last_price"),amount(row,"initial_margin"),amount(row,"reserved_margin"),amount(row,"opening_fee"),row.getString("status")),uid,id);
        if(positions.size()!=1)throw missing();var p=positions.getFirst();
        var provenance=new FuturesDecisionReconciliation(db,uid,id,p.key(),p.version(),p.side(),p.units(),locked);
        var marks=db.query("SELECT * FROM paper_futures_marks WHERE user_id=? AND position_id=? ORDER BY mark_date LIMIT 1001"+lock,(row,n)->{provenance.verify(row,true);return new StoredMark(
            date(row,"mark_date"),amount(row,"previous_price"),amount(row,"mark_price"),amount(row,"variation"),amount(row,"margin_before"),
            amount(row,"margin_spent"),amount(row,"uncovered_loss"),amount(row,"margin_added"),amount(row,"margin_released"),amount(row,"margin_after"),
            amount(row,"required_margin"),amount(row,"mark_fee"),row.getBoolean("final_settlement"),row.getString("position_status"));},uid,id);
        require(marks.size()<=MAX_MARKS);
        require(Set.of("LONG","SHORT").contains(p.side())&&p.units()>0);
        String kind=FuturesPositions.KIND,open="FUTURES_OPEN:"+id,prefix="FUTURES:"+id+":";
        // The UUID-shaped position ID is validated above; LIKE cannot contain user-supplied wildcards.
        var events=new HashMap<String,Event>();
        db.query("""
            SELECT event_key,action,amount,reference_kind,reference_id,fingerprint FROM settlement_journal
            WHERE user_id=? AND ((reference_kind=? AND reference_id=?) OR
                (reference_kind='PAYMENT' AND reference_id=?) OR event_key LIKE ? OR event_key LIKE ? OR event_key LIKE ?)
            LIMIT 6010
            """+lock,row->{
                String key=row.getString("event_key");require(events.put(key,new Event(row.getString("action"),amount(row,"amount"),
                    row.getString("reference_kind"),row.getString("reference_id"),row.getString("fingerprint")))==null);
            },uid,kind,id,open,"CHARGE:"+prefix+"%","CREDIT:"+prefix+"%","RESERVE:"+prefix+"%");
        require(events.size()<=6009);
        event(events,"RESERVE:"+kind+":"+id,"RESERVE",p.initialMargin(),kind,id);
        event(events,"RESERVE:PAYMENT:"+open,"RESERVE",p.openingFee(),"PAYMENT",open);
        event(events,"SPEND:PAYMENT:"+open+":FULL","SPEND",p.openingFee(),"PAYMENT",open);
        BigDecimal margin=p.initialMargin(),price=p.entry(),variation=ZERO,fees=p.openingFee();
        LocalDate last=p.opened();String status="OPEN";boolean first=true;
        var result=new ArrayList<Mark>();
        for(var m:marks){
            require(!"SETTLED".equals(status)&&(first?last.equals(m.date()):m.date().isAfter(last))&&!m.date().isAfter(p.expiry()));
            require(eq(price,m.previous())&&eq(margin,m.before()));
            BigDecimal change=m.price().subtract(price).multiply(BigDecimal.valueOf(p.units()));
            if("SHORT".equals(p.side()))change=change.negate();
            require(eq(change,m.variation())&&eq(m.spent().add(m.uncovered()),change.negate().max(ZERO)));
            require(eq(m.spent(),margin.min(change.negate().max(ZERO)))&&eq(m.after(),margin.subtract(m.spent()).add(m.added()).subtract(m.released())));
            require(m.finalSettlement()==m.date().equals(p.expiry()));
            if(m.finalSettlement())require("SETTLED".equals(m.status())&&m.after().signum()==0&&m.required().signum()==0&&m.added().signum()==0);
            else require(Set.of("OPEN","MARGIN_DEFICIT").contains(m.status())&&m.required().signum()>0&&m.released().signum()==0&&
                (!"OPEN".equals(m.status())||m.after().compareTo(m.required())>=0));
            String key=prefix+m.date();
            event(events,"SPEND:"+kind+":"+id+":"+m.date()+":LOSS","SPEND",m.spent(),kind,id);
            event(events,"CHARGE:"+key+":UNCOVERED","REALIZED_CHARGE",m.uncovered(),null,null);
            event(events,"CREDIT:"+key+":GAIN","SETTLED_CREDIT",change.max(ZERO),null,null);
            event(events,"CHARGE:"+key+":FEE","REALIZED_CHARGE",m.fee(),null,null);
            event(events,"RESERVE:"+key+":TOPUP","RESERVE",m.added(),kind,id);
            event(events,"RELEASE:"+kind+":"+id+":"+m.date()+":FINAL","RELEASE",m.released(),kind,id);
            variation=variation.add(change);fees=fees.add(m.fee());price=m.price();margin=m.after();last=m.date();status=m.status();first=false;
            result.add(new Mark(last,price,change,m.fee(),m.spent(),m.uncovered(),m.added(),m.released(),margin,status));
        }
        require(last.equals(p.last())&&eq(price,p.price())&&eq(margin,p.margin())&&status.equals(p.status()));
        var closures=db.query("SELECT * FROM paper_futures_closures WHERE user_id=? AND position_id=? LIMIT 2"+lock,(row,n)->{provenance.verify(row,false);return new StoredClosure(
            date(row,"close_date"),amount(row,"previous_price"),amount(row,"close_price"),amount(row,"variation"),amount(row,"margin_before"),
            amount(row,"margin_spent"),amount(row,"uncovered_loss"),amount(row,"margin_released"),amount(row,"close_fee"));},uid,id);
        require(closures.size()<=1);Closure closure=null;
        if(!closures.isEmpty()){
            var c=closures.getFirst();require(!"SETTLED".equals(status)&&(first?last.equals(c.date()):c.date().isAfter(last))&&c.date().isBefore(p.expiry()));
            require(eq(price,c.previous())&&eq(margin,c.before()));
            BigDecimal change=c.price().subtract(price).multiply(BigDecimal.valueOf(p.units()));
            if("SHORT".equals(p.side()))change=change.negate();
            require(eq(change,c.variation())&&eq(c.spent(),margin.min(change.negate().max(ZERO)))&&eq(c.spent().add(c.uncovered()),change.negate().max(ZERO))&&eq(margin,c.spent().add(c.released())));
            String key=prefix+"CLOSE";
            event(events,"SPEND:"+kind+":"+id+":CLOSE:LOSS","SPEND",c.spent(),kind,id);
            event(events,"CHARGE:"+key+":UNCOVERED","REALIZED_CHARGE",c.uncovered(),null,null);
            event(events,"CREDIT:"+key+":GAIN","SETTLED_CREDIT",change.max(ZERO),null,null);
            event(events,"CHARGE:"+key+":FEE","REALIZED_CHARGE",c.fee(),null,null);
            event(events,"RELEASE:"+kind+":"+id+":CLOSE:FINAL","RELEASE",c.released(),kind,id);
            closure=new Closure(c.date(),c.price(),change,c.fee(),c.spent(),c.uncovered(),c.released());
            variation=variation.add(change);fees=fees.add(c.fee());margin=ZERO;status="CLOSED";
        }
        require(events.isEmpty());
        BigDecimal allocation=FuturesMarginAllocation.read(db,uid,id,locked);
        require(eq(allocation,margin));
        return new Report(id,status,p.openingFee(),result,closure,variation,fees,variation.subtract(fees),margin,false,
            "Selected posted futures variation and recorded fee magnitudes only. Not complete account history, cash movement totals, unrealized P&L, tax, or attribution of composite-charge cash versus debt."+(p.version().startsWith("SIM_INDEX_V1:")?" Explicit owner-local simulated execution, margin, charges and scenario settlement; not exchange-authoritative.":"")+provenance.finish());
    }
}
