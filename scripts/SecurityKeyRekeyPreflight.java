import java.io.Console;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** Read-only owner-local preflight. Intentionally has NO mutation/activation option. */
public final class SecurityKeyRekeyPreflight {
    private static final SecureRandom RNG = new SecureRandom();
    private static final String[][] CIPHERS = {
        {"admin_credentials", "secret_cipher"},
        {"phone_credentials", "secret_cipher"},
        {"mail_outbox", "body_cipher"},
        {"auth_actions", "payload"},
        {"phone_actions", "payload"},
        {"passkey_challenges", "request_cipher"}
    };
    private SecurityKeyRekeyPreflight() {}

    public static void main(String[] args) {
        if (args.length == 1 && "--self-test".equals(args[0])) {
            try { selfTest(); System.out.println("PASS: isolated crypto preflight self-tests (no database accessed)."); }
            catch (Exception failure) { System.err.println("FAIL: isolated crypto self-test."); System.exit(1); }
            return;
        }
        if (args.length != 1 || !("--dry-run".equals(args[0]) || "--dry-run-disposable".equals(args[0]))) {
            System.err.println("Only --dry-run, --dry-run-disposable and --self-test are available. Key mutation is intentionally unavailable.");
            System.exit(2); return;
        }
        Console console = System.console();
        if (console == null) { System.err.println("An interactive system console is required; do not pass secrets through arguments."); System.exit(2); return; }
        char[] old = console.readPassword("Current locally preserved encryption key (hidden): ");
        if (old == null || old.length == 0) { System.err.println("Missing key."); System.exit(2); return; }
        byte[] key = null;
        try {
            key = derive(old);
            String url = requireEnv("DB_URL"), username = requireEnv("DB_USERNAME"), password = requireEnv("DB_PASSWORD");
            // Owner's original local MySQL only. No Docker/test/remote server and no URL parameters.
            boolean disposable = "--dry-run-disposable".equals(args[0]);
            boolean allowed = disposable
                ? "jdbc:mysql://127.0.0.1:13311/investsmart_rekey_disposable".equals(url)
                : ("jdbc:mysql://127.0.0.1:3306/investsmart".equals(url)
                    || "jdbc:mysql://localhost:3306/investsmart".equals(url));
            if (!allowed)
                throw new IllegalArgumentException("Only the selected exact loopback database is permitted.");
            DriverManager.setLoginTimeout(10);
            try (Connection connection = DriverManager.getConnection(url, username, password)) {
                connection.setReadOnly(true);
                connection.setAutoCommit(false);
                try {
                    int cipherCount = 0;
                    for (String[] target : CIPHERS) {
                        int checked = 0;
                        try (Statement statement = connection.createStatement();
                             ResultSet rows = statement.executeQuery("SELECT " + target[1] + " FROM " + target[0])) {
                            while (rows.next()) {
                                String value = rows.getString(1);
                                if (value == null || value.isBlank()) continue;
                                decrypt(value, key);
                                checked++;
                            }
                        }
                        cipherCount += checked;
                        System.out.println("Checked encrypted values " + target[0] + "." + target[1] + ": " + checked);
                    }
                    int passkeys = verifyFingerprints(connection, key, "passkey_credentials");
                    int phones = verifyFingerprints(connection, key, "phone_credentials");
                    int registeredHandles = verifyHandles(connection, "passkey_credentials")
                        + verifyHandles(connection, "phone_credentials");
                    int adminCodeHashes = verifyRecoveryFormat(connection, "admin_credentials");
                    int phoneCodeHashes = verifyRecoveryFormat(connection, "phone_credentials");
                    int adminRecoveries = countNonEmpty(connection, "admin_credentials", "recovery_hashes");
                    int phoneRecoveries = countNonEmpty(connection, "phone_credentials", "recovery_hashes");
                    int events = count(connection, "security_events"), alerts = count(connection, "security_alerts");
                    int sessions = count(connection, "auth_sessions");
                    int mailLinks = count(connection, "mail_action_links");
                    int deviceLocks = count(connection, "trusted_device_locks");
                    int phoneSessions = count(connection, "phone_sessions");
                    int transientActions = count(connection, "auth_actions") + count(connection, "phone_actions") + count(connection, "passkey_challenges") + count(connection, "phone_sessions");
                    System.out.println("PASS: old-key decryptability and credential fingerprints checked; encrypted values=" + cipherCount
                        + ", passkeys=" + passkeys + ", phone credentials=" + phones + ".");
                    System.out.println("Irreversible recovery-hash rows (admin/phone)=" + adminRecoveries + "/" + phoneRecoveries
                        + "; recovery code hashes (admin/phone)=" + adminCodeHashes + "/" + phoneCodeHashes
                        + "; stable WebAuthn handles=" + registeredHandles
                        + "; historical events/alerts=" + events + "/" + alerts
                        + "; sessions/transient rows=" + sessions + "/" + transientActions
                        + "; mail links/device locks/phone display sessions=" + mailLinks + "/" + deviceLocks + "/" + phoneSessions + ".");
                    System.out.println("BLOCKED: read-only inventory is NOT a rekey operation or authority to change the local encryption key."
                        + " Existing recovery codes, passkey user handles and historical security fingerprints need an approved continuity mechanism.");
                    connection.rollback();
                } finally { try { connection.rollback(); } catch (SQLException ignored) { /* read-only */ } }
            }
        } catch (Exception failure) {
            System.err.println("BLOCKED: preflight could not verify all fields. No database writes were requested."
                + " Check local schema, current key and connection privately; no detailed DB errors printed.");
            System.exit(1);
        } finally { Arrays.fill(old, '\0'); if (key != null) Arrays.fill(key, (byte) 0); }
    }

