# Before Quant and AI — core work checklist

Updated: 2 December 2026.

**Purpose:** finish the remaining non-Quant/non-AI core work before resuming further Quant and AI development. Existing foundations stay preserved. No live AI model is connected.

This checklist will be updated after meaningful milestones alongside the main V3 checklist, overview, handoff and work queue. It tracks software work, not your personal learning completion.

Remove a whole section from BEFORE_QUANT_AI_CHECKLIST.md only when every work item in that section is complete with verification evidence. Preserve completion history in PROJECT_HANDOFF.md and the broader progress documents; retain partially completed sections and the Quant/AI hold notice.

Marks: `[x]` tested for the stated scope; `[~]` partly finished; `[ ]` unfinished. A checked internal component does not mean the full feature is enabled.

## **Current work: after-market paper orders**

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

**Latest evidence:** 34 selected API/default-off and financial-service tests passed. The guarded HTTP boundary is tested, but source preparation/service wiring, real source-unit acceptance and execution remain unfinished. AMO is disabled. Prior quantity/price evidence remains in the handoff (58 local and five enabled MySQL checks).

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

## **Quant and AI — still on hold**

Further Quant/AI implementation remains held for learning. Completing this checklist does not automatically enable a model or authorize deployment. Resume/activation requirements and every action needing your involvement belong only in [DEPLOYMENT_CHECKLIST.md](DEPLOYMENT_CHECKLIST.md).

After the core stage and the recorded resume gate: continue the AI and Quant milestones, connect tested Quant tools to AI, then complete the final release/deployment checks. Deployment readiness remains a later, separate acceptance stage.

For detail: [V3 checklist](V3_SIMPLE_CHECKLIST.md), [overview](PROJECT_OVERVIEW.md), [feature inventory](V3_FEATURE_INVENTORY.md), [handoff](PROJECT_HANDOFF.md), [work queue](WORK_QUEUE.md), [Quant progress](QUANT_ENGINE_PROGRESS.md).
