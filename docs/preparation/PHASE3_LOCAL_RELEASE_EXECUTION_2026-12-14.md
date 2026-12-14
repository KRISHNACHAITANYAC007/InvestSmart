# Stage 3 local release execution — 14 December 2026

## 14 December 2026 — Stage 3 release gate closed for the original candidate

The official npm audit succeeded over validated HTTPS on the owner's mobile hotspot with zero vulnerabilities at every severity. Ran the preserved finalizer and independent archive verifier on exact candidate `76f035a76597182ae2752599d16efb3fe0db9cb2`. Maven and smoke were reused without reruns. The archive is `target/releases/InvestSmart-v2-0t9Vlh.tar.gz` in the Stage 3 worktree. Outer SHA-256 `cc9e8ed9fc78f7a49715cd6fea487a5c3ea35cc04c40df73c0aa0a97271a1373`. Independently verified 110 archive entries, all 96 payload hashes, 46 migrations and the original JAR digest. Readiness has `releasePackageValidated=true` and `productionLaunchApproved=false`. This archive is specific to the original Stage 3 candidate. The Stage 4 Compose/runbook candidate `7a14ed741a3393f363a664e837c20b9358d80790` retains its separate inspection evidence and needs its own archive. C03 stayed offline. Expenditure ₹0. Original acceptance remains 77 complete, 23 partial, 10 open.

**Local Docker/MySQL and required smoke passed. Release validation is blocked by the local npm audit connection.** The exact technical candidate was `76f035a76597182ae2752599d16efb3fe0db9cb2`. Starting documentation HEAD `f8873795fe6190c27a744f53746b886ed39d021f` adds eight documentation changes. Exact candidate CI remains green [core](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/49255143312), [supplemental database](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/49255143096), [full schema](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/49255143059).

## Windows execution

Used a clean detached worktree at the exact candidate. The IDE checkout and its existing untracked dependency directory were untouched. The host reported Windows 11 Home build 26300, 15.7 GiB RAM total and 2.2 GiB free at preflight, 55.9 GiB free disk before the run, Temurin Java 21.0.12, Node 24.19.0, npm 11.17.0, Maven wrapper 3.9.16, and Docker Desktop Linux Engine 29.9.3 with Compose 5.7.0. TCP 18443 was free. No user Maven or npm configuration file was present. The release command used a process-local environment allowlist and explicit desktop-linux context. Application secrets, provider credentials, unrelated database targets and opt-ins were excluded.

