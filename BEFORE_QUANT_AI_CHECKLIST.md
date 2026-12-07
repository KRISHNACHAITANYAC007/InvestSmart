# Before Quant and AI - active work

**7 December 2026 — secured-option cash journal and allocation evidence VERIFIED:** Exact 52d5da1d43d3548237a2a1597c8e05104f173448 / CI47882847647 / job146853159707 completed SUCCESS. Inspected exact logs: 983 synthetic tests discovered, 916 passed, 67 skipped, zero failures/errors; actual isolated MySQL36/36, no skips/errors/failures, assignment service regression passed; security40/40, frontend101/101, standalone regressions, lint and build passed. Latest fully verified implementation in tested scope (not full product or release acceptance). Journal-only CI47882339775 and historical lot-only CI47883406426 cancelled; cash journal implementation verified through this exact descendant, historical lot implementation retained in later candidates. Fingerprint and historical lot candidate 83558a08cbf29bc9d5c870f4f1e711eeb8ed3607 / CI47884326219 / job146858967424 running synthetic stage at inspection; subsequent real paper-sale regression candidate 1deb7e5892baee6b0bbe45f1f22b6f9c24765793 / CI47885008893 pending. NEXT verify exact candidates and resolve confirmed failures, implement bounded combined reporting without counting assignment equity orders or journal/allocation pairs twice, then query-performance acceptance and ordered remaining core. Documentation-only checkpoint avoids redundant CI. Preserve AMO, data-rights, learning and deployment gates.


**7 December 2026 — subsequent paper share sale historical assignment regression (verification pending):** Exact 52d5da1d43d3548237a2a1597c8e05104f173448 / CI47882847647 / job146853159707 synthetic stage passed, isolated MySQL running at inspection; exact job logs not yet available (BlobNotFound). Fingerprint candidate 83558a08cbf29bc9d5c870f4f1e711eeb8ed3607 / CI47884326219 pending at inspection; journal-only CI47882339775 and lot-only CI47883406426 cancelled, not passes, retained in descendants. Latest fully verified 0b3b1b0f7f5d40d03106704808de0e46bed7b171 / CI47880837295 / job146846723985 (916 backend/67 skipped, actual MySQL36/36, security40/40, frontend101/101, standalone/lint/build). Extended existing disposable MySQL assignment regression through actual OrderService.sellStock using controlled post-assignment synthetic clock, mocked exact-listing quote/session and reviewed synthetic equity calendar with closed intervening days. Sell ten unpledged shares, verify remaining five protected, assigned lot consumed by normal sale events, unchanged original acquisition quantity/cost and assignment event/journal rows, exact 600 reusable pending sale credit and calendar date, unchanged original assignment views before and after dump/restore; existing deletion/rollback/retained owner checks remain. No direct edit of remaining shares for sale, production code or provider/activation change. CI pending; no new test acceptance claimed. NEXT inspect outstanding exact runs, resolve confirmed failures, implement bounded combined reporting and query-performance acceptance, then ordered remaining core. Preserve all AMO, data-rights, learning and deployment gates.


**7 December 2026 — secured-option canonical journal fingerprint candidate (verification pending):** Exact allocation candidate 52d5da1d43d3548237a2a1597c8e05104f173448 / CI47882847647 / job146853159707 synthetic stage passed, actual MySQL running at inspection; job logs not yet available (BlobNotFound). Historical lot candidate dcc130f2eb7b0d9c8f25316ce011b2c9cde38b97 / CI47883406426 pending at inspection. Latest fully verified 0b3b1b0f7f5d40d03106704808de0e46bed7b171 / CI47880837295 / job146846723985 (916 backend/67 skipped, MySQL36/36, security40/40, frontend101/101, standalone/lint/build). Extracted the existing byte-identical canonical SHA-256 encoding into a shared pure SettlementFunds helper, used unchanged by the journal writer. Read-only secured-option projection reads owner-scoped original fingerprint fields in the same statement snapshot, reconstructs exact opening reservation, fee reserve/spend, restricted premium instructions (source/exchange/segment/date/policy), terminal spend/release/payment and physical disposal/delivery instructions from durable evidence. Rejects mismatched digests and unexpected inactive fingerprints. Synthetic premium fingerprint and isolated MySQL disposal/acquisition/payment fingerprint-only corruption-and-restoration regressions added. No hash-format change, schema, provider, activation or new financial mutation. This is consistency verification, not cryptographic proof against an attacker able to rewrite all evidence. Exact new tests pending. NEXT verify exact outstanding runs and resolve failures, add subsequent legitimate share disposal acceptance, bounded combined reporting and query-performance checks, then remaining ordered futures/investment/core. Preserve AMO, source, learning and deployment gates.


