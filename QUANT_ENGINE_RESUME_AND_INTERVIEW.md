# Quant — evidence for resume and interviews

Current state2026-11-28: repository inventory tooling and an offline candle-series validator written. Q1six tests passed with58selected existing regressions; offline SMA6tests now pass in64selected regression tests (Maven exit0). No strategy engine, completed indicator suite, backtests, generated returns, benchmarks, model training, Quant API/UI or automated paper strategy is implemented by this unit.

Evidence-backed foundation bullet: “Built an immutable bounded OHLCV input contract with chronological/closed-bar validation and reproducible content fingerprints, preserving existing paper-accounting services.” Attach actual test count/command only after verification. No latency/throughput/accuracy/profit number has been measured.

Architecture discussion: reuse Spring/Java/provider/security/accounting before adding a Python service; distinguish provider data rights from data shape checks; isolate research ledgers from actual paper balances; keep AI suggestions behind typed tools and server-enforced risk. These are working decisions subject to continued audit, not claims of a completed distributed platform.

Q2a evidence2026-11-28: offline bounded Upstox-shaped minute/hour response importer and immutable snapshot implemented;8new tests pass within72selected tests, exit0. Possible factual bullet: "Implemented a strict offline market-data import boundary preserving UTC candle times and exact decimals, rejecting duplicates/open bars and binding response provenance to reproducible fingerprints." Not a live provider integration, data-rights certification, backtester, performance benchmark or trading-profit achievement.

Q2b evidence2026-11-28:8new deterministic coverage cases pass in83selected tests. Factual potential bullet: "Implemented a bounded linear comparison of historical candles against explicit session grids, identifying missing/off-grid observations without synthesizing prices or assuming holidays." This is an offline supplied-schedule validator, not a certified exchange calendar, complete data engine, backtester or measured-throughput result.

Q2c evidence2026-11-28:5new observation-time tests pass within88selected tests. Factual potential bullet: "Added a conservative retrieval-time snapshot view that prevents revisions from appearing before recorded observation while retaining immutable source fingerprints and unknown provenance states." Scope is an offline boundary, not a certified point-in-time feed, integrated backtester, model or measured performance achievement.

2026-11-28 evidence:23new cases across diagnostics4/EMA6/RSI7/crossover6; final153selected backend tests passed, including56Quant cases. Factual potential bullet: "Implemented deterministic EMA and Wilder-style RSI kernels plus typed, explainable SMA/EMA crossover signals, with explicit seed, rounding, warmup, gap and prefix-invariance policies." This is offline foundation work; no completed backtester, authorized historical feed, ML accuracy, strategy profits or measured throughput claim.

2026-11-29 evidence: pure research execution settings with adverse8decimal slippage, shared2decimal money rounding, fee caps and fee-inclusive fixed allocation/cash checks;4new tests pass within30selected tests including wallet concurrency. No complete backtester/risk engine, broker/statutory accuracy or returns/performance claim.

2026-11-29 evidence: reproducible typed offline requests plus next-contiguous-open candidate planner,5new cases within35selected tests passed. Possible factual bullet: "Separated crossover signal timing from execution candidates, explicitly cancelling gaps and retaining unfilled end-of-data intents." No fills, backtest returns or complete simulator claim.
