# C02 residual local execution — 10 December 2026

**C02 remains PARTIAL.** Independent qualification and rendered Admin route checks are complete. Three keyboard focus failures were reproduced and fixed. Live authenticated Admin, differentiated ownership and delayed mutation recovery remain blocked in the existing fixture. G06 and the previously accepted C01 and C02 evidence are retained.

## Checkout and fixture provenance

| Checkpoint | Local HEAD | Remote progress branch |
|---|---|---|
| Starting | `1df54c9d8cdc514b2e68208c05a92b946442e005` | `ad720558899251df9c83685b8a7f877e35f1d112` |
| After fast-forward | `ad720558899251df9c83685b8a7f877e35f1d112` | `ad720558899251df9c83685b8a7f877e35f1d112` |
| Previous tested source | `626a2dced85494b7125e28b5b0d73ae592d2225e` | Three Markdown-only commits through ad720558 |
| Residual source | `172a516a033deeed695e5f33609434523934ed12` | Published with the separate documentation commit that contains this report |

The branch is `work/v3-progress-20261127`. The tracked working tree started clean and the pre-existing untracked root `node_modules/` was preserved. The two incoming commits were fast-forwarded. The scratch copy of the three changed source and test files matched the bytes tested before the source commit was created.

| Check | Expected | Actual and status |
|---|---|---|
| Designated infrastructure | Healthy local MySQL and controlled mail on the earlier isolated endpoints | **PASS.** Fresh Phase 3G MySQL 8.4.13 mapped from `127.0.0.1:13308` to container port 3306 and used its existing volume. Mailpit bound to SMTP 1026 and HTTP 8026 on loopback. Its HTTP endpoint returned 200. |
| Live application, provider and default-off state | An accessible exact-candidate frontend/backend with the proven isolation and feature configuration | **BLOCKED.** No listeners at the recorded application endpoints 5173, 8080, 15173 or 18080, and no Java process at inspection. Prior exact scoped runtime proof belongs to the completed M02 sitting. No new launch settings or live provider state inferred. |
| Differentiated ordinary-account fixture qualification | Two authorized accounts with verified different ledgers or holdings, and documented expected values | **BLOCKED.** Aggregate read-only MySQL query found three verified active ordinary accounts, one distinct virtual balance, all three at INR 100,000.00. Zero of the three had holdings, a settlement account or journal rows. The schema also held zero executed order rows. No account identities were selected or matched to past aliases. |
| Pending write fixture qualification | Supported owner-scoped pending record with a deterministic terminal state and exact expected ledger delta | **BLOCKED.** Zero pending conditional and option orders, active paper tickets, queued after-market orders, reserved basket legs, pending listed orders, IPO applications or SIP schedules. Zero stock entries matched the supported equity key shape. Documentation described adapter recovery and no qualified live pending record. |
| Authenticated Admin route | An existing authorized factor-complete Admin session on the live isolated runtime | **BLOCKED.** One designated Admin and zero active unrevoked factor-complete sessions in aggregate. No authentication or personal factor attempted. Live AX/heading/return/refresh checks await that session. |
| Live differentiated ownership and saved-outcome recovery execution | Exact different owned projections, a single authorized cancellation, saved terminal state, exact release and no duplicate posting | **BLOCKED** by the fixture findings above. Zero live protected tests and zero financial or administrative mutations in this sitting. |

The aggregate database checks were executed as `START TRANSACTION READ ONLY` and `ROLLBACK` through the existing container's MySQL client. Returned values were aggregate counts and the number of starter-balance matches. Neither account identifiers nor authentication or financial row details were returned. Container connections used existing in-container configuration. Databases, accounts and volumes were preserved.

## Admin history and asynchronous refresh

The test used the real React route and read-only synthetic API responses in a disposable Chromium profile. It entered the user detail and traversed Chromium history with `history.back()` and `history.forward()`. The fixture deferred list reads on the return path, during the existing 30-second polling interval and on manual Refresh. The heading check used the routed detail. No modal-specific behaviors were required.

