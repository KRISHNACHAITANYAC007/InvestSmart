package com.example.investsmart.investment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Reconcile already saved SIP progression without inventing recurrence dates. */
final class SipProgressPolicy {
    private SipProgressPolicy(){}
    record Step(LocalDate due,LocalDate nextDue,String status,String scheme,BigDecimal amount){}
    static boolean current(String scheme,BigDecimal amount,boolean active,LocalDate due,Step latest){
        if(active!=(due!=null))return false;
        if(latest==null)return true;
        if(!Objects.equals(scheme,latest.scheme())||!same(amount,latest.amount())||!valid(latest))return false;
        return switch(latest.status()){
            case "PENDING"->active&&Objects.equals(due,latest.due());
            case "POSTED"->active==(latest.nextDue()!=null)&&Objects.equals(due,latest.nextDue());
            default->false;
        };
    }
    static boolean follows(Step previous,Step next){
        return valid(previous)&&valid(next)&&"POSTED".equals(previous.status())&&
            Objects.equals(previous.nextDue(),next.due())&&Objects.equals(previous.scheme(),next.scheme())&&
            same(previous.amount(),next.amount());
    }
    private static boolean same(BigDecimal a,BigDecimal b){return a!=null&&b!=null&&a.signum()>0&&a.compareTo(b)==0;}
    private static boolean valid(Step s){
        return s!=null&&s.due()!=null&&(s.nextDue()==null||s.nextDue().isAfter(s.due()))&&
            s.scheme()!=null&&s.amount()!=null&&s.amount().signum()>0&&
            ("PENDING".equals(s.status())||"POSTED".equals(s.status())||"CANCELLED".equals(s.status()));
    }
}
