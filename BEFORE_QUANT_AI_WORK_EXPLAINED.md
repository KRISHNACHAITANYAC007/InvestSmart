# InvestSmart: core work now and the experience after Quant + AI

## 2026-12-07 latest owner decision — all core work before Quant/AI

- [x] Verified starting branch 0d7fbe462d44a6498ffe6a5a61722ff97ead7538. Owner explicitly moved all remaining deferred core work into BEFORE_QUANT_AI_CHECKLIST.md after the currently active reports, baskets and price alerts, with AMO acceptance still active. Market depth, futures, secured option selling, mutual funds/SIPs, additional eligible ETFs/bonds and combined core completion checks are no longer deferred.
- [x] Preserve existing implementation/test evidence and feature scope; AFTER_QUANT_AI_BACKLOG.md is now empty of pending core work. All active feature acceptance gates and separate learning readiness confirmation precede Quant/AI. Earlier dated priority statements below are historical and superseded by this decision.
- [ ] Next: resume owned basket preview adapter and independently testable basket lifecycle and price-alert foundations while finishing feasible reporting and AMO acceptance. Then proceed through market depth, futures, secured options, funds/SIPs and eligible ETFs/bonds, followed by combined core checks. Continue safe independent units when another requires trusted inputs or a full application host; never mark blocked acceptance complete.
- [~] Documentation-only priority change; no application test rerun, schema/API/runtime change, feature activation, live data installation, real orders, retained-account operation, Quant/AI work, merge or deployment. Preserve all owner-only and trusted-data gates in DEPLOYMENT_CHECKLIST.md. Final integrated release regression after Quant/AI and production gates remain required.

## 2026-12-07 latest priority decision — current authority

Owner reactivated financial reports (CORE-05), basket orders (CORE-03) and price alerts (CORE-04-A) before Quant/AI, alongside whole-feature AMO acceptance. Earlier deferrals below are superseded only for these selected features. Market depth (CORE-04-B), futures, secured options, mutual funds/SIPs, additional ETFs/bonds and final release-wide checks remain deferred. Current work and acceptance are tracked in BEFORE_QUANT_AI_CHECKLIST.md; deferred scope in AFTER_QUANT_AI_BACKLOG.md. Reports remain partial: contradictory initialization coverage guard fixed and 11 isolated tests passed; next bounded report reconciliation and export compatibility, followed by offline basket preview and price-alert definition/evaluation. Full app and rendered acceptance are still pending. No unverified feature activation, real orders, Quant/AI learning resumption, merge or deployment authorized.

## 2026-12-02 latest priority clarification

The user now requests the whole AMO feature completed before Quant/AI, rather than only isolated acceptance units. BEFORE_QUANT_AI_CHECKLIST.md tracks that complete active scope; other independent products remain deferred. Earlier same-day scope notes below are superseded for AMO only. Quant/AI learning hold, activation safeguards and deployment pause remain.


## 2026-12-02 priority change ? current authority

The user deferred independent trading products, complete reporting and release-wide acceptance until after Quant/AI. Only the three essential checks in [BEFORE_QUANT_AI_CHECKLIST.md](BEFORE_QUANT_AI_CHECKLIST.md) precede the existing resume gate. [AFTER_QUANT_AI_BACKLOG.md](AFTER_QUANT_AI_BACKLOG.md) preserves unfinished scope and evidence. Older core-first ordering below is historical and superseded. Existing source/default-off settings remain; the learning hold and separate activation/deployment gates remain in force.


Updated: 29 November 2026. The first part explains the core work already underway. The second part explains the planned experience after Quant and AI, starting from the V2 features you already understand. The live task list is [V3_SIMPLE_CHECKLIST.md](V3_SIMPLE_CHECKLIST.md); exact test evidence is in [PROJECT_HANDOFF.md](PROJECT_HANDOFF.md).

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