**7 December 2026 — actual MySQL account-deletion correction VERIFIED:** Exact 0b3b1b0f7f5d40d03106704808de0e46bed7b171 / CI47880837295 / job146846723985 completed SUCCESS. Inspected exact job logs: 983 synthetic tests discovered, 916 passed, 67 skipped, zero failures/errors; 40 security integration tests passed; actual isolated MySQL36/36, no skips/errors/failures, assignment service regression passed including deletion rollback, security event/audit atomicity, target anonymization and retained-owner isolation. Standalone regressions, frontend regression, lint and build stages passed. This is the latest fully verified implementation in tested scope; no full feature or release acceptance. Exact allocation candidate 52d5da1d43d3548237a2a1597c8e05104f173448 / CI47882847647 / job146853159707 synthetic stage in progress at inspection. Historical assignment lot candidate dcc130f2eb7b0d9c8f25316ce011b2c9cde38b97 / CI47883406426 pending at inspection. Journal-only CI47882339775 cancelled, not verified independently; retained in descendants. NEXT verify exact outstanding candidates; resolve confirmed failures; complete fingerprints and historical later-disposal regression, bounded reporting and performance evidence. This documentation-only checkpoint does not trigger redundant CI. Preserve AMO, authorization, learning and deployment gates.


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


- [~] Full posted physical assignment of secured puts and covered calls implemented with reviewed final transfer evidence, exact shared ledger/holding/order reconciliation and mutually exclusive terminal outcomes; synthetic CI passed CI47858664406; actual assignment MySQL migration/transfer/race/rollback/restart/restore passed CI47871402495; actual deletion/status/report acceptance remains open.

- [x] Reviewed final unassigned expiry, exact fee/collateral release, immutable mutually exclusive terminal evidence, actual MySQL migration, race, rollback, restart/restore and synthetic deletion regression passed CI47857349036 in tested scope.

- [x] Early buyback and linked cash/share release, actual MySQL migration/concurrency/rollback/recovery and owner deletion verified CI47846493170.

- [x] Internal covered-call opening, reviewed contract/execution/listing, shared share/cash collateral, restricted premium, fees, owner replay, cross-option execution checks and deletion verified in CI47842909003 including actual MySQL4/4.

Earlier checkpoint (7 December 2026): 037842ed fully verified CI47846493170 (908 backend passes/59 skips, actual MySQL28/28, frontend101/101).

Updated: 7 December 2026. Owner explicitly requests completion of ALL previously deferred core work before resuming Quant/AI.

The earlier three essential foundation reviews remain complete with evidence in [PRE_QUANT_AI_FOUNDATION_REVIEW.md](PRE_QUANT_AI_FOUNDATION_REVIEW.md). The user has now returned the whole after-market paper-order feature to this checklist. Individual tested components do not complete the feature. Reports, baskets and price alerts were reactivated on 7 December. All remaining entries from [AFTER_QUANT_AI_BACKLOG.md](AFTER_QUANT_AI_BACKLOG.md) are now active below. The earlier deferral is superseded; evidence and learning hold remain.

## **After-market paper orders - complete feature required**

