# M19 final desktop acceptance — 10 December 2026

**Status: partial.** Normal logout, history/reload, protected access and the tested signed-out end state passed. The sibling-tab display defect was corrected and passed the focused Chromium regression. Live authenticated re-verification of that correction and confirmation of the disposable export remain pending.

## Candidate, environment and reused evidence

Live remote and fast-forwarded checkout started at `99138f8f44aa1e9d44a7a7565b0274671e6f70fe` on `work/v3-progress-20261127`. Its changes since M18 implementation `de0d4bf8956a5eed0f5c1c0ebac19aba2ace5cde` were Markdown only. Live logout and initial browser acceptance ran on that candidate in connected Windows Chrome 159. Frontend PID 32996, backend PID 14660 and isolated MySQL listener PID 26668 stayed bound to IPv4 loopback 5173, 8080 and 13308 respectively. Reused M17's 814 matching Java classes, 51 matching resources, isolation/default-off evidence, seven desktop passes and 29 focused regression passes. M17 already verified signed-out Portfolio/Reports route denial. Preserved scoped owner-reported M08/M16 outcomes and M18's three fixes, four targeted Chromium passes, focused lint and six owner-reported Admin accessibility checks. No completed M02–M18 suite was rerun.

The correction in this commit was tested in isolated Chromium and the existing Vite frontend was reloaded for signed-out verification. Backend, database and launch configuration were unchanged.

## Acceptance table

| Check | Status | Expected and observed |
|---|---|---|
| A. Final logout | PASS | In the confirmed synthetic Admin context, normal Sign out generated a successful HTTP 200 logout response and showed Login. No account or Admin operation was submitted. |
| B. Browser Back and reload | PASS | Back after logout from Admin settled on Login. Reload of that tab and the earlier report tab showed Login with no protected shell or report restored. |
| B. Protected content in an already-open sibling | BLOCKED for live verification of the corrected candidate | Initial live check **FAIL**: the sibling tab still showed a previously rendered synthetic report and download action before reload. The focused browser check reproduced the failure, then passed after the correction. A new authenticated live sibling-tab run has not been performed. |
| C. Protected routes and requests | PASS | Newly attempted Dashboard, Orders and Admin each redirected to Login. M17 Portfolio/Reports route denials were reused. Status-only credentialed browser requests for current user, portfolio, orders and journal returned 401 and no-store response directives. Admin overview returned 401 in the terminal and both Chrome contexts. |
| D. Tested browser sessions | PASS | The tracked Dashboard/Admin and Reports tabs ended on Login. Post-correction reloads on localhost and 127.0.0.1 showed Login, with current-user and Admin-overview requests returning four HTTP 401 responses. Scope is the tested browser contexts; no global revocation was attempted. |
| E. Disposable export | BLOCKED | Inspected only the standard and Windows-configured Downloads folders for eligible InvestSmart JSON names, then parsed the single matching candidate privately. It was a same-day empty journal export with matching dates, but the stored UTC times were 15:07 instead of the M16 evidence's 00:00. Retained the file. No downloads were removed. |

## Defect correction and verification

- After a successful normal logout, AuthProvider sends the same-origin sibling contexts a logout notification using BroadcastChannel. The message carries only a fixed string. Receiving contexts run the existing session-end path, which clears protected state and invalidates pending reads. This changes client-side display cleanup; no new server revocation mechanism or credential persistence was added.
- Added `--session-cleanup` to the existing isolated browser verifier. It loads a report in one document and triggers normal synthetic logout in a second same-origin document. Before the fix: one check passed (one logout), the sibling-to-Login assertion timed out. After the fix: **2 PASS, 0 FAIL**, with Login and report removal in the sibling without reload or a second logout request.
- Command: `node scripts/verify-core-browser.mjs "C:/Program Files/Google/Chrome/Application/chrome.exe" --session-cleanup`. Focused ESLint on `src/context/AuthContext.jsx` from `frontend` exited 0. `git diff --check` passed. Used Chrome Playwright/CDP, PowerShell, curl status-only output and Git. No private response bodies, cookies, identifiers or screenshots retained.

## Handoff

Confirm whether the candidate `investsmart-journal-2026-12-01-2026-12-11-*.json` with 15:07 UTC bounds is the disposable M16 export before recycling it. To complete post-fix authenticated live sibling verification, normal sign-in as one existing ordinary synthetic account is sufficient. Load its report in one tab, sign out from a second same-origin tab, verify the first clears without reload, then leave both signed out. No Admin sign-in is needed for that recheck.

Selected M08 and M16–M18 desktop scopes retain their recorded acceptance. The selected M08, M16–M19 group remains partial pending the two M19 gaps above. Native Chrome zoom, physical devices, real screen readers, trusted data/fixture completeness and restricted staging remain pending. No further phase started. The original 110 criteria remain 77 complete, 23 partial and 10 open. SEC-03 OPEN, production NO-GO, INR 0, Quant/AI ON HOLD.
