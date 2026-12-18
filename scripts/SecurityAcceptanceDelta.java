import java.sql.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

/** In-memory transition validator. Evidence contains fingerprints and safe lifecycle metadata only. */
public final class SecurityAcceptanceDelta {
    record Snapshot(Map<String,String> full,Map<String,Map<String,Map<String,String>>> rows,Set<String> users,Set<String> owners,Set<String> regular){}
    static final Map<String,String> PK=Map.ofEntries(Map.entry("admin_credentials","user_id"),Map.entry("auth_actions","token_hash"),Map.entry("auth_sessions","id"),Map.entry("passkey_challenges","challenge_hash"),Map.entry("passkey_credentials","credential_hash"),Map.entry("trusted_device_locks","session_id"),Map.entry("phone_actions","token_hash"),Map.entry("phone_credentials","user_id"),Map.entry("phone_sessions","id_hash"),Map.entry("security_events","id"),Map.entry("admin_audit","id"),Map.entry("security_alerts","id"));
    static final Map<String,Set<String>> MUTABLE=Map.ofEntries(
        Map.entry("admin_credentials",Set.of("secret_cipher","last_step","recovery_hashes")),Map.entry("auth_actions",Set.of("used","payload")),
        Map.entry("auth_sessions",Set.of("factor_completed","last_activity_at","revoked","reauth_at")),Map.entry("passkey_challenges",Set.of("used","request_cipher")),
        Map.entry("passkey_credentials",Set.of("signature_count","last_used_at")),Map.entry("phone_actions",Set.of("used","payload")),
        Map.entry("phone_credentials",Set.of("signature_count","last_used_at","last_step")),Map.entry("security_alerts",Set.of("occurrences","last_at","seen","status")));
    static final Set<String> HISTORY=Set.of("security_events","admin_audit");
    static final Set<String> REMOVABLE=Set.of("trusted_device_locks","phone_sessions");
    static final Set<String> NUM=Set.of("signature_count","last_step","occurrences");
    static final Set<String> TIME=Set.of("created_at","expires_at","last_activity_at","reauth_at","last_used_at","occurred_at","first_at","last_at","locked_at");
    static final Set<String> TEXT=Set.of("purpose","status","severity","event_type","action_name");
    static final Set<String> BOOL=Set.of("used","revoked","factor_completed","seen");
    static String fp(byte[] b)throws Exception{return SecurityAcceptanceBaseline.hash(b==null?new byte[]{0}:concat(b));}
    static byte[] concat(byte[] b){byte[] x=new byte[b.length+1];x[0]=1;System.arraycopy(b,0,x,1,b.length);return x;}
    static String fp(String s)throws Exception{return fp(s==null?null:s.getBytes(StandardCharsets.UTF_8));}
    static Snapshot capture(Connection db)throws Exception{
        var full=SecurityAcceptanceBaseline.collect(db,SecurityAcceptanceBaseline.STAGE,78);
        Set<String> users=new HashSet<>(),owners=new HashSet<>(),regular=new HashSet<>();
        try(var s=db.createStatement();var r=s.executeQuery("SELECT id,role FROM users")){while(r.next()){String key=fp(r.getBytes(1));users.add(key);if("USER".equals(r.getString(2)))regular.add(key);}}
        try(var s=db.createStatement();var r=s.executeQuery("SELECT user_id FROM owner_admin")){while(r.next())owners.add(fp(r.getBytes(1)));}
        Map<String,Map<String,Map<String,String>>> tables=new TreeMap<>();
        for(String table:PK.keySet()){
            try(var s=db.createStatement();var r=s.executeQuery("SHOW CREATE TABLE "+SecurityAcceptanceBaseline.id(table))){require(r.next());full.put(SecurityAcceptanceBaseline.STAGE+"."+table+".ddl",SecurityAcceptanceBaseline.hash(r.getString(2).replaceAll(" AUTO_INCREMENT=\\d+", "").getBytes(StandardCharsets.UTF_8)));}
            Map<String,Map<String,String>> rows=new TreeMap<>();
            try(var s=db.createStatement();var r=s.executeQuery("SELECT * FROM "+SecurityAcceptanceBaseline.id(table))){
                var meta=r.getMetaData();while(r.next()){
                    Map<String,String> fields=new TreeMap<>();
                    for(int i=1;i<=meta.getColumnCount();i++){
                        String col=meta.getColumnName(i);fields.put(col,fp(r.getBytes(i)));
                        if(NUM.contains(col)){long n=r.getLong(i);fields.put("n:"+col,r.wasNull()?"-1":Long.toString(n));}
                        if(TIME.contains(col)){var time=r.getTimestamp(i);fields.put("n:"+col,time==null?"-1":Long.toString(time.getTime()));}
                        if(TEXT.contains(col))fields.put("v:"+col,Objects.toString(r.getString(i),""));
                        if(BOOL.contains(col))fields.put("b:"+col,Boolean.toString(r.getBoolean(i)));
                        if(col.equals("recovery_hashes")){List<String> tokens=new ArrayList<>();String value=r.getString(i);if(value!=null&&!value.isEmpty())for(String token:value.split(",")){if(!token.matches("[a-f0-9]{64}"))throw new IllegalStateException("Recovery format");tokens.add(fp(token));}Collections.sort(tokens);fields.put("tokens:"+col,String.join(",",tokens));}
                    }
                    if(rows.put(fp(r.getBytes(PK.get(table))),fields)!=null)throw new IllegalStateException("Duplicate key");
                }
            }tables.put(table,rows);
        }return new Snapshot(full,tables,users,owners,regular);
    }
    static long number(Map<String,String> row,String column){return Long.parseLong(row.getOrDefault("n:"+column,"-1"));}
    static void require(boolean condition){if(!condition)throw new IllegalStateException("Unapproved authentication or protected-data delta");}
    static void monotonic(Map<String,String>a,Map<String,String>b,String col){if(a.containsKey("n:"+col))require(number(b,col)>=number(a,col));}
    static boolean subset(String old,String next){Set<String> tokens=new HashSet<>(Arrays.asList(old.split(",")));return Arrays.stream(next.split(",")).allMatch(s->s.isEmpty()||tokens.contains(s));}
    static void compare(Snapshot before,Snapshot after,long started,long ended)throws Exception{
        require(before.users.equals(after.users)&&before.owners.equals(after.owners)&&before.regular.equals(after.regular));
        require(before.full.keySet().equals(after.full.keySet()));
        for(String key:before.full.keySet()){
            String table=key.substring(SecurityAcceptanceBaseline.STAGE.length()+1,key.lastIndexOf('.'));
            if(!PK.containsKey(table)||key.endsWith(".ddl"))require(Objects.equals(before.full.get(key),after.full.get(key)));
        }
        Set<String> replacements=new HashSet<>();
        var oldAudits=before.rows.get("admin_audit");
        for(var e:after.rows.get("admin_audit").entrySet())if(!oldAudits.containsKey(e.getKey())){
            var row=e.getValue();require("MFA_REPLACED".equals(row.get("v:action_name"))&&before.owners.contains(row.get("actor_id"))&&row.get("actor_id").equals(row.get("target_id")));replacements.add(row.get("target_id"));
        }
        for(String table:PK.keySet()){
            var old=before.rows.get(table);var next=after.rows.get(table);require(old!=null&&next!=null);
            // DDL hashes supplied separately by runtime after normalizing AUTO_INCREMENT for auth tables.
            for(var e:old.entrySet()){
                var a=e.getValue();var b=next.get(e.getKey());
                if(b==null){require(REMOVABLE.contains(table));continue;}
                if(HISTORY.contains(table)){require(a.equals(b));continue;}
                Set<String> mutable=MUTABLE.getOrDefault(table,Set.of());
                require(a.keySet().equals(b.keySet()));
                for(String col:a.keySet()){
                    String base=col.contains(":")?col.substring(col.indexOf(':')+1):col;
                    if(!mutable.contains(base))require(Objects.equals(a.get(col),b.get(col)));
                }
                for(String flag:List.of("used","revoked","factor_completed"))if("true".equals(a.get("b:"+flag)))require("true".equals(b.get("b:"+flag)));
                for(String col:List.of("signature_count","last_used_at","last_activity_at","reauth_at","occurrences","last_at"))monotonic(a,b,col);
                if(table.equals("admin_credentials")){
                    if(!replacements.contains(a.get("user_id"))){require(a.get("secret_cipher").equals(b.get("secret_cipher")));monotonic(a,b,"last_step");require(subset(a.get("tokens:recovery_hashes"),b.get("tokens:recovery_hashes")));
                        if(!a.get("recovery_hashes").equals(b.get("recovery_hashes")))require(after.rows.get("security_events").entrySet().stream().anyMatch(event->!before.rows.get("security_events").containsKey(event.getKey())&&"RECOVERY_CODE_USED".equals(event.getValue().get("v:event_type"))&&Objects.equals(a.get("user_id"),event.getValue().get("user_id"))));
                    }else require(new HashSet<>(Arrays.asList(b.get("tokens:recovery_hashes").split(","))).size()==10);
                }else monotonic(a,b,"last_step");
                if(table.equals("auth_actions")||table.equals("phone_actions")){
                    if(!a.get("payload").equals(b.get("payload")))require("true".equals(b.get("b:used"))&&fp((String)null).equals(b.get("payload")));
                }
                if(table.equals("passkey_challenges")&&!a.get("request_cipher").equals(b.get("request_cipher")))require("true".equals(b.get("b:used"))&&fp("").equals(b.get("request_cipher")));
                if(table.equals("security_alerts")){
                    String from=a.get("v:status"),to=b.get("v:status");require(from.equals(to)||(from.equals("RESOLVED")&&to.equals("OPEN")));
                    if(!a.equals(b))require(after.rows.get("security_events").entrySet().stream().anyMatch(event->!before.rows.get("security_events").containsKey(event.getKey())&&Objects.equals(event.getValue().get("subject_key"),b.get("subject_key"))));
                }
            }
            for(var e:next.entrySet())if(!old.containsKey(e.getKey())){
                var row=e.getValue();
                if(row.containsKey("user_id")&&!fp((String)null).equals(row.get("user_id")))require(before.users.contains(row.get("user_id"))||(table.equals("phone_actions")&&"DISPLAY".equals(row.get("v:purpose"))&&fp("0").equals(row.get("user_id"))));
                require(!table.equals("phone_credentials"));
                if(table.equals("admin_credentials"))require(before.owners.contains(row.get("user_id")));
                if(table.equals("passkey_credentials"))require(before.regular.contains(row.get("user_id"))&&!before.owners.contains(row.get("user_id")));
                if(table.equals("auth_actions"))require(Set.of("MFA_LOGIN","MFA_SETUP","MFA_REPLACE").contains(row.get("v:purpose")));
                if(table.equals("phone_actions"))require(Set.of("LOGIN","LOGIN_ASSERT","DISPLAY").contains(row.get("v:purpose")));
                if(table.equals("passkey_challenges"))require(Set.of("REGISTER","UNLOCK").contains(row.get("v:purpose")));
                if(table.equals("passkey_challenges")||table.equals("trusted_device_locks")){
                    var session=after.rows.get("auth_sessions").get(row.get("session_id"));require(session!=null);
                    if(row.containsKey("user_id"))require(row.get("user_id").equals(session.get("user_id")));
                }
                if(table.equals("phone_actions")&&!"DISPLAY".equals(row.get("v:purpose")))require(before.rows.get("phone_credentials").containsKey(row.get("user_id")));
                if(table.equals("phone_sessions"))require(before.rows.get("phone_credentials").values().stream().anyMatch(credential->Objects.equals(credential.get("user_id"),row.get("user_id"))&&Objects.equals(credential.get("credential_hash"),row.get("credential_hash"))));
                for(String col:List.of("created_at","occurred_at","first_at","locked_at"))if(row.containsKey("n:"+col))require(number(row,col)>=started-2000&&number(row,col)<=ended+2000);
                if(row.containsKey("n:expires_at"))require(number(row,"expires_at")>started&&number(row,"expires_at")<=ended+86400000L*31);
                if(table.equals("security_alerts"))require("OPEN".equals(row.get("v:status"))&&number(row,"occurrences")>0);
                if(table.equals("security_events"))require(Set.of("LOGIN_SUCCESS","LOGIN_FAILURE","MFA_FAILURE","ACCESS_DENIED","RECOVERY_CODE_USED","REQUEST_MFA_REPLACE","REQUEST_PASSKEY_REGISTER","REQUEST_PASSKEY_UNLOCK","REQUEST_PHONE_LOGIN","REQUEST_PHONE_ASSERT","REQUEST_PHONE_OPEN").contains(row.get("v:event_type")));
            }
        }
    }
}
