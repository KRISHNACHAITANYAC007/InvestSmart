# CORE-02 after-market paper orders - incremental design

2026-11-29. Implementation evidence is in PROJECT_HANDOFF.md. Financial execution stays paper-only. This document does not enable a queue, worker, endpoint or calendar.

## Existing code and reuse

PaperTrading already owns conditional tickets, reserve/release accounting and request IDs, but DAY expiry and current quote preparation do not implement AMO. OrderService uses findByEmailForUpdate and existing accounting; retain that shared user-lock convention for money writes. NseMarketSessionService checks current provider status. ReviewedCalendar/SettlementCalendar date flags do not establish an authoritative intraday opening window. PaperTriggerTransaction commits trigger observations independently; do not copy that separate-commit pattern for financial fill/journal/state transitions.

## First persistent slice - proposed, not implemented

Start with single-leg CASH equity LIMIT BUY only, explicit limit and bounded quantity, DAY in a specifically reviewed next-session window. This keeps initial funding bounded without assuming a future market price; SELL/MIS/options/brackets/market AMO remain later extensions, not silently enabled. Require current listing eligibility, account status, reviewed session version/window and explicit fee-policy snapshot at submission. If required inputs are absent, submission stays unavailable rather than guessing a trading day or reserving indefinitely.

Reserve the declared limit-price budget plus the disclosed bounded fee through existing settlement accounting under the shared user lock. Do not debit a second wallet or reuse a quote preview as execution permission. Cancellation/expiry releases exactly the outstanding reservation once. No existing account, holding, journal or trade is rewritten.

## Current dispatch-only implementation

AfterMarketDispatchPolicy is pure and unregistered. QUEUED can wait for reviewed window, scheduled open, live status, market open or fresh quote. Quotes older than60seconds or more than5seconds in the future fail unavailable, matching the existing paper execution convention. Supplied windows are half-open and at most24hours; their authenticity/market/segment binding must come from a trusted adapter in the future. No weekday/holiday guess is permitted. At window close output EXPIRE_UNDER_USER_LOCK; eligible output REVALIDATE_UNDER_USER_LOCK. Neither performs an action. CANCELLED/FILLED/REJECTED/EXPIRED remain terminal.

## Persistence and API requirements - future

Use owned immutable request payload + fingerprint, unique(user_id,request_id), explicit lifecycle/version/window/policy/reservation/execution references, created/updated timestamps and bounded failure reasons. Same request/same payload returns original outcome; same ID/different payload rejects conflict. Managed migration and matching fresh/runtime baselines are required before persistence. Owner identity is from authenticated server context, never request-selected user IDs.

Submission/cancel/status APIs need DTO allowlists, bounded inputs/queries, session/active-user/CSRF controls, rate/resource limits, no-store financial responses and owned access tests. Worker scans bounded queue candidates, then rereads current state under user lock followed by queue lock. Cancellation/worker/expiry must use the same lock order. External provider data may be fetched before the money transaction, but revalidate its identity/freshness plus account/listing/session/limit/funds after lock acquisition. An earlier policy decision cannot authorize a later fill.

Reservation spend, order/fill/journal records and terminal queue outcome must commit together. Stable source/idempotency references prevent duplicate fills after retry/restart. Do not persist a claimed success before financial commit, or release money on a stale snapshot. Provider failures keep a bounded waiting state until reviewed expiry; no fabricated opening quote or guaranteed execution. Full trading engine/accounting paths remain authoritative.

## Acceptance still required

Six pure dispatch boundary cases passed within33selected tests, Maven exit0; exact command/evidence in PROJECT_HANDOFF.md and target/amo-dispatch-verification.json. This certifies only the isolated policy and selected unchanged regressions. Persistent acceptance needs actual owned submit/cancel/retry/conflict tests, reservation conservation and competing money/unit writes, cancel-vs-fill and expiry races, restart after each transaction boundary, backup/restore/replay, managed/fresh/runtime schema parity and indexed bounded scans. UI must show queued/waiting/rejected/cancelled/expired/filled without false success and receive separate rendered/mobile acceptance. No AMO runtime integration is implemented by the dispatch policy.

