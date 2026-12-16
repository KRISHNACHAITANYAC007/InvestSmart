**16 December 2026 — owner-local backup and credential remediation recorded.** Owner evidence confirms restore of 77/77 tables with zero row-count differences, AES-256 archive/integrity and decrypted SHA-256 match, separate encrypted copy, MySQL root rotation and successful application reconnection, preserved explicit encryption key, new JWT signing secret, existing login/admin MFA/wallet/portfolio checks, Gmail app-password replacement/delivery/revocation and ignored/untracked local configuration. [Bounded evidence and residuals](https://github.com/KRISHNACHAITANYAC007/InvestSmart/blob/work/v3-progress-20261127/docs/preparation/PHASE3_LOCAL_BACKUP_SECURITY_CLOSURE_2026-12-16.md). Static work-branch inventory 1091 blobs, zero protected path matches; validated runtime source unchanged (only Markdown/evidence JSON delta). Owner attestations distinguished from terminal evidence. SEC-03 remains OPEN (historical exposure, provider revocation/key custody and applicable production/host requirements); no repeat credential rotations or backup tests requested. Remaining desktop limit/report evidence and separately authorized market-session paper lifecycle; post-exam P10 and explicit S0 authorization pending. Frozen 77/23/10, production NO-GO, Quant/AI HOLD, INR0. No runtime changes or new tests.

**16 December 2026 — bounded independent pre-Quant closure and owner-local desktop evidence.** Owner screenshots confirm selected NIFTY catalog, historical chart, D5 non-executable five-level response, contract switch, after-hours last trade and initialized wallet read. Actual virtual order, limit history result and final rendered report totals remain pending. Static 110-row recount 77 COMPLETE/23 PARTIAL/10 OPEN, exact limit-schema parity and tracked-path guard checked; prior 35/35 futures and earlier financial evidence retained. Release tooling `71e0371` (4/4 exact Node tests PASS; Windows package NOT RUN) prepares isolated private exact-source freeze and required-container packaging. Credential rotation/SEC-03, actual backup/custody, final local package and separately authorized P10 remain open. [Consolidated evidence and owner handoff](https://github.com/KRISHNACHAITANYAC007/InvestSmart/blob/work/v3-progress-20261127/docs/preparation/PHASE3_PREQUANT_INDEPENDENT_CLOSURE_2026-12-16.md). Production NO-GO; Quant/AI HOLD; INR0.

# SEC-03 credential-exposure investigation

**10 December 2026 — scoped SEC-03 / Linux readiness:** [New evidence and disposition](docs/preparation/PHASE3_SEC03_CAPACITY_DISPOSITION.md): public main still contains the historical protected scratch file (10 distinct JWT-shaped values with past expiry claims, two distinct password values, loopback-only context); owner dummy/no-reuse/no-current-account confirmations retained; no active compromise established. Reviewed all 225 run metadata records and 11 selected job logs (zero credential-pattern matches), prior 51-artifact inventory unchanged in count/size. Exact 5ab6592 three CI successes confirmed, complete trees have 867 identical non-Markdown blobs and zero protected paths on work branch. Active manual Linux workflow verified, synthetic-only isolation controls reviewed, public standard compute free under existing zero-budget restriction. Production custody not provisioned; overall SEC-03 OPEN, isolated synthetic technical readiness conditional GO, operational HOLD pending scoped owner acknowledgment/approved exact work-branch snapshot; no dispatch tool, no benchmark or new CI. See canonical DEPLOYMENT_CHECKLIST.md. Frozen 77/23/10 of 110, production NO-GO, Quant/AI hold preserved.

Reviewed 2026-11-16. **Local investigation completed within the scope below; SEC-03 remains BLOCKED. Release totals remain 7 PASS / 2 FAIL / 17 BLOCKED.** This is not evidence that an account was compromised, nor clearance that all credentials are safe.

## Fresh evidence

| Check | Result |
| --- | --- |
| Current tracked/nonignored text | 74 pattern indicators: 51 JWT occurrences, 21 password fields, 2 secret properties |
| HTTP scratch file | 51 JWT occurrences representing 14 distinct tokens; 20 password fields representing 2 distinct password values across current/reachable history |
| Locally reachable history | 2 commits, 107 reviewed blobs; 67 indicators (47 JWT occurrences and 20 password fields), confined to `src/main/java/com/example/investsmart/test.http` |
| Scratch blob versions with findings | 1 historical blob; current working copy also reviewed |
| Expiry claims | All 14 distinct current/history tokens have numeric expiry claims in the past at review time; no unexpired/missing-expiry/malformed payloads found |
| Token authentication | Not attempted: payload decoding is not signature, issuer, session-state or service validation. All have email-shaped subjects; values were not returned. No provider-specific claim hint was detected; absence of a hint does not prove issuer identity |
| Request context | Credential occurrences associate with local-application requests, not a demonstrated external Upstox/SMTP/GitHub credential. This is contextual attribution, not authenticated issuer identification |
| Local literal password reuse | One existing named private settings file compared in memory; no exact exposed-password match. No database, service, process environment, vault or external account tested |
| Other current indicators | One documentation SMTP-password placeholder indicator, one scanner-test password fixture, one test-profile signing-secret indicator. These are not evidence of exposed live SMTP/signing credentials; they must not be adopted for production |
| Remotes | One configured GitHub remote and one local remote-tracking ref. Visibility, current remote contents, push/publication history and access by others unverified; no fetch or external request performed |
| Scanner redaction tests | `node --test scripts/check-secret-exposure.test.mjs`: 3/3 PASS |

Occurrence counts are not distinct credential counts. JWT expiry does not expire passwords. Expired bearer claims do not clear earlier exposure or password reuse. The two password values cannot be declared inactive from text alone.

## Scope and limits

Ran the existing `node scripts/check-secret-exposure.mjs target/sec03-current-history-review.json`. Findings contain paths, line numbers, kinds and blob identifiers only. A separate in-memory review decoded expiry claims and compared literal values without writing those values, payloads, subjects, hashes of passwords or account identities. Aggregate evidence: `target/sec03-expiry-reuse-summary.json`.

Scanner scope is current tracked/nonignored text and locally reachable Git blobs up to 2 MiB. The binary image was skipped. No unknown-secret guarantee is possible with pattern matching. The targeted private comparison checked only existing files among application-local properties and named local environment files; it is not a private-file or environment-wide audit. Reflog-only/unreachable objects, Git LFS payloads, remote-only branches/tags, forks, clones, caches, messages, CI artifacts and published archives were not certified. A remote-tracking reference does not prove the current scratch file was pushed or that the remote is public.

No credential was submitted to any endpoint, no login attempted, no live key/session rotated or revoked, no database accessed, no scratch/private file changed or removed, no Git history rewritten and no push/deployment/benchmark performed. Only redacted evidence and investigation documentation were written.

## Closure decision

Local automatic tasks are complete for this bounded investigation: inventory, current/reachable history scanning, expiry-claim classification, contextual service classification, limited exact-reuse comparison and scanner verification. Evidence cannot establish password reuse outside the checked settings or active account state.

SEC-03 cannot close until the credential owner privately confirms affected-account/password remediation or verified inactivity, assesses remote/sharing exposure, and supplies evidence for production secret separation and recoverable key custody. Existing historical artifact scans apply only to their own old candidate; the changed frontend has not received a fresh full candidate clearance. No gate is promoted by this review.

Precise personal actions and safe completion format are maintained **only in DEPLOYMENT_CHECKLIST.md, manual step 2 (SEC-03)**. Credential changes can sign out accounts or interrupt integrations and require separate approval; this investigation does not authorize them. Do not rotate the application encryption key as an incident shortcut: retained factors and encrypted mail depend on it. There is no evidence here requiring blanket rotation of every provider key or signing/encryption key.

Do not proceed to benchmark or hosting setup until this review's unresolved private confirmations are addressed, in accordance with the user's sequencing instruction.

## Current-file attribution clarification - 2026-11-29

User-requested in-memory inspection of current local HTTP scratch finds20password fields representing2values, all in loopback InvestSmart requests, with7distinct identity strings (6email-shaped/1not). No identities/values/payloads stored in this report. Request strings do not establish account existence/activity. An email field in an InvestSmart request is an application login identifier, not proof of an email-provider credential. No login/HTTP request submitted, live credential/state checked or external reuse verified. Historical scope not rescanned; SEC-03 remains open under canonical owner steps.
