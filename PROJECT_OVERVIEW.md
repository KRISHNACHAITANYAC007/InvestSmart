# InvestSmart — simple project overview

**7 December 2026 — historical assignment lot evidence candidate (verification pending):** Exact atomic deletion correction 0b3b1b0f7f5d40d03106704808de0e46bed7b171 / CI47880837295 / job146846723985 synthetic stage passed; actual MySQL still running at inspection (job logs not yet available, BlobNotFound). Exact journal candidate 63392aa2f60f9ca6d3f0dd2b730cad05639dfc8d / CI47882339775 cancelled before job allocation, not a pass; its changes are retained in allocation candidate 52d5da1d43d3548237a2a1597c8e05104f173448 / CI47882847647 pending at inspection. Latest fully verified 1946a69c72fee2b1a74fa5c1f13c28c437c45899 / CI47871402495 / job146811549926 (913 backend/67 skipped, MySQL36/36, security40/40, frontend101/101, standalone/lint/build). Added single-statement read-only assignment lot validation: exact owned ASSIGNED_LOTS disposal journal, delivered units and linked known-cost settled lots for covered calls; exact DELIVER:SECURED_ASSIGN_DELIVERY journal, original owned acquired lot cost/stock/initial units and historical acquisition event for puts; opposite or non-assignment evidence must be absent. Current remaining holdings are deliberately not historical transfer evidence. Synthetic settled-at-event corruption and actual MySQL disposal quantity, acquisition cost and acquisition action corruption/restoration regressions added. No money writes, schema, provider, API or runtime activation changes. Exact candidate CI pending; fingerprints, later-disposal regression, bounded reporting and performance remain open. NEXT verify actual exact candidates (cancelled pending ancestors are not passes), resolve verified failures, complete fingerprints and remaining financial evidence, then bounded combined reporting and ordered core. Preserve all AMO, source, learning and deployment gates.


**7 December 2026 — secured-option allocation evidence candidate (verification pending):** Exact atomic deletion correction 0b3b1b0f7f5d40d03106704808de0e46bed7b171 / CI47880837295 / job146846723985 synthetic stage passed; isolated MySQL still running at inspection. Exact journal candidate 63392aa2f60f9ca6d3f0dd2b730cad05639dfc8d / CI47882339775 pending at inspection. No new completed acceptance. Last fully verified remains 1946a69c72fee2b1a74fa5c1f13c28c437c45899 / CI47871402495 / job146811549926 (913 backend/67 skipped, MySQL36/36, security40/40, frontend101/101, standalone/lint/build). Extended read-only single-statement projection for each exact opening collateral and payment allocation: settled-only source, original/remaining amount and state, matching owned reserve/spend/release allocation-event key/action/amount/link, absence for zero/inactive events, rejection of extra events attached to those allocations. Added synthetic source mismatch, expiry release mismatch/extra-event and actual isolated MySQL assignment release/payment-action corruption and restoration checks. No money mutation in application, schema change, provider calls, API/UI activation or guessed data. Journal fingerprints, lot/share-transfer evidence, query-performance acceptance and bounded combined reporting remain open. Exact new tests pending. NEXT inspect exact outstanding CI candidates, resolve confirmed failures, then complete remaining assignment lot/share evidence and bounded combined reporting without double counting, then ordered futures/investment/core. Preserve AMO, source, learning and deployment gates.


**7 December 2026 — secured-option cash journal reconciliation candidate (verification pending):** Exact fe57db244cf49fdde37b22fd7bc400d610c55cee / CI47878701485 / job146840441598 FAILED: 916 synthetic backend passes/67 skipped, actual MySQL35/36 (one error, no skips), same pre-correction security_events INSERT lock wait (assignment test line245). Exact atomic deletion correction 0b3b1b0f7f5d40d03106704808de0e46bed7b171 / CI47880837295 / job146846723985 synthetic backend stage passed; isolated MySQL running at inspection. Last fully verified remains 1946a69c72fee2b1a74fa5c1f13c28c437c45899 / CI47871402495 / job146811549926 (913 backend/67 skipped, MySQL36/36, security40/40, frontend101/101, standalone/lint/build). Added single-statement read-only owner/key/action/amount/reference reconciliation of opening collateral, opening fee reserve/spend, restricted premium journal and original obligation, each terminal spend/release/additional payment and assignment receipt; absent zero-value or alternate terminal event keys required. Added synthetic premium/buyback/expiry and isolated MySQL assignment receipt/payment corruption-and-restoration regressions. Payment reservation and spend are proof of one payment, not separate expenses; assignment premium is not total economic P&L. This checks named cash journal rows, not every allocation event, fingerprint or lot movement; no complete financial-report acceptance claimed. No schema, provider, activation or financial-write changes. Exact tests pending. NEXT verify both outstanding exact candidates, resolve confirmed failures, complete allocation/lot/share-transfer and bounded reporting evidence without double counting equity orders, then remaining ordered core. Preserve AMO, authorization, learning and deployment gates.