Owner actions remain exclusively in DEPLOYMENT_CHECKLIST.md. Quant/AI development remains held for learning. Public deployment remains paused.

Storage checkpoint2026-11-29: managed20261129_amo_queue.sql and matching fresh/runtime table baselines written. Constraints require owner-scoped request uniqueness, unique execution reference, positive quantity/price, bounded fee/window validity, positive queued reservation and zero terminal reservation, and execution linkage only for FILLED. No foreign financial rows changed or AMO API/worker enabled. Isolated parity/replay/invalid-state tests pending; actual managed MySQL/recovery still required before persistent lifecycle acceptance.

Storage verification2026-11-29:4new H2 cases pass within20selected tests including shipping fresh-schema validation and generic migration-ledger tests. Initial H2 closed-session errors corrected in fixture connection lifetime; all constraints retained. Actual MySQL/new migration ledger/restart/restore remains pending before owned submit/cancel integration. No runtime AMO enabled.

2026-11-29 MySQL storage verification:3enabled synthetic MySQL cases plus4H2schema/6dispatch cases passed (13total,0skips). Actual managed upgrade/checksum/replay preserves legacy financial rows/report results; queue/ledger survives restart/dump/restore; both shipping baselines and selected constraints/index order pass. Unique labelled loopback containers cleaned up. Generic test Docker helper reused; no production change. Next owned submit/cancel/accounting integration, not AMO activation or release acceptance. Evidence target/amo-mysql-verification.json; exact command in PROJECT_HANDOFF.md.

Submission contract2026-11-29 (verification pending): AfterMarketSubmission models only initial CASH equity LIMIT BUY/DAY fields. Request keys are ASCII-lowercased consistently with case-insensitive storage; exact prices normalized to2decimals. Versioned fingerprint binds stock/listing/quantity/limit, not request ID. Actual server service must verify listing identity/ownership/session/fees, persist accepted policy/provenance, reserve under user lock and compare existing payload on retry; this record alone does none of those. No API or queue activation.

Submission verification2026-11-29:4new contract cases within36selected tests pass, Maven exit0; target/amo-request-verification.json. Contract is not an owned submission service or permission grant. Next shared-lock reserve/cancel/idempotency integration with real synthetic accounting tests.

Internal service checkpoint2026-11-29 (tests pending): AfterMarketOrders is transactional but intentionally not registered in production; tests alone supply its bean and synthetic SessionWindows adapter. User lock precedes owned queue lock. Retry checks stored payload before requesting fresh session/fees/reserve; mismatch409. Initial submission validates listing identity and a future whole-second window, records fee/calendar version and reserves through SettlementAccounting with PAPER_AMO source. Queue insert and reservation share transaction. Cancel only releases QUEUED outstanding reservation then records terminal zero; retries return terminal outcome. No endpoint/worker/fill path exists. Trusted session/eligibility adapter, managed production schema validation, MySQL service concurrency/restart and additional race/security cases remain before activation.

Internal-service verification2026-11-29:5new real H2/JPA/accounting cases pass within41selected tests. Atomic rollback on forced queue insert failure, two retry concurrency, owned conflict and exact-once cancel release verified. This does not certify MySQL service recovery, all wallet/cancel/expiry races or mixed funding. AMO service remains unregistered; no endpoint/worker/trusted adapter. Next those checks and reporting provenance before activation.

2026-11-29 service recovery: one enabled actual MySQL/Spring/JPA/accounting scenario passed (0skips), asserting concurrent same-payload submits and restart/restore/replay/cancel preserve one reserve/release and cash. Five H2 service tests passed separately. Test datasource follows synthetic dynamic-port restart; no production Hikari recovery certification. Initial fixture/import/readiness failures preserved in handoff; no financial assertion removed. Synthetic containers cleaned up. Next mixed funding/cancel races, production-style pool recovery and eligibility/provenance checks; no API/worker activation.
