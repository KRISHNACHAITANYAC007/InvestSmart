package com.example.investsmart.trading;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Validate saved ticket/fill receipt conservation before replay or another financial fill.
 * This is not an account-wide journal or charge certification.
 */
final class SavedPaperReceiptEvidence {
    private SavedPaperReceiptEvidence(){}
    record Ticket(String status,int quantity,int lot,int legs,int filledUnits,int filledLegs,
                  BigDecimal value,BigDecimal fees){}
    record Fill(long owner,int leg,int quantity,BigDecimal price,BigDecimal fee){}
    static void require(JdbcTemplate db,long owner,Map<String,Object> row){
        String id=(String)row.get("id");
        var fills=db.query("SELECT user_id,leg_number,quantity,price,fee FROM paper_fills WHERE ticket_id=? ORDER BY leg_number LIMIT 11",
            (rs,n)->new Fill(rs.getLong(1),rs.getInt(2),rs.getInt(3),rs.getBigDecimal(4),rs.getBigDecimal(5)),id);
        var ticket=new Ticket((String)row.get("status"),number(row,"quantity"),number(row,"lot_size"),number(row,"legs"),
            number(row,"filled_units"),number(row,"filled_legs"),(BigDecimal)row.get("fill_value"),(BigDecimal)row.get("fees"));
        if(!matches(owner,ticket,fills))throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Saved ticket receipt evidence unavailable.");
    }
    private static int number(Map<String,Object> row,String key){
        return row.get(key) instanceof Number n?n.intValue():-1;
    }
    static boolean matches(long owner,Ticket t,List<Fill> fills){
        if(t==null||fills==null||t.status()==null||t.quantity()<1||t.lot()<1||t.quantity()%t.lot()!=0||
            t.legs()<1||t.legs()>10||t.quantity()/t.lot()<t.legs()||t.filledUnits()<0||t.filledUnits()>t.quantity()||
            t.filledLegs()<0||t.filledLegs()>t.legs()||fills.size()!=t.filledLegs()||
            !money(t.value())||!money(t.fees()))return false;
        boolean complete=t.filledUnits()==t.quantity()&&t.filledLegs()==t.legs();
        boolean empty=t.filledUnits()==0&&t.filledLegs()==0;
        boolean partial=t.filledUnits()>0&&t.filledUnits()<t.quantity()&&t.filledLegs()>0&&t.filledLegs()<t.legs();
        switch(t.status()){
            case "FILLED" -> {if(!complete)return false;}
            case "PENDING","TRIGGERED","REPLACED" -> {if(!empty)return false;}
            case "PART_FILLED" -> {if(!partial)return false;}
            case "CANCELLED","EXPIRED","OCO_CANCELLED","POLICY_CHANGED" -> {if(!empty&&!partial)return false;}
            default -> {return false;}
        }
        var seen=new HashSet<Integer>();
        long units=0;BigDecimal value=BigDecimal.ZERO,fees=BigDecimal.ZERO;
        int lots=t.quantity()/t.lot();
        for(var f:fills){
            if(f==null||f.owner()!=owner||f.leg()<0||f.leg()>=t.filledLegs()||!seen.add(f.leg())||
                !money(f.price())||f.price().signum()<=0||!money(f.fee()))return false;
            int expected=(lots/t.legs()+(f.leg()<lots%t.legs()?1:0))*t.lot();
            if(f.quantity()!=expected)return false;
            units+=f.quantity();value=value.add(f.price().multiply(BigDecimal.valueOf(f.quantity())));fees=fees.add(f.fee());
        }
        return units==t.filledUnits()&&value.compareTo(t.value())==0&&fees.compareTo(t.fees())==0;
    }
    private static boolean money(BigDecimal v){
        if(v==null||v.signum()<0)return false;
        try{return v.setScale(2,RoundingMode.UNNECESSARY).precision()<=19;}
        catch(ArithmeticException invalid){return false;}
    }
}
