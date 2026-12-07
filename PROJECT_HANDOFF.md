# InvestSmart Project Handoff

## 7 December 2026 — futures risk, terminal races and bounded recovery candidate (CI pending)
- Exact cc465b358b49b32dc635d67333a3322fe35e5a9e / CI47832779225 / job146675719295 completed SUCCESS: 920 discovered/877 backend passed/43 skipped/0 failures/errors, isolated MySQL12/12, frontend101/101, standalone/lint/build; early closure synthetic and actual MySQL scope verified.
- Added unregistered bounded FuturesMarkWorker: stable position-ID cursor, explicit next reviewed FNO calendar date, one mark per candidate/sweep, missing evidence waits, shared locked marking rechecks evidence and excludes terminal closures. Source must withhold contradictory execution/closure evidence; no provider, scheduler, automatic liquidation or guessed date. The marked count represents successful apply calls (including replay), not guaranteed new records. Remaining authoritative evidence arbitration is a trusted-source integration gate.
- Added synthetic short-position loss/debt and atomic closure insert-failure rollback, next-reviewed-mark deficit recovery and terminal worker exclusion. Expanded actual MySQL marking-versus-closure competing transition and selected report reconciliation; expanded existing confirmed account deletion regression to cover owned closure cascade and unrelated row preservation. No account or retained database changes.
- New candidate verification pending: full synthetic backend, isolated MySQL futures/basket/alert, standalone and frontend CI. Do not count unexecuted tests as passes. NEXT verify exact prior and current CI, fix verified failures; complete remaining risk acceptance and source gating; then secured options, funds/SIPs, listed products, basket APIs/UI and combined core. No runtime/source activation, Quant/AI, merge or deployment.


## 7 December 2026 — exact selected report verification and early closure candidate (CI pending)
- Exact 41ab89e1dd9d2bae6da4d660b6c0d0ca04e14ee2 / CI47831472442 / job146671188188 completed SUCCESS: 918 discovered/875 backend passed/43 skipped/0 failures/errors, FuturesPositionsTests7/7, separately enabled disposable MySQL12/12 including futures4/4, frontend101/101, standalone/lint/build. Selected position report/fee, corruption rejection and MySQL restart/restore assertions passed. This does not establish complete-account reporting or live-data acceptance.
- Added unregistered full-position early closure with owner lock, locally reviewed executed opposite-side full quantity, exact contract/tick and fee, posted cash settlement, reviewed next explicit FNO session and bounded timestamps. No partial closure, automatic liquidation or guessed terms. Immutable terminal child overlays the last daily-mark parent snapshot; owned reads/replay and deficit gating see CLOSED, later marks blocked while prior marks replay. Existing migrations unchanged; new additive managed migration, matching baselines and managed-schema check, owner FK cascades only on parent deletion. Reuses shared accounting for margin spend, uncovered loss, gain, fee and release; report validates the separate terminal record/journal and actual zero allocation.
- Added H2 missing/wrong quantity/skipped session/foreign owner, same-day full close, deficit close, replay and report checks; expanded actual MySQL migration/replay/constraints and concurrent closure/closed restore report assertions. New exact CI pending: full synthetic backend, enabled MySQL basket/alert/futures, standalone and frontend. No new candidate tests claimed passed yet.
- NEXT verify exact CI and resolve failures. Add closure rollback/race/debt/short and deletion acceptance where needed; review guarded deficit recovery and bounded lifecycle integration; then secured options and remaining ordered core work. No live activation, Quant/AI, main merge or deployment.


## 7 December 2026 — verified actual MySQL futures and selected report candidate (CI pending)
- Exact a77ce044504699acfa286b3c88fbc3b2de313322 / CI47830096297 / job146666420884 completed SUCCESS: 917 discovered/874 backend passed/43 skipped/0 failures/errors; separately enabled actual MySQL 12/12 (futures schema3/service1, basket/alert8); frontend101/101; standalone/lint/build. Actual disposable database migration, cross-product competition, debt, duplicate mark, restart and open/settled restore pass; retained database or trusted-data acceptance not implied.
- Added unregistered owned read-only FuturesPositionReport with repeatable-read bounded durable mark chain, opening and mark fee, variation, margin and matching journal event reconciliation; verifies final allocation, rejects missing/mismatched events and refuses complete-account/cash-debt attribution. H2 corruption/foreign-owner tests and actual MySQL restart/restore report assertions added. No runtime/API/source activation.
- New candidate verification pending: full synthetic backend, isolated MySQL futures/basket/alert, standalone and frontend CI. No new tests counted as passing yet. Next verify exact CI, then early closure, guarded margin risk and lifecycle integration, secured options and remaining ordered core work. Do not guess settlement evidence or enable features.


## 7 December 2026 — isolated MySQL futures acceptance candidate (CI pending)
- Independently verified CI47828543214 on 347924380874e55ee8d9c710f7b1399a73187f33: 874 backend passed, 39 skipped, 0 failures/errors; FuturesPositionsTests6/6 and FuturesSchemaTests2/2; actual basket/alert MySQL8/8; frontend101/101; standalone/lint/build. Latest preceding documentation head 605ff1b394cd3bbd47bdd261b86889d48d87c8da.
- Added opt-in disposable MySQL futures managed migration replay/legacy preservation and fresh/runtime constraints plus service concurrency against real basket reservations, duplicate opening/mark, uncovered loss/debt, final settlement, restart and open/settled dump restoration with exact wallet/allocation reconciliation. Synthetic evidence only; no provider, runtime or retained database activation. CI workflow now explicitly runs these suites with V3_FUTURES_MYSQL=true.
- Verification pending for this new candidate: mvn -B -ntp -Dspring.profiles.active=test test; isolated CI with V3_FUTURES_MYSQL=true and FuturesSchemaMySqlTests,FuturesServiceMySqlTests alongside existing basket/alert suites; standalone and frontend regression/lint/build. Do not count skipped or unexecuted cases as passes.
- NEXT inspect exact CI logs, correct verified failures, finish selected-report/fee and risk/early-close gates, then remaining ordered core work. No Quant/AI, main merge, deployment or source activation.


## 7 December 2026 — exact futures verification checkpoint

- Exact opening candidate 681f03b1f98379bb00d17f70afd06d437da82abb / CI47827816121/job146658565607: all steps SUCCESS; 911 discovered/872 backend passed/39 skipped/0 failures/errors, FuturesPositionsTests4/4, FuturesSchemaTests2/2, owned deletion regression, actual basket/alert MySQL8/8, frontend101/101, standalone/lint/build. Opening evidence is synthetic H2, not actual MySQL futures acceptance.
- Exact daily mark candidate 347924380874e55ee8d9c710f7b1399a73187f33 / CI47828543214/job146661054926 passed all steps: 913 discovered/874 backend passed/39 skipped/0 failures/errors, 8 actual isolated basket/alert MySQL passed, 101 frontend tests, standalone/lint/build. This does not certify actual MySQL futures marks.
- Market depth and automatic quote polling remain blocked; lawful data scope is recorded only in DEPLOYMENT_CHECKLIST.md. Next finish exact daily mark verification, then futures managed/fresh/runtime MySQL migration, cross-product cash competition, duplicate mark, restart/restore and report reconciliation, followed by remaining ordered core work. Keep features disabled; no retained DB, real accounts, Quant/AI, main merge or deployment.
- Documentation-only verification update; workflow is intentionally path-filtered. Prior exact code evidence remains scoped to its commit.

## 7 December 2026 — internal futures daily mark lifecycle candidate (CI pending)

- Opening candidate 681f03b1f98379bb00d17f70afd06d437da82abb / run47827816121/job146658565607 had passed the synthetic backend step; full isolated MySQL and frontend verification still in progress when checked.
- Added separate managed mark-history migration and matching baselines, owner/date unique history, child-before-parent account cleanup, explicit cash-settled opening scope, new-futures block on margin deficit. Existing opening day mark previously needed an explicit same-session transition; preserved strict later-session policy and added opening-only calculation for durable first mark.
- Internal unregistered mark service locks shared user and active reviewed FNO calendar pointer, requires next explicit trading date and version-matched locally reviewed posted cash settlement, frozen contract identity/tick, final flag and explicit margin/fee evidence. Spends owned margin for loss first, uses existing composite charge/debt accounting for uncovered loss/fees, credits posted gains, tops up from settled cash only, records deficit or releases final margin and atomically writes unique history. No live source, guessed values, physical delivery, early exit, liquidation job or runtime registration.
- Added synthetic full opening-day gain, skipped closed date, loss/deficit/top-up, final release/replay/foreign owner and rollback/retry cases. New CI pending; actual MySQL mark migration, concurrent/restart/restore/report and deficit/debt policy acceptance, verified source contracts, physical-settlement exclusion evidence, UI and full risk/fee/early-close lifecycle remain open.
- NEXT verify both exact runs, fix verified failures, expand futures actual MySQL and loss/debt/race/recovery/report acceptance, then secured options, funds/SIPs, listed products and basket APIs/UI. Preserve authorization/learning/deployment holds.

## 7 December 2026 — durable futures opening and shared margin candidate (CI pending)

- Exact expiry-only candidate 5548e97c2c440d2aa2c893e65b776223f21746b4 / CI47826331912/job146653516152: all steps SUCCESS; 904 discovered/865 passed/39 skipped/0 failures/errors, PriceAlertsTests8/8, actual isolated MySQL basket/alert 8/8, frontend101/101, standalone/lint/build passed. Documentation-only head 91db8b2f preserved market-data restriction.
- Added unregistered internal futures position opening with managed additive migration and identical fresh/runtime baselines, managed-schema validation and owned account deletion. Requires initialized settlement, exact reviewed local evidence matching contract/side/units, lot/tick/expiry/current session/price/margin/fee versions and bounded timestamp. No remote calls, guessed terms or source implementation. Reserves only settled cash under shared user lock, separately pays explicitly supplied fee; owner/request replay before evidence and rollback atomicity. No external API, UI, scheduler, runtime or trading activation.
- Seven new synthetic regressions (opening/replay, missing/stale/lot/uninitialized, duplicate race/competing cash, rollback; two schema and one account deletion). Exact CI pending; no local execution claimed. Actual MySQL lifecycle, report reconciliation, durable daily marks, losses/debt/margin deficit/expiry, fees/settlement, trusted terms/data, cross-product races and final acceptance remain open.
- NEXT verify exact new CI and fix failures. Complete durable daily marking under shared user lock, loss/credit/margin/expiry reconciliation and idempotent mark history with independently reviewed next-session evidence. Do not register futures until full lifecycle acceptance. Then secured options, funds/SIPs, listed products and basket owned APIs/UI. Preserve deployment/authorization and Quant/AI holds.

## 7 December 2026 — market-depth contract and authorization review (documentation only)

- Exact expiry candidate 5548e97c2c440d2aa2c893e65b776223f21746b4 / run47826331912/job146653516152 was in progress when inspected; no new test pass claimed.
- Reviewed official Upstox V3 full quote schema (https://upstox.com/developer/api-documentation/get-full-market-quote-v3/): at most five levels per side, exact instrument_token, provider response-generation timestamp distinct from last_trade_time, and example zero/empty levels. Do not treat receipt time or last trade as order-book timestamp, invent missing levels, assume regular-session evidence or infer display permission.
- Upstox public-use restriction recorded solely as an owner dependency in DEPLOYMENT_CHECKLIST.md. No depth endpoint, provider call, configuration or display activated. Authorized source integration remains blocked; keep existing pure validation unchanged. Continue safe independent futures/shared accounting and basket owned API/UI work; preserve all outstanding acceptance requirements.
- Documentation-only checkpoint: existing isolated workflow path filter intentionally does not start a fresh run for these edits; verify the previous code candidate and final integrated candidate independently. No Quant/AI, deployment or merge.

## 7 December 2026 — verified isolated MySQL alerts and expiry-only scheduler candidate

- Exact prior head f7bc3f69d80baa684b9c9ccdb4616a7f71491bca / CI47825097093/job146650269257: every step SUCCESS; synthetic backend 903 discovered/864 passed/39 skipped/0 failures/errors; isolated actual MySQL 8/8 (basket schema 3/service 1; price alert schema 3/service 1); frontend 101/101, standalone/lint/build passed. Actual isolated alert migration, concurrent history, restart and active/triggered restore covered. Earlier UI run47824345981 and shared trade-time run47824691987 also passed every step; latter 899 discovered/864 passed/35 skipped, actual MySQL basket 4/4. No live or retained DB acceptance.
- Added bounded expiry-only sweep and separately default-off expiry scheduler (requires alert runtime and expiry-scheduler-enabled); no quote fetching in this path, no permission or rate-limit assumptions, no configuration activation. New synthetic regression covers pagination, restart, future alert isolation, job expiry and zero source calls/notifications/financial writes. Exact new CI pending; no local execution claimed.
- NEXT verify exact candidate, correct verified failures. Scheduled quote polling remains unavailable until reviewed shared provider authorization and rate budget; no guessing or activation. Continue independent authorized depth integration, basket owned API/UI and remaining core units while preserving rendered, financial, security, migration/recovery and trusted-data gates. No Quant/AI, merge or deployment.

## 7 December 2026 — isolated actual MySQL alert acceptance candidate (CI pending)

- Added opt-in isolated MySQL 8.4 alert managed migration (legacy rows/report preserved, ledger checksum and replay), fresh/runtime constraints/owner/history indexes and timestamp precision, and full service concurrent trigger, one owned notification, restart/active-and-triggered dump restores, worker replay and expiry without provider, no financial writes. Uses same generated loopback container and no operator DB or credentials. Extended isolated CI focused step to cover both basket and alert. Four new actual MySQL tests pending exact CI.
- In-app screen 31bd86087d6f55286509218526359cc6f808e567 run47824345981 and shared execution source 4230774a847bb6fca087a1d3737fb56ea877892d run47824691987 require exact verification. Latest previously fully verified 89e763fe /47823865649. Continue independent safe work without declaring unverified features accepted; no live provider or scheduler activation.
- Remaining: verified runtime scheduler rate/permission design, browser/device/accessibility, trusted data and remaining product integrations. No Quant/AI, merge or deployment.

## 7 December 2026 — shared AMO/basket trusted quote-time correction (CI pending)

- Exact owned API candidate 89e763fe5e77299f613f0ddff3850fae3ade7deb / CI47823865649/job146645004492: all steps SUCCESS; 894 discovered/859 backend passes/35 skipped/0 failures/errors, PriceAlertApiTests2/2 plus default-off test, actual MySQL basket4/4, frontend98/98 and standalone/lint/build success. Alert owned API/notification DTO tested; in-app screen 31bd86087d6f55286509218526359cc6f808e567 / run47824345981 pending when checked.
- Corrected existing BrokerAfterMarketExecutionSources (shared with basket worker gateway) to require verified EquityLastTrade, with actual provider timestamp and exact instrument identity, no legacy receipt-time or symbol fallback. Missing evidence returns unavailable quote; existing session/rules/financial locks and age check preserved. Added negative/positive source, stale timestamp, provider loopback response, oversize and denied-response regressions. No real provider accounts called. Actual provider authorization, tick units, session provenance and rendered acceptance remain open; no feature activation.
- Recheck exact CI, complete isolated price-alert MySQL lifecycle and scheduler authorization/rate-budget recovery, rendered acceptance and remaining market depth/futures/options/fund/SIP/listed products. Preserve all gates, no Quant/AI, deployment or main merge.

## 7 December 2026 — default-off in-app alert and notification screen (CI pending)

- Verified worker/source candidate 6f0ec7f231389d8b00e782d82c290a90d7f13750 / run47823215602/job146642913696: every step SUCCESS; 891 backend discovered/856 passed/35 skipped/0 failures/errors, parser2/2, PriceAlertsTests7/7, isolated actual MySQL basket4/4, standalone/frontend/lint/build success. Alert worker sweep and replay verified on synthetic H2; no provider permission or actual alert MySQL acceptance.
- Added opt-in lazy route and navbar link (VITE_PRICE_ALERTS_ENABLED defaults absent/off); session-keyed, manual refresh, bounded create/cancel/notification list, exact acknowledgement, same request retry on uncertain submission, owned DTO validation, paginated one-row-per-trigger history, accessible labels/status. No automatic polling, browser persistence, external delivery, or production activation. Three frontend validation tests added; rendered keyboard/mobile/device and actual alert MySQL lifecycle still open. API candidate 89e763fe5e77299f613f0ddff3850fae3ade7deb run47823865649 pending when checked. Scheduler and reviewed provider rate/permission/trusted-time acceptance remain open; no guessing or activation.
- Next verify exact API/UI candidates, address failures, complete actual MySQL alert lifecycle and trusted-time shared AMO adapter; then authorized depth, futures, secured options, mutual funds, SIPs, ETFs/bonds, combined core. No Quant/AI, merge or deployment.

## 7 December 2026 — owned alert API / notification projection candidate (CI pending)

- Exact report correction f737d05abf1d8f787782b49d659e7277b101d0bd, run 47822755623/job146641197526, all steps SUCCESS: backend 887 discovered / 852 passed / 35 skipped / 0 failures/errors; BasketOrdersTests18/18, JournalActionClassifierTests8/8; focused actual MySQL 4/4 (three schema checks, full service competition/duplicate fill/partial-success/cash/fee/report/restart/queued and filled restore); standalone/frontend/lint/build passed. Basket selected cash change -180.05, reserved change 0.00; complete-account unsupported scopes remain unavailable. Basket API/UI, trusted sources and combined acceptance remain open.
- Implemented default-off runtime and separately gated owned HTTP create/list/inspect/cancel/notifications. Existing session authorization, CSRF, account status, rate limits and no-store; bounded DTO, strict JSON/parameter allowlists, exact decimal strings, no owner selector or quote injection; history projected by both owner and alert ID. Tests use synthetic H2 accounts; no automatic scheduler/provider calls and no live feature enabled. In-app rendered UI, scheduler/rate budget/permission review and MySQL alert acceptance still pending.
- Worker source candidate 6f0ec7f231389d8b00e782d82c290a90d7f13750 / 47823215602 still in progress when checked. Recheck exact runs before marking any new feature accepted. No Quant/AI, main merge or deployment.

## 7 December 2026 — bounded verified quote source and durable alert worker (CI pending)

- Added optional provider capability EquityLastTrade, exact Upstox V3 instrument_token/last_price/last_trade_time parsing (official endpoint documentation https://upstox.com/developer/api-documentation/get-full-market-quote-v3/), bounded 64KiB response and deadline, exact price validation, no symbol/receipt-time fallback; unsupported/demo providers return empty. No provider accounts contacted. Existing AMO display-quote adapter needs separate trusted-time hardening before acceptance; do not enable it.
- Added internal BrokerPriceAlertSources and PriceAlertWorker: owner/listing revalidation, freshness guard, bounded keyset sweep, per-batch listing reuse, no remote fetch inside transaction, expiry without provider, recovery by resweep/cursor, unique existing durable history. No runtime bean, scheduler, endpoint or UI notification activated. Synthetic parser and worker regression coverage added; verify exact CI. API ownership, runtime feature gate, history notification UI, actual MySQL alert lifecycle and provider authorization remain pending.
- Previous report correction candidate f737d05abf1d8f787782b49d659e7277b101d0bd / run 47822755623 still requires exact complete verification; no gate promotion.

## 7 December 2026 — basket MySQL report regression correction (CI pending)

- Run 47821498430 / job 146636895211 on `dfbf1062d9861a51ff6fd4f156f3961a8d5563d4`: synthetic Maven 886 discovered / 851 passed / 35 skipped / 0 failures/errors; basket H2 races passed; isolated MySQL schema 3/3 passed. Service test reached successful shared-funds race, duplicate fill and exact wallet/refund assertions, then failed selected report (-180.05 expected, null actual). Standalone/frontend/lint/build skipped by CI after failure. Restart/restore not yet accepted.
- Traced the report blocker to the genuine PURCHASE_LOT journal row: SettlementLots.acquire records acquisition metadata but never debits cash; the classifier previously treated this action as unsupported. Added explicit validated stock-reference acquisition metadata, zero cash effects, public projection and frontend action/kind pairing, and negative tests. Do not count cost again; other unsupported actions remain fail-closed. Exact MySQL reconciliation assertions retained, with diagnostic reasons and metadata check. Verify new exact candidate before acceptance.
- Authorized alert inspection: existing Upstox display quote lastUpdated is local receipt time, not verified last-trade timestamp. Do not reuse that path as trigger evidence. Add a separately verified instrument-token and provider timestamp capability, bounded parser and worker; preserve AMO gates. No real account or provider call, deployment or feature activation.

## 2026-12-07 basket MySQL and reporting acceptance candidate

- [~] Previous test-only candidate eff79c58c6ac7d49414d5e48b407911cfb6f2772 was pushed successfully with two new H2 concurrency regressions; exact CI had no run because the existing workflow triggers only on its own path. No new test pass claimed.
- [~] Added opt-in isolated MySQL 8.4 schema and full-service regressions using the existing uniquely labelled loopback container harness (no operator URL, credentials or retained data). Managed upgrade checks preserved prior fixture rows/reports, migration checksum and replay; fresh/runtime contracts enforce ownership, uniqueness, terminal cash, and indexes. Full-service test races AMO and basket reservation, same-key submission and duplicate fill, checks selected journal and ticket-fee report evidence, restores queued and filled snapshots after restart, and asserts exact ledger and wallet state. Scope is synthetic; no live provider or retained database acceptance.
- [~] Updated the existing isolated CI workflow with explicit focused MySQL step and image pull, leaving branch-only trigger, read-only permissions, synthetic test profile and all previous regression steps intact. New candidate CI pending; no local Maven/MySQL run available. No broader feature enablement.
- [ ] NEXT verify exact candidate CI including focused MySQL step; fix verified failures; check broader basket integration/financial evidence, then price-alert authorized quote worker, owned APIs/notification and remaining core. Preserve AMO, trusted source and rendered acceptance. No merge, deployment, real account use, Quant/AI or activation.

## 2026-12-07 verified durable alerts and basket concurrency regression candidate

- [x] Exact price-alert candidate 926465fbad7f4104191fc537c080bef1b2c27a4d passed run47819746450/job146630899624: Maven880 total/849 passed/31 skipped/0 failures/errors, BUILD SUCCESS; PriceAlertsTests5/5, PriceAlertSchemaTests2/2, SecurityIntegrationTests39/39, BasketOrdersTests16/16, BasketSchemaTests2/2; standalone contracts and98frontend tests/lint/build passed. Durable owner-bound management, atomic revision/history and owned account deletion are verified on isolated synthetic H2 only; no provider, runtime or MySQL acceptance.
- [~] Added two isolated basket regressions: simultaneous same-leg execution checks one receipt/order/lot/holding and exact spend/refund; simultaneous AMO versus basket reservation checks shared cash, single winner, exact cancellation and replay. Test-only change; CI pending, not locally executed. Actual MySQL migration, restart/restore, broader cross-product and reporting reconciliation remain open.
- [ ] NEXT verify the new exact candidate CI and correct failures; continue actual basket MySQL migration/concurrency/restart/restore and financial report reconciliation, then authorized alert worker/API/notification and remaining core products. Keep all AMO and core gates open; no runtime activation, merge, deploy, real accounts or Quant/AI.

## 2026-12-07 durable price alert management and atomic trigger candidate

- [x] Exact basket source gateway/worker candidate ed1e3ed733c194c246df7b7f2260d72cd68b94c7 passed run47818545419/job146626819367: BasketOrdersTests16/16, BasketSchemaTests2/2, Maven872 total/841 passed/31 skipped/0 failures/errors, BUILD SUCCESS; standalone including16 identity assertions and frontend/lint/build passed. Source preparation/replay and worker-instance recovery verified on isolated H2. Actual MySQL/restart/restore, cross-product/duplicate fills, trusted data, runtime/API/UI and reconciliation remain open.
- [~] Independently added managed 20261207_price_alerts.sql, identical fresh/runtime schema definitions, managed table validation and owned account deletion (history before parent) under existing user lock. One owner/request, valid state/revision/time/price checks, one owner-bound trigger history row per alert with FK. No existing migration modified or retained DB changed.
- [~] Added unregistered PriceAlerts service reusing PriceAlertPolicy/PriceAlertTransition: owner-scoped idempotent create, bounded read/list/history, cancellation, canonical microsecond timestamps, trusted server observation checks and ACTIVE owner/id/revision conditional update; triggering and history insertion in one transaction. Suspended accounts cannot trigger; expiry requires no quote. No financial initialization, no scheduler, external notification, endpoint or runtime activation. 30-day expiry bound and 1-100 page size chosen for bounded initial management.
- [~] Eight synthetic regressions added: two schema, five service and one account deletion; cover owned unique history, stale/future/replay, nonmatch, rollback/retry, concurrent trigger/cancel, expiry and wrong-confirmation/unrelated-row isolation. CI pending; no local Maven, real MySQL, provider or rendered/device acceptance claimed.
- [ ] NEXT verify exact candidate CI and fix failures; continue basket duplicate fill/cross-product/shared-ledger and opt-in MySQL/restart/restore reconciliation, alerts bounded authorized quote worker and notification UI/guarded APIs; then remaining product integrations. Preserve all AMO, reporting and full core gates; no merge, deployment, real-account operation, Quant/AI or feature activation.

## 2026-12-07 basket submission source gateway and durable worker candidate

- [x] Exact fill candidate c8cb71f51c2d5189057c2cadfd4dd4b83a9e811a passed run47817822425/job146624372591: BasketOrdersTests12/12, BasketSchemaTests2/2, full Maven868 total/837 passed/31 skipped/0 failures/errors, BUILD SUCCESS; standalone (including16 identity assertions) and frontend/lint/build passed. Full-leg fill, price improvement/refund, aggregate partial success, owner/source guards, rollback/retry and fill/cancel race verified on synthetic H2 only.
- [~] Added unregistered BasketSubmissionGateway: checks authenticated owned replay before provider preparation, resolves all listing identities, reuses existing broker preparation interface outside money transactions; second source failure prevents submission, conflict/replay remains source-independent. Final revalidation, funds and all writes remain inside BasketOrders under the shared user lock.
- [~] Added unregistered BasketWorker: bounded 1-100 durable reserved-leg scan ordered by existing expiry index (session close/id), stable seek cursor, shared transactional BasketExecution, existing server source interface, expiry without provider and terminal/retry protection. Worker-instance recovery, source failure and resumed bounded cursor are covered by four new synthetic tests alongside gateway checks; CI pending. Not a scheduler, runtime registration, actual database restart/restore or live-provider acceptance.
- [ ] NEXT verify exact new CI; add duplicate fill, cross-product shared-lock competition and actual MySQL migration/concurrency/restart/restore and financial report reconciliation. Then durable price alerts, remaining products and guarded APIs/screens. No enablement, merge, deployment, real-account operation or Quant/AI resumption.

## 2026-12-07 basket full-leg execution and partial-success candidate

- [x] Exact concurrent test candidate e65e33e9084ac93eed60da2694662b6979917e3e passed run47816846239/job146621078064: BasketOrdersTests8/8, BasketSchemaTests2/2, Maven864 total/833 passed/31 skipped/0 failures/errors, BUILD SUCCESS; standalone including16 basket identity assertions and frontend/lint/build passed. Same-key replay, competing reservations and cancellation/expiry race verified on synthetic H2, not MySQL.
- [~] Added unregistered internal BasketExecution: shared owner lock, owner/basket/leg match, terminal replay, expiry, reviewed session, fresh matching server evidence, current/frozen broker contract, limit/tick and settlement calendar guards, initialized/debt-free account, exact fee and saved reserve; one full leg transaction records legacy order, spend and improvement refund through SettlementAccounting, settlement lot/holding, paper ticket/fill and durable terminal link. Aggregate View status distinguishes open, filled, partial and terminal outcomes. Reject overlong receipt listing keys before new reservation. No AMO code or runtime activation changes.
- [~] Four new synthetic tests cover actual full-leg fill then cancellation and exact reconciliation, wrong-owner/stale/off-tick/limit/missing-calendar rejection, injected receipt rollback with retry through both legs, fill-versus-cancel cash conservation. CI pending, no local Maven verification. No partial quantity within a leg or live matching simulation asserted; partial success across legs only. Provider source gateway, durable worker/restart, actual MySQL, cross-product reservations, API/UI, reporting and full acceptance remain open.
- [ ] NEXT verify new CI and fix failures; add source-preparation gateway, bounded durable per-leg worker recovery, duplicate execution and shared-product competition, opt-in MySQL restart/restore and reconciliation, then durable alerts. Preserve every gate, no activation/merge/deploy/Quant/AI.

## 2026-12-07 basket concurrent shared-lock regression candidate

- [x] Run47812798452/job146607278779 on 0723425a0c684112aac4259899f654a893a4ea9a passed (853 backend total, 822 passes, 31 skips, 0 failures/errors; standalone basket identity and frontend/lint/build succeeded). Recovered newer branch and verified expiry/rollback run47815555014/job146616741170 on 436854c0a205732ef1656c73cbd369e851588d8a (861 total/830 passed/31 skipped/0 failures/errors, 5 basket order tests and 2 schema tests).
- [~] Added three bounded two-thread Spring/H2 regression cases: same request replay with one parent and two allocations, competing requests with exact shared cash and one rejection, cancellation versus expiry with one refund per leg and idempotent later retries. No production code or flag changes. New CI pending; no local full Maven run available. Synthetic same-service races do not establish MySQL or cross-product/fill acceptance.
- [ ] NEXT verify exact new CI, fix failures, implement guarded per-leg execution and aggregate partial outcomes, fill/cancel race, shared-product reservation competition, source gateway, restart/restore and opt-in MySQL reconciliation; then price alerts. All existing gates and learning hold remain. No activation, merge or deployment.

## 2026-12-07 verified basket expiry and rollback checkpoint

- [x] Exact application candidate 436854c0a205732ef1656c73cbd369e851588d8a passed run47815555014/job146616741170: BasketOrdersTests5/5, full Maven861 total/830 passed/31 skipped/0 failures/errors, BUILD SUCCESS; standalone and frontend/lint/build passed. Bounded expiry and suspended-owner recovery without source, duplicate/foreign rejection and injected second-leg rollback are verified on synthetic H2. No real MySQL, restart or retained-data acceptance.
- [ ] NEXT implement actual per-leg guarded fill and aggregate partial success, concurrency and recovery tests, trusted-source gateway and MySQL/restart/restore, then price alerts. Preserve existing AMO, reporting, authorized source, rendered/device and combined gates. No merge, deployment, feature activation or Quant/AI.

## 2026-12-07 verified AMO deletion and current basket recovery checkpoint

- [x] Exact AMO repair candidate 258558ccff578ffaf57b88f751d2e541437fa581 passed run47815189641/job146615446935: SecurityIntegrationTests38/38, full Maven859 total/828 passed/31 skipped/0 failures/errors, BUILD SUCCESS; standalone/frontend/lint/build passed. Owned deletion preserves unrelated queue and failed confirmation leaves target untouched. No retained account operation or trusted-data/device acceptance.
- [~] Latest application candidate 436854c0a205732ef1656c73cbd369e851588d8a (expiry recovery and rollback) has run47815555014 in progress at evidence capture; no pass claimed. Earlier basket schema and shared reserve/cancel tests passed on their exact candidates.
- [ ] NEXT inspect run47815555014 and resolve any failure, then add shared-lock concurrent reservation/fill-cancel cases, implement guarded actual per-leg full fill and aggregate partial-success outcomes, recover durable work and source preparation, run opt-in MySQL/restart/restore and reconciliation. Continue price-alert persistence when safe independently. No runtime activation, merge, deployment or Quant/AI. Owner requirements remain in DEPLOYMENT_CHECKLIST.md.

## 2026-12-07 verified shared reservations and expiry recovery candidate

- [x] Exact shared reservation candidate f8d8435f1fa06c6628c1683c8e299ec94b8e5f05: run47814886420/job146614393681 passed. BasketOrdersTests 3/3 passed; full backend858 total/827 passed/31 skipped/0 failures/errors, BUILD SUCCESS; standalone and frontend/lint/build steps passed. Shared reserve/replay/conflict/refund and source/owner/debt constraints verified only on isolated H2. No activation or MySQL acceptance.
- [~] AMO deletion repair candidate 258558ccff578ffaf57b88f751d2e541437fa581, run47815189641 pending at checkpoint.
- [~] Added internal basket expiry recovery: bounded due scan, shared owner lock and recheck of persisted session close, release only reserved due legs, including suspended accounts, stable idempotent expiry journal; no scheduler, provider access or runtime activation. Added tests for due bounds, early/foreign/duplicate expiry, suspended owner/source failure and complete rollback after an injected second-leg constraint failure. CI pending.
- [ ] NEXT verify exact latest CI and AMO repair; complete concurrent reservation/recovery and actual fill transaction (one leg atomic, exact fees/refund and holdings/settlement/fill history), source gateway, restart/MySQL; then durable alerts. All report, authorized provider, UI and full-core gates remain open. No merge/deploy/activation/Quant/AI.

## 2026-12-07 verified basket schema and AMO deletion repair candidate

- [x] Exact schema candidate 979f12394fb0d610630241784d36d31b6c94acf7: run47814449733/job146612923751 success. BasketSchemaTests 2/2 passed; full backend855 total/824 passed/31 skipped/0 failures/errors, BUILD SUCCESS; standalone and frontend/lint/build steps passed. No real MySQL migration, provider or rendered acceptance.
- [~] Shared reservation/cancellation candidate f8d8435f1fa06c6628c1683c8e299ec94b8e5f05 has run47814886420 in progress. Added independent AMO cleanup repair: existing confirmed, fresh-auth owner deletion transaction now deletes owned queue rows before financial ledger cleanup; managed startup requires the existing AMO table. No migration edits, actual account deletion or changes to active AMO acceptance. Synthetic regression tests wrong confirmation preserves rows, queued and cancelled target rows removed, unrelated queue row preserved. New candidate tests pending; no release gate promoted.
- [ ] NEXT verify shared reservation and AMO repair CI on exact candidates; fix verified defects; complete rollback, concurrent shared funds, expiry and fill/recovery, source gateway and MySQL tests, then durable alerts. All reporting, authorized market evidence, rendered/device and combined gates remain active. No deployment, merge, feature activation or Quant/AI.

## 2026-12-07 basket shared reservation and cancellation candidate

- [~] Added internal transactional BasketOrders (not registered or exposed): owner lock and owner-scoped payload replay, distinct leg reservations via existing SettlementAccounting, current reviewed session and broker contract terms checked twice locally, exact persisted policy/terms/cash, initialized authoritative purchasable funds, atomic parent and all legs, cancellation releases only still-reserved legs under the same lock. Same request after cancellation returns terminal state; conflicting payload rejected. No provider fetch under lock or default runtime flag change. Source preparation gateway and actual fill/expiry/recovery still pending.
- [~] Added three Spring/H2 BasketOrdersTests for exact reserve and refund, replay without source, conflict/foreign rejection, insufficient/unavailable source and uninitialized/off-tick rejection. New tests not yet executed; isolated CI candidate pending. No actual MySQL, retained-data or market acceptance claimed.
- [ ] NEXT verify schema run47814449733 and new exact CI, resolve defects before advancing; add rollback/concurrency/restart/expiry and fill transaction tests, then AMO cleanup and price alert persistence. All trusted-data, report and device gates remain open; no activation, deployment, merge or Quant/AI.

## 2026-12-07 durable basket schema implementation candidate

- [x] Starting head 0723425a0c684112aac4259899f654a893a4ea9a; previous CI run47812798452 completed success, Maven853 total/822 passed/31 skipped/0 failures/errors, basket identity16/16 and frontend/lint/build passed (previously inspected job logs).
- [~] Implemented managed migration 20261207_basket_orders.sql, matching fresh/runtime baselines and managed startup table checks. Parent owns normalized request and payload digest; composite owner/parent foreign key, distinct leg identities/listings/ordinals, frozen contract/session/fees, exact initial reserve and terminal cash constraints; full-leg fills only, aggregate state will be derived from legs. No financial writer, endpoint, runtime flag, guessed source or real data operation. Owner deletion removes legs before parents under existing lock; AMO omission remains open.
- [~] Added BasketSchemaTests (2 JUnit tests: parity and isolated H2 migration/replay/ownership/uniqueness/cash/fill constraints). Static source review only; Maven unavailable in current shell. Bounded existing isolated workflow triggered by its own file change; candidate CI not yet verified. No real MySQL or retained database migration run.
- [ ] NEXT verify exact CI candidate and fix failures; implement transactional basket submission/replay and cancellation with shared accounting and reviewed local evidence, then expiry/execution/recovery. Test basket deletion and AMO omission in owned deletion path; keep all acceptance gates and owner dependencies in DEPLOYMENT_CHECKLIST.md. No merge/deploy/activation/Quant/AI.

## 2026-12-07 basket durable request identity checkpoint

- [x] Resumed exact development head 10b79e41377ecab86e690578991b2cddc93ed232, four commits ahead of 410a69b3. GitHub Actions run47810688152/job146600006243 independently reports success on its parent 8e6d45b95cb84d35ba2d7e8a36bdbd93d7f994fb; prior application evidence remains scoped to that candidate.
- [x] Added immutable BasketSubmission using existing bounded CASH limit-buy leg definition; normalized owner-scoped request keys and versioned SHA-256 payload including ordered leg identities, quantities and exact cent prices. Retry identity is not authorization. Java21.0.12.1 standalone javac and BasketSubmissionChecks passed16 assertions/0 failures; exact tested source blob 1022d48321dc9aa20cc97e712d32c076bece65f4, test blob ed4b7c1ff1136e63197398a85e8dace365751a21, existing PaperBasketPreview dbdb32054077ad514028ce7792385e27645d07a4. New check added to isolated development CI; its application result is pending. No local Maven or dependency checkout (GitHub DNS unavailable in isolated shell).
- [~] Durable design: unique owner/request parent with immutable payload hash; unique stable leg IDs, ordinals and listings bound to parent/owner. Derive aggregate state from explicit leg outcomes; reserve each leg through the existing SettlementAccounting/SettlementFunds under the existing shared user lock in one transaction, not a second ledger. Recheck initialized authoritative cash, exact server-supplied terms, policy and expiry under lock before accepting all reservations; replay same payload without fresh provider access; reject conflicting payload. Do not persist guessed terms. Cancel only outstanding legs with stable release IDs; independently reconcile each filled leg, remaining reservations and terminal states. Actual migrations, transaction implementation, recovery and reporting reconciliation remain open.
- [~] Static review also found AdminService.deleteUser's explicit cleanup list omits paper_amo_queue. Investigate managed-schema compatibility and test owned deletion of queued/terminal AMO records before changing it; no real account operation. Preserve all AMO gates.
- [ ] NEXT implement matching managed/fresh/runtime basket parent/leg schema and owned account cleanup with synthetic migration constraints, then transactional shared reservation submission/replay and cancellation. If verified source terms block that path, continue price-alert durable management/atomic trigger history. No enablement, merge, deployment or Quant/AI resumption.

## 2026-12-07 verified concrete basket preview and combined regression checkpoint

- [x] Exact code candidate 8e6d45b95cb84d35ba2d7e8a36bdbd93d7f994fb: GitHub Actions run47810688152/job146600006243 completed success; checkout log confirms exact SHA. All24 PaperTradingTests passed, two more than the preceding candidate; full Maven853 total/822 passed/31 skipped/0 failures/errors, BUILD SUCCESS. Frontend98/98/0 skipped, lint/build passed. Standalone core regression ran all5 suites:50+28+25+54+36=193 assertions passed. Prior run47809682661 on1216fae7 passed820 backend/31 skips,98 frontend/lint/build. No actual MySQL opt-in, browser/device or live-provider acceptance.
- [x] Concrete internal basket source verified in synthetic Spring/H2: authenticated owner, existing prepare checks, one read-only initialized settlement summary rather than legacy wallet projection, exact combined required cash and fees, insufficient/debt and mismatched/missing/inactive/provider-unavailable states, no read-side initialization or ledger writes. Service remains default off via investsmart.basket.preview-enabled, only enabled within the synthetic test fixture; no endpoint or submission, trusted-data acceptance or actual MySQL concurrency claim.
- [x] Reporting action/interpretation fix included in successful full frontend and backend CI; no broader accounting scope inferred. AMO full code regression/lint/build now verified for exact candidate, but trusted tick/calendar/source, rendered mutation/accessibility, physical-device and opt-in recovery acceptance remain open.
- [~] Application regression is now possible via bounded GitHub Actions workflow; it runs only on changes to its own file on the development branch (manual dispatch where supported), no production secrets, release packaging or deployment. Uses ordinary runner allocation; no new paid service. Preserve actual evidence; docs-only checkpoint does not change tested runtime. No merge, deployment, feature activation, Quant/AI resumption, real orders or retained-data operation.
- [ ] Next actual integration: design and implement durable owned basket/leg lifecycle, idempotent requests and shared ledger reservations under existing user lock, then cancellation/partial execution/recovery with synthetic DB and opt-in MySQL coverage. In parallel when blocked, implement default-off price-alert persistence/atomic revision claim and unique history; match managed/fresh/runtime schema and account deletion requirements. Continue remaining product integrations in approved order; no disconnected preview substitute or waived gates.

## 2026-12-07 actual basket source integration candidate and development CI baseline

- [x] Exact baseline 1216fae7d7309dc6f62479601cb4526c8cb645d1, GitHub Actions run47809682661/job146596563874, completed success. Logs show checkout of exact SHA; Maven851 total/820 passed/31 skipped/0 failures/errors, BUILD SUCCESS. Frontend98 tests/98 passed/0 failed/0 skipped; npm lint/build succeeded. This includes report action/interpretation repair and previous AMO helper changes. No opt-in MySQL, actual browser/device, trusted market inputs or release acceptance. No app credentials, release publication or deployment.
- [~] Added concrete BasketPreviewService (default off via investsmart.basket.preview-enabled; no controller/job) and PaperTrading.prepareBasketLeg, reusing actual existing CASH REGULAR LIMIT DAY prepare path. Resolve owner from authenticated email, require active account and initialized settlement summary; one REQUIRES_NEW read-only REPEATABLE_READ transaction, authoritative purchasable balance including debt guard, resolved listing and exact per-leg terms, preview expiry bounded by existing day expiry and30s. Never initialize ledger or use legacy projection as available cash. No orders, reservations, money writes or runtime flag configuration. Actual source entitlement/tick/session and submission remain separately gated.
- [~] Added two real Spring/H2 tests to PaperTradingTests (synthetic opt-in flag only in fixture): existing ticket fee calculation, one initialized ledger snapshot vs stale projection, insufficient/debt cash, no read-side initialization or ledger writes, foreign/mismatched listing/unknown or suspended account/provider failure. Candidate source blobs e7c650104c4ae0ac6ffe2ff8d03f55d3e693611c / 4540d59ecd429658d9d4495b88171267a9b236ca; test blob 674ad19d51f43827d8a0dca77186f5f44a7ccac5. Full Spring verification of this new candidate is pending CI, not yet a passed integration milestone.
- [x] Extended isolated development workflow to execute all5 existing standalone contract runners together (no new runtime or recurring source-trigger). Locally matched all14 existing policy/test blobs against starting tree; Java21.0.12.1 exact workflow shell block compiled and ran193 assertions (50+28+25+54+36), all passed; validated YAML and all bash blocks. Workflow blob8328a975069daeddf5f974baa30ec4703a2c84c4. This is combined offline regression, not integrated application acceptance.
- [ ] Next: inspect exact candidate CI, resolve any verified failures, verify basket integration tests executed. Continue durable shared-reservation/idempotency and alert persistence/atomic trigger transaction; retain reporting reconciliation, source permissions, all AMO rendered/trusted-data and remaining product gates. No feature activation, real orders, retained-account operations, merge, deployment or Quant/AI resumption.

## 2026-12-07 isolated development CI attempt

- [x] Verified starting head d5182dc76b5835e4ce13477298e41a068a192714. Existing push CI triggers main/master only; no current push run, no local Maven or connected dependency checkout. Added narrowly scoped test-only workflow .github/workflows/core-development-check.yml, triggered by a change to its own workflow file on the existing development branch (and manual dispatch where supported), not by ordinary subsequent code commits. One job, 20-minute timeout, read-only contents permission, no checkout credential persistence, no production secrets passed, no deployment/release artifact, no paid activation.
- [x] Validated YAML structure via Python PyYAML BaseLoader and bash -n on all three run blocks. Confirmed protected-path check on current tracked tree returned no matches. Exact validated workflow blob 00f98f590e212da46526ce73539dd6e997c808fd. Backend uses existing synthetic test profile; frontend installs locked dependencies and runs Node tests, lint/build. Runtime CI execution/results not yet verified; test-only workflow consumes normal existing runner allocation if available. No new application behavior or acceptance gate promoted.
- [ ] Next: inspect the exact workflow run if available; verify actual basket source integration and alert persistence in isolated tests, continue independent safe work if runner/host is unavailable. Do not claim passing app tests based on workflow syntax.

## 2026-12-07 report row meaning compatibility repair

- [x] Verified starting head 410a69b3119c4b4dd6a56a57c4e1eebaca9df91c. Reviewed actual JournalActionClassifier, JournalPeriodService, JournalPeriodReportMapper and existing test fixtures. Frontend allowed independent action and interpretation allowlists, permitting contradictory meanings such as RESERVE/REFUND and INVALID with a numeric amount in display/export.
- [x] Paired known actions with their actual interpretation kinds; UNKNOWN retains UNSUPPORTED, known unsupported/unclassified evidence may remain visible without invented meaning, and INVALID requires a known action and null magnitude. No backend calculations, history, financial writes or report API changes.
- [x] Node22.16.0 isolated exact source check: parent reportPresentation.js/test and reportDownload.js/reportExportCoverage.test.mjs hashes f082ab61c4a5f5db5b1aa7b63f2526123b9e206c / 807762a2a0cd9be86d51fd365b5004445a4f9fcb / f2cab6a10ab6a1aa692552f799afa9a990bb41b4 / 8609ac5cd3dacc0252dc3e280d6ad8e78a4ad156. Original with two new tests:12pass/1fail. After repair node --check reportPresentation.js and node --test reportPresentation.test.mjs reportExportCoverage.test.mjs:15pass/0fail/0skip. Exact tested updated blobs 7321f7a0913c313a5059d0d3078d85c69dfe5685 / befdc320bedf3d8ed547ef72e217198cda6af848. Existing download projection is guarded by validReport; actual browser file saving and full DB reconciliation remain pending.
- [~] No Maven/dependency checkout or push CI run available for starting head. Existing test evidence is scoped, not release-wide acceptance. All core and AMO gates remain active, Quant/AI learning held; no merge/deploy/activation.
- [ ] Next: actual owned basket preview source using PaperTrading.prepare and SettlementStatus.summary in one read-only repeatable-read transaction, with integration regression; then durable basket/alert integration. Consider a bounded test-only development CI path if available, without deployment or production secrets.

## 2026-12-07 offline fund/SIP and listed investment preview

- [x] Verified starting head 707e3fb393e99d9e94ce58106b059c6d6770e6b9; inspected EquityCatalogService, EquityListingClassification, InvestmentController and BondMarketService. Existing equity catalog filters INE ISINs and is not proof of ETF coverage; bond catalog/reference terms and saved interests are not trading, fund NAV or SIP execution. No provider endpoint or listing scope widened.
- [x] Added unregistered FundPurchasePolicy for conservative supplied-NAV subscription preview: exact scheme/date binding, explicitly verified NAV, bounded precision, supplied fee and reviewed unit scale, floor unit arithmetic with exact residual/value conservation. Residual is a mathematical decimal, not a posted refund or account balance. Actual fund-specific rounding/cutoff, eligibility, NAV publication, settlement, redemptions, cash journals and restart/restore remain unverified.
- [x] Added pure SIP occurrence plan: stable schedule UUID and reviewed due date key, bound owner and expected revision; cancelled/foreign/not-due/missing evidence fails closed. Same date keeps key across edits. No calendar generation, catch-up, persistence, scheduler or actual purchase. Unique durable occurrence, claim and money transaction must be atomic with revision/owner/active checks and safe retry outcomes.
- [x] Added unregistered ListedInvestmentPreview for bounded eligible ETF absolute INR/unit and bond explicit dirty INR/unit buy estimates. Match product/listing/ISIN, verified source eligibility, supplied lot/quantity/settlement date and bond maturity; reject mismatched quote basis. No guessed clean-to-dirty conversion, coupon/accrual, tick, fees or settlement date. Existing catalog/quote services unchanged; future source must prove all semantics, freshness and eligibility; this estimate is not authorization or actual cash reservation.
- [x] Java21.0.12.1, isolated temporary directory: javac -sourcepath empty -d classes FundPurchasePolicy.java ListedInvestmentPreview.java InvestmentOfflineChecks.java && java -cp classes InvestmentOfflineChecks exited0;9 fund +9 SIP +18 ETF/bond assertions passed (36 total). Exact tested blobs d8444ab515241790cadd8f973c192d27b21e369a / cb4d354aea5ae6feb074b4645b3575dacc55ffef / c57be4ac3c0a7ad56025ede809aed17c06ef9c2d. Prior54 derivative assertions preserved, not rerun. No Maven/application/database/browser/live-data tests.
- [~] Offline foundation now exists for each newly reactivated product group; all features and combined acceptance remain active and incomplete. No runtime/API/schema/scheduler/provider change, retained accounts, activation, real orders, Quant/AI resumption, merge or deployment. Existing owner dependencies remain canonical in DEPLOYMENT_CHECKLIST.md.
- [ ] Next: concrete owned basket source adapter, durable reservation/idempotency and alert persistence/atomic claim; then permitted depth adapter, futures contract/margin/position lifecycle, secured collateral/settlement, fund/SIP and listed product integration. Continue report reconciliation and AMO acceptance wherever possible. Run actual application, financial/security, migration/recovery, trusted-data and rendered checks on the exact candidate before core completion. Avoid replacing integrated implementation with further disconnected previews.

## 2026-12-07 offline derivatives variation and secured collateral

- [x] Verified starting head e56a185019a28cee03c8dacd611298c7e6426367; prior interrupted market-depth commit is already present. Reviewed OptionMarket/MarketDataProvider/PaperPolicy and feature inventory: current NIFTY CE/PE quote service and owned long exits do not supply futures contracts or physically settled stock option writing. No actual margin, tick, contract, settlement or permission evidence inferred.
- [x] Added unregistered FuturesMarkPolicy: exact signed daily variation for supplied owned long/short units, with distinct debit/credit magnitudes, matching contract key, strictly increasing reviewed next-session date and explicit final-settlement boundary. Missing/unverified or contradictory evidence yields null. Scope is a pure calculation only; no margin model, lot/tick eligibility, contract admission, position mutation, debt handling, closure or cash movement. Future adapter must establish reviewed contract terms and session/settlement provenance; actual durable event uniqueness and atomic journal posting remain required.
- [x] Added unregistered SecuredOptionCoverage: conservative preview for reviewed physically settled stock covered calls and cash-secured puts only. Exact exchange/deliverable/owner identity, lot/freeze bounds and pre-expiry date; require delivered unreserved shares or strike times units cash without counting premium. Missing evidence unavailable. This is a coverage estimate, not full exchange margin, fees, delivery obligation or approval; must revalidate authoritative terms and use shared cash/lot reservations under lock. No naked writing or existing option service changes.
- [x] Java21.0.12.1, isolated temporary directory: javac -sourcepath empty -d classes FuturesMarkPolicy.java SecuredOptionCoverage.java DerivativeOfflineChecks.java && java -cp classes DerivativeOfflineChecks exited0;32 futures +22 secured option assertions passed. Exact tested git blobs ad6da0f27495be57ba9d03af0e2757af94617e7d / 3996ae6a9660fdc1cc15a3a83d0b41a407ab3cb3 / b12ca2349c2c7fdcbf42a202bd1c8d91b7db7e1d. Earlier isolated counts not rerun. No Maven, database, browser or live-data test.
- [~] All products remain partial/active, no unverified feature enabled; no runtime bean/API/schema/job/provider change, retained account operation, merge, deployment or Quant/AI resumption. Canonical owner gates remain in DEPLOYMENT_CHECKLIST.md.
- [ ] Next independent unit: inspect fund NAV and SIP boundaries, eligible ETF/bond evidence; proceed with testable offline work while actual integration remains blocked. Finish futures margin/position lifecycle, durable daily/final events and secured stock option settlement/coverage before full acceptance. Full application/financial/security and trusted-data acceptance remain pending.

## 2026-12-07 offline market-depth validation

- [x] Verified parent checkpoint 449efb630d10ad45c8f35ee2711c1833ef27fc2f; MarketDataProvider has no authorized equity depth method in the inspected source. Existing option quote depth is not an equity depth entitlement. Added unregistered EquityDepthPolicy, a display-only supplied snapshot contract for regular-session equity books. No remote endpoint or provider entitlement is assumed.
- [x] Conservative initial scope requires verified server source permission and normal-session evidence, exact expected NSE/BSE equity key, nonfuture observation at most60s old, both sides present with1–20 ordered distinct positive cent-denominated levels each and positive quantities. Crossed/locked, missing, stale or malformed books are unavailable; no synthesized levels, sorting to hide invalid input, or execution use. These are internal conservative scope bounds, not exchange specifications. Future authorized adapter must establish actual source/time/permission semantics; unsupported valid provider states remain unavailable.
- [x] Java21.0.12.1: javac -sourcepath empty -d classes EquityDepthPolicy.java EquityDepthChecks.java and java -cp classes EquityDepthChecks exited0;25 synthetic assertions passed. Source/test blobs 6d65982ec4c1012c70bbe817ee0df28a72cf21ce / f76571d8953f3895e9c3cbc3dd6ce781cd7204c2. Prior12 basket adapter +16 alert transition assertions remain scoped evidence from the preceding checkpoint; not rerun. No full application, DB, live-data or browser test executed.
- [~] Market depth remains active/partial. No endpoint, provider, UI, database, money writes, feature activation, merge or deployment. All AMO/report/basket/alert gates remain. Quant/AI remains held.
- [ ] Next: examine existing futures/derivatives/product eligibility and authoritative contract boundaries; implement only verified offline scopes, then secured options, funds/SIPs and ETF/bond work. Keep earlier server integration and acceptance active. All required owner inputs belong only in DEPLOYMENT_CHECKLIST.md.

## 2026-12-07 owned basket adapter boundary and price-alert transition plan

- [x] Verified starting development branch 7577439af1fbf0a1d6f7147b7561b089052bca5b; reviewed existing PaperTrading preview and previous pure basket/alert policies, MarketDataProvider, MarketDataService, OptionTrading, InvestmentAccountService and BondMarketService. Existing preview response omits authoritative listing identity and a proven common owned cash snapshot; do not infer these by combining unrelated HTTP previews. Existing option sales close owned longs rather than create secured short positions; current investment saved interest/bond catalog do not establish fund or bond execution acceptance. No new source evidence supports wider account reports; application/database reconciliation remains pending.
- [x] CORE-03: added unregistered BasketPreviewAdapter with a server-only snapshot port, immutable bounded requested legs, explicit active owner and matching ticket identities, and existing PaperBasketPreview economic/expiry checks. Reject missing/foreign/inactive/mismatched/malformed snapshots and unavailable source. Source implementation must establish a consistent owned read and reuse actual ticket checks; no such concrete adapter, reservation, persistence, API or execution is claimed.
- [x] CORE-04-A: added pure PriceAlertTransition with active/triggered/cancelled/expired states, monotonic revision, owner/id binding, strictly newer observation and expected-revision transition plan. Terminal rows are immutable; expiry takes precedence; only trigger candidates request history insertion. Actual persistence must conditionally claim owner/id/revision/ACTIVE and insert unique history in one transaction, with rollback/restart evidence. No durable state, scheduler, notification or provider integration is claimed.
- [x] Java 21.0.12.1: original policy blobs dbdb32054077ad514028ce7792385e27645d07a4 and 218eec186e5ec545613dd2f12c0f12f595362cf7 matched git hash-object. Initial flat-file javac attempt failed due to package sourcepath lookup; corrected isolated command javac -sourcepath empty -d classes PaperBasketPreview.java PriceAlertPolicy.java BasketPreviewAdapter.java PriceAlertTransition.java CoreLifecycleChecks.java exited0; java -cp classes CoreLifecycleChecks passed 12 basket adapter and 16 alert transition assertions. New blobs 1b9569a2dc73799f9940507f3df744fea0804d69 / e0480b0e752e7d5d8113889ef4ccfb5e9ac37688 / 6cd8cb270d002989ddcefa0658e9bf3670735f1e. No full Maven/build/database or browser checks executed.
- [~] All core features remain active. Existing AMO/report acceptance gates, prior verified test scope, learning hold and deployment pause preserved. No schema, runtime registration, retained accounts, provider calls, real orders or activation. No new owner action needed for pure offline work.
- [ ] Next: concrete server basket snapshot adapter and durable shared-reservation/idempotency design, plus transactional price-alert storage and unique trigger history. If unavailable for integration testing, continue bounded independent market-depth validation, then futures, secured options, funds/SIPs, ETF/bond scope, and combined acceptance. Missing trusted evidence remains unavailable; no premature completion.

## 2026-12-07 latest owner decision — all core work before Quant/AI

- [x] Verified starting branch 0d7fbe462d44a6498ffe6a5a61722ff97ead7538. Owner explicitly moved all remaining deferred core work into BEFORE_QUANT_AI_CHECKLIST.md after the currently active reports, baskets and price alerts, with AMO acceptance still active. Market depth, futures, secured option selling, mutual funds/SIPs, additional eligible ETFs/bonds and combined core completion checks are no longer deferred.
- [x] Preserve existing implementation/test evidence and feature scope; AFTER_QUANT_AI_BACKLOG.md is now empty of pending core work. All active feature acceptance gates and separate learning readiness confirmation precede Quant/AI. Earlier dated priority statements below are historical and superseded by this decision.
- [ ] Next: resume owned basket preview adapter and independently testable basket lifecycle and price-alert foundations while finishing feasible reporting and AMO acceptance. Then proceed through market depth, futures, secured options, funds/SIPs and eligible ETFs/bonds, followed by combined core checks. Continue safe independent units when another requires trusted inputs or a full application host; never mark blocked acceptance complete.
- [~] Documentation-only priority change; no application test rerun, schema/API/runtime change, feature activation, live data installation, real orders, retained-account operation, Quant/AI work, merge or deployment. Preserve all owner-only and trusted-data gates in DEPLOYMENT_CHECKLIST.md. Final integrated release regression after Quant/AI and production gates remain required.

## 2026-12-07 report export compatibility and offline basket/alert foundations

- [x] Verified starting development head 73afa0ff04f061bbacf6dd80739547f578df5a52; reviewed the current reporting mapper, journal classifier, report presentation/export and existing per-ticket PaperTrading preview/fee/identity contracts. No new account totals are justified by the available evidence; full owned period reconciliation requires application/database verification.
- [x] Added two report export compatibility tests against the exact existing validator and download source blobs f082ab61c4a5f5db5b1aa7b63f2526123b9e206c / f2cab6a10ab6a1aa692552f799afa9a990bb41b4 (git hash-object matched). In temporary ESM directory, Node22.16.0 node --test reportExportCoverage.test.mjs:2pass/0fail/0skip. Test blob 8609ac5cd3dacc0252dc3e280d6ad8e78a4ad156. Contradictory coverage rejected by both export modes; valid exports preserve exact decimal strings, fractional timestamps, unavailable summaries and separate alternatives. No production report code or financial calculation changed.
- [x] CORE-03 offline subunit: added PaperBasketPreview for 1–10 distinct CASH equity limit-buy legs only. Immutable definition, exact owner/leg identity, common policy version, bounded preview expiry, required cash = limit notional + supplied fees, aggregate cash vs one supplied balance snapshot; unavailable evidence fails closed. Fits snapshot is not authorization; no reservation, fill, holding reuse, provider call or endpoint. Future server adapter must resolve listing identity and bind one owned snapshot, reuse actual ticket checks and revalidate under shared lock. No sells, financing, options, persistence or submission in this slice.
- [x] CORE-04-A offline subunit: added PriceAlertPolicy for one-shot level conditions AT_OR_ABOVE/AT_OR_BELOW, explicit owner/listing/threshold/expiry, exact identity and cent validation, 60s freshness, no future or pre-creation observations and strictly newer accepted observation. Candidate only, no notification, durable state, ownership enforcement at API, scheduler or live provider. Future transaction must atomically claim active alert and write unique history/outbox, with stale/replay and concurrent-edit checks; no external channels authorized.
- [x] Java21.0.12.1 standalone compile/run in temporary directory: javac -d classes PaperBasketPreview.java PriceAlertPolicy.java CoreOfflineContractChecks.java; java -cp classes CoreOfflineContractChecks; 22 basket checks + 28 alert checks, all passed (50 assertions, not Maven/JUnit integration tests). Exact source/test blobs dbdb32054077ad514028ce7792385e27645d07a4 / 218eec186e5ec545613dd2f12c0f12f595362cf7 / 28477f4abef0e1324f40372edf93aa321e1ee9d1. Reusable runner is scripts/CoreOfflineContractChecks.java. No full Maven/frontend build/lint, rendered/device, actual file save, database or trusted live-data tests run in this unit.
- [~] Reports, basket orders and price alerts remain active/partial. AMO acceptance and learning hold unchanged. No backend runtime bean, API, scheduler, schema, config, real trade, retained-account operation, merge, deployment or feature activation. Canonical owner dependencies remain in DEPLOYMENT_CHECKLIST.md.
- [ ] Next: verify and implement an owned bounded basket preview adapter using actual per-ticket previews and one consistent cash snapshot; design persistence/idempotency and lock semantics before any basket submission. In parallel, design the alert persistence/atomic trigger claim and source freshness boundary; no live evaluation until authorized. Report integration/reconciliation and rendered/export acceptance still require the authorized app host. Preserve trusted-data/activation holds.

## 2026-12-07 reactivated reports, baskets and price alerts; first report coverage fix

- [x] Owner explicitly moved financial reports (CORE-05), basket orders (CORE-03) and price alerts (CORE-04-A) from the after-Quant/AI backlog to active before-Quant/AI work. AMO stays active awaiting acceptance; market depth CORE-04-B, other investment products and release-wide final checks stay deferred. Quant/AI learning hold and deployment/activation gates remain unchanged.
- [x] Verified starting branch 3421684f28cc4bf467e48a0c0a81ac65f8629fe2. Existing owned journal API, presentation and JSON export are partial reporting implementation; per-ticket PaperTrading/OrderService can be reused for baskets but no basket orchestration module exists in the reviewed tree/inventory. Security alerts are not the missing owned user price-alert product. Reviewed existing report presentation/mapper and JournalPeriodService initialization semantics; no new backend or live provider calls.
- [x] Reproduced a contradictory report coverage response: the frontend trusted startsBeforeInitialization independently of initializedAt, allowing inconsistent verified summary presentation/download. Aligned response guard with backend Instant comparison, including same-second nanosecond fractions and uninitialized false flag. Missing/uncertified history and unknown totals remain unavailable. Corrected one existing synthetic test fixture to reflect the actual backend contract.
- [x] Node22.16.0 in isolated temporary ESM directory: exact starting source/test blobs 7fa719c1015c18b2caab63804410e93d3ef4bf02 / 96725cedfc9690ea958a694c75a91e4f34db24ed matched git hash-object. node --test reportPresentation.test.mjs with two added regressions before fix:9pass/2fail; after fix:11pass/0fail/0skip. node --check reportPresentation.js exited0. Exact tested updated blobs f082ab61c4a5f5db5b1aa7b63f2526123b9e206c / 807762a2a0cd9be86d51fd365b5004445a4f9fcb. No full frontend test/lint/build, actual file save or rendered acceptance run here.
- [~] Reports remain partial; complete-account expense/P&L/historical balances are not established. No application money writes, backend API/schema/config or activation changes. Existing AMO12 helper tests/1080 dispatch cases and older full application evidence preserved, not rerun. Owner dependencies remain only in DEPLOYMENT_CHECKLIST.md.
- [ ] Next: continue bounded period-report evidence/reconciliation, review download compatibility and add focused tests only for genuine gaps. If report work is blocked by desktop/full application acceptance, move to offline basket definition/preview using existing ticket checks without reserving money; then price-alert definitions/evaluation. Preserve all AMO acceptance gates. No merge, deployment, Quant/AI resumption, real trades or activation.

## 2026-12-07 AMO cross-area source audit and saved-order validation

- [x] Verified development head 50e7161d7f2e85c2b94329bb00f561e34b212f4a; main unchanged. Reviewed SecurityConfig, AfterMarketOrderController, AfterMarketNoStoreFilter, SecurityEvents, AfterMarketOrders, AfterMarketSubmissionGateway, AfterMarketExecution, AfterMarketWorker, SettlementAccounting, SettlementCalendar, ReviewedEquitySessionSchedule/Files, BrokerAfterMarketExecutionSources and original AMO queue migration. Source review confirms authenticated endpoints with CSRF configuration, active-account checks, owned reads/writes, bounded parameters, rate-limit invocation and no-store; source preparation outside financial transaction, lock order, frozen terms, reservation recheck, atomic fill/release and idempotent terminal transition. This is scoped source review, not new live security/DB/concurrency acceptance.
- [x] Reproduced previously uncovered malformed saved-row identifiers/status/quantity/limit and duplicate records, plus contradictory reservation states accepted by saved rows and mutation acknowledgements. Hardened frontend helpers to validate canonical request IDs, UUID shape, stock ID, bounded economic fields, unique row/request IDs, string allowlisted statuses, queued positive reservation and terminal zero reservation, matching the existing queue CHECK. Rejected response cannot resolve uncertain submission or confirm cancellation. No backend/API/schema/money changes.
- [x] Exact original frontend blobs verified with git hash-object (16524fb0b3a20c21bb115c9079e853a868098ec7 / 2642ede097a37e319d76d83c051f9c77a6bb3168). Node22.16.0 node --test afterMarket.test.mjs: original helper plus2 regression tests10pass/2fail; fixed helper and corrected synthetic fixtures12pass/0fail/0skip; node --check afterMarket.js exited0. Updated tested blobs fb2182204aab314c24ea0fc8a52d7f87852ed902 / c00bb81a3d4b9f7e579be4691ccc6c51cfe6315e. Existing10 focused tests rerun only as regression for changed helper; prior1080 dispatch cases and full local tests not rerun.
- [x] Reviewed current official Upstox market timing, holiday and status references and NSE market timing/pre-open/holiday material on7December: date-specific windows, exceptional sessions, separate settlement/trading closures, and live NORMAL_OPEN confirmation remain necessary. Reviewed existing calendar tests for gaps/duplicate dates, special Sunday, whole-second IST day boundaries, missing coverage and half-open sessions; no new calendar fixture installed or new calendar execution claimed. Public references do not certify real reviewed source coverage or the unresolved tick unit.
- [~] Full frontend build/lint, actual Spring/security/financial/restart tests, rendered desktop/mobile/accessibility, reviewed trusted calendar/source coverage and integrated acceptance remain open. Canonical owner dependencies remain solely in DEPLOYMENT_CHECKLIST.md. No broker calls or credentials accessed; no flag, AI/Quant, deployment, merge or retained data changes.
- [ ] Next: run full current frontend regression/lint/build and scoped rendered acceptance on authorized host, review exact broker unit response and trusted source/settlement coverage, then final integrated acceptance. Avoid further redundant source-only audits unless new evidence or uncovered defect warrants them.

## 2026-12-07 AMO mutation acknowledgement hardening (R04/R06 partial)

- [x] Verified requested ef50258143a3a3ce93a815b8550faa336d1f6ccd is the direct ancestor of current 7aa12d71773f37913ea1f82ce5b5e38b6084463f; retained earlier waiting-label fix and dispatch evidence. Reviewed actual POST/DELETE compact View (id, requestId, status, reservedCash), distinct from economic Detail; cancellation under the server user lock returns a terminal state or an already terminal row.
- [x] Reproduced three failures using isolated tests of the original JSX guard predicates: incomplete submit acknowledgement, cancellation for a different order, and cancellation acknowledging QUEUED. These are defensive UI acknowledgement gaps, not evidence of actual incorrect backend money movements or ownership bypass.
- [x] Added strict compact View helpers for bounded valid UUID, request identity, allowlisted string status and nonnegative bounded cash; cancellation additionally matches the exact displayed order/request and requires a terminal state. Wired the page to these guards; malformed submit responses retain the pending immutable attempt through existing uncertain-outcome handling. No server API/financial/schema/flags changed.
- [x] Verified original helper/test blobs against the current GitHub head using git hash-object; isolated Node22.16.0 node --test mutation-before.test.mjs (original predicate harness):0pass/3fail. After fix node --check afterMarket.js and node --test afterMarket.test.mjs:10pass/0fail/0skip. Tested updated helper/test blobs:16524fb0b3a20c21bb115c9079e853a868098ec7 and 2642ede097a37e319d76d83c051f9c77a6bb3168. JSX wiring statically checked only; no rendered or full frontend build/lint claim.
- [~] Existing canonical browser/build-host and broker-unit inputs remain unavailable; no new authoritative broker answer or connected desktop supplied. Previous local backend/DB and 1080 synthetic dispatch checks remain scoped historical evidence. Full R04/R06, trusted-data and integrated acceptance remain open.
- [ ] Next: run full frontend tests/lint/build and the rendered acceptance matrix on an authorized isolated host, then trusted-source/contract and integrated acceptance. Preserve AMO default-off/UNVERIFIED and Quant/AI learning hold. No deployment, activation, live provider or retained DB operation.

## 2026-12-07 AMO isolated acceptance checks and waiting-label fix

- [x] Verified starting development head ef50258143a3a3ce93a815b8550faa336d1f6ccd. Reproduced a frontend defect: inherited property names (constructor, __proto__, toString) could return a function/object from amoWaiting, and an array could coerce into a valid reason. Backend allowlisting remains unchanged; this is defensive response rendering, not an observed cross-account leak or financial defect.
- [x] Restricted waiting labels to own keys of the fixed map and string values only; other inputs receive the fixed fallback. Original source/test Git blobs matched the repository exactly (a9d8bd00938a66245e959c0c06115574b554de24 / 3c765c834b75ed3ecd18584ecd591ff919344ed3). Isolated Node 22.16.0 command node --test afterMarket.test.mjs: before fix 7 pass/1 fail; after fix 8 pass/0 fail/0 skip. node --check afterMarket.js exited0. Exact tested updated blobs: 0535d0562f9e3a5508adbb4af275fad596901078 / fdd4999c170743b70df416b098e3533df15ba502. No full frontend lint/build or rendered browser verification executed.
- [x] Compiled the exact unchanged pure Java dispatch source (blob 5207bc53167d9df894d19aa6445ddb2a798a38a0) with Java21 and ran an independent isolated harness (javac -d . AfterMarketDispatchPolicy.java DispatchHarness.java; java -cp . DispatchHarness). All1080 combinations across5 order states, missing/present reviewed window,6 session boundary times,3 live states and6 quote freshness cases satisfied the eligibility/expiry/terminal invariants; only9 combinations qualified for revalidation, never actual fills. No Spring/DB/provider calls. R07 dispatch sub-scope only.
- [~] Browser connector again rejected the chat because originating browser context is required. Local isolated environment could not resolve github.com for git ls-remote and Maven is unavailable; complete application checkout/dependency build, full regression and rendered checks not run. No alternative browser access or retained installation operation attempted.
- [~] Reviewed current Upstox Instrument Search/BOD docs and 17 March 2026 Instrument Search announcement; exact NSE_EQ/BSE_EQ currency units still not explicit. R09 remains blocked; all units UNVERIFIED/off flags and learning hold retained.
- [ ] Next: on authorized desktop/isolated build environment rerun full frontend tests/lint/build for the changed source, complete rendered matrix and trusted-data evidence, then integrated acceptance. Earlier 820 backend passes/31 skips and 70 frontend passes/build/lint remain historical evidence from 3 December, not recertified for this candidate. No code beyond frontend label helper/regression changed; no backend, financial, config, deployment or Quant/AI changes.

## 2026-12-07 AMO acceptance review resumed (documentation only)

- [x] Re-read the candidate and current acceptance boundaries at 1caa413cd3bd6e7cdfee21ad32455541e59a267b; preserved the 3 December evidence (820 backend passes, 31 opt-in skips, 70 frontend tests/lint/build and separate MySQL receipt/recovery). No fresh execution or release certification claimed.
- [~] Reviewed Upstox Instrument Search, BOD Instruments and official Upstox skills reference; they establish field/structure correspondence but not explicit currency units for both equity segments. Independent public implementation evidence suggests paise for BOD data, not definitive endpoint authority. Retain UNVERIFIED and all AMO runtime flags off.
- [~] Connected browser inventory rejected this chat because the originating browser context is required. No rendered page inspected, no browser control attempted or alternate route used. Current owner inputs remain solely in DEPLOYMENT_CHECKLIST.md.
- [x] Expanded CORE02_AMO_DESIGN.md with a scoped acceptance matrix, explicit evidence requirements and a fail-closed decision rule. This is test preparation, not acceptance.
- [ ] Next: obtain canonical owner inputs, execute the synthetic rendered acceptance matrix on an authorized test host and review the exact endpoint/segment unit evidence before any mapping. Complete trusted-data and integrated acceptance; preserve full AMO active and Quant/AI learning hold. No code/config changes, live calls, deployment, or new regression runs in this checkpoint.

## 2026-12-03 AMO acceptance waiting on external inputs; local checks complete

- [x] Re-read latest checkpoint and full checklist. Current source tree clean except preserved untracked node_modules. Full candidate local proof remains820backend passed/31opt-in skips/0failures/errors, frontend70tests/lint/build plus separately enabled MySQL receipt recovery. No unverified subunit marked feature-complete.
- [~] Current CUA inventory again timed out at service_info; completion emitted without page inspection, no native/alternate-channel bypass. Direct public official Instrument Search/Instrument-file review still did not establish tick currency units for the exact endpoint/segments. No provider auth/quote/DB/app startup, credentials or activation attempted.
- [~] Added explicit canonical AMO acceptance inputs only to DEPLOYMENT_CHECKLIST.md and asked user asynchronously for browser connection and non-sensitive authoritative endpoint unit reference. No pending local implementation/check rerun needed before those acceptance inputs; whole AMO remains active/incomplete and Quant/AI held. CORE02_AMO_DESIGN.md records exact scope/provenance and next scoped screen/data checks.
- [x] Node structural verification passed: documentation-only edits, whole AMO/learning hold/off flags retained, canonical acceptance inputs present. git diff --check passed; save/push checkpoint. Resume acceptance when inputs arrive; preserve default UNVERIFIED/off flags. No code tests rerun for this documentation-only checkpoint.


## 2026-12-03 full local candidate regression and MySQL receipt reads verified

- [x] Full .\mvnw.cmd -q package exited0:130fresh XML suites/851total/820passed/31opt-in skips/0failures/errors. Full report manifest including per-suite counts and packaged JAR SHA256: target/amo-full-backend-verification.json; log target/amo-full-backend.log. Skipped optional suites are not accepted as passed; package is a local build, not an approved release archive.
- [x] Frontend node --test src/api/*.test.mjs passed70tests/0failures; npm.cmd run lint and npm.cmd run build each0. Evidence target/amo-full-frontend.log/-result.json. No frontend/runtime flags or app configuration changed.
- [x] Separately enabled isolated V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketServiceMySqlTests#openingFillRollbackRestartAndQueuedAndFilledRestoreRemainExactlyOnce test exited0:1test/0failures/errors/skips. Added exact owned actual-fill price/fee/reserved/status/list projection assertions around persisted filled state/restart/restore, retaining full money snapshots. Evidence target/amo-mysql-receipt-projection.log/-verification.json. Labelled journal-synthetic container inventory empty after cleanup. No Aiven/IntelliJ/retained DB or live broker contacted.
- [~] Full AMO remains active, not accepted complete: browser host/rendered-device checks, primary broker instrument-search tick-unit confirmation/trusted inputs and final acceptance remain. Full local regression now verified for this code candidate; no new implementation required to claim this evidence. Five progress docs/design synchronized; git diff --check passed; save/push verified checkpoint. Quant/AI held and AMO off.


## 2026-12-03 full local regression passed; MySQL receipt projection pending

- [x] Full .\mvnw.cmd -q package exited0:851total/31opt-in skips/820passed,0failures/errors;130fresh XML suites. Packaged JAR SHA256 and per-suite counts saved target/amo-full-backend-verification.json; log target/amo-full-backend.log. Freshness uses log creation time to exclude stale selected-run reports. Frontend70tests/lint/build each0, target/amo-full-frontend.log/-result.json. Local code regression only; skipped optional suites not accepted as passed.
- [~] Extended existing isolated MySQL opening-recovery case to assert owned fill/fee projection/list equality after fill/restart/restore reads without changing financial snapshot. No production code changed.
- [ ] Pending V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketServiceMySqlTests#openingFillRollbackRestartAndQueuedAndFilledRestoreRemainExactlyOnce test; exit $LASTEXITCODE (target/amo-mysql-receipt-projection.log). Next inspect exact exit/XML/cleanup and sync/save/push. Whole AMO remains active; browser/trusted-data acceptance open.


## 2026-12-03 combined application regression started

- [~] Continuing full AMO acceptance with combined local candidate verification rather than declaring selected suites full completion. No implementation/settings/data changes. Browser-host and exact broker tick-unit/trusted-data acceptance remain open.
- [ ] Pending full .\mvnw.cmd -q package; exit $LASTEXITCODE (target/amo-full-backend.log). Opt-in external/disposable-DB suites use their normal gates; skipped cases will be counted explicitly, not called passed. Pending frontend node --test src/api/*.test.mjs, npm.cmd run lint, npm.cmd run build with separate exits (target/amo-full-frontend.log/-result.json). Next inspect all fresh XML/exit, fix genuine failures and reconcile evidence/checklists/save. Quant/AI held, no live provider/Aiven/IntelliJ DB/deployment action.


## 2026-12-03 owned AMO fill/fee and waiting display verified

- [x] Added read-only owned queue/ticket/receipt projection for actual fill price/fee, requiring matching owner/AMO ticket/listing/quantity and filled state; waiting reason allowlisted. Missing or foreign receipt stays null/Unavailable; original limit never substitutes for actual fill. New fields serialize as exact decimal strings. UI displays actual fill/fee and fixed plain-language waiting states; unknown backend text never reflected. No schema/money/flags changed.
- [x] Initial selected .\mvnw.cmd -q -Dtest=AfterMarketExecutionTests,AfterMarketOrdersTests,AfterMarketApiTests,AfterMarketFinancialApiTests test exited0:51tests/0failures/errors/skips. Final .\mvnw.cmd -q -Dtest=AfterMarketApiTests test exited0:6tests/0failures/errors/skips, including new decimal-string/no-store contract.52distinct backend tests covered across runs. Frontend node --test src/api/*.test.mjs:70tests/0failures; npm.cmd run lint/build each0. Evidence target/amo-receipt-display-backend.log, target/amo-receipt-wire.log, target/amo-receipt-display-ui.log, -ui-result.json, target/amo-receipt-display-verification.json. No MySQL rerun for this read-only projection; prior actual fill recovery evidence remains scoped.
- [~] Browser inventory responded but browsers list empty/access host unavailable; native Chrome presence is not enabled browser access, no bypass attempted or page inspected. Reviewed primary instrument/search docs still do not establish exact endpoint tick currency units; no cross-endpoint inference. Whole AMO stays active; next browser/rendered acceptance, trusted-data/tick-unit and final integrated checks. Five progress docs/design/canonical browser status synchronized; git diff --check passed; save/push verified checkpoint. Quant/AI held; no Aiven/live DB/provider connection.


## 2026-12-03 fill projection checks pass; decimal wire contract pending

- [x] Selected backend suite exited0:51tests/0failures/errors/skips (11execution/projection,29service,5API,6financial API); frontend70tests/lint/build each0. Logs target/amo-receipt-display-backend.log, target/amo-receipt-display-ui.log and -ui-result.json.
- [~] Added one API receipt serialization case for exact decimal-string fill price/fee and no-store/no-owner-field contract.
- [ ] Pending .\mvnw.cmd -q -Dtest=AfterMarketApiTests test; exit $LASTEXITCODE (target/amo-receipt-wire.log). Then collect fresh XML, sync/checkpoint/save/push; rendered/trusted-data/final integrated acceptance still open.


## 2026-12-03 owned AMO fill receipt display implemented; verification pending

- [~] Browser inventory now responds but reports browser access host unavailable; no page inspected and no native alternate-channel bypass attempted. Primary instrument docs still do not establish instrument-search tick currency unit; no mapping inferred from other endpoints.
- [~] Added read-only owned queue/ticket/fill projection for actual fill price/fee, requiring same owner/listing/quantity/AMO receipt and terminal fill. Waiting reasons allowlisted. Screen shows actual receipt or Unavailable and fixed waiting messages; no zero/limit-price substitution. Added real-accounting projection/foreign-receipt guard case and2frontend cases. No schema/money/activation changes.
- [ ] Pending selected backend execution/service/API and frontend tests/lint/build; logs target/amo-receipt-display-backend.log and target/amo-receipt-display-ui.log. Next inspect/fix then synchronize/save/push. Whole AMO remains active, Quant/AI held.


## 2026-12-03 AMO uncertain-submission refresh recovery verified

- [x] Refresh reconciles an uncertain submission only from exactly one valid saved order matching request ID and complete economic payload; queued/terminal matches unlock the form with fixed state text. Missing/foreign-request/ambiguous/changed-payload rows retain original retry identity. Added3regressions. Pending ref and synchronous submit/cancel guard prevent pre-rerender overlap; late POST errors cannot overwrite a refresh-confirmed record. Saved-listing fetch failures now show a fixed error. No backend, money, runtime flag or persisted account changes.
- [x] From frontend: node --test src/api/*.test.mjs, npm.cmd run lint, npm.cmd run build each exited0;68tests/0failures. Evidence target/amo-refresh-verified.log and target/amo-refresh-verified-result.json. Initial wrong-directory run68/2fixture failures preserved below; corrected runs green. Backend not rerun for this frontend-only change; prior18backend/MySQL checks remain scoped evidence.
- [~] Current browser inventory timed out at service_info before any page could be inspected; no rendered/device acceptance claimed or alternate-channel bypass attempted. Primary-domain tick-unit search yielded no conclusive result, UNVERIFIED remains unavailable. Full AMO remains active: next browser access/rendered flows, trusted-data/unit acceptance and final integrated checks. Five progress docs and canonical browser status synchronized; git diff --check passed; save/push verified unit. Quant/AI held.


## 2026-12-03 refresh recovery passed; late submission error guard added

- [x] Correct-directory frontend run passed68tests/0failures and lint/build each0 (target/amo-refresh-recovery-final.log, -result.json).
- [~] Final review adds pending-request identity check before displaying a late POST failure, so a refresh-confirmed record cannot be overwritten by an obsolete outage/error. No backend contract changes.
- [ ] Pending final same frontend68tests/lint/build after this guard: target/amo-refresh-verified.log and -result.json. Then progress sync/save/push; browser service timeout and trusted-data acceptance remain open.


## 2026-12-03 frontend verification directory corrected

- [~] Initial command from repository root exited1:68tests/2failures, both existing Vite rendering fixtures resolving /src relative to wrong working directory; new3recovery cases passed. Preserved target/amo-refresh-recovery.log. Corrected command working directory to frontend, retaining normal test setup. Finished synchronizing pending-attempt ref reset and immediate cancel guard in component before final checks.
- [ ] Pending from frontend: node --test src/api/*.test.mjs, npm.cmd run lint, npm.cmd run build (target/amo-refresh-recovery-final.log and -result.json with separate exits). No browser/rendered acceptance claim.


## 2026-12-03 AMO uncertain-submission refresh recovery implemented

- [~] Browser service inventory attempt timed out at service_info; no page rendered and no browser barrier bypassed. Current primary-domain tick-unit searches returned no conclusive results; real mapping remains UNVERIFIED. Continued useful UI recovery work without asserting visual/data acceptance.
- [~] Refresh now resolves a pending attempt only from exactly one valid saved row matching request ID, stock/listing, quantity and price. Missing/other-page/foreign/ambiguous or changed payloads preserve original retry identity. Synchronous request guard prevents overlapping submit/cancel before React rerender. Saved-listing failures now show a fixed error instead of failing silently. No backend/money/flag changes.
- [ ] Pending frontend node --test src/api/*.test.mjs; npm.cmd run lint; npm.cmd run build (target/amo-refresh-recovery.log, separate native exits). Next inspect/fix and sync progress/checkpoint/save. Whole AMO active, Quant/AI held.


## 2026-12-03 opening-fill MySQL restart/restore and source bridge verified

- [x] Corrected enabled combined command V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketServiceMySqlTests,BrokerAfterMarketExecutionSourcesTests,AfterMarketExecutionTests,AfterMarketRuntimeTests test with explicit exit $LASTEXITCODE exited0:18tests/0failures/errors/skips (3actual MySQL,4source bridge,10execution/worker,1runtime). Fresh XML manifest target/amo-opening-recovery-verification.json; log target/amo-opening-recovery-final.log. Labelled journal-synthetic container inventory empty. Initial3test/2fixture-failure command preserved below.
- [x] New actual MySQL fill case verifies exact financial-row rollback after injected3819receipt CHECK rejection, improved-price fill/cash/fees, persisted filled state through actual database restart, queued-backup restoration/re-execution, filled-backup restoration/duplicate prevention. Receipt/order/holding/journal/lot/allocation/obligation snapshots compared; only synthetic container data used. Added failure-path fixture cleanup so other recovery tests remain independent. Source bridge now verifies exact identity/timestamp, closed/unknown status no quote, wrong quote rejection and no preparation under transaction. No production/runtime/settings changes.
- [~] Full AMO stays active/incomplete. Next rendered desktop/mobile UI acceptance, primary broker tick-unit/trusted-data acceptance, and final integrated checks. These tests do not certify real market data or physical devices. Five progress docs/design synchronized; git diff --check passed; save/push checkpoint. Quant/AI held; no Aiven/IntelliJ DB or provider connection.


## 2026-12-03 MySQL CHECK translation and fixture isolation corrected

- [~] Initial MySQL command exited1:3tests/2failures/0errors/skips. New injected CHECK produced MySQLHY000/3819 wrapped as UncategorizedSQLException rather than H2 DataIntegrityViolationException; asserted exact3819via DataAccessException root SQLException. Failure also left its synthetic queued row, making later global expiry batch count2instead of1. Added @AfterEach cleanup exclusively for the new fixture owner/stock and related rows, including on failure. No production code or financial assertion weakened; initial log target/amo-opening-mysql.log retained.
- [ ] Pending combined sequential V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketServiceMySqlTests,BrokerAfterMarketExecutionSourcesTests,AfterMarketExecutionTests,AfterMarketRuntimeTests test; exit $LASTEXITCODE (target/amo-opening-recovery-final.log). Next inspect fresh exit/XML and labelled container cleanup, synchronize/save checkpoint. Whole AMO remains active.


## 2026-12-03 execution-source bridge regression cases prepared

- [~] Added4focused source-bridge tests: exact key/ISIN and original provider timestamp preserved, closed/unknown status cannot fetch a quote, mismatched quote identity rejected, changed listing/ambient transaction blocked before remote preparation. No provider network used.
- [ ] Pending sequential .\mvnw.cmd -q -Dtest=BrokerAfterMarketExecutionSourcesTests,AfterMarketExecutionTests,AfterMarketRuntimeTests test; exit $LASTEXITCODE (target/amo-source-bridge.log), after current MySQL command completes. Do not run concurrent Maven. Next inspect MySQL/XML and bridge results, then rendered/trusted-data/full acceptance.


## 2026-12-03 opening-fill MySQL recovery test written

- [~] Added actual MySQL opening-execution bean using explicit synthetic session/contract/calendar evidence and one comprehensive isolated recovery case. Verifies forced receipt-constraint failure rolls back queue/account/order/holding/journal/lot/allocation/obligation rows; then improved-price fill, exact balances, restart, restored queued snapshot replay and restored filled snapshot duplicate prevention. Backup bytes remain memory-only; helper accepts only its own labelled disposable container, never operator DB URLs.
- [ ] Pending V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketServiceMySqlTests test; exit $LASTEXITCODE (target/amo-opening-mysql.log). Next inspect failures/fix, exact XML/cleanup, sync/checkpoint/save. Whole AMO stays active; Quant/AI held.


## 2026-12-03 AMO implementation checkpoint verified; whole feature stays active

- [x] Preserved/verified interrupted source gateway, reviewed current-session adapter, atomic opening execution, bounded worker and separate opt-in runtime/API/scheduler settings. Selected current backend suite exited0:88tests/0failures/errors/skips (target/amo-runtime-verification.log/.json). Existing enabled MySQL command exited0:5tests/0failures/errors/skips (target/amo-current-mysql.log and -verification.json). docker ps -a --filter label=investsmart.scope=journal-synthetic returned empty; no retained installation operated on. MySQL proof covers prior reservation/refund/schema/restart/restore paths, not new opening-fill recovery.
- [x] Added opt-in account-keyed AMO listing form/list/cancel/pagination screen and protected route/link. Final frontend65tests/lint/build all exited0 (target/amo-ui-final.log and target/amo-ui-final-result.json). Same-request outage/quota/unknown retries retain immutable attempt rather than new ID. All feature flags left unchanged/off. No live provider/model/deployment or real broker order. Source changes use existing managed tables; no schema alteration in this unit.
- [~] Full AMO feature remains active in BEFORE_QUANT_AI_CHECKLIST.md, not accepted complete. Next add actual MySQL opening-fill restart/restore evidence and source bridge tests, inspect rendered desktop/mobile screen, resolve real broker tick-unit semantics/trusted-data acceptance, then integrated full-feature checks. Do not drop the section or resume Quant/AI. Five progress docs synchronized. git diff --check passed; save/push implementation/checkpoint.


## 2026-12-03 current backend/UI checks synchronized; MySQL still pending

- [x] Current runtime/backend suite88tests/0failures/errors/skips and final frontend65tests/lint/build each0. Final UI logs target/amo-ui-final.log and target/amo-ui-final-result.json. Backend manifest target/amo-runtime-verification.json. Five progress docs/design synchronized with partial full-feature status. No runtime feature flag, retained account data or live provider changed.
- [~] Existing enabled MySQL reservation/refund/restart/restore regression still running: target/amo-current-mysql.log. It does not cover new opening-fill receipts. Next capture exact exit/fresh XML and cleanup, checkpoint/save all previously interrupted implementation plus reviewed UI; then add new fill MySQL recovery and rendered/trusted-data acceptance. Whole AMO stays active, Quant/AI held.


## 2026-12-03 submission retry guard tightened before final UI checks

- [~] UI review found that a503/429response to a retry may overlap an earlier same-request submission still in flight. The screen now retains the original request/body on unavailable/quota/auth/unknown outcomes rather than offering a fresh ID; only explicit400/409rejections release editing.503message no longer claims no order could have been accepted by an earlier attempt. Regression asserts503/429keep same-request retry.
- [ ] Pending repeat frontend65tests/lint/build after this safety edit; target/amo-ui-final.log and target/amo-ui-final-result.json. Existing MySQL suite still running separately; no concurrent Maven. Full feature remains active.


## 2026-12-03 runtime and opt-in screen checks passed

- [x] Current selected runtime suite exited0:88tests/0failures/errors/skips, including explicit runtime-with-missing-reviews, fill/cancel races/rollback, bounded worker recovery and reviewed session boundaries. Evidence target/amo-runtime-verification.log and .json. Frontend65tests/0failures plus lint/build each0: target/amo-ui-checks.log and target/amo-ui-result.json. UI route/link behind VITE_AMO_ENABLED, no enabled flag changed. Existing dev-port24678warning from test process did not fail tests/build; no unrelated process stopped.
- [ ] Pending enabled isolated MySQL regression: V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketQueueMySqlTests,AfterMarketServiceMySqlTests test; exit $LASTEXITCODE (target/amo-current-mysql.log). This existing suite covers reservation/refund/restart/restore, not newly added fill receipt recovery; full AMO acceptance remains open. Next add that recovery coverage and rendered UI checks; real broker tick units still unconfirmed.


## 2026-12-03 opt-in AMO screen written; verification pending

- [~] Added separate VITE_AMO_ENABLED route/link (not enabled), account-keyed paper-order form/list/cancel/pagination with fixed state/error labels, request cancellation on unmount and same-request retry for uncertain submissions. Saved listing selector; no account selector/provider data invented. Backend runtime suite still running.
- [ ] Pending frontend node --test src/api/*.test.mjs, npm.cmd run lint, npm.cmd run build (target/amo-ui-checks.log). No rendered/mobile acceptance claimed. Whole AMO remains active through final evidence/data checks.


## 2026-12-03 resumed full AMO runtime verification

- [~] Preserved all interrupted working-tree changes. Worker log contains no reported Maven errors; direct fresh positive-exit verification still required for current runtime wiring. Full AMO remains active; no feature completion inferred.
- [ ] Pending sequential .\mvnw.cmd -q -Dtest=AfterMarketRuntimeTests,AfterMarketExecutionTests,ReviewedEquitySessionScheduleTests,ReviewedEquitySessionFilesTests,AfterMarketOrdersTests,AfterMarketApiTests,AfterMarketApiDisabledTests,AfterMarketFinancialApiTests,BrokerAfterMarketListingsTests,FreshSchemaTests test; exit $LASTEXITCODE (target/amo-runtime-verification.log). Next fix failures, then managed MySQL recovery and screens. Quant/AI held; no live activation or retained DB operation.


## 2026-12-02 opt-in runtime wiring written; verification pending

- [~] Added explicit runtime-enabled configuration joining reviewed session files, durable source store/cache, gateway, owned service, execution and worker. Separate API and scheduler flags; scheduler defaults false. Unreviewed/default UNVERIFIED units reject source preparation before provider calls; absent session coverage stays unavailable. No flag changed in current runtime. Single-worker job keeps bounded cursor and retries from persisted state after failure/restart.
- [~] Added synthetic full runtime-context test: explicit runtime/API on but missing units/sessions cannot reserve/init money; list stays usable; scheduler remains disabled. No real provider/source activated.
- [ ] Worker suite still running; inspect before new Maven. Next full local runtime suite, managed MySQL execution recovery, screens/rendered checks and final acceptance. Full AMO objective remains active.


## 2026-12-02 opening execution verified; bounded worker written

- [x] Opening execution suite exited0:61tests/0failures/errors/skips including7new real-accounting fill/rollback/race cases; log target/amo-opening-execution.log. No production runtime/source enabled.
- [~] Added unregistered bounded keyset AfterMarketWorker: sources outside transactions, user/queue revalidation per candidate, idempotent terminal checkpoints across restarts, expiry without provider data, failure isolation. Added strict broker execution-source bridge and explicit current-session lookup from reviewed files/schedules.3worker recovery/pagination/expiry cases and1session boundary case written.
- [ ] Pending .\mvnw.cmd -q -Dtest=AfterMarketExecutionTests,ReviewedEquitySessionScheduleTests,ReviewedEquitySessionFilesTests,AfterMarketOrdersTests,AfterMarketApiTests,AfterMarketApiDisabledTests,AfterMarketFinancialApiTests,BrokerAfterMarketListingsTests test; exit $LASTEXITCODE (target/amo-worker-recovery.log). Next inspect/fix, managed MySQL and runtime/UI/full acceptance. Whole feature remains active/incomplete.


## 2026-12-02 internal opening fill and transaction tests written

- [~] Added unregistered AfterMarketExecution with shared user/queue locks, explicit reviewed session/current eligibility/contract comparison/live-status and60second quote revalidation, exact ticks/limits, reviewed settlement coverage and frozen fee/reserve reconciliation. Writes legacy order, reservation spend/remainder release, settlement lot, aggregate holdings, filled paper ticket/receipt and terminal queue linkage in one transaction. Terminal retries do nothing; expiry still refunds without trading. No remote calls inside transaction; no runtime worker/source activation.
- [~] Seven synthetic integration cases written for improved-price funds/fees, missing/stale/limit evidence, missing session/calendar, unknown legacy terms/expiry, injected receipt rollback/retry, competing fills and cancel-vs-fill conservation. Production behavior is not accepted until tests pass. Existing tables/managed baselines reused without schema changes.
- [ ] Pending .\mvnw.cmd -q -Dtest=AfterMarketExecutionTests,AfterMarketOrdersTests,AfterMarketApiTests,AfterMarketApiDisabledTests,AfterMarketFinancialApiTests,BrokerAfterMarketListingsTests test; exit $LASTEXITCODE (target/amo-opening-execution.log). Next inspect/fix then worker recovery/UI and managed MySQL/rendered/full acceptance. Full AMO stays active, not complete; Quant/AI held.


## 2026-12-02 source gateway verified; opening execution implementation next

- [x] Selected gateway command exited0:54tests/0failures/errors/skips (29service,6real HTTP gateway/accounting,5boundary,2default-off,12cache). Log target/amo-source-gateway-final.log. Source preparation runs outside transactions; durable observation enforcement and original retries/refunds remain safe. Default-off controller can use explicitly supplied gateway; production source/runtime remains unregistered.
- [~] Whole AMO remains active. Next implement transactional opening execution against immutable server-prepared quote/session evidence and current local eligibility, frozen contract/fee rules and reviewed settlement calendar. Spend only queue reservation; save order/receipt/holding/settlement/terminal linkage together under shared user then queue lock. Verify races, rollback and retry before worker/UI/runtime activation. No whole-feature completion or real-data acceptance claimed.


## 2026-12-02 gateway source fixture corrected; HTTP gateway path added

- [~] First gateway run exited1:53tests/0failures/2errors in durable-cache flow. Old mock matched MarketInstrument object identity; gateway correctly constructs an equivalent server-owned instrument. Fixture now matches exact key/ISIN/exchange fields, retaining no-transaction and single-fetch assertions. Production checks unchanged.
- [~] Real HTTP financial integration now explicitly supplies gateway through test-only configuration, valid synthetic ISIN and preparation transaction guard. Added HTTP outage case proving prior replay/conflict does not fetch source and new submit503leaves one original reserve. Existing5financial cases now run through gateway.
- [ ] Pending same suite (now54tests expected), target/amo-source-gateway-final.log with explicit native exit. Whole AMO remains active/incomplete; next execution/recovery/UI acceptance. No production source/runtime registration.


## 2026-12-02 AMO submission source gateway implemented; verification pending

- [~] Added non-mutating owned replay preflight and unregistered AfterMarketSubmissionGateway: authenticate/read ownership before source work, strict listing identity, reject ambient transactions, prepare outside money transaction, then call existing shared-lock submit for final source/session/accounting revalidation. Original exact retries/conflicts bypass source fetch; source-failure race rereads committed matching request safely. Sanitized unavailable response on missing sources, no fabricated evidence. Default-off controller uses gateway when explicitly supplied; no production bean/source enabled.
- [~] Extended actual durable-cache/financial integration to use gateway for cold preparation/stale/corrupt-evidence retry, plus2new auth/identity/transaction/failure/race cases. Whole AMO feature remains in progress; these are implementation checkpoints, not acceptance.
- [ ] Pending .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests,AfterMarketApiTests,AfterMarketApiDisabledTests,AfterMarketFinancialApiTests,BrokerAfterMarketListingsTests test; exit $LASTEXITCODE (target/amo-source-gateway.log). Next inspect/fix; then continue execution/recovery/UI and full acceptance rather than declaring feature complete. Quant/AI held.


## 2026-12-02 whole AMO feature restored as active objective

- [~] User explicitly requests full AMO feature completion before Quant/AI, not partial-unit completion. Moved entire AMO checklist/statuses back from AFTER_QUANT_AI_BACKLOG.md; other products remain deferred. AGENTS/canonical learning gate updated. Full acceptance still requires source/session prep, owned APIs, opening fill/accounting, races/recovery, UI and integrated trusted-data/browser checks; none inferred from39prior tests.
- [ ] Next implement safe source-preparation-to-transaction gateway: authenticate/read ownership first, preserve original retries/conflicts without source fetch, prepare broker observations outside financial transactions, then revalidate/reserve using existing shared-lock service. Follow with execution/recovery/UI; whole feature stays active. Source tick-unit primary semantics remain unconfirmed; current searches found third-party claims only, so default UNVERIFIED stays503. No runtime/source enablement, retained DB or deployment.


## 2026-12-02 selected deferred AMO HTTP/accounting integration verified

- [x] Added AfterMarketFinancialApiTests with5full MockMvc/security/real transactional AfterMarketOrders/accounting scenarios on isolated synthetic H2 accounts. HTTP duplicate submit reserves once; payload conflict409does not reserve again; replay/cancel work without fresh sources; cancel/replay terminal result preserves exact cash. Foreign session list/detail/cancel cannot read or release another owner funds. Unavailable source/session creates no accounting records. Injected queue constraint rejection409rolls back queue/account/journal/cash and same-request retry recovers. Concurrent HTTP duplicate submit/cancel each record one RESERVE/RELEASE and restore initial cash. No mocked financial service in these5cases; session/listing source fixtures remain synthetic.
- [x] Sequential .\mvnw.cmd -q -Dtest=AfterMarketFinancialApiTests,AfterMarketApiTests,AfterMarketApiDisabledTests,AfterMarketOrdersTests test with explicit exit $LASTEXITCODE exited0:39tests/0failures/errors/skips (5new integrated,5boundary,2default-off/missing-service,27service). Exact log target/amo-financial-api-verified.log; fresh XML manifest target/amo-financial-api-verification.json. Initial compile failure and39/1fixture assertion failure retained below; no production handler or money assertion weakened.
- [x] User requested some deferred work while explicitly not ready for Quant/AI. This bounded acceptance unit completed; other products remain deferred, not new Quant/AI prerequisites. Five progress docs/backlog/design synchronized; canonical learning readiness remains pending. Production sources/runtime service/worker still not registered, AMO disabled. No runtime code, retained DB, provider/live AI/deployment or frontend changes; no frontend/MySQL/rendered/device acceptance claimed. Next unresolved AMO work is trusted source/session preparation/service wiring and real tick-unit acceptance before execution/recovery/UI. Documentation/manifest verification and git diff --check passed; no tracked src/main change or new focused prerequisite. Save/push unit on existing progress branch.


## 2026-12-02 HTTP integration expected-conflict assertion corrected

- [~] First executing suite exited1:39tests/1failure/0errors/skips. Four new HTTP financial cases passed; injected queue constraint failure correctly reached existing GlobalExceptionHandler.handleConflict as409, whereas fixture expected500. Corrected fixture to assert existing sanitized409message; no handler/service behavior changed, no rollback/balance assertions weakened. Original log target/amo-financial-api-final.log retained.
- [ ] Pending sequential same39test suite, target/amo-financial-api-verified.log with explicit native exit. Then verify rollback/no-init/retry recovery and exact XML, synchronize/save/push. Learning hold remains; no runtime data changed.


## 2026-12-02 HTTP integration fixture compile correction

- [~] Initial target/amo-financial-api.log command exited1 at test compilation: MockHttpServletResponse.getContentAsString(Charset) declares UnsupportedEncodingException. Added the checked exception declaration to the test JSON-ID helper; callers already propagate Exception. No runtime/financial code changed and no tests ran in this attempt.
- [ ] Pending same selected suite rerun with explicit native exit; target/amo-financial-api-final.log. Next inspect exact results, resolve any genuine failures and update docs/save/push. Learning hold remains.


## 2026-12-02 selected deferred AMO integration resumed

- [~] User explicitly says not ready for Quant/AI and asks to work on some deferred scope. Selected bounded AMO HTTP-to-real-accounting acceptance, not whole-backlog reprioritization or activation. Added5synthetic full MockMvc/security/real service cases: reserve/replay/conflict/cancel, foreign ownership, unavailable source/session no-init, injected insert rollback/recovery, concurrent HTTP submit/cancel exact-once money movements. Reuses existing synthetic test-only session/listing configuration; no production code/runtime flags/accounts changed.
- [ ] Pending .\mvnw.cmd -q -Dtest=AfterMarketFinancialApiTests,AfterMarketApiTests,AfterMarketApiDisabledTests,AfterMarketOrdersTests test; exit $LASTEXITCODE (target/amo-financial-api.log). Next inspect failures/fix, capture exact fresh evidence and synchronize checklists/save/push. Quant/AI stays held; no new prerequisite added.


## 2026-12-02 all three essential checks complete for reviewed scope

- [x] Backend .\mvnw.cmd -q -Dtest=com.example.investsmart.quant.*,AgentFoundationTests,AgentPortfolioApiTests,PortfolioAnalysisServiceTests,FreshSchemaTests,SecurityIntegrationTests,PaperTradingTests,PaperPolicyTests,WalletServiceTests,WalletConcurrencyTests,SettlementFundsTests,SettlementProcessingTests package exited0:22suites/187tests/0failures/errors/skips, boot JAR built. Sequential .\mvnw.cmd -q -Dtest=PortfolioReadToolTests test exited0:8tests/0failures/errors/skips. Each command explicitly exits $LASTEXITCODE. Logs/manifests target/prequant-foundation-backend.log,-backend-result.json and target/prequant-owned-tool.log,-result.json. Combined195selected backend tests, not a full release suite.
- [x] Frontend node --test src/api/*.test.mjs:63tests/0failures; npm.cmd run lint and npm.cmd run build each exited0. Evidence target/prequant-foundation-frontend.log and -frontend-result.json. Synthetic/test-profile execution only; retained accounts/data/runtime flags untouched. No provider/AI/network model calls or public deployment.
- [x] Two source/interface reviews completed in PRE_QUANT_AI_FOUNDATION_REVIEW.md: owned consented equity data, exact tool schema, bounded/stale/missing values, frontend cancellation/account reset; typed offline requests/costs/next-bar candidate policy and provenance restrictions. Existing data remains not research-ready. Proposed next isolated synthetic long-only ledger has explicit invariants and remains unimplemented. No whole-repository audit, full backtester, rendered/device/retained-DB acceptance or learner completion inferred.
- [x] All3focused prerequisites complete and completed Essential checks section removed per user rule. Five progress docs, Quant progress, roadmap review/change log and canonical gate synchronized. Node documentation/manifest verification passed (187+8backend,frontend exits,JAR existence,completed-section removal,learning gate/local links); git diff --check exited0. Next canonical learning resume gate, not AMO wiring or automatic Quant/AI implementation. Deferred products remain AFTER_QUANT_AI_BACKLOG.md. Save/push reviewed unit.


## 2026-12-02 foundation package passed; direct tool check pending

- [x] Selected backend package command exited0;22suites/187tests/0failures/errors/skips, including11offline Quant suites plus helper/schema/security/trading/wallet/settlement. Fresh boot JAR built; manifest target/prequant-foundation-backend-result.json, log target/prequant-foundation-backend.log. Frontend63tests/0failures, lint/build each0. No code changes or retained DB operations.
- [ ] Pending direct boundary command .\mvnw.cmd -q -Dtest=PortfolioReadToolTests test; exit $LASTEXITCODE (target/prequant-owned-tool.log), sequential after finished package. Then finalize review evidence and reduced checklist; no extra product scope.


## 2026-12-02 essential data/interface review recorded

- [x] PRE_QUANT_AI_FOUNDATION_REVIEW.md records reviewed existing helper ownership/consent/exact empty tool schema, stale/missing-value suppression, deterministic equity-only outputs, frontend cancellation/account reset and default-off/non-prod configuration. Quant review confirms immutable typed offline requests, explicit costs/candidate timing, retrieval-time limits and researchReady=false; no complete ledger/backtester or trusted real data claimed. Next proposed implementation is a separate synthetic long-only research ledger after resume, with explicit invariants; no implementation authorized by review alone.
- [x] Frontend node --test src/api/*.test.mjs, npm.cmd run lint and npm.cmd run build each exited0; log target/prequant-foundation-frontend.log and exits target/prequant-foundation-frontend-result.json. Exact test count pending extraction.
- [~] Backend selected package still running. Direct PortfolioReadToolTests identified during review and will run sequentially afterward (target/prequant-owned-tool.log). No concurrent Maven or runtime/private data changes. Next collect fresh XML/build evidence, finalize essential statuses/roadmap/checklists and save/push; learning hold preserved.


## 2026-12-02 essential foundation verification started

- [~] Resuming first reduced checklist item only; no AI/Quant feature expansion. Reviewed current test profile: isolated H2 random databases/blank broker token, existing opt-in local helper route and offline Quant sources. Existing retained accounts/source untouched.
- [ ] Pending backend .\mvnw.cmd -q -Dtest=com.example.investsmart.quant.*,AgentFoundationTests,AgentPortfolioApiTests,PortfolioAnalysisServiceTests,FreshSchemaTests,SecurityIntegrationTests,PaperTradingTests,PaperPolicyTests,WalletServiceTests,WalletConcurrencyTests,SettlementFundsTests,SettlementProcessingTests package; exit $LASTEXITCODE (target/prequant-foundation-backend.log). Pending frontend node --test src/api/*.test.mjs; npm.cmd run lint; npm.cmd run build with individual exits (target/prequant-foundation-frontend.log). Sequential Maven only; frontend independent.
- [ ] Next inspect exact results, fix meaningful failures, then complete the two source/interface reviews without activating features. Learning hold/resume gate preserved; canonical owner dependencies only.


## 2026-12-02 user-approved pre-Quant/AI scope reduction

- [x] User explicitly requested removing work that can follow Quant/AI. Moved all original product/report/release sections and their exact item statuses/evidence to AFTER_QUANT_AI_BACKLOG.md; nothing falsely completed or code deleted. BEFORE_QUANT_AI_CHECKLIST.md now has three essential checks only: current-foundation regression, owned/consented data and calculation boundaries, and next-feature inputs/interfaces. These checks remain not started for the new checkpoint.
- [x] Updated AGENTS.md section-removal rule to allow explicit deferral with history, synchronized overview/V3 sequence/development plan/inventory/explainer and AI roadmap prerequisite review/change log. Canonical resume dependency updated only in DEPLOYMENT_CHECKLIST.md: broad core-first prerequisite removed, learning readiness gate preserved. No live AI, AMO enablement, financial/schema/runtime change or learning completion. Prior100-200hour estimate described the now-deferred broad backlog and no longer estimates pre-Quant/AI work.
- [x] Documentation verification passed: Node compared the original checklist from git HEAD to the deferred backlog and confirmed every original item/status preserved, exactly3unchecked essentials/no false completions, learning hold and focused/backlog local links retained,12affected documents readable. git diff --check exited0. No code tests required/run for documentation-only priority changes. Save/push verified docs; next implementation slot is the three essential checks, not AMO wiring. After those checks, existing learning resume gate applies; do not automatically resume Quant/AI.


## 2026-12-02 default-off guarded AMO HTTP boundary verified

- [x] Added owned submit/list/inspect/cancel routes behind investsmart.paper.amo.api-enabled=true (absent/default off). No production AfterMarketOrders/source/worker registration. Missing service returns503. Existing authentication/active-session and CSRF chain retained; controller uses only session identity, action rate limits, strict parameter/JSON allowlists, exact decimal parsing, duplicate/trailing token rejection and bounded pagination/body. Pre-auth no-store filter also covers denied/disabled routes. Financial locking/accounting unchanged.
- [x] Sequential .\mvnw.cmd -q -Dtest=AfterMarketApiTests,AfterMarketApiDisabledTests,AfterMarketOrdersTests test with explicit exit $LASTEXITCODE exited0:34tests/0failures/errors/skips (5full security-filter MockMvc,2default-off/missing-service,27service). Evidence target/amo-api-tests-final.log and target/amo-api-verification.json. git diff --check passed. Initial33run/2fixture failures preserved below; corrected CSRF-header transport without loosening allowlist. HTTP financial service mocked in boundary tests; separate service regression proves ownership/accounting. No rendered/device/MySQL rerun or complete production-pipeline acceptance claimed.
- [x] User whole-section removal rule saved in AGENTS.md and BEFORE_QUANT_AI_CHECKLIST.md. Remove only fully complete sections with evidence, preserve history/Quant-AI hold. No section qualifies yet. Five progress documents synchronized.
- [~] API checklist remains partial: next production source-preparation/reviewed-session/default-off service wiring and real source-unit confirmation, followed by opening execution/recovery and UI. Missing trusted units remain unavailable; AMO still disabled. Quant/AI held; no retained DB/provider/authentication/deployment/owner action. Save/push this verified unit on existing progress branch, excluding preexisting node_modules.


## 2026-12-02 HTTP fixture correction before rerun

- [~] Initial command exited1:33tests/2failures/0errors/skips. Both failures were valid write fixtures using csrf() form parameter; strict API rejected extra _csrf selector. Updated fixtures to csrf().asHeader(), matching application header transport; production allowlist unchanged. Invalid-body tests must be rerun because form rejection previously masked their JSON paths. Added missing-service503 guard case in default-off context.
- [ ] Pending same sequential selected suite, target/amo-api-tests-final.log, explicit native exit. No pass claimed for API yet; service27and default-off1 passed initial run. Next inspect failures, synchronize/save/push. Quant/AI held.


## 2026-12-02 guarded HTTP tests prepared

- [~] Added five full security-filter MockMvc cases with synthetic sessions and mock financial service: anonymous/CSRF denials, exact principal/DTO delegation, selector/pagination/JSON coercion/duplicate/trailing-token rejection,404propagation, action limiter and suspended session. Separate context verifies default has neither route nor service. Service ownership/accounting remains tested separately.
- [ ] Pending sequential .\mvnw.cmd -q -Dtest=AfterMarketApiTests,AfterMarketApiDisabledTests,AfterMarketOrdersTests test; exit $LASTEXITCODE (target/amo-api-tests.log). Inspect exact fresh XML/exit; no protocol or rendered acceptance claimed before results. Next fix issues, missing-service503 test and progress docs/save/push. Quant/AI held.


## 2026-12-02 guarded AMO HTTP boundary written; verification pending

- [~] Added default-off investsmart.paper.amo.api-enabled controller for owned submit/list/inspect/cancel, existing active-session/CSRF controls, action rate limits, strict bounded JSON/parameter allowlists and pre-auth no-store filter. No production service/source/worker bean supplied; enabled boundary without service fails503. Existing financial service/locking unchanged.
- [x] Recorded user checklist rule in AGENTS.md and focused checklist: remove entire section only when all its items have completion evidence; preserve history/hold. No section currently qualifies. Rough chat planning estimate100-200active hours for remaining core, not a quota-derived promise; user allowance unavailable.
- [ ] API/security tests and selected service regression pending; exact command to follow after test implementation. Next inspect/fix tests and synchronize five progress docs/save/push; real unit/data/execution/recovery/UI still incomplete. Quant/AI held, no retained database/provider/deployment action.


## 2026-12-02 owned AMO reads verified

- [x] Internal AfterMarketOrders list/inspect return explicit Detail DTOs only for active authenticated owners; bounded pages and deterministic created_at/id ordering use existing owner index. Foreign/missing IDs both404; source unavailability does not block reads. No money writes/locks, provider calls or ledger initialization.
- [x] Sequential .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests test with explicit exit $LASTEXITCODE exited0:27tests/0failures/errors/skips. Evidence target/amo-owned-reads-native.log and target/amo-owned-reads-verification.json; git diff --check passed. Two new scenarios verify bounds/pagination/ownership, unchanged balance/journal, empty-account no-init, cancelled views and inactive/missing accounts. Earlier failed overlapping compile run and wrapper-exit ambiguity retained below. No MySQL rerun or HTTP/UI acceptance claimed for this read-only unit.
- [~] Guarded APIs remain partial: HTTP authentication/CSRF/rate-limit/DTO tests and default-off wiring are next; submit/cancel service already internal. Real source tick-unit confirmation, opening execution, worker recovery and UI remain unfinished. AMO disabled; Quant/AI learning hold preserved; no retained DB or real provider call. Five progress docs synchronized; save/push this unit excluding preexisting untracked node_modules.


## 2026-12-02 owned AMO reads written; verification pending

- [~] Internal owned Detail DTO, bounded list (limit1-100/offset0-10000, deterministic date/id ordering) and inspect added. Existing active account required; foreign/missing IDs return404. No source calls, accounting initialization, runtime bean or HTTP route. Two integration tests cover ownership, bounds, unchanged money/journal, cancellation and denied accounts.
- [ ] Verification pending: .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests test > target/amo-owned-reads-final.log 2>&1. Earlier amo-owned-reads.log was started before edits after unavailable Python; not evidence for new code. Next inspect result, synchronize checklist and save/push. Real tick-unit mapping remains unconfirmed after official instruments/search review; default unavailable retained. Guarded HTTP boundary, execution/recovery/UI follow. Quant/AI held; no owner dependency added.


- [~] Initial pre-edit test run exited1 (25tests,2NoClassDefFound errors) after overlapping recompilation removed a nested cache class. This was a verification orchestration error, not accepted evidence. The edited-source run is still pending; run sequentially if any interference remains. Logs retained.

- [~] Edited run produced fresh XML:27tests/0failures/errors/skips, but PowerShell wrapper reported1 on native warning output. Positive explicit native exit pending; rerun sequentially using exit $LASTEXITCODE, log target/amo-owned-reads-native.log. No overall green command claimed yet.

## 2026-12-02 quantity/price rules and frozen contracts verified

- [x] Corrected local command exited0:58tests (5rules,12cache,25service,6queue schema,7shipping,3ledger),0failures/errors/skips, target/amo-contract-rules-local-corrected.log and target/amo-contract-local-verification.json. Separate enabled V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketQueueMySqlTests,AfterMarketServiceMySqlTests test exited0:5tests/0failures/errors/skips, target/amo-contract-rules-mysql.log and target/amo-contract-mysql-verification.json. Owned container inventory empty. Initial combined63run exited1 only for H2 syntax; preserved, not represented as green.
- [x] New BrokerOrderRules rejects quantity steps/caps and off-grid prices exactly before ledger initialization; no rounding. Supported ticks must fit cent precision. Server-only explicit PAISE/RUPEES policies produce fact-bound terms; UNVERIFIED default fails503 even with prepared classification. Eligibility checked independently and contract source versions must agree. Exact original retries and refunds remain safe when fresh contract data unavailable.
- [x] New atomic MySQL migration20261202_amo_contract_terms.sql plus matching baselines preserve old unknown terms asNULL. New queued orders freeze contract version/unit/tick/quantity bounds in financial transaction. CHECK permits all-null legacy or complete valid terms, rejecting partial/malformed snapshots. Managed checksums/replay/restart/restore and service accounting verified on MySQL. H2 fixture applies equivalent exact source clauses because it lacks MySQL multi-clause ALTER; production SQL unchanged.
- [~] Real broker unit mapping NOT confirmed from primary reference; official search page describes tick_size but reviewed text did not establish its currency unit. Synthetic mappings verify implementation only, and no real-data unit configuration/default enabled. This is a technical acceptance gap, not immediate owner work. Next resolve source unit acceptance and continue guarded owned APIs/default-off runtime flow; opening execution/worker/UI remain incomplete. No retained DB migration, live source/test.http calls or Quant/AI implementation. Update focused checklist as partial for real units, save/push exact source.


## 2026-12-02 contract local corrected suite verified

- [x] .\mvnw.cmd -q -Dtest=BrokerOrderRulesTests,BrokerAfterMarketListingsTests,AfterMarketOrdersTests,AfterMarketQueueSchemaTests,FreshSchemaTests,MigrationLedgerTests test exited0:58tests/0failures/errors/skips (5rules,12cache,25service,6queue schema,7shipping,3ledger). Log target/amo-contract-rules-local-corrected.log; manifest target/amo-contract-local-verification.json. H2 fixture now applies equivalent source clauses without changing actual atomic MySQL migration.
- [ ] Separate positive-exit MySQL verification pending: V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketQueueMySqlTests,AfterMarketServiceMySqlTests test (target/amo-contract-rules-mysql.log). Earlier combined63command had only H2 syntax error and no MySQL errors, but is not accepted as a green combined command. Next capture fresh enabled XML/cleanup, sync checklist partial real-unit gap and save/push.


## 2026-12-02 MySQL contract checks pass; H2 syntax fixture corrected

- [~] Combined final command exited1:63tests,0failures,1error in H2 contract-upgrade fixture. H2 does not accept MySQL's multi-clause ALTER; actual5enabled MySQL upgrade/baseline/service cases passed and constraints remained intact. Initial log target/amo-contract-rules-final.log retained; no overall green63test claim.
- [~] Test-only compatibility translation now executes the exact six ADD clauses read from unchanged production migration separately on H2. Production keeps one atomic MySQL ALTER. Constraint source/columns unchanged; test checks count, unknown old rows and partial/invalid terms. New rules/default unknown-unit safeguards are unchanged.
- [ ] Rerun .\mvnw.cmd -q -Dtest=BrokerOrderRulesTests,BrokerAfterMarketListingsTests,AfterMarketOrdersTests,AfterMarketQueueSchemaTests,FreshSchemaTests,MigrationLedgerTests test (target/amo-contract-rules-local-corrected.log). Then capture separate local/MySQL XML evidence, update focused checklist truthfully (real unit mapping still unverified) and save/push. Quant/AI held; no owner action or retained DB operation.


## 2026-12-02 contract initial checks passed; final verification starting

- [x] Initial local contract command exited0 before final consistency/source-recheck edits. No failure accepted/hidden; final edited source still needs verification.
- [~] Added explicit regression that prepared classification cannot authorize UNVERIFIED price units, exact persisted contract-version/bounds assertions in financial integration, and actual MySQL partial-contract rejection check. This tests configured synthetic mappings only, not provider unit confirmation.
- [ ] Final V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=BrokerOrderRulesTests,BrokerAfterMarketListingsTests,AfterMarketOrdersTests,AfterMarketQueueSchemaTests,AfterMarketQueueMySqlTests,AfterMarketServiceMySqlTests,FreshSchemaTests,MigrationLedgerTests test (target/amo-contract-rules-final.log). Verify exact XML, real forward migration and synthetic cleanup; keep quantity/price checklist partial for real-unit mapping. Quant/AI held; no retained DB or source credential call.


## 2026-12-02 frozen contract consistency and independent eligibility review

- [~] Added all-null legacy versus complete-known contract CHECK to forward migration/both baselines; rejects partial fields and invalid bounds without inventing old terms. Added H2 forward-upgrade/preservation/invalid-state case. Service independently rechecks eligibility and requires contract's source version to agree before money mutation; corrupt/missing contract receipt errors sanitized to unavailable.
- [ ] Initial local94515run predates these final edits; inspect rather than infer success. Final source needs rerun including schema tests and enabled managed MySQL. No retained DB migration or runtime activation; unverified provider tick units remain a technical acceptance gap, not guessed or delegated as an immediate owner task.


## 2026-12-02 contract quantity and price enforcement written

- [~] Added BrokerOrderRules with exact BigDecimal tick alignment (no rounding), quantity step/freeze/application caps and fact-bound immutable terms. Price unit comes only from trusted server constructor; default UNVERIFIED fails503. Default eligibility adapter cannot authorize orders on classification alone. Broker adapter reuses durable receipt; internal service freezes contract version/unit/tick/quantity bounds before reservation in same transaction.
- [~] New nullable forward20261202_amo_contract_terms.sql and matching baselines preserve all old unknown terms. Updated synthetic fixtures with explicit synthetic unit policies, pure rule cases and pre-ledger rejection/frozen tick assertions; managed MySQL migration parity/recovery now includes contract columns/checksum. Real source unit mapping remains unverified: official Upstox search page describes tick_size but did not establish its currency unit; third-party claims not used as authority. No runtime activation or real provider/retained DB/test.http action.
- [ ] Pending local .\mvnw.cmd -q -Dtest=BrokerOrderRulesTests,BrokerAfterMarketListingsTests,AfterMarketOrdersTests,AfterMarketQueueSchemaTests,FreshSchemaTests,MigrationLedgerTests test (target/amo-contract-rules-local.log), then enabled managed MySQL/service recovery. Next inspect/fix, schema consistency checks and unit-mapping acceptance boundary, then checklist sync. Quantity/price item remains partial until real-unit verification. Quant/AI held; no immediate owner action.


## 2026-12-02 durable evidence storage and internal enforcement verified

- [x] V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=BrokerListingObservationRepositoryTests,BrokerListingObservationMySqlTests,BrokerListingObservationTests,BrokerAfterMarketListingsTests,AfterMarketOrdersTests,FreshSchemaTests,MigrationLedgerTests test exited0:58tests/0failures/errors/skips (6H2store,3enabled MySQL,4observation,11cache,24service,7shipping schema,3ledger). Log target/amo-durable-receipt-final.log; fresh manifest target/amo-durable-receipt-verification.json. Owned synthetic container inventory empty. Earlier31case store verification and initial4H2fixture lifetime errors preserved.
- [x] Added managed20261202_amo_listing_observations.sql and exact fresh/runtime baselines; no old migration/financial rows rewritten. Unregistered repository inserts immutable fact-bound versions, retries duplicates after rollback, reconstructs/checksums reads, rejects tampered facts and writes inside financial transactions. Canonical raw tick text prevents numeric truncation without guessing units.
- [x] Cache now requires durable repository, commits observation before publication, checks stored receipt during local eligibility read outside cache mutex, and evicts missing/conflicting evidence. Source writes/remote fetches remain outside user money transactions; local PK reads are allowed within final financial revalidation. Tests cover write failure, missing/corrupted receipts, cold cache/history preservation, fresh-only permission, original replay and exact refund. Actual MySQL source-cache receipts survive restart/restore; retained synthetic money/reports unchanged. No receipt automatically authorizes old queue rows or extends freshness.
- [~] This verifies internal persistence/enforcement, not public/runtime AMO acceptance. No runtime bean/endpoint/worker/UI enabled, no real provider/retained DB/test.http action. Next verified contract quantity/price rules, then owned APIs, opening-session execution and final feature checks. Production pooled/whole-app candidate acceptance remains separate. Quant/AI held; no immediate owner action. Synchronize focused checklist/overview/design and save/push exact source.


## 2026-12-02 durable receipt enforcement wired internally

- [~] Broker cache now requires an observation repository, stores before publishing, and verifies durable receipt on eligible local reads. Database reads happen outside cache mutex; no provider call is introduced under money locks. Missing/conflicting/corrupt receipts evict cached eligibility; write failures publish nothing. Cached fast path also checks receipt. No unsafe no-op/default store constructor retained.
- [~] Added3cache failure/receipt cases; expanded actual financial service integration with durable/cold-cache record lookup and corrupted-receipt rejection without extra reserve, preserving replay and cash return. Synthetic fixture cleans only its own instrument receipts. Managed MySQL scenario now prepares actual cache evidence and verifies its receipt after restart/restore. No production data or routes activated.
- [ ] Pending V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=BrokerListingObservationRepositoryTests,BrokerListingObservationMySqlTests,BrokerListingObservationTests,BrokerAfterMarketListingsTests,AfterMarketOrdersTests,FreshSchemaTests,MigrationLedgerTests test (target/amo-durable-receipt-final.log). Next exact XML/cleanup and fixes, then focused checklist/overview/handoff sync and GitHub save. Quant/AI held, no owner action needed.


## 2026-12-02 immutable repository and MySQL recovery verified

- [x] Enabled combined .\mvnw.cmd -q -Dtest=BrokerListingObservationRepositoryTests,BrokerListingObservationMySqlTests,BrokerListingObservationTests,BrokerAfterMarketListingsTests,FreshSchemaTests,MigrationLedgerTests test exited0:31tests/0failures/errors/skips (6H2repository,3enabled MySQL,4observation,8cache,7shipping schema,3ledger). Log target/amo-observation-store-final.log; exact XML target/amo-observation-store-verification.json. Owned synthetic container inventory empty. Prior4H2fixture errors retained; corrected pool lifetime without weakening constraints.
- [x] New managed schema/fresh/runtime baselines, canonical raw tick text, insert-only replay, concurrent duplicates and checksum-verified reconstruction pass. MySQL populated upgrade/replay/restart/dumprestore preserves evidence decisions plus existing financial/report data; both shipping baselines independently store/reload same contract. No retained database operated on.
- [~] Repository not yet connected to cache/preparation; durable checklist item remains partial. Next require store-before-cache-publication, verify persisted receipt during local eligibility check, test failed/missing/corrupt storage and exact money effects, then docs/push. No production bean/worker/endpoint, source credential or test.http actions; Quant/AI held. No owner action.


## 2026-12-02 observation fixture corrected and MySQL recovery written

- [~] Initial local command exited1 with4repository errors: H2 CHECK retained its closed DDL connection from DriverManagerDataSource. Test fixture now uses small Hikari pool preserving connection lifetime/concurrent transactions; all constraints retained. No production behavior changed by fixture fix. Initial log target/amo-observation-store-tests.log retained.
- [~] Added3opt-in disposable MySQL cases: populated managed upgrade, concurrent idempotent writes/replay, restart/dumprestore with exact evidence decision and retained money/report equality, plus both shipping baselines. No operator URL accepted. Repository/cache wiring still pending.
- [ ] Final combined V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=BrokerListingObservationRepositoryTests,BrokerListingObservationMySqlTests,BrokerListingObservationTests,BrokerAfterMarketListingsTests,FreshSchemaTests,MigrationLedgerTests test (target/amo-observation-store-final.log). Inspect exact exit/XML and synthetic cleanup; no completion accepted yet. Quant/AI held, no production activation/retained DB migration or test.http traffic.


## 2026-12-02 immutable observation repository written

- [~] Added unregistered BrokerListingObservationRepository and managed20261202_amo_listing_observations.sql with exact fresh/runtime baseline copy. Public market facts only; no account/queue rows changed. Insert-only idempotency by fact-bound version, duplicate recovery after transaction rollback, read-time reconstruction/checksum verification and financial-transaction write guard. Raw tick stored as canonical numeric text without guessed units or decimal truncation.
- [~] Six H2 tests written: roundtrip/replay, tamper detection/refusal to overwrite, concurrent duplicates, financial transaction rejection, no-write missing read, replay/baseline parity and retained synthetic money. Repository is not yet wired into source preparation or reservation, and actual MySQL/restart/restore acceptance remains pending.
- [ ] Pending .\mvnw.cmd -q -Dtest=BrokerListingObservationRepositoryTests,BrokerListingObservationTests,BrokerAfterMarketListingsTests,FreshSchemaTests,MigrationLedgerTests test (target/amo-observation-store-tests.log). Next inspect/fix, actual managed MySQL recovery proof, then cache/storage/queue wiring. Keep BEFORE_QUANT_AI_CHECKLIST durable item partial until end-to-end proof. Quant/AI held; no real provider, retained DB migration or test.http action, no owner action.


## 2026-12-02 maintained pre-Quant/AI checklist and observation contract verified

- [x] Created BEFORE_QUANT_AI_CHECKLIST.md as focused plain-language remaining-core list, linked from V3 checklist/overview/Quant progress. AGENTS.md requires future milestone updates alongside the existing progress documents. Link targets present and git diff --check passed; owner actions stay exclusively in deployment checklist and learning hold unchanged.
- [x] .\mvnw.cmd -q -Dtest=BrokerListingObservationTests,BrokerAfterMarketListingsTests,AfterMarketOrdersTests,UpstoxEquityClassificationTests test exited0:41tests/0failures/errors/skips (4observation,8cache,23service,6parser). Log target/amo-observation-final-tests.log; exact XML target/amo-observation-final-verification.json. Earlier contract run passed but final edits accepted only by this final run.
- [x] BrokerListingObservation retains immutable classification/contract facts, source hashes/times and suspension result, reconstructing decision/version through one cache factory. Version binds all retained facts, not only raw source-hash labels; whole-second rounding down cannot extend source freshness. Source tick parser/contract reject extreme negative scales before canonical string expansion; regression1e999999999 passes. Raw tick units unchanged. No financial rows, ownership/security requirements or runtime activation changed.
- [~] Durable DB storage is NOT implemented by this contract and remains unchecked in the new checklist. Next add managed immutable source-observation storage/idempotent repository and full migration/baseline/recovery proof before wiring it into preparation/reservation. Then order rules, guarded APIs and opening execution. No immediate owner action or real credential/provider/test.http call; Quant/AI held. Save/push exact staged source and docs.


## 2026-12-02 observation canonicalization bounds reviewed

- [~] Restricted retained classification strings to bounded code tokens and numeric scale/precision before canonical string hashing. Hardened source tick parser against huge negative-scale exponent values (for example1e999999999) that must not reach toPlainString expansion; added parser regression. No unit conversion or financial values invented.
- [ ] Final command after current91756completes: .\mvnw.cmd -q -Dtest=BrokerListingObservationTests,BrokerAfterMarketListingsTests,AfterMarketOrdersTests,UpstoxEquityClassificationTests test; target/amo-observation-final-tests.log. Current run cannot establish completion of these final edits. Next exact XML/QA/checklist sync and save. Durable storage remains unchecked.


## 2026-12-02 observation fact-binding hardened during review

- [~] Version material now binds every retained classification/contract fact and suspension decision as well as source hashes/times. This prevents a changed stored fact from retaining an unchanged version merely because the raw source hash label stayed the same. Internal algorithm label v2; existing queue records untouched. Added changed-suspension/classification assertions to existing contract case.
- [ ] Current91756run may predate this final source edit; final selected run required after inspecting its result. No durable-storage acceptance or activation claimed. Checklist creation remains verified by link/whitespace review; update exact implementation evidence when final tests finish.


## 2026-12-02 immutable listing observation contract written

- [x] Before-Quant/AI checklist link targets present and git diff --check passed. New AGENTS maintenance rule keeps this file updated with core milestones. No AI/Quant feature changed.
- [~] Added BrokerListingObservation to retain immutable classification/contract facts, both source hashes/times and suspension result, reproducing decision/version for future durable storage. Cache now uses this single factory instead of duplicating decision/version rules. Observations round down to whole seconds to match financial schema without extending freshness; raw tick units unchanged. Four deterministic cases added.
- [ ] Pending .\mvnw.cmd -q -Dtest=BrokerListingObservationTests,BrokerAfterMarketListingsTests,AfterMarketOrdersTests test (target/amo-observation-contract-tests.log). Actual database storage/wiring still unfinished; do not mark durable checklist item done. Next inspect/fix and sync/save checklist plus verified contract, then persistent repository/migration. No retained DB, real provider, test.http or activation; no owner action. Quant/AI held.


## 2026-12-02 dedicated before-Quant/AI checklist created

- [x] Created BEFORE_QUANT_AI_CHECKLIST.md with tested internal AMO foundations, current durable-evidence task, remaining eight core areas and combined core checks. Links added in V3 checklist/overview/Quant progress. AGENTS.md now requires future milestone synchronization of this focused checklist. Quant/AI implementation and learner statuses unchanged; owner dependencies remain exclusively in deployment checklist.
- [ ] Documentation QA/link and whitespace review pending; no code tests needed for the checklist-only unit. Next continue the first unfinished core unit: durable source-evidence record contract/storage, with tests and truthful partial acceptance before runtime wiring. No new owner action or production activation.


## 2026-12-02 source cache and internal reservation integration verified

- [x] .\mvnw.cmd -q -Dtest=BrokerAfterMarketListingsTests,AfterMarketOrdersTests,AfterMarketListingEligibilityTests,UpstoxSuspendedInstrumentTests,UpstoxEquityClassificationTests test exited0:48tests/0failures/errors/skips (8cache,23service,5eligibility policy,6suspension,6classification). Log target/amo-source-cache-integration-tests.log; fresh manifest target/amo-source-cache-integration-verification.json. Earlier pure cache command passed separately; current integrated source is covered by this48case run.
- [x] Unregistered broker cache combines exact classification and complete suspension evidence with5minute server observation freshness, limited by older source; version binds identities/hashes/times. At most256LRU entries; nonwaiting striped/global preparation prevents unbounded waiters. current() is local-only and never refreshes. Absent/stale/failed evidence unavailable, known suspended/special/non-unit-lot classes denied. Source freshness is observation age, not an assertion of exchange publication time.
- [x] Actual internal service integration verifies no ledger initialization without prepared evidence; provider calls outside financial transactions; exact combined version stored with reservation;300second expiry blocks new money reservation; original request replay stable; reviewed-close expiry returns cash once without new provider reads. No schema change or retained DB access for this unit, no test.http or actual credential/provider call.
- [~] No runtime registration/AMO route/worker/UI or real data installed. Cache is ephemeral; durable immutable evidence retention, order-specific tick/quantity rules and guarded runtime APIs are still required before activation. Next persist auditable source observations safely, then bounded owned read/submit/cancel flow and opening execution. Quant/AI hold unchanged, no immediate owner action. Save/push reviewed source; full project objectives remain incomplete.


## 2026-12-02 source cache actual-money integration written

- [x] Initial cache/policy/parser command exited0, all selected suites pass; exact final counts to capture below after integration run. Eight cache cases include bounded concurrency and no remote read from current().
- [~] Added actual internal submission integration through BrokerAfterMarketListings: no evidence/no ledger init, prepare verifies no financial transaction during provider calls, exact combined version saved, expiry at300seconds blocks another reservation, original replay unchanged and reviewed-close expiry restores cash once without more provider calls. Test-only resolver delegate resets each case. Version material uses generic broker source label to avoid falsely naming a future alternate provider Upstox.
- [ ] Pending .\mvnw.cmd -q -Dtest=BrokerAfterMarketListingsTests,AfterMarketOrdersTests,AfterMarketListingEligibilityTests,UpstoxSuspendedInstrumentTests,UpstoxEquityClassificationTests test (target/amo-source-cache-integration-tests.log). Next inspect/fix, capture exact XML, update plain docs and save/push. No production registration, real provider call, DB migration, test.http or owner action; Quant/AI held.


## 2026-12-02 classification/suspension cache bridge written

- [~] Added unregistered BrokerAfterMarketListings: preparation outside financial transactions, nonwaiting striped/global refresh locks,256entry LRU,5minute observation lifetime bounded by older suspension source, local-only current reads. Positive listing evidence requires exact identity plus NORMAL EQ/unit-lot classification and exclusion from a complete fresh suspension snapshot. Combined source hashes/times bind saved version; failures never use expired evidence. Known excluded categories/suspensions remain denied, not unavailable guesses.
- [~] Eight deterministic tests cover local-only reads, age/expiry, shared-source age, denial, failed refresh, missing/conflicting identity, eviction, transaction guard and concurrent preparation. This is listing evidence only: tick/quantity rules, immutable audit retention, real data acceptance and runtime API/worker/UI remain incomplete. No source calls using actual credentials, financial DB changes, test.http requests or AMO activation.
- [ ] Pending .\mvnw.cmd -q -Dtest=BrokerAfterMarketListingsTests,AfterMarketListingEligibilityTests,UpstoxSuspendedInstrumentTests,UpstoxEquityClassificationTests test (target/amo-source-cache-tests.log). Next inspect/fix, wire into actual internal submission integration test, sync checklist/docs and push verified source. Quant/AI hold unchanged; no owner action currently needed.


## 2026-12-02 suspended-instrument reader verified

- [x] .\mvnw.cmd -q -Dtest=UpstoxSuspendedInstrumentTests,BoundedMarketResponseTests,UpstoxEquityClassificationTests,UpstoxEquityClassificationHttpTests,UpstoxMarketDataProviderTests test exited0:45tests/0failures/errors/skips (6suspension,4deadline,6classification parser,5classification HTTP,24legacy provider). Log target/amo-suspension-reader-tests.log; fresh XML target/amo-suspension-reader-verification.json. New HTTP cases only owned loopback; no real credentials/source installed.
- [x] Optional suspension SPI defaults unavailable including demo. Public-file transport has no broker Authorization header, uses bounded deadline/body, and sanitizes failure. Strict gzip/full-array parsing checks2MiB compressed/16MiB expanded/20000rows, duplicate fields/keys, invalid/truncated input; immutable full-source hash/set published only after complete validation. An empty successful snapshot is not an unknown source, nor independent proof of trade eligibility.
- [~] GitHub retry uploaded88d9b02 successfully. Current reader remains uncalled by any runtime AMO feature; no DB migration/test.http or owner action. Next combine observed classification and suspension snapshots with bounded freshness/cache outside money transactions, then guarded APIs and contract-rule/provenance work. Tick conversion, order rules, worker/UI and release acceptance remain unfinished; Quant/AI hold unchanged. Save/push verified unit. Native goal reported usageLimited; do not promise autonomous quota-reset continuation.


## 2026-12-02 suspended-instrument reader written

- [x] Retried pending GitHub upload;88d9b02 successfully pushed to existing progress branch. Current worktree previously clean except preserved untracked node_modules. Goal service reports usageLimited; this explicit user continuation is ordinary available work, not a promise of autonomous wakeups or a quota reset.
- [~] Added optional suspended-instrument source SPI (demo empty), fixed public Upstox gzip endpoint with no Authorization header, existing bounded HTTP transport. Strict full-array decoder limits compressed2MiB/expanded16MiB/20000rows, rejects duplicates/malformed/truncated input and hashes the complete decoded source. No partial exclusion set published. Six deterministic/loopback cases written; no real source data installed or runtime AMO pipeline enabled.
- [ ] Pending .\mvnw.cmd -q -Dtest=UpstoxSuspendedInstrumentTests,BoundedMarketResponseTests,UpstoxEquityClassificationTests,UpstoxEquityClassificationHttpTests,UpstoxMarketDataProviderTests test (target/amo-suspension-reader-tests.log). Next inspect/fix, then fresh source-cache bridge outside money transactions. Quant/AI held; no retained DB or test.http requests; no immediate owner action.


## 2026-11-30 broker classification and bounded response verified

- [x] .\mvnw.cmd -q -Dtest=BoundedMarketResponseTests,UpstoxEquityClassificationTests,UpstoxEquityClassificationHttpTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests,MarketDataServiceHeatmapTests test exited0:47tests/0failures/errors/skips (4deadline,6parser,5loopback HTTP,24legacy provider,7history cache,1heatmap). Log target/amo-broker-classification-final.log; exact XML target/amo-broker-classification-verification.json. Final latch-only fixture rerun .\mvnw.cmd -q -Dtest=BoundedMarketResponseTests test exited0:4tests/0failures/errors/skips, log/manifest target/amo-body-deadline-latch-tests.log and target/amo-body-deadline-latch-verification.json. Not one51test command. Initial String-handler compile failure retained and fixed by generic private transport helper.
- [x] Optional classification SPI defaults unavailable including demo. Upstox reads one exact ISIN search with128KiB/10second body guard, strict success/single-page/30rows, duplicate fields/matches rejected, exchange/key/ISIN and explicit type/contract magnitudes checked. Raw tick units unchanged; selected JSON content hash retained. No public DTO/search behavior change; provider/history/heatmap regressions pass. Body guard completes only after bounded response and cancels overflow/stall; existing String transport retains behavior.
- [~] Classification is not suspension status, broker order eligibility or permission to execute. No application call using real credentials, calendar/source installation, AMO bean/route/worker, database or test.http action. New network tests own loopback fixtures only. Browsed official public documentation and suspended-link target; browser reader could not decode public application/gzip, no file installed. Exact source URL confirmed from official Instruments page.
- [ ] Next source-backed availability/cache bridge: fetch/strictly decode bounded suspended-instrument snapshot without broker auth header, combine positive exact classification plus fresh availability outside money transactions, local-only snapshot reads under user lock, then guarded owned APIs. Tick/quantity rules, immutable audit retention and full runtime/worker/UI acceptance remain unfinished. Quant/AI held; no immediate owner action. Save/push verified unit; native goal remains active.


## 2026-11-30 broker classification and market regressions pass

- [x] Final classification command exited0; exact XML manifest target/amo-broker-classification-verification.json captures parser/HTTP/deadline and legacy provider/history/heatmap counts. Source classification and production deadline helper verified; all failures/errors/skips0. No real provider request: all new HTTP cases use owned loopback server with synthetic token/fixtures.
- [ ] Rerun final latch-only test correction: .\mvnw.cmd -q -Dtest=BoundedMarketResponseTests test (target/amo-body-deadline-latch-tests.log). Then synchronize/check/push source before availability/cache integration. No raw tick conversion, suspension inference or runtime AMO activation. Quant/AI held.


## 2026-11-30 deterministic deadline assertion checkpoint

- [~] Replaced deadline test spin/yield with explicit subscription-cancellation latch, avoiding a completion/cancellation scheduling race in the test assertion. Production unchanged. Final classification command36511 still running; its compiled test may predate this final fixture-only edit.
- [ ] Inspect live handle rather than restarting. Once complete, rerun BoundedMarketResponseTests on final fixture source if needed and capture exact results. Remaining source-backed availability/cache and guarded API work remains pending. Quant/AI held; generic user continue preserves scope and learning hold.


## 2026-11-30 classification body deadline written

- [x] Corrected classification/legacy market-data command exited0; exact XML counts to capture with final run. First compile correction retained. Provider classification remains read-only/unwired, raw tick units not interpreted and suspension/actual order eligibility not established.
- [~] Replaced manual InputStream response read with BoundedMarketResponse subscriber: bounded bytes, backpressure/cancel on overflow and explicit total body deadline; no response is published before body completion. Existing private sendTracked stays generic and legacy String paths unchanged. Four direct/loopback tests include stalled-body cancellation. New HTTP call still not invoked by app/AMO runtime.
- [ ] Final .\mvnw.cmd -q -Dtest=BoundedMarketResponseTests,UpstoxEquityClassificationTests,UpstoxEquityClassificationHttpTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests,MarketDataServiceHeatmapTests test (target/amo-broker-classification-final.log). Next inspect/fix deadline behavior and exact XML, then save source and build availability/cache adapter. Quant/AI held; no real provider/DB/test.http actions.


## 2026-11-30 classification transport compile correction

- [~] Initial command exited1 at compilation: existing private sendTracked helper accepted String body handlers only. Generalized that private method to<T> while retaining existing String overload, transport and telemetry behavior, enabling capped InputStream classification reads. No tests accepted from failed compile.
- [ ] Corrected command uses actual existing service regression classes: .\mvnw.cmd -q -Dtest=UpstoxEquityClassificationTests,UpstoxEquityClassificationHttpTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests,MarketDataServiceHeatmapTests test; target/amo-broker-classification-corrected.log. Initial source/log preserved. Quant/AI held, no live requests or runtime AMO activated. Next inspect compile and exact XML, then source-cache/availability bridge.


## 2026-11-30 bounded broker classification lookup written

- [~] Added optional MarketDataProvider/Service classifyEquity SPI, default empty including demo. Upstox implementation uses one exact server ISIN search, bounded128KiB HTTP body, strict success/single-page/30rows, duplicate-key and duplicate-match rejection, exact exchange/key/ISIN, explicit security classification and contract magnitudes. Canonical selected-record SHA256 retained; raw tick size kept in provider units, no guessed conversion. No changes to existing search response DTOs or legacy search behavior.
- [~] Six parser and five loopback HTTP cases written for identity, ambiguity, sizes/strict JSON, missing auth/no request, sanitized failures/cooldown and unavailable demo. Official Upstox search/security/instrument contracts reviewed. This is classification only: suspension/live availability and order-specific tick/risk checks are not certified; no AMO eligibility adapter or runtime activation inferred.
- [ ] Pending .\mvnw.cmd -q -Dtest=UpstoxEquityClassificationTests,UpstoxEquityClassificationHttpTests,UpstoxMarketDataProviderTests,MarketDataServiceTests test (target/amo-broker-classification-tests.log). Inspect compile/results, then bounded source/cache/availability integration before owned APIs. No real provider, broker-order, test.http or retained DB calls. Quant/AI held; prior goal turn progress pushed c4a5f44 and09db2cc. No new owner action.


## 2026-11-30 listing eligibility guard and provenance migration verified

- [x] Separate enabled V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketQueueMySqlTests,AfterMarketServiceMySqlTests test exited0:5tests/0failures/errors/skips (3managed upgrade/baseline,2pooled service restart/restore). Log target/amo-listing-eligibility-mysql.log; fresh XML target/amo-listing-mysql-verification.json. Synthetic container inventory empty after cleanup. Previous local42tests passed separately; not one47test command.
- [x] New submissions require injected local fresh identity-bound cash-equity eligibility before accounting; accepted version stored in queue. Missing/stale/conflicting evidence503 and excluded class/availability400 cannot initialize or reserve. Original replay precedes fresh eligibility and cancellation/expiry return funds independently. Five pure policy,22service,5queue schema,7shipping and3ledger local tests pass. These prove enforcement using explicit synthetic adapters, not live listing eligibility/source authenticity.
- [x] Forward20261130_amo_listing_eligibility.sql adds nullable provenance only; real populated managed upgrade preserves every old field, leaves old versionNULL, matches both shipping baselines, records3managed checksums, skips replay and survives restart/restore with financial/report equality. Original migrations unchanged; no retained database modified.
- [~] No live/source-backed eligibility adapter, installed calendar, application bean/endpoint/worker/UI or provider/test.http request enabled. Next trusted eligibility snapshot/provider adapter and guarded owned read/submit/cancel APIs; don't infer authority from search prefixes or hash shape, don't fill old unknown-provenance rows. Quant/AI remain held; no immediate owner action. Save/push exact reviewed source. Native goal remains active; full project not complete.


## 2026-11-30 listing eligibility local checks verified

- [x] .\mvnw.cmd -q -Dtest=AfterMarketListingEligibilityTests,AfterMarketOrdersTests,AfterMarketQueueSchemaTests,FreshSchemaTests,MigrationLedgerTests test exited0:42tests/0failures/errors/skips (5policy,22service,5queue schema,7shipping schema,3ledger). Log target/amo-listing-eligibility-local.log; fresh manifest target/amo-listing-local-verification.json. Rejected eligibility cannot initialize/reserve; saved version and original retry/cancel remain safe. H2 forward migration preserves original queue fields with new versionNULL.
- [ ] Pending V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketQueueMySqlTests,AfterMarketServiceMySqlTests test (target/amo-listing-eligibility-mysql.log). Verify real MySQL nullable upgrade on populated old queue, all3managed checksums/replay, both baselines, Hikari restart/restore and cleanup before accepting milestone. No retained DB or provider/test.http calls. Quant/AI held; no runtime AMO bean enabled. Next inspect/fix and sync/push exact source.


## 2026-11-30 AMO listing eligibility enforcement written

- [~] Added required constructor-injected local AfterMarketListingEligibility contract. New submissions require exact exchange/key, EQ cash classification, available flag, bounded observed/expiry interval and version shape before accounting initializes/reserves; missing/stale/conflicting data503, known unsupported product400. No default allow bean/provider adapter registered. Exact retries precede fresh eligibility; cancellation/expiry still return funds independently. Source trust must come from a trusted adapter, not digest shape.
- [~] New forward nullable eligibility_version provenance migration and both shipping baselines; old queue rows remain NULL without fabricated history. Updated managed MySQL upgrade/checksum/replay/restore to include existing-row preservation. Original migrations unchanged. Synthetic fixture adapters explicit only in tests. Five policy cases, three new service cases and forward-schema preservation added.
- [ ] Pending local .\mvnw.cmd -q -Dtest=AfterMarketListingEligibilityTests,AfterMarketOrdersTests,AfterMarketQueueSchemaTests,FreshSchemaTests,MigrationLedgerTests test (target/amo-listing-eligibility-local.log), then enabled MySQL migration/pooled service tests. No retained DB migration, provider/test.http request or runtime feature activation. Quant/AI held; no new owner action. Next inspect/fix evidence, sync documentation and save exact verified source.


## 2026-11-30 pinned session file loading verified

- [x] .\mvnw.cmd -q -Dtest=ReviewedEquitySessionFilesTests,ReviewedEquitySessionScheduleTests test exited0:15tests/0failures/errors/skips (7file,8schedule). Log target/amo-reviewed-files-tests.log; exact XML target/amo-reviewed-files-verification.json.
- [x] Unregistered local loader requires explicit trusted-server review plus exact pinned version and validates all descriptors/files before publishing immutable snapshot. At most2distinct exchanges, bounded no-follow regular-file read, no remote fetch/hot watcher. Changed file/source, missing review/pin, invalid second file and expired coverage fail safely; old snapshot remains unchanged. Pinning does not authenticate source or prove review happened.
- [~] No production configuration, installed session dataset, endpoint, worker or provider call added. Next internal listing eligibility contract/enforcement before money reservation, with fresh audited server evidence; current search/admin metadata alone does not establish AMO product eligibility. Missing evidence must stay unavailable. Quant/AI held, no new owner action. Save/push this unit; project objectives remain incomplete.


## 2026-11-30 pinned reviewed-session file loader written

- [~] Added unregistered ReviewedEquitySessionFiles: trusted server-only descriptors require explicit review and exact source/exchange/content version, at most2distinct exchanges; regular local files only, no-follow bounded reads, immutable all-or-nothing snapshot, no watcher/provider fetch. Empty or expired coverage stays unavailable. Shape/pin is not source authentication; no HTTP/AI upload or production configuration added.
- [~] Seven file-backed cases written: dual-exchange immutable snapshot, file/source mismatch, missing review/duplicate/bad pin, failed replacement retains old snapshot, missing/directory/oversized redaction and exhausted coverage. Fixed null selector/descriptors to fail unavailable/invalid without dereference errors during implementation review. No retained DB or test.http access.
- [ ] Pending .\mvnw.cmd -q -Dtest=ReviewedEquitySessionFilesTests,ReviewedEquitySessionScheduleTests test (target/amo-reviewed-files-tests.log). Next inspect result and source; then operator validation tool or eligibility boundary, with runtime activation still gated. Prior goal turn was progress: verified adapter37cases and pushed e65abcc. Quant/AI held, no new owner action.


## 2026-11-30 reviewed session adapter verified

- [x] .\mvnw.cmd -q -Dtest=ReviewedEquitySessionScheduleTests,AfterMarketSubmissionTests,AfterMarketDispatchPolicyTests,AfterMarketOrdersTests test exited0:37tests/0failures/errors/skips (8schedule,4submission,6dispatch,19service). Log target/amo-reviewed-session-final-tests.log; fresh XML manifest target/amo-reviewed-session-verification.json. Initial35case run passed separately before final fixture/integration additions; final source is verified by37case run.
- [x] Unregistered offline ReviewedEquitySessionSchedule accepts explicit contiguous OPEN/CLOSED dates, whole-second same-India-day windows and bounded UTF-8 CSV. Hash binds source/exchange/content. No weekday guess: fictional Sunday window works only when explicit; missing current/future coverage or active regular session returns unavailable. Real submission integration stores version/window, blocks additional reserve on unavailable sessions, preserves original retry and expires safely without current coverage. Parser validation is not source authentication or proof of operator review.
- [~] No production configuration loads the file, no source/calendar installed, no provider/test.http call or retained DB operation. Existing eligible-listing checks are identity checks only; authoritative listing eligibility and runtime session review/load, APIs/worker/UI remain incomplete. Quant/AI hold remains; no new owner action currently needed.
- [ ] Next first unfinished core step: reviewed-source loading/validation contract and server-side listing eligibility boundary, then owned bounded API/read/cancel acceptance without enabling execution prematurely. Native continuation goal tracks the user's explicit autonomous-work request; availability/limits remain platform-controlled, no quota reset/auth automation. Save/push this verified unit and continue the queue.


## 2026-11-30 session adapter initial verification passed

- [x] Initial selected adapter command exited0 with no errors/failures. It predates final test-source changes, so final integration/CSV coverage cases are not yet accepted from that run.
- [~] Added eighth parser case for Windows UTF-8 BOM and366date acceptance/367date rejection. Source still unregistered and source review not inferred from CSV shape.
- [ ] Final command .\mvnw.cmd -q -Dtest=ReviewedEquitySessionScheduleTests,AfterMarketSubmissionTests,AfterMarketDispatchPolicyTests,AfterMarketOrdersTests test; expected37cases, verify actual XML. Log target/amo-reviewed-session-final-tests.log. Next document exact result and save/push; then remaining reviewed-source installation/eligibility/runtime gates. No new owner input, Quant/AI held.


## 2026-11-30 reviewed schedule submission integration written

- [~] Added actual internal submission integration: persist schedule hash/window, active-session or exhausted-coverage new submissions503without extra reserve, original exact retry remains stable, and expiry safely returns cash without current calendar coverage. Existing mutable test resolver optionally delegates to the reviewed adapter and resets between tests. Strengthened missing-date/duplicate/reordered CSV cases so they fail for coverage itself, not just timestamp mismatch.
- [ ] Initial adapter test run67502 still pending and predates these final test-only changes. Inspect it, then rerun same selected command against final36case source. No production bean/data activation, provider call, scratch HTTP or retained DB operation. Quant/AI held.


## 2026-11-30 offline reviewed session adapter written

- [~] New unregistered ReviewedEquitySessionSchedule implements SessionWindows from bounded UTF-8 CSV with explicit OPEN/CLOSED dates, contiguous coverage, whole-second same-India-day windows, immutable data and source/exchange/content-bound SHA256 version. Missing current/future coverage or active regular session returns unavailable; no weekend/calendar inference. Seven synthetic cases written. Validation does not authenticate source or attest operator review; no file is loaded by application configuration and no provider called.
- [x] Prior recovery hardening saved/pushed69e8a42 with26selected tests plus33separate existing-function regressions, and earlier31index/recovery evidence preserved.
- [ ] Pending .\mvnw.cmd -q -Dtest=ReviewedEquitySessionScheduleTests,AfterMarketSubmissionTests,AfterMarketDispatchPolicyTests,AfterMarketOrdersTests test (target/amo-reviewed-session-tests.log). Next fix/verify, integrate adapter with internal submission tests, then documentation/source checkpoint. No runtime registration, data installation or owner request; trusted source review/install and listing eligibility/API/UI remain future work. Quant/AI held.


## 2026-11-30 recovery hardening checkpoint ready to save

- [x] Separate .\mvnw.cmd -q -Dtest=FreshSchemaTests,MigrationLedgerTests,PaperTradingTests,WalletConcurrencyTests test exited0:33tests/0failures/errors/skips (7shipping schema,3ledger,22paper,1wallet concurrency), log target/amo-final-core-regressions.log, manifest target/amo-final-core-verification.json. Previous enabled pooled/query command26passed separately; not a single59test command. Larger prior31test index/baseline/recovery evidence retained.
- [x] Updated CORE02_AMO_DESIGN current boundary, explicit source-contract links and remaining runtime dependencies; corrected stale proposed/dispatch-only headings. Recovery transaction guard, actual index probe and normal Hikari restart/restore are verified within their synthetic local scope. No production/capacity/real-data approval inferred.
- [~] Next first unfinished core dependency: reviewed intraday session dataset/resolver, with explicit closed dates and complete coverage; date-only settlement calendar does not provide hours. Keep runtime AMO disabled until trusted data, eligibility, owned API/worker/UI and acceptance ready. Quant/AI held; no new owner action. Save/push exact staged source after secret/whitespace review.


## 2026-11-30 pooled recovery and actual query plans verified

- [x] V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketExpiryRecoveryTests,AfterMarketOrdersTests,AfterMarketExpiryQueryMySqlTests,AfterMarketServiceMySqlTests test exited0:26tests/0failures/errors/skips (5reader,18H2service,1enabled query probe,2enabled pooled MySQL service scenarios). Log target/amo-pooled-recovery-query-tests.log; fresh XML target/amo-pooled-query-verification.json. Synthetic container inventory empty after cleanup.
- [x] Normal Spring Boot Hikari datasource at stable synthetic loopback endpoint survives controlled restart, financial retry/cancel/expiry and queued-backup restore with exact conservation and report equivalence. No refreshable datasource or changed JDBC endpoint. Observed stale-connection validation warnings during restart are not financial pass evidence; post-restart assertions passed. This is local controlled MySQL recovery only, not host failover/production outage certification.
- [x] Final optimized11000row fixture captures actual first/keyset SQL. Both MySQL EXPLAIN ANALYZE plans use ix_amo_expiry, process101rows including sentinel and need no sort; output rows remain unchanged. target/amo-expiry-query-evidence.json contains measured synthetic plans, no SLA. Actual enclosing TransactionTemplate is rejected before recovery changes money; ordinary invocation then expires normally.
- [ ] Before final save run shipping-schema/migration and unchanged paper/wallet regressions: .\mvnw.cmd -q -Dtest=FreshSchemaTests,MigrationLedgerTests,PaperTradingTests,WalletConcurrencyTests test, target/amo-final-core-regressions.log. Then synchronize plain checklist, design/inventory/guide and push. Quant/AI held; no retained DB or test.http requests, no runtime AMO enabled. Next trusted session/eligibility adapter; source contract reviewed from official Upstox timing/holiday docs, implementation not started.


## 2026-11-30 pooled AMO recovery verification written

- [x] Initial guard/query command exited0:24tests (5reader,18service,1enabled query probe), no failures/errors/skips. Captured first/seek plans both use expiry index,101actual rows, no sort on11000synthetic rows; first run used slower setup commits. Guard production source verified; final seeding-only optimization still needs rerun.
- [~] Replaced test-only refreshable datasource in AfterMarketServiceMySqlTests with normal Spring Boot Hikari autoconfiguration. Shared synthetic helper gains explicitly chosen stable loopback port for this class only; other fixtures unchanged. Tests assert actual Hikari type and unchanged endpoint after restart, preserving existing financial/retry/restore scenarios. A port binding race fails safely; no listener is terminated. No production configuration change.
- [ ] Pending final V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketExpiryRecoveryTests,AfterMarketOrdersTests,AfterMarketExpiryQueryMySqlTests,AfterMarketServiceMySqlTests test (target/amo-pooled-recovery-query-tests.log). Verify fresh XML, optimized query artifact and owned-container cleanup. Next checkpoint/sync/push verified units, then trusted-session/eligibility boundary. Quant/AI held; AMO still unregistered.


## 2026-11-30 query fixture seeding optimized while first run pending

- [~] First guard/query run still executing; no pass accepted. Reviewed query fixture seeding:11000rows were inserted with individual autocommit behavior. Wrapped only synthetic fixture setup in a JDBC transaction; actual recovery invocation/query capture still runs outside any transaction. This avoids measuring thousands of setup commits as reader work. No production change in this step.
- [ ] Current compiled run predates this seeding-only edit. Inspect its result, then rerun affected query test against final source together with next recovery verification. Exact first log target/amo-expiry-guard-query-tests.log preserved. Quant/AI held.


## 2026-11-30 expiry transaction guard and query probe written

- [~] Recovery now rejects an active enclosing transaction before reading candidates, preserving independent per-row proxied expiry commits. Added real TransactionTemplate rejection/conservation case, followed by successful normal expiry.
- [~] New opt-in AfterMarketExpiryQueryMySqlTests captures actual recovery SQL/parameters via existing test datasource wrapper on11000synthetic rows, checks first/seek pages and actual MySQL index/no-sort plan, verifies no queue mutation; evidence target/amo-expiry-query-evidence.json only after passing. No production capacity claim.
- [ ] Pending V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketExpiryRecoveryTests,AfterMarketOrdersTests,AfterMarketExpiryQueryMySqlTests test, log target/amo-expiry-guard-query-tests.log. Next inspect exact XML/plan and cleanup, fix if needed, then sync checklist/source. Prior unit8e9bbc6 pushed. Quant/AI held, no runtime AMO enabled or retained DB access.


## 2026-11-30 bounded expiry recovery verified

- [x] V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketExpiryRecoveryTests,AfterMarketOrdersTests,AfterMarketQueueSchemaTests,AfterMarketQueueMySqlTests,AfterMarketServiceMySqlTests test exited0:31tests/0failures/errors/skips (5reader,17service,4schema,3enabled MySQL migration/baseline,2enabled MySQL service). Log target/amo-expiry-recovery-corrected.log; fresh manifest target/amo-expiry-recovery-verification.json. Initial mocked-reader setup failure preserved and corrected; production behavior unchanged by fixture fix. Synthetic container inventory empty.
- [x] Unregistered bounded expiry pass, keyset continuation and retry counts verified. Actual accounting test forces terminal update failure: only that order rolls back, later orders release safely, next pass succeeds after failure removed. MySQL mixed-credit restart/restore invokes actual recovery pass. Forward expiry index matches both fresh/runtime schemas; managed checksum/replay/restart/restore preserve financial/report rows. Original migration immutable.
- [~] No scheduler/endpoint/production bean enabled; no retained DB or provider/test.http access. Current callers run outside transactions; next explicitly enforce that boundary so future callers cannot accidentally combine all per-row transactions. Then capture actual expiry query plans on a larger synthetic queue. Trusted session/eligibility/API/UI and production pool readiness remain unfinished. Quant/AI held; no new owner action.


## 2026-11-30 corrected expiry verification starting

- [x] Initial local command exited1 with one reader fixture failure; no financial invariant failure observed. Fixed mock restubbing without touching production behavior.
- [ ] Combining corrected local and enabled MySQL coverage in one command to avoid redundant compilation: V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketExpiryRecoveryTests,AfterMarketOrdersTests,AfterMarketQueueSchemaTests,AfterMarketQueueMySqlTests,AfterMarketServiceMySqlTests test. Log target/amo-expiry-recovery-corrected.log. Exact XML totals and engine cleanup pending; no completion claimed. Next inspect/fix then checklist/source checkpoint.


## 2026-11-30 expiry mock fixture corrected

- [~] Initial local reader suite reports1failure in failed-head test: Mockito when(existingAnswer) executed the earlier success answer during restubbing and changed the seed row before the scan. Replaced restubs with doThrow/doAnswer to avoid setup side effects. Production code unchanged. Other suites from that first run still finishing; no overall success accepted.
- [ ] Next corrected local selected suite, then enabled managed MySQL recovery suite. Prior log target/amo-expiry-recovery-local.log preserved; corrected log target/amo-expiry-recovery-local-corrected.log. Quant/AI held, AMO unregistered.


## 2026-11-30 expiry MySQL scenario extended

- [~] Existing enabled mixed-credit MySQL test now invokes the actual unregistered bounded expiry pass after restart and restored queued snapshot, then verifies direct retries/cancel and empty repeat. No changes to the currently running local test classes in this step.
- [ ] Local run still pending; next V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketQueueMySqlTests,AfterMarketServiceMySqlTests test, target/amo-expiry-recovery-mysql.log. Verify managed index checksum/replay and both shipping baselines. Quant/AI held; no runtime activation or retained DB change.


## 2026-11-30 bounded expiry recovery written

- [~] Added unregistered AfterMarketExpiryRecovery:1-100row pass plus sentinel, due queued rows ordered by close/id, keyset continuation, per-row proxied expiry transactions, sanitized failure count and later-pass retry. No scheduler/endpoint/production bean. Each expire rereads under user/queue locks; cursor pages are hints, never execution permission.
- [~] New forward migration20261130_amo_expiry_index.sql; matching inline expiry index in both fresh/runtime baselines, original queue migration unchanged. Updated parity/managed MySQL replay/recovery checks. Five isolated reader cases and two real-accounting service cases written, including forced terminal-update failure rollback without starving other rows.
- [ ] Pending .\mvnw.cmd -q -Dtest=AfterMarketExpiryRecoveryTests,AfterMarketOrdersTests,AfterMarketQueueSchemaTests test (target/amo-expiry-recovery-local.log), then enabled AfterMarketQueueMySqlTests/AfterMarketServiceMySqlTests. No retained database or scratch HTTP requests; Quant/AI held. Previous mixed-credit unit e8d17a5 pushed. Next verify/fix, actual MySQL migration/recovery proof, plain checklist sync and source save.


## 2026-11-30 mixed-credit settlement and recovery verified

- [x] V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketServiceMySqlTests,SettlementFundsTests test exited0:27tests/0failures/errors/skips (2enabled MySQL service scenarios,25funds invariants). Log target/amo-mixed-credit-mysql-tests.log; fresh XML manifest target/amo-mixed-credit-verification.json. Label-filtered synthetic-container inventory empty after cleanup.
- [x] New actual MySQL scenario proves100settled+700reusable+200restricted cannot fund900.27;500.15reserve consumes only eligible sources; settling both credits leaves499.85settled+500.15reserved. Restart retains queue/funding. Expiry yields1000settled/zeroreserved; restoring settled-but-queued snapshot then expiry/retry/cancel yields identical redacted report and one reserve/one release/two settlements/no orders. Current SETTLED credit status still does not certify historical refund destination. Calendar/amounts are synthetic, not real market claims.
- [~] Only test code changed. Datasource intentionally refreshes synthetic container port; production pooled connection recovery remains unverified. No retained DB/calendar, runtime bean/endpoint/worker, provider or test.http request changed. Next bounded expiry candidate/recovery processing before trusted session and eligibility/owned API/UI. Quant/AI held. Save/push verified source; no new owner action.


## 2026-11-30 mixed-credit MySQL recovery scenario written

- [~] Added second opt-in AfterMarketServiceMySqlTests scenario: synthetic calendar,100settled/700reusable/200restricted, insufficient eligible rejection,500.15reservation, actual credit settlement while reserved, restart and restore queued snapshot, expiry/retry/cancel conservation and report equivalence. Test-only clock resets per case. Expected settlement499.85plus reserved500.15, final1000settled; report still cannot infer release-time history from current credit status.
- [x] Prior reporting unit saved/pushed as d57de17 on existing progress branch; 43selected tests passed. No runtime registration, provider call, test.http request or retained DB operation.
- [ ] Pending enabled test command: V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketServiceMySqlTests,SettlementFundsTests test. Log target/amo-mixed-credit-mysql-tests.log. Verify exact XML, synthetic container cleanup and no real calendar activation before accepting. Next remaining eligibility/session boundary work; Quant/AI held.


## 2026-11-30 AMO reporting integration verified

- [x] .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests,JournalPeriodServiceTests,JournalPeriodReportMapperTests,PeriodFundingTests,ReportApiTests test exited0:43tests/0failures/errors/skips (15AMO including3new,7period,6mapper,6funding,9API; exact XML manifest target/amo-reporting-verification.json). Log target/amo-reporting-tests-corrected.log. Initial3fixture timestamp errors preserved in prior checkpoint/log; test-only controlled clock fixed them, API guard unchanged.
- [x] Actual AMO reserve/cancel and credit-funded expiry feed existing owned funding evidence; both selected summary alternatives agree. Exact settled-only reserve -1000.30/+1000.30 and roundtrip0/0; mixed reserve -100.00/+500.15, credit refund leaves settled history unavailable and reserved net0. Other owner sees no rows; external allowlist excludes private order/listing/request/account values. Missing allocation event leaves summaries unavailable and reader changes no money. Proof is allocation funding provenance, not a certification of queue state, trade/P&L, complete history or historical balances.
- [~] No production code/schema/API change required for this integration. Next actual MySQL mixed funding with credit settlement while reserved, expiry and restart/restore replay. AMO still has no runtime bean/endpoint/worker; trusted sessions/eligibility/opening execution/UI and production-pool recovery remain incomplete. Quant/AI held; no owner action newly needed.


## 2026-11-30 AMO report fixture correction

- [~] First selected run exited1:43tests,3errors in the new report cases; existing cases had no failures. New helper used actual system-clock fractional timestamps against the intentionally whole-second period API. Added test-only @Primary mutable clock for accounting, matching the synthetic AMO clock; no production validation changed.
- [ ] Rerun .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests,JournalPeriodServiceTests,JournalPeriodReportMapperTests,PeriodFundingTests,ReportApiTests test. Previous log target/amo-reporting-tests.log retained; corrected run target/amo-reporting-tests-corrected.log pending. Quant/AI held and no AMO runtime enabled.


## 2026-11-30 AMO reporting integration written

- [~] Reviewed generic owned allocation-event reader, repeatable-read period service and external report allowlist. No new financial calculation, queue-state certification, API/schema or runtime registration needed. Added three actual-writer integration cases to AfterMarketOrdersTests: settled reserve/cancel changes and private identity redaction; reusable-credit expiry retains unknown historical refund destination; missing allocation evidence withholds changes without repairing financial state.
- [ ] Pending verification: .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests,JournalPeriodServiceTests,JournalPeriodReportMapperTests,PeriodFundingTests,ReportApiTests test. Tests not yet run for this unit. Next inspect failures/XML, then synchronize plain-language progress and save verified source. Quant/AI hold remains; no test.http traffic or retained database changes.


## 2026-11-30 internal expiry and cancellation race verified

- [x] Added internal expire plus common terminal transition helper: saved close boundary, user-first/owned-row locks, exact outstanding release and EXPIRED/zero update in one transaction; affected-row failure rolls back. Normal cancel still requires active authenticated owner; internal expiry can return funds to suspended owner, never trade. Internal userId must come from trusted server queue context; no HTTP route/worker/production bean enabled.
- [x] Standalone .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests,PaperTradingTests,WalletConcurrencyTests test exited0:35local tests/0failures/errors/skips (12AMO including3new expiry cases,22paper,1wallet). Log target/amo-expiry-local-tests.log. Separate V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketServiceMySqlTests test exited0:1enabled MySQL scenario/0failures/errors/skips, extending restart/restore with pre-close and cancel-vs-expire race. Log target/amo-expiry-mysql-tests.log; fresh combined evidence target/amo-expiry-verification.json. Not one green36test command.
- [x] Prior interrupted empty log not accepted. First resumed combined run failed because local Docker engine was stopped (local35cases passed). Started existing user-local Docker Desktop without auth/security prompt automation; engine became ready and both separate runs passed. Synthetic owned containers cleaned up; label-filter docker ps empty. No retained DB, test.http request, provider/model call, production datasource or system-policy changes.
- [~] Next AMO reporting provenance, further service recovery/eligibility and production-pool acceptance, trusted session adapter, owned API/worker/UI before activation. Mixed-funding expiry after settlement transitions and active lifecycle worker recovery remain unverified; don't imply full CORE-02 acceptance. Quant/AI hold remains. Docs/checklist/guide updated; no new user action required; canonical owner dependencies only. Review/save verified unit to existing GitHub progress branch.


## 2026-11-30 local expiry verified / Docker restored

- [x] Standalone .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests,PaperTradingTests,WalletConcurrencyTests test through cmd.exe returned Maven exit0, no error/failure summaries; new expiry/concurrency XML counts being captured. Log target/amo-expiry-local-tests.log. Earlier combined failure was engine unavailability, not accepted as overall success.
- [x] Existing local Docker Desktop started without security/auth automation; docker info now reports engine available. No user intervention needed. No unrelated container removed or production configuration changed.
- [ ] Next enable V3_AMO_MYSQL=true for .\mvnw.cmd -q -Dtest=AfterMarketServiceMySqlTests test; verify new boundary/race against actual MySQL and cleanup. Then docs/checkpoint/source save. Quant/AI held; AMO unregistered.


## 2026-11-30 expiry local checks pass / Docker engine startup needed

- [x] Combined run produced35passing local tests (12AMO,22paper,1wallet),0local failures/errors; exact new XML inspected. Overall Maven exit1 because enabled MySQL test could not start container (Docker Linux engine named pipe absent); MySQL not accepted or skipped as pass. Log target/amo-expiry-final-tests.log.
- [~] No Docker processes were running; found existing user-local installation via docker CLI location and started its Desktop executable with hidden-window option. No sign-in/security prompt automation or system-policy change. Wait for engine readiness; if manual prompt blocks, alert owner. Preserve expiry code and all unrelated work.
- [ ] Rerun green standalone local suite and enabled MySQL recovery/expiry after engine ready. Quant/AI held, no test.http traffic, no retained DB.


## 2026-11-30 expiry verification resumed after interruption

- [~] Prior expiry verification process is no longer available and its log is empty; no completion/exit evidence accepted. Preserved pending expiry code/tests and resumed verification rather than claiming success. Extended opt-in MySQL service scenario with mutable test clock, pre-close check and cancel-vs-expire race after restart/restore; datasource and service remain test-only, provider surfaces mocked.
- [ ] Next V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests,PaperTradingTests,WalletConcurrencyTests,AfterMarketServiceMySqlTests test. Pending; no test.http requests or retained DB access. Quant/AI hold remains; no new owner input yet.


## 2026-11-29 internal AMO expiry written

- [~] Added internal expire using server-selected userId, shared user-first/owned-queue locks and saved session_close. Before close no action; at/after close returns outstanding reservation once and atomically records EXPIRED/zero. Suspended owners can receive expiry returns, not trade. No route/worker registered; never expose internal userId through client input. Cancel shares terminal helper with affected-row guard; failed transition rolls back release.
- [ ] Three new H2 cases written: nanosecond-before/exact close/replays, suspended owner/other-owner isolation and cancellation-vs-expiry. Next .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests,PaperTradingTests,WalletConcurrencyTests test; pending. No test.http request, real broker/provider/model or retained DB action; Quant/AI held.


## 2026-11-29 AMO mixed funding and money races verified

- [x] User confirms scratch accounts are dummy; recorded as owner evidence without identifiers/secrets, not global reuse/history/production-key clearance. Independent core development continues; Quant/AI learning hold unchanged.
- [x] Four added actual H2/JPA/accounting scenarios pass: settled100/reusable700/restricted200 fixture rejects a900.27debit, reserves500.15 only from eligible sources and restores original buckets exactly on repeated cancel; inactive/listing/session failures create no settlement account/queue; cancel-vs-replay retains one reservation/release; AMO-vs-wallet withdrawal allows only one competing spend and preserves cash/reservation conservation.
- [x] .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests,PaperTradingTests,WalletConcurrencyTests test through cmd.exe returned Maven exit0:32tests/0failures/errors/skips (9AMO service,22paper,1wallet concurrency). Log target/amo-funding-races-corrected.log; fresh XML target/amo-funding-races-verification.json. Initial fixture compilation failed on wrong wallet argument type and was corrected to existing WalletRequest DTO; initial log preserved. No production source/schema/API change or financial assertions removed.
- [~] Next internal expiry handling and cancel/expiry races, MySQL coverage for new funding cases, production-style pool recovery, trusted session/eligibility adapter and AMO reporting provenance before any endpoint/worker. Current proof is selected H2 scenarios, not blanket financial/security/production acceptance; no frontend rerun. Earlier core/browser/device gates remain open. Canonical owner dependencies only; no new owner action now. Review/save unit to existing GitHub progress branch excluding cache/secrets.


## 2026-11-29 wallet race fixture request corrected

- [~] First run stopped at test compilation: withdrawal service expects WalletRequest DTO, not raw BigDecimal. Corrected fixture to use existing DTO boundary; production unchanged. Initial log target/amo-funding-races-tests.log retained, no tests accepted from that attempt.
- [ ] Repeat same selected cases and record actual outcomes before upload.


## 2026-11-29 owner dummy-account confirmation / further core checks written

- [x] User confirms all scratch accounts are dummy and authorizes continuing. Record without account identities/passwords; no old credentials tested or reset. This narrows account context, not proof of no external reuse/history/production-key issues. Canonical SEC-03 remains scoped; no repeated owner interruption for independent core work.
- [~] Added4real-accounting H2 cases: settled/reusable/restricted funding and exact restoration, inactive/listing/session rejection without initialization, cancel-vs-replay and wallet-withdrawal-vs-reservation races. No production changes or AMO activation.
- [ ] Next .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests,PaperTradingTests,WalletConcurrencyTests test; pending. Quant/AI hold preserved; existing owner dependencies canonical only.


## 2026-11-29 owner clarification about scratch accounts

- [x] Owner states that no account referenced in test.http exists in the current main installation and current accounts were newly created. Record as owner attestation about that installation, not independent database verification or proof of inactivity elsewhere. No account identities/credentials stored, no login/DB/HTTP action performed.
- [~] This narrows main-installation account concern but does not confirm whether old password values were reused for newly created accounts or external services, or resolve historical sharing/production-secret custody. SEC-03 remains partial under canonical checklist; no blanket clearance or password changes requested for unrelated accounts. No application code/test changes; core queue and Quant/AI hold unchanged.


## 2026-11-29 private scratch attribution clarified

- [x] At user's request, inspected only current local test.http in memory; printed no credential values/account identities/token data and sent no HTTP/login requests.20password fields/2distinct values, all in loopback InvestSmart request contexts.7distinct identity strings occur,6email-shaped/1non-email-shaped; these are request strings, not proof of7existing/active accounts. Some intentionally invalid test entries may exist. No signature/account-state/external reuse verification.
- [~] SEC-03 remains open. Local request email identifies an InvestSmart account, not an email-provider password. Owner only needs private remediation/status/reuse confirmation and existing sharing review; no blind external password testing. Existing canonical actions remain, not removed or closed. User reports browser access enabled; actual verification still pending. No application tests or code changes for this read-only attribution/documentation unit; core next work unchanged and Quant/AI held.


## 2026-11-29 MySQL service retry/restart/restore case verified

- [x] Final V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketServiceMySqlTests test through cmd.exe returned Maven exit0:1enabled MySQL test/0failures/errors/skips. Log target/amo-service-mysql-readiness.log. Fresh XML target/amo-service-recovery-verification.json also records5H2 service cases passed in the earlier combined run; do not claim one green6test command. Earlier compile/import, post-restart pool-target and initial readiness failures/logs preserved, not counted as passes.
- [x] Actual Spring/JPA/SettlementAccounting test verifies two competing identical submits, one reservation, restart/retry, cancel twice, restored queued snapshot/retry/cancel twice, one reserve/release journal and no executed orders. Owned unique labelled loopback MySQL container only; docker ps --all label filter empty afterward. No retained DB/provider/model/app-source/schema changes.
- [x] Test-only stable delegating datasource refreshes target after synthetic Docker random-port restart; this does NOT certify production Hikari connection-pool recovery. Fixture readiness overload bounded120seconds for this full app test; existing default60unchanged,180maximum. Production timeouts/datasource unchanged.
- [~] Next mixed settled/reusable/restricted funding restore, cancel-vs-submit/wallet/expiry races, inactive/listing/session/security checks and AMO report provenance; production-style stable-endpoint pool recovery remains open. Trusted session adapter/API/worker not enabled. Quant/AI hold retained; no new owner action required. Guide/design/inventory/checklists synchronized; review/save verified unit on existing progress branch.


## 2026-11-29 bounded synthetic readiness adjusted

- [~] Latest run failed during initial container readiness before MySQL service execution (120-second test context setup was not reached; helper default60seconds elapsed). Existing H2 regressions remain separate. Added bounded readiness overload to shared test fixture preserving existing60second default; new full-application MySQL test uses120seconds on initial/restart readiness, max allowed180. No production readiness/timeout changed. Prior failed logs preserved and synthetic container cleanup observed.
- [ ] Repeat enabled MySQL service test only; no acceptance claimed. Other independent core work remains possible; no owner action required yet.


## 2026-11-29 synthetic restart datasource corrected

- [~] Corrected run executed but MySQL service case failed on post-restart pool connection refusal; H2 service regressions passed. Synthetic Docker uses dynamically published ports; readySource discovers the restarted binding, while the Spring pool retained its original target. Test now supplies a stable delegating DataSource and refreshes only its owned container target after readiness. Production datasource untouched; initial failed log retained.
- [ ] Repeat enabled MySQL/H2 service tests. No financial correctness/recovery success claimed until fresh assertions pass; no owner input needed for this fixture correction.


## 2026-11-29 MySQL service test import corrected

- [~] Initial run stopped at test compilation because DirtiesContext annotation import was missing; no new tests executed. Added exact test annotation import; production source unchanged. Initial log target/amo-service-mysql-tests.log preserved.
- [ ] Repeat same opt-in MySQL+H2 service selection; no acceptance claimed until actual execution/cleanup succeeds.


## 2026-11-29 MySQL AMO service recovery verification written

- [~] Added opt-in AfterMarketServiceMySqlTests with actual Spring/JPA/SettlementAccounting on unique loopback MySQL container, synthetic session adapter and mocked provider surfaces. Concurrent same-payload submissions, restart/retry, cancel twice, restore queued backup then retry/cancel twice assert one reserve/release and preserved cash. Test-only service bean; no app route/worker/retained DB. Pending execution; no acceptance claimed.
- [ ] Next V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketServiceMySqlTests,AfterMarketOrdersTests test; inspect actual enabled count/results/cleanup. Then further races/funding/security before activation. Quant/AI held, no new user action yet.


## 2026-11-29 internal AMO reserve/retry/cancel verified

- [x] Added AfterMarketOrders transactional internal service with constructor dependencies, immutable View, server-only SessionWindows abstraction, user-first/owned-queue locking, listing identity/future-window validation, frozen fee/session metadata and existing SettlementAccounting PAPER_AMO reservations/releases. Exact payload retries return saved outcome before new reservation; changed payload409, other-owner cancellation404. Terminal cancel/retry does not reserve/refund again. No production bean/adapter/API/worker registered.
- [x] .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests,AfterMarketSubmissionTests,AfterMarketDispatchPolicyTests,AfterMarketQueueSchemaTests,PaperTradingTests test through cmd.exe returned Maven exit0:41tests/0failures/errors/skips (5new service,4request,6dispatch,4schema,22paper). Log target/amo-service-tests.log; fresh XML target/amo-service-verification.json. Real isolated H2/JPA/accounting tests cover reserve/replay/cancel exactly once, changed payload/ownership, unavailable/insufficient rollback, forced insert-failure rollback and two competing retries. No live provider/model or retained DB touched.
- [~] Next actual MySQL service-level atomicity/concurrency/restart/restore, cancel-vs-submit/wallet/expiry races, mixed funding restoration, AMO reporting provenance and inactive/listing/session policy cases before any endpoint. Prior MySQL13test evidence covers storage only, not this service. Production schema validation/feature wiring/trusted session adapter remain absent; AMO unavailable externally. Earlier UI/device/core gaps open; Quant/AI hold preserved, no new user action. Guide/design/inventory/overview/checklist updated; review/save to existing GitHub progress branch.


## 2026-11-29 internal AMO submit/cancel service written

- [~] Added unregistered transactional AfterMarketOrders with server-only session resolver, listing identity validation, shared user-first lock, payload conflict/replay handling before new reservation, policy snapshot and atomic queue+SettlementAccounting reserve/release. Cancel rechecks owned queue row under same lock and is terminal-idempotent. No endpoint/worker/session adapter/production bean enabled. Five real-H2-accounting cases written: reserve/replay/cancel once, ownership/conflict, unavailable/insufficient rollback, forced insert failure, concurrent retries.
- [ ] Next .\mvnw.cmd -q -Dtest=AfterMarketOrdersTests,AfterMarketSubmissionTests,AfterMarketDispatchPolicyTests,AfterMarketQueueSchemaTests,PaperTradingTests test. Pending results, no service acceptance claimed. Actual MySQL/concurrency/restart/restore and further race cases remain necessary; Quant/AI held. Owner dependencies canonical only.


## 2026-11-29 walkthrough and AMO submission contract verified

- [x] Detailed future Quant/AI walkthrough completed in BEFORE_QUANT_AI_WORK_EXPLAINED.md, with5local links/arithmetic/status boundaries checked. Future screens/tool flow/data/publication limits/research-vs-paper accounts/risk/activation/architecture/MVP explained; invented arithmetic explicitly labelled, no generated returns. AI learning change log updated; no learning completion or implementation hold cancellation.
- [x] AfterMarketSubmission4new cases pass within36selected tests/0failures/errors/skips. .\mvnw.cmd -q -Dtest=AfterMarketSubmissionTests,AfterMarketDispatchPolicyTests,AfterMarketQueueSchemaTests,PaperTradingTests test through cmd.exe returned Maven exit0. Log target/amo-request-tests.log; fresh XML target/amo-request-verification.json (4request,6dispatch,4schema,22paper). No frontend tests rerun or production financial writer/schema/API change.
- [x] Bounded immutable request and canonical economic fingerprint verified; normalized ASCII key prevents case-only request differences against case-insensitive DB keys. Instrument/stock identity validation, owned authentication, server fee/calendar evidence, reservation and same-ID/different-payload handling are not implemented by this record.
- [~] Next owned submit/cancel service/repository using shared user lock and existing accounting; actual replay/rollback/concurrency/recovery acceptance before any route/worker. Core reporting/browser/device gaps remain open. No new user action; canonical dependencies only. Quant/AI held. Review/save unit to existing GitHub progress branch; exclude generated cache.


## 2026-11-29 strict AMO submission contract written

- [~] Added immutable AfterMarketSubmission for initial CASH equity LIMIT BUY/DAY slice: bounded request ID/listing/quantity/price, exact2decimal normalization, ASCII request-key lowercasing for database collation stability and versioned economic-payload SHA256. No user/account/fee/calendar/status selector. Four deterministic canonicalization/change/invalid-bound tests written; pending execution. Actual stock/instrument matching, user authorization, fees, session authority, cash reservation and retry comparison remain server-service work; fingerprint alone grants no permission.
- [ ] Next .\mvnw.cmd -q -Dtest=AfterMarketSubmissionTests,AfterMarketDispatchPolicyTests,AfterMarketQueueSchemaTests,PaperTradingTests test. No API/bean/schema/provider/accounting change. Quant/AI implementation still held. Guide documentation complete; save with verified core unit.


## 2026-11-29 future Quant/AI walkthrough completed (documentation only)

- [x] Expanded BEFORE_QUANT_AI_WORK_EXPLAINED.md: future user journey/screens, strategy/data/engine/result flow, research-vs-paper balances, illustrative arithmetic (not backtest results), metrics, controlled AI tools, independent risk/activation, Java-first boundaries, MVP/later ML and current status. No implementation resumed. Added explicit original-publication uncertainty after literal wording QA; local links and100000-1000-5+1100-5=100090 checked. No application tests rerun for prose alone.
- [~] Continue CORE-02 request boundary before persistent service. Update learning change log (no learner completion), checklist/overview and save with next verified unit. Quant/AI hold unchanged; owner dependencies only canonical.


## 2026-11-29 isolated MySQL AMO migration/recovery verified

- [x] V3_AMO_MYSQL=true .\mvnw.cmd -q -Dtest=AfterMarketQueueMySqlTests,AfterMarketQueueSchemaTests,AfterMarketDispatchPolicyTests test through cmd.exe returned Maven exit0:13tests/0failures/errors/skips (3enabled MySQL,4H2schema,6dispatch). Fresh XML target/amo-mysql-verification.json; log target/amo-mysql-tests.log. Environment opt-in only for command; test accepts no operator DB URL/credentials.
- [x] New MySQL8.4 tests apply actual20261129_amo_queue.sql through MigrationLedger on populated synthetic legacy tables, verify checksum/APPLIED/replay, before-after legacy rows/report equality, owner-request uniqueness/invalid states/index order, queue and ledger restart/dump/restore plus fresh/runtime shipping baselines. Fixture uses unique labelled loopback container; existing Docker helper package-visible only for test reuse. Post-run docker ps --all filter journal-synthetic returned no containers. No retained data, production code/schema or financial writer changed.
- [x] Updated plain core-work guide, AMO design, inventory, overview/simple checklist. Storage-only MySQL acceptance is not submit/cancel/accounting/concurrency/worker/UI/production acceptance. Prior20test run remains historical/separate; no frontend changes/rerun. Quant/AI hold retained; no new user action needed.
- [~] Next CORE-02-A owned persistent submit/cancel repository/service under shared user lock, explicit reservation journal/idempotent payload comparison, transactional cancellation/refund, schema/migration parity and concurrent/restart tests. Reviewed session source still required before enabling AMO; no guessed calendar/live activation. Earlier report/browser/device dependencies remain canonical only. Review/save verified unit on existing GitHub progress branch, excluding generated cache.


## 2026-11-29 isolated MySQL AMO storage tests written

- [~] Added opt-in AfterMarketQueueMySqlTests using existing uniquely labelled loopback synthetic container lifecycle (never operator DB URLs). Three tests: actual populated managed upgrade/ledger checksum and replay, legacy rows/report preservation, queue constraints/index order, restart/dump/restore, fresh and runtime baselines. Existing docker fixture helper is package-visible for reuse; no production code/schema changed.
- [ ] Next enable V3_AMO_MYSQL=true only for .\mvnw.cmd -q -Dtest=AfterMarketQueueMySqlTests,AfterMarketQueueSchemaTests,AfterMarketDispatchPolicyTests test; inspect fresh results/skips and container cleanup. Pending, not release/storage recovery acceptance yet. Quant/AI held; no personal action needed while Docker works. No retained DB or deployment.


## 2026-11-29 simple core guide and AMO storage definition verified

- [x] Created and linked BEFORE_QUANT_AI_WORK_EXPLAINED.md: plain-language history of money records, double-counting, scoped database/recovery checks, report API/page/downloads, honest unavailable totals, AMO and remaining core backlog. Quant/AI hold and learner status preserved; personal actions remain only canonical.
- [x] New20261129_amo_queue.sql and matching fresh/runtime baseline table definitions tested: owner-request/execution uniqueness, terminal reservation/execution-state consistency, indexes, exact new-table baseline equality and direct DDL replay preserving synthetic legacy money. No existing migration modified; no retained DB/app API/worker/financial write activated. Runtime production schema validation list not changed because no AMO service is enabled.
- [x] Final .\mvnw.cmd -q -Dtest=AfterMarketQueueSchemaTests,AfterMarketDispatchPolicyTests,FreshSchemaTests,MigrationLedgerTests test through cmd.exe returned Maven exit0:20tests/0failures/errors/skips (4new schema,6dispatch,7fresh schema,3ledger). Log target/amo-schema-final-tests.log; fresh XML target/amo-schema-verification.json. Earlier two failed H2 fixture runs preserved, fixed with fixture-lifetime single connection/explicit cleanup; no constraint removed. Actual MySQL/new-migration ledger/restart/restore remains unverified; generic ledger tests do not certify those.
- [~] Next isolated MySQL/new managed migration and recovery/parity verification, then owned submit/cancel repository/accounting integration. New table alone is not persistent AMO functionality or completed CORE-02. No frontend changes/tests rerun. Earlier core/report/browser/device gates remain open, Quant/AI held, no new user action. Review/save this unit on existing progress branch; exclude generated caches/secrets.


## 2026-11-29 H2 schema fixture lifetime corrected

- [~] Equivalent OR comparison alone did not fix H2's closed-session constraint-expression issue; second run also exited1 with3new fixture errors (target/amo-schema-corrected-tests.log). Corrected test datasource to retain a single connection for the fixture lifetime and explicitly destroy it after each test, matching established repository fixture approach. Constraints remain intact; application datasource/runtime untouched.
- [ ] Rerun selected classes; no passing claim yet. Original/corrected logs preserved. Actual MySQL and managed-migration recovery remain separate pending work.


## 2026-11-29 AMO schema verification correction

- [~] Initial selected run exited1:3new schema insert tests errored on H2 CHECK IN predicate retaining a closed session; schema equality/other selected classes completed without reported failures. Replaced only new state IN predicate with equivalent explicit OR equality in migration/both baselines; allowed states unchanged, no constraint removed. Initial log retained target/amo-schema-tests.log.
- [ ] Rerun same selection after correction; do not claim success before fresh results. No retained database or application feature activated.


## 2026-11-29 CORE-02 storage-only migration written

- [~] Added20261129_amo_queue.sql and identical runtime/fresh security-schema table definition: owner/request uniqueness, request fingerprint/listing/limit/fee/session provenance, terminal/execution/reservation consistency checks and bounded-dispatch/owned-history indexes. No DAO/API/worker/financial write added; existing migration files untouched. New table is storage infrastructure only, no AMO activation. Four isolated H2 tests written for baseline equality, replay/legacy preservation, owner dedup/execution uniqueness and invalid states.
- [ ] Next .\mvnw.cmd -q -Dtest=AfterMarketQueueSchemaTests,AfterMarketDispatchPolicyTests,FreshSchemaTests,MigrationLedgerTests test. Verification pending; actual MySQL/migration recovery and owned submit/cancel remain unfinished. No retained database execution or deployment. Quant/AI hold unchanged; guide/checklist links created in prior unit.


## 2026-11-29 plain-language core-work guide created

- [x] Created BEFORE_QUANT_AI_WORK_EXPLAINED.md explaining money-record checks, fees/double-counting, bounded recovery/query tests, report API/UI/downloads, honest unavailable totals and current AMO work. Distinguishes tested code from browser/release acceptance, actual Quant foundations from held expansion and implementation from learner completion.
- [~] Next continue CORE-02 managed queue storage definition and baseline parity; no automatic queue activation or existing financial changes. Guide is documentation only, no tests rerun for this unit. Owner dependencies exclusively canonical. Link/synchronize with simple checklist/overview and save with next verified unit.


## 2026-11-29 CORE-02 dispatch policy verified

- [x] AfterMarketDispatchPolicy6cases pass within33selected tests,0failures/errors/skips. .\mvnw.cmd -q -Dtest=AfterMarketDispatchPolicyTests,NseMarketSessionServiceTests,OrderServiceMarketSessionTests,PaperTradingTests test through cmd.exe returned Maven exit0. Log target/amo-dispatch-tests.log; fresh XML target/amo-dispatch-verification.json (6policy,3live-session,2legacy-order-session,22paper-trading). No frontend/backend financial writer changed; earlier80frontend tests/lint/build evidence separate, not rerun.
- [x] Reviewed existing prepare/quote/request/reserve/expiry/session/shared-lock paths; CORE02_AMO_DESIGN.md records reuse, explicit initial bounded proposal, persistent ownership/idempotency, atomic reserve/fill/release, lock order, cancel/expiry races and restart/restore acceptance. No queue/API/worker/schema/cash writes implemented. Dispatch requires supplied window/live-open/fresh quote and only requests locked revalidation; it does not certify calendar authenticity or fill eligibility.
- [~] CORE-02-A remains partial: next concrete managed queue schema/fresh-runtime parity and owned submit/cancel repository design using existing accounting. Real session adapter and opening execution/UI remain later; no automatic activation. Earlier reporting/browser/device gates remain open. Quant/AI hold and learning history preserved. No new personal action required; canonical dependencies only DEPLOYMENT_CHECKLIST.md. Review/save verified unit to GitHub progress branch.


## 2026-11-29 CORE-02 AMO source review / dispatch policy written

- [x] Reviewed PaperTrading prepare/submit/request-id/reservation/expiry and shared-lock OrderService/session/trigger boundaries. Existing conditional orders are not AMO; roadmap ID is CORE-02 (earlier CORE-01 shorthand corrected). Do not bypass existing quote/session/accounting or reuse expired DAY tickets as queues.
- [~] Added isolated AfterMarketDispatchPolicy and6synthetic boundary tests: terminal no-action, missing reviewed window, pre-open wait, half-open close expiry intent, live unknown/closed and quote60second/future5second checks. Eligible output is REVALIDATE_UNDER_USER_LOCK, not permission/fill. No worker/API/schema/reservations or calendar activation; supplied Window is not authenticated by this pure class.
- [ ] Next .\mvnw.cmd -q -Dtest=AfterMarketDispatchPolicyTests,NseMarketSessionServiceTests,OrderServiceMarketSessionTests,PaperTradingTests test; pending. Document persistent lifecycle/deduplication/cancel/restart requirements before wiring actual AMO. Quant/AI hold retained; owner dependencies canonical only.


## 2026-11-29 core report evidence notes verified

- [x] Collapsible fixed-text evidence notes added for selected direct OR grouped cash summaries and unavailable account scopes. Existing public reason codes now have plain-language explanations; unknown codes use one deduplicated generic fallback. No unknown string reflection, total calculation or API/backend/schema/auth change. Static markup covers scope/limits/refund/history reasons, generic fallback and semantic details/summary.
- [x] Frontend node --test src/api/*.test.mjs src/auth/*.test.mjs src/pages/Reports.test.mjs returned0:80tests/0failures/skips; npm.cmd run lint/build returned0. Logs target/report-evidence-tests.log, target/report-evidence-lint.log, target/report-evidence-build.log. node scripts/check-report-ui-contract.mjs target/c1-ui-contract/owned.json target/c1-ui-contract/uninitialized.json passed (target/report-evidence-contract.json), using preserved synthetic HTTP fixtures, not a new backend run. Rendered browser/device acceptance still pending.
- [~] Next independent core unit: inspect existing order/session/idempotency contracts and CORE-01 orders-outside-hours requirements before concrete AMO design; don't rebuild existing orders or weaken revalidation/accounting. Complete-report historical provenance and rendered gates remain unresolved. Further Quant/AI expansion stays held for learning. No new personal action required beyond existing canonical dependencies.
- [x] User explicitly requests completed changes uploaded to GitHub each work unit. Review/save this verified unit on existing progress branch, exclude secrets/generated caches and report push failures; no promise of uploading unverified temporary edits. No deployment/main promotion implied. Owner dependencies remain only DEPLOYMENT_CHECKLIST.md.


## 2026-11-29 core report evidence notes written

- [~] Reviewed actual C1mapper/public eligibility reasons. Added fixed-text collapsible Report scope and evidence notes for only the selected direct/grouped summary plus unavailable account scopes. Explain missing/history/funding/limits/refund/scope evidence, deduplicate unknown generic fallback; never reflect unknown codes or add amounts. New static markup test written. No backend/auth/API/schema/financial changes or AI/Quant work.
- [ ] Next frontend API/auth/report tests, lint/build and preserved C1JSON compatibility. Rendered checks remain pending under canonical permission restriction. User explicitly confirms ongoing GitHub upload preference: commit/push each completed verified work unit, excluding secrets/generated cache; report failures truthfully. No new owner action.


## 2026-11-29 core report explanations verified / Quant-AI hold retained

- [x] User explicitly requests core completion before further Quant/AI work for learning catch-up; canonical resume gate recorded in DEPLOYMENT_CHECKLIST.md. Do not resume automatically on generic core continuation; existing foundations/learning history preserved, no topic marked Completed. Core-only queue now governs older research-ledger next actions.
- [x] Core report fixed Record meaning labels implemented;79frontend tests/0failures/skips and npm.cmd run lint/build returned0. Commands from frontend: node --test src/api/*.test.mjs src/auth/*.test.mjs src/pages/Reports.test.mjs; npm.cmd run lint; npm.cmd run build. Logs target/report-meaning-tests.log, target/report-meaning-lint.log, target/report-meaning-build.log. New markup test proves pending/reserved/transfer/metadata meaning and unknown status suppression; no backend calculations/API/schema/auth changes, no backend rerun.
- [~] Still no rendered/browser/device acceptance. Next core unit: review remaining supported reporting integration and complete-account unavailability against CORE05_REPORTING_SEMANTICS.md; then core order/alert/product backlog in dependency order. Do not fabricate history/totals or silently defer core features. Approved browser-control dependency remains canonical; no denied-channel retry. No Quant/AI feature expansion, model/provider call or deployment. Review/save source checkpoint on existing progress branch; root generated cache excluded.


## 2026-11-29 core report row explanations written

- [~] Added fixed plain-language Record meaning column for approved public journal interpretation statuses. Distinguishes pending vs settled, reservations vs spending, transfers vs income and metadata vs cash. Unknown status uses fixed unavailable text; no raw unknown code reflected or calculations/API/schema/auth changes. One new static markup case written; browser acceptance not claimed.
- [ ] Next frontend node --test src/api/*.test.mjs src/auth/*.test.mjs src/pages/Reports.test.mjs, npm.cmd run lint/build. Record actual results and keep Quant/AI expansion held under user steering. No new owner action; prior browser dependency remains canonical.


## 2026-11-29 owner holds further Quant/AI expansion for learning

- [x] User explicitly requests remaining non-Quant/non-AI core work first so they can catch up with Quant/AI learning. Preserve existing tested foundations and source5400194; stop new Quant/AI implementation, including research ledger and local-helper expansion. Completion is not implied by hold. All remaining core V3 backlog stays tracked; do not silently defer products or call browser gates passed.
- [~] Return to core reporting, first unblocked usability unit: explain public journal interpretation statuses with fixed plain text, preserving unknown amounts and no complete-account totals. API/schema/auth/calculations unchanged. Earlier browser permission restriction remains; no retry/bypass. After core reporting, continue core order/alert/product work and financial/security/recovery checks in dependency order.
- [ ] Update ordered checklist/overview/Quant status/AI learning log and canonical learning-resume gate. No new tests run yet for this steering unit. New code verification follows separately; all personal learning statuses unchanged. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-29 typed request / candidate timing verified

- [x] OfflineResearchRequest + NextBarExecutionPlan implemented;5new cases passed within35selected tests,0failures/errors/skips. Command .\mvnw.cmd -q -Dtest=NextBarExecutionPlanTests,ResearchExecutionSettingsTests,MovingAverageCrossoverSignalsTests,RelativeStrengthIndexTests,ExponentialMovingAverageTests,SimpleMovingAverageTests,WalletConcurrencyTests test through cmd.exe returned Maven exit0. Log target/quant-nextbar-tests.log; fresh XML target/quant-nextbar-verification.json. Prior153selected regression evidence remains historical/separate; no frontend changes or rerun.
- [x] Request fingerprint binds immutable data/config/cost/quantity/policies. Candidate uses subsequent contiguous open, final signal unfilled, gap cancelled; explanatory signal/data untouched. Zero-latency shared timestamp event order is explicitly disclosed, not market-execution realism. No positions, cash, fees, fill/account writes or order activation performed. Architecture/learning/master/progress/overview/simple checklist/resume updated; personal learning unchanged.
- [~] Q5 timing subunit tested, complete backtester/ledger not implemented. Next design/implement separate long-only research cash/holdings ledger with independently calculated affordability, rejection, fee/slippage, equity and no-short/no-leverage invariants. Q2 trusted data and complete audit remain unfinished; no real-data research/AI/provider activation/deployment. Existing browser/device dependencies remain canonical only. No new user action; alert preference preserved. Review/save this unit to existing progress branch.


## 2026-11-29 typed offline request / next-bar candidate plan written

- [x] Previous execution-settings source saved/pushed as f04b17b on existing progress branch. No main promotion/deployment.
- [~] Added OfflineResearchRequest with immutable series/typed strategy/cost settings/fixed bounded units and versioned content fingerprint. NextBarExecutionPlan computes crossover intents internally, selects only following contiguous bar OPEN (not signal close/next close), cancels gaps and retains final signal as NO_NEXT_BAR. Shared timestamp close-before-next-open/zero-latency is explicit assumption; candidate is not fill. No position/cash/affordability/strategy activation. Five synthetic tests written; not yet verified.
- [ ] Next .\mvnw.cmd -q -Dtest=NextBarExecutionPlanTests,ResearchExecutionSettingsTests,MovingAverageCrossoverSignalsTests,RelativeStrengthIndexTests,ExponentialMovingAverageTests,SimpleMovingAverageTests,WalletConcurrencyTests test. Then update architecture/QL04/progress/checklist and review exact result. Q2/audit/backtester/live AI/earlier browser gates remain unfinished; no new user action.


## 2026-11-29 research execution assumptions verified

- [x] ResearchExecutionSettings4new cases passed within30selected tests (6crossover,7RSI,6EMA,6SMA,1wallet concurrency),0failures/errors/skips. .\mvnw.cmd -q -Dtest=ResearchExecutionSettingsTests,MovingAverageCrossoverSignalsTests,RelativeStrengthIndexTests,ExponentialMovingAverageTests,SimpleMovingAverageTests,WalletConcurrencyTests test through cmd.exe returned Maven exit0. Log target/quant-execution-tests.log; fresh XML target/quant-execution-verification.json. Earlier153test suite remains separate historical evidence, not rerun after this isolated addition.
- [x] Immutable bounded capital/position/slippage/fee assumptions and pure quote/fee-inclusive entry checks verified with hand arithmetic; shared existing PaperPolicy.money rounding reused without modifying runtime policy. No financial state writes, actual execution/settlement, broker fee certification, leverage, tax model or completed dynamic risk engine. Architecture/QL04/05/progress/overview/simple checklist/resume synchronized; personal learning unchanged.
- [x] Previous ac3ec7d/e86f102 uploaded successfully; user alert preference recorded in canonical deployment checklist, no new personal action required for offline work. Prior core/browser/device dependencies remain exclusively canonical and unresolved.
- [~] Next review typed research request and conservative subsequent-bar simulation design using explicit cost settings, with independently calculated accounting tests before any enabled backtesting. Q2 trusted data and broad source audit still incomplete; no real-data backtester/AI/automation/deployment enabled. Review/save this verified unit on existing progress branch, excluding generated cache. No frontend changes/tests rerun in this unit.


## 2026-11-29 research execution settings written

- [x] Prior source ac3ec7d and checkpoint e86f102 successfully pushed to origin/work/v3-progress-20261127 (previous pending upload resolved). Main unchanged; root generated cache excluded.
- [~] Added ResearchExecutionSettings immutable bounded capital/allocation/slippage/fee assumptions, adverse buy-up/sell-down8decimal pricing, shared PaperPolicy.money2decimal rounding, fee cap and entry debit check including fees against cash/fixed initial-capital allocation. No wallet writes, leverage, actual broker/tax schedule, dynamic portfolio exposure/daily loss or completed risk engine. Four independently calculated tests written.
- [ ] Next .\mvnw.cmd -q -Dtest=ResearchExecutionSettingsTests,MovingAverageCrossoverSignalsTests,RelativeStrengthIndexTests,ExponentialMovingAverageTests,SimpleMovingAverageTests,WalletConcurrencyTests test. Pending verification; update learning/progress/checklist with actual result. User requests *alert* prefix whenever personal action is needed; no new owner action needed for offline work. Existing owner dependencies remain exclusively DEPLOYMENT_CHECKLIST.md.


## 2026-11-28 continuation source saved locally

- [x] Reviewed37exact staged blobs with node target/github-continuation-review.mjs:0secret indicators; staged whitespace passed. Saved pending Quant/import/session/observation/diagnostics/EMA/RSI/crossover and earlier report-download/helper-hardening source as ac3ec7d on work/v3-progress-20261127. No main/release promotion; generated root node_modules cache remains untracked/excluded.
- [~] GitHub push pending in this upload unit. Final backend153selected tests passed; earlier frontend78/lint/build and C1/agent compatibility evidence remain scoped, not freshly rerun for documentation. Next bounded execution/cost/risk contract; real backtest/Q2/provider/model/deployment and browser/device acceptance remain unfinished.


## 2026-11-28 Quant diagnostics/EMA/RSI/crossover verified

- [x] Four offline units implemented: combined dataset diagnostics, EMA, RSI and typed SMA/EMA crossover signals. New cases4+6+7+6; total56focused Quant cases, plus existing regressions in final153test selection. No source price/history invented; fixtures explicitly synthetic. Immutable outputs/seed/warmup/ties/gaps/prefix invariance/exact decimals documented in QL02/03/04; personal learning unchanged.
- [x] .\mvnw.cmd -q -Dtest=MovingAverageCrossoverSignalsTests,RelativeStrengthIndexTests,ExponentialMovingAverageTests,SimpleMovingAverageTests,ResearchDatasetDiagnosticsTests,RetrievalOnlyResearchViewTests,ResearchSessionCoverageTests,UpstoxResearchCandleImporterTests,QuantCandleSeriesTests,NseMarketSessionServiceTests,SettlementCalendarTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests,AgentPortfolioApiTests,PortfolioReadToolTests,PortfolioAnalysisServiceTests,AgentFoundationTests,ReportApiTests,PendingCreditPreparedTests,WalletConcurrencyTests test through cmd.exe redirection returned Maven exit0:153tests/0failures/errors/skips. Log target/quant-cross-regressions.log; fresh XML counts target/quant-cross-verification.json. Selection includes20classes:56Quant,24provider,7history,3market-session,21settlement-calendar,27agent,9report API,5pending-credit policy,1wallet concurrency. Prior frontend78/lint/build evidence remains scoped historical; no frontend code changed in these four units, so not rerun unnecessarily.
- [x] Crossover bounded enum/period configuration, first-pair baseline, strict-current/inclusive-previous tie semantics and gap reset tested on SMA/EMA; emits explanatory values only. It has no position/order/risk/cost/activation state, strategy JSON/API, background job, model or account write. Diagnostics remain retrospective and never confer research readiness; trusted Q2 data and complete audit still missing.
- [~] Synchronize architecture/master/progress/learning/resume/overview/checklist and review all pending continuation source for save on existing progress branch, excluding generated root cache. Then next Q4 unit is bounded execution/cost/risk configuration before any research simulator; no real-money orders, external deployment, feed/model activation or retained DDL. Earlier core/helper rendered/device/file-saving gaps remain open; owner dependencies only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-28 typed crossover kernel written / regression verification next

- [~] MovingAverageCrossoverSignals Config allows only SMA/EMA and1<=fast<slow<=1000. Two existing indicator kernels supply12decimal values; first complete pair BASELINE, previous<= and current> CROSS_UP, previous>= and current< CROSS_DOWN, current tie NO_CROSS. Gaps/warmup clear comparison history. Outputs current/previous values at nominal bar end for explanation; no order/position/risk/cost/backtest/persistent activation. Six deterministic SMA/EMA/equality/gap/prefix/bounds cases written.
- [ ] Run final selected suite: .\mvnw.cmd -q -Dtest=MovingAverageCrossoverSignalsTests,RelativeStrengthIndexTests,ExponentialMovingAverageTests,SimpleMovingAverageTests,ResearchDatasetDiagnosticsTests,RetrievalOnlyResearchViewTests,ResearchSessionCoverageTests,UpstoxResearchCandleImporterTests,QuantCandleSeriesTests,NseMarketSessionServiceTests,SettlementCalendarTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests,AgentPortfolioApiTests,PortfolioReadToolTests,PortfolioAnalysisServiceTests,AgentFoundationTests,ReportApiTests,PendingCreditPreparedTests,WalletConcurrencyTests test. Pending results, no completion claimed. No dependency/runtime endpoint/schema/financial writes or provider/model requests. Update full scoped evidence and docs before proceeding.


## 2026-11-28 RSI verified / typed crossover signal unit next

- [x] RelativeStrengthIndexTests7cases passed within50focused Quant tests, Maven exit0. Command .\mvnw.cmd -q -Dtest=RelativeStrengthIndexTests,ExponentialMovingAverageTests,SimpleMovingAverageTests,ResearchDatasetDiagnosticsTests,RetrievalOnlyResearchViewTests,ResearchSessionCoverageTests,UpstoxResearchCandleImporterTests,QuantCandleSeriesTests test through cmd.exe; target/quant-rsi-tests.log and target/quant-rsi-verification.json.0failures/errors/skips. RSI seed/recurrence/flat-null policy documented in QL03; no backtest/profit/vendor-equivalence claim.
- [x] Offline SMA/EMA/RSI and combined dataset diagnostics now tested. Q2 trusted-source/calendar/adjustment/publication and broad audit remain partial; indicators are independent synthetic kernels, not an enabled service. Learning/progress/checklist/overview synchronized; personal topics unchanged.
- [~] Next Q4a typed SMA/EMA crossover signal configuration with bounded fast/slow periods, explicit equality/baseline/gap semantics and explanatory current/previous values. This is a no-order signal kernel, not complete risk/strategy/backtest configuration or AI schema/API. No arbitrary code, new dependency or financial writer.


## 2026-11-28 offline RSI implementation written

- [~] RelativeStrengthIndex uses nprice changes (n+1closes), exact gains/losses, Wilder initial averages and recurrence at24decimal HALF_EVEN, output12decimal HALF_EVEN via100*avgGain/(avgGain+avgLoss). Zero-loss gains yield100, zero-gain losses yield0; bothzero gives FLAT_WINDOW/null (explicit project policy, not fabricated50). Gap clears prior close/seed/smoothing. Seven hand/rational/edge/prefix/scaling/gap/precision/immutability tests written.
- [ ] Next .\mvnw.cmd -q -Dtest=RelativeStrengthIndexTests,ExponentialMovingAverageTests,SimpleMovingAverageTests,ResearchDatasetDiagnosticsTests,RetrievalOnlyResearchViewTests,ResearchSessionCoverageTests,UpstoxResearchCandleImporterTests,QuantCandleSeriesTests test; pending. Offline only, no data readiness or integrated publication enforcement, strategy/order/model/dependency/API/schema change. QL03 formulas/edge cases will be recorded with actual verification.


## 2026-11-28 EMA verified / offline RSI next

- [x] ExponentialMovingAverageTests6cases passed within43focused Quant tests, Maven exit0. Command .\mvnw.cmd -q -Dtest=ExponentialMovingAverageTests,SimpleMovingAverageTests,ResearchDatasetDiagnosticsTests,RetrievalOnlyResearchViewTests,ResearchSessionCoverageTests,UpstoxResearchCandleImporterTests,QuantCandleSeriesTests test through cmd.exe; log target/quant-ema-tests.log, fresh XML target/quant-ema-verification.json. No failures/errors/skips. Formula/seed/state24/output12/gap-reset policy in QL03; Fidelity EMA resource reviewed, no universal vendor/throughput/profit claims.
- [x] Existing SMA API/input unchanged. Architecture/progress/learning/checklist updated to offline SMA+EMA tested scope. No real-data/Q2 readiness, runtime service, signal/order/model or personal learning completion.
- [~] Next independent offline RSI with Wilder seed/smoothing, explicit flat-window unavailable state and deterministic edge/prefix/gap tests. Q2/audit and earlier core/browser gaps remain unfinished. No new dependency/API/schema/account writer.


## 2026-11-28 offline EMA implementation written

- [~] Added ExponentialMovingAverage with period1-1000, complete-window SMA seed, alpha2/(n+1) implemented as one weighted-numerator division,24decimal HALF_EVEN recurrence state and12decimal HALF_EVEN output. Conservative discontinuity resets warmup; nominal availability is bar end, not publication certification. Six tests cover hand values, rational recurrence, period1/warmup, prefix invariance, exact large decimals, gap reseeding/immutability/bounds. No existing SMA API change or runtime service.
- [ ] Next .\mvnw.cmd -q -Dtest=ExponentialMovingAverageTests,SimpleMovingAverageTests,ResearchDatasetDiagnosticsTests,RetrievalOnlyResearchViewTests,ResearchSessionCoverageTests,UpstoxResearchCandleImporterTests,QuantCandleSeriesTests test; verification pending. Q2 remains unfinished; offline synthetic kernel does not enable real-data research, signals/orders/AI. Document QL03 seed/formula/rounding/gap policy and primary resource alongside result.


## 2026-11-28 consolidated diagnostics verified / offline indicators next

- [x] ResearchDatasetDiagnostics and4new cases passed in37focused Quant tests, Maven exit0. Command: .\mvnw.cmd -q -Dtest=ResearchDatasetDiagnosticsTests,RetrievalOnlyResearchViewTests,ResearchSessionCoverageTests,UpstoxResearchCandleImporterTests,QuantCandleSeriesTests,SimpleMovingAverageTests test through cmd.exe. Logs target/quant-diagnostics-tests.log; fresh counts target/quant-diagnostics-verification.json. No failures/errors/skips; prior88selected regression evidence remains separate, not superseded by smaller suite.
- [x] Diagnostics compose immutable snapshot/session/observation evidence, null expected count for missing calendar and all defects/unverified prerequisites. No prices, external calls, schema, finance writes, AI tools or authorization. Q2 remains partial; report is retrospective quality evidence, not historical signal input. QL02 learning unchanged; docs/progress/overview/checklist synchronized.
- [~] Next independent Q3 offline EMA kernel with explicit seed/rounding/gap policy and hand-calculated tests. Real-data strategy/backtesting still requires unfinished Q2 and audit; no market adapter or runtime feature is enabled. Continue meaningful units within available limits, preserve prior/core/browser gaps.


## 2026-11-28 consolidated Quant dataset diagnostics written

- [~] ResearchDatasetDiagnostics recomputes session coverage and retrieval-time view from immutable snapshot/schedule; report includes source fingerprints, explicit observation/session statuses, supplied/visible/expected counts and all detected defects plus fixed unverified prerequisites. Missing calendar uses null expected count, not zero. No prices or account IDs in report; no input can declare research-ready. This is retrospective diagnostics, not a historical signal input or authorized backtest gate. Four deterministic tests written, not yet run.
- [ ] Next .\mvnw.cmd -q -Dtest=ResearchDatasetDiagnosticsTests,RetrievalOnlyResearchViewTests,ResearchSessionCoverageTests,UpstoxResearchCandleImporterTests,QuantCandleSeriesTests,SimpleMovingAverageTests test; record results and sync Q2/QL02. Existing source/provider/financial behavior unchanged; no bean/API/schema/network/model/order change. Earlier unfinished work/unrelated changes preserved.


## 2026-11-28 Q2 retrieval-time observation view verified

- [x] RetrievalOnlyResearchView and5tests passed. Before fetchedAt, zero bars visible; at/after fetchedAt, only the supplied immutable revision is exposed with snapshot/series fingerprints and exact prices. Candle end and series.asOf cannot backdate observation. A later retrieved revision cannot appear earlier or mutate old snapshots through this boundary. Both descriptive origin labels follow same policy. Publication times, revisions, corporate-action adjustment basis, rights/authenticity/calendar/coverage remain unknown/unverified; researchReady remains false.
- [x] cmd.exe /d /c '.\mvnw.cmd -q -Dtest=RetrievalOnlyResearchViewTests,ResearchSessionCoverageTests,UpstoxResearchCandleImporterTests,QuantCandleSeriesTests,SimpleMovingAverageTests,NseMarketSessionServiceTests,SettlementCalendarTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests test > target\quant-availability-tests.log 2>&1' returned Maven exit0:88tests/0failures/errors/skips. Fresh XML target/quant-availability-verification.json; log target/quant-availability-tests.log. Earlier83-test selection plus5new observation cases. cmd.exe git diff --check returned0 before final documentation sync.
- [x] Continued Q0 source review of MarketInstrument and MarketPriceHistory: listing identity/chart OHLCV fields do not encode original publication/revision or adjustment evidence. No actual data/feed rights inferred from these classes. Updated architecture/master/progress/QL02/resume, future AI explanation constraints, AI learning change log and overview/checklist. No personal topic completion.
- [~] Q2 and whole-repository audit remain incomplete. This is a strict observation-time boundary, not a complete provenance/authorization system or an integrated backtest gate. Later reconstructed-history research needs explicit distinct assumptions, not silent backdating. Next consolidate importer/session/observation evidence into one deterministic data-quality assessment, while continuing trusted-source/session/adjustment policy review before real data integration. Earlier core/helper/browser/device gaps remain open; unrelated changes preserved. No bean/API/schema/account/provider/model/order/deployment change. Owner dependencies remain only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-28 Q2 retrieval-time availability guard written

- [~] Added RetrievalOnlyResearchView and5deterministic tests. Snapshot revision is invisible before fetchedAt (inclusive observation boundary), never backdated to candle end or series.asOf. View retains immutable supplied bars/exact decimals and snapshot/series fingerprints. Both origin labels follow same rule; original publication/revisions, adjustment basis, rights/authenticity/calendar/coverage remain unverified. No caller flag can declare research-ready through this class.
- [ ] Verification pending: .\mvnw.cmd -q -Dtest=RetrievalOnlyResearchViewTests,ResearchSessionCoverageTests,UpstoxResearchCandleImporterTests,QuantCandleSeriesTests,SimpleMovingAverageTests,NseMarketSessionServiceTests,SettlementCalendarTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests test. Then update QL02/progress/architecture/checklist with actual evidence. No transport/API/schema/account/model integration; earlier core/helper/browser and unrelated working-tree changes preserved. Q0/Q2 incomplete, no live AI/deployment.


## 2026-11-28 Q2 supplied-session coverage verified

- [x] ResearchSessionCoverage +8deterministic tests implemented: explicit immutable instrument/version/interval/windows; strict order/nonoverlap/whole-second/window divisibility;1000session/10000expected-bar limits before expansion. Linear merge reports missing starts and unexpected/off-grid/closure starts, retaining original prices. Closed-window/asOf and identity/interval checks, exact10000bar boundary, immutability/fingerprint changes and absent-calendar unavailable state verified. A match certifies only agreement with supplied windows; historicalCoverageCertified/researchReady always false.
- [x] cmd.exe /d /c '.\mvnw.cmd -q -Dtest=ResearchSessionCoverageTests,UpstoxResearchCandleImporterTests,QuantCandleSeriesTests,SimpleMovingAverageTests,NseMarketSessionServiceTests,SettlementCalendarTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests test > target\quant-session-tests.log 2>&1' returned Maven exit0:83tests/0failures/errors/skips. Fresh XML evidence target/quant-session-verification.json (8coverage,8importer,6candles,6SMA,3live-session,21settlement-calendar,24provider,7history). cmd.exe git diff --check returned0 before final documentation sync; direct PowerShell wrapper status was inconclusive, not a failed code test.
- [x] Reviewed live-market/settlement-calendar source boundaries; neither is historical intraday session authority. Architecture/master/progress/QL02 learning/resume/overview/simple checklist updated. Personal learning remains Not confirmed. No Spring bean/API/schema/database/provider/model/order change or release acceptance.
- [~] User steered Quant continuation; earlier core/helper rendered/device/file-saving gaps remain open. Q0 whole-repository review and Q2 authorized datasets remain incomplete. Next review trusted historical-session/provenance adapter and adjustment/availability policy without guessing data or activating feeds; current compare-only contract cannot authorize backtests. No live AI or automated strategy. Unrelated working-tree changes and generated cache preserved; owner dependencies only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-28 Quant Q2 supplied-session coverage unit written

- [x] User steered continuation to QUANT_ENGINE_PROGRESS.md. Resume isolated Q2 data-quality work; earlier core/helper/browser gaps remain open and their changes preserved. Reviewed NseMarketSessionService live status vs ReviewedCalendar/SettlementCalendar date-based settlement semantics: neither supplies historical intraday sessions; no calendar reuse that guesses session hours or settlement dates.
- [~] Added ResearchSessionCoverage offline explicit-session schedule/comparison kernel and8synthetic tests. Immutable ordered whole-second windows, exact whole intervals, instrument/interval binding, closed-by-asOf,1000session/10000expected-bar bounds; merge detects leading/interior/trailing missing bars and off-grid/out-of-session extras without price filling. Schedule/series fingerprints recorded; absent schedule unavailable; even matching supplied schedule never certifies calendar/history/rights/research readiness. No Spring bean/API/network/schema/provider/model/order integration.
- [ ] Verification pending: .\mvnw.cmd -q -Dtest=ResearchSessionCoverageTests,UpstoxResearchCandleImporterTests,QuantCandleSeriesTests,SimpleMovingAverageTests,NseMarketSessionServiceTests,SettlementCalendarTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests test. Next inspect exact results, update architecture/learning/progress/checklist. No complete Q2 or whole-repository semantic audit claimed; owner dependencies remain only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-28 ordered checklist and local-helper guard verified

- [x] Added prominent next-to-deployment checklist in V3_SIMPLE_CHECKLIST.md with bold headings and short action lines for earlier core work, independent basic AI, Quant, AI+Quant, scoped paper automation/later features and final readiness. Preserves unresolved V3 backlog, scope decisions, canonical owner dependencies and no-deployment boundary.
- [x] Local helper now validates requested topic/local mode, bounded arrays/text, timestamps, exact money strings, status/availability and null/empty states before displaying/storing replies. Fixed status-only errors avoid reflecting server details; withdrawing consent clears in-memory replies. Existing cancel/unmount/account-key protections preserved. No backend runtime/API/schema/tool/model changes. Synthetic fixture updated to match public DTO; actual empty-account HTTP response exported only under ignored target for compatibility.
- [x] From frontend cwd: node --test src/api/*.test.mjs src/auth/*.test.mjs src/pages/Reports.test.mjs returned0:78tests/0failures/skips; npm.cmd run lint/build returned0. Logs target/agent-guard-tests.log, target/agent-guard-lint.log, target/agent-guard-build.log. Four new adversarial/valid/error response cases plus existing stale-request/render checks. No claim that protocol tests certify actual consent-click or browser layouts.
- [x] cmd.exe /d /c '.\mvnw.cmd -q -Dtest=AgentPortfolioApiTests,PortfolioReadToolTests,PortfolioAnalysisServiceTests,AgentFoundationTests test > target\agent-guard-backend.log 2>&1' returned Maven exit0:27tests/0failures/errors/skips (4HTTP,8read-tool,6analysis,9foundation). Fresh XML counts in target/agent-guard-verification.json. node scripts/check-agent-ui-contract.mjs target/agent-ui-contract/empty.json returned0; hash/shape evidence target/agent-guard-contract.json. Compatibility covers real serialized empty-account reply, not every possible holding state or rendered acceptance.
- [~] Earlier core/helper priority continues. Next review remaining executable local-helper application/privacy/accessibility gaps and close any demonstrated issues; report/helper rendered interaction, consent/account-switch/file-saving and relevant physical-device acceptance remain unverified. No denied browser retry, live AI/provider call, persistent strategy activation or deployment. Quant source and all unrelated working-tree changes preserved. Personal learner statuses unchanged; AI learning roadmap/progress docs synchronized. Owner dependencies remain only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-28 local-helper response/privacy guard written

- [~] Added validAgentReply bounded local-mode/topic/shape/status/availability validation before storing replies; fixed status-based errors replace arbitrary server messages. Consent withdrawal clears in-memory replies/errors. Existing stale/cancel/account-key request gates preserved. Four new deterministic response/error tests plus existing request/render cases; synthetic browser fixture aligned with actual DTO fields. Existing empty-account HTTP test now exports only synthetic response under ignored target/agent-ui-contract for cross-language compatibility. Backend runtime unchanged.
- [ ] Verification pending: frontend API/auth/report tests + lint/build; Maven AgentPortfolioApiTests,PortfolioReadToolTests,PortfolioAnalysisServiceTests,AgentFoundationTests; compare actual synthetic HTTP JSON with validator. No browser/model/provider activation; rendered/device acceptance stays unverified.


## 2026-11-28 simple release-path checklist added

- [x] Added prominent ordered checklist in V3_SIMPLE_CHECKLIST.md with bold AI/QUANT/AI+QUANT headings and short action lines: existing core/helper, independent basic portfolio AI, research foundations, controlled integration, scoped automation/later work and final candidate gates. Explicitly retains unresolved core backlog and canonical owner dependencies; no launch approval or blanket new release scope implied.
- [~] Next executable unit: local-helper response validation and sanitized errors. Current frontend accepts data.analysis without schema checks and displays arbitrary server message text; backend contracts reviewed to preserve local-only mode and supported incomplete states. No application changes in this documentation unit; no tests rerun. Existing74frontend/72selected Quant evidence remains historical/scoped.


## 2026-11-28 bounded JSON report download verified

- [x] Implemented frontend reportDownload.js + Reports.jsx explicit download button/private-file notice and six contract/resource-cleanup tests. Export revalidates current C1 shape, projects an explicit field allowlist, retains exact decimal strings/null, all loaded rows up to1000, selected direct OR grouped changes, coverage/truncation/unavailable scopes and fixed simulation/financial-scope warnings. No raw spread of extra metadata, account identifiers, totals calculation, new network call, browser storage or backend/security/schema/financial writer changes. Temporary Blob URL cleanup tested on success/failure.
- [x] From frontend cwd: node --test src/api/*.test.mjs src/auth/*.test.mjs src/pages/Reports.test.mjs exited0:74tests/0failures/skips; npm.cmd run lint and npm.cmd run build exited0. Logs target/report-download-tests.log, target/report-download-lint.log, target/report-download-build.log. No new dependencies. Existing backend tests not rerun: backend source unchanged by this unit.
- [x] Extended scripts/check-report-ui-contract.mjs with both download projections; node scripts/check-report-ui-contract.mjs target/c1-ui-contract/owned.json target/c1-ui-contract/uninitialized.json exited0 against preserved synthetic C1 MockMvc responses. Evidence target/report-download-contract.json contains hashes/shape only, no private payload printed. This reuses prior HTTP fixture evidence, not a fresh backend HTTP test run. git diff --check passed before final documentation synchronization.
- [~] JSON download implementation/protocol checks complete; actual browser save/open, rendered report/form/account-switch/accessibility/device acceptance remain unverified. No browser permission bypass or completed full-account reporting claim. Next review executable application/accessibility/privacy gaps in existing local portfolio helper, preserving mock/default-off mode; return to rendered report/download checks only when permitted. Further Quant expansion remains deferred per owner priority; prior Quant uncommitted changes/root generated cache preserved. No live AI/provider calls/deployment. Owner dependencies remain only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-28 bounded journal JSON download written

- [x] Reviewed impact: client-side explicit user download of existing validated C1 fields only, no new endpoint/auth/account selector/schema/financial writer or provider/model call. JSON preserves exact decimal strings/null and avoids spreadsheet formula interpretation. All loaded rows included, only selected direct/grouped cash alternative, explicit coverage/limits/unavailable scopes and private-file notice; no arbitrary response metadata exported.
- [~] Added reportDownload.js and six deterministic contract/resource-cleanup tests; Reports.jsx exposes download only with a loaded report and retains existing account/date/cancel clearing. Temporary Blob URL released after click or immediately on failure. Downloaded files are not erased by page clear. Verification pending; rendered browser/file acceptance not claimed.
- [ ] Next from frontend: node --test src/api/*.test.mjs src/auth/*.test.mjs src/pages/Reports.test.mjs; npm.cmd run lint; npm.cmd run build. Inspect actual sanitized C1 JSON compatibility using the export projection, then synchronize milestone. Existing Quant changes and untracked cache preserved. No live AI/deployment.


## 2026-11-28 owner steering: earlier core/helper work before more Quant

- [x] Reviewed current handoff/queue/deployment/checklist and report page source. C1 API and C2 page implementation are evidenced; C2 rendered/form/account-switch acceptance remains unverified, downloads absent, local portfolio helper broader app/accessibility/device acceptance incomplete. No repeat of completed reporting cost matrices warranted. No task breakdown found supporting the referenced15-hour estimate in the reviewed current planning documents; do not promise it as current effort.
- [~] User requests unfinished earlier work take priority before further Quant expansion. Preserve tested offline Quant source and uncommitted work; no rollback/restart. Basic portfolio AI can use existing portfolio tools independently of Quant. Quant-backed strategy/backtest AI needs tested dataset/strategy/backtest/result contracts, not every long-term Quant feature.
- [ ] Next unblocked unit: inspect bounded journal-report download requirements and prepare/implement safe delivery of only validated existing C1 fields, with explicit incomplete-history/row-limit warnings and no invented full-account totals. Keep C2 rendered acceptance first when approved browser access becomes available; do not retry denied browser control. Then close executable local-helper validation gaps before resuming Quant expansion. Concrete export impact review precedes code; preserve permissions/no financial writes. Live-provider setup remains a separate canonical process, not enabled by this reorder.
- [x] Updated simple checklist/overview/master priority clarification. Documentation-only steering unit: no application code changed or tests rerun; existing72selected Quant/import regressions remain scoped historical evidence. No live AI/model, provider calls, automation or deployment. Owner dependencies remain exclusively DEPLOYMENT_CHECKLIST.md.


## 2026-11-28 Q2a offline response importer verified

- [x] Added UpstoxResearchCandleImporter and eight deterministic synthetic tests. Strict bounded JSON/exact decimals/offset instants, closed minute/hour bars, monotone reversal without mixed-order repair, duplicate/overlap rejection, gap visibility, immutable snapshot/raw/canonical fingerprints and sanitized errors verified. No provider HTTP, credentials, bean, endpoint, schema, financial writes or AI tool registration.
- [x] cmd.exe /d /c '.\mvnw.cmd -q -Dtest=UpstoxResearchCandleImporterTests,QuantCandleSeriesTests,SimpleMovingAverageTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests,PortfolioAnalysisServiceTests,AgentFoundationTests,PendingCreditPreparedTests,WalletConcurrencyTests test > target\quant-import-tests.log 2>&1' returned Maven exit0. Fresh XML:72tests/0failures/errors/skips. Eight new importer cases plus64prior selected regressions. Evidence target/quant-import-verification.json; git diff --check passed before final doc synchronization.
- [x] Quant architecture/master/progress/learning/resume and AI learning change log updated; simple checklist/overview synchronized. QL02 remains Not confirmed. Official Upstox V3 schema reviewed; source origin/hash does not establish rights, publication time, authenticity or research readiness.
- [~] Q2 remains partial. Next continue Q0 source/doc/test audit, define reviewed dataset/session/adjustment/point-in-time provenance and trusted authorized transport before real data integration. No backtester, Quant UI, live AI or automated strategy enabled. Existing browser acceptance restriction and untracked generated root cache unchanged; owner dependencies remain exclusively DEPLOYMENT_CHECKLIST.md.


## 2026-11-28 Q2 offline provider-response import written

- [~] Continued Q0 review of Upstox chart parser: offset discarded into LocalDateTime, display sorting/deduplication and mutable entities are unsuitable as research provenance. Added isolated UpstoxResearchCandleImporter (no bean/API/network/schema) with bounded strict JSON, exact decimals/offset instants, closed fixed minute/hour bars, monotone-only reversal, duplicate/overlap rejection, immutable snapshot/raw and canonical hashes and explicit uncertified rights/adjustments/calendar/coverage/availability. No real data obtained or authorized by this contract.
- [~] Eight deterministic importer tests written, verification pending. Q2 remains partial: authorized transport, durable versioning, reviewed sessions/adjustments and availability still absent. Whole-repository semantic audit remains in progress; charts/accounts/mock AI unchanged.
- [ ] Next run .\mvnw.cmd -q -Dtest=UpstoxResearchCandleImporterTests,QuantCandleSeriesTests,SimpleMovingAverageTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests,PortfolioAnalysisServiceTests,AgentFoundationTests,PendingCreditPreparedTests,WalletConcurrencyTests test; inspect results, update learning/architecture/progress/checklist. No live AI model is connected.


## 2026-11-28 Quant foundation source checkpoint saved

- [x] Unified Quant/core/AI documents, audit tooling and offline candle/SMA foundation committed asad900d4 and pushed to origin/work/v3-progress-20261127. Exact21staged blobs reviewed0secret indicators; staged whitespace/local links passed.64selected tests passed as above; no test rerun for final documentation checkpoint. Existing generated node_modules cache remains untracked/excluded.
- [~] Resume Q0 detailed source/doc/test review and Q2 versioned authorized dataset/provenance contract. Java-first isolation remains provisional, no complete whole-repository semantic audit claimed. Existing paper accounts/security/reporting/local mock AI preserved; no real orders, provider/model calls, retained DDL or deployment. Quant learning topics await learner confirmation. This checkpoint is part of the same upload unit.

## 2026-11-28 Quant candle/SMA foundation verified

- [x] .\mvnw.cmd -q -Dtest=QuantCandleSeriesTests,SimpleMovingAverageTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests,PortfolioAnalysisServiceTests,AgentFoundationTests,PendingCreditPreparedTests,WalletConcurrencyTests test through cmd.exe returned Maven exit0:64tests/0failures/errors/skips. Six candle +six SMA cases, existing provider/history/local-AI/portfolio/policy/wallet regressions. Log target/quant-sma-tests.log; fresh counts target/quant-sma-verification.json. Earlier58-test foundation evidence remains separate. No strategy returns/capacity measured.
- [x] Offline bounded immutable candle validation and SMA complete within declared synthetic contract only: chronological closed bars, descriptive gaps/no history certification, canonical digest, complete-window mean/warmup/gap reset, exact sum/one-step rounding, bar-end availability and prefix invariance. No Spring bean/API/dependency/schema/provider/model/order integration. Personal QL topics remain Not confirmed.
- [~] Seven requested Quant docs and unified core/AI/Quant direction synchronized to tested scope. Static inventory is525selected tracked files at initial snapshot, not a complete semantic audit; remaining detailed class/doc/test review must precede actual provider/storage/order integration. Next Q0continued review and Q2 authorized versioned dataset/provenance contract; other indicators/backtests/metrics/jobs/automation remain planned. Existing C2 browser restriction and root generated cache unchanged; all owner dependencies exclusively DEPLOYMENT_CHECKLIST.md. Final doc/staged review/upload next.

## 2026-11-28 SMA learning/architecture checkpoint

- [x] Documented exact SMA formula, rolling algorithm/complexity, one-step12decimal rounding, available-at bar end, prefix invariance and conservative gap warmup reset in Quant learning/architecture/master docs. This is not a calendar-aware daily indicator or measured performance. QL03 personal learning remains Not confirmed. Q1six tests/58selected verification recorded; current SMA suite still running.
- [~] Next inspect exact results, set only evidenced progress/resume claims, sync main checklist/overview and audit links/working tree. Detailed whole-repository review still in progress; no false global audit completion or live AI/provider activation.

## 2026-11-28 offline SMA implementation/tests written

- [~] Added SimpleMovingAverage pure Java kernel, immutable status/value/time points, bounded1–1000window, exact rolling sum and only final12decimal HALF_EVEN division, O(n) work/O(window) working memory plus bounded output. Complete-window warmup and conservative gap reset are explicit; no model/order/calendar claim. Six independently expected/prefix-invariance/gap/precision/period/immutability tests written.
- [ ] Next QuantCandleSeriesTests+SimpleMovingAverageTests+existing focused provider/portfolio/AI/wallet regressions. No runtime bean/API/schema/provider requests or new dependencies; user learning not marked complete.

## 2026-11-28 Quant foundation verification recorded / next offline indicator

- [x] Focused .\mvnw.cmd -q -Dtest=QuantCandleSeriesTests,UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests,PortfolioAnalysisServiceTests,AgentFoundationTests,PendingCreditPreparedTests,WalletConcurrencyTests test returned Maven exit0:58tests/0failures/errors/skips. Six new Quant cases plus existing provider/history/portfolio/local-agent/prepared-policy/wallet concurrency regressions; target/quant-foundation-verification.json and target/quant-foundation-tests.log. No live provider/model/account calls. Broad semantic audit remains unfinished.
- [~] Initial exact SMA kernel is an independent synthetic-data Q3a subunit; authorized-data adapters remain Q2, not skipped for actual research. No existing SMA/EMA/RSI implementation found by word-boundary scan of main Java/frontend sources. Policy: complete-window mean of closes,12decimal HALF_EVEN output, explicit warmup, availability at bar end, reset at noncontiguous input; no guessed calendar coverage or fills. Next implementation/tests and corresponding learning/architecture evidence. No service/API/DB/dependency/financial writer changes.

## 2026-11-28 unified roadmap/learning synchronization

- [x] Linked Quant master/architecture/AI/progress/learning into V3 plan/inventory, overview/checklist and README; corrected obsolete README deployment-first sentence. User's new reasonable-development autonomy recorded without enabling deployment/payments/real orders or erasing old evidence. AI roadmap change log and A02/L03/A03/S01/S02 implications updated; no personal topic completion, provider or Quant tool registration.
- [~] Quant six-test/provider/AI/accounting regression command still running; first source audit remains explicitly incomplete. Q1 type is not an indicator/backtest/platform completion. Next inspect exact results, fix failures, synchronize tested status and review staged artifacts excluding existing cache.

## 2026-11-28 Quant expansion authorized / initial offline unit written

- [x] User authorized unified Quant/AI/core planning and reasonable independent implementation; no paid services, real-money orders, destructive operations or external deployment. Existing live AI remains unimplemented, while repository has reusable mock/read-only AI foundations; preserve them rather than restart. New permission supersedes earlier need to re-ask for routine architecture/API/schema decisions within this authorized scope; existing security/data-preservation/deployment boundaries remain.
- [~] Broad static tracked inventory525files/305Java/24Markdown via scripts/audit-quant-repository.mjs; fingerprints/headings target/quant-repository-audit.json. This is not complete semantic review. Key data/provider/AI/calendar/accounting/reporting interfaces inspected; detailed whole-repository review remains in progress. Ignored credentials/scratch/untracked caches untouched.
- [~] Added seven requested Quant documents: provisional unified phases/Java-first boundaries, controlled AI tools (not registered), progress/evidence, learning guide with stable QL01–08 and canonical owner-action pointer. Added isolated QuantCandleSeries and6test methods: bounded immutable exact OHLCV, closed/asOf/order/interval checks, descriptive gaps/no coverage certification and canonical digest. No Spring bean/API/DB/network/order/AI call. Tests not yet run.
- [ ] Next focused Quant tests and existing provider/history/portfolio/agent/financial regression tests; update progress/learning evidence and source audit. No implementation/full-audit/release or personal learning completion implied by planning. Resources reviewed: official Upstox V3, NIST assumptions, CFA validation (links in Quant plan). No course enrolment/key/setup needed now.

## 2026-11-28 response contract source saved / documentation wording corrected

- [x] C2 response hardening and C1synthetic JSON compatibility source committed asa1a5105; exact11staged blobs scanned0secret indicators and whitespace passed. Final application evidence68frontend tests/lint/build +9HTTP tests and actual JSON contract comparison remain valid.
- [x] Initial documentation QA rejected replacement checkpoint wording because it requires an explicit "No live AI model is connected" sentence; restored that clear boundary and reran node target/check-reporting-docs.mjs successfully. This is documentation wording only; no tests rerun. Browser permission and generated untracked cache limitations unchanged. Final checkpoint upload belongs to same unit; next rendered C2 acceptance when access permits.

## 2026-11-28 C2 response boundary and real C1 JSON verified

- [x] From frontend cwd, node --test src/api/*.test.mjs src/auth/*.test.mjs src/pages/Reports.test.mjs:68passed/0failures/skips; npm.cmd run lint/build exited0. Logs target/c2-response-final-tests.log,c2-response-final-lint.log,c2-response-final-build.log. Validator rejects malformed rows/amounts/statuses/scopes/date/ordinal contradictions, fabricated complete totals and numerical changes under limited evidence; matches submitted range; valid saved fractional timestamps remain accepted.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=ReportApiTests test > target\c2-api-contract-tests.log 2>&1" returned Maven exit0:9HTTP tests/0failures/errors/skips. Synthetic owned/uninitialized JSON exported only under ignored target/c1-ui-contract; no cookies/principal/source IDs. node scripts/check-report-ui-contract.mjs target/c1-ui-contract/owned.json target/c1-ui-contract/uninitialized.json passed; SHA/shape evidence target/c2-ui-contract-verification.json. Production frontend validator accepts actual C1 serialized responses. This is HTTP/data compatibility, not rendered acceptance.
- [x] git diff --exit-code 212d63e -- src/main passed: backend runtime unchanged. No schema/auth/financial calculation/data writes introduced. Canonical browser dependency unchanged; no denied browser retry. Existing cache left untracked/excluded. Overview/simple checklist/inventory/semantics synchronized; final docs/staged review/push next.
- [~] Resume pending C2 browser layout/form/cancel/account-switch rendered acceptance when permitted; exports/full account totals/device/production capacity and live AI remain unfinished. No deployment or owner action outside DEPLOYMENT_CHECKLIST.md.

## 2026-11-28 C2 guard verified / real API JSON compatibility unit written

- [x] Final frontend API/auth/markup suite68passed; lint/build exited0 after fractional saved-timestamp compatibility fix. Logs target/c2-response-final-tests.log,c2-response-final-lint.log,c2-response-final-build.log. Invalid row/summary/range values rejected before render; valid unavailable and exact-decimal states retained. No browser retry.
- [~] Added sanitized synthetic JSON export to existing owned/uninitialized MockMvc cases (target/c1-ui-contract/*.json) and scripts/check-report-ui-contract.mjs using the actual production frontend validator. Source contents/cookies/principal/internal IDs are not printed; output only hashes/shape. This tests the language boundary without browser automation; no production backend change.
- [ ] Next run ReportApiTests then contract comparator; update evidence/checklist and upload. New compatibility result pending, existing90backend snapshot historical. No schema/financial/auth/API contract changes, deployment or live AI.

## 2026-11-28 C2 response guard initial verification / timestamp compatibility

- [x] Existing frontend API/auth/markup suite67passed, lint/build exited0 after deep response validation (target/c2-response-tests.log,c2-response-lint.log,c2-response-build.log).
- [~] Reviewed timestamp compatibility: C1 request boundaries are whole seconds but saved row/opening Instant values can have fractional precision. Accept valid1-9fractional digits for saved timestamps while keeping response/request boundaries whole seconds and exact range matching. Added a regression case. Next rerun changed frontend selection/lint/build; no backend/schema/API change or browser permission retry.

## 2026-11-28 C2 response validation hardening written

- [~] Strengthened validReport from array-presence checks to explicit current C1 field/range/coverage/limit/row/summary/unavailable-scope validation. Reject null/object rows, invalid money/types, ordinal/date/scope/status contradictions and numerical summaries under truncation/uninitialized flags; compare response range to submitted range. No backend contract, calculation or auth policy change; invalid payload follows existing generic error path.
- [~] Added adversarial response cases plus valid exact-decimal/zero and unavailable-limited cases. Next focused tests and existing frontend regressions/lint/build. No browser permission retry or rendered/device acceptance claimed; no deployment/live AI.

## 2026-11-28 isolated report display fixture ready / rendered check blocked

- [x] node --check scripts/serve-report-results-fixture.mjs passed. Loopback HTTP checks passed8complete/unavailable/empty/truncated x320/960variants, invalid scenario safely falls back without reflecting injected text, and Vite JSX transform returns200. Evidence target/c2-render-fixture-verification.json explicitly renderedAcceptance=false. Stopped only node process running our fixture script; no server intentionally left running.
- [x] git diff --exit-code c4d9d98 -- frontend/src src/main passed: application/backend unchanged, earlier63frontend/lint/build and90backend evidence remains scoped/historical. New fixture is standalone, not imported into application, with no backend/auth/provider. No browser/API tests claimed from HTTP fixture checks.
- [~] C2 rendered acceptance blocked by explicit Chrome computer-use denial plus unavailable browser-access host. Enable approved browser control or supply operator-observed results to resume; dependency exclusively in DEPLOYMENT_CHECKLIST.md. Do not bypass permission with another browser driver. Next inspect production renderer desktop/320px and missing/truncated states, then full form/cancel/account-switch interactions separately. UI remains partial; exports/real devices/production capacity/live AI unfinished.

## 2026-11-28 rendered browser permission unavailable

- [ ] CUA inventory reported browser-access host unavailable. Native Chrome selection then explicitly returned "Computer Use was not approved to use Google Chrome". No browser page opened or rendered check completed. Do not retry through another automation channel or bypass permission. Existing markup tests do not replace this missing evidence.
- [~] Continue independent fixture code QA: restrict fixture scenario query to explicit allowlist (no arbitrary reflected HTML); verify compile/lint/source parity and stop only owned fixture server. Browser acceptance remains pending; operator/browser access dependency stays exclusively DEPLOYMENT_CHECKLIST.md. No protected account/device action or financial change.

## 2026-11-28 synthetic rendered result fixture written

- [~] Added explicit loopback-only Vite fixture runner and renderer entry, loading production ReportResults/CSS with made-up complete/unavailable/empty/truncated cases at960/320iframe viewports. No backend, auth session, user data or model. Browser-access host inventory unavailable; native Chrome UI remains available. Fixture tests result display only, not form/network/account-switch or full-app authentication.
- [ ] Next inspect fixture via native browser without safety/auth bypass; capture only observed layout states. Browser/device/full interaction acceptance remains partial. No application runtime/financial/schema changes.

## 2026-11-28 C2 source saved / rendered acceptance next

- [x] C2 presentation/tests and synchronized documentation committed as0fe0933 and pushed to origin/work/v3-progress-20261127. Exact15staged blobs scanned0secret indicators, staged whitespace/docs QA passed;63frontend tests, lint/build pass as above. Backend unchanged. No main/release promotion, public deployment or live AI.
- [~] Resume synthetic rendered browser acceptance of /reports (range submit/cancel/clear, account switch/stale response, unavailable/zero/truncation, desktop/narrow keyboard layout); do not claim physical-device acceptance from markup tests. Root node_modules temporary test caches remain untracked after automatic cleanup review rejected removal with "blocked by policy"; excluded from commit. No bypass attempted. Exports/full-account totals remain unfinished. This documentation checkpoint is part of the same upload unit.

## 2026-11-28 C2 frontend verification checkpoint

- [x] From frontend cwd: node --test src/api/*.test.mjs src/auth/*.test.mjs src/pages/Reports.test.mjs exited0;63tests/0failures/skips (target/c2-regression-corrected.log). Final focused5, frontend lint/build already pass after direct renderer extraction. Prior root-cwd failures and stalled Vite attempt remain unaccepted history; corrected command completes. git diff --exit-code 0842279 -- src/main src/test passed: backend unchanged.
- [~] C2 protected report page implemented and protocol/static markup checked; browser layout, keyboard/network interaction and actual account-switch/device rendered acceptance remain pending. No CSV/export, new backend policy/contract, schema, financial writer, AI or deployment change. Next synthetic rendered browser acceptance when available; owner-dependent protected/device acceptance stays canonical only. Overview/checklist/inventory/semantics synchronized. Generated root test cache remains untracked because cleanup was policy-blocked; exclude it from upload.

## 2026-11-28 C2 broader test invocation corrected / cleanup blocked

- [~] Repository-root frontend regression invocation:61/63passed; existing AgentConversation/LegalPages SSR tests failed because their Vite roots use process.cwd() and could not resolve /src/pages. Correct invocation must use frontend working directory. No passed broader regression claimed yet.
- [~] Automatic approval review rejected generated root node_modules cache cleanup with only "blocked by policy"; no cleanup command ran. Leave the two previously inspected task-created .vite-agent-tests/.vite-legal-tests temporary package.json caches untracked, exclude from source commit, do not bypass review. Frontend dependencies/unrelated files remain untouched.
- [ ] Next rerun same63tests from frontend; final source unchanged. Browser/device acceptance remains pending.

## 2026-11-28 C2 direct markup/final frontend checks passed

- [x] Final node --test frontend/src/api/reportPresentation.test.mjs frontend/src/pages/Reports.test.mjs:5passed/0failures/skips. Direct React result renderer verified unknown/null-zero display, safe unknown action label, incomplete/history language and local paging. Frontend npm.cmd run lint and npm.cmd run build both exited0 after renderer extraction (logs target/c2-final-tests.log,c2-final-lint.log,c2-final-build.log).
- [~] Next existing API/auth frontend regression tests and docs/checkpoint upload. C2implemented with protocol/static-markup checks only; interactive browser layout/keyboard/account-switch acceptance and devices remain pending, exports absent. Backend C1 unchanged/no financial/auth/schema/API changes; no deployment/live AI.

## 2026-11-28 C2 stalled SSR harness corrected

- [~] Vite SSR server-based test did not complete; not accepted. Identified/stopped only node processes whose command lines named our Reports.test.mjs. Extracted the pure result renderer to ReportResults.js using React createElement, so the same production renderer can be tested directly by react-dom/server without a Vite server. Added keyboard-focusable scroll region. No authentication/browser prompts or unrelated processes touched.
- [ ] Next direct markup/presentation tests and final lint/build; previous4pure tests and earlier lint/build are historical pre-extraction results, not final acceptance. Rendered browser/device checks remain pending.

## 2026-11-28 C2 initial verification passed / markup test added

- [x] Four presentation/request tests passed; frontend npm.cmd run lint and npm.cmd run build exited0. Includes exact large-money strings/null-zero, strict UTC/date range and aborted/superseded request checks. No backend changes.
- [~] Added Vite SSR result-markup test for unknown action hiding, unavailable versus zero, explicit incomplete/history language and50-row local paging. This is protocol/static markup evidence, not browser layout/keyboard/device acceptance. Next run markup+presentation tests, lint final test source, update checklist and upload checkpoint; rendered acceptance remains pending.

## 2026-11-28 C2 page/presentation unit written

- [~] Added protected /reports lazy route and Portfolio link, manually submitted UTC form, no automatic GET, cancel/clear/date-edit/unmount/account-key cleanup with request gate, exact string money, bounded local50-row pages, alternative direct/grouped cash display and explicit missing/truncated/history warnings. No API/schema/auth rules/financial calculations/export/AI changes. Four pure presentation/request tests written; rendered page acceptance not claimed.
- [ ] Next run focused tests plus frontend lint/build, fix issues, assess component rendering and limitations. Current frontend state not yet verified. Backend90-test C1 snapshot unchanged.

## 2026-11-28 C2 presentation impact reviewed / implementation starting

- [x] Reviewed existing protected layout/routes, Portfolio, shared credentialed API client, auth identity and C1 DTO. User continuation applies to this reversible presentation unit: protected /reports page linked from Portfolio, manual UTC range request only, existing C1API/no backend contract or financial/auth/schema changes. C1 approval remains its own scope; this is not deployment/export authorization. No new disruptive policy/security change identified requiring another approval.
- [~] Implement UTC form, abort/stale/account-switch cleanup, exact decimal-string display, alternative direct/grouped views, bounded local paging and explicit unavailable/truncation/error states. Next focused presentation/request tests, lint/build and honest separation of protocol versus rendered/device acceptance. No AI change.

## 2026-11-28 C1 saved source checkpoint

- [x] Verified C1 implementation/tests and synchronized7documents committed as1a36c9e and pushed to origin/work/v3-progress-20261127. Exact13staged blobs reviewed with0secret indicators; staged whitespace and documentation QA passed.90selected tests passed as recorded above. Main untouched; no deployment or live AI.
- [~] Resume at C2 report-page impact assessment, using the approved immutable journal API; C1scope is complete, report screen/export and full-account totals remain unfinished. No user action or approval outside DEPLOYMENT_CHECKLIST.md. This documentation checkpoint belongs to the same upload unit; no further app test rerun needed for documentation only.

## 2026-11-28 C1 report API verified

- [x] Implemented approved GET /reports/journal-period with principal-only ownership/active account, strict singleton from/to keys and whole-second UTC range, existing REPORT_JOURNAL10identity/30source/900s limiter before one reader call, explicit immutable/redacted external DTO and early scoped no-store filter. Financial read snapshot/calculations remain existing JournalPeriodService; normal authentication activity/security request-event writes are expected. No financial writer or schema change.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=ReportApiTests,JournalPeriodReportMapperTests,SecurityIntegrationTests,JournalPeriodServiceTests,PeriodChargeAdapterTests,GroupedJournalChangeSummarizerTests,SelectedJournalChangeSummarizerTests,FreshSchemaTests test > target\c1-regression-tests.log 2>&1" returned explicit Maven exit0:90tests/0failures/errors/skips, fresh suite counts target/c1-regression-verification.json. Includes9HTTP/6mapper/37existing security cases. Earlier focused15passed; initial11/12failure was corrected test expectation for existing suspended-session401, not an auth policy change.
- [x] Existing session401/locked423/inactive denial, malformed/duplicate/injected identity/range400, identity/source429before-financial-read/Retry-After, success/error no-store, decimal-string precision, unknown-action/reason redaction, verified-zero versus unavailable, composite alternative/truncation and sanitized500 pass. Actual HTTP GET preserves holdings/legacy orders/paper tickets/fills/open reservations/accounts/journal; one expected security request event recorded. No account initialized merely by a read.
- [x] git diff --exit-code 02eaa24 -- src/main/java/com/example/investsmart/settlement src/main/resources/db deploy/mysql-init passed: reader SQL/financial internals/schema unchanged. Existing scoped MySQL snapshot/restart/restore evidence remains historical for unchanged internals; no new MySQL execution or rendered/device acceptance claimed. C1 repository/API-test scope complete; CORE-05-C overall partial.
- [~] Next C2 report-page implementation-impact assessment using this bounded DTO, with exports a later unit; no screen/export implementation inferred from C1 approval. Overview/simple checklist/inventory/semantics and canonical approval evidence synchronized. Final docs/whitespace/staged-secret review and progress-branch upload next. No retained DB, deployment, public launch, live AI or learner-status change.

## 2026-11-28 C1 focused API/mapper verification passed

- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=JournalPeriodReportMapperTests,ReportApiTests test > target\c1-boundary-tests.log 2>&1" returned explicit Maven exit0. Fresh6mapper+9HTTP tests:15passed/0failures/errors/skips. Suite counts target/c1-boundary-verification.json. Financial tables (holdings, legacy orders, paper tickets/fills, open reservations, accounts and journal) equal before/after HTTP GET; only expected security request event added. Existing session401/423, identity/source429before-reader, unknown data/null-zero/precision/redaction, sanitized500and no-store tests pass.
- [~] Next existing security/report-reader/mapping regressions; no schema/financial reader SQL changed. C1 overall partial until regression review; no rendered UI/device acceptance, retained DDL, deployment or live AI. Overview/checklist/inventory/semantics will be synchronized to final regression milestone.

## 2026-11-28 C1 first verification and additional boundary tests

- [~] Initial focused Maven command exited1:11/12 assertions passed; only failure expected403for suspended session, existing authentication filter correctly returns401. Corrected test to existing401 contract (no production auth relaxation). Added locked423/no-store and cross-identity source429before-reader tests, populated holdings/legacy orders/paper fills/open reservation/account/journal before/after equality, and unknown summary-reason redaction/unavailability. Mapper now refuses amount eligibility when a summary reason is outside its allowlist.
- [ ] New selection6mapper+9HTTP tests not yet verified; next rerun focused classes then affected existing security/reader tests. No schema or financial writer changes. No UI/export/deployment/live AI.

## 2026-11-28 C1 endpoint/DTO/filter and tests written

- [~] Added ReportController, explicit immutable JournalPeriodReport, sanitized mapper and report-only no-store filter before authentication. Principal/active-account ownership, exact from/to singleton query allowlist, UTC whole-second/bounds checks, existing REPORT_JOURNAL limiter before one reader call. Mapper excludes internal IDs/fingerprints/source proofs, uses exact decimal strings, null/zero and separate direct/grouped scopes; complete account scopes always unavailable. No SQL/schema/financial writer changes; limiter retains normal security-event writes.
- [~] Added5mapper integration cases and7full-filter HTTP cases for auth, selectors/duplicates/ranges, ownership/redaction/cash preservation, uninitialized state, quota ordering/Retry-After, inactivity and sanitized500. Tests not run yet. Next focused Maven compile/test, fix failures, extend locked/session/source quota and API financial preservation evidence as needed. Approval recorded/canonical request removed; no UI/export/deployment/live AI.

## 2026-11-28 C1 API implementation explicitly approved

- [x] User replied "Approve C1 report API and tests." Approval covers the reviewed principal-owned GET /reports/journal-period, external DTO/mapper, existing security-event request limiter and API/reader tests. This records approval completion before removal from canonical open requests. Screens/exports, deployment, retained DDL and live AI remain outside scope.
- [~] Starting constructor-injected endpoint/mapper/no-store boundary and focused tests; implementation and verification pending. No financial writer or schema change planned.

## 2026-11-28 CORE-05-C1 impact assessment prepared

- [x] Scoped Markdown/status QA and git diff --check passed; no application tests needed/run for this documentation-only assessment. Read current controller/authentication, JournalPeriodService and external-summary candidates. Concrete route, strict range/query allowlist, DTO field/redaction/null-zero/precision contract, no-store/error behavior, existing per-identity/source900s limiter with normal security-event writes, financial snapshot boundary and acceptance tests documented in CORE05_REPORTING_SEMANTICS.md under CORE-05-C1. Source-inspection/design evidence only; no implementation or new tests run.
- [~] This is a new financial-data API exposure and request-security activity, so the canonical pre-change API-contract/security impact rule applies; index approval did not authorize this endpoint. Open approval recorded exclusively in DEPLOYMENT_CHECKLIST.md after completing reviewable proposal. Next implement C1controller/DTO/mapper/tests only after scoped approval; screens/exports remain later. Existing accepted reporting matrices are not rerun for a documentation unit. No deployment/retained DB/live AI/learner change.

## 2026-11-28 bounded reporting cost acceptance review complete

- [x] B-G06 accepted within its specified isolated synthetic query-cost scope: all four listed check groups measured, original matching CPU remediated with full-proof equivalence, actual approved user/time indexes verified across populated migration and indexed-from-start matrices, managed/fresh/runtime parity and recovery checked. node scripts/check-report-index-evidence.mjs target/core05bg06-prepared-match-cost.json target/core05bg06-indexed-matrix-cost.json passed again; review output target/reporting-acceptance-review.json. git diff --exit-code 429fb1e -- src/main src/test deploy/mysql-init passed: measured runtime/schema/test sources unchanged since verified index snapshot. No application/database tests rerun for this review; historical13local/50MySQL and matrix2/capture2 evidence retained with original exit-code caveat.
- [x] Finite acceptance rationale: bounds/batches/overflow and raw/unknown proof invariants hold; source selection one-row ranges remain stable at100/2000unrelated rows; full157query/output shapes match across index modes; matching preparation included in comparisons; mixed2second/366day and two-identity correctness checks retain balances. No absolute latency SLA inferred. Specification explicitly excludes long release-capacity testing, so that separate gate is not used to keep B-G06 indefinitely open.
- [~] CORE-05-B2 broader report-delivery/full-account scope remains partial. Next CORE-05-C concrete implementation-impact assessment for a bounded authenticated read-only journal report API/DTO, then screens/exports in separate units. No endpoint implementation authorized by this review; do independent design/source inspection before presenting any new approval requirement. Owner dependencies exclusively DEPLOYMENT_CHECKLIST.md. Production capacity, retained DDL, public deployment, complete account expenses/P&L/history and live AI remain unaccepted. Overview/checklist/semantics/inventory synchronized; final documentation QA and checkpoint upload next.

## 2026-11-28 evidence growth guard / final verification

- [x] Added explicit100/2000foreign-history pair requirement so two equal reports cannot substitute duplicated small-history samples. New adversarial CLI case passes. node --test scripts/check-report-index-evidence.test.mjs scripts/check-report-cost-evidence.test.mjs:9passed (4index comparison +5shared validator),0failures/skips. Actual preserved MySQL report pair accepted again; output target/report-index-reproducible-verification.json. No database workload rerun.
- [x] Scoped documentation local-link/status QA and git diff --check passed. Reproduction guidance/checklist/overview reflect the new repository tool and4comparison tests. Source measurements and index approval scope unchanged; no live AI or deployment.
- [~] Next bounded reporting acceptance review remains open; production-capacity and full-account-report limitations preserved. Saving reviewed tooling/doc checkpoint to existing GitHub progress branch; no main/release promotion.

## 2026-11-28 reproducible index comparison verified

- [x] node --test scripts/check-report-index-evidence.test.mjs:3passed. CLI fixtures cover a valid scoped comparison, changed outputs, absent scenarios, incorrect nonunique/order definitions, missing executed range evidence and secret-safe malformed JSON rejection. Tool never authenticates source or promotes performanceAcceptance.
- [x] node scripts/check-report-index-evidence.mjs target/core05bg06-prepared-match-cost.json target/core05bg06-indexed-matrix-cost.json accepted both preserved actual MySQL reports; output target/report-index-reproducible-verification.json. Both157observations/471samples/42readers retain equal statement/output/guard/parallel shapes and approved one-row ranges. No database or old matrix rerun needed for this read-only tooling unit.
- [~] Reproduction guidance and overview/simple checklist/inventory synchronized. Next remaining bounded reporting acceptance review; larger-scale/production capacity and complete reports remain unverified, with owner dependencies only in DEPLOYMENT_CHECKLIST.md. No API/schema/AI/deployment changes. Final scoped whitespace/docs QA and reviewed GitHub upload pending.

## 2026-11-28 reproducible index evidence tool unit written

- [~] Promoted actual managed-index report comparison from ignored target helper into scripts/check-report-index-evidence.mjs with two explicit local JSON input paths, no report file mutation and generic secret-safe error output. Verifies report structure, equal statement/output/guard/parallel shapes, approved nonunique column order and actual narrow one-row user-time ranges across foreign-history growth. Structural evidence only; performanceAcceptance remains false.
- [ ] Tests and actual report comparison pending. Next CLI regression cases for malformed JSON/contract changes and actual preserved reports, then synchronize reproduction guidance and checkpoint/push. No production source/schema/deployment/AI change; earlier index tests remain applicable.

## 2026-11-28 source checkpoint / GitHub retry succeeded

- [x] Committed approved migration, baselines, tests and synchronized documentation as429fb1e. Exact16staged blobs scanned with0secret indicators; staged whitespace passed. Local Markdown/status and normalized old-migration/baseline checks passed. No app test rerun for this upload checkpoint.
- [x] Initial git push failed because github.com could not resolve; one retry succeeded and pushed source429fb1e plus checkpoint0d78fd4 to origin/work/v3-progress-20261127. No transport workaround or remote configuration change. This documentation correction is part of the same upload unit. Next bounded reporting acceptance review; no retained DDL/deployment/live AI authorized.

## 2026-11-28 approved reporting index work verified

- [x] Approval scope implemented: new20261127_reporting_period_indexes.sql and identical fresh/runtime baselines;17older normalized migration checksums unchanged. Local13tests and enabled MySQL/recovery50tests passed with recorded exit0 (27-Nov). Populated financial rows/four report DTOs, replay/checksum/APPLIED state, partial-failure refusal, schema parity and restart/restore assertions pass.
- [x] Resumed verification of27-Nov dedicated matrix results: fresh Surefire ReportingQueryCostMySqlTests2 + ReportingQueryCaptureTests2, zero failures/errors/skips; cost suite137.399s. Both reports generated27-Nov20:07/20:08 after invocation, one managed migration A/B on populated fixture and one entire matrix indexed from start. Original exec handle expired overnight; its exit code is not recoverable, so no command exit0 claimed for that invocation. No Java process or labeled synthetic test container remains.
- [x] node target/verify-managed-report-indexes.mjs passed28-Nov:157observations/471query samples/42reader shapes each, statement/output shapes, cardinalities, guard and parallel cases equal, approved nonunique catalogs present. Finance/fill narrow selections use approved one-row range scans with100and2000unrelated rows and after actual migration. Financial row/full DTO equality is asserted in Java before/after migration and replay. SHA, handler observations and exact scope target/report-index-cost-verification.json; logs target/report-index-cost-matrices.log. No production SLA claimed.
- [~] Approved index implementation/tests complete within repository/isolated scope. B-G06 larger-scale acceptance and CORE-05-B2 overall remain partial. Next review remaining bounded reporting acceptance against the current matrix and preserve production-capacity/complete-report limitations; do not repeat passed matrices without a new concern. Retained database execution, deployment and live AI remain unauthorized. Canonical checklist approval entry and overview/simple checklist/inventory synchronized. Final documentation/staged review and GitHub push next.

## 2026-11-27 MySQL index parity/recovery verified

- [x] Enabled .\mvnw.cmd -q -Dtest=ReportingIndexMySqlTests,SettlementJournalMySqlTests,ReportingQueryCaptureTests,FinancePeriodServiceTests,ExecutionFeePeriodServiceTests,PendingPolicyPeriodServiceTests,PendingCreditPolicyReconcilerTests,PendingCreditPreparedTests,PeriodChargeAdapterTests test through cmd.exe returned Maven exit0:50tests/0failures/errors/skips. V3_JOURNAL_MYSQL=true/V3_REPORT_COST=false restored afterwards. Fresh suite counts target/report-index-mysql-recovery-verification.json; log target/report-index-mysql-recovery.log. MySQL populated managed upgrade/replay preserves every financial-table row and four complete report DTOs; shipping fresh/runtime both have exact ordered nonunique indexes. Existing ownership/changing-record snapshot/restart/dump restore suite passes with migration applied; approved catalog and APPLIED/checksum ledger checked after restart and restore. All labeled test containers cleaned.
- [~] Overview/simple checklist synchronized to local13+MySQL50 evidence. Next dedicated two-case cost matrix (actual migration on populated source and fully indexed from start), then schema/migration hash audit and current acceptance/checklist synchronization. No retained database execution, deployment or live AI.
## 2026-11-27 full indexed matrix test unit written

- [~] Dedicated cost class now starts/cleans one fresh synthetic container per case: existing pre-index matrix followed by actual managed migration A/B, and a second entire matrix with migration applied before all seeding/reads. Reports separate paths (target/core05bg06-prepared-match-cost.json and target/core05bg06-indexed-matrix-cost.json) with indexesPresentFromStart metadata; final approved catalogs retained in both. Per-case240s bound unchanged. All limit/group/policy/parallel/account-preservation assertions reused; no production code added beyond approved schema files.
- [ ] New two-case cost class not run yet. MySQL schema/recovery/affected suite still running independently; next inspect fresh results then run dedicated matrix2+capture tests and compare every query/output/guard shape and final index definitions across both. Documentation runner counts must be updated from1to2cost tests only after verification.
## 2026-11-27 local index migration verification confirmed

- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=ReportingIndexSchemaTests,MigrationLedgerTests,FreshSchemaTests test > target\report-index-h2-retry.log 2>&1" returned explicit Maven exit0. Fresh13tests/0failures/errors/skips; target/report-index-h2-verification.json records suite counts. Earlier outer-shell status inconsistency resolved without accepting it as success. Populated row/report preservation, fresh/runtime catalog order/nonuniqueness, ledger checksum/replay, partial-failure refusal and shipping JPA validation pass.
- [~] Overview/simple checklist/technical acceptance matrix/inventory synchronized to approved implementation and local13-test milestone. Next enabled MySQL parity/recovery/affected reader suite, then dedicated actual migration cost run. Production changes limited to approved new migration and two matching baselines; no retained DB execution/deployment/live AI.
## 2026-11-27 managed-index MySQL recovery/cost unit written

- [~] Existing synthetic recovery test now applies approved migration at initial setup, then checks index/ledger definitions after MySQL restart and dump restoration. All existing changing-record/ownership/report assertions remain. Cost probe now replaces temporary lookalike indexes with actual MigrationLedger apply/replay after pre-index measurements, verifies all financial-table rows unchanged and exact finance/fill DTO equality, and retains approved indexes in final test catalog for evidence. No retained database or operator URL is used.
- [ ] Verification pending: local command status confirmation, opt-in MySQL populated/fresh/runtime parity + recovery, then dedicated actual migration A/B cost. Old target comparison helpers that expect removed test-only indexes are historical; new evidence must validate approved final catalog, not promote old reports. No performance/release acceptance claimed.
## 2026-11-27 local index assertions passed / runner status unresolved

- [x] Fresh Surefire results: ReportingIndexSchemaTests3,MigrationLedgerTests3,FreshSchemaTests7 all show zero failures/errors/skips, including populated preservation, partial failure refusal, index parity and shipping JPA mapping.
- [~] Outer PowerShell exec returned1 without Maven failure text despite all13passing XML reports; do not claim a successful command exit. Native stderr was wrapped as PowerShell errors. Next repeat exact selection through cmd.exe redirection with explicit captured exit to resolve runner status, then MySQL integration. No retained DB accessed.
## 2026-11-27 reporting index migration/baseline tests written

- [~] Added 20261127_reporting_period_indexes.sql with the two approved nonunique indexes, inline matching definitions in both security-schema baselines. No startup ALTER, old migration edit, financial writer/API/dependency change or retained database connection. Added shared synthetic test contract, H2 populated upgrade/replay/partial-DDL-failure tests and opt-in MySQL populated/fresh/runtime cases. Checks cover column order/nonuniqueness, ledger SHA/APPLIED/replay, complete before/after financial-table/report DTO equality and refusal to replay STARTED after partial failure.
- [x] node target/check-report-index-migrations.mjs verified all prior normalized migration SHA256 values unchanged and fresh/runtime baselines equal. Initial PowerShell hash attempt used unsupported HashData on this host; corrected with Node and source-HEAD comparisons, no fabricated pre-change catalog. Approval recorded before removing its open request; canonical checklist retains the approved scope.
- [ ] Tests not yet run. Next H2/ledger/fresh-mapping suite, then MySQL schema parity/recovery and actual managed-index A/B query-cost checks. B-G06 partial; no deployment, retained DDL or live AI.
## 2026-11-27 reporting indexes explicitly approved

- [x] User explicitly replied "Approve the two reporting indexes and tests." Approval covers repository migration, matching fresh/runtime baselines and isolated tests for ix_finance_event_user_time(user_id,occurred_at,event_key) and ix_paper_fill_user_time(user_id,created_at,id). It does not authorize retained database execution, deployment or live AI. This records completion evidence for the earlier approval request before removing it from the open dependency list.
- [~] Next add new 20261127_reporting_period_indexes.sql; preserve all prior migration checksums (normalized pre-change catalog target/report-index-prior-migrations.json), update both shipping baselines, verify H2/MySQL ledger replay/partial failure/data preservation/index parity, then enabled recovery and actual managed-index A/B costs. Implementation/tests not yet run.
## 2026-11-27 GitHub continuation checkpoint

- [x] Saved verified implementation/cost groundwork in bbe930f3c1934fc4928a9b101ca0ed0097ec7045 and mixed/wide/distinct/parallel evidence plus current acceptance/reproduction guidance in 05ddb789dd8d6b26f92557ecf8806e3dcf843025. Both pushed to origin/work/v3-progress-20261127; independent git ls-remote matched each source commit. Latest7exact staged blobs reviewed with0secret indicators; staged whitespace passed. Added Markdown link/live-AI-boundary QA passed. No application tests rerun for this final documentation-only upload checkpoint.
- [~] Resume B-G06 source-access remediation at the existing review boundary in DEPLOYMENT_CHECKLIST.md; no schema implementation or retained DDL authorized by generic continuation. Current evidence:47recovery/affected tests, repeated cost/equivalence matrices, mixed short/366-day ranges and48parallel read comparisons, all within their recorded snapshots.157query observations/42reader shapes are synthetic; no production scan/scale/capacity or complete-report acceptance. No current automated test failure, test containers cleaned, live AI disabled. This checkpoint is part of the same upload unit; final documentation commit follows without another implementation unit.
## 2026-11-27 parallel read isolation verified / acceptance review

- [x] .\mvnw.cmd -q -Dtest=ReportingQueryCostMySqlTests,ReportingQueryCaptureTests test with both opt-in flags true exited 0: 3 tests/0 failures/errors/skips; cost68.863s under240s bound. Two synthetic identities/four readers/three rounds on4workers:24full-DTO-equivalent reads per scenario (original foreign-heavy period and mixed valid-source period),48total. Accounts/users/holdings unchanged; worker shutdown assertions pass. This is correctness/isolation evidence, not throughput/latency or production capacity.
- [x] node target/verify-report-cost-parallel.mjs passed:157observations/471query samples/42reader shapes; all previous157statement/type/output-bound shapes, fixture cardinalities and guard cases unchanged; disposable indexes absent. Report target/core05bg06-parallel-cost.json; source/report SHA and comparison target/core05bg06-parallel-verification.json; suite counts target/core05bg06-parallel-tests.json; log target/core05bg06-parallel-cost.log. Test container cleanup empty. Production source has no diff from saved bbe930f snapshot; earlier47recovery/affected tests remain applicable.
- [x] Current acceptance matrix and repeatable PowerShell runner documented in CORE05_REPORTING_SEMANTICS.md; older25-Nov map explicitly historical. Overview/simple checklist/inventory synchronized: first3listed reporting groups passed scoped checks; group4partial. Local added Markdown links and live-AI boundary checks plus git diff --check passed; final staged review/push still pending below.
- [~] NEXT demonstrated finance/fill user-time scan remediation at the existing canonical review boundary, then fresh managed/fresh/runtime index parity and unchanged report/recovery/cost comparisons if authorized; broader scale/concurrent-capacity acceptance remains unverified. B-G06/CORE-05-B2 remain partial. Do not rerun completed fixture matrices without changes/failure/unresolved evidence. No retained database, public API, deployment, live AI, new owner dependency or learning-status change. All owner dependencies exclusively DEPLOYMENT_CHECKLIST.md.
## 2026-11-27 parallel read-isolation unit written

- [~] Added two small parallel correctness scenarios (original narrow period with foreign large selections, and mixed valid-source period): two synthetic identities x four readers x three rounds =24completed read assertions per scenario on4workers. Complete DTOs must equal independent sequential per-user baselines;30s bounded rounds, explicit worker shutdown, accounts/users/holdings equality after reads. No throughput target, concurrent write or production capacity claim; SQL/CPU measurements remain sequential and unchanged.
- [ ] Verification pending: enabled cost/capture tests, fresh report shape/cardinality/guard comparison and cleanup. Distinct distribution milestone now reflected in technical acceptance table/inventory; overview/simple checklist remain accurate. Next documentation QA/final current acceptance checkpoint and GitHub upload. No production code/schema/AI/learning change.
## 2026-11-27 distinct-instruction distribution verified

- [x] .\mvnw.cmd -q -Dtest=ReportingQueryCostMySqlTests,PendingCreditPreparedTests test with both opt-in flags true exited 0: 6 tests/0 failures/errors/skips; cost109.438s. Report target/core05bg06-distinct-cost.json:157observations/471query samples/42readers. node target/verify-report-cost-distinct.mjs passed: prior152shapes/output bounds and guards unchanged; exactly+1001synthetic journal rows; test indexes removed. Full1000distinct-fingerprint/obligation-identity original/prepared/service DTO equality, selected1001guard/no policy/2queries pass. Distinct control845-997ms wall/766-938ms thread CPU; prepared6.74-11.79ms including preparation, CPU0 at coarse resolution (not no work); full reader37.6-47.7ms. SHA/comparison target/core05bg06-distinct-verification.json, suite counts target/core05bg06-distinct-tests.json, log target/core05bg06-distinct-cost.log. Cleanup empty.
- [~] Next small parallel two-identity read equivalence check for request-local isolation (explicitly not capacity acceptance), then final acceptance-map/checklist synchronization, document QA and checkpoint push. B-G06 scan remediation/larger scale still partial; no retained schema/financial/AI change. All owner dependencies canonical only.
## 2026-11-27 distinct-instruction distribution unit written

- [~] Added 1000 actual writer-encoded distinct fingerprints, each matching a different owned candidate identity, within a separate selected second; complete original/prepared and service policy DTO equality asserted. Three original versus prepared full-proof timing/CPU samples include preparation in optimized path. 1001st instruction retains first1000raw/no identity/policy and skips candidate read (2queries). Adds only1001synthetic pending journal rows outside mixed/overflow selection windows; no obligation/account writes or production code.
- [~] Added current cost acceptance matrix and reproducible isolated runner guidance to CORE05_REPORTING_SEMANTICS.md; dated 25-Nov map explicitly historical, preserving its original evidence. Structural validator does not certify performance; existing scan remediation and broader scale remain unaccepted.
- [ ] Verification pending: dedicated cost + prepared suite and evidence comparison; previous152query shapes should remain unchanged plus5new captured statements. Next current acceptance map/reproduction guidance and GitHub checkpoint. No production schema/AI/learning change; owner dependencies canonical only.
## 2026-11-27 mixed maximum-range verified

- [x] .\mvnw.cmd -q -Dtest=ReportingQueryCostMySqlTests test, both opt-in flags true, exit 0: 1 test/0 failures/errors/skips, 81.102 s. Fresh report target/core05bg06-mixed-wide-cost.json has 152 observations/456 query samples/40 reader shapes. node scripts/check-report-cost-evidence.mjs target/core05bg06-prepared-match-cost.json --prepared and node target/verify-report-cost-wide.mjs passed. All previous131statement/type/output-bound shapes, cardinalities and guard cases preserved; test-only indexes absent. SHA and wide timings target/core05bg06-wide-verification.json; log target/core05bg06-mixed-wide-cost.log. Cleanup empty.
- [x] Exactly 366-day and two-second mixed ranges retain equal selected raw rows, full charge grouping/grouped buckets, finance rows, fill/ticket proofs and original policies, fixed counts10/2/6/3. No truncation, no full-account-summary promotion; accounts/users/holdings unchanged after all repeats. Overview/checklist synchronized; scope is synthetic source graphs only.
- [~] Next distinct-instruction distribution check (1000 different writer fingerprints/candidate identities, rather than repeated original shape) to strengthen CPU/equivalence evidence, then acceptance map/reproduction guidance and upload. B-G06 remains partial because source access/remediation and broader scale/concurrency acceptance remain open; owner dependencies only DEPLOYMENT_CHECKLIST.md.
## 2026-11-27 mixed maximum-range unit written

- [~] Extended mixed valid-source fixture from two seconds to exactly 366 days before adversarial seeding. Compares raw rows, complete charge grouping/grouped buckets, financing rows, fill/ticket fee proofs and pending policy DTOs, retaining query counts 10/2/6/3 and no truncation. Repeats/times all four wide readers and checks balances/users/holdings after both ranges. No new synthetic rows or production changes.
- [ ] Verification pending: enabled cost suite, structural and prior-shape comparison, fresh reports and cleanup. Earlier 16 mixed tests passed only the short-window snapshot. Next acceptance matrix/reproduction guidance and GitHub checkpoint; B-G06/performance remains partial.
## 2026-11-27 mixed valid-source workload verified

- [x] .\mvnw.cmd -q -Dtest=ReportingQueryCostMySqlTests,GroupedJournalChangeSummarizerTests,PeriodChargeAdapterTests test with both opt-in flags true exited 0: 16 tests, 0 failures/errors/skips; cost suite 64.789 s under unchanged 240 s bound. Fresh report 131 observations / 393 query replays / 36 reader shapes. Log target/core05bg06-mixed-cost.log, preserved report target/core05bg06-mixed-cost.json, suite evidence target/core05bg06-mixed-tests.json.
- [x] node target/verify-report-cost-mixed.mjs passed structural/expected-change comparison against run2: all earlier 110 statement/type/output-bound shapes and guard scenarios preserved, only +2 journal/+100 finance seed rows; test indexes removed. Mixed 305 journal rows /101 complete charge groups /100 finance events /101 MIS fills /1 original policy: fixed reader counts 10/2/6/3, grouped selected settled -7060.00 and reserved 0.00, direct composite scopes and full-account summary unavailable. Repeated reads preserve settlement accounts/users/holdings. Mixed reader elapsed: journal 121-147 ms, finance 20-23 ms, execution 33-38 ms, policy 23-30 ms; local observations only. Full 1000 policy DTO oracle equality still passes. SHA and comparison target/core05bg06-mixed-verification.json.
- [~] Overview/checklist/inventory/semantics synchronized. Next review B-G06 acceptance against measured source-access paths/CPU/batch/guard/mixed evidence, retain any failed/unverified gates honestly, add reproducible runner guidance and checkpoint/push current unit. No new production code since prepared matching, no retained database/schema/AI/learner changes. Owner dependencies remain solely DEPLOYMENT_CHECKLIST.md.
## 2026-11-27 mixed valid-source workload written

- [~] Cost probe adds one two-second mixed selected window after 101-parent/ticket batch fixtures and before adversarial overflow: 305 journal rows (101 complete charge triples plus credit/pending), 100 finance events, 101 MIS fills and one original pending instruction with 1000 candidates. Asserts expected grouped selected changes (-7060 settled / zero reserved), direct composite unavailability, no full-account-history promotion, query counts 10/2/6/3 and unchanged settlement accounts/users/holdings across repeated reads. Added rows at child second preserve parent-only overflow windows. Report now names remaining CPU remediation accurately as measured, broader scale/concurrency/index work open.
- [ ] Not verified yet. Next enabled cost + grouped contract suites; inspect fresh report, raw/proof guards, source catalog and test cleanup. No production source/schema change; original 47 recovery evidence retained. Earlier GitHub backup bbe930f predates this unit.
## 2026-11-27 verified reporting work saved to GitHub

- [x] Reviewed/staged 15 continuation paths; node target/github-continuation-review.mjs reported 0 secret indicators on exact staged blobs, git diff --cached --check passed. Commit bbe930f3c1934fc4928a9b101ca0ed0097ec7045 pushed to origin/work/v3-progress-20261127; git ls-remote confirmed identical hash. Main untouched; no deployment/PR/message. Generated measurements/review artifacts remain ignored locally; committed handoff preserves scope/results.
- [~] Next independent mixed valid-source period scenario before adversarial overflow seeding; report grouping, finance, fill and original-policy readers together. Previous 47 recovery tests and separate repeated cost evidence remain valid for saved snapshot. B-G06 incomplete, no live AI.
## 2026-11-27 prepared matching repeatability verified

- [x] .\mvnw.cmd -q -Dtest=ReportingQueryCostMySqlTests,PendingCreditPreparedTests test with both opt-in flags true exited 0: 6 tests, 0 failures/errors/skips. Fresh cost suite 80.999 s versus previous 239.641 s after test-only seed transactions; 240 s bound unchanged. No measured request has an ambient fixture transaction; all seed transactions committed first. Container cleanup empty. Log target/core05bg06-prepared-repeat.log; fresh suite counts target/core05bg06-prepared-repeat-tests.json.
- [x] Full 1000-policy DTO equality original/prepared outside timing. node target/compare-report-cost-runs.mjs passed: 110 observations/330 query samples/32 reader shapes; statement text/types/returned-row bounds, fixture cardinalities, guard scenarios and final index definitions equal across run1/run2. Structural acceptance only, performanceAcceptance=false. Run2 control wall 1648-2007 ms / CPU 1516-1797 ms, prepared wall 6.67-9.41 ms / CPU 0 or 15.625 ms (clock granularity). Reader repeats 55.9-67.3 ms. Run2 preserved target/core05bg06-prepared-match-cost-run2.json; comparison manifests include both SHA256 values.
- [~] Overview/checklist/inventory/semantics synchronized. Next: preserve reviewed work on existing GitHub progress branch, then extend mixed valid-source workload before global corrupt/overflow scenarios. B-G06 broader workload/performance acceptance remains partial; canonical schema dependency unchanged. Recovery snapshot is the earlier fresh 47-test run, not rerun unnecessarily for test-only fixture setup changes. No live AI or deployment.
## 2026-11-27 repeatability and fixture overhead unit written

- [~] ReportingQueryCostProbe now compares all 1000 complete original/prepared policy evidence DTOs outside timing and records matchingComparison. Synthetic foreign/candidate/instruction/product/charge/MIS/overflow seeding uses existing fixture write transactions; each commits before service reads/measurements. measure asserts no ambient write transaction. No production transaction/query/schema change; the original 240-second bound remains.
- [ ] Verification pending. Next compile/focused tests and independent enabled cost run; compare all shape/count/guard/index catalogs with preserved run1 before accepting repeatability. Existing 47 recovery + separate cost1 evidence covers the preceding source snapshot only.
## 2026-11-27 prepared matching actual cost verified

- [x] Dedicated .\mvnw.cmd -q -Dtest=ReportingQueryCostMySqlTests test with both V3_JOURNAL_MYSQL/V3_REPORT_COST=true exited 0: 1 test, 0 failures/errors/skips. Fresh report MySQL 8.4.13: 110 observations, 330 query replays, 32 reader shapes; node scripts/check-report-cost-evidence.mjs target/core05bg06-prepared-match-cost.json --prepared passed structural checks, performanceAcceptance=false. Recovery/affected run separately passed 47 tests; do not describe this as one combined run. Cleanup verified no labeled test container remains.
- [x] Same-input pure control wall 1805-3036 ms / thread CPU 1688-2578 ms; prepared including preparation wall 6.92-11.03 ms / CPU samples 0 or 15.625 ms. CPU clock granularity means 0 is not zero work. Optimized owned reader repeats 46.5-79.5 ms. Guards, bounded reads, repeated full reader DTO equality and disposable index equality still pass. Full report copied to target/core05bg06-prepared-match-cost-run1.json; SHA/commands/results in target/core05bg06-prepared-cost-verification.json; log target/core05bg06-prepared-cost.log.
- [~] Test suite time 239.641 s is close to its 240 s method bound. Next strengthen large-input full policy DTO equivalence outside timed samples and reduce synthetic fixture seeding overhead with explicit test-only transactions committed before measurements; retain bound and rerun for independent repeatability. Larger mixed workloads/performance acceptance remain open; schema owner dependency exclusively DEPLOYMENT_CHECKLIST.md. No retained database, API, financial state, live AI or learning-status change.
## 2026-11-27 prepared matching recovery verified

- [x] Separate enabled recovery/affected command (SettlementJournalMySqlTests,ReportingQueryCaptureTests,FinancePeriodServiceTests,ExecutionFeePeriodServiceTests,PendingPolicyPeriodServiceTests,PendingCreditPolicyReconcilerTests,PendingCreditPreparedTests,PeriodChargeAdapterTests) exit 0, all fresh Surefire reports: 47 tests, 0 failures/errors/skips. V3_JOURNAL_MYSQL=true / V3_REPORT_COST=false. Log target/core05bg06-prepared-recovery.log; exact command/suite counts target/core05bg06-prepared-recovery-verification.json. Synthetic container cleanup verified empty. Ownership, changing-record snapshot, restart and dump/restore assertions pass with prepared matching enabled.
- [x] node --test scripts/check-report-cost-evidence.test.mjs: 5 passed. Scoped git diff --check passed (line-ending notices only). Overview/simple checklist synchronized to the 47-test recovery milestone; cost comparison still pending.
- [~] Next dedicated cost fixture (V3_REPORT_COST=true), require prepared measurement structure and compare CPU/wall samples. B-G06 remains partial; no retained database/schema change, live AI or release acceptance.
## 2026-11-27 separate recovery verification running

- [~] Started recovery and affected suites independently of the cost fixture: .\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,ReportingQueryCaptureTests,FinancePeriodServiceTests,ExecutionFeePeriodServiceTests,PendingPolicyPeriodServiceTests,PendingCreditPolicyReconcilerTests,PendingCreditPreparedTests,PeriodChargeAdapterTests test with V3_JOURNAL_MYSQL=true / V3_REPORT_COST=false; log target/core05bg06-prepared-recovery.log. Results pending.
- Process inspection correction: Get-Process returned no Java rows, but Win32_Process positively identifies the live Maven and forked Java processes. Use CIM process evidence and fresh reports; the earlier interrupted run remains unaccepted, but absence from Get-Process alone does not prove Java stopped. Next: inspect completion, then run dedicated cost fixture separately.
## 2026-11-27 full matching run interrupted/unaccepted

- [ ] Combined recovery+cost run produced no fresh MySQL/measurement report, no Java process visible, while exec handle kept yielding and exact labeled synthetic container remained. Interrupted stale command; parsed docker inspect JSON verified journal-synthetic label before removing only that exact4d3a6c6dcontainer/anonymous volumes. No retained DB affected. No full48test PASS claimed.
- [x] Focused Java20/20and final Node validator5/5passed; validator accepted existing110observation structure only, performanceAcceptance false. NEXT separate recovery/pending tests from cost measurement, bounded run output and fresh report timestamps. Schema approval remains canonical/pending; no migration applied.

## 2026-11-27 prepared matching equivalence tests written

- [~] Five cases compare original single-row oracle with prepared path across header/fingerprint/missing/invalid/ambiguous/limited matrix, immutable request copies,1000/1001bounds, invalid unrelated candidates and Unicode/money normalization. Probe now records control vs prepared pure wall/CPU including preparation, with optimized reader same DTO checks. Removed legacy cost hook from recovery class because dedicated cost lifecycle now owns measurements; both classes can run independently under shared resource lock without duplicate benchmark.
- [ ] Tests not run. NEXT focused local then enabled recovery + dedicated cost + pending suites. No source-index migration implementation before approval.

## 2026-11-27 B-G06 request-local matching optimization written

- [~] Added immutable request-local Prepared lookup: validate/deduplicate <=1000candidates and hash once, then invoke unchanged single-row header/selected collision-bucket proof rules for exact statuses/error precedence. Invalid unrelated candidate still invalidates every applicable row; ambiguity retained. PendingPolicyPeriodService prepares once inside same owned snapshot; no static/persistent cache, extra SQL, new amount or authorization change. Single-row API retained as comparison oracle.
- [ ] Tests/optimized benchmark not run. NEXT exhaustive equivalence/copy-isolation/header/limits tests then local and actual MySQL old/new/recovery suite. Schema-index repository proposal awaits canonical approval; independent readonly optimization continues.

## 2026-11-27 B-G06 global guards/test-index comparison verified

- [x] Enabled dedicated matrix/affected command (ReportingQueryCostMySqlTests,ReportingQueryCaptureTests,FinancePeriodServiceTests,ExecutionFeePeriodServiceTests,PendingPolicyPeriodServiceTests,PeriodChargeAdapterTests) exit0:35tests/0failures/0errors/0skipped, log target/core05bg06-guards-index-cost.log. Report target/core05bg06-guards-index-cost.json has110observations. No retained database changed; test container cleanup empty.
- [x]501charge parents exceed child budget with8queries/no proofs;101parents/1010sources exceed source budget with7queries/no proofs; adversarial1000extra outside MIS fills retain101selected fills/no verified fee with3queries. All raw/proof guards pass. Disposable indexes change executed finance scan3002->1row range and fill scan4103->1with exact DTO equality; indexes absent from final catalog. No production DDL or SLA acceptance.
- [x] Prepared concrete ignored review artifacts target/proposed-report-period-indexes.sql/.md covering two index definitions, managed/fresh/runtime parity implementation, disk/write/build-lock impact and non-execution boundary. Open user approval is exclusively DEPLOYMENT_CHECKLIST.md under existing pre-change schema-impact requirement. No migration implementation or retained DDL yet.
- [~] NEXT independent readonly pending-policy matching CPU remediation: request-scoped prepared candidate lookup, same per-row statuses/validation/limits and original instruction proof, no persistent cross-user cache or schema change. Benchmark before/after and run identity/snapshot/equivalence regressions. B-G06partial; source-index repository implementation waits for canonical approval. No AI/learner-status change.

## 2026-11-27 B-G06 global guards/index comparison written

- [~] Added501charge-parent child overflow,101parent/1010source funding overflow, and deliberately corrupt1000extra outside MIS fills; raw/proof/query-count guards asserted. Disposable-fixture index A/B for finance(user,time,key) and fills(user,time,id), exact DTO equality, plans/timings before/after, indexes dropped before final catalog. No production DDL/migration or acceptance. New guards-index-cost report preserves earlier observations.
- [ ] Not verified. NEXT enabled dedicated matrix/affected suites; final guard counts/DDL compatibility pending. Synthetic source graphs/adversarial context are not historical account certification.

## 2026-11-27 B-G06 dedicated product/batch matrix verified

- [x] New dedicated opt-in fresh cost MySQL fixture uses shared locked synthetic lifecycle, independent of recovery history; no retained DB access. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=ReportingQueryCostMySqlTests,ReportingQueryCaptureTests,FinancePeriodServiceTests,ExecutionFeePeriodServiceTests,PendingPolicyPeriodServiceTests,PeriodChargeAdapterTests test > target\core05bg06-matrix-cost.log 2>&1" with process-local journal/cost flags restored exit0:35tests/0failures/0errors/0skipped. Test-owned container cleanup empty. Report target/core05bg06-matrix-cost.json has82observations; prior reports preserved.
- [x] Owned finance/fill1000/1001rows preserve raw1000and truncation. Execution1000full proof fee1000.00/fixed3reads;1001selection guard withholds proof/skips context/fixed2reads. Charge100/101parents preserve source proofs and partial-window null sums with5/7reads. MIS100/101tickets each with owned position/open event preserve1.00fee per ticket with4/6reads. Repeated DTO equality and actual-query plans/read/timing records included.
- [~] NEXT global charge child-source/fill-context1001overflow characterization, then disposable-fixture index A/B comparison for demonstrated user/date full scans; no production DDL or migration approved. Fresh source graphs benchmark contract shapes, not historical economic accounts. Larger mixed-cardinality/repeatability/threshold review remains required. B-G06/CORE-05-B2partial; no AI/learner change.

## 2026-11-27 B-G06 product and batch matrix written

- [~] Added1000/1001owned finance/fill selections (raw1000/truncation/proof and3->2execution reads),100/101charge-parent and MIS-ticket batching (expected5->7/4->6queries). Charge source graphs preserve parent-only partial-window null grouped sums; MIS tickets each have independent owned position/open event. Fixture source graphs are not reconstructed economic account history. Actual query measurements reuse capture; new matrix-cost report preserves earlier files.
- [ ] Not verified. NEXT dedicated fresh opt-in MySQL fixture + affected suites. Global source/context overflow costs and broad mixed skew/threshold review still open. No production/schema/index/AI change.

## 2026-11-27 B-G06 dedicated cost fixture written

- [~] Added opt-in dedicated fresh cost MySQL test, reusing original synthetic lifecycle/readiness and applying shared JUnit resource lock to prevent concurrent lifecycle collisions. Separate cost fixture starts with only fresh schema/owned initialization, not recovery-suite history; cardinalities remain reported per run. Existing recovery suite still independently callable; helper visibility only changed in tests.
- [ ] Not run yet. NEXT extend product/batch matrix and run dedicated + affected suites. Corrected simple table group2 status to still unmeasured (four basic reader ranges do not certify charge/MIS batching). No production behavior or performance acceptance change.

## 2026-11-27 B-G06 selected-history/CPU/ranges verified

- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,ReportingQueryCaptureTests,PendingPolicyPeriodServiceTests,PendingCreditPolicyReconcilerTests test > target\core05bg06-history-cost.log 2>&1" with process-local V3_JOURNAL_MYSQL/V3_REPORT_COST=true restored in finally exit0:16tests/0failures/0errors/0skipped. Synthetic cleanup empty; original snapshot/restart/restore assertions retained. Report target/core05bg06-history-cost.json has51query observations and3pure matching samples.
- [x]1000selected normalized-instruction shapes x1000candidates retain valid original policy with3reporting reads;1001selected sentinel retains1000raw rows/no policy and skips candidates/fixed2reads. Repeated event instruction shapes stress provenance matching, not1000economic transactions. Pure wall941.83/951.07/991.53ms and current-thread CPU859.38/921.88/937.50ms; reader repeated elapsed970.73-1050.50ms. Thread CPU excludes GC/other threads.1001guard reader23.14-25.58ms. Not production SLA/threshold acceptance.
- [x] Empty and366day windows for journal/finance/execution/policy actual queries/DTO invariants checked; wide pending/journal truncation explicit, no false zero/history claim. No new index/schema/production query/AI change. Prior reports preserved.
- [~] NEXT remaining owned finance/fill history boundaries and charge/MIS batch/context matrix; then growth/threshold review and concrete remediation if supported. B-G06/CORE-05-B2partial. Selected-history matching CPU is now an observed cost, not yet optimized or accepted. No owner dependency/learner-status change; canonical dependencies only DEPLOYMENT_CHECKLIST.md.

## 2026-11-27 B-G06 history/CPU/range extension written

- [~] Extended synthetic probe:1000selected pending instructions x1000candidates,3pure matching wall/current-thread CPU samples (null if unsupported),1001selected sentinel retaining1000raw rows and skipping candidates/fixed2queries, plus empty/366day four-reader plans/timings/invariants. Repeated normalized instructions with unique event keys deliberately stress policy proof, not economic transactions. Separate history-cost report preserves prior measurements. No production/schema/AI change.
- [ ] Verification pending; NEXT enabled MySQL + focused pending/capture suites. Charge/MIS and large owned finance/fill matrix remain open. Current inherited240s test limit retained, no acceptance on timeout/interruption.

## 2026-11-27 B-G06 owned candidate scaling verified

- [x] Synthetic actual-query probe now measures exact100/1000/1001owned settled zero-remaining/outside-period cash-credit candidates with one selected instruction. Valid original policy/id retained through1000;1001candidate sentinel withholds both while keeping raw selected row. Fixed3reporting queries asserted. Separate target/core05bg06-owned-candidate-cost.json preserves original foreign-skew report.
- [x] Process-local V3_JOURNAL_MYSQL=true/V3_REPORT_COST=true restored in finally. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,ReportingQueryCaptureTests,PendingPolicyPeriodServiceTests,PendingCreditPolicyReconcilerTests test > target\core05bg06-owned-candidate-cost.log 2>&1" exit0:16tests/0failures/0errors/0skipped. Existing isolated snapshot/restart/restore assertions retained; labeled synthetic container listing empty after cleanup. No retained DB/services touched.
- [x] Report29query observations: original four-reader foreign-skew cases plus9query observations from3owned-candidate scenarios. Three reader repeats per candidate scenario, observed100case25.17-36.17ms,1000case30.26-85.91ms,1001case32.57-35.87ms. Fixture-specific elapsed times, NOT pure CPU or SLA. Candidate SELECT returns100/1000/1001rows; current candidate cardinality not current cash availability. Exact statement rows-examined still unavailable; handler/iterator metrics separate. No threshold/performance acceptance/index proposal.
- [~] B-G06/CORE-05-B2partial. NEXT selected-instruction1000/1001bounds, many-instruction x many-candidate matching CPU with observed wall/CPU distinction, then charge/MIS batch/context and empty/wide-range matrix. Four current reporting check groups documented in simple checklist; no fixed count of all tests and no new requirement that every V3 feature finish before AI integration. Live AI remains separately gated in DEPLOYMENT_CHECKLIST.md; no account/key needed now. No AI/learner-status or production query/schema/API change.
- [x] Checklist/overview/semantics/inventory synchronized; final QA/evidence below.

## 2026-11-27 B-G06 owned candidate scaling written

- [~] Extended synthetic actual-query probe with exact100/1000/1001owned cash-credit candidates, all settled/zero-remaining/outside-period; one selected instruction. Assert matched original policy/id through1000,1001sentinel withholds proof but retains raw instruction, fixed3queries. Capture plans/read counters and reader/query timings for each. Separate output target/core05bg06-owned-candidate-cost.json preserves first report. Worst-case many-instruction CPU/selected-row bounds and other measurement groups remain pending.
- [ ] Verification pending: enabled MySQL + capture + pending-reader/rule regressions next. No production query/schema/AI change. Four remaining reporting check groups explained as current work breakdown, not a fixed count or mandatory all-V3 gate before live AI; existing AI approval dependencies unchanged in DEPLOYMENT_CHECKLIST.md.

## 2026-11-27 communication preference recorded

- [x] Recorded requested live-AI setup heads-up in canonical DEPLOYMENT_CHECKLIST.md; no setup/activation requested, scheduled or authorized. Explaining reporting checks does not change AI capability or learner status.
- [x] Documentation-only wording verified by scoped read/whitespace check; no application tests needed/run. Current reporting status and measurements unchanged.
- [~] NEXT resume B-G06 remaining owned-size/limits/charge-MIS/wide-range measurements from prior checkpoint. Owner dependencies remain exclusively DEPLOYMENT_CHECKLIST.md.

## 2026-11-27 B-G06 first actual-query observations verified

- [x] Added test-only ReportingQueryCostProbe gated by V3_REPORT_COST inside existing loopback/test-owned MySQL lifecycle. Four owned readers captured actual SQL,100/2000foreign rows per journal/finance/fill table,20query observations/three repeats each, repeated reader DTO equality and ownership/count/policy checks. EXPLAIN JSON/ANALYZE, Handler_read deltas, timings, engine/index/cardinality metadata retained. No production query/schema/index/API change.
- [x] Initial capture regression exit0:2tests/0failures/0errors/0skipped (target/core05bg06-cost-compile.log). Earlier enabled run was interrupted before report and not accepted; orphaned exact test-owned container removed after prior positive label-filter inventory, as documented. Successful rerun process-local V3_JOURNAL_MYSQL=true and V3_REPORT_COST=true, both restored in finally: cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,ReportingQueryCaptureTests test > target\core05bg06-query-cost-mysql-rerun.log 2>&1" exit0:3tests/0failures/0errors/0skipped. Existing snapshot/restart/restore assertions retained. Successful test-owned container cleanup confirmed by empty labeled docker listing. No retained user DB/services touched.
- [x] Measurement report target/core05bg06-query-cost.json, MySQL8.4.13. Final table rows: journal2011, finance events2003, fills2008, obligations4. Executed plans show finance full event scan2003rows and fills full scan2008rows for one owned selected record each at2000foreign rows. Handler_read_rnd_next grows finance107->2007, fills109->2009 across100->2000foreign fixtures; these counters are NOT exact statement rows-examined. Journal narrow period traversed2indexed rows at both sizes, fill ticket context1indexed row, pending candidates3owned rows. Timings recorded but no SLA/production/overall performance PASS claimed.
- [~] B-G06/CORE-05-B2partial. NEXT extend actual-query measurements to large owned histories/pending candidate1000/1001and pure matching CPU, charge/MIS batching/context sentinels, empty/narrow/366day windows. Compare growth and thresholds with invariant assertions before any concrete index-impact proposal; no automatic schema change from this first observation. Exact statement rows-examined remains unavailable; plans/handler/timing measurements stay separately named. Public reports/full expenses/P&L/historical balances unfinished; owner dependencies only DEPLOYMENT_CHECKLIST.md.
- [x] User AI status answered from existing project/learning guide: AI-1 offline foundation and optional AI-2 local equity helper/read-only tools started; no live model/general model conversation/model-selected tools. This turn continues reporting work, changes no AI feature or learner status. Checklist/overview/inventory/semantics synchronized; final QA/evidence below.

## 2026-11-27 B-G06 interrupted run checkpoint

- [~] User status answered: AI-1 offline foundation and optional AI-2 equity local preview/read-only tools have started; no live model/general conversation/model-selected tools enabled. No AI feature/learning state change.
- [ ] Prior enabled cost run interrupted: exec session unavailable, no Java process, no cost JSON or fresh MySQL Surefire report; no acceptance claimed. Unique test-owned container09c728d9 remained; verified journal-synthetic label and removed only that container/anonymous volumes. NEXT rerun enabled isolated suite; flags process-local/restored. Earlier local capture2tests remain valid only for their scope.

## 2026-11-27 B-G06 synthetic actual-query probe written

- [~] Opt-in V3_REPORT_COST phase in existing isolated MySQL harness uses captured actual four-reader SELECTs/normalized binds,100/2000foreign rows per journal/finance/fill table, identical repeated DTO checks, ownership/count assertions. Records EXPLAIN JSON/ANALYZE iterator plan, three query/reader timings, Handler_read deltas and schema/index/cardinality evidence. Exact statement rows-examined remains explicitly unavailable, not mislabeled as handler counts. No SLA/index/production acceptance.
- [ ] Tests not run. NEXT compile/capture regression then enabled isolated measurement. Narrow-window characterization only; charge/MIS/limits/large owned history/wide ranges still pending. No retained DB/query/schema/API/AI change.

## 2026-11-27 GitHub upload verified and B-G06 capture checked

- [x] Explicit user upload request completed for reviewed project source on work/v3-progress-20261127, first commit d667858d7830ac6d023ff05677bd55dc099146b8. git ls-remote branch SHA equals local HEAD after push; main unchanged.521changed paths/535total staged files reviewed. Credential-bearing test.http removed from tracking only/local file preserved; local .codex/runtime/build files excluded. Exact staged scanner reviewed three documentation/test placeholders, one small PNG; no unreviewed pattern finding. No unknown-secret guarantee, history rewrite/rotation, deployment or owner promotion. Existing public history/SEC-03 owner remediation not cleared.
- [x] Continued B-G06 with test-only ReportingQueryCapture JDBC wrapper and two tests. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=ReportingQueryCaptureTests test > target\core05bg06-query-capture.log 2>&1" exit0:2tests/0failures/0errors/0skipped. Actual owned repository SQL/parameter/results, immutable snapshots, prepared-statement reuse/nulls and write exclusion checked. node --test scripts/check-secret-exposure.test.mjs PASS3/3. No production query/schema behavior change.
- [~] NEXT B-G06 use captured actual SELECTs in isolated synthetic MySQL to record parameterized EXPLAIN/rows-examined/time/reader invariants under deterministic size and owner skew. No database plans/workload measurements or performance acceptance yet. B-G06/CORE-05-B2 partial; public reporting and full expenses/P&L/historical balances unfinished. Continuation files committed and pushed; remote SHA verified below. No AI/learner-status change; owner dependencies exclusively DEPLOYMENT_CHECKLIST.md.

## 2026-11-27 GitHub upload preparation

- [~] User explicitly authorized uploading pending project work and continuing V3. Public GitHub origin verified; remote main matches local original HEAD. Current/reachable scan74/67indicators;71current indicators in tracked credential-bearing HTTP scratch. Removed scratch from index only (local file preserved), ignored scratch/.codex local settings; private runtime/build files remain ignored. All remaining project work staged (521changed paths). No history rewrite/credential rotation/deployment. NEXT exact staged-blob review, source commit on progress branch and push; pending.
- [x] node --test scripts/check-secret-exposure.test.mjs PASS3/3. Existing historical credential owner review remains open exclusively DEPLOYMENT_CHECKLIST.md. B-G06 measurement work remains next.

## 2026-11-27 B-G05 remaining-scope review complete; B-G06 next

- [x] Reviewed journal/direct/grouped, finance, execution/MIS, pending policy and weighted-average portfolio contracts against reporting requirements. B-G05 complete within selected-journal eligibility/summary scope; full account expenses/P&L/historical balances remain explicitly unavailable. Updated current semantics and acceptance matrix; preserved historical evidence.
- [x] Latest journal source hashes match recorded145passing-test evidence; no Maven rerun for documentation/source inspection. Older shared fixture hash drift was detected and scoped as expected historical extension, not falsely recertified; pending/execution production source checks pass, financing check/final QA pending below. No retained DB/services/writer/schema/API/AI/learner changes.
- [~] CORE-05-B2partial. NEXT B-G06 isolated synthetic actual-query plan/workload measurements: journal/charge/funding, owned fill/context/MIS, financing user-period and all-state pending candidates. Static schema reveals fill user/time and finance user/time scan risks; no performance verdict/index change yet. Measurement matrix/evidence requirements documented in CORE05_REPORTING_SEMANTICS.md. Benchmark implementation/execution NOT STARTED; no production SLA/public API/UI/export acceptance. Owner dependencies only DEPLOYMENT_CHECKLIST.md.

## 2026-11-27 B-G05 owned grouped cash changes verified

- [x] JournalPeriodService attaches separately named selectedGroupedChanges inside existing owned read-only REQUIRES_NEW/REPEATABLE_READ snapshot after direct sums. No extra SQL, user lookup, independent reader or per-charge service loop. Four pure coverage/three eligibility passes revalidate caches. Existing direct/raw/group/source/eligibility data retained. Compatible DTO constructors; replacing assessment/eligibility/direct results invalidates grouped values, replacing group evidence clears all derived caches.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=GroupedJournalChangeIntegrationTests,GroupedJournalChangeSummarizerTests,ChargeGroupSourceReconcilerTests,SelectedJournalChangeIntegrationTests,SelectedJournalChangeSummarizerTests,PeriodSummaryIntegrationTests,PeriodSummaryEligibilityAssessorTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg05-owned-grouped-changes.log 2>&1" exit0:144tests/0failures/0errors/0skipped. Four new owned cases cover negative-debt charge once/direct scope unchanged/foreign exclusion, partial/corrupt proof raw retention, empty-zero/cache invalidation and same independent snapshot/fixed query counts. Counts target/core05bg05-owned-grouped-changes-local-verification.json.
- [x] Final process-local V3_JOURNAL_MYSQL=true restored in finally. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,GroupedJournalChangeIntegrationTests,GroupedJournalChangeSummarizerTests,ChargeGroupSourceReconcilerTests,SelectedJournalChangeIntegrationTests,SelectedJournalChangeSummarizerTests,PeriodSummaryIntegrationTests,PeriodSummaryEligibilityAssessorTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg05-owned-grouped-changes-mysql.log 2>&1" exit0:145tests/0failures/0errors/0skipped. Counts target/core05bg05-owned-grouped-changes-mysql-verification.json. No remaining failures.
- [x] Actual MySQL full DTO old/new funding snapshot/repair/restart/deleted-child/dump restoration includes grouped values. Explicit parent-only window null versus complete selected parent/children -40.00settled/0.00reserved; source conflict/deleted child null; repaired/restarted/restored complete DTO equal. Existing money/recovery assertions retained. Test-owned container cleanup confirmed by empty docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}'. No retained DB/service changes.
- [x] Selected journal direct and complete-group calculations verified within their separate bounded scopes; never add both representations together. Partial windows, full account expenses/P&L/historical balances unavailable; fullAccountSummaryAvailable false. No writer/schema/index/public API/AI/learner-status change or release acceptance. Checklist/overview/semantics/inventory synchronized; final scoped QA follows.
- [~] B-G05/CORE-05-B2partial. NEXT remaining-scope acceptance review: map journal cash summaries against owned financing/execution-fee/pending-policy evidence and documented account-report requirements; identify genuinely supported remaining summary work versus mandatory unavailable history/product states. Do not sum independent reader snapshots or relabel source subtotals as complete expenses. Preserve weighted-average portfolio method and settled/reserved/refund distinctions. Check remaining B-G05 tests before B-G06 synthetic query-cost review/public API/UI/export. Owner dependencies exclusively DEPLOYMENT_CHECKLIST.md.


- [x] Final scoped whitespace PASS across13changed files; overview/checklist local Markdown links PASS. Source hashes target/core05bg05-owned-grouped-changes-source-hashes.json. No remaining failures. NEXT remaining-scope B-G05acceptance review as above.

## 2026-11-27 owned grouped sums attached

- [~] JournalPeriodService attaches separately named selectedGroupedChanges inside existing snapshot after direct sums. Compatible DTO constructors; assessment/eligibility/direct/group replacement invalidates derived grouped result, group replacement clears all caches. Four pure coverage/three eligibility passes, no extra SQL. Fixture wiring/callback counts updated. No writer/schema/API/AI change.
- [ ] Tests not run. NEXT owned complete/partial/refund/null-zero/conflict/snapshot tests and actual MySQL recovery. B-G05partial.

## 2026-11-27 B-G05 supplied complete-group cash changes verified

- [x] Added immutable GroupedJournalChangeSummary/pure constructor-injected summarizer. Recomputes eligibility/coverage, every retained source binding and global regrouped partition, cached verdict consistency and shared bounds. Complete selected charge contributes settled effect once/reserved net0; represented child effects skipped. Ordinary rows use verified signed deltas. Any outside-period child/child-only/missing/conflicting/limited proof blocks grouped sums. Per-bucket unknown refund/null versus known zero and exact19/22digit money preserved. Direct scopes unchanged; fullAccountSummaryAvailable always false.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=GroupedJournalChangeSummarizerTests,ChargeGroupSourceReconcilerTests,SelectedJournalChangeIntegrationTests,SelectedJournalChangeSummarizerTests,PeriodSummaryIntegrationTests,PeriodSummaryEligibilityAssessorTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg05-grouped-changes.log 2>&1" exit0:140tests/0failures/0errors/0skipped. Six new cases cover actual writer negative debt/ordinary cash once/no writes, outside-child/child-only windows, missing/duplicate/stale source bindings, input/selection limits/source corruption, stale eligibility and refund bucket distinction. Evidence target/core05bg05-grouped-changes-verification.json. No remaining failures.
- [x] Pure supplied calculation only, not attached to owned reader. No ownership/DB/snapshot proof, independent MySQL state or historical/expense/P&L/balance certification. No writer/schema/API/AI/learner-status or retained DB/service change. Checklist/overview/semantics/inventory synchronized. Scoped whitespace/local Markdown links PASS. Source hashes target/core05bg05-grouped-changes-source-hashes.json.
- [~] B-G05/CORE-05-B2partial. NEXT attach separately named grouped summary in existing owned JournalPeriodService snapshot with constructor injection/no extra SQL; preserve direct sums/raw rows/eligibility/group/source proof. Invalidate grouped results when assessment/eligibility/group evidence replaced. Add owned/foreign/empty/null-zero/complete-versus-partial/refund/source-conflict/fixed-query tests and actual MySQL concurrent-change/repair/restart/deleted-child/dump equality. No partial-window charge attribution or parent+child sum. B-G06/public reports unfinished; owner dependencies only DEPLOYMENT_CHECKLIST.md.

## 2026-11-27 B-G05 supplied grouped cash calculation written

- [~] Added immutable GroupedJournalChangeSummary/pure summarizer. Rechecks each source binding and global regrouped partition, stale eligibility/coverage, whole-period limits and complete selected parent/children. Charge settled effect counted once/reserved net0; ordinary rows use signed verified effects. Outside-period child context blocks both grouped sums; direct scopes unchanged. Per-bucket null/zero, exact19/22digit money, no account expense/P&L/balance or ownership/snapshot proof.
- [ ] Tests not run. NEXT actual writer mixed funding/debt, partial/child-only/stale/duplicate/source conflicts/refund/bounds tests. No reader/writer/schema/API/AI change; B-G05partial.

## 2026-11-27 B-G05 owned grouped source retention verified

- [x] GroupedChargeEvidence retains immutable sourceEvidence with compatible supplied constructor. PeriodChargeAdapter reuses existing bounded owned reads/global parent-child conflict checks, then revalidates one full proof binding per verified group. No extra SQL or per-charge service loop. Failed binding keeps raw groups/incomplete status and no proofs. Direct scopes unchanged; no composite period sum/writer/schema/API/AI change.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=ChargeGroupSourceReconcilerTests,SelectedJournalChangeIntegrationTests,SelectedJournalChangeSummarizerTests,PeriodSummaryIntegrationTests,PeriodSummaryEligibilityAssessorTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg05-owned-group-source.log 2>&1" exit0:134tests/0failures/0errors/0skipped. Two new adapter cases and strengthened partial/child-only/foreign/limit assertions cover full immutable proof/no sum promotion/no writes, source corruption/raw retention and proof absence. Counts target/core05bg05-owned-group-source-local-verification.json.
- [x] Final process-local V3_JOURNAL_MYSQL=true restored in finally. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,ChargeGroupSourceReconcilerTests,SelectedJournalChangeIntegrationTests,SelectedJournalChangeSummarizerTests,PeriodSummaryIntegrationTests,PeriodSummaryEligibilityAssessorTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg05-owned-group-source-mysql.log 2>&1" exit0:135tests/0failures/0errors/0skipped. Counts target/core05bg05-owned-group-source-mysql-verification.json. No remaining failures.
- [x] Actual MySQL full DTO old/new snapshot, repair, restart, deleted-child and dump restoration now include full retained source proof. One binding equals owned ChargeEvidenceService proof with two outside-period children; foreign source proof absent; fresh conflict/deleted child remove binding; repair/restore reproduce exact result. Existing balances/recovery assertions retained. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after cleanup. No retained DB/service changes.
- [x] Checklist/overview/semantics/inventory synchronized. No ownership/snapshot/global history acceptance from supplied constructors, no complete expenses/P&L/historical balances or release gate promotion. No AI/learner-status or owner-dependency change. Final scoped QA follows.
- [~] B-G05/CORE-05-B2 partial. NEXT pure separately named composite-aware selected cash-change contract: revalidate every retained source proof, global selected/context partition and stale cache, use full matched charge effect once only when parent selected, never add represented child effects again. Child-only/outside-period/missing/conflicting/limited evidence must withhold affected scope; original direct scopes unchanged. No inferred all-debt parent-only result or complete expense/P&L/balance claim. Test overlap/negative debt/refund/boundaries/limits, then owned integration and MySQL equality. B-G06query-cost/public reports unfinished; owner dependencies exclusively DEPLOYMENT_CHECKLIST.md.


- [x] Final scoped whitespace PASS across11changed files; overview/checklist local Markdown links PASS. Source hashes target/core05bg05-owned-group-source-source-hashes.json. No remaining failures. NEXT composite-aware selected cash contract as above; B-G05partial.

## 2026-11-27 owned source retention MySQL assertions written

- [~] Existing charge-period old/new snapshot/repair/restart/deleted-child/dump equality now includes full retained proof. Explicit one binding equals actual owned ChargeEvidenceService proof/two outside-period children, foreign absence, conflict/deleted-child empty bindings. No composite cash sums promoted. NEXT local result then enabled MySQL suite; pending.

## 2026-11-27 owned group/source retention tests written

- [~] Two new tests verify immutable full70.00charge/-40.00source effect, no direct composite sums/no writes/service loops, and corrupted funding removes proof while retaining raw rows. Existing partial/child-only/foreign source/global-limit cases now assert retained proof or its absence. NEXT affected Maven suite; pending; MySQL extension pending.

## 2026-11-27 owned grouped source retention written

- [~] Immutable GroupedChargeEvidence gains sourceEvidence with supplied three-argument constructor preserved. PeriodChargeAdapter reuses existing globally checked/bounded proofs, revalidates one binding per verified group and retains full owned proof without extra SQL/service loop. Binding failure yields incomplete/raw groups retained/no attached proofs. Existing global competing-parent/child and source/candidate budgets preserved. Direct scopes unchanged; no composite period calculation/writer/schema/API/AI change.
- [ ] Tests not run. NEXT retention/privacy/partial/global-limit/snapshot and MySQL recovery checks; B-G05partial.

## 2026-11-27 B-G05 supplied charge group/source binding verified

- [x] Added ChargeGroupSourceEvidence/ChargeGroupSourceReconciler: recompute full charge proof, reject stale comparison, regroup exact selected rows/context and retain immutable full proof only on exact match. Six new tests cover full/partial selection, missing/limited/child-only context, stale/duplicate/representative/context conflicts, oversize/unrelated proof and actual owned writer negative-debt evidence/no writes.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=ChargeGroupSourceReconcilerTests,SelectedJournalChangeIntegrationTests,SelectedJournalChangeSummarizerTests,PeriodSummaryIntegrationTests,PeriodSummaryEligibilityAssessorTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg05-group-source.log 2>&1" exit0:132tests/0failures/0errors/0skipped. Counts target/core05bg05-group-source-verification.json. No remaining failures. Scoped whitespace and overview/checklist local links PASS. Source hashes target/core05bg05-group-source-source-hashes.json.
- [x] Pure contract only: no owned reader output or existing direct-sum behavior changed, no composite period cash total, ownership/snapshot/global partition certification or independent MySQL state. No writer/schema/API/AI/learner-status or retained DB/service change. Checklist/overview/semantics/inventory synchronized.
- [~] B-G05/CORE-05-B2 partial. NEXT preserve validated full charge proof in immutable owned bounded group output using existing PeriodChargeAdapter batch evidence. Enforce global uniqueness/competing proofs/selection and source limits; no per-charge service loop. Revalidate cache/selected/context partition, keep direct scopes unchanged, and extend owned tests/MySQL source-change/restart/restore before any new composite cash calculation. Parent-only missing history, child-only/outside-period and conflicting context stay unavailable. B-G06/public reports remain unfinished; owner dependencies only DEPLOYMENT_CHECKLIST.md.

## 2026-11-27 supplied group/source tests written

- [~] Six cases cover full immutable proof, parent-only/partial selection context, missing/limited/child-only evidence, stale cache/representative/context/duplicate conflicts, oversize/unrelated proof and actual owned writer mixed-funding negative-debt context/no writes. NEXT affected Maven suite; pending. Pure contract only; no reader/period totals changed.

## 2026-11-27 B-G05 supplied charge group/source contract written

- [~] Added immutable ChargeGroupSourceEvidence/pure constructor-injected reconciler. Recomputes charge source comparison then regroups exact selected rows; requires identical selected/context partition. Matched output retains immutable full source proof and group; all unavailable results withhold both. No period totals/ownership/whole-period partition proof or writer/schema/API/AI change. Existing direct scopes unchanged.
- [ ] Tests not run. NEXT partial-selection/context/conflicting/stale/limited/actual writer negative-debt tests; owned batch integration/MySQL pending. B-G05partial.

## 2026-11-26 B-G05 owned selected direct-change sums verified

- [x] JournalPeriodService attaches selectedDirectChanges inside existing owned read-only REQUIRES_NEW/REPEATABLE_READ snapshot after coverage/eligibility. Constructor injection; no new SQL, user lookup, independent reader or financial writes. Three pure coverage passes/two eligibility passes/one summarizer revalidate caches. Raw rows/proofs/grouping/limitations retained. Supplied DTO constructors preserved; replacing assessment or eligibility invalidates derived sums. Limitation names selected direct changes rather than complete totals.
- [x] Local cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SelectedJournalChangeIntegrationTests,SelectedJournalChangeSummarizerTests,PeriodSummaryIntegrationTests,PeriodSummaryEligibilityAssessorTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg05-owned-changes.log 2>&1" exit0:126tests/0failures/0errors/0skipped. Five new integration cases cover owned/foreign signed values/no writes, null/zero/cache invalidation, shared independent read-only snapshot/fixed queries, actual credit refund and1001row raw retention/no partial sums. Evidence target/core05bg05-owned-changes-local-verification.json.
- [x] Final process-local V3_JOURNAL_MYSQL=true restored in finally; cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,SelectedJournalChangeIntegrationTests,SelectedJournalChangeSummarizerTests,PeriodSummaryIntegrationTests,PeriodSummaryEligibilityAssessorTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg05-owned-changes-mysql.log 2>&1" exit0:127tests/0failures/0errors/0skipped. Evidence target/core05bg05-owned-changes-mysql-verification.json. No remaining failures.
- [x] Actual MySQL full DTO source-change/repair/restart/deleted-child/dump restoration now covers selected sums. Valid selected1234.55settled/0.01reserved, old uninitialized null, new source conflict null-both, empty deleted selection0.00only in direct scope/full history false and grouped composite null-both. Existing financial/recovery checks retained. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after cleanup. No retained user database/service changes.
- [x] Checklist/overview/semantics/inventory synchronized; no writer/schema/index/public API/AI/learner-status change, no complete expense/P&L/historical balance or release acceptance. Existing weighted-average portfolio unchanged. Final scoped QA below.
- [~] B-G05/CORE-05-B2 partial. NEXT scoped composite cash-effect evidence contract: PeriodChargeAdapter computes full ChargeEvidence before grouper drops amounts/source proof. Preserve/revalidate that existing bounded same-snapshot proof in immutable group output before considering a separately named reconciled cash-change scope. Identity grouping alone cannot authorize amounts; parent-only/child-only/outside-period/missing/conflicting cases remain explicit, selected direct scopes stay unchanged. No per-charge service loop, parent+child sums, inferred debt or full expenses/P&L/historical balances. Add pure contradiction/overlap/negative-debt/boundary tests, then owned integration/MySQL evidence. B-G06query-cost/public reports remain unfinished; owner dependencies exclusively DEPLOYMENT_CHECKLIST.md.


- [x] Final scoped whitespace PASS across13changed files; overview/checklist local Markdown links PASS. Source hashes: target/core05bg05-owned-changes-source-hashes.json. No remaining failures. NEXT composite cash-effect evidence contract as above; B-G05partial.

## 2026-11-26 owned direct-change MySQL assertions written

- [~] Full DTO equality now includes attached selected changes across concurrent source change/repair/restart/deleted child/dump restore. Explicit valid selected1234.55settled/0.01reserved, old uninitialized null, fresh conflict null-both, deleted selection zero only in named direct scope and grouped composite null-both. No account balance/expense reconstruction. NEXT local result then enabled MySQL suite; pending.

## 2026-11-26 owned direct-change tests written

- [~] Five integration cases cover owner/foreign signed values/no writes, null-versus-empty-zero/cache invalidation, same independent read-only repeatable resource/fixed queries, actual credit-refund null-settled/zero-reserved,1001row raw retention/no partial sums. Existing eligibility callback updated for recheck with attached eligibility. NEXT affected suite; pending. MySQL extension pending.

## 2026-11-26 B-G05 owned selected changes attached

- [~] JournalPeriodService attaches selectedDirectChanges inside existing owned read-only repeatable snapshot after eligibility. Internal DTO constructors preserved; replacing assessment/eligibility invalidates derived sums. Constructor injection and fixture spy wiring. Three pure coverage passes/two eligibility passes/one summarizer; no extra SQL or independent readers. Limitation text now names scoped direct changes/no account expense totals.
- [ ] Tests not run. NEXT ownership/null-zero/refund/limits/cache invalidation/shared snapshot and MySQL full DTO recovery assertions. No writer/schema/public API/AI change; B-G05partial.

## 2026-11-26 B-G05 supplied selected direct-change sums verified

- [x] Added immutable SelectedJournalChangeSummary and pure constructor-injected SelectedJournalChangeSummarizer. Recomputes eligibility/coverage; stale attached verdict blocks money output. Sum verified signed funding deltas for RESERVE/SPEND/RELEASE, action deltas for other supported direct rows, per bucket. Exact19digit row/22digit aggregate money under1000rows; no rounding/narrowing. Unavailable whole bucket null, eligible empty/zero0.00. Composite parent/children/full expenses/P&L/historical balances unavailable; no partial sum, current snapshot or independent reader combination.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SelectedJournalChangeSummarizerTests,PeriodSummaryIntegrationTests,PeriodSummaryEligibilityAssessorTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg05-direct-changes.log 2>&1" exit0:121tests/0failures/0errors/0skipped. Nine new cases cover null/empty, signed changes/no writes, actual mixed-source reservation/spend/settled refund (5.00settled/10.00reserved change), actual unknown-credit refund (null settled/0.00reserved), grouped negative-debt charge withheld, stale caches, limit/invalid/grouping gaps, half-open/ties,1000max-money aggregate99999999999999999990.00/1001sentinel. Evidence target/core05bg05-direct-changes-verification.json. No remaining failures.
- [x] Pure supplied-evidence component only, not attached to owned reader. No ownership/database/snapshot proof or independent MySQL state; earlier recovery tests do not certify future integration. No writer/schema/public API/AI/learner-status change; retained user DB/services untouched. Checklist/overview/semantics/inventory synchronized; final scoped QA below.
- [~] B-G05/CORE-05-B2 partial. NEXT attach selected direct-change summary inside existing JournalPeriodService owned snapshot with constructor injection, raw/eligibility/coverage/limitations retained, no new SQL or cross-reader call. Invalidate derived sums if assessment/eligibility is replaced. Add owned/foreign/empty/null-zero/refund/limit/fixed-query tests plus actual MySQL source conflict/repair/restart/deleted-child/dump restoration full DTO equality. Composite/full expenses/P&L/historical balances still unavailable. B-G06query-cost/public reporting API/screens/export unfinished; owner dependencies exclusively DEPLOYMENT_CHECKLIST.md.


- [x] Final scoped whitespace PASS across9changed files; overview/checklist local Markdown links PASS. Source hashes: target/core05bg05-direct-changes-source-hashes.json. No remaining failures. NEXT owned selected direct-change attachment as above; B-G05partial.

## 2026-11-26 selected direct-change tests written

- [~] Nine cases cover null versus initialized empty0.00, signed cash/no writes, actual writer mixed-source reserve/spend/settled refund, unknown-credit refund per-bucket null/zero, grouped negative-debt charge withholding, stale caches, limits/invalid/grouping gaps, half-open/ties and1000max-money22digit aggregate/1001sentinel. NEXT affected Maven suite; pending. Pure rule not integrated.

## 2026-11-26 B-G05 selected direct-change sums written

- [~] Added immutable SelectedJournalChangeSummary and pure constructor-injected summarizer. Recomputes eligibility; stale attached verdict blocks direct output. Per-bucket signed funding effects or nonfunding action deltas only; exact19digit row/22digit aggregate money under1000rows. Unavailable null versus eligible empty0.00. No composite/expense/P&L/historical-balance totals, cross-reader sums, DB/ownership proof or writer/schema/API/AI change.
- [ ] Tests not run. NEXT signed/empty/null/stale/refund/grouped negative debt/half-open/max-money/bounds tests. Pure rule not integrated; B-G05partial.

## 2026-11-26 B-G05 owned summary eligibility verified

- [x] JournalPeriodService attaches immutable summaryEligibility after coverage assessment and before leaving its owned read-only REQUIRES_NEW/REPEATABLE_READ transaction. Recomputes coverage in memory (two pure passes) with no new SQL, user lookup, reader loop or separate snapshot. Raw rows/funding/grouping/limitations retained; internal supplied constructors preserved, replacing assessment invalidates eligibility. No amounts/totals/writer/schema/public API/AI change.
- [x] Local cmd.exe /d /c ".\mvnw.cmd -q -Dtest=PeriodSummaryIntegrationTests,PeriodSummaryEligibilityAssessorTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg05-owned-eligibility.log 2>&1" exit0:112tests/0failures/0errors/0skipped. Four new integration cases cover owned/foreign/empty scopes, shared independent repeatable snapshot/fixed queries/no writes, invalid/missing raw retention/cache invalidation and1001row truncation. Evidence target/core05bg05-owned-eligibility-local-verification.json.
- [x] Final process-local V3_JOURNAL_MYSQL=true restored in finally; cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,PeriodSummaryIntegrationTests,PeriodSummaryEligibilityAssessorTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg05-owned-eligibility-mysql.log 2>&1" exit0:113tests/0failures/0errors/0skipped. Evidence target/core05bg05-owned-eligibility-mysql-verification.json. No remaining failures.
- [x] Extended actual MySQL full DTO source-change/repair/restart/deleted-child/dump restoration checks now cover eligibility. Old uninitialized view unavailable; valid owned direct scopes eligible/full expenses unavailable; fresh source conflict blocks both direct scopes while old snapshot equality holds. Verified composite grouping remains outside direct scope. Existing financial assertions retained. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after cleanup. No retained user DB/service changes.
- [x] Checklist/overview and semantics/inventory synchronized; no complete summary/P&L/historical balance or release acceptance claimed. Existing weighted-average portfolio unchanged; no AI/learner-status or owner-dependency change. Final scoped QA below.
- [~] B-G05/CORE-05-B2 partial. NEXT pure immutable selected-journal direct-change summary: recompute eligibility rather than trust cached verdicts, only sum eligible settled/reserved fields within one supplied period, exact money and per-bucket unavailable/null versus verified zero. Preserve refund bucket distinction; composite charges/children and full expenses/P&L/opening/closing/running balances remain unavailable. Test boundaries/empty, signed changes, unknown/invalid/stale/limits and actual writer overlap/negative debt; then integrate inside same owned transaction and extend MySQL equality. No cross-reader/cross-snapshot totals. B-G06query-cost/public reporting API/screens/export remain unfinished; owner dependencies exclusively DEPLOYMENT_CHECKLIST.md.


- [x] Final scoped whitespace PASS across12changed files; overview/checklist local Markdown links PASS. Source hashes: target/core05bg05-owned-eligibility-source-hashes.json. No remaining failures. NEXT selected direct-change sum rules as above; B-G05partial.

## 2026-11-26 owned eligibility MySQL assertions written

- [~] Extended full journal DTO recovery/source-change checks to summaryEligibility. Assert old uninitialized unavailable, new matched direct scopes eligible/full expenses unavailable, concurrent source conflict changes fresh eligibility while old snapshot equality holds; verified composite grouping still blocked in direct scope. Existing restart/deleted-child/dump restoration equality now includes attached eligibility. NEXT local result then enabled MySQL suite; pending.

## 2026-11-26 owned summary eligibility tests written

- [~] Four integration cases cover owner/foreign/empty scopes, same independent read-only repeatable resource/one eligibility call/fixed queries/no writes, invalid/missing raw-row retention and assessment replacement invalidation,1001selection/first1000unavailable scopes. NEXT affected Maven suite; pending. MySQL assertions pending.

## 2026-11-26 B-G05 owned eligibility integration written

- [~] JournalPeriodService attaches immutable summaryEligibility before leaving existing owned read-only repeatable snapshot. Internal DTO preserves supplied-evidence constructors; changing assessment clears derived eligibility. Coverage assessed then rechecked by eligibility rule (two pure passes, no extra SQL). Synthetic fixture spies eligibility; prior coverage call-count assertion updated accordingly. No totals/writer/schema/public API/AI change.
- [ ] Tests not run. NEXT owned scope/raw retention/bounds/snapshot tests and MySQL full DTO recovery checks. B-G05 partial.

## 2026-11-26 B-G05 supplied summary eligibility verified

- [x] Added immutable PeriodSummaryEligibility and constructor-injected pure PeriodSummaryEligibilityAssessor. Separate selected-journal settled/reserved direct-change scopes; recomputes coverage and rejects stale assessment/interpretation/funding caches, invalid/uninitialized/pre-initialization/limited/missing/conflicting/unsupported/grouping states. Unknown credit refund blocks settled scope, while independently known reserved scope can remain eligible. Composite parent/child rows remain outside direct scope even if identity grouped. Full account expenses/P&L/historical balances always unavailable.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=PeriodSummaryEligibilityAssessorTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg05-summary-eligibility.log 2>&1" exit0:108tests/0failures/0errors/0skipped. Eight new cases cover empty initialized/uninitialized scope, direct equal-time rows/no writes, stale/forged caches, limits/grouping gaps, unsupported/invalid/missing funding, actual writer credit-origin refund, verified grouped negative-debt charge and null/1001/outside-boundary evidence. Counts target/core05bg05-summary-eligibility-verification.json. No remaining failures.
- [x] Result is diagnostic eligibility only, containing no amounts/totals, ownership/snapshot certification, complete summary-ready flag or combination of independent readers. Empty supplied direct scope can be eligible without asserting zero account activity. Existing weighted-average portfolio behavior unchanged; no writer/schema/API/AI/learner-status or retained DB/service change. Pure rule has no independent MySQL state; future integration requires new evidence. Semantics/checklist/overview/inventory synchronized; final scoped QA follows.
- [~] B-G05/CORE-05-B2 partial. NEXT attach immutable eligibility to JournalPeriodService inside its existing owned snapshot, preserving raw rows/assessment/limitations and keeping composite/full expense/P&L/historical balance scopes unavailable. Add ownership, raw retention, stale/unavailable and same-snapshot/fixed-query tests plus actual MySQL concurrent-change/restart/restore DTO equality. Only then consider explicit eligible selected-direct-change sums in a later unit, with no cross-snapshot totals or double-counting. B-G06query-cost review/public API/screens/export unfinished. Owner dependencies exclusively DEPLOYMENT_CHECKLIST.md.


- [x] Final scoped whitespace PASS across9changed files; overview/checklist local Markdown links PASS. Source hashes: target/core05bg05-summary-eligibility-source-hashes.json. No remaining failures. NEXT owned eligibility integration as above; B-G05 partial.

## 2026-11-26 B-G05 eligibility tests written

- [~] Eight cases cover empty initialized/uninitialized/no fullsummary grant, equal-time direct rows/no writes, stale assessment/forged caches, selection/funding/grouping gaps, unsupported/invalid/missing sources, actual writer credit-refund per-bucket difference, grouped charge/negative debt overlap, and null/1001/outside-boundary evidence. NEXT affected Maven suite; pending. No DB integration/MySQL acceptance claimed for pure eligibility.

## 2026-11-26 B-G05 supplied summary eligibility written

- [~] Added immutable PeriodSummaryEligibility/pure constructor-injected assessor for separate selected-journal settled/reserved direct-change scopes. Recomputes coverage/cache consistency; initialization, limits, unsupported/invalid/missing/conflicting/grouping/composite evidence block scope. Unknown credit refund blocks settled scope while preserving independently known reserved change. Full expenses/P&L/historical balances always unavailable. No sums, cross-reader combination, ownership/DB/snapshot proof or writer/schema/API/AI change.
- [ ] Tests not run. NEXT malformed/stale/empty/bounds/overlap and actual writer refund/negative-debt/grouped charge tests. Pure scope not integrated; B-G05 partial.

## 2026-11-26 B-G04 owned pending policy reader verified

- [x] Added immutable PendingPolicyPeriodEvidence plus constructor-injected repository/service and synthetic fixture wiring. Active owned identity, same read-only REQUIRES_NEW/REPEATABLE_READ snapshot, bounded half-open max366day whole-second range. Private original journal fingerprints and all owned cash-credit candidates, including settled/consumed/outside-period sources. Independent1001sentinels; first1000raw journal rows retained with policy withheld on limits. At most3reporting reads, no per-row service loop; no hashes/source metadata/foreign candidates exposed.
- [x] Local cmd.exe /d /c ".\mvnw.cmd -q -Dtest=PendingPolicyPeriodServiceTests,PendingCreditPolicyReconcilerTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg04-owned-policy.log 2>&1" exit0:113tests/0failures/0errors/0skipped. Six new actual-writer-backed adapter cases cover ownership/privacy/no writes, outside-period consumed/settled sources, malformed/missing evidence,1000/1001bounds and same independent snapshot/fixed queries. Evidence target/core05bg04-owned-policy-local-verification.json.
- [x] Final process-local V3_JOURNAL_MYSQL=true restored in finally; cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,PendingPolicyPeriodServiceTests,PendingCreditPolicyReconcilerTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg04-owned-policy-mysql.log 2>&1" exit0:114tests/0failures/0errors/0skipped. Evidence target/core05bg04-owned-policy-mysql-verification.json. No remaining failures.
- [x] Actual MySQL helper uses SettlementFunds.journal fingerprints and owned/foreign synthetic settled zero-remaining candidates outside period. Existing read preserves REUSABLE despite concurrent candidate corruption; fresh read withholds, repair restores proof. Foreign exclusion/end exclusion, restart/full DTO equality, missing-candidate raw retention and dump-restored DTO equality pass. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after cleanup. No retained database/service change.
- [x] B-G04 complete within retained-provenance review and owned original-policy evidence scope. Current/refund availability not inferred; credit-origin historical refund destinations and parent-only composite charge remain unavailable where evidence is absent. No writer/schema/index/public API/AI or learner-status change; no complete history/account expenses/balance reconciliation or release acceptance. Candidate bounds are not scan-cost acceptance. Checklist/overview/semantics/inventory synchronized; final QA below.
- [~] CORE-05-B2 remains partial. NEXT B-G05 define and test coverage-aware period/account summary eligibility contract: explicit per-bucket scope, unavailable reasons and contradictory/stale evidence rejection; no partial expense totals, fabricated opening/closing/running balances or sum across independent reader snapshots. Retain weighted-average portfolio methodology and all overlaps/negative debt/boundary states. Then B-G06 query-cost review before public report API/UI/export. Owner dependencies exclusively DEPLOYMENT_CHECKLIST.md; no new capture schema/backfill authorized.


- [x] Final scoped whitespace PASS across12changed files; overview/checklist local Markdown links PASS. Source hashes: target/core05bg04-owned-policy-source-hashes.json. No remaining failures. NEXT B-G05 as above; CORE-05-B2 partial.

## 2026-11-26 owned pending policy MySQL checks written

- [~] Added isolated helper using actual SettlementFunds.journal fingerprints and synthetic owned/foreign settled zero-remaining candidates outside period. Concurrent candidate policy change must preserve old match/new withheld proof, repair restores result; other-user exclusion/end exclusion, restart/full DTO equality and deleted-candidate/dump restoration equality. No retained database changes. NEXT local result then enabled MySQL plus affected suite; pending.

## 2026-11-26 owned pending policy tests written

- [~] Six actual-writer-backed adapter cases cover settled/consumed/outside-period candidates/no writes/hash privacy, foreign candidate/journal exclusion, missing/corrupt/altered evidence raw retention,1000/1001candidate and selected bounds, identity/time validation, and same independent read-only repeatable snapshot/fixed queries. NEXT affected Maven suite; pending. MySQL extension pending.

## 2026-11-26 B-G04 owned pending policy reader written

- [~] Added immutable period DTO/repository/service and synthetic fixture wiring. Active server identity, one read-only REQUIRES_NEW/REPEATABLE_READ snapshot, half-open whole-second max366day supported timestamp range. Owned pending journals/private fingerprint and all owned cash-credit candidates (no state/date filter), separate1001sentinels; retain first1000raw rows and withhold proofs on bounds. At most coverage/selection/candidate reads; no per-row service queries or exposed hashes/source metadata.
- [ ] Tests not run. NEXT ownership/missing/corruption/outside-period/limits/snapshot checks, then actual MySQL restart/restore. No writer/schema/API/AI change; B-G04 partial.

## 2026-11-26 B-G04 supplied pending instruction proof verified

- [x] Reviewed retained pending-policy/refund/composite provenance against SettlementFunds writers and current classifiers. Original pending instructions can be corroborated through stored SHA256 fingerprint plus full candidate metadata; current obligation status cannot prove refund destination. Existing exact composite pair proof remains necessary; parent-only charge stays incomplete. Decision table added to CORE05_REPORTING_SEMANTICS.md.
- [x] Added immutable PendingCreditPolicyEvidence and pure PendingCreditPolicyReconciler.1000candidate bound; exact positive money, valid writer metadata, unique candidate identity, full length-prefixed instruction hash match; exactly one match required. Unknown/missing/limited evidence withholds policy and identity; ambiguity/invalid evidence mismatch. No prefix/amount-only inference, checksum decoding, ownership proof, historical refund/availability/account history assertion. No DB/writer/schema/API/AI change.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=PendingCreditPolicyReconcilerTests,PeriodFundingTests,FundingEffectClassifierTests,ChargeEvidenceReconcilerTests,ChargeEvidenceServiceTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,PeriodCoverageAssessorTests,PeriodCoverageIntegrationTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg04-pending-policy.log 2>&1" exit0:107tests/0failures/0errors/0skipped. Seven new actual-writer-backed tests cover both policies/no changes to stored records, remaining/status independence, altered metadata, missing/limited/duplicate/ambiguous context,1000/1001bounds, invalid hash/money/reference/action and Unicode/colon encoding. Counts target/core05bg04-pending-policy-verification.json. No remaining failures.
- [x] Pure component has no independent MySQL state; no future owned adapter/recovery acceptance implied. Retained user database/services untouched, unrelated work preserved. Simple checklist/overview and semantics/inventory synchronized; no AI/learner-status change or owner-dependency removal. Final scoped QA follows.
- [~] B-G04/CORE-05-B2 partial. NEXT bounded owned pending instruction/candidate batch adapter in same read-only repeatable snapshot, retrieving original fingerprint privately and outputting only authorized matched identity/policy. Candidate universe must include owned obligations outside selected period and settled/consumed sources; fail unavailable under global bounds, no per-row service loop or source-key prefix guessing. Add ownership, conflicting/missing/multiple-candidate/bounds/snapshot tests and actual MySQL restart/restore before integration acceptance. Refund/parent-only gaps stay explicit; B-G05/06/public reports remain unfinished. New capture schema would require separate impact review; owner dependencies exclusively DEPLOYMENT_CHECKLIST.md.


- [x] Final scoped whitespace PASS across9changed files; overview/checklist Markdown local links PASS. Source hashes: target/core05bg04-pending-policy-source-hashes.json. No remaining failures. NEXT owned pending instruction adapter as above; B-G04 remains partial.

## 2026-11-26 B-G04 instruction proof tests written

- [~] Seven actual-writer-backed tests cover both policies/no writes, status/remaining independence, changed original metadata, missing/limited/duplicate/ambiguous candidates,1000/1001bounds, invalid fingerprint/money/reference/action, Unicode/colon canonical encoding without prefix linkage. NEXT affected Maven suite; pending. No owned DB adapter or MySQL acceptance claimed.

## 2026-11-26 B-G04 pending instruction proof written

- [~] Reviewed SettlementFunds creditPending/journal/returnSource/chargeDebt and existing classifiers. Original pending credit fingerprint retains policy/source/exchange/segment/trade date/amount via length-prefixed SHA256; current obligation status cannot prove historical refund destination. Existing composite pair proof remains required; parent-only charge stays incomplete.
- [~] Added immutable PendingCreditPolicyEvidence and pure PendingCreditPolicyReconciler: bounded1000supplied candidates, reconstruct original instruction hash, exact positive amount, unique identity and unambiguous match; no prefix guessing or hash decoding. Caller still owes owned snapshot/candidate coverage. No DB/writer/schema/API/AI change.
- [ ] Tests not run. NEXT actual-writer matches for both policies, changes/ambiguity/missing/bounds and unavailable output tests. Owned batch integration/MySQL pending; B-G04 partial.

## 2026-11-26 B-G03 owned MIS period linkage verified

- [x] ExecutionFeePeriodRepository/Service now batch selected owned MIS ticket metadata, owned position and event links in the existing read-only REQUIRES_NEW/REPEATABLE_READ snapshot.100ticket batches/global1001sentinel. Foreign events detected internally; no foreign metadata returned. Pure linkage proof gates ticket slice; selected raw owned fills retained on missing/conflicting/limited context. Canonical fill fee once, event/ticket aggregate never added. No per-position service transaction, writer/schema/public API/AI change.
- [x] Local command cmd.exe /d /c ".\mvnw.cmd -q -Dtest=ExecutionFeePeriodServiceTests,IntradayTicketSliceReconcilerTests,TicketFeeSliceReconcilerTests,TicketFeeServiceTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,PaperTradingTests,FreshSchemaTests test > target\core05bg03-mis-period.log 2>&1" exit0:104tests/0failures/0errors/0skipped. Four new owned cases cover event-outside-period selection, missing/foreign/conflicting context,101ticket batching/global sentinel and shared snapshot. Evidence target/core05bg03-mis-period-local-verification.json.
- [x] Final process-local V3_JOURNAL_MYSQL=true restored in finally; cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,ExecutionFeePeriodServiceTests,IntradayTicketSliceReconcilerTests,TicketFeeSliceReconcilerTests,TicketFeeServiceTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,PaperTradingTests,FreshSchemaTests test > target\core05bg03-mis-period-mysql.log 2>&1" exit0:105tests/0failures/0errors/0skipped. Evidence target/core05bg03-mis-period-mysql-verification.json. No remaining test failures.
- [x] Extended isolated12-reader MySQL proof: old snapshot retains0.30MIS fee despite concurrent event corruption; new read withholds fee; foreign event position metadata withheld, repaired link restored. Full integrated DTO equality after restart and dump restoration; deleted MIS events withhold ticket slice before restore. Existing balances/interest/recovery assertions retained. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after test cleanup. No retained user database/service touched.
- [x] B-G03 complete within selected owned paper-fill fee evidence scope. MIS_EVENT_ONLY_HISTORY_NOT_SELECTED and OTHER_PRODUCT_COVERAGE_NOT_CERTIFIED explicitly retain event-only/legacy/option/expiry/IPO gaps; no complete expenses/history/P&L/account balances claimed. Result limits do not certify scan cost. CORE-05-B2 remains partial; no release gate promoted.
- [~] NEXT B-G04: review pending-policy/refund/composite historical provenance against actual writers and existing classifier/grouping contracts. Resolve only links supported by retained evidence; unknown status-at-event/refund destinations remain unknown, parent-only charge incomplete. No historical backfill/inferred prefix links or new capture schema without separate impact review. B-G05/06 and public reports remain unfinished. Owner dependencies stay exclusively in DEPLOYMENT_CHECKLIST.md; no AI/learner-status change.
- [x] Final scoped whitespace PASS across11changed files; overview/checklist local Markdown links PASS. Final source hashes: target/core05bg03-mis-period-source-hashes.json. No remaining failures. NEXT B-G04 as above; CORE-05-B2 remains partial.

## 2026-11-26 owned MIS MySQL checks written

- [~] Extended12-reader synthetic test: concurrent MIS event fee conflict preserves old0.30slice, new snapshot withholds; foreign event identity withheld, repaired link restored. Existing full DTO restart/dump equality now covers integrated MIS proof; removed events must withhold selected ticket slice before restore. No retained database touched. NEXT local result then enabled MySQL/affected suite; pending.

## 2026-11-26 owned MIS period tests written

- [~] Four new integration tests cover event outside period/fill fee once/no ticket writes, event conflicts/foreign event metadata withholding/missing event/foreign position,101MIS-ticket batching/global sentinel with raw retention, and same repeatable read-only resource/no per-ticket fee-service reads. NEXT affected Maven suite; pending. Actual MySQL extension pending.

## 2026-11-26 owned MIS period integration written

- [~] Added selected owned ticket metadata and bounded100-ticket MIS position/event context batches (global1001sentinel) in existing read-only repeatable snapshot. Owned position join; foreign event detected internally with no foreign metadata output. MIS slice requires pure linkage proof, otherwise verified slice withheld; raw owned selection retained. No per-position service loop/writer/schema/API/AI change.
- [ ] Tests not run. NEXT integration ownership/missing/conflict/bounds/snapshot and actual MySQL restart/restore. Event-only history and other products remain explicitly uncertified.

## 2026-11-26 B-G03 supplied MIS ticket slice verified

- [x] Added immutable IntradayTicketSliceEvidence and pure constructor-injected IntradayTicketSliceReconciler after reviewing normal and forced-close IntradayTrading writes. Full ticket proof recomputed; MIS FILLED ticket, matching event key/position/stock/direction/side/units/exact fee, single leg0 fill. Canonical fill timestamp selects [from,to); repeated event/ticket fee never added. Missing/limited context incomplete, conflicts withhold slice. No DB/ownership/position-P&L/account-completeness proof.
- [x] Initial command cmd.exe /d /c ".\mvnw.cmd -q -Dtest=IntradayTicketSliceReconcilerTests,ExecutionFeePeriodServiceTests,TicketFeeSliceReconcilerTests,TicketFeeServiceTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,PaperTradingTests,FreshSchemaTests test > target\core05bg03-mis-slice.log 2>&1" exit0:99tests/0failures/0errors/0skipped. Final cmd.exe /d /c ".\mvnw.cmd -q -Dtest=IntradayTicketSliceReconcilerTests,IntradayFeeServiceTests test > target\core05bg03-mis-slice-final.log 2>&1" exit0:13tests/0failures/0errors/0skipped. Separate counts target/core05bg03-mis-slice-{initial,final}-verification.json. Seven new tests cover all four direction/event combinations, boundaries/outside-period conflicts, missing/duplicate/truncated evidence, identity/metadata/leg/quantity/unsupported cases, exact money/zero/invalid period and persisted-record agreement with actual owned IntradayFeeService while ticket/balance unchanged.
- [x] No writer/schema/API/AI change or retained account/service modification. Pure component has no independent MySQL state; previous owned-reader MySQL evidence does not certify future integration. No remaining test failures. Checklist/overview and semantics/inventory synchronized; final QA follows.
- [~] B-G03/CORE-05-B2 remain partial. NEXT bounded owned MIS event/ticket/position/full-fill batch integration into ExecutionFeePeriodService in its same repeatable snapshot, with ownership/foreign/missing/limit withholding, raw selection preserved and no per-position service loop. Add actual MySQL concurrent snapshot/restart/restore. Existing reader still reports MIS_EVENT_LINKAGE_NOT_CHECKED. Other-product coverage and complete expense totals/public reports remain unfinished. No owner dependency or learner-status change.


- [x] Final scoped whitespace QA PASS across10changed files; overview/checklist local Markdown links PASS. No remaining failures. NEXT owned MIS batch integration described above; B-G03 remains partial.

## 2026-11-26 MIS supplied/owned agreement test written

- [~] Added a seventh new test using persisted fixture ticket/event/fills and actual owned IntradayFeeService proof. Compares canonical slice to owned fee once and asserts stored tickets/balance unchanged. Pending final focused rerun after initial affected suite; no production DB integration claimed. NEXT inspect initial result then rerun both changed test classes.

## 2026-11-26 supplied MIS slice tests written

- [~] Six tests cover LONG/SHORT OPEN/CLOSE side mapping, fill-time half-open selection with outside-period conflicts, missing/duplicate/limited context, identity/position/units/unsupported events, ticket metadata/single leg and exact money/zero/invalid periods. Tests pending. NEXT affected Maven suite; DB integration remains pending.

## 2026-11-26 B-G03 supplied MIS ticket linkage written

- [~] Reviewed IntradayTrading normal/forced close writes and existing IntradayFeeService. Added immutable IntradayTicketSliceEvidence and constructor-injected pure IntradayTicketSliceReconciler: full ticket slice recomputed, single leg0 MIS fill, event key/position/stock/direction/side/units/fee checks. Fill timestamp alone selects canonical fee; event/ticket fee never added. No DB/ownership/position-P&L/account completeness proof or writer/schema/API/AI change.
- [ ] Tests not run. NEXT focused missing/conflicting/duplicate/unsupported/bounds/zero/half-open cases and actual owned existing fee-service agreement. Owned batch integration and MySQL remain pending.

## 2026-11-26 B-G03 owned period reader verified

- [x] Existing immutable DTO/repository/service verified with six focused adapter tests. Active user ownership, missing/foreign parent withholding, outside-period conflicts, bounded batches/sentinels and independent shared read-only snapshot pass. No money writer/schema/public API/AI change.
- [x] Local affected suite exit0:93tests/0failures/0errors/0skipped (target/core05bg03-execution-period.log). Final process-local V3_JOURNAL_MYSQL=true restored in finally; cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,ExecutionFeePeriodServiceTests,TicketFeeSliceReconcilerTests,TicketFeeServiceTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,PaperTradingTests,FreshSchemaTests test > target\core05bg03-execution-period-mysql.log 2>&1" exit0:94tests/0failures/0errors/0skipped. Evidence target/core05bg03-execution-period-mysql-verification.json.
- [x] Extended synthetic MySQL to12parallel readers/five coverage waits. Pre-commit ticket slice2.00 remains consistent; subsequent read5.00; foreign fill excluded and other user's orphan parent withheld. End exclusion, restart/full DTO equality, deleted-fill omission and dump-restored DTO equality pass. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after test cleanup. No retained account DB changed.
- [~] B-G03/CORE-05-B2 remain partial. NEXT corroborate MIS event linkage against selected fills/full-ticket context without adding repeated event fees. Other-product legacy/option/expiry/IPO coverage remains unverified. No complete expense total, public reports or release readiness claimed. No AI/learner-status or owner-dependency change.
- [x] Final scoped whitespace check PASS across11changed/relevant files; overview/checklist Markdown local-link check PASS. Source hashes: target/core05bg03-execution-period-source-hashes.json (before this final checkpoint note). No remaining test failures. NEXT MIS event linkage as above; B-G03 remains partial.

## 2026-11-26 execution-fee local pass and MySQL checks written

- [x] Affected Maven suite exit0:93tests/0failures/0errors/0skipped, including six new reader tests. Log target/core05bg03-execution-period.log; counts target/core05bg03-execution-period-verification.json.
- [~] Extended isolated MySQL test to12parallel readers/five coverage waits: old/new full-ticket context, foreign/orphan withholding, end exclusion, restart and deleted-fill/dump restoration equality. New checks pending; NEXT enabled MySQL plus affected suite. Docker responds29.9.3. Python helper unavailable; failed before any edits, completed edits with PowerShell. No retained DB/writer/schema/API/AI change.

## 2026-11-26 continuation: execution-fee reader verification

- [~] Resumed existing B-G03 reader and six written tests; no implementation restarted. NEXT run affected Maven suite below; result pending. MySQL snapshot/restart/restore and MIS linkage remain pending; no release acceptance.
- Command: cmd.exe /d /c ".\mvnw.cmd -q -Dtest=ExecutionFeePeriodServiceTests,TicketFeeSliceReconcilerTests,TicketFeeServiceTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,PaperTradingTests,FreshSchemaTests test > target\core05bg03-execution-period.log 2>&1".

### 2026-11-26 execution-fee reader tests written

- [~] Six tests cover partial-range/full context, identity/foreign/orphan rows, outside-context corruption,102ticket batching/global sentinel,1001selected limit/invalid bounds, and independent shared read-only snapshot/no per-ticket service reads. NEXT affected Maven suite; pending. No MySQL reader acceptance yet.


## 2026-11-26 B-G03 owned execution-fee period reader written

- [~] Added immutable DTO/repository/service: active server identity, selected owned fills with left-owned-ticket join;1001selected sentinel,100-ticket context batches under1001global sentinel, full context without date filter and foreign-child detection with no foreign metadata output. Same read-only repeatable snapshot, per-ticket verified slice only, raw selected rows retained under limits. No per-ticket service loop/writer/schema/API/AI change. MIS linkage and other-product completeness remain explicitly unverified.
- [ ] Tests not run yet. NEXT focused ownership/partial period/corruption/bounds/snapshot verification and affected suites. New MySQL resilience pending. Prior pure-slice pending documentation QA will be closed in this unit?s final checks.


## 2026-11-25 B-G03 supplied ticket fee slice verified

- [x] Added immutable TicketFeeSliceEvidence and pure TicketFeeSliceReconciler after reviewing PaperTrading/IntradayTrading writes. Canonical selected paper-fill fee only; full supplied ticket filled-unit/leg/fee proof precedes half-open selection. Exact money/unique IDs+legs/ticket-link/time/quantity validation, max1000fullfills; missing/limited context incomplete, conflicts mismatch with no subtotal/counts. Matched result is one ticket's selected fill-fee subtotal only, never ticket aggregate plus fills/events or complete account expenses. Supports already-filled portion of partial/cancelled tickets and verified zero slices. No DB/auth/writer/schema/API/AI change.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=TicketFeeSliceReconcilerTests,TicketFeeServiceTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,PaperTradingTests,FreshSchemaTests test > target\core05bg03-ticket-fee-slice.log 2>&1" exit0: 87 tests/0failures/0errors/0skipped. Eight new tests cover partial window and outside context, empty/zero/partial ticket, missing/truncated/invalid/duplicate/mixed evidence, boundaries/ties,1000/1001 and agreement with actual owned TicketFeeService proof without stored-row changes. Evidence target/core05bg03-ticket-fee-slice-verification.json includes suite counts/source hashes. No remaining failures. Pure component has no independent MySQL state; earlier reader recovery checks do not certify future adapter.
- [x] Reporting semantics, checklist/overview and inventory synchronized. Scoped whitespace PASS; final status/local-link QA follows. No AI/learner-status change, no retained accounts/services modified, unrelated work preserved. Owner dependencies only in DEPLOYMENT_CHECKLIST.md; no release acceptance promoted.
- [~] B-G03 and CORE-05-B2 partial. NEXT bounded owned period paper-fill selection with batched owned ticket/full-fill context in one repeatable snapshot; detect foreign/missing ticket-child records without exposing foreign metadata, retain selected raw evidence if context/global bounds fail, use this pure reconciler without per-ticket REQUIRES_NEW service calls. Add ownership/partial-range/bounds/snapshot and actual MySQL restart/restore. Then corroborate MIS event linkage without adding event fees; unknown legacy/option/expiry/IPO coverage stays explicit. No complete expense total or public reports yet.


- [~] Canonical fee/detail, full-ticket context and partial-period semantics documented; simple checklist/overview synchronized while tests run. New pure component does not certify owned period or MIS linkage. NEXT inspect Maven/Surefire. No AI/learner-status change.

### B-G03 ticket fee slice tests written

- [~] Eight tests cover half-open partial slices/full context, partial/cancelled ticket semantics, missing/truncated context, outside-window conflicts, invalid money, duplicate IDs/legs/mixed tickets, stable ties/zero fees,1000/1001 and agreement with actual owned TicketFeeService proof/no stored-row changes. NEXT affected Maven suite; pending.


## 2026-11-25 B-G03 supplied ticket fee slice written

- [~] Reviewed PaperTrading/IntradayTrading fee writes and existing ticket/event checks. Added immutable TicketFeeSliceEvidence and pure TicketFeeSliceReconciler: full-ticket quantity/legs/fee proof before half-open fill selection, max1000 full fills, exact nonnegative fees, duplicate/mixed ticket rejection, per-ticket selected subtotal only. Ticket aggregate/context and intraday events never added. No DB/ownership proof, writer/schema/API/AI change.
- [ ] Verification not run. NEXT partial-period/full-history, missing/conflicting/duplicates/zero/boundary/limit tests and affected suites. Owned period batch adapter and MIS linkage/legacy coverage remain unfinished.


## 2026-11-25 B-G02 owned financing period evidence verified

- [x] Added immutable FinancePeriodEvidence and constructor-injected repository/service. Active server identity, one read-only REQUIRES_NEW/REPEATABLE_READ snapshot, owned half-open whole-second period across open/closed financing positions. Contribution/principal change/accrued/paid interest remain separate typed fields. Owned orphan/foreign-position-linked events retained with positionId and interpretation withheld; unknown/invalid owned-position events explicit.1001sentinel/first1000, max366days/supported timestamp bounds, initialization/history limitations. No current principal/interest snapshot selected/summed, per-position loop, writer/schema/index/public endpoint/AI change. B-G02 complete within internal event-evidence scope; B2 remains partial.
- [x] Initial local affected command exit0 (target/core05bg02-finance-period.log). Final process-local V3_JOURNAL_MYSQL=true restored in finally; cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,FinancePeriodServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,PeriodCoverageIntegrationTests,PeriodCoverageAssessorTests,PeriodChargeAdapterTests,JournalPeriodServiceTests,SettlementFundingServiceTests,SettlementFundsTests,FreshSchemaTests test > target\core05bg02-finance-period-mysql.log 2>&1" exit0:85tests/0failures/0errors/0skipped. Seven new tests cover meanings/open-closed rows/no writes, range/ties/foreign exclusion, missing/foreign position withholding, unknown/invalid events, identity/init, input and1000/1001 bounds, shared independent snapshot/fixed2queries. Evidence target/core05bg02-finance-period-verification.json contains suite counts/source hashes. No remaining failures.
- [x] Isolated MySQL extended to11parallel readers (coverage latch4). Financing-period old view remains uninitialized/empty; new view contains owned2.50interest; foreign user's owned malformed link retains event but withholds position identity/interpretation. End exclusion, restart/full DTO equality, deleted events/empty incomplete-history result and dump restoration equality pass. Existing virtual balance/interest and other reader checks retained. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after test-owned cleanup. No scan-performance or production/visual acceptance certified.
- [x] Reporting acceptance/semantics, checklist/overview and inventory synchronized. Changed-source whitespace PASS; final inline Node whitespace/status/local-link QA PASS. No AI feature/architecture/learning change, no retained account/service changes or unrelated work discarded. Owner dependencies only in DEPLOYMENT_CHECKLIST.md; no release gate promoted.
- [~] CORE-05-B2 partial. NEXT B-G03 source-aware period execution-fee evidence: inspect ticket/fill timestamps and intraday linkage, define one canonical fee representation with full-ticket checks outside selected range and partial-period detail retained, no ticket+fill+intraday sum. Unknown legacy/option/expiry/IPO coverage remains explicit. Implement bounded owned selection/reconciliation tests then MySQL snapshot/restart/restore. No expense total, account balance or public report API/UI/export yet.


### B-G02 local verification passed

- [x] Local affected Maven command exit0 (target/core05bg02-finance-period.log). NEXT final enabled MySQL suite covering all final sources; results pending. Local suite counts will be recorded with final evidence.


- [~] Financing period semantics and simple checklist/overview synchronized while local tests run. Meaning/source ownership/bounds/scan limitations explicit; no expense total or live acceptance claimed. NEXT inspect local result then enabled MySQL final suite. No AI/learning change.

### B-G02 financing period MySQL checks written

- [~] Extended synthetic MySQL test to11parallel readers/coverage latch4: new account-period reader sees old uninitialized/empty view before interest commit, new owned2.50event afterward; other user receives only its owned malformed event with positionID/interpretation withheld. End exclusion, full restart and deleted-event/dump restoration equality added. Only test extension; no retained DB. NEXT finish initial local run, then enabled MySQL plus affected suites.


### B-G02 financing period tests written

- [~] Seven focused tests cover separate borrowing/accrual/payment meanings across open/closed positions, timestamp bounds/ties/foreign row exclusion, orphan/foreign-position withholding, unsupported/invalid retention, initialization/identity/inactive denial, input validation,1000/1001 and shared independent read-only snapshot/fixed queries/no per-position reads. NEXT affected Maven suite; pending.


## 2026-11-25 B-G02 financing period reader written

- [~] Added immutable FinancePeriodEvidence and constructor-injected repository/service. One active-user owned half-open read across financing positions with initialization metadata; left join retains owned orphan/foreign-position-linked events, withholds position ID/interpretation for unverified links. Max366days/whole-second timestamp range,1001sentinel/first1000, separate typed contribution/principal/accrued/paid meanings; closed positions included, no snapshot sum or per-position service calls. No writer/schema/API/AI change.
- [ ] Verification not run. NEXT ownership, time bounds, missing/corrupt/unsupported records, limits and same-snapshot tests; new MySQL resilience pending.


## 2026-11-25 B-G01 owned assessment integration verified

- [x] JournalPeriodService now attaches immutable PeriodCoverageAssessment before leaving its existing owned read-only REQUIRES_NEW/REPEATABLE_READ transaction. Constructor injection, no extra SQL/user resolution/snapshot or money writes. Internal DTO retains unassessed constructor for supplied-evidence diagnostics; owned reader always computes assessment. Raw rows, grouping, limits and unavailable summary flag preserved. B-G01 complete within diagnostic scope; B2 remains partial.
- [x] Process-local V3_JOURNAL_MYSQL=true restored in finally. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,PeriodCoverageIntegrationTests,PeriodCoverageAssessorTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,ChargeEvidenceServiceTests,ChargeEvidenceReconcilerTests,PeriodFundingTests,FundingEffectClassifierTests,JournalPeriodServiceTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,SettlementFundsTests,SettlementLotsTests,CombinedTradeServiceTests,FreshSchemaTests test > target\core05bg01-coverage-integration.log 2>&1" exit0:135tests/0failures/0errors/0skipped. Four new integration cases cover owner/foreign/empty diagnostics, same resource/one assessor call/fixed queries/no writes, invalid/missing evidence and1001row truncation/raw retention/null grouping counts. Eight existing pure tests retain contradiction/boundary coverage. Evidence target/core05bg01-coverage-integration-verification.json contains suite counts/source hashes. No remaining failures.
- [x] MySQL full period DTO equality now includes assessment before/after concurrent candidate/source change, repair, restart and deleted-child/dump restoration. Explicit grouped1->ungrouped0 and UNGROUPED_CHARGE reason checks confirm diagnostic changes with source conflicts/missing children; full summary remains unavailable. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after test-owned cleanup.
- [x] Reporting acceptance matrix/semantics, inventory, checklist/overview synchronized. Final inline Node whitespace/status/local-link QA PASS. No schema/writer/public endpoint/AI/learner-status changes, no retained user accounts/services touched, unrelated work preserved. Owner dependencies only in DEPLOYMENT_CHECKLIST.md; no release gate promoted.
- [~] CORE-05-B2 partial. NEXT B-G02: bounded owned account-period financing event evidence across positions, with explicit half-open range and separate principal/contribution/interest-accrued/interest-paid fields; preserve unknown/invalid/missing-position evidence and no current snapshot+event sums. Review writer/source ownership semantics, then pure/batch adapter tests and actual MySQL snapshot/restart/restore. No per-position REQUIRES_NEW loop, financial totals or reconstructed balances. B-G03..06 and public reporting API/UI/export remain unfinished.


- [~] Owned assessment integration contract and simple overview/checklist synchronized while verification runs. No extra queries or totals claimed; B-G01 completion pending test result. NEXT inspect Maven/Surefire and isolated container cleanup. No AI/learner change.

### B-G01 owned integration tests written

- [~] Four new tests cover attached owned/foreign/empty diagnostics, same read-only transaction and fixed queries/no writes, invalid/missing-source reasons,1001row truncation/raw retention/null grouping counts. Existing assessor tests retain contradiction cases. NEXT enabled MySQL plus affected suites; pending.


## 2026-11-25 B-G01 owned assessment integration written

- [~] JournalPeriodService now attaches immutable computed assessment inside existing transaction. Internal DTO retains unassessed constructor for supplied-evidence diagnostics; actual reader invokes assessor before returning. No extra SQL/snapshot or financial changes. Fixture spies assessor. MySQL full DTO equality now covers assessment, with explicit grouped/ungrouped/unavailable-summary checks across source change and missing child.
- [ ] Verification not run. NEXT integration tests and enabled MySQL/affected suites. No schema/API/AI change; full totals remain absent.


## 2026-11-25 B-G01 pure coverage assessment verified

- [x] Added immutable PeriodCoverageAssessment and constructor-injected pure PeriodCoverageAssessor. Bounded selected/source/group/context counts and stable deduplicated enum reasons for history/initialization/truncation/unsupported/invalid/missing/conflicting funding/refund/grouping states. Recomputes cached action/funding effects, validates time/identity/initialization consistency and raw grouping partition/context/visible charge-child role. Contradictory/unavailable input returns null counts; unavailable grouping has null group counts. FullAccountSummaryAvailable always false. No period money totals, ownership/DB proof or history certification. Outside-selection proof responsibility remains with owned reader.
- [x] Initial cmd.exe /d /c ".\mvnw.cmd -q -Dtest=PeriodCoverageAssessorTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,ChargeEvidenceServiceTests,ChargeEvidenceReconcilerTests,PeriodFundingTests,FundingEffectClassifierTests,JournalPeriodServiceTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,SettlementFundsTests,SettlementLotsTests,CombinedTradeServiceTests,FreshSchemaTests test > target\core05bg01-coverage-assessor.log 2>&1" exit0:129 tests/0failures/0errors/0skipped. After role/cache consistency refinement, final cmd.exe /d /c ".\mvnw.cmd -q -Dtest=PeriodCoverageAssessorTests test > target\core05bg01-coverage-assessor-final.log 2>&1" exit0:8tests/0failures/0errors/0skipped. Eight tests cover empty/initialized/pre-initialization, diagnostics/deduplication, flags/unknown groups, stale caches/partition/roles, bounds/false history and actual writer refund/charge with unchanged money. Evidence target/core05bg01-coverage-verification.json contains separate initial/final counts and source hashes. No remaining failures.
- [x] Reporting semantics/checklist/overview synchronized. Scoped whitespace PASS; final inline Node whitespace/status/local-link QA PASS. No financial writer/schema/API/AI/learner changes; retained user accounts/services and unrelated work preserved. Owner dependencies exclusively in DEPLOYMENT_CHECKLIST.md. Pure assessment has no independent database state and is not yet invoked by period reader.
- [~] B-G01 and CORE-05-B2 remain partial. NEXT integrate assessment into the existing owned period reader response without a second snapshot or money writes, and extend tests/MySQL source-change/restart/restore to full assessment equality and unavailable/contradiction states. Preserve existing raw rows/grouping/limits and no summary totals; full account reconciliation, public reporting API/UI/export and B-G02..06 remain unfinished.


### B-G01 initial test result

- [x] Initial affected Maven suite exit0: 129 tests/0failures/0errors/0skipped (target/core05bg01-coverage-assessor.log). NEXT final focused PeriodCoverageAssessorTests rerun for latest role/consistency refinements; pending. No whole-report readiness claim.


### B-G01 contradiction refinement

- [~] Added exact charge child key/action role check and forged-consistent-cache regression (8tests total); funding-effect mismatch/incomplete counts as conflicting/missing even when source flag claims MATCHED. Selected keys reject controls. Initial edit helper hit a local const-variable error after production edit; immediately completed missing test/doc edits. NEXT final focused assessor rerun after initial suite; pending.


- [~] Coverage diagnostic semantics and simple overview/checklist synchronized while tests run. Counts are not financial totals; clean/empty evidence never grants complete history. No AI feature/learning change. NEXT inspect affected test results.

### B-G01 coverage test checkpoint

- [~] Seven tests written: empty initialized/uninitialized, distinct problem-row counts/reason deduplication, truncation/missing grouping with unknown group counts, stale caches/duplicate rows/missing partition, bounds/range/false history, pre-initialization/ungrouped charge, actual writer refund+charge/no balance change. NEXT focused and affected suites; pending. Pure assessor not yet wired into period reader.


## 2026-11-25 B-G01 pure coverage assessor written

- [~] Added immutable PeriodCoverageAssessment and constructor-injected pure PeriodCoverageAssessor. Counts selected unsupported/invalid/missing/conflicting funding/unknown refund/group states; stable deduplicated enum reasons. Recomputes action/funding caches, validates range/initialization/row partition/context and1000 bounds. Contradictory/unavailable input withholds counts; summary availability always false. No totals, DB/auth/schema/API/writer/AI change.
- [ ] Verification not run. NEXT focused diagnostics/contradiction/bounds and actual-reader tests then affected suites. Owned integration/MySQL assessment checks remain pending.


## 2026-11-25 CORE-05-B acceptance review verified

- [x] Reviewed approved inventory/source boundaries against current journal/funding/action/charge/period, ticket/intraday fee, financing, legacy overlap and opening evidence. Added prominent requirement-to-source acceptance matrix to CORE05_REPORTING_SEMANTICS.md. Existing scoped components remain verified within their scopes; B2 and B overall remain partial, C unimplemented. No complete period cash/fee/P&L total or historical balance certified.
- [x] Recorded stable ordered technical gaps B-G01..06 (coverage assessment, financing period evidence, execution-fee period overlap, unresolved source lifecycle, reconciliation eligibility, query-cost review) and C delivery criteria. NEXT B-G01 pure bounded coverage counts/reasons with no money totals/DB/auth changes, followed by owned integration/snapshot/recovery checks. Unknown refunds, unsupported/invalid rows, opening/history gaps, incomplete sources/grouping and truncation must not become zero or complete summaries.
- [x] Updated V3_FEATURE_INVENTORY.md, overview and simple checklist alongside this handoff/queue. Inline Node QA PASS:441 checked application/test/deploy/manifest files byte-identical to target/core05b-acceptance-review-baseline.json;32 local links checked, gap IDs/status/next and whitespace checks pass. Evidence target/core05b-acceptance-review-verification.json. Application tests not rerun for documentation-only review; prior123/0fail/0error/0skip remains historical execution evidence for its source snapshot. No observed validation failures.
- [x] No application/schema/config/financial write, account/service or AI/learner-status change. Unrelated working tree retained; no release gates promoted; owner dependencies exclusively in DEPLOYMENT_CHECKLIST.md. This is a requirements checkpoint, not report implementation/release acceptance.
- [~] CORE-05-B2 remains partial. NEXT implement B-G01 immutable period coverage assessment DTO and pure assessor using explicit row/group/funding states, distinct machine-readable reasons and counts, bounded input and contradiction tests; no numeric cash/P&L total or reconstructed balance. Then integrate into existing owned period snapshot and verify actual MySQL concurrent change/restart/restore before UI/API work.


## 2026-11-25 CORE-05-B acceptance review written

- [~] Compared approved inventory requirements with current readers/classifiers/writers and latest123-test evidence. Added prominent requirement-to-source acceptance matrix, per-scope summary limits and stable B-G01..06 technical gaps to reporting semantics. Next B-G01 is coverage counts/reasons, not money aggregation. No application/schema/test/config change.
- [ ] Documentation QA/source hash comparison pending; no application tests rerun for this documentation unit. Preserve prior123 result as historical execution evidence, not a fresh test run. NEXT verify local links, stable gap IDs and unchanged source/deploy baseline; synchronize simple status.


## 2026-11-25 CORE-05-B2 owned period charge batching verified

- [x] Added PeriodChargeRepository/Adapter to existing JournalPeriodService snapshot and immutable DTO chargeGrouping field. Owned selected parents drive100-reference batches with shared1001candidate sentinel, separate1001proof-source sentinel/100key source batches and combined proof child/source1000bounds. Outside-period children are context; child-only/uncertain/ambiguous records remain ungrouped. Original raw period entries remain when grouping unavailable. Strict caller read-only repeatable transaction guard; no per-parent REQUIRES_NEW service calls, writer/schema/index/public endpoint/AI change. Existing selected-source and proof-source passes have separately bounded budgets, not an unbounded combined fetch.
- [x] Initial affected suite122/0fail/0error/0skip. Previous focused session exit unconfirmed after continuation; final full suite supersedes that pending check. Final process-local V3_JOURNAL_MYSQL=true restored in finally; cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,PeriodChargeAdapterTests,PeriodChargeGrouperTests,ChargeEvidenceServiceTests,ChargeEvidenceReconcilerTests,PeriodFundingTests,FundingEffectClassifierTests,JournalPeriodServiceTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,SettlementFundsTests,SettlementLotsTests,CombinedTradeServiceTests,FreshSchemaTests test > target\core05b2-period-charge-adapter-mysql.log 2>&1" exit0:123tests/0failures/0errors/0skipped. Seven adapter tests cover actual writer grouping/row-once/no writes, outside children/child-only, ownership, missing/extra siblings, candidate/source overflow,102parent two-batch/shared sentinel, same snapshot/no single-parent queries and outside-transaction rejection. Evidence target/core05b2-period-charge-adapter-verification.json contains counts/source hashes.
- [x] MySQL extension: parent-only period includes two outside-period context children; pause batch before concurrent source20->21, old full DTO equal while fresh grouping incomplete/raw parent retained, repair then full DTO equality after restart and child deletion/dump restore. Other user receives only own private child. Existing reader checks retained. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after cleanup. No remaining failures.
- [x] Reporting semantics/checklist/overview synchronized. Scoped whitespace PASS; final inline Node whitespace/status/local-link QA PASS. No AI feature/architecture/learning changes. Retained user accounts/services and unrelated work preserved; no release acceptance promoted. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.
- [~] CORE-05-B2 partial. NEXT reconcile the CORE-05-B acceptance matrix against implemented readers/grouping and document remaining source-specific fee/interest/period coverage gaps and unavailable states before API/UI/export work. Define which direct period effects can be summarized and which must remain unavailable because of refunds, unsupported actions, opening history or truncation; do not infer balances or expenses from grouped magnitudes. Complete account reconciliation, balances/totals and public reports remain unfinished. Candidate reference scan cost remains uncertified.


- [~] Simple checklist/overview synchronized with final adapter MySQL run in progress. Earlier focused process exit remains unconfirmed; final full suite will supersede it. NEXT inspect Maven/Surefire and test-owned cleanup; no AI behavior or learner change.

## 2026-11-25 period charge adapter MySQL extension written

- [x] Initial adapter affected suite122/0fail/0error/0skip. Prior focused process session unavailable after continuation; no exit result claimed for that process. Final full enabled MySQL suite will verify final sources.
- [~] Extended existing synthetic charge scenario: parent-only period uses outside-period children; pause candidate batch before concurrent source20->21; old full DTO equality, fresh incomplete/ungrouped/raw parent retained; repair then restart/deleted-child/dump restoration equality. Other user sees only private child. NEXT enabled MySQL plus affected suites; pending.


### Period charge adapter initial verification

- [x] Affected Maven suite exit0, 122 tests/0failures/0errors/0skipped (target/core05b2-period-charge-adapter.log). All7newadapter tests pass. NEXT final focused PeriodChargeAdapterTests rerun for boundary refinements; pending. MySQL adapter integration remains next.


### Period charge adapter boundary refinement

- [~] Added explicit selected-input1000 bound to package-local adapter as well as its caller; over-limit/null selection returns unavailable grouping before queries. Existing service already caps selected rows. NEXT final focused adapter verification after initial suite.


- [~] Added seventh integration test for102parent batching/shared candidate budget and separate proof-source overflow/raw retention while initial suite runs. Final focused adapter rerun required. Reporting bounds/transaction contract and simple status synchronized; no AI changes. NEXT inspect initial suite then final focused run.

### Period charge adapter tests written

- [~] Six tests written using actual charge writer records: row-once grouping/no money changes/no single-parent service reads, outside child context/child-only retention, foreign sibling/source ownership, missing/extra siblings,1001candidate overflow/raw retention, shared read-only snapshot and rejection outside transaction. NEXT affected Maven suite; pending. New adapter MySQL resilience remains unfinished.


## 2026-11-25 CORE-05-B2 owned period charge adapter written

- [~] Added bounded PeriodChargeRepository and constructor-injected package-local PeriodChargeAdapter to JournalPeriodService. Shares caller active-user/owned read-only repeatable snapshot, no per-parent service calls.100references/query,1001global child and proof-source sentinels; candidates outside period, shared/ambiguous identities preserved for pure grouping. Original raw period entries remain when grouping unavailable; both existing truncation flags suppress grouping. No writer/schema/public API/AI change.
- [ ] Verification not run. NEXT focused integration ownership/outside-period/missing/ambiguous/bounds/snapshot tests and affected suites. New adapter MySQL concurrency/restart/restore remains pending.


## 2026-11-25 CORE-05-B2 supplied period charge grouping tested

- [x] Added immutable GroupedChargeEvidence DTO and constructor-injected pure PeriodChargeGrouper. Recomputes supplied charge proofs and requires cached comparison/full selected raw-row agreement. Cardinality/blocking considers all proofs including outside-selection competitors. Groups only selected unambiguous verified parents with visible children; absent children listed as context keys only, absent parents never introduce charges or hide visible children. Unresolved/conflicting/child-only rows retained. Max1000selected/proofs/combinedchildren/combinedsource rows; invalid/duplicate selected identities/truncation unavailable. No financial sums, ownership/snapshot/date verification, DB/writer/schema/API/AI change.
- [x] Affected cmd.exe /d /c ".\mvnw.cmd -q -Dtest=PeriodChargeGrouperTests,ChargeEvidenceServiceTests,ChargeEvidenceReconcilerTests,PeriodFundingTests,FundingEffectClassifierTests,JournalPeriodServiceTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,SettlementFundsTests,SettlementLotsTests,CombinedTradeServiceTests,FreshSchemaTests test > target\core05b2-period-charge-groups.log 2>&1" exit0: 115 tests/0failures/0errors/0skipped. After source-budget boundary assertion refinement, final cmd.exe /d /c ".\mvnw.cmd -q -Dtest=PeriodChargeGrouperTests test > target\core05b2-period-charge-groups-final.log 2>&1" exit0:7tests/0failures/0errors/0skipped. Seven focused cases cover row-once/ordinary retention/immutability, outside children/parents, ambiguous/outside conflicting proofs, stale row/claimed comparison,1000/1001children/source/input limits and actual writer+owned-reader proof/no money changes. Evidence target/core05b2-period-charge-groups-verification.json includes source hashes. No remaining failures.
- [x] Reporting semantics, checklist/overview synchronized. Scoped whitespace PASS; final inline Node whitespace/status/local-link QA PASS. No AI feature/learning change. Unrelated working tree and retained accounts/services preserved; owner dependencies only in DEPLOYMENT_CHECKLIST.md. Pure grouping has no independent database resilience state and does not certify future DB integration.
- [~] CORE-05-B2 partial. NEXT implement owned bounded period charge-proof batch adapter using selected period rows and parent/reference child candidates outside selection, with shared source checks and this grouper in one repeatable snapshot. No per-parent ChargeEvidenceService calls (REQUIRES_NEW), no unbounded reference scans/queries claimed certified, preserve raw rows when global limits make grouping unavailable. Test ownership/bounds/ambiguity/snapshot and actual MySQL concurrent-change/restart/restore. Complete account reconciliation, balances/totals and public report API/UI/export remain unfinished.


### Period charge grouping initial verification

- [x] Initial affected Maven run exit0 (target/core05b2-period-charge-groups.log); new grouping suite7/7. No failures observed. NEXT final focused PeriodChargeGrouperTests rerun to certify latest boundary assertions; pending. Existing affected results retained; no broader repeat needed for test-only refinement.


- [~] Added explicit1000/1001 combined source-budget boundary test while initial run was in progress; final-source rerun required. Reporting grouping contract and simple overview/checklist synchronized. NEXT finish initial run then final affected suite. No AI/learner changes.

### Period charge grouping test checkpoint

- [~] Seven tests written: exact row-once grouping/ordinary preservation/immutability, context-only outside children, child-only retention, duplicate/conflicting/outside competing proofs, stale raw rows/claimed comparisons,1000/1001 and duplicate identity limits, actual writer+owned-reader proof without money changes. NEXT affected Maven suite; pending.


## 2026-11-25 CORE-05-B2 supplied period charge grouping written

- [~] Added immutable GroupedChargeEvidence and pure constructor-injected PeriodChargeGrouper. Max1000 selected/proofs/combinedchildren/source rows, invalid/duplicate keys unavailable. Recomputes charge proofs, requires full selected-row equality and unique parent/child associations across all proofs, including outside-selection competitors. Groups selected parent with visible verified children; outside child keys context only. Missing parents/uncertain/ambiguous rows retained, no totals/DB/auth/AI change.
- [ ] Verification not run. NEXT supplied grouping invariants and affected suites. Future owned same-snapshot batch period adapter remains unimplemented.


## 2026-11-25 CORE-05-B2 owned charge MySQL resilience verified

- [x] Extended only SettlementJournalMySqlTests with independent synthetic charge scenario after earlier reader assertions. Mixed20settled/30credit funds70charge; pause after owned parent, concurrently change reserve allocation-event20->21. Old complete DTO equals matched snapshot; next read MISMATCH with no settled effect. Repair then full DTO equality after separate backup/restart and after child deletion/restore. Missing child is INCOMPLETE without implied-debt value. Foreign referenced sibling excluded and foreign parent denied; virtual balance1234.57 retained. Earlier reader checks retained. No production code/schema/writer/API/AI change.
- [x] Process-local V3_JOURNAL_MYSQL=true restored in finally. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,ChargeEvidenceServiceTests,ChargeEvidenceReconcilerTests,PeriodFundingTests,FundingEffectClassifierTests,JournalPeriodServiceTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,SettlementFundsTests,SettlementLotsTests,CombinedTradeServiceTests,FreshSchemaTests test > target\core05b2-charge-resilience.log 2>&1" exit0: 109 tests/0failures/0errors/0skipped. Evidence target/core05b2-charge-resilience-verification.json includes suite counts and test source hash. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after test-owned cleanup. No remaining failures.
- [x] Checklist, overview and reporting semantics synchronized. Scoped whitespace PASS; final inline Node whitespace/status/local-link QA PASS. No AI behavior/architecture/learning change. Retained user accounts/services and unrelated working-tree changes preserved; no release gate promoted. Owner dependencies exclusively in DEPLOYMENT_CHECKLIST.md.
- [~] CORE-05-B2 partial. NEXT define/test bounded period charge grouping: preserve raw selected rows, gather owned charge parents and all children/source proofs outside the selected period within one snapshot, collapse only unambiguous matched parent/child groups, retain unresolved child-only/out-of-period-parent rows, and never sum parent+child magnitudes as expenses. Start with explicit supplied-evidence grouping contract before database batching. Complete account reconciliation, balances/totals and report API/UI/export remain unfinished. Candidate reference lookup scan cost remains uncertified.


- [~] Simple checklist/overview synchronized while owned-charge MySQL verification runs. No result claimed yet; NEXT inspect Maven/Surefire and test-owned cleanup. Non-AI reporting test work, no AI feature or learner-status change.

## 2026-11-25 CORE-05-B2 owned charge MySQL resilience written

- [~] Extended only SettlementJournalMySqlTests with independent synthetic charge scenario after earlier reader assertions. Mixed20settled/30credit funding of70charge; pause owned parent, concurrent source event20->21; old DTO equal/new conflict, repair then restart and child deletion/dump restore equality. Foreign referenced sibling excluded; foreign parent denied; virtual balance retained. Separate backup/restart keeps earlier evidence assertions intact. No production change.
- [ ] Verification pending. NEXT enabled MySQL plus affected suites and test-owned container cleanup.


## 2026-11-25 CORE-05-B2 owned single-charge reader tested

- [x] Added immutable ChargeEvidence DTO, constructor-injected ChargeEvidenceRepository/Service. Active server identity/owned parent; exact expected keys OR owned derived CHARGE reference catches malformed and extra siblings without date filtering. Parent/children/source lookups share read-only REQUIRES_NEW/REPEATABLE_READ snapshot. Max1001 child/source sentinels; separate overflow flags, incomplete results without money values. Missing/ambiguous candidates avoid source lookup; no per-row transaction. Pure reconciler reference derivation shared. No financial writes/init, schema/index/dependency/public API/AI change.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=ChargeEvidenceServiceTests,ChargeEvidenceReconcilerTests,PeriodFundingTests,FundingEffectClassifierTests,JournalPeriodServiceTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,SettlementFundsTests,SettlementLotsTests,CombinedTradeServiceTests,FreshSchemaTests test > target\core05b2-charge-reader.log 2>&1" exit0: 108 tests/0failures/0errors/0skipped. Seven new tests backed by actual charge writer cover outside-parent-date children, mixed funds, immutable output/no balance change, identity/inactive denial, missing/foreign/malformed/extra children, missing/conflicting funding,1001 sentinels and one independent read-only snapshot/fixed queries. Evidence target/core05b2-charge-reader-verification.json includes suite counts/source hashes. No remaining failures. Actual MySQL resilience for new reader remains unverified.
- [x] Reporting semantics/checklist/overview synchronized. Changed-source whitespace PASS; final inline Node whitespace/status/local-link QA PASS. No AI feature/architecture/learning-status change in this reporting unit. Retained accounts/services and unrelated working-tree changes preserved. Owner dependencies only in DEPLOYMENT_CHECKLIST.md; no release gate promoted.
- [~] CORE-05-B2 partial. NEXT extend isolated SettlementJournalMySqlTests for owned charge reader: pause after owned parent, concurrently change a child/source amount; old full DTO matched vs new conflict, repair, restart, delete a child then dump restore full DTO equality, foreign-user denial. Keep candidate-query scan limitation explicit. After resilience, design bounded period grouping without double counting child rows or treating absent children as zero funding. No complete account reconciliation, balances/financial totals or public report API/UI/export exists.


- [~] Owned single-charge semantics and simple checklist/overview synchronized while tests run. One-charge reader does not yet group a full period or certify scan performance. NEXT inspect affected results. No AI change.

### Owned charge reader test checkpoint

- [~] Seven tests written using actual charge writer fixtures: mixed funding/outside-parent-date children, ownership/inactive denial, missing/foreign children, malformed exact-key refs and extra siblings, missing/conflicting funding, child/source1001sentinels, immutable output/no writes and same independent read-only snapshot/fixed queries. NEXT affected Maven suite; pending.


## 2026-11-25 CORE-05-B2 owned charge reader written

- [~] Added immutable ChargeEvidence DTO and constructor-injected repository/service. Active server identity, owned parent/exact-key OR derived-reference child lookup without date restriction, shared source checks and reconciler in one read-only REQUIRES_NEW/REPEATABLE_READ snapshot. Max1001 child/source sentinel rows; missing/ambiguous groups avoid funding reads; no per-row services/writes/schema/API/AI change.
- [ ] Verification not run. NEXT ownership, outside-period children, corrupt/missing/ambiguous data, bounds and same-snapshot tests plus affected suites. Actual MySQL source change/restart/restore for new reader remains pending.


## 2026-11-25 CORE-05-B2 supplied composite charge pair tested

- [x] Added constructor-injected pure ChargeEvidenceReconciler: exact valid REALIZED_CHARGE parent, writer-derived UUID reference and exact reserve/spend keys/actions, one matched pair with identical normalized allocation sources and amounts<=parent. Parent charge counted once; child amount is funded portion, remainder explicitly implied unfunded portion. Direct settled effect derived only from supplied writer-rule pair; no outstanding-account-debt or expense-total certification. Missing/limited/unverified children withhold results; empty children cannot prove full debt. Ambiguous/duplicate/conflicting evidence rejected. No owned adapter, financial writer/schema/API/dependency/AI behavior change.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=ChargeEvidenceReconcilerTests,PeriodFundingTests,FundingEffectClassifierTests,JournalPeriodServiceTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,SettlementFundsTests,SettlementLotsTests,CombinedTradeServiceTests,FreshSchemaTests test > target\core05b2-charge-rules.log 2>&1" exit0: 101 tests/0failures/0errors/0skipped. Six new tests cover pair order/immutability, mixed funding/charge counted once, missing/limited/ambiguous/duplicate keys, invalid parents, source conflicts/unverified pair, actual writer fully funded/mixed/debt-only scenarios with unchanged money. Evidence target/core05b2-charge-rules-verification.json includes suite counts/source hashes. No remaining failures. Pure component has no independent MySQL state; future owned integration remains unverified.
- [x] User question answered: no live AI-model connection; optional helper is fixed-question Java; reporting development continues. Added explicit plain-language explanation to checklist without changing AI feature or learner status. Roadmap reviewed, no architecture/prerequisite change. Reporting semantics/checklist/overview synchronized; final inline Node whitespace/status/local-link QA PASS. Unrelated work and retained accounts/services preserved. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.
- [~] CORE-05-B2 partial. NEXT implement bounded owned composite-charge evidence reader: active server identity, parent/derived-reference child lookup (including outside period), shared funding checks and sources in one repeatable snapshot, conservative missing/ambiguous groups, no per-row REQUIRES_NEW calls. Test ownership/bounds/no writes/snapshot and actual MySQL concurrent-change/restart/restore before report integration. Complete account reconciliation, report totals, public API/UI/export and live AI remain unfinished.


- [~] Added plain-language explanation of disabled live AI to checklist at user request: local helper is fixed-question Java, broader model connection unfinished; reporting continues. No AI feature/architecture/learning status changed. Composite rules/limits documented and simple status synchronized while tests run. NEXT inspect Maven results.

### Composite charge test checkpoint

- [~] Six tests written: exact mixed funding group, parent-only/truncated missing evidence, duplicate/ambiguous/unrelated child keys, source conflict/unverified pair, invalid/noncharge parent, actual writer fully funded/mixed/debt-only cases with unchanged money. No inference of full debt from absent children. NEXT affected Maven suite; pending.


## 2026-11-25 CORE-05-B2 supplied composite charge rules written

- [~] Added pure constructor-injected ChargeEvidenceReconciler. Validates REALIZED_CHARGE parent and exact writer-derived UUID CHARGE reference/child keys, exactly one verified reserve/spend pair with identical normalized allocation sources and amounts<=parent. Returns parent amount once, funded portion and explicitly implied unfunded remainder/direct settled effect; missing children do not prove all-debt. No owned reader, aggregation, schema/writer/API/AI change.
- [ ] Verification not run. NEXT pure invariants and actual writer/read-source fixtures, then affected suites. Future owned child lookup outside period and MySQL integration remain unfinished.


## 2026-11-25 CORE-05-B2 period funding integration verified

- [x] Extracted FundingEvidenceChecker with existing paginated funding rules preserved. JournalPeriodService now reads source evidence directly within its owned read-only REQUIRES_NEW/REPEATABLE_READ snapshot and includes immutable funding checks/effects per entry. At most10 batches/100keys; shared1001-row sentinel budget, max1000accepted. Overflow suppresses all selected funding source metadata/effects including earlier batches, with separate fundingEvidenceTruncated flag; raw journal/action evidence retained. No per-row service/SQL, financial writes/init, schema/index, public endpoint or AI change.
- [x] Initial affected local run exit0 (target/core05b2-period-funding.log). Final process-local V3_JOURNAL_MYSQL=true restored in finally; cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,PeriodFundingTests,FundingEffectClassifierTests,JournalPeriodServiceTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,SettlementFundsTests,SettlementLotsTests,CombinedTradeServiceTests,FreshSchemaTests test > target\core05b2-period-funding-mysql.log 2>&1" exit0:96 tests/0failures/0errors/0skipped. Six new tests cover ownership/foreign metadata, same transaction/no writes, nonfunding no-query/missing evidence,1000keys/10queries, second-batch sentinel discarding earlier effects, actual mixed refund. MySQL extension pauses after period rows while allocation amount changes0.01->0.02; old full DTO remains equal, fresh source check MISMATCH with null effect, repaired DTO equals restart/dump restore. Evidence target/core05b2-period-funding-verification.json contains suite counts/source hashes. No remaining failures.
- [x] docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after test-owned cleanup. Reporting semantics/checklist/overview synchronized and long user-facing technical status paragraphs shortened; historical evidence retained here. Changed-source whitespace PASS; final inline Node status/local-link QA PASS. No AI change or learner-status change; no roadmap maintenance needed for this non-AI unit. Retained user data/services and unrelated working-tree changes preserved. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.
- [~] CORE-05-B2 partial. NEXT define/test bounded composite REALIZED_CHARGE parent/child evidence rules against SettlementFunds.chargeDebt: writer-derived CHARGE references, matched reserve/spend pairs, missing/ambiguous siblings and uncovered-debt evidence. Do not infer completeness from event prefixes or sum parent+child magnitudes as expenses. Keep historical refund destinations unknown. Complete account reconciliation, balances/financial totals and public report API/UI/export remain unfinished.


- [~] Simplified long technical status paragraphs in checklist/overview; historical test counts remain in handoff. Source-change MySQL test running; no completion claimed. NEXT inspect final results and test-container cleanup.

## 2026-11-25 period funding MySQL source-change check written

- [x] Initial local affected suite exit0 (target/core05b2-period-funding.log); counts pending final evidence collection.
- [~] Extended MySQL test: pause period repository after rows; concurrently change allocation event amount0.01->0.02. Paused full DTO must equal prior view, new read MISMATCH with null settled funding effect; repair before existing restart/dump restoration equality. No retained database used. NEXT enabled MySQL plus affected suites; pending.


- [~] Period funding bounds/overflow semantics and simple checklist/overview synchronized while local tests run; dates refreshed. No acceptance claimed yet. NEXT inspect local run then actual source-change MySQL/restart/restore integration. No AI feature/learning change.

### Period funding test checkpoint

- [~] Six integration tests written: owned sources in same read-only snapshot/no writes, foreign metadata exclusion, nonfunding no query/missing evidence retained,1000keys/10queries/exact global budget, second-batch overflow invalidates earlier funding effects, actual writer mixed refund remains unknown. NEXT affected Maven suite; pending. New source-change MySQL resilience remains unfinished.


## 2026-11-25 CORE-05-B2 period funding integration written

- [~] Extracted shared FundingEvidenceChecker preserving paginated funding service rules. Added bounded repository overload (1..1001rows,100keys) and period adapter batching max10 queries under global1001 sentinel budget in existing owned read-only snapshot. Immutable period entries now include source check and funding effect; source overflow marks all funding entries incomplete with no source numbers. Separate journal/funding truncation flags. No public endpoint/writer/schema/AI change.
- [ ] Verification not run. NEXT focused source ownership, batching/sentinel, no-per-row-query and same-snapshot tests plus affected suites. New integration MySQL source-change/restart/restore remains pending.


## 2026-11-25 CORE-05-B2 supplied funding effects verified

- [x] Added pure constructor-injected FundingEffectClassifier over supplied MATCHED funding evidence. Revalidates journal money/reference shape, no conflicting issues, unique allocation identities, positive exact source money, source key/type/policy/status and exact source sum. Max1000 sources, normalized2decimal output without rounding. RESERVE exposes settled-origin debit and reserved increase; SPEND consumes reserved cash without second settled debit; RELEASE settled-only known, credit-origin complete settled delta withheld regardless of current PENDING/SETTLED status. Other/composite actions not evaluated. No caller ownership/snapshot proof, expense/transaction aggregation, financial writer/schema/API/AI change.
- [x] Final cmd.exe /d /c ".\mvnw.cmd -q -Dtest=FundingEffectClassifierTests,JournalPeriodServiceTests,JournalActionClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,SettlementFundsTests,SettlementLotsTests,CombinedTradeServiceTests,FreshSchemaTests test > target\core05b2-funding-effects-final.log 2>&1" exit0: 89 tests/0failures/0errors/0skipped. Seven new tests include actual writer+owned funding-reader mixed refund after settlement, composite partially funded charge with debt, split effects, withheld unmatched/composite/conflicting evidence, exact OPENING_SETTLED/trailing zeros and1000/1001. Evidence target/core05b2-funding-effects-verification.json includes source hashes. Initial run also passed; final rerun follows enum/precision refinements. No remaining failures. Pure component has no independent database resilience state; no new MySQL integration certified.
- [x] Reporting semantics, simple checklist and overview synchronized. Scoped whitespace PASS; final inline Node status/local-link QA PASS. AI roadmap reviewed with no changed AI architecture/feature/prerequisites or personal learning status, so no AI log update required. Retained accounts/user services and unrelated working-tree changes preserved. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.
- [~] CORE-05-B2 partial. NEXT extract shared source-evidence checking from SettlementFundingService so the owned period adapter can batch allocation evidence within its existing snapshot. Preserve100-key/1000-row evidence limits or explicitly design bounded batching; no per-row REQUIRES_NEW service calls. Integrate the pure funding effects with period evidence and add ownership/bounds/snapshot and MySQL restart/restore tests. Composite charge parent/child grouping, unknown historical refunds, account reconciliation, balances/totals and public report API/UI/export remain unfinished.


### Funding-effect precision refinement

- [~] Normalize exact source amounts to2decimal places before component sums; added OPENING_SETTLED/trailing-zero coverage. No rounding accepted. NEXT final affected suite once initial process exits; final sources not yet certified.


- [~] Funding-effect semantics and simple overview/checklist synchronized. Qualified overlapping test enum names during review; first run may compile final test source or earlier source, so final-source verification rerun required after it exits. NEXT inspect initial result then final affected suite. No source behavior change or AI/learner change.

### Funding effects test checkpoint

- [~] Seven tests written: split reserve/spend, refund uncertainty with current PENDING/SETTLED, unmatched/composite withholding, forged MATCHED conflicts,1000/1001 bounds, actual writer+owned funding-reader mixed refund and partially funded charge/debt. NEXT Maven affected suite; pending. No period batch integration or aggregate claimed.


## 2026-11-25 CORE-05-B2 source funding effects written

- [~] Added constructor-injected pure FundingEffectClassifier over supplied MATCHED SettlementFundingPage.Event. Revalidates journal/reference shape, exact positive source amounts, unique allocations, source type/key/policy/status and sum. RESERVE exposes settled-origin debit; SPEND no second settled debit; RELEASE settled-only known, any credit-origin destination unknown. Composite charge/other actions not evaluated; no totals, ownership/DB/snapshot proof or production writer/schema/API/AI change.
- [ ] Verification not run. NEXT pure invariants and actual writer/funding-reader evidence tests, then affected suites. Future owned period batch adapter and composite charge grouping remain unfinished.


## 2026-11-25 CORE-05-B2 journal period MySQL resilience verified

- [x] Extended only SettlementJournalMySqlTests to tenth concurrent reader. Shared coverage latch waits for3 initialization reads before concurrent commit. Paused period result remains uninitialized/empty; fresh result initialized with a/z in ascending timestamp/key order and excludes the foreign row. Actual MySQL exclusive end boundary confirmed, unknown reservation settled effect retained, completeFinancialHistory remains false. Full period DTO equals restart and dump-restored result; deliberately removed journal rows yield empty evidence without a completeness claim. Existing journal user index eligible for actual bounded period query (EXPLAIN possible_keys); no scan/load-performance certification. Earlier nine readers retained. No production schema/writer/API/AI change.
- [x] Process-local V3_JOURNAL_MYSQL=true restored in finally. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,JournalPeriodServiceTests,JournalActionClassifierTests,CombinedTradeServiceTests,TradeRecordCombinerTests,OptionLegacyServiceTests,EquityLegacyServiceTests,PaperTradingTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,TicketFeeServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,SettlementFundsTests,SettlementLotsTests,FreshSchemaTests test > target\core05b2-period-resilience.log 2>&1" exit0:183 tests/0failures/0errors/0skipped. Evidence target/core05b2-period-resilience-verification.json includes suite counts and test source hash. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after test cleanup. No remaining failures.
- [x] Checklist, overview and reporting semantics synchronized. Scoped whitespace PASS; final inline Node status/local-link QA PASS. AI roadmap reviewed; no AI feature/architecture/framework/learner-status change, so no learning-log change required. Retained user data/services and unrelated working-tree changes preserved; no deployment gate promoted. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.
- [~] CORE-05-B2 partial. NEXT define and test source-aware period cash-effect coverage from immutable allocation events: distinguish verified reserve/spend source splits, unknown historical refund destinations and linked composite charge effects before any aggregation. Reuse one owned snapshot in a future adapter; no per-row REQUIRES_NEW service calls. Today's source status cannot certify release-time destination. No complete account reconciliation, opening/closing/running balances, financial totals or public report API/UI/export exists.


- [~] Simple checklist/overview synchronized with period MySQL run in progress. No database resilience result claimed yet. NEXT inspect final Maven/Surefire and container cleanup. No AI behavior/architecture/learning-status changes; roadmap reviewed.

## 2026-11-25 CORE-05-B2 period reader MySQL checks written

- [~] Extended only SettlementJournalMySqlTests to tenth concurrent reader; shared coverage latch now waits for3 readers. Period read pauses after initialization, concurrent commit inserts owned/foreign dated rows; old view must stay uninitialized/empty, next view initialized with own a/z only. MySQL end exclusion, unknown reservation effect, foreign-user inventory, restart/full DTO equality, removed-row evidence and dump-restore equality, existing query index eligibility asserted. No production schema/writer/API/AI change.
- [ ] Verification pending. NEXT enabled isolated MySQL and affected suites, inspect results/test-owned cleanup. No retained user database/services touched.


## 2026-11-25 CORE-05-B2 owned journal period evidence tested

- [x] Added immutable JournalPeriodEvidence, constructor-injected JournalPeriodRepository/Service. Active server identity, owned half-open Instant selection, coverage/rows in same independent read-only REQUIRES_NEW/REPEATABLE_READ snapshot. Whole-second bounds within supported MySQL TIMESTAMP range, max366 elapsed days.1001 sentinel/first1000 rows with explicit truncation. Raw unknown/invalid/source-dependent evidence retained alongside classifier interpretation. Initialization metadata does not certify history; completeFinancialHistory always false. No financial writer/init, schema/index/dependency/public API/UI/AI changes.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=JournalPeriodServiceTests,JournalActionClassifierTests,SettlementJournalServiceTests,SettlementFundingServiceTests,CombinedTradeServiceTests,SettlementFundsTests,SettlementLotsTests,FinanceEventClassifierTests,FreshSchemaTests test > target\core05b2-journal-period.log 2>&1" exit0: 87 tests/0failures/0errors/0skipped. Seven new tests cover inclusive start/exclusive end and adjacent ranges, timestamp/key ties, immutable output, ownership/inactive denial, uninitialized/pre-initialization evidence, unknown/invalid/refund retention, invalid bounds before database access,366-day limit,1000/1001 and shared independent read-only snapshot/no writes. Evidence target/core05b2-journal-period-verification.json includes suite counts/source hashes. No remaining failures.
- [x] Period contract and limitations documented in CORE05_REPORTING_SEMANTICS.md. Simple overview/checklist synchronized; scoped whitespace PASS, final inline Node status/local-link QA PASS. AI roadmap reviewed without changed AI feature/architecture or learner completion; no AI log update required. User accounts, existing services and unrelated working-tree changes preserved; owner dependencies only in DEPLOYMENT_CHECKLIST.md.
- [~] CORE-05-B2 remains partial. NEXT extend isolated SettlementJournalMySqlTests to this period reader: pause after initialization, commit dated journal event on second connection, old/new range visibility, restart and deliberately removed-record/dump-restore equality, foreign-user exclusion and actual query-index evidence. New reader's database resilience remains unverified. No complete account/period reconciliation, opening/closing/running balances, totals or public reporting API/UI/export exists.


- [~] Period semantics and simple overview/checklist synchronized while tests run. Contract documents whole-second UTC bounds,366-day cap,1000-row truncation, initialization versus history and no aggregate/balance claim. NEXT inspect Maven/Surefire. AI roadmap reviewed; no changed AI behavior/architecture/learning status.

### Period reader tests written

- [~] Seven focused tests cover inclusive/exclusive adjacency, stable timestamp/key ties, immutable output, ownership/inactive denial, uninitialized/pre-initialization evidence, malformed/unsupported/refund retention, invalid/overlong/subsecond bounds,1000/1001 and same independent read-only transaction for coverage/rows without money writes. NEXT affected Maven suites; results pending.


## 2026-11-25 CORE-05-B2 journal period reader written

- [~] Added immutable JournalPeriodEvidence DTO and constructor-injected repository/service. Active server identity, one read-only REQUIRES_NEW/REPEATABLE_READ snapshot, owned half-open Instant bounds, whole-second TIMESTAMP precision, max366 days and supported MySQL timestamp range,1001 sentinel/first1000 with explicit truncation. Retains raw rows plus classifier interpretations; initialization is separate from completeFinancialHistory=false. No aggregate, writer/schema/API/AI change.
- [ ] Verification not run. NEXT focused boundary/ownership/invalid/unknown/coverage/bounds/snapshot tests and affected suites. New-reader MySQL snapshot/restart/restore remains pending.


## 2026-11-25 CORE-05-B2 journal action interpretation verified

- [x] Added pure JournalActionClassifier after reviewing SettlementFunds/SettlementLots writers. Interprets eight cash actions plus zero delivery-link metadata, validates exact magnitude/reference shape, exposes only known direct settled/reserved deltas. Source-dependent reservation/refund settled effects and composite charges remain unknown; unsupported lot units/cost and future actions withhold every delta. No ownership/source verification, aggregation, database/runtime state, schema/writer/API/dependency/AI change. No historical balance/P&L/expense claim.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=JournalActionClassifierTests,SettlementFundsTests,SettlementLotsTests,SettlementJournalServiceTests,SettlementFundingServiceTests,CombinedTradeServiceTests,FinanceEventClassifierTests,FreshSchemaTests test > target\core05b2-journal-action.log 2>&1" exit0: 80 tests/0failures/0errors/0skipped. Seven new tests include actual mixed-source reservation/refund after settlement (refund destination still withheld), funded charge with linked records and uncovered debt (no duplicated debit), money/ref validation, unsupported units and zero metadata/settlement. Evidence target/core05b2-journal-action-verification.json includes source hashes. No remaining failures. Pure classifier has no independent database resilience state; previous MySQL evidence remains scoped to earlier readers.
- [x] Reporting action table, historical coverage limits, simple checklist and overview synchronized. Scoped whitespace PASS; final inline Node local-link/status check PASS. AI roadmap reviewed with no changed AI feature/architecture or personal learning status; no learning-log change required. Existing accounts, user services and unrelated working tree retained; no deployment gates changed.
- [~] CORE-05-B2 partial. NEXT implement bounded owned journal period evidence with explicit half-open Instant bounds and coverage metadata, reusing the classifier in one read-only snapshot. Preserve unsupported/invalid/unknown effects, distinguish initialization from complete history, and do not aggregate or fabricate running balances. Then focused boundary/ownership/bounds/snapshot tests and actual MySQL restart/restore. Complete period/account reconciliation, source-dependent bucket totals and public report API/UI/export remain unfinished. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.


- [~] Reporting action table/history gaps and simple checklist/overview synchronized while tests run. NEXT inspect final Maven/Surefire. No AI architecture/feature/learner-status change; roadmap reviewed without changing learning progress.

### Journal interpretation test checkpoint

- [~] Seven tests written, including actual mixed settled/pending refund after source settlement and partially funded realized charge with debt/sibling records. Other checks cover exact signs, no second settled debit, unsupported lot units, malformed money/references and zero cash settlement/metadata. NEXT Maven affected suite; pending. No application writes changed.


## 2026-11-25 CORE-05-B2 journal action interpretation written

- [~] Reviewed SettlementFunds and SettlementLots writers. Added pure JournalActionClassifier for eight cash actions plus zero-valued delivery-link metadata. Exact magnitudes/reference validation; known direct settled/reserved effects only, null for source-dependent refund/reservation and composite-charge uncertainty. Lot quantity/cost actions remain unsupported, never cash by inference. No source verification, ownership, aggregation, period/API/schema/writer/AI change.
- [ ] Verification not run. NEXT tests for signed direct effects, split funding/refunds, composite charges, zero settlement/metadata, invalid/unknown/unit records and actual writer evidence; then affected regression suite. Full historical/period reconciliation remains unfinished.


## 2026-11-25 CORE-05-B2 combined reader MySQL resilience verified

- [x] Extended only SettlementJournalMySqlTests with ninth paused reader. Combined reader pauses after owned fills; concurrent equity/option price conflicts leave two pre-commit pairs while a fresh read retains both conflicts separately (zero pairs). Equity/option ID100 remains namespace-separated. Repaired combined DTO equals post-restart and post-dump-restore DTO; deleting option order retains its fill as a singleton with INCOMPLETE. Foreign-owned order/fill inventory excluded from owner result; other user sees only its own two identities. Existing eight readers retained. No production code/schema/writer/API/AI change.
- [x] Process-local V3_JOURNAL_MYSQL=true restored in finally. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,CombinedTradeServiceTests,TradeRecordCombinerTests,OptionLegacyServiceTests,EquityLegacyServiceTests,PaperTradingTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,TicketFeeServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test > target\core05b2-combined-resilience.log 2>&1" exit0:131 tests/0failures/0errors/0skipped. Evidence target/core05b2-combined-resilience-verification.json. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after test cleanup. No remaining failures.
- [x] Reporting semantics, checklist and overview synchronized. Scoped whitespace PASS; final inline Node status/local-link validation PASS. AI roadmap reviewed; no AI feature/architecture/framework or learner-status changes. Unrelated working-tree edits preserved, retained user data/services untouched. No deployment/release gate promoted; owner dependencies only in DEPLOYMENT_CHECKLIST.md.
- [~] CORE-05-B2 remains partial. NEXT review remaining account/period statement semantics against journal writers (SETTLED_CREDIT, WITHDRAW, PENDING_CREDIT, RESERVE, SPEND, RELEASE, SETTLE, REALIZED_CHARGE), define a bounded action-effect/coverage contract and tests before aggregation. Today's mutable allocations cannot establish arbitrary past balances; missing historical coverage must stay explicit. No complete period/account reconciliation, financial totals or public report API/UI/export exists. Current combined reader is bounded identity evidence, includes unexecuted orders and does not certify database scan cost.


- [~] Simple checklist/overview synchronized with MySQL verification running. No result or release acceptance claimed. NEXT inspect Maven/Surefire and test-owned container cleanup. AI roadmap reviewed; no AI feature, architecture or learner-status change.

## 2026-11-25 CORE-05-B2 combined reader resilience written

- [~] Extended synthetic MySQL fixture to ninth concurrent reader, paused after owned fills. Concurrent equity/option price conflicts must preserve two old pairs and yield zero new pairs. Repaired snapshot must equal restart/restore result; deleting option order must retain its fill separately. Added foreign-user identity inventory/exclusion checks. Only test code changed; no production schema/writer/API/AI change.
- [ ] Verification pending. NEXT enable process-local V3_JOURNAL_MYSQL for isolated MySQL plus affected suites; inspect results and test container cleanup. Existing user databases/services untouched.


## 2026-11-25 CORE-05-B2 owned combined identity reader tested

- [x] Added CombinedTradeRepository/Service using constructor injection and active server identity; all owned fills and equity/option order identities gathered in one read-only REQUIRES_NEW/REPEATABLE_READ transaction. Left ticket join retains missing/cross-owner-ticket fills. Prefetched maps reuse shared matchers; two grouped reverse queries detect foreign/orphan competitors without exposing their IDs. No per-fill SQL/service transaction, money write/init, schema/index/dependency/API/AI change. Global1000 identity limit (before grouping); overflow returns unavailable with no partial groups. Includes unexecuted legacy orders as identities, not executed trade totals.
- [x] Final cmd.exe /d /c ".\mvnw.cmd -q -Dtest=CombinedTradeServiceTests,TradeRecordCombinerTests,OptionLegacyServiceTests,EquityLegacyServiceTests,PaperTradingTests,FreshSchemaTests test > target\core05b2-combined-reader-final.log 2>&1" exit0: 54 tests/0failures/0errors/0skipped. Evidence target/core05b2-combined-reader-verification.json contains suite counts and source SHA256 hashes. Seven focused tests cover two namespaces, legacy-only/unexecuted/conflicting/missing/cross-owner records, foreign and orphan competitors, identity/inactive denial,1000/1001, no balance change/init, independent repeatable-read transaction and fixed repository calls. First six-test run passed before extra conflict test; final sources rerun. No remaining observed failures.
- [x] Reporting semantics, overview and simple checklist synchronized. Changed-file whitespace and simple-document local links PASS. AI roadmap reviewed: no AI feature/architecture or learner-status change; no AI change-log update needed. Existing accounts and unrelated working-tree edits retained; no retained database or running user service accessed.
- [~] CORE-05-B2 partial. NEXT extend isolated SettlementJournalMySqlTests for this combined reader: concurrent record change old/new snapshot, restart, missing-record then dump restoration equality and foreign-user exclusion. This adapter is not yet certified by those real-database tests. Complete period/account reconciliation, financial totals and public API/UI/export work remain unfinished; legacy-link/user scan cost is not certified. Owner dependencies remain exclusively in DEPLOYMENT_CHECKLIST.md.


### Batch reader verification refinement

- [~] Added metadata-conflict/unexecuted-order retention test (seven focused tests total); semantics and simple overview/checklist synchronized with reader under verification. First affected run was already running; rerun final sources after it finishes. No result claimed yet. NEXT final affected suite and report inspection.


### Batch reader test checkpoint

- [~] Six synthetic tests written for both namespaces, legacy-only/missing/cross-owner records, foreign and orphan competing references, identity/inactive denial, global1000/1001 limit, no financial initialization and independent read-only snapshot with fixed repository-call counts. Fixture registers the new reader and spy. NEXT affected Maven command; results pending. New MySQL resilience remains pending.


## 2026-11-25 CORE-05-B2 owned batch reader written

- [~] Added constructor-injected CombinedTradeRepository/Service: active server identity, one read-only repeatable snapshot, independent owned-fill retention, owned equity/option identities, maximum1000 combined records with overflow unavailable, two grouped reverse-reference queries and prefetched matcher lookups. No per-fill service calls or money/schema/API/AI changes. Legacy orders include unexecuted identities, not executed-trade totals.
- [ ] Verification not yet run. NEXT focused ownership/namespace/missing-ticket/foreign-competitor/bounds/snapshot tests and affected suites. New reader MySQL concurrency/restart/restore still pending.


## 2026-11-25 CORE-05-B2 reusable overlap rules verified

- [x] Extracted EquityLegacyMatcher/OptionLegacyMatcher with caller-supplied lookup functions. Existing services retain authenticated active-user/owned-fill checks, constructor injection and read-only REQUIRES_NEW/REPEATABLE_READ boundaries. Rules and lazy lookup sequence preserved; future batch adapter can supply prefetched maps without per-fill service transactions. No financial write/schema/API/AI/dependency change.
- [x] Final command: cmd.exe /d /c ".\mvnw.cmd -q -Dtest=TradeRecordCombinerTests,OptionLegacyServiceTests,EquityLegacyServiceTests,PaperTradingTests,FreshSchemaTests test > target\core05b2-shared-matchers-final.log 2>&1" exit0. Surefire 47 tests/0 failures/0 errors/0 skipped. Evidence target/core05b2-shared-matchers-verification.json. Existing meaningful ownership, ambiguity, metadata, snapshot and actual-writer regressions pass. Earlier run started before edits and is not used as final evidence. No remaining observed failures.
- [x] CORE05_REPORTING_SEMANTICS.md now specifies bounded same-snapshot batch reads, independent fill retention when ticket data is missing, legacy-only records and reverse competitors outside the selected input. Simple checklist/overview synchronized. Scoped whitespace check passed for9 changed files. AI roadmap reviewed; no AI architecture/feature or personal learner-status change, so no learning-log update required. Unrelated working-tree changes preserved.
- [~] CORE-05-B2 remains partial. NEXT implement owned bounded batch repository/service using these matchers and TradeRecordCombiner, then focused ownership/bounds/no-per-fill-query tests and MySQL concurrent snapshot/restart/dump restore. Combined database report, period/account reconciliation and public API/UI/exports remain unfinished. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-25 CORE-05-B2 shared overlap rules (verification pending)

- [~] Extracted equity/option comparison rules into package-private matchers accepting caller-supplied lookup functions. Existing authenticated readers retain ownership checks and read-only REQUIRES_NEW/REPEATABLE_READ transactions; a future batch reader can supply prefetched maps. No schema, writer, endpoint or AI change.
- [ ] Verification pending for changed sources. An initial verification command started before edits because Python was unavailable; it cannot certify the extraction. NEXT run affected suites against final sources.
- [~] Combined database reader and its concurrency/restart/restore tests remain unimplemented. CORE-05-B2 partial.


## 2026-11-24 CORE-05-B2 combined supplied-record rules tested

- [x] Added immutable CombinedTradeEvidence DTO and pure TradeRecordCombiner component. Typed namespace+ID keys, grouping only present verified one-to-one pairs; unmatched/unverified/ambiguous records retained with INCOMPLETE status. Proof cardinality includes out-of-input competitors. Max1000 records/proofs; truncation/invalid duplicate input returns unavailable. Immutable represented identities preserve evidence; no money/units/fees/P&L sums, ownership/DB/full-history or chronological claim. No schema/writer/API/AI change.
- [x] Final cmd.exe /d /c ".\mvnw.cmd -q -Dtest=TradeRecordCombinerTests,OptionLegacyServiceTests,EquityLegacyServiceTests,PaperTradingTests,FreshSchemaTests test > target\core05b2-trade-combiner-final.log 2>&1" returned Maven exit0: 47 tests/0fail/0error/0skipped. Evidence target/core05b2-trade-combiner-verification.json. Eight combiner tests cover namespace collision, immutable groups, unmatched ordering, missing/unverified evidence, shared targets, conflicting proofs,1000/1001 and out-of-input conflicts. Initial run also passed; review closed an uncovered boundary case then reran final sources. No remaining failures.
- [x] Checklist/overview/semantics synchronized; earlier scoped git diff --check exit0; final inline Node checklist/overview status and local-link validation PASS; scoped git diff --check exit0. No learner-status/deployment changes; unrelated work retained.
- [~] CORE-05-B2 partial. NEXT design/implement owned bounded batch snapshot adapter for combined records/proofs, without per-fill REQUIRES_NEW service calls or hiding legacy-only/unresolved records. This pure unit does not implement an actual combined DB report. New adapter concurrency/restart/restore and full period/account/API/UI/export work remain pending. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-24 combined trade proof boundary refinement

- [x] Initial focused/affected run exit0 (target/core05b2-trade-combiner.log).
- [~] Review refinement: count all valid matched proofs before checking input presence, so an out-of-input fill competing for a visible legacy identity blocks collapsing that legacy row. Added explicit regression test retaining both visible records. No observed initial test failure; this closes an uncovered edge case. NEXT final affected suite rerun; pending. No database/auth/writer/API change.


- [x] Checklist/semantics synchronized: pure grouping under test, namespace/coverage/immutability bounds explicit; owned batch adapter and database resilience not implemented. NEXT inspect tests and review edge cases before acceptance.


- [~] Pure combined evidence DTO/combiner and seven tests written: namespace-safe identities, verified one-to-one grouping only, unmatched/uncertain retention, conflicting proofs, immutable groups and1000 limits. No DB/auth/financial calculation or report endpoint; caller must supply owned same-snapshot evidence. NEXT focused and affected overlap/writer/schema tests; pending. Future batch adapter and real-db resilience remain unfinished.


## 2026-11-24 CORE-05-B2 combined trade evidence rules (active)

- [~] Resumed next bounded unit: pure combiner for supplied owned-record identities and existing equity/option overlap results. Namespace+ID keys; collapse only present one-to-one verified pairs, retain unmatched/conflicting/missing evidence explicitly. Max1000 records/proofs; immutable groups, no money totals or database/auth claim. Future owned batch adapter must use one snapshot without per-fill REQUIRES_NEW calls. NEXT implement/test pure rules; complete combined DB report still pending. No writer/schema/API/AI change.


## 2026-11-24 CORE-05-B2 option overlap reader resilience verified

- [x] Extended only SettlementJournalMySqlTests: test-only option_orders schema and eighth paused reader. Equity/option IDs both100 route independently. Concurrent option price change leaves old MATCHED snapshot, next read MISMATCH without identity; repaired DTO equal after restart; deleted order INCOMPLETE; dump restoration equal; foreign-user access denied. Prior seven readers retained. No production code/schema/writer/API/auth changes.
- [x] Process-local V3_JOURNAL_MYSQL=true restored in finally. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,OptionLegacyServiceTests,EquityLegacyServiceTests,PaperTradingTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,TicketFeeServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test > target\core05b2-option-legacy-resilience.log 2>&1" returned Maven exit0. Surefire116 tests/0fail/0error/0skipped; evidence target/core05b2-option-legacy-resilience-verification.json. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after test-owned cleanup. No remaining failures.
- [x] Checklist/overview/semantics synchronized; earlier scoped git diff --check exit0; final inline Node checklist/overview status and local-link validation PASS; scoped git diff --check exit0. No AI/learner-status/deployment gate changes; unrelated work retained and index/scan limitation remains explicit.
- [~] CORE-05-B2 partial. NEXT design bounded combined trade evidence using owned fills plus matched EQUITY/OPTION legacy identities; retain namespace with ID and unavailable/legacy coverage rather than silently dropping records. Avoid nested REQUIRES_NEW per-fill reads or mixed snapshots. Complete period/account reconciliation and reporting API/UI/exports remain unfinished. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.


- [x] Checklist synchronized: option reader resilience running; no completion claim yet. NEXT inspect Maven/Surefire and temporary container cleanup. No AI/learner/deployment changes.


- [~] Test extension written: eighth reader with option-fill latch; identical equity/option ID100 routes independently, old option snapshot matches while new price-conflict snapshot rejects. Repaired pair matches after restart; deleted option order INCOMPLETE; dump restore equality and other-user denial. NEXT enabled MySQL and affected suites; results pending. Only synthetic test schema/data changed, no production changes.


## 2026-11-24 CORE-05-B2 option overlap reader resilience (active)

- [~] Resumed first unfinished task: isolated MySQL option reader snapshot/restart/dump restore. Seed option and equity orders with same textual ID100 in separate namespaces; pause owned option-fill read, commit option price conflict, old read must match/new read reject. Repair synthetic record before backup; restart/missing-order/restore/foreign-user checks. Test-only option_orders schema; no production schema/writer/API change. NEXT implement/run affected suites; pending.


## 2026-11-24 CORE-05-B2 option overlap reader implemented/tested

- [x] Added OptionLegacyEvidence DTO, constructor-injected repository/service and fixture beans. Active server identity, owned fill/ticket and option order; routes only CASH/no-stock option namespace, never numeric equity lookup. Validates contract key/expiry, BUY-SELL, units/lot divisibility, exact price and FILLED/MARKET status. Bounded2 reverse refs suppress ambiguity; missing/conflicting evidence withholds identity. Returned identity is owned order's stored primary key. Read-only REQUIRES_NEW/REPEATABLE_READ; no writer/schema/API/auth/AI change. Scan/index limitation retained.
- [x] Initial affected command -Dtest=OptionLegacyServiceTests,EquityLegacyServiceTests,PaperTradingTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,TicketFeeServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test exit0 (115 tests/0fail/0error/0skip; target/core05b2-option-legacy.log). After stored-ID mapping refinement, final cmd.exe /d /c ".\mvnw.cmd -q -Dtest=OptionLegacyServiceTests,PaperTradingTests,FreshSchemaTests test > target\core05b2-option-legacy-final.log 2>&1" exit0 (34 tests/0fail/0error/0skip). Evidence target/core05b2-option-legacy-verification.json. Five option tests cover ownership/metadata/namespace/ambiguity/snapshot, including numeric-looking option ID with no equity table. Actual option iceberg writer test validates both generated fill/order links. No remaining failures.
- [x] Checklist/overview/semantics synchronized; earlier scoped git diff --check exit0; final inline Node checklist/overview status and local-link validation PASS; scoped git diff --check exit0. No AI/learner-status or deployment gate changes; unrelated work retained.
- [~] CORE-05-B2 partial. NEXT extend isolated MySQL concurrent snapshot/restart/dump-restore to option overlap reader (test option_orders schema), then design bounded combined trade records using matched equity/option links without double counting, retaining unknown/legacy coverage. Complete period/account reconciliation and reporting API/UI/exports remain unfinished. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-24 option overlap final ID refinement

- [x] Initial full affected command exit0 (target/core05b2-option-legacy.log), including actual option iceberg links.
- [~] Review refinement: return the owned option order's stored primary key, rather than echoing the fill's reference string, as the dedup identity. No financial behavior/schema changed. NEXT final focused OptionLegacyServiceTests,PaperTradingTests,FreshSchemaTests rerun; pending. Other affected regressions passed before this isolated mapping change. MySQL resilience remains next.


- [x] Checklist/report semantics synchronized with option-only reader under verification and contract/lot/namespace limits; MySQL resilience/report integration still unfinished. NEXT inspect affected test results; no AI/learner/deployment changes.


- [~] Option overlap implementation/test unit written: DTO, repository/service, five focused tests, shared fixture beans and actual option iceberg integration. Validates namespace/owner/contract/expiry/lot/units/side/price/status, max2 references, same read-only snapshot. No production schema/writer/API change. NEXT affected Maven suites; pending. New reader MySQL resilience and combined report dedup remain unfinished.


## 2026-11-24 CORE-05-B2 option legacy overlap (active)

- [~] Resumed option namespace unit. CASH tickets without stock_id use option_orders string IDs, never numeric equity lookup. New internal reader compares owned fill/ticket/order contract key, expiry, side, lot size, units, executed price and FILLED/MARKET status; bounded reverse option references suppress ambiguity. No price/contract inference or fees/P&L summation; index scan limitation persists. NEXT implementation/focused and actual option-writer tests; no schema/writer/API/AI change.


## 2026-11-24 CORE-05-B2 equity legacy reader resilience verified

- [x] Extended only SettlementJournalMySqlTests: test-only orders schema, CASH equity pair and seventh paused reader. Concurrent legacy price/value update leaves old read MATCHED_DUPLICATE while next read becomes MISMATCH with no identity. Repaired synthetic pair yields equal DTO after restart and dump restore; missing order gives INCOMPLETE before restoration. Other-user access denied. Existing six reader checks retained. No production code/schema/writer/API/auth change.
- [x] Process-local V3_JOURNAL_MYSQL=true restored in finally. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,EquityLegacyServiceTests,PaperTradingTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,TicketFeeServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test > target\core05b2-equity-legacy-resilience.log 2>&1" returned Maven exit0. Surefire111 tests/0fail/0error/0skipped. Evidence target/core05b2-equity-legacy-resilience-verification.json. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after test-owned cleanup. No remaining failures.
- [x] Checklist/overview/semantics synchronized; earlier scoped git diff --check exit0; final inline Node checklist/overview status and local-link validation PASS; scoped git diff --check exit0. No AI/learner-status or deployment/release gate changes. Existing legacy-link scan/index limitation retained; unrelated working-tree changes preserved.
- [~] CORE-05-B2 partial. NEXT review option_orders identity/contract/unit/price semantics and add owned option overlap evidence separately from numeric equity order IDs. Complete combined report deduplication, period/account reconciliation and reporting API/UI/exports remain unfinished. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.


- [x] Simple checklist synchronized with equity overlap resilience running; no completion claimed. NEXT inspect final Maven/Surefire and test container cleanup. No runtime/schema/AI/deployment changes.


- [~] MySQL extension written: seventh reader with owned-fill latch; concurrent legacy price/value conflict, old MATCHED vs new MISMATCH; repaired pair restart equality, deleted order INCOMPLETE, dump restore equality and foreign-user denial. Synthetic orders table exists only in isolated test. NEXT enabled MySQL plus affected suites; result pending. No production code changes.


## 2026-11-24 CORE-05-B2 equity legacy reader resilience (active)

- [~] Resumed first unfinished task. Extend isolated MySQL fixture with synthetic orders table and equity fill/order pair; pause after owned-fill read while another connection changes legacy price/value. Old snapshot must match; next read must reject conflict. Repair synthetic values before dump, verify restart equality, delete legacy order then restore. No production schema/writer/API change. NEXT implement and run opt-in MySQL/affected suites; results pending.


## 2026-11-24 CORE-05-B2 equity legacy overlap reader tested

- [x] Added EquityLegacyEvidence DTO, constructor-injected repository/service. Server identity/active user, owned fill+ticket and owned COMPLETED equity order; canonical positive numeric ID, stock/side/units/price/value comparison, bounded reverse-reference ambiguity detection. MATCHED_DUPLICATE identifies two representations of one trade only; no deletion/fee/P&L/report mutation. Options/non-CASH NOT_EVALUATED; missing/conflicting/ambiguous links suppress duplicate identity. Read-only REQUIRES_NEW/REPEATABLE_READ snapshot. No production writer/schema/API/auth change.
- [x] cmd.exe /d /c ".\mvnw.cmd -q -Dtest=EquityLegacyServiceTests,PaperTradingTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,TicketFeeServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test > target\core05b2-equity-legacy.log 2>&1" returned Maven exit0. Surefire110 tests/0fail/0error/0skipped; evidence target/core05b2-equity-legacy-verification.json. Five focused tests cover exact duplicate/no mutation, foreign/inactive access, metadata/status conflicts, namespace/malformed IDs, ambiguity and separate snapshot. Actual PaperTrading iceberg test verifies generated equity fill matches legacy order with real JPA identity. No remaining failures.
- [x] Checklist/overview/semantics synchronized; earlier scoped git diff --check exit0; final inline Node checklist/overview status and local-link validation PASS; scoped git diff --check exit0. Existing lack of legacy-link index documented: result bound does not certify scan cost. No AI/learner/deployment changes; unrelated work retained.
- [~] CORE-05-B2 partial. NEXT extend isolated MySQL snapshot/restart/dump-restore to this reader (including test orders schema), then option namespace overlap and eventual combined report dedup/period reconciliation. No whole-account historical completeness or deduplicated report has been certified. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.


- [x] Checklist/semantics synchronized: equity-only overlap check under verification, options and full historical deduplication pending; reverse-link index/scan limitation explicit. NEXT inspect Maven final results. No AI/learning/deployment change.


- [~] Equity overlap reader/test unit written: DTO, bounded repository/service, five ownership/metadata/namespace/ambiguity/snapshot tests, actual PaperTrading iceberg integration assertion. Shared fixture registers beans; orders minimal synthetic table exists only in new focused test. Numeric equity IDs parsed before SQL, foreign legacy IDs never returned, options/non-CASH NOT_EVALUATED. NEXT affected Maven tests; results pending. No production writer/schema/API change.


## 2026-11-24 CORE-05-B2 equity legacy overlap (active)

- [~] Reviewed PaperTrading CASH writer: equity legacy_order_id is numeric orders.id; option legacy IDs belong to separate option_orders namespace. First bounded unit: one owned equity fill->owned legacy order evidence, metadata/exact value comparison and at-most2 equity references to detect ambiguous duplicates. Option/non-CASH links NOT_EVALUATED, not guessed. Existing legacy-link index absent; LIMIT bounds results, not scan. No schema/writer/API change. NEXT implement/test equity reader; option namespace/global report dedup/resilience remain pending.


## 2026-11-24 CORE-05-B2 intraday fee links resilience verified

- [x] Prior linkage implementation83/83 passed (long fees0.61 and short0.57) and is now additionally tested on isolated MySQL. Extended only SettlementJournalMySqlTests: six readers, both intraday snapshots paused before concurrent partial-close/event/order/fill commit; old linked fees0.30 vs new0.41. Foreign-user access denied. Exact linked DTO equality after restart and dump restore; deleting close-fill produces INCOMPLETE before restore. No production writer/schema/API/auth/config change.
- [x] Process-local V3_JOURNAL_MYSQL=true restored in finally. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,TicketFeeServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test > target\core05b2-intraday-links-resilience.log 2>&1" returned Maven exit0. Surefire84 tests/0fail/0error/0skipped; evidence target/core05b2-intraday-links-resilience-verification.json. docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after test-owned cleanup. No remaining failures.
- [x] Checklist done/current/next simplified and synchronized with overview/semantics; historical detail retained here. Earlier scoped git diff --check exit0; final inline Node status/local-link validation PASS; scoped git diff --check exit0. No AI/learner-status change or deployment gate promotion. Unrelated work retained.
- [~] CORE-05-B2 remains partial. NEXT review legacy paper_fills.legacy_order_id and orders linkage, then bounded owned duplicate-trade evidence without changing financial writers or inventing complete historical coverage. Complete account/period reconciliation and reporting API/UI/exports remain unfinished. Event-linked fee matching does not certify unrelated unrepresented tickets or whole-account expenses. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.


- [x] Checklist/report semantics synchronized: prior linkage checks83/83 passed, new linkage resilience currently running. Current milestone does not certify complete position/account fees or legacy/period reporting. NEXT inspect final reports and cleanup, then mark only evidence-backed completion.


- [~] Linkage resilience test written: six parallel readers; intraday snapshot latch waits for both gross and linked-fee reads. Initial matching event/order/fill0.30, concurrent close adds0.11, old linked result0.30 vs new0.41. Restart DTO equality, deleted close-fill gives INCOMPLETE, dump restore returns identical matched result. NEXT opt-in MySQL plus affected suites; pending. Only test code changed; no production writer/schema/API change.


## 2026-11-24 intraday fee links implemented/tested; resilience next

- [x] Prior final command -Dtest=IntradayFeeServiceTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,TicketFeeServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test exit0 (target/core05b2-intraday-fee-links-final.log). Reports83 tests/0fail/0error/0skipped. Actual long fee0.61 and short fee0.57 agree across event/order/fill records; gross P&L stays separate. Six new fee tests cover missing/corrupt links, privacy/metadata, duplicate/bounded rows and snapshot. Internal event-linked coverage only; no whole-account expense claim.
- [~] NEXT add linkage service to isolated MySQL concurrent snapshot/restart/dump-restore verification. No production code change planned. Broader legacy duplicate/period statement/API/UI/export work remains unfinished. Deployment paused; owner dependencies only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-24 intraday fee links final verification checkpoint

- [x] Initial affected Maven run exit0 (target/core05b2-intraday-fee-links.log), including actual long partial-loss/final-profit links0.61.
- [~] Added actual short OPEN SELL/CLOSE BUY integration to cover reversed side predicate: gross100 and linked fees0.57, no turnover-as-profit inference. NEXT rerun affected suites on final tests; result pending. No production edits since initial pass. Linkage MySQL resilience and broader report coverage remain pending.


- [x] Simple checklist/semantics synchronized: event-linked fee verification implemented under test; event/order/fill overlap, same-snapshot joins, metadata/ownership bounds and limited coverage documented. Final Maven verification pending; linkage-specific MySQL resilience remains next. No application screen/AI/learner/deployment changes.


- [~] Linkage/test unit written: IntradayFeeEvidence DTO, repository/service, shared fixture wiring, six corruption/bound/ownership/snapshot tests; actual IntradayTrading test now checks linked fee0.61 once. Three owned bounded SELECTs in one snapshot; event-key ticket lookup validates MIS/stock/side/position/coverage and unique leg0 fill. No source mutation, new schema/API or live AI. NEXT affected Maven tests; results pending. New linkage MySQL resilience remains separate, not covered by prior reader evidence.


## 2026-11-24 CORE-05-B2 intraday event/order/fill fee linkage (active)

- [~] Resumed next unfinished task. Add separate internal owned event-fee evidence reader: same REQUIRES_NEW/REPEATABLE_READ snapshot for position, events and bounded event->ticket->fill joins. Verify ticket ownership/position/product/stock/side/filled quantities and single MIS fill, exact event/order/fill fee agreement. Max1000 events/join rows plus sentinel; no per-event SQL or nested TicketFeeService transaction. Verified fee scoped only to linked events, not all historical/period expenses. NEXT implement/tests; no writer/schema/API/AI change.


## 2026-11-24 CORE-05-B2 owned intraday reader resilience verified

- [x] Extended only SettlementJournalMySqlTests: fifth concurrent reader paused after owned position lookup, separate partial-close commit, old MATCHED gross0/fees0.30 vs subsequent gross-40/fees0.41. Foreign-event exclusion and other-user denial tested. DTO equality holds after MySQL restart and after event deletion/position reset followed by dump restoration; collateral300 restored. Existing journal/funding/finance/ticket-fee checks retained. No production code/writer/API/schema/auth/config change.
- [x] Process-local V3_JOURNAL_MYSQL=true restored in finally. cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,TicketFeeServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test > target\core05b2-intraday-resilience.log 2>&1" returned Maven exit0. Surefire77 tests/0fail/0error/0skipped. Evidence target/core05b2-intraday-resilience-verification.json. Docker29.9.3/local mysql:8.4; docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after test-owned cleanup. No remaining failures.
- [x] Simple checklist/overview/report semantics synchronized; earlier scoped git diff --check exit0; final inline Node checklist status/local-link validation PASS; scoped git diff --check exit0. No AI/learner-status change or deployment/release gate promotion. Existing unrelated working-tree changes preserved.
- [~] CORE-05-B2 partial. NEXT same-snapshot event/ticket/fill fee linkage for owned intraday positions, without adding overlapping event/order/fill charges. Retain missing/foreign/corrupt/unbounded evidence suppression and existing index-performance limitation. Legacy duplicate records, full period reporting and public API/UI/exports remain unfinished. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.


- [x] Simple checklist synchronized: new intraday reader resilience tests are running, not marked complete; related order-fee linkage remains unfinished. NEXT inspect final Maven/Surefire and synthetic-container cleanup. No runtime/schema/AI/deployment changes.


- [~] MySQL test extension written: fifth paused reader, OPEN-to-partial-CLOSE consistent snapshot, foreign event exclusion/other-user denial, post-commit gross-40 and event fees0.41, restart equality, missing-event incomplete result and restored DTO/collateral equality. No production code changes. NEXT explicitly enabled MySQL plus owned reader/pure/writer/reporting/fresh-schema suites; results pending.


## 2026-11-24 CORE-05-B2 owned intraday reader resilience (active)

- [~] Resumed first unfinished checkpoint: extend isolated synthetic MySQL test to new intraday reader. Initial OPEN quantity10/collateral500/P&L0, pause owned-position read, commit partial CLOSE4/collateral-200/P&L-40 on another connection; old snapshot must remain0 and next read-40. Then exact restart/dump-restore equality and privacy checks. No production/writer/schema/API change. NEXT implement extension and run opt-in test plus affected suites; results pending.


## 2026-11-24 CORE-05-B2 owned intraday reader implemented/tested

- [x] Added immutable IntradayPositionEvidence DTO, IntradayEvidenceRepository/Service. Active server identity and owned open/closed position lookup; event predicate includes user+position; at most1001 rows (above1000 suppresses totals) in a separate read-only REQUIRES_NEW/REPEATABLE_READ snapshot. Returns only owned aggregate comparison. No endpoint/init/writer/schema/auth-policy change or AI use. Event fees remain evidence sums, not ticket-reconciled/net expenses.
- [x] Final cmd.exe /d /c ".\mvnw.cmd -q -Dtest=IntradayEvidenceServiceTests,IntradayEvidenceReconcilerTests,IntradayTradingTests,TicketFeeServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test > target\core05b2-intraday-reader.log 2>&1" returned Maven exit0: 76 tests/0fail/0error/0skipped. Evidence target/core05b2-intraday-reader-verification.json. Six adapter tests verify owner/foreign/suspended handling, corrupt foreign event exclusion, open/closed positions, no-write/no-init, unavailable conflicts/unknowns, exact money,1000/1001 and separate snapshot. Actual IntradayTrading test verifies owned reader equals pure gross20/event-fees0.61 result with real JPA identity and saved writer records. Existing reporting/fresh-schema tests pass. No remaining failures.
- [x] Shared fixture uses existing intraday migration; no production migration/index. Documented user/time-index limitation: bounded returned rows do not certify bounded scan or per-position performance. Checklist/overview/semantics synchronized; scoped git diff --check exit0. Final inline Node checklist status/local-link validation PASS. No AI/learning/deployment gate changes; unrelated work retained.
- [~] CORE-05-B2 partial. NEXT extend isolated MySQL concurrent snapshot/restart/restore test for this reader, then same-snapshot event/ticket/fill fee linkage. Existing-reader MySQL evidence does not cover the new adapter. Legacy deduplication, complete period reporting/API/UI/export remain unfinished. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.


- [x] Checklist/report semantics synchronized with owned reader written/under test, fee linkage and new-reader database resilience still pending. Index limitation documented: existing user/time index, bounded returned rows do not guarantee bounded per-position scan. NEXT inspect Maven final result; no personal learning/AI/deployment changes.


- [~] Adapter/test unit written: IntradayPositionEvidence DTO, repository/service and six reader tests; existing actual IntradayTrading test now calls new owned reader and compares results. Shared fixture loads existing intraday migration/beans. Tests cover closed/open records, privacy/corrupt foreign links, incomplete/conflicting/unknown evidence, exact money,1000/1001 bound, no-write/no-init and separate snapshot. NEXT affected Maven suites; results pending. No production migration/index/writer/API change.


## 2026-11-24 CORE-05-B2 owned intraday reader (active)

- [~] Resumed first unfinished task: internal owned position/event adapter over tested pure reconciler. Parameterized user+position queries, max1000 events plus sentinel, constructor injection, same read-only REQUIRES_NEW/REPEATABLE_READ snapshot. Existing event index is(user_id,occurred_at), not position-specific; bounded result does not guarantee bounded scan. No index/schema change proposed in this unit; document limitation. NEXT implement/test adapter; linked ticket fees and MySQL reader resilience remain pending. No account writer/API/AI change.


## 2026-11-24 CORE-05-B2 first intraday reconciliation rules tested

- [x] Added pure IntradayEvidenceReconciler with immutable supplied Position/Event/Result records. One OPEN plus CLOSE events must match remaining units, collateral and signed gross realized P&L; closed positions retain zero collateral. Max1000 events, duplicate/invalid/unknown/missing/truncated evidence suppresses numeric results. EventFeeSum is explicitly not ticket-reconciled/net/account P&L. No database reader/authorization claim, price/margin recalculation, financial writer, schema, API or AI change.
- [x] Final cmd.exe /d /c ".\mvnw.cmd -q -Dtest=IntradayEvidenceReconcilerTests,IntradayTradingTests,TicketFeeServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test > target\core05b2-intraday-final.log 2>&1" returned Maven exit0. Surefire70 tests/0fail/0error/0skipped. Evidence target/core05b2-intraday-verification.json. Seven pure tests cover partial/full exits, signed short gains/large losses, missing/unknown/truncation, quantity/collateral/P&L conflicts, duplicate/invalid events, exact large amounts and1000 boundary. New actual IntradayTrading test verifies loss40+gain60=gross20 separately from event fees0.61 and preserves balance/position. Initial run also exit0. No remaining failures.
- [x] Checklist/overview/report semantics synchronized; earlier scoped git diff --check exit0. Final inline Node checklist status/local-link validation PASS; scoped git diff --check exit0. No personal learning status or deployment/release gate changes; unrelated working-tree changes preserved.
- [~] CORE-05-B2 partial. NEXT owned intraday position/event database adapter with bounded evidence and same snapshot, then ticket/fill fee linkage; assess existing index coverage without silently adding schema. New adapter MySQL concurrent snapshot/restart/restore remains required after implementation. Legacy duplicates, complete period reports and APIs/screens/exports remain unfinished. Owner dependencies only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-24 intraday actual-writer verification checkpoint

- [x] Initial affected Maven run returned exit0 (target/core05b2-intraday-classification.log).
- [~] Added actual IntradayTrading event comparison test: OPEN, partial loss40, final gain60 produces gross20 separately from fees0.61; comparison preserves balance/position. Strengthened large exact fee assertion. NEXT rerun same affected suites on final sources; results pending. Pure unit remains separate from future owned source adapter/ticket fee linkage and database resilience.


- [x] Simple checklist/semantics synchronized: first intraday rules written under verification; owned source reads, fee/ticket linkage and database resilience explicitly unfinished. No runtime account/AI changes. NEXT inspect Maven result before accepting pure interpretation unit.


- [~] Pure IntradayEvidenceReconciler and seven invariant tests written: signed gross P&L separate from fees, unit/collateral totals, one opening, bounded1000 evidence, unknown/missing/truncated suppression, duplicates/invalid amounts and closed collateral rejection. No DB access/ownership claim or verified net fee. NEXT affected Maven tests including actual IntradayTrading regressions; results pending. Owned DB/ticket-link adapter remains next.


## 2026-11-24 CORE-05-B2 intraday interpretation (active)

- [~] Reviewed IntradayTrading OPEN/CLOSE writer and migration: position holds quantity/collateral/gross realized_pnl, no fee aggregate; events store per-event fees and ticket-linked keys. First bounded unit is pure position/event reconciliation (no DB/API): one OPEN plus CLOSE unit/collateral/P&L sums against position; event fee sum is evidence only, not whole-account/net P&L or independently verified fee total. Max1000 events; missing/unknown/invalid evidence withholds verified results. NEXT implement focused invariants tests; DB ownership adapter/ticket fee linkage and MySQL resilience remain next, not certified by pure tests.


## 2026-11-24 CORE-05-B2 ticket fee resilience verified

- [x] Extended only SettlementJournalMySqlTests: fourth concurrent reader pauses after ticket lookup; another transaction adds fill3 to existing fill2 and updates ticket total/counts. Paused report stays MATCHED2 while next read returns MATCHED5. Cross-user ticket access rejected. Exact DTO equality holds after MySQL restart and after deleting fill evidence/resetting fee then restoring dump. Existing journal/funding/finance reader checks retained. No production writer/schema/API/auth/config change.
- [x] Process-local V3_JOURNAL_MYSQL=true restored to previous value in finally. Final cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,TicketFeeServiceTests,PaperTradingTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test > target\core05b2-fee-resilience.log 2>&1" returned Maven exit0. Surefire63 tests/0fail/0error/0skipped: MySQL1, fee7, trading22, finance5, classifier5, funding9, journal7, fresh-schema7. Evidence target/core05b2-fee-resilience-verification.json. Docker29.9.3/local mysql:8.4; docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows after label/name-checked cleanup. No test failures.
- [x] Simple checklist, overview and report semantics synchronized; no AI or learner-status change, deployment remains paused and old release gates unchanged. Earlier scoped git diff --check exit0; final inline Node status/local-link validation PASS and scoped git diff --check exit0.
- [~] CORE-05-B2 remains partial. NEXT review existing intraday event/position fee and realized-value writer semantics, then implement bounded owned reconciliation without adding event/detail values to their overlapping aggregates. Legacy fill/order deduplication and full period/statement/API/UI/export work remain unfinished. Open owner dependencies remain exclusively in DEPLOYMENT_CHECKLIST.md.


- [x] Simple checklist synchronized: fee reader resilience is in progress, not complete. NEXT inspect explicitly enabled MySQL/regression result and cleanup. Runtime/schema/auth/writer behavior unchanged.


- [~] Test extension written: four parallel readers, fee snapshot paused after parent SELECT, concurrent second-fill/fee commit, old matched2 vs new matched5; other-user denial, restart DTO equality and deliberate fill/fee removal followed by dump restore. Docker29.9.3 available. NEXT explicitly enabled MySQL plus affected reporting/PaperTrading/fresh-schema tests; results pending. No production code changed.


## 2026-11-24 CORE-05-B2 ticket fee resilience (active)

- [~] Resumed first unfinished task: add TicketFeeService to existing isolated MySQL test. Plan: begin with one filled leg/fee2, pause after ticket read, commit another leg and total5 on a separate connection; verify old snapshot2 then new snapshot5, restart equality and dump-restore equality. No production code/schema/API/money writer changes. Reviewed handoff, queue, canonical deployment checklist and simple checklist. NEXT implement test extension; results pending.


## 2026-11-24 CORE-05-B2 ticket fee evidence implemented/tested

- [x] Added immutable TicketFeeEvidence DTO, owned TicketFeeRepository and TicketFeeService. Internal per-ticket comparison validates exact parent fee vs fill-fee sum and filled count/quantity coverage, not parent plus children. Active server identity, read-only REQUIRES_NEW/REPEATABLE_READ, constructor injection and1000-row+sentinel bound. Unknown/incomplete/corrupt evidence withholds reconciled amount; foreign child rows never exposed. No financial writer/schema/API/auth/config change.
- [x] Final cmd.exe /d /c ".\mvnw.cmd -q -Dtest=TicketFeeServiceTests,PaperTradingTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test > target\core05b2-fees-final-rerun.log 2>&1" returned Maven exit0. Surefire62 tests/0fail/0error/0skipped. Evidence target/core05b2-fees-verification.json. Seven fee tests: exact2+3=5/no writes, missing/conflicting fees, ownership/suspension/corrupt child, zero/cancelled/large fees,1000/1001 bound, identity/snapshot, no-fill zero vs extra coverage. Actual PaperTrading integration: limit iceberg explicitly processed, partial0.15 then completed/retried0.27 reconciles once and reads preserve balance. Earlier expanded run had1 new test setup failure (LIMIT not processed); corrected sequence and reran final stable sources. No remaining failures.
- [x] Shared synthetic fixture and existing PaperTradingTests updated; checklist/overview/report semantics synchronized. Scoped git diff --check exit0; final inline Node checklist status/local-link validation PASS. No AI or personal learning changes. Unrelated working-tree changes retained; deployment paused and release gates unchanged.
- [~] CORE-05-B2 remains partial. NEXT add new TicketFeeService to isolated MySQL concurrent snapshot/restart/dump-restore test; previous finance reader evidence does not certify this reader. Then reconcile intraday fees/realized values, legacy fill/order overlap and complete period/expense coverage before reporting APIs/screens/exports. Owner dependencies remain exclusively in DEPLOYMENT_CHECKLIST.md.


- [x] Overview synchronized with fee comparison under final verification; no completion claim for full reporting or new-reader resilience. Scoped git diff --check exit0. Corrected actual-writer test rerun remains pending. NEXT confirm Maven results, then finalize evidence/checklist and queue new fee-reader MySQL checks.


- [~] Final expanded run executed62 tests with1 failure/0errors: new actual-writer test expected0.15 before processing a queued LIMIT ticket; reader correctly returned matched0.00 for unfilled ticket. Corrected test to call existing paper.process(id) before partial-fill assertion, preserving writer/fee policy. NEXT rerun same expanded command on final sources; acceptance pending.


- [x] Documentation unit: report semantics specifies ticket-local overlapping fees, coverage/ownership/null limits and bounded evidence. Simple checklist now shows fee comparison written/under verification, without completing overall reporting. Final PaperTrading integration run pending. NEXT inspect final results, then update overview/checklist with verified status and remaining MySQL/legacy/period scope.


## 2026-11-24 CORE-05-B2 fee reader actual-writer verification

- [x] Initial focused Maven command -Dtest=TicketFeeServiceTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test exit0 (target/core05b2-fees-tests.log).
- [~] Added actual PaperTrading iceberg writer integration: partial fee0.15, completed/retried fee0.27 reconciled once; reader preserves balance. Added no-fill pending zero vs corrupt extra detail test. NEXT rerun affected suites plus PaperTradingTests on final sources; results pending. TicketFee reader MySQL restart/restore and broader legacy/period expense reconciliation remain unfinished.


- [~] Implementation unit written: TicketFeeEvidence DTO, constructor-injected TicketFeeRepository/Service, shared fixture wiring and six focused tests. Owned ticket then bounded detail SELECT within separate snapshot; returns MATCHED/MISMATCH/INCOMPLETE, reconciled fee only for exact agreement; foreign detail suppressed. Tests cover2+3=5, no writes, missing/conflicting fees, foreign/inactive users, zero/cancelled/large fees,1000/1001 bound, validation/snapshot. NEXT affected Maven tests; result pending. Checklist current task remains partial.


## 2026-11-24 CORE-05-B2 ticket fee reconciliation (active)

- [~] Resumed next unfinished approved task. Reviewed paper ticket/fill writer: fills.fee and tickets.fees are overlapping detail/aggregate, not additive charges. Bounded internal owned-ticket reader will compare exact summed fill fees plus filled quantity/leg coverage against ticket values in one read-only REPEATABLE_READ snapshot. Max1000 detail rows plus sentinel; incomplete/corrupt/foreign evidence withholds reconciled fee. No account-wide expense claim, legacy dedup claim, API/writer/schema change. NEXT implement focused reader/tests; results pending.


## 2026-11-24 CORE-05-B2 reader database resilience verified

- [x] Extended existing test-only JournalReportFixture and SettlementJournalMySqlTests. Owned-position read pauses before a second connection commits interest; first event page remains pre-commit and next read sees2.50 interest. Deliberately foreign-user event excluded; other user cannot access owned position. Finance DTO equality verified after MySQL restart and after restoring dump; restored outstanding interest2.50 and virtual cash1234.57 checked. No production code/writer/schema/API change.
- [x] Final PowerShell process-local V3_JOURNAL_MYSQL=true (previous value restored in finally), cmd.exe /d /c ".\mvnw.cmd -q -Dtest=SettlementJournalMySqlTests,FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test > target\core05b2-resilience-tests.log 2>&1" returned Maven exit0. Surefire34 tests/0fail/0error/0skipped: MySQL1, reader5, classifier5, funding9, journal7, fresh-schema7. Evidence target/core05b2-resilience-verification.json. Local Docker29.9.3/mysql:8.4 reused; synthetic container label/name cleanup complete, docker ps -a --filter label=investsmart.scope=journal-synthetic --format '{{.Names}} {{.Status}}' returned no rows.
- [x] Checklist/overview/report semantics updated together; no AI or personal learning status change. Earlier scoped test-file git diff --check exit0. No remaining test failures. Final inline Node checklist status/local-link validation PASS; scoped git diff --check exit0.
- [~] CORE-05-B2 remains partial. NEXT owned fill fee-detail versus ticket aggregate reconciliation, retaining exact amounts and explicitly incomplete/unknown history; no addition of the same charge twice. Public statement/period reporting/API/UI/export remain unfinished. Deployment paused; no historical gate promoted. Owner dependencies remain only in DEPLOYMENT_CHECKLIST.md.


- [x] Simple checklist updated to show database resilience verification running, without marking it complete. Scoped test-file git diff --check exit0. Maven still running; NEXT inspect final Surefire results and synthetic-container cleanup before acceptance.


- [~] Test unit written: shared fixture exposes spy-instrumented finance reader; opt-in synthetic MySQL test now pauses after owned-position read, commits interest on another connection, checks pre-commit snapshot, cross-user event exclusion, restart equality and dump restoration of interest/events. Docker29.9.3 and local mysql:8.4 image available. NEXT run selected reporting/fresh-schema tests plus explicitly enabled MySQL test; result pending. Only test files changed; synthetic container cleanup retains label/unique-name checks.


## 2026-11-24 CORE-05-B2 database resilience checks (active)

- [~] Resumed first unfinished task from checklist/handoff: extend existing isolated synthetic MySQL snapshot/restart/dump-restore verification for FinanceEventService. Reviewed handoff, queue, canonical deployment checklist and existing fixture/test. No financial writer/API/schema change planned; no real accounts or deployment. Docker readiness check pending. NEXT add finance reader to existing concurrent test and restore assertions, then run focused checks; results pending.


## 2026-11-24 simple checklist final checkpoint

- [x] V3_SIMPLE_CHECKLIST.md delivered: completed/current/next work, future V3 and AI stages, glossary and priority-guidance examples in plain language. Overview remains short entry point and links checklist; roadmap links checklist without changing personal study status. AGENTS.md preserves announcement and ongoing checklist maintenance preferences.
- [x] Inline Node documentation validation PASS:13 local links across checklist/overview/roadmap resolve; required done/current/next/glossary and implementation-limit descriptions present. Evidence target/v3-simple-checklist-verification.json. Scoped git diff --check exit0. Application tests not run (documentation-only). No remaining documentation verification failures.
- [~] Development status unchanged: new finance reader implemented/tested33/33; CORE-05-B2 partial. NEXT isolated MySQL concurrent snapshot/restart/restore verification for new reader, then fee-detail/aggregate reconciliation. AI preview remains local/default-off, no live model; deployment paused. Owner dependencies remain exclusively in DEPLOYMENT_CHECKLIST.md.


## 2026-11-24 simple V3 progress checklist

- [x] Created V3_SIMPLE_CHECKLIST.md at the user's request: plain-language completed/current/next work, remaining product and AI stages, everyday glossary and how to guide priorities. Evidence references retained in this handoff; owner dependencies only linked to DEPLOYMENT_CHECKLIST.md. Current implementation remains CORE-05-B2 reader complete/tested, database resilience/fee reconciliation next; local AI preview separate from unconnected live AI.
- [x] Linked checklist from PROJECT_OVERVIEW.md and AI_LEARNING_ROADMAP.md; corrected overview's outdated local-preview/navigation description. AGENTS.md now requires milestone synchronization of the checklist. No personal learning status changed and no runtime code or deployment gate changed.
- [~] Verification pending: local links, status/content checks and scoped whitespace check. Application tests not run for documentation-only unit. NEXT verify docs, then resume CORE-05-B2 database snapshot/restart/restore checks and fee reconciliation.


## 2026-11-24 CORE-05-B2 finance reader implemented/tested

- [x] Added FinanceEventPage, FinanceEventRepository and FinanceEventService: owned per-position event page through server identity/active-user guard, explicit bounds and deterministic ordering, existing classifier meanings, immutable DTO and read-only REPEATABLE_READ/REQUIRES_NEW snapshot. Constructor injection; existing position/time index used. No API, account initializer, aggregate expense total, writer, schema/migration or AI change.
- [x] Final command: cmd.exe /d /c ".\mvnw.cmd -q -Dtest=FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test > target\core05b2-reader-final.log 2>&1"; Maven exit0, 33 tests/0fail/0error. Reports summarized in target/core05b2-reader-verification.json. Five reader tests cover ownership/corrupt links, closed positions, exact large amounts/unknown-invalid events, page bounds/ties, no-write preservation and separate read-only snapshot inside weaker transaction. Fresh-schema actual JPA identity test confirms accrued2.50 is not combined with outstanding9.00 and no settlement-account initialization. Existing classifier/funding/journal regressions pass. Initial run also exit0; no remaining failures. Scoped git diff --check exit0.
- [x] Updated semantics and short overview, checkpointed queue/handoff; saved user communication preference in AGENTS.md. AI roadmap reviewed: no new AI implementation or learning status change. Existing unrelated working-tree changes preserved. No deployment or historical gate promotion.
- [~] CORE-05-B2 remains partial. NEXT extend existing isolated MySQL verification for new reader concurrent-commit snapshot/restart/restore, then owned fill-fee detail versus ticket aggregate reconciliation. No lifetime completeness, period statement or reporting screen is implemented by this unit. Canonical owner dependencies stay only in DEPLOYMENT_CHECKLIST.md.


- [x] Documentation unit: reporting semantics now defines owned per-position reader, separate accrued/paid/contribution fields and incomplete coverage limits; overview reflects internal query progress. Final integration/regression run pending. NEXT inspect final Maven exit/reports; preserve broader B2 reconciliation and database resilience checks as unfinished.


## 2026-11-24 CORE-05-B2 reader integration checkpoint

- [x] Initial focused command cmd.exe /d /c .\mvnw.cmd -q -Dtest=FinanceEventServiceTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests,FreshSchemaTests test returned Maven exit0 (target/core05b2-reader-tests.log).
- [~] Added actual application/JPA user + shipping fresh-schema finance-reader integration test: saved accrued event2.50 remains separate from current interest9.00 and reads do not initialize settlement accounts. NEXT rerun affected suites on final sources; result pending. No production schema or money writer changed.


- [x] Saved the user's requested bold 'new work !!!!' announcement/simple-language preference in AGENTS.md for future continuation. AI roadmap reviewed; this reporting reader adds no AI capability, framework or learning-completion change. Current Maven verification still pending; NEXT inspect final result before acceptance.


- [~] Reader implementation/test unit written: FinanceEventPage/Repository/Service plus five focused tests; shared synthetic fixture loads existing paper schema and reader beans. Owned per-position/user SELECTs, stable ties, no aggregates/current-interest addition, null unknown classifications, bounded input and separate snapshot tested. NEXT cmd.exe Maven focused regression; results pending. No production schema/writer/API change.


## 2026-11-24 CORE-05-B2 owned finance-event reader (active)

- [~] Reviewed existing BORROW/INTEREST/REPAY writers and schema. First bounded unit: internal per-position owned event reader, deterministic pagination and existing classifier DTO; no totals, fees or account-wide reconciliation claimed. Position/user predicate uses existing position/time index. Constructor injection and owned read-only REQUIRES_NEW/REPEATABLE_READ snapshot; no writer/schema/API change. Tests pending. NEXT implement reader and focused ownership/precision/no-write/snapshot tests. User communication preference: announce each new work unit with bold 'new work !!!!' and a simple explanation.


## 2026-11-24 final checkpoint - AI-2 isolated browser unit complete

- [x] node scripts/verify-agent-browser.mjs PASS6 check groups; node --check scripts/verify-agent-browser.mjs exit0. Browser results/screenshots in target/agent-browser; desktop and corrected320px visually inspected. Added reusable verifier and fixture, plus scoped AgentConversation.css scrollbar fix; overview and roadmap synchronized. No personal learning statuses changed.
- [x] Final frontend cwd commands: node --test src/api/agentPresentation.test.mjs PASS4/4; node node_modules/eslint/bin/eslint.js . exit0; node node_modules/vite/bin/vite.js build exit0. Logs target/agent-browser/frontend-tests.log, lint.log, build.log. No remaining failures. Backend33/33 evidence from previous unit retained; not rerun because no Java/backend change.
- [~] AI-2 remains partial: isolated component evidence does not certify full app shell/authentication, full keyboard/accessibility acceptance, physical devices, live AI or whole-account analytics. Deployment paused; historical release gates unchanged. NEXT first unfinished CORE task: CORE-05-B2 owned fee/interest source adapter and detail/aggregate reconciliation, beginning with existing classifier/repository semantics review. Canonical owner dependencies remain only in DEPLOYMENT_CHECKLIST.md.


## 2026-11-24 AI-2 synthetic browser verification

- [x] Final node scripts/verify-agent-browser.mjs PASS six browser check groups. Evidence target/agent-browser/results.json and desktop-complete.png, missing-768.png, missing-400.png, missing-320.png. Actual React component mounted in installed headless Chromium using isolated loopback Vite and synthetic context/API adapter. Consent/no premature read, exact money/escaping, clear/cancel delayed response, failure/retry, stale/unavailable evidence, narrow layout and account-switch cleanup passed; no uncaught browser exceptions observed.
- [x] Inspected desktop and320px screenshots. Found and fixed scrollbar-induced320px overflow using body:has(.agent-conversation) minimum-width override; final assertion compares scrollWidth to clientWidth and passes768/400/320. Final320 screenshot confirms no horizontal scrollbar/clipped controls. No other pages' minimum-width policy changed.
- [~] NEXT finish frontend protocol tests/lint/build on final CSS; checks running. Broader full-app/authentication/keyboard accessibility/physical device acceptance is not certified by this isolated fixture. No backend/provider/schema/accounting changes; no external requests or owner prompts automated. After final checks, resume CORE-05-B2 owned fee/interest source adapter/reconciliation.


## 2026-11-24 AI-2 browser layout correction

- [~] First browser interaction run passed six groups, but screenshot review found320px horizontal overflow: global body min-width320 exceeds the scrollbar-reduced client width. Original innerWidth assertion was too weak. Scoped body minimum-width override to pages containing agent-conversation; strengthened verifier to compare document clientWidth. Desktop and320px screenshots inspected; NEXT rerun browser plus frontend tests/lint/build on final CSS. Results pending; no financial/backend change.


- [~] Initial browser run failed before launch: Windows ESM absolute import needed file URL. Corrected verifier to pathToFileURL; no application change. NEXT rerun same command; results pending.


- [~] Browser verifier and synthetic fixture written: scripts/verify-agent-browser.mjs and scripts/fixtures/agent-browser.jsx. Imports actual React component/styles with fixture-only API adapter; installed headless Chromium and loopback Vite; no new packages or runtime code changes. Checks consent, money/escaping, clear/cancel, failure/retry, stale data, narrow widths and account-switch late reply. NEXT node scripts/verify-agent-browser.mjs; result pending.


## 2026-11-24 AI-2 rendered browser checks (active)

- [~] Resumed synthetic rendered UI verification. Computer Use node_repl tool unavailable; installed Edge/Chrome supports an isolated headless browser check via local debugging protocol. Plan: local Vite fixture importing actual AgentConversation, synthetic API adapter and account context; no backend/authentication or real account data. I02/S02/T01 applies; no new runtime dependency/provider. NEXT implement bounded browser verifier; checks pending.


## 2026-11-24 AI-2 local interface automated verification complete

- [x] Final backend command: cmd.exe /d /c ".\mvnw.cmd -q -Dtest=AgentPortfolioApiTests,PortfolioAnalysisServiceTests,PortfolioReadToolTests,AgentFoundationTests,FreshSchemaTests test > target\ai2-ui-backend-final.log 2>&1"; Maven exit0. Surefire:33 tests/0fail/0error (API4, analysis6, read8, foundation9, fresh-schema6). Earlier PowerShell wrapper exit1 came from warning redirection; final native exit and reports establish success.
- [x] Frontend (frontend cwd): node --test src/api/agentPresentation.test.mjs PASS4/4 (target/ai2-ui-frontend-tests.log); node node_modules/eslint/bin/eslint.js . exit0; node node_modules/vite/bin/vite.js build exit0 (target/ai2-ui-lint-final.log, target/ai2-ui-build-final.log). npm.ps1 policy restriction avoided via existing native/node launchers without changing policy.
- [x] Local interface implemented with strict topic/consent, existing session/active-user/CSRF and quotas, default-off mock-only dev/test guard excluding prod. Opt-in Vite DEV screen has cancellation, clear, account-key remount, six temporary replies, timestamps, escaped text and exact decimal formatting. No external model, money writer, schema or auth-policy change. Scope evidence target/ai2-ui-scope.json:420 prior baseline files unchanged;11 changed baseline files are interface/DTO/tests/docs. Six new interface/API-test/frontend files were already present at resume; unrelated work preserved.
- [x] Overview/inventory and AI roadmap synchronized; no personal topic marked Completed. Deployment remains paused and historical release gates unchanged.
- [~] AI-2 overall remains partial. Automated markup/protocol checks do not certify rendered interaction, accessibility or physical devices. NEXT isolated synthetic rendered UI checks for consent, loading/error/cancel/clear/account switching, missing/stale evidence and narrow layout; then resume CORE-05-B2 owned fee/interest adapter/reconciliation. No current automated failures. Owner dependencies remain only in DEPLOYMENT_CHECKLIST.md.


- [x] Documentation unit: overview now describes implemented optional local preview; inventory labels earlier assessment historical; AI roadmap reviewed and I01/I02/S02/T01 change-log entry added. Personal topic statuses untouched. Final backend rerun remains pending; NEXT confirm exit/reports, scope-check and finalize evidence.


## 2026-11-24 AI-2 verification checkpoint

- [x] Focused frontend protocol/render-markup tests PASS4/4: node --test src/api/agentPresentation.test.mjs (frontend cwd), target/ai2-ui-frontend-tests.log. Direct node eslint and vite build both exit0, target/ai2-ui-lint-final.log and target/ai2-ui-build-final.log.
- [~] Backend reports show33 tests/0fail/0error across five selected suites; PowerShell warning redirection produced wrapper exit1. NEXT rerun through cmd.exe to capture Maven exit status reliably before acceptance. No runtime edits; rendered browser/device acceptance pending.


## 2026-11-24 AI-2 interface verification (active)

- [~] Resumed the first unfinished approved unit: existing local endpoint/view verification. Reviewed handoff, queue, deployment checklist and AI roadmap; unrelated working-tree changes preserved. No new runtime changes. NEXT focused backend tests plus frontend protocol tests/lint/build; results pending. Rendered UI acceptance remains unverified.


## 2026-11-23 AI-2 local interface (active)

- [~] Endpoint/view unit written: strict two-field topic/consent DTO parsing, existing session/active-user/CSRF policy and SecurityEvents limiter (10/user,30/source per existing 15-minute window). Default-off/local-mock guards; /agent route requires Vite DEV plus VITE_AGENT_PREVIEW=true. UI has three supported questions, six in-memory replies, cancel/clear/account-key remount, text-only rendering and 15s request timeout. New agent money DTO fields serialize as decimal strings and exact frontend formatting avoids Number precision loss. Tests added for guard/API/CSRF/consent/quota/escaping/money. NEXT backend and frontend checks; results pending. No financial writer/schema/auth configuration or production config changed.

- [x] Reviewed current status and recorded interface impact: additive local/mock-only read endpoint/view under existing session, CSRF and limiter; no auth policy/schema/writer change. Baseline target/ai2-ui-baseline.json captured.
- [~] NEXT implement strict consent/topic request, deterministic reply and opt-in React view with cancel/clear/account-switch cleanup; tests pending. No live provider, freeform agent loop or account action. Learning I01/I02/S02/T01 applies; personal progress unchanged.

## 2026-11-23 AI-2 analysis summaries (implemented/tested)

- [x] FINAL scope check `node target/ai2-summary-verify.cjs` PASS: two new Java files, nine authorized existing changes, all 420 other baseline files unchanged. Evidence target/ai2-summary-verification.json. No remaining test/scope failures; deployment and historical release gates unchanged. NEXT controlled local conversation endpoint/view per the recorded impact assessment; summaries are internal, not a completed user-facing agent.

- [x] AI-2 internal analysis summary unit implemented/tested: PortfolioAnalysisService delegates identity/consent to PortfolioReadTool, sums only complete equity unrealized P&L, merges duplicate listing rows for stable top-three weights and returns explicit incomplete/empty statuses. No invented risk threshold, daily change, causal story or whole-account performance.
- [x] `.\mvnw.cmd -q '-Dtest=PortfolioAnalysisServiceTests,PortfolioReadToolTests,AgentFoundationTests,FreshSchemaTests' test` PASS28/28/0fail/error (target/ai2-summary-tests.log). Six new focused tests plus read-tool/config/default-off fresh-schema checks passed. No current failures; no provider call/endpoint/UI/schema/writer change.
- [~] AI-2 remains partial. Next local conversation interface impact is documented in existing V3 plan/inventory: additive authenticated/CSRF-protected read endpoint, consent and request limits, feature-gated view, cancel/clear/account-switch handling and accessibility tests. It is not implemented or visually accepted. CORE-05-B2 and other V3 priorities preserved. Scope verification next; personal study statuses remain untouched.


- [~] Added PortfolioAnalysisService immutable results and deterministic explanations; same-listing rows merge for top-three concentration, missing costs keep P&L null, stale/missing/inconsistent valuation suppresses totals/ranking. Local mock bean only; identity/consent still delegated to original read tool. Six focused tests plus configuration/default-off assertions added. NEXT `.\mvnw.cmd -q '-Dtest=PortfolioAnalysisServiceTests,PortfolioReadToolTests,AgentFoundationTests,FreshSchemaTests' test`; verification pending. No endpoint/UI/model call or financial writer changed.

- [x] Resumed from verified read-only tool; reviewed current handoff/queue/checklist, feature flag and portfolio DTO/service semantics. Baseline captured in target/ai2-summary-baseline.json.
- [~] Next bounded unit: deterministic equity-only analysis facade and summaries, merging duplicate listing rows and withholding unsupported totals. No risk thresholds invented, no daily attribution/whole-account P&L claim, no provider call/API/UI or writer/schema change. Tests pending. Learning topics S01/T01/I01 explained; personal status untouched.

## 2026-11-23 AI-2 first read-only unit (implemented/tested)

- [x] First AI-2 backend unit implemented/tested: PortfolioReadTool accepts only server Principal + empty getMyPortfolio schema + explicit consent, uses existing PortfolioService, checks cached stock identity/prices/timestamps (60s age/5s future bound), and returns immutable EQUITY_HOLDINGS_ONLY evidence with existing holding unrealized P&L and deterministic equity weights. Incomplete valuation suppresses totals/weights rather than overstating known positions; no daily-return/causal claim.
- [x] Final `.\mvnw.cmd -q '-Dtest=PortfolioReadToolTests,AgentFoundationTests,FreshSchemaTests' test` PASS22/22/0fail/error (target/ai2-final-tests.log). Eight tool tests include cross-user argument denial, consent, suspension, freshness, missing metadata/costs, bounds and cash-vs-equity weights; fresh-schema test exercises real JPA/PortfolioService empty read without initialization. `node target/ai2-verify.cjs` PASS: 2 new Java files, 10 existing source/test/doc changes, 417 other baseline files unchanged; all 24 personal study rows remain Not Started.
- [~] AI-2 overall remains partial: broader account/P&L/risk summaries and conversation UI not done. No tool/model loop or model egress, endpoint, financial writer/schema/auth policy or deployment change. Registry has exactly one read-only tool only under explicit local mock flag/profile. NEXT analysis summaries/controlled conversation integration, retaining scope/freshness/ownership and per-user resource limits before an endpoint. CORE-05-B2 is preserved.


- [x] First run `.\mvnw.cmd -q '-Dtest=PortfolioReadToolTests,AgentFoundationTests,FreshSchemaTests' test` PASS21/21/0fail/error (target/ai2-tests.log).
- [~] Added a multi-holding/cash denominator and partially stale valuation test plus actual-JPA empty-portfolio integration/no-initialization assertion. NEXT repeat same command on final sources; result pending. Tool remains internal, flag off, no provider egress.

- [~] PortfolioReadTool written and local mock registry now allows only getMyPortfolio with an empty argument schema. Server user/consent enforced; cached timestamp freshness and value consistency checked; immutable equity-only evidence with weights, existing holding P&L and limitations. No model egress/endpoint/UI or transaction. Seven tests added plus AI-1/fresh-schema updates. NEXT `.\mvnw.cmd -q '-Dtest=PortfolioReadToolTests,AgentFoundationTests,FreshSchemaTests' test`; verification pending.

- [x] Owner requested start after AI-1 approval boundary; treating this as authorization for AI-2 read-only implementation. CORE-05-B2 preserved. Reviewed existing portfolio DTOs/services and AI-1 flag/registry.
- [~] First unit: owned internal equity-holdings evidence with cached quote timestamps, explicitly scoped equity weights/P&L and no model egress. No new endpoint/UI, schema/writer or live provider. Tests pending; NEXT implement/test tool. Learning A02/I01/S01/S02 explained; no personal topic completed.

## 2026-11-23 Advanced AI Agent / AI-1 checkpoint

- [x] AI-1 implemented/tested: AiProvider, MockAiProvider, ToolRegistry, AgentFoundation and AgentConfiguration plus AgentFoundationTests; FreshSchemaTests extended for default absence. Final `.\mvnw.cmd -q '-Dtest=AgentFoundationTests,FreshSchemaTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests' test` PASS35/35/0fail/error (target/ai1-final-tests.log). Initial identity-rejection assertion failure corrected and final stable sources rerun. `node target/ai1-verify.cjs` PASS: six new Java files, seven documentation files and one existing test changed; all 413 other baseline files unchanged. Initial QA legend-count assertion corrected to count tracker rows, not the status legend. No remaining failures. Evidence target/ai1-verification.json.
- [x] No application tool/executor, live provider, new endpoint/UI, model key, dependency, schema/migration, auth change, paid service or deployment added. Mock configuration is default-off and requires dev/test, excludes prod, and explicitly selects mock. Controls are single-turn input/output/declared-token bounds, consent, server identity and safe errors; live timeouts, per-user quotas, tokenizer accounting and full tool-schema/execution policies must precede a live endpoint. No new AI acceptance/production gate certified.
- [ ] AI-2 portfolio intelligence is PLANNED, not implemented or user-accepted; wait for explicit owner approval. CORE-05-B2 classifier/unfinished adapter and other V3 priorities preserved. Owner-dependent AI decisions only in canonical checklist.


- [~] First AI/fresh-schema run: 14 tests/1 tool-identity rejection assertion failure, no errors. Tightened identity-key checks case-insensitively and flattened conditional configuration; tests were edited during the initial build, so rerun final stable sources before acceptance. NEXT `.\mvnw.cmd -q '-Dtest=AgentFoundationTests,FreshSchemaTests,FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests' test`. No live provider, API/tool execution or release gate enabled.

- [~] Review refinement: removed nested configuration to prevent independent component scanning from bypassing outer profile/flag conditions; all mock beans now guarded at the top-level configuration and provider-specific bean methods. Canonical future owner decisions recorded only in checklist. Learning guide now has 24 cards, A01/A02/A03 P0, optional F04 tuning literacy; all personal status rows preserved. NEXT rerun AI-1/fresh-schema tests after this configuration change.

- [~] Foundation code written under chat/agent: provider contract, offline mock, tool schema registry (no execution), consent/identity/output-budget boundary and explicit local-only default-off configuration. Eight tests added; no real tools, controllers, schema or live-provider adapters. NEXT `.\mvnw.cmd -q '-Dtest=AgentFoundationTests,FreshSchemaTests' test`; results pending.

- [x] Updated existing V3 plan/inventory and learning roadmap with owner-approved advanced scope, AI-1..6 and plain Java provider/tool architecture. Existing CORE-05-B2 preserved; deployment paused, release counts and manual tasks unchanged.
- [~] AI-1 isolated foundation implementation next; tests pending. AI-2 not authorized until explicit approval. No disruptive changes, live provider or application tool enabled.

## Current V3 progress — updated 2026-11-23

**Current stage: AI-2 read tool and internal summaries implemented/tested; conversation interface next; CORE-05-B2 work is preserved for normal continuation.** CORE-05-B overall remains partial. V3 is in development. Deployment is **PAUSED BY OWNER DECISION**; historical release status remains **7 PASS / 2 FAIL / 17 BLOCKED**.

Use **[x] completed with evidence**, **[~] partially implemented/in progress**, **[ ] not started**. Completed documentation does not mean the feature is implemented or accepted for release.

### Completed work

- [x] **AI-2 internal explanations:** PortfolioAnalysisService returns scoped equity value/unrealized P&L and largest-listing explanations, with missing-data/null handling and no invented risk score. Final28/28 tests passed; the conversation screen/API are still pending.

- [x] **AI-2 first internal portfolio tool:** PortfolioReadTool implemented and tested22/22 with strict user/consent scope and timestamped equity-only evidence. No public UI or external AI data sharing; AI-2 overall is not complete.

- [x] **Advanced AI Agent AI-1:** provider-neutral offline foundation, server-identity/consent boundary, bounded requests/results and empty strict tool registry implemented. Default-off/local mock configuration tested; no live tools or UI. Final35/35 tests passed; AI-2 not started.

- [x] **CORE-05-B2 initial classifier:** added FinanceEventClassifier and five tests. It separates existing BORROW contribution, INTEREST accrual and REPAY paid interest, retains principal direction and marks unsupported/invalid input without fabricated zeros. `.\mvnw.cmd -q '-Dtest=FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests' test` PASS21/21/0fail/error (target/core05b2-classifier.log). B2 remains partial: no owned source adapter, fee reconciliation, database query, API or UI added yet. Next is that bounded source-adapter/reconciliation work; no writer/schema change.

- [x] **Simple project guide and cleanup:** created [PROJECT_OVERVIEW.md](PROJECT_OVERVIEW.md) explaining today's product, intended AI experience, done/current/next work and retained documents. Removed only unused generated HELP.md and frontend/README.md after reference inspection; handoff, AI roadmap and all security/deployment/release records preserved. README links the overview. Inline Node existence/status/local-link checks PASS; no broken overview links or missing protected records. Cleanup itself changes no runtime behavior.

- [x] **V3 transition and roadmap:** recorded the deployment pause, preserved M01-M32 and existing release evidence, and created [V3_DEVELOPMENT_PLAN.md](V3_DEVELOPMENT_PLAN.md).
- [x] **AI learning guide:** created [AI_LEARNING_ROADMAP.md](AI_LEARNING_ROADMAP.md) with 23 topic cards, free resources, exercises, learner-owned progress and maintenance rules. This completes the guide, not your personal learning or the AI feature.
- [x] **CORE-01 — feature inventory:** created [V3_FEATURE_INVENTORY.md](V3_FEATURE_INVENTORY.md), mapping nine catalogue items into 20 bounded units with implementation evidence and acceptance criteria. Documentation QA passed.
- [x] **CORE-05-A — actual backend code:** added [SettlementJournalService](src/main/java/com/example/investsmart/settlement/SettlementJournalService.java), [SettlementJournalRepository](src/main/java/com/example/investsmart/settlement/SettlementJournalRepository.java) and [SettlementJournalPage](src/main/java/com/example/investsmart/dto/SettlementJournalPage.java). The service returns only the active user's journal entries, paginates safely and reads coverage/entries in one consistent snapshot without initializing accounts or changing money.
- [x] **CORE-05-A tests:** seven focused tests passed; the affected suite passed 104 executed tests with zero failures/errors. The separate opt-in MySQL test passed concurrent-commit snapshot, restart and dump/restore checks. Real-JPA integration passed; synthetic containers were cleaned. Exact commands and evidence are in the dated CORE-05-A entry below.
- [x] **CORE-05-B1 — source-aware funding evidence:** added [SettlementFundingService](src/main/java/com/example/investsmart/settlement/SettlementFundingService.java), [repository](src/main/java/com/example/investsmart/settlement/SettlementFundingRepository.java) and [DTO](src/main/java/com/example/investsmart/dto/SettlementFundingPage.java). Reserve/spend/release events are checked against owned allocation/source records and return MATCHED, MISMATCH or INCOMPLETE; other actions remain NOT_EVALUATED. No running cash balance or profit is inferred.
- [x] **CORE-05-B1 verification:** 16 focused tests passed; affected regressions passed 113 executed tests/zero failures/errors, plus a separately enabled MySQL snapshot/restart/restore test. Nine new tests include actual financial writers, partial refunds before/after settlement, retry/debt, ownership/corruption and the 1000/1001 evidence boundary. Fresh-schema JPA integration passed. Commands and initial corrected fixture failure are recorded below.
- [x] **Checkpoint rules:** AGENTS.md requires this handoff and WORK_QUEUE.md to be updated after every meaningful change, with truthful status, verification and next action.

### Remaining work

- [~] **CORE-05 overall reporting:** internal journal reading and bounded source-evidence checks are done; complete statements, fees/interest, period reconciliation, public APIs, screens and exports are not done.
- [~] **CORE-05-B:** B1 funding evidence is implemented and tested. [CORE05_REPORTING_SEMANTICS.md](CORE05_REPORTING_SEMANTICS.md) defines its scope and the remaining source/coverage limitations. This is not account-wide financial reconciliation.
- [ ] **Next — CORE-05-B2:** implement verified product fee/interest source classification and further statement/period reconciliation; compare detail with aggregates without double counting. Any newly required writer/schema change needs its concrete impact review first.
- [ ] **CORE-05-C:** implement the approved reporting API, UI and exports after reconciliation is verified.
- [ ] **Later V3 catalogue:** AMO, baskets, user price alerts/general depth, futures, secured option writing, NAV-based funds/SIPs and eligible ETF/bond trading remain pending as scoped in the inventory.
- [~] **InvestSmart Advanced AI Agent:** major planned V3 differentiator; release priority stays nonblocking P2. AI-1 isolated mock foundation is implemented/tested (35 tests). Existing assistant remains disabled/unrouted. Provider/budget undecided; AI-2 needs approval. Portfolio/market/multi-step/scenario/preparation/confirmed-action capabilities are planned, not implemented.

**Prior handoff presentation refresh — [x] complete (historical documentation-only unit):** refreshed the summary and the older AI section shown in the screenshot. Inline Node SHA256/status/local-link checks against target/handoff-presentation-baseline.json PASS: only this handoff and WORK_QUEUE.md changed in that unit. The verifier's dash-literal assertion was corrected for PowerShell stdin encoding; the document itself was unaffected. No application tests were needed for that presentation-only change. Current implementation progress and tests are listed above. All open owner dependencies remain only in DEPLOYMENT_CHECKLIST.md.

## 2026-11-23 — CORE-05-B checkpoint

- [~] B2 initial code unit written: FinanceEventClassifier maps existing BORROW contribution, INTEREST accrual and REPAY paid-interest semantics to separate fields; unknown/invalid amounts are not silently zero. Pure component, not connected to DB/API and not an expense total. Added five focused tests for directions, partial payment, zero/unknown data and precision. NEXT `.\mvnw.cmd -q '-Dtest=FinanceEventClassifierTests,SettlementFundingServiceTests,SettlementJournalServiceTests' test`; results pending. No financial writer or schema modified.

- [~] Owner requested documentation cleanup followed by continued development. Overview added and unused starter guides removed; next safe B2 unit is pure classification of existing BORROW/INTEREST/REPAY finance events, preserving principal vs contribution vs accrued vs paid interest. No schema, writer, API or AI activation. Tests pending implementation. Handoff/queue synchronized before next unit.

- [x] FINAL B1 scope verification: `node target/core05b-verify.cjs` PASS. Five new files (three production Java, one test, one semantics document); seven existing files changed (three tests/fixture, four handoff/planning docs). All 407 other baseline files byte-identical, including financial writers, schemas, public APIs, frontend, authentication/deployment configuration, AI tracker, canonical checklist/manual tasks and prior release evidence. No synthetic MySQL containers remain. No outstanding B1 test failures. B1 is complete; B overall remains partial and NEXT B2. Scope evidence target/core05b-verification.json; release gates remain historical, not recertified.

- [x] B1 complete and locally verified. `.\mvnw.cmd -q '-Dtest=Settlement*Tests,Wallet*Tests,Portfolio*Tests,FreshSchemaTests' test` PASS114total/113executed/1opt-in skip/0fail/error; separate enabled MySQL PASS1/1 retained in target/core05b-mysql-result.xml. Evidence target/core05b-regression.log + core05b-regression-summary.json. Fresh-schema6/6 includes funding service via real JPA and suspended-user denial. No financial writer, schema, endpoint/UI, dependency or deployment change; no current failing tests. NEXT B2, not public exports or historical balance invention. Baseline scope verification follows; release status/AI progress/owner dependencies unchanged.

- [x] Enabled MySQL run PASS: V3_JOURNAL_MYSQL=true scoped to `.\mvnw.cmd -q '-Dtest=SettlementJournalMySqlTests' test` (flag removed in finally); 1 test/0 failures/errors. Journal and funding views both retain the pre-commit snapshot; funding evidence matches after commit and report equality survives restart/dump/restore. Preserved target/core05b-mysql-result.xml before default-suite skip; log target/core05b-mysql.log. NEXT affected `.\mvnw.cmd -q '-Dtest=Settlement*Tests,Wallet*Tests,Portfolio*Tests,FreshSchemaTests' test`; no benchmark or frontend change required.

- [x] Focused rerun PASS: `.\mvnw.cmd -q '-Dtest=SettlementFundingServiceTests,SettlementJournalServiceTests' test` 16/16, zero failures/errors; target/core05b-focused.log. Nine new funding tests include actual writer lifecycle, exact evidence bound and read-only state preservation. Initial fixture issue fixed without relaxing schema constraints.
- [~] NEXT enabled MySQL snapshot/restart/restore run: set V3_JOURNAL_MYSQL=true for `.\mvnw.cmd -q '-Dtest=SettlementJournalMySqlTests' test`, remove flag in finally, preserve result evidence before subsequent suites. No production state or release evidence changed.

- [~] First focused run: `.\mvnw.cmd -q '-Dtest=SettlementFundingServiceTests,SettlementJournalServiceTests' test` had 16 tests/0 assertion failures/1 fixture error. The truncation fixture violated the existing unique allocation-source constraint; corrected it to use distinct owned reusable-credit sources, preserving the constraint. Also checks exact 1000-row MATCHED vs 1001-row INCOMPLETE boundary. NEXT repeat focused command, then opt-in MySQL and affected regressions. Evidence target/core05b-focused.log; no production-code or financial-rule defect inferred from the fixture failure.

- [x] Reviewed handoff/queue/checklist and existing journal, allocation and financial writers; captured target/core05b-baseline.json with inline Node SHA256 command (PASS).
- [x] Defined B1 bounded funding-event evidence checks and remaining B2 fee/interest/account-wide limitations in CORE05_REPORTING_SEMANTICS.md. No historic balance inference or changed accounting policy.
- [~] Verification pending implementation: add owned source-evidence repository/service/DTO and synthetic tests; checkpoint before tests. No runtime changes in this documentation unit. No new owner dependency or release-gate change.
- [~] B1 production code now written: SettlementFundingService/Repository and immutable SettlementFundingPage DTO match bounded owned allocation evidence to RESERVE/SPEND/RELEASE; report MATCHED/MISMATCH/INCOMPLETE/NOT_EVALUATED without inferred cash deltas. Current credit state is labeled current; restricted-origin funding is flagged. No writer/initializer/schema/controller added. Tests pending; NEXT focused synthetic cases and actual-writer lifecycle plus MySQL verification. Other CORE-05-B work remains pending.
- [~] Added nine focused funding-evidence tests, including real SettlementFunds partial spend/refund before/after settlement, duplicate retry and debt-charge children; assertions also compare state before/after read. Extended existing real-JPA and opt-in MySQL tests for funding snapshot/restart/restore. NEXT `.\mvnw.cmd -q '-Dtest=SettlementFundingServiceTests,SettlementJournalServiceTests' test`; verification pending. No money/schema/API behavior modified.

## 2026-11-23 — mandatory handoff checkpoint rule

- [x] Confirmed the existing CORE-05-A completion entry below already records actual code changes, focused/MySQL/regression commands and outcomes, limitations and next task. No completion evidence was missing from that entry.
- [x] Owner instruction persisted in AGENTS.md: update this handoff AND WORK_QUEUE.md after every meaningful code/test/configuration/documentation change or small unit, before the next unit, long verification and turn completion. Apply [x]/[~]/[ ] truthfully, preserve history and explicitly label pending verification. Both documentation updates belong to the same unit.
- [x] Verification PASS: inline Node hash/content checks against target/handoff-rule-baseline.json confirmed exactly AGENTS.md, PROJECT_HANDOFF.md and WORK_QUEUE.md changed, persistent rule/checkpoints present, and all other baseline files unchanged. No failures remain in this documentation unit. Application tests not run because no application/data/configuration/deployment changes occurred.
- [ ] Next development task remains CORE-05-B source-aware reconciliation semantics and impact review. Owner dependencies remain exclusively in DEPLOYMENT_CHECKLIST.md; deployment pause and historical release gates unchanged.

## 2026-11-23 — CORE-05-A backend implementation completed

First V3 application-code unit implemented: SettlementJournalService + SettlementJournalRepository + immutable SettlementJournalPage DTO. Internal active authenticated-user read, bound zero-based pages (default 0/50, maximum 100000/100), stable timestamp/event-key order, raw actions/two-decimal magnitudes, nullable references and initialized-at coverage. REQUIRES_NEW read-only REPEATABLE_READ protects one-page coverage/journal snapshot even under weaker caller transactions. It uses no initialization or financial writer; it does not claim signed cash movements/running balances/P&L. No public route/UI/schema/dependency/deployment change. Next CORE-05-B requires source-aware reconciliation semantics/impact review; public report/export work remains CORE-05-C.

Verification: `.\mvnw.cmd -q '-Dtest=SettlementJournalServiceTests' test` PASS7/7; enabled `$env:V3_JOURNAL_MYSQL='true'; .\mvnw.cmd -q '-Dtest=SettlementJournalServiceTests,SettlementJournalMySqlTests' test` PASS8/8 (flag removed afterward). Actual isolated MySQL test commits between SELECTs, checks index availability, restarts container, dumps/restores synthetic data and compares exact report pages. First harness attempt failed on Java/Windows nested Docker-template quoting, fixed to strict-loopback port discovery and JSON label inspection; confirmed leaked synthetic container removed before passing rerun. Final labeled-container check empty; no retained database or user service accessed.

Affected regression `.\mvnw.cmd -q '-Dtest=Settlement*Tests,Wallet*Tests,Portfolio*Tests,FreshSchemaTests' test` PASS105total/104executed/1opt-in skip/0fail/error; MySQL skip is separately verified above. Fresh-schema6/6 includes real JPA identity, suspended denial and no account initialization. Evidence target/core05a-{focused,mysql,regression}.log and core05a-regression-summary.json. Added tests/fixture and one FreshSchemaTests case without weakening existing checks. Release reports/artifacts were not recertified. AI guide/progress unchanged; M01-M32 and all owner dependencies preserved exclusively in canonical checklist. Deployment remains PAUSED BY OWNER DECISION; historical7PASS/2FAIL/17BLOCKED unchanged. Final baseline scope verification recorded in queue.

## 2026-11-23 — CORE-01 complete; CORE-05-A next

Owner-approved inventory milestone completed in [V3_FEATURE_INVENTORY.md](V3_FEATURE_INVENTORY.md): 10 V2 baseline evidence groups, 6 schema groups, nine approved CORE/DERIV/INVEST parents, optional P2 AI and 20 bounded work units with acceptance criteria/exclusions. Six official Kite/Console/Coin source links opened successfully today. Reviewed existing accounting/opening/history, product events, current routes and test locations; source inspection is not a fresh runtime/device/release acceptance claim.

Key CORE-05 finding: existing /settlement/history lists obligations, while settlement journals, allocations and finance/MIS events provide reusable reporting evidence. Journal magnitudes are not signed cash/P&L deltas; legacy opening captures/current mutable rows cannot establish arbitrary prior running balances. Preserve nullable legacy costs, avoid aggregate/detail double counting and never initialize accounts merely for a read. First next implementation task CORE-05-A is an internal owned bounded read-only journal projection with coverage metadata and focused tests; no API/schema/writer change. See inventory for concrete inputs, DTO contents, pagination, validation and acceptance. Implementation has not started; later reconciliation/API/UI/export work remains separate.

Verification: `node target/core01-verify.cjs` PASS (9 parents/10 baseline groups/6 schema groups/20 units/111 local evidence links/6 verified public links); evidence target/core01-verification.json. Exactly V3_FEATURE_INVENTORY.md created and WORK_QUEUE.md, V3_DEVELOPMENT_PLAN.md and this handoff changed; other baseline files unchanged. No application tests run for documentation/source inspection, retained database untouched. No new owner dependency; none removed. AI scope/progress unchanged, deployment PAUSED BY OWNER DECISION, M01-M32 on hold, historical 7 PASS / 2 FAIL / 17 BLOCKED preserved. No feature, purchase, provider-authentication, credential, infrastructure or release-status change occurred.

## 2026-11-23 — personalized AI learning guide

Owner-approved documentation task completed: [AI_LEARNING_ROADMAP.md](AI_LEARNING_ROADMAP.md) created at repository root with inspected disabled-assistant architecture, 23 eleven-field topic cards (10 P0 / 8 P1 / 5 P2), 22 resource entries/23 URLs opened during today's planning review, standalone synthetic exercises, budget formula and learner-owned progress/change log. All 23 topics start Not Started; only explicit learner confirmation can mark personal learning complete. AI stays optional P2; agent responsibilities/provider/budget remain undecided. No AI feature, paid call or service activation occurred.

AGENTS.md now requires incremental review/teaching during AI changes; V3_DEVELOPMENT_PLAN.md links the guide. Existing content/history preserved. Verification: `node target/ai-learning-verify.cjs` PASS for card fields/counts, resource references, local links, study-hour totals (P0 24-36 / P1 20-30 / P2 12-24), tracker defaults and baseline file preservation. No application tests run for documentation-only changes. Detailed evidence: target/ai-learning-verification.json; local helper/baseline remain in ignored target. No new owner dependencies and none removed. Deployment hold, M01-M32 and historical 7 PASS / 2 FAIL / 17 BLOCKED unchanged. Next development milestone remains CORE-01; first learner topic F01, Google LLM introduction. Maintenance occurs during future work, not a background automation.

## 2026-11-23 — owner transition decision

**PAUSED BY OWNER DECISION — prioritizing V3 development before public launch.** Production remains NO-GO. Latest documented status: **7 PASS / 2 FAIL / 17 BLOCKED** (focused V2: 7 PASS / 2 FAIL / 15 BLOCKED; two P2 expansion gates remain blocked). These historical results are preserved, not freshly recertified.

V3 Development -> V3 Testing -> Production Readiness -> Website Launch -> Android App -> iOS App. See [V3_DEVELOPMENT_PLAN.md](V3_DEVELOPMENT_PLAN.md) for the approved roadmap. Older deployment-first instructions are superseded by this dated decision; historical conclusions remain intact.

Documentation-only transition: existing accounts, holdings, balances, reservations, trades, security/MFA, Upstox, settlement, tests, Docker/hosting configurations, legal pages, KC branding and release artifacts are preserved. No database access, runtime change, credential rotation, purchase, deployment or publication occurred. The old candidate certifies only its original snapshot. CORE-01 inventory is the next specification milestone; new features have not started. Learning is optional P2 and remains disabled. All open owner dependencies remain exclusively in DEPLOYMENT_CHECKLIST.md.

Roadmap approval is evidenced by the owner instruction to implement the approved plan after review and selection of optional P2 learning. No existing deployment/security dependency was completed or removed. Verification results follow after documentation QA.

> **For every agent:** Read this file before changing the project. At the end of each task, update the checklist, current status, decisions, changed areas, verification results, and next steps here. Keep this file concise and factual so the next agent can continue without relying on chat history.

> **User dependencies:** Maintain `DEPLOYMENT_CHECKLIST.md` as the single open-items list for deployment and actions/input needed from the user. Add dependencies immediately; remove completed requests only after verification and record their outcome here. Keep all credentials/recovery codes out of both files. The screenshot-based paper-ticket expansion is now authorized; earlier deferrals of those exact controls are superseded by the approved simulation plan.

## Project at a glance

2026-11-23 transition FINAL: node target/v3-transition-verify.cjs PASS after correcting inserted-text encoding; 32 unique M01-M32 hold labels, unchanged checkbox states in all six original documents, preserved historical non-queue text, local Markdown links valid, and 399 other baseline files byte-identical. Exactly six existing documents changed and V3_DEVELOPMENT_PLAN.md created; target contains local baseline/QA evidence only. No application tests run because no application/configuration/schema changes occurred. Historical release status remains 7 PASS / 2 FAIL / 17 BLOCKED; no gate recertified and no dependencies removed. Remaining release failures/blocks persist under owner hold. NEXT CORE-01 evidence-backed inventory/specification milestone; no features, spending or deployment started.


InvestSmart is an India-focused educational investing application. The project uses Java 21, Spring Boot, Spring Security with JWT, Spring Data JPA, MySQL, and a React/Vite frontend. Market data uses Upstox. The product is educational; it must not present guaranteed returns or personalized financial advice.

Typical backend flow: **controller -> service -> repository**. Keep business logic in services, use DTOs at API boundaries, and use constructor injection. Existing Java code uses explicit constructors/getters/setters rather than Lombok. The frontend uses React function components and hooks, React Router, and the shared Axios client in `frontend/src/api/api.js`.

## Status legend

- `[x]` Complete in code or confirmed by the user (notes identify which).
- `[~]` Partially complete, needs review, or has known remaining work.
- `[ ]` Not started.

## Roadmap checklist

### 2026-11-16 - SEC-03 local investigation refreshed

[x] Fresh bounded redacted current/reachable-history investigation completed:2commits/107blobs;74current/67historical indicators; scratch14distinctJWT/20password fields/2distinct password values. All14JWT expiry claims past at review time; signatures/active service state not verified. One existing private settings file exact-password comparison found no matches; external reuse remains unknown. One configured GitHub remote/local remote-tracking ref detected without fetching or publishing. Scanner redaction tests3/3PASS. Evidence: SEC03_CREDENTIAL_EXPOSURE_REPORT.md and target/sec03-{current-history-review,expiry-reuse-summary}.json. No passwords/tokens/subjects/owner identities returned; no credentials rotated, files/history deleted, database touched or application behavior changed.

[~] SEC-03 remains BLOCKED pending private owner account/reuse/sharing confirmations and actual production secret isolation/recovery evidence; canonical checklist step2 holds precise instructions. Current artifacts were not freshly recertified. Counts remain7PASS/2FAIL/17BLOCKED. User explicitly holds benchmark/hosting until review resolved.

### 2026-11-16 - Workspace header simplified

[x] Latest user request supersedes navbar attribution: removed by KC from shared dashboard/workspace Navbar and restored single-line InvestSmart typography/accessible label. Login/legal/About attribution retained. Navbar.jsx/.css only application changes; npm.cmd run lint/build PASS. No auth/trading/data changes, rendered acceptance not inferred; release status unchanged.

### 2026-11-16 - Chart development import recovery

[x] User Console evidence identifies lightweight-charts 504 Outdated Optimize Dep -> React.lazy chart import rejection. Added startup optimizeDeps.include in frontend/vite.config.js and isolated legal SSR test cache (src/api/legal.test.mjs) from running dev cache. Stopped only confirmed project Vite5173 plus task5175; restarted5173 via npm.cmd run dev -- --force. After54/54 frontend tests, compiled chart component and fresh optimized dependency both HTTP200 (dependency v=8f1290bf,2089499bytes). npm.cmd run lint/build PASS. No backend/auth/data changes. This verifies development module recovery, not rendered chart/device acceptance. Browser tab must reload to retry rejected lazy import. Requested sanitized Console evidence received; dependency removed only after this record. Release counts unchanged7/2/17; old archive certifies own snapshot.

### 2026-11-16 - Legal pages and creator refinement

[x] Screenshot refinement: navbar by KC right-aligned beneath InvestSmart (Navbar.css only). npm.cmd run build PASS; no behavior changes, visual acceptance not inferred.

[x] Latest creator request supersedes single-auth-only placement: plain by KC now sits directly below visible InvestSmart brand in Navbar, authentication identity and legal/About page header. Auth slogan follows the signature; no trademark or logo change. Navbar.jsx/.css, AuthScreen.jsx, LegalPages.jsx/.css updated. npm.cmd run lint and npm.cmd run build PASS. No auth/backend changes or rendered acceptance claim; legal notice remains Account-only.

[x] Placement refinement: screenshot's repeated simulation notice/legal link row moved from shared Layout.jsx to a dedicated Legal information panel in Account.jsx only. Login acknowledgment and public legal-page navigation remain accessible. npm.cmd run lint and npm.cmd run build passed; rendered acceptance still pending. No authentication/backend changes; counts unchanged.

[x] Frontend draft Terms/Privacy/Paper-Trading/Market Data and About routes added publicly; About identifies Krishna Chaitanya. User-approved frontend-only acknowledgment gates login/register and passkey unlock without changing factor/recovery APIs or storing consent. User refinement removes trademark symbols, keeps one plain by KC signature below auth InvestSmart identity, shortens acknowledgment and collapses duplicate legal links. Files: App.jsx, Layout.jsx, AuthScreen.jsx, components/LegalLinks.jsx, pages/LegalPages.jsx/.css, legal/content.js, api/legal.test.mjs. No backend/schema/deployment/private configuration change.

[~] Legal review/contact/provider permissions remain canonical checklist dependencies. 54 frontend tests passed; lint/build verification recorded in queue. Public routes render without auth context in SSR tests; this is not visual/device acceptance. Prior browser attempt stopped at unavailable host/current-URL safety barrier, not bypassed. Current frontend differs from dzYbes; regenerate/verify candidate before release. Counts remain 7PASS/2FAIL/17BLOCKED; previous backend evidence retains its snapshot scope.

### 2026-11-16 - Portable beginner manual guide completed

[x] User-requested WHAT_TO_DO_MANUALLY.txt created at project root as a dated portable expansion of canonical DEPLOYMENT_CHECKLIST.md, with32unverified manual groups/201checkboxes, conditional routes, beginner service UI steps, safe commands/config maps, approximate verified prices, per-task non-secret confirmations and separate restricted-production/public-launch approvals. All2FAIL+17BLOCKED gates mapped;2deferredP2 explicitly excluded from V2 launch. No manual action marked completed.

[x] Safe local preparation completed first: local frontend dependency adoption repaired/verified as recorded below,40tooling tests passed today,51local frontend tests/lint/build/tree passed,9bundle files byte-identical, source and dzYbes archive hash unchanged. Fresh npm audit0 and Maven OSV143/0 on2026-11-16; redacted reachable-history review unchanged. Guide QA found no missing gate, known-sensitive match or credential indicator (target/manual-guide-qa.json). Prior backend332/runtime evidence remains for the unchanged code; no unnecessary full rerun or blocked35min attempt.

[~] Guide confirms external facts that affect purchasing/configuration: DO blocks25/465/587; Brevo supports2525 with TLS but actual allowance/receipt needs operator verification. Upstox1-year read-only Analytics Token is available; permission/endpoints/staticIP/one-token policy must be accepted, not assumed. Public-use/licensing clearance precedes launch spending. Source links/prices date checked in guide. Gates remain7PASS/2FAIL/17BLOCKED; no purchase, remote publication, deployment or credential change.

### 2026-11-16 - Local dependency adoption verified before manual guide

[x] No5173listener or project node_modules process was observed. Root npm ls exited1; npm ci safely aligned frontend to the reviewed lock without stopping any user server or using force. Final npm ls/lint/51tests/build passed, npm ci audit0. All9 dist files byte-identical to validated dzYbes snapshot; code/config source hashes unchanged. No dev server was started; next normal startup uses the installed dependencies. Evidence target/manual-guide-local-{ci,tree,lint,tests,build}.log and manual-guide-local-adoption.json. Local dependency-adoption request can be removed from checklist. Credentials, accounts and retained data untouched.

### 2026-11-15 - Production template and independent-runner preparation

[x] Annotated production.env.example for hosting/SMTP/Upstox/staging, with all credentials/origins blank and explicit Compose DB URL. Optional --compose preflight requires root secret and pairwise distinct DB/root/JWT/encryption values, with no value diagnostics; standalone mode preserved. Shipped header-only settlement CSV + non-activating review worksheet and pinned SMTP server identity true (already Angus default). No dates/credentials/permission assumptions invented.

[x] Tooling40/40; targeted calendar/mail/template tests26/26; fresh full backend332total/317executed/15opt-in skips/0fail/error, frontend51/audits0/lint/build, Maven OSV143/0 passed. Synthetic merged Compose/preflight passed without services. Fresh packaged MySQL6/6+schema/recovery/HTTPS/CSRF/headers/413/staging passed (smoke-3ztP0Z). Candidate dzYbes independently56payload checksums/17migrations/portable checks passed; exact501file known-value matches0. Evidence target/templates-final-build.log, templates-compose-validation.json, templates-independent-verification.json, templates-artifact-secret-review.json.

[~] Manual-only Linux CI capacity workflow prepared/static-parsed; not published/dispatched/executed. Current source remains uncommitted with protected scratch credentials, so no upload/push; Windows policy remains Restricted. No repeated long test against unchanged dependency. Source/template/human/host/provider/calendar/credential acceptance gates remain7PASS/2FAIL/17BLOCKED. Manual steps only checklist. No deployment/credential or production-data changes.

### 2026-11-15 - Release follow-up: actionable safeguards fixed, production still blocked

[x] Fixed omitted/mixed prod profiles in preflight/runtime; HTTPS edge now supplies HSTS/nosniff/no-referrer and16MB request-body ceiling. Actual packaged checks require413 and headers. Test-only continuity guard aborts20s wall gaps/2s scheduler lag and retains partial failures; analyzer rejects missing completion, phase/count/span or telemetry evidence and leaves interrupted memory assessment inconclusive. No financial accounting/schema or frontend application code changed.

[x] Fresh required-container build passed330backend/0fail/0error/15opt-in skips, Maven OSV143/0, isolated frontend51/full+productionnpm0/lint/build, tooling36, MySQL6/6+parity/restore/restart/HTTPS/CSRF/headers/413/staging (smoke-neEV1e). Final source/proxy hashes matched. Candidate nUhx39 independently SHA256/54payload checksums/17migrations/portable inspection passed;499exact payload/JAR/log files had0known-sensitive matches. Evidence target/followup-final-build.log, followup-independent-verification.json and followup-artifact-secret-review.json. Prior interrupted follow-up runtime was not used to certify final changed proxy files.

[~] Read-only exposure review covered2locally reachable commits/107blobs:67historical scratch indicators,74current indicators including3test fixtures;14distinct current JWT-shaped strings have past expiration claims, signatures not verified. Password reuse/remote or unreachable history and host secrets need private review. No credentials were exposed/deleted/rotated and no history rewritten. Restricted script policy blocks native power helper runtime; syntax/native declarations compiled only. No repeated35min test or policy bypass.

[~] Initial/final gates remain7PASS/2FAIL/17BLOCKED (two P2 deferred). Real capacity/leak, host/provider/calendar/credential/device acceptance and launch decision remain unmet. Detailed root causes/results in RELEASE_READINESS_REPORT.md; exact manual steps only DEPLOYMENT_CHECKLIST.md. No production deployment or data change.

### 2026-11-13 - Pre-deployment checks: local runtime passed, capacity interrupted

[x] Fresh backend327/0fail/0error/15opt-in skips; Maven OSV143/0; isolated frontend51/audit0/lint/build; tooling29passed. Added test-only JVM/GC/Hikari/MySQL/status/minute time series, guarded synthetic-project Docker observer, bounded draining, cooldown and metric-analysis tests. No production API/schema changes. Normal Docker Desktop startup restored the absent Linux engine; no reset.

[x] Monitored short2700requests passed with0errors/429/timeouts/drops, readp95124ms/write496ms and financial reconciliation. Separate packaged KbU1vf passed MySQL6/6, settlement parity, dump/restore, restart, local trusted HTTPS/CSRF/SPA and staging restriction. Full attempt hkZvM9 failed continuous capacity acceptance: standby caused1396s metrics gap,3917 dropped work items,26timeouts and2other exceptions; final reconciliation/result unavailable. Confirmed synthetic test fork stopped and isolated project cleaned; no user data or user server process changed.

[~] Full-duration capacity, leak assessment, production host/device/secret clearance and launch approval remain unmet. Built-artifact known-value/exclusion scan passed; tracked scratch credentials/history still need private review. Required-container candidate0Uoq5n passed; independent archive SHA256/54payload checksums/17migration files/portable inspection passed (target/release-independent-verification.json). Exact payload/JAR and selected logs499files matched no known sensitive values. productionLaunchApproved=false. Report RELEASE_READINESS_REPORT.md records every gate and evidence. All user dependencies remain only in deployment checklist. No deployment occurred.

### 2026-11-13 - Reviewed scoped minimatch fix: full npm audit clean

[x] User explicitly selected an isolated scoped-override evaluation. All four moderate npm package findings traced to GHSA-g3hv-75wg-m249 in minimatch, a development-only lint dependency. Production-only audit was already0. The reviewed fix pins minimatch11.0.8 in the ESLint subtree, covering ESLint10.14.0 and its config-array0.23.5 consumer without a global override or downgrade. This exceeds upstream declared10.x ranges and is a documented compatibility exception, not an audit waiver; see deploy/LINT_SECURITY_OVERRIDE.md for scope, evidence and removal criteria.

[x] Baseline/candidate comparison retained identical discovery and full ESLint diagnostics for97 project files plus5 fixtures. Required unused-variable/React Hooks/React Refresh rules remained active. Nested/brace/dot globs, dist/target ignore behavior and native Windows/slash paths matched. Clean install, ci and engine-strict ci passed; npm ls --all returned0 with no problems after reinstall. Lint,51 frontend tests and build passed. All9 production output files were byte-identical to baseline. Final full and production-only npm audits both0. Evidence target/minimatch-compatibility.json, minimatch-bundle-comparison.json, minimatch-audit-final-*.json, minimatch-final-*.log and minimatch-engine-strict-ci.log.

Earlier overlapping-rule candidate layouts were rejected because npm override contexts conflicted; no install error was waived. Source package.json/lock were adopted only after every gate and a byte-check against baseline to preserve unrelated edits. Live node_modules, servers, account data and credentials were untouched. New fixture comparison helper and its tests are retained; deployment tooling25/25 passed. DEPENDENCY_SECURITY_REPORT.md updated and scoped-review document included in future portable packages. Backend/runtime evidence is unchanged because this is dev-tooling-only and production assets are identical.

[~] No deployment, archive generation or35min test was started in this focused task. Dependency findings are resolved for the reviewed clean-install snapshot; remaining release/capacity/device/host gates stay open. Local installation adoption remains tracked exclusively in DEPLOYMENT_CHECKLIST.md.

### 2026-11-13 - Dependency remediation and restored build connectivity

[x] npm registry/advisory access and actual Docker Hub downloads verified: caddy:2-alpine, eclipse-temurin:21-jre and mysql:8.4 pulled successfully (target/security-docker-{pull,java-pull,mysql-pull}.log). This completes the earlier network-restoration request; no Docker reset or security-setting change was needed.

[x] Compatible frontend updates removed all6 high findings; final npm audit has4 moderate development-only ESLint-chain findings and production-only audit has0. Isolated install/clean ci/lint/51 tests/build passed. Spring Boot patched4.1.0→4.1.2 and Jackson pins removed in favor of its managed BOM. Keyless OSV scan of143 resolved Maven dependencies (including test/transitive scope) went from33 package/advisory matches to0. Backend verify passed327 total/0fail/0error/15opt-in skips. Tooling23/23 passed. Fresh resolved-inventory/OSV checks are now release gates; malformed/unavailable data cannot pass.

[~] NVD-based Dependency-Check could not initialize advisory data; it is incomplete, while OSV coverage completed. Four moderate ESLint/minimatch findings remain without a supported in-range fix; no forced minimatch11 override or EOL ESLint9 downgrade. Patched runtime/MySQL integration passed as recorded below; full35min load remains gated, per the user's condition. See DEPENDENCY_SECURITY_REPORT.md for before/after versions, coverage and exact evidence. Existing dev processes/node_modules/data and credentials preserved; no public deployment or approved archive.

Final patched-runtime result: MySQL6/6, settlement migration parity, dump/restore, restart, packaged HTTPS/CSRF and staging direct-peer/forged-header restrictions passed. Evidence target/security-runtime-check.log, target/release-checks/smoke-vs46Uv/5.log and result.json. Temporary smoke containers cleaned. Final deployment/security tooling23/23 passed (target/security-tooling-complete.log). DEPENDENCY_SECURITY_REPORT.md is included in future portable packages. The full35min test was deliberately NOT started because final full npm audit still has4moderate dev-tool findings; production-only audit0 and Maven OSV143/0 do not waive the all-severity release gate. Next obtain a supported compatible lint-chain remediation (or separately reviewed toolchain change), rerun security gates and only then full load/candidate verification. No production credentials or retained account data changed.

### 2026-11-13 - Sell/Short intent and deployment capacity preparation

[x] Added DEPLOYMENT_REQUIREMENTS.md with trading/security/infrastructure/capacity/scaling/operations/data/release/device/governance requirements and linked its gates into the existing checklist. All open user dependencies remain only in that checklist. Optional compose.capacity.yaml sets bounded CPU/memory, HTTP threads/queue and Hikari connections for a trial single-worker host; merged base/staging/capacity Compose quiet validation passed with synthetic configuration. No real host was configured and these defaults do not establish VPS capacity.

[x] Tickets distinguish Sell holdings, Sell/Short Intraday, Buy to close short and Sell to close long; explain owned remaining quantity and pending reservations, block excess position quantity in preview/submission, and lock listing selection for owned exits. Position actions say full square-off. Delivery ownership checks were preserved; short selling without Delivery holdings uses existing MIS collateral/accounting. Added backend regression for zero-holding short entry, partial/final closure and excess-exit rejection without reversal. Blue Buy/red Sell styling and existing product restrictions remain.

Verification: IntradayTradingTests + PaperTradingTests passed 43/43; isolated frontend 51/51 tests, lint/build passed (target/sell-short-backend.log, target/short-frontend-tests.log, target/short-final-{lint,build}.log). Final test compilation passed (target/short-final-compile.log); tooling 21/21 passed (target/short-tooling-final.log). No new production Java financial behavior or schema migration was needed. Rendered/device acceptance was not performed for this change.

[x] Added opt-in test-only HttpCapacityTests with random-loopback real HTTP, synthetic guarded MySQL, 100 persisted sessions/CSRF, deterministic price/session mocks and mocked mail. The packaged synthetic backend is stopped during load to prevent competing workers. Stable per-step request IDs support safe retries. Workload covers previews, pending short/cancel, market short, partial/final owned exits and activity/history/summary reads. Cold warmup metrics are separate; four orders per 80 requests respect the unchanged 30/user/15-minute limit. Aggregate reports contain no tokens/accounts.

First short attempt exposed cold/synchronized-load latency and failed performance while financial reconciliation passed. Revised 100-session short run passed 600 requests at30/s for20s plus900 at60/s for15s: overall read p95 66.6ms, write254.6ms, zero errors/429/busy drops and financial reconciliation true. Evidence target/http-capacity-smoke-passed.json and target/release-checks/smoke-texvZh/http-capacity-result.json. That run also passed MySQL6/6, settlement schema parity, restore/restart, HTTPS/CSRF and staging restrictions. It is not full-duration or VPS acceptance.

[~] Full1800s+300s run was attempted but stopped BEFORE workload when Docker could not resolve auth.docker.io (target/short-capacity-full.log, smoke-1uie3B/2.log). No full capacity result or new validated archive exists. Fresh online audit returned actual6high/4moderate findings; compatible lockfile update still failed and no force/major downgrade was used. Containers cleaned; operator backend25472/Vite22932 remained listening. Next restore build connectivity, rerun full --capacity, resolve advisories and create/independently verify a new candidate. All remaining host/provider/device/launch gates stay in the checklist; no public deployment occurred.

### 2026-11-13 - Focused V2 settlement/staging and dependency gate checkpoint

[x] Focused V2 scope approved: complete settlement/release-critical work; defer CORE/DERIV/INVEST catalogue to V3. Added Portfolio settlement funds/history and settled/T+1 holding-unit presentation. Owner Operations includes worker health and strict reviewed-calendar activation with recent authentication, owner checks, CSV checksum validation, mutex and transactional calendar/Admin audit. Monitoring outages cannot suppress guarded settlement processing. Existing schema/migrations are reused; no retained account database was changed.

[x] Prepared private single-VPS staging overlay, direct-peer IP allowlist, secret-safe preflight, device matrix and runbook in deploy/STAGING.md. Portable release inputs include staging files. Frontend release installs now run in an isolated allowlisted source snapshot to preserve live development dependencies. Added mandatory online npm audit gate: findings or transport failures prevent archive creation.

Verification so far: targeted settlement/API tests 83/83; earlier full Maven verify 325 total, zero failures/errors, 14 opt-in skips. Current isolated offline frontend install/lint/build and 50/50 tests passed (target/v2-isolated-{install,lint,tests,build}.log); deployment tooling 21/21 passed (target/v2-tooling-gate-tests.log). Offline install is not vulnerability acceptance. New isolated MySQL concurrency/migration parity/restore/restart/HTTPS/staging restriction checks are being verified separately; no new validated archive or public deployment is claimed.

[~] Dependency remediation remains incomplete. Earlier audit reported 6 high/4 moderate findings including Axios; compatible update attempts failed on missing Vite registry metadata, direct lookup ETIMEDOUT and unavailable advisory bulk service. No forced peers, automatic major downgrade or audit waiver was applied. Browser host was unavailable before navigation for the new settlement screens, so rendered/device acceptance is not inferred. Exact outstanding external actions remain exclusively in DEPLOYMENT_CHECKLIST.md.

Final isolated financial verification passed: actual MySQL 8.4 suite 6/6, including competing withdrawals and duplicate catch-up over reviewed synthetic closed days. Forward settlement migrations matched fresh-baseline columns. Separate T+1 credits, partial lots/allocations, delivery dependencies and journals survived dump/restore and restart. Trusted HTTPS/SPA/cookie/CSRF checks and staging direct-peer allow/deny plus forged-forwarded-header rejection passed. Evidence: target/v2-container-check.log, target/release-checks/smoke-ZKvvNJ/5.log and result.json. All temporary smoke containers cleaned; operator backend PID25472 and Vite PID22932 retained. No new release archive was created while dependency audit remains unresolved; prior archives retain only their earlier snapshot evidence. Independent verification of a new archive remains unfinished because no eligible archive exists.

### 2026-11-13 - Chart ranges and layout polish

[x] Added 5Y and All on normal/full charts, retaining the exact listing and range across navigation. Full chart is at the toolbar's right; Back to normal is at the full-page header's right. Centered the vertical chart/Watchlist divider grip, unified panel surfaces, retained aligned blue Buy/red Sell/Watchlist actions, and fixed narrow header shrinking. Short tablet viewports scroll the normal chart column to reach its footer; full mode keeps its viewport layout.

[x] All means available authorized provider history from January 2000 onward, with listing-dependent coverage disclosed. Daily provider requests use sequential windows no longer than ten years, sorted timestamp deduplication and no partial result on window failure. Completed long-range snapshots use a bounded 60-second cache, including empty/new-listing results. Shorter daily refreshes preserve older cached rows. Demo long history fails unavailable rather than inventing candles. No financial or database schema changes.

Verification: mvnw.cmd -B -Dtest=UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests,MarketDataServiceHeatmapTests test passed 32/32, zero failures/errors/skips (target/chart-ranges-backend-v2.log). Frontend node --test src/api/*.test.mjs src/auth/*.test.mjs passed 50/50 (target/chart-ranges-tests-v2.log); final npm.cmd run lint and npm.cmd run build passed after visual corrections (target/chart-ranges-lint-final.log and target/chart-ranges-build-final.log).

Native Chrome Guest review used the actual terminal component with an ignored, explicitly labeled synthetic fixture: desktop normal dark/full light and dark; 768px normal/full light and dark; 400px normal light/dark and full light; 320px normal/full light and dark. Observed All selection, return navigation retaining All, right-aligned controls, centered desktop divider and tablet footer access after correction. This certifies scoped rendered layout only: the 120 synthetic candles were not real 5Y/All provider history. No authentication, account orders, physical-device verification or live provider acceptance occurred. Temporary Guest preview closed. No backend/frontend servers started or restarted; backend remains under the user's IntelliJ workflow. No new release archive generated; older archives cover only their snapshots. Remaining release/dependency gates are in DEPLOYMENT_CHECKLIST.md; next roadmap task is T1-04.

### 2026-11-12 - Dedicated full-chart page replaces manual sizing

[x] User superseded manual chart resizing. Added protected /market/chart/:symbol/full route reusing the terminal/chart/ticket components. Workspace now has one Full chart button; Smaller/Larger/Reset/Expand and bottom drag handle plus unused sizing helper/tests are removed. Workspace retains its sidebar-width divider and viewport-based chart height; old saved heights are ignored. Full page hides the sidebar, compacts instrument/header details and fits chart canvas to remaining viewport height. Buy/Sell/Watchlist remain on both pages. Back to workspace preserves exact instrument key and range. Range lives in the URL, so direct links and browser navigation stay consistent. No backend/API/database changes.

Verification: npm.cmd run lint and npm.cmd run build passed; node --test src/api/*.test.mjs src/auth/*.test.mjs passed 49/49. Navigation tests cover encoded symbols, exact listing keys, full/workspace paths and valid/invalid periods. Logs target/full-chart-lint.log, target/full-chart-build.log and target/full-chart-tests.log. Rebuilt after the final CSS correction.

Native visual review succeeded after one app-list timeout/retry. Observed workspace -> full-chart navigation on actual RELIANCE, full desktop dark view, 320px dark, 400px dark/light and 768px light layouts. At 400px found instrument/price overlap; separated the price row and re-inspected the correction. Opened Buy ticket at 400px and Sell ticket at 768px, then closed without order submission. Returned to workspace and confirmed RELIANCE instrument key plus 1D range in URL; closed DevTools. Actual quote/candle polling continued. These checks cover observed rendered layouts and ticket opening, not physical-device authentication or every range/trade lifecycle. Full protected-route wiring is shared with the existing auth guard; no authentication prompts or safety barriers bypassed.

This replaces the earlier manual-resize design. Prior backend/MySQL telemetry-fix evidence remains applicable to its backend snapshot; release archives still require regeneration to include latest frontend. All open deployment dependencies remain exclusively in DEPLOYMENT_CHECKLIST.md.


- 2026-11-12: Port conflict resolved: stopped only the verified background InvestSmart process PID 34464 and confirmed port 8080 free. Backend intentionally left stopped for IntelliJ. This supersedes the earlier running-PID note; no application code or database changed.

### 2026-11-12 - Resizable chart and diagnosed Buy/Sell preview repair

[x] Chart canvas height is adjustable 280..1200px, defaults 540px desktop/360px mobile, and persists locally. Larger/Smaller change 80px; the bottom drag separator supports pointer capture and 40px keyboard adjustments, Home/End, plus Reset. Expand hides the sidebar; Restore retains its previous width. Existing width divider and chart ResizeObserver remain. Buy, Sell and compact Watchlist/Saved share one nonwrapping row, with blue Buy/red Sell styling.

[x] Diagnosed the actual MySQL failure mechanism: paper preview is read-only, but provider success tracking attempted a health-table write on that connection. Both canonical/stored RELIANCE quote probes succeeded; the direct read-only telemetry probe reproduced SQL state S1009. AdminHealthStore write methods now use independent writable REQUIRES_NEW transactions. Provider telemetry exceptions are sanitized and cannot discard successful quote responses or replace genuine provider failures. No pricing/ownership/funds/idempotency constraints were weakened.

Verification: mvnw.cmd -B verify passed 313 tests, zero failures/errors, 13 opt-in skips; frontend npm.cmd run lint/build and 49 API/auth tests passed. node scripts/check-v2-containers.mjs passed isolated MySQL 8.4 tests 5/5, including read-only telemetry/preview plus paper Buy and owned-quantity Sell; existing MIS short/partial-cover tests also passed. Restore/restart/packaged HTTPS/CSRF checks passed. Evidence: target/telemetry-fix-backend.log, target/resize-lint.log, target/resize-build.log, target/resize-tests.log, target/telemetry-fix-mysql-v2.log and target/release-checks/smoke-1oYTBs/result.json. First MySQL attempt failed only because the synthetic service name exceeded its column length; shortened the fixture and reran successfully.

Live confirmation: patched provider plus transaction proxy succeeded for actual RELIANCE inside a read-only MySQL transaction (patchedReadOnlyQuote=true, target/quote-probe-fixed-private.log). Probes used private configuration without printing credentials and did not place account trades. Reloaded only the verified local project backend using its original Java/classpath/local profile/private run environment, removing the IDE console agent; new PID 34464 started successfully. No database schema, account data, owner promotion or public deployment changed. Telemetry writes are intentionally persisted independently.

[~] Latest chart/ticket rendered/device acceptance remains separate: the prior native browser URL safety rejection was not bypassed. Live quote/transaction proof and synthetic MySQL Buy/Sell do not certify the user's browser order interaction. Existing archive xEfwUg does not include this source; the current container-validated staging snapshot is not a newly approved release archive. Open dependencies remain exclusively in DEPLOYMENT_CHECKLIST.md.


### 2026-11-12 - Buy/Sell ticket correction and dynamic chart implementation

[x] Implemented visible-tab, non-overlapping automatic quote refresh (15s), intraday candle refresh (30s) and longer-history refresh (60s), with abort/timeouts, visibility resume, Retry-After/backoff and manual refresh that respects cooldowns. Last successful data is retained on failure, with separate received timestamps and stale/error messages. Candle/volume updates retain the chart instance and preserve the visible logical range; a latest-bar view advances without resetting zoom. Actual intraday timestamps and timestamp deduplication replace artificial dates. The quote marker is separate from provider OHLC/volume; no candles are fabricated from quotes.

[x] Buy remains blue and Sell red; controls stay aligned behind the modal. New tickets focus the heading and reset body scroll; background scrolling is locked while open. Optional GTT exits and lengthy policies collapse; mandatory Cover protection remains visible. Fixed two obsolete Cover checks that used execution style instead of product, and the title follows the selected listing. Existing products, fresh-preview gating and submission/idempotency handling remain.

[x] Provider quote HTTP access failures and throttling now produce sanitized 503 messages and Retry-After headers; existing paper/MIS boundaries preserve those classified errors and preview retry scheduling honors provider cooldowns. The long-history database cache is no longer accepted indefinitely based only on date coverage: a bounded in-memory 60s freshness observation and per-listing striped locks trigger periodic provider revalidation. Provider endpoint/response identity conventions were checked against https://upstox.com/developer/api-documentation/get-full-market-quote-v3/; no account entitlement claim follows.

Verification: npm.cmd run lint and npm.cmd run build passed; node --test src/api/*.test.mjs src/auth/*.test.mjs passed 47/47. Maven command: mvnw.cmd -B -Dtest=UpstoxMarketDataProviderTests,MarketDataServiceHistoryCacheTests,PaperTradingTests,IntradayTradingTests test passed 67/67, zero failures/errors/skips. Logs: target/dynamic-chart-lint.log, target/dynamic-chart-build.log, target/dynamic-chart-frontend-tests.log and target/dynamic-chart-backend-tests.log. New tests cover refresh overlap/disposal, old-instrument isolation, visibility resume, Retry-After, range preservation, provider access/throttling classification and daily-cache expiry.

[~] Latest chart/ticket rendered acceptance is pending. Computer Use initialization/window selection worked, but navigation to the affected chart was rejected because the current Windows browser URL could not be determined confidently. No further app input or alternative browser route was attempted. Existing earlier visual acceptance does not certify this change. IntelliJ debugger router is absent; local unauthenticated quote probes returned 401. The exact live provider failure shown in the screenshot remains unproven, and no provider credentials, permissions or fresh-price guards were changed. A new backend run is needed to load compiled backend changes into a previously running server; no active user backend process was restarted. The xEfwUg archive predates these changes. Open external dependencies remain exclusively in DEPLOYMENT_CHECKLIST.md.


### 2026-11-12 - Screenshot Paper Activity and Phone Codes polish

[x] Applied the approved clean-card design to both supplied screenshots. Paper activity has five responsive summary cards, separate titled position/ticket/fill sections, explicit empty states, readable MIS policy text, status badges and wrapping blue Buy/red Sell actions. Populated tables retain headings, keyboard-focusable horizontal scroll regions and long-name wrapping. Compact Portfolio presentation remains supported. Activity CSS is isolated in its own stylesheet instead of the ticket stylesheet.

[x] Phone Codes has a centered branded card, separated header/action/help areas, full-width primary action, countdown panel and recovery/loading/error styling with narrow/safe-area handling. Existing API/polling, money, passkey ceremonies, code expiry and recovery behavior were preserved. No Java or database changes were needed.

Verification: frontend npm.cmd run lint and npm.cmd run build passed; node --test src/api/*.test.mjs src/auth/*.test.mjs passed 40/40. Logs: target/screenshot-css-lint.log, target/screenshot-css-build.log and target/screenshot-css-tests.log. No new implementation-mirroring CSS tests were added.

Native Computer Use worked on this attempt. Directly inspected real Orders empty activity at desktop, 400px and 320px; real locked Phone Codes at desktop, 768px, 400px and 320px. A clearly labeled ignored synthetic presentation fixture in frontend/target/css-review displayed populated financial tables on desktop/768px/320px, including unavailable valuation, long names, closure retry text, disabled actions and Buy/Sell colors. Horizontal table scrolling at 320px was observed. Synthetic six-digit countdown and recovery-code layouts were inspected at 320px. Keyboard focus outlines on the real phone brand link and primary action were observed. Restored the actual locked /phone page and closed DevTools. These observations certify only those rendered states, not physical devices, authentication ceremonies, every error/pairing state or protected Admin. No authentication prompts were opened or bypassed.

The validated xEfwUg archive predates this polish and does not certify the current frontend. Regenerate and independently validate a release candidate after remaining approved work. All open external dependencies remain in DEPLOYMENT_CHECKLIST.md.


### 2026-11-12 - Equity Intraday/MIS implemented and packaged

[x] Implemented the approved MIS checkpoint without restarting the completed preview-recovery work. Equity long and short positions/events are separate from delivery holdings. The shared paper preview, submit, process, cancel, replace, account and owned-position close paths use the shared user lock and idempotent fills. Additive managed migration `20261112_intraday.sql` matches fresh/runtime schemas; no existing local or production account database was migrated.

[x] Disclosed defaults: 2x simulated buying power using settled-cash collateral plus explicit fees, no overnight interest and no spendable short-sale turnover. Partial exits release proportional collateral (final exit releases the remainder); realized/unrealized P&L, restricted T+1 profits and uncovered-loss debt use shared accounting. New entries stop at 15:10 IST. Bounded jobs persist closure requests and retry with fresh prices/open sessions; unavailable prices never fabricate fills or convert positions to delivery.

[x] Product selection (Delivery, Intraday, MTF, Cover) is separate from execution style (Quick, Regular, Iceberg). MIS supports Quick Market and Regular Market/Limit/SL/SL-M with DAY/IOC. MIS GTT, attached GTT exits and Iceberg remain explicitly unavailable; Delivery Iceberg remains supported. MTF/Cover remain Regular-only. Buy remains blue and Sell red. Orders and Portfolio show intraday direction, collateral, P&L, partial-close tickets and retryable full-close status.

Verification: `node scripts/build-v2-release.mjs --require-containers` passed for frozen source. Maven verify: 308 tests, zero failures/errors, 12 opt-in skips; includes 21 MIS lifecycle/API/accounting tests and the existing 21 paper-engine tests. Frontend lint/build and 40 API/auth tests passed; release tooling 17/17 passed. Isolated MySQL 8.4 tests passed 4/4, including a partial short close; dump/restore and database/application restart preserved a partially closed short plus events. Packaged HTTPS/SPA/CSRF checks passed. Evidence: `target/intraday-required-release-final.log`, `target/release-checks/smoke-2XepeR/result.json`.

Candidate: `target/releases/InvestSmart-v2-xEfwUg.tar.gz`, SHA256 `17f25b663ae6a271ff85b768599e4eb06f2b1d4a8e01c3bcf4e2abde7782e341`. Independent extraction verified the archive checksum, all 45 payload checksums, portable artifact inspection, 17-entry offline migration catalog, packaged MIS class/migration and latest product help. Evidence: `target/release-checks/intraday-independent-verification.json`. Local Vite restarted successfully after packaging. This archive certifies its frozen inputs only; subsequent checkpoint/document updates are outside that snapshot.

Rendered desktop/mobile, physical-device and protected Admin acceptance are not certified by these tests. Native visual host was unavailable on the last attempt; no browser safety or authentication barrier was bypassed. Production launch remains unapproved. Broader T1-04 funds/history/holdings/Admin presentation and the approved feature catalogue remain unfinished; their implementation checkpoint is in WORK_QUEUE.md and all external dependencies remain exclusively in DEPLOYMENT_CHECKLIST.md.


### 2026-11-11 - Market chart and buy/sell visual polish

Screenshot follow-up: the live local Vite CSS endpoint returned 200 with current source styles and without the screenshot's old solid-blue-header rule. Refined the ticket to a 680px desktop dialog/mobile sheet with an independently scrolling body; header and footer no longer depend on sticky positioning inside the long form. Exchange labels/prices now use compact horizontal rows with long-symbol wrapping, and form spacing is tighter. Buy remains blue; Sell uses red accents and a separate deep-red submit background in both themes so dark-mode text accents do not make the action pale pink. Presentation markup only; order payloads/validation/calculations are unchanged. Frontend lint, build and all 36 API/auth tests passed again. Rendered acceptance remains pending until actual browser inspection.

The screenshot-follow-up rendered review attempt again returned native pipe unavailable (Windows error 2) during app listing. No browser window was inspected or safety/authentication barrier bypassed. Local HTTP/CSS checks establish served source only, not rendered acceptance.

Implemented the selected clean Kite-inspired styling as the user's current priority. Consolidated the shared dialog shell and paper-ticket CSS: neutral surfaces, blue Buy/red Sell accents, consistent labels/inputs/tabs, clearer estimates/advanced sections, sticky header/actions, and viewport/safe-area-aware mobile layout. Tickets now initialize their theme from the active chart; order payloads, validation and financial behavior are unchanged. Consolidated chart mobile breakpoints, removed conflicting workspace column overrides so the existing resizer remains authoritative, aligned instrument/price/actions and standardized timeframe controls. Existing light/dark chart rendering is retained.

Verification: frontend ESLint and Vite production build passed; all 36 API/auth Node tests passed. Initial lint found an existing ignored generated preview in frontend/target; ESLint now excludes that build-output directory alongside dist. No new implementation-mirroring CSS tests were added. Rendered desktop/mobile and real keyboard/device acceptance remain pending until actual inspection; automated checks do not establish visual acceptance. Broader T1-04 funds/holdings/valuation and deployment gates remain open; the previous archive does not certify these UI changes.

Rendered review attempt: the current computer-use skill was read and native host initialization/listing attempted. It returned `Computer Use native pipe is unavailable` (Windows error 2: pipe not found), before any browser window could be inspected. No app navigation, authentication, safety-barrier bypass or rendered acceptance occurred.

### 2026-11-11 - Approved T+1 roadmap started (current)

Current V2 release scope was selected for the deployment audit; the full Kite-referenced catalogue remains approved for later phases. `deploy/KITE_RELEASE_AUDIT.md` records official reference links, current evidence, simulation differences and deferred features. Verdict remains not deployable.

T1-04 worker/API unit implemented: bounded 20-obligation scheduled batches; shared-user-lock financial processing and compatibility-balance refresh; separately committed retry observations in additive `20261111_settlement_checks.sql`; persistent t1-settlement health and Admin Operations response fields. Missing calendars stay pending and missing opening markers fail without initializing accounts. New read-only authenticated GET endpoints `/settlement/summary`, `/settlement/history?page=1` (50 rows) and `/settlement/holdings` derive account ownership from the session and do not create opening records. Test profile disables background scheduling. Matching managed/runtime/fresh schemas and regular-account deletion cleanup are updated.

Verification: **81 selected backend tests passed, 0 failures/errors/skips** (target/settlement-worker-tests-v2.log), including seven new worker/status checks. An initial candidate-order timestamp tie failed a fairness test; explicit unchecked-first ordering fixed it. HTTP ownership/pagination acceptance, actual funds/holdings/history presentation, restricted-credit portfolio enrichment and Admin rendered health still remain. Full MySQL migration/restore/restart, release packaging and device/rendered/provider gates remain open. No existing user database was migrated and no public deployment occurred.

T1-03 continuation: `SettlementAccounting` now integrates equity, conditional orders, options, paper tickets/financing, IPO applications/transfers, wallet and Admin adjustments; registration alone still establishes initial virtual cash. Compatibility balance is settled plus reusable free credit. Withdrawals/IPO/financing collateral require settled cash. Equity BTST credits retain delivery dependencies; option sale/expiry credits are restricted pending FNO settlement. Financing closes credit net proceeds pending equity settlement; fees/losses consume eligible cash before recording uncovered debt through one idempotent charge event. Regular-account deletion removes settlement-owned rows. All changes remain local; no existing database was migrated.

Initial integration regression had 11 failures across 124 tests. Wallet concurrency passed alone, and inspection found reused H2 context names with retained non-JPA ledger tables. Test contexts now use distinct database names and financial fixtures clean ledger rows. Tests no longer overwrite a captured balance directly or expect restricted proceeds in available cash. New real-route tests verify BTST buy/withdrawal blocking, delivery links and pending-source conditional refunds; a charge retry test verifies no second charge after a deposit. The next combined run passed 176/177; its sole remaining failure was another outdated OCO cash assertion, now corrected. Full selected regression now passed **177 tests, 0 failures/errors/skips** (target/settlement-routes-tests-v3.log). This verifies the T1-03 integration unit, not MySQL/full-release/device acceptance. Scheduled settlement, funds/holdings/status UI and final release verification remain unfinished.

The approved scope is T+1 with restricted BTST, then the phased Kite-referenced catalogue: AMO, baskets, alerts/depth, reports, futures, covered/cash-secured option writing, verified-data funds/SIPs, ETFs and bond trading. Native Codex Goal is active; `AGENTS.md` and `WORK_QUEUE.md` retain continuation rules and the exact next action. Continuation is subject to platform capacity; no quota bypass or guaranteed automatic quota-reset wakeup is claimed. All open user dependencies remain exclusively in `DEPLOYMENT_CHECKLIST.md`.

T1-01 complete: versioned, exchange/segment-specific operator-reviewed CSV calendars; separate trading/settlement flags; contiguous date and provenance/checksum validation; serialized, transactional, audited activation; fail-pending unknown coverage. T+1 selects the next explicitly open settlement day with disclosed 18:00 IST simulation cutoff. No real calendar was guessed/imported. Operator steps are in `deploy/SETTLEMENT.md`, included in the release allowlist. Managed installations need `20261111_settlement_calendar.sql`.

T1-02 complete as an internal foundation: additive `20261111_settlement_accounting.sql` creates accounts, obligations, lots and funding allocations. `SettlementOpening` requires an enclosing transaction and the shared user-row lock. It captures existing free balances (including negative balances), settled opening holdings and separately held active reservations without changing balances/holdings/history or inventing cost basis. Capture is atomic and idempotent across concurrency/restarts. It is not invoked automatically or exposed publicly.

`SettlementFunds` adds settled/reusable/restricted/reserved buckets, source allocations, partial spend/refund, settled-only withdrawals and idempotent reviewed-calendar settlement. Consumed/reserved proceeds are never credited again; refunds follow their original source's current settlement state. `SettlementLots` adds T1 delivery lots, settled-first disposal and immutable sale classification without changing historical weighted-average P&L. Restricted BTST credits can depend on their original delivery obligations, so missing earlier purchase coverage cannot be bypassed by a covered later sale date. `20261111_settlement_journal.sql` adds accounting/source/lot journals and delivery links; matching runtime/fresh baselines and managed-schema validation are updated. These services require an enclosing shared-lock financial transaction. The earlier standalone-foundation boundary is superseded by T1-03 integration evidence above. T1-04 jobs/UI and final MySQL/release checks remain pending; financial routes now use the ledger.

Verification: latest calendar/funds/lots/opening/fresh-schema targeted Maven run passed **73 tests, 0 failures/errors/skips** (`target/settlement-ledger-tests.log`): 24 funds, 13 lots, 11 opening, 20 calendar and 5 schema tests. Tests cover reservation/source preservation, partial spending/refunds, ownership, double-spend concurrency, concurrent settlement/refund and settlement retries, unknown/corrected coverage, BTST delivery dependencies, restart and transactional failure/retry. An initial funds run exposed zero-scale DTO differences; normalized aggregate money to two decimal places and reran successfully. Previous release packaging tests remain **8/8**; packaging code is unchanged this unit. No existing user database was changed. The prior 57A7Tw archive certifies the earlier paper-ticket snapshot only; latest source requires new MySQL/full-release validation after integration. Device/rendered/provider launch gates remain open; deployment checklist steps 5/6 indicate rerun required.

### 2026-11-11 - Deployment checklist and screenshot paper-ticket expansion (previous candidate)

Created `DEPLOYMENT_CHECKLIST.md` first as requested: ordered deployment steps plus the single open user-input/action table. Future tasks must add dependencies there immediately and remove completed requests only after recording evidence here. Credentials remain in private configuration, never the checklist. Deployment docs and README link to it; release archives include it and `deploy/PAPER_TRADING.md`.

Implemented screenshot-based Quick/Regular/MTF/Iceberg/Cover ticket controls for virtual trading: exchange-specific snapshots, units/amount/lots, Market/Limit/SL/SL-M, DAY/IOC/GTT, protected buy ceilings, linked percentage/absolute-price OCO exits, sequential whole-lot iceberg children, pending replacement/cancellation and responsive light/dark presentation. The shared ticket is used for equities and NIFTY options; MTF/Cover remain equity-long simulations. Positions can request full closure or sell selected units. Linked exits share one unit reservation; independent trigger transactions preserve OCO cancellation if a later fill is rejected. Legacy and new reservations coordinate under the same user lock.

Added server preview/submission/activity/replacement/closure APIs under `/orders/paper`, policy fingerprints, per-fill simulated fees and separate financing/principal/interest ledgers. Defaults: up to 2x equity buying power, 12% yearly MTF simple interest on IST calendar-day closing principal, 25% maintenance equity and 0.03% turnover fee capped at INR20 per fill/iceberg child; statutory taxes excluded. Margin contributions round up to paise. Cover attempts closure at 15:20 IST and cannot enter afterwards. Negative balances block new buys, not deposits/closure. Interest catch-up is idempotent/bounded; unavailable marks/accrual make aggregate value unavailable. Existing legacy routes/historical fee-free trades remain compatible; new ticket charges are explicit. Portfolio/Funds/Orders and owner Operations show financing, reservations, fees, ledger and persistent job health. Regular-account deletion removes the new account-owned rows.

Managed existing databases need reviewed `20261111_paper_ticket.sql` (four tables) before starting this build. Fresh baselines and runtime/test schema support it. No user database migration or account action was performed. Option execution/expiry now uses the shared injected Clock for consistent lifecycle testing. Simulation rules/allowed combinations are documented in `deploy/PAPER_TRADING.md`; these are not actual broker margin/eligibility/fee claims.

Verification: full `node scripts/build-v2-release.mjs --require-containers` exited 0. Maven **207 total, 0 failures/errors, 11 opt-in skips**; the separate MySQL 8.4 phase passed **all 3 tests without skips**, including OCO trigger handling and financed-position repayment. New suites contain **20 paper lifecycle/API/migration tests** and **2 policy tests**. Frontend **36 API/auth tests**, lint and production build passed; release tooling **17 passed**. MySQL restore/restart snapshots now also retain paper tickets, financing and principal-ledger records. HTTPS/SPA/Secure-cookie/CSRF acceptance and project cleanup passed; evidence `target/release-checks/smoke-nkOjbX/result.json`.

Validated current candidate: **`target/releases/InvestSmart-v2-57A7Tw.tar.gz`** plus `.sha256`. Archive digest, **38 payload checksums**, extracted artifact inspection, included deployment checklist/new migration and offline migration catalog (**12 entries**) passed. Evidence: `target/release-checks/paper-ticket-archive-verification.json`. readiness.json has releasePackageValidated=true and productionLaunchApproved=false. Earlier HX9ZWk/IrlSev archives do not certify this final source. Latest ticket rendered review is pending; automated checks do not establish visual/device acceptance. Remaining user dependencies are maintained only in `DEPLOYMENT_CHECKLIST.md`; its production launch steps remain open. No live order, email, owner promotion or public deployment occurred.

### 2026-11-11 - Required-container release and archive verification passed (previous candidate)

Completed the approved Docker readiness fix and end-to-end packaging. Both runners now share `scripts/docker-readiness.mjs`: a ten-second `docker version` server query requiring a Linux engine. Docker Desktop's `docker info` diagnostic call was hanging even though engine version/ps requests worked; no engine restart, Windows security change or weakening of container validation was needed. Four regression tests cover Linux success, timeout, unavailable CLI/server and invalid/Windows engine output without exposing raw diagnostics.

`node scripts/build-v2-release.mjs --require-containers` exited **0**. Full Maven verification: **184 total, 0 failures/errors, 10 opt-in skips**; the separate MySQL 8.4 phase then ran its **2 tests successfully with no skips**. Frontend **33 tests**, ESLint and `/api` production build passed. Release tooling **17 tests** passed. Packaged images, fresh MySQL 8.4 schema, authenticated funds/session behavior, synthetic accounting/encrypted-factor backup/restore, database/application restart, trusted private-CA HTTPS, SPA routes, Secure CSRF cookie and missing-CSRF rejection all passed. Final project containers/volumes were confirmed removed. Evidence: `target/release-checks/smoke-1YPhrM/result.json` and `containers.log`.

Current validated candidate: **`target/releases/InvestSmart-v2-HX9ZWk.tar.gz`**, with adjacent `.sha256`. Archive digest, all **35 payload checksums**, extracted portable artifact inspection and the packaged offline migration catalog (**11 entries**) passed. Evidence: `target/release-checks/validated-archive-verification.json`. Its readiness report records mysql84AndContainers=passed, releasePackageValidated=true and **productionLaunchApproved=false**. Earlier u4HFid/ziUach candidates are superseded. GitHub CI itself has not run; the same required-container command passed locally.

This completes local container/package validation, not all F/G launch acceptance. Remaining: real Android/iPhone and protected owner Admin/rendered checks, intended-owner bootstrap/MFA, production sender/inbox/final HTTPS/hosting, and Upstox profile/entitlement/display authorization. Existing local accounts/database were preserved; no public deployment, owner promotion or external email was performed.

### 2026-11-11 - Local container acceptance passed; final packaging retry blocked (superseded)

The user completed local WSL/Docker installation. Read-only checks confirmed WSL 3.0.5, Docker Linux engine 29.9.3 and Compose 5.7.0. No installer/authentication dialog was automated. The earlier installation blocker is superseded.

Standalone `node scripts/check-v2-containers.mjs` passed on November 10, including fresh packaged runtime images, MySQL 8.4 schema validation, **2 opt-in MySQL tests passed without skips**, synthetic equity/options/IPO reservation and encrypted-factor backup/restore, database/application restart, trusted private-CA HTTPS, SPA routes, Secure CSRF cookie and missing-CSRF rejection. Its result is `target/release-checks/smoke-l7uyiv/result.json`; project containers/volumes were independently confirmed removed. The regular Maven suite passed **184 total, no failures/errors, 10 skips**; frontend **33**, release tooling **13**, lint and production build passed during required-container release attempts.

Fixed smoke-runner portability issues uncovered by actual execution: use engine-inspected port bindings instead of Compose's `:0` output; attach the synthetic database to a host-reachable test network while publishing only loopback; check private-CA HTTPS through Node with explicit certificate/hostname validation instead of Windows curl's unavailable private-CA revocation status; request a ten-second backend stop and include safe process error codes in failures. Production database networking and Windows trust/security settings were unchanged. GitHub CI has not run.

The final integrated `--require-containers` command has **not** passed: one repeat completed its MySQL tests but stalled at backend stop and cleaned up; a subsequent repeat passed backend/frontend/tooling checks but found Docker unavailable before container validation. Starting the installed Docker Desktop app did not immediately restore engine readiness. The archive `InvestSmart-v2-ziUach.tar.gz` remains the latest candidate, with releasePackageValidated=false; no new validated archive was emitted or inferred from the earlier standalone pass. A Docker Desktop status request is pending. Retry `node scripts/build-v2-release.mjs --require-containers` when the engine is responding; mark its archive validated only after command success and checksum/portable inspection.

Public launch is still unapproved. Remaining external gates: real Android/iPhone and owner Admin/rendered acceptance, intended-owner bootstrap/MFA, production inbox/final HTTPS/hosting, and active Upstox profile/entitlement/display permission. The earlier profile 401/contract discovery 200 results remain unchanged. Local accounts/database were preserved; no owner promotion, email submission or public deployment occurred.

### 2026-11-10 - F/G acceptance follow-up (previous candidate)

Implemented the approved current-V2 scope; futures, charges, partial fills, margin/writing, brackets/OCO and other index-option underlyings remain deferred. Option execution now rejects missing fetch timestamps, timestamps older than 60 seconds and timestamps over five seconds in the future with a safe 503; rejected market orders do not spend cash, and pending reservations remain intact until fresh executable depth arrives, cancellation or expiry. This is application fetch-age validation, not certification of an upstream exchange tick's age. Added regression tests for those cases and complete lost-phone recovery through replacement enrollment and successful sign-in while the old credential/display are rejected. No public API or schema changed.

Verification: 23 focused phone/option tests passed. Full release command succeeded: Maven **184 total, 0 failures/errors, 10 skipped** (8 live-provider and 2 MySQL-only tests); frontend **33 passed**, lint and `/api` production build passed; release tooling **13 passed**. New candidate: `target/releases/InvestSmart-v2-ziUach.tar.gz`; final extraction, all **35 payload checksums** and portable artifact inspection passed, with archive digest written alongside it. Changed-file whitespace checks pass. The older u4HFid archive predates this execution fix. Docker remains unavailable, so the new candidate is not container-validated or approved for public launch. See `deploy/V2_ACCEPTANCE.md` for the F/G device/Admin/trading evidence matrix and local setup instructions.

Read-only active-provider check: NIFTY option-contract discovery returned HTTP 200/success and **2,066 contracts**, but `/v2/user/profile` still returned **401**. No order was placed and no raw token/profile was printed or stored. Sanitized evidence is under ignored `target/device-acceptance/provider-readonly.json`. Account-specific exchange/derivatives entitlement and display/redistribution authorization remain open despite contract access.

Selected container validation on this Windows PC as requested. Windows 11 Home x64/hypervisor was detected; WSL and Docker are absent. The built-in WSL bootstrap did not install it. Automatic approval review rejected the command to download/verify/run Microsoft's WSL MSI as **"blocked by policy"** before execution; no further reason was supplied. No alternate installation route was attempted after rejection. The user must finish WSL/Docker setup and any administrator prompts/restart, then run `node scripts/build-v2-release.mjs --require-containers`. A setup-status request is pending. Existing accounts/database were preserved; no owner promotion, mail submission, authentication prompt automation or new rendered/device acceptance occurred.

Next: user-completed local WSL/Docker setup, isolated MySQL 8.4/HTTPS/restore validation, real Android/iPhone and protected Admin/rendered acceptance, verified owner bootstrap/MFA, production sender/inbox/final HTTPS configuration, and Upstox profile/permission resolution. F/G remain partial only where acceptance evidence or those external dependencies are still missing; do not mark them complete wholesale.

### 2026-11-10 - Interrupted V2 release preparation completed (previous candidate)

Completed the release-tooling work shown in the user's interrupted-connection screenshot. V3 controller/service beans are disabled by default and covered by a fresh-schema endpoint-registration test. Production startup and preflight enforce non-root MySQL, required provider/mail settings, separate signing/encryption keys, secure cookies, managed schema and exact HTTPS origins. No local account or database was changed.

`scripts/build-v2-release.mjs` now verifies backend/frontend/tooling, stages an explicit allowlist, rejects symlinks/private configuration, checks extracted-layout artifacts, generates payload/archive SHA-256 checksums and emits readiness.json. Runtime Dockerfiles consume built artifacts. `deploy/RELEASE.md` documents fresh production initialization while preserving local data, checksums, private configuration, owner bootstrap and the packaged offline migration CLI. Existing-installation migration acceptance remains separate. CI workflow `.github/workflows/v2-release.yml` requires container validation before uploading a candidate; the workflow has not been executed here.

Added `scripts/check-v2-containers.mjs` and synthetic Compose/SQL fixtures for MySQL 8.4, authenticated funds/session behavior, equity/options/IPO reservations, encrypted phone-factor retention, backup/restore, database/application restart, trusted Caddy HTTPS, SPA deep links and CSRF rejection. It uses generated secrets, a dedicated loopback database and unique Compose project; cleanup is limited to that project's volumes. This code is prepared but its Docker runtime behavior is unverified because Docker is unavailable. Direct execution exits 1 with an explicit unavailable/not-performed message, without starting services. Do not mark these checks passed.

Verification: complete release command exited 0; Maven **181 total, 0 failures/errors, 10 skipped** (8 live-provider and 2 opt-in MySQL tests); frontend **33 passed**, ESLint and `/api` production build passed; release tooling **13 passed**. Archive `target/releases/InvestSmart-v2-u4HFid.tar.gz` was generated. SHA-256 archive digest, **35 payload checksums**, extracted-package artifact inspection and packaged offline migration catalog (**11 entries**) passed. Private logs are under ignored `target/release-checks`. Readiness explicitly records mysql84AndContainers=not-run, releasePackageValidated=false and productionLaunchApproved=false.

Next: run `node scripts/build-v2-release.mjs --require-containers` on a Docker-capable host/CI, then complete real Android/iPhone and remaining rendered UI/Admin acceptance, intended-owner verification/bootstrap/MFA, production inbox/HTTPS/hosting checks, and account-specific Upstox entitlement/display authorization including the historical profile 401. Earlier local mail/login/Windows Hello user acceptance remains valid within its recorded scope. No authentication prompts were automated and no visual acceptance, public deployment or provider authorization is newly claimed.

### V1 - Core investing application

- [x] V1 is complete per the user. Treat this as user-confirmed; no separate V1 acceptance audit is recorded here.

### V2 - Market data, history, and portfolio intelligence

#### A. Market overview

- [x] Navigation is consolidated into Dashboard, Markets, Heatmaps, Portfolio, Orders. Markets contains Explore/Watchlist/IPOs/Bonds tabs; Portfolio contains Holdings/Insights/Funds tabs; Orders contains Trades/IPO applications. Old URLs redirect without deleting account records; chart navigation preserves listing identity and return destination.
- [x] Dashboard's My holdings preview uses the signed-in user's holdings, not the shared stock catalog. Full company details/trading use one chart workspace; duplicate stock pages/charts and unused styles are removed.
- [~] Visual acceptance is partially observed as of 2026-11-10: native Chrome URL verification and browser access succeeded without bypassing the earlier barrier. Dashboard and Markets were visually inspected at desktop and 400px responsive width; Account was inspected on desktop and Login at desktop/400px. Full-app review, protected dialogs, Admin and real-device passkey flows remain pending; the browser session subsequently returned to Login. See the current acceptance note for exact scope. Automated checks do not count as visual acceptance.
- [x] 2026-11-10: Recovered native Chrome access, verified `localhost:5173` through the address bar/accessibility state, and observed real rendered desktop/400px responsive screenshots. The historical browser-access blocker is resolved for the native path; the browser connector itself still reports its host unavailable.

- [x] `MarketDataProvider.getQuotes()` and `GET /market/quotes` return the starter INFY, TCS, and RELIANCE quotes.
- [x] Market page shows quote cards, loading/error/empty states, and sidebar navigation.
- [x] Dashboard and Market Overview show NIFTY 50 and SENSEX live index snapshots with refresh, unavailable/stale states, and links into index charts.
- [x] Index previous-close mapping falls back to the most recent daily candle before the Upstox quote session when OHLC and full-quote fields omit it; missing/unreliable history remains unavailable.
- [x] Dedicated dark `/heatmaps` page appears below Markets in the main sidebar, with Indices, NIFTY 50, and paginated/searchable All stocks (full NSE equities). Named tiles open charts and show unavailable/stale states.
- [x] Heatmaps defaults to NIFTY 50. Equal-area subdivision and ResizeObserver fit all 50 tiles into the available viewport; compact symbol/change tiles expose full company details through hover/focus/touch and chart labels. Fullscreen, URL filters and return destination are retained. Desktop/phone geometry tests pass; browser visual acceptance remains pending.
- [x] Removed the duplicate upper index strip from the graph workspace; retained the four-index sidebar and moved Upstox attribution into the chart footer.
- [x] Markets shows ten Standard stocks and quick watchlist-add buttons; stock charts support the same add/saved state. Dashboard My holdings/Watchlist and chart Watchlist previews show three entries with full-list links.
- [x] Graph sidebar has compact Indices/My watchlist tables and selected-instrument details. + Add stock opens company/ticker search with chart links, listing selection, pagination, and saved-stock fallback.
- [x] Graph workspace supports persistent light/dark themes; chart colors update in place without changing timeframe or zoom. Responsive graph/sidebar and mobile order-sheet styles are implemented; visual review remains pending.
- [x] Graph and Portfolio Buy/Sell buttons open a shared paper market-order window with quantity, exchange, listing price, cash, holdings, and estimated total. Indices are labeled as not directly tradable.
- [x] Graph watchlist reloads membership immediately on add events, independently refreshes prices, shows the newest three entries, and protects against out-of-order responses. Manual refresh forces fresh prices.
- [x] Market/Watchlist/Graph share paginated NSE/BSE company search, grouped by ISIN. Exchange-specific prices/selection appear in add/trading dialogs. One watchlist row per company follows the chosen listing; stock/holding/order IDs remain listing-specific.

#### B. Authorized live market data

- [x] Upstox provider is implemented and selected; the user confirmed Upstox is working.
- [x] API token is configured through `UPSTOX_API_TOKEN`. Never put token values or other secrets in this file, source control, logs, or agent messages.
- [x] Individual quote and history lookups resolve NSE symbols through Upstox instrument search rather than a three-symbol mapping.
- [x] Dashboard, Portfolio and Watchlist load saved account data independently of quote refresh, refresh on open/every 60 seconds/manually, and react to account/watchlist changes. Batches of up to 500 instruments skip quotes fresher than 60 seconds unless forced, retain saved values on misses, and report staleness. Requests time out at 10 seconds with one 429 retry. Live NSE/BSE refresh persistence, cache skipping, both exchange statuses, and index previous-close availability passed opt-in checks on 2026-11-02; browser interaction remains unverified.
- [x] Added tests for quote persistence, cache skipping, missing symbols, documented response-key mapping, 429 retry/saturation, and non-429 HTTP failure. Backend suite passes (27 tests); frontend lint and production build pass as of 2026-10-26.
- [x] Buy/sell methods lock the user row, load the chosen stock, and check that listing's NSE/BSE session and freshly fetched quote before mutating balances/holdings/orders. Only `NORMAL_OPEN` is accepted; closed sessions return 400, unavailable status/quote returns 503. Sales require holdings of the selected stock ID. Both live exchange statuses and matching session guards passed read-only checks; no order was placed against the user's account.
- [ ] Reconfirm permitted symbols, exchanges, data display, and terms against the active Upstox account before deployment.

#### C. Historical data and charts

- [x] Historical prices have a JPA entity/repository and a market history API.
- [x] Market chart and stock detail pages support 1D, 1W, 1M, 6M, and 1Y ranges.
- [x] Daily history is cached only when it covers the requested window; empty/partial refreshes preserve existing cache. Intraday 1D/1W bypass persistence; 1D tries current-day candles then recent history. Provider requests validate HTTP/payload errors and avoid logging raw responses. Live NIFTY 50/SENSEX candles passed all five ranges on 2026-11-02. Exchange-separated caches and partial-range preservation pass automated tests. Provider account display terms remain a deployment check.

#### D. Portfolio intelligence

- [x] Portfolio responses include average buy price, invested amount, realized/unrealized P&L, and cash/holdings allocation.
- [x] Sector metadata and educational stock/sector concentration insights are implemented.
- [x] Settled accounting choice: weighted-average cost. If order history cannot be reconciled with current holdings, performance figures should be unavailable rather than fabricated.
- [x] Settled concentration thresholds: flag a stock above 25% of holdings and a sector above 40%. Missing sector metadata is unclassified and does not create a sector flag.
- [x] Missing/nonpositive holding prices no longer crash valuation or become fabricated zeros: cash and known cost data remain available; aggregate value, allocations and unrealized P&L are unavailable when prices are incomplete. Holdings include listing metadata for exact chart navigation; zero-quantity holdings do not invalidate valuation.
- [x] Virtual Funds are part of Portfolio. Deposit/withdraw use transactional user-row locking shared with orders, validate currency precision, and refresh portfolio balances. H2 concurrency and authenticated API tests cover double spending, funds/portfolio consistency, and invalid amounts.
- [x] Backend tests pass (13 tests), and frontend lint/build pass as of 2026-10-26. Rerun after relevant code changes.

#### E. IPO practice and bond discovery

- [x] Markets IPO tab uses authenticated Upstox open/upcoming/closed/listed discovery, Mainboard/SME filters, details/prospectus links, provider timestamps, stale/error/empty states and saved interests.
- [x] Virtual IPO applications reserve available cash at the upper band, validate dates/IST daily window/whole lots/minimum quantity, serialize on the same user lock as equity orders/funds, and return the existing user+IPO application on retries. Cancellation refunds once. No real broker/UPI transaction is made.
- [x] Scheduled startup/hourly catchup resolves after 18:00 IST on the published allotment date. One persisted server draw uses the explicitly educational overall-demand proxy `min(1,1/S)`; actual retail odds/category rules are not claimed. Positive subscription is required; missing data pauses with cancellation available. A selection receives the published minimum quantity. Cut-off price is used when positive; missing cut-off uses a disclosed upper-band assumption; an excessive cut-off defers settlement. Unused funds are refunded once.
- [x] Verified listed ISIN/date/status transfers the allocation to the matching NSE/BSE holding and creates one IPO-origin BUY cost record without another cash debit. Orders shows applications/reasons/cancellation; Portfolio exposes reserved funds, total cash and unlisted cost. Unlisted market valuation/P&L remains unavailable.
- [x] Bonds supports government securities, state securities, Treasury bills and corporate N-series debt through a separate NSE catalog, search/pagination/details, on-demand price and saved tracking. Equity search explicitly excludes debt types. No bond orders or calculated yield are offered.
- [x] Versioned ISIN bond reference pipeline has eleven verified snapshots: one NHAI issue (NSE 2026-10-26) and ten government securities (CCIL 2026-05-29), verified 2026-11-03. Optional validated external CSV overrides, Verified terms filtering and coverage counts are implemented. Coverage is limited to matching catalog ISINs; unknown face value/rating and other fields stay unavailable. Names are not parsed into terms and coupon is not yield. Extend only from verified official sources with dates.
- [x] Added manual forward migration `20261103_investments.sql` for applications, saved interests and order source, plus local schema-update support. Explicit checksum migration tooling is now provided; production schema reconciliation remains an operator step.

#### F. V2 user/admin access and launch polish

- [x] Responsive implementation: shared safe areas, mobile touch/form sizing, measured navigation, keyboard-aware dialogs, short-screen heatmaps, chart controls and phone lifecycle fixes are implemented. Full Maven verification, frontend tests/lint/build and release artifact inspection pass on 2026-11-10. Real-device and rendered visual acceptance remain separate pending gates.

- [~] Mandatory regular-user phone verification is implemented (six digits/30 seconds, dedicated phone passkey, same-phone login and recovery). Full Maven verification and frontend/release artifact checks pass; isolated MySQL 9.7 rehearsal passed. Real phone/visual acceptance and production gates remain pending. See the current responsive/phone notes.

- [x] Shared UI tokens use 8px panel/dialog corners and 6px controls, neutral surfaces, consistent button states and readable Dashboard typography. Dashboard retains a compact four-index strip (20px values); Markets retains its larger cards. Removed obsolete starter/auth CSS; Charts/Admin load separately to reduce initial JavaScript.
- [x] Public signup requires verified email before the first session; verification is not resent during normal login. Verification/resend (24-hour) and recovery (30-minute) links are single-use, with purpose-specific expiry errors and safe SMTP failure status; delivery failures never auto-verify an account. HttpOnly cookie sessions, CSRF, password reset/change, session listing/revocation, and Account & security are implemented.
- [x] Optional trusted-device unlock uses platform WebAuthn passkeys with required user verification, encrypted one-use challenges and public credential storage only. Locking preserves the active session; sign-out revokes it. Passkey enrollment is limited to verified regular users and cannot replace owner/admin password plus authenticator MFA. Local email/password and Windows Hello/passkey workflows are user-confirmed working on 2026-11-10 after the fixes below. This is user acceptance, not agent-observed device testing; exhaustive expiry/revocation/reset/fallback scenarios and owner Admin acceptance remain separate pending launch checks.
- [x] 2026-11-10 user-confirmed local acceptance: verification mail receipt, email verification, login with the new password and the regular-user passkey workflow are confirmed working. Owner Admin acceptance is not covered by this confirmation.
- [~] Owner-only Admin has exactly five sections: Overview, Users, Security, Operations and Audit. Overview includes total/verified/suspended users, registrations in the last seven days, unresolved alerts and pending mail. Users supports name/email search, registration/verification state, portfolio/trade/application review, reasoned suspend/reactivate, all-session and single-session revocation, forced password reset (blocks login until reset), rate-limited verification resend, and audited additive/subtractive virtual-balance adjustments. Sensitive actions require recent password+authenticator confirmation. Security supports rule-based login, recovery, rejected-order and unusual Admin activity alerts with notes, status review and automatic 24-hour archival. Operations shows order rows/rejected attempts, safe mail delivery status, quote freshness/Upstox telemetry and IPO settlement/job status; provider-sourced IPO/bond listings support audited availability overrides and validated IPO timeline overrides. Due, unresolved IPO settlements can be retried with fresh provider data through the existing guarded transaction; resolved outcomes cannot be edited. Provider/job latest health timestamps and cumulative failure counts persist in `admin_runtime_health`. Audit is read-only in the UI. Rejected attempts are retained as security events, not order rows. Permanent user deletion remains available only for regular accounts, with exact-email confirmation, reason and audit history; account credentials/data are removed while historical events/audits are retained without account links. Generic user CRUD is otherwise unavailable. User DTOs omit passwords and secrets.
- [x] Owner bootstrap is an explicit non-web server CLI operation after email verification. A separate owner registry rejects legacy ADMIN role values until server authorization. Admin password+TOTP enrollment/login, RFC-vector checks, replay prevention, encrypted authenticator secrets, ten single-use recovery codes and five-minute action confirmation are implemented. Owner self-suspension and browser role changes are unavailable.
- [x] Persistent rule-based alert inbox and independent failure logging cover repeated account/source login failures, access denials, MFA failures, repeated verification/recovery requests, rejected orders and unusual Admin activity; configurable throttling, deduplication/reopening, review audit, masked source attribution and retention are implemented. No external alert messages or automatic account suspension. Suspended users cannot mutate funds/orders/IPO/watchlists; settlement/reconciliation preserves existing obligations.
- [~] SMTP transport, encrypted outbox, immediate delivery attempts, bounded retries and safe failure diagnostics are implemented. Local mail receipt and verification are user-confirmed working. Production sender/domain configuration, HTTPS public verification URL and production verification/recovery inbox receipt remain operator acceptance steps. No external email was sent by the agent.
- [~] Production profile, account-security, trusted-device, Admin V2, listing-override and runtime-health forward migrations, fresh MySQL baselines, schema and DEPLOYMENT.md are provided. Inspect/reconcile existing tables and columns before applying `20261105_admin_v2.sql`, `20261104_admin_listing_overrides.sql` or `20261104_admin_runtime_health.sql`; real-MySQL upgrade/restore rehearsal, public hosting/domain/TLS, provider display permissions and browser/device acceptance remain launch gates. SMTP receipt and authorized Upstox display scope remain unverified. V3 stays deferred.

#### G. Expanded paper trading (user-requested November 10)

- [x] Markets Options discovers NIFTY 50 CE/PE contracts, expiries, strikes, lot/freeze quantities and provider bid/ask/LTP/OI. NIFTY chart links to the chain. Primary navigation remains five pages; Options is a tab within Markets, Portfolio and Orders.
- [x] Premium-funded long option buys and selling owned contracts, lot validation, market/limit/protective sell-stop orders, cash/share reservation, request-id deduplication, cancellation and persisted positions/history are implemented. No naked option writing/margin; simulated equity MTF/Cover is implemented separately below.
- [x] Equity trade tickets support limit and protective sell-stop day orders; pending entries are cancellable in Orders and completed fills use ordinary trade history. Normal sells respect reserved shares. Transactional execution rechecks listing identity, market session and limit price.
- [x] Portfolio totals include saved option bid marks/costs/P&L and all pending-order reserved cash. Contract expiry refunds pending buy reservations and settles long positions from the exact dated underlying daily close after 18:00 IST using a disclosed educational proxy. Missing settlement data makes valuation unavailable and leaves retryable positions.
- [~] Automated provider/accounting/concurrency/expiry checks pass, including fresh MySQL 8.4 runtime/restore acceptance. Provider authorization and rendered/device acceptance are tracked in DEPLOYMENT_CHECKLIST.md. Polling is simulated in bounded 30-second batches. Full child partial fills, actual statutory/broker fee schedules, futures, naked writing/option margin and other option underlyings remain deferred; simulated equity financing/fees, iceberg parent partial completion and linked OCO exits are now implemented.
- [x] Option fills reject missing/stale/future fetch timestamps; regressions confirm unchanged cash/positions on rejection and retained pending reservations. Read-only NIFTY contract discovery returned 200 with 2,066 rows; profile 401 and display authorization remain unresolved. Complete replacement-phone enrollment/sign-in is covered by signed-fixture integration tests, separately from real-device acceptance in F.

#### H. Screenshot order-ticket expansion (authorized November 11)

- [x] Quick/Regular/MTF/Iceberg/Cover controls, separate limit/trigger fields, buy price protection, DAY/IOC/GTT, percentage/absolute OCO exits and server previews are implemented.
- [x] Transactional reservations, sequential children, idempotent fees/interest/repayment, financing risk/closure and negative-balance handling are implemented, with new schema/migration and equity/option/MySQL regression coverage.
- [x] Portfolio, Funds, Orders and owner Operations expose the new activity; runtime image/restore/HTTPS checks and archive inspection pass for the current candidate.
- [~] Latest screenshot-ticket rendered/mobile acceptance and broader launch requirements remain open in DEPLOYMENT_CHECKLIST.md. No real-device or authenticated Admin acceptance is inferred from tests.

### V3 — grounded AI learning assistant: current checklist

**Updated 2026-11-23:** V3 development now precedes deployment; the earlier "deferred until V2 acceptance" sequence is superseded by the owner's transition decision. AI remains **optional P2**. This section describes AI only; completed non-AI V3 work is listed in the current progress summary at the top.

- [x] **Learning documentation:** AI_LEARNING_ROADMAP.md created and linked; 23 study cards, resources, exercises, progress tracker and change log are present. Personal learning completion remains unconfirmed.
- [x] **Existing-code review:** inspected ChatController, LearningAssistant, LearningChat and the default-disabled feature flag; findings are recorded in the learning guide and feature inventory. This marks the inspection complete, not the AI feature.
- [~] **Request/response DTOs and conditional chat API:** definitions and validation exist; the feature stays disabled and enabled-runtime acceptance is pending.
- [~] **Relevant evidence/context:** portfolio, market-quote and optional RSS context assembly exists; coverage, freshness, provenance and grounding still require validation.
- [~] **Model integration:** one synchronous configurable OpenAI-compatible HTTP request is implemented; provider/model choice and reliable enabled behavior are not accepted.
- [~] **Limits/errors/privacy:** request limits, timeout/error handling and consent controls exist; AI-specific privacy/logging/security acceptance is incomplete.
- [~] **Chat UI:** suggestions, loading/error states, sources and disclaimer exist in LearningChat; the component is not registered in current App routes and rendered acceptance is pending.
- [~] **Financial guardrails:** instructions, source-ID filtering and a directive regex exist; these do not prove factual accuracy, injection resistance or safe financial explanations.
- [~] **Advanced agent:** staged scope AI-1..6 is approved as a major planned feature, with only AI-1 authorized for implementation now. No live portfolio tools, multi-step execution or confirmed-action adapters are enabled; AI-2 requires owner approval.

#### Historical AI review — 2026-11-04 (original conclusions preserved)

The review below describes its dated snapshot. Its startup-failure statement is historical; today's default-disabled feature does not certify enabled startup. Original unchecked goals are retained as historical acceptance criteria, not the current implementation checklist.

**Review correction (2026-11-04):** Partial Learning implementation now exists in the working tree, including UI/API/context/model integration. The unchecked items below remain acceptance goals, not an assertion that their code is absent. Its service construction currently blocks application startup; see the latest review note. V3 is not accepted for release.

- [ ] Add sourced company/IPO/bond news and rule-based context before model-generated explanations. Show publication time and sources; never invent news or investment reasons. IPO simulator reasons are already deterministic and auditable in V2.

- [ ] Define safe chat request/response DTOs and a bounded chat API.
- [ ] Build a context service that collects only relevant user portfolio, quote, history, and news context.
- [ ] Connect an AI model and return concise educational responses grounded in available context.
- [ ] Add request limits, error handling, and logging that excludes secrets and sensitive data.
- [ ] Add chat UI, suggested questions, loading/error states, visible context/sources, and an always-visible educational disclaimer.
- [ ] Enforce guardrails: no guaranteed returns, no buy/sell directives, no invented prices/news/sources, and clear uncertainty when data is missing.

### Final hardening and deployment

- [x] Account operations use the authenticated identity. ID-based portfolio/wallet/order reads reject cross-user access; administrative reads use protected admin APIs.
- [x] Manual stock-management operations require Admin, recent confirmation, reason and audit; validated provider stock imports remain available to users.
- [x] Added consistent malformed-input/conflict responses, safe account DTOs, cookie/CSRF ownership tests and transactional failure logging. Relevant test results are recorded in the current note below.
- [x] Production configuration reads database, JWT, encryption, mail and provider credentials from environment variables. Packaged JARs exclude ignored local properties/YAML files; IDE/classpath local configuration remains supported. Actual production values and sender/domain verification are launch acceptance tasks.
- [x] Exact CORS origins and frontend API URL are configurable; production requires HTTPS origins and secure cookies. The actual domain is an operator deployment input.
- [~] Forward SQL scripts cover nullable stock exchange/ISIN and instrument-key uniqueness (`20261110_stock_instrument_key.sql`); an idempotent startup metadata backfill is provided. Explicit checksum migration tooling is implemented; real-MySQL 8.4 and actual-installation upgrade/restore acceptance remain outstanding. Inspect existing columns/constraints before applying forward scripts; local Hibernate may already have added them.
- [~] Cross-device CSS and viewport/keyboard handling are implemented for phone/tablet/desktop, with expanded geometry checks. Full-app rendered review and physical Android/iOS acceptance remain pending; see deploy/V2_ACCEPTANCE.md.
- [~] Single-host Dockerfiles, Compose, Caddy HTTPS/SPA/API proxy, private MySQL, health-based startup and persistent volumes are prepared. Packaged runtime image builds, isolated MySQL 8.4 initialization/restore/restart and local private-CA HTTPS passed. Actual hosting/domain/public TLS and public deployment remain unverified; source-build Dockerfiles and the production network topology are not certified by the smoke topology.
- [~] README setup/features/accounting/source documentation and DEPLOYMENT.md are provided; accepted screenshots remain pending browser review.

#### V2 launch acceptance — separate from feature implementation

- [x] Added provider-neutral `deploy/production.env.example` and read-only `scripts/check-v2-release.mjs`. Private environment/local YAML files are git-ignored; diagnostics report field names only. Preflight checks configuration shape, JAR exclusions/production classes and frontend development-URL leakage, without contacting external services. It does not replace the acceptance steps below.

- [x] Portable release command, runtime package, checksum manifests, readiness report, packaging regression tests and release guide are implemented; complete local release verification and extracted archive checks pass. Production launch remains unapproved.
- [x] Isolated MySQL 8.4/restore/restart/HTTPS smoke runner passed locally after user-completed WSL/Docker installation, including both opt-in MySQL tests and cleanup of project containers/volumes.
- [~] Required-container CI workflow is implemented; the local runner passed, but GitHub CI itself has not been executed.

- [~] Local verification mail receipt and successful email verification are user-confirmed on 2026-11-10. Production SMTP/sender/HTTPS public URL, recovery-message receipt and production link destinations remain unverified.
- [x] Synthetic upgrade/backup restoration passed on isolated MySQL 9.7, and fresh MySQL 8.4 container initialization/backup restoration/restart acceptance now passes. First production launch uses a fresh database and preserves local data. If upgrading an existing installation, its reconciled migrations/restore require separate acceptance.
- [~] Earlier optional Windows Hello unlock was user-confirmed. The new mandatory phone factor requires real Android/iOS pairing, same-phone login, recovery, lock versus sign-out and expiry/revocation/reset acceptance. A supported phone/passkey platform is required; password alone cannot bypass the new policy. Owner authenticator acceptance remains separate.
- [~] Intended owner email has been supplied privately by the user. Verify that account, run the documented non-web bootstrap, enroll its authenticator, and save recovery codes. None of these provisioning steps has been confirmed; do not bypass verification.
- [~] Complete full desktop/mobile visual and interaction acceptance. Native Chrome URL verification/access recovered and limited desktop/400px checks were observed on 2026-11-10; remaining pages/dialogs and Admin are pending.
- [ ] Resolve active Upstox account capabilities/display permission, including the historical profile 401.
- [ ] Supply hosting/domain/HTTPS settings and deploy V2. V3 remains deferred until acceptance.

## Settled decisions and guardrails

- Login appearance: the user prefers the original blue split layout (42% brand panel, right-hand form), restored on 2026-11-03. Keep this appearance while retaining cookie sessions, email verification, password recovery and admin MFA/recovery flows. Other account/authentication pages retain their current layout; login's flat form is deliberate rather than another floating card.

- Release order is V2 completion/security/polish, V2 deployment and acceptance, then V3. Public signup, admin review/suspend scope, inbox-only security alerts and authenticator-based admin access were explicitly selected by the user.
- App authentication uses cookie JWTs backed by persisted sessions, not browser localStorage. Existing users must verify email after the upgrade. Admin bootstrap must be explicit, with the web backend stopped; never auto-promote a signup or bypass verification for convenience.
- First deployment uses one backend instance and one HTTPS frontend/API origin. See DEPLOYMENT.md for managed schema, mail, proxy trust, secrets, backup and rollback. Do not restart or kill the user's local app processes without need; temporary agent preview servers must be cleaned up.

- Follow existing local patterns before introducing a new library, abstraction, or formatting style.
- Keep provider credentials in environment variables; document variable names only, never values.
- Do not scrape exchange webpages. Use an authorized provider and follow its terms and display restrictions.
- Company search uses cached official Upstox NSE/BSE instrument catalogs (24 hours), with one company result grouped by ISIN and NSE preferred when both listings exist. BSE equity series are supported. Quotes are fetched on demand in add/trading dialogs; browsing does not import stocks.
- Dashboard/Watchlist quote refresh is shared through `POST /market/quotes/refresh`; `force=true` is used for manual refresh. Stored quote values remain the fallback if Upstox omits a symbol or the request fails.
- A selected stock is added/upserted to the local simulated-trading catalog; this does not place a real Upstox trade. Only searched/selected stocks are added to `/stocks`.
- Portfolio analytics use weighted-average cost. Do not infer missing trade history or show misleading P&L when data is inconsistent.
- Primary navigation is five pages. Markets defaults to Explore and supports `?tab=watchlist`; Portfolio defaults to Holdings and supports `?tab=insights|funds`. Tabs use browser history. `/stocks`, `/watchlist`, `/wallet`, `/stocks/:id`, and `/market/:symbol` are compatibility redirects; `/market/chart/:symbol` is the canonical detail/trade workspace. Authentication screens remain separate.
- AI features are educational explanations, not personalized financial advice or price predictions.
- Preserve user changes. Before editing, inspect `git status` and relevant diffs; do not reset, checkout, clean, or overwrite unrelated work.

## Handoff update procedure

After each task, edit this document in the same work session:

1. Update the relevant checklist markers and explain partial status briefly.
2. Add settled decisions or changed assumptions the next agent needs.
3. Record main code areas changed and exact checks run with results. If checks were not run, say so; do not copy an old result as current.
4. State the next useful task and known blockers.
5. Remove stale notes, but retain unresolved work and important constraints.

Before starting a new task, inspect the current repository and `git status`; this document is a handoff, not a substitute for verifying the code. Never assume prior chat is available.

## Useful checks

Run from project root when relevant:

```powershell
./mvnw.cmd test
```

Run from `frontend` when relevant:

```powershell
npm.cmd run lint
npm.cmd run build
```

## Current handoff notes

### 2026-11-10 - Responsive devices and final V2 verification

Implemented shared responsive changes for Android/iOS/tablet/desktop browser layouts: safe-area viewport metadata/insets; dynamic viewport fallbacks; keyboard-aware dialog dimensions; measured/wrapping navbar with independently scrolling sidebar; mobile 16px inputs and 44px touch controls; reduced-motion handling; flexible long-content layouts and labeled keyboard-scrollable tables. Preserved the five primary pages and blue login design. Enlarged essential mobile chart controls/labels; heatmaps preserve grid space on short viewports and support tap-to-preview followed by tap-to-open. Geometry tests cover 320/360/390/430/600/768/1024/1280/1440/1920 CSS-pixel widths. These are automated layout inputs, not physical-device acceptance.

Reviewed phone-page lifecycle and fixed background/back-forward-cache restoration so sensitive codes are cleared and cannot silently reappear; recovery-code acknowledgement has a retry path after interruption. Production/non-loopback API fallback now uses /api instead of localhost, preventing a deployed phone from contacting its own local machine. Owner MFA and backend security behavior remain protected by the full regression suite.

Verification this task: full Maven verify passed **175 tests, 0 failures/errors, 8 opt-in live checks skipped**; frontend API/auth tests **33 passed**; preflight tests **4 passed**; frontend lint and production build with VITE_API_URL=/api passed. Release artifact inspection passes; real production environment validation remains incomplete because operator values are not present. No user backend/database restart, account provisioning, real email or public deployment occurred. Docker remains unavailable on PATH; MySQL 8.4/actual-installation restore acceptance remains open. Latest visual attempt: Chrome inventory and address-bar observation succeeded, but opening a new local preview tab was rejected because the browser URL could not be verified with enough confidence. Computer Use ended without bypass. No latest-UI rendered screenshot or physical Android/iOS acceptance is claimed; the temporary port-5179 preview was stopped.

See deploy/V2_ACCEPTANCE.md for device widths, interaction scenarios, verification evidence and remaining gates. Next: complete accessible rendered browser review and real phone/owner prompts, then production SMTP/HTTPS, actual-installation MySQL 8.4 migration/restore, Docker/hosting and provider account/display permission. V2 remains partial; V3 stays deferred.



### 2026-11-10 ? Mandatory phone verification implementation; acceptance remains partial

Implemented the approved regular-user phone flow: password-first restricted login, single-use email pairing link, dedicated user-verified platform passkey, online six-digit/30-second code screen, same-phone password plus passkey login, ten hashed single-use recovery codes, restricted lost-phone replacement, and password-plus-factor Account replacement. Phone credentials are separate from optional session-unlock passkeys. Owner Admin retains its existing mandatory authenticator MFA. No normal application session is issued by password alone; existing sessions require a new full login through the factor_completed upgrade. Code display uses a separate five-minute HttpOnly cookie, exact current server step, atomic replay protection, no-store responses, throttling and security events. The phone webpage requires internet and HTTPS outside localhost; synchronized passkeys are not claimed to identify one physical phone.

Changed areas: PhoneVerification service/controller, SecurityAccounts/session validation and revocation, AccountMail pairing purpose, security schemas/migration and account deletion cleanup; PhoneCodes, PhoneLoginStep, PhoneSecurity and authentication routing; explicit checksum migration ledger and security/protocol tests. New upgrade: db/migrations/20261110_phone_verification.sql. Review DEPLOYMENT.md before starting this build against an existing database. No running user backend/database was restarted or migrated.

Verification actually completed: compilation passed; PhoneVerificationTests **9 passed**, including software-authenticator signed registration/assertions, same-phone login, missing UV/wrong origin, browser binding, replay/concurrency, restricted recovery, expiry/revocation/reset and cooldown. MigrationLedgerTests **3 passed**. Frontend **31 tests passed**, lint passed; production build passed before the final small UI/helper fixes and needs a final rebuild. Earlier full-suite run found six old password-only-login expectations; those tests were updated. Subsequent targeted SecurityIntegrationTests **37 passed** and BrowserCsrfTests **2 passed**; a complete final Maven verify has not yet been rerun. Software authenticator tests do not count as real phone acceptance.

Isolated real-MySQL **9.7** rehearsal passed: fresh shipping schemas, pre-phone synthetic fixture upgrade, old-session factor default FALSE, retained user balance 100000.00, all three phone tables, checksum-ledger application/replay skipping, mysqldump backup and restoration with matching fixture counts/balance. This used temporary target/v2-mysql-rehearsal databases on loopback port 33307, never the user's application database. Production Compose targets MySQL **8.4**; that exact version and a restored copy of the actual existing installation still require rehearsal. The ledger is an explicit operator tool, not automatic historical-schema reconciliation.

Visual acceptance was attempted through the computer-use skill. Native app inventory recovered after one timeout and Chrome state was observed, but opening a preview tab was rejected because the current URL could not be verified. Computer Use ended without bypass. No new application screenshot or protected interaction was accepted. A temporary Vite preview on port 5179 and isolated MySQL service were stopped during cleanup.

Remaining: final full Maven verify, frontend production rebuild/release preflight, code review of credential-replacement and challenge lifecycle, real Android/iPhone-to-PC pairing/recovery and same-phone login, desktop/mobile visuals and owner Admin acceptance. Mandatory enrollment now changes the earlier regular-user password-only fallback decision: unsupported phone browsers require a supported phone/passkey platform; email/password alone cannot bypass verification. Production SMTP/link receipt, actual MySQL 8.4 upgrade/restore, Docker/hosting/domain/TLS and Upstox account/display permissions remain launch gates. Prior read-only Upstox checks returned market data but profile HTTP 401; display/redistribution authorization is not established. Do not mark V2 or deployment complete.


### 2026-11-10 - User accepted the repaired local authentication workflows (current status)

User explicitly reported "done all good all working" after the registration/mail, localhost WebAuthn origin and current-form-value login fixes. Recorded local verification email receipt, successful email verification, login with the updated password and regular-user Windows Hello/passkey workflow as complete by user confirmation. The reported login issue is closed; no further password reset or repeated setup is requested. This supersedes the pending normal-flow authentication notes below and is user acceptance, not an agent-observed device ceremony.

Marked trusted-device feature acceptance complete for the confirmed regular-user workflow. Owner Admin provisioning/MFA and console acceptance, exhaustive unsupported-device/expiry/revocation/reset cases, full-app desktop/mobile review, production mail/HTTPS, real-MySQL upgrade/restore, provider permissions and deployment remain separate pending gates; the user's statement about the current auth fixes does not certify those unrelated items. V2 is not declared production-ready.

Only PROJECT_HANDOFF.md changed in this task; no application code, accounts or credentials changed. No tests were rerun for this documentation-only update. Latest prior verification remains 37 passing security integration tests and 28 passing frontend API/auth tests, lint and production build; those are historical check results, not new runs. Next: continue the remaining owner Admin, visual and deployment acceptance work.


### 2026-11-10 - Login rejected after user-reported password change

User clarified that they changed to a new password and still could not log in; the earlier possible explanation about re-registering with a different password is not an established diagnosis and must not be repeated as fact. Asked which update route was used and whether success was shown; the user's account-specific failure remains unconfirmed. Debugger router tools were unavailable, so verification used isolated API tests rather than observing the user's runtime credentials.

AuthScreen previously submitted React state rather than the live form controls. Added `authSubmission` and named inputs so login/register/reset/MFA submit current FormData, covering browser autofill/replacement values that may not have updated React state. Passwords are preserved exactly, never trimmed or persisted; confirmation compares submitted fields. This addresses a possible stale-field failure mode, not a confirmed runtime root cause for the user's account.

Added API regressions for email-reset -> rejected old credentials -> successful new-password login -> authenticated session, and Account password change -> revoked old session -> successful new-password login. Tests include uppercase email lookup, punctuation and preserved password whitespace. All 37 SecurityIntegrationTests passed with zero failures/errors; frontend ESLint, all 28 API/auth tests and production build passed; AuthScreen whitespace check passed. Log: ignored target/password-login-regression.log. Backend application code did not change in this task; no backend restart is required for the frontend fix. No real user password, hash, token, account or email was read/changed/sent by this task. Follow-up: the user subsequently confirmed all currently discussed authentication workflows working; the reported new-password login issue is resolved by user confirmation. Owner Admin and exhaustive security edge-case acceptance remain pending.

### 2026-11-10 - User confirmed verification and passkey enrollment

User explicitly confirmed receiving verification email, successfully verifying the email and completing passkey enrollment. Marked these specific local acceptance steps complete as user-confirmed; no agent-observed enrollment, lock/unlock or Admin acceptance is claimed. Broader trusted-device/SMTP/visual launch gates remain partial.

User also reported Invalid email or password during login. Source review confirms that this response means no matching account/password pair was found; email verification does not change a password. Re-registering an existing unverified email intentionally preserves the original password, as covered by the preceding registration tests. A later signup password may therefore differ from the account's original credential; this is a possible explanation, not a confirmed diagnosis of the user's account. Use the original password or the normal Forgot password flow, keeping localhost consistent. No password, PIN, verification token or device credential was requested, inspected or changed in this task.

Explained that InvestSmart's current passkey feature unlocks a locked existing session via Windows Hello (device PIN, fingerprint or face); Sign out/revocation/expiry still requires full email/password sign-in. Remaining device acceptance: lock, use Unlock with device passkey, verify retained session and then sign-out behavior. Owner password+authenticator remains separate. Only this handoff changed; no builds/tests or account mutations were performed in this task.


### 2026-11-10 - Registration resend parity and local WebAuthn origin alignment

User reported missing registration mail despite successful explicit resend, and supplied a localhost Account screenshot with a relying-party domain mismatch. Source review found repeated signup of an existing unverified account returned accepted without queuing mail. Registration now sends a new verification action for active unverified existing accounts, preserving their password/name/account records; verified or suspended accounts are not re-registered or mailed by that path. Registration and explicit resend share the existing VERIFY quota, in addition to signup throttling. Rate checks/logging occur before acquiring the registration mutex to avoid independent-transaction lock inversion. Responses remain neutral and accounts are never auto-verified. Only the latest verification link stays valid.

Added `DevelopmentOrigin` to normalize HTTP loopback-IP public origins to `http://localhost` with the same port for AccountMail and PasskeyService. HTTPS production origins and invalid origin inputs retain their existing validation behavior. This aligns locally generated mail links, RP ID and allowed WebAuthn origin without widening allowed origins or changing production security. Local passkey setup on an IP-host page is stopped before sending a setup request with instructions to use localhost; the adapter explains local RP mismatch before invoking the device prompt. Updated local deployment example to localhost. Restart the backend for these service changes, refresh the frontend, and use localhost consistently during sign-in/setup.

Verification: 41 focused backend tests passed (four mocked-SMTP registration integration tests, two local-origin tests, all 35 security integration tests), zero failures/errors. They verify immediate initial-registration delivery invocation, repeat unverified signup without credential changes, shared mail quota, no duplicate verified-account signup mail, canonical link generation, and existing security behavior. Frontend ESLint, all 25 API/auth tests and production build passed. Full `./mvnw.cmd verify` returned exit 0 / BUILD SUCCESS: 161 tests, zero failures/errors, eight opt-in live skips; packaged JAR refreshed. Log: ignored target/registration-origin-full-verify.log. Changed tracked-file whitespace checks passed. No real signup, SMTP message, credential enrollment or Windows Hello interaction was performed by the agent. Initial signup inbox delivery and real-device acceptance still need the user's retry; a mocked SMTP send proves application behavior, not external receipt.

### 2026-11-10 - Verification link connectivity and actionable passkey cooldown

User supplied a received verification email link screenshot showing `ERR_CONNECTION_REFUSED` at IPv4 loopback, and reported too many requests during passkey setup. Read-only diagnostics found Vite listening on IPv6 loopback `::1` only; the link's `127.0.0.1:5173` was unreachable. Set Vite's development host explicitly to `127.0.0.1` (loopback only, no LAN exposure). Vite reloaded its configuration; both `http://localhost:5173/verify-email` and `http://127.0.0.1:5173/verify-email` returned HTTP 200 afterward. These were token-free connectivity checks, not account verification. The user screenshot establishes receipt of that one message; it does not establish all mail/recovery acceptance. The live `/auth/mail-status` read reported configured=true, deliveryIssue=false; no mail was sent by this task and SMTP secrets/bodies were not read or exposed.

Passkey setup retains its existing five requests per identity / twenty per source in fifteen minutes. The backend now calculates remaining cooldown from the limiting request window, returns HTTP 429 with a specific message and `Retry-After`, and exposes that safe header through CORS. The error handler preserves exception response headers. Account displays a retry countdown and disables setup while waiting. Blocked retries do not record another request or extend the window. No persistent events were cleared and restarting does not bypass the limit. Failed setup attempts from the earlier serialization bug can naturally age out; don't repeatedly retry during cooldown.

Changed Vite config, SecurityEvents, RequestCooldownException, exception response-header propagation, CORS exposed headers and Account cooldown UI. Verification: all 35 SecurityIntegrationTests passed (zero failures/errors), including rejection/retry-header/CORS/non-extending-cooldown/expiry regression; all 24 frontend API/auth tests, ESLint and production build passed. Changed tracked-file whitespace checks passed. No full backend suite or real-device passkey enrollment was performed in this task. Restart the backend to load the cooldown/header change, refresh Account, then retry once the countdown expires. Request a fresh verification link rather than reusing the token exposed in the user screenshot. Keep one local origin consistent during sign-in/passkey setup; device/Admin acceptance and the remaining launch gates stay partial.

### 2026-11-10 - Passkey options serialization fix from device acceptance screenshot

User's actual Account screenshot reported "Passkey setup options are missing" before the device prompt. `PasskeyService.Ceremony.publicKey` is a JSON string containing Yubico's `{ publicKey: ... }` browser envelope; Account/sign-in passed that string to an adapter that accepted objects only. The frontend now parses serialized options before unwrapping/decoding them. Registration and unlock regression tests use the actual serialized wire shape; malformed strings fail safely before invoking device authentication, and object inputs remain supported.

Also fixed the backend completion path: stored encrypted browser options have the same envelope and must be unwrapped before deserializing into the Yubico creation/request option classes. Both registration and assertion completion now use a shared envelope reader. Integration assertions deserialize the actual options returned by the secured endpoints. Security requirements, credential verification and one-use challenge handling remain enforced.

Verification: frontend ESLint, all 24 API/auth tests and production build passed. Focused backend passkey integration command (`SecurityIntegrationTests#passkeyEnrollmentIsPlatformBoundAndCannotReplaceAdminMfa+lockRequiresAOneTimePasskeyAssertionOrFullSignOut`) returned exit 0 / BUILD SUCCESS with two tests, zero failures/errors. Full backend suite was not rerun for this localized parser fix. Log: ignored target/passkey-options-fix.log. No Windows Hello prompt was automated and no credential was enrolled by the agent. Restart the backend to load its completion-parser fix, refresh the frontend, then retry setup and complete the device prompt personally. Device/lock/unlock/Admin acceptance remains partial until observed; fixing this error does not establish end-to-end acceptance.

### 2026-11-10 - Native browser acceptance attempt (partial; authentication handoff required)

Read the computer-use skill and its guidance/confirmation policy. The browser connector reported unavailable and the initial native inventory timed out, but the documented native recovery succeeded. Selected the single returned Chrome window and verified its URL from accessibility/address-bar state before interacting. No URL safety rejection or security warning was bypassed. Both local servers were listening on 8080/5173. An existing regular-user session was initially present; no credentials were read from storage or entered by the agent.

Observed actual rendered screenshots: Dashboard and Markets at maximized desktop and 400px responsive width, Account at desktop, and Login at desktop/400px. Confirmed visible navigation links, market tabs, loaded quote/index cards, portfolio summary/empty holdings, Account passkey enrollment entry and session details, and the blue split desktop/stacked mobile Login layout. The 400px views inspected showed usable controls. An incidental approximately 308px pane showed index price/change crowding; narrow-screen index-card layout needs follow-up before full mobile acceptance. This is a limited visual pass, not full-app/mobile-device acceptance; heatmaps, chart themes/dialogs, Portfolio/Orders/IPOs/Bonds/Options details and Admin have not been comprehensively observed in this run. Desktop view was restored and DevTools closed at the end of the observed portion.

The browser session later returned to `/login`; the cause was not established. No passkey was enrolled and no authenticator/security prompt was automated. Account initially offered Set up passkey unlock. User action is required to sign in again, personally enroll/use the platform passkey, verify lock/unlock and sign-out behavior, and sign in to the owner Admin using its authenticator. The skill explicitly prohibits automating user authentication dialogs or changing in-app security settings. The owner console and its five sections have not been visually reviewed in this session; existing automated test results are supporting code evidence only. Do not mark the passkey/Admin acceptance items complete from those results.

Only this handoff changed in this acceptance attempt. No application fixes, builds/tests, account changes, orders, session revocations, password changes, owner bootstrap or email deliveries were performed. Next: user completes normal sign-in/device prompts and supplies an owner-authenticated browser session; resume the remaining page/dialog review and record each observed pass. Keep the three broad acceptance items partial until their actual remaining checks succeed.

### 2026-11-10 - NIFTY options and equity/option conditional paper orders

User expanded scope to NIFTY 50 CE/PE paper trading and selected limit/stop-loss orders as the next missing trading feature. Added an Options tab under Markets, Portfolio and Orders, plus a NIFTY chart link. Upstox contract/chain APIs provide expiry, strike, CE/PE type, lot/freeze quantities, LTP, bid/ask depth and open interest; invalid/foreign contracts and missing prices do not become tradable. Dates/lot sizes are not hardcoded. New authenticated APIs are under `/options` and `/orders/conditional`.

Options support premium-funded long buys and selling owned contracts only, using market, limit and protective sell stop-market orders. No naked writing/margin or futures. Fills require fresh fetched ask/bid depth sufficient for the full quantity; there are no partial fills or LTP fallbacks. Stop triggers use executable bid for options and listing quote for equities. Shared transactional user-row locking coordinates equity, options, funds, IPOs and reservations. Request IDs deduplicate accepted conditional/option submissions; pending buy cash and sell units are reserved, cancellation refunds once, and normal equity sells cannot spend reserved shares. Equity tickets offer Limit/Stop-loss Day orders; filled conditional orders enter ordinary equity history and pending/cancelled/expired entries remain in Orders. Deleted listings remain visible in pending history and are cancelled/refunded by processing.

The single-instance worker polls bounded, fairly rotated batches on a 30-second schedule; provider delays/backlogs can delay checks and missed ticks are not reconstructed. Equity day orders expire at 15:30 IST; option pending orders expire with their contract. Long option expiry settles after 18:00 IST using the exact expiry-day NIFTY daily close as a disclosed educational cash-settlement proxy, not the official settlement price. Missing dated closes leave settlement pending; later quotes/zero substitutions are forbidden. Expired unsettled option value and aggregate portfolio valuation remain unavailable. Option costs, saved bid marks, realized/unrealized P&L and all cash reservations feed portfolio totals; concentration insights still describe equity holdings. Quote retrieval times identify saved snapshots, not guaranteed exchange-live timestamps.

Updated `OptionMarket`, `OptionTrading`, `OptionController`, `OptionJobs`, `ConditionalOrders`/controller, equity execution limit guards/share reservations, portfolio DTO/enrichment, account-deletion cleanup, SQL baselines/startup validation, frontend option desk/tickets/orders/portfolio, README and deployment notes. Existing managed databases must rehearse/apply `20261110_paper_options.sql` before this build; no migration was run against the user's database. Fresh baselines include all three new tables. The trading worker can be disabled with `investsmart.options.scheduler.enabled=false`; tests disable it. Retained legacy service constructors for existing isolated tests while Spring injects the full runtime dependencies.

Verification: final `./mvnw.cmd verify` returned exit 0 / BUILD SUCCESS: **154 tests, zero failures/errors, eight opt-in live skips**, with packaged JAR. Provider, option-account, equity conditional-order and schema tests cover identity/depth failures, price guards, reservations, duplicate/cancel behavior, concurrency, stop gaps, ownership, deleted listings, pending expiry refunds, positive call settlement and zero-payout put settlement. Frontend ESLint, all **22** API/auth tests and production build passed; all four release-script tests and changed tracked-file whitespace checks passed. Logs: ignored `target/trading-v2-final-verify.log`. No backend/frontend listeners were present on 8080/5173 when checked. No authenticated live option API request, real trade, inbox delivery, real MySQL upgrade or browser visual acceptance was performed.

Remaining scope: active-account derivatives data/display permission, real-MySQL upgrade/restore and browser acceptance for all new flows. Brokerage/taxes, partial fills, option shorting/margin, futures, OCO/brackets and other index option underlyings are not implemented. Existing external V2 launch gates remain pending; V3 remains deferred.

### 2026-11-10 - V2 deployment preparation and missing listing migration

Added `deploy/Dockerfile.backend`, `Dockerfile.web`, `compose.yaml`, `Caddyfile` and a restrictive root `.dockerignore`. The bundle builds Java 21 and the frontend with `/api`, serves SPA deep links through Caddy HTTPS, keeps database/backend ports unpublished, waits for health checks and retains database/certificate volumes. Backend runs as an unprivileged user with a read-only filesystem and writable temporary directory. Only MySQL receives its separate root password; the backend receives explicitly selected runtime settings, and the web service receives only the public origin. A dedicated proxy address is trusted for client attribution; change the address/subnet and backend setting together if they conflict with the host network. No infrastructure or domain was provisioned.

Updated the private environment template (database root password and deliberate owner selector), README and DEPLOYMENT.md with empty-volume initialization versus existing-database migrations, quiet Compose validation, image builds, owner bootstrap, backups and release acceptance. The Dockerfiles skip backend tests during assembly; verify the exact checkout before release. Image tags must be reviewed/pinned for deployment. Runtime deployment is still partial, not complete.

Added the missing nullable unique stock instrument-key forward migration and an isolated H2 upgrade regression checking row preservation and rejection of duplicate listing identities. Existing installations must inspect the column and constraint first; the script must not be blindly replayed.

Verification: Compose YAML parsed with SnakeYAML and expected services/build files/private-port configuration checked; all four release-script tests passed. Focused `./mvnw.cmd -Dtest=FreshSchemaTests test` returned exit 0, with four tests passing, including the new isolated H2 migration regression. Official Windows Caddy downloaded to ignored target for validation: `caddy validate --config deploy/Caddyfile --adapter caddyfile` returned exit 0 with a placeholder HTTPS origin (no server started/certificate issued); config was formatted with `caddy fmt`. Its redundant-forward-header warning is expected because the explicit assignment documents the direct-client proxy boundary. Changed tracked-file whitespace checks passed. Docker is not installed, so image builds, Compose semantic validation, actual MySQL execution/network isolation and certificate issuance were not tested.

Also fixed Account's successful lock transition: clear frontend authentication immediately after `/auth/lock` succeeds so protected content leaves the screen and sign-in can offer the existing passkey unlock flow. The server session stays locked and retained. Login already supports unlocking; `/unlock` redirect is compatible with that flow. Frontend ESLint, all 22 API/auth tests and production build passed. Real authenticator/browser acceptance is still pending. Earlier notes claiming the passkey UI was removed do not describe the current checkout, which exposes it in Account and sign-in.

Next: run this bundle on an isolated Docker host, rehearse real-MySQL upgrade and backup restore, then finish SMTP receipt/link checks, intended-owner verification/bootstrap/MFA, desktop/mobile acceptance, provider display permissions and actual hosting/TLS deployment. V3 remains deferred.

### 2026-11-09 - V2 queued action-mail validity

Resolved the remaining mail finding from the November 4 review. `AccountMail` transactionally links verification/reset messages to purpose and a token fingerprint in `mail_action_links`. Delivery checks the unused/unexpired action, active account and matching recipient before SMTP; invalid messages and their failure records are deleted. Verification mail requires the account to remain unverified. Legacy pending action messages without links are discarded; request fresh links after upgrade. Non-action deletion notices retain their delivery behavior. This checks validity immediately before submission; SMTP submission is not atomic with subsequent action consumption or remote inbox delivery.

Updated runtime/fresh security baselines, managed startup table validation and `DEPLOYMENT.md`. Existing managed databases need `20261109_mail_action_links.sql` before the new build. The outbox foreign key cascades link cleanup during resend, account deletion and age cleanup. No migration was applied to a running user database.

Verification: focused `./mvnw.cmd -Dtest=SecurityIntegrationTests,FreshSchemaTests test` passed 37 tests with zero failures/errors. New coverage checks obsolete/legacy mail suppression, failure/link cleanup, valid VERIFY/RESET delivery and deletion-notice preservation using a mock SMTP sender. Full `./mvnw.cmd verify` returned exit 0; reports show 131 tests, zero failures/errors and eight opt-in live skips, with a refreshed packaged JAR. Log: ignored `target/v2-mail-verify.log`. Security-baseline whitespace check passed. Frontend unchanged; its checks were not rerun in this task.

Next: external V2 acceptance gates remain: SMTP inbox/link receipt, isolated real-MySQL upgrade/restore including this migration, owner verification/bootstrap/MFA, desktop/mobile acceptance, provider display permissions and hosting/TLS. The three static authentication/mail findings in the November 4 review now have code fixes; construction/navigation findings are superseded by the November 9 entries. V2 is not yet release-ready. No real mail, account provisioning or public deployment was performed.

### 2026-11-09 - V2 continuation: MFA revocation and navigation

This entry supersedes the corresponding startup/navigation and MFA findings in the November 4 review. The current `LearningAssistant` already has `@Autowired` on its injection constructor; no constructor edit was needed. Restored the settled five-page V2 navigation and removed the Learning route/import from `App.jsx`, preserving the deferred Learning implementation files and backend for later V3 review.

`SecurityAccounts.revokeAll` now acquires the user lock in a transaction and invalidates pending MFA_LOGIN/MFA_SETUP actions, clearing enrollment secrets together with session revocation. MFA completion rechecks purpose, unused state and expiry after acquiring locks. Added integration coverage for password reset invalidating both unfinished enrollment and pending enrolled-admin login, without issuing a session cookie.

Verification: frontend ESLint, all 22 frontend API/auth tests, production build, and all four release-script tests passed. Backend `./mvnw.cmd -q verify` produced fresh Surefire reports: 129 tests, zero failures/errors, eight opt-in live skips; all 32 security integration tests passed. It produced a repackaged JAR but the redirected wrapper invocation returned exit 1 without a Maven error in its log, so this is not recorded as an unqualified successful verify command. Follow-up `./mvnw.cmd -DskipTests verify` returned exit 0 and BUILD SUCCESS, confirming packaging. Logs are ignored under target/v2-continuation-final.log. Changed tracked App.jsx whitespace check passed.

Next: link queued verification/recovery mail to action validity and suppress used/expired action mail before sending; add expired-recovery regression coverage. SMTP receipt, MySQL migration/restore, owner provisioning, browser/device acceptance, provider permissions and public deployment remain unverified. No running user app was stopped, no account was provisioned, and no external message was sent by this task.


### 2026-11-04 — Whole-project review (latest authoritative status)

Reviewed backend controllers/security/services, frontend routes and authentication, deployment configuration/baselines, and available automated checks. This was a source/build review, not exhaustive runtime, penetration, provider, inbox or visual acceptance. Only this handoff was edited; existing application changes were preserved, no running user services were stopped, and no accounts or financial records were changed. **V2 is not currently release-ready. Older passing test counts below are historical, not the current result.**

Current verification:

- `./mvnw.cmd -q verify`: **FAIL**, 128 tests reported: 64 passed, 56 errors, 8 opt-in live skips, zero assertion failures. Application-context failures originate in `LearningAssistant`: Spring reports no default constructor (`NoSuchMethodException LearningAssistant.<init>()`), with multiple constructors present and the intended injection constructor not selected. This also prevents the fresh-schema and security integration contexts from running successfully; their errors do not establish independent schema/security defects. See ignored `target/project-review-backend.log` and Surefire reports. Compilation completed, but this run did not reach successful release packaging.
- Frontend `npm.cmd run lint`: PASS. `node --test src/api/*.test.mjs src/auth/*.test.mjs`: **21 pass / 1 fail (22 total)**. `navigation.test.mjs` expects five destinations, while `MAIN_PAGES` now includes `/learning` as a sixth. Decide whether to retain the newly added destination or restore V2's five-page scope before reconciling the test; do not change expectations merely to hide a scope change.
- Frontend `VITE_API_URL=/api npm.cmd run build`: PASS, no bundle-size warning. This verifies bundling, not browser functionality.
- `node --test scripts/*.test.mjs`: **4/4 PASS**. Production credentials, live preflight, inbox receipt and public deployment were not verified.

Implementation inventory and corrections to earlier assumptions:

- Core market/chart/watchlist, heatmap, portfolio/funds, paper orders, IPO practice and bond discovery code remains present. Original blue split login styling remains present; current visual acceptance is outstanding.
- Owner Admin has Overview, Users, Security, Operations and Audit. In addition to user moderation/session/reset/resend/balance/deletion controls, Operations now exposes provider-backed IPO/bond availability overrides, IPO timeline overrides and guarded settlement retry. This is **not** unrestricted manual listing creation. `AdminHealthStore` persists runtime health to `admin_runtime_health`; do not describe all telemetry as restart-only. Security alerts remain in-app; external critical-alert notification is not implemented.
- Registration verification, ordinary email/password sign-in, recovery and trusted-device WebAuthn lock/unlock are implemented. There is **no application-managed four-digit PIN feature**. Platform authentication may offer the device's own unlock method; actual device/browser acceptance remains pending. Owner/admin password plus authenticator remains required.
- Learning UI, authenticated `/learning/chat`, optional portfolio/market/news context, consent, rate limiting and configurable external-model integration now exist, despite the older V3 checklist marking everything unstarted. Without AI configuration the API returns 503. This implementation is not accepted V3, has no dedicated chat tests in the current test tree, and currently introduces the startup blocker above. Reconcile V2/V3 scope explicitly before release.
- Fresh SQL baselines exist in `deploy/mysql-init/001-app-schema.sql` and `002-security-schema.sql`, with H2 schema-validation tests. No Compose/Docker/Caddy deployment files exist in the current checkout; do not assume the previously discussed portable deployment bundle was completed. Real MySQL upgrade/restore rehearsal remains outstanding.
- The user supplied an intended owner email in chat. Ownership verification and explicit bootstrap/MFA enrollment remain unconfirmed; do not copy the private address into tracked examples or infer that an owner account was provisioned. The older statement that no email was supplied is superseded.

Security follow-up from static inspection (not exploitation or runtime verification):

1. **High priority:** `SecurityAccounts.revokeAll` revokes sessions/locks but does not invalidate pending `MFA_LOGIN`/`MFA_SETUP` actions. Password reset/change can therefore leave previously issued authenticator challenges usable. Invalidate pending authentication challenges atomically with password/session revocation under the account lock; add regression coverage, particularly for unfinished admin enrollment.
2. `completeMfa` checks expiry before acquiring the user lock, but the locked action re-read checks only `used`. Recheck purpose, unused state and expiry after lock acquisition to avoid accepting a challenge that expired while waiting.
3. `AccountMail.deliver` selects pending mail without verifying that its verification/reset action remains unused and unexpired; the scheduled cleanup occurs after delivery and uses a generic 24-hour age. Link queued action mail to token validity and skip obsolete/expired messages before sending, preserving non-action notification mail. Add a regression for expired recovery mail.

Recommended next work, in order: fix the LearningAssistant construction/startup failure; decide the Learning navigation/release scope; fix and test the authentication/mail concerns above; rerun full verification and packaging; then complete SMTP receipt/link checks, isolated MySQL upgrade and restore, owner MFA setup, device/desktop/mobile acceptance, provider display permission and hosting/TLS setup. No new admin pages are necessary to resolve these release gates.

**2026-11-04 — Local SMTP wiring:** The default/local profile now maps the documented `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_FROM`, and `PUBLIC_URL` variables to Spring mail, sender and WebAuthn origin settings, with authenticated required STARTTLS and bounded timeouts. `DEPLOYMENT.md` documents the IntelliJ run-configuration setup and private local properties. No credentials were available or added, so actual SMTP connection and email receipt remain unverified. Without SMTP, registration verification and password-recovery email are unavailable; existing verified accounts can still sign in.

**2026-11-04 — Local verification link CSRF failure:** Screenshots showed registration accepted and a verification link opened, but the verify action returned 403. The frontend default API URL was hardcoded to `localhost`, even when the browser/link used `127.0.0.1`; this can separate the CSRF cookie from the frontend origin. The local API base now follows the browser hostname for localhost/127.0.0.1 while preserving explicit `VITE_API_URL`. Added unit coverage. Verification: dummy-token POST from `127.0.0.1` passes CSRF and reaches token validation (400 rather than 403); frontend tests pass 20/20, lint and production build pass; backend CSRF integration tests pass. Do not reuse the link exposed in the screenshot; request a fresh verification email now that the origin mismatch is fixed.

**2026-11-04 — Local registration request failure:** The local browser used `http://127.0.0.1:5173`, while the development CORS default allowed only `http://localhost:5173`; the CSRF request was therefore rejected before registration. Both loopback development origins are now allowed by default. Verified CSRF GET returns 200 and a validation-only registration POST reaches the backend and returns 400 with CORS headers; no account was created by this check. Local SMTP is still unconfigured, so registration can queue a verification message but delivery/sign-in cannot be completed until an operator configures SMTP. Production CORS remains explicitly configured by `investsmart.cors.origins`.

**2026-11-04 — Verified-email and trusted-device authentication:** Registration now sends an immediate delivery attempt for a 24-hour verification link; resend invalidates earlier links, recovery links expire after 30 minutes, and normal login never re-sends verification. Unverified users receive no session. Delivery failures are safely recorded and surfaced with operator settings/link guidance; accounts are never auto-verified. No SMTP receipt was verified. Regular verified users can optionally enroll platform WebAuthn passkeys with required user verification and unlock only a locked, still-valid session. Only credential IDs, public keys and non-secret ceremony metadata are stored; browser/device biometrics remain local. The relying party advertises Java 21-supported WebAuthn algorithms. Lock and sign-out are explicitly distinct. New devices, expired/revoked sessions, password resets and suspended-account reactivation require full email/password sign-in. Admin password plus authenticator MFA remains unchanged. The blue split login design was preserved.

Verification: `./mvnw.cmd -q test` passed **116 tests, zero failures/errors, 8 opt-in live checks skipped**; 20 security integration tests include verification gating, safe mail failure, passkey registration policy, single-use unlock challenge, locked-session logout/revocation, expiry messages and admin MFA protection. Frontend `node --test src/api/*.test.mjs src/auth/*.test.mjs` passed **18 tests**; `npm.cmd run lint`, `npm.cmd run build`, and the IDE project build passed. Starting the local application initialized the security schema; reconnecting and refreshing the IDE's MySQL schema metadata resolved the `PasskeyService` SQL inspections. SMTP delivery, real device biometric ceremony, isolated production-migration rehearsal and browser/mobile acceptance remain unverified; no account or financial record was changed by this task.

Next: configure SMTP and exact HTTPS `PUBLIC_URL`, verify real receipt and verification/reset link destinations, rehearse `20261104_trusted_device_unlock.sql` once on an isolated MySQL copy, then test enrollment/unlock and fallback with a supported platform authenticator. Review desktop/mobile browser behavior before launch.

**2026-11-03 — Continued deployment preparation in Default mode:** The user's screenshot referred to the earlier request for owner email, SMTP and hosting information, rather than a new application error. Added an empty provider-neutral production environment template, private environment-file ignore rules, a read-only release preflight, four tests for valid/incomplete/redacted configuration and missing artifacts, and usage instructions. Built the production frontend with `VITE_API_URL=/api`; normal dev-server defaults and the restored blue login presentation remain unchanged. The preflight inspects the existing backend JAR and frontend bundle without starting services, sending mail, connecting to databases or changing accounts.

Verification: `node --test scripts/check-v2-release.test.mjs` passes **4/4**; production frontend build passes with no bundle warning (initial JS 365.18 kB). Artifact-only preflight reports **no failures**. Full preflight exits **1 as expected** because production process-environment settings have not been supplied; it deliberately does not load development properties. Git checks confirm `deploy/production.env` and `frontend/.env.local` are ignored, while the example template is not. Relevant tracked-file diff check passes. Backend tests were not repeated for tooling/docs/ignore-rule changes; the earlier 101 backend passes and 8 live skips remain historical results.

Asked for the intended owner email and whether mail/hosting services exist or help choosing is needed. No response is recorded yet; do not infer ownership from old test emails. SMTP delivery, owner enrollment, actual MySQL rehearsal, browser acceptance, provider permissions and public deployment remain open. No live account, service configuration or running user process was changed. V3 remains deferred.

**2026-11-03 — Restored the preferred login appearance:** Compared the current page with the original tracked Login.jsx/Login.css. Restored its blue brand panel, Learn. Invest. Grow. tagline, right-side 390px form, original blue action color and mobile stacked layout through scoped Login.css and presentation changes in AuthScreen.jsx. Preserved all existing cookie login, verification, recovery, MFA enrollment/challenge and single-use recovery-code behavior. Registration and other auth pages retain their current layout; Account/Admin styles are unaffected. Sign-in errors, loading states, accessible account-help links and consistent 6px controls remain available.

Verification for this appearance-only change: frontend lint and production build pass, with no bundle-size warning (initial JS 365.20 kB). Backend tests were not rerun because backend/authentication behavior did not change. No browser visual acceptance was claimed; the existing browser acceptance limitation remains. Checked mail/public-URL property names without printing secret values: SMTP/sender configuration is still absent from the checked local properties. No owner account or mail/deployment settings were guessed or modified.

**2026-11-03 — Interrupted V2 release verification completed:** Fresh `./mvnw.cmd -q verify` succeeds with **101 passed, zero failures/errors, 8 opt-in live checks skipped (109 total)**, including all **19 security/CSRF/non-web bootstrap tests**. Fresh frontend tests pass **15/15**; lint and production build pass with no bundle-size warning. Inspected the packaged `target/InvestSmart-0.0.1-SNAPSHOT.jar`: local properties/YAML configuration is excluded; production configuration and owner bootstrap class are included. Incremental packaging can retain the existing artifact timestamp when application inputs are unchanged; verification used the current source and completed successfully.

Reconciled feature completion versus launch acceptance in the checklist. README/DEPLOYMENT.md now explain local owner setup with an explicit external configuration file, since the JAR intentionally excludes it. No application code changes were needed for this follow-up; no account records were changed or application processes restarted. Diff check still reports only the pre-existing blank line at EOF in `test.http`.

Remaining launch gates: actual SMTP delivery, a verified owner email and authenticator enrollment, MySQL upgrade/restore rehearsal, desktop/mobile acceptance, active Upstox capabilities/display permission and public hosting/domain/TLS. SMTP and owner details have not been supplied; do not guess them or bypass verification. No new browser attempt or live-provider request was made in this follow-up. The earlier browser safety rejection remains an unresolved visual-acceptance limitation. V3 is deferred until V2 acceptance.

**2026-11-03 — V2 UI polish, account security and owner administration:** Implemented the approved public-signup/review-and-suspend/inbox-alerts/authenticator plan before V3. Dashboard now has moderately larger readable text and a compact index strip; Markets keeps its larger index cards. Shared corner/button/input styles, restrained hover states, neutral panels and reduced starter CSS apply across pages. Charts and Admin are lazy-loaded; the final frontend build has a 364.62 kB initial JS chunk plus 182.20 kB Charts and 11.05 kB Admin chunks, without the former >500 kB warning.

Completed the interrupted bond work: eleven dated official reference rows, validated optional external CSV overlay, Verified terms filtering and coverage counts. Fixed the stale assertion and tested invalid/duplicate/older overrides. Unknown terms remain unavailable; reference coverage is not a recommendation or a yield calculation.

Security now uses JWT cookies backed by `auth_sessions`, server-side account/owner checks and cookie/header CSRF. Removed legacy generic user/auth services and entity-based user APIs; order/watchlist writes return safe DTOs. Old bearer tokens are rejected and removed from browser storage. Email verification/recovery uses hashed one-use tokens and encrypted queued mail. Password changes revoke sessions. Account & security supports session review/revocation. User suspension uses the same account lock as financial writes; scheduled IPO accounting continues.

Admin has Overview, paginated Users/Alerts/Audit, read-only portfolio/trade/IPO review, reasoned suspension/reactivation/session revocation, recent password+MFA confirmation and audit records. Only an explicit verified-email non-web bootstrap populates `owner_admin`; an old ADMIN field alone cannot enroll/access Admin. TOTP uses six RFC 6238 vectors, monotonic counter checks and hashed single-use recovery codes. Failure events persist independently of rejected transactions. Configurable login/source/MFA/access-denial rules create deduplicated/reopenable inbox alerts; normal market/funds/provider failures are not classified as abuse. Network details are masked and forwarding is trusted only for configured proxies.

Added production configuration, the forward account-security migration, rerunnable security schema, minimal `/health`, and DEPLOYMENT.md covering SMTP/secrets, HTTPS/proxy/CSRF, backups, MySQL upgrade rehearsal, bootstrap and acceptance. Default local schema initialization is convenience only; production requires managed schema and validation. Existing records are retained. First deployment is one backend instance; add distributed mail claiming before replicas.

Verification: final `./mvnw.cmd -q test` passes **100 tests, zero failures/errors, 8 opt-in live checks skipped (108 total)**. The 18 security tests cover cookie login/logout and real CSRF headers, legacy bearer rejection, cross-user/admin access, forced registration roles, single-use verification/reset, concurrent reset consumption, owner bootstrap/legacy-role rejection, MFA enrollment/replay/recovery/cooldown, persistent alerts/reviews, suspension/reactivation and concurrent suspension-versus-withdrawal. Bond override/filter coverage passes. Frontend `node --test src/api/*.test.mjs` passes **15 tests**; final lint and production build pass without bundle-size warnings. No live provider check was rerun in this task. Real CSRF cookie/header tests use a separate H2 context because Spring's `csrf()` helper replaces the repository in shared MockMvc tests. Diff checking retains only the pre-existing EOF blank line in `test.http`; do not print its existing token-containing content to diagnose whitespace.

Browser acceptance is **not complete**: browser-host discovery failed; native Chrome was found, but opening a separate preview tab was automatically rejected because its URL could not be verified. Stopped all further UI automation. Temporary loopback fixture servers on 5175/8181 were stopped and the fixture script removed. No user app process was stopped/restarted, owner account promoted, real email sent or user financial record modified by this task. Source changes require restarting the user's backend/frontend before review.

Next: configure and verify SMTP privately, apply/rehearse migrations on a database copy, select the verified owner via the documented CLI, enroll MFA/save recovery codes, perform desktop/mobile acceptance and resolve active Upstox account/display permissions, then deploy V2. V3 remains deferred. No hosting/domain or production permission values were guessed; no public deployment was performed.

**2026-11-03 - Local port conflict:** A previously agent-started Vite instance occupied 5173, causing a second frontend to fall back to 5174; a running IntelliJ InvestSmart instance occupied 8080. At the user's request, stopped the verified InvestSmart Java listener and both project Vite listeners to release 8080/5173/5174. Set Vite `server.port=5173` and `server.strictPort=true` so future collisions produce an explicit error instead of silently switching away from the backend's allowed frontend origin. TCP verification confirmed all three ports free; importing the Vite config confirmed both settings; config diff check passed. No application tests were rerun for this configuration-only change. Leave these ports free for the user's own IntelliJ/backend and `npm run dev` launches; the runtime PIDs in the earlier note are historical.

**2026-11-03 - IPOs, bonds and one-screen heatmap:** Implemented the authorized extension described in V2 E above. Kept five main destinations; IPOs/Bonds are Markets tabs with accessible native-dialog detail drawers and per-user saved interests. Added Orders IPO applications, Portfolio reserved/total cash and unlisted cost, shared account refresh notifications, application idempotency/refunds, and a startup/hourly catchup job. No real provider order/payment APIs are called. The simulator is an overall-subscription educational proxy; it is not a retail probability forecast. Applying for more lots does not improve its probability. Debt discovery is separate from equities; verified reference coverage is explicitly limited.

Heatmap layout fills a measured viewport using equal-area cells without invented market-cap weights, defaults to NIFTY 50, supports fullscreen and retains URL filters on chart return. Removed duplicate graph index strip while preserving sidebar indices/attribution. Scoped navbar CSS so it no longer overrides page tabs; mobile sidebar remains a drawer instead of consuming the heatmap's viewport. Added README setup, simulation/accounting rules, data sources and verification commands.

Verification: final `./mvnw.cmd -q test` passes **81 tests, zero failures/errors, 8 opt-in live tests skipped** (89 total). New coverage includes provider mapping/failure/staleness, debt separation/reference coverage, authenticated ownership, hidden draw, reservation/refund/allotment timing, listing cost reconciliation, startup BSE-only catchup, duplicate apply/cancel and concurrent IPO-vs-withdrawal/equity-order/settlement races. `node --test src/api/*.test.mjs` passes **15 tests**, including desktop/phone heatmap geometry and IST IPO window/minimum quantity. Frontend lint/build pass; existing >500 kB bundle warning remains. Diff check only reports the pre-existing EOF blank line in `test.http`.

Read-only live run `./mvnw.cmd -q '-Dinvestsmart.live-check=true' test` had **84 passes and 1 failure** before final additional concurrency/catchup tests were added. **7 of 8 live checks passed**: four IPO lifecycle categories/details, government/corporate bond discovery/reference, all 50 NIFTY prices in one page, index/Infosys quotes, quote persistence/cache, all NIFTY/SENSEX chart ranges and exchange statuses. The separate `/v2/user/profile` capability probe returned **401**. Market/IPO reads worked, so do not label the token entirely expired or claim account capabilities verified. Account-profile/permission checks and display/redistribution terms remain unresolved; no profile or secrets were exposed. All live persistence used isolated H2, not the user's database.

Runtime: backend restarted on **8080** with the local profile (PID 3068); Vite runs at **http://localhost:5173** (PID 18196). Frontend `/heatmaps` returned HTTP 200; unauthenticated IPO applications returned expected 401. Local schema update created the new tables without deleting account records. No real account transaction was performed.

Browser review was attempted again through computer use: app inventory and browser host were unavailable. Visual/fullscreen/mobile interaction acceptance remains pending despite geometry/build/API tests. Next: review the app visually, verify Upstox profile/display permissions, extend official bond reference coverage, then V3 sourced context/news. Production authorization hardening, managed migrations and deployment remain unfinished.

**2026-11-02 — V2 consolidation and verification:** Reduced the sidebar from eight entries to **Dashboard, Markets, Heatmaps, Portfolio, Orders**. Moved Watchlist and Funds into reusable panels inside Markets/Portfolio tabs, retained virtual deposit/withdraw, and added order search/side/status filters. Removed duplicate Stocks, Stock Details, old Market Details/chart pages and their unused components/styles. Legacy routes use replacement redirects; stock-ID routes resolve their instrument key before opening the canonical chart. Company/chart links carry listing identity and a return destination. Dashboard now previews the user's actual holdings. Shared account loading protects against old responses and loads saved values before slow quote refreshes. Portfolio uses listing metadata, supports unavailable prices without fake zero values, and obtains a consistent read transaction. Funds writes use the same user lock as order writes; no production account records were removed.

**Virtual funds layout:** The Funds tab places a paper-trading guide beside the add/withdraw controls on wider screens to use the previously empty space; the guide stacks below the controls on narrower screens. It clarifies that the balance is simulated and explains each action.

The add/withdraw panel also includes clickable ₹1,000, ₹5,000, and ₹10,000 amount shortcuts plus concise amount validation guidance to make its lower area useful.

**Stock search polish:** Hid the browser's duplicate native search-clear glyph and gave the explicit Clear control consistent spacing, width, and subdued styling in both the Markets search and chart-terminal Add stocks dialog. Clear continues to reset results and return focus to the search field.

Reference review used official Kite Marketwatch/Portfolio/Funds documentation, Upstox Pro Web and TradingView Heatmaps documentation. Applied the compact watchlist/chart workflow while retaining the separately requested Heatmaps shortcut. The app remains an educational paper-equity product; advanced broker products were not added.

Verification: `./mvnw.cmd -q '-Dinvestsmart.live-check=true' test` passed **66 tests, zero failures/errors/skips**, including **4 opt-in live checks** using configured local Upstox credentials and an isolated H2 database. Live checks confirmed four index current/previous-close values; NIFTY/SENSEX history for 1D, 1W, 1M, 6M, 1Y; exact NSE/BSE Infosys quotes; stored quote refresh and cache skipping; and both exchange statuses/guards. No live account trades, deposits or withdrawals were performed. H2 tests include concurrent withdrawals (only one succeeds), missing-price/zero-quantity portfolios, and authenticated wallet/portfolio/order API behavior. Live tests are skipped by default and explicitly enabled with the flag above. `node --test src/api/*.test.mjs` passed **13 tests** (redirects, account response races, independent price refresh, graph watchlist, listing identity, order validation/duplicate clicks). Frontend lint/build pass; the existing >500 kB Vite chunk warning remains. Diff check only retains the pre-existing EOF blank line in `src/main/java/com/example/investsmart/test.http`.

Runtime: started/restarted the local backend on **8080** and Vite frontend on **5173**; both were left running for review at `http://localhost:5173`. HTTP checks returned frontend 200 and unauthenticated account API 401 with the expected localhost CORS header. Local credentials were not copied into source, messages, or handoff. Browser visual review could not run because the browser access host is unavailable; mobile, tab Back/refresh interactions, and visual chart/order-window checks remain pending. Active-account display/redistribution permission cannot be inferred from successful API access and remains a pre-deployment check. V3, deployment, admin hardening and the production migration framework were not started. Earlier notes below describe superseded page layouts and historical results.

**2026-11-02 — Graph workspace, exchange identity, and chart orders:** Completed the compact four-index/watchlist sidebar, newest-three preview, View all, selected-instrument price/range/details, + Add stock dialog, and localStorage light/dark preference. Canvas/grid/axes use `applyOptions` so theme/order changes preserve chart zoom and timeframe. Added shared `TradeControls`/`TradeOrderTicket` for graph and Stock Details: Buy/Sell, NSE/BSE selection, quantity, listing-specific quote/holdings, available cash, estimated total, success/error states, and duplicate-click suppression. Unknown network outcomes direct users to Orders instead of resubmitting. Index charts do not offer orders. Full Watchlist now uses the same immediate membership/independent price loader as the graph.

Backend additions: `EquityCatalogService`, exchange/ISIN stock and watchlist metadata, `GET /market/listings?instrumentKey=&symbol=`, optional equity `instrumentKey` parameters on quote/history APIs, NSE/BSE import validation, key-based quote-refresh mapping, and one company watchlist upsert serialized through the user lock. Existing symbol routes default to NSE. New daily cache rows use instrument keys in the existing symbol column; legacy NSE symbol caches remain readable and are never used for BSE. Order execution validates exchange status and matching live quote before balance changes, using holdings keyed by stock ID. `StockMetadataBackfill` retains existing IDs and infers known NSE metadata; `src/main/resources/db/migrations/20261102_stock_listings.sql` is a once-only forward script for managed deployments, not an automatically installed migration framework. Existing unrelated worktree changes were retained.

Verification: `./mvnw.cmd -q test` passed **57 tests**, including new BSE quote identity, equity catalog/series, company watchlist replacement, BSE cache separation, execution price, cash/holdings rejection, and closed-market tests. `node --test src/api/*.test.mjs` passed **8 tests**; frontend lint and production build passed. Vite retains its >500 kB chunk warning. Diff check only retains the pre-existing EOF blank line in `src/main/java/com/example/investsmart/test.http`. Public NSE catalog access succeeded during inspection; no authenticated live Upstox request or order was performed. Neither app was listening on 8080/5173 during verification. Windows computer-use browser review stopped because it could not verify Chrome's URL before opening the isolated preview; desktop/mobile visuals, theme/zoom interactions, and authenticated live flows remain unverified. Temporary fixture preview files were removed and its server stopped. Next: start/restart the apps, verify graph Buy/Sell (with a test account), add/listing selection, watchlist refresh, all SENSEX/NIFTY ranges, and exchange-status behavior; reconfirm active-account data access/display permissions. V2 live-verification items above remain partial; V3/deployment were not started.

**2026-11-02:** Fixed graph Watchlist updates. `graphWatchlist.js` loads `/watchlist/me` immediately, independently refreshes quote prices, re-reads saved values after price refresh, and sorts by watchlist entry ID descending for the three-entry preview. The terminal subscribes to `investsmart-watchlist-changed`; removed redundant add callbacks so the event provides one refresh path from either search or company heading. Pending price work is shared across membership changes; aborts/request sequence checks prevent old membership results replacing newer additions and prevent updates after unmount. List-load errors preserve the last list and are shown separately from stale-price warnings; manual Refresh uses `force=true`. Verification: `node --test src/api/graphWatchlist.test.mjs` passed all four cases (new fourth entry while prices pending, old response after newer response, forced refresh/failure preservation, cleanup). Frontend lint/build passed; Vite retains its bundle-size warning. Authenticated browser check on `/market/chart/INFY` confirmed five total entries with the newest three displayed (LALITHAA, JPL, BAJAJFINSV); manual refresh visibly updated saved prices. No live stock was added for this check; the add-during-refresh behavior was verified with controlled client tests.

**2026-11-02:** Added `ChartStockSearch` above My watchlist in the chart terminal. It starts at two characters with a 300 ms delay, merges local catalog matches and Upstox results by symbol, cancels obsolete searches, supports provider pagination, and shows loading/no-match/failure/retry states. Each result displays company name and ticker with independent Open chart and Add controls; adding reuses `AddToWatchlist` and refreshes the existing three-entry preview. Opening a company changes the existing chart route without resetting its selected time range. Keyboard support uses Tab, arrows through result controls, Enter on links/buttons, and Escape to clear. Added scoped dark/responsive styles. Verification: frontend lint and production build passed; Vite retains the bundle-size warning. No backend APIs changed. Live authenticated search/add and mobile browser checks were not performed in this task.

**2026-11-02:** Implemented the revised Market/Watchlist/Heatmaps flow. Added protected `/heatmaps` route and sidebar link; removed chart-side heatmap tab in favor of a page link. Markets uses `GET /market/featured` for ten named Standard stocks; shared quick-add control resolves/imports NSE stocks, calls the existing watchlist API, prevents repeated submits, and refreshes other controls after success. Dashboard and chart previews cap entries at three. Added `MarketSnapshotService` and grouped `GET /market/heatmap?group=indices|nifty50|all&query=&page=1`; requests without `group` retain the original response. Metadata caches for 24 hours, quote batches for 60 seconds; All stocks pages contain at most 50 instruments. The official NIFTY constituent CSV is saved in `src/main/resources/nifty50-constituents.csv`, retrieved 2026-11-02 from `https://www.niftyindices.com/IndexConstituent/ind_nifty50list.csv`; membership is matched by ISIN. Maintain this versioned snapshot when constituents change. Live public-source check found 2,723 NSE_EQ/EQ instruments and matched all 50 constituents. Corrected BAJFINANCE instrument key using the current Upstox JSON catalog. No stock catalog rows are created merely by browsing.

Verification: `./mvnw.cmd '-Dtest=MarketSnapshotServiceTests,MarketDataServiceHeatmapTests,UpstoxMarketDataProviderTests' test` passed (21 tests), `npm.cmd run lint` and `npm.cmd run build` passed. Vite retains the bundle-size warning. Isolated browser preview with simulated quotes confirmed dark tiles, visible company names, gain/loss/unavailable states and All stocks filter/pagination controls; preview files were removed and its dev server stopped. No app listeners were running on 8080/5173; authenticated live watchlist saving, live quote groups, and mobile visual behavior remain to be confirmed after starting the app. Prior chart-side heatmap notes below describe the superseded layout.

The worktree already contained numerous staged and unstaged edits across market data, charts, portfolio analytics, authentication, and tests, plus untracked authentication/test-profile files. Those edits predate the handoff and were left untouched. Inspect live status/diffs before further changes; do not assume this note is still current.

**2026-10-26:** Created this handoff after checking the project tree. Confirmed the Upstox token property references `UPSTOX_API_TOKEN`; no credential values were copied. The earlier documentation-only change did not run tests/build.

**2026-10-26:** Added paginated NSE equity search on the Market page, quote-and-add behavior to the simulated stock catalog, and dynamic Upstox instrument resolution for quote/history lookups. Added `instrumentKey` to saved stocks and made repeated imports update an existing stock. Added stock-import unit tests. Verification: `./mvnw.cmd test` passed (13 tests); `npm.cmd run lint` and `npm.cmd run build` passed. No live Upstox request was made during verification; provider behavior still needs runtime confirmation with the configured account/token. Existing unrelated worktree changes remain in place.

**2026-10-26:** Implemented shared batched quote refresh for Dashboard and Watchlist, with 60-second freshness caching, explicit force refresh, per-batch 10-second timeout, stale-symbol reporting, and persisted refresh timestamps. Both pages refresh before fetching portfolio/watchlist data so calculated portfolio values use the latest saved quotes. Added refresh-service unit tests. Verification: `./mvnw.cmd test` passed (16 tests), `npm.cmd run lint` passed, and `npm.cmd run build` passed. No live Upstox request was made. Next: run the app with the configured Upstox credentials and verify batch quote response mapping; then add rate-limit retry/backoff and provider-level tests if needed.

**2026-10-26:** Added company name and ticker to each row in the Dashboard's recent orders table. The existing order API already supplies both fields, so no backend/API change was needed. Verification: `npm.cmd run lint` and `npm.cmd run build` passed from `frontend`.

**2026-10-26:** Added a single bounded retry (1-second delay) for HTTP 429 in batched Upstox quote requests. Added provider tests using a localhost HTTP stub, including response mapping from `NSE_EQ:SYMBOL`, partial quote responses, retry success, repeated 429, and HTTP 500. Verification: `./mvnw.cmd test` passed (20 tests); `npm.cmd run lint` and `npm.cmd run build` passed. Attempted the approved live refresh through the existing authenticated Chrome session, but Windows computer use stopped while loading `/dashboard` because it could not verify the browser URL. Whether the frontend refresh request completed is unknown, and no live quote result was verified. Retry the live check manually from the authenticated Dashboard when convenient. No credentials were read or exposed.

**2026-10-26:** Added an Upstox NSE exchange-status lookup and a backend guard for simulated buys and sells. Orders proceed only on `NORMAL_OPEN`; closed sessions return a user-facing message, while status errors fail closed with HTTP 503. Added coverage for open, closed, pre-open, closing, unknown, null, and unavailable statuses, and verified rejected buy/sell calls do not touch order, user, stock, or holding repositories. Verification: `./mvnw.cmd test` passed (27 tests); `npm.cmd run lint` and `npm.cmd run build` passed. No live market-status request was verified. Next: check the behavior through the authenticated app with the configured Upstox account; the backend currently listening may need a restart to load the changes.

**2026-10-28:** Added shared NIFTY 50/SENSEX snapshot cards to Dashboard and Market Overview, including one-minute refresh, manual refresh, unavailable/stale messaging, INR formatting, daily movement, and chart links. Dashboard stock cards are ranked by daily percentage change and limited to five, with a link to the full stock list. Extended Upstox quote/history symbol resolution so the index chart links can load index data. Verification: `npm.cmd run lint`, `npm.cmd run build`, and `./mvnw.cmd test` passed (27 tests). Responsive layouts use mobile breakpoints; no authenticated live Upstox or browser visual check was performed. `git diff --check` reported a trailing blank line in the already-modified `src/main/java/com/example/investsmart/test.http`; it was left untouched. Next: confirm index quote and candle behavior through the authenticated app with the configured Upstox account.

**2026-10-28:** Stabilized Upstox networking and history caching. All provider requests now use the injectable HTTP client and configurable `upstox.api.base-url`; HTTP errors and Upstox error payloads are checked, index previous-close uses the quote response instead of extra candle calls, and raw provider bodies/tokens are not logged. 1D/1W intraday candles bypass daily persistence; partial daily refreshes are returned to the caller but do not replace cached rows. Added provider and cache tests for index response mapping, index candle keys/intervals, HTTP/provider errors, intraday bypass, complete cache replacement, and partial-response preservation. `./mvnw.cmd test` passed (33 tests). `git diff --check` still reports the pre-existing blank line at EOF in `src/main/java/com/example/investsmart/test.http`; no frontend files changed in this task. User confirmed index values are now visible after changing network connection. Next: restart the local backend so the provider changes take effect, then verify chart candles/periods and market-status behavior in the authenticated app; reconfirm account display permissions/terms before deployment.

**2026-10-28:** Reworked `/market/chart/:symbol` into an immersive full-viewport dark chart terminal. It now has a compact branded header with Markets/Logout actions, NIFTY/SENSEX strip, responsive tall candlestick/volume chart, and the signed-in user's complete scrollable watchlist with company name, current price, and daily move. Watchlist refresh uses the existing cached quote refresh API and falls back to saved values; watchlist entries navigate to their charts. No backend/API changes. `npm.cmd run lint` and `npm.cmd run build` passed. Browser screenshot inspection was attempted, but the computer-use helper timed out listing apps before any browser could be selected. Next: open a chart from Markets and visually check the desktop/mobile layouts and scroll behavior; existing local backend may need restart for prior backend changes.

**2026-10-28:** Added a Watchlist search-and-add panel with SENSEX constituent symbol shortcuts; selected instruments are Upstox-searched and imported into the local simulated stock catalog only when needed, then added to the user's list. Starter stock and Dashboard stock cards now open the full chart terminal, as do Watchlist cards. Corrected the 1D chart provider to use Upstox's dedicated intraday candle endpoint first, retaining the recent historical candles as a fallback. Index quote mapping uses `prev_ohlc.close` and keeps previous close unavailable when omitted, so the chart strip no longer fabricates a 0.00 move. Tightened the exchange badge-to-company heading gap. No tests/build were run in this task. Next: restart backend and verify 1D history/index changes with the configured Upstox account; visually review Watchlist add flow and chart navigation.

**2026-10-28:** Kept Dashboard's Your stocks section and added a scrollable three-entry Watchlist preview with chart links and unavailable-price states. Chart history now renders independently of quote availability, supports retry, and reports when candle data is empty/invalid after chart filtering. Index reads independently preserve each index and fall back from OHLC V3 to Full Market Quotes V3 for missing current/previous-close values; missing quotes remain null and are clearly labeled. Watchlist search combines local catalog results with Upstox search, and validated stock imports now save without prices if quote retrieval fails, allowing the selected instrument to be added. Generic API failures now log sanitized route/type/message details. Added 1D intraday/fallback, index fallback/unavailable, and quote-unavailable import tests. Verification: `./mvnw.cmd test` passed (38 tests); `npm.cmd run lint` and `npm.cmd run build` passed. No local listeners were available on 8080/5173, so live Upstox and authenticated browser behavior remain unverified. Next: restart frontend/backend and verify the four reported flows using the configured network and Upstox account.

**2026-10-28:** Added a last-resort previous-close lookup for NIFTY 50 and SENSEX. When both OHLC and full-quote responses omit previous close, the backend uses the quote session timestamp and recent Upstox daily candles to select the latest candle before that session. If the session timestamp or prior candle is unavailable, previous close remains null. Added provider tests for fallback success, direct-field precedence, and insufficient candle history. Verification: `./mvnw.cmd -Dtest=UpstoxMarketDataProviderTests test` passed (17 tests). Live Upstox behavior was not exercised; restart the backend and verify the index cards in the authenticated app.

**2026-10-28:** Expanded the index quote/chart universe to NIFTY 50, SENSEX, NIFTY BANK, and NIFTY IT. Added `GET /market/heatmap` for ten featured NSE equities, a TradingView-style daily-change tile grid, and Watchlist/Heatmap controls in the chart terminal side panel. Demo quotes cover the expanded universe. Verification: focused backend tests passed (18 tests); `npm.cmd run lint` and `npm.cmd run build` passed. No authenticated live Upstox or visual browser check was performed. Restart the backend and frontend, then confirm all four indices and the featured-stock tiles with the configured account.

**Authentication/UI follow-up:** Successful email verification now replaces the verification URL with the login page and carries a sign-in confirmation, so the token is no longer left in the address bar. Incomplete WebAuthn option payloads now produce an actionable refresh message rather than a JavaScript `replace` exception. Account session details wrap on narrow screens, and dashboard portfolio values, index snapshots, and holding/watchlist details have been modestly enlarged. The supplied legacy account credentials were not used and verification was not bypassed; reset any password shared in chat. Verification: frontend tests passed (21), lint and production build passed, and the local frontend returned HTTP 200. The local SMTP status endpoint reports configured with no recorded delivery issue; inbox delivery is not independently verified.

**2026-11-04:** Updated the stock chart header to show a compact BSE/NSE exchange badge using the selected listing, and made index detection account for the displayed company name so indices do not expose equity trade actions. Removed the redundant Buy/Sell selector from the order dialog; the selected action is shown as a BUY/SELL ORDER label, with the original chart buttons remaining the action selectors. The 1D chart now draws labeled dashed green day-high and red day-low levels from the live quote when those values are available. Verification: frontend unit tests passed (21), lint and production build passed. Visual behavior with live BSE/NSE quotes should still be confirmed in the browser.

**2026-11-04:** Fixed trusted-device setup/unlock option parsing: Yubico WebAuthn serializes options as a `{ "publicKey": ... }` object, so the browser adapter now unwraps it before decoding the challenge and credential IDs. Added a backend integration assertion for this response shape. Dashboard typography and summary/index/holding/order details were enlarged for readability, with responsive sizes retained. Verification: frontend tests (21), lint, production build, and the focused passkey security integration test passed.

**2026-11-04:** Aligned the local development origin with its WebAuthn RP ID (`127.0.0.1`). The local app default now uses that origin, and the Vite app redirects `localhost:5173` to `127.0.0.1:5173` so browser origin and configured RP ID agree. A passkey `SecurityError` gives the canonical local URL and sign-in retry guidance. Production HTTPS origin/RP ID validation remains unchanged.

**2026-11-04:** Removed passkey enrollment and unlock prompts from the user interface. Ordinary users now sign in with email/password for new or expired sessions; sign out still revokes the session. Administrator password plus authenticator MFA is unchanged. The legacy `/unlock` route redirects to sign-in; existing passkey records and backend implementation are retained but no longer exposed through the UI. Removed the now-unneeded local hostname redirect and restored `localhost` as the default public URL.

**2026-11-04:** Widened the centered content area across Dashboard, Markets, Portfolio, Orders, Account and Admin, and increased general app text sizing for desktop readability. Standardized default page action buttons with consistent sizing, spacing, borders, hover/focus feedback and disabled states while preserving custom tab, heatmap, chart and primary-action styles. Responsive sizing remains in place. Frontend lint, build and unit tests passed.

**2026-11-04:** Polished action outlines in the virtual-funds flow and chart stock-search dialog so outlined/primary actions remain distinct despite shared button styles. Added a draggable, keyboard-adjustable chart/watchlist divider on desktop; its sidebar width is saved locally, with the stacked mobile layout unchanged.

**Market UI follow-up:** Centralized index detection across route symbols, display names, quote symbols, and exchange index instrument keys, including normalized aliases, so index charts remain non-tradable. The index card grid is rendered once per Market view; the chart terminal has one conditional trade-control slot. Fixed stock-search input sizing when the Clear action is present and added dedicated, responsive styling for search results on the Market page. Verification: 22 frontend tests, lint, production build, and changed-file whitespace checks passed. Verify the chart in a refreshed browser bundle if old duplicate controls remain visible; no browser visual check was available.

**Markets redesign:** Reworked Markets Explore into a denser market-desk layout with a featured-equities table, clear chart links, exchange labels, price/change columns, a dedicated index sidebar, refined search, and mobile breakpoints. Existing Watchlist/IPOs/Bonds tabs and chart routes remain unchanged.

**Market spacing and trade actions:** Rebuilt Watchlist cards into compact responsive quote cards with aligned price/change, day-range details and actions. In chart trading, the Buy/Sell selector buttons are removed while the order ticket is open, and the final action is explicitly labeled “Confirm buy/sell” to avoid a second visible set of Buy/Sell controls. Tightened action spacing and aligned market controls. Verification: frontend lint, production build, all 22 frontend tests, IDE inspections and changed-file whitespace checks passed. Browser visual inspection was not available.

**Chart switching and market search polish:** The chart route now remounts on instrument/exchange changes, resetting instrument-scoped UI state, and any open native order dialog is explicitly closed during unmount. This prevents a stale ticket from remaining over the newly selected chart. Scoped Markets search styles now reset chart-terminal surface rules and use the full content width, eliminating the nested tinted/bordered search panel; results retain clear responsive row styling. Verification: frontend lint, production build, all 22 frontend tests and changed-file whitespace checks passed.

**Virtual funds controls:** Moved “Refresh balance” into the same responsive action row as Add and Withdraw, with a subdued outlined secondary style so all three actions align consistently.

**Brand heading:** Styled the main InvestSmart navbar wordmark with “Invest” in dark text and “Smart” in the same green accent used in the market graph UI.

**Order ticket exchange selector:** Refined the NSE/BSE choice cards with consistent spacing, a full-width Exchange label, legible listing-symbol badges, clear selected/hover states, and compact responsive wrapping. Buy/sell accent color remains tied to the selected order side.

**Order ticket status/actions:** Right-aligned the BUY ORDER/SELL ORDER indicator as a bold side-colored badge and styled Reload details as a properly spaced secondary action, including its hover/focus states.

Updated the order-side badge to use an explicit right-aligned flex row (avoiding inherited paragraph margins) and grouped the final-price/session guidance with order validation and market-closed messages in a padded, readable notice panel.

The order badge sits slightly inset from the left content edge (for both Buy and Sell), with a reduced inset for closer alignment to the exchange selector; the conditional Reload details button remains indented and separated from surrounding notices/footer.

**Admin console — first step:** Reworked the existing owner-only overview into an operations dashboard with linked account/security metrics, the existing unsent-mail queue count, and direct links to Users, Alerts and Audit history. The queue is labeled as awaiting delivery and explicitly does not claim SMTP or inbox success. No backend privileges or account data actions changed.

**Owner email setup:** Added `INVESTSMART_ADMIN_EMAIL` as an environment-based selector for the existing deliberate one-time owner bootstrap. It only takes effect with `--bootstrap-admin=true` in non-web mode; the account must already exist and have verified its email, and a second owner is still rejected. The prior explicit CLI email argument remains supported. Documented that `MAIL_FROM` only identifies the mail sender, not the Admin identity. Added tests for env-selected bootstrap and refusal to bootstrap in web mode.

**Admin user deletion:** Added permanent deletion for regular accounts from the user detail view. It requires the owner Admin's recent password+authenticator confirmation and matching target email; accounts with no usable email can be explicitly confirmed by typing `DELETE <id>`. The reason is optional and stored as blank when omitted. It removes account-associated portfolio, trading, investment, session, passkey and prior queued-mail data while retaining audit/security history with the account link removed. Related alerts are detached, resolved and marked reviewed, updating open/unread counts while preserving alert history. A new encrypted professional deletion notice is queued and immediately attempted only when the account has an email address; otherwise no mail is attempted. Blank reasons use standard wording. The deletion response returns refreshed overview counts for immediate UI updates. Owner/Admin accounts cannot be deleted here; SMTP acceptance is not evidence of inbox receipt.

**Admin user-detail error:** The local runtime reported a `NullPointerException` while serializing portfolio data for a legacy account whose virtual balance is missing. Portfolio valuation is now reported as unavailable for that record, and total-cash serialization handles the missing balance without throwing. Added an integration test covering `GET /admin/users/{id}` for this legacy case.

**Intermittent blank workspace after refresh:** Admin alert rendering now tolerates missing/unknown severity values instead of calling `.toLowerCase()` on null, and optional user email checks are null-safe. Added a root React error boundary so any remaining render exception displays a refreshable diagnostic screen and is logged to the browser console instead of leaving a blank page. Frontend lint and production build pass; if the boundary appears, capture the console error to identify any remaining data-specific failure.

**Admin alert attribution and aging:** Alert list/detail and individual event records now include the linked account email; source-wide alerts are labeled as not tied to one account. Audit history displays actor and affected-account email addresses, and records automatic archival as a `System` action. Open alerts with no new activity for 24 hours are marked resolved/seen and moved into Audit history; aging runs hourly and also on overview/alert-list reads. The Alerts page defaults to open alerts, retains resolved history via its filter, and refreshes every 30 seconds. A new integration test verifies email attribution and the 24-hour archive/audit flow. Verification: `SecurityIntegrationTests` passed; frontend ESLint and production build passed. SMTP/inbox delivery is unrelated and remains unverified.

**2026-11-04 — Admin V2 controls and operations:** Reorganized the owner console into exactly Overview, Users, Security, Operations and Audit, preserving `?tab=alerts` links as Security. Added verified/recent-registration metrics; registration dates; active-session last activity and per-session revocation; rate-limited Admin resend verification; forced password reset that revokes sessions and blocks login until a valid reset is completed; and reasoned virtual-balance adjustments stored in an append-only ledger. Sensitive account, session, balance and alert-review actions enforce recent Admin password+authenticator confirmation. Account deletion anonymizes retained balance-adjustment links. Security rules now create alerts for repeated recovery requests, rejected orders and unusual Admin activity. Operations exposes order filtering, separately retained rejected attempts, SMTP queue/failure state without bodies/links/tokens, quote freshness/Upstox request telemetry and IPO settlement/job status. Provider-backed IPO/bond entries support audited availability controls and validated full IPO date overrides without modifying provider data; due pending settlements can be safely retried using the existing guarded transaction, not manually edited. Upstox and settlement-job health timestamps and cumulative failures now persist across restarts. Order rejections remain security events rather than order rows. Updated fresh MySQL baselines and `DEPLOYMENT.md`; inspect the live schema before applying `20261105_admin_v2.sql`, `20261104_admin_listing_overrides.sql` and `20261104_admin_runtime_health.sql`. No MySQL production migration, SMTP receipt, provider permission check or browser visual acceptance was performed.

Verification: the full Maven suite passed **128 tests, 0 failures/errors, 8 skipped**, including the invalid-IPO-date-order guard; the IDE project build succeeded. Frontend ESLint, all **22** API/auth tests and the production build passed. Launch gates still require authorized external services, actual inbox receipt, isolated real-MySQL migration/restore rehearsal, provider-scope confirmation and browser/device acceptance.

- [~] Simple checklist and overview synchronized with93passing local tests; MySQL checks running, no completion claim. Reporting semantics/inventory final result update pending. NEXT inspect enabled Maven result.


- [~] Adapter ownership, range, batch/sentinel and incomplete-product semantics recorded in CORE05_REPORTING_SEMANTICS.md and V3_FEATURE_INVENTORY.md. MySQL result pending. NEXT inspect final suite then synchronize acceptance and source-hash evidence.


- [~] Supplied MIS linkage semantics, simple checklist/overview and inventory synchronized while tests run. Owned period reader unchanged and still flags MIS linkage unchecked. NEXT inspect Maven result; no MySQL acceptance claimed for this pure rule.


- [x] Initial affected suite exit0:99tests/0failures/0errors/0skipped, including six new pure MIS cases. Log target/core05bg03-mis-slice.log; counts target/core05bg03-mis-slice-initial-verification.json. Seventh new persisted/owned agreement case was added after compilation and requires final rerun.
- [ ] NEXT cmd.exe /d /c ".\mvnw.cmd -q -Dtest=IntradayTicketSliceReconcilerTests,IntradayFeeServiceTests test > target\core05bg03-mis-slice-final.log 2>&1"; pending.


- [~] Initial99-test result and exact pure-versus-owned/MySQL scope documented. Changed Java whitespace PASS. Final agreement rerun pending; NEXT final result, checklist synchronization and local-link/source-hash QA.


- [x] Local affected Maven suite exit0:104tests/0failures/0errors/0skipped, including four new owned integration cases. Log target/core05bg03-mis-period.log; counts target/core05bg03-mis-period-local-verification.json. NEXT enabled MySQL plus same affected suite; final results pending.


- [~] Semantics, inventory, checklist and overview synchronized with104local tests and running MySQL checks. Explicit event-only/other-product gaps retained. NEXT final suite and cleanup evidence; B-G03 acceptance pending.


- [~] Retained-provenance decision table, instruction checksum contract, simple checklist/overview and inventory synchronized while tests run. Refund/parent-only gaps deliberately remain unavailable. NEXT inspect Maven result; bounded owned policy adapter and MySQL remain pending.


- [x] Local affected Maven suite exit0:113tests/0failures/0errors/0skipped (six new adapter tests). Log target/core05bg04-owned-policy.log; counts target/core05bg04-owned-policy-local-verification.json. NEXT enabled MySQL plus affected suite; pending.


- [~] Reader contract/scan-cost limitations and checklist/overview/inventory synchronized while MySQL runs. NEXT final result and cleanup/source-hash QA; no future combined-summary acceptance claimed.


- [x] Changed Java whitespace PASS; overview/checklist local Markdown links PASS. Final MySQL result still pending; NEXT inspect result and test-container cleanup before marking reader verified.


- [~] Eligibility scope table and same-snapshot/no-total constraints recorded; checklist/overview/inventory synchronized while tests run. NEXT inspect Maven results then final QA. Pure rule not integrated; no MySQL acceptance claimed.


- [x] Local affected Maven suite exit0:112tests/0failures/0errors/0skipped, including four new owned integration cases. Log target/core05bg05-owned-eligibility.log; counts target/core05bg05-owned-eligibility-local-verification.json. NEXT enabled MySQL plus affected suite; pending.


- [~] Owned eligibility contract, DTO cache invalidation and no-extra-query constraints documented; checklist/overview/inventory synchronized while MySQL runs. NEXT final result and cleanup/QA. No complete summary acceptance claimed.


- [x] Changed Java whitespace and overview/checklist local Markdown links PASS. MySQL final result remains pending. NEXT final suite report and test-owned container cleanup; no release gate promotion.


- [~] Signed direct-change/null-zero/precision semantics and checklist/overview/inventory synchronized while tests run. NEXT inspect Maven result; pure calculation is not yet attached to owned reader and no MySQL acceptance implied.


- [x] Local affected Maven suite exit0:126tests/0failures/0errors/0skipped, including five new owned sum cases. Log target/core05bg05-owned-changes.log; counts target/core05bg05-owned-changes-local-verification.json. NEXT enabled MySQL plus affected suite; pending.


- [~] Same-snapshot selected amount contract/cache invalidation and checklist/overview/inventory synchronized while MySQL runs. NEXT final result/cleanup/QA; no broader account report acceptance claimed.


- [x] Changed Java whitespace and overview/checklist local Markdown links PASS. MySQL final result pending. Remaining B-G05 review identifies PeriodChargeAdapter already computes full ChargeEvidence but grouper returns identity partition only; any future composite cash summary must retain/revalidate that existing proof rather than infer from grouped IDs. NEXT final current suite then scoped composite-proof contract.


- [~] Contract/global-partition limits and checklist/overview/inventory synchronized while tests run. NEXT Maven result then final QA; no owned integration or MySQL acceptance claimed.


- [~] Owned proof retention/global limits/no-new-sum contract documented; checklist/overview/inventory synchronized while local verification runs. NEXT local result and enabled MySQL. No release acceptance claimed.


- [x] Local affected suite exit0:134tests/0failures/0errors/0skipped. Log target/core05bg05-owned-group-source.log; counts target/core05bg05-owned-group-source-local-verification.json. NEXT enabled MySQL plus affected suite; pending.


- [x] Changed Java whitespace and overview/checklist local Markdown links PASS. MySQL final result pending; NEXT final reports/cleanup and source hashes. No composite cash amount or release readiness promoted.


## 2026-11-27 grouped cash tests written

- [~] Six cases cover actual writer negative debt/ordinary cash once/no writes, outside-child/child-only windows, duplicate/missing/stale proof, null/limits/source corruption, stale eligibility and refund bucket distinction. NEXT affected suite; pending. Pure calculation not attached to reader.


- [~] Grouped scope/complete-window/null-zero semantics and checklist/overview/inventory synchronized while tests run. NEXT result and final QA; no MySQL acceptance claimed for pure rule.


## 2026-11-27 grouped sum integration tests written

- [~] Four cases cover owned negative-debt charge once/direct scope unchanged/foreign denial, partial context and corruption raw retention, empty zero/cache invalidation, and same independent repeatable snapshot/fixed existing queries/no per-charge service reads. Fixture pure dependencies simplified to shared local rules. NEXT affected suite; pending. MySQL extension next.


## 2026-11-27 grouped sums MySQL assertions written

- [~] Full DTO old/new source-change/restart/dump tests include grouped result. Explicit parent-only partial null versus complete parent/children -40.00settled/0.00reserved; conflict/deleted child null and repaired/restarted/restored complete DTO equality. NEXT local result then enabled MySQL suite; pending. No complete account totals claimed.


- [~] Same-snapshot grouped result/cache invalidation semantics and checklist/overview/inventory synchronized. NEXT local result then enabled MySQL. No broader report readiness claimed.


- [x] Local affected Maven suite exit0:144tests/0failures/0errors/0skipped, including four new owned grouped cases. Log target/core05bg05-owned-grouped-changes.log; counts target/core05bg05-owned-grouped-changes-local-verification.json. NEXT enabled MySQL suite; pending.


- [x] Changed Java whitespace and overview/checklist local Markdown links PASS. Final MySQL result pending; NEXT inspect full result/cleanup before marking owned grouped calculation verified.


- [x] Final financing production hash check PASS; six changed documentation files whitespace/local Markdown links PASS. Checklist/overview/inventory synchronized. No tests rerun or scan-performance acceptance claimed. Evidence target/core05bg05-acceptance-review-verification.json. NEXT B-G06 actual-query measurement implementation as above.


## 2026-11-27 B-G06 actual-query capture written

- [~] Added synthetic-test-only JDBC wrapper recording successfully executed prepared SELECT SQL/bind values, normalizing timestamps/dates and preserving null/reused parameters. No credential capture or production schema/query change. Two tests compare actual owned period-repository results and query/parameter capture, immutability, null/reuse and write exclusion. NEXT focused Maven test; pending. MySQL plans/workload NOT measured yet.

- [x] Continuation commit bef9ffee6141c7f30aa45336062f5feb8613add0 pushed and independently matched to remote progress branch. Exact changed-blob review9files/0secret indicators, staged whitespace PASS. Two B-G06tests pass; source backup and continuation upload complete. NEXT isolated actual-query measurement as above; no performance acceptance. This final checkpoint belongs to the same upload unit.

- [~] Static fixture refinement: foreign fill rows use distinct deterministic ticket IDs to preserve unique(ticket,leg). Initial compile/capture test running; final enabled suite will compile latest source before measurement. NEXT local result.


- [x] Initial cmd.exe /d /c ".\mvnw.cmd -q -Dtest=ReportingQueryCaptureTests test > target\core05bg06-cost-compile.log 2>&1" exit0:2tests/0failures/0errors/0skipped. Probe fixture refinement follows initial compilation; NEXT final enabled command compiles current source and measures isolated MySQL. Both V3_JOURNAL_MYSQL and V3_REPORT_COST process-local flags restored in finally. Results pending.


- [~] Probe scope/measurement counter distinctions and checklist/overview/inventory synchronized while enabled suite runs. NEXT inspect report, compare growth and remaining gaps; no benchmark PASS/SLA asserted from implementation alone.


- [~] Cleanup diagnostic: an additional docker label-format guard had Windows quoting failure; the preceding docker ps --filter label=investsmart.scope=journal-synthetic inventory had already positively identified the exact09c728d9container. Only that exact test-owned container was removed. Future inspection should parse docker inspect JSON rather than embed quoted Go-template keys. Enabled rerun now active; no result yet.

- [x] Final8file scoped whitespace and overview/checklist local links PASS;20observations/3executed tests verified. Evidence target/core05bg06-query-cost-verification.json. No remaining test failure; scan-cost acceptance remains pending for the stated matrix. NEXT B-G06 remaining measurement cases.

- [~] Simple four-group reporting breakdown and owned-candidate measurement scope synchronized in checklist/overview/semantics/inventory. Not a promised fixed test count or newly imposed live-AI prerequisite. NEXT enabled result/cleanup and remaining group1 cases.

- [x] Final7file whitespace/local checklist-overview links PASS;29observations/3fixed-query scenarios/16executed tests verified. Evidence target/core05bg06-owned-candidate-verification.json. No remaining test failure; performance acceptance open. NEXT remaining group1 cases as above.

- [~] History/CPU/range scope and checklist/overview/inventory synchronized while enabled test runs. NEXT inspect result, checkpoint evidence, then continue remaining matrix within session limits. No elapsed-time/CPU conflation or economic-transaction claim.


- [~] Dedicated fixture/proof-versus-history scope and simple checklist/overview/inventory synchronized while matrix runs. NEXT inspect test/report results before global overflow/acceptance review.


- [~] Global-guard/adversarial-data and disposable-index boundaries documented; checklist/overview/inventory synchronized while test runs. NEXT final result, dropped-index/cleanup evidence, then assess concrete remediation impact without applying production DDL.


- [x] Focused prepared matching command exit0:20tests/0failures/0errors/0skipped, log target/core05bg06-prepared-local.log; counts target/core05bg06-prepared-local-verification.json. Five new equivalence/request-isolation/limits/invalid-source/encoding cases pass. NEXT full recovery + dedicated measurement + affected suites; schema-index approval remains pending and generic continue instruction does not authorize retained DDL.


- [~] Matching change/snapshot-isolation boundary and structural acceptance rubric documented; checklist/overview/inventory synchronized while full run proceeds. NEXT verified before/after results and source hashes; no timing-only SLA or implicit schema approval.


## 2026-11-27 B-G06 evidence validator written

- [~] Independent Node built-in validator checks local report structure, actual/estimated plans,3repeats, nonnegative finite timings/handler counters and1001output bound; prepared CPU comparison required on request, unsupported CPU null preserved. Never authenticates source or grants performance/SLA acceptance. Four rejection/positive tests written. NEXT Node tests while MySQL continues; no new dependency/schema/AI change.


- [x] Initial Node evidence tests4/4and real110observation report structure PASS, performanceAcceptance false. Hardened CLI invalid-JSON error to avoid raw parser snippets and added non-disclosure CLI fixture test; NEXT final5test run. New files only use Node built-ins; MySQL still running.
