# InvestSmart — WebAuthn handle continuity and Upstox equity tick clarification (17 Dec 2026)

## Implemented code correction

The existing `PasskeyService.userHandle` and `PhoneVerification.handle` re-derived WebAuthn `user_handle` from `SecurityCrypto.fingerprint("passkey-user:" / "phone-user:" + userId)` on each request. Changing the key would change the derived handle despite unchanged, previously registered authenticators. This is an identified prerequisite to key migration, **not** evidence that rotating the key is now safe.

The new pure `StoredWebAuthnHandle.choose` prefers exactly one consistent persisted 32-byte canonical base64url handle. Both services now query their own credential table for the user's persisted handle and return that exact identity for subsequent ceremonies, even if `SecurityCrypto` uses a new HMAC key. New registrations without a record continue to use the existing key-derived handle. Missing, malformed, noncanonical or conflicting persisted handles cause a hard failure rather than silent re-enrollment or fallback.

Standalone JDK 21 test `scripts/StoredWebAuthnHandleChecks.java` compiled and passed **12/12** synthetic checks covering first registration, original handle after simulated key rotation, multiple matching passkeys, conflicting handles, malformed/blank/invalid encoding, and missing inventories. Spring/JUnit/MySQL integration tests on the changed services **NOT RUN** in this environment (Maven unavailable); do not claim full app regression acceptance. No user credentials, old/new keys or original DB read/mutation.

**Still blocked:** Actual rekey of `passkey_credentials.credential_hash`, `phone_credentials.credential_hash`, encrypted MFA/phone/mail payloads; irreversible admin/phone recovery hashes, short-lived challenges, session/token invalidation, security event/alert HMAC correlation, backup/rollback and owner approval. Do not replace the key or modify stored credential rows merely because this handle correction is present. No new migration execution permission added.

## Upstox developer reply — quote-unit authority, not execution authority

On 17 Dec 2026, Upstox developer **Ketan** answered the user's private question in the [Upstox Community ticker clarification thread](https://community.upstox.com/t/api-ticker-clarification/19178/2), referring to [their prior clarification](https://community.upstox.com/t/19193): `tick_size` is in **paise**; raw `5` = **₹0.05**, identically for `NSE_EQ`, `BSE_EQ` and instrument JSON files. The user received the developer response by email at 13:54:46 IST. The original Upstox [Instrument Search API](https://upstox.com/developer/api-documentation/instrument-search/) and [Instrument files](https://upstox.com/developer/api-documentation/instruments/) identify the field as minimum price movement but do not themselves state the currency unit in the retrieved page summary. The direct written developer reply resolves that **specific** unit ambiguity.

Existing `ProvisionalEquityTickPolicy.preview` already uses `raw.movePointLeft(2)` and its offline `ProvisionalEquityTickChecks` cover `5\to 0.05` on both equity segments. No conversion change is needed. It remains provisional and **untrusted for order execution**: the developer reply does not establish instrument tradability, current tick changes, lot size, data entitlement, market-data freshness, tick units for FNO, order permissions or permission to redistribute data. The other questions in the owner's 14 Dec email about Analytics Token capability, D5 timestamps, shared rate limits, observation storage and private paper trading are **not answered** by this reply. Do not silently enable broker orders or change FNO tick policy.

## Evidence and gates

- Base GitHub branch checkpoint before this unit: `511274e29ae81bdcd8c2320d6c1492637966db7a`.
- New main files: `StoredWebAuthnHandle.java`, two localized modifications in `PasskeyService.java` and `PhoneVerification.java`.
- New synthetic test script: `scripts/StoredWebAuthnHandleChecks.java`, `javac` + `java` **PASS 12/12**, JDK 21; no backend Maven, MySQL, browser or application context test run.
- Owner original application and database were untouched.
- SEC-03 OPEN; no key migration, calendar activation or trading; 77 COMPLETE / 23 PARTIAL / 10 OPEN; production NO-GO; Quant/AI HOLD pending P10; INR0; C02 no replay, C03 offline.
