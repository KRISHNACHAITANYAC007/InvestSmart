package com.example.investsmart.investment;

import com.example.investsmart.entity.User;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.*;
import java.sql.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Internal, unregistered paper bond coupon lifecycle. No default source, endpoint or scheduler.
 * Record entitlement and actual reviewed payment are separate financial events.
 */
@Transactional
public class BondCoupons {
    public record Request(String isin,String eventId){
        public Request{
            if(isin==null||!isin.matches("IN[A-Z0-9]{10}")||!version(eventId))
                throw new IllegalArgumentException("Invalid coupon identity.");
        }
    }
    public record EntitlementReview(long owner,Request request,Instant recordCutoff,LocalDate paymentDate,
        long eligibleUnits,BigDecimal ratePerUnit,String termsVersion,String recordVersion,boolean complete){}
    public record PaymentReview(long owner,Request request,String paymentId,String paymentVersion,
        Instant paidAt,BigDecimal amount,boolean posted){}
    public interface Source{
        Optional<EntitlementReview> entitlement(long owner,Request request,Instant now);
        Optional<PaymentReview> payment(long owner,Request request,Instant now);
    }
    public record Coupon(String id,Request request,Instant recordCutoff,LocalDate paymentDate,LocalDate maturity,
        long eligibleUnits,BigDecimal ratePerUnit,BigDecimal amount,String termsVersion,String recordVersion,
        Instant createdAt,String status,String paymentId,String paymentVersion,Instant paidAt,Instant postedAt){}
    private record Stored(long owner,Coupon coupon,String entitlementFingerprint,String paymentFingerprint){}
    private record CashEvent(String eventKey,String action,BigDecimal amount,String kind,String reference,String fingerprint,boolean redemptionConflict){}
    private final UserRepository users;
    private final JdbcTemplate db;
    private final SettlementAccounting accounting;
    private final SettlementStatus settlement;
    private final ListedExecutions listed;
    private final Clock clock;
    private final Source source;
    public BondCoupons(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,
        ListedExecutions listed,Clock clock,Source source){
        this.users=Objects.requireNonNull(users);this.db=Objects.requireNonNull(db);this.accounting=Objects.requireNonNull(accounting);
        this.settlement=Objects.requireNonNull(settlement);this.listed=Objects.requireNonNull(listed);
        this.clock=Objects.requireNonNull(clock);this.source=Objects.requireNonNull(source);
    }
    private static boolean version(String s){return s!=null&&s.matches("[A-Za-z0-9_.:-]{1,120}");}
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed bond coupon evidence unavailable or inconsistent.");}
    private static ResponseStatusException conflict(){return new ResponseStatusException(HttpStatus.CONFLICT,"Bond coupon identity already used.");}
    private static LocalDate day(Instant value){return value.atZone(SettlementCalendar.INDIA).toLocalDate();}
    private static Instant precise(Instant value){return value.truncatedTo(ChronoUnit.MICROS);}
    private static Timestamp stamp(Instant value){return Timestamp.from(precise(value));}
    private static boolean validTime(Instant value){return value!=null&&value.equals(precise(value));}
    private static BigDecimal rate(BigDecimal value){
        if(value==null||value.signum()<=0)throw unavailable();
        try{var r=value.setScale(6,RoundingMode.UNNECESSARY);if(r.precision()>19)throw unavailable();return r;}
        catch(ArithmeticException invalid){throw unavailable();}
    }
    private static BigDecimal amount(long units,BigDecimal value){
        if(units<1||units>10000000000L)throw unavailable();
        try{var a=rate(value).multiply(BigDecimal.valueOf(units)).setScale(2,RoundingMode.UNNECESSARY);
            if(a.precision()>19||a.signum()<=0)throw unavailable();return a;}
        catch(ArithmeticException invalid){throw unavailable();}
    }
    private User owner(String email,Request request){
        if(request==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if(email==null||email.isBlank())throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var u=users.findByEmailForUpdate(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        u.requireActive();ListedIdentityBoundary.lock(db);return u;
    }
    private static String entitlementFingerprint(long owner,Coupon c){
        return SettlementFunds.journalFingerprint("BOND_COUPON_ENTITLEMENT",c.amount(),"BOND_COUPON",c.id(),
            Long.toString(owner),c.request().isin(),c.request().eventId(),c.recordCutoff().toString(),c.paymentDate().toString(),
            c.maturity().toString(),Long.toString(c.eligibleUnits()),c.ratePerUnit().toPlainString(),c.termsVersion(),c.recordVersion(),c.createdAt().toString());
    }
    private static String paymentFingerprint(long owner,Coupon c){
        return SettlementFunds.journalFingerprint("BOND_COUPON_PAYMENT",c.amount(),"BOND_COUPON",c.id(),
            entitlementFingerprint(owner,c),c.paymentId(),c.paymentVersion(),c.paidAt().toString(),c.postedAt().toString());
    }
    private static Instant instant(ResultSet rs,String col)throws SQLException{
        Timestamp value=rs.getTimestamp(col);return value==null?null:value.toInstant();
    }
    private static Stored map(ResultSet rs,int n)throws SQLException{
        try{
            var c=new Coupon(rs.getString("id"),new Request(rs.getString("isin"),rs.getString("event_id")),
                instant(rs,"record_cutoff"),rs.getDate("payment_date").toLocalDate(),rs.getDate("maturity").toLocalDate(),
                rs.getLong("units"),rs.getBigDecimal("rate_per_unit"),rs.getBigDecimal("amount"),rs.getString("terms_version"),
                rs.getString("record_version"),instant(rs,"created_at"),rs.getString("status"),rs.getString("payment_id"),
                rs.getString("payment_version"),instant(rs,"paid_at"),instant(rs,"posted_at"));
            return new Stored(rs.getLong("user_id"),c,rs.getString("entitlement_fingerprint"),rs.getString("payment_fingerprint"));
        }catch(IllegalArgumentException|NullPointerException invalid){throw unavailable();}
    }
    private Optional<Stored> find(long owner,Request request){
        var rows=db.query("SELECT * FROM paper_bond_coupons WHERE user_id=? AND isin=? AND event_id=? FOR UPDATE",
            BondCoupons::map,owner,request.isin(),request.eventId());
        if(rows.size()>1)throw unavailable();
        if(!rows.isEmpty()&&!request.equals(rows.getFirst().coupon().request()))throw conflict();
        return rows.stream().findFirst();
    }
    private static void verifyOwnerJournal(JdbcTemplate db,long owner){
        // Check both directions in one statement; either missing counterpart fails closed.
        if(Boolean.TRUE.equals(db.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM settlement_journal j WHERE j.user_id=? AND j.event_key LIKE 'CREDIT:BOND!_COUPON:%' ESCAPE '!'
              AND NOT EXISTS(SELECT 1 FROM paper_bond_coupons c WHERE c.user_id=j.user_id AND c.status='PAID'
                  AND j.event_key=CONCAT('CREDIT:BOND_COUPON:',c.id)))
                OR EXISTS(SELECT 1 FROM paper_bond_coupons c WHERE c.user_id=? AND c.status='PAID'
              AND NOT EXISTS(SELECT 1 FROM settlement_journal j WHERE j.user_id=c.user_id AND
                  j.event_key=CONCAT('CREDIT:BOND_COUPON:',c.id)))
            """,Boolean.class,owner,owner)))throw unavailable();
    }
    private Coupon verify(User u,Stored stored){
        verifyOwnerJournal(db,u.getId());
        return verifyStored(db,u.getId(),stored,clock.instant(),true);
    }
    private static Coupon verifyStored(JdbcTemplate db,long owner,Stored stored,Instant now,boolean lock){
        var c=verifyPersisted(db,owner,stored,now);
        var position=ListedExecutions.recordPosition(db,owner,c.request().isin(),c.recordCutoff(),now,lock);
        if(position.settledUnits()!=c.eligibleUnits()||!Objects.equals(position.maturity(),c.maturity()))throw unavailable();
        return c;
    }
    private static Coupon verifyPersisted(JdbcTemplate db,long owner,Stored stored,Instant now){
        var c=stored.coupon();
        if(stored.owner()!=owner||c.id()==null||!c.id().matches("[0-9a-f-]{36}")||
            !version(c.termsVersion())||!version(c.recordVersion())||!validTime(c.recordCutoff())||!validTime(c.createdAt())||
            c.createdAt().isBefore(c.recordCutoff())||c.createdAt().isAfter(now)||
            c.paymentDate().isBefore(day(c.recordCutoff()))||c.paymentDate().isAfter(c.maturity())||
            amount(c.eligibleUnits(),c.ratePerUnit()).compareTo(c.amount())!=0||
            !entitlementFingerprint(owner,c).equals(stored.entitlementFingerprint()))throw unavailable();
        // Callers verify the owner journal once before processing the bounded receipt set.
        String eventKey="CREDIT:BOND_COUPON:"+c.id();
        var cash=db.query("""
            SELECT event_key,action,amount,reference_kind,reference_id,fingerprint,
                EXISTS(SELECT 1 FROM paper_bond_redemptions WHERE user_id=? AND payment_id=?)
            FROM settlement_journal WHERE user_id=? AND event_key=?
            """,(rs,n)->new CashEvent(rs.getString(1),rs.getString(2),rs.getBigDecimal(3),rs.getString(4),rs.getString(5),rs.getString(6),rs.getBoolean(7)),
            owner,c.paymentId(),owner,eventKey);
        if("ENTITLED".equals(c.status())){
            if(!cash.isEmpty()||c.paymentId()!=null||c.paymentVersion()!=null||c.paidAt()!=null||c.postedAt()!=null||stored.paymentFingerprint()!=null)
                throw unavailable();
        }else if("PAID".equals(c.status())){
            if(!version(c.paymentId())||!version(c.paymentVersion())||!validTime(c.paidAt())||!validTime(c.postedAt())||
                c.paidAt().isBefore(c.recordCutoff())||day(c.paidAt()).isBefore(c.paymentDate())||c.postedAt().isBefore(c.paidAt())||
                c.postedAt().isBefore(c.createdAt())||c.postedAt().isAfter(now)||
                !paymentFingerprint(owner,c).equals(stored.paymentFingerprint())||cash.size()!=1)throw unavailable();
            // A payment identity must remain unique across coupon and redemption receipts
            // for this owner even when inspecting saved evidence.
            var j=cash.getFirst();
            if(j.redemptionConflict())throw unavailable();
            // A case/accent-insensitive SQL match is not an exact durable event identity.
            if(!eventKey.equals(j.eventKey())||!"SETTLED_CREDIT".equals(j.action())||j.amount().compareTo(c.amount())!=0||j.kind()!=null||j.reference()!=null||
                !SettlementFunds.journalFingerprint("SETTLED_CREDIT",c.amount(),null,null).equals(j.fingerprint()))throw unavailable();
        }else throw unavailable();
        return c;
    }
    record RedemptionCoverage(List<String> events,String fingerprint){}
    // Verify only persisted coupon evidence here; the supplied historical-unit reader
    // uses the already reconciled trade rows and never recursively reads redemption.
    static RedemptionCoverage redemptionCoverage(JdbcTemplate db,long owner,String isin,LocalDate maturity,
            Instant paidAt,Instant now,boolean lock,java.util.function.ToLongFunction<Instant> historicalUnits){
        verifyOwnerJournal(db,owner);
        var rows=db.query("SELECT * FROM paper_bond_coupons WHERE user_id=? AND isin=? ORDER BY id LIMIT 101"+(lock?" FOR UPDATE":""),
            BondCoupons::map,owner,isin);
        if(rows.size()>100)throw unavailable();
        var events=new TreeMap<String,String>();
        for(var row:rows){
            var c=verifyPersisted(db,owner,row,now);
            if(!"PAID".equals(c.status())||!maturity.equals(c.maturity())||
                !c.recordCutoff().isBefore(paidAt)||c.paidAt().isAfter(paidAt)||
                historicalUnits.applyAsLong(c.recordCutoff())!=c.eligibleUnits()||
                events.put(c.request().eventId(),row.paymentFingerprint())!=null)throw unavailable();
        }
        var parts=new ArrayList<String>();
        events.forEach((event,digest)->{parts.add(event);parts.add(digest);});
        String digest=SettlementFunds.journalFingerprint("BOND_REDEMPTION_COUPON_COVERAGE",new BigDecimal("0.00"),
            "BOND",isin,parts.toArray(String[]::new));
        return new RedemptionCoverage(List.copyOf(events.keySet()),digest);
    }
    /** Store a reviewed historical entitlement. No cash or units are changed. */
    public Coupon record(String email,Request request){
        var u=owner(email,request);long uid=u.getId();
        var prior=find(uid,request);if(prior.isPresent())return verify(u,prior.get());
        BondRedemptions.requireOpen(db,uid,request.isin());
        verifyOwnerJournal(db,uid);
        Instant now=clock.instant();
        var review=source.entitlement(uid,request,now).orElseThrow(BondCoupons::unavailable);
        if(review.owner()!=uid||!request.equals(review.request())||!review.complete()||
            !version(review.termsVersion())||!version(review.recordVersion())||
            !validTime(review.recordCutoff())||review.recordCutoff().isAfter(now)||review.paymentDate()==null||
            review.paymentDate().isBefore(day(review.recordCutoff())))throw unavailable();
        var r=rate(review.ratePerUnit());var cash=amount(review.eligibleUnits(),r);
        var position=listed.bondRecordPosition(u.getEmail(),request.isin(),review.recordCutoff());
        if(position.maturity()==null||position.settledUnits()!=review.eligibleUnits()||review.paymentDate().isAfter(position.maturity()))throw unavailable();
        // Reject a conflicting event alias or inconsistent common terms across owners.
        var common=db.query("SELECT * FROM paper_bond_coupons WHERE isin=? AND (event_id=? OR record_cutoff=?) LIMIT 10001 FOR UPDATE",
            BondCoupons::map,request.isin(),request.eventId(),stamp(review.recordCutoff()));
        if(common.size()>10000)throw unavailable();
        for(var x:common){
            var c=x.coupon();
            // Do not trust common terms from a corrupted foreign entitlement.
            if(!entitlementFingerprint(x.owner(),c).equals(x.entitlementFingerprint()))throw unavailable();
            if(!request.equals(c.request())||!review.recordCutoff().equals(c.recordCutoff())||
                !review.paymentDate().equals(c.paymentDate())||!position.maturity().equals(c.maturity())||
                r.compareTo(c.ratePerUnit())!=0||!review.termsVersion().equals(c.termsVersion()))throw conflict();
        }
        Instant checked=clock.instant();
        if(checked.isBefore(now)||!review.equals(source.entitlement(uid,request,checked).orElse(null)))throw unavailable();
        var c=new Coupon(UUID.randomUUID().toString(),request,review.recordCutoff(),review.paymentDate(),position.maturity(),
            review.eligibleUnits(),r,cash,review.termsVersion(),review.recordVersion(),precise(checked),"ENTITLED",null,null,null,null);
        db.update("""
            INSERT INTO paper_bond_coupons(id,user_id,isin,event_id,record_cutoff,payment_date,maturity,units,rate_per_unit,amount,
                terms_version,record_version,entitlement_fingerprint,created_at,status) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,'ENTITLED')
            """,c.id(),uid,request.isin(),request.eventId(),stamp(c.recordCutoff()),c.paymentDate(),c.maturity(),c.eligibleUnits(),c.ratePerUnit(),c.amount(),
            c.termsVersion(),c.recordVersion(),entitlementFingerprint(uid,c),stamp(c.createdAt()));
        return verify(u,find(uid,request).orElseThrow(BondCoupons::unavailable));
    }
    /** Credit exactly one previously recorded entitlement, only with reviewed payment evidence. */
    public Coupon pay(String email,Request request){
        var u=owner(email,request);long uid=u.getId();
        var c=verify(u,find(uid,request).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND)));
        if("PAID".equals(c.status()))return c;
        Instant now=clock.instant();
        var review=source.payment(uid,request,now).orElseThrow(BondCoupons::unavailable);
        if(review.owner()!=uid||!request.equals(review.request())||!review.posted()||
            !version(review.paymentId())||!version(review.paymentVersion())||!validTime(review.paidAt())||
            review.paidAt().isAfter(now)||review.paidAt().isBefore(c.recordCutoff())||day(review.paidAt()).isBefore(c.paymentDate())||
            review.amount()==null||review.amount().compareTo(c.amount())!=0)throw unavailable();
        if(!db.queryForList("SELECT id FROM paper_bond_coupons WHERE user_id=? AND payment_id=? FOR UPDATE",String.class,uid,review.paymentId()).isEmpty())
            throw conflict();
        if(!db.queryForList("SELECT id FROM paper_bond_redemptions WHERE user_id=? AND payment_id=? FOR UPDATE",String.class,uid,review.paymentId()).isEmpty())throw conflict();
        var balance=settlement.summary(uid);if(!balance.initialized()||balance.settled()==null)throw unavailable();
        Instant checked=clock.instant();
        if(checked.isBefore(now)||!review.equals(source.payment(uid,request,checked).orElse(null)))throw unavailable();
        var paid=new Coupon(c.id(),request,c.recordCutoff(),c.paymentDate(),c.maturity(),c.eligibleUnits(),c.ratePerUnit(),c.amount(),
            c.termsVersion(),c.recordVersion(),c.createdAt(),"PAID",review.paymentId(),review.paymentVersion(),review.paidAt(),precise(checked));
        accounting.prepare(u);accounting.credit(u,"BOND_COUPON:"+c.id(),c.amount());
        if(db.update("""
            UPDATE paper_bond_coupons SET status='PAID',payment_id=?,payment_version=?,paid_at=?,posted_at=?,payment_fingerprint=?
                WHERE id=? AND user_id=? AND status='ENTITLED'
            """,paid.paymentId(),paid.paymentVersion(),stamp(paid.paidAt()),stamp(paid.postedAt()),paymentFingerprint(uid,paid),c.id(),uid)!=1)throw unavailable();
        return verify(u,find(uid,request).orElseThrow(BondCoupons::unavailable));
    }
    /** Report only saved, reconciled paper coupon receipts in the selected posting period.
     * All selected owner's saved entitlements are checked, including orphan credit detection.
     * Never call the source or acquire financial locks from a read-only report.
     */
    public static com.example.investsmart.dto.CombinedFinancialEvidence.CouponSummary readOwnedSnapshot(
            JdbcTemplate db,User user,Instant from,Instant to,Instant now){
        if(!org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()||
            !org.springframework.transaction.support.TransactionSynchronizationManager.isCurrentTransactionReadOnly()||
            !Integer.valueOf(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ).equals(
                org.springframework.transaction.support.TransactionSynchronizationManager.getCurrentTransactionIsolationLevel()))
            throw new IllegalStateException("Read-only repeatable-read coupon report snapshot required");
        user.requireActive();
        long owner=user.getId();
        try{
            verifyOwnerJournal(db,owner);
            var rows=db.query("SELECT * FROM paper_bond_coupons WHERE user_id=? ORDER BY id LIMIT 21",BondCoupons::map,owner);
            if(rows.size()>20)return new com.example.investsmart.dto.CombinedFinancialEvidence.CouponSummary(
                com.example.investsmart.dto.CombinedFinancialEvidence.CouponStatus.COUPON_LIMIT_EXCEEDED,null,null);
            int count=0;BigDecimal received=new BigDecimal("0.00");
            var histories=new HashMap<String,java.util.function.Function<Instant,ListedExecutions.BondRecordPosition>>();
            for(var row:rows){
                var c=verifyPersisted(db,owner,row,now);
                var position=histories.computeIfAbsent(c.request().isin(),
                    isin->ListedExecutions.couponPositionReader(db,owner,isin,now)).apply(c.recordCutoff());
                if(position.settledUnits()!=c.eligibleUnits()||!Objects.equals(position.maturity(),c.maturity()))throw unavailable();
                if("PAID".equals(c.status())&&!c.postedAt().isBefore(from)&&c.postedAt().isBefore(to)){
                    count++;received=received.add(c.amount());
                }
            }
            return new com.example.investsmart.dto.CombinedFinancialEvidence.CouponSummary(
                com.example.investsmart.dto.CombinedFinancialEvidence.CouponStatus.VERIFIED_SAVED_PAYMENTS,count,received);
        }catch(ResponseStatusException invalid){
            if(invalid.getStatusCode().value()!=503&&invalid.getStatusCode().value()!=409)throw invalid;
            return new com.example.investsmart.dto.CombinedFinancialEvidence.CouponSummary(
                com.example.investsmart.dto.CombinedFinancialEvidence.CouponStatus.INCOMPLETE_EVIDENCE,null,null);
        }
    }
    /** Bounded owner-only history from a read-only repeatable-read snapshot. */
    static List<Coupon> savedHistory(JdbcTemplate db,User user,String isin,Instant now){
        user.requireActive();long owner=user.getId();
        verifyOwnerJournal(db,owner);
        var rows=db.query("SELECT * FROM paper_bond_coupons WHERE user_id=? AND isin=? ORDER BY record_cutoff,id LIMIT 21",
            BondCoupons::map,owner,isin);
        if(rows.size()>20)throw unavailable();
        if(rows.isEmpty())return List.of();
        var history=ListedExecutions.couponPositionReader(db,owner,isin,now);
        var result=new ArrayList<Coupon>();
        for(var row:rows){
            var c=verifyPersisted(db,owner,row,now);
            if(!isin.equals(c.request().isin()))throw unavailable();
            var position=history.apply(c.recordCutoff());
            if(position.settledUnits()!=c.eligibleUnits()||!Objects.equals(position.maturity(),c.maturity()))throw unavailable();
            result.add(c);
        }
        return List.copyOf(result);
    }
    /** Exact saved receipt lookup within the caller's read-only snapshot. */
    static Coupon savedCoupon(JdbcTemplate db,User user,Request request,Instant now){
        user.requireActive();long owner=user.getId();
        var rows=db.query("SELECT * FROM paper_bond_coupons WHERE user_id=? AND isin=? AND event_id=? LIMIT 2",
            BondCoupons::map,owner,request.isin(),request.eventId());
        if(rows.size()>1)throw unavailable();
        if(rows.isEmpty()||!request.equals(rows.getFirst().coupon().request()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        verifyOwnerJournal(db,owner);
        return verifyStored(db,owner,rows.getFirst(),now,false);
    }
    /** Owner-scoped verified inspection; neither a provider call nor a payment attempt. */
    public Coupon inspect(String email,Request request){
        var u=owner(email,request);verifyOwnerJournal(db,u.getId());
        return verify(u,find(u.getId(),request).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND)));
    }
}
