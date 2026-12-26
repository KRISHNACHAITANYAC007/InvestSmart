**CURRENT OWNER POLICY —26 December2026 (supersedes old entry ordering):** [Essential Q01–Q13 gate](docs/preparation/ESSENTIAL_QUANT_ENTRY_GATE.md) controls isolated generated-only Quant/AI entry;110/110 is retained for final integrated acceptance, not the current entry prerequisite. [All33 deferrals and safeguards](docs/preparation/DEFERRED_33_ACCEPTANCE_REGISTER.md) preserve77 COMPLETE/23 PARTIAL/10 OPEN without promotions. The current mission authorizes isolation foundation only; actual strategies/backtesting/ML/LLM/RAG or integration require a separate new explicit owner authorization (Q13 HOLD).₹0, no owner financial writes or credit release, no credentials/provider/model/network in research, no public deployment. SEC-03 OPEN; production NO-GO. Personal learning statuses unchanged.

**Historical checkpoints and original acceptance wording below:** old core-first/110-before-Quant scheduling statements are superseded for isolated entry only; accepted evidence, original requirement conditions, financial preservation, security and later activation/deployment restrictions remain intact.

# Quant architecture — provisional, incremental

Decision2026-11-28: start with a plain Java `quant` package within the existing Spring repository. Q1 has no Spring bean, endpoint, persistence or dependency. This keeps deterministic research math locally testable without coupling it to market I/O or orders. Reassess module boundaries after the remaining audit. A Python worker is deferred until ML/library/throughput requirements justify measured process/API/versioning costs; no microservice, Redis or vector database now.

Data flow: authorized provider adapter → immutable versioned dataset → validated series → indicators → typed strategy → simulated research executions/risk ledger → metrics/result → owned API/UI/AI tools. Only the later paper bridge can call existing paper order services. An LLM never supplies authoritative prices, metrics, funds or confirmation.

Reuse: MarketDataProvider/UpstoxMarketDataProvider for transport, MarketInstrument identity, reviewed trading/settlement calendars with distinct meanings, PaperPolicy disclosed simulation fees, PaperTrading/SettlementFunds shared-lock accounting, PortfolioService analytics and the existing security/session/CSRF/request-event infrastructure. Existing P&L/fee reports are not equivalent to strategy time-weighted returns.

Q1 `QuantCandleSeries`: maximum10000bars; fixed elapsed whole-second interval up to24h; positive exact OHLC, nonnegative volume, precision24/scale[-12,12], chronological nonoverlap, closed by explicit asOf. Gaps remain descriptive and coverage always uncertified. This initial type does not model exchange-day/monthly bars, adjustments or rights. SHA256 canonical decimal/timestamp content includes asOf and instrument; it is reproducibility evidence, not authentication or a permission grant.

Planned persistence (not implemented): owned strategy versions, authorized dataset snapshots/provenance, job requests/status, immutable result/manifests/trades/equity/risk events; later separate activation/run/idempotency references to existing paper journals. Managed migrations and matching baselines are required before persistent features. Never repurpose chart-cache rows or overwrite trading journals.

Planned APIs (not implemented): bounded owned strategy validation, submit/cancel/status/result jobs; no arbitrary code/query/provider URL. Identity bound outside model arguments. CPU/bars/universe/job/time/result quotas and cancellation are server enforced; worker restart cannot silently lose/duplicate terminal outcomes. Engine/data/config/cost versions accompany every reproducible result. Rendering and physical-device acceptance remain separate from protocol tests.

Q3a independent offline SMA unit now written: policy ID and numerical/gap semantics are documented in the learning guide. No indicator bean/API or actual provider adapter; Q2 remains required for real research data. Gap-reset is conservative elapsed-time continuity, not an exchange calendar. First implementation/tests pending verification.

Verification2026-11-28: offline candle and SMA suites6each pass within64selected regressions, exit0. Architecture/integrations remain provisional while the detailed repository audit continues; no new runtime service was registered.

## Q2a offline response snapshot - 2026-11-28

UpstoxResearchCandleImporter is an isolated decoder, not a registered provider/service. It uses the existing Jackson 2 dependency with strict duplicate keys, trailing-token rejection, depth/number/string limits, 2,000,000 UTF-8 bytes and 10,000 bars. Supported units are fixed elapsed minutes (1-300) and hours (1-5); daily/weekly/monthly exchange-session bars are deliberately not interpreted as durations. The official seven-field V3 response is required; numeric strings/null/missing values fail. Open interest is validated but not imported as a supported indicator input.

Explicit offset timestamps become Instant; start + interval is the nominal bar end and must be <= asOf. This does not certify historical publication time or exchange-session alignment. Strictly ascending and descending responses are accepted; descending responses are reversed. Mixed order, duplicate instants (including equivalent offsets), overlap, invalid OHLCV and open bars fail instead of silent repair/fill. Existing chart parser/cache remains unchanged.

