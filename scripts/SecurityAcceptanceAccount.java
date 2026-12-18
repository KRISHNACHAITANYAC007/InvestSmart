import java.sql.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Explicit stage-only account provisioning. Never accepts a configurable JDBC URL. */
public final class SecurityAcceptanceAccount {
    static final String USER="sec03_acceptance";
    static final Set<String> AUTH=Set.of("admin_credentials","auth_actions","auth_sessions","passkey_challenges","passkey_credentials","trusted_device_locks");
    static List<String> grants(){
        List<String> sql=new ArrayList<>();String account="'"+USER+"'@'%'";
        sql.add("GRANT SELECT, LOCK TABLES ON investsmart_original_rekey_stage.* TO "+account);
        for(String table:new TreeSet<>(AUTH))sql.add("GRANT INSERT, UPDATE, DELETE ON investsmart_original_rekey_stage."+table+" TO "+account);
        for(String table:List.of("security_events","admin_audit"))sql.add("GRANT INSERT ON investsmart_original_rekey_stage."+table+" TO "+account);
        sql.add("GRANT INSERT, UPDATE (occurrences,last_at,seen,status) ON investsmart_original_rekey_stage.security_alerts TO "+account);
        return sql;
    }
    static List<String> grantsV2(){
        String target=" TO 'sec03_acceptance'@'%'",schema=" ON investsmart_original_rekey_stage.";
        List<String> sql=new ArrayList<>();sql.add("GRANT SELECT, LOCK TABLES ON investsmart_original_rekey_stage.*"+target);
        Map<String,String> updates=new TreeMap<>(Map.of(
            "admin_credentials","secret_cipher,last_step,recovery_hashes",
            "auth_actions","used,payload",
            "auth_sessions","factor_completed,last_activity_at,revoked,reauth_at",
            "passkey_challenges","used,request_cipher",
            "passkey_credentials","signature_count,last_used_at",
            "phone_actions","used,payload",
            "phone_credentials","signature_count,last_used_at,last_step",
            "security_alerts","occurrences,last_at,seen,status"));
        for(var e:updates.entrySet()){
            String permissions=e.getKey().equals("phone_credentials")?"UPDATE (":"INSERT, UPDATE (";
            sql.add("GRANT "+permissions+e.getValue()+")"+schema+e.getKey()+target);
        }
        for(String table:List.of("trusted_device_locks","phone_sessions"))sql.add("GRANT INSERT, DELETE"+schema+table+target);
        for(String table:List.of("security_events","admin_audit"))sql.add("GRANT INSERT"+schema+table+target);
        return sql;
    }
    static String frame(DataInputStream input)throws Exception{
        int n=input.readInt();if(n<1||n>4096)throw new IllegalArgumentException();byte[] b=input.readNBytes(n);if(b.length!=n)throw new EOFException();
        try{return new String(b,StandardCharsets.UTF_8);}finally{Arrays.fill(b,(byte)0);}
    }
    public static void main(String[] args){
        try{
            if(Arrays.equals(args,new String[]{"--print-grants-v2"})){for(String grant:grantsV2())System.out.println(grant);return;}
            if(Arrays.equals(args,new String[]{"--self-test"})){
                if(grants().size()!=10||grants().stream().anyMatch(s->s.contains("3306")||s.contains("ALL PRIVILEGES")||s.contains("GRANT OPTION")))throw new IllegalStateException();
                if(grantsV2().size()!=13||grantsV2().stream().anyMatch(s->s.contains("users")||s.contains("mail_")||s.contains("GRANT OPTION")))throw new IllegalStateException();
                System.out.println("PASS: fixed stage-only v1/v2 privilege plans; no financial DML grants");return;
            }
            if(Arrays.equals(args,new String[]{"--transport-self-test"})){
                var input=new DataInputStream(System.in);
                if(!"synthetic-root".equals(frame(input))||!"a".repeat(43).equals(frame(input))||input.read()!=-1)throw new IllegalStateException();
                System.out.println("PASS: synthetic private pipe transport verified; no database connection");return;
            }
            if(Arrays.equals(args,new String[]{"--apply-policy-v2"})){
                var input=new DataInputStream(System.in);String root=frame(input),password=frame(input);
                if(input.read()!=-1||!password.matches("[A-Za-z0-9_-]{43}"))throw new IllegalArgumentException();
                // Prove custody still authenticates before touching grants. No credential replacement.
                try(var runtime=DriverManager.getConnection(SecurityAcceptanceBaseline.URL,USER,password)){identity(runtime);}
                try(var db=DriverManager.getConnection(SecurityAcceptanceBaseline.URL,"root",root)){
                    try(var s=db.createStatement();var rs=s.executeQuery("SELECT @@server_uuid,VERSION(),DATABASE(),@@event_scheduler")){
                        if(!rs.next()||!SecurityAcceptanceBaseline.UUID.equals(rs.getString(1))||!"9.7.2".equals(rs.getString(2))||!SecurityAcceptanceBaseline.STAGE.equals(rs.getString(3))||!"OFF".equals(rs.getString(4)))throw new IllegalStateException();
                    }
                    try(var s=db.createStatement()){
                        s.execute("REVOKE ALL PRIVILEGES, GRANT OPTION FROM 'sec03_acceptance'@'%'");
                        for(String grant:grantsV2())s.execute(grant);
                    }
                }
                try(var db=DriverManager.getConnection(SecurityAcceptanceBaseline.URL,USER,password)){identity(db);verifyV2Denials(db);}
                System.out.println("PASS: approved v2 grants applied to existing stage account; credential unchanged; negative privilege checks passed");return;
            }
            boolean v2=Arrays.equals(args,new String[]{"--verify-v2"});
            if(v2||Arrays.equals(args,new String[]{"--verify"})){
                var input=new DataInputStream(System.in);String password=frame(input),key=frame(input);
                if(input.read()!=-1||!password.matches("[A-Za-z0-9_-]{43}")||!key.matches("[A-Za-z0-9_-]{43}"))throw new IllegalArgumentException();
                try(Connection db=DriverManager.getConnection(SecurityAcceptanceBaseline.URL,USER,password)){
                    identity(db);
                    byte[] derived=java.security.MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
                    var mac=javax.crypto.Mac.getInstance("HmacSHA256");mac.init(new javax.crypto.spec.SecretKeySpec(derived,"HmacSHA256"));
                    String expected=HexFormat.of().formatHex(mac.doFinal("investsmart:security-epoch:v1".getBytes(StandardCharsets.UTF_8)));Arrays.fill(derived,(byte)0);
                    try(var s=db.createStatement();var rs=s.executeQuery("SELECT id,key_tag,completed_at FROM security_key_epoch")){
                        if(!rs.next()||rs.getInt(1)!=1||!expected.equals(rs.getString(2))||rs.getTimestamp(3)==null||rs.next())throw new IllegalStateException();
                    }
                    try(var s=db.createStatement();var rs=s.executeQuery("SHOW GRANTS")){
                        while(rs.next()){
                            String grant=rs.getString(1);
                            if(grant.contains("WITH GRANT OPTION")||grant.contains("ALL PRIVILEGES")||(!grant.startsWith("GRANT USAGE ON *.*")&&!grant.contains(" ON `investsmart_original_rekey_stage`.")))throw new IllegalStateException();
                        }
                    }
                    var tables=new ArrayList<String>();
                    try(var s=db.createStatement();var rs=s.executeQuery("SHOW TABLES")){while(rs.next())tables.add(rs.getString(1));}
                    if(tables.size()!=78)throw new IllegalStateException();
                    for(String table:tables)if(v2?!Set.of("trusted_device_locks","phone_sessions").contains(table):!AUTH.contains(table))denied(db,"DELETE FROM "+SecurityAcceptanceBaseline.id(table)+" WHERE 1=0");
                    denied(db,"UPDATE users SET virtual_balance=virtual_balance WHERE 1=0");
                    denied(db,"SELECT * FROM investsmart_original_rekey_reference.users WHERE 1=0");
                    if(v2)verifyV2Denials(db);
                }
                System.out.println("PASS: restricted account identity, committed DPAPI key/epoch, no protected DELETE/balance UPDATE/reference access verified");return;
            }
            if(args.length!=0)throw new IllegalArgumentException();
            var input=new DataInputStream(System.in);String root=frame(input),password=frame(input);
            if(input.read()!=-1||!password.matches("[A-Za-z0-9_-]{43}"))throw new IllegalArgumentException();
            try(Connection db=DriverManager.getConnection(SecurityAcceptanceBaseline.URL,"root",root)){
                try(var s=db.createStatement();var rs=s.executeQuery("SELECT @@server_uuid,VERSION(),DATABASE(),@@event_scheduler")){
                    if(!rs.next()||!SecurityAcceptanceBaseline.UUID.equals(rs.getString(1))||!"9.7.2".equals(rs.getString(2))||!SecurityAcceptanceBaseline.STAGE.equals(rs.getString(3))||!"OFF".equals(rs.getString(4)))throw new IllegalStateException();
                }
                // CREATE USER fails if already present; never replace a user's credentials or grants.
                try(var s=db.createStatement()){
                    s.execute("CREATE USER '"+USER+"'@'%' IDENTIFIED BY '"+password+"'");
                    for(String grant:grants())s.execute(grant);
                }
            }
            try(Connection db=DriverManager.getConnection(SecurityAcceptanceBaseline.URL,USER,password)){
                for(String table:java.nio.file.Files.readAllLines(java.nio.file.Path.of("scripts/sec03-protected-tables.txt"),StandardCharsets.UTF_8)){
                    table=table.replace("\uFEFF","").trim();if(table.isEmpty())continue;
                    denied(db,"DELETE FROM "+SecurityAcceptanceBaseline.id(table)+" WHERE 1=0");
                }
                denied(db,"UPDATE users SET virtual_balance=virtual_balance WHERE 1=0");
                denied(db,"SELECT * FROM investsmart_original_rekey_reference.users WHERE 1=0");
                // LOCK TABLES privilege permits locking reads without granting financial UPDATE.
                db.setAutoCommit(false);try(var s=db.createStatement();var rs=s.executeQuery("SELECT id FROM security_mutex WHERE id=1 FOR UPDATE")){if(!rs.next())throw new IllegalStateException();}db.rollback();
            }
            System.out.println("PASS: stage account provisioned; protected DELETE, balance UPDATE and reference access denied; mutex lock verified");
        }catch(Exception failure){System.err.println("BLOCKED: stage-account provisioning or privilege verification failed; inspect sanitized status only. Partial account may remain; never retry by replacing it.");System.exit(1);}
    }
    static void identity(Connection db)throws Exception{
        try(var s=db.createStatement();var rs=s.executeQuery("SELECT @@server_uuid,VERSION(),DATABASE(),@@event_scheduler,CURRENT_USER()")){
            if(!rs.next()||!SecurityAcceptanceBaseline.UUID.equals(rs.getString(1))||!"9.7.2".equals(rs.getString(2))||!SecurityAcceptanceBaseline.STAGE.equals(rs.getString(3))||!"OFF".equals(rs.getString(4))||!"sec03_acceptance@%".equals(rs.getString(5)))throw new IllegalStateException();
        }
    }
    static void verifyV2Denials(Connection db)throws Exception{
        Set<String> mutable=new HashSet<>(AUTH);mutable.addAll(Set.of("phone_actions","phone_credentials","phone_sessions","security_alerts","security_events","admin_audit"));
        Map<String,String> firstColumns=new TreeMap<>();
        try(var s=db.createStatement();var r=s.executeQuery("SELECT TABLE_NAME,COLUMN_NAME FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='investsmart_original_rekey_stage' AND ORDINAL_POSITION=1")){while(r.next())firstColumns.put(r.getString(1),r.getString(2));}
        if(firstColumns.size()!=78)throw new IllegalStateException();
        for(var e:firstColumns.entrySet())if(!mutable.contains(e.getKey())){
            String table=SecurityAcceptanceBaseline.id(e.getKey()),column=SecurityAcceptanceBaseline.id(e.getValue());
            denied(db,"DELETE FROM "+table+" WHERE 1=0");denied(db,"UPDATE "+table+" SET "+column+"="+column+" WHERE 1=0");
        }
        for(String table:List.of("users","phone_credentials","passkey_credentials","admin_credentials","security_events","admin_audit","mail_outbox"))denied(db,"DELETE FROM "+table+" WHERE 1=0");
        denied(db,"UPDATE users SET virtual_balance=virtual_balance WHERE 1=0");
        denied(db,"UPDATE phone_credentials SET secret_cipher=secret_cipher WHERE 1=0");
        denied(db,"UPDATE phone_credentials SET recovery_hashes=recovery_hashes WHERE 1=0");
        denied(db,"UPDATE passkey_credentials SET public_key_cose=public_key_cose WHERE 1=0");
        denied(db,"SELECT * FROM investsmart_original_rekey_reference.users WHERE 1=0");
    }
    static void denied(Connection db,String sql)throws Exception{
        try(var s=db.createStatement()){s.execute(sql);}catch(SQLException e){if(Set.of(1142,1143,1044).contains(e.getErrorCode()))return;throw e;}
        throw new IllegalStateException("Unexpected privilege");
    }
}
