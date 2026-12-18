import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Supervises this JVM's Spring context and verifies stage deltas after graceful shutdown. */
public final class SecurityAcceptanceRuntime {
    static String password,key;static Object context;static long started;
    static Path evidence;static SecurityAcceptanceDelta.Snapshot before;
    static final AtomicBoolean finished=new AtomicBoolean();
    static java.util.concurrent.ScheduledExecutorService monitor;
    static boolean authorized,failed;
    static SecurityAcceptanceCheckpointStore.Head head;
    static String session=UUID.randomUUID().toString();
    static byte[] checkpointKey(){return key.getBytes(StandardCharsets.UTF_8);}
    static Map<String,String> flatten(SecurityAcceptanceDelta.Snapshot snapshot){
        Map<String,String> values=new TreeMap<>(SecurityAcceptanceLiveReview.flatten(snapshot));
        snapshot.users().forEach(v->values.put("identity.users."+v,"1"));
        snapshot.owners().forEach(v->values.put("identity.owners."+v,"1"));
        snapshot.regular().forEach(v->values.put("identity.regular."+v,"1"));return values;
    }
    static void acceptStart(SecurityAcceptanceDelta.Snapshot current)throws Exception {
        byte[] k=checkpointKey();
        try {
            if(head==null){
                SecurityAcceptanceMigrationReview.main(new String[]{folder().toString()});
                var expected=SecurityAcceptanceMigrationReview.properties(SecurityAcceptanceMigrationReview.checked(folder(),SecurityAcceptanceMigrationReview.SESSION+"-after.properties","9B83E6347A091E1CAD9D975671730A98E44845AA86441971BB4632FDB1302792"));
                SecurityAcceptanceLiveReview.equal(expected,SecurityAcceptanceLiveReview.flatten(current));
            }else if(!SecurityAcceptanceCheckpointStore.load(folder(),head,k).snapshot().equals(flatten(current)))throw new SecurityException("Restart snapshot mismatch");
        }finally{Arrays.fill(k,(byte)0);}
    }
    static Connection connection()throws Exception{
        var db=DriverManager.getConnection(SecurityAcceptanceBaseline.URL,SecurityAcceptanceAccount.USER,password);
        SecurityAcceptanceAccount.identity(db);db.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);db.setReadOnly(true);db.setAutoCommit(false);return db;
    }
    static void key(Connection db)throws Exception{
        byte[] derived=java.security.MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
        var mac=javax.crypto.Mac.getInstance("HmacSHA256");mac.init(new javax.crypto.spec.SecretKeySpec(derived,"HmacSHA256"));
        String tag=HexFormat.of().formatHex(mac.doFinal("investsmart:security-epoch:v1".getBytes(StandardCharsets.UTF_8)));Arrays.fill(derived,(byte)0);
        try(var s=db.createStatement();var r=s.executeQuery("SELECT id,key_tag,completed_at FROM security_key_epoch")){if(!r.next()||r.getInt(1)!=1||!tag.equals(r.getString(2))||r.getTimestamp(3)==null||r.next())throw new IllegalStateException();}
    }
    static Path folder(){return Path.of(System.getenv("LOCALAPPDATA"),"InvestSmart-Security","Acceptance-Evidence").toAbsolutePath().normalize();}
    static void save(SecurityAcceptanceDelta.Snapshot snapshot,String label)throws Exception{
        Properties p=new Properties();snapshot.full().forEach((k,v)->p.setProperty("full."+k,v));
        snapshot.rows().forEach((t,rows)->rows.forEach((id,cols)->cols.forEach((col,value)->p.setProperty("row."+t+"."+id+"."+col,value))));
        try(var out=Files.newOutputStream(folder().resolve(evidence.getFileName()+"-"+label+".properties"),StandardOpenOption.CREATE_NEW)){p.store(out,"SEC03 fingerprints and lifecycle metadata; no plaintext account/credential contents");}
    }
    static void finish(){
        if(!finished.compareAndSet(false,true))return;
        try{
            if(monitor!=null)monitor.shutdownNow();
            if(context!=null)context.getClass().getMethod("close").invoke(context);
            if(!authorized||failed)throw new IllegalStateException("Startup or monitor failed");
            try(var db=connection()){
                key(db);var after=SecurityAcceptanceDelta.capture(db);db.rollback();
                save(after,"after");SecurityAcceptanceDelta.compare(before,after,started,System.currentTimeMillis());
                byte[] k=checkpointKey();
                try {
                    var c=new SecurityAcceptanceCheckpoint.Checkpoint(head==null?1:Math.addExact(head.sequence(),1),head==null?"0".repeat(64):head.digest(),session,started,System.currentTimeMillis(),flatten(after));
                    var next=SecurityAcceptanceCheckpointStore.prepare(folder(),head,c,k);
                    System.out.println("CHECKPOINT: "+next.sequence()+" "+next.digest());
                }finally{Arrays.fill(k,(byte)0);}
            }
            Files.writeString(evidence,"PASS: post-shutdown protected parity and authentication transitions verified\n",StandardOpenOption.CREATE_NEW);
            System.out.println("PASS: post-shutdown protected parity and authentication transitions verified");
        }catch(Exception failure){
            try{Files.writeString(evidence,"BLOCKED: shutdown parity/transition verification incomplete or failed\n",StandardOpenOption.CREATE_NEW);}catch(Exception ignored){}
            System.out.println("BLOCKED: shutdown parity/transition verification incomplete or failed");
        }
    }
    static void ready(DataInputStream input)throws Exception {
        if(input.read()!=1)throw new IllegalStateException("Parent readiness not acknowledged");
        authorized=true;
    }
    public static void main(String[] args){
        if(Arrays.equals(args,new String[]{"--lifecycle-self-test"})){
            try {
                evidence=Files.createTempFile("sec03-failed-start-", ".result");Files.delete(evidence);
                try { ready(new DataInputStream(new ByteArrayInputStream(new byte[0])));throw new AssertionError("EOF accepted"); }
                catch(IllegalStateException expected){}
                finish();
                if(!Files.readString(evidence).startsWith("BLOCKED:")||authorized)throw new AssertionError("Failed startup produced PASS");
                Files.delete(evidence);System.out.println("PASS: failed startup cannot produce shutdown PASS or checkpoint");return;
            }catch(Exception e){throw new IllegalStateException(e);}
        }
        String phase="INPUT";
        try{
            boolean run=Arrays.equals(args,new String[]{"--run"});
            if(!run&&!Arrays.equals(args,new String[]{"--preflight"}))throw new IllegalArgumentException();
            var input=new DataInputStream(System.in);password=SecurityAcceptanceAccount.frame(input);key=SecurityAcceptanceAccount.frame(input);
            String channel=SecurityAcceptanceAccount.frame(input),jwt=SecurityAcceptanceAccount.frame(input);
            String trusted=SecurityAcceptanceAccount.frame(input);
            if(!trusted.equals("GENESIS")){String[] h=trusted.split(" ");if(h.length!=2)throw new SecurityException();head=new SecurityAcceptanceCheckpointStore.Head(Long.parseLong(h[0]),h[1]);}
            if(!key.matches("[A-Za-z0-9_-]{43}")||!password.matches("[A-Za-z0-9_-]{43}")||!channel.matches("[A-Za-z0-9_-]{43}")||!jwt.matches("[A-Za-z0-9_-]{43}"))throw new IllegalArgumentException();
            phase="BASELINE";
            if(Files.isSymbolicLink(folder())||!Files.isDirectory(folder()))throw new IllegalStateException();
            List<Path> captures;try(var files=Files.list(folder())){captures=files.filter(p->p.getFileName().toString().matches("baseline-[a-f0-9]{32}\\.properties")).toList();}
            if(captures.size()!=1||Files.isSymbolicLink(captures.getFirst()))throw new IllegalStateException();
            Properties original=new Properties();try(var in=Files.newInputStream(captures.getFirst())){original.load(in);}
            Map<String,String> expected=new TreeMap<>();original.forEach((k,v)->{if(((String)k).startsWith(SecurityAcceptanceBaseline.STAGE+"."))expected.put((String)k,(String)v);});
            started=System.currentTimeMillis();evidence=folder().resolve("session-"+UUID.randomUUID()+".result");
            try(var db=connection()){
                phase="IDENTITY_KEY_PRIVILEGES";key(db);db.rollback();db.setReadOnly(false);db.setAutoCommit(true);SecurityAcceptanceAccount.verifyV2Denials(db);
                db.setReadOnly(true);db.setAutoCommit(false);
                phase="AUTHENTICATED_RESTART";
                phase="AUTHENTICATION_SNAPSHOT";before=SecurityAcceptanceDelta.capture(db);SecurityAcceptanceDelta.compare(before,before,started,System.currentTimeMillis());acceptStart(before);db.rollback();
            }
            save(before,"before");
            System.out.println("PASS: authenticated restart continuity, committed key/epoch, restricted privileges and authentication baseline");
            if(!run){authorized=true;finish();return;}
            phase="SPRING_CONFIGURATION";
            Map<String,String> properties=new HashMap<>(Map.of("SEC03_ACCEPTANCE_DB_USERNAME",SecurityAcceptanceAccount.USER,"SEC03_ACCEPTANCE_DB_PASSWORD",password,"SEC03_ACCEPTANCE_COMMITTED_KEY",key,"SEC03_ACCEPTANCE_JWT_SECRET",jwt,"sec03.guard.passed","true","sec03.proxy.token",channel,"spring.profiles.active","sec03-acceptance","spring.config.location","classpath:/application.properties,classpath:/application-sec03-acceptance.properties","logging.level.root","OFF","spring.main.banner-mode","off"));
            properties.forEach(System::setProperty);
            Runtime.getRuntime().addShutdownHook(new Thread(SecurityAcceptanceRuntime::finish));
            phase="SPRING_STARTUP";
            var spring=Class.forName("org.springframework.boot.SpringApplication");
            context=spring.getMethod("run",Class.class,String[].class).invoke(null,Class.forName("com.example.investsmart.InvestSmartApplication"),new String[0]);
            System.out.println("PASS: guarded acceptance backend started on loopback 18448");
            monitor=java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"acceptance-parity-monitor");t.setDaemon(true);return t;});
            monitor.scheduleWithFixedDelay(()->{
                if(finished.get())return;
                try(var db=connection()){
                    key(db);var current=SecurityAcceptanceDelta.capture(db);db.rollback();SecurityAcceptanceDelta.compare(before,current,started,System.currentTimeMillis());
                }catch(Exception failure){if(finished.get())return;failed=true;System.out.println("BLOCKED: runtime authentication/protected-data monitor");try{Files.writeString(evidence,"BLOCKED: runtime monitor failed\n",StandardOpenOption.CREATE_NEW);}catch(Exception ignored){}System.exit(1);}
            },30,30,java.util.concurrent.TimeUnit.SECONDS);
            // Parent owns this pipe. STOP byte or parent loss triggers graceful close and comparison.
            ready(input);
            if(input.read()!=0)throw new IllegalStateException("Graceful stop not requested");finish();
        }catch(Exception failure){
            failed=true;System.out.println("BLOCKED: guarded runtime phase="+phase);
            Throwable cause=failure;for(int i=0;i<10&&cause!=null;i++,cause=cause.getCause())System.out.println("BLOCKED: cause-class="+cause.getClass().getSimpleName());
            if(before!=null)finish();System.exit(1);
        }
    }
}