| Check | Expected | Before fix on 626a2dc | After fix on 172a516 |
|---|---|---|---|
| First Browser Back with deferred users response | Return to the Users list and restore Manage after the list resolves | **PASS** | **PASS** |
| Browser Forward, then Back a second time | Focus the detail heading on Forward and restore Manage on second Back after the response | **FAIL.** Heading received focus; second Back lost return focus. | **PASS** |
| Automatic refresh while Manage is focused | Same row control retains focus during and after the asynchronous read | **FAIL.** Focus lost while waiting and after the response. | **PASS** |
| Explicit Refresh | Refresh retains focus during and after the request | **FAIL.** Focus lost while waiting and after the response. | **PASS** |
| Existing affected AX and route checks | Named records region and Manage, named detail heading focus, explicit Back to users return, no Admin mutation | Prior accepted result retained | **PASS**, 3/3 |

The fix associates each originating Manage or user-name control with its history entry. A refresh of the same Users list keeps its rows mounted while fetching, and list results are keyed to their tab, filters and page. A failed list read still clears the current result. The Users Refresh button stays focusable while the request is in flight, exposes its disabled state to assistive technology and guards activation while loading.

**Regression totals.** Before the fix, the four new checks produced 1 pass, 3 failures and 0 skips. After the fix, the four new and three existing affected Admin checks produced **7 passed, 0 failed, 0 skipped**. Focused ESLint and `git diff --check` exited 0. Zero live authenticated checks. The C01 suite, M02–M19 and native zoom were carried forward from their existing evidence.

## Commands and changed files

- Git: `git status --short --branch`, `git ls-remote --exit-code origin refs/heads/work/v3-progress-20261127`, `git fetch --no-tags origin refs/heads/work/v3-progress-20261127:refs/remotes/origin/work/v3-progress-20261127`, `git merge --ff-only origin/work/v3-progress-20261127`, `git rev-list --left-right --count`, `git diff --exit-code 626a2dced85494b7125e28b5b0d73ae592d2225e HEAD -- frontend scripts src pom.xml`, `git archive --format=zip --output=<scratch>/candidate.zip HEAD`, `Get-FileHash` parity check of the tested source files, `git diff --check` and normal `git push origin HEAD:refs/heads/work/v3-progress-20261127`.
- Local probe: `docker ps -a`, `docker inspect` restricted to running/mount metadata, `docker port`, `docker exec` for MySQL version and read-only aggregates, `Get-NetTCPConnection -State Listen`, Java/Node process inventory by process name and `curl.exe --noproxy '*'` status-only check at the local Mailpit endpoint.
- Scratch runtime: Windows, Node 24.19.0, npm 11.17.0, Chrome 159.0.8154.59 with its normal sandbox and a disposable profile. Installed the locked frontend dependencies with `npm.cmd ci --no-audit --no-fund`. Ran `node scripts/verify-core-browser.mjs 'C:/Program Files/Google/Chrome/Application/chrome.exe' --admin-residual` against the archived previous source with only the test extension, then against the fixed source. Also ran `--admin-focus` against the fixed source and `node node_modules/eslint/bin/eslint.js src/pages/Admin.jsx`.
- Source commit changes `frontend/src/pages/Admin.jsx`, `scripts/fixtures/core-browser.jsx` and `scripts/verify-core-browser.mjs`. Documentation commit adds this report and synchronizes the project handoff, work queue, pre-Quant checklist, project overview, V3 checklist, canonical deployment register, post-M19 execution queue and frozen matrix evidence pointer.

## Handoff

The single consolidated D5 request is in the [canonical deployment register](../../DEPLOYMENT_CHECKLIST.md#c02-residual-single-d5-owner-session). It covers only private access to the existing Admin and ordinary-account factors, and approval for a bounded synthetic listing and pending-order fixture. Codex can perform the tests once those prerequisites are available.

Next, GPT independently audits this publication and the precise limits of the rendered and live evidence. The existing [G06 audit](PHASE3_G06_INDEPENDENT_AUDIT.md), [C01/C02 report](PHASE3_C01_C02_EXECUTION_RESULTS.md) and [residual handoff](PHASE3_C02_RESIDUAL_CODEX_HANDOFF.md) remain applicable to their recorded scopes. No original criterion promoted. **77 complete, 23 partial, 10 open (70%). SEC-03 OPEN. Production NO-GO. INR 0. Quant/AI HOLD.**
