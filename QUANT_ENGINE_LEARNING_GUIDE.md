# Quant Engine learning guide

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
