# Private owner-only market activation — 15 December 2026

**15 December 2026 — PRE-05 live H2 startup root cause corrected (rerun pending).** Owner recovered causal chain: SecuritySchema fails on statement #1 of db/security-schema.sql, H2 Unknown data type IX_AUTH_SESSIONS_USER at MySQL inline INDEX. LiveMarketDataTests used plain H2, unlike passing test profile MODE=MySQL. Corrected only isolated live-test JDBC URL to MODE=MySQL and DB_CLOSE_ON_EXIT=FALSE; no main application, schema, financial, production or test assertion change. Six selected methods require corrective rerun; prior seven provider and 48 security PASS retained at their scopes. No tests executed by GPT, no live UI acceptance or criterion promotion. 77/23/10, SEC-03 OPEN, production NO-GO, Quant/AI HOLD, C02 no replay, C03 offline, INR0.

The prior run stopped before provider test bodies: SecuritySchema -> ScriptStatementFailedException -> JdbcSQLNonTransientException. Preserve first error and five subsequent context-threshold errors. Standard H2 test config already uses MySQL mode. The changed URL aligns the live H2 harness with that configuration; this is a test-harness fix, not a live data or schema pass. Rerun the same six methods only with separate owner-local read-only token, no account profile/debt calls, isolated configuration and schedulers off. Do not disable schema initialization or weaken assertions. Exact local security source/class counts still to recover.

**15 December 2026 — PRE-05 live integration attempt blocked at application context startup.** Owner-local Maven output: six selected LiveMarketDataTests, 0 failures, 6 errors, 0 skips, BUILD FAILURE, exit 1, finished 16:35:16 IST. First failed context load reported for refreshPersistsBothListingsWithoutMixingThem; subsequent five errors are Spring context-failure-threshold consequences, not six demonstrated provider/financial defects. The supplied excerpt omits the initial causal exception. Recover existing Surefire text cause chain and source/per-class security evidence without rerun; diagnose before any correction. Seven provider checks and earlier 48 security passes remain separate. No source fix or application acceptance claimed, no token/payload retained. Frozen 77/23/10; production NO-GO, SEC-03 OPEN, Quant/AI HOLD, C02 no replay, C03 offline, INR0.

## 15 December 2026 — targeted security verification PASS (48/48)

Owner supplied terminal screenshot of the prescribed no-token Maven batch targeting PrivateMarketAccessTests, SecurityIntegrationTests and BrowserCsrfTests in InvestSmart-PrivateMarket. Visible aggregate: 48 tests, 0 failures, 0 errors, 0 skipped; SecurityIntegrationTests 40 tests, 0 failures/errors/skips; BUILD SUCCESS, Maven exit 0; elapsed 1:48, finished 16:33:02 IST. Prescribed isolated checkout 1a45e5b; screenshot does not display source SHA or the two other individual class counts. Recover local HEAD and three Surefire XML summaries before running the six selected live methods; no rerun needed absent invalidation. This is owner-supplied local execution evidence, not an independently executed test or actual bound private runtime acceptance. No credential, raw market response or account information retained. Next: isolated H2 application integration with read-only Analytics Token, account-profile and debt tests excluded; then real private website startup and authenticated UI verification. Depth and derivative discovery remain pending. Financial baseline untouched. All frozen acceptance and safety gates unchanged.

## 15 December 2026 — owner-local Analytics entitlement probe PASS (7/7)

Source checkpoint: 1a45e5b1d8198c00d2cbceed3b35796701d25ae7. Owner supplied the sanitized output of scripts/Test-PrivateMarketEntitlement.ps1 after running the prescribed isolated worktree procedure. Each check returned HTTP 200, ProviderSuccess=True and DataPresent=True; no token or provider payload supplied.

