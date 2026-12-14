package com.example.investsmart.investment;

import java.time.Instant;

public class IpoObservationOrderChecks {
    public static void main(String[] args) {
        Instant saved=Instant.parse("2026-11-05T12:00:00Z"), now=saved.plusSeconds(60);
        int count=0;
        check(true,true,false,saved,saved,now); count++;
        check(true,true,false,now,saved,now); count++;
        check(false,true,true,now,saved,now); count++;
        check(false,false,false,now,saved,now); count++;
        check(false,true,false,saved.minusNanos(1),saved,now); count++;
        check(false,true,false,now.plusNanos(1),saved,now); count++;
        check(false,true,false,null,saved,now); count++;
        check(true,true,false,saved,null,now); count++;
        check(false,true,false,null,null,now); count++;
        check(false,true,false,saved,saved,null); count++;
        System.out.println("IPO observation order: "+count+" checks passed");
    }
    private static void check(boolean expected,boolean available,boolean stale,Instant incoming,Instant saved,Instant now) {
        if(IpoObservationOrder.acceptable(available,stale,incoming,saved,now)!=expected) throw new AssertionError();
    }
}
