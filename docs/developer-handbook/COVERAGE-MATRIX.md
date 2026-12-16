**16 December 2026 — local UI evidence and private access diagnostic (not tested).** Owner synchronized original IDE checkout to 202bc47 (197 fast-forward commits, no tracked local modifications reported), ran existing local configuration at 127.0.0.1:5173 with existing MySQL accounts; screenshots show authenticated dashboard/admin navigation, equity search, chart/volume, watchlist, indices, options chain and IPO list. No raw prices, tokens, account identifiers or payload retained in this evidence. This is display evidence only, not independent price/contract freshness or private owner-only acceptance. Private launcher previously returned the guard-specific HTTP 403 even on owner login; exact condition unknown. Source a1df78b0 adds opt-in DEBUG fixed denial categories NON_IPV4_LOOPBACK, FORWARDED_HEADER, NON_OWNER_PRINCIPAL without exposing values or relaxing access; regression authored, not executed. Targeted PrivateMarketAccessTests required. For a private-mode retry only, set logging.level.com.example.investsmart.security.PrivateMarketAccess=DEBUG locally (e.g. LOGGING_LEVEL_COM_EXAMPLE_INVESTSMART_SECURITY_PRIVATEMARKETACCESS=DEBUG); report only the category. Do not add credentials to Git, authorize other accounts, or change current working local DB. D5 remains disabled: official Full Market Quotes V3 timestamp is response generation, not book freshness; Feed V3 currentTs is tick receipt, not independently established exchange-book timestamp. V2 documentation ambiguity remains; no adapter activation. Futures catalog UI not present, separate read-only integration pending private boundary and authority. No financial test rerun, no live market acceptance or frozen promotion. 77 COMPLETE/23 PARTIAL/10 OPEN, SEC-03 OPEN, production NO-GO, Quant/AI HOLD, INR0.

# Coverage matrix — first batch

Implementation source: `7de6517ab9782617067cd93d054be37be5b31541`. All current entries are partial; no chapter is certified exhaustive. Source inventory reviewed at path level; selected source bodies or method surfaces reviewed as indicated. No new application tests executed.

| Scope | Chapter | Reviewed evidence | Remaining gap |
|---|---|---|---|
| Overview/history | [00-PROJECT-AT-A-GLANCE](00-PROJECT-AT-A-GLANCE.md) | Handoff, freeze directive, tree | Full commit history and milestone reconstruction |
| Architecture/stack | [02-SYSTEM-ARCHITECTURE](02-SYSTEM-ARCHITECTURE.md) | pom, package, controller/service, compose | Full package relationships and runtime flags |
| Legacy equity | [04-BACKEND-DEEP-DIVE](04-BACKEND-DEEP-DIVE.md) | OrderController, OrderRequest, OrderService buy path, UserRepository | Sell and actual current PaperTicket path, fee/settlement specifics |
| Frontend | [05-FRONTEND-DEEP-DIVE](05-FRONTEND-DEEP-DIVE.md) | App.jsx, api.js, TradeOrderTicket, BuyBox | Active components, state, accessibility and full UI flows |
| Database | [06-DATABASE-DESIGN](06-DATABASE-DESIGN.md) | Holding entity, core fresh schema FK inventory | Every column/index/constraint, all schema variants |
| Authentication | [07-AUTHENTICATION-AND-SECURITY](07-AUTHENTICATION-AND-SECURITY.md) | SecurityConfig, JwtAuthenticationFilter, controller owner check | AuthController/SecurityAccounts/MFA/passkeys/mail full trace |
| Financial math | [08-FINANCIAL-CONCEPTS](08-FINANCIAL-CONCEPTS.md) | PortfolioAnalyticsCalculator initial logic; illustrative examples | All formula/rounding policies and full numeric journal examples |
| IPO, AMO, basket, futures, secured options, fund, SIP, ETF/bond, alerts | [09-FINANCIAL-IMPLEMENTATION](09-FINANCIAL-IMPLEMENTATION.md) | Selected class/method surfaces | Every lifecycle, exact statuses, invariants, workers, fees, regression tests |
| API/reporting | [10-API-REFERENCE](10-API-REFERENCE.md) | OrderController, ReportController | All controllers, DTOs, report service/mapper queries |
| Concurrency/wallet | [11-CONCURRENCY-AND-TRANSACTIONS](11-CONCURRENCY-AND-TRANSACTIONS.md) | UserRepository, WalletService, accounting API | All write paths, SQL lock order and actual tests |
| Market data | [12-MARKET-DATA-INTEGRATION](12-MARKET-DATA-INTEGRATION.md) | MarketDataService API, provider filenames | Upstox/demo implementations, freshness/cache, watchlist/depth/charts |
| Testing | [13-TESTING-AND-VERIFICATION](13-TESTING-AND-VERIFICATION.md) | Freeze and handoff evidence | Actual test methods/assertions and workflow records |
| Deployment | [15-DEVOPS-AND-DEPLOYMENT](15-DEVOPS-AND-DEPLOYMENT.md) | Compose | CI, backup/restore, package and gate details |
| Interview | [19-INTERVIEW-QUESTIONS](19-INTERVIEW-QUESTIONS.md) | 48 first-pass Q&A | 252+ further distinct questions, rich follow-ups, behavioral stories |
| Quant/AI | [22-QUANT-AND-AI-ROADMAP](22-QUANT-AND-AI-ROADMAP.md) | Tree and App flag, freeze | Existing foundation source review; no implementation authorized |

Pending dedicated chapters (not empty templates): 14-PERFORMANCE-AND-SCALABILITY, 16-DESIGN-DECISIONS-AND-TRADEOFFS, 17-BUGS-AND-ENGINEERING-LESSONS, 18-CORE-CS-CONNECTIONS. Also pending full diagrams folder and exact source-linked test/commit coverage per subsystem. Next batch: core schema catalog, active paper ticket API and equity/conditional flows; then auth and product-by-product lifecycle.


### 15 December 2026 — private-market isolation increment (unverified)
The explicit private-market profile and PrivateMarketAccess filter add a local, single-owner boundary after ordinary JWT authentication; separate loopback MySQL and local mail capture are required. Six targeted guard tests authored, not run. Seven read-only provider GET probes prepared, no requests made. Existing financial test scope unchanged; depth source absent and live derivative display unverified. See [private activation evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). Source basis: 644af248 plus this implementation increment; no live/production certification.


### 15 December 2026 — token storage increment
Source `dc1bba472280da7fc733d732c90a68d9e152053e`: [private launcher](../../scripts/Start-PrivateMarket.ps1) uses current-user DPAPI storage and explicit token rotation. Static source preparation only; Windows start/restart/rotation and browser price rendering not verified. Coverage remains partial.


**15 December 2026 — private Mailpit delivery defect corrected (not runtime-tested).** Owner output confirms private mail/DB containers healthy, 1026 and 8026 reachable over loopback. Source review identifies AccountMail.configured() requiring nonblank SMTP username/password despite explicit no-auth private Mailpit config. Source `49c5b2e27c98b50f82f4f5802c74cc95ea6cca6b` preserves existing authenticated SMTP rule and allows credential-free SMTP solely on exclusive private-market profile, exact loopback host/port and DB/bind settings, all SMTP auth/STARTTLS flags false; one targeted positive/negative regression added, not executed. Prior desktop launch successful; Windows token rotation null-path correction 006ae8a pending verification. Next verify targeted guard tests, restart only private app processes, resend once and confirm owner email via Mailpit. No bypass, database reset, token disclosure, live price acceptance or frozen promotion. Production NO-GO, SEC-03 OPEN, Quant/AI HOLD, INR0.

