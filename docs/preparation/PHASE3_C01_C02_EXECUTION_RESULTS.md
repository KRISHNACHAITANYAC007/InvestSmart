# Phase 3G C01/C02 local execution results — 10 December 2026

**C01 PASS for the affected candidate scope. C02 PARTIAL.** Native Chrome zoom and Admin component evidence were obtained using rendered synthetic responses. M02 denial and runtime isolation were checked against the authorized local MySQL and Mailpit services. Live authenticated Admin confirmation, differentiated financial ownership and delayed mutation recovery remain pending. **GPT G06 independent audit is the next execution unit.**

## Git provenance

| Point | Local HEAD | Live progress branch HEAD |
|---|---|---|
| Start | `8db77d894ea9f39ecc14d906d148bdf144ee3351` | `e87fefc912e0f99a174c36a7015966b54008350b` |
| After fast-forward | `e87fefc912e0f99a174c36a7015966b54008350b` | `e87fefc912e0f99a174c36a7015966b54008350b` |
| Verified fixed source | `626a2dced85494b7125e28b5b0d73ae592d2225e` | Publication consists of this source commit plus the documentation commit containing this report. |

Branch `work/v3-progress-20261127`. GitHub compare and `git ls-remote` agreed. `git fetch --no-tags` and `git merge --ff-only` brought in four documentation-only commits, with 0 local-only commits. Starting tracked paths were clean. The pre-existing untracked root `node_modules/` was preserved. The start candidate was 40 commits ahead of 5ab6592cfba8a6964963d9105b9238c49d9c52d8, with six changed non-Markdown paths. The fixed source adds `frontend/src/pages/Admin.jsx` to the cumulative source delta and extends two existing scripts in that delta. Backend source, resources and Maven configuration match the start candidate.

## C01 current candidate regression

| Subcheck | Status | Evidence |
|---|---|---|
| Exact candidate and runtime artifact | PASS | Git ancestry, tracked checkout and scratch archives verified. Rebuilt backend JAR started against the isolated MySQL fixture. Frontend build and serving provenance below. |
| Full frontend `src/**/*.test.mjs` | PASS | 42 files, 187 passed, 0 failed, 0 skipped on each candidate. |
| Full ESLint | PASS | Exit 0 on both candidates. |
| Production build | PASS | Exit 0 on both candidates. Vite 8.3.8 emitted a chunk-size warning for the 501.16 kB main bundle on the fixed candidate. |
| Standard Chromium | PASS | 43 passed, 0 failed, 0 skipped. Covered the actual protected app shell, signed-out access, reports, order/portfolio reads, and isolated recovery. |
| Opt-in Chromium derivative closure | PASS | 16 passed, 0 failed, 0 skipped. Fixture-only opt-ins and exact saved outcomes, including delayed responses, route exit, one write and recovery. |
| Navigation and chart accessibility | PASS | 4 passed, 0 failed, 0 skipped. Market scroll region at 400/320 CSS px, menu Escape return, named chart dialog and Escape return. |
| Logout privacy | PASS | 2 passed, 0 failed, 0 skipped in the existing same-origin iframe regression. A separate two-top-level-Chrome-target run also passed 2/0/0 with a loaded report, one originating logout, and no reload or second logout call. |
| Stale response/session invalidation | PASS | Standard suite verified route-exit report disposal, late-owner rejection, same-session invalidation, 401-triggered session end and signed-out request refusal. The frontend suite includes old CSRF/write epochs and late acknowledgements. Included in the counts above. |
| Admin focus regression added after C02 finding | PASS | 3 passed, 0 failed, 0 skipped on fixed source. Named keyboard-focusable region and Manage control, focus on the routed detail heading, focus restored to Manage on return, zero Admin writes. |

