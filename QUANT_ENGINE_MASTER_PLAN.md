**CURRENT OWNER POLICY —26 December2026 (supersedes old entry ordering):** [Essential Q01–Q13 gate](docs/preparation/ESSENTIAL_QUANT_ENTRY_GATE.md) controls isolated generated-only Quant/AI entry;110/110 is retained for final integrated acceptance, not the current entry prerequisite. [All33 deferrals and safeguards](docs/preparation/DEFERRED_33_ACCEPTANCE_REGISTER.md) preserve77 COMPLETE/23 PARTIAL/10 OPEN without promotions. The current mission authorizes isolation foundation only; actual strategies/backtesting/ML/LLM/RAG or integration require a separate new explicit owner authorization (Q13 HOLD).₹0, no owner financial writes or credit release, no credentials/provider/model/network in research, no public deployment. SEC-03 OPEN; production NO-GO. Personal learning statuses unchanged.

**Historical checkpoints and original acceptance wording below:** old core-first/110-before-Quant scheduling statements are superseded for isolated entry only; accepted evidence, original requirement conditions, financial preservation, security and later activation/deployment restrictions remain intact.

# InvestSmart Quant Engine — unified working plan

**On hold by user instruction (29 November 2026):** complete remaining non-Quant/non-AI core V3 work first while the user catches up with learning. Existing implementation evidence remains valid within its tested scope; no new Quant/AI implementation until the canonical resume gate is satisfied. See DEPLOYMENT_CHECKLIST.md.

2026-11-28. User-authorized expansion; paper simulation only. This extends the existing core/AI roadmap rather than replacing completed work. Architecture is provisional while detailed repository review continues.

## Repository findings and audit limits

`scripts/audit-quant-repository.mjs` inventories tracked code/schema/document/build files without reading ignored credentials. Initial inventory:525files,305Java files,24Markdown documents; fingerprints/headings in ignored `target/quant-repository-audit.json`. This is a breadth inventory, **not complete line-level semantic review**. Detailed review of remaining classes, documents and tests is ongoing; do not represent the user's exhaustive-audit requirement as finished.

Inspected integration surfaces: MarketDataProvider/MarketDataService/UpstoxMarketDataProvider, MarketPriceHistory, paper policy/trading and settlement calendar boundaries, portfolio analytics, C1 report API, AI configuration/registry and current development/deployment/learning documents. Existing provider parser/chart history is a presentation cache, not yet a reproducible research dataset: LocalDateTime/provenance/adjustment/coverage and available-at semantics require explicit adapters before reuse. Reuse provider transport and listing identity; do not silently promote chart rows into research truth.

Current code contains local mock AI contracts, an allowlisted getMyPortfolio reader and deterministic three-question UI. The user's clarification is respected: **live AI/model integration is planned, not enabled**. Preserve local foundations; no model credentials, inference, unrestricted tools or automated strategy execution are introduced.

## Dependency order and scope

| ID | Milestone | Acceptance |
| --- | --- | --- |
| Q0 | Repository audit/unified roadmap | Inventory plus ongoing source-level review, reusable contracts and unresolved limits recorded |
| Q1 | Offline candle/series contract | Deterministic bounded validation, closed bars, immutable data, exact decimals, ordering/duplicates/gaps tests |
| Q2 | Authorized immutable dataset adapter | Provider/listing/source/version/adjustment/calendar provenance, fetch time vs available time, content hash, missing coverage; no guessed prices or rights |
| Q3 | Indicator kernel | SMA/EMA/RSI first; independently calculated fixtures, explicit warmup/seed/rounding, prefix invariance; later MACD/bands/ATR/VWAP/stochastic/momentum/ROC/volume/relative-strength/volatility |
| Q4 | Safe strategy schema | Versioned allowlisted expressions; typed parameters, costs/risk/frequency bounds, no scripts/eval/arbitrary SQL/HTTP |
| Q5 | Single-instrument long-only backtest MVP | Separate simulated research ledger, next-bar execution after signal availability, explicit fees/slippage, cash/units/trades/equity, determinism and no look-ahead |
| Q6 | Metrics and benchmark | Total return/drawdown first; annualization/Sharpe/Sortino/Calmar etc only with explicit frequency, risk-free/minimum-return policy and edge cases |
| Q7 | Owned jobs/results and minimal Research Lab | Immutable request/data/engine versions, cancellation/limits, owner authorization, managed migration parity and recovery; bounded comparisons, no optimizer promises |
| Q8 | AI research tools | Structured strategy proposals and owned result explanations after Q2–Q7; citations to computed evidence; model off still usable |
| Q9 | Automated paper bridge | Explicit activation confirmation; existing PaperTrading/shared user lock/idempotency/journals, risk revalidation, pause/stop, crash/restart and duplicate-order tests |
| Q10 | Advanced research | Out-of-sample/walk-forward, parameter/cost sensitivity, portfolio correlations/risk contribution/rebalancing and optimization; ML only after baselines and leakage-safe time splits |