**7 December 2026 — actual MySQL deletion security-event transaction correction (candidate pending):** Exact e6c47759f9cae649251ef23ebc8eb57a3a57c476 / CI47878035910 / job146834918629 FAILED: synthetic 916 passed/67 skipped; isolated MySQL35/36 (one error, no skips), AdminService.deleteUser line86 / SecurityEvents.record line38 lock wait on security_events INSERT, test line237. Later fe57db244cf49fdde37b22fd7bc400d610c55cee / CI47878701485 / job146840441598 synthetic stage passed, isolated MySQL running at inspection; no final pass claimed. Root cause: deletion anonymizes security_events in outer transaction then suspends it for REQUIRES_NEW insertion into same table, causing self-blocking MySQL range/row locks. Narrow correction: acquire existing security mutex before anonymization and record successful deletion event in mandatory caller transaction with the same event classification/alert logic; other independent security event paths unchanged. Extended disposable MySQL regression with existing target event, rollback of successful deletion including event/audit, then committed deletion preserving other owner and anonymized target event. No authentication rule, schema, SMTP configuration or feature activation change. Exact candidate tests pending. Last fully verified 1946a69c72fee2b1a74fa5c1f13c28c437c45899 / CI47871402495 / job146811549926 (913 backend/67 skipped, MySQL36/36, security40/40, frontend101/101, standalone/lint/build). NEXT verify exact candidates, resolve confirmed defects, then owner-scoped opening/terminal journal and lot reconciliation and bounded reporting without double counting, then ordered futures/investment/core. Preserve all AMO, source, learning and deployment gates.


**7 December 2026 — assignment order reconciliation candidate (verification pending):** Corrected retained-owner fixture candidate e6c47759f9cae649251ef23ebc8eb57a3a57c476 / CI47878035910 / job146834918629 was in progress at inspection; no final pass claimed. Added read-only single-statement exact assignment equity-order verification (owner, stock/deliverable, units, frozen strike, notional, side, completed state and assignment source). Synthetic source mismatch and actual MySQL call-notional/put-side mismatch tests reject inconsistent evidence and check recovery after restoring synthetic rows. No money writes, provider calls, API exposure, schema or feature activation introduced by projection change. Exact new candidate tests pending. NEXT inspect both candidates, complete opening/terminal journal and lot evidence reconciliation and bounded combined reporting without counting assignment equity orders twice. Latest fully verified remains 1946a69c / CI47871402495 until exact later run passes. All AMO, source, learning and deployment gates preserved.


**7 December 2026 — exact assignment MySQL fixture correction (verification pending):** CI47857349036 / job146761788693 on d92a12352b167ab1eb2fa7d852c06a4c1bb8aa2d passed 908 backend / 63 skipped and actual MySQL32/32. CI47858664406 / job146767944956 on 892ca7532f73d52eb34eafaa62c52a1cc7e547eb passed 913 backend / 63 skipped and MySQL32/32. Latest fully verified scope remains 1946a69c72fee2b1a74fa5c1f13c28c437c45899 / CI47871402495 / job146811549926: 913 backend / 67 skipped, actual MySQL36/36, security40/40, frontend101/101, standalone/lint/build. Actual deletion CI47872737852 / job146818382081 and share-link CI47874410035 / job146824283649 failed the same actual MySQL assignment test (35 passed, 1 error, no skips): retained synthetic put owner lacked an initialized settlement account; 503 at lines 212 and 222 respectively. Synthetic stages passed (913 and 916 respectively, 67 skipped); subsequent frontend/standalone stages skipped. Projection CI47873382374 cancelled, not a pass. Fixed only the retained test owner's setup using the existing transactional initialize helper and asserted initialized status before opening. Production fail-closed behavior unchanged. New candidate CI pending; no new acceptance claimed. NEXT verify exact new run and resolve any remaining failure, then complete owner-scoped journal/order/lot reconciliation and bounded reporting without double-counting assignment equity orders; proceed to remaining futures/investment/core gates. Preserve AMO, source authorization, learning hold and deployment restrictions.


