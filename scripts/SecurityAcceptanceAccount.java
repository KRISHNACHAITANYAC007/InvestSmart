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
    static String frame(DataInputStream input)throws Exception{
        int n=input.readInt();if(n<1||n>4096)throw new IllegalArgumentException();byte[] b=input.readNBytes(n);if(b.length!=n)throw new EOFException();
        try{return new String(b,StandardCharsets.UTF_8);}finally{Arrays.fill(b,(byte)0);}
    }
    public static void main(String[] args){
        try{
            if(Arrays.equals(args,new String[]{"--self-test"})){
                if(grants().size()!=10||grants().stream().anyMatch(s->s.contains("3306")||s.contains("ALL PRIVILEGES")||s.contains("GRANT OPTION")))throw new IllegalStateException();
                System.out.println("PASS: fixed stage-only privilege plan; no financial DML grants");return;
            }
            if(Arrays.equals(args,new String[]{"--transport-self-test"})){
                var input=new DataInputStream(System.in);
                if(!"synthetic-root".equals(frame(input))||!"a".repeat(43).equals(frame(input))||input.read()!=-1)throw new IllegalStateException();
                System.out.println("PASS: synthetic private pipe transport verified; no database connection");return;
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
    static void denied(Connection db,String sql)throws Exception{
        try(var s=db.createStatement()){s.execute(sql);}catch(SQLException e){if(Set.of(1142,1143,1044).contains(e.getErrorCode()))return;throw e;}
        throw new IllegalStateException("Unexpected privilege");
    }
}
