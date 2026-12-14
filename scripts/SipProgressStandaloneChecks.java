package com.example.investsmart.investment;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SipProgressStandaloneChecks {
    static int count;
    static void check(boolean value){if(!value)throw new AssertionError("check "+(count+1));count++;}
    static SipProgressPolicy.Step step(LocalDate due,LocalDate next,String status,String amount){
        return new SipProgressPolicy.Step(due,next,status,"synthetic-1",new BigDecimal(amount));
    }
    public static void main(String[] args){
        var d=LocalDate.of(2026,12,14);var next=d.plusDays(30);var amount=new BigDecimal("100.00");
        var pending=step(d,next,"PENDING","100");
        var posted=step(d,next,"POSTED","100");
        var finalPost=step(next,null,"POSTED","100");
        var successor=step(next,next.plusDays(30),"PENDING","100");
        check(SipProgressPolicy.current("synthetic-1",amount,true,d,pending));
        check(!SipProgressPolicy.current("synthetic-1",amount,true,next,pending));
        check(SipProgressPolicy.current("synthetic-1",amount,true,next,posted));
        check(!SipProgressPolicy.current("synthetic-1",amount,true,next.plusDays(1),posted));
        check(!SipProgressPolicy.current("synthetic-1",new BigDecimal("101"),true,next,posted));
        check(!SipProgressPolicy.current("wrong",amount,true,next,posted));
        check(!SipProgressPolicy.current("synthetic-1",amount,false,null,posted));
        check(SipProgressPolicy.current("synthetic-1",amount,false,null,finalPost));
        check(!SipProgressPolicy.current("synthetic-1",amount,true,next,finalPost));
        check(!SipProgressPolicy.current("synthetic-1",amount,false,null,step(d,next,"CANCELLED","100")));
        check(SipProgressPolicy.current("synthetic-1",amount,true,d,null));
        check(!SipProgressPolicy.current("synthetic-1",amount,false,d,null));
        check(SipProgressPolicy.follows(posted,successor));
        check(SipProgressPolicy.follows(posted,finalPost));
        check(SipProgressPolicy.follows(posted,step(next,null,"CANCELLED","100")));
        check(!SipProgressPolicy.follows(pending,successor));
        check(!SipProgressPolicy.follows(posted,step(next.plusDays(1),null,"POSTED","100")));
        check(!SipProgressPolicy.follows(posted,step(next,null,"POSTED","101")));
        check(!SipProgressPolicy.follows(finalPost,successor));
        check(!SipProgressPolicy.follows(step(d,d,"POSTED","100"),successor));
        System.out.println("SipProgressStandaloneChecks: "+count+"/"+count+" PASS");
    }
}
