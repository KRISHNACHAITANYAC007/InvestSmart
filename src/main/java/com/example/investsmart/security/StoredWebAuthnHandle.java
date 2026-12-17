package com.example.investsmart.security;

import java.util.Base64;
import java.util.List;

/**
 * Keeps WebAuthn user handles stable when the application encryption/HMAC key changes.
 * A previously registered authenticator has a persisted user_handle, which must
 * take precedence over an HMAC-derived handle. Never regenerate registered handles.
 *
 * Pure helper: no database access, no credentials, and no fallback for corrupt or
 * inconsistent stored identities.
 */
public final class StoredWebAuthnHandle {
    private StoredWebAuthnHandle() {}

    public static String choose(List<String> existingHandles, String newRegistrationHandle) {
        if (existingHandles == null) throw new IllegalArgumentException("Missing stored WebAuthn handle inventory.");
        String derived = validated(newRegistrationHandle);
        String persisted = null;
        for (String candidate : existingHandles) {
            String next = validated(candidate);
            if (persisted != null && !persisted.equals(next))
                throw new IllegalStateException("Conflicting persisted WebAuthn user handles.");
            persisted = next;
        }
        return persisted == null ? derived : persisted;
    }

    private static String validated(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_-]{43}"))
            throw new IllegalStateException("Invalid stored WebAuthn user handle.");
        try {
            byte[] raw = Base64.getUrlDecoder().decode(value);
            if (raw.length != 32 || !Base64.getUrlEncoder().withoutPadding().encodeToString(raw).equals(value))
                throw new IllegalStateException("Noncanonical WebAuthn user handle.");
            return value;
        } catch (IllegalArgumentException invalid) {
            throw new IllegalStateException("Invalid stored WebAuthn user handle.", invalid);
        }
    }
}