Final run totals **187 frontend and 70 Chromium passed, 0 failed, 0 skipped**. The 70 comprises 68 checks from the five repository modes and two supplemental top-level-tab checks. The starting candidate recorded 187 frontend and 65 Chromium passes. Initial PowerShell argument splatting repeated the standard Chromium run when passing a single optional flag. Those duplicate runs were excluded and the named modes were invoked directly. The focused exploratory Admin check failed before the source repair. The exact final suite was run from a fresh archive of the source commit.

### Commands and environment

- Git from the requested Windows checkout: `git status --short --branch`, `git rev-parse HEAD`, `git ls-remote --exit-code origin refs/heads/work/v3-progress-20261127`, `git fetch --no-tags origin refs/heads/work/v3-progress-20261127:refs/remotes/origin/work/v3-progress-20261127`, `git merge --ff-only origin/work/v3-progress-20261127`, `git rev-list --left-right --count`, `git diff --name-only`, `git diff --check`, and `git archive --format=zip --output=<scratch>/candidate.zip HEAD`.
- Windows build 26300/26H2, Node 24.19.0, npm 11.17.0, Chrome 159.0.8154.59, Temurin 21.0.12, Spring Boot 4.1.2, MySQL 8.4.13. From archived `frontend`: `npm.cmd ci --no-audit --no-fund`, `$tests = @(rg --files src -g '*.test.mjs'); node --test --test-reporter=spec @tests`, `npm.cmd run lint`, `npm.cmd run build`.
- From the archived root: `node scripts/verify-core-browser.mjs 'C:/Program Files/Google/Chrome/Application/chrome.exe'`; repeated explicitly with `--derivative-closure`, `--market-layout`, `--session-cleanup` and, after the fix, `--admin-focus`. The browser kept its normal sandbox and used disposable profiles. Loopback Vite fixtures served the actual components through an in-process synthetic API adapter.
- For the separate two-tab proof, ran `node scripts/verify-core-browser-top-level.tmp.mjs 'C:/Program Files/Google/Chrome/Application/chrome.exe' --session-cleanup` in scratch. The local verifier copy replaced the iframe with a distinct `Target.createTarget` page attached using flattened CDP. It reused the existing loaded-report and sign-out assertions. The repository's original focused mode remains separately runnable.
- `mvnw.cmd -B -ntp -DskipTests package` packaged the backend for runtime provenance. Packaging deliberately omitted test execution. No unchanged backend/MySQL/capacity or historical Actions suite was rerun. Counts for unexecuted suites are unreported.
- SHA-256 of packaged backend JAR `3626D4453688EBC902912E51401CD5EAFF289410C6DD1039CC411E8608193C18`. Final lockfile `14C841933A2EE9B19B5B52FF238E412B64426E807D12E8A9AD1EDC676E64DF50`, final `dist/index.html` `9460B95D84161F793B291EAE917B78E3AF3B787D0E9264219FDD8993CADEEDFF`, final Admin bundle `FE9478627A3921BF021B1EEF52C88DDC975FA2887C33A8B5DA7C982A95ABB10C`. Build hashes describe the specific local artifacts.

## C02 desktop acceptance

