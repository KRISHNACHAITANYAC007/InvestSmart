# Stage 4 operations and Stage 3 release gate — 14 December 2026

Stage 4 local operational preparation was verified using disposable fixtures. The production Compose and package-input candidate is `7a14ed741a3393f363a664e837c20b9358d80790`. Stage 3 runtime results remain scoped to `76f035a76597182ae2752599d16efb3fe0db9cb2`. The application, frontend runtime and MySQL schemas are unchanged. No archive has been certified against the new deployment configuration.

## Stage 3 audit gate

Rechecked the preserved clean Stage 3 worktree and [prior release evidence](PHASE3_LOCAL_RELEASE_EXECUTION_2026-12-14.md). The official registry HTTPS probe still reset before TLS. Retried the existing finalization entry point on the exact original checkout with a restricted environment. npm again exited nonzero before the TLS connection was established. The release output directory remains empty. The Stage 3 inspection archive is unchanged and remains explicitly unvalidated. No TLS, antivirus, firewall or dependency-check setting changed. Reuse the original exact-candidate CI zero-vulnerability audit as historical CI evidence. The required local audit remains incomplete. No third-party npm registry or stale audit was accepted.

When official npm HTTPS is reachable, the existing Stage 3 finalizer and verifier can finish the original candidate. The Stage 4 candidate carries changed Compose and packaging inputs. For that candidate, apply the successful audit to the matching unchanged lockfile, stage the changed inputs in a fresh package, verify its own archive and manifest, and carry forward the scoped runtime and Stage 4 configuration results. The previous inspection archive is not the Stage 4 artifact.

## Implemented and verified

- Production and private staging now explicitly use compressed Docker `local` logs with `max-size=10m` and `max-file=3` on MySQL, backend and web. Rendered all four source/portable and production/staging combinations. All twelve service-policy instances matched. Backend and MySQL remained unpublished, and the database network remained internal.
- Docker applied the declared logging options to a disposable, networkless MySQL 8.4.13 container. A second networkless fixture wrote approximately 41 MiB of generated stdout. The engine evicted the earliest marker and retained the newest marker. Both disposable containers were removed. No existing Compose services or volumes were recreated.
- The packaged [operations runbook](../../deploy/OPERATIONS.md) supplies backup integrity and retention, separate encryption-key custody, bounded logs and redaction, app/database health, enabled job monitoring, disk and volume checks, SMTP failure handling, security event monitoring and coordinated migration/rollback. For actual retention periods and alert thresholds, record the approved host policy and recovery objectives. There is no automated retention deletion.
- Ran all five runbook read-only operational queries against generated rows on networkless MySQL. They reported one T+1 job, one exhausted unsent mail, one generic delivery failure, one login failure and one unresolved high-severity alert. Zero sensitive fixture markers appeared in the result. TCP readiness was added to the scratch harness after its first run reached MySQL's init phase too early. The application and schema needed no correction.
- Verified an independent digest of a synthetic backup fixture, then changed its bytes and detected the mismatch. Reused the Stage 3 synthetic dump, restore, encrypted-factor and restart results. No new dump/restore or restart drill ran. Actual custody, backup storage, alert delivery and retention on the intended host remain pending.
- Affected Windows release and path-safety tests passed 18, with one POSIX-only filename check skipped and zero failures. Created a new local **inspection staging directory** using the Stage 4 allowlist and the byte-matched unchanged JAR and frontend assets. Verified 97 checksummed payloads, the new runbook in the manifest, and effective Compose settings for the staged production/staging configurations. Both readiness flags were false. No validated archive was emitted. The earlier archive was not used as packaging evidence for the change.

Verification helpers and generated evidence stay in the local Codex workspace. The operations verifier is `work/Verify-Stage4Operations.mjs`; the Stage 4 worktree contains `target/stage4/evidence-pRdDFX/summary.json`. Only sanitized evidence was published.

## Minimal Stage 5 desktop package

Use [P07](P07_MANUAL_TEST_GUIDE.md) and the existing accepted desktop evidence. Start with the exact locally approved candidate and an isolated, read-only synthetic owner session only where a protected check is required. Record the candidate, browser, exact action, expected result and sanitized observation.

1. Check signed-out protected routes and the still-outstanding pre-verification case if it is missing on this exact candidate. Inspect desktop native Chrome zoom, keyboard focus and error/empty states only where evidence remains missing or the surface changed. Use the browser matrix to record availability and the remaining untested cases.
2. On protected routes, use existing scoped C02 owner and financial evidence. Check outstanding read-only desktop behavior and, if the outstanding Admin overview 401 is in scope, distinguish a fresh authenticated response from an old console entry. Preserve previously verified Admin focus, ownership and cancellation. No financial or administrative mutation is needed for this package.
3. Publish the remaining desktop observations with their limits. Device testing stays deferred. Keep trusted-data-dependent P07 rows, authentication at the intended origin, and production-only checks open until their separate gates are satisfied.

## Remaining boundaries

Live npm TLS/audit blocks a validated package. Production-host backup schedule and key custody, real alert delivery and disk thresholds, production SMTP receipt, final hosting and TLS, owner bootstrap and trusted market-data/calendar authority remain unverified. SEC-03 stays OPEN. C03 stayed offline, C02 and retained volumes were preserved, no real database was touched, and spending was ₹0. Production remains NO-GO and Quant/AI remains on HOLD. Acceptance is **77 complete / 23 partial / 10 open** across all 110 original criteria.
