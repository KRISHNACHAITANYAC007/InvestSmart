**CURRENT OWNER POLICY —26 December2026 (supersedes old entry ordering):** [Essential Q01–Q13 gate](docs/preparation/ESSENTIAL_QUANT_ENTRY_GATE.md) controls isolated generated-only Quant/AI entry;110/110 is retained for final integrated acceptance, not the current entry prerequisite. [All33 deferrals and safeguards](docs/preparation/DEFERRED_33_ACCEPTANCE_REGISTER.md) preserve77 COMPLETE/23 PARTIAL/10 OPEN without promotions. The current mission authorizes isolation foundation only; actual strategies/backtesting/ML/LLM/RAG or integration require a separate new explicit owner authorization (Q13 HOLD).₹0, no owner financial writes or credit release, no credentials/provider/model/network in research, no public deployment. SEC-03 OPEN; production NO-GO. Personal learning statuses unchanged.

**Historical checkpoints and original acceptance wording below:** old core-first/110-before-Quant scheduling statements are superseded for isolated entry only; accepted evidence, original requirement conditions, financial preservation, security and later activation/deployment restrictions remain intact.

# Quant Engine learning guide

**Historical10-Dec2026 gate (superseded for isolated entry):** InvestSmart Quant/AI project development stays locked until the original frozen 110/110 core acceptance and explicit Phase 4 learner-readiness confirmation. Earlier wording about development not waiting for study does not override this gate. Independent personal course study may continue. No topic ID or personal learning completion changed. See [directive](docs/preparation/PHASE3_INDEPENDENT_FIRST_110_DIRECTIVE.md).

Your stated approximately56hours of Quantra study is an independent learning plan, not verified course completion. Development does not wait for study. Stable topic IDs below; only your confirmation can mark personal learning complete. All topics start **Not confirmed**, regardless of software status. Study hours are rough and overlap course material.

| ID | Feature/concept | Maths/CS/algorithm | Review exercise | Hours |
| --- | --- | --- | --- | --- |
| QL01 | Q1 trustworthy candles and time | Decimal order, OHLC inequalities, UTC/intervals, immutable records, O(n) validation/hash | Explain why missing rows are not holidays, zero volume differs from missing volume, digest is not permission | 3–5 |
| QL02 | Q2 provenance and datasets | Keys/versioning, calendars vs durations, adjustment factors, point-in-time availability | Trace listing→provider→snapshot; identify information unavailable on signal day | 4–6 |
| QL03 | Q3 indicators | Mean, weighted recurrence, rolling windows, warmup, numerical policy | SMA(n)=sum(last n closes)/n; independently work [10,12,14]→12 for n=3; compare prefix results | 5–8 |
| QL04 | Q4/Q5 strategy/backtest | State machines, event ordering, double-entry intuition, idempotency | Signal from close_t must not buy at an already known close_t; write trade/cash/unit ledger by hand | 8–12 |
| QL05 | Q6 return/risk metrics | r=V_end/V_start−1 without cash flows; drawdown=V/previous peak−1; sample variance and annualization assumptions | Distinguish no trades, zero variance, losses, undefined ratio and genuine zero | 6–10 |
| QL06 | Q7/Q9 jobs/paper automation | Transactions, shared locks, deduplication, cancellation races, restart | Crash between reserve and fill; identify the existing authoritative journal | 5–8 |
| QL07 | Q8 AI tooling | JSON schemas, principal-bound authorization, quotas, injection boundaries | Explain why a model cannot invent a Sharpe ratio or activate a paper strategy | 3–5 |
| QL08 | Q10 research/ML | Time splits, leakage, baselines, multiple testing, stationarity, optimization constraints | Explain why random train/test splits and today's survivors can mislead | 8–12 |