| Check | Actual local result |
|---|---|
| Original required-container entry point | `node scripts/build-v2-release.mjs --require-containers` completed Maven, inventory, Maven advisory and npm install stages. Exited at npm audit before building an archive. |
| Maven and Maven advisories | 1,031 passed, 125 skipped, no failures or errors. OSV scanned 143 Maven dependencies with zero findings. Preserved the first run logs. |
| Resumed frontend | Lint and production build passed, 177 API/auth tests passed. Resumed from the existing npm install in the generated frontend directory after checking its lockfile. |
| Release tooling on Windows | 80 passed, zero failures, one POSIX-only filename check skipped. Observed passing junction/linked ancestor, hard-link, private-path and complete checksum regressions. |
| npm audit | Multiple official-registry attempts, including the finalization gate, exited with a pre-handshake TLS reset. Independent Windows IPv4 curl and Docker Linux HTTPS requests reproduced the connection failure. npm status reported Security Audit operational. Exact-candidate CI independently recorded zero npm vulnerabilities. It remains prior CI evidence. This local gate produced no audit result and was kept closed. [npm audit endpoint documentation](https://docs.npmjs.com/cli/v11/commands/npm-audit/), [npm status](https://status.npmjs.org/). |

Ran the existing `node scripts/check-v2-containers.mjs` for the remaining required smoke steps once, keeping original Maven, installation and advisory results. No tracked implementation was changed. No capacity run, mobile/device test or C02 write was triggered.

## Smoke and retention evidence

- The smoke built and started both packaged production image recipes. Observed the backend healthy as `10001:10001` with a read-only root filesystem, a writable tmpfs for `/tmp` and zero published backend ports. Caddy published loopback TCP 18443 only. The synthetic MySQL port was loopback-only for the host integration harness. The database network was internal. MySQL 8.4.13 initialized the fresh application and security baselines.
- `MySqlReleaseTests` passed 6/6 with zero skips. The suite covers MySQL 8.4 schema, ownership/session authorization, paper trading and financing flows, concurrent withdrawals and duplicate posting protection. The smoke independently compared fresh settlement schema with the reviewed migration set applied to a separate synthetic schema.
- A synthetic database dump was restored into a separate schema in the disposable MySQL project. Exact accounting and authorization/factor snapshots matched, the encrypted factor decrypted with the same synthetic key, and the snapshot matched again after restarting MySQL and the packaged backend. The dump was handled in memory and discarded during normal cleanup. Retain the pass evidence for Stage 4 rather than repeating this drill.
- Strict private-CA HTTPS passed with SPA deep links, response headers, secure CSRF cookie, missing-token rejection and oversized-body rejection. The staging check passed the allowed and denied direct-peer cases including forwarded-address spoof rejection.
- The temporary smoke project finished at 18:03:39 IST. After cleanup its containers, volumes and networks were absent and TCP 18443 was free. The pre-existing C02 services, stopped C03 containers and volumes, and pre-existing unrelated smoke remnants were preserved.

## Inspection archive and exact takeover

The local worktree retains the **inspection-only** archive `target/release-checks/UNVALIDATED-AUDIT-BLOCKED-MqVKN7.tar.gz`. It is outside `target/releases`. The package used the existing release staging and checksum functions and was unpacked into a separate directory for verification.

- Outer SHA-256 `8bcbe902620ffeafb4520625d8eea82a70205ecbb001975287463d8dfc51f682`
- 110 ordinary tar entries and 96 checksummed payload files, with an exact inventory match. All payload hashes matched. Verified both production Dockerfiles, environment template, frontend index and 46 SQL migrations.
- Application JAR SHA-256 `29ede92d7275d490c1a6f799eb0cec4ca0ce96d952735255801a663b6666b448`. Inspected 1,123 archive entries. No bundled local configuration or protected paths were identified. A redacted scan of the package text found only the documented SMTP password placeholder, and 49 application JAR text resources returned no findings. Embedded dependency binaries and unknown secret formats remain outside this static scan.
- Inspection readiness records `releasePackageValidated=false`, `productionLaunchApproved=false` and a blocked npm audit. No validated archive exists under `target/releases`.

Resume from the live npm audit against `target/release-frontend-tCgb0p` once the official registry is reachable over validated HTTPS. In the local Codex workspace, `work/Stage3InspectionArchive.mjs <isolated-worktree> --finalize` runs the original audit command and fails closed until it passes. It checks the exact candidate and preserved successful local stages before staging a fresh archive. Follow with `work/Verify-Stage3Release.mjs <isolated-worktree>` to independently verify the archive and manifest. The finalization attempt reproduced the TLS reset and left release output empty. No successful Maven or smoke step needs repeating for the unchanged worktree.

**Stage 4, operational readiness.** Reuse this synthetic restore/restart evidence. Verify backup retention and encryption-key custody, log redaction and rotation, monitoring/alert handling, and rollback evidence at the approved operational scope. Actual-host checks require the designated host and release approval.

**Stage 5, remaining desktop acceptance.** Reuse C02's accepted scope. Run only outstanding P07 desktop rendered and keyboard/accessibility checks against the applicable candidate and separately authorized synthetic protected sessions. Keep trusted-data paths gated by source authority. Neither physical-device family is included in this checkpoint.

All 110 criteria remain intact, **77 complete / 23 partial / 10 open**, major 4/16. Trusted C04, external market-data/tick/calendar authority, SEC-03, device acceptance, owner/production mail and infrastructure gates remain open. C03 offline, both device families deferred, provisional tick preview offline-only, Quant/AI HOLD, production NO-GO, and spending ₹0.
