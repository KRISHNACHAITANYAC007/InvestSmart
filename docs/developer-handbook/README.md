**17 December 2026 — consolidated security/financial evidence and guarded original-data stage candidate.** Exact `bfb3d34913ebfcea8b74c0f3377a7fa86a90a808` [full-schema run 50057366327](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/50057366327): 6/6 MySQL release and 1/1 actual MySQL MFA concurrency, known rollback and commit checks PASS; full schema managed upgrade/replay 32/32, populated synthetic restore/restart and retention PASS. Exact `4908887bf039560f25f2c198afe7ef0021896fa3` [core run 50056446105](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/50056446105): backend 1302 discovered/1167 passed/135 conditional skips/0 failures or errors; actual MySQL financial 97/97, frontend 200/200, capacity contract 42/42 (not a capacity benchmark), 1000 synthetic invariant iterations/31000 assertions, Chromium synthetic core screen/report-download checks PASS (43 named checks, not 43 full application E2E scenarios). Build, lint and isolated release package passed on earlier exact source. Separate original-data staging candidate prepared, limited to fresh port 13313 and protected by backup digest, independent restore and server identity, transactional parity and explicit approval; stage synthetic CI pending. See `docs/preparation/PHASE3_ORIGINAL_STAGE_ROTATION_2026-12-17.md`. No original port 3306 mutation, private-market 13309 mutation, disposable 13311 mutation, credential access, activation or deployment. All 110 acceptance IDs preserved; 77 COMPLETE / 23 PARTIAL / 10 OPEN, SEC-03 OPEN, production NO-GO, Quant/AI HOLD.

**17 December 2026 — isolated runtime package and further MySQL acceptance.** Exact `4908887bf039560f25f2c198afe7ef0021896fa3` [SEC-03 run 50056446134](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/50056446134): all four jobs SUCCESS, including backend compile/test, full 1302 synthetic cases, 200 frontend cases, lint/build and required-container release package validation with frontend/backend audits. [DB acceptance 50056446431](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/50056446431) 13/13 actual isolated MySQL journal/reporting/AMO checks PASS, 0 skips/errors/failures. Exact `bf6c8e7623313769b566270903d2e0c727e6e372` [offline CI 50056975671](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/50056975671) 24 exact-byte calendar parser checks PASS. Added one guarded synthetic actual MySQL 8.4 owner replacement concurrency/rollback/commit test for isolated full-schema runner; not yet executed. No original owner DB or physical secrets used. Production NO-GO, SEC-03 OPEN, Quant/AI HOLD, 77/23/10. 

**17 December 2026 — consolidated regression found a real pre-existing schema verification gap.** Exact follow-up CI [50056446103](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/50056446103) failed after 6/6 MySQL release tests passed: managed replay's explicit migration list omitted added `20261216_local_futures_limits.sql`. Added that exact migration after `20261215_option_expiry_basis.sql`; static comparison 32/32 unique expected migrations, no omissions/extras; prior failure retained until correct full rerun. No historical parity assertion weakened. Also recovered official December equity normal T+1 annexure and added review-only 31-day calendar (22 open dates, 21 in-month pairs, 31 Dec→1 Jan boundary separately documented); three Python fixtures/tamper checks PASS. New Java/parser and full MySQL reruns pending. Frozen 77/23/10; SEC-03 OPEN, production NO-GO, Quant/AI HOLD. See [P02 review](../preparation/P02_CALENDAR_REVIEW.md).

**17 December 2026 — exact-source security closure CI PASS, further regression started.** [Run 50055782295](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/50055782295) on `f6822a3a10673da9b7724a359b514d1b93a20ed5`: all three jobs SUCCESS. Java production/test compilation; targeted H2 77/77 (45 security including five new MFA replacement cases, 10 phone, 22 settlement calendar); full synthetic 1302 discovered / 1167 passed / 135 conditional skips / 0 failures / 0 errors; frontend Node 200/200 and Vite build PASS, npm install reported zero vulnerabilities. Offline crypto, 12 persisted handle, 32 tick and 16 calendar checks passed. Follow-up avoids direct React effect state reset by keying account component to account identity; extends existing public standard-runner triggers for core MySQL/schema/browser, lint and release-container validation. Follow-up checks pending; original rotation and physical owner MFA acceptance not performed. 77/23/10 unchanged; SEC-03 OPEN, production NO-GO, Quant/AI HOLD.

**17 December 2026 — final SEC-03 closure candidate (not accepted).** Owner supplied disposable-rekey terminal evidence: 78 InnoDB tables including epoch; successful replacement, identical repeat fingerprint, original/invalid-key rejection and table data parity (73/77 identical, four authorized security tables changed). Rollback equality observed; exact injection marker not established by the pasted generic error. Owner reports protected-column checks, password/TOTP, regular-user login/role isolation, passkey unlock and recovery-code use/reuse rejection. These are owner-local reports, not cloud-reexecuted tests. Added owner-only MFA replacement and administrator passkey UI guard; four exact Node policy tests passed locally, Java/build/MySQL/browser acceptance pending. No original database rotation, calendar activation, public deployment or Quant/AI work. Frozen 77 COMPLETE / 23 PARTIAL / 10 OPEN; SEC-03 OPEN, production NO-GO, Quant/AI HOLD, INR0. [Evidence and original rotation gate](../preparation/PHASE3_FINAL_SECURITY_CLOSURE_2026-12-17.md).