**Current CI checkpoint (7 December):** Exact durable share-link reconciliation candidate 098b89adacd3eee39e9052c166ffaafe176d8c5e / CI47874410035 is pending; no job assigned yet at inspection. The preceding terminal projection run CI47873382374 on 7135a0444424fa569889a609799adcd57a83fb3f is completed/cancelled, not a pass; its source is retained in the new candidate. Actual deletion CI47872737852 / job146818382081 on bc134c8ded3735370add69aaf0ad0f2e90f5963f remains in progress. Latest verified implementation remains 1946a69c / CI47871402495 / job146811549926 (913 backend passed/67 skipped, actual MySQL36/36, security40/40, frontend101/101, standalone/lint/build). No additional code or test pass is claimed by this documentation checkpoint. NEXT: inspect exact deletion and replacement projection/share-link CI logs; resolve verified failures. Complete owner-scoped journal/order/lot transfer reconciliation against durable option opening and terminal evidence, explicitly distinguish assignment net premium from total P&L, then integrate with bounded combined reporting without double-counting assignment equity orders. Existing period report and trade-combiner reviews do not establish integrated acceptance. Continue remaining ordered futures/investment/core work after scoped acceptance or documented blocker. Do not enqueue a redundant CI candidate just to record status; preserve all gates.


**Current checkpoint (7 December):** Exact 1946a69c72fee2b1a74fa5c1f13c28c437c45899 / CI47871402495 / job146811549926 completed successfully: 980 backend tests discovered, 913 passed, 67 skipped; actual isolated MySQL36/36 (assignment schema3/service1), security40/40, frontend101/101, standalone regressions, lint and build; zero failures/errors. Latest verified implementation in its tested scope is 1946a69c. Actual admin deletion candidate bc134c8ded3735370add69aaf0ad0f2e90f5963f / CI47872737852 / job146818382081 was still in progress; projection candidate 7135a0444424fa569889a609799adcd57a83fb3f / CI47873382374 was pending at check. Reviewed the terminal status query and added exact linked covered-call share reservation validation (owner, position, stock, original units and opening collateral units) for open and all terminal states, plus synthetic and isolated MySQL mismatch/recovery regressions. This is a read-only correction; no runtime registration, provider calls, schema or financial mutation in the application. New candidate tests pending. Combined journal/order/lot evidence and reporting, remaining secured-options acceptance, futures risk and all subsequent core work remain open.


**Current checkpoint (7 December):** Actual physical assignment acceptance: exact 1946a69c72fee2b1a74fa5c1f13c28c437c45899 / CI47871402495 / job146811549926 SUCCESS, 913 backend passed/67 skipped, isolated MySQL36/36 including assignment schema3/service1, security40/40, frontend101/101, standalone/lint/build. Actual MySQL deletion candidate bc134c8ded3735370add69aaf0ad0f2e90f5963f CI47872737852 running; terminal projection candidate 7135a0444424fa569889a609799adcd57a83fb3f CI47873382374 pending. No new feature enabled; combined reports and remaining acceptance open.


**Earlier checkpoint (7 December):** Assignment MySQL CI47871402495 synthetic stage passed; MySQL running, detailed logs unavailable. Actual deletion candidate bc134c8ded3735370add69aaf0ad0f2e90f5963f CI47872737852 pending. Internal owner-scoped terminal status projection and per-position financial evidence reconciliation implemented with tests for open, bought-back, unassigned expiry and assigned outcomes; exact tests pending. Assignment net premium is separate from option P&L. Combined reports, complete acceptance and runtime activation remain open. Latest fully verified 892ca7532.


**Earlier checkpoint (7 December):** CI47871402495 on 1946a69c72fee2b1a74fa5c1f13c28c437c45899: synthetic backend stage succeeded; actual MySQL stage running at last check; logs unavailable (404 BlobNotFound). Added real AdminService deletion acceptance to isolated assignment service test, including wrong confirmation, owned-row deletion, other assigned account preservation and audit. New exact candidate pending; no feature enabled. Latest fully verified remains 892ca7532. Next: verify both candidates, terminal projection and reporting.


