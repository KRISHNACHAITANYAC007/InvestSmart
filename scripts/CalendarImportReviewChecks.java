package com.example.investsmart.settlement;

import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Standalone JDK-only synthetic test; no database or provider connection. */
public final class CalendarImportReviewChecks {
    private static void check(boolean condition){if(!condition)throw new AssertionError("Calendar preflight check failed");}
    private static void rejects(Runnable action){try{action.run();throw new AssertionError("Expected preflight rejection");}catch(IllegalArgumentException expected){}}
    private static String[] args(Path path,String... extra){var args=new ArrayList<>(List.of("--file",path.toString(),"--exchange","NSE","--segment","EQUITY","--source","https://example.invalid/synthetic.csv"));args.addAll(List.of(extra));return args.toArray(String[]::new);}
    private static void readRejects(Map<String,String> options){try{CalendarImportReview.read(options);throw new AssertionError("Expected reviewed-byte rejection");}catch(IllegalArgumentException expected){}catch(java.io.IOException unexpected){throw new AssertionError(unexpected);}}
    public static void main(String[] unused)throws Exception{
        Path file=Files.createTempFile("synthetic-calendar-",".csv");
        try{
            byte[] original="date,trading_open,settlement_open,note\n2000-01-01,false,false,synthetic only\n2000-01-02,true,true,synthetic only\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
            Files.write(file,original);
            String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(original));
            rejects(()->CalendarImportReview.options(args(file,"--reviewed","--reason","Synthetic test only")));
            rejects(()->CalendarImportReview.options(args(file,"--validate","--sha256","bad")));
            rejects(()->CalendarImportReview.options(args(file,"--validate","--reviewed")));
            rejects(()->CalendarImportReview.options(args(file,"--validate","--sha256",hash,"--sha256",hash)));
            check(CalendarImportReview.read(CalendarImportReview.options(args(file,"--validate"))).checksum().equals(hash));
            check(CalendarImportReview.read(CalendarImportReview.options(args(file,"--validate","--sha256",hash.toUpperCase(Locale.ROOT)))).checksum().equals(hash));
            var reviewed=CalendarImportReview.options(args(file,"--reviewed","--reason","Synthetic test only","--sha256",hash));
            check(CalendarImportReview.read(reviewed).days().size()==2);
            Files.writeString(file,new String(original,java.nio.charset.StandardCharsets.UTF_8).replace("\n","\r\n"));
            readRejects(reviewed);
            Files.writeString(file,new String(original,java.nio.charset.StandardCharsets.UTF_8).replace("false,false","true,false"));
            readRejects(reviewed);
            var missing=new LinkedHashMap<>(reviewed);missing.remove("--sha256");readRejects(missing);
            System.out.println("PASS: 10 synthetic offline calendar preflight checks");
        }finally{Files.deleteIfExists(file);}
    }
}
