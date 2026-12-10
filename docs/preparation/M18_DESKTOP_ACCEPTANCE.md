# M18 desktop accessibility acceptance — 10 December 2026

**Desktop status: partial.** Available ordinary-account checks passed after three fixes. Protected Admin acceptance is blocked pending authorized synthetic Admin access. Physical-device and assistive-technology checks are also blocked.

## Candidate and prior evidence

Local and live remote starting HEAD matched `ec8d3b194e48fd46d35e055f8cfaff9950153ac3` on `work/v3-progress-20261127`. Same running PIDs as M17: frontend 32996 on 5173, backend 14660 on 8080, isolated MySQL listener 26668 on 13308. Reused the M17 814-class and 51-resource provenance, isolation and default-off evidence. Backend and configuration were unchanged. Tested frontend was that checkout with the three source changes in this checkpoint, served by the existing Vite process after reload. Tools: Windows Chrome 159.0.0.0, connected Chrome Playwright and CDP, isolated Chromium fixture, Node and PowerShell.

Reused Phase 2 step 10 owner-reported desktop navigation at 1280/768/400/320 and keyboard checks, plus P07's scoped synthetic viewport/focus evidence from CI 48258872541. Earlier Admin navigation and layout were owner-reported. M18 focused on uncovered keyboard dismissal/restoration, dated forms and chart controls, narrow rendered panels, and magnification. No M02–M17 tests were intentionally rerun.

## Acceptance table

| Check | Expected | Actual | Status |
|---|---|---|---|
| Login keyboard and names | Labelled controls, visible forward and reverse focus, keyboard operation | In a separate signed-out loopback-origin tab, Tab moved from email to password to Show password; Space toggled it; Shift+Tab returned to the password. Focus was visible. No credentials entered or authentication submitted. | PASS |
| Navigation keyboard and focus return | Open by keyboard; Escape closes and restores focus | Space/Enter opened the menu. Escape from a menu link initially left focus on the closed menu link. After the fix, Escape returned visible focus to Open navigation. | PASS |
| Reports form and validation | Named dates, keyboard submit, observable failure cue | Reports exposed Start and End labels, visible Tab focus and radio labels. Enter on Show report with empty required dates moved focus to Start and Chrome returned its native required-field message. No report request or account mutation was needed. | PASS |
| Chart selection and search dialog | Keyboard chart entry/range selection, named dialog, focus inside and restored | Enter opened the chart and selected 1W, reflected in aria-pressed. Search dialog initially had no accessible name and Escape returned focus to body. After the fix the Add stocks dialog received focus, both Tab directions stayed inside, and Escape restored visible focus to Add stock. Chart unavailable/stale status was exposed. | PASS |
| Responsive report, portfolio and orders | No page overflow or unreachable primary controls | At 1280/768/400/320 no document overflow was observed. At 320, keyboard focus scrolled the labelled Portfolio sections and Order sections rails to reveal their last controls. Empty ordinary-account state was used; populated saved and order tables retain prior scoped fixture evidence. | PASS |
| Responsive Markets and chart | No page overflow; quotes scroll within a named focusable region; chart buttons fit | Loaded Markets originally exceeded viewport by 101 px at 400 and 181 px at 320. After the fix document overflow was 0 at 1280/768/400/320. Internal quote scrolling remained 122 px at 400 and 202 px at 320. Chart viewport sweep showed no page overflow or clipped measured controls at the four widths. | PASS |
| Desktop magnification | Critical report and order actions remain accessible | CDP 2× page scaling at 640 CSS px kept focused Show report and Refresh within the 320 px visual viewport after scrolling. This covers Chrome page-scale emulation. Native Chrome Ctrl+ zoom and mobile pinch gestures were not exercised. Overrides reset. | PASS |
| Protected Admin table and dialog keyboard | Real synthetic Admin route, labelled scroll region and dialog focus checks | Current session has ordinary access. No protected Admin screen was available for independent observation; earlier owner attestation retained. No Admin operation attempted. | BLOCKED |
| Android Chrome and iPhone Safari | Real rotation, touch, mobile keyboards and back behavior | No authorized physical device used. | BLOCKED |
| Screen-reader announcements | Actual supported assistive technology | Chrome accessibility and DOM semantics inspected. Spoken announcements, TalkBack and VoiceOver remain pending. | BLOCKED |

## Changes and targeted verification

- Positioned the Market quote scroll container so the visually hidden Actions column heading keeps its accessible text and cannot expand the page outside the container.
- Restored focus to the sidebar toggle on Escape and overlay dismissal. Named the chart stock-search modal from its heading and restored focus to its trigger on dismissal.
- Added a focused `--market-layout` mode to the existing synthetic browser verifier and a featured equity fixture. The pre-fix focused assertion detected the uncontained header. The live route independently demonstrated document overflow before the fix.
- `node scripts/verify-core-browser.mjs "C:/Program Files/Google/Chrome/Application/chrome.exe" --market-layout` returned **4 PASS, 0 FAIL**: 400 and 320 px table containment and labelled focus, menu Escape restoration, named chart dialog and Escape restoration. The focus fixes were also verified on the running frontend.
- From `frontend`, `node node_modules/eslint/bin/eslint.js src/components/Sidebar.jsx src/components/GraphSidebar.jsx` exited 0. `git diff --check` passed. No full test suite or prior M17 regressions rerun.

M18 is not yet complete for desktop because independent protected Admin coverage remains. Next action is normal sign-in as the already authorized isolated synthetic Admin. Keep credentials and factors out of chat. M19 was not started and should wait for the applicable M18 desktop scope. No live orders, provider activation, account modification, service restart or spend. Original 110 criteria remain 77 complete, 23 partial and 10 open. SEC-03 OPEN, production NO-GO, INR 0 and Quant/AI ON HOLD.