| Subcheck | Status | Evidence and limit |
|---|---|---|
| Exact runtime isolation and default-off configuration | PASS for scoped M02 runtime | Original 8080/5173 application processes were stopped. Existing Phase 3G MySQL and Mailpit were up and reused. Ran the rebuilt candidate JAR at IPv4 loopback 18080 with Hibernate validation and schema initialization disabled. There were ten Java connections to MySQL loopback 13308. Mailpit used loopback SMTP 1026 and inbox HTTP 8026. Candidate production assets at loopback 15173 used only a Vite API URL override. Backend health and frontend returned 200. No provider, learning or agent enablement. |
| Native Chrome zoom | PASS for synthetic Admin list | Used native Chrome keyboard controls and the browser's reported zoom, with no CDP scale override. At 100%, 175% and 200%, CSS viewport/document widths were 794/794, 445/445 and 389/389. Internal table scroll room was 23, 332 and 387 px respectively. Browser visual scale stayed 1; device-pixel ratio changed from 1.25 to 2.1875 and 2.5. Navigation, Sign out and Refresh received focus within the viewport at 200%. Restored 100% and closed the test window. Measured the pre-fix list of the start candidate; the fixed candidate separately passed the Admin focus regression. |
| Independent Admin semantics | PARTIAL, rendered component evidence complete | Native Chrome AX exposed Admin sections, the named Admin records region, user table and Manage button. Chromium confirmed the detail route has a heading and no modal dialog. Before repair, both entry and return left focus on BODY. After repair, focus entered the named detail heading and returned to Manage. The fixture supplied read responses to the real app components. Live authenticated semantics still require the existing synthetic Admin and its factor. The prior owner-reported dialog/Tab-containment observations are historical and should be reconciled with the current routed UI. |
| M02 pre-verification denial | PASS | Fresh disposable registration returned HTTP 200 and one message reached controlled Mailpit. With its valid password and before verification, login returned `VERIFY_EMAIL` with no workspace session cookie. `/users/me`, `/orders/me` and `/admin/overview` each returned HTTP 401 with no-store. A clean Chromium profile navigating to the production build's `/reports` was redirected to Login with neither report nor protected shell. Existing M02 positive and replay evidence preserved. |
| Differentiated synthetic account isolation | BLOCKED for live financial evidence | M17's existing pair had equal starter cash and empty reports. The final standard Chromium run independently exercises unequal synthetic projections and late-owner refusal. The existing live fixture did not establish two authorized distinct ledgers. |
| Saved outcome and delayed mutation recovery | BLOCKED for live financial evidence | Standard and opt-in Chromium establish the exact terminal read and one-write/no-resubmit behavior on controlled adapters. Live default-off features stayed disabled. No known-supported live synthetic pending write fixture with an expected saved outcome was available. |

Before starting a bounded test runtime, read-only Docker/SQL checks established the designated loopback containers, one existing Admin, zero unrelated deliverable pending mail, zero expired phone rows, and one existing active session. An initial attempt to reuse the original service port stopped at the active-session check. Used separate application ports and an ephemeral process-local signing/encryption key so the test could operate without the original private key, workspace session, protected users or factors. The existing Admin, session, databases and volumes were preserved. The temporary runtime had an allowlisted inherited environment, 26 explicit false feature/worker gates, blank Upstox token, Upstox loopback port 1, loopback proxy endpoints for HTTP(S) egress, and blank AI/RSS URLs. No external provider request was made.

The first M02 registration exposed a test configuration issue. The application requires nonempty SMTP credential fields to mark mail as configured, even for local Mailpit with SMTP authentication disabled. Corrected the scratch launcher with disposable inputs used only for its local configuration and completed the check with a second disposable account. The first fixture's mail remained undelivered. Both accounts and their evidence were preserved. No application mail behavior was changed. No credential values, inbox content or verification links were published.

Additional commands and operations: `docker ps`, `docker port`, `docker exec` version and aggregate fixture safety queries, `Get-NetTCPConnection`, `Get-FileHash`, and status-only `curl.exe --noproxy '*'` against loopback. Scratch launches used `node c02-runtime.mjs` to start `java.exe -jar target/InvestSmart-0.0.1-SNAPSHOT.jar` with the above isolated settings, and `npm.cmd run build -- --outDir dist-c02` plus `npm.cmd run preview -- --outDir dist-c02 --host 127.0.0.1 --port 15173 --strictPort`. The one-time `node c02-m02.mjs` probe used the documented auth endpoints, a normal CSRF exchange, and a recipient-filtered Mailpit message count. `npm.cmd run dev -- --port 5176` served the disposable native Chrome fixture. `node c02-admin-check.mjs` captured the pre/post-fix routed Admin focus behavior and clean-profile redirect. Stopped only the explicitly identified run-owned Java and Node listeners after evidence capture. Existing MySQL and Mailpit remained up.