Snapshot includes immutable series, caller-declared origin, fetchedAt >= asOf, exact response SHA-256, parser version and a fingerprint binding those fields plus canonical series content. Raw response whitespace/order changes the raw/snapshot hash; canonical series content may remain equal. Hashes and origin labels are reproducibility metadata, never signatures, identity checks or authorization. No raw response is persisted/logged. researchReady stays false: rights, adjustments, sessions, availability and coverage remain uncertified. Q2 authorized adapter/storage is not complete; verification pending for this subunit.

Provider schema reference: [Upstox V3 historical candles](https://upstox.com/developer/api-documentation/v3/get-historical-candle-data/), reviewed 2026-11-28. No network request, schema migration, account writer, model/tool registration or dependency addition.

Q2a verification: eight importer tests passed within72selected tests, Maven exit0; target/quant-import-verification.json. No complete Q2 or whole-repository audit acceptance.

## Q2b supplied-session coverage - 2026-11-28

ResearchSessionCoverage is a pure offline comparison. Schedule binds an instrument key, descriptive version, fixed elapsed interval and explicitly ordered half-open [open,close) UTC windows. Windows are positive, whole-second, at most24hours each, nonoverlapping, at most1000; intervals must divide every window exactly and total expected bars must be <=10000. Misordered/overlapping/partial-final-bar schedules fail rather than being sorted, trimmed or guessed. Split sessions can be separate windows; closures exist only as explicitly omitted intervals. The class does not infer holidays, weekends or exchange hours.

Assessment requires matching instrument/interval and schedule closed by series.asOf. A bounded merge of expected starts and actual starts returns missingStarts and unexpectedStarts (including off-grid/closure rows). Q1 already enforces bar duration/order/closed bars. No prices are synthesized or actual rows modified. Absent schedule yields CALENDAR_UNAVAILABLE; exact agreement yields MATCHES_SUPPLIED_SCHEDULE, not certified history. Schedule SHA256 binds POLICY/instrument/version/interval/windows; series digest binds supplied candles. Source authenticity, completeness of supplied schedule, data rights, adjustments and publication availability remain unverified; researchReady/historicalCoverageCertified stay false. No schema/persistence/API/provider/AI/order changes.

Audit finding: NseMarketSessionService asks current exchange status; ReviewedCalendar/SettlementCalendar represent reviewed date-level trading/settlement flags, not intraday session windows. Do not repurpose settlement working days as candle coverage or guess exchange openings from weekdays. A future trusted historical-session adapter remains required. Unit verification pending.

Q2b verification2026-11-28:8new coverage tests pass within83selected Quant/provider/history/live-session/settlement-calendar tests, Maven exit0; target/quant-session-verification.json. Matching supplied windows still cannot certify provenance, rights, historical coverage or publication availability.

## Q2c retrieval-only observation view - 2026-11-28

RetrievalOnlyResearchView.at(snapshot,knowledgeCutoff) exposes zero bars before snapshot.fetchedAt and the immutable supplied revision at/after that instant. It does not substitute candle.end or series.asOf for original publication evidence. Both synthetic/provider-unverified labels obey the same policy. The view preserves snapshot/series SHA256, descriptive origin, firstObservedAt, cutoff and exact candle values; explicit AdjustmentBasis.UNKNOWN and publication/rights/authenticity/calendar/coverage limitations prevent silent upgrades. No user input flag, trusted-time lookup, transport, storage, bean, API, model or writer is introduced.

Policy: retrieval-only-availability-v1. This is a conservative strict knowledge-time replay boundary, not a general statement that reconstructed-history backtests are impossible. A later reconstructed research mode must explicitly define its publication/revision/adjustment assumptions and limitations; it must not silently label today's snapshot point-in-time historical evidence. Existing SMA/series APIs are pure kernels, not automatically gated research services, and are not wired to this view yet. No enforcement across a nonexistent backtester is claimed. Verification pending.

Q2c verification2026-11-28:5new observation cases pass within88selected tests (Maven exit0); target/quant-availability-verification.json. Existing MarketInstrument and MarketPriceHistory source review confirms those classes supply no original-publication/revision/adjustment provenance. This view is not wired to an API/backtester; Q2 authorization and trusted-data integration remain incomplete.

Q2d ResearchDatasetDiagnostics (written, verification pending): recompute existing observation/session checks from one snapshot/schedule/cutoff; emit versioned fingerprints, explicit statuses/counts, missing/unexpected timestamps and all fixed unverified prerequisites. Unknown calendar means null expected count. Report is retrospective input-quality evidence, not an as-of signal stream, authorization or release verdict; it contains no prices/account IDs and never declares researchReady. No supplied precomputed assessment is trusted.

Diagnostics verification2026-11-28:4new cases in37focused Quant tests passed, Maven exit0; target/quant-diagnostics-verification.json. All datasets remain research-unavailable; no learner completion or backtest integration.

Q3b offline EMA written (verification pending): isolated pure kernel, period1-1000, complete-window SMA seed,24decimal HALF_EVEN state and12decimal output, single weighted-numerator division instead of rounded alpha, gap reseed. Own immutable points preserve existing SMA API. No strategy/data-service integration; output bar-end timestamps are nominal, not publication certification. Policy ema-close-sma-seed-reset-gap-state24-output12-half-even-v1.

EMA verification2026-11-28:6new cases passed within43focused Quant tests, exit0; target/quant-ema-verification.json. Software scope is offline EMA only; personal learning unchanged.

Q3c offline RSI written (verification pending): nchanges require n+1closes, Wilder seed/recurrence at24decimal HALF_EVEN,12decimal output; gain-only100/loss-only0/bothzero FLAT_WINDOW null, never silently50. Gap reset includes previous close and averages. Policy rsi-wilder-reset-gap-state24-output12-flat-unavailable-v1; no service, order or certified data integration.

RSI verification2026-11-28:7new cases passed within50focused Quant tests, exit0; target/quant-rsi-verification.json. Personal learning remains Not confirmed.

Q4a typed crossover signal kernel written (verification pending): Config permits SMA/EMA and1<=fast<slow<=1000. Uses existing12decimal indicator outputs; WARMUP/BASELINE/NO_CROSS/CROSS_UP/CROSS_DOWN with explicit strict-current/inclusive-previous ties and gap reset. Point preserves explanatory current/previous values at nominal bar end. No execution, order/position state, fees/risk config, JSON parser, public strategy API, backtester or AI tool; Q4 remains partial. Policy ma-cross-strict-current-inclusive-previous-baseline-gap-v1 plus underlying indicator policy records semantics.

Crossover/final verification2026-11-28:6new crossover cases and all preceding Quant cases passed in153selected backend tests,0failures/errors/skips; target/quant-cross-verification.json. Signal comparisons use12decimal output values, retain explanation inputs and never execute orders. Full Q2/Q4/Q5 integration and personal learning remain incomplete.

## Research execution settings - 2026-11-29

Source ResearchExecutionSettings.java, tests ResearchExecutionSettingsTests.java. Offline assumptions only: initial capital >0 to1trillion INR, position budget1-10000basis points of initial capital, slippage/fee0-1000basis points, fee cap0-1million INR, whole units1-1million. Capital/cap/cash have at most2decimal places. No defaults are silently selected; configuration is explicit.

Buy price=reference*(1+slippage/10000), rounded upward to8decimals; sell price uses minus slippage, rounded downward. Notional=price*units rounded with existing PaperPolicy.money (2decimals HALF_UP). Fee=min(notional*feeBps/10000,cap), rounded with same shared rule. Buy debit=notional+fee; sell credit=notional-fee. Reject zero/sub-paise notional rather than free fills. Entry test requires debit<=cash and debit<=floor2(initialCapital*positionBps/10000). This is a fixed initial-capital per-entry budget, not dynamic portfolio risk or evidence of affordability across multiple concurrent positions.

Example: reference100,4units,100bps slippage,10bps fee => buy price101,notional404,fee0.40,debit404.40; sell price99,notional396,fee0.40,credit395.60. Equal reference-price round trips lose simulated slippage/cost. These are research inputs, not an actual broker/statutory tax schedule. Existing paper policy runtime rate/cap, accounts and orders unchanged. No fill scheduling/backtester/stop-loss/daily-loss engine implemented. Verification pending.

Execution-settings verification2026-11-29:4new cases within30selected tests passed, Maven exit0; target/quant-execution-verification.json. Only pure quote/entry-budget checks, not fill scheduling or dynamic risk. Personal learning Not confirmed.

## Typed offline request and candidate execution timing - 2026-11-29

OfflineResearchRequest binds one validated series, SMA/EMA crossover configuration, explicit execution/cost settings and fixed whole-unit quantity1-1000000. Its SHA256 includes every configuration value, series fingerprint and relevant policy versions; this is reproducibility, not data rights/identity evidence. No API/parser/provider is registered. researchReady remains false.

NextBarExecutionPlan recomputes signals from that request rather than accepting arbitrary supplied signals. CROSS_UP/DOWN become BUY/SELL intents, not position-aware orders. Candidate reference is the immediately following contiguous bar's OPEN; the previous close or next close cannot replace it. If no next bar, NO_NEXT_BAR; a missing elapsed interval yields GAP_CANCELLED rather than carrying a stale signal across sessions. No cash, quantities, fees or holdings are executed or changed. A later ledger must reject sell-while-flat and recheck capital/risk.

Explicit timing assumption: at a shared timestamp, previous-bar-close event precedes next-bar-open event with zero latency. This simplified synthetic research convention is not evidence that a real order could fill at an exchange open. Nominal candle times do not prove original publication time; Q2 remains required. Plan is retrospective: appending bars can legitimately turn an old final NO_NEXT_BAR into a candidate; this does not change already computed indicator/signal prefixes. Actual future-close leakage and accounting invariants need separate simulator tests. Verification pending.

Request/timing verification2026-11-29:5new cases within35selected tests passed, Maven exit0; target/quant-nextbar-verification.json. Timing candidates only, not fills/returns. QL04 personal learning remains Not confirmed.
