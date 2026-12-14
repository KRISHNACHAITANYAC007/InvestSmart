package com.example.investsmart.investment;

import com.example.investsmart.settlement.SettlementFunds;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/** Conservation from the saved opening snapshot, not certification of pre-opening wealth or full history. */
final class SavedCashConservation {
    private SavedCashConservation(){}
    private record Event(String key,String action,BigDecimal amount,String kind,String reference,String fingerprint){}
    static boolean reconciles(JdbcTemplate db,long owner,BigDecimal actual){
        BigDecimal opening=db.queryForObject("SELECT opening_cash FROM settlement_accounts WHERE user_id=?",BigDecimal.class,owner);
        BigDecimal openingReservations=db.queryForObject("SELECT COALESCE(SUM(amount),0) FROM settlement_allocations WHERE user_id=? AND source_key='OPENING_SETTLED'",BigDecimal.class,owner);
        if(opening==null||openingReservations==null)return false;
        var rows=db.query("""
            SELECT event_key,action,amount,reference_kind,reference_id,fingerprint
            FROM settlement_journal WHERE user_id=? ORDER BY event_key LIMIT 1001
            """,(rs,n)->new Event(rs.getString(1),rs.getString(2),rs.getBigDecimal(3),rs.getString(4),rs.getString(5),rs.getString(6)),owner);
        if(rows.size()>1000)return false;
        BigDecimal expected=opening.add(openingReservations);
        var charges=new HashMap<String,BigDecimal>();
        var chargeReserves=new HashMap<String,BigDecimal>();
        var chargeSpends=new HashMap<String,BigDecimal>();
        for(var e:rows){
            if(e.amount()==null||e.amount().signum()<0||e.action()==null)return false;
            switch(e.action()){
                case "SETTLED_CREDIT","WITHDRAW","REALIZED_CHARGE" -> {
                    if(e.amount().signum()<=0||e.kind()!=null||e.reference()!=null||
                        !SettlementFunds.journalFingerprint(e.action(),e.amount(),null,null).equals(e.fingerprint()))return false;
                    if("SETTLED_CREDIT".equals(e.action()))expected=expected.add(e.amount());
                    else {
                        expected=expected.subtract(e.amount());
                        if("REALIZED_CHARGE".equals(e.action())){
                            String ref=UUID.nameUUIDFromBytes(e.key().getBytes(StandardCharsets.UTF_8)).toString();
                            if(charges.put(ref,e.amount())!=null)return false;
                        }
                    }
                }
                case "PENDING_CREDIT" -> expected=expected.add(e.amount());
                case "RESERVE" -> {
                    if("CHARGE".equals(e.kind())&&(!("CHARGE_RESERVE:"+e.reference()).equals(e.key())||
                        !SettlementFunds.journalFingerprint("RESERVE",e.amount(),"CHARGE",e.reference(),"true").equals(e.fingerprint())||
                        chargeReserves.put(e.reference(),e.amount())!=null))return false;
                }
                case "SPEND" -> {
                    if("CHARGE".equals(e.kind())){
                        if(!("CHARGE_SPEND:"+e.reference()).equals(e.key())||chargeSpends.put(e.reference(),e.amount())!=null)return false;
                    }else expected=expected.subtract(e.amount());
                }
                case "RELEASE" -> {if("CHARGE".equals(e.kind()))return false;}
                // These events move value between buckets or describe shares; they do not create cash.
                case "SETTLE","LINK_DELIVERIES","PURCHASE_LOT","DELIVER_SETTLED","DISPOSE" -> {}
                default -> {return false;}
            }
        }
        if(!chargeReserves.equals(chargeSpends))return false;
        for(var charge:chargeSpends.entrySet()){
            var gross=charges.get(charge.getKey());
            if(gross==null||charge.getValue().signum()<=0||charge.getValue().compareTo(gross)>0)return false;
        }
        return expected.compareTo(actual)==0;
    }
}