**Earlier checkpoint (7 December):** Exact d92a12352b167ab1eb2fa7d852c06a4c1bb8aa2d / CI47857349036 / job146761788693 passed 908 backend tests (63 skipped), actual MySQL32/32 including expiry schema3/service1. Exact 892ca7532f73d52eb34eafaa62c52a1cc7e547eb / CI47858664406 / job146767944956 passed 913 backend tests (63 skipped), CoveredCallPositionsTests13/13, assignment schema2/2, security40/40, actual MySQL32/32 (assignment-specific MySQL not included), frontend101/101, standalone/lint/build. Zero failures/errors. Added opt-in assignment schema3/service1 covering migration replay and legacy preservation, constraints, both option transfers, linked collateral protection, rollback, owner isolation, duplicate identities, competing expiry, restart and dump restore; extended synthetic admin deletion fixture. Exact new candidate tests pending; actual MySQL admin deletion, terminal projection/reporting and broader acceptance remain open. No feature enabled.


**Earlier checkpoint (7 December):** expiry-specific MySQL candidate CI47857349036 synthetic stage passed; actual MySQL32 pending. Full posted physical assignment for both secured-option types implemented with exact equity order/lot/holding/cash reconciliation and mutually exclusive terminal outcomes; new CI pending. Last fully verified 037842ed.

**Earlier checkpoint (7 December):** early closure actual MySQL and synthetic unassigned expiry passed exact CI47846493170 (908 backend passes/59 skips, actual MySQL28/28, frontend101/101). Added actual expiry MySQL and deletion acceptance; exact new CI pending.

**Earlier checkpoint (7 December):** early closure implementation passed exact CI47844168764 (903 backend passes/55 skips, actual MySQL24/24, frontend101/101). Closure-specific MySQL candidate failed missing fixture; corrected and added reviewed unassigned expiry; new CI pending.

**Earlier checkpoint (7 December):** secured-option early buyback synthetic stage passed CI47844168764; full run pending. Added actual MySQL migration, both option buybacks, concurrent replay, rollback, released share selling, restart/restore and deletion tests; new exact CI pending.

**Earlier checkpoint (7 December):** covered-call actual MySQL and deletion passed exact CI47842909003 (898 backend passes/55 skips, actual MySQL24/24, frontend101/101). Full-position secured-option buyback and exact linked collateral release implemented; new CI pending. Expiry/assignment and runtime activation remain unavailable.

**Earlier checkpoint (7 December):** covered-call service4/4 and schema2/2 passed, but exact CI47842077711 failed one deletion fixture assertion (missing inserted rows). Corrected fixture and added actual MySQL covered-call acceptance; new CI pending. Last full pass ec453c97.

**Earlier checkpoint (7 December):** shared delivered-share collateral passed exact CI47840117936 (892 backend passes/51 skips, actual MySQL20/20, frontend101/101). Covered-call opening using shared delivered collateral, reviewed additional cash, fee and restricted premium implemented; exact CI pending. No terminal release or feature activation.

**Earlier checkpoint (7 December):** share collateral synthetic backend stage passed CI47839132050; full run pending. Added isolated MySQL migration, real sale race, partial fill, cancel/replace, rollback and restart/restore tests; new exact CI pending. No covered-call activation.

**Earlier checkpoint (7 December):** actual secured-put opening passed CI47836857354 (885 backend passes/47 skips, actual MySQL16/16, frontend101/101). Durable shared delivered-share collateral and direct/conditional/paper/OCO protections implemented; new exact CI pending. No covered-call activation or terminal release.

**Earlier checkpoint (7 December):** cash-secured put opening passed exact CI47835574589 attempt2 (885 backend passes/43 skips, existing MySQL12/12, frontend101/101). Actual secured-put MySQL candidate CI47836857354 running; shared delivered-share collateral paths reviewed, implementation still pending. No feature enabled.

**Earlier checkpoint (7 December):** secured-put opening CI47835574589 attempt1 failed before compilation due to Maven Central HTTP429; exact retry running. Added disposable MySQL migration, cross-product cash, rollback, replay and restart/restore tests; new CI pending. Last fully verified candidate remains 0c276de8. No feature enabled.