Best initial free resources: [Upstox candle contract](https://upstox.com/developer/api-documentation/v3/get-historical-candle-data/), [NIST time-series assumptions](https://www.itl.nist.gov/div898/handbook/pmc/section4/pmc442.htm), [CFA model validation](https://rpc.cfainstitute.org/-/media/documents/article/rf-brief/investment-model-validation.pdf). Read selectively; these do not grant market-data rights.

Q1 source: src/main/java/com/example/investsmart/quant/QuantCandleSeries.java; tests: src/test/java/com/example/investsmart/quant/QuantCandleSeriesTests.java. Current implementation validates shape/order/closed-bar bounds and exposes noncontiguous transitions without inventing data. It neither verifies calendar coverage nor executes a strategy.

Interview questions: Why BigDecimal rather than floating-point money? What is an immutable snapshot? Why reject out-of-order inputs instead of silently sorting? How do you bound compute/memory? Why can an ordinary chart cache leak future or incomplete information? What does a content hash prove and not prove? Explain the difference between research ledger and live paper-wallet accounting.

Internship explanation after verification: “I introduced a bounded, deterministic candle-series contract as the foundation for research. I made missing coverage explicit and preserved existing financial writers.” Do not claim a backtester, AI trader, ML predictor or measured throughput until implemented and tested.

Change log2026-11-28: guide created for user-authorized Quant expansion; QL01 foundation written, test verification pending. Personal learning statuses unchanged. Add formulas/examples/source paths and interview explanations incrementally for each later feature.

## Q3a offline SMA policy - 2026-11-28

Source: src/main/java/com/example/investsmart/quant/SimpleMovingAverage.java; tests: src/test/java/com/example/investsmart/quant/SimpleMovingAverageTests.java. SMA_t=(C[t−n+1]+…+C[t])/n for a complete contiguous window. Maintain an exact BigDecimal rolling sum; divide once to12decimal places using HALF_EVEN. Missing warmup values are null with WARMUP status, never zero. Point availability is the input bar end, not its start. Policy ID: sma-close-reset-gap-scale12-half-even-v1.

Deliberate conservative rule: any noncontiguous elapsed-time transition clears the window and restarts warmup. This avoids silently treating missing observations as contiguous; it is not exchange-calendar-aware daily SMA and may reset across legitimate session closures. A later reviewed dataset/session policy must explicitly decide trading-bar continuity. Synthetic numeric work may proceed independently of Q2, but actual research/provider integration still requires Q2 provenance/rights/calendar/availability. No signals, order fills or profitable backtest are implemented.

Independently computed exercises: [10,12,14,16],n=3→[warmup,warmup,12,14]; [1,1,2],n=3→1.333333333333. Append a huge future close and explain why earlier outputs cannot change. Complexity: O(number of bars) arithmetic operations with O(n) rolling memory plus one output point per bar; decimal bit-cost still exists. No measured performance claim.

Learning QL03 remains Not confirmed. Read arithmetic means/rolling windows before review if useful, but study is not a development gate. Interview: why avoid rounding each term, why expose warmup, what can a prefix test prove/not prove, and why is next-bar execution a separate engine concern? Implementation tests are pending at this checkpoint; only executed evidence can upgrade software status.
Verification2026-11-28:6candle and6SMA cases passed;64selected tests total with existing regressions, exit0, evidence target/quant-sma-verification.json. QL01/QL03 personal learning remain Not confirmed. No backtest, strategy signal or performance metric is implemented by these tests.

## QL02 incremental implementation: response provenance - 2026-11-28

Personal learning status: Not confirmed. Software verification pending. Source: src/main/java/com/example/investsmart/quant/UpstoxResearchCandleImporter.java; tests: src/test/java/com/example/investsmart/quant/UpstoxResearchCandleImporterTests.java.

What/why: decode a supplied provider-shaped response into immutable exact candles without silently borrowing the chart cache's display assumptions. Prerequisites: JSON arrays/types, BigDecimal, UTC offsets, immutable records and hash functions; about 2-3 hours within QL02's existing estimate, not additional required course time. Best free reference: [official Upstox V3 candle schema](https://upstox.com/developer/api-documentation/v3/get-historical-candle-data/).

Example: 09:15+05:30 = 03:45Z; a one-minute bar ends at 03:46Z. Retrieval at 04:00Z does not prove that a revised historical close was published at 03:46Z. Algorithm: bound JSON, validate seven typed fields, parse offsets, require one strict ordering direction, reverse newest-first once, then validate complete series. O(n) bar work plus bounded payload parsing/hashing; no throughput measurement. No data is interpolated.

Two fingerprints answer different questions: SHA256(exact UTF-8 response) detects representation changes; canonical series SHA256 normalizes numeric representation and order after validated reversal. Snapshot fingerprint additionally binds parser version, retrieval time and descriptive origin. None proves authenticity, rights, complete coverage, adjustment policy or point-in-time availability. A label saying provider response is not evidence that a trusted transport fetched it.

Interview questions: Why can two equivalent offset timestamps be duplicates? Why reject mixed order? Why are raw and semantic hashes different? Why does fetchedAt not prevent look-ahead bias? Explain why a successful decoder still cannot enable backtesting. Internship explanation after test verification: introduced an offline bounded provider-response boundary that preserves UTC instants/exact prices and makes missing provenance explicit. No AI/backtest/returns claim.

Learning change log: added QL02 decoder algorithm, trust limits, files, examples and review questions; no learner completion inferred.

QL02 software evidence:8importer tests passed within72selected tests (Maven exit0), including independent UTC and raw SHA256 expectations, invalid/duplicate/open bars, JSON bounds, metadata and unverified trust labels. Personal learning remains Not confirmed.

## QL02 incremental implementation: supplied-session coverage - 2026-11-28

Personal learning status: Not confirmed. Source: src/main/java/com/example/investsmart/quant/ResearchSessionCoverage.java; tests: src/test/java/com/example/investsmart/quant/ResearchSessionCoverageTests.java. Software verification pending. This checks whether bars match an explicit schedule, not whether that schedule is authoritative. Prerequisites: UTC Instant/Duration, sorted sequences, half-open intervals, immutable records; about1-2hours within QL02's existing estimate. Best initial free reference: the official Upstox candle contract linked above for timestamp/start semantics; the algorithm itself is independent of a provider.

For windows [a_i,b_i) and interval d, expected count M=sum((b_i-a_i)/d), requiring exact integer division. Let E be expected starts, A actual starts: missing=E minus A; unexpected=A minus E. Example: windows03:45-03:47 and next-day03:45-03:47 at1minute expect4bars, not1442; the closure is outside supplied windows. Within03:45-03:50, actual03:46/03:48 yields missing03:45/03:47/03:49. A03:45:30 bar is unexpected on a grid anchored at03:45.

Algorithm: two-pointer merge, O(M+N) comparisons after bounded schedule validation, O(number of discrepancies) result memory plus bounded inputs. Missing rows are timestamps only, never interpolated prices. Reject partial last bars because silently rounding an exchange window could change research results; future policies must handle those explicitly. No performance benchmark claimed.

Interview questions: Why can elapsed overnight gaps be legitimate? Why are settlement dates insufficient for intraday coverage? Why report both missing and unexpected bars? What does a perfect schedule match fail to prove? Explain how bounded inputs prevent accidental years of one-second work. Internship explanation after verification: built a deterministic session-grid comparison that detects gaps without inventing market calendars or prices. Do not claim an authoritative exchange calendar, backtester or research-ready dataset. Learning history unchanged.

QL02 software evidence2026-11-28:8supplied-session tests/83selected total passed with0failures/errors/skips; exact expected missing/unexpected timestamps and10000bar boundary independently asserted. No actual exchange-session authority, historical coverage certification or new learner completion.

## QL02 incremental implementation: retrieval vs historical availability - 2026-11-28

Personal learning remains Not confirmed. Source: src/main/java/com/example/investsmart/quant/RetrievalOnlyResearchView.java; tests: src/test/java/com/example/investsmart/quant/RetrievalOnlyResearchViewTests.java. Software verification pending. Prerequisites: immutable snapshots, timestamps and causal/event ordering. About1hour within QL02's existing estimate, not a new study gate. Free source: CFA model-validation reference linked above for evidence/bias review; the exact policy here is our conservative engineering choice.

For retrieved revision S, retrieval time F and decision cutoff T: visible(S,T)=empty if T<F, otherwise the supplied bars. Equality is inclusive. Candle time means the price interval; observation time means when this snapshot was actually recorded. Example: a25November candle downloaded28November is unavailable to a strict25November replay under this policy, even though its candle end is known. FetchedAt is still caller-supplied metadata here, not independently authenticated time.

Later revisions keep distinct snapshot/series fingerprints and cannot modify an already immutable earlier view. Unknown corporate-action adjustment basis is not raw/unadjusted, split-adjusted or total-return-adjusted. A descriptive origin/hash cannot prove publication history, authenticity or data rights. Reconstructed historical research may eventually declare different assumptions; do not confuse it with strict point-in-time evidence.

Algorithm: one cutoff comparison, immutable bounded view and existing fingerprints; series hashing/list validation remains O(number of bars), so do not call total construction O(1). No timing benchmark. Interviews: why is candle close not publication proof? How do revisions cause leakage? What is the difference between reconstruction and known-at replay? What does a hash fail to establish? Internship explanation after verification: added a retrieval-time boundary that avoids backdating observed revisions while preserving uncertainty. No certified historical data/backtester/AI claim.

QL02 software evidence2026-11-28:5retrieval-time cases pass within88selected tests/0failures/errors/skips. Boundary includes nanosecond-before retrieval, exact retrieval, unchanged older snapshot, later revision and origin-label limits. Personal learning remains Not confirmed. No full look-ahead-free backtester or certified publication-time dataset is implemented.

QL02 dataset diagnostics2026-11-28 (verification pending): source ResearchDatasetDiagnostics.java/tests ResearchDatasetDiagnosticsTests.java. Combines immutable evidence instead of scattered flags: unknown calendar expected count is null, observed zero bars before retrieval differs from zero supplied bars, all defects retained. Learn enums, composition, null vs zero and immutable DTOs (about0.5hour within existing QL02 estimate); use existing CFA validation resource. Interview: why does complete grid matching not establish data rights? Why must retrospective diagnostic counts not become historical trading signals? Personal learning Not confirmed; no backtester/AI/benchmark claim.

Diagnostics verification2026-11-28:4new cases in37focused Quant tests passed, Maven exit0; target/quant-diagnostics-verification.json. All datasets remain research-unavailable; no learner completion or backtest integration.

## QL03 offline EMA - 2026-11-28

Personal learning: Not confirmed. Source ExponentialMovingAverage.java; tests ExponentialMovingAverageTests.java. Software verification pending. EMA follows recent closes with greater weight than older observations; it is an indicator, not proof of future returns. For period n, seed the first complete contiguous window with its SMA. Thereafter E_t=(2*C_t+(n-1)*E_previous)/(n+1), equivalent to alpha=2/(n+1). For10,12,14,20,10 at n3: warmup,warmup,12,16,13. This choice of seed is part of our versioned contract.

Numeric policy: exact BigDecimal seed sum; divide seed/each recurrence to24decimal places HALF_EVEN; expose12decimal HALF_EVEN values, keep24decimal state instead of feeding rounded display values back. Do not round alpha first. Reset seed/recurrence at every elapsed-time gap. This conservative rule is not exchange-session-aware and does not consume the new session schedule implicitly. Nominal point time is bar end; actual publication/rights remain Q2 concerns. No signals/orders/model calls.

Prerequisites: weighted mean, recurrence, rational fractions, immutable records and rounding; about1-2hours within QL03's5-8hour estimate. Best free resource: [Fidelity EMA guide](https://www.fidelity.com/learning-center/trading-investing/technical-analysis/technical-indicator-guide/ema), reviewed2026-11-28; seed/rounding/gap limits here are explicit project policies, not universal vendor equivalence. O(bars) arithmetic/O(1) recurrence memory plus output; no speed claim.

Interview: why specify a seed? Why can chart packages disagree despite using EMA? Why preserve more precision internally? Explain prefix invariance and its limits. Internship explanation after verification: implemented a deterministic offline EMA with bounded inputs, explicit warmup and versioned numerical policy. No full indicator-suite/backtest/accuracy achievement claimed.

EMA verification2026-11-28:6new cases passed within43focused Quant tests, exit0; target/quant-ema-verification.json. Software scope is offline EMA only; personal learning unchanged.

## QL03 offline RSI - 2026-11-28

Personal learning: Not confirmed. Source RelativeStrengthIndex.java; tests RelativeStrengthIndexTests.java. Verification pending. RSI compares smoothed upward/downward close changes, not a forecast or buy/sell recommendation. For delta=C_t-C_previous, gain=max(delta,0), loss=max(-delta,0). Seed each average from nchanges, requiring n+1closes. Thereafter G=(G_previous*(n-1)+gain)/n and L=(L_previous*(n-1)+loss)/n. Compute100*G/(G+L), algebraically the ordinary RSI expression but without dividing by zero loss.

Numerical contract: seed/smoothing averages at24decimal HALF_EVEN; output12decimal HALF_EVEN. If G>0,L=0 return100; if G=0,L>0 return0; if bothzero, FLAT_WINDOW/null, not an invented neutral50. Vendor flat-price conventions differ. The zero test is on rounded24decimal state; very old contributions can round away during long flat stretches. Warmup remains distinct from flat undefined. Period1-1000; any elapsed gap resets prior close and all seed/recurrence state. Not implicitly exchange-session-aware.

Example n2 closes10,12,11,13: changes+2,-1,+2; first averages1/.5 ->66.666666666667; next1.5/.25 ->85.714285714286. Long increasing/decreasing fixtures yield100/0; constant prices yield undefined after warmup. BigDecimal differences preserve small changes even above JS's exact integer range.

Prerequisites: differences, nonnegative parts, ratios, recurrence, divide-by-zero cases, state machines; about1-2hours within QL03's estimate. Best free resource: [Fidelity RSI guide](https://www.fidelity.com/learning-center/trading-investing/technical-analysis/technical-indicator-guide/RSI), reviewed2026-11-28, for the basic ratio; exact seed/rounding/undefined policy here is versioned project behavior. O(bars) arithmetic/O(1) recurrence memory plus immutable output; no benchmark.

Interview: why n+1prices for nchanges? Why use a loss magnitude? Why not round money through floating point? Why distinguish no signal/flat/warmup? Explain what prefix invariance does not certify about input data. Internship explanation after verification: implemented deterministic Wilder-style RSI with explicit edge states and bounded exact-decimal arithmetic; no profitable strategy/backtest claim.

RSI verification2026-11-28:7new cases passed within50focused Quant tests, exit0; target/quant-rsi-verification.json. Personal learning remains Not confirmed.

## QL04 first typed signal rule - 2026-11-28

Personal learning: Not confirmed. Source MovingAverageCrossoverSignals.java; tests MovingAverageCrossoverSignalsTests.java. Verification pending. Config is a Java enum SMA/EMA plus periods1<=fast<slow<=1000, not unrestricted scripts. Indicators are computed from a bounded immutable series; no API/JSON strategy parser, costs/risk/order activation or backtester exists in this unit.

Let F,S be the two12decimal indicator outputs. CROSS_UP if previous F<=previous S and current F>current S; CROSS_DOWN if previous F>=previous S and current F<current S. Exact current equality gives NO_CROSS. First complete pair establishes BASELINE rather than inventing a crossing. Warmup or elapsed-time gap clears comparison history. A return above/below after a tie counts as crossing under this explicit versioned convention. Comparisons use rounded12decimal outputs, so smaller differences can be treated as ties; no universal chart-package equivalence is claimed.

Example SMA2/3 closes10,10,10,12,8,8,12 produce warmup,warmup,baseline,up,none,down,up. At the first up: previous F=S=10, current F=11,S=10.666666666667. Point includes those values and nominal bar-end timestamp for explanation. This does not authorize a fill at that already-known close; a future simulator must enforce subsequent execution and actual data/availability assumptions.

Prerequisites: comparisons, enums, immutable DTOs, state machines, two existing moving averages; about1hour within QL04 estimate. Best free reference for averages: Fidelity EMA guide in QL03; crossing/tie/baseline rules here are explicit project policy. O(bars) indicator+comparison work; bounded extra arrays, no benchmark. Interview: why not buy merely because fast>slow at the first complete point? Why reset after a gap? Why separate a crossing from a position/order? Internship explanation after verification: built a typed explainable offline crossover kernel with no arbitrary code execution. Do not claim completed strategy engine or trading automation.

Crossover/final verification2026-11-28:6new crossover cases and all preceding Quant cases passed in153selected backend tests,0failures/errors/skips; target/quant-cross-verification.json. Signal comparisons use12decimal output values, retain explanation inputs and never execute orders. Full Q2/Q4/Q5 integration and personal learning remain incomplete.

## Research execution settings - 2026-11-29

Source ResearchExecutionSettings.java, tests ResearchExecutionSettingsTests.java. Offline assumptions only: initial capital >0 to1trillion INR, position budget1-10000basis points of initial capital, slippage/fee0-1000basis points, fee cap0-1million INR, whole units1-1million. Capital/cap/cash have at most2decimal places. No defaults are silently selected; configuration is explicit.

Buy price=reference*(1+slippage/10000), rounded upward to8decimals; sell price uses minus slippage, rounded downward. Notional=price*units rounded with existing PaperPolicy.money (2decimals HALF_UP). Fee=min(notional*feeBps/10000,cap), rounded with same shared rule. Buy debit=notional+fee; sell credit=notional-fee. Reject zero/sub-paise notional rather than free fills. Entry test requires debit<=cash and debit<=floor2(initialCapital*positionBps/10000). This is a fixed initial-capital per-entry budget, not dynamic portfolio risk or evidence of affordability across multiple concurrent positions.

Example: reference100,4units,100bps slippage,10bps fee => buy price101,notional404,fee0.40,debit404.40; sell price99,notional396,fee0.40,credit395.60. Equal reference-price round trips lose simulated slippage/cost. These are research inputs, not an actual broker/statutory tax schedule. Existing paper policy runtime rate/cap, accounts and orders unchanged. No fill scheduling/backtester/stop-loss/daily-loss engine implemented. Verification pending.

QL04/QL05 learning status Not confirmed. Prerequisites: basis points (1bp=0.01%), exact decimals, conservative rounding, immutable configuration and boundary comparisons; about1hour within existing topic estimates. Use existing CFA model-validation free resource for assumptions, and compare PaperPolicy.java for project money rounding. Interview: why include fees in affordability? Why round execution prices adversely? Why is a per-entry cap not portfolio exposure enforcement? Internship explanation after verification: implemented bounded explicit research execution assumptions and fee-inclusive entry checks without touching account balances. No broker accuracy, complete risk engine or backtest claim.

Execution-settings verification2026-11-29:4new cases within30selected tests passed, Maven exit0; target/quant-execution-verification.json. Only pure quote/entry-budget checks, not fill scheduling or dynamic risk. Personal learning Not confirmed.

## Typed offline request and candidate execution timing - 2026-11-29

OfflineResearchRequest binds one validated series, SMA/EMA crossover configuration, explicit execution/cost settings and fixed whole-unit quantity1-1000000. Its SHA256 includes every configuration value, series fingerprint and relevant policy versions; this is reproducibility, not data rights/identity evidence. No API/parser/provider is registered. researchReady remains false.

NextBarExecutionPlan recomputes signals from that request rather than accepting arbitrary supplied signals. CROSS_UP/DOWN become BUY/SELL intents, not position-aware orders. Candidate reference is the immediately following contiguous bar's OPEN; the previous close or next close cannot replace it. If no next bar, NO_NEXT_BAR; a missing elapsed interval yields GAP_CANCELLED rather than carrying a stale signal across sessions. No cash, quantities, fees or holdings are executed or changed. A later ledger must reject sell-while-flat and recheck capital/risk.

Explicit timing assumption: at a shared timestamp, previous-bar-close event precedes next-bar-open event with zero latency. This simplified synthetic research convention is not evidence that a real order could fill at an exchange open. Nominal candle times do not prove original publication time; Q2 remains required. Plan is retrospective: appending bars can legitimately turn an old final NO_NEXT_BAR into a candidate; this does not change already computed indicator/signal prefixes. Actual future-close leakage and accounting invariants need separate simulator tests. Verification pending.

QL04 personal learning Not confirmed. Sources OfflineResearchRequest.java,NextBarExecutionPlan.java; tests NextBarExecutionPlanTests.java. Prerequisites: immutable records, enums, event ordering and content hashes; about1hour within existing QL04 estimate. Example: close12 at signal bar, next open9 and next close8 -> candidate reference9, never12or8. Use existing CFA validation resource for execution assumptions. Interview: why is a candidate not a fill? Why can an end-of-data intent change after extension? Why does same timestamp require event ordering? Internship explanation after verification: introduced reproducible typed research requests and explicit next-contiguous-open timing without account mutations. No completed backtester/profitable trading claim.

Request/timing verification2026-11-29:5new cases within35selected tests passed, Maven exit0; target/quant-nextbar-verification.json. Timing candidates only, not fills/returns. QL04 personal learning remains Not confirmed.
