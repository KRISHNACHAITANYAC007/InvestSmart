package com.example.investsmart.investment;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.trading.FuturesPositionReport;
import com.example.investsmart.trading.SecuredOptionStatus;
import com.example.investsmart.trading.SecuredOptionEarlyClosure.Kind;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Owned saved derivative history and selected position inspection. No execution or quote source. */
@Service
@Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ,propagation=Propagation.REQUIRES_NEW)
public class SavedDerivativeService {
    private final UserRepository users;private final JdbcTemplate db;
    public SavedDerivativeService(UserRepository users,JdbcTemplate db){this.users=users;this.db=db;}
    private record Identity(String id,String key,String side,int units,LocalDate expiry){}
    private record OptionId(String id,String kind){}
    public record Future(String id,String contractKey,String side,int units,LocalDate expiry,String state,
        String reservedMargin,String postedVariation,String recordedFees,String postedVariationLessFees){}
    public record Mark(LocalDate date,String price,String variation,String fee,String marginAfter,String state){}
    public record Closure(LocalDate date,String price,String variation,String fee,String marginReleased){}
    public record FutureDetail(Future position,List<Mark> marks,Closure closure,boolean completeFinancialHistory,String limitation){}
    public record Option(String id,String kind,String state,String contractKey,String deliverableKey,int units,
        LocalDate expiry,String strike,String grossPremium,String openingFee,String originalCashCollateral,
        String outstandingCashCollateral,int outstandingShareCollateral,LocalDate terminalDate,String terminalFee,
        String buybackCost,String collateralSpent,String collateralReleased,String additionalPaid,String assignmentNotional,
        String assignmentCashReceived,int sharesReleased,int sharesDelivered,int sharesReceived,String netOptionPnl,
        String assignmentNetPremium){}
    private static ResponseStatusException invalid(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid derivative page or identity.");}
    private static ResponseStatusException missing(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"Position unavailable.");}
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Saved derivative evidence unavailable.");}
    private static String id(String id){if(id==null||!id.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw invalid();return id;}
    private static void page(int limit,int offset){if(limit<1||limit>10||offset<0||offset>10000)throw invalid();}
    private com.example.investsmart.entity.User owner(String email){
        if(email==null||email.isBlank())throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var user=users.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        user.requireActive();return user;
    }
    private List<Identity> identities(String suffix,Object... args){
        return db.query("SELECT id,contract_key,side_code,units,expiry_date FROM paper_futures_positions WHERE user_id=? "+suffix,
            (rs,n)->new Identity(rs.getString(1),rs.getString(2),rs.getString(3),rs.getInt(4),rs.getDate(5).toLocalDate()),args);
    }
    public List<Future> futures(String email,int limit,int offset){
        page(limit,offset);var user=owner(email);
        var reader=new FuturesPositionReport(users,db);var result=new ArrayList<Future>();int marks=0;
        for(var item:identities("ORDER BY opened_at DESC,id DESC LIMIT ? OFFSET ?",user.getId(),limit,offset)){
            var report=reader.read(user.getEmail(),item.id());marks+=report.marks().size();
            if(marks>1000)throw unavailable();result.add(future(item,report));
        }
        return List.copyOf(result);
    }
    public FutureDetail future(String email,String positionId){
        id(positionId);var user=owner(email);
        var items=identities("AND id=?",user.getId(),positionId);if(items.size()!=1)throw missing();
        var report=new FuturesPositionReport(users,db).read(user.getEmail(),positionId);
        var marks=report.marks().stream().map(m->new Mark(m.date(),money(m.price()),money(m.variation()),money(m.fee()),money(m.marginAfter()),m.status())).toList();
        var close=report.closure();
        return new FutureDetail(future(items.getFirst(),report),marks,close==null?null:new Closure(close.date(),money(close.price()),money(close.variation()),money(close.fee()),money(close.marginReleased())),false,
            "Saved posted lifecycle evidence only. Not live valuation, unrealized P&L or complete financial history.");
    }
    public record FutureOpening(String requestId,String entryPrice,String initialMargin,String openingFee,LocalDate openedDate,FutureDetail detail){}
    public FutureOpening futureRequest(String email,String requestId){
        if(requestId==null||!requestId.matches("[a-z0-9-]{16,80}"))throw invalid();
        var user=owner(email);
        record Saved(String id,String key,BigDecimal price,BigDecimal margin,BigDecimal fee,LocalDate opened){}
        var rows=db.query("SELECT id,request_id,entry_price,initial_margin,opening_fee,opened_date FROM paper_futures_positions WHERE user_id=? AND request_id=?",
            (rs,n)->new Saved(rs.getString(1),rs.getString(2),rs.getBigDecimal(3),rs.getBigDecimal(4),rs.getBigDecimal(5),rs.getDate(6).toLocalDate()),user.getId(),requestId);
        if(rows.size()!=1)throw missing();
        var opening=rows.getFirst();
        if(!requestId.equals(opening.key())||opening.price()==null||opening.price().signum()<=0||
            opening.margin()==null||opening.margin().signum()<=0||opening.fee()==null||opening.fee().signum()<0)throw unavailable();
        var detail=future(email,opening.id());
        if(!opening.opened().isBefore(detail.position().expiry()))throw unavailable();
        return new FutureOpening(requestId,money(opening.price()),money(opening.margin()),money(opening.fee()),opening.opened(),detail);
    }
    private static Future future(Identity i,FuturesPositionReport.Report r){
        if(!i.id().equals(r.positionId())||i.key()==null||!contractKey(i.key())||
            !Set.of("LONG","SHORT").contains(i.side())||i.units()<1||i.units()>1000000||i.expiry()==null||
            !Set.of("OPEN","MARGIN_DEFICIT","CLOSED","SETTLED").contains(r.status()))throw unavailable();
        return new Future(i.id(),i.key(),i.side(),i.units(),i.expiry(),r.status(),money(r.reservedMargin()),money(r.postedVariation()),money(r.recordedFees()),money(r.postedVariationLessFees()));
    }
    public List<Option> options(String email,int limit,int offset){
        page(limit,offset);var user=owner(email);
        var ids=db.query("""
            SELECT id,kind FROM (
                SELECT id,'COVERED_CALL' AS kind,opened_at FROM paper_covered_call_openings WHERE user_id=?
                UNION ALL
                SELECT id,'SECURED_PUT' AS kind,opened_at FROM paper_secured_put_openings WHERE user_id=?
            ) owned ORDER BY opened_at DESC,kind,id LIMIT ? OFFSET ?
            """,(rs,n)->new OptionId(rs.getString(1),rs.getString(2)),user.getId(),user.getId(),limit,offset);
        var reader=new SecuredOptionStatus(users,db);return ids.stream().map(i->option(reader.inspect(user.getEmail(),Kind.valueOf(i.kind()),i.id()))).toList();
    }
    public Option option(String email,Kind kind,String positionId){
        id(positionId);if(kind==null)throw invalid();var user=owner(email);
        return option(new SecuredOptionStatus(users,db).inspect(user.getEmail(),kind,positionId));
    }
    public record OptionOpening(String requestId,LocalDate openedDate,Option position){}
    public OptionOpening optionRequest(String email,Kind kind,String requestId){
        if(kind==null||requestId==null||!requestId.matches("[a-z0-9-]{16,80}"))throw invalid();
        var user=owner(email);
        String table=kind==Kind.COVERED_CALL?"paper_covered_call_openings":"paper_secured_put_openings";
        record Saved(String id,String key,LocalDate openedDate){}
        var rows=db.query("SELECT id,request_id,opened_date FROM "+table+" WHERE user_id=? AND request_id=?",
            (rs,n)->new Saved(rs.getString(1),rs.getString(2),rs.getDate(3).toLocalDate()),user.getId(),requestId);
        if(rows.size()!=1)throw missing();
        var row=rows.getFirst();
        if(!requestId.equals(row.key()))throw unavailable();
        var position=option(email,kind,row.id());
        if(!row.openedDate().isBefore(position.expiry()))throw unavailable();
        return new OptionOpening(requestId,row.openedDate(),position);
    }
    private static Option option(SecuredOptionStatus.View v){
        if(v.contractKey()==null||!contractKey(v.contractKey())||
            v.deliverableKey()==null||!deliverableKey(v.deliverableKey())||
            !v.contractKey().substring(0,3).equals(v.deliverableKey().substring(0,3))||v.units()<1||v.units()>1000000||v.expiry()==null)throw unavailable();
        return new Option(v.positionId(),v.kind().name(),v.state().name(),v.contractKey(),v.deliverableKey(),v.units(),v.expiry(),
            money(v.strike()),money(v.grossPremium()),money(v.openingFee()),money(v.originalCashCollateral()),money(v.outstandingCashCollateral()),v.outstandingShareCollateral(),
            v.terminalDate(),money(v.terminalFee()),money(v.buybackCost()),money(v.collateralSpent()),money(v.collateralReleased()),money(v.additionalPaid()),
            money(v.assignmentNotional()),money(v.assignmentCashReceived()),v.sharesReleased(),v.sharesDelivered(),v.sharesReceived(),money(v.netOptionPnl()),money(v.assignmentNetPremium()));
    }
    static boolean contractKey(String key){return key!=null&&key.matches("(NSE|BSE)_FO[|][0-9]{1,30}");}
    static boolean deliverableKey(String key){return key!=null&&key.matches("(NSE|BSE)_EQ[|][A-Z0-9]{1,100}");}
    private static String money(BigDecimal value){
        if(value==null)return null;
        try{var exact=value.setScale(2,RoundingMode.UNNECESSARY);if(exact.precision()>27)throw unavailable();return exact.toPlainString();}
        catch(ArithmeticException invalid){throw unavailable();}
    }
}