The first dispatch policy is tested: wait for a supplied session window, confirmed open status and fresh quote; cancelled/finished orders do nothing. It requests a final locked check rather than executing. The storage definition passes isolated schema tests. An internal submit/cancel service now passes H2 tests for reserving funds, retrying safely, cancelling and rolling back failures. It is not enabled for users: MySQL service recovery, further race/security cases, API, opening worker and screens remain unfinished. The storage migration, replay, restart and backup/restore now also pass isolated MySQL tests. This does not yet test actual order submission, cancellation or opening execution.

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

---

# **After Quant + AI: how InvestSmart is intended to work**

**Read this as a future product walkthrough, not a list of features already available.** No live AI model is connected. Further Quant and AI implementation remains held for your learning. Writing this explanation does not resume that implementation.

You already understand V2: find a stock, inspect its information, place a paper order and check your holdings or virtual balance. The planned expansion keeps that workflow and adds a way to investigate trading ideas, calculate their historical behavior, understand the evidence and eventually run explicitly activated paper strategies.

## **1. The three parts working together**

| Part | Its job | Example |
| --- | --- | --- |
| Existing InvestSmart core | Own accounts, listings, virtual funds, orders, holdings and money records | Record a paper purchase and keep its cash and holdings correct |
| Quant Engine | Apply precise rules to validated data and calculate research results | Calculate moving averages, simulate a strategy and produce a trade log |
| AI assistant | Understand a request, propose permitted tool requests and explain returned evidence | Turn your strategy description into settings and explain a computed drawdown |

Quant is the calculation engine. AI is the language interface. Existing trading/accounting services remain responsible for your paper account. These responsibilities stay separate even though you use them through one application.

**The intended research flow:**

Your idea -> validated strategy settings -> checked historical dataset -> Quant simulation -> saved results -> charts and AI explanation.

**The intended paper-execution flow, later:**

Reviewed strategy and risk settings -> explicit activation -> current market checks -> independent risk checks -> existing paper-order/accounting services -> monitored positions and records.

Research does not automatically become trading. An AI explanation does not activate a strategy.

## **2. What you would see on the website**

These are planned sections, not screens that all exist today. They can share navigation and components instead of becoming separate applications.

- **Portfolio and orders:** the familiar manual paper-trading experience, with clearer money records and the planned core additions.
- **Strategy builder:** choose a strategy and its settings, with descriptions of what each setting means.
- **Backtesting lab:** select available instruments, dates, capital and costs, then submit a bounded historical experiment.
- **Results:** inspect trades, cash, holdings, equity changes, drawdown, fees and limitations.
- **Research comparison:** compare saved runs whose assumptions are visible rather than just ranking attractive returns.
- **AI companion:** ask questions about permitted portfolio or research evidence.
- **Automated paper strategies, later:** review active runs, independent risk limits, rejected trades and pause/stop controls.

You should still be able to create research and inspect results using normal forms if AI is unavailable. The first useful version will be smaller than the full long-term vision.

## **3. A complete future example: from an idea to a backtest**

Suppose you say:

> Create a strategy that buys when the 20-day EMA crosses above the 50-day EMA, exits on the reverse crossing, and test it with INR 1,00,000 of virtual research capital.

This is an example of intended future behavior. Daily/session-aware datasets and complete backtesting are not implemented today.

### Step A: turn the sentence into visible settings

The assistant proposes a structured configuration: EMA crossover, fast period 20, slow period 50, long-only entries and reverse-cross exits. You see the instrument, date range, capital, position-size rule and cost assumptions in a form or review panel.

If the instrument or dates are missing, the system asks for them or offers clearly disclosed choices. It cannot silently claim that your vague request was a complete experiment. Entry signals, exit signals, stop-loss and position sizing are separate settings; it must not invent a stop-loss percentage you never chose.

### Step B: validate the request on the server

Normal application code checks supported strategy types, valid period bounds, allowed instruments, resource limits and your access. The assistant cannot insert arbitrary Java/Python code, SQL, a provider URL or someone else's account ID.

The first engine is intended for a bounded single-instrument, long-only simulation. A request for a large multi-stock universe may be unsupported or require a later version. For an historical index universe, today's constituent list cannot automatically stand in for the past.

### Step C: check the market data

