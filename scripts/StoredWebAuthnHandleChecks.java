import com.example.investsmart.security.StoredWebAuthnHandle;
import java.util.Base64;
import java.util.List;
import java.util.Arrays;

/** Standalone JDK21 regression, synthetic handles only. No Spring/MySQL dependencies. */
public final class StoredWebAuthnHandleChecks {
    private static int checks;
    private static String handle(int seed) {
        byte[] raw = new byte[32];
        Arrays.fill(raw, (byte) seed);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    }
    private static void same(String expected, String actual) {
        if (!expected.equals(actual)) throw new AssertionError("Handle selection mismatch");
        checks++;
    }
    private static void rejects(Runnable action) {
        try { action.run(); throw new AssertionError("Invalid stored handle accepted"); }
        catch (IllegalStateException | IllegalArgumentException rejected) { checks++; }
    }
    public static void main(String[] args) {
        String old = handle(1), next = handle(2), third = handle(3);
        same(next, StoredWebAuthnHandle.choose(List.of(), next)); // first registration
        same(old, StoredWebAuthnHandle.choose(List.of(old), next)); // key rotated
        same(old, StoredWebAuthnHandle.choose(List.of(old, old), next)); // multiple passkeys
        same(next, StoredWebAuthnHandle.choose(List.of(next), next));
        rejects(() -> StoredWebAuthnHandle.choose(List.of(old, third), next));
        rejects(() -> StoredWebAuthnHandle.choose(Arrays.asList((String)null), next));
        rejects(() -> StoredWebAuthnHandle.choose(List.of(""), next));
        rejects(() -> StoredWebAuthnHandle.choose(List.of("abcd"), next));
        rejects(() -> StoredWebAuthnHandle.choose(List.of(old + "="), next));
        rejects(() -> StoredWebAuthnHandle.choose(List.of(old.substring(0,42) + "*"), next));
        rejects(() -> StoredWebAuthnHandle.choose(null, next));
        rejects(() -> StoredWebAuthnHandle.choose(List.of(old), ""));
        System.out.println("PASS: " + checks + " persisted WebAuthn user-handle guards.");
    }
}
