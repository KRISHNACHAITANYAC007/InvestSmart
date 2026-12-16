# Owner-local market preview — 16 December 2026

Owner confirmed personal use only and requested the visible market features in the original IntelliJ workflow before packaging. This bounded change does not waive production or trusted-data gates.

- Existing ordinary database, accounts, portfolio, local token configuration and normal frontend command retained.
- Futures tab visible in Vite development mode; production builds retain the existing explicit UI flag.
- Add `local-market-preview` to existing IntelliJ active Spring profiles; preserve existing profiles and configuration. Set environment variable `LOCAL_MARKET_OWNER_EMAIL` to the exact existing verified owner account locally (never commit it or the token). Profile binds backend IPv4 loopback, disables forwarded headers, pins provider base and enables metadata only. The endpoint independently rejects nonowner, nonloopback, forwarded or incorrectly configured requests. Existing exclusive private profile remains supported.
- No broker writes, financial accounting changes, DB migration, additional database, or provider price fallback. Futures contract metadata only, raw tick unit unverified, prices unavailable. D5 remains disabled because exchange-book freshness is not established. No global enabling of unsupported market or financial features.
- Previous eef5cf9 owner-reported 15/15 Maven pass (19:22:02 IST, zero errors/failures/skips). Private launch remained blocked by untracked root node_modules. Three endpoint guard methods authored here; not executed. Run `./mvnw -Dtest=LocalFuturesAccessTests,PrivateMarketAccessTests,PrivateFuturesCatalogTests,PrivateFuturesCatalogHttpTests test` and affected frontend build before trusting the new candidate; owner browser/provider checks still needed. No final package, acceptance promotion, Quant/AI or public deployment approval.

77 COMPLETE / 23 PARTIAL / 10 OPEN remains the frozen acceptance count. SEC-03 OPEN, production NO-GO, Quant/AI HOLD.
