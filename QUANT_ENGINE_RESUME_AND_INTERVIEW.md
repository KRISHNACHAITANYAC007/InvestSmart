# Quant — evidence for resume and interviews

Current state2026-11-28: repository inventory tooling and an offline candle-series validator written. Q1six tests passed with58selected existing regressions; offline SMA6tests now pass in64selected regression tests (Maven exit0). No strategy engine, completed indicator suite, backtests, generated returns, benchmarks, model training, Quant API/UI or automated paper strategy is implemented by this unit.

Evidence-backed foundation bullet: “Built an immutable bounded OHLCV input contract with chronological/closed-bar validation and reproducible content fingerprints, preserving existing paper-accounting services.” Attach actual test count/command only after verification. No latency/throughput/accuracy/profit number has been measured.

Architecture discussion: reuse Spring/Java/provider/security/accounting before adding a Python service; distinguish provider data rights from data shape checks; isolate research ledgers from actual paper balances; keep AI suggestions behind typed tools and server-enforced risk. These are working decisions subject to continued audit, not claims of a completed distributed platform.