The system needs real authorized data, correct instrument identity, timestamps, session coverage and an explicit adjustment policy. A stock split can change historical prices; treating adjusted and unadjusted data as interchangeable could distort the experiment.

Missing candles remain missing. A chart that looks smooth does not prove complete research history. If only part of your requested period is supported, the app must explain that limitation rather than invent the rest or silently change the dates.

Unknown original publication times cannot be replaced with a guessed candle-close time. There is also a difference between the date a candle describes and when its value or revision was actually observed. Future research must disclose whether it uses reconstructed history with stated assumptions or genuinely supported point-in-time evidence.

### Step D: calculate indicators and crossings

Quant calculates the two EMAs from the supplied closes. Early bars need warmup before there is enough information. A crossing needs a previous comparison and a current comparison; merely starting above the slower average does not prove a new crossing occurred.

The indicator result at a bar's close cannot be treated as information available before that bar finished. Our existing offline kernels expose their numerical and gap policies; future session-aware behavior must be explicit rather than assumed.

### Step E: simulate subsequent execution

A signal formed from a completed bar does not get to buy at an earlier price in that same bar. A simulator needs a disclosed later execution rule, such as a subsequent eligible bar open, plus slippage and costs.

The current timing prototype uses the next contiguous open and an explicitly simplified zero-latency event order. It is only a candidate planner. It does not prove that an exchange could fill a real order at that opening price.

A future ledger must then check cash, position size and current holdings. It cannot buy with unavailable money, sell nonexistent holdings or ignore fees to make an order affordable. Missing execution data must produce a clearly recorded unfilled/rejected outcome.

### Step F: save and explain the experiment

The intended saved run binds the data snapshot, strategy parameters, cost/risk settings and engine policies. You can inspect why each trade was proposed, whether it executed and how cash and holdings changed.

AI receives permitted results from the engine. It might explain that fees reduced a return or that the worst decline occurred during a particular recorded period. It cannot announce a return, invent a trade or assign a cause that the supplied data does not establish.

## **4. Research capital and your paper wallet are different**

A historical experiment must not debit your existing wallet, change your actual paper holdings or create account trade-history rows. It uses a separate in-memory or stored research ledger.

You could compare two experiments using the same starting research capital without spending that capital twice from your account. Each run has its own cash, holdings and results. If you later activate a paper strategy, that separate operation uses the real existing virtual-account constraints.

**Illustration only, not an actual backtest result:** start with INR 1,00,000; buy 10 shares at INR 100 with an INR 5 fee and later sell them at INR 110 with another INR 5 fee. Assume zero slippage just for this arithmetic example.

- After buying: research cash = 100000 - 1000 - 5 = 98995; holdings = 10 shares.
- After selling: proceeds after fee = 1100 - 5 = 1095; research cash = 100090; holdings = 0.
- Net simulated profit = INR 90, not INR 100, because fees total INR 10.

The actual engine must calculate these records, including its disclosed rounding. This illustration neither predicts profit nor proves the strategy works. Real configured slippage would also affect execution prices.

## **5. What the results would mean**

| Result | Simple interpretation | Boundary to remember |
| --- | --- | --- |
| Trade log | The recorded simulated buys, sells and rejected/unfilled attempts | A signal is not necessarily a fill |
| Equity curve | Research cash plus the recorded value of open holdings over time | Open positions affect value even before selling |
| Return | Change in research value under the stated assumptions | It is not a guaranteed future return |
| Drawdown | How far value fell below a previous high | It is not the same as one losing trade |
| Win rate | Fraction of eligible completed trades classified as winners | High win rate alone does not imply overall profit |
| Risk-adjusted metrics | Returns evaluated alongside variability or downside | Formulas, frequency and undefined cases must be disclosed |
| Benchmark comparison | Comparison with a defined reference investment | Dates, data, costs and cash-flow assumptions must be comparable |

Not every metric will be available for every run. No trades, too little history or zero variability can make some statistics undefined. The correct output may be unavailable rather than zero or an attractive score.

## **6. What the AI connection actually does**

