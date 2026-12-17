# InvestSmart — 17 December 2026 SEC-03, equity paise and NSE calendars: scoped execution

Repository branch: `work/v3-progress-20261127`; starting commit `da0a2e6174e017c69467c671f3ac67f91767b5ec`.
This document is evidence and handoff, **not permission to rotate the original key, activate calendars, trade or deploy**.
Original frozen 110-item matrix remains 77 COMPLETE / 23 PARTIAL / 10 OPEN; SEC-03 OPEN; production NO-GO; Quant/AI HOLD; mobile deferred; no additional paid services.

## Verified GitHub exact-commit CI evidence (completed 17 December)

- New isolated workflow [run 50018006768](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/50018006768) on source `3672dcd37891aaa85c679347f90c706c908da842`: **both jobs SUCCESS**. Offline job: exact checked-out Java21 sources compiled, protected paths guard PASS, old-key/new-key synthetic crypto self-tests PASS, 12/12 stored WebAuthn, 32/32 equity paise, 16/16 calendar parser, fixture SHA/tamper guard PASS and forbidden execution modes rejected. Backend job: `mvn -B -ntp -DskipTests compile test-compile` BUILD SUCCESS, targeted `SecurityIntegrationTests,PhoneVerificationTests,SettlementCalendarTests` BUILD SUCCESS, then full `-Dspring.profiles.active=test test`: **1297 discovered / 1162 executed PASS / 135 conditional SKIPPED / 0 failures / 0 errors, BUILD SUCCESS**. This is synthetic-profile Maven regression; skipped MySQL integration is not a database PASS.
- A separate existing comprehensive core workflow was independently triggered by the tick policy source update; do not equate its status to run 50018006768 or claim its MySQL/browser checks until that run finishes. Later documentation-only updates and loopback alias compatibility patch are not individually tested by this exact-source run; the latter is source-checked but awaits new workflow evidence.
- The migration harness has **never executed a real disposable MySQL restore/rekey test**; manual operator action below remains mandatory. The original owner's database and cryptographic key remain untouched.

## Security implementation and limitations

**Source-reviewed transaction guard (17 December, not a MySQL test):** `SecurityKeyRekeyDisposable` now checks that all eleven credential, session, and epoch tables it may write are existing InnoDB tables; nontransactional engines fail closed before any DML. The disposable epoch DDL now specifies `ENGINE=InnoDB`. Full restored-schema compatibility, transactional rollback and value-level financial parity remain unverified locally. The private canonical-row parity harness prepared in this chat is not evidence of an executed database comparison.


- The original standalone `scripts/SecurityKeyRekeyPreflight.java` now supports read-only `--dry-run-disposable` in addition to the existing owner-loopback `--dry-run` and synthetic `--self-test`. It verifies the existing AES-GCM fields, passkey/phone credential-id HMACs, canonical per-user WebAuthn handles, admin/phone recovery-hash syntax/uniqueness, and aggregate auth/session, mail-link and audit inventories. It prints only counts/status. Both database modes have exact loopback URL allowlists; no mutation option.
- `scripts/SecurityKeyRekeyDisposable.java` is a **standalone operator-supervised transactional rehearsal**, not the live migration. It accepts **only** `jdbc:mysql://127.0.0.1:13311/investsmart_rekey_disposable`, after an owner-created isolated restore with `scripts/security_rekey_disposable_epoch.sql` installed. It cannot connect to the original database. Requires an interactive console, hidden old/new keys and explicit operator confirmation. All DML is in a serializable transaction; failures roll back. `--inject-rollback` faults after credential changes for a negative test. The epoch tag guards repeat execution; new-key validation occurs before commit. No old-key fallback is installed.
- The rehearsal re-encrypts persistent admin/phone authenticator secrets and mail bodies; verifies registered WebAuthn handles stay canonical/unchanged; re-HMACs passkey and phone credential hashes; prompts for **new, independently generated and securely stored** recovery codes to replace irreversible hashes (never prints codes or persists plaintext); revokes sessions, phone display sessions, trusted-device locks and outstanding challenges/actions; preserves `security_events`, `security_alerts` and `admin_audit`. Historical HMAC keys remain in historical rows and are not silently reinterpreted using the new key. Financial tables are never written; selected financial and audit row counts are checked in transaction.
- **Not yet proven:** MySQL transaction rollback and repeat safety, restored-backup schema compatibility, JUnit/Spring compilation of affected authentication services, owner-account passkey authentication after migration, full value-level financial equality, and owner-local backup restoration. The operator must review credentials, account recovery and all record dependencies before considering original activation.
- **Critical remaining SEC-03 gate:** re-encryption does not replace the underlying TOTP secret itself. Potentially compromised admin and phone MFA seeds require authenticated, non-bypass re-enrollment and secure custody verification outside this rehearsal. A complete, independently verified live-key migration and explicit owner approval remain required. Do not use the disposable tool against the original DB or change `investsmart.security.encryption-key` because this tool exists.

