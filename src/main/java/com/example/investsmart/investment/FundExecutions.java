package com.example.investsmart.investment;

import com.example.investsmart.entity.User;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.*;
import java.sql.Timestamp;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Unregistered paper-only application of independently reviewed, already settled fund executions.
 * No order submission, pending NAV estimates, external I/O or assumed settlement dates.
 * Fractional holdings are derived from immutable owner-scoped execution rows, not equity lots.
 */
@Transactional
public class FundExecutions {
    private final UserRepository users;private final JdbcTemplate db;private final SettlementAccounting accounting;
    private final SettlementStatus settlement;private final Clock clock;private final Source source;
    public FundExecutions(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,Clock clock,Source source){
        this.users=users;this.db=db;this.accounting=accounting;this.settlement=settlement;this.clock=clock;this.source=Objects.requireNonNull(source);
    }
    public record Request(String requestId,String scheme,FundExecutionPolicy.Action action,BigDecimal amount){
        public Request{
            if(requestId==null||!requestId.matches("[A-Za-z0-9-]{16,80}")||!validScheme(scheme)||action==null||
                amount==null||amount.signum()<=0||amount.scale()<0||amount.scale()>(action==FundExecutionPolicy.Action.PURCHASE?2:6)||
                amount.setScale(action==FundExecutionPolicy.Action.PURCHASE?2:6).precision()>19)
                throw new IllegalArgumentException("Invalid paper fund request.");
            requestId=requestId.toLowerCase(Locale.ROOT);
        }
    }
    public record Reviewed(long owner,Request request,String executionId,LocalDate navDate,LocalDate settlementDate,FundExecutionPolicy.Evidence evidence){}
    /** Only a trusted local review store may implement this interface; never echo a caller's request as evidence. */
    @FunctionalInterface public interface Source {Optional<Reviewed> current(long owner,Request request,Instant now);}
    public record Posted(String id,String requestId,String executionId,String scheme,FundExecutionPolicy.Action action,BigDecimal requested,
            BigDecimal units,BigDecimal gross,BigDecimal fees,BigDecimal cash,BigDecimal unusedBudget,LocalDate navDate,LocalDate settlementDate){}
    private record Balance(BigDecimal units,Integer scale,Instant latest,BigDecimal acquisitionCash){}
    private record Historical(Posted posted,int scale,FundExecutionPolicy.Evidence evidence,Instant applied){}
    private static boolean validScheme(String s){return s!=null&&s.matches("[a-z0-9_.:-]{1,100}");}
    private static ResponseStatusException fail(HttpStatus status,String message){return new ResponseStatusException(status,message);}
    private static ResponseStatusException unavailable(){return fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed settled fund evidence unavailable or inconsistent.");}
    private User owner(String email,boolean lock){
        if(email==null||email.isBlank())throw fail(HttpStatus.UNAUTHORIZED,"Authenticated account required.");
        var u=(lock?users.findByEmailForUpdate(email):users.findByEmailIgnoreCase(email)).orElseThrow(()->fail(HttpStatus.UNAUTHORIZED,"Authenticated account required."));
        u.requireActive();return u;
    }
    private static Posted map(java.sql.ResultSet r,int n)throws java.sql.SQLException{
        return new Posted(r.getString("id"),r.getString("request_id"),r.getString("execution_id"),r.getString("scheme"),
            FundExecutionPolicy.Action.valueOf(r.getString("action_code")),r.getBigDecimal("requested_amount"),r.getBigDecimal("units"),
            r.getBigDecimal("gross"),r.getBigDecimal("fees"),r.getBigDecimal("cash"),r.getBigDecimal("unused_budget"),
            r.getDate("nav_date").toLocalDate(),r.getDate("settlement_date").toLocalDate());
    }
    private Optional<Posted> replay(long uid,Request r){
        var rows=db.query("SELECT * FROM paper_fund_executions WHERE user_id=? AND request_id=? FOR UPDATE",FundExecutions::map,uid,r.requestId());
        if(rows.isEmpty())return Optional.empty();
        var p=rows.getFirst();
        if(!p.scheme().equals(r.scheme())||p.action()!=r.action()||p.requested().compareTo(r.amount())!=0)
            throw fail(HttpStatus.CONFLICT,"Fund request ID already used for different details.");
        verifyCash(uid,p);
        return Optional.of(p);
    }
    private record ExpectedEvent(String action,BigDecimal amount,String kind,String reference,String fingerprint){}
    private record ActualEvent(String key,String action,BigDecimal amount,String kind,String reference,String fingerprint){}
    private void verifyCash(long uid,Posted p){verifyCashBatch(db,uid,List.of(p));}
    private static void expect(Map<String,ExpectedEvent> expected,String key,String action,BigDecimal amount,String kind,String ref,String... extra){
        if(expected.put(key,new ExpectedEvent(action,amount,kind,ref,SettlementFunds.journalFingerprint(action,amount.setScale(2),kind,ref,extra)))!=null)throw unavailable();
    }
    // At most three bounded selects per 200 executions, instead of two or three per execution.
    private static void verifyCashBatch(JdbcTemplate db,long uid,List<Posted> posts){
        for(int offset=0;offset<posts.size();offset+=200){
            var expected=new HashMap<String,ExpectedEvent>();var refs=new ArrayList<String>();var payments=new HashMap<String,BigDecimal>();
            for(var p:posts.subList(offset,Math.min(offset+200,posts.size()))){
                String ref="FUND:"+p.id();refs.add(ref);
                if(p.action()==FundExecutionPolicy.Action.PURCHASE){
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
    private static Historical historical(java.sql.ResultSet r,int n)throws java.sql.SQLException{
        var p=map(r,n);int scale=r.getInt("unit_scale");
        try{
            if(scale<0||scale>6)throw unavailable();
            var nav=new FundPurchasePolicy.Nav(p.scheme(),p.navDate(),r.getBigDecimal("nav_price"),scale);
            var evidence=new FundExecutionPolicy.Evidence(p.action(),p.scheme(),nav,true,r.getString("nav_version"),
                r.getString("terms_version"),r.getString("execution_version"),p.units().setScale(scale,RoundingMode.UNNECESSARY),
                RoundingMode.valueOf(r.getString("cash_rounding")),p.gross(),p.fees(),p.settlementDate(),
                r.getTimestamp("nav_published_at").toInstant(),r.getTimestamp("posted_at").toInstant(),true);
            return new Historical(p,scale,evidence,r.getTimestamp("applied_at").toInstant());
        }catch(IllegalArgumentException|ArithmeticException invalid){throw unavailable();}
    }
    private static void verifyHistoryRow(Historical h){
        var p=h.posted();var e=h.evidence();
        try{
            var result=p.action()==FundExecutionPolicy.Action.PURCHASE?
                FundExecutionPolicy.purchase(p.scheme(),p.requested().setScale(2,RoundingMode.UNNECESSARY),p.navDate(),p.settlementDate(),e,h.applied(),true):
                FundExecutionPolicy.redemption(p.scheme(),p.requested().setScale(h.scale(),RoundingMode.UNNECESSARY),e.units(),p.navDate(),p.settlementDate(),e,h.applied(),true);
            if(result==null||result.units().compareTo(p.units())!=0||result.cash().compareTo(p.cash())!=0||result.unusedBudget().compareTo(p.unusedBudget())!=0)throw unavailable();
        }catch(ArithmeticException invalid){throw unavailable();}
    }
    private static void verifyOwnerJournal(JdbcTemplate db,long uid){
        // Detect cash evidence whose fund execution has disappeared, across the owner's schemes.
        int orphan=db.queryForObject("""
            SELECT COUNT(*) FROM settlement_journal j WHERE j.user_id=? AND
             (j.event_key LIKE 'RESERVE:PAYMENT:FUND:%' OR j.event_key LIKE 'SPEND:PAYMENT:FUND:%' OR j.event_key LIKE 'CREDIT:FUND:%')
             AND NOT EXISTS (SELECT 1 FROM paper_fund_executions f WHERE f.user_id=j.user_id AND
               ((f.action_code='PURCHASE' AND (j.event_key=CONCAT('RESERVE:PAYMENT:FUND:',f.id) OR j.event_key=CONCAT('SPEND:PAYMENT:FUND:',f.id,':FULL')))
                OR (f.action_code='REDEMPTION' AND j.event_key=CONCAT('CREDIT:FUND:',f.id))))
            """,Integer.class,uid);
        if(orphan!=0)throw unavailable();
        // A closed payment allocation with no matching purchase is still inconsistent,
        // even when the selected scheme has no history. Match only this owner's fund namespace.
        int orphanAllocation=db.queryForObject("""
            SELECT COUNT(*) FROM settlement_allocations a WHERE a.user_id=? AND a.reference_kind='PAYMENT' AND a.reference_id LIKE 'FUND:%'
              AND NOT EXISTS(SELECT 1 FROM paper_fund_executions f WHERE f.user_id=a.user_id
                AND f.action_code='PURCHASE' AND a.reference_id=CONCAT('FUND:',f.id))
            """,Integer.class,uid);
        if(orphanAllocation!=0)throw unavailable();
        // The forward FK does not prove a SIP fund row has its owning occurrence.
        // A reserved-namespace execution is never a standalone purchase.
        int unlinked=db.queryForObject("""
            SELECT COUNT(*) FROM paper_fund_executions f WHERE f.user_id=? AND f.request_id LIKE 'sip-%'
              AND NOT EXISTS (SELECT 1 FROM paper_sip_occurrences o WHERE o.user_id=f.user_id
                AND o.fund_id=f.id AND o.request_id=f.request_id AND o.status='POSTED'
                AND o.scheme=f.scheme AND o.amount=f.requested_amount AND o.nav_date=f.nav_date
                AND f.action_code='PURCHASE')
            """,Integer.class,uid);
        if(unlinked!=0)throw unavailable();
    }
    private Balance balance(long uid,String scheme,boolean locked){
        return balance(db,uid,scheme,locked,true);
    }
    private static Balance balance(JdbcTemplate db,long uid,String scheme,boolean locked,boolean checkOwner){
        // All persisted rows for this scheme must reconcile; equal timestamp groups have no proven internal ordering.
        var rows=db.query("SELECT * FROM paper_fund_executions WHERE user_id=? AND scheme=? ORDER BY posted_at,id LIMIT 10001"+(locked?" FOR UPDATE":""),FundExecutions::historical,uid,scheme);
        if(rows.size()>10000||(locked&&rows.size()==10000))throw unavailable();
        if(checkOwner)verifyOwnerJournal(db,uid);
        verifyCashBatch(db,uid,rows.stream().map(Historical::posted).toList());
        BigDecimal units=BigDecimal.ZERO,acquisition=new BigDecimal("0.00");Integer scale=null;Instant latest=null;
        for(var row:rows){
            verifyHistoryRow(row);
            if(!scheme.equals(row.posted().scheme()))throw unavailable();
            if(row.posted().action()==FundExecutionPolicy.Action.REDEMPTION)acquisition=null;
            else if(acquisition!=null)acquisition=acquisition.add(row.posted().cash());
            if(scale!=null&&!scale.equals(row.scale()))throw unavailable();
            Instant at=row.evidence().postedAt();
            if(latest!=null&&!latest.equals(at)&&units.signum()<0)throw unavailable();
            scale=row.scale();units=units.add(row.posted().action()==FundExecutionPolicy.Action.PURCHASE?row.posted().units():row.posted().units().negate());latest=at;
        }
        if(units.signum()<0||units.setScale(6).precision()>19)throw unavailable();
        return new Balance(units,scale,latest,acquisition);
    }
    /** Owned fractional positions derived from saved direct and SIP purchases, without source I/O. */
    static FundPortfolioEvidence readPortfolio(JdbcTemplate db,long uid){
        if(!org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()||
            !org.springframework.transaction.support.TransactionSynchronizationManager.isCurrentTransactionReadOnly()||
            !Integer.valueOf(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ).equals(
                org.springframework.transaction.support.TransactionSynchronizationManager.getCurrentTransactionIsolationLevel()))
            throw new IllegalStateException("Read-only repeatable-read fund portfolio snapshot required");
        try{
            verifyOwnerJournal(db,uid);
            // Reverse linkage: even a missing fund execution must not make a posted SIP disappear.
            if(db.queryForObject("""
                SELECT COUNT(*) FROM paper_sip_occurrences o WHERE o.user_id=? AND o.status='POSTED'
                  AND NOT EXISTS(SELECT 1 FROM paper_fund_executions f WHERE f.user_id=o.user_id
                    AND f.id=o.fund_id AND f.request_id=o.request_id AND f.scheme=o.scheme
                    AND f.requested_amount=o.amount AND f.nav_date=o.nav_date AND f.action_code='PURCHASE')
                """,Integer.class,uid)!=0)throw unavailable();
            var schemes=db.queryForList("SELECT DISTINCT scheme FROM paper_fund_executions WHERE user_id=? ORDER BY scheme LIMIT 21",String.class,uid);
            if(schemes.size()>20)return FundPortfolioEvidence.unavailable("SCHEME_LIMIT_EXCEEDED");
            var positions=new ArrayList<FundPortfolioEvidence.Position>();
            for(String scheme:schemes){
                if(!validScheme(scheme))throw unavailable();
                var b=balance(db,uid,scheme,false,false);
                if(b.units().signum()==0)continue;
                positions.add(new FundPortfolioEvidence.Position(scheme,b.units().setScale(6).toPlainString(),
                    b.acquisitionCash()==null?null:b.acquisitionCash().setScale(2).toPlainString()));
            }
            return new FundPortfolioEvidence("investsmart-fund-portfolio-v1","VERIFIED_SAVED_HOLDINGS",false,20,positions);
        }catch(ResponseStatusException invalid){
            if(invalid.getStatusCode().value()!=503&&invalid.getStatusCode().value()!=409)throw invalid;
            return FundPortfolioEvidence.unavailable("INCOMPLETE_EVIDENCE");
        }catch(IllegalArgumentException|ArithmeticException invalid){
            return FundPortfolioEvidence.unavailable("INCOMPLETE_EVIDENCE");
        }
    }
    /** Saved direct/SIP cash receipts by local application time, not NAV date or investment return. */
    public static com.example.investsmart.dto.CombinedFinancialEvidence.FundSummary readPeriod(
            JdbcTemplate db,User user,Instant from,Instant to){
        if(!org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()||
            !org.springframework.transaction.support.TransactionSynchronizationManager.isCurrentTransactionReadOnly()||
            !Integer.valueOf(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ).equals(
                org.springframework.transaction.support.TransactionSynchronizationManager.getCurrentTransactionIsolationLevel()))
            throw new IllegalStateException("Read-only repeatable-read fund report snapshot required");
        user.requireActive();long uid=user.getId();
        try{
            var rows=db.query("SELECT * FROM paper_fund_executions WHERE user_id=? ORDER BY scheme,posted_at,id LIMIT 1001",FundExecutions::historical,uid);
            if(rows.size()>1000)return fundUnavailable("FUND_HISTORY_LIMIT_EXCEEDED");
            verifyOwnerJournal(db,uid);
            if(db.queryForObject("""
                SELECT COUNT(*) FROM paper_sip_occurrences o WHERE o.user_id=? AND o.status='POSTED'
                  AND NOT EXISTS(SELECT 1 FROM paper_fund_executions f WHERE f.user_id=o.user_id
                    AND f.id=o.fund_id AND f.request_id=o.request_id AND f.scheme=o.scheme
                    AND f.requested_amount=o.amount AND f.nav_date=o.nav_date AND f.action_code='PURCHASE')
                """,Integer.class,uid)!=0)throw unavailable();
            verifyCashBatch(db,uid,rows.stream().map(Historical::posted).toList());
            String scheme=null;Integer scale=null;Instant latest=null;BigDecimal units=BigDecimal.ZERO;
            int direct=0,sip=0,redemptions=0;
            BigDecimal purchases=new BigDecimal("0.00"),sipCash=purchases,proceeds=purchases,fees=purchases;
            for(var row:rows){
                verifyHistoryRow(row);var p=row.posted();
                if(!validScheme(p.scheme()))throw unavailable();
                if(!p.scheme().equals(scheme)){
                    if(units.signum()<0||units.setScale(6).precision()>19)throw unavailable();
                    scheme=p.scheme();scale=null;latest=null;units=BigDecimal.ZERO;
                }
                if(scale!=null&&!scale.equals(row.scale()))throw unavailable();
                var at=row.evidence().postedAt();
                if(latest!=null&&!latest.equals(at)&&units.signum()<0)throw unavailable();
                scale=row.scale();latest=at;
                boolean purchase=p.action()==FundExecutionPolicy.Action.PURCHASE;
                units=units.add(purchase?p.units():p.units().negate());
                if(row.applied().isBefore(from)||!row.applied().isBefore(to))continue;
                fees=fees.add(p.fees());
                if(!purchase){redemptions++;proceeds=proceeds.add(p.cash());}
                else if(p.requestId().startsWith("sip-")){sip++;sipCash=sipCash.add(p.cash());}
                else{direct++;purchases=purchases.add(p.cash());}
            }
            if(units.signum()<0||units.setScale(6).precision()>19)throw unavailable();
            return new com.example.investsmart.dto.CombinedFinancialEvidence.FundSummary("VERIFIED_SAVED_EXECUTIONS",direct,sip,redemptions,purchases,sipCash,proceeds,fees);
        }catch(ResponseStatusException invalid){
            if(invalid.getStatusCode().value()!=503&&invalid.getStatusCode().value()!=409)throw invalid;
            return fundUnavailable("INCOMPLETE_EVIDENCE");
        }catch(IllegalArgumentException|ArithmeticException invalid){return fundUnavailable("INCOMPLETE_EVIDENCE");}
    }
    private static com.example.investsmart.dto.CombinedFinancialEvidence.FundSummary fundUnavailable(String status){
        return new com.example.investsmart.dto.CombinedFinancialEvidence.FundSummary(status,null,null,null,null,null,null,null);
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public BigDecimal holding(String email,String scheme){
        if(!validScheme(scheme))throw fail(HttpStatus.BAD_REQUEST,"Invalid scheme.");
        return balance(owner(email,false).getId(),scheme,false).units().setScale(6);
    }
    public record History(List<Posted> executions,boolean hasMore){public History{executions=List.copyOf(executions);}}
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public History history(String email,String scheme,int offset,int limit){
        if(!validScheme(scheme)||offset<0||offset>10000||limit<1||limit>50)
            throw fail(HttpStatus.BAD_REQUEST,"Invalid fund history page.");
        long uid=owner(email,false).getId();
        balance(uid,scheme,false);
        var rows=db.query("SELECT * FROM paper_fund_executions WHERE user_id=? AND scheme=? ORDER BY posted_at DESC,id DESC LIMIT ? OFFSET ?",FundExecutions::map,uid,scheme,limit+1,offset);
        return new History(rows.subList(0,Math.min(limit,rows.size())),rows.size()>limit);
    }
    // SIP callers may already hold the owner write lock; keep their transaction, but standalone
    // reads use repeatable-read so the receipt, scheme history and journal cannot straddle commits.
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Posted inspect(String email,String id){
        long uid=owner(email,false).getId();
        var rows=db.query("SELECT * FROM paper_fund_executions WHERE user_id=? AND id=?",FundExecutions::map,uid,id);
        if(rows.size()!=1)throw fail(HttpStatus.NOT_FOUND,"Fund execution not found.");
        var p=rows.getFirst();balance(uid,p.scheme(),false);return p;
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Posted inspectRequest(String email,String requestId){
        if(requestId==null||!requestId.matches("[a-z0-9-]{16,80}")||requestId.startsWith("sip-"))
            throw fail(HttpStatus.BAD_REQUEST,"Invalid direct fund request.");
        long uid=owner(email,false).getId();
        var rows=db.query("SELECT * FROM paper_fund_executions WHERE user_id=? AND request_id=?",FundExecutions::map,uid,requestId);
        if(rows.size()!=1)throw fail(HttpStatus.NOT_FOUND,"Fund execution not found.");
        var p=rows.getFirst();balance(uid,p.scheme(),false);return p;
    }
    public Posted apply(String email,Request request){
        if(request==null||request.requestId().startsWith("sip-"))throw fail(HttpStatus.BAD_REQUEST,"Direct fund request required.");
        return applyReviewed(email,request,null);
    }
    /** Internal SIP boundary: only a matching pending owner-bound occurrence may use the reserved namespace. */
    @Transactional(propagation=org.springframework.transaction.annotation.Propagation.MANDATORY)
    Posted applySip(String email,Request request,LocalDate navDate){
        if(request==null||!request.requestId().startsWith("sip-")||navDate==null||request.action()!=FundExecutionPolicy.Action.PURCHASE)throw unavailable();
        return applyReviewed(email,request,navDate);
    }
    private Posted applyReviewed(String email,Request request,LocalDate sipNav){
        var user=owner(email,true);long uid=user.getId();
        if(sipNav!=null){
            var matches=db.query("SELECT scheme,amount,nav_date,status FROM paper_sip_occurrences WHERE user_id=? AND request_id=? FOR UPDATE",
                (rs,n)->request.scheme().equals(rs.getString(1))&&request.amount().compareTo(rs.getBigDecimal(2))==0&&sipNav.equals(rs.getDate(3).toLocalDate())&&"PENDING".equals(rs.getString(4)),uid,request.requestId());
            if(matches.size()!=1||!matches.getFirst())throw unavailable();
        }
        var prior=replay(uid,request);if(prior.isPresent()){
            // A pending occurrence cannot legitimately have an already posted fund row: the writes are atomic.
            if(sipNav!=null)throw unavailable();
            balance(uid,request.scheme(),false);return prior.get();
        }
        Instant now=clock.instant();var reviewed=source.current(uid,request,now).orElseThrow(FundExecutions::unavailable);
        if(reviewed.owner()!=uid||!request.equals(reviewed.request())||reviewed.executionId()==null||!reviewed.executionId().matches("[a-z0-9_.:-]{1,120}")||reviewed.evidence()==null)
            throw unavailable();
        if(!db.queryForList("SELECT id FROM paper_fund_executions WHERE user_id=? AND execution_id=? FOR UPDATE",String.class,uid,reviewed.executionId()).isEmpty())
            throw fail(HttpStatus.CONFLICT,"Reviewed execution already posted.");
        if(sipNav!=null&&!sipNav.equals(reviewed.navDate()))throw unavailable();
        var e=reviewed.evidence();var b=balance(uid,request.scheme(),true);
        if(e.nav()==null||e.postedAt()==null||(b.scale()!=null&&!b.scale().equals(e.nav().unitScale()))||
            (b.latest()!=null&&stamp(e.postedAt()).toInstant().isBefore(b.latest())))throw unavailable();
        if(e.nav().unitScale()<0||e.nav().unitScale()>6)throw unavailable();
        var result=request.action()==FundExecutionPolicy.Action.PURCHASE?
            FundExecutionPolicy.purchase(request.scheme(),request.amount(),reviewed.navDate(),reviewed.settlementDate(),e,now,true):
            FundExecutionPolicy.redemption(request.scheme(),request.amount(),b.units().setScale(e.nav().unitScale(),RoundingMode.UNNECESSARY),reviewed.navDate(),reviewed.settlementDate(),e,now,true);
        if(result==null)throw unavailable();
        BigDecimal after=b.units().add(request.action()==FundExecutionPolicy.Action.PURCHASE?result.units():result.units().negate());
        if(after.signum()<0||after.setScale(6).precision()>19)throw unavailable();
        var cash=settlement.summary(uid);
        if(!cash.initialized()||cash.settled()==null)throw unavailable();
        if(request.action()==FundExecutionPolicy.Action.PURCHASE&&cash.settled().compareTo(result.cash())<0)
            throw fail(HttpStatus.BAD_REQUEST,"Insufficient settled cash for fund purchase.");
        Instant checked=clock.instant();
        if(checked.isBefore(now)||!reviewed.equals(source.current(uid,request,checked).orElse(null)))throw unavailable();
        String id=UUID.randomUUID().toString();
        accounting.prepare(user);
        if(request.action()==FundExecutionPolicy.Action.PURCHASE)accounting.pay(user,"FUND:"+id,result.cash(),true);
        else accounting.credit(user,"FUND:"+id,result.cash());
        db.update("""
            INSERT INTO paper_fund_executions(id,user_id,request_id,execution_id,scheme,action_code,requested_amount,units,unit_scale,
            nav_price,gross,fees,cash,unused_budget,nav_date,settlement_date,nav_version,terms_version,execution_version,cash_rounding,
            nav_published_at,posted_at,applied_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,id,uid,request.requestId(),reviewed.executionId(),request.scheme(),request.action().name(),request.amount(),result.units(),e.nav().unitScale(),
            e.nav().price(),result.gross(),result.fees(),result.cash(),result.unusedBudget(),result.navDate(),result.settlementDate(),e.navVersion(),
            e.termsVersion(),e.executionVersion(),e.cashRounding().name(),stamp(e.navPublishedAt()),stamp(e.postedAt()),stamp(checked));
        return replay(uid,request).orElseThrow();
    }
    private static Timestamp stamp(Instant value){return Timestamp.from(value.truncatedTo(ChronoUnit.MICROS));}
}
