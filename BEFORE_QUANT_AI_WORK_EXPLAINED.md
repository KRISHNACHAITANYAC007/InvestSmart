# What we were building before Quant and AI

Updated: 29 November 2026. This explains the core work in simple words. The live task list is [V3_SIMPLE_CHECKLIST.md](V3_SIMPLE_CHECKLIST.md); exact test evidence is in [PROJECT_HANDOFF.md](PROJECT_HANDOFF.md).

## Why the earlier work took many steps

InvestSmart already has paper orders, a virtual wallet and holdings. We were making the records behind those features agree before presenting financial reports. A number that looks correct on a screen is not enough: we must check who owns it, where it came from, whether it was counted twice and what happens after a failure.

Example: you set aside INR 1,000, spend INR 800 and receive INR 200 back. That is not INR 2,000 of spending. Setting money aside, spending it and returning unused money are different events. We built checks to preserve those differences.

## 1. Checking the virtual-money records

We added readers that examine saved money movements without changing balances. They compare the movement with its supporting records, including money reserved, spent, returned or waiting to settle.

We also checked partly borrowed paper investments. Your contribution, borrowed money, interest charged and interest paid must remain separate. Missing supporting history stays unknown; it must not become a made-up zero.

## 2. Preventing double counting

One simulated trade can have an order, several fills, fees and funding records. Older and newer records can describe the same event. We built matching and grouping checks so the same trade or charge is not added twice.

Example: two fills have fees of INR 2 and INR 3. The order total is INR 5. The report must not calculate 2 + 3 + 5 = 10. Some uncertain older links remain unsuitable for complete account totals.

## 3. Checking failures and database work

Selected readers were tested while records changed, after database restart and after restoring synthetic backups. We also measured selected database queries on bounded synthetic histories and added the two approved reporting indexes to help date-range lookups.

These checks apply to the tested scenarios. They do not prove unlimited capacity or certify the current whole application for deployment.

## 4. Building the report API, page and download

The report API gives the signed-in user their own bounded date-range results. It rejects account selectors, limits requests, preserves exact money and avoids exposing internal evidence identifiers.

The report page lets you choose a UTC date range and inspect saved rows. It distinguishes selected direct changes from grouped changes; those are alternative views, not numbers to add together. JSON downloads preserve exact decimal amounts and missing-history warnings.

We added simple explanations for pending credits, reservations, transfers and delivery records, plus reasons a summary is unavailable. Frontend code tests, lint and builds pass for these changes. Actual browser/mobile interaction and file-saving checks are still unfinished.

## 5. What the reports still cannot claim

Selected verified money changes are not automatically whole-account profit, expenses or historical balances. Those wider figures remain unavailable where old history, other products or calculation methods cannot be reconciled.

We will not invent opening balances or reconstruct missing evidence just to mark reporting complete. The remaining scope and limits stay on the checklist.

## 6. Current work: orders placed while the market is closed

An after-market paper order is saved now and considered during a later verified trading session. It is not an immediate trade or a promise that it will fill.

The first dispatch policy is tested: wait for a supplied session window, confirmed open status and fresh quote; cancelled/finished orders do nothing. It requests a final locked check rather than executing. The storage definition now passes isolated schema tests, but a working persistent queue, money reservations, cancellation/retry handling, opening worker and screens still need implementation. The storage migration, replay, restart and backup/restore now also pass isolated MySQL tests. This does not yet test actual order submission, cancellation or opening execution.

Example: you queue a limit buy at INR 100. A future worker must recheck the account, listing, live session, fresh price and reserved funds. If the price does not satisfy the limit, it cannot pretend the order filled. A retry must not buy twice; cancellation must return only the money still reserved.

## What remains before further Quant and AI development

- Finish the supported core reporting work and its remaining acceptance checks.
- Build after-market orders and order baskets with safe money handling.
- Add the planned price alerts and permitted market-depth information.
- Complete the remaining paper futures, secured-options, mutual-fund/SIP, ETF and bond work in the core roadmap.
- Check core financial correctness, ownership/security, concurrency, restart/backup recovery and desktop/mobile behavior.

This is substantial unfinished work, not a verified 15-hour remainder. Some parts need external data or manual acceptance; personal actions are tracked only in [DEPLOYMENT_CHECKLIST.md](DEPLOYMENT_CHECKLIST.md).

## What is happening with Quant and AI

Some offline Quant foundations and a local mock portfolio helper were already built. No live AI model is connected. Further Quant and AI implementation is held by your instruction so you can catch up with learning; existing code is preserved.

Core completion will not silently restart those features. The learning/resume gate is recorded in the deployment checklist. Software implementation never marks your learning topics complete.

## How completed work is saved

Each completed, verified work unit is committed and pushed to the existing GitHub progress branch. Temporary edits, secrets and generated caches are excluded. GitHub upload does not publish or deploy the application.
