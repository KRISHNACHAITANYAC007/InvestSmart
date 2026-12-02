# Work moved after Quant and AI

Updated: 2 December 2026. User-approved priority change.

These features are unfinished and deferred, not cancelled or completed. They no longer block resuming scoped Quant/AI development. Preserve their existing code, default-off settings and verification evidence. The general backlog follows Quant/AI; on2December the user explicitly selected a bounded AMO acceptance task while learning remains held. That selection does not reactivate every deferred item. Assess final release scope before deployment. Feature-specific financial/data/security checks remain required before enabling each feature.

Reports here means complete period reports and report/export UI acceptance. The existing equity-only AI reader does not need whole-account reporting; future AI questions about fees, interest or complete account returns must wait for verified supporting readers and must otherwise say unavailable. Quant backtests need their own tested research ledger, costs, sessions and data provenance, not a completed AMO or derivatives product.

## Deferred work and preserved status

## **After-market paper orders ? deferred**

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
- [~] Add guarded APIs to submit, list, inspect and cancel only the signed-in user's orders. Owned service reads and default-off HTTP boundary pass selected tests; production preparation/service wiring remains unfinished.
- [ ] Recheck current prices, eligibility and session before opening-session execution.
- [ ] Finish execution/cancellation races, worker recovery and duplicate-fill prevention.
- [ ] Add the order screens and complete real-browser/mobile checks.
- [ ] Verify the complete feature against trusted data before enabling it.

**Latest evidence:**39selected tests passed, including5new full HTTP/security/real-accounting cases for retry/conflict/cancel, foreign ownership, unavailable sources, insert rollback/recovery and concurrent exact-once reserves/refunds. API preparation/service wiring and real broker tick-unit acceptance remain unfinished; production sources/service/worker remain unregistered and AMO is disabled. Earlier34boundary/service and58local/5MySQL contract results remain historical evidence in the handoff.

## **Reports**

- [~] Finish the supported period-reporting scope; keep missing history and unsupported totals unavailable.
- [~] Complete real-browser report-screen and actual JSON file-saving checks. Code/protocol checks already pass.
- [ ] Verify that the selected release's report views explain money movements without double counting.

## **Order baskets**

- [ ] Prepare several paper orders together and show which individual orders succeeded or failed.
- [ ] Check funds, retries, partial outcomes and cancellation without assuming the whole basket succeeded.

## **Price alerts and order-book information**

- [ ] Finish price-alert creation, triggering and notification behavior within the approved app scope.
- [ ] Show buy/sell levels only when permitted data is available; mark missing or stale data clearly.

## **Futures practice**

- [ ] Finish paper contracts, required funds, daily gains/losses and expiry using authorized contract data.
- [ ] Verify accounting, risk limits, concurrent changes and recovery.

## **Secured option selling**

- [ ] Finish the supported paper positions backed by the required shares or cash.
- [ ] Prevent reserved collateral from being reused and check expiry/closure accounting.

## **Mutual funds and SIPs**

- [ ] Finish supported fund purchases using verified fund prices and trading/settlement rules.
- [ ] Make scheduled investments safe against retries, failures and duplicate purchases.

## **Additional eligible ETFs and bonds**

- [ ] Extend the existing product services where required eligibility, terms and price data are available.
- [ ] Verify product-specific accounting and show unavailable states when required evidence is missing.

## **Core completion checks**

- [ ] Complete each core item above, or record an explicitly agreed release deferral without calling it done.
- [ ] Run combined financial, ownership, security, data-quality and performance checks on the exact core candidate.
- [ ] Verify retained accounts, migrated/fresh schemas, restart, backup restoration and retries.
- [ ] Finish relevant rendered desktop/mobile, keyboard and accessibility checks.
- [ ] Reconcile this checklist with the V3 checklist, feature inventory, handoff and work queue.


Historical completion and exact tests: [PROJECT_HANDOFF.md](PROJECT_HANDOFF.md). Overall V3 scope: [V3_FEATURE_INVENTORY.md](V3_FEATURE_INVENTORY.md). Owner dependencies remain only in [DEPLOYMENT_CHECKLIST.md](DEPLOYMENT_CHECKLIST.md).
