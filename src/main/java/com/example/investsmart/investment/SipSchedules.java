package com.example.investsmart.investment;

import com.example.investsmart.repository.UserRepository;
import java.math.*;
import java.sql.Timestamp;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

/** Unregistered paper SIP. No inferred recurrence, external orders, or automatic catch-up.
 * A reviewed due-date source supplies each next occurrence and its expected NAV date.
 */
public class SipSchedules {
    private final UserRepository users;private final JdbcTemplate db;private final FundExecutions funds;
    private final Clock clock;private final Source source;private final TransactionTemplate tx;
    public SipSchedules(UserRepository users,JdbcTemplate db,FundExecutions funds,Clock clock,Source source,PlatformTransactionManager manager){
        this.users=users;this.db=db;this.funds=funds;this.clock=clock;this.source=Objects.requireNonNull(source);this.tx=new TransactionTemplate(manager);
    }
    public record Schedule(UUID id,long owner,String scheme,BigDecimal amount,long revision,boolean active,LocalDate nextDue){}
    public record Review(long owner,UUID scheduleId,long revision,String scheme,BigDecimal amount,LocalDate due,LocalDate navDate,LocalDate nextDue,String version){}
    @FunctionalInterface public interface Source {Optional<Review> current(Schedule schedule,Instant now);}
    public record Occurrence(UUID scheduleId,long owner,LocalDate due,long revision,String scheme,BigDecimal amount,String requestId,
            LocalDate navDate,LocalDate nextDue,String reviewVersion,String status,String fundId,Integer lastFailure){}
    private static ResponseStatusException fail(HttpStatus s,String m){return new ResponseStatusException(s,m);}
    private static ResponseStatusException unavailable(){return fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed SIP occurrence unavailable or inconsistent.");}
    private static ResponseStatusException conflict(){return fail(HttpStatus.CONFLICT,"SIP revision or occurrence conflict.");}
    private long owner(String email,boolean lock){
        if(email==null||email.isBlank())throw fail(HttpStatus.UNAUTHORIZED,"Authenticated account required.");
        var user=(lock?users.findByEmailForUpdate(email):users.findByEmailIgnoreCase(email)).orElseThrow(()->fail(HttpStatus.UNAUTHORIZED,"Authenticated account required."));
        user.requireActive();return user.getId();
    }
    private static LocalDate date(java.sql.ResultSet r,String column)throws java.sql.SQLException{var d=r.getDate(column);return d==null?null:d.toLocalDate();}
    private static Schedule map(java.sql.ResultSet r,int n)throws java.sql.SQLException{
        return new Schedule(UUID.fromString(r.getString("id")),r.getLong("user_id"),r.getString("scheme"),r.getBigDecimal("amount"),r.getLong("revision"),r.getBoolean("active"),date(r,"next_due"));
    }
    private static Occurrence occurrence(java.sql.ResultSet r,int n)throws java.sql.SQLException{
        return new Occurrence(UUID.fromString(r.getString("schedule_id")),r.getLong("user_id"),date(r,"due_date"),r.getLong("revision"),r.getString("scheme"),r.getBigDecimal("amount"),r.getString("request_id"),date(r,"nav_date"),date(r,"next_due"),r.getString("review_version"),r.getString("status"),r.getString("fund_id"),r.getObject("last_failure",Integer.class));
    }
    private Schedule schedule(long uid,UUID id,boolean lock){
        if(id==null)throw fail(HttpStatus.BAD_REQUEST,"Schedule ID required.");
        var rows=db.query("SELECT * FROM paper_sip_schedules WHERE user_id=? AND id=?"+(lock?" FOR UPDATE":""),SipSchedules::map,uid,id.toString());
        if(rows.size()!=1)throw fail(HttpStatus.NOT_FOUND,"SIP schedule not found.");return rows.getFirst();
    }
    private Optional<Occurrence> find(long uid,UUID id,LocalDate due,boolean lock){
        return db.query("SELECT * FROM paper_sip_occurrences WHERE user_id=? AND schedule_id=? AND due_date=?"+(lock?" FOR UPDATE":""),SipSchedules::occurrence,uid,id.toString(),due).stream().findFirst();
    }
    private static SipProgressPolicy.Step step(Occurrence o){
        return new SipProgressPolicy.Step(o.due(),o.nextDue(),o.status(),o.scheme(),o.amount());
    }
    private Optional<Occurrence> neighbor(Schedule p,long revision,LocalDate due,boolean earlier,boolean locked){
        String order=earlier?"DESC":"ASC";
        return db.query("SELECT * FROM paper_sip_occurrences WHERE user_id=? AND schedule_id=? AND revision=? AND due_date "+(earlier?"<":">")+" ? ORDER BY due_date "+order+" LIMIT 1"+(locked?" FOR UPDATE":""),
            SipSchedules::occurrence,p.owner(),p.id().toString(),revision,due).stream().findFirst();
    }
    private void verifyProgress(Schedule p,boolean locked){
        var latest=db.query("SELECT * FROM paper_sip_occurrences WHERE user_id=? AND schedule_id=? AND revision=? ORDER BY due_date DESC LIMIT 1"+(locked?" FOR UPDATE":""),
            SipSchedules::occurrence,p.owner(),p.id().toString(),p.revision()).stream().findFirst();
        if(!SipProgressPolicy.current(p.scheme(),p.amount(),p.active(),p.nextDue(),latest.map(SipSchedules::step).orElse(null)))throw unavailable();
        if(latest.isPresent()){
            var o=latest.get();var previous=neighbor(p,o.revision(),o.due(),true,locked);
            if(previous.isPresent()&&!SipProgressPolicy.follows(step(previous.get()),step(o)))throw unavailable();
        }
    }
    private LocalDate today(){return clock.instant().atZone(com.example.investsmart.settlement.SettlementCalendar.INDIA).toLocalDate();}
    private Timestamp now(){return Timestamp.from(clock.instant().truncatedTo(ChronoUnit.MICROS));}
    private void validateValues(String scheme,BigDecimal amount,LocalDate due){
        if(scheme==null||!scheme.matches("[a-z0-9_.:-]{1,100}")||amount==null||amount.scale()<0||amount.scale()>2||amount.signum()<=0||amount.setScale(2).precision()>19||due==null)
            throw fail(HttpStatus.BAD_REQUEST,"Invalid SIP schedule.");
    }
    private void validate(String scheme,BigDecimal amount,LocalDate due){
        validateValues(scheme,amount,due);if(due.isBefore(today()))throw fail(HttpStatus.BAD_REQUEST,"Invalid SIP schedule.");
    }
    @Transactional
    public Schedule create(String email,UUID id,String scheme,BigDecimal amount,LocalDate firstDue){
        long uid=owner(email,true);validateValues(scheme,amount,firstDue);
        if(id==null)throw fail(HttpStatus.BAD_REQUEST,"Schedule ID required.");
        var prior=db.query("SELECT * FROM paper_sip_schedules WHERE user_id=? AND id=? FOR UPDATE",SipSchedules::map,uid,id.toString());
        if(!prior.isEmpty()){
            var p=prior.getFirst();verifyProgress(p,true);
            if(p.revision()!=0||!p.active()||!p.scheme().equals(scheme)||p.amount().compareTo(amount)!=0||!firstDue.equals(p.nextDue()))throw conflict();
            return p;
        }
        if(firstDue.isBefore(today()))throw fail(HttpStatus.BAD_REQUEST,"Invalid SIP schedule.");
        var at=now();try{db.update("INSERT INTO paper_sip_schedules VALUES(?,?,?,?,0,TRUE,?,?,?)",id.toString(),uid,scheme,amount,firstDue,at,at);}
        catch(org.springframework.dao.DuplicateKeyException duplicate){throw conflict();}
        return schedule(uid,id,true);
    }
    public record Candidate(UUID id,long revision,LocalDate due,boolean prepared){}
    public record Page(List<Candidate> candidates,UUID nextCursor){public Page{candidates=List.copyOf(candidates);}}
    /** Bounded owner-only selection; an overdue date is eligible only when already reviewed and persisted. */
    @Transactional(readOnly=true)
    public Page duePage(String email,UUID after,int limit){
        if(limit<1||limit>50)throw fail(HttpStatus.BAD_REQUEST,"Invalid SIP page limit.");
        long uid=owner(email,false);LocalDate day=today();
        var rows=db.query("""
            SELECT s.id,s.revision,s.next_due,o.schedule_id AS prepared
            FROM paper_sip_schedules s LEFT JOIN paper_sip_occurrences o
              ON o.schedule_id=s.id AND o.user_id=s.user_id AND o.due_date=s.next_due AND o.revision=s.revision AND o.status='PENDING'
            WHERE s.user_id=? AND s.active=TRUE AND s.id>? AND
              (s.next_due=? OR (s.next_due<? AND o.schedule_id IS NOT NULL))
            ORDER BY s.id LIMIT ?
            """,(rs,n)->new Candidate(UUID.fromString(rs.getString(1)),rs.getLong(2),rs.getDate(3).toLocalDate(),rs.getString(4)!=null),
            uid,after==null?"":after.toString(),day,day,limit+1);
        boolean more=rows.size()>limit;var page=List.copyOf(rows.subList(0,Math.min(limit,rows.size())));
        return new Page(page,more?page.getLast().id():null);
    }
    /** Includes inactive schedules; bounded owner-scoped keyset pagination. */
    public record SchedulePage(List<Schedule> schedules,UUID nextCursor){public SchedulePage{schedules=List.copyOf(schedules);}}
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public SchedulePage list(String email,UUID after,int limit){
        if(limit<1||limit>50)throw fail(HttpStatus.BAD_REQUEST,"Invalid SIP page limit.");
        var rows=db.query("SELECT * FROM paper_sip_schedules WHERE user_id=? AND id>? ORDER BY id LIMIT ?",SipSchedules::map,
            owner(email,false),after==null?"":after.toString(),limit+1);
        var page=List.copyOf(rows.subList(0,Math.min(limit,rows.size())));
        for(var p:page)verifyProgress(p,false);
        return new SchedulePage(page,rows.size()>limit?page.getLast().id():null);
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Schedule inspect(String email,UUID id){
        var p=schedule(owner(email,false),id,false);verifyProgress(p,false);return p;
    }
    public record OccurrencePage(List<Occurrence> occurrences,LocalDate nextCursor){public OccurrencePage{occurrences=List.copyOf(occurrences);}}
    /** A bounded, owner-scoped saved history; no reviewed source is invoked. */
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public OccurrencePage occurrences(String email,UUID id,LocalDate before,int limit){
        if(limit<1||limit>25)throw fail(HttpStatus.BAD_REQUEST,"Invalid SIP occurrence page limit.");
        long uid=owner(email,false);var p=schedule(uid,id,false);verifyProgress(p,false);
        String sql="SELECT * FROM paper_sip_occurrences WHERE user_id=? AND schedule_id=?";
        var rows=before==null?db.query(sql+" ORDER BY due_date DESC LIMIT ?",SipSchedules::occurrence,uid,id.toString(),limit+1):
            db.query(sql+" AND due_date<? ORDER BY due_date DESC LIMIT ?",SipSchedules::occurrence,uid,id.toString(),before,limit+1);
        var page=List.copyOf(rows.subList(0,Math.min(limit,rows.size())));
        for(var o:page)verifyOccurrence(email,p,o,false);
        return new OccurrencePage(page,rows.size()>limit?page.getLast().due():null);
    }
    private void verifyOccurrence(String email,Schedule p,Occurrence o,boolean locked){
        if(o.owner()!=p.owner()||!p.id().equals(o.scheduleId())||o.due()==null||o.revision()<0||o.revision()>p.revision()||
            !p.scheme().equals(o.scheme())||o.amount()==null||o.amount().signum()<=0||
            !("sip-"+p.id()+"-"+o.due()).equals(o.requestId())||o.navDate()==null||o.navDate().isBefore(o.due())||
            (o.nextDue()!=null&&!o.nextDue().isAfter(o.due()))||o.reviewVersion()==null||!o.reviewVersion().matches("[A-Za-z0-9_.:-]{1,120}")||
            !Set.of("PENDING","POSTED","CANCELLED").contains(o.status())||
            (o.lastFailure()!=null&&!Set.of(400,409,503).contains(o.lastFailure())))throw unavailable();
        if(o.revision()==p.revision()&&p.amount().compareTo(o.amount())!=0)throw unavailable();
        var previous=neighbor(p,o.revision(),o.due(),true,locked);
        var next=neighbor(p,o.revision(),o.due(),false,locked);
        if(previous.isPresent()&&!SipProgressPolicy.follows(step(previous.get()),step(o))||
            next.isPresent()&&!SipProgressPolicy.follows(step(o),step(next.get())))throw unavailable();
        if("POSTED".equals(o.status())){
            if(o.fundId()==null||o.lastFailure()!=null)throw unavailable();
            try{verifyPosted(email,o);}catch(ResponseStatusException e){
                if(e.getStatusCode().value()==404)throw unavailable();throw e;
            }
        }else{
            if(o.fundId()!=null||db.queryForObject("SELECT COUNT(*) FROM paper_fund_executions WHERE user_id=? AND request_id=?",Integer.class,o.owner(),o.requestId())!=0)throw unavailable();
            if("PENDING".equals(o.status())&&(!p.active()||p.revision()!=o.revision()||!o.due().equals(p.nextDue())||p.amount().compareTo(o.amount())!=0))throw unavailable();
        }
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Occurrence inspectOccurrence(String email,UUID id,LocalDate due){
        long uid=owner(email,false);var p=schedule(uid,id,false);verifyProgress(p,false);
        var o=find(uid,id,due,false).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"SIP occurrence not found."));
        verifyOccurrence(email,p,o,false);return o;
    }
    @Transactional
    public Schedule revise(String email,UUID id,long expected,BigDecimal amount,LocalDate due){
        long uid=owner(email,true);var p=schedule(uid,id,true);verifyProgress(p,true);validate(p.scheme(),amount,due);
        if(!p.active()||p.revision()!=expected||expected==Long.MAX_VALUE)throw conflict();
        if(db.queryForObject("SELECT COUNT(*) FROM paper_sip_occurrences WHERE user_id=? AND schedule_id=? AND due_date>=?",Integer.class,uid,id.toString(),due)>0)throw conflict();
        var at=now();cancelPending(uid,id,at);
        db.update("UPDATE paper_sip_schedules SET amount=?,revision=revision+1,next_due=?,updated_at=? WHERE id=? AND user_id=?",amount,due,at,id.toString(),uid);
        return schedule(uid,id,true);
    }
    private void cancelPending(long uid,UUID id,Timestamp at){
        db.update("UPDATE paper_sip_occurrences SET status='CANCELLED',updated_at=? WHERE user_id=? AND schedule_id=? AND status='PENDING'",at,uid,id.toString());
    }
    @Transactional
    public Schedule cancel(String email,UUID id,long expected){
        long uid=owner(email,true);var p=schedule(uid,id,true);verifyProgress(p,true);
        if(p.revision()!=expected||expected==Long.MAX_VALUE)throw conflict();
        if(!p.active())return p;
        var at=now();cancelPending(uid,id,at);
        db.update("UPDATE paper_sip_schedules SET active=FALSE,next_due=NULL,revision=revision+1,updated_at=? WHERE user_id=? AND id=?",at,uid,id.toString());
        return schedule(uid,id,true);
    }
    @Transactional
    public Occurrence prepare(String email,UUID id,long expected,LocalDate due){
        long uid=owner(email,true);var p=schedule(uid,id,true);verifyProgress(p,true);
        if(due==null)throw unavailable();
        var existing=find(uid,id,due,true);
        if(existing.isPresent()){
            if(existing.get().revision()!=expected)throw conflict();
            verifyOccurrence(email,p,existing.get(),true);return existing.get();
        }
        if(!p.active()||p.revision()!=expected||!due.equals(p.nextDue())||!due.equals(today()))throw conflict();
        var reviewed=source.current(p,clock.instant()).orElseThrow(SipSchedules::unavailable);
        if(reviewed.owner()!=uid||!id.equals(reviewed.scheduleId())||reviewed.revision()!=expected||!p.scheme().equals(reviewed.scheme())||
            reviewed.amount()==null||p.amount().compareTo(reviewed.amount())!=0||!due.equals(reviewed.due())||reviewed.navDate()==null||
            reviewed.navDate().isBefore(due)||(reviewed.nextDue()!=null&&!reviewed.nextDue().isAfter(due))||
            reviewed.version()==null||!reviewed.version().matches("[A-Za-z0-9_.:-]{1,120}"))throw unavailable();
        var occurrence=FundPurchasePolicy.occurrence(uid,new FundPurchasePolicy.Schedule(id,uid,p.scheme(),p.amount(),p.revision(),p.active()),reviewed.due(),today(),true);
        if(occurrence==null||!reviewed.equals(source.current(p,clock.instant()).orElse(null)))throw unavailable();
        String requestId="sip-"+id+"-"+due;var at=now();
        db.update("""
            INSERT INTO paper_sip_occurrences(schedule_id,user_id,due_date,revision,scheme,amount,request_id,nav_date,next_due,review_version,status,created_at,updated_at)
            VALUES(?,?,?,?,?,?,?,?,?,?,'PENDING',?,?)
            """,id.toString(),uid,due,expected,p.scheme(),p.amount(),requestId,reviewed.navDate(),reviewed.nextDue(),reviewed.version(),at,at);
        return find(uid,id,due,true).orElseThrow();
    }
    /** Run as a top-level worker call. Expected failures are recorded only after the money transaction rolled back. */
    public Occurrence execute(String email,UUID id,LocalDate due){
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("SIP execution requires a top-level transaction boundary.");
        try{return tx.execute(t->post(email,id,due));}
        catch(ResponseStatusException rejected){
            int code=rejected.getStatusCode().value();
            if(Set.of(400,409,503).contains(code))tx.executeWithoutResult(t->{
                long uid=owner(email,true);schedule(uid,id,true);
                db.update("UPDATE paper_sip_occurrences SET last_failure=?,updated_at=? WHERE user_id=? AND schedule_id=? AND due_date=? AND status='PENDING'",code,now(),uid,id.toString(),due);
            });
            throw rejected;
        }
    }
    private Occurrence post(String email,UUID id,LocalDate due){
        long uid=owner(email,true);var p=schedule(uid,id,true);verifyProgress(p,true);
        var o=find(uid,id,due,true).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"SIP occurrence not found."));
        if("POSTED".equals(o.status())){verifyOccurrence(email,p,o,true);return o;}
        if(!"PENDING".equals(o.status())||!p.active()||p.revision()!=o.revision()||!due.equals(p.nextDue())||due.isAfter(today()))throw conflict();
        verifyOccurrence(email,p,o,true);
        // Current reviewed schedule must still agree with the durable occurrence, including the next due date.
        var review=source.current(p,clock.instant()).orElseThrow(SipSchedules::unavailable);
        if(review.owner()!=uid||!id.equals(review.scheduleId())||review.revision()!=o.revision()||!o.scheme().equals(review.scheme())||
            review.amount()==null||o.amount().compareTo(review.amount())!=0||!due.equals(review.due())||!o.navDate().equals(review.navDate())||
            !Objects.equals(o.nextDue(),review.nextDue())||!o.reviewVersion().equals(review.version()))throw unavailable();
        var posted=funds.applySip(email,new FundExecutions.Request(o.requestId(),o.scheme(),FundExecutionPolicy.Action.PURCHASE,o.amount()),o.navDate());
        if(!o.navDate().equals(posted.navDate()))throw unavailable();
        var at=now();
        if(db.update("UPDATE paper_sip_occurrences SET status='POSTED',fund_id=?,last_failure=NULL,updated_at=? WHERE schedule_id=? AND user_id=? AND due_date=? AND status='PENDING'",posted.id(),at,id.toString(),uid,due)!=1)throw conflict();
        if(db.update("UPDATE paper_sip_schedules SET active=?,next_due=?,updated_at=? WHERE id=? AND user_id=? AND revision=?",o.nextDue()!=null,o.nextDue(),at,id.toString(),uid,o.revision())!=1)throw conflict();
        return find(uid,id,due,true).orElseThrow();
    }
    private void verifyPosted(String email,Occurrence o){
        var p=funds.inspect(email,o.fundId());
        if(!o.requestId().equals(p.requestId())||!o.scheme().equals(p.scheme())||p.action()!=FundExecutionPolicy.Action.PURCHASE||
            o.amount().compareTo(p.requested())!=0||!o.navDate().equals(p.navDate()))throw unavailable();
    }
}
