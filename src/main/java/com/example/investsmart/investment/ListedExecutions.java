package com.example.investsmart.investment;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.*;
import java.time.*;
import java.sql.Timestamp;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Unregistered, settled-only educational ETF/bond ledger. No external order or legacy equity lot conversion.
 * A trusted internal review source must establish actual eligibility, trade, fees, settlement and delivered units.
 * Bond coupons, corporate actions, maturity proceeds and pending orders are not synthesized.
 */
@Transactional
public class ListedExecutions {
    public enum Side { BUY, SELL }
    public record Request(String requestId,ListedInvestmentPreview.Product product,String key,Side side,int units){
        public Request{
            if(requestId==null||!requestId.matches("[a-z0-9-]{16,80}")||product==null||key==null||
                !key.matches("(NSE|BSE)_EQ\\|IN[A-Z0-9]{10}")||side==null||units<1||units>1000000)
                throw new IllegalArgumentException("Invalid listed investment request.");
        }
    }
    public record Review(long owner,Request request,String executionId,ListedInvestmentPreview.Evidence evidence,
            BigDecimal fees,String termsVersion,String executionVersion,String calendarVersion,
            Instant executedAt,Instant settledAt,boolean cashAndUnitsPosted){}
    @FunctionalInterface public interface Source {Optional<Review> current(long owner,Request request,Instant now);}
    public record Posted(String id,Request request,String executionId,String isin,BigDecimal price,BigDecimal gross,
            BigDecimal fees,BigDecimal cash,LocalDate tradeDate,LocalDate settlementDate,LocalDate maturity){}
    private final UserRepository users;private final JdbcTemplate db;private final SettlementAccounting accounting;
    private final SettlementStatus settlement;private final Clock clock;private final Source source;
    public ListedExecutions(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,Clock clock,Source source){
        this.users=users;this.db=db;this.accounting=accounting;this.settlement=settlement;this.clock=clock;this.source=Objects.requireNonNull(source);
    }
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed listed execution unavailable or inconsistent.");}
    private static ResponseStatusException conflict(){return new ResponseStatusException(HttpStatus.CONFLICT,"Listed request or execution already used.");}
    private static boolean version(String s){return s!=null&&s.matches("[A-Za-z0-9_.:-]{1,120}");}
    private com.example.investsmart.entity.User owner(String email,boolean lock){
        if(email==null||email.isBlank())throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var u=(lock?users.findByEmailForUpdate(email):users.findByEmailIgnoreCase(email)).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        u.requireActive();return u;
    }
    private static LocalDate day(Instant i){return i.atZone(SettlementCalendar.INDIA).toLocalDate();}
    private static Timestamp stamp(Instant i){return Timestamp.from(i.truncatedTo(ChronoUnit.MICROS));}
    private static LocalDate date(java.sql.ResultSet r,String name)throws java.sql.SQLException{var d=r.getDate(name);return d==null?null:d.toLocalDate();}
    private static Posted map(java.sql.ResultSet r,int n)throws java.sql.SQLException{
        return new Posted(r.getString("id"),new Request(r.getString("request_id"),ListedInvestmentPreview.Product.valueOf(r.getString("product")),r.getString("instrument_key"),Side.valueOf(r.getString("side_code")),r.getInt("units")),
            r.getString("execution_id"),r.getString("isin"),r.getBigDecimal("price"),r.getBigDecimal("gross"),r.getBigDecimal("fees"),r.getBigDecimal("cash"),date(r,"trade_date"),date(r,"settlement_date"),date(r,"maturity"));
    }
    private Optional<Posted> replay(long uid,Request req){
        var rows=db.query("SELECT * FROM paper_listed_executions WHERE user_id=? AND request_id=? FOR UPDATE",(r,n)->historical(r,n).posted(),uid,req.requestId());
        if(rows.isEmpty())return Optional.empty();
        var p=rows.getFirst();if(!p.request().equals(req))throw conflict();return Optional.of(p);
    }
    private record Holding(long units,Instant latest,LocalDate maturity){}
    private record Stored(Posted posted,Instant settled){}
    private record ExpectedEvent(String action,BigDecimal amount,String kind,String reference,String fingerprint){}
    private record ActualEvent(String key,String action,BigDecimal amount,String kind,String reference,String fingerprint){}
    private static void expect(Map<String,ExpectedEvent> expected,String key,String action,BigDecimal amount,String kind,String ref,String... extra){
        if(expected.put(key,new ExpectedEvent(action,amount,kind,ref,SettlementFunds.journalFingerprint(action,amount.setScale(2),kind,ref,extra)))!=null)throw unavailable();
    }
    // At most three bounded selects per 200 executions, instead of two or three per execution.
    private void verifyCashBatch(long uid,List<Posted> posts){
        for(int offset=0;offset<posts.size();offset+=200){
            var expected=new HashMap<String,ExpectedEvent>();var refs=new ArrayList<String>();
            for(var p:posts.subList(offset,Math.min(offset+200,posts.size()))){
                String ref="LISTED:"+p.id();
                if(p.request().side()==Side.BUY){
                    expect(expected,"RESERVE:PAYMENT:"+ref,"RESERVE",p.cash(),"PAYMENT",ref,"false");
                    expect(expected,"SPEND:PAYMENT:"+ref+":FULL","SPEND",p.cash(),"PAYMENT",ref);
                    refs.add(ref);
                }else expect(expected,"CREDIT:"+ref,"SETTLED_CREDIT",p.cash(),null,null);
            }
            var args=new ArrayList<Object>();args.add(uid);args.addAll(expected.keySet());
            var rows=db.query("SELECT event_key,action,amount,reference_kind,reference_id,fingerprint FROM settlement_journal WHERE user_id=? AND event_key IN ("+String.join(",",Collections.nCopies(expected.size(),"?"))+")",
                (rs,n)->new ActualEvent(rs.getString(1),rs.getString(2),rs.getBigDecimal(3),rs.getString(4),rs.getString(5),rs.getString(6)),args.toArray());
            for(var row:rows){
                var e=expected.remove(row.key());
                if(e==null||!e.action().equals(row.action())||e.amount().compareTo(row.amount())!=0||!Objects.equals(e.kind(),row.kind())||!Objects.equals(e.reference(),row.reference())||!e.fingerprint().equals(row.fingerprint()))throw unavailable();
            }
            if(!expected.isEmpty())throw unavailable();
            if(!refs.isEmpty()){
                args.clear();args.add(uid);args.addAll(refs);
                if(db.queryForObject("SELECT COUNT(*) FROM settlement_allocations WHERE user_id=? AND reference_kind='PAYMENT' AND reference_id IN ("+String.join(",",Collections.nCopies(refs.size(),"?"))+") AND remaining_amount<>0",Integer.class,args.toArray())!=0)throw unavailable();
            }
        }
    }

