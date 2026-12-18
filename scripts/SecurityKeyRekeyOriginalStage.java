import java.io.Console;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.io.InputStream;
import java.security.DigestInputStream;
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

/** Independently guarded copy-on-write ORIGINAL-DATA staging candidate; never writes original MySQL. */
public final class SecurityKeyRekeyOriginalStage {
    private static final SecureRandom RNG = new SecureRandom();
    private static final String URL = "jdbc:mysql://127.0.0.1:13313/investsmart_original_rekey_stage";
    private static final String STAGE="investsmart_original_rekey_stage", REFERENCE="investsmart_original_rekey_reference";
    private static final String REHEARSAL_UUID="6ecae0ac-fa33-11f1-9a9f-36e8474723ca";
    private static final String REHEARSAL_BACKUP="d8cf749bd298b46941683296ae7bfa4946be9527398b182caec5f2763918c90d";
    private static final String TAG = "investsmart:security-epoch:v1";
    private static final String[][] ENCRYPTED = {
        {"admin_credentials","secret_cipher"}, {"phone_credentials","secret_cipher"},
        {"mail_outbox","body_cipher"}, {"auth_actions","payload"},
        {"phone_actions","payload"}, {"passkey_challenges","request_cipher"}
    };
    private SecurityKeyRekeyOriginalStage() {}

    // Diagnostics contain only fixed phase/category labels, never exception text or data.
    private enum Phase {
        CONFIG, BACKUP, KEY_INPUT, REPLACEMENT_INPUT, JDBC_CONNECT, CONNECTION_IDENTITY,
        TRANSACTION_SETUP, TRANSACTIONAL_TABLES, EPOCH, REFERENCE_FULL, PROTECTED_PARITY,
        FULL_PARITY, EXISTING_KEY_VALIDATION, DRY_RUN_ROLLBACK, ALREADY_COMMITTED_VALIDATION,
        CREDENTIAL_MIGRATION, REKEY_VALUES, TRANSIENT_INVALIDATION, EPOCH_WRITE,
        REPLACEMENT_KEY_VALIDATION, POST_MIGRATION_PARITY, FINAL_APPROVAL, FINAL_CHECKS,
        COMMIT, ROLLBACK, ROLLBACK_PARITY, REHEARSAL_CUSTODY, ACTUAL_CUSTODY
    }

    private static String diagnostic(Phase phase, Exception failure) {
        String category;
        if (failure instanceof javax.crypto.AEADBadTagException) category="CIPHERTEXT_AUTHENTICATION";
        else if (failure instanceof SQLException sql) {
            String state=sql.getSQLState();
            if ("28000".equals(state)) category="SQL_AUTHENTICATION";
            else if (state!=null && state.startsWith("08")) category="SQL_CONNECTION";
            else category="SQL_FAILURE";
        } else if (failure instanceof java.io.IOException) category="IO_FAILURE";
        else if (failure instanceof IllegalArgumentException) category="INPUT_REJECTED";
        else if (failure instanceof IllegalStateException) category="GUARD_REJECTED";
        else category="UNCLASSIFIED";
        return "DIAGNOSTIC: phase="+phase.name()+" category="+category;
    }