**Handbook 17 December 2026 — SEC-03 read-only key preflight and verified review-only calendar fixtures (no live mutation).** New standalone JDK21 `scripts/SecurityKeyRekeyPreflight.java` compiled and its synthetic AES-GCM/wrong-key/tamper/HMAC self-tests PASS; unsafe `--execute` rejected. Exact original MySQL preflight NOT RUN; **no write-capable key migration exists yet**. Two exact-format NSE calendar CSVs prepared from official November normal T+1 (13 Nov -> 16 Nov) and December F&O source, 5+15 contiguous days, SHA-256 and nine F&O settlement pairs verified by new Python fixture checks, tamper rejection PASS. CSVs are review-only, owner calendar approvals/activation and amendment scan pending; no Dec EQUITY coverage fabricated. Prior exposed encryption key remains unchanged pending safe recovery-code, WebAuthn-handle and audit-fingerprint migration. Pending owner-reported NSE/EQUITY 13 Nov INR0 obligation untouched. See [17 Dec evidence](docs/preparation/PHASE3_SEC03_PREFLIGHT_AND_CALENDARS_2026-12-17.md). Frozen 77 COMPLETE / 23 PARTIAL / 10 OPEN, SEC-03 OPEN, C02 no replay, C03 offline, production NO-GO, Quant/AI HOLD until P10, INR0. Do not repeat passing baseline suites.

# InvestSmart — Living Developer Handbook

**Start here.** This is KC's source-linked study textbook for an AI-assisted project, designed for independent technical interviews. The first batch is usable but incomplete. Reviewed implementation checkpoint: `7de6517ab9782617067cd93d054be37be5b31541`. Read the [coverage matrix](COVERAGE-MATRIX.md) for exact gaps before relying on claims.

## Chapters
- [00 PROJECT AT A GLANCE](00-PROJECT-AT-A-GLANCE.md)
- [01 PROJECT HISTORY](01-PROJECT-HISTORY.md)
- [02 SYSTEM ARCHITECTURE](02-SYSTEM-ARCHITECTURE.md)
- [03 TECHNOLOGY STACK](03-TECHNOLOGY-STACK.md)
- [04 BACKEND DEEP DIVE](04-BACKEND-DEEP-DIVE.md)
- [05 FRONTEND DEEP DIVE](05-FRONTEND-DEEP-DIVE.md)
- [06 DATABASE DESIGN](06-DATABASE-DESIGN.md)
- [07 AUTHENTICATION AND SECURITY](07-AUTHENTICATION-AND-SECURITY.md)
- [08 FINANCIAL CONCEPTS](08-FINANCIAL-CONCEPTS.md)
- [09 FINANCIAL IMPLEMENTATION](09-FINANCIAL-IMPLEMENTATION.md)
- [10 API REFERENCE](10-API-REFERENCE.md)
- [11 CONCURRENCY AND TRANSACTIONS](11-CONCURRENCY-AND-TRANSACTIONS.md)
- [12 MARKET DATA INTEGRATION](12-MARKET-DATA-INTEGRATION.md)
- [13 TESTING AND VERIFICATION](13-TESTING-AND-VERIFICATION.md)
- [15 DEVOPS AND DEPLOYMENT](15-DEVOPS-AND-DEPLOYMENT.md)
- [19 INTERVIEW QUESTIONS](19-INTERVIEW-QUESTIONS.md)
- [20 PROJECT INTERVIEW PITCH](20-PROJECT-INTERVIEW-PITCH.md)
- [21 PRACTICAL CODE WALKTHROUGHS](21-PRACTICAL-CODE-WALKTHROUGHS.md)
- [22 QUANT AND AI ROADMAP](22-QUANT-AND-AI-ROADMAP.md)
- [23 KNOWN LIMITATIONS](23-KNOWN-LIMITATIONS.md)
- [24 STUDY AND REVISION PLAN](24-STUDY-AND-REVISION-PLAN.md)
- [GLOSSARY](GLOSSARY.md)
- [Coverage matrix](COVERAGE-MATRIX.md)
- [Changelog](CHANGELOG.md)

## Suggested order
Start at 00, 02, 03, then trace a buy (04), security (07), database (06), concurrency (11), finance (08–09), and interview questions (19). Do the exercises (21) without AI. Use the 30-day plan (24).

## Maintenance contract
On each meaningful source change, update affected chapter explanations, diagrams, API/schema/financial examples, evidence and limitations, interview questions, coverage and changelog. Record the implementation commit being documented. Documentation-only updates are not release certification. Preserve historical evidence, never invent contributions, do not commit secrets. For an incomplete batch, checkpoint exact gaps rather than claiming completeness. No automatic AI refresh workflow has been verified.

GitHub is the canonical copy. Bookmark this branch URL or use a desktop shortcut; local copies only update when refreshed. If active development changes branches, update the bookmark/shortcut deliberately.
