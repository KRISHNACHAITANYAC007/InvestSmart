# Final pre-Quant security closure checkpoint — 17 December 2026

Baseline source: `5e24df09d4972d47a898ab896b737cd41cf07e97`. Owner laptop databases and credential custody are inaccessible to the cloud checkout. No database mutation or secret retrieval was performed here.

## Evidence classification

| Check | Evidence and limitation |
|---|---|
| Backup restoration | Owner terminal shows source SHA-256 checked, 77 tables restored; epoch DDL adds one InnoDB table; encrypted archive custody reported, not independently opened. |
| Disposable rotation | Owner terminal shows successful commit, epoch set and post-rekey hash changed. Repeat returned already-committed and exact dump hash unchanged. Replacement key accepted and old/invalid key rejected according to owner transcript. |
| Rollback | Owner terminal shows entire ordered dump hash equal before/after failed injected attempt, epoch unset and old key still valid. Generic error does not prove exact injected location. Source places injection after credential updates; not execution evidence. |
| Financial and historical parity | Owner terminal shows 77 table-data dumps compared: 73 identical, admin_credentials/auth_actions/auth_sessions/passkey_credentials changed, 0 outside allowlist. Protected columns and invalidation reportedly pass. Does not prove live exchange authority. |
| Existing runtime | Owner reports isolated backend/frontend startup, admin password/TOTP, regular authentication, role boundary, regular-user passkey unlock, replacement recovery code use/reuse rejection. Physical-device re-enrollment not verified. |
| Prior exact CI | Run 50020612018, source 9d24608572476e94d0a3182abc22c7f5714ed578: 1297 discovered, 1162 passed, 135 skipped, no failures/errors. Do not attribute those counts to this candidate. |
| New source | Four focused Node tests passed (4 discovered/4 passed/0 failed/0 skipped). New five Spring integration methods, broader unit/integration/MySQL/browser/Docker/build checks remain unexecuted at this record. |

## MFA replacement design

Owner-only endpoints under /auth/mfa-replacement require a verified enrolled owner, active factor-completed non-revoked session, existing password and fresh unreplayed current TOTP. Owner row lock serializes replacement; challenge expires in five minutes and is tied to the initiating session. Only credential fingerprints for proposed recovery tokens are stored, together with an encrypted pending secret and session binding. Ten proposed recovery codes are delivered once before commit: owner must save them before confirming the new authenticator. They are NOT usable before commit. Cancel or expiry leaves the old seed/recovery hashes in place; discard proposed codes. Completion atomically changes secret, replay counter and recovery hashes, invalidates pending authentication challenges and revokes all owner sessions, writes an admin audit record, then clears the cookie. No authentication downgrade or regular-user passkey policy change.

If the completion response is lost, do not start another rotation blindly. Try fresh replacement TOTP with a new login challenge, or use a securely saved proposed code if activation is confirmed. If uncommitted, original authenticator remains valid (wait for next TOTP step); if challenge is abandoned wait for expiry. Never delete the original authenticator before successful replacement login.

## Original database rotation — **NOT AUTHORIZED OR IMPLEMENTED**

The disposable runner must continue to reject every original database target. Do not change its URL guard or reuse its keys/codes. A separate original-target tool requires independent source review and a successful disposable rehearsal of that exact tool, including wrong-target, fail-closed, rollback-at-known-point and idempotency checks, before approval. It must validate explicit host/port/schema/server identity and table engines, verify backup SHA and independently restored copy, enforce a maintenance/no-concurrent-writes barrier, bind authorization to the backup and target, use one transactional DML unit with epoch and parity assertions, reject unexpected schema or credential state, and avoid output of secrets. No automatic fallback or in-place rollback by switching old key against new data.

Operator gate sequence (not executable authorization):
1. Review exact migration implementation, threat model, lock/transaction strategy and change inventory. Owner explicitly approves exact target, source SHA and maintenance window.
2. Stop all writers, schedulers, backend processes and workers for the original DB; do not stop unrelated private-market or disposable containers. Establish and verify no active concurrent writer.
3. Freeze fresh consistent backup, encrypt it with separately held custody material, checksum it and perform independent restore on isolated MySQL. Compare tables, schema, canonical ordered data fingerprint, financial and audit baseline. Retain rollback backup and original key securely.
4. Generate a unique cryptographically random replacement encryption key and ten recovery tokens in owner-local secure custody, validate recoverability privately. Rotate separately exposed JWT, provider and SMTP secrets through their appropriate issuers; never send credentials to chat or Git. Preserve original key only in restricted rollback custody.
5. Run the reviewed original-target migration only after explicit owner authorization. Validate target identity and InnoDB before writes. Verify decryptability, persisted passkey user handles, fingerprints, recovery hashes, expected session/transient invalidation and transaction rollback at known fault marker in rehearsal first. At commit record epoch and exact authorized change inventory.
6. Compare all non-authorized table/column data against independently restored baseline; preserve historical events, alerts, audit and financial state. Recheck counts, ledger invariants, settlement obligations and account ownership. Fail on unexplained differences; no live trading.
7. Restart isolated application with new key and rotated credentials. Verify login/new TOTP replacement, old TOTP rejection, new/old recovery-code distinction and reuse rejection, session revocation, regular passkey continuity, administrator passkey denial, secure cookie/CSRF/CORS and restart persistence.
8. If verification fails, maintain no-write barrier and restore the verified original backup (not only a key change); verify restored data and original credentials privately. Reconcile any post-commit changes before restore. Release maintenance only after explicit acceptance.

## Frozen acceptance and deployment

No original acceptance IDs or statuses promoted. 77 COMPLETE / 23 PARTIAL / 10 OPEN. The reviewed NSE CSV fixtures are not full authoritative live settlement calendars. No new trusted exchange data, amendment/special-session results or provider entitlements were verified here; preserve calendar and market-data activation restrictions. Financial integrity evidence is the owner-supplied disposable parity scoped above and prior exact-source synthetic tests, not a complete new regression. Original rotation mechanism, exact-source CI, disposable MySQL/browser/physical MFA and full deployment regression remain required. Docker, MySQL, Maven and owner runtime unavailable in this cloud execution. Production NO-GO, SEC-03 OPEN, Quant/AI HOLD. Zero budget; no public deployment.
