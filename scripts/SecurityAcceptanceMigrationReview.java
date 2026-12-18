import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.io.*;

/** Offline review only: never connects to MySQL or authorizes startup. */
public final class SecurityAcceptanceMigrationReview {
    static final String STAGE="investsmart_original_rekey_stage.";
    static final Set<String> AUTH=Set.of("admin_credentials","auth_actions","auth_sessions","passkey_challenges","passkey_credentials","trusted_device_locks","phone_actions","phone_credentials","phone_sessions","security_events","admin_audit","security_alerts");
    static final String BASE="baseline-e6806cf2477c4535a0862d9373aace2f.properties";
    static final String SESSION="session-5f46e6c1-5ced-40d1-8713-ec2ef067f836.result";
    static void require(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    static byte[] checked(Path dir,String name,String hash)throws Exception{
        Path p=dir.resolve(name);require(Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS),"Missing or linked evidence: "+name);
        byte[] b=Files.readAllBytes(p);require(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b)).equalsIgnoreCase(hash),"Fingerprint mismatch: "+name);return b;
    }
    static Map<String,String> properties(byte[] bytes)throws Exception{
        Properties p=new Properties(){@Override public synchronized Object put(Object k,Object v){require(!containsKey(k),"Duplicate property");return super.put(k,v);}};
        p.load(new ByteArrayInputStream(bytes));Map<String,String> out=new TreeMap<>();p.forEach((k,v)->out.put((String)k,(String)v));return out;
    }
    static Map<String,String> full(Map<String,String> p){Map<String,String> out=new TreeMap<>();p.forEach((k,v)->{if(k.startsWith("full."))out.put(k.substring(5),v);});return out;}
    static String table(String k){require(k.startsWith(STAGE)&&k.lastIndexOf('.')>STAGE.length(),"Unexpected fingerprint key");return k.substring(STAGE.length(),k.lastIndexOf('.'));}
    static void review(Map<String,String> original,Map<String,String> before,Map<String,String> after){
        Map<String,String> base=new TreeMap<>();original.forEach((k,v)->{if(k.startsWith(STAGE))base.put(k,v);});
        var a=full(before);var b=full(after);
        require(base.size()==156&&base.keySet().equals(a.keySet())&&a.keySet().equals(b.keySet()),"Incomplete or changed table inventory");
        for(String k:base.keySet()){
            String t=table(k);require(k.endsWith(".rows")||k.endsWith(".ddl"),"Unknown fingerprint type");
            if(!AUTH.contains(t)||k.endsWith(".rows"))require(base.get(k).equals(a.get(k)),"Original-to-before mismatch: "+k);
            if(!AUTH.contains(t)||k.endsWith(".ddl"))require(a.get(k).equals(b.get(k)),"Protected or normalized schema mismatch: "+k);
        }
    }
    static void test(){Map<String,String> base=new TreeMap<>(),a=new TreeMap<>(),b=new TreeMap<>();for(int i=0;i<78;i++){String t=i==0?"auth_sessions":"table"+i;for(String suffix:List.of(".rows",".ddl")){String k=STAGE+t+suffix;base.put(k,"x");a.put("full."+k,"x");b.put("full."+k,"x");}}String auth="full."+STAGE+"auth_sessions.rows";b.put(auth,"changed");review(base,a,b);int n=1;for(String k:List.of("full."+STAGE+"table1.rows","full."+STAGE+"auth_sessions.ddl")){String old=b.put(k,"bad");boolean blocked=false;try{review(base,a,b);}catch(IllegalStateException e){blocked=true;}require(blocked,"Negative test failed");b.put(k,old);n++;}b.remove(auth);boolean blocked=false;try{review(base,a,b);}catch(IllegalStateException e){blocked=true;}require(blocked,"Missing key accepted");System.out.println("PASS: "+(n+1)+" offline review synthetic checks");}
    public static void main(String[] args)throws Exception{
        if(Arrays.equals(args,new String[]{"--self-test"})){test();return;}
        require(args.length==1,"Provide evidence directory");Path dir=Path.of(args[0]);require(Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS),"Invalid evidence directory");
        var original=properties(checked(dir,BASE,"2867EEA83E116CD6B6207A6058B7BFD3C0156C7AC71F7DBAFFAA5D3CB99B56AB"));
        var result=checked(dir,SESSION,"C8E5BD47EEF7CD448D0FD4A6F2347181E83DD4EF00A220EE76135A9187593B58");
        require(new String(result,java.nio.charset.StandardCharsets.UTF_8).strip().equals("PASS: post-shutdown protected parity and authentication transitions verified"),"Unexpected session result");
        var before=properties(checked(dir,SESSION+"-before.properties","87A3A1B6E04548CDFEA1114110E570F67845F02E6FB12CBCB440AA1363BCE398"));
        var after=properties(checked(dir,SESSION+"-after.properties","9B83E6347A091E1CAD9D975671730A98E44845AA86441971BB4632FDB1302792"));
        review(original,before,after);System.out.println("PASS: pinned evidence hashes, original-to-before row fingerprints, protected and normalized schema continuity");System.out.println("REVIEW ONLY: unsigned history, identity sets, live database equality and authenticated restart remain unresolved; startup not authorized.");
    }
}
