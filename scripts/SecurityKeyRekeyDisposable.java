import java.io.Console;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** Operator-supervised, disposable-MySQL-only transactional rehearsal. NEVER points at the owner DB. */
public final class SecurityKeyRekeyDisposable {
    private static final SecureRandom RNG = new SecureRandom();
    private static final String URL = "jdbc:mysql://127.0.0.1:13311/investsmart_rekey_disposable";
    private static final String TAG = "investsmart:security-epoch:v1";
    private static final String[][] ENCRYPTED = {
        {"admin_credentials","secret_cipher"}, {"phone_credentials","secret_cipher"},
        {"mail_outbox","body_cipher"}, {"auth_actions","payload"},
        {"phone_actions","payload"}, {"passkey_challenges","request_cipher"}
    };
    private SecurityKeyRekeyDisposable() {}

    public static void main(String[] args) {
        if (Arrays.equals(args,new String[]{"--self-test"})) {
            try { selfTest(); System.out.println("PASS: disposable-rekey isolated AES-GCM/HMAC checks"); }
            catch(Exception failure) { System.err.println("FAIL: disposable-rekey self-test"); System.exit(1); }
            return;
        }
        boolean dry=Arrays.equals(args,new String[]{"--dry-run-disposable"});
        boolean execute=Arrays.equals(args,new String[]{"--execute-disposable"});
        boolean fault=Arrays.equals(args,new String[]{"--execute-disposable","--inject-rollback"});
        if (!dry && !execute && !fault) {
            System.err.println("Only --self-test, --dry-run-disposable, or --execute-disposable [--inject-rollback]. The original DB is categorically unsupported.");
            System.exit(2); return;
        }
        Console console=System.console();
        if(console==null) { System.err.println("BLOCKED: physical operator console required."); System.exit(2); return; }
        char[] oldText=null,newText=null;
        byte[] old=null,next=null;
        try {
            if(!URL.equals(env("DB_URL")))throw new IllegalStateException("Requires dedicated isolated disposable MySQL on port 13311.");
            oldText=console.readPassword("Existing key (hidden): ");
            if(oldText==null||oldText.length==0)throw new IllegalStateException("Missing old key.");
            old=derive(oldText);
            if(execute||fault) {
                newText=console.readPassword("Replacement key, at least 32 characters (hidden): ");
                if(newText==null||newText.length<32)throw new IllegalStateException("Weak/missing replacement key.");
                next=derive(newText);
                if(MessageDigest.isEqual(old,next))throw new IllegalStateException("The key has not changed.");
                String confirmation=console.readLine("Type exactly DISPOSABLE ONLY - NO LIVE DATABASE: ");
                if(!"DISPOSABLE ONLY - NO LIVE DATABASE".equals(confirmation))throw new IllegalStateException("Operator confirmation missing.");
            }
            DriverManager.setLoginTimeout(10);
            try(Connection db=DriverManager.getConnection(URL,env("DB_USERNAME"),env("DB_PASSWORD"))) {
                if(dry) db.setReadOnly(true);
                db.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
                db.setAutoCommit(false);
                try {
                    requireTransactionalTables(db);
                    String savedTag=epoch(db,!dry);
                    if(savedTag!=null) {
                        if(next!=null && savedTag.equals(fp(TAG,next))) {
                            validate(db,next); db.rollback();
                            System.out.println("PASS: migration already committed for supplied replacement key. No database mutation.");
                            return;
                        }
                        throw new IllegalStateException("Migration epoch already present; no fallback or second rotation.");
                    }
                    validate(db,old);
                    if(dry) {
                        db.rollback();
                        System.out.println("PASS: old-key inventory, encrypted values, fingerprints, and persisted WebAuthn handles. No data changed.");
                        return;
                    }
                    int events=count(db,"security_events"),alerts=count(db,"security_alerts"),audits=count(db,"admin_audit");
                    int funds=count(db,"settlement_accounts"), obligations=count(db,"settlement_obligations");
                    migrateCredentials(db,console,old,next);
                    if(fault)throw new IllegalStateException("Synthetic rollback injection after credential updates.");
                    reencrypt(db,"admin_credentials","user_id","secret_cipher",old,next);
                    reencrypt(db,"phone_credentials","user_id","secret_cipher",old,next);
                    reencrypt(db,"mail_outbox","id","body_cipher",old,next);
                    // Old-key keyed short-lived tokens cannot be reconstructed. Invalidate, never retain active fallback.
                    update(db,"UPDATE auth_actions SET used=TRUE,payload=NULL WHERE used=FALSE OR payload IS NOT NULL");
                    update(db,"UPDATE phone_actions SET used=TRUE,payload=NULL WHERE used=FALSE OR payload IS NOT NULL");
                    update(db,"UPDATE passkey_challenges SET used=TRUE,request_cipher='' WHERE used=FALSE OR request_cipher<>''");
                    update(db,"DELETE FROM phone_sessions");
                    update(db,"DELETE FROM trusted_device_locks");
                    update(db,"UPDATE auth_sessions SET revoked=TRUE WHERE revoked=FALSE");
                    // Historical HMACs and administrative audit records deliberately remain immutable.
                    checked(db,"UPDATE security_key_epoch SET key_tag=?,completed_at=? WHERE id=1 AND key_tag IS NULL",
                            fp(TAG,next),Timestamp.from(Instant.now()));
                    if(!fp(TAG,next).equals(epoch(db,true)))throw new IllegalStateException("Epoch marker mismatch.");
                    validate(db,next);
                    if(count(db,"security_events")!=events||count(db,"security_alerts")!=alerts||count(db,"admin_audit")!=audits
                            ||count(db,"settlement_accounts")!=funds||count(db,"settlement_obligations")!=obligations)
                        throw new IllegalStateException("Protected history or financial row count changed.");
                    String finalCheck=console.readLine("Confirm replacement recovery codes are secured and type COMMIT DISPOSABLE: ");
                    if(!"COMMIT DISPOSABLE".equals(finalCheck))throw new IllegalStateException("Operator did not approve commit.");
                    db.commit();
                    System.out.println("PASS: DISPOSABLE-only rekey committed and verified; restart on new key. Original DB unchanged.");
                } catch(Exception failure) {
                    try { db.rollback(); } catch(SQLException ignored) { /* raw diagnostics hidden */ }
                    throw failure;
                }
            }
        } catch(Exception failure) {
            System.err.println("BLOCKED/ROLLED BACK: isolated migration could not finish. No original database connection supported. Inspect operator-only schema/key state; no raw details emitted.");
            System.exit(1);
        } finally {
            if(oldText!=null)Arrays.fill(oldText,'\0'); if(newText!=null)Arrays.fill(newText,'\0');
            if(old!=null)Arrays.fill(old,(byte)0); if(next!=null)Arrays.fill(next,(byte)0);
        }
    }
    /** Fail closed if any table written during the rehearsal is nontransactional. */
    private static void requireTransactionalTables(Connection db) throws Exception {
        for (String table : List.of(
                "security_key_epoch", "admin_credentials", "phone_credentials",
                "mail_outbox", "auth_actions", "phone_actions", "passkey_challenges",
                "phone_sessions", "trusted_device_locks", "auth_sessions",
                "passkey_credentials")) {
            try (PreparedStatement statement = db.prepareStatement(
                    "SELECT ENGINE FROM information_schema.TABLES " +
                    "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=?")) {
                statement.setString(1, table);
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next() || !"InnoDB".equalsIgnoreCase(rows.getString(1)) || rows.next()) {
                        throw new IllegalStateException(
                                "Disposable migration requires an InnoDB table: " + table);
                    }
                }
            }
        }
    }

    private static String env(String name) {
        String value=System.getenv(name);
        if(value==null||value.isBlank())throw new IllegalStateException("Private configuration unavailable.");
        return value;
    }
    private static byte[] derive(char[] raw) throws Exception {
        byte[] bytes=new String(raw).getBytes(StandardCharsets.UTF_8);
        try { return MessageDigest.getInstance("SHA-256").digest(bytes); }
        finally { Arrays.fill(bytes,(byte)0); }
    }
    private static String fp(String value,byte[] key) throws Exception {
        Mac m=Mac.getInstance("HmacSHA256");m.init(new SecretKeySpec(key,"HmacSHA256"));
        return HexFormat.of().formatHex(m.doFinal(value.getBytes(StandardCharsets.UTF_8)));
    }
    private static String cipher(String plain,byte[] key) throws Exception {
        byte[] iv=new byte[12];RNG.nextBytes(iv);Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
        byte[] encrypted=c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length+encrypted.length).put(iv).put(encrypted).array());
    }
    private static String decrypt(String text,byte[] key) throws Exception {
        byte[] data=Base64.getDecoder().decode(text);
        if(data.length<29)throw new IllegalStateException("Invalid ciphertext framing.");
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,Arrays.copyOfRange(data,0,12)));
        return new String(c.doFinal(Arrays.copyOfRange(data,12,data.length)),StandardCharsets.UTF_8);
    }
    private static String epoch(Connection db,boolean lock) throws Exception {
        try(PreparedStatement p=db.prepareStatement("SELECT key_tag FROM security_key_epoch WHERE id=1" + (lock ? " FOR UPDATE" : ""));
            ResultSet r=p.executeQuery()) {
            if(!r.next())throw new IllegalStateException("Disposable rekey epoch schema not installed.");
            return r.getString(1);
        }
    }
    private static int count(Connection db,String table) throws Exception {
        try(Statement p=db.createStatement();ResultSet r=p.executeQuery("SELECT COUNT(*) FROM "+table)){r.next();return r.getInt(1);}
    }
    private static int update(Connection db,String sql,Object... args) throws Exception {
        try(PreparedStatement p=db.prepareStatement(sql)){
            for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);return p.executeUpdate();
        }
    }
    private static void checked(Connection db,String sql,Object... args) throws Exception {
        if(update(db,sql,args)!=1)throw new IllegalStateException("Expected exactly one credential/epoch row.");
    }
    private static void validate(Connection db,byte[] key) throws Exception {
        for(String[] pair:ENCRYPTED)try(Statement p=db.createStatement();ResultSet r=p.executeQuery("SELECT "+pair[1]+" FROM "+pair[0])) {
            while(r.next()){String value=r.getString(1);if(value!=null&&!value.isBlank())decrypt(value,key);}
        }
        for(String table:List.of("passkey_credentials","phone_credentials"))
            try(Statement p=db.createStatement();ResultSet r=p.executeQuery("SELECT credential_id,credential_hash FROM "+table)) {
                while(r.next())if(!MessageDigest.isEqual(fp(r.getString(1),key).getBytes(StandardCharsets.US_ASCII),
                        r.getString(2).getBytes(StandardCharsets.US_ASCII)))
                    throw new IllegalStateException("Credential fingerprint invalid.");
            }
        for(String table:List.of("passkey_credentials","phone_credentials")) {
            Map<Long,String> handles=new HashMap<>();
            try(Statement p=db.createStatement();ResultSet r=p.executeQuery("SELECT user_id,user_handle FROM "+table)) {
                while(r.next()) {
                    long id=r.getLong(1);String h=r.getString(2);
                    if(h==null||!h.matches("[A-Za-z0-9_-]{43}"))throw new IllegalStateException("Invalid WebAuthn handle.");
                    byte[] decoded=Base64.getUrlDecoder().decode(h);
                    if(decoded.length!=32||!Base64.getUrlEncoder().withoutPadding().encodeToString(decoded).equals(h))
                        throw new IllegalStateException("Malformed WebAuthn handle.");
                    if(handles.putIfAbsent(id,h)!=null&&!handles.get(id).equals(h))
                        throw new IllegalStateException("Conflicting WebAuthn handles.");
                }
            }
        }
    }
    private static void migrateCredentials(Connection db,Console console,byte[] old,byte[] next) throws Exception {
        for(String table:List.of("admin_credentials","phone_credentials")) {
            List<Object[]> data=new ArrayList<>();
            try(Statement p=db.createStatement();ResultSet r=p.executeQuery("SELECT user_id,recovery_hashes FROM "+table+" ORDER BY user_id FOR UPDATE")) {
                while(r.next())data.add(new Object[]{r.getLong(1),r.getString(2)});
            }
            for(Object[] row:data) {
                long id=(Long)row[0];String prior=(String)row[1];
                if(prior==null||prior.isBlank())continue;
                String[] oldHashes=prior.split(",",-1);Set<String> oldUnique=new HashSet<>(List.of(oldHashes));
                if(oldUnique.size()!=oldHashes.length)throw new IllegalStateException("Duplicate recovery hashes.");
                for(String hash:oldHashes)if(!hash.matches("[a-f0-9]{64}"))throw new IllegalStateException("Recovery hash format invalid.");
                List<String> rotated=new ArrayList<>();
                for(int i=0;i<oldHashes.length;i++) {
                    char[] token=console.readPassword("New securely stored 43-character recovery token for "+table+" user "+id+" #"+(i+1)+" (hidden): ");
                    if(token==null)throw new IllegalStateException("Recovery replacement missing.");
                    try {
                        String value=new String(token);
                        if(!value.matches("[A-Za-z0-9_-]{43}")||Base64.getUrlDecoder().decode(value).length!=32)
                            throw new IllegalStateException("Recovery token requires 32 random bytes in canonical base64url.");
                        if(!Base64.getUrlEncoder().withoutPadding().encodeToString(Base64.getUrlDecoder().decode(value)).equals(value))
                            throw new IllegalStateException("Recovery token is not canonical.");
                        if(oldUnique.contains(fp(value,old)))throw new IllegalStateException("Previously issued recovery token cannot be reused.");
                        String hashed=fp(value,next);
                        if(rotated.contains(hashed))throw new IllegalStateException("Duplicate replacement recovery token.");
                        rotated.add(hashed);
                    } finally {Arrays.fill(token,'\0');}
                }
                checked(db,"UPDATE "+table+" SET recovery_hashes=? WHERE user_id=? AND recovery_hashes=?",
                        String.join(",",rotated),id,prior);
            }
        }
        List<String[]> passkeys=new ArrayList<>();
        try(Statement p=db.createStatement();ResultSet r=p.executeQuery("SELECT credential_id,credential_hash FROM passkey_credentials FOR UPDATE")) {
            while(r.next())passkeys.add(new String[]{r.getString(1),r.getString(2)});
        }
        for(String[] row:passkeys)checked(db,"UPDATE passkey_credentials SET credential_hash=? WHERE credential_hash=?",
                fp(row[0],next),row[1]);
        List<String[]> phones=new ArrayList<>();
        try(Statement p=db.createStatement();ResultSet r=p.executeQuery("SELECT credential_id,credential_hash FROM phone_credentials FOR UPDATE")) {
            while(r.next())phones.add(new String[]{r.getString(1),r.getString(2)});
        }
        for(String[] row:phones)checked(db,"UPDATE phone_credentials SET credential_hash=? WHERE credential_hash=?",
                fp(row[0],next),row[1]);
    }
    private static void reencrypt(Connection db,String table,String idColumn,String col,byte[] old,byte[] next) throws Exception {
        List<Object[]> values=new ArrayList<>();
        try(Statement p=db.createStatement();ResultSet r=p.executeQuery("SELECT "+idColumn+","+col+" FROM "+table+" FOR UPDATE")) {
            while(r.next()){
                String value=r.getString(2);
                if(value!=null&&!value.isBlank())values.add(new Object[]{r.getObject(1),value});
            }
        }
        for(Object[] pair:values) {
            String replacement=cipher(decrypt((String)pair[1],old),next);
            if(!decrypt(replacement,next).equals(decrypt((String)pair[1],old)))
                throw new IllegalStateException("Ciphertext rekey roundtrip failed.");
            checked(db,"UPDATE "+table+" SET "+col+"=? WHERE "+idColumn+"=? AND "+col+"=?",
                    replacement,pair[0],pair[1]);
        }
    }
    private static void selfTest() throws Exception {
        byte[] old=derive("synthetic-test-key-a".toCharArray()),next=derive("synthetic-test-key-b".toCharArray());
        try {
            String text=cipher("synthetic ciphertext",old);
            if(!"synthetic ciphertext".equals(decrypt(text,old)))throw new AssertionError("Roundtrip");
            try {decrypt(text,next);throw new AssertionError("Wrong key accepted");}
            catch(javax.crypto.AEADBadTagException expected){}
            byte[] corrupted=Base64.getDecoder().decode(text);corrupted[corrupted.length-1]^=1;
            try {decrypt(Base64.getEncoder().encodeToString(corrupted),old);throw new AssertionError("Tamper accepted");}
            catch(javax.crypto.AEADBadTagException expected){}
            if(fp("credential",old).equals(fp("credential",next)))throw new AssertionError("HMAC unchanged");
        } finally {Arrays.fill(old,(byte)0);Arrays.fill(next,(byte)0);}
    }
}
