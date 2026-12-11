package com.example.investsmart.settlement;

import java.nio.file.Path;
import java.util.*;

/** Offline CLI preflight. Never accesses the database or activates a calendar. */
final class CalendarImportReview {
    private CalendarImportReview(){}
    static Map<String,String> options(String[] args){
        Set<String> valued=Set.of("--file","--exchange","--segment","--source","--reason","--sha256");Map<String,String> out=new LinkedHashMap<>();
        for(int i=0;i<args.length;i++){
            String key=args[i];if(out.containsKey(key))throw new IllegalArgumentException("Duplicate calendar option.");
            if(Set.of("--validate","--reviewed").contains(key))out.put(key,"true");
            else if(valued.contains(key)&&i+1<args.length&&!args[i+1].startsWith("--"))out.put(key,args[++i]);
            else throw new IllegalArgumentException("Use --file PATH --exchange NSE|BSE|MCX --segment SEGMENT --source HTTPS_URL and either --validate [--sha256 HASH] or --reviewed --sha256 HASH --reason TEXT.");
        }
        for(String key:Set.of("--file","--exchange","--segment","--source"))if(!out.containsKey(key))throw new IllegalArgumentException("Calendar option required: "+key);
        if(out.containsKey("--validate")==out.containsKey("--reviewed"))throw new IllegalArgumentException("Choose exactly one of --validate or --reviewed.");
        if(out.containsKey("--reviewed")&&!out.containsKey("--reason"))throw new IllegalArgumentException("Calendar review reason is required.");
        if(out.containsKey("--reviewed")&&!out.containsKey("--sha256"))throw new IllegalArgumentException("The independently reviewed CSV SHA-256 is required before import.");
        if(out.containsKey("--sha256")&&!out.get("--sha256").matches("[a-fA-F0-9]{64}"))throw new IllegalArgumentException("Expected a 64-digit hexadecimal SHA-256.");
        return out;
    }
    static ReviewedCalendar read(Map<String,String> options)throws java.io.IOException{
        ReviewedCalendar calendar=ReviewedCalendar.read(Path.of(options.get("--file")),options.get("--exchange"),options.get("--segment"),options.get("--source"));
        String expected=options.get("--sha256");
        if(options.containsKey("--reviewed")&&expected==null)throw new IllegalArgumentException("The independently reviewed CSV SHA-256 is required before import.");
        if(expected!=null&&!calendar.checksum().equalsIgnoreCase(expected))throw new IllegalArgumentException("Calendar bytes do not match the independently reviewed SHA-256. Review the file again; no database changed.");
        return calendar;
    }
}
