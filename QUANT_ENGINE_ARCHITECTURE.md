# Quant architecture — provisional, incremental

Decision2026-11-28: start with a plain Java `quant` package within the existing Spring repository. Q1 has no Spring bean, endpoint, persistence or dependency. This keeps deterministic research math locally testable without coupling it to market I/O or orders. Reassess module boundaries after the remaining audit. A Python worker is deferred until ML/library/throughput requirements justify measured process/API/versioning costs; no microservice, Redis or vector database now.

Data flow: authorized provider adapter → immutable versioned dataset → validated series → indicators → typed strategy → simulated research executions/risk ledger → metrics/result → owned API/UI/AI tools. Only the later paper bridge can call existing paper order services. An LLM never supplies authoritative prices, metrics, funds or confirmation.

Reuse: MarketDataProvider/UpstoxMarketDataProvider for transport, MarketInstrument identity, reviewed trading/settlement calendars with distinct meanings, PaperPolicy disclosed simulation fees, PaperTrading/SettlementFunds shared-lock accounting, PortfolioService analytics and the existing security/session/CSRF/request-event infrastructure. Existing P&L/fee reports are not equivalent to strategy time-weighted returns.

Q1 `QuantCandleSeries`: maximum10000bars; fixed elapsed whole-second interval up to24h; positive exact OHLC, nonnegative volume, precision24/scale[-12,12], chronological nonoverlap, closed by explicit asOf. Gaps remain descriptive and coverage always uncertified. This initial type does not model exchange-day/monthly bars, adjustments or rights. SHA256 canonical decimal/timestamp content includes asOf and instrument; it is reproducibility evidence, not authentication or a permission grant.

Planned persistence (not implemented): owned strategy versions, authorized dataset snapshots/provenance, job requests/status, immutable result/manifests/trades/equity/risk events; later separate activation/run/idempotency references to existing paper journals. Managed migrations and matching baselines are required before persistent features. Never repurpose chart-cache rows or overwrite trading journals.

Planned APIs (not implemented): bounded owned strategy validation, submit/cancel/status/result jobs; no arbitrary code/query/provider URL. Identity bound outside model arguments. CPU/bars/universe/job/time/result quotas and cancellation are server enforced; worker restart cannot silently lose/duplicate terminal outcomes. Engine/data/config/cost versions accompany every reproducible result. Rendering and physical-device acceptance remain separate from protocol tests.

Q3a independent offline SMA unit now written: policy ID and numerical/gap semantics are documented in the learning guide. No indicator bean/API or actual provider adapter; Q2 remains required for real research data. Gap-reset is conservative elapsed-time continuity, not an exchange calendar. First implementation/tests pending verification.

Verification2026-11-28: offline candle and SMA suites6each pass within64selected regressions, exit0. Architecture/integrations remain provisional while the detailed repository audit continues; no new runtime service was registered.