## Fix and changed files

- Commit `626a2dced85494b7125e28b5b0d73ae592d2225e` fixes lost keyboard focus on Admin user navigation. `frontend/src/pages/Admin.jsx` focuses the heading on entry, associates returned focus with the originating user control, and avoids displaying a detail from a different user selection. The Admin workflow stays a routed view. `scripts/fixtures/core-browser.jsx` and `scripts/verify-core-browser.mjs` add the focused regression.
- The documentation commit containing this report updates `PROJECT_HANDOFF.md`, `WORK_QUEUE.md`, `BEFORE_QUANT_AI_CHECKLIST.md`, `V3_SIMPLE_CHECKLIST.md`, `PROJECT_OVERVIEW.md`, `DEPLOYMENT_CHECKLIST.md`, the post-M19 execution queue and the frozen matrix evidence pointer. Historical checkpoints remain below or in their existing files.

## Handoff and dependencies

Next execute **G06**. Independently verify the published progress-branch ancestry, source commit and exact test counts, and reconcile the current routed Admin evidence with the historical owner attestation. Keep original acceptance at **77 complete / 23 partial / 10 open (70%)**. No requirement promotion. SEC-03 **OPEN**, production **NO-GO**, INR 0, Quant/AI **HOLD**.

The canonical [deployment register](../../DEPLOYMENT_CHECKLIST.md) carries the residual owner dependencies. In one later session, the owner can privately restore the existing synthetic runtime's original key if available and complete the normal existing Admin sign-in/factor. A differentiated live ledger and one recoverable pending write also require an already qualified synthetic fixture with expected outcomes or explicit approval to provision one. The follow-on measurements are Codex work. Physical devices, assistive technology, trusted-data and restricted staging are separate scopes. Prior [M17](M17_DESKTOP_ACCEPTANCE.md), [M18](M18_DESKTOP_ACCEPTANCE.md) and [M19](M19_DESKTOP_ACCEPTANCE.md) evidence remains available.

## Sanitized final Chromium check output

<details>
<summary>Standard — 43 passed, 0 failed, 0 skipped</summary>

- Actual combined report JSON download and read-back preserves exact amounts and allowlist
- combined-report desktop and narrow viewport layout; labelled scroll region focus
- Delayed private report cannot survive fixture account switch
- amo desktop and narrow viewport layout; labelled scroll region focus
- amo enabled form controls meet 4.5:1 text contrast at narrow viewport
- amo failed refresh removes stale rows
- amo terminal saved cancellation and lost-response recovery
- basket desktop and narrow viewport layout; labelled scroll region focus
- basket enabled form controls meet 4.5:1 text contrast at narrow viewport
- basket failed refresh removes stale rows
- basket terminal saved cancellation and lost-response recovery
- alert desktop and narrow viewport layout; labelled scroll region focus
- alert enabled form controls meet 4.5:1 text contrast at narrow viewport
- alert failed refresh removes stale rows
- alert terminal saved cancellation and lost-response recovery
- fund-history desktop and narrow viewport layout; labelled scroll region focus
- Fund uncertain mutation hides history and recovers exact settled units without retry
- sip-occurrences desktop and narrow viewport layout; labelled scroll region focus
- SIP lost cancellation blocks stale schedule and occurrence reads until exact recovery
- Listed exact cancellation recovery and responsive receipt; no automatic write retry
- depth-bids desktop and narrow viewport layout; labelled scroll region focus
- depth-asks desktop and narrow viewport layout; labelled scroll region focus
- Depth exact quantities, viewport/focus, listing changes, delayed response, mismatched identity and expiry
- saved-futures desktop and narrow viewport layout; labelled scroll region focus
- future-marks desktop and narrow viewport layout; labelled scroll region focus
- saved-options desktop and narrow viewport layout; labelled scroll region focus
- option-detail desktop and narrow viewport layout; labelled scroll region focus
- Saved derivatives: marks, unsupported liquidation, default-off closure, cross-kind late response refusal and exact option identity
- Combined saved portfolio exact units, no total inference, paging, focus, failed refresh, partial evidence and account isolation
- Bond receipt history, exact event identity, maturity, missing evidence, responsive controls and account isolation
- Real protected subtree and legacy loader discard old owner responses and clear failed mutation evidence before recovery
- Actual legacy Orders page refuses superseded history, distinguishes unavailable from empty and recovers saved rows
- Actual conditional order panel hides uncertain pending evidence and recovers exact cancellation without a repeated write
- Actual paper activity hides stale balances and controls after uncertain cancellation and recovers saved terminal evidence with one write
- Default-off actual application hides AMO, basket and alert entry links
- Actual App, AuthProvider, Layout and Orders route render synthetic owner evidence at four widths; navigation opens, focuses and closes
- Default-off actual Watchlist route renders saved listing without depth controls or depth reads
- actual-shell-combined-report desktop and narrow viewport layout; labelled scroll region focus
- Default-off actual portfolio hides opt-in investment and derivative tabs
- Actual report and combined portfolio routes preserve exact separate evidence; late report discarded on route exit and return
- Actual shell sign out removes private evidence and refuses subsequent protected navigation; one synthetic logout
- Actual current-session 401 intercept ends synthetic session and removes protected financial evidence
- Actual initial signed-out deep route and subsequent protected report/portfolio/orders navigation never request private projections