- [x] Save internal queued orders and keep their virtual money aside safely.
- [x] Handle repeated requests, cancellation and expiry without duplicating money movements.
- [x] Check concurrent money changes, database restart and restoring a backup in the tested scenarios.
- [x] Read explicit reviewed session dates; missing dates never become guessed trading days.
- [x] Validate bounded broker classification and suspension responses without exposing credentials.
- [x] Combine both observations in a bounded, five-minute cache; fetch outside money transactions.
- [x] Check that expired evidence blocks a new reservation while existing retries and refunds stay safe.
- [x] Define immutable source facts and a reproducible version for future evidence storage.
- [x] Save and verify durable evidence for the internal prepared-source path; cache loss never erases its stored facts.
- [x] Enforce quantity steps/caps and freeze supported rule snapshots for internal orders.
- [~] Enforce exact price ticks; synthetic unit policies pass, but real broker tick-unit confirmation remains unfinished.
- [~] Add guarded APIs to submit, list, inspect and cancel only the signed-in user's orders. Owned API, source-preparation gateway and opt-in runtime wiring pass local checks; real-data/full acceptance remains unfinished.
- [~] Recheck current prices, eligibility and session before opening-session execution. Internal execution passes local accounting and actual MySQL rollback/restart/queued-and-filled restore tests; actual provider trade-time source hardening candidate pending CI, trusted-data acceptance remains.
- [~] Finish execution/cancellation races, worker recovery and duplicate-fill prevention. Local race/worker cases and actual MySQL opening-fill restart/restore tests pass; final integrated acceptance remains.
- [~] Add the order screens and complete real-browser/mobile checks. Opt-in form/list/cancel/retry, refresh recovery and owned actual-fill/fee/waiting display passed current CI98frontend tests/lint/build on8e6d45b9; rendered/mobile acceptance remains.
- [x] Owned AMO queue deletion cleanup repair passed synthetic security regression in CI; wrong confirmation and unrelated-row isolation tested. Full AMO acceptance remains open.
- [ ] Verify the complete feature against trusted data before enabling it.

**Latest evidence:** full local backend package passed820tests, with31opt-in tests skipped and0failures/errors; frontend70tests/lint/build passed. Separate enabled MySQL opening-fill recovery and receipt projection check passed after restart/restore. Skips are not passes and the local build is not release acceptance. Browser/rendered/mobile, primary broker tick-unit/trusted-data and final acceptance remain open. Flags stay off; full AMO remains active.


