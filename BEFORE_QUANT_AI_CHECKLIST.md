# Before Quant and AI - active work

Current checkpoint (7 December 2026): verified two report export compatibility tests and added unregistered basket preview and price-alert policies (22 basket + 28 alert offline Java checks passed). Report reconciliation and full browser/file-save acceptance remain open; basket and alert persistence/API/runtime are not implemented. AMO acceptance and prior scoped evidence remain unchanged. See DEPLOYMENT_CHECKLIST.md for canonical external inputs. AMO stays off and Quant/AI held.

Updated: 7 December 2026. Owner explicitly requests complete AMO, reports, basket orders and price alerts before resuming Quant/AI.

The earlier three essential foundation reviews remain complete with evidence in [PRE_QUANT_AI_FOUNDATION_REVIEW.md](PRE_QUANT_AI_FOUNDATION_REVIEW.md). The user has now returned the whole after-market paper-order feature to this checklist. Individual tested components do not complete the feature. Reports, baskets and price alerts were reactivated on 7 December. Unselected products, market depth and release-wide checks stay in [AFTER_QUANT_AI_BACKLOG.md](AFTER_QUANT_AI_BACKLOG.md).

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
- [~] Add the order screens and complete real-browser/mobile checks. Opt-in form/list/cancel/retry, refresh recovery and owned actual-fill/fee/waiting display pass70frontend tests/lint/build; browser host is unavailable, so rendered/mobile acceptance remains.
- [ ] Verify the complete feature against trusted data before enabling it.

**Latest evidence:** full local backend package passed820tests, with31opt-in tests skipped and0failures/errors; frontend70tests/lint/build passed. Separate enabled MySQL opening-fill recovery and receipt projection check passed after restart/restore. Skips are not passes and the local build is not release acceptance. Browser/rendered/mobile, primary broker tick-unit/trusted-data and final acceptance remain open. Flags stay off; full AMO remains active.


**Current state:** isolated verification passes for the changed helpers; full current frontend regression, build and lint remain pending. The next acceptance checks are waiting on the canonical AMO inputs in [DEPLOYMENT_CHECKLIST.md](DEPLOYMENT_CHECKLIST.md#open-items-needed-from-you). Do not reopen completed work or mark AMO complete while rendered and trusted-data evidence is missing.

Feature acceptance requires the full safe path: reviewed source/session preparation, owned APIs, opening-session fill/accounting, cancellation/expiry/recovery, usable screens and scoped browser verification, then integrated data/security/financial/restart checks. Missing trusted inputs must stay unavailable; no guessed prices, tick units or calendars. Local synthetic tests do not establish live-data acceptance.

## Financial reports — CORE-05 (active)

- [x] Existing owned, bounded journal API, report UI and JSON export have earlier scoped verification; unsupported full-account totals remain unavailable.
- [x] Reject contradictory coverage flags at exact initialization instant, including nanosecond boundaries. Two new tests reproduced the defect; all 11 focused presentation tests pass after repair.
- [x] Verified two additional export compatibility tests for inconsistent coverage, unavailable summaries, exact money and separate alternatives.
- [~] Complete supported period-report scope, using existing evidence only; preserve missing history, alternative direct/grouped views and unavailable complete-account totals.
- [ ] Complete current full frontend regression/lint/build, rendered desktop/mobile, keyboard/accessibility and actual JSON file-save/open acceptance.
- [ ] Verify selected release report money movements without double counting.

## Basket orders — CORE-03 (active)

- [x] Offline bounded CASH equity limit-buy basket definition and supplied-preview aggregation; 22 synthetic checks passed. No runtime or reservation.
- [~] Implement owned server preview adapter using existing per-ticket checks and one consistent cash snapshot. A preview reserves nothing and never guarantees fills.
- [ ] Design shared cash/holding reservations, per-leg identities and explicit outcomes without creating a second ledger.
- [ ] Implement owned submission, cancellation, recovery and retries; verify partial success, insufficient funds, concurrent requests and crash/restart behavior.
- [ ] Verify guarded APIs, UI and final financial/security acceptance before enabling anything.

## Price alerts — CORE-04-A (active; market depth stays deferred)

- [x] Offline one-shot price-alert definition and pure evaluation; 28 synthetic checks passed, including stale/future/replayed quote and expiry cases.
- [~] Wire owned alert management and trusted fresh-price adapter; candidate decisions do not trigger notifications or change accounts.
- [ ] Implement management and evaluation with idempotent trigger/history, unavailable/stale-data behavior and restart recovery.
- [ ] Verify owned API, in-app notification behavior, lifecycle and accessibility; external channels or new paid services are not authorized.
- [ ] Final trusted-data and integrated acceptance before activation.

## Learning hold and completion rule

Quant/AI remains on hold. No live model or deployment is authorized. Owner dependencies stay exclusively in [DEPLOYMENT_CHECKLIST.md](DEPLOYMENT_CHECKLIST.md). Remove each active section only when all its work is complete with evidence, or following a new explicit user deferral. Keep each reactivated feature active across implementation checkpoints until scoped completion or explicit owner deferral; do not present a tested subunit as full completion.