</details>

<details>
<summary>Opt-in derivative closure — 16 passed, 0 failed, 0 skipped</summary>

- Uncertain closure invalidates account and saved evidence; exact terminal read invalidates again without repeating write
- Actual opt-in amo entry link, protected route, saved listing, four viewport widths and labelled scroll focus
- Actual opt-in basket entry link, protected route, saved listing, four viewport widths and labelled scroll focus
- Actual opt-in alert entry link, protected route, saved listing, four viewport widths and labelled scroll focus
- Actual amo cancellation settles after same-session route exit; one account invalidation, one write, exact saved cancellation
- Actual basket cancellation settles after same-session route exit; one account invalidation, one write, exact saved cancellation
- Actual protected portfolio fund-history tab, exact saved evidence and four viewport widths
- Actual fund execution survives route exit, invalidates account once, and recovers exact settled units without duplicate write
- Actual protected portfolio sip-occurrences tab, exact saved evidence and four viewport widths
- Actual protected portfolio listed-history tab, exact saved evidence and four viewport widths
- Actual listed investment cancellation survives route exit, invalidates account once and recovers exact saved terminal state
- Actual protected portfolio futures-history tab, exact saved evidence and four viewport widths
- Actual protected portfolio option-history tab, exact saved evidence and four viewport widths
- Actual secured derivative closure survives route exit, invalidates account once and recovers the terminal position
- Actual opt-in Watchlist route: exact synthetic depth, four viewport widths and focus, real listing picker replacement, late/wrong/stale snapshot refusal and fresh route return
- Signed-out opt-in order, alert, portfolio and Watchlist routes do not read private projections

</details>

<details>
<summary>Market layout — 4 passed, 0 failed, 0 skipped</summary>

- Featured equity table at 400 px stays inside a labelled, focusable scroll region
- Featured equity table at 320 px stays inside a labelled, focusable scroll region
- Escape closes app navigation and returns visible keyboard focus to its toggle
- Named chart search dialog receives focus and Escape restores it to Add stock

</details>

<details>
<summary>Session cleanup — 2 passed, 0 failed, 0 skipped</summary>

- Originating synthetic context completes exactly one normal logout
- Same-origin sibling context drops its rendered report after logout without reload or a second logout request

</details>

<details>
<summary>Admin focus — 3 passed, 0 failed, 0 skipped</summary>