**Current checkpoint (7 December):** futures bounded recovery and terminal risk regressions passed exact CI47833752700 (879 backend passes/43 skips, isolated MySQL12/12, frontend101/101, standalone/lint/build). Cash-secured put opening candidate awaiting CI: shared settled cash, restricted premium, durable owner replay and rollback. Covered calls, expiry/assignment, collateral release, actual MySQL and trusted-data/UI acceptance remain open. No feature enabled.

**Earlier futures checkpoint (7 December):** Early closure CI47832779225 passed in synthetic and isolated MySQL scope. Bounded recovery and remaining short/debt, rollback, race and deletion regression candidate awaits CI; no new feature enabled.

**Earlier futures checkpoint (7 December):** selected position variation/fee and report passed CI47831472442 (875 backend passes, 12 isolated MySQL, 101 frontend). Full-position early closure candidate awaiting exact CI; remaining risk and authorized-data gates stay open. No new feature enabled.

**Earlier futures checkpoint (7 December):** actual isolated futures MySQL4/4 passed CI47830096297, along with basket/alert8/8, 874 backend and 101 frontend passes. Selected variation/fee report candidate awaits CI; early closure and risk remain open. No new feature enabled.

**Earlier futures checkpoint (7 December):** daily marks passed synthetic CI47828543214; isolated MySQL migration, competing cash, duplicate marking, debt and backup/restore tests are added, awaiting exact CI. No new feature enabled; risk/early close and report acceptance remain.

For the essential checks before resuming Quant/AI, follow [the before-Quant/AI checklist](BEFORE_QUANT_AI_CHECKLIST.md).

Read [the simple explanation of core work and the future Quant/AI experience](BEFORE_QUANT_AI_WORK_EXPLAINED.md) for what we have been doing and why.

Current verified candidate: 0c276de8 / CI47833752700. New secured-put opening candidate CI pending; futures authorized-data/runtime and all remaining core acceptance stay open.

Updated: 7 December 2026.