| Check | HTTP | Provider success / data present | UTC timestamp |
|---|---:|---|---|
| EquityQuote | 200 | True / True | 10:58:44.5571755 |
| IndexQuote | 200 | True / True | 10:58:45.2597541 |
| HistoricalCandle | 200 | True / True | 10:58:45.9255851 |
| InstrumentSearch | 200 | True / True | 10:58:46.6882128 |
| ExchangeStatus | 200 | True / True | 10:58:47.3254689 |
| OptionContracts | 200 | True / True | 10:58:49.5139506 |
| IpoDiscovery | 200 | True / True | 10:58:50.2577059 |

Actual endpoint connectivity and response-envelope availability confirmed at the owner-local scope, not independent inspection of raw responses, instrument identity, candle count, prices, provider event timestamps, derivative catalog integration, live book depth, authenticated application routes or UI. A non-null data field does not establish a nonempty or valid dataset. Checks ran after 16:28 IST; normal-session depth acceptance not established. No repeated entitlement probe necessary absent a changed credential or demonstrated failure.

Rechecked official Upstox [usage policy](https://upstox.com/developer/api-documentation/api-usage-policy/) and [Analytics Token](https://upstox.com/developer/api-documentation/analytics-token/) documentation: free, read-only market APIs without static IP; own private paper use only; no third-party platform display. Account-specific profile remains excluded. [Full quote V3](https://upstox.com/developer/api-documentation/get-full-market-quote-v3/) documents top-five bid/ask levels and a response-generation timestamp, not an explicit per-book exchange timestamp. Do not reinterpret the response timestamp as last trade or exchange book update; defer depth enablement until source evidence meets existing policy. [Option contracts](https://upstox.com/developer/api-documentation/get-option-contracts/) entitlement now supported by owner-local response envelope, not application integration.

Next: compile and run PrivateMarketAccessTests plus existing SecurityIntegrationTests and BrowserCsrfTests in the isolated worktree without live credentials. Then selected six LiveMarketDataTests methods in isolated H2 with explicit config, external mail/AI/jobs disabled; exclude account-profile and debt discovery checks. Share only test names/counts/outcome and sanitized failure summaries; do not share raw provider responses. Actual private MySQL/UI runtime remains pending. New guard tests NOT RUN; no new financial suite reruns. Production NO-GO, Quant/AI HOLD, SEC-03 OPEN, C02 no replay, C03 offline, INR0, frozen 77/23/10 unchanged.

## Current checkpoint — implementation prepared, not activated
Reviewed pinned source 644af248aa36926099f0ce88c7989827b1f10d9b; compared with tested ec862cfca3ddccd9773082a2dc13dc6b75680ba3: intervening changes documentation only. Financial verification remains scoped to ec862cf. Existing SecurityConfig requires ordinary authenticated accounts for market routes, but did not restrict authenticated accounts to the owner; frontend loopback alone did not establish backend binding. New explicit private-market profile and additional filter enforce loopback, exclusive profile, exact dedicated DB endpoint, exact local CORS/public origin, fixed HTTPS Upstox origin and one configured owner principal. No production or regression profile changed. Unit tests authored, NOT RUN; actual protected route verification required. The filter is not a substitute for authentication, isolated local OS access or prohibiting reverse proxies/tunnels. Never enable this profile publicly.

## Official source review (15 December 2026)
- [Usage policy](https://upstox.com/developer/api-documentation/api-usage-policy/): private own analysis, local storage and virtual paper trading permitted; other-user access and redistribution prohibited.
- [Analytics Token](https://upstox.com/developer/api-documentation/analytics-token/): free, read-only GET, one active token, one year; market quote, history, options, IPO and market information without static IP. User/account APIs require static IP. Do not generate a replacement token unless needed; never send credentials to GPT or GitHub.
- [Rate limits](https://upstox.com/developer/api-documentation/rate-limiting/): standard 50/s, 500/min, 2000/30min; max 500 quote keys; expired instruments and D30 paid, not authorized.
- [Full quote V3](https://upstox.com/developer/api-documentation/get-full-market-quote-v3/), [history V3](https://upstox.com/developer/api-documentation/v3/get-historical-candle-data/), [search](https://upstox.com/developer/api-documentation/instrument-search/), [option contracts](https://upstox.com/developer/api-documentation/get-option-contracts/), [IPO list](https://upstox.com/developer/api-documentation/get-ipos/). No broker account endpoint, order, payment, paid product or private response copied.

## Capability disposition
| Capability | Current state |
|---|---|
| Stock quotes and prices | Implemented, awaiting local Analytics entitlement and runtime evidence |
| Indices | Implemented, awaiting local configuration and live evidence |
| Historical candles | Implemented, awaiting configuration, identity/range/freshness evidence |
| Instrument search/listings | Implemented equity search and catalog, awaiting configuration |
| Watchlist prices | Implemented stored prices/refresh, awaiting authenticated UI and freshness checks |
| Heatmaps | Implemented snapshot and catalog, awaiting configuration and stale/identity checks |
| Featured instruments | Implemented cached snapshot, awaiting configuration |
| Depth | Controller/policy and frontend exist, source adapter unregistered; disabled; must verify documented book timestamp, session, levels, quantity and owner watchlist identity before enabling. Standard D5 supported by provider; D30 paid excluded. |
| Derivatives | Provider documents read-only contracts/chain; existing saved paper contract paths are not a live derivative market catalog. Deferred pending minimal authorized display integration/verification; no settlement or execution activation. |
| IPO information | Implemented list/detail read-only service; awaiting entitlement and protected UI checks. |

No capability labeled live PASS. No synthetic fallback may be represented as real. Quote/candle timestamps and stale indications need actual data verification; receipt time alone is not exchange event time. No live execution authorization follows from display data.

## Local first action
Run scripts/Test-PrivateMarketEntitlement.ps1 in a separate PowerShell process. Enter Analytics Token only at hidden local prompt. Share only the resulting check names, HTTP codes, success/data-present booleans and UTC times. The seven bounded GETs do not start Spring, access the database or request account data. Successful responses show availability, not data correctness. 401 means credential review, 403 entitlement review, 429 stop/review quota; no automatic retries. Historical day may be nontrading, empty data is not failure by itself.

## Eight gated LiveMarketDataTests methods (not run)
- Eligible for scoped run after token probe and isolation confirmation: IPO discovery, NIFTY constituents, indices and INFY listings, NIFTY/SENSEX history, exchange status/session guard. 
- Refresh persists both listings: local H2 writes only; eligible after confirming read-only provider calls, isolated H2, no existing local config or scheduled jobs.
- Debt catalog discovery: separate catalog and reference terms; not needed for ten requested display capabilities, defer unless applicable and authorized.
- Configured account enables NSE/BSE: calls /v2/user/profile; Analytics Token account APIs require static IP. Do not run on dynamic IP or request profile information solely to pass a test.
- Current @ActiveProfiles("local") can load an ignored local config. Run selected tests only in a clean isolated checkout with known explicit H2 settings and disabled jobs, never from a retained acceptance runtime. No broad live suite invocation.

## Runtime boundary and next acceptance
Dedicated MySQL database investsmart_private_market on IPv4 loopback port 13309 with a non-root account, separate local mail capture SMTP 1026/UI 8026, backend 8080 and Vite 5173 on IPv4 loopback. Verify no port conflicts, no network exposure/tunnels, no other accounts with access, no retained data, no external SMTP, no real broker order calls. Set process-local JWT and security keys and private owner/DB credentials locally; supply only Analytics Token to the private process. Do not run with local/prod/test or existing application-local config. Verify anonymous denial, non-owner denial, owner access, no-store, source and stale states, and inspect UI after market entitlement confirmed. Do not enable depth, paper schedulers or Quant/AI to pass checks. Stop private process before release packaging; exclude credentials/configuration/evidence with provider payloads from release. The profile and guard are not a production readiness claim.

Production NO-GO; SEC-03 OPEN; C02 no replay; C03 offline; Quant/AI HOLD until P10 after exams. Frozen 77/23/10 unchanged. INR0. No runtime, provider requests, paid CI or new test results from this commit.