    public static void main(String[] args) {
        if (Arrays.equals(args,new String[]{"--self-test"})) {
            try { selfTest(); System.out.println("PASS: original-stage target, backup integrity and isolated AES-GCM/HMAC checks"); }
            catch(Exception failure) { System.err.println("FAIL: original-stage self-test"); System.exit(1); }
            return;
        }
        boolean dry=Arrays.equals(args,new String[]{"--dry-run-original-stage"});
        boolean actual=actualDpapiMode(args);
        boolean verifyActual=Arrays.equals(args,new String[]{"--verify-actual-stage-dpapi"});
        boolean execute=actual||Arrays.equals(args,new String[]{"--execute-original-stage"});
        boolean automated=dpapiMode(args);
        boolean fault=automated||Arrays.equals(args,new String[]{"--execute-original-stage","--inject-rollback"});
        if (!dry && !execute && !fault && !verifyActual) {
            System.err.println("Only existing guarded modes, --execute-original-stage --dpapi-actual-stage, or --verify-actual-stage-dpapi. In-place original DB is unsupported.");
            System.exit(2); return;
        }
        Console console=System.console();
        if(console==null) { System.err.println("BLOCKED: physical operator console required."); System.exit(2); return; }
        int result=0;
        Phase phase=Phase.CONFIG;
        char[] oldText=null,newText=null;
        byte[] old=null,next=null;
        RehearsalCredentials rehearsal=null;
        try {
            requireTarget(env("DB_URL"));
            phase=Phase.BACKUP;
            String backupHash=verifyBackup(Path.of(env("SEC03_STAGE_BACKUP_PATH")),env("SEC03_STAGE_BACKUP_SHA256"));
            phase=Phase.CONFIG;
            String serverUuid=env("SEC03_STAGE_SERVER_UUID");
            String serverVersion=env("SEC03_STAGE_SERVER_VERSION");
            requireServerVersion(serverVersion);
            if(!UUID.fromString(serverUuid).toString().equals(serverUuid))throw new IllegalStateException("Invalid server identifier.");
            if(!"root".equals(env("DB_USERNAME")))throw new IllegalStateException("Stage-only root required to inspect concurrent clients.");
            if(automated)requireRehearsalPin(serverUuid,serverVersion,backupHash);
            if(actual||verifyActual)requireActualPin(serverUuid,serverVersion,backupHash);
            phase=Phase.KEY_INPUT;
            if(verifyActual) {
                if(!actualApproval("VERIFY",serverUuid,backupHash).equals(console.readLine("Type VERIFY ACTUAL STAGE followed by UUID and approved backup SHA-256: ")))
                    throw new IllegalStateException("Operator confirmation missing.");
            } else {
                oldText=console.readPassword("Existing key (hidden): ");
                if(oldText==null||oldText.length==0)throw new IllegalStateException("Missing old key.");
                old=derive(oldText);
            }
            if(execute||fault) {
                phase=Phase.REPLACEMENT_INPUT;
                if(!automated&&!actual) {
                    newText=console.readPassword("Replacement key, at least 32 characters (hidden): ");
                    if(newText==null||newText.length<32)throw new IllegalStateException("Weak/missing replacement key.");
                    next=derive(newText);
                    if(MessageDigest.isEqual(old,next))throw new IllegalStateException("The key has not changed.");
                }
                String confirmation=console.readLine(actual?"Type APPROVE ACTUAL STAGE followed by UUID and approved backup SHA-256: ":"Type APPROVE ORIGINAL STAGE followed by the approved backup SHA-256: ");
                if(!(actual?actualApproval("APPROVE",serverUuid,backupHash):"APPROVE ORIGINAL STAGE "+backupHash).equals(confirmation))throw new IllegalStateException("Operator confirmation missing.");
                String fresh=actual?"FRESH ACTUAL STAGE KEY AND CODES ONLY":"FRESH STAGE KEY AND CODES ONLY";
                if(!fresh.equals(console.readLine("Confirm fresh independent custody: "+fresh+": ")))throw new IllegalStateException("Fresh custody confirmation missing.");
            }
            phase=Phase.JDBC_CONNECT;
            DriverManager.setLoginTimeout(10);
            try(Connection db=DriverManager.getConnection(URL,env("DB_USERNAME"),env("DB_PASSWORD"))) {
                phase=Phase.CONNECTION_IDENTITY;
                verifyConnection(db,serverUuid,serverVersion);
                phase=Phase.TRANSACTION_SETUP;
                if(dry||verifyActual) db.setReadOnly(true);
                db.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
                db.setAutoCommit(false);
                try {
                    phase=Phase.TRANSACTIONAL_TABLES;
                    requireTransactionalTables(db);
                    phase=Phase.EPOCH;
                    String savedTag=epoch(db,!dry&&!verifyActual);
                    phase=Phase.REFERENCE_FULL;
                    Map<String,String> referenceFull=snapshot(db,REFERENCE,false);
                    phase=Phase.PROTECTED_PARITY;
                    Map<String,String> referenceProtected=snapshot(db,REFERENCE,true);
                    if(!referenceProtected.equals(snapshot(db,STAGE,true)))throw new IllegalStateException("Protected parity mismatch.");
                    phase=Phase.FULL_PARITY;
                    if(savedTag==null&&!referenceFull.equals(snapshot(db,STAGE,false)))throw new IllegalStateException("Independent restore mismatch.");
                    if(verifyActual) {
                        phase=Phase.ACTUAL_CUSTODY;
                        if(savedTag==null)throw new IllegalStateException("Actual stage has no committed epoch.");
                        rehearsal=loadRehearsalCredentials(true,serverUuid,backupHash);
                        next=derive(rehearsal.key());
                        phase=Phase.REPLACEMENT_KEY_VALIDATION;
                        if(!savedTag.equals(fp(TAG,next)))throw new IllegalStateException("Committed epoch tag mismatch.");
                        validate(db,next); verifyInvalidation(db);
                        phase=Phase.POST_MIGRATION_PARITY;
                        if(!referenceProtected.equals(snapshot(db,STAGE,true))||!referenceFull.equals(snapshot(db,REFERENCE,false)))
                            throw new IllegalStateException("Post-commit parity mismatch.");
                        verifyConnectionIdentity(db,serverUuid,serverVersion);
                        verifyBackup(Path.of(env("SEC03_STAGE_BACKUP_PATH")),backupHash);
                        db.rollback();
                        System.out.println("PASS: committed actual-stage epoch, replacement key and protected parity verified. No data changed.");
                        return;
                    }
                    if(savedTag!=null) {
                        phase=Phase.ALREADY_COMMITTED_VALIDATION;
                        if(next!=null && savedTag.equals(fp(TAG,next))) {
                            validate(db,next); verifyInvalidation(db); db.rollback();
                            System.out.println("PASS: migration already committed for supplied replacement key. No database mutation.");
                            return;
                        }
                        throw new IllegalStateException("Migration epoch already present; no fallback or second rotation.");
                    }
                    phase=Phase.EXISTING_KEY_VALIDATION;
                    validate(db,old);
                    if(dry) {
                        phase=Phase.DRY_RUN_ROLLBACK;
                        db.rollback();
                        System.out.println("PASS: old-key inventory, encrypted values, fingerprints, and persisted WebAuthn handles. No data changed.");
                        return;
                    }
                    if(automated||actual) {
                        phase=actual?Phase.ACTUAL_CUSTODY:Phase.REHEARSAL_CUSTODY;
                        rehearsal=loadRehearsalCredentials(actual,serverUuid,backupHash);
                        next=derive(rehearsal.key());
                        if(MessageDigest.isEqual(old,next))throw new IllegalStateException("The key has not changed.");
                    }
                    phase=Phase.CREDENTIAL_MIGRATION;
                    int events=count(db,"security_events"),alerts=count(db,"security_alerts"),audits=count(db,"admin_audit");
                    int funds=count(db,"settlement_accounts"), obligations=count(db,"settlement_obligations");
                    migrateCredentials(db,console,old,next,rehearsal);
                    if(automated||actual)rehearsal.requireExhausted();
                    if(fault)throw new InjectedRollback();
                    phase=Phase.REKEY_VALUES;
                    reencrypt(db,"admin_credentials","user_id","secret_cipher",old,next);
                    reencrypt(db,"phone_credentials","user_id","secret_cipher",old,next);
                    reencrypt(db,"mail_outbox","id","body_cipher",old,next);
                    phase=Phase.TRANSIENT_INVALIDATION;
                    // Old-key keyed short-lived tokens cannot be reconstructed. Invalidate, never retain active fallback.
                    update(db,"UPDATE auth_actions SET used=TRUE,payload=NULL WHERE used=FALSE OR payload IS NOT NULL");
                    update(db,"UPDATE phone_actions SET used=TRUE,payload=NULL WHERE used=FALSE OR payload IS NOT NULL");
                    update(db,"UPDATE passkey_challenges SET used=TRUE,request_cipher='' WHERE used=FALSE OR request_cipher<>''");
                    update(db,"DELETE FROM phone_sessions");
                    update(db,"DELETE FROM trusted_device_locks");
                    update(db,"UPDATE auth_sessions SET revoked=TRUE WHERE revoked=FALSE");
                    phase=Phase.EPOCH_WRITE;
                    // Historical HMACs and administrative audit records deliberately remain immutable.
                    checked(db,"UPDATE security_key_epoch SET key_tag=?,completed_at=? WHERE id=1 AND key_tag IS NULL",
                            fp(TAG,next),Timestamp.from(Instant.now()));
                    if(!fp(TAG,next).equals(epoch(db,true)))throw new IllegalStateException("Epoch marker mismatch.");
                    phase=Phase.REPLACEMENT_KEY_VALIDATION;
                    validate(db,next);
                    phase=Phase.POST_MIGRATION_PARITY;
                    if(count(db,"security_events")!=events||count(db,"security_alerts")!=alerts||count(db,"admin_audit")!=audits
                            ||count(db,"settlement_accounts")!=funds||count(db,"settlement_obligations")!=obligations)
                        throw new IllegalStateException("Protected history or financial row count changed.");
                    if(!referenceProtected.equals(snapshot(db,STAGE,true))||!referenceFull.equals(snapshot(db,REFERENCE,false)))throw new IllegalStateException("Protected row or schema parity mismatch.");
                    verifyInvalidation(db);
                    verifyConnectionIdentity(db,serverUuid,serverVersion);
                    phase=Phase.FINAL_APPROVAL;
                    String finalCheck=console.readLine(actual?"Confirm fresh actual-stage custody; type COMMIT ACTUAL STAGE followed by UUID and approved backup SHA-256: ":"Confirm fresh original-stage recovery codes are secured; type COMMIT ORIGINAL STAGE ONLY: ");
                    if(!(actual?actualApproval("COMMIT",serverUuid,backupHash):"COMMIT ORIGINAL STAGE ONLY").equals(finalCheck))throw new IllegalStateException("Operator did not approve commit.");
                    phase=Phase.FINAL_CHECKS;
                    verifyBackup(Path.of(env("SEC03_STAGE_BACKUP_PATH")),backupHash);
                    verifyConnectionIdentity(db,serverUuid,serverVersion);
                    if(!referenceFull.equals(snapshot(db,REFERENCE,false))||!referenceProtected.equals(snapshot(db,STAGE,true)))throw new IllegalStateException("Final parity mismatch.");
                    phase=Phase.COMMIT;
                    if(automated)throw new IllegalStateException("Rehearsal cannot commit.");
                    db.commit();
                    System.out.println("PASS: original-data staging copy rekey committed. No original DB connection. Cutover not approved by this result.");
                } catch(Exception failure) {
                    try { db.rollback(); } catch(SQLException rollbackFailure) { phase=Phase.ROLLBACK; throw new IllegalStateException("Rollback could not be confirmed; inspect privately."); }
                    if(failure instanceof InjectedRollback){
                        phase=Phase.ROLLBACK_PARITY;
                        if(!snapshot(db,REFERENCE,false).equals(snapshot(db,STAGE,false))||epoch(db,false)!=null)
                            throw new IllegalStateException("After rollback parity failed.");
                        System.out.println("PASS: exact staged injection after credential updates; rollback and full parity verified, epoch unset.");
                        db.rollback();return;
                    }
                    throw failure;
                }
            }
        } catch(Exception failure) {
            System.err.println("BLOCKED: stage migration did not report a verified commit. Inspect private state; no automatic cutover or original database connection.");
            System.err.println(diagnostic(phase,failure));
            result=1;
        } finally {
            if(rehearsal!=null)rehearsal.clear();
            if(oldText!=null)Arrays.fill(oldText,'\0'); if(newText!=null)Arrays.fill(newText,'\0');
            if(old!=null)Arrays.fill(old,(byte)0); if(next!=null)Arrays.fill(next,(byte)0);
        }
        if(result!=0)System.exit(result);
    }
    /** Fail closed if any table written during the rehearsal is nontransactional. */
    private static final class InjectedRollback extends Exception {}
    private static final Map<String,Set<String>> MUTABLE_COLUMNS=Map.of(
        "admin_credentials",Set.of("secret_cipher","recovery_hashes"),
        "phone_credentials",Set.of("secret_cipher","recovery_hashes","credential_hash"),
        "mail_outbox",Set.of("body_cipher"),
        "auth_actions",Set.of("used","payload"),
        "phone_actions",Set.of("used","payload"),
        "passkey_challenges",Set.of("used","request_cipher"),
        "auth_sessions",Set.of("revoked"),
        "passkey_credentials",Set.of("credential_hash")
    );