**Current state:** full frontend regression/lint/build and backend synthetic CI passed on8e6d45b9; rendered/accessibility, opt-in MySQL and trusted-data acceptance remain pending. The next acceptance checks are waiting on the canonical AMO inputs in [DEPLOYMENT_CHECKLIST.md](DEPLOYMENT_CHECKLIST.md#open-items-needed-from-you). Do not reopen completed work or mark AMO complete while rendered and trusted-data evidence is missing.

Feature acceptance requires the full safe path: reviewed source/session preparation, owned APIs, opening-session fill/accounting, cancellation/expiry/recovery, usable screens and scoped browser verification, then integrated data/security/financial/restart checks. Missing trusted inputs must stay unavailable; no guessed prices, tick units or calendars. Local synthetic tests do not establish live-data acceptance.

## Financial reports — CORE-05 (active)

- [x] Existing owned, bounded journal API, report UI and JSON export have earlier scoped verification; unsupported full-account totals remain unavailable.
- [x] Reject contradictory coverage flags at exact initialization instant, including nanosecond boundaries. Two new tests reproduced the defect; all 11 focused presentation tests pass after repair.
- [x] Verified two additional export compatibility tests for inconsistent coverage, unavailable summaries, exact money and separate alternatives.
- [x] Enforce matching journal action/interpretation and null invalid-row magnitude; 15 focused tests pass after one reproduced failure.
- [~] Complete supported period-report scope, using existing evidence only; preserve missing history, alternative direct/grouped views and unavailable complete-account totals.
- [x] Full current frontend regression/lint/build passed on8e6d45b9.
- [ ] Complete rendered desktop/mobile, keyboard/accessibility and actual JSON file-save/open acceptance.
- [~] Verified basket selected report -180.05 settled and 0.00 reserved without double-counting acquisition metadata in actual MySQL; other-product/combined reconciliation remains.

## Basket orders — CORE-03 (active)

- [x] Offline bounded CASH equity limit-buy basket definition and supplied-preview aggregation; 22 synthetic checks passed. No runtime or reservation.
- [x] Unregistered owned snapshot adapter boundary; 12 synthetic assertions pass. No concrete source integration.
- [x] Concrete default-off internal server source using actual ticket checks and one initialized settlement snapshot; two Spring/H2 integration tests and full CI passed. Preview reserves nothing and never guarantees fills; actual source and MySQL acceptance remain pending.
- [x] Immutable normalized basket request key and versioned ordered economic payload fingerprint; 16 standalone Java assertions passed. No persistent replay yet.
- [x] Durable parent/leg schema, managed migration and matching fresh/runtime baselines; two isolated schema regression tests passed in CI. Actual MySQL migration verification remains open.
- [x] Internal transactional submission, shared per-leg reservations, replay and cancellation; three isolated Spring/H2 tests passed in CI. Actual MySQL and concurrent/restart acceptance remains open.
- [x] Bounded expiry recovery and second-leg transactional rollback passed isolated Spring/H2 regression. Actual fill, partial execution, concurrency and restart recovery remain open.
- [ ] Verify guarded APIs, UI and final financial/security acceptance before enabling anything.

- [x] Three concurrent submission/refund regressions passed isolated H2 CI (8/8 basket order tests).
- [x] Internal guarded full-leg execution and aggregate partial success passed isolated H2 CI (12/12 basket order tests), including fee/refund, receipt rollback and fill/cancel race.
- [x] Internal source gateway and durable bounded worker passed isolated H2 CI (16/16 basket order tests). Cross-product/duplicate fill, MySQL/restart/restore, API/UI and final acceptance remain open.

- [x] Simultaneous duplicate-fill and AMO-versus-basket shared cash regression tests passed CI47822755623; 18 basket H2 tests.
- [x] Isolated actual MySQL 4/4 passed CI47822755623: managed migration replay, fresh/runtime parity, cross-product competition, duplicate fill, restart/queued and filled restore, exact selected report and fee reconciliation. No live data or retained DB acceptance.

## Price alerts — CORE-04-A (active)

- [x] Offline one-shot price-alert definition and pure evaluation; 28 synthetic checks passed, including stale/future/replayed quote and expiry cases.
- [~] Wire owned alert management and trusted fresh-price adapter; candidate decisions do not trigger notifications or change accounts.
- [x] Pure revision-bound alert transition plan; 16 synthetic assertions pass, including replay, foreign owner, cancellation and expiry.
- [~] Durable management and atomic idempotent trigger/history passed synthetic CI; bounded verified-source worker and cursor recovery passed CI47823215602, actual isolated MySQL migration/concurrent trigger/restart/restore passed CI47825097093 (4 alert tests).
- [~] Default-off owned API and notification history projection passed CI47823865649; in-app screen passed CI47824345981 and CI47825097093 (101 frontend tests); rendered lifecycle/accessibility and device evidence remain. External channels or new paid services are not authorized.
- [x] Separate default-off quote-free expiry job passed CI47826331912; bounded expiry without provider calls verified in synthetic scope. Scheduled quote polling remains unavailable pending shared rate-budget and provider permission evidence.
- [ ] Final trusted-data and integrated acceptance before activation.

- [x] Durable owner-bound alert management, matching migration/schema, atomic revision and unique history, account deletion and eight new regressions passed synthetic CI on926465fb. No source worker, external notification or enabled runtime.

## Market depth — active

- [x] Offline display-only equity depth snapshot validator; 25 synthetic assertions pass. No provider integration or permission established.
- [~] Official V3 full quote contract reviewed (five levels per side, exact identity, response-generation timestamp distinct from trade time). No authorized source integration; see deployment checklist. Verify session/freshness evidence before displaying any level.
- [ ] Implement bounded owned read/display with clear stale, missing and unsupported states; never invent bid/ask levels or quantities.
- [ ] Verify provider contract, permissions, error handling, security, rendered desktop/mobile and accessibility.

## Futures practice — active

- [x] Unregistered bounded reviewed-date recovery, short closure/debt/rollback, next-mark deficit recovery, actual MySQL mark-versus-close race and account deletion closure checks passed exact CI47833752700.
- [~] Authoritative mark/closure arbitration, reviewed liquidation policy (if supported), trusted-data and guarded runtime/UI acceptance remain open; do not guess rules.

- [x] Exact daily mark candidate CI47828543214 verified six futures service and two schema synthetic tests; no actual futures MySQL acceptance yet.
- [x] Actual isolated futures MySQL schema3/service1 passed CI47830096297; migration/replay, cross-product basket competition, duplicate marks, debt and open/settled restart/restore verified in disposable database.
- [x] Owned selected futures variation/fee and margin report reconciliation, H2 corruption/ownership and actual MySQL restore assertions passed CI47831472442.
- [x] Full-position early closure, guarded marks/replay, selected report, isolated MySQL migration and concurrent/restore regressions passed CI47832779225.

- [x] Offline exact daily variation calculation for supplied reviewed owned long/short positions; 32 assertions pass. No durable marking or margin lifecycle.

- [~] Unregistered durable position opening, exact reviewed contract/session/margin/fee evidence, shared settled-cash reservations and owner replay passed synthetic and isolated MySQL. Actual authorized source and complete lifecycle remain unavailable.
- [~] Unregistered durable daily marks, reviewed next trading date, cash-settled posted gains/losses, shared margin top-up/deficit and final release passed synthetic and isolated MySQL. Early closure, liquidation policy, actual trusted source and full risk/fee/debt/recovery acceptance remain open.
- [ ] Verify shared reservations, concurrent changes, exact accounting, retries, restart/restore and trusted-data/UI acceptance.

- [x] Exact opening candidate CI47827816121 passed synthetic opening, schema and owned deletion regressions; actual MySQL futures and combined acceptance remain open.

## Secured option selling — active

- [x] Disposable secured-put MySQL migration/fresh/runtime, actual futures cash competition, rollback, duplicate identity, restricted premium and restart/backup restore passed exact CI47836857354 (4 secured-put actual tests).

- [x] Offline covered-call/cash-secured-put coverage preview; 22 assertions pass. Not full margin or collateral reservation.
- [x] Unregistered cash-secured put opening: reviewed owner/request-bound execution, shared settled-only cash collateral at least full strike notional, fee payment, restricted premium, durable replay and matching schema passed synthetic CI47835574589 attempt2 (4 service + 2 schema tests). No release/assignment, live source, covered-call or actual MySQL acceptance yet.

- [ ] Complete only supported covered/cash-secured paper positions using verified option terms and authorized price/expiry data.
- [x] Shared cash and delivered-share reservation, protected lot disposal, direct/conditional/paper and OCO guards passed CI47839132050; actual MySQL sale race, partial-fill, replace/cancel, rollback and restart/restore passed CI47840117936. Terminal collateral release remains separate.
- [ ] Verify expiry/closure, collateral release, losses/fees, retries, concurrency, recovery and trusted-data/UI acceptance.

## Mutual funds and SIPs — active

- [x] Offline NAV subscription preview and SIP occurrence identity; 9 + 9 assertions pass. No actual NAV/source, schedule or purchase integration.

- [ ] Complete supported purchases using verified NAV, eligibility and trading/settlement rules; missing evidence stays unavailable.
- [ ] Complete bounded paper SIP scheduling, idempotent per-occurrence purchases, cancellation, retries and explicit failure outcomes.
- [ ] Verify money/units/fees, concurrent funds, restart/recovery, owned history and trusted-data/UI acceptance.

## Additional eligible ETFs and bonds — active

- [x] Offline explicitly reviewed product/quote-basis and cash estimate; 18 assertions pass. No eligible instrument expansion or actual execution.

- [ ] Inspect and extend existing services only for supported instruments with verified eligibility, contract terms, price and settlement data.
- [ ] Verify product-specific accounting, rounding, ownership, risk, concurrency, missing-data states, recovery and trusted-data/UI acceptance.

## Combined core completion checks — active before Quant/AI

- [ ] Complete all active core sections with evidence; no implicit deferrals.
- [ ] Run combined financial, ownership, security, data-quality and performance checks on the exact core candidate.
- [ ] Verify retained-account preservation on isolated copies, managed/fresh/runtime schema parity, migration, restart, backup restoration and retries.
- [ ] Complete applicable rendered desktop/mobile, keyboard, accessibility and device checks.
- [ ] Reconcile focused checklist, V3 checklist, feature inventory, handoff and work queue.
- [ ] Confirm all required trusted-data and feature acceptance gates are satisfied. No feature activation, merge or deployment without separate authorization. Final post-Quant/AI release-candidate regression and production gates still apply.

## Learning hold and completion rule

Quant/AI remains on hold until every active core feature is verified complete and the owner separately confirms learning readiness. No live model or deployment is authorized. Owner dependencies stay exclusively in [DEPLOYMENT_CHECKLIST.md](DEPLOYMENT_CHECKLIST.md). Remove each active section only when all its work is complete with evidence, or following a new explicit user deferral. Keep each reactivated feature active across implementation checkpoints until scoped completion or explicit owner deferral; do not present a tested subunit as full completion.