- Synthetic Admin list exposes a named keyboard-focusable region and a Manage button
- Opening the routed Admin detail focuses its accessible heading
- Back to users returns focus to the original Manage button without an Admin mutation

</details>

<details>
<summary>Two top-level Chrome tabs — 2 passed, 0 failed, 0 skipped</summary>

- Originating synthetic context completes exactly one normal logout
- Same-origin sibling context drops its rendered report after logout without reload or a second logout request

</details>

## Preserved earlier access checkpoint

### Phase 3G C01/C02 execution access checkpoint — 10 December 2026

**BLOCKED in ChatGPT execution context; not a Codex local execution report.** The owner submitted the C01/C02 prompt in ChatGPT. The GitHub connector can inspect and publish documentation but has no authorized Windows terminal or desktop-control capability in this session. No local tests executed; no acceptance promotion.

## Repository and environment
- Starting and inspected remote HEAD `d676eed290a22013983eaea1dfc08e0db6d456ed`, branch `work/v3-progress-20261127`; matches supplied SHA, no intervening changes. Last fully verified implementation 5ab6592cfba8a6964963d9105b9238c49d9c52d8; compare +39/-0; six non-Markdown paths unchanged from previous handoff: GraphSidebar.jsx, Sidebar.jsx, AuthContext.jsx, Market.css, scripts/fixtures/core-browser.jsx and scripts/verify-core-browser.mjs.
- Isolated Linux environment only, Node v22.16.0, npm 10.9.2, /usr/bin/chromium. Executed environment inspection and `git ls-remote https://github.com/KRISHNACHAITANYAC007/InvestSmart.git refs/heads/work/v3-progress-20261127` which exited 128: Could not resolve host: github.com. No checkout established; no package install or workflow dispatch. Exact Windows local SHA, dirty status, listeners, DB binding, provider flags and runtime provenance cannot be reconfirmed.
- GitHub exact-HEAD push workflow query returned zero runs. Source inspection confirms focus return/keyboard Escape paths and chart dialog accessible label in GraphSidebar/Sidebar, BroadcastChannel signed-out handling and epoch invalidation in AuthContext, and dedicated --market-layout/--session-cleanup browser assertions. These are source observations, not executed tests. No new defect demonstrated or fix applied.

## C01/C02 outcome
| Check | Status | New evidence |
|---|---|---|
| C01 remote source ancestry and relevant source inspection | PASS (read-only prerequisite) | Exact HEAD and compare verified; six changed non-Markdown paths inspected |
| C01 local checkout, frontend node tests, lint, build, Chromium standard and affected modes | BLOCKED | No reachable exact checkout or Windows execution context |
| C02 native Chrome zoom | BLOCKED | No authorized native browser UI control |
| C02 Admin semantics | BLOCKED | No independently established authorized synthetic runtime |
| C02 M02 pre-verification denial | BLOCKED | No verified controlled registration fixture |
| C02 differentiated owned reads and saved-outcome recovery | BLOCKED | No verified authorized differentiated synthetic fixture |

New actual application tests executed: 0; no pass/fail/skip count asserted for unexecuted suites. Preserve M02–M19, M17 7/7 and 29/29, M18 8/8 and 4/4, M19 6/6 and 2/2; no retest or claim of fresh acceptance. No source/config/data changes, service actions, credentials, provider requests, spending, or real financial actions. 77 complete/23 partial/10 open; SEC-03 OPEN, production NO-GO, INR 0, Quant/AI HOLD.

Next action: run existing [complete C01/C02 handoff](PHASE3_C01_C02_CODEX_HANDOFF.md) in Codex connected to the actual Windows workspace. No repeated owner manual checks needed now. C01/C02 remain READY for actual local Codex execution; G06 waits for actual published evidence. This access checkpoint does not substitute for that report; append or replace its current-status section with actual execution evidence while preserving this historical checkpoint. Stop here; no further phases.
