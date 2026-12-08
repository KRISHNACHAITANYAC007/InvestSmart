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

/** Unregistered educational ETF/bond ledger. No external order or legacy equity lot conversion.
 * A trusted internal review source must establish actual eligibility, trade, fees, settlement and delivered units.
 * Reviewed pending purchases reserve settled cash; sales reserve settled units. No coupon or maturity proceeds are synthesized.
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
    public record Cancellation(long owner,Request request,String executionId,String version,Instant cancelledAt){}
    @FunctionalInterface public interface Source {
        Optional<Review> current(long owner,Request request,Instant now);
        default Optional<Cancellation> cancellation(long owner,Request request,Instant now){return Optional.empty();}
    }
    public record Pending(String id,Review review,BigDecimal cash,String status,Instant createdAt,Instant updatedAt,String cancelVersion,Instant cancelledAt){}
    public record Due(long owner,Request request) {}
    public record RecoveryCandidate(String id,long owner,Request request){}
    public record RecoveryPage(List<RecoveryCandidate> candidates,String nextCursor){
        public RecoveryPage{candidates=List.copyOf(candidates);}
    }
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
    private record Holding(long units,long reserved,Instant latest,LocalDate maturity){long available(){return units-reserved;}}
    private record Stored(Posted posted,Instant settled,Instant applied){}
    private record VerifiedHistory(Holding current,List<Stored> posts,List<Pending> reservations,BondRedemptions.Receipt redemption){}
    public record BondRecordPosition(String isin,Instant cutoff,long settledUnits,LocalDate maturity){}
    private record ExpectedEvent(String action,BigDecimal amount,String kind,String reference,String fingerprint){}
    private record ActualEvent(String key,String action,BigDecimal amount,String kind,String reference,String fingerprint){}
    private static void expect(Map<String,ExpectedEvent> expected,String key,String action,BigDecimal amount,String kind,String ref,String... extra){
        if(expected.put(key,new ExpectedEvent(action,amount,kind,ref,SettlementFunds.journalFingerprint(action,amount.setScale(2),kind,ref,extra)))!=null)throw unavailable();
    }
    // At most three bounded selects per 200 executions, instead of two or three per execution.
    private static void verifyCashBatch(JdbcTemplate db,long uid,List<Posted> posts){
        for(int offset=0;offset<posts.size();offset+=200){
            var expected=new HashMap<String,ExpectedEvent>();var refs=new ArrayList<String>();var payments=new HashMap<String,BigDecimal>();
            for(var p:posts.subList(offset,Math.min(offset+200,posts.size()))){
                String ref="LISTED:"+p.id();refs.add(ref);
                if(p.request().side()==Side.BUY){
                    expect(expected,"RESERVE:PAYMENT:"+ref,"RESERVE",p.cash(),"PAYMENT",ref,"false");
                    expect(expected,"SPEND:PAYMENT:"+ref+":FULL","SPEND",p.cash(),"PAYMENT",ref);
                    payments.put(ref,p.cash());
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
                db.query("SELECT reference_id,amount,remaining_amount,source_key,status FROM settlement_allocations WHERE user_id=? AND reference_kind='PAYMENT' AND reference_id IN ("+String.join(",",Collections.nCopies(refs.size(),"?"))+")",rs->{
                    var cash=payments.remove(rs.getString(1));
                    if(cash==null||cash.compareTo(rs.getBigDecimal(2))!=0||rs.getBigDecimal(3).signum()!=0||
                        !"SETTLED".equals(rs.getString(4))||!"CLOSED".equals(rs.getString(5)))throw unavailable();
                },args.toArray());
                if(!payments.isEmpty())throw unavailable();
            }
        }
    }

    private static Stored historical(java.sql.ResultSet r,int n)throws java.sql.SQLException{
        try {
            var p=map(r,n);
            String origin=r.getString("pending_id");
            if(origin!=null&&!origin.equals(p.id()))throw unavailable();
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
            return new Stored(p,settled,applied);
        }catch(IllegalArgumentException|ArithmeticException invalid){throw unavailable();}
    }
    private static boolean sameEvidence(ListedInvestmentPreview.Evidence a,ListedInvestmentPreview.Evidence b){
        return a.product()==b.product()&&a.key().equals(b.key())&&a.isin().equals(b.isin())&&a.eligible()==b.eligible()&&
            a.lotSize()==b.lotSize()&&a.maxUnits()==b.maxUnits()&&a.basis()==b.basis()&&a.price().compareTo(b.price())==0&&
            a.tradeDate().equals(b.tradeDate())&&a.settlementDate().equals(b.settlementDate())&&Objects.equals(a.maturity(),b.maturity());
    }
    private static boolean sameTerms(Review a,Review b){
        return a.owner()==b.owner()&&a.request().equals(b.request())&&a.executionId().equals(b.executionId())
            &&sameEvidence(a.evidence(),b.evidence())&&a.fees().compareTo(b.fees())==0
            &&a.termsVersion().equals(b.termsVersion())&&a.executionVersion().equals(b.executionVersion())
            &&a.calendarVersion().equals(b.calendarVersion())&&a.executedAt().equals(b.executedAt());
    }
    private static ListedInvestmentPreview.Estimate estimate(long uid,Request req,Review r,Instant now,boolean posted){
        if(r==null||r.owner()!=uid||!req.equals(r.request())||r.cashAndUnitsPosted()!=posted||
            r.executionId()==null||!r.executionId().matches("[a-z0-9_.:-]{1,120}")||
            !version(r.termsVersion())||!version(r.executionVersion())||!version(r.calendarVersion())||
            r.evidence()==null||r.executedAt()==null||r.executedAt().isAfter(now)||
            !r.executedAt().equals(stamp(r.executedAt()).toInstant()))throw unavailable();
        var e=ListedInvestmentPreview.preview(req.product(),req.key(),req.units(),r.fees(),day(r.executedAt()),r.evidence(),true);
        if(e==null|| (posted?(r.settledAt()==null||r.executedAt().isAfter(r.settledAt())||r.settledAt().isAfter(now)||!day(r.settledAt()).equals(r.evidence().settlementDate())):r.settledAt()!=null))throw unavailable();
        return e;
    }
    private static BigDecimal cash(Request req,ListedInvestmentPreview.Estimate estimate){
        var amount=req.side()==Side.BUY?estimate.requiredCash():estimate.consideration().subtract(estimate.fees());
        if(amount.signum()<=0||amount.precision()>19)throw unavailable();
        return amount.setScale(2);
    }
    private static Pending pendingRow(java.sql.ResultSet r,int n)throws java.sql.SQLException{
        try{
            var req=new Request(r.getString("request_id"),ListedInvestmentPreview.Product.valueOf(r.getString("product")),r.getString("instrument_key"),Side.valueOf(r.getString("side_code")),r.getInt("units"));
            var e=new ListedInvestmentPreview.Evidence(req.product(),req.key(),r.getString("isin"),true,r.getInt("lot_size"),r.getInt("max_units"),
                ListedInvestmentPreview.Basis.valueOf(r.getString("basis")),r.getBigDecimal("price"),date(r,"trade_date"),date(r,"settlement_date"),date(r,"maturity"));
            var review=new Review(r.getLong("user_id"),req,r.getString("execution_id"),e,r.getBigDecimal("fees"),r.getString("terms_version"),r.getString("execution_version"),r.getString("calendar_version"),r.getTimestamp("executed_at").toInstant(),null,false);
            var created=r.getTimestamp("created_at").toInstant();var updated=r.getTimestamp("updated_at").toInstant();
            var cost=cash(req,estimate(review.owner(),req,review,created,false));
            String status=r.getString("status"),cv=r.getString("cancel_version");var cancelled=r.getTimestamp("cancelled_at");Instant ca=cancelled==null?null:cancelled.toInstant();
            if(!Set.of("PENDING","POSTED","CANCELLED").contains(status)||cost.compareTo(r.getBigDecimal("cash"))!=0||updated.isBefore(created)||
                ("CANCELLED".equals(status)?(!version(cv)||ca==null||ca.isBefore(review.executedAt())||ca.isAfter(updated)):(cv!=null||ca!=null)))throw unavailable();
            return new Pending(r.getString("id"),review,cost,status,created,updated,cv,ca);
        }catch(IllegalArgumentException|ArithmeticException invalid){throw unavailable();}
    }
    private Optional<Pending> pending(long uid,Request req){
        var rows=db.query("SELECT * FROM paper_listed_pending WHERE user_id=? AND request_id=? FOR UPDATE",ListedExecutions::pendingRow,uid,req.requestId());
        if(rows.isEmpty())return Optional.empty();
        var p=rows.getFirst();if(!p.review().request().equals(req))throw conflict();
        verifyPending(p);return Optional.of(p);
    }
    /** Coupon entitlement seals the reviewed historical cutoff. No later admission
     * may retroactively change the settled record-date position. */
    private void requireAfterCouponCutoff(long owner,Request request,Review review){
        if(request.product()!=ListedInvestmentPreview.Product.BOND)return;
        BondRedemptions.requireOpen(db,owner,review.evidence().isin());
        var rows=db.query("SELECT record_cutoff FROM paper_bond_coupons WHERE user_id=? AND isin=? ORDER BY record_cutoff DESC LIMIT 1 FOR UPDATE",
            (rs,n)->rs.getTimestamp(1).toInstant(),owner,review.evidence().isin());
        if(rows.isEmpty())return;
        Instant cutoff=rows.getFirst();
        if(review.cashAndUnitsPosted()? !review.settledAt().isAfter(cutoff) :
            !review.evidence().settlementDate().isAfter(day(cutoff)))throw unavailable();
    }
    private static String placeholders(int count){return String.join(",",Collections.nCopies(count,"?"));}
    private void verifyPending(Pending p){verifyPendingBatch(db,p.review().owner(),List.of(p));}
    /** Three SELECTs per bounded batch, including unexpected terminal events and conflicting posted identities. */
    private static void verifyPendingBatch(JdbcTemplate db,long uid,List<Pending> reservations){
        for(int offset=0;offset<reservations.size();offset+=100){
            var batch=reservations.subList(offset,Math.min(offset+100,reservations.size()));
            var byId=new HashMap<String,Pending>();
            var byRef=new HashMap<String,Pending>();var allRefs=new ArrayList<String>();
            var expected=new HashMap<String,ExpectedEvent>();
            var allKeys=new ArrayList<String>();
            var requests=new ArrayList<String>();var executions=new ArrayList<String>();
            var expectedPosted=new HashSet<String>();
            for(var p:batch){
                if(p.review().owner()!=uid||byId.put(p.id(),p)!=null)throw unavailable();
                String ref="LISTED:"+p.id(),reserve="RESERVE:PAYMENT:"+ref,spend="SPEND:PAYMENT:"+ref+":FULL",release="RELEASE:PAYMENT:"+ref+":CANCEL";
                allRefs.add(ref);requests.add(p.review().request().requestId());executions.add(p.review().executionId());
                String credit="CREDIT:"+ref;
                allKeys.add(reserve);allKeys.add(spend);allKeys.add(release);allKeys.add(credit);
                if("POSTED".equals(p.status()))expectedPosted.add(p.id());
                if(p.review().request().side()==Side.BUY){
                    byRef.put(ref,p);expect(expected,reserve,"RESERVE",p.cash(),"PAYMENT",ref,"false");
                    if("POSTED".equals(p.status()))expect(expected,spend,"SPEND",p.cash(),"PAYMENT",ref);
                    if("CANCELLED".equals(p.status()))expect(expected,release,"RELEASE",p.cash(),"PAYMENT",ref);
                }else if("POSTED".equals(p.status()))expect(expected,credit,"SETTLED_CREDIT",p.cash(),null,null);
            }
            var args=new ArrayList<Object>();args.add(uid);args.addAll(allKeys);
            var journal=db.query("SELECT event_key,action,amount,reference_kind,reference_id,fingerprint FROM settlement_journal WHERE user_id=? AND event_key IN ("+placeholders(allKeys.size())+")",
                (rs,n)->new ActualEvent(rs.getString(1),rs.getString(2),rs.getBigDecimal(3),rs.getString(4),rs.getString(5),rs.getString(6)),args.toArray());
            for(var row:journal){
                var e=expected.remove(row.key());
                if(e==null||!e.action().equals(row.action())||e.amount().compareTo(row.amount())!=0||!Objects.equals(e.kind(),row.kind())||
                    !Objects.equals(e.reference(),row.reference())||!e.fingerprint().equals(row.fingerprint()))throw unavailable();
            }
            if(!expected.isEmpty())throw unavailable();
            args.clear();args.add(uid);args.addAll(allRefs);
            var allocations=db.queryForList("SELECT reference_id,amount,remaining_amount,source_key,status FROM settlement_allocations WHERE user_id=? AND reference_kind='PAYMENT' AND reference_id IN ("+placeholders(allRefs.size())+")",args.toArray());
            for(var a:allocations){
                var p=byRef.remove((String)a.get("reference_id"));if(p==null)throw unavailable();
                boolean open="PENDING".equals(p.status());
                if(!"SETTLED".equals(a.get("source_key"))||p.cash().compareTo((BigDecimal)a.get("amount"))!=0||
                    (open?p.cash():BigDecimal.ZERO).compareTo((BigDecimal)a.get("remaining_amount"))!=0||!(open?"RESERVED":"CLOSED").equals(a.get("status")))throw unavailable();
            }
            if(!byRef.isEmpty())throw unavailable();
            args.clear();args.add(uid);args.addAll(byId.keySet());args.addAll(requests);args.addAll(executions);
            String slots=placeholders(batch.size());
            db.query("SELECT * FROM paper_listed_executions WHERE user_id=? AND (id IN ("+slots+") OR request_id IN ("+slots+") OR execution_id IN ("+slots+"))",
                rs->{
                    var x=historical(rs,0).posted();
                    var p=byId.get(x.id());
                    if(p==null||!expectedPosted.remove(x.id())||!p.id().equals(rs.getString("pending_id")))throw unavailable();
                    var e=new ListedInvestmentPreview.Evidence(x.request().product(),x.request().key(),x.isin(),true,rs.getInt("lot_size"),rs.getInt("max_units"),
                        ListedInvestmentPreview.Basis.valueOf(rs.getString("basis")),x.price(),x.tradeDate(),x.settlementDate(),x.maturity());
                    var review=new Review(uid,x.request(),x.executionId(),e,x.fees(),rs.getString("terms_version"),rs.getString("execution_version"),rs.getString("calendar_version"),
                        rs.getTimestamp("executed_at").toInstant(),rs.getTimestamp("settled_at").toInstant(),true);
                    if(!sameTerms(p.review(),review))throw unavailable();
                },args.toArray());
            if(!expectedPosted.isEmpty())throw unavailable();
        }
    }
    /** Unregistered reviewed reservation; no cash proceeds or new holdings are delivered by staging. */
    public SavedRequest stageSaved(String email,Request req){
        stage(email,req);
        // Keep acknowledgement reconciliation inside the same owner-locked write transaction.
        return inspectRequest(email,req.requestId());
    }
    public Pending stage(String email,Request req){
        if(req==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var u=owner(email,true);long uid=u.getId();ListedIdentityBoundary.lock(db);
        verifyOwnerJournal(db,uid);
        var prior=pending(uid,req);if(prior.isPresent()){
            history(uid,req.product(),prior.get().review().evidence().isin(),true);return prior.get();
        }
        if(replay(uid,req).isPresent())throw conflict();
        Instant now=clock.instant();var r=source.current(uid,req,now).orElseThrow(ListedExecutions::unavailable);
        var cost=cash(req,estimate(uid,req,r,now,false));var e=r.evidence();
        requireAfterCouponCutoff(uid,req,r);
        if(!ListedIdentityBoundary.availableForListed(db,e.isin(),req.product().name()))throw unavailable();
        if(!db.queryForList("SELECT id FROM paper_listed_executions WHERE user_id=? AND execution_id=? FOR UPDATE",String.class,uid,r.executionId()).isEmpty()||
            !db.queryForList("SELECT id FROM paper_listed_pending WHERE user_id=? AND execution_id=? FOR UPDATE",String.class,uid,r.executionId()).isEmpty())throw conflict();
        var held=history(uid,req.product(),e.isin(),true);
        if(held.latest()!=null&&!Objects.equals(held.maturity(),e.maturity()))throw unavailable();
        if(req.side()==Side.SELL&&(req.units()>held.available()||held.latest()==null||r.executedAt().isBefore(held.latest())))throw unavailable();
        var balance=settlement.summary(uid);
        if(!balance.initialized()||balance.settled()==null)throw unavailable();
        if(req.side()==Side.BUY&&balance.settled().compareTo(cost)<0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Insufficient settled cash.");
        Instant checked=clock.instant();
        if(checked.isBefore(now)||!r.equals(source.current(uid,req,checked).orElse(null)))throw unavailable();
        String id=UUID.randomUUID().toString();accounting.prepare(u);
        if(req.side()==Side.BUY)accounting.reserve(u,"PAYMENT","LISTED:"+id,cost,false);
        db.update("""
            INSERT INTO paper_listed_pending(id,user_id,request_id,execution_id,product,instrument_key,isin,units,lot_size,max_units,basis,price,fees,cash,
                trade_date,settlement_date,maturity,terms_version,execution_version,calendar_version,executed_at,created_at,updated_at,status,side_code)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'PENDING',?)
            """,id,uid,req.requestId(),r.executionId(),req.product().name(),req.key(),e.isin(),req.units(),e.lotSize(),e.maxUnits(),e.basis().name(),
            e.price(),r.fees(),cost,e.tradeDate(),e.settlementDate(),e.maturity(),r.termsVersion(),r.executionVersion(),r.calendarVersion(),
            stamp(r.executedAt()),stamp(checked),stamp(checked),req.side().name());
        if(req.side()==Side.SELL)db.update("INSERT INTO paper_listed_sale_reservations(id,user_id,units,status) VALUES(?,?,?,'PENDING')",id,uid,req.units());
        verifyOwnerJournal(db,uid);
        return pending(uid,req).orElseThrow();
    }
    public Pending cancel(String email,Request req){return cancel(email,req,null);}
    private Pending cancel(String email,Request req,Cancellation selected){
        if(req==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var u=owner(email,true);long uid=u.getId();ListedIdentityBoundary.lock(db);
        var p=pending(uid,req).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        verifyOwnerJournal(db,uid);
        history(uid,req.product(),p.review().evidence().isin(),true);
        if("CANCELLED".equals(p.status()))return p;
        if(!"PENDING".equals(p.status()))throw conflict();
        Instant now=clock.instant();var c=source.cancellation(uid,req,now).orElseThrow(ListedExecutions::unavailable);
        if(selected!=null&&!selected.equals(c))throw unavailable();
        if(c.owner()!=uid||!req.equals(c.request())||!p.review().executionId().equals(c.executionId())||!version(c.version())||
            c.cancelledAt()==null||c.cancelledAt().isBefore(p.review().executedAt())||c.cancelledAt().isAfter(now))throw unavailable();
        Instant checked=clock.instant();
        if(checked.isBefore(now)||!c.equals(source.cancellation(uid,req,checked).orElse(null)))throw unavailable();
        if(selected!=null&&source.current(uid,req,checked).map(Review::cashAndUnitsPosted).orElse(false))throw unavailable();
        accounting.prepare(u);if(req.side()==Side.BUY)accounting.release(u,"PAYMENT","LISTED:"+p.id(),p.cash(),"CANCEL");
        if(db.update("UPDATE paper_listed_pending SET status='CANCELLED',cancel_version=?,cancelled_at=?,updated_at=? WHERE id=? AND user_id=? AND status='PENDING'",
            c.version(),stamp(c.cancelledAt()),stamp(checked),p.id(),uid)!=1)throw unavailable();
        if(req.side()==Side.SELL)resolveUnits(uid,p.id(),"CANCELLED");
        verifyOwnerJournal(db,uid);
        return pending(uid,req).orElseThrow();
    }
    /** Discovery only: a due date is not permission to post cash or units. */
    @Transactional(readOnly=true)
    public List<Due> due(int limit){
        if(limit<1||limit>100)throw new IllegalArgumentException("Bounded pending recovery required.");
        return db.query("SELECT user_id,request_id,product,instrument_key,units,side_code FROM paper_listed_pending WHERE status='PENDING' AND settlement_date<=? ORDER BY settlement_date,id LIMIT ?",
            (rs,n)->new Due(rs.getLong(1),new Request(rs.getString(2),ListedInvestmentPreview.Product.valueOf(rs.getString(3)),rs.getString(4),Side.valueOf(rs.getString(6)),rs.getInt(5))),day(clock.instant()),limit);
    }
    /** Recover only an existing due reservation; never create a direct settled trade from a stale job. */
    public String recover(RecoveryCandidate candidate){
        if(candidate==null||candidate.owner()<1||candidate.request()==null||candidate.id()==null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var u=users.findByIdForUpdate(candidate.owner()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        u.requireActive();ListedIdentityBoundary.lock(db);
        var p=pending(u.getId(),candidate.request()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        verifyOwnerJournal(db,u.getId());
        if(!p.id().equals(candidate.id()))throw conflict();
        if(!"PENDING".equals(p.status())){
            history(u.getId(),candidate.request().product(),p.review().evidence().isin(),true);return p.status();
        }
        Instant now=clock.instant();
        if(p.review().evidence().settlementDate().isAfter(day(now)))throw unavailable();
        var delivery=source.current(u.getId(),candidate.request(),now);
        var cancelled=source.cancellation(u.getId(),candidate.request(),now);
        // Two competing terminal claims need human review rather than an arbitrary winner.
        boolean posted=delivery.map(Review::cashAndUnitsPosted).orElse(false);
        if(posted&&cancelled.isPresent())throw unavailable();
        if(cancelled.isPresent()){
            cancel(u.getEmail(),candidate.request(),cancelled.orElseThrow());return "CANCELLED";
        }
        if(!posted)throw unavailable();
        apply(u.getEmail(),candidate.request(),delivery.orElseThrow());return "POSTED";
    }
    /** Keyset pagination prevents missing-evidence reservations from starving later rows. */
    @Transactional(readOnly=true)
    public RecoveryPage recoveryPage(String after,int limit){
        if(limit<1||limit>100||(after!=null&&!after.matches("[0-9a-f-]{36}")))
            throw new IllegalArgumentException("Bounded pending recovery required.");
        var page=db.query("SELECT id,user_id,request_id,product,instrument_key,units,side_code FROM paper_listed_pending WHERE status='PENDING' AND settlement_date<=? AND id>? ORDER BY id LIMIT ?",
            (rs,n)->new RecoveryCandidate(rs.getString(1),rs.getLong(2),new Request(rs.getString(3),ListedInvestmentPreview.Product.valueOf(rs.getString(4)),rs.getString(5),Side.valueOf(rs.getString(7)),rs.getInt(6))),
            day(clock.instant()),after==null?"":after,limit+1);
        boolean more=page.size()>limit;
        var result=List.copyOf(page.subList(0,Math.min(page.size(),limit)));
        return new RecoveryPage(result,more?result.getLast().id():null);
    }
    private static void verifyOwnerJournal(JdbcTemplate db,long uid){
        int orphan=db.queryForObject("""
            SELECT COUNT(*) FROM settlement_journal j WHERE j.user_id=? AND
             (j.event_key LIKE 'RESERVE:PAYMENT:LISTED:%' OR j.event_key LIKE 'SPEND:PAYMENT:LISTED:%' OR j.event_key LIKE 'CREDIT:LISTED:%' OR j.event_key LIKE 'RELEASE:PAYMENT:LISTED:%')
             AND NOT EXISTS (SELECT 1 FROM paper_listed_executions f WHERE f.user_id=j.user_id AND
               ((f.side_code='BUY' AND (j.event_key=CONCAT('RESERVE:PAYMENT:LISTED:',f.id) OR j.event_key=CONCAT('SPEND:PAYMENT:LISTED:',f.id,':FULL')))
                OR (f.side_code='SELL' AND j.event_key=CONCAT('CREDIT:LISTED:',f.id))))
             AND NOT EXISTS (SELECT 1 FROM paper_listed_pending p WHERE p.user_id=j.user_id AND
               p.side_code='BUY' AND (j.event_key=CONCAT('RESERVE:PAYMENT:LISTED:',p.id) OR (p.status='CANCELLED' AND j.event_key=CONCAT('RELEASE:PAYMENT:LISTED:',p.id,':CANCEL'))))
            """,Integer.class,uid);
        if(orphan!=0)throw unavailable();
        // Detect removed or cross-linked reservations even when the caller inspects another ISIN.
        int missing=db.queryForObject("""
            SELECT COUNT(*) FROM paper_listed_pending p WHERE p.user_id=? AND (
              (p.side_code='BUY' AND (NOT EXISTS(SELECT 1 FROM settlement_journal j WHERE j.user_id=p.user_id AND j.event_key=CONCAT('RESERVE:PAYMENT:LISTED:',p.id))
              OR NOT EXISTS(SELECT 1 FROM settlement_allocations a WHERE a.user_id=p.user_id AND a.reference_kind='PAYMENT'
                  AND a.reference_id=CONCAT('LISTED:',p.id) AND a.source_key='SETTLED' AND a.amount=p.cash
                  AND ((p.status='PENDING' AND a.remaining_amount=p.cash AND a.status='RESERVED')
                    OR (p.status IN ('POSTED','CANCELLED') AND a.remaining_amount=0 AND a.status='CLOSED')))
              OR (p.status='POSTED' AND NOT EXISTS(SELECT 1 FROM settlement_journal j WHERE j.user_id=p.user_id AND j.event_key=CONCAT('SPEND:PAYMENT:LISTED:',p.id,':FULL')))
              OR (p.status='CANCELLED' AND NOT EXISTS(SELECT 1 FROM settlement_journal j WHERE j.user_id=p.user_id AND j.event_key=CONCAT('RELEASE:PAYMENT:LISTED:',p.id,':CANCEL')))))
              OR (p.side_code='SELL' AND (NOT EXISTS(SELECT 1 FROM paper_listed_sale_reservations s WHERE s.id=p.id AND s.user_id=p.user_id AND s.units=p.units AND s.status=p.status)
                  OR EXISTS(SELECT 1 FROM settlement_allocations a WHERE a.user_id=p.user_id AND a.reference_kind='PAYMENT' AND a.reference_id=CONCAT('LISTED:',p.id))
                  OR (p.status='POSTED' AND NOT EXISTS(SELECT 1 FROM settlement_journal j WHERE j.user_id=p.user_id AND j.event_key=CONCAT('CREDIT:LISTED:',p.id)))))
              OR (p.status='POSTED' AND NOT EXISTS(SELECT 1 FROM paper_listed_executions f WHERE f.user_id=p.user_id AND f.id=p.id
                  AND f.request_id=p.request_id AND f.execution_id=p.execution_id AND f.side_code=p.side_code AND f.pending_id=p.id))
              OR (p.status<>'POSTED' AND EXISTS(SELECT 1 FROM paper_listed_executions f WHERE f.user_id=p.user_id AND (f.id=p.id OR f.request_id=p.request_id OR f.execution_id=p.execution_id)))
            )
            """,Integer.class,uid);
        if(missing!=0)throw unavailable();
        int missingOrigin=db.queryForObject("""
            SELECT COUNT(*) FROM paper_listed_executions f WHERE f.user_id=? AND f.pending_id IS NOT NULL
              AND NOT EXISTS(SELECT 1 FROM paper_listed_pending p WHERE p.id=f.pending_id AND p.id=f.id AND p.user_id=f.user_id
                AND p.request_id=f.request_id AND p.execution_id=f.execution_id AND p.status='POSTED' AND f.side_code=p.side_code)
            """,Integer.class,uid);
        if(missingOrigin!=0)throw unavailable();
        int orphanAllocation=db.queryForObject("""
            SELECT COUNT(*) FROM settlement_allocations a WHERE a.user_id=? AND a.reference_kind='PAYMENT' AND a.reference_id LIKE 'LISTED:%'
              AND NOT EXISTS(SELECT 1 FROM paper_listed_pending p WHERE p.user_id=a.user_id AND p.side_code='BUY' AND a.reference_id=CONCAT('LISTED:',p.id))
              AND NOT EXISTS(SELECT 1 FROM paper_listed_executions f WHERE f.user_id=a.user_id AND f.side_code='BUY' AND a.reference_id=CONCAT('LISTED:',f.id))
            """,Integer.class,uid);
        if(orphanAllocation!=0)throw unavailable();
        int orphanUnits=db.queryForObject("""
            SELECT COUNT(*) FROM paper_listed_sale_reservations s WHERE s.user_id=? AND NOT EXISTS(
                SELECT 1 FROM paper_listed_pending p WHERE p.id=s.id AND p.user_id=s.user_id AND p.side_code='SELL' AND p.units=s.units AND p.status=s.status)
            """,Integer.class,uid);
        if(orphanUnits!=0)throw unavailable();
    }
    private Holding history(long uid,ListedInvestmentPreview.Product product,String isin,boolean lock){
        return verifiedHistory(db,uid,product,isin,clock.instant(),lock).current();
    }
    private static VerifiedHistory verifiedHistory(JdbcTemplate db,long uid,ListedInvestmentPreview.Product product,String isin,Instant now,boolean lock){
        return verifiedHistory(db,uid,product,isin,now,lock,true);
    }
    private static VerifiedHistory verifiedHistory(JdbcTemplate db,long uid,ListedInvestmentPreview.Product product,String isin,Instant now,boolean lock,boolean verifyOwner){
        var rows=db.query("SELECT * FROM paper_listed_executions WHERE user_id=? AND product=? AND isin=? ORDER BY settled_at,id LIMIT 10001"+(lock?" FOR UPDATE":""),
            ListedExecutions::historical,uid,product.name(),isin);
        if(rows.size()>10000||(lock&&rows.size()==10000))throw unavailable();
        // The same owner/ISIN must not be represented as two different listed products.
        if(!db.queryForList("SELECT id FROM paper_listed_executions WHERE user_id=? AND isin=? AND product<>? LIMIT 1"+(lock?" FOR UPDATE":""),String.class,uid,isin,product.name()).isEmpty())throw unavailable();
        if(verifyOwner)verifyOwnerJournal(db,uid);
        // Exact verification of every reservation for the selected instrument, independent of the current source.
        var reservations=db.query("SELECT * FROM paper_listed_pending WHERE user_id=? AND isin=? ORDER BY id LIMIT 1001"+(lock?" FOR UPDATE":""),
            ListedExecutions::pendingRow,uid,isin);
        if(reservations.size()>1000)throw unavailable();
        for(var p:reservations)if(p.review().request().product()!=product)throw unavailable();
        verifyPendingBatch(db,uid,reservations);
        verifyCashBatch(db,uid,rows.stream().map(Stored::posted).toList());
        long units=0;Instant latest=null;LocalDate maturity=null;
        for(var row:rows){
            var p=row.posted();
            if(latest!=null&&(!Objects.equals(maturity,p.maturity())||(!latest.equals(row.settled())&&units<0)))throw unavailable();
            units+=p.request().side()==Side.BUY?p.request().units():-p.request().units();
            latest=row.settled();maturity=p.maturity();
        }
        long reserved=reservations.stream().filter(p->p.review().request().side()==Side.SELL&&"PENDING".equals(p.status())).mapToLong(p->p.review().request().units()).sum();
        if(units<0||units>10000000000L||reserved>units)throw unavailable();
        BondRedemptions.Receipt redemption=null;
        if(product==ListedInvestmentPreview.Product.BOND){
            boolean pending=reservations.stream().anyMatch(p->"PENDING".equals(p.status()));
            redemption=BondRedemptions.reconcile(db,uid,isin,units,latest,maturity,pending,now,lock,
                cutoff->rawRecordUnits(rows,cutoff));
            if(redemption!=null){units=0;latest=redemption.paidAt();}
        }
        return new VerifiedHistory(new Holding(units,reserved,latest,maturity),List.copyOf(rows),List.copyOf(reservations),redemption);
    }
    private static long rawRecordUnits(List<Stored> rows,Instant cutoff){
        long units=0;
        for(var row:rows){
            if(row.settled().isAfter(cutoff))break;
            var p=row.posted();
            units=Math.addExact(units,p.request().side()==Side.BUY?p.request().units():-p.request().units());
        }
        if(units<0||units>10000000000L)throw unavailable();
        return units;
    }
    record RedemptionPosition(long units,LocalDate maturity,Instant latest,BondCoupons.RedemptionCoverage coverage){}
    static BondRedemptions.Receipt redemptionReceipt(JdbcTemplate db,long uid,String isin,Instant now){
        return verifiedHistory(db,uid,ListedInvestmentPreview.Product.BOND,isin,now,true).redemption();
    }
    record RedemptionReportEvidence(BondRedemptions.Receipt receipt,BigDecimal acquisitionCash){}
    static RedemptionReportEvidence redemptionReportEvidence(JdbcTemplate db,long uid,String isin,Instant now){
        var h=verifiedHistory(db,uid,ListedInvestmentPreview.Product.BOND,isin,now,false);
        if(h.redemption()==null)throw unavailable();
        // Without sales, all acquisition cash (including fees and dirty price)
        // belongs to the redeemed units. Do not invent a cost-basis allocation after sales.
        BigDecimal acquisition=h.posts().stream().anyMatch(p->p.posted().request().side()==Side.SELL)?null:
            h.posts().stream().map(p->p.posted().cash()).reduce(new BigDecimal("0.00"),BigDecimal::add);
        return new RedemptionReportEvidence(h.redemption(),acquisition);
    }
    static RedemptionPosition prepareRedemption(JdbcTemplate db,long uid,String isin,Instant paidAt,Instant now){
        var h=verifiedHistory(db,uid,ListedInvestmentPreview.Product.BOND,isin,now,true);
        var current=h.current();
        if(h.redemption()!=null||current.units()<1||current.maturity()==null||current.latest()==null||
            current.latest().isAfter(paidAt)||day(paidAt).isBefore(current.maturity())||
            h.reservations().stream().anyMatch(p->"PENDING".equals(p.status())))throw unavailable();
        var coverage=BondCoupons.redemptionCoverage(db,uid,isin,current.maturity(),paidAt,now,true,
            cutoff->rawRecordUnits(h.posts(),cutoff));
        return new RedemptionPosition(current.units(),current.maturity(),current.latest(),coverage);
    }
    /** Internal record-date calculation only; this is not issuer entitlement or payment evidence.
     * Hold the owner and identity locks while reconciling all persisted trades and reservations.
     * The supplied cutoff must be independently reviewed by any future coupon caller.
     */
    public BondRecordPosition bondRecordPosition(String email,String isin,Instant cutoff){
        if(isin==null||!isin.matches("IN[A-Z0-9]{10}")||cutoff==null||
            cutoff.isAfter(clock.instant())||!cutoff.equals(cutoff.truncatedTo(ChronoUnit.MICROS)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid historical bond cutoff.");
        long uid=owner(email,true).getId();
        ListedIdentityBoundary.lock(db);
        return recordPosition(db,uid,isin,cutoff,clock.instant(),true);
    }
    // Package-internal: the caller owns either the financial locks or a
    // read-only repeatable-read snapshot. No source I/O or balance writes.
    static BondRecordPosition recordPosition(JdbcTemplate db,long uid,String isin,Instant cutoff,Instant now,boolean lock){
        if(isin==null||!isin.matches("IN[A-Z0-9]{10}")||cutoff==null||cutoff.isAfter(now)||
            !cutoff.equals(cutoff.truncatedTo(ChronoUnit.MICROS)))throw unavailable();
        var h=verifiedHistory(db,uid,ListedInvestmentPreview.Product.BOND,isin,now,lock);
        return recordPositionFromHistory(h,isin,cutoff,now);
    }
    // Only used inside an existing read-only repeatable-read transaction. Reuse the
    // reconciled owner/instrument history across distinct historical coupon cutoffs.
    static java.util.function.Function<Instant,BondRecordPosition> couponPositionReader(JdbcTemplate db,long uid,String isin,Instant now){
        if(!org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()||
            !org.springframework.transaction.support.TransactionSynchronizationManager.isCurrentTransactionReadOnly()||
            !Integer.valueOf(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ).equals(
                org.springframework.transaction.support.TransactionSynchronizationManager.getCurrentTransactionIsolationLevel()))
            throw new IllegalStateException("Read-only repeatable-read coupon position snapshot required");
        var h=verifiedHistory(db,uid,ListedInvestmentPreview.Product.BOND,isin,now,false);
        return cutoff->recordPositionFromHistory(h,isin,cutoff,now);
    }
    private static BondRecordPosition recordPositionFromHistory(VerifiedHistory h,String isin,Instant cutoff,Instant now){
        if(isin==null||!isin.matches("IN[A-Z0-9]{10}")||cutoff==null||cutoff.isAfter(now)||
            !cutoff.equals(cutoff.truncatedTo(ChronoUnit.MICROS)))throw unavailable();
        // Without terminal evidence, an outstanding trade expected to settle by the
        // cutoff could change the reconstructed entitlement. Do not guess its outcome.
        if(h.reservations().stream().anyMatch(p->"PENDING".equals(p.status())&&
            !p.review().evidence().settlementDate().isAfter(day(cutoff))))throw unavailable();
        long units=0;LocalDate maturity=null;
        for(var row:h.posts()){
            if(row.settled().isAfter(cutoff))break;
            var p=row.posted();
            units=Math.addExact(units,p.request().side()==Side.BUY?p.request().units():-p.request().units());
            maturity=p.maturity();
        }
        if(h.redemption()!=null&&!h.redemption().paidAt().isAfter(cutoff)){
            units=Math.subtractExact(units,h.redemption().units());
        }else if(h.redemption()==null&&maturity!=null&&day(cutoff).isAfter(maturity))throw unavailable();
        if(units<0||units>10000000000L)throw unavailable();
        return new BondRecordPosition(isin,cutoff,units,maturity);
    }
    /** Saved listed purchases and sales by local application time. Pending reservations and bond receipts are not trades. */
    public static com.example.investsmart.dto.CombinedFinancialEvidence.ListedSummary readPeriod(
            JdbcTemplate db,com.example.investsmart.entity.User user,Instant from,Instant to,Instant now){
        if(!org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()||
            !org.springframework.transaction.support.TransactionSynchronizationManager.isCurrentTransactionReadOnly()||
            !Integer.valueOf(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ).equals(
                org.springframework.transaction.support.TransactionSynchronizationManager.getCurrentTransactionIsolationLevel()))
            throw new IllegalStateException("Read-only repeatable-read listed report snapshot required");
        user.requireActive();long uid=user.getId();
        try{
            if(db.queryForList("SELECT id FROM paper_listed_executions WHERE user_id=? ORDER BY id LIMIT 1001",String.class,uid).size()>1000||
                db.queryForList("SELECT id FROM paper_listed_pending WHERE user_id=? ORDER BY id LIMIT 1001",String.class,uid).size()>1000)
                return listedUnavailable("LISTED_HISTORY_LIMIT_EXCEEDED");
            verifyOwnerJournal(db,uid);
            record Identity(String product,String isin){}
            var ids=db.query("""
                SELECT product,isin FROM (
                    SELECT product,isin FROM paper_listed_executions WHERE user_id=?
                    UNION SELECT product,isin FROM paper_listed_pending WHERE user_id=?
                ) owned ORDER BY product,isin LIMIT 21
                """,(rs,n)->new Identity(rs.getString(1),rs.getString(2)),uid,uid);
            if(ids.size()>20)return listedUnavailable("LISTED_HISTORY_LIMIT_EXCEEDED");
            var etf=new PeriodAmounts();var bond=new PeriodAmounts();
            for(var id:ids){
                if(id.isin()==null||!id.isin().matches("IN[A-Z0-9]{10}"))throw unavailable();
                var product=ListedInvestmentPreview.Product.valueOf(id.product());
                // The owner-wide journal was already verified in this same repeatable-read snapshot.
                var h=verifiedHistory(db,uid,product,id.isin(),now,false,false);
                for(var row:h.posts()){
                    if(row.applied().isAfter(now))throw unavailable();
                    if(row.applied().isBefore(from)||!row.applied().isBefore(to))continue;
                    (product==ListedInvestmentPreview.Product.ETF?etf:bond).add(row.posted());
                }
            }
            return new com.example.investsmart.dto.CombinedFinancialEvidence.ListedSummary("VERIFIED_SAVED_EXECUTIONS",etf.summary(),bond.summary());
        }catch(ResponseStatusException invalid){
            if(invalid.getStatusCode().value()!=503&&invalid.getStatusCode().value()!=409)throw invalid;
            return listedUnavailable("INCOMPLETE_EVIDENCE");
        }catch(IllegalArgumentException|ArithmeticException invalid){return listedUnavailable("INCOMPLETE_EVIDENCE");}
    }
    private static final class PeriodAmounts {
        int buys,sells;
        BigDecimal purchaseCash=new BigDecimal("0.00"),saleProceeds=purchaseCash,fees=purchaseCash;
        void add(Posted p){
            if(p.request().side()==Side.BUY){buys++;purchaseCash=purchaseCash.add(p.cash());}
            else{sells++;saleProceeds=saleProceeds.add(p.cash());}
            fees=fees.add(p.fees());
        }
        com.example.investsmart.dto.CombinedFinancialEvidence.ListedAmounts summary(){
            return new com.example.investsmart.dto.CombinedFinancialEvidence.ListedAmounts(buys,sells,purchaseCash,saleProceeds,fees);
        }
    }
    private static com.example.investsmart.dto.CombinedFinancialEvidence.ListedSummary listedUnavailable(String status){
        return new com.example.investsmart.dto.CombinedFinancialEvidence.ListedSummary(status,null,null);
    }

    /** Bounded owned saved evidence; never query a provider or expose an internal execution ID. */
    static ListedPortfolioEvidence readPortfolio(JdbcTemplate db,long owner,Instant now){
        if(!org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()||
            !org.springframework.transaction.support.TransactionSynchronizationManager.isCurrentTransactionReadOnly()||
            !Integer.valueOf(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ).equals(
                org.springframework.transaction.support.TransactionSynchronizationManager.getCurrentTransactionIsolationLevel()))
            throw new IllegalStateException("Read-only repeatable-read listed portfolio snapshot required");
        try{
            verifyOwnerJournal(db,owner);
            BondRedemptions.verifyOwnerJournal(db,owner);
            record Identity(String product,String isin){}
            var ids=db.query("""
                SELECT product,isin FROM (
                    SELECT product,isin FROM paper_listed_executions WHERE user_id=?
                    UNION SELECT product,isin FROM paper_listed_pending WHERE user_id=?
                    UNION SELECT 'BOND' AS product,isin FROM paper_bond_redemptions WHERE user_id=?
                ) owned ORDER BY product,isin LIMIT 21
                """,(rs,n)->new Identity(rs.getString(1),rs.getString(2)),owner,owner,owner);
            if(ids.size()>20)return ListedPortfolioEvidence.unavailable("INSTRUMENT_LIMIT_EXCEEDED");
            var positions=new ArrayList<ListedPortfolioEvidence.Position>();
            for(var id:ids){
                if(id.isin()==null||!id.isin().matches("IN[A-Z0-9]{10}"))throw unavailable();
                var product=ListedInvestmentPreview.Product.valueOf(id.product());
                var h=verifiedHistory(db,owner,product,id.isin(),now,false);
                var current=h.current();
                var pendingBuys=h.reservations().stream().filter(p->"PENDING".equals(p.status())&&p.review().request().side()==Side.BUY).toList();
                long pendingUnits=pendingBuys.stream().mapToLong(p->p.review().request().units()).sum();
                var pendingCash=pendingBuys.stream().map(Pending::cash).reduce(new BigDecimal("0.00"),BigDecimal::add);
                if(current.units()==0&&pendingUnits==0)continue;
                // Acquisition cash is not an average cost and cannot be allocated after a sale.
                BigDecimal acquisition=current.units()==0?new BigDecimal("0.00"):
                    h.posts().stream().anyMatch(p->p.posted().request().side()==Side.SELL)?null:
                    h.posts().stream().map(p->p.posted().cash()).reduce(new BigDecimal("0.00"),BigDecimal::add);
                positions.add(new ListedPortfolioEvidence.Position(product.name(),id.isin(),current.units(),current.reserved(),
                    current.available(),pendingUnits,pendingCash.toPlainString(),acquisition==null?null:acquisition.toPlainString()));
            }
            return new ListedPortfolioEvidence("investsmart-listed-portfolio-v1","VERIFIED_SAVED_HOLDINGS",false,20,positions);
        }catch(ResponseStatusException invalid){
            if(invalid.getStatusCode().value()!=503&&invalid.getStatusCode().value()!=409)throw invalid;
            return ListedPortfolioEvidence.unavailable("INCOMPLETE_EVIDENCE");
        }catch(IllegalArgumentException|ArithmeticException invalid){
            return ListedPortfolioEvidence.unavailable("INCOMPLETE_EVIDENCE");
        }
    }

    @Transactional(readOnly=true)
    public long holding(String email,ListedInvestmentPreview.Product product,String isin){
        if(product==null||isin==null||!isin.matches("IN[A-Z0-9]{10}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return history(owner(email,false).getId(),product,isin,false).units();
    }
    @Transactional(readOnly=true)
    public long availableUnits(String email,ListedInvestmentPreview.Product product,String isin){
        if(product==null||isin==null||!isin.matches("IN[A-Z0-9]{10}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return history(owner(email,false).getId(),product,isin,false).available();
    }
    private void resolveUnits(long uid,String id,String status){
        if(db.update("UPDATE paper_listed_sale_reservations SET status=? WHERE id=? AND user_id=? AND status='PENDING'",status,id,uid)!=1)throw unavailable();
    }
    public record SavedRequest(Posted posted,Pending pending){}
    public record SavedPage(List<SavedRequest> rows,String next){}
    /** Reconcile the bounded whole selected instrument history once before paging. */
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public SavedPage savedHistory(String email,ListedInvestmentPreview.Product product,String isin,String after,int limit){
        if(product==null||isin==null||!isin.matches("IN[A-Z0-9]{10}")||limit<1||limit>50||
            (after!=null&&!after.matches("[a-z0-9-]{16,80}")))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        long uid=owner(email,false).getId();
        var verified=verifiedHistory(db,uid,product,isin,clock.instant(),false);
        var rows=new TreeMap<String,SavedRequest>();
        for(var stored:verified.posts()){
            var p=stored.posted();
            if(rows.putIfAbsent(p.request().requestId(),new SavedRequest(p,null))!=null)throw unavailable();
        }
        for(var q:verified.reservations()){
            var review=q.review();String key=review.request().requestId();
            var previous=rows.get(key);var p=previous==null?null:previous.posted();
            if(previous!=null&&previous.pending()!=null)throw unavailable();
            if("POSTED".equals(q.status())!=(p!=null))throw unavailable();
            if(p!=null&&(!p.id().equals(q.id())||!p.request().equals(review.request())||!p.isin().equals(review.evidence().isin())))throw unavailable();
            rows.put(key,new SavedRequest(p,q));
        }
        var remaining=after==null?rows:rows.tailMap(after,false);
        var page=new ArrayList<SavedRequest>(limit);String lastKey=null,next=null;
        for(var entry:remaining.entrySet()){
            if(page.size()==limit){next=lastKey;break;}
            page.add(entry.getValue());lastKey=entry.getKey();
        }
        return new SavedPage(List.copyOf(page),next);
    }
    /** Source-independent owner request lookup; terminal evidence must reconcile with saved reservations. */
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public SavedRequest inspectRequest(String email,String requestId){
        if(requestId==null||!requestId.matches("[a-z0-9-]{16,80}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        long uid=owner(email,false).getId();
        var posts=db.query("SELECT * FROM paper_listed_executions WHERE user_id=? AND request_id=?",(r,n)->historical(r,n).posted(),uid,requestId);
        var pending=db.query("SELECT * FROM paper_listed_pending WHERE user_id=? AND request_id=?",ListedExecutions::pendingRow,uid,requestId);
        if(posts.size()>1||pending.size()>1)throw unavailable();
        if(posts.isEmpty()&&pending.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var p=posts.isEmpty()?null:posts.getFirst();var q=pending.isEmpty()?null:pending.getFirst();
        if(q!=null){
            var review=q.review();
            history(uid,review.request().product(),review.evidence().isin(),false);
            if("POSTED".equals(q.status())!=(p!=null))throw unavailable();
            if(p!=null&&(!p.id().equals(q.id())||!p.request().equals(review.request())||!p.isin().equals(review.evidence().isin())))throw unavailable();
        }else history(uid,p.request().product(),p.isin(),false);
        return new SavedRequest(p,q);
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Posted inspect(String email,String id){
        var rows=db.query("SELECT * FROM paper_listed_executions WHERE user_id=? AND id=?",(r,n)->historical(r,n).posted(),owner(email,false).getId(),id);
        if(rows.size()!=1)throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var p=rows.getFirst();
        history(owner(email,false).getId(),p.request().product(),p.isin(),false);
        return p;
    }
    public Posted apply(String email,Request req){return apply(email,req,null);}
    private Posted apply(String email,Request req,Review selected){
        if(req==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var user=owner(email,true);long uid=user.getId();
        ListedIdentityBoundary.lock(db);
        var staged=pending(uid,req);
        var prior=replay(uid,req);if(prior.isPresent()){
            history(uid,req.product(),prior.get().isin(),true);return prior.get();
        }
        if(staged.isPresent()&&!"PENDING".equals(staged.get().status()))throw conflict();
        Instant now=clock.instant();var review=source.current(uid,req,now).orElseThrow(ListedExecutions::unavailable);
        if(selected!=null&&!selected.equals(review))throw unavailable();
        if(review.owner()!=uid||!req.equals(review.request())||!review.cashAndUnitsPosted()||
            review.executionId()==null||!review.executionId().matches("[a-z0-9_.:-]{1,120}")||
            !version(review.termsVersion())||!version(review.executionVersion())||!version(review.calendarVersion())||
            review.evidence()==null||review.executedAt()==null||review.settledAt()==null||
            review.executedAt().isAfter(review.settledAt())||review.settledAt().isAfter(now))throw unavailable();
        var e=review.evidence();
        var estimate=estimate(uid,req,review,now,true);
        requireAfterCouponCutoff(uid,req,review);
        if(staged.isPresent()&&!sameTerms(staged.get().review(),review))throw unavailable();
        if(staged.isEmpty()&&!db.queryForList("SELECT id FROM paper_listed_pending WHERE user_id=? AND execution_id=? FOR UPDATE",String.class,uid,review.executionId()).isEmpty())throw conflict();
        if(!db.queryForList("SELECT id FROM paper_listed_executions WHERE user_id=? AND execution_id=? FOR UPDATE",String.class,uid,review.executionId()).isEmpty())throw conflict();
        // Quarantine any explicit legacy catalog collision, including the opposite exchange.
        // A catalog row alone is sufficient to prevent new listed mutations; do not convert existing lots.
        if(!ListedIdentityBoundary.availableForListed(db,e.isin(),req.product().name()))throw unavailable();
        var h=history(uid,req.product(),e.isin(),true);
        if(h.latest()!=null&&(!Objects.equals(h.maturity(),e.maturity())||stamp(review.settledAt()).toInstant().isBefore(h.latest())))throw unavailable();
        if(req.side()==Side.SELL&&req.units()>h.available()+(staged.isPresent()?req.units():0))throw unavailable();
        if(req.side()==Side.BUY&&h.units()+req.units()>10000000000L)throw unavailable();
        BigDecimal cash=cash(req,estimate);
        var balance=settlement.summary(uid);
        if(!balance.initialized()||balance.settled()==null)throw unavailable();
        if(req.side()==Side.BUY&&staged.isEmpty()&&balance.settled().compareTo(cash)<0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Insufficient settled cash.");
        Instant checked=clock.instant();
        if(checked.isBefore(now)||!review.equals(source.current(uid,req,checked).orElse(null)))throw unavailable();
        if(selected!=null&&source.cancellation(uid,req,checked).isPresent())throw unavailable();
        String id=staged.map(Pending::id).orElseGet(()->UUID.randomUUID().toString());accounting.prepare(user);
        if(req.side()==Side.SELL)accounting.credit(user,"LISTED:"+id,cash);
        else if(staged.isPresent())accounting.spend(user,"PAYMENT","LISTED:"+id,cash,"FULL");
        else accounting.pay(user,"LISTED:"+id,cash,true);
        db.update("""
            INSERT INTO paper_listed_executions(id,user_id,request_id,execution_id,product,instrument_key,isin,side_code,units,lot_size,max_units,basis,
            price,gross,fees,cash,trade_date,settlement_date,maturity,terms_version,execution_version,calendar_version,executed_at,settled_at,applied_at,pending_id)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,id,uid,req.requestId(),review.executionId(),req.product().name(),req.key(),e.isin(),req.side().name(),req.units(),e.lotSize(),e.maxUnits(),e.basis().name(),
            e.price(),estimate.consideration(),estimate.fees(),cash,e.tradeDate(),e.settlementDate(),e.maturity(),review.termsVersion(),review.executionVersion(),review.calendarVersion(),
            stamp(review.executedAt()),stamp(review.settledAt()),stamp(checked),staged.isPresent()?id:null);
        if(staged.isPresent()){
            if(db.update("UPDATE paper_listed_pending SET status='POSTED',updated_at=? WHERE id=? AND user_id=? AND status='PENDING'",stamp(checked),id,uid)!=1)throw unavailable();
            if(req.side()==Side.SELL)resolveUnits(uid,id,"POSTED");
            verifyOwnerJournal(db,uid);
            pending(uid,req).orElseThrow();
        }
        return replay(uid,req).orElseThrow();
    }
}