    private static boolean dpapiMode(String[] args) {
        return Arrays.equals(args,new String[]{"--execute-original-stage","--inject-rollback","--dpapi-rehearsal"});
    }
    private static boolean actualDpapiMode(String[] args) {
        return Arrays.equals(args,new String[]{"--execute-original-stage","--dpapi-actual-stage"});
    }
    private static void requireActualPin(String uuid,String version,String digest) {
        if(!UUID.fromString(uuid).toString().equals(uuid)||REHEARSAL_UUID.equals(uuid)
                ||"00000000-0000-0000-0000-000000000000".equals(uuid)
                ||!"9.7.2".equals(version)||!REHEARSAL_BACKUP.equals(digest))
            throw new IllegalStateException("Actual-stage custody requires a distinct approved identity.");
    }
    private static String actualApproval(String action,String uuid,String digest) {
        return action+" ACTUAL STAGE "+uuid+" "+digest;
    }
    private static void requireRehearsalPin(String uuid,String version,String digest) {
        if(!REHEARSAL_UUID.equals(uuid)||!"9.7.2".equals(version)||!REHEARSAL_BACKUP.equals(digest))
            throw new IllegalStateException("Automated credentials require the approved rehearsal identity.");
    }
    private static final int REHEARSAL_BYTES=11*44;
    private static final class RehearsalCredentials {
        private final char[][] values;
        private int cursor=1;
        RehearsalCredentials(char[][] values){this.values=values;}
        char[] key(){return values[0];}
        char[] takeToken(){
            if(cursor>=values.length)throw new IllegalStateException("Insufficient rehearsal tokens.");
            return values[cursor++];
        }
        void requireExhausted(){
            if(cursor!=values.length)throw new IllegalStateException("Unexpected unused rehearsal tokens.");
        }
        void clear(){for(char[] value:values)Arrays.fill(value,'\0');}
    }
    private static RehearsalCredentials parseRehearsal(byte[] bytes) {
        if(bytes.length!=REHEARSAL_BYTES)throw new IllegalArgumentException("Invalid rehearsal frame length.");
        char[][] values=new char[11][43];
        boolean ok=false;
        try {
            for(int i=0;i<11;i++){
                if(bytes[i*44]!=i)throw new IllegalArgumentException("Invalid rehearsal frame order.");
                for(int j=0;j<43;j++){
                    char c=(char)(bytes[i*44+j+1]&255);
                    if(!((c>='A'&&c<='Z')||(c>='a'&&c<='z')||(c>='0'&&c<='9')||c=='_'||c=='-'))
                        throw new IllegalArgumentException("Invalid rehearsal alphabet.");
                    values[i][j]=c;
                }
                if("AEIMQUYcgkosw048".indexOf(values[i][42])<0)
                    throw new IllegalArgumentException("Noncanonical rehearsal encoding.");
                for(int j=0;j<i;j++)if(Arrays.equals(values[i],values[j]))
                    throw new IllegalArgumentException("Duplicate rehearsal credential.");
            }
            ok=true;
            return new RehearsalCredentials(values);
        } finally {if(!ok)for(char[] value:values)Arrays.fill(value,'\0');}
    }
    // Only an anonymous child-process binary pipe carries rehearsal secrets.
    // The fixed encoded command contains code, never secrets. No terminal output.
    private static final String DPAPI_CHILD="""
        $ErrorActionPreference = 'Stop'
        $ProgressPreference = 'SilentlyContinue'
        $bytes = New-Object byte[] 484
        try {
            if (-not [Console]::IsOutputRedirected) { throw 'Private pipe required' }
            $folder = Get-Item -LiteralPath (Join-Path $env:LOCALAPPDATA 'InvestSmart-Security')
            $file = Get-Item -LiteralPath $env:SEC03_PRIVATE_CUSTODY_XML
            $actual = $env:SEC03_PRIVATE_CUSTODY_ROLE -ceq 'ACTUAL_STAGE'
            if (-not $actual -and $env:SEC03_PRIVATE_CUSTODY_ROLE -cne 'REHEARSAL') { throw 'Invalid custody role' }
            $pattern = if ($actual) { '^ActualStage-[0-9]{8}-[0-9]{6}-[a-f0-9]{32}[.]xml$' } else { '^Rehearsal-[0-9]{8}-[0-9]{6}[.]xml$' }
            if (-not $folder.PSIsContainer -or ($folder.Attributes -band [IO.FileAttributes]::ReparsePoint) -or
                $file.PSIsContainer -or ($file.Attributes -band [IO.FileAttributes]::ReparsePoint) -or
                $file.DirectoryName -ine $folder.FullName -or $file.Name -cnotmatch $pattern) {
                throw 'Invalid custody path'
            }
            $records = @(Import-Clixml -LiteralPath $file.FullName)
            if ($records.Count -ne 11) { throw 'Invalid custody count' }
            for ($i=0; $i -lt 11; $i++) {
                $expected = if ($actual) {
                    if ($i -eq 0) { 'ACTUAL_STAGE_KEY' } else { "ACTUAL_RECOVERY_TOKEN_$i" }
                } else {
                    if ($i -eq 0) { 'REHEARSAL_KEY' } else { "RECOVERY_TOKEN_$i" }
                }
                if ($actual -and ($records[$i].StageUuid -cne $env:SEC03_PRIVATE_CUSTODY_UUID -or
                        $records[$i].BackupSha256 -cne $env:SEC03_PRIVATE_CUSTODY_HASH)) { throw 'Wrong actual custody binding' }
                if ($records[$i].Name -cne $expected -or
                    $records[$i].Secret -isnot [System.Security.SecureString] -or
                    $records[$i].Secret.Length -ne 43) { throw 'Invalid custody entry' }
                $bytes[$i*44] = [byte]$i
                $ptr = [Runtime.InteropServices.Marshal]::SecureStringToGlobalAllocUnicode($records[$i].Secret)
                try {
                    for ($j=0; $j -lt 43; $j++) {
                        $v = [Runtime.InteropServices.Marshal]::ReadInt16($ptr,2*$j)
                        if ($v -lt 0 -or $v -gt 127) { throw 'Invalid custody encoding' }
                        $bytes[$i*44+$j+1] = [byte]$v
                    }
                } finally { [Runtime.InteropServices.Marshal]::ZeroFreeGlobalAllocUnicode($ptr) }
            }
            $out = [Console]::OpenStandardOutput()
            $out.Write($bytes,0,$bytes.Length)
            $out.Flush()
            exit 0
        } catch { exit 1 }
        finally {
            [Array]::Clear($bytes,0,$bytes.Length)
            foreach ($record in $records) {
                if ($record.Secret -is [System.Security.SecureString]) { $record.Secret.Dispose() }
            }
        }
        """;
    private static void readRehearsalFrame(InputStream pipe,byte[] bytes) throws java.io.IOException {
        if(pipe.readNBytes(bytes,0,bytes.length)!=bytes.length||pipe.read()!=-1)
            throw new IllegalStateException("Private custody transport interrupted or malformed.");
    }
    private static RehearsalCredentials loadRehearsalCredentials(boolean actual,String uuid,String digest) throws Exception {
        if(!System.getProperty("os.name","").startsWith("Windows"))throw new IllegalStateException("Windows DPAPI required.");
        String xml=env(actual?"SEC03_ACTUAL_XML":"SEC03_REHEARSAL_XML");
        Path executable=Path.of(env("SystemRoot"),"System32","WindowsPowerShell","v1.0","powershell.exe");
        if(!Files.isRegularFile(executable))throw new IllegalStateException("Windows PowerShell unavailable.");
        String encoded=Base64.getEncoder().encodeToString(DPAPI_CHILD.getBytes(StandardCharsets.UTF_16LE));
        ProcessBuilder builder=new ProcessBuilder(executable.toString(),"-NoLogo","-NoProfile","-NonInteractive","-EncodedCommand",encoded);
        builder.environment().remove("DB_PASSWORD");
        builder.environment().remove("SEC03_REHEARSAL_XML");
        builder.environment().remove("SEC03_ACTUAL_XML");
        builder.environment().put("SEC03_PRIVATE_CUSTODY_XML",xml);
        builder.environment().put("SEC03_PRIVATE_CUSTODY_ROLE",actual?"ACTUAL_STAGE":"REHEARSAL");
        builder.environment().put("SEC03_PRIVATE_CUSTODY_UUID",uuid);
        builder.environment().put("SEC03_PRIVATE_CUSTODY_HASH",digest);
        builder.redirectError(ProcessBuilder.Redirect.DISCARD);
        Process child=builder.start();
        byte[] bytes=new byte[REHEARSAL_BYTES];
        try {
            child.getOutputStream().close();
            if(!child.waitFor(30,java.util.concurrent.TimeUnit.SECONDS)||child.exitValue()!=0)
                throw new IllegalStateException("Private custody child failed or timed out.");
            try(InputStream pipe=child.getInputStream()){
                readRehearsalFrame(pipe,bytes);
            }
            return parseRehearsal(bytes);
        } finally {
            Arrays.fill(bytes,(byte)0);
            if(child.isAlive())child.destroyForcibly();
            child.getInputStream().close();
        }
    }