    private static String requireEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Private variable absent: " + name);
        return value;
    }
    static byte[] derive(char[] key) throws Exception {
        byte[] bytes = new String(key).getBytes(StandardCharsets.UTF_8);
        try { return MessageDigest.getInstance("SHA-256").digest(bytes); }
        finally { Arrays.fill(bytes, (byte) 0); }
    }
    static String decrypt(String ciphertext, byte[] key) throws Exception {
        byte[] bytes = Base64.getDecoder().decode(ciphertext);
        if (bytes.length < 29) throw new IllegalArgumentException("Ciphertext length invalid.");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, Arrays.copyOfRange(bytes, 0, 12)));
        return new String(cipher.doFinal(Arrays.copyOfRange(bytes, 12, bytes.length)), StandardCharsets.UTF_8);
    }
    static String fingerprint(String text, byte[] key) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
    }
    private static int verifyFingerprints(Connection c, byte[] key, String table) throws Exception {
        int found = 0;
        try (Statement statement = c.createStatement();
             ResultSet rows = statement.executeQuery("SELECT credential_id,credential_hash FROM " + table)) {
            while (rows.next()) {
                String expected = fingerprint(rows.getString(1), key);
                if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), rows.getString(2).getBytes(StandardCharsets.US_ASCII)))
                    throw new IllegalStateException("Credential identity mismatch.");
                found++;
            }
        }
        return found;
    }
    /** Verify canonical, stable per-user handles without exposing their values. */
    private static int verifyHandles(Connection c, String table) throws Exception {
        java.util.Map<Long, String> handles = new java.util.HashMap<>();
        int count = 0;
        try (Statement statement = c.createStatement();
             ResultSet rows = statement.executeQuery("SELECT user_id,user_handle FROM " + table)) {
            while (rows.next()) {
                long userId = rows.getLong(1);
                String handle = rows.getString(2);
                if (handle == null || !handle.matches("[A-Za-z0-9_-]{43}"))
                    throw new IllegalStateException("Noncanonical WebAuthn user handle.");
                byte[] decoded = Base64.getUrlDecoder().decode(handle);
                if (decoded.length != 32 || !Base64.getUrlEncoder().withoutPadding().encodeToString(decoded).equals(handle))
                    throw new IllegalStateException("Malformed WebAuthn user handle.");
                String previous = handles.putIfAbsent(userId, handle);
                if (previous != null && !previous.equals(handle))
                    throw new IllegalStateException("Conflicting user handles.");
                count++;
            }
        }
        return count;
    }

    /** Recovery values are one-way HMACs. Inventory shape, never attempt inverse/rekey. */
    private static int verifyRecoveryFormat(Connection c, String table) throws Exception {
        int total = 0;
        try (Statement statement = c.createStatement();
             ResultSet rows = statement.executeQuery("SELECT recovery_hashes FROM " + table)) {
            while (rows.next()) {
                String stored = rows.getString(1);
                if (stored == null || stored.isBlank()) continue;
                String[] hashes = stored.split(",", -1);
                java.util.Set<String> unique = new java.util.HashSet<>();
                for (String value : hashes) {
                    if (!value.matches("[0-9a-f]{64}") || !unique.add(value))
                        throw new IllegalStateException("Invalid or duplicated recovery hash.");
                    total++;
                }
            }
        }
        return total;
    }

    private static int countNonEmpty(Connection c, String table, String column) throws SQLException {
        try (Statement statement = c.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM " + table + " WHERE " + column + " IS NOT NULL AND " + column + "<>''")) {
            rows.next(); return rows.getInt(1);
        }
    }
    private static int count(Connection c, String table) throws SQLException {
        try (Statement statement = c.createStatement(); ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rows.next(); return rows.getInt(1);
        }
    }
    private static String encryptForTest(String plaintext, byte[] key) throws Exception {
        byte[] nonce = new byte[12]; RNG.nextBytes(nonce);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
        return Base64.getEncoder().encodeToString(ByteBuffer.allocate(12 + plaintext.getBytes(StandardCharsets.UTF_8).length + 16)
            .put(nonce).put(c.doFinal(plaintext.getBytes(StandardCharsets.UTF_8))).array());
    }
    private static void selfTest() throws Exception {
        byte[] old = derive("synthetic-OLD-key-for-tests-only".toCharArray());
        byte[] wrong = derive("synthetic-NEW-key-for-tests-only".toCharArray());
        String cipher = encryptForTest("synthetic MFA fixture", old);
        if (!"synthetic MFA fixture".equals(decrypt(cipher, old))) throw new AssertionError("Roundtrip failed");
        boolean wrongRejected = false;
        try { decrypt(cipher, wrong); } catch (AEADBadTagException expected) { wrongRejected = true; }
        if (!wrongRejected) throw new AssertionError("Wrong key was accepted");
        byte[] bad = Base64.getDecoder().decode(cipher); bad[bad.length - 1] ^= 1;
        boolean tamperedRejected = false;
        try { decrypt(Base64.getEncoder().encodeToString(bad), old); } catch (AEADBadTagException expected) { tamperedRejected = true; }
        if (!tamperedRejected) throw new AssertionError("Tampered cipher was accepted");
        if (fingerprint("synthetic credential", old).equals(fingerprint("synthetic credential", wrong)))
            throw new AssertionError("Keyed fingerprints did not rotate");
        Arrays.fill(old, (byte) 0); Arrays.fill(wrong, (byte) 0);
    }
}