Follow the bold AI, QUANT and final-check stages in the [ordered release-path checklist](V3_SIMPLE_CHECKLIST.md#road-from-the-next-task-to-deployment-checks). The essential checks are complete for their reviewed scope; all core features and combined core acceptance now precede Quant/AI. Further Quant and AI implementation is held for learning.

## What we are building

For a simple checklist of **done / working on / next**, read [V3_SIMPLE_CHECKLIST.md](V3_SIMPLE_CHECKLIST.md). It also explains AI terms in everyday words.

InvestSmart is a place to practise investing with virtual money. You can explore market information, use paper trades, follow your holdings and learn how trading works without placing real broker orders. V3 aims to make these simulations and their explanations more complete before public launch.

## What adding AI could look like

Picture a learning panel alongside the existing markets and portfolio screens. You could ask “What does diversification mean?” or, with your permission, “Explain the concentration in my portfolio.” The assistant would use available evidence, explain it in plain words and show its sources and timestamps. If information is missing or stale, it should say so.

This is the intended experience. An optional local preview now explains equity numbers using normal Java code; isolated browser checks pass, while full-app/device acceptance remains pending. The older learning assistant remains disabled and unrouted. The new local preview has an optional development-only screen and navigation link. The Advanced AI Agent is a major planned V3 feature; release priority remains nonblocking P2. No live model or multi-step agent is enabled.

An assistant explains information. A future agent could select approved read-only information tools, within the approved staged scope; those tools are not enabled yet. Neither would control your account, bypass permissions, invent prices or place real orders. Financial calculations and trading restrictions stay in normal backend code. A vector database, RAG or multiple agents are not currently required.

## Advanced AI direction ? 2026-11-23

The planned companion will analyze only your paper portfolio, explain observed performance/risk, compare permitted stock information, cite news, explore hypothetical changes and prepare paper-order previews. Bounded tools do the work through existing Java services. Confirmed app actions come later through normal authenticated confirmation; the model cannot confirm for you. AI-1 is an offline foundation only; AI-2 portfolio tools are now authorized; live services/actions remain gated. The feature remains default off, with no paid provider or persisted chats. CORE-05-B2 and other non-AI priorities remain intact.

## Done

- [x] Added internal plain-language equity summaries: available unrealized P&L and largest-listing weights, with clear missing-data warnings. Duplicate listing rows are combined. Twenty-eight backend tests passed. These summaries now feed an optional local preview; isolated synthetic browser checks now pass; full-app/device acceptance remains pending.

- [x] First AI-2 backend tool: reads only the active user's equity holdings with explicit consent, checks cached prices/timestamps and shows equity-only weights and available unrealized P&L. Twenty-two tests passed; this is not a finished chat screen or whole-account analysis.

- [x] Advanced AI Agent AI-1 foundation implemented/tested: offline mock, provider interface, empty tool registry and authenticated consent-aware boundary; 35 tests passed. No real portfolio tools or live provider are enabled. AI-2 read-only work is now authorized and in progress.

- [x] Preserved V2 accounts, data, security, paper trading and release work while prioritizing V3.
- [x] Prepared the V3 roadmap and feature inventory.
- [x] Created the personalized AI learning roadmap. This does not mean your personal study is completed.
- [x] Built the internal journal reader: it reads only the active user's records without changing money.
- [x] Built funding-evidence checks: reserve/spend/release records are compared with their source allocations; missing or inconsistent evidence is flagged.
- [x] Verified those reporting foundations with focused/regression tests and isolated MySQL concurrency, restart and restore checks. Exact results are in the handoff.
- [x] Removed two unused generated starter guides: HELP.md and frontend/README.md. Kept real project requirements and evidence.
- [x] Added and tested an internal financing-event classifier: borrowing contribution, interest accrued and interest paid stay separate. Five new tests and the existing funding/journal tests passed (21 tests total). An internal reader now connects these meanings to owned saved financing events. A report screen and complete totals remain pending.

## Working on now

- [~] AI-2: local consent-based conversation preview is implemented with three supported equity questions, cancel/clear controls and temporary history. All 33 selected backend tests and four frontend tests pass, along with lint and build. Synthetic browser interaction/layout checks now pass. Full-app/device acceptance remains pending; fee/interest reconciliation is next. No live model or whole-account analysis is enabled.

- [~] AI-2 is now authorized. The first internal portfolio tool reads only the signed-in user's equity holdings with consent and quote timestamps. Tests passed; the optional local screen reads this evidence; no live model receives it. Stale numbers stay unavailable.

- [~] Explain fees and financing interest without counting a charge twice. The internal interest, same-day fees, trade-overlap and date-range readers are built and tested. Funding-source checks now run within the date-range reader and pass local and MySQL integration checks. Linked-charge grouping now also passes local and MySQL checks. Unknown refund effects and complete account reports remain unfinished. Existing charging policies are unchanged.
- [~] Reporting overall: backend foundations exist; complete statements, reporting screens and downloads are still pending.

## Next and later

- [ ] Finish fee/interest source verification and period reconciliation.
- [ ] Add approved reporting APIs, screens and safe exports.
- [ ] Continue the scoped AMO, basket, alert/depth, futures, secured options, fund/SIP and eligible ETF/bond simulation work.
- [ ] Review and test the optional educational AI assistant before enabling it. Teach the relevant concepts from the learning roadmap during approved AI implementation.
- [ ] Complete V3 testing and production-readiness checks; launch only after deployment is explicitly resumed and approved.
- [ ] Android app after web acceptance, then iOS app.

## Why the other documents remain

The handoff is the technical history; the work queue tells the next developer what to do. The deployment checklist is the only list of open owner actions. Security/release reports preserve evidence; deployment instructions are needed when launch resumes. Technical plans explain implementation details. They are not disposable duplicates of this overview.

Deployment is **PAUSED BY OWNER DECISION**. M01–M32 remain on hold. Historical release status is **7 PASS / 2 FAIL / 17 BLOCKED**, not a V3 readiness certificate. No purchases, paid AI activation, credential changes or deployment are authorized by this overview.

Keep this file short and update Done/Working on now/Next after meaningful milestones. Use [x] only for evidence-backed completion. Put technical evidence in the handoff and personal study progress in the AI learning roadmap; do not create another owner-dependency checklist here.

Quant research progress and study: [master plan](QUANT_ENGINE_MASTER_PLAN.md), [progress](QUANT_ENGINE_PROGRESS.md), [learning guide](QUANT_ENGINE_LEARNING_GUIDE.md). The initial validator is not a strategy engine or backtester; detailed audit and test verification are still in progress.