    private static void requireTarget(String url) {
        if(!URL.equals(url))throw new IllegalArgumentException("Dedicated original-stage URL required; original, private-market and disposable rehearsal are forbidden.");
    }
    private static String verifyBackup(Path file,String expected) throws Exception {
        if(!expected.matches("[a-f0-9]{64}")||!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.isSymbolicLink(file))
            throw new IllegalArgumentException("Approved backup file and lowercase digest required.");
        MessageDigest digest=MessageDigest.getInstance("SHA-256");
        try(InputStream in=new DigestInputStream(Files.newInputStream(file),digest)){in.transferTo(java.io.OutputStream.nullOutputStream());}
        if(!MessageDigest.isEqual(digest.digest(),HexFormat.of().parseHex(expected)))throw new IllegalArgumentException("Backup digest mismatch.");
        return expected;
    }
    /** Admit only the previously supported 8.4 community patch series and the exact
     * owner-source 9.7.2 release. No wildcard for arbitrary 9.x releases.
     * The operator pins the actual source version separately from the server UUID. */
    private static void requireServerVersion(String version) {
        if(version==null||(!version.matches("8\\.4\\.[0-9]+")&&!"9.7.2".equals(version)))
            throw new IllegalArgumentException("Unsupported isolated MySQL version.");
    }
    private static void verifyServerVersion(String expected,String actual) {
        requireServerVersion(expected);
        requireServerVersion(actual);
        if(!expected.equals(actual))throw new IllegalStateException("Staging server version does not match approved source version.");
    }
    private static void verifyConnectionIdentity(Connection db,String uuid,String version) throws Exception {
        try(Statement s=db.createStatement();ResultSet r=s.executeQuery("SELECT @@server_uuid,DATABASE(),VERSION(),@@event_scheduler,CURRENT_USER()")){
            if(!r.next()||!uuid.equals(r.getString(1))||!STAGE.equals(r.getString(2))||
                    !"OFF".equalsIgnoreCase(r.getString(4))||!r.getString(5).startsWith("root@"))
                throw new IllegalStateException("Wrong isolated server, database, version or maintenance configuration.");
            verifyServerVersion(version,r.getString(3));
        }
        try(Statement s=db.createStatement();ResultSet r=s.executeQuery("SELECT SCHEMA_NAME FROM information_schema.SCHEMATA")){
            Set<String> found=new HashSet<>();while(r.next())found.add(r.getString(1));
            if(!found.equals(Set.of("mysql","information_schema","performance_schema","sys",STAGE,REFERENCE)))throw new IllegalStateException("Unexpected schemas on staging server.");
        }
        try(Statement s=db.createStatement();ResultSet r=s.executeQuery("SELECT COUNT(*) FROM information_schema.PROCESSLIST WHERE ID<>CONNECTION_ID() AND USER NOT IN ('system user','event_scheduler')")){
            if(!r.next()||r.getInt(1)!=0)throw new IllegalStateException("Other clients connected to staging MySQL.");
        }
        for(String[] object:List.of(new String[]{"TRIGGERS","TRIGGER_SCHEMA"},new String[]{"ROUTINES","ROUTINE_SCHEMA"},new String[]{"EVENTS","EVENT_SCHEMA"})){
            try(PreparedStatement p=db.prepareStatement("SELECT COUNT(*) FROM information_schema."+object[0]+" WHERE "+object[1]+" IN (?,?)")){
                p.setString(1,STAGE);p.setString(2,REFERENCE);
                try(ResultSet r=p.executeQuery()){if(!r.next()||r.getInt(1)!=0)throw new IllegalStateException("Unexpected staged executable schema object.");}
            }
        }
        // Database defaults also form part of independent restore identity.
        try(PreparedStatement p=db.prepareStatement("SELECT DEFAULT_CHARACTER_SET_NAME,DEFAULT_COLLATION_NAME FROM information_schema.SCHEMATA WHERE SCHEMA_NAME IN (?,?) ORDER BY SCHEMA_NAME")){
            p.setString(1,STAGE);p.setString(2,REFERENCE);
            try(ResultSet r=p.executeQuery()){
                if(!r.next())throw new IllegalStateException("Stage schema missing.");
                String charset=r.getString(1),collation=r.getString(2);
                if(!r.next()||!charset.equals(r.getString(1))||!collation.equals(r.getString(2))||r.next())throw new IllegalStateException("Stage and reference database defaults differ.");
            }
        }
    }
    private static void verifyConnection(Connection db,String uuid,String version) throws Exception {
        verifyConnectionIdentity(db,uuid,version);
        try(Statement s=db.createStatement();ResultSet r=s.executeQuery("SELECT GET_LOCK('investsmart-original-stage-rekey',0)")){
            if(!r.next()||r.getInt(1)!=1)throw new IllegalStateException("Another staging operator holds the lock.");
        }
    }
    private static String identifier(String name){
        if(!name.matches("[a-zA-Z0-9_]+"))throw new IllegalArgumentException("Unexpected schema identifier.");
        return "`"+name+"`";
    }
    private static void hashValue(MessageDigest digest,byte[] bytes){
        digest.update(ByteBuffer.allocate(4).putInt(bytes==null?-1:bytes.length).array());
        if(bytes!=null)digest.update(bytes);
    }
    /** Order-independent, null-safe, byte-framed digest of all table definitions and selected columns.
     * Full snapshot excludes only the stage marker. Protected snapshot excludes explicitly mutated fields
     * and rows in the two cleared session tables. No row, secret or intermediate digest is emitted. */
    private static Map<String,String> snapshot(Connection db,String schema,boolean projected) throws Exception {
        if(!Set.of(STAGE,REFERENCE).contains(schema))throw new IllegalArgumentException("Unknown stage schema.");
        Map<String,String> hashes=new TreeMap<>();
        List<String> tables=new ArrayList<>();
        try(PreparedStatement p=db.prepareStatement("SELECT TABLE_NAME,ENGINE,TABLE_TYPE FROM information_schema.TABLES WHERE TABLE_SCHEMA=? ORDER BY TABLE_NAME")){
            p.setString(1,schema);try(ResultSet r=p.executeQuery()){while(r.next()){
                if(!"BASE TABLE".equals(r.getString(3))||!"InnoDB".equalsIgnoreCase(r.getString(2)))throw new IllegalStateException("Non-InnoDB or unexpected staged view.");
                String table=r.getString(1);
                if("security_key_epoch".equals(table)){if(REFERENCE.equals(schema))throw new IllegalStateException("Independent reference already has an epoch.");continue;}
                tables.add(table);
            }}
        }
        if(tables.isEmpty()||!tables.containsAll(List.of("users","admin_credentials","passkey_credentials","settlement_accounts","settlement_obligations","security_events","security_alerts","admin_audit","phone_sessions","trusted_device_locks")))throw new IllegalStateException("Incomplete staged schema.");
        for(String table:tables){
            String qualified=identifier(schema)+"."+identifier(table);
            MessageDigest tableDigest=MessageDigest.getInstance("SHA-256");
            try(Statement p=db.createStatement();ResultSet r=p.executeQuery("SHOW CREATE TABLE "+qualified)){
                if(!r.next())throw new IllegalStateException("Missing staged DDL.");
                hashValue(tableDigest,r.getBytes(2));
            }
            // Cleared session tables still have their definitions compared, but not their deleted rows.
            if(!(projected&&Set.of("phone_sessions","trusted_device_locks").contains(table))){
                List<String> rows=new ArrayList<>();
                try(Statement p=db.createStatement();ResultSet r=p.executeQuery("SELECT * FROM "+qualified)){
                    ResultSetMetaData metadata=r.getMetaData();List<Integer> selected=new ArrayList<>();
                    for(int i=1;i<=metadata.getColumnCount();i++){
                        String col=metadata.getColumnName(i);
                        if(!projected||!MUTABLE_COLUMNS.getOrDefault(table,Set.of()).contains(col)){
                            selected.add(i);hashValue(tableDigest,col.getBytes(StandardCharsets.UTF_8));
                        }
                    }
                    if(selected.isEmpty())throw new IllegalStateException("Empty protected projection.");
                    while(r.next()){MessageDigest row=MessageDigest.getInstance("SHA-256");for(int index:selected)hashValue(row,r.getBytes(index));rows.add(HexFormat.of().formatHex(row.digest()));}
                }
                Collections.sort(rows);
                for(String row:rows)hashValue(tableDigest,HexFormat.of().parseHex(row));
            }
            hashes.put(table,HexFormat.of().formatHex(tableDigest.digest()));
        }
        return hashes;
    }
    private static void verifyInvalidation(Connection db)throws Exception {
        for(String query:List.of(
            "SELECT COUNT(*) FROM auth_actions WHERE used=FALSE OR payload IS NOT NULL",
            "SELECT COUNT(*) FROM phone_actions WHERE used=FALSE OR payload IS NOT NULL",
            "SELECT COUNT(*) FROM passkey_challenges WHERE used=FALSE OR request_cipher<>''",
            "SELECT COUNT(*) FROM auth_sessions WHERE revoked=FALSE",
            "SELECT COUNT(*) FROM phone_sessions",
            "SELECT COUNT(*) FROM trusted_device_locks")){
            try(Statement p=db.createStatement();ResultSet r=p.executeQuery(query)){if(!r.next()||r.getInt(1)!=0)throw new IllegalStateException("Stage transient invalidation mismatch.");}
        }
    }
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
                                "Stage migration requires an InnoDB table: " + table);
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
        try(PreparedStatement p=db.prepareStatement("SELECT id,key_tag,completed_at FROM security_key_epoch" + (lock ? " FOR UPDATE" : ""));
            ResultSet r=p.executeQuery()) {
            if(!r.next()||r.getInt(1)!=1)throw new IllegalStateException("Stage rekey epoch schema not installed.");
            String tag=r.getString(2); boolean completed=r.getTimestamp(3)!=null;
            if((tag!=null)!=completed||(tag!=null&&!tag.matches("[a-f0-9]{64}"))||r.next())throw new IllegalStateException("Invalid stage epoch state.");
            return tag;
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
    private static void migrateCredentials(Connection db,Console console,byte[] old,byte[] next,RehearsalCredentials rehearsal) throws Exception {
        Set<String> allReplacementHashes=new HashSet<>();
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
                    char[] token=rehearsal!=null?rehearsal.takeToken():console.readPassword("New securely stored 43-character recovery token for "+table+" user "+id+" #"+(i+1)+" (hidden): ");
                    if(token==null)throw new IllegalStateException("Recovery replacement missing.");
                    try {
                        String value=new String(token);
                        if(!value.matches("[A-Za-z0-9_-]{43}")||Base64.getUrlDecoder().decode(value).length!=32)
                            throw new IllegalStateException("Recovery token requires 32 random bytes in canonical base64url.");
                        if(!Base64.getUrlEncoder().withoutPadding().encodeToString(Base64.getUrlDecoder().decode(value)).equals(value))
                            throw new IllegalStateException("Recovery token is not canonical.");
                        if(oldUnique.contains(fp(value,old)))throw new IllegalStateException("Previously issued recovery token cannot be reused.");
                        String hashed=fp(value,next);
                        if(!allReplacementHashes.add(hashed))throw new IllegalStateException("Duplicate replacement recovery token.");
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

    private static void rejectRehearsalFrame(byte[] bytes) {
        try{RehearsalCredentials accepted=parseRehearsal(bytes);accepted.clear();throw new AssertionError("Invalid frame accepted");}
        catch(IllegalArgumentException expected){}
    }
    private static void rehearsalSelfTest() throws Exception {
        byte[] packet=new byte[REHEARSAL_BYTES];
        for(int i=0;i<11;i++){
            packet[i*44]=(byte)i;
            Arrays.fill(packet,i*44+1,i*44+44,(byte)'A');
            packet[i*44+1]=(byte)('A'+i);
        }
        RehearsalCredentials c=parseRehearsal(packet);
        try {
            if(c.key()[0]!='A')throw new AssertionError("Key order");
            try{c.requireExhausted();throw new AssertionError("Unused tokens accepted");}catch(IllegalStateException expected){}
            for(int i=1;i<11;i++)if(c.takeToken()[0]!='A'+i)throw new AssertionError("Token order");
            c.requireExhausted();
            try{c.takeToken();throw new AssertionError("Excess consumption accepted");}catch(IllegalStateException expected){}
        } finally {c.clear();}
        if(c.key()[0]!=0)throw new AssertionError("Buffer not cleared");
        byte[] wire=new byte[REHEARSAL_BYTES];
        readRehearsalFrame(new java.io.ByteArrayInputStream(packet),wire);
        if(!Arrays.equals(packet,wire))throw new AssertionError("Pipe frame mismatch");
        for(int length:new int[]{0,packet.length-1,packet.length+1}){
            try{readRehearsalFrame(new java.io.ByteArrayInputStream(Arrays.copyOf(packet,length)),wire);throw new AssertionError("Interrupted/extra frame accepted");}
            catch(IllegalStateException expected){}
        }
        Arrays.fill(wire,(byte)0);
        rejectRehearsalFrame(Arrays.copyOf(packet,packet.length-1));
        rejectRehearsalFrame(Arrays.copyOf(packet,packet.length+1));
        byte[] bad=packet.clone();bad[44]=2;rejectRehearsalFrame(bad);
        bad=packet.clone();bad[1]='!';rejectRehearsalFrame(bad);
        bad=packet.clone();bad[43]='B';rejectRehearsalFrame(bad);
        bad=packet.clone();System.arraycopy(bad,1,bad,45,43);rejectRehearsalFrame(bad);
        if(!dpapiMode(new String[]{"--execute-original-stage","--inject-rollback","--dpapi-rehearsal"}))throw new AssertionError("Mode missing");
        for(String[] args:List.of(new String[]{"--execute-original-stage","--dpapi-rehearsal"},
                new String[]{"--dry-run-original-stage","--dpapi-rehearsal"},
                new String[]{"--inject-rollback","--dpapi-rehearsal"},
                new String[]{"--execute-original-stage","--inject-rollback","--dpapi-rehearsal","--commit"}))
            if(dpapiMode(args))throw new AssertionError("Unauthorized mode accepted");
        requireRehearsalPin(REHEARSAL_UUID,"9.7.2",REHEARSAL_BACKUP);
        for(String[] pins:List.of(new String[]{"00000000-0000-0000-0000-000000000000","9.7.2",REHEARSAL_BACKUP},
                new String[]{REHEARSAL_UUID,"8.4.13",REHEARSAL_BACKUP},
                new String[]{REHEARSAL_UUID,"9.7.2","0".repeat(64)})){
            try{requireRehearsalPin(pins[0],pins[1],pins[2]);throw new AssertionError("Wrong pin accepted");}
            catch(IllegalStateException expected){}
        }
        Arrays.fill(packet,(byte)0);Arrays.fill(bad,(byte)0);
        String syntheticUuid="11111111-1111-1111-1111-111111111111";
        requireActualPin(syntheticUuid,"9.7.2",REHEARSAL_BACKUP);
        for(String[] pins:List.of(new String[]{REHEARSAL_UUID,"9.7.2",REHEARSAL_BACKUP},
                new String[]{syntheticUuid,"8.4.13",REHEARSAL_BACKUP},
                new String[]{syntheticUuid,"9.7.2","0".repeat(64)},
                new String[]{"00000000-0000-0000-0000-000000000000","9.7.2",REHEARSAL_BACKUP})){
            try{requireActualPin(pins[0],pins[1],pins[2]);throw new AssertionError("Wrong actual pin accepted");}
            catch(IllegalStateException expected){}
        }
        if(!actualDpapiMode(new String[]{"--execute-original-stage","--dpapi-actual-stage"}))throw new AssertionError("Actual mode missing");
        for(String[] args:List.of(new String[]{"--execute-original-stage","--inject-rollback","--dpapi-actual-stage"},
                new String[]{"--execute-original-stage","--dpapi-rehearsal"},
                new String[]{"--dry-run-original-stage","--dpapi-actual-stage"}))
            if(actualDpapiMode(args))throw new AssertionError("Unexpected actual mode accepted");
        if(actualApproval("APPROVE",syntheticUuid,REHEARSAL_BACKUP).equals(actualApproval("COMMIT",syntheticUuid,REHEARSAL_BACKUP))
            ||!actualApproval("VERIFY",syntheticUuid,REHEARSAL_BACKUP).equals("VERIFY ACTUAL STAGE "+syntheticUuid+" "+REHEARSAL_BACKUP))
            throw new AssertionError("Actual approval separation failed");
        System.out.println("PASS: rehearsal and actual custody mode/identity/approval, frame, encoding, ordering, duplicate, exhaustion and cleanup guards");
    }

    private static void selfTest() throws Exception {
        rehearsalSelfTest();
        String sentinel="synthetic-secret-never-emit";
        Exception[] failures={
            new javax.crypto.AEADBadTagException(sentinel),
            new SQLException(sentinel,"28000"),
            new SQLException(sentinel,"08001"),
            new SQLException(sentinel,sentinel),
            new SQLException(sentinel),
            new java.io.IOException(sentinel),
            new IllegalArgumentException(sentinel),
            new IllegalStateException(sentinel),
            new Exception(sentinel,new IllegalStateException(sentinel))
        };
        String[] categories={"CIPHERTEXT_AUTHENTICATION","SQL_AUTHENTICATION","SQL_CONNECTION",
            "SQL_FAILURE","SQL_FAILURE","IO_FAILURE","INPUT_REJECTED","GUARD_REJECTED","UNCLASSIFIED"};
        int diagnosticChecks=0;
        for(Phase phase:Phase.values()) for(int i=0;i<failures.length;i++){
            String actual=diagnostic(phase,failures[i]);
            if(!actual.equals("DIAGNOSTIC: phase="+phase.name()+" category="+categories[i])
                    ||actual.contains(sentinel))throw new AssertionError("Unsafe diagnostic");
            diagnosticChecks++;
        }
        System.out.println("PASS: "+diagnosticChecks+" sanitized diagnostic checks");
        requireTarget(URL);
        for(String supported:List.of("8.4.0","8.4.13","9.7.2")) verifyServerVersion(supported,supported);
        for(String rejected:List.of("","8.0.42","8.4.","8.4.fake","9.7","9.7.1","9.7.3","9.7.2-custom","9.8.0")) {
            try{requireServerVersion(rejected);throw new AssertionError("Unsupported version accepted");}catch(IllegalArgumentException expected){}
        }
        try{verifyServerVersion("9.7.2","8.4.13");throw new AssertionError("Version mismatch accepted");}catch(IllegalStateException expected){}
        try{verifyServerVersion("8.4.13","8.4.0");throw new AssertionError("Patch mismatch accepted");}catch(IllegalStateException expected){}
        System.out.println("PASS: 14 explicit server-version policy checks");
        for(String forbidden:List.of("jdbc:mysql://127.0.0.1:3306/investsmart","jdbc:mysql://127.0.0.1:13309/investsmart","jdbc:mysql://127.0.0.1:13311/investsmart_rekey_disposable","jdbc:mysql://127.0.0.1:13312/investsmart_rekey_disposable",URL+"?allowMultiQueries=true")){
            try{requireTarget(forbidden);throw new AssertionError("Forbidden target accepted");}catch(IllegalArgumentException expected){}
        }
        Path synthetic=Files.createTempFile("stage-rekey-selftest-", ".txt");
        try{Files.writeString(synthetic,"synthetic backup test");String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(synthetic)));verifyBackup(synthetic,hash);
            try{verifyBackup(synthetic,"0".repeat(64));throw new AssertionError("Wrong backup accepted");}catch(IllegalArgumentException expected){}
        }finally{Files.deleteIfExists(synthetic);}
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
