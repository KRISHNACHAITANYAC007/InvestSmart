# Before Quant and AI - active work

Updated: 2 December 2026. User explicitly requests the complete AMO feature before resuming Quant/AI.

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
- [~] Recheck current prices, eligibility and session before opening-session execution. Internal execution passes local accounting tests; actual MySQL fill recovery and trusted-data acceptance remain.
- [~] Finish execution/cancellation races, worker recovery and duplicate-fill prevention. Local race/rollback/restart-style worker cases pass; actual database restart/restore for new fills remains.
- [~] Add the order screens and complete real-browser/mobile checks. Opt-in form/list/cancel/retry screen passes code checks; rendered/mobile acceptance remains.
- [ ] Verify the complete feature against trusted data before enabling it.

**Latest evidence:**88selected backend tests passed, including opt-in runtime rejection of missing reviews and local fill/worker/race checks.65frontend tests, lint and build pass for the opt-in screen. Five existing enabled MySQL reservation/recovery checks also passed; new fill recovery and rendered/trusted-data acceptance remain open. All flags remain off; full AMO is not complete.


Feature acceptance requires the full safe path: reviewed source/session preparation, owned APIs, opening-session fill/accounting, cancellation/expiry/recovery, usable screens and scoped browser verification, then integrated data/security/financial/restart checks. Missing trusted inputs must stay unavailable; no guessed prices, tick units or calendars. Local synthetic tests do not establish live-data acceptance.

## Learning hold and completion rule

Quant/AI remains on hold. No live model or deployment is authorized. Owner dependencies stay exclusively in [DEPLOYMENT_CHECKLIST.md](DEPLOYMENT_CHECKLIST.md). Remove this AMO section only when all its work is complete with evidence, or following a new explicit user deferral. Keep the whole feature active across implementation checkpoints; do not present a tested subunit as full completion.