The proposed model adapter sends a limited request to the chosen language model. The model can propose calls to allowlisted tools. Our server validates those arguments and permissions, runs permitted operations and returns minimized evidence for explanation.

Example sequence:

1. You ask to test a strategy.
2. AI proposes a strategy-validation request.
3. Server checks and shows the settings and assumptions.
4. A permitted backtest submission creates an owned, bounded job when that feature exists.
5. Quant calculates; a status tool reports progress and a result tool retrieves the saved outcome.
6. AI explains the actual outcome and its limitations.

Names such as validateStrategy, submitBacktest and getBacktestResult in planning documents are proposed tool contracts, not tools currently connected to a model. Model-generated text is never financial calculation evidence.

A basic portfolio assistant can use existing portfolio readers without a Quant dependency. For example, it could explain a supported equity concentration calculation. Sector analysis needs sector evidence; a question about why prices moved needs relevant sources and still may not have an established causal answer.

Credentials and unnecessary personal information stay outside model-visible data. External text, including market/news content, must not become instructions to bypass tool permissions. The app must limit request size, cost, steps, time and results. Provider failure must not disable the calculation engine or approve an operation.

## **7. Later: activating an automated paper strategy**

Backtesting studies a historical interval. Automated paper trading applies a strategy to subsequently arriving market observations using virtual-account services. Neither is real-money broker execution.

The intended activation flow is: choose an immutable strategy version, inspect risk/data settings, explicitly activate through an authenticated control, and monitor the resulting paper run. Asking for a backtest or saying a conversational yes must not silently start a persistent run.

For each prospective paper order, server rules independently check account status, market/session data, freshness, supported listing, holdings, available funds, exposure and the configured risk limits. Relevant reservation/fill/journal changes use the same existing accounting boundaries. AI cannot waive a failed check.

A repeated worker attempt must not place the same paper order twice. A crash must not lose a reservation or invent a successful fill. Pause, stop and emergency suspension need clear behavior; stopping a strategy must not be described as instantly liquidating every position unless that separate behavior is explicitly implemented and confirmed.

These persistence, risk and recovery features are planned. The existing offline signal and timing classes do not implement them.

## **8. How the parts would fit behind the screen**

The working direction is Java-first inside the existing Spring backend, reusing the current frontend, database, provider identity and security/accounting services. A separate Python service is not currently required for the initial deterministic engine. That decision can be revisited if a later ML need justifies it.

| Boundary | Intended responsibility |
| --- | --- |
| Frontend | Forms, clear assumptions, owned job status, charts and explanations |
| Existing server security | Signed-in identity, permissions, sessions and request protection |
| Data adapters | Authorized acquisition and explicit source/time/adjustment evidence |
| Quant code | Deterministic indicators, rules, simulation accounting and metrics |
| Research storage/jobs | Versioned owned requests/results, bounded work and recovery |
| AI adapter/tools | Limited model requests, validated tool proposals and grounded explanations |
| Paper trading bridge | Explicitly activated execution through existing account services |

A form or AI request reaches the same server-side rules. A second interface must not create a second, weaker route to money changes. Database tables and migrations will evolve incrementally; this explanation does not claim those research/job/run tables exist today.

## **9. First useful version versus the longer vision**

The initial research target is trustworthy bounded inputs, a small set of checked indicators/strategies, single-instrument long-only backtesting, costs/risk assumptions and meaningful results, followed by an owned research interface and controlled AI explanation tools.

Larger strategy comparisons, walk-forward/out-of-sample experiments, correlation/portfolio optimization and experimental ML belong to later stages. They are not automatically requirements for the first research MVP or a reason to add infrastructure prematurely. ML would need appropriate time-series validation, baselines and reproducible evaluation; adding a chatbot does not create a trained predictive trading model.

The existing core roadmap also remains real work: reports, after-market orders, baskets, alerts and planned paper products. Those features and Quant/AI do not become complete just because the final product is described here.

## **10. What exists today and what does not**