### Bounded local checks and CI

Java 21 standalone tests completed locally on reconstructed source/byte-matched reviewed CSV fixtures:

- StoredWebAuthnHandleChecks: **12/12 PASS**.
- ReviewedNseCalendarIntegrationChecks: **16/16 PASS**, with actual `ReviewedCalendar` and `CalendarImportReview` parser contracts, exact checksums and tamper rejection.
- ConfirmedEquityPaiseChecks: **32/32 PASS**, NSE_EQ and BSE_EQ, with no trusted execution authority and F&O rejected.
- SecurityKeyRekeyDisposable: **synthetic AES-GCM roundtrip, wrong-key, tamper, HMAC differentiation PASS**; wrong CLI mode refused. These are **not** database rollback tests.

Exact GitHub checkout `javac`, targeted Maven and broader synthetic Maven checks are requested by `.github/workflows/sec03-review-20261217.yml`; report their run IDs, source SHA and eventual status separately, never predict a pass. Docker/MySQL restored-backup integration has **not run**, and no secrets or original database were transferred to CI.

**Disposable owner-local preconditions:** create a separate MySQL instance on IPv4 loopback port 13311 and an independently verified restore in a database literally named `investsmart_rekey_disposable`; verify the restore against the backup manifest; apply `scripts/security_rekey_disposable_epoch.sql` there only; stop all applications pointing to that disposable instance; use a private JDBC driver, and set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` locally without storing or sharing any secret. Compile/run `scripts/SecurityKeyRekeyDisposable.java` on a private Java 21 console. Start with `--self-test`, then `--dry-run-disposable`, then exercise `--execute-disposable --inject-rollback` and verify the clone remains byte-for-byte logically equivalent. Only after that and with securely generated replacement codes should a separate fresh disposable restore run `--execute-disposable` and repeat the same operation to verify idempotence. Compare audit and financial data independently. **Do not perform this against original data or run a production key rotation.**

## Market data tick-size scope

The 17-Dec Upstox developer clarification in `PHASE3_WEBAUTHN_TICK_CONTINUITY_2026-12-17.md` identifies `tick_size` for NSE_EQ/BSE_EQ and the instrument JSON as **paise**, raw 5 = INR 0.05. Existing `ProvisionalEquityTickPolicy` already divides by 100 and is still `PROVISIONAL_SYNTHETIC_ONLY`; new tests cover this explicitly, including F&O rejection. No F&O unit assumption, broker permission, D5 order-book freshness, rate entitlement, data redistribution or real execution authority follows.

## NSE reviewed calendars and pending obligation

Official NCL/CMPT/76729 (Oct 6, 2026), Annexure A: 13-Nov normal T+1 trade has scheduled settlement 16-Nov. The existing exact-five-date November review-only CSV SHA-256 is `11fa0d7118f755843f586fd9d021be466be26d1c043e794b8bae290b0299e395`.

Official NCL/CMPT/77279 (Nov 4, 2026) confirms December F&O T+1 pairs, including 24-Dec→28-Dec and **29-Dec→30-Dec**. Existing reviewed 16–30 Dec F&O CSV SHA-256 is `f857b8d4739c2bfcc972c782801378ee56640bb5320b11d8464a3079365dfad4`. NSE/FAOP/68747 specifies last-Tuesday NIFTY expiry and shows **29 Dec 2026** for December's long-dated expiry; confirm actual selected instrument against a current contract master and intervening amendments. NSE December EQUITY calendar NCL/CMPT/77281 is identified, but its primary source remained inaccessible in this review; no speculative December EQUITY CSV was created.

The application's actual immutable CSV parser, CLI shape/expected hash and dates passed offline standalone tests. Import/activation **not** executed. No full exchange amendment scan is certified beyond retrieved dated sources. The owner-reported `NSE/EQUITY` obligation dated 13-Nov-2026 with INR 0 remaining credit remains **PENDING/unmodified**. Next owner operation is read-only reconciliation of obligation kind, source key, calendar version, expected date, cutoff, status and settled evidence, followed by separate owner-reviewed calendar approval. **Do not edit or force-settle the row.**

## Final stop conditions

No original DB access/key use/rotation, no security bypass or preserved old-key fallback, no real broker order, no calendar activation, no synthetic execution against the owner original, no production release and no Quant/AI entry. Disposable database acceptance, MFA secret replacement, restored-backup parity, actual app sign-in and final owner-local review are unresolved. Retain all existing evidence and frozen checklist statuses.
