# Owner-local backup and credential remediation — 16 December 2026

## Scope and evidence

This evidence-only checkpoint records the original owner-local IntelliJ installation, not the disposable Docker test, separate private-market installation, or a production host. No credential values, account identities, screenshots, raw logs, backup filenames/locations or hashes of secrets are published. Local backup and configuration contents were not accessed by GPT. Source review pinned to a65cf97b90807fabb20128fa1b95360e20f5e0eb.

| Item | Disposition and basis |
|---|---|
| Database backup and restore | PASS, owner-reported 77/77 tables restored and zero row-count differences; not independent row-by-row data comparison. |
| AES-256 archive, integrity and decrypted SQL digest | PASS, owner-reported encryption/archive test; terminal screenshot confirms decrypted SQL SHA-256 matched original and archive SHA-256 generated. |
| Separate protected copy and password custody | Owner confirmed separate encrypted copy; password-manager custody instructed, exact archive location and recovery material intentionally private. Not independently inspected. |
| Original database identity | Owner terminal showed MySQL 9.7.2, local port 3306, original investsmart schema, root account; Docker private/test ports remain separate. |
| MySQL root rotation | Owner confirmed rotation and application setting update; subsequent startup log showed Hikari connection and JDBC original schema, app started in 9.891 s. No old-password rejection evidence or independent secret inspection. |
| Private configuration | Local terminal showed application-local.properties ignored and untracked; final status showed no modified tracked files, only untracked dependency directory. Path check is not full content/history clearance. |
| Active profiles | Owner startup log confirms local and local-market-preview. Preview file screenshot shows no signing/encryption override. |
| Encryption-key separation | Source SecurityCrypto uses explicit key or jwt.secret fallback. Owner preserved old effective value as an explicit independent encryption property and reported successful existing user/admin MFA, wallet and portfolio checks. Retained material must remain recoverable privately. |
| JWT signing rotation | Owner confirmed new random signing secret, retained encryption value, restart and repeated functional checks. Old JWT rejection not separately demonstrated. |
| Gmail SMTP | Owner confirmed replacement, private configuration update, successful email delivery and old app-password revocation. No independent provider-side revocation test. |
| Upstox | Prior conversation reports token rotation; old credential revocation/expiry not independently established in this checkpoint. Do not reproduce or test old tokens. |
| Release package | Existing validated manifest and 101 payload checks retained, exact source 97677ce12f7132a972ac10236ac5fab21b0482ad; owner-local bytes not independently rehashed. |

## Current bounded source verification

At the pinned work-branch tree, 1091 tracked blobs, complete recursive inventory, zero matching paths under the actual privateReleasePath predicate, zero symlinks and zero submodules. This is a static path inventory, not a secret-content scan. Compared with the exact validated package source tree: eight changed/added paths, seven Markdown files and one evidence JSON; no runtime, test, schema or release-tool source difference. Reuse prior scoped runtime evidence; do not repackage or repeat passing tests solely because of these documentation changes. Canonical frozen matrix: 77 baseline complete rows and 33 distinct residual rows (23 partial, 10 open); prior 110 total retained.

## SEC-03 disposition

Owner-local backup and credential-remediation actions are recorded complete within the above evidence limits. Overall SEC-03 remains OPEN. Historical public-main scratch exposure and unknown historic copies/access remain separate; existing dummy/non-reuse attestations remain, no reason to repeat questions or test old secrets. No history rewrite, visibility change, public release or new CI requested.

Residuals: verify old provider credential invalidity by owner/provider records where applicable (without replay), assess any evidence that the retained former JWT secret itself was exposed; if confirmed, a reviewed encryption migration and recoverable key-version plan is required, not an immediate key swap. The old key remains necessary for existing encrypted factors and associated fingerprints. Verify recoverable key custody with matching backup generations before disaster recovery. Original local app uses root; production requires a distinct least-privilege app DB account. The local database listener was observed on wildcard address, not proof of external reachability: local firewall/actual ingress not certified. Dev-only generated authentication warning appeared in startup log; do not treat local launch as production security acceptance. Production secrets/host not provisioned. These remain explicit limitations, not new claims of compromise. Do not change runtime config or keys, repeat verified owner actions, or provision production under this checkpoint.

## Bounded pre-Quant stop and next gate

Prior 97 core MySQL, 1119 executed backend/125 conditional skips, 13 supplemental, 35/35 scoped futures and validated release evidence are retained at their tested scope, not summed as unique cases. No new application defect demonstrated in this session. Under the approved scope freeze, no speculative feature expansion or redundant financial audit. Remaining read-only desktop checks: saved limit-history result and rendered futures/report totals; actual paper-only open/close requires separate owner consent, fresh quote, reviewed calendar through expiry, settled funds and market session. Do not initiate a transaction, install a synthetic calendar, fake freshness, or alter wallet. Source-backed final financial and physical-device acceptance remain open.

Post-exam P10 and separate explicit S0 implementation authorization remain mandatory. S0 is disconnected synthetic only with verified isolation; S1/L/P not authorized. Original acceptance 77 COMPLETE / 23 PARTIAL / 10 OPEN, no promotions. SEC-03 OPEN, production NO-GO, Quant/AI HOLD, C02 no replay, C03 offline, INR0. No application/financial source changes, no new tests executed, no deployment.