| Area | Current status on 29 November 2026 |
| --- | --- |
| Core paper platform | Existing functionality preserved; V3 core additions and acceptance remain unfinished |
| Reporting | Bounded API/page/JSON download and scoped evidence checks implemented; complete-account history and browser/device acceptance remain limited |
| After-market orders | Dispatch policy/storage and isolated MySQL migration/recovery checks pass; internal submit/cancel accounting tested on H2 and scoped MySQL recovery; broader recovery/races, API/worker/UI unfinished |
| Quant inputs | Offline candle importer, supplied-session comparison, observation-time view and diagnostics tested; trusted research dataset integration unfinished |
| Indicators/signals | Offline SMA, EMA, RSI and typed SMA/EMA crossover kernels tested |
| Research execution | Bounded cost settings, typed request and next-open candidate planner tested; no actual simulation ledger/fills/results |
| Live AI | Not connected; existing helper is a local deterministic/mock foundation |
| Quant tools for AI | Planned, not registered or enabled |
| Automated paper strategies | Not implemented or activated |
| Real-money automation | Not authorized or enabled |

All claimed test evidence remains scoped to its own source snapshot and scenarios; these rows are not production certification.

## **11. How to use this explanation while learning**

Follow one path through the system: a candle -> an indicator -> a crossing -> an unfilled/filled simulation decision -> cash and holdings -> a metric -> an explanation. For each arrow, ask what inputs are trusted, what is calculated, what is saved and what can be unavailable.

Use [QUANT_ENGINE_LEARNING_GUIDE.md](QUANT_ENGINE_LEARNING_GUIDE.md) for formulas, source files, review exercises and interview preparation. Use [AI_LEARNING_ROADMAP.md](AI_LEARNING_ROADMAP.md) for model/tool/security concepts. Your learning progress is separate from implementation status.

For current work order, use the simple checklist. All personal setup, approval and resume dependencies remain exclusively in the deployment checklist. Further Quant/AI implementation is still held; this walkthrough changes no activation or deployment permission.

Core recovery update (29 November 2026): one enabled MySQL service test now checks duplicate submissions, restart, restoring an earlier queued backup and cancelling again without duplicating money movements. Five H2 service tests pass separately. The MySQL test datasource follows the synthetic container?s changing port; production connection-pool recovery and mixed-funding/cancellation races are still unfinished. No AMO endpoint or worker is enabled, and Quant/AI development remains held.

Core funding update (29 November 2026): selected H2 tests now check that pending restricted credits cannot fund an AMO purchase, cancellation restores the original settled/reusable buckets, and racing wallet withdrawal/order reservation cannot spend the same money twice. Cancellation racing with a replay also keeps one reservation and one return. All32selected tests passed. These checks do not enable AMO for users; expiry, broader MySQL/risk/recovery and opening execution are still unfinished.

Core expiry update (30 November 2026): internal after-market orders can now return reserved funds once when the saved session ends. Selected tests check the instant before/exactly at close, repeats, safe return to a suspended owner and cancellation racing with expiry.35local tests and a separate enabled MySQL recovery/race test passed. This is internal service behavior, not an activated background worker or user feature. Reporting provenance, trusted session data, remaining recovery/API/UI checks are still unfinished. Quant/AI implementation remains held.

Core reporting update (30 November 2026): tests now follow real AMO reservations and returns into the reports. A reservation is money kept aside, not an expense. Returning pending credit does not tell us its old cash destination, so the report leaves that history unavailable. Missing evidence also stays unavailable; reading a report never changes your balance. The selected43tests passed; AMO is still not enabled for users.

Core recovery update (30 November 2026): pending credit can settle while an AMO still keeps money aside. A new MySQL test checks that expiry then returns money to settled cash exactly once, including after restart or restoring an earlier backup. In its fictional example,499.85cash plus500.15reserved becomes1000cash. All27selected tests passed. These are test examples, not real trades; AMO is still disabled for users.

Core recovery update (30 November 2026): the internal expiry pass handles a small batch of due orders. Each order rechecks its state under the account lock before returning money. Tests force one failure and show that its money stays reserved while other orders finish; a later pass can retry it. All31selected tests passed, including temporary MySQL restart/restore checks. This recovery pass is not enabled for users or scheduled in the application.

