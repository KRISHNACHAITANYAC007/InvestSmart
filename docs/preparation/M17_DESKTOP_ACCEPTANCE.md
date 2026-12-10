# M17 desktop acceptance checkpoint — 10 December 2026

**Status: PASS for the seven applicable synthetic desktop checks. 7 PASS, 0 FAIL, 0 BLOCKED.**

Source checkout and starting remote HEAD were `f067ea29f9b0ac0e8c1a02dd5028efb35f15240c` on `work/v3-progress-20261127`. Only Markdown differs from the previously verified source `5ab6592`. Tracked paths started clean. Local untracked `node_modules/` was preserved.

## Running candidate and isolation

- Windows listener/process inspection identified Vite Node PID 32996 on IPv4 loopback 5173 and Java PID 14660 on IPv4 loopback 8080. The backend launch argfile points to this checkout's `target/classes`, with 866 files and zero modifications after process start. The SHA-256 of the sorted path/file-hash inventory is `E7D12310948ECE1059E239EA5128F538592025025FBB97DA30BE1D310C08DD83`. This identifies the on-disk runtime classpath content inspected. The follow-up below verifies build provenance.
- The backend datasource endpoint was IPv4 loopback 13308. Ten active Java sockets reached that endpoint, which Docker maps to MySQL port 3306. No database queries or credential exports were used.
- The backend launch explicitly selects classpath application properties and the default profile. Upstox points to `http://127.0.0.1:1`. Learning, AMO runtime, alerts runtime, and options, settlement and IPO schedulers were explicitly false. The live transformed Vite App module exposed zero `VITE_*ENABLED` overrides. Authenticated traffic was held during the initial pass. The follow-up below verifies the inherited configuration.
- Chrome CUA discovery succeeded and found InvestSmart tabs. Their session identity was not verified. Independent Node 24/CDP testing used installed Chrome with its normal sandbox and a disposable profile. The browser and profile were cleaned up. Existing Chrome sessions, app processes and databases were preserved.

## Runtime provenance follow-up

- At starting remote HEAD `eb6ea6f6d1fa96411084e2bf539620b70f90ec39`, every commit since historical setup `a282c583e4a8b8e08d3d6065ca2626b868a1a8a2` touched Markdown only. The historical commit is an ancestor.
- Recompiled all tracked backend Java with the live Adoptium JDK 21.0.12 and the launch argfile's dependency JARs, excluding the running classes from the compilation input. Ran `javac --release 21 -parameters -g -proc:none -encoding UTF-8` into scratch output. All 814 rebuilt classes matched the live classpath byte for byte. All 51 tracked runtime resources matched. The same Java PID 14660 remains bound to loopback 8080.
- Read-only launch argument and Windows process environment inspection found no inherited Spring, JVM-option, feature, AI or RSS override that enables external traffic or default-off features. The Upstox token is empty and its endpoint is loopback port 1. SMTP arguments override inherited SMTP settings with loopback port 1026, Docker Mailpit, and SMTP authentication and STARTTLS disabled. The datasource command line and established sockets bind to isolated loopback MySQL 13308. The earlier startup log predates this process and was not used as build proof. Only allowlisted status and endpoint evidence was retained.
- Runtime prerequisites verified for synthetic M17. Normal owner sign-in as Account A is the remaining prerequisite for protected reads. Account B is needed after A's baseline. Check 4 and the 29 focused regression passes were carried forward without rerunning them.

## Acceptance table

| Check | Status | Sanitized observation |
|---|---|---|
| 1. Authenticate Account A and establish baseline | PASS | Owner completed normal sign-in. Dashboard showed INR 100,000.00 in virtual funds, INR 0.00 holdings and no holdings. Journal returned HTTP 200 for UTC 2026-12-01 through 2026-12-11 exclusive, with zero saved rows and unavailable cash changes because there was no settlement opening record. |
| 2. Switch from A to B and check isolation | PASS | After A sign-out and normal B sign-in in the same Chrome tab, B showed the fresh-account dashboard. Reports had blank dates, no A result and no download action. Submitting the same range generated a new uncached HTTP 200 and B’s empty journal. |
| 3. Navigate during a delayed report response | PASS | Chrome paused the genuine report XHR at HTTP 200 while the report showed a reading state. In-app navigation to Dashboard canceled the interception; Chrome rejected the later continuation as invalid. No old result appeared on Dashboard or on return to Reports. |
| 4. Simulate browser-only offline | PASS | Clean Chrome CDP offline set navigator.onLine false and rejected a cache-bypassing browser fetch. During the same window the host received frontend HTTP 200 and backend HTTP 401 on both unauthenticated protected GETs. The backend retained its ten isolated MySQL sockets on recheck. |
| 5. Show explicit offline error and suppress misleading values | PASS | Tab-scoped CDP failed the authenticated journal GET with InternetDisconnected. The application showed an explicit report-unavailable alert, removed the earlier result and download action, and displayed no currency amounts. |
| 6. Restore connectivity and recover owned data | PASS | Cleared the CDP interception and retried normally. Account A’s report matched its baseline exactly and the error cleared. No financial writes. |
| 7. Sign out and deny protected access | PASS | Clicked Sign out in Account A. Chrome observed HTTP 200 and rendered Login. Browser reads of portfolio and journal returned 401. Both /portfolio and /reports redirected to Login in the same tab. |

## Account A browser follow-up

The owner created and verified a fresh synthetic ordinary account in the isolated installation. Chrome UI observation, local CDP response interception, XHR failure injection and status-only same-browser fetches provided the new evidence. Interception was cleared. Check 4 and the 29 regressions were retained without rerunning. No financial mutation fixture was created. The owner subsequently created, verified and signed in as Account B in the same Chrome tab.

## Account B isolation scope

Chrome Playwright inspected the Dashboard, Account and blank initial Reports state. The browser then submitted the same UTC range, with CDP observing one journal response, HTTP 200, without disk cache or service worker. The Report displayed zero saved rows, no settlement opening record, and unavailable changes. The two fresh fixtures had matching starter values and empty journals. This verifies the account transition and report-state reset. Differentiated balances, saved rows and receipts were outside the fixtures exercised. No account identifiers or session material retained.

## Regression and delayed mutation evidence

- `node --test frontend/src/api/accountData.test.mjs frontend/src/api/ownedSnapshot.test.mjs frontend/src/api/reportPresentation.test.mjs frontend/src/api/combinedReport.test.mjs` returned 29 pass, 0 fail, 0 skipped. These focused tests cover owned-read guards and report evidence contracts.
- Reviewed `scripts/verify-core-browser.mjs` for delayed old-owner response refusal, exact fund/SIP/listed saved-outcome recovery, and conditional cancellation recovery with one write. Handoff retains the earlier isolated Chromium results for their recorded candidates, including CI 48101505214 for the protected-account fixture. No authorized recovered-mutation fixture was established for the running services. Additional live mutation acceptance is BLOCKED. Zero financial writes were attempted.
- Tools used include Git and GitHub branch discovery, PowerShell CIM and TCP inspection, Docker port inventory, curl status-only requests, CUA inventory, Node tests and Chrome CDP (`Page.navigate`, `Runtime.evaluate`, `Network.emulateNetworkConditions`).

No app code or configuration changed. M02–M16 evidence was retained without reruns. The M17 desktop prerequisite for M18 is satisfied in this scope. M18/M19 were not started. The 110 criteria remain 77 complete, 23 partial and 10 open. SEC-03 OPEN, production NO-GO, INR 0 and Quant/AI hold continue.
