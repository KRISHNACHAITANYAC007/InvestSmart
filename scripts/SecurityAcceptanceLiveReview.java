import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.io.*;

/** Read-only review; never authorizes startup or writes a checkpoint. */
public final class SecurityAcceptanceLiveReview {
    static Map<String,String> flatten(SecurityAcceptanceDelta.Snapshot s){
        Map<String,String> p=new TreeMap<>();s.full().forEach((k,v)->p.put("full."+k,v));
        s.rows().forEach((t,rows)->rows.forEach((id,cols)->cols.forEach((c,v)->p.put("row."+t+"."+id+"."+c,v))));return p;
    }
    static void equal(Map<String,String> expected,Map<String,String> actual){
        if(!expected.equals(actual))throw new IllegalStateException("Live snapshot differs from pinned final evidence");
    }
    static void test(){var a=Map.of("full.users.rows","x","row.auth_sessions.id.revoked","y");equal(a,new TreeMap<>(a));int n=1;for(var b:List.of(Map.of("full.users.rows","z","row.auth_sessions.id.revoked","y"),Map.of("full.users.rows","x"),Map.of("full.users.rows","x","row.auth_sessions.id.revoked","z"))){boolean rejected=false;try{equal(a,b);}catch(IllegalStateException e){rejected=true;}if(!rejected)throw new AssertionError();n++;}System.out.println("PASS: "+n+" exact snapshot checks");}
    public static void main(String[] args)throws Exception{
        if(Arrays.equals(args,new String[]{"--self-test"})){test();return;}
        if(args.length!=0)throw new IllegalArgumentException();
        Path dir=SecurityAcceptanceRuntime.folder();SecurityAcceptanceMigrationReview.main(new String[]{dir.toString()});
        var expected=SecurityAcceptanceMigrationReview.properties(SecurityAcceptanceMigrationReview.checked(dir,SecurityAcceptanceMigrationReview.SESSION+"-after.properties","9B83E6347A091E1CAD9D975671730A98E44845AA86441971BB4632FDB1302792"));
        var input=new DataInputStream(System.in);SecurityAcceptanceRuntime.password=SecurityAcceptanceAccount.frame(input);SecurityAcceptanceRuntime.key=SecurityAcceptanceAccount.frame(input);
        try(var db=SecurityAcceptanceRuntime.connection()){
            SecurityAcceptanceRuntime.key(db);var current=SecurityAcceptanceDelta.capture(db);equal(expected,flatten(current));db.rollback();
            System.out.println("PASS: live stage matches every pinned final snapshot property; committed key epoch verified");
        }finally{SecurityAcceptanceRuntime.password=null;SecurityAcceptanceRuntime.key=null;}
        System.out.println("REVIEW ONLY: identity-table fingerprints match; historical identity sets were not serialized. No startup authorization or checkpoint created.");
    }
}