Core hardening update (30 November 2026): expiry refuses a large surrounding money transaction so each order can recover independently. Tests now restart MySQL using the application's normal connection pool and confirm balances after recovery. A fictional11000order queue also checks that expiry finds a small batch through its index.26selected tests and33separate existing-function regressions passed. This does not enable AMO or certify public-server capacity.

Core session update (30 November 2026): the new offline reader needs a reviewed list saying whether every covered day is open or closed, with exact session times for open days. It does not assume that weekends always close or that a missing date is a holiday. Tests use fictional calendars, including a special Sunday session. Missing coverage blocks new reservations, while old reservations can still expire and return money. All37selected tests passed. No real calendar file or live AMO feature has been enabled.

Core session-file update (30 November 2026): the internal loader checks that a reviewed calendar file still has the exact version expected by server configuration. It loads both exchange files together, or rejects the replacement; it does not partly switch calendars. A checksum detects changed bytes, not whether the source is truthful. All15selected checks passed. No real file is installed or AMO feature enabled; next comes the listing eligibility guard.

Core listing check update (30 November 2026): recognising a stock's name or exchange code is not enough to reserve money for an AMO. The internal service now needs current server-side evidence that it is eligible for this cash-equity simulation and saves that evidence version. Missing or stale evidence stops the reservation; an already saved order can still be retried or have its money returned. Old queue rows keep an unknown version instead of invented history.42local and5separate MySQL checks passed using fictional source evidence. No live listing source or AMO feature has been enabled.

Core broker-data update (30 November 2026): the new read-only lookup asks for an exact stock identity and keeps explicit classification fields. It rejects missing or ambiguous records and limits response size and waiting time. A normal equity classification alone does not prove a stock is currently available: suspension checks, caching and final order rules still come next.47selected tests and4separate final deadline checks passed against local fixtures. No real-credential application lookup or live AMO feature has been enabled.

Core suspension-data update (2 December 2026): the new reader checks the full provider file listing suspended instruments. A broken or missing file cannot be treated as an empty list. The reader limits compressed and expanded sizes, rejects incomplete records, and sends no broker credential to the public file address.45selected tests passed with local fixtures. Next we combine this evidence with fresh classification data; the reader alone does not allow an order or enable AMO.

Core source-cache update (2 December 2026): the internal cache combines an exact stock classification with the suspension list. Both observations must still be fresh, and a newer stock lookup cannot extend an older suspension check. Preparing data happens before the money transaction; checking saved data while reserving money makes no network call.48selected tests passed, including a real internal reservation/expiry flow with synthetic sources. The cache is temporary, so durable evidence records and final order rules still come next. AMO remains disabled.

Core checklist/evidence update (2 December 2026): follow BEFORE_QUANT_AI_CHECKLIST.md for remaining work before resuming Quant/AI. The next evidence record now keeps the source facts and derives its version from all of them, so changing a retained fact changes that version.41selected tests passed. This record contract does not yet write to a database; durable storage stays unfinished and is next.

Core durable-evidence update (2 December 2026): prepared stock evidence is now saved before the cache can use it. Its original facts remain readable after the cache is lost or MySQL restarts. New reservations check the saved record; missing or changed facts block new eligibility instead of trusting an old cache entry. Original order retries and refunds still work safely.58selected tests passed, including temporary MySQL upgrade/restore cases. This completes the tested internal storage step; AMO remains disabled while price/quantity rules, APIs and opening execution are unfinished.

Core quantity/price update (2 December 2026): new internal orders check their maximum quantity and permitted price step before keeping money aside. A limit that misses the tick is rejected, not silently rounded. The accepted unit, tick and quantity bounds are saved with the order; old rows keep unknown terms.58local and5separate MySQL checks passed. The real broker's tick-unit mapping is still unconfirmed, so the default remains unavailable. Synthetic examples such as a0.05step test the maths only; they do not certify a live source. AMO and further Quant/AI remain disabled/held.