Initial MVP: Q1–Q6 offline engine, then a minimal owned research interface. AI can be developed independently against typed contracts; it is not a prerequisite for numerical correctness. No sub-agent/background work is scheduled. Keep unresolved C2 rendered acceptance and other core V3 features visible. Label Quant milestones separately within the unified roadmap; do not announce a completed V4 or silently add all advanced capabilities to V3 launch criteria. Final release bundling remains a later scope review.

## Research integrity

Signal at bar close may fill only at a later eligible bar, with explicit gap/slippage/cost policies. Corporate actions, point-in-time universes, delistings and benchmark availability are never presumed. Index constituents available today cannot establish an historical NIFTY50 universe. Stop/take-profit hits within the same OHLC bar need a disclosed conservative ordering or unavailable result. No missing bars filled with synthetic prices. Research balances never mutate the user's paper wallet. No paid feed, live provider or external deployment is authorized by the plan.

Primary references reviewed: [Upstox historical V3](https://upstox.com/developer/api-documentation/v3/get-historical-candle-data/) for provider candle start-time semantics; [CFA model validation](https://rpc.cfainstitute.org/-/media/documents/article/rf-brief/investment-model-validation.pdf) for validation/bias review; [NIST time-series assumptions](https://www.itl.nist.gov/div898/handbook/pmc/section4/pmc442.htm). References do not grant redistribution rights or certify inputs.

All owner actions are tracked only in [DEPLOYMENT_CHECKLIST.md](DEPLOYMENT_CHECKLIST.md). No learning completion is inferred from implementation.

Development checkpoint2026-11-28: Q1shape tests passed (6new/58selected total). Q3aoffline SMA kernel can be developed/tested on synthetic Q1series before Q2provider/storage integration; this does not waive provenance requirements. Other indicators, strategies, backtests, metrics and automation remain planned.

Q2a checkpoint2026-11-28: offline Upstox V3 minute/hour response decoder and immutable fingerprinted snapshot written; verification pending. This is only a provenance boundary, not an authorized research dataset, provider transport, persistence or completed Q2. Remaining Q0 audit and explicit rights/session/adjustment/availability policy precede actual data integration.

Q2a verification:8new importer tests/72selected total passed with0failures/errors/skips. Q2 remains in progress; no authorized provider integration or usable backtester yet.

Priority clarification2026-11-28: owner asks unfinished earlier core/helper work first. Preserve existing Quant foundations, defer further Quant expansion while closing unblocked bounded reporting delivery and local-helper gaps. Basic portfolio AI is independent of Quant; Quant-backed strategy/backtest tools require only their tested numerical/data/permission prerequisites. This does not make every future V3 feature a mandatory live-AI prerequisite. No new duration commitment or provider activation.

Q2b implementation checkpoint2026-11-28: supplied-session schedule and missing/unexpected-bar comparison written; tests pending. Current market-open/settlement-date readers are not historical intraday calendars. This offline contract advances Q2 data quality without enabling data access or certifying supplied schedules. User steered Quant continuation; earlier report/helper/browser work remains unfinished and preserved.

Q2b verified2026-11-28:83selected tests pass, including8new explicit-session cases. No real historical-session adapter or research-ready data is enabled; Q2 remains In progress. Detailed source audit continues.

Q2c written2026-11-28: conservative retrieval-time observation view;5tests pending. Prevents this boundary from exposing retrieved revisions before their recorded fetch time, never equates historical candle close with publication evidence. Original availability/adjustment basis remain unknown. Strict replay and future explicitly assumption-based reconstructed research must stay distinguishable; no backtester is implemented or gated yet.

Q2c verified2026-11-28:88selected tests pass, including5retrieval-boundary/revision/metadata cases. Next consolidate deterministic dataset diagnostics without claiming data rights, authoritative calendars or research readiness.

2026-11-28 incremental offline progress: combined dataset diagnostics4tests, EMA6tests and RSI7tests pass within50focused Quant cases. Typed SMA/EMA crossover signal kernel written, verification pending. Q2 trusted source/session/adjustment/publication and Q4 full strategy/risk/schema remain incomplete. No actual provider/model activation or backtest results.

Verified2026-11-28: combined diagnostics, offline EMA/RSI and typed SMA/EMA crossover signals pass153selected backend tests (56Quant). Q4 is partial, not a full strategy/risk/execution schema. Next execution/cost/risk contract; trusted Q2 data/audit still required for real research. No backtest returns/model/paper automation enabled.

2026-11-29: research execution assumptions/quote/capped fees/fixed entry-budget checks tested (4new/30selected). No simulation ledger/fill scheduling, dynamic risk or actual backtest yet. Next typed research request and subsequent-bar execution design; preserve Q2 unavailable states.

2026-11-29: typed immutable offline request and next-contiguous-open intent timing tested (5new/35selected). Q5 is partial at timing only; next cash/holdings ledger with financial invariants. No authorized dataset or complete backtest enabled.
