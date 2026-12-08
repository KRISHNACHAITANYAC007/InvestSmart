package com.example.investsmart.investment;

import com.example.investsmart.entity.User;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.*;
import java.sql.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.ToLongFunction;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Unregistered internal paper-bond maturity lifecycle; no default source or automatic cash posting. */
@Transactional
public class BondRedemptions {
    public record Request(String isin,String eventId){
        public Request{
            if(isin==null||!isin.matches("IN[A-Z0-9]{10}")||!version(eventId))
                throw new IllegalArgumentException("Invalid redemption identity.");
        }
    }
    public record Review(long owner,Request request,LocalDate maturity,long units,BigDecimal ratePerUnit,BigDecimal amount,
        String termsVersion,String reviewVersion,String paymentId,Instant paidAt,boolean posted,
        boolean couponCoverageComplete,List<String> couponEvents){
        public Review{if(couponEvents!=null)couponEvents=List.copyOf(couponEvents);}
    }
    @FunctionalInterface public interface Source{Optional<Review> current(long owner,Request request,Instant now);}
    public record Receipt(String id,Request request,LocalDate maturity,long units,BigDecimal ratePerUnit,BigDecimal amount,
        String termsVersion,String reviewVersion,String paymentId,int couponCount,String couponFingerprint,Instant paidAt,Instant postedAt){}
    private record Stored(long owner,Receipt receipt,String fingerprint){}
    private record Cash(String eventKey,String action,BigDecimal amount,String kind,String reference,String fingerprint){}
    private final UserRepository users;private final JdbcTemplate db;private final SettlementAccounting accounting;
    private final SettlementStatus settlement;private final Clock clock;private final Source source;
    public BondRedemptions(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,Clock clock,Source source){
        this.users=Objects.requireNonNull(users);this.db=Objects.requireNonNull(db);this.accounting=Objects.requireNonNull(accounting);
        this.settlement=Objects.requireNonNull(settlement);this.clock=Objects.requireNonNull(clock);this.source=Objects.requireNonNull(source);
    }
    private static boolean version(String s){return s!=null&&s.matches("[A-Za-z0-9_.:-]{1,120}");}
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed bond redemption evidence unavailable or inconsistent.");}
    private static ResponseStatusException conflict(){return new ResponseStatusException(HttpStatus.CONFLICT,"Bond redemption identity already used.");}
    private static LocalDate day(Instant at){return at.atZone(SettlementCalendar.INDIA).toLocalDate();}
    private static Instant precise(Instant at){return at.truncatedTo(ChronoUnit.MICROS);}
    private static boolean validTime(Instant at){return at!=null&&at.equals(precise(at));}
    private static BigDecimal rate(BigDecimal value){
        if(value==null||value.signum()<=0)throw unavailable();
        try{var r=value.setScale(6,RoundingMode.UNNECESSARY);if(r.precision()>19)throw unavailable();return r;}
        catch(ArithmeticException invalid){throw unavailable();}
    }
    private static BigDecimal amount(long units,BigDecimal value){
        if(units<1||units>10000000000L)throw unavailable();
        try{var a=rate(value).multiply(BigDecimal.valueOf(units)).setScale(2,RoundingMode.UNNECESSARY);
            if(a.signum()<=0||a.precision()>19)throw unavailable();return a;}
        catch(ArithmeticException invalid){throw unavailable();}
    }
    private User owner(String email,Request request){
        if(request==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if(email==null||email.isBlank())throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var u=users.findByEmailForUpdate(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        u.requireActive();ListedIdentityBoundary.lock(db);return u;
    }
    private static String fingerprint(long owner,Receipt c){
        return SettlementFunds.journalFingerprint("BOND_REDEMPTION",c.amount(),"BOND_REDEMPTION",c.id(),
            Long.toString(owner),c.request().isin(),c.request().eventId(),c.maturity().toString(),Long.toString(c.units()),
            c.ratePerUnit().toPlainString(),c.termsVersion(),c.reviewVersion(),c.paymentId(),Integer.toString(c.couponCount()),
            c.couponFingerprint(),c.paidAt().toString(),c.postedAt().toString());
    }
    private static Stored map(ResultSet rs,int n)throws SQLException{
        try{
            var c=new Receipt(rs.getString("id"),new Request(rs.getString("isin"),rs.getString("event_id")),
                rs.getDate("maturity").toLocalDate(),rs.getLong("units"),rs.getBigDecimal("rate_per_unit"),rs.getBigDecimal("amount"),
                rs.getString("terms_version"),rs.getString("review_version"),rs.getString("payment_id"),rs.getInt("coupon_count"),
                rs.getString("coupon_fingerprint"),rs.getTimestamp("paid_at").toInstant(),rs.getTimestamp("posted_at").toInstant());
            return new Stored(rs.getLong("user_id"),c,rs.getString("fingerprint"));
        }catch(IllegalArgumentException|NullPointerException invalid){throw unavailable();}
    }
    static void verifyOwnerJournal(JdbcTemplate db,long owner){
        // Check both directions in one statement; either missing counterpart fails closed.
        if(Boolean.TRUE.equals(db.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM settlement_journal j WHERE j.user_id=? AND j.event_key LIKE 'CREDIT:BOND!_REDEMPTION:%' ESCAPE '!'
              AND NOT EXISTS(SELECT 1 FROM paper_bond_redemptions r WHERE r.user_id=j.user_id AND j.event_key=CONCAT('CREDIT:BOND_REDEMPTION:',r.id)))
                OR EXISTS(SELECT 1 FROM paper_bond_redemptions r WHERE r.user_id=?
              AND NOT EXISTS(SELECT 1 FROM settlement_journal j WHERE j.user_id=r.user_id AND j.event_key=CONCAT('CREDIT:BOND_REDEMPTION:',r.id)))
            """,Boolean.class,owner,owner)))throw unavailable();
    }
    static void requireOpen(JdbcTemplate db,long owner,String isin){
        verifyOwnerJournal(db,owner);
        if(!db.queryForList("SELECT id FROM paper_bond_redemptions WHERE user_id=? AND isin=? FOR UPDATE",String.class,owner,isin).isEmpty())
            throw unavailable();
    }
    private static Receipt verifyStored(Stored stored,Instant now){
        var c=stored.receipt();
        if(stored.owner()<1||c.id()==null||!c.id().matches("[0-9a-f-]{36}")||!version(c.termsVersion())||
            !version(c.reviewVersion())||!version(c.paymentId())||c.couponCount()<0||c.couponCount()>100||
            c.couponFingerprint()==null||!c.couponFingerprint().matches("[0-9a-f]{64}")||
            !validTime(c.paidAt())||!validTime(c.postedAt())||day(c.paidAt()).isBefore(c.maturity())||
            c.postedAt().isBefore(c.paidAt())||c.postedAt().isAfter(now)||
            amount(c.units(),c.ratePerUnit()).compareTo(c.amount())!=0||
            !fingerprint(stored.owner(),c).equals(stored.fingerprint()))throw unavailable();
        return c;
    }
    /** Reconcile against already verified historical trades. Never mutate balances or recurse through the holding reader. */
    static Receipt reconcile(JdbcTemplate db,long owner,String isin,long units,Instant latest,LocalDate maturity,
            boolean pending,Instant now,boolean lock,ToLongFunction<Instant> historicalUnits){
        verifyOwnerJournal(db,owner);
        var rows=db.query("SELECT * FROM paper_bond_redemptions WHERE user_id=? AND isin=?"+(lock?" FOR UPDATE":""),
            BondRedemptions::map,owner,isin);
        if(rows.isEmpty())return null;
        if(rows.size()!=1)throw unavailable();
        var stored=rows.getFirst();var c=verifyStored(stored,now);
        if(stored.owner()!=owner||!isin.equals(c.request().isin())||pending||units!=c.units()||!Objects.equals(maturity,c.maturity())||
            latest==null||latest.isAfter(c.paidAt()))throw unavailable();
        var coverage=BondCoupons.redemptionCoverage(db,owner,isin,maturity,c.paidAt(),now,lock,historicalUnits);
        if(coverage.events().size()!=c.couponCount()||!coverage.fingerprint().equals(c.couponFingerprint()))throw unavailable();
        String eventKey="CREDIT:BOND_REDEMPTION:"+c.id();
        var cash=db.query("SELECT event_key,action,amount,reference_kind,reference_id,fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",
            (rs,n)->new Cash(rs.getString(1),rs.getString(2),rs.getBigDecimal(3),rs.getString(4),rs.getString(5),rs.getString(6)),owner,eventKey);
        if(cash.size()!=1)throw unavailable();
        var j=cash.getFirst();
        // Require the exact saved journal identity even on insensitive database collations.
        if(!eventKey.equals(j.eventKey())||!"SETTLED_CREDIT".equals(j.action())||j.amount().compareTo(c.amount())!=0||j.kind()!=null||j.reference()!=null||
            !SettlementFunds.journalFingerprint("SETTLED_CREDIT",c.amount(),null,null).equals(j.fingerprint()))throw unavailable();
        if(!db.queryForList("SELECT id FROM paper_bond_coupons WHERE user_id=? AND payment_id=?",String.class,owner,c.paymentId()).isEmpty())throw unavailable();
        return c;
    }
    public Receipt apply(String email,Request request){
        var u=owner(email,request);long uid=u.getId();Instant now=clock.instant();
        var prior=ListedExecutions.redemptionReceipt(db,uid,request.isin(),now);
        if(prior!=null){if(!request.equals(prior.request()))throw conflict();return prior;}
        var r=source.current(uid,request,now).orElseThrow(BondRedemptions::unavailable);
        if(r.owner()!=uid||!request.equals(r.request())||!r.posted()||!r.couponCoverageComplete()||
            r.maturity()==null||!validTime(r.paidAt())||r.paidAt().isAfter(now)||day(r.paidAt()).isBefore(r.maturity())||
            !version(r.termsVersion())||!version(r.reviewVersion())||!version(r.paymentId())||
            r.couponEvents()==null||r.couponEvents().size()>100||r.couponEvents().stream().anyMatch(x->!version(x)))throw unavailable();
        var rate=rate(r.ratePerUnit());var cash=amount(r.units(),rate);
        if(r.amount()==null||cash.compareTo(r.amount())!=0)throw unavailable();
        var position=ListedExecutions.prepareRedemption(db,uid,request.isin(),r.paidAt(),now);
        var events=new TreeSet<>(r.couponEvents());
        if(position.units()!=r.units()||!position.maturity().equals(r.maturity())||events.size()!=r.couponEvents().size()||
            !List.copyOf(events).equals(position.coverage().events()))throw unavailable();
        var common=db.query("SELECT * FROM paper_bond_redemptions WHERE isin=? LIMIT 10001 FOR UPDATE",BondRedemptions::map,request.isin());
        if(common.size()>10000)throw unavailable();
        for(var row:common){
            var other=verifyStored(row,now);
            if(!request.equals(other.request())||!r.maturity().equals(other.maturity())||rate.compareTo(other.ratePerUnit())!=0||
                !r.termsVersion().equals(other.termsVersion()))throw conflict();
        }
        if(!db.queryForList("SELECT id FROM paper_bond_redemptions WHERE user_id=? AND payment_id=? FOR UPDATE",String.class,uid,r.paymentId()).isEmpty()||
            !db.queryForList("SELECT id FROM paper_bond_coupons WHERE user_id=? AND payment_id=? FOR UPDATE",String.class,uid,r.paymentId()).isEmpty())throw conflict();
        var balance=settlement.summary(uid);if(!balance.initialized()||balance.settled()==null)throw unavailable();
        Instant checked=clock.instant();
        if(checked.isBefore(now)||!r.equals(source.current(uid,request,checked).orElse(null)))throw unavailable();
        var receipt=new Receipt(UUID.randomUUID().toString(),request,r.maturity(),r.units(),rate,cash,r.termsVersion(),r.reviewVersion(),
            r.paymentId(),events.size(),position.coverage().fingerprint(),r.paidAt(),precise(checked));
        accounting.prepare(u);accounting.credit(u,"BOND_REDEMPTION:"+receipt.id(),cash);
        if(db.update("""
            INSERT INTO paper_bond_redemptions(id,user_id,isin,event_id,maturity,units,rate_per_unit,amount,terms_version,review_version,
                payment_id,coupon_count,coupon_fingerprint,paid_at,posted_at,fingerprint) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,receipt.id(),uid,request.isin(),request.eventId(),receipt.maturity(),receipt.units(),receipt.ratePerUnit(),receipt.amount(),
            receipt.termsVersion(),receipt.reviewVersion(),receipt.paymentId(),receipt.couponCount(),receipt.couponFingerprint(),
            Timestamp.from(receipt.paidAt()),Timestamp.from(receipt.postedAt()),fingerprint(uid,receipt))!=1)throw unavailable();
        var saved=ListedExecutions.redemptionReceipt(db,uid,request.isin(),clock.instant());
        if(!receipt.equals(saved))throw unavailable();
        return saved;
    }
    /** Reconciled saved redemption receipts, not a gain or P&L calculation. */
    public static com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionSummary readOwnedSnapshot(
            JdbcTemplate db,User user,Instant from,Instant to,Instant now){
        if(!org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()||
            !org.springframework.transaction.support.TransactionSynchronizationManager.isCurrentTransactionReadOnly()||
            !Integer.valueOf(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ).equals(
                org.springframework.transaction.support.TransactionSynchronizationManager.getCurrentTransactionIsolationLevel()))
            throw new IllegalStateException("Read-only repeatable-read redemption report snapshot required");
        user.requireActive();long uid=user.getId();
        try{
            verifyOwnerJournal(db,uid);
            var rows=db.query("SELECT * FROM paper_bond_redemptions WHERE user_id=? ORDER BY id LIMIT 21",BondRedemptions::map,uid);
            if(rows.size()>20)return new com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionSummary(
                com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionStatus.REDEMPTION_LIMIT_EXCEEDED,null,null,null,null);
            int count=0;long units=0;BigDecimal cash=new BigDecimal("0.00"),acquisition=new BigDecimal("0.00");
            for(var row:rows){
                var evidence=ListedExecutions.redemptionReportEvidence(db,uid,row.receipt().request().isin(),now);
                var receipt=evidence.receipt();
                if(!receipt.equals(row.receipt()))throw unavailable();
                if(!receipt.postedAt().isBefore(from)&&receipt.postedAt().isBefore(to)){
                    count++;units=Math.addExact(units,receipt.units());cash=cash.add(receipt.amount());
                    acquisition=acquisition==null||evidence.acquisitionCash()==null?null:acquisition.add(evidence.acquisitionCash());
                }
            }
            return new com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionSummary(
                com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionStatus.VERIFIED_SAVED_REDEMPTIONS,count,units,cash,acquisition);
        }catch(ResponseStatusException invalid){
            if(invalid.getStatusCode().value()!=503&&invalid.getStatusCode().value()!=409)throw invalid;
            return new com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionSummary(
                com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionStatus.INCOMPLETE_EVIDENCE,null,null,null,null);
        }
    }
    /** No provider calls or financial locks; called within a read-only snapshot. */
    static Optional<Receipt> savedReceipt(JdbcTemplate db,User user,String isin,Instant now){
        user.requireActive();long owner=user.getId();
        verifyOwnerJournal(db,owner);
        var rows=db.query("SELECT * FROM paper_bond_redemptions WHERE user_id=? AND isin=? LIMIT 2",BondRedemptions::map,owner,isin);
        if(rows.isEmpty())return Optional.empty();
        if(rows.size()!=1)throw unavailable();
        var receipt=ListedExecutions.redemptionReportEvidence(db,owner,isin,now).receipt();
        if(!receipt.equals(rows.getFirst().receipt())||!isin.equals(receipt.request().isin()))throw unavailable();
        return Optional.of(receipt);
    }
    public Receipt inspect(String email,Request request){
        var u=owner(email,request);
        var receipt=ListedExecutions.redemptionReceipt(db,u.getId(),request.isin(),clock.instant());
        if(receipt==null||!request.equals(receipt.request()))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return receipt;
    }
}