    private Stored historical(java.sql.ResultSet r,int n)throws java.sql.SQLException{
        try {
            var p=map(r,n);
            var e=new ListedInvestmentPreview.Evidence(p.request().product(),p.request().key(),p.isin(),true,
                r.getInt("lot_size"),r.getInt("max_units"),ListedInvestmentPreview.Basis.valueOf(r.getString("basis")),
                p.price(),p.tradeDate(),p.settlementDate(),p.maturity());
            Instant executed=r.getTimestamp("executed_at").toInstant(), settled=r.getTimestamp("settled_at").toInstant(),
                applied=r.getTimestamp("applied_at").toInstant();
            var estimate=ListedInvestmentPreview.preview(p.request().product(),p.request().key(),p.request().units(),p.fees(),day(executed),e,true);
            if(estimate==null||!day(settled).equals(p.settlementDate())||executed.isAfter(settled)||settled.isAfter(applied)||
                !version(r.getString("terms_version"))||!version(r.getString("execution_version"))||!version(r.getString("calendar_version"))||
                p.executionId()==null||!p.executionId().matches("[a-z0-9_.:-]{1,120}")||
                estimate.consideration().compareTo(p.gross())!=0||estimate.fees().compareTo(p.fees())!=0)throw unavailable();
            var expected=p.request().side()==Side.BUY?estimate.requiredCash():estimate.consideration().subtract(estimate.fees());
            if(expected.signum()<=0||expected.compareTo(p.cash())!=0)throw unavailable();
            return new Stored(p,settled);
        }catch(IllegalArgumentException|ArithmeticException invalid){throw unavailable();}
    }
    private void verifyOwnerJournal(long uid){
        int orphan=db.queryForObject("""
            SELECT COUNT(*) FROM settlement_journal j WHERE j.user_id=? AND
             (j.event_key LIKE 'RESERVE:PAYMENT:LISTED:%' OR j.event_key LIKE 'SPEND:PAYMENT:LISTED:%' OR j.event_key LIKE 'CREDIT:LISTED:%')
             AND NOT EXISTS (SELECT 1 FROM paper_listed_executions f WHERE f.user_id=j.user_id AND
               ((f.side_code='BUY' AND (j.event_key=CONCAT('RESERVE:PAYMENT:LISTED:',f.id) OR j.event_key=CONCAT('SPEND:PAYMENT:LISTED:',f.id,':FULL')))
                OR (f.side_code='SELL' AND j.event_key=CONCAT('CREDIT:LISTED:',f.id))))
            """,Integer.class,uid);
        if(orphan!=0)throw unavailable();
    }
    private Holding history(long uid,ListedInvestmentPreview.Product product,String isin,boolean lock){
        var rows=db.query("SELECT * FROM paper_listed_executions WHERE user_id=? AND product=? AND isin=? ORDER BY settled_at,id LIMIT 10001"+(lock?" FOR UPDATE":""),
            this::historical,uid,product.name(),isin);
        if(rows.size()>10000||(lock&&rows.size()==10000))throw unavailable();
        // The same owner/ISIN must not be represented as two different listed products.
        if(!db.queryForList("SELECT id FROM paper_listed_executions WHERE user_id=? AND isin=? AND product<>? LIMIT 1"+(lock?" FOR UPDATE":""),String.class,uid,isin,product.name()).isEmpty())throw unavailable();
        verifyOwnerJournal(uid);
        verifyCashBatch(uid,rows.stream().map(Stored::posted).toList());
        long units=0;Instant latest=null;LocalDate maturity=null;
        for(var row:rows){
            var p=row.posted();
            if(latest!=null&&(!Objects.equals(maturity,p.maturity())||(!latest.equals(row.settled())&&units<0)))throw unavailable();
            units+=p.request().side()==Side.BUY?p.request().units():-p.request().units();
            latest=row.settled();maturity=p.maturity();
        }
        if(units<0||units>10000000000L)throw unavailable();
        return new Holding(units,latest,maturity);
    }
    @Transactional(readOnly=true)
    public long holding(String email,ListedInvestmentPreview.Product product,String isin){
        if(product==null||isin==null||!isin.matches("IN[A-Z0-9]{10}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return history(owner(email,false).getId(),product,isin,false).units();
    }
    @Transactional(readOnly=true)
    public Posted inspect(String email,String id){
        var rows=db.query("SELECT * FROM paper_listed_executions WHERE user_id=? AND id=?",(r,n)->historical(r,n).posted(),owner(email,false).getId(),id);
        if(rows.size()!=1)throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var p=rows.getFirst();
        history(owner(email,false).getId(),p.request().product(),p.isin(),false);
        return p;
    }
    public Posted apply(String email,Request req){
        if(req==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var user=owner(email,true);long uid=user.getId();
        var prior=replay(uid,req);if(prior.isPresent()){
            history(uid,req.product(),prior.get().isin(),true);return prior.get();
        }
        Instant now=clock.instant();var review=source.current(uid,req,now).orElseThrow(ListedExecutions::unavailable);
        if(review.owner()!=uid||!req.equals(review.request())||!review.cashAndUnitsPosted()||
            review.executionId()==null||!review.executionId().matches("[a-z0-9_.:-]{1,120}")||
            !version(review.termsVersion())||!version(review.executionVersion())||!version(review.calendarVersion())||
            review.evidence()==null||review.executedAt()==null||review.settledAt()==null||
            review.executedAt().isAfter(review.settledAt())||review.settledAt().isAfter(now))throw unavailable();
        var e=review.evidence();
        var estimate=ListedInvestmentPreview.preview(req.product(),req.key(),req.units(),review.fees(),day(review.executedAt()),e,true);
        if(estimate==null||!day(review.settledAt()).equals(e.settlementDate()))throw unavailable();
        if(!db.queryForList("SELECT id FROM paper_listed_executions WHERE user_id=? AND execution_id=? FOR UPDATE",String.class,uid,review.executionId()).isEmpty())throw conflict();
        // Quarantine any explicit legacy catalog collision, including the opposite exchange.
        // A catalog row alone is sufficient to prevent new listed mutations; do not convert existing lots.
        if(db.queryForObject("SELECT COUNT(*) FROM stocks WHERE UPPER(isin)=? OR UPPER(instrument_key) IN (?,?)",
                Long.class,e.isin(),"NSE_EQ|"+e.isin(),"BSE_EQ|"+e.isin())!=0)throw unavailable();
        var h=history(uid,req.product(),e.isin(),true);
        if(h.latest()!=null&&(!Objects.equals(h.maturity(),e.maturity())||stamp(review.settledAt()).toInstant().isBefore(h.latest())))throw unavailable();
        if(req.side()==Side.SELL&&req.units()>h.units())throw unavailable();
        if(req.side()==Side.BUY&&h.units()+req.units()>10000000000L)throw unavailable();
        BigDecimal cash=req.side()==Side.BUY?estimate.requiredCash():estimate.consideration().subtract(estimate.fees());
        if(cash.signum()<=0||cash.precision()>19)throw unavailable();
        var balance=settlement.summary(uid);
        if(!balance.initialized()||balance.settled()==null)throw unavailable();
        if(req.side()==Side.BUY&&balance.settled().compareTo(cash)<0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Insufficient settled cash.");
        Instant checked=clock.instant();
        if(checked.isBefore(now)||!review.equals(source.current(uid,req,checked).orElse(null)))throw unavailable();
        String id=UUID.randomUUID().toString();accounting.prepare(user);
        if(req.side()==Side.BUY)accounting.pay(user,"LISTED:"+id,cash,true);else accounting.credit(user,"LISTED:"+id,cash);
        db.update("""
            INSERT INTO paper_listed_executions(id,user_id,request_id,execution_id,product,instrument_key,isin,side_code,units,lot_size,max_units,basis,
            price,gross,fees,cash,trade_date,settlement_date,maturity,terms_version,execution_version,calendar_version,executed_at,settled_at,applied_at)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,id,uid,req.requestId(),review.executionId(),req.product().name(),req.key(),e.isin(),req.side().name(),req.units(),e.lotSize(),e.maxUnits(),e.basis().name(),
            e.price(),estimate.consideration(),estimate.fees(),cash,e.tradeDate(),e.settlementDate(),e.maturity(),review.termsVersion(),review.executionVersion(),review.calendarVersion(),
            stamp(review.executedAt()),stamp(review.settledAt()),stamp(checked));
        return replay(uid,req).orElseThrow();
    }
}
