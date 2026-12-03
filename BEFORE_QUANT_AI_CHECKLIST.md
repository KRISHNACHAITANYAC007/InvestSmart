# Before Quant and AI - active work

Updated: 3 December 2026. User explicitly requests the complete AMO feature before resuming Quant/AI.

The earlier three essential foundation reviews remain complete with evidence in [PRE_QUANT_AI_FOUNDATION_REVIEW.md](PRE_QUANT_AI_FOUNDATION_REVIEW.md). The user has now returned the whole after-market paper-order feature to this checklist. Individual tested components do not complete the feature. Other products/reports stay in [AFTER_QUANT_AI_BACKLOG.md](AFTER_QUANT_AI_BACKLOG.md).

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
- [~] Recheck current prices, eligibility and session before opening-session execution. Internal execution passes local accounting and actual MySQL rollback/restart/queued-and-filled restore tests; trusted-data acceptance remains.
- [~] Finish execution/cancellation races, worker recovery and duplicate-fill prevention. Local race/worker cases and actual MySQL opening-fill restart/restore tests pass; final integrated acceptance remains.
- [~] Add the order screens and complete real-browser/mobile checks. Opt-in form/list/cancel/retry and exact-request refresh recovery pass68frontend tests/lint/build; browser service timed out before rendered checks, so rendered/mobile acceptance remains.
- [ ] Verify the complete feature against trusted data before enabling it.

**Latest evidence:**18current selected tests passed, including3enabled MySQL recovery cases and4execution-source bridge cases. New opening fills now have actual rollback/restart/queued-and-filled restore evidence. Latest frontend68tests/lint/build passed for exact-request refresh recovery; prior88local backend checks remain scoped evidence. Rendered/mobile, primary broker tick-unit/trusted-data and final integrated acceptance remain open; flags stay off and full AMO is not complete.


Feature acceptance requires the full safe path: reviewed source/session preparation, owned APIs, opening-session fill/accounting, cancellation/expiry/recovery, usable screens and scoped browser verification, then integrated data/security/financial/restart checks. Missing trusted inputs must stay unavailable; no guessed prices, tick units or calendars. Local synthetic tests do not establish live-data acceptance.

## Learning hold and completion rule

Quant/AI remains on hold. No live model or deployment is authorized. Owner dependencies stay exclusively in [DEPLOYMENT_CHECKLIST.md](DEPLOYMENT_CHECKLIST.md). Remove this AMO section only when all its work is complete with evidence, or following a new explicit user deferral. Keep the whole feature active across implementation checkpoints; do not present a tested subunit as full completion.
