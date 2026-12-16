**16 December 2026 — owner-local futures lot exits, manual DAY limit intents and MySQL handoff (new Java candidate NOT RUN).** Source `c21210b16bf90edd46dda91329330ecb1e6f6cbc`: atomic 2–5 separately funded one-lot positions (per-lot fees and independent marks/closures; no splitting existing positions), durable manual limit intent PENDING/CANCELLED/EXPIRED/FILLED with no reservation or automatic matching, fresh qualifying LTP and exact owner confirmation before virtual opening, owner-scoped recovery, and detailed cash lifecycle. Optional additive `20261216_local_futures_limits.sql` mirrored in runtime/fresh schemas. Owner-supplied terminal evidence for earlier 951fe1e: 52/52 Java, 5/5 Node, frontend build PASS, no skips; new exact Node recovery/receipt helpers 4/4 PASS, six additional Java integration methods and disposable MySQL adapter suite NOT RUN. No real authority/physical settlement or actual D5 freshness acceptance. See [evidence, limitations and next verification](https://github.com/KRISHNACHAITANYAC007/InvestSmart/blob/work/v3-progress-20261127/docs/preparation/PHASE3_LOCAL_FUTURES_LIMITS_AND_LOT_BATCH_2026-12-16.md). Frozen 77/23/10; SEC-03 OPEN; production NO-GO; Quant/AI HOLD; INR0.

**16 December 2026 — owner-local futures integration candidate; runtime acceptance pending.** Source `19811d0e4cde5c2f9ffaa9203d916499e1badb21` preserves concurrent `e083149` portfolio/replay changes. Wallet-integrated index LONG/SHORT, full close and explicit sequential scenario MTM/expiry use the existing paper engine; simulation policy remains opt-in/default-off, no stock delivery, limit execution, partial closure, automatic liquidation or authoritative settlement. D5 is a non-executable provider snapshot with exchange-book freshness unverified; cross-contract display fixed. Exact Node 22.16.0 helper/test Git blobs matched: 3/3 PASS; application/Java/build/browser NOT RUN on this candidate. Frozen 77 COMPLETE / 23 PARTIAL / 10 OPEN; SEC-03 OPEN, production NO-GO, Quant/AI HOLD, INR0. [Evidence and remaining verification](../preparation/PHASE3_LOCAL_FUTURES_INTEGRATION_2026-12-16.md).

**16 December 2026 — pre-Quant private-market source checkpoint (NOT RUN).** Source 4ecd3f9015fa63d60e3c6317d1bcf545844bb376: opt-in same-checkout private launch, fixed-category access diagnostics, and private-profile/default-off read-only futures metadata catalog, UI and seven parser/HTTP regression methods. Ordinary IDE workflow and database preserved; private launch uses dedicated DB, loopback owner auth and separate Vite mode. Exact 403, Windows isolation, provider entitlement/contract results, new tests, frontend build and browser acceptance still pending. D5 remains disabled (no verified exchange-book freshness); raw futures tick unit UNVERIFIED and price unavailable. Existing ec862cf financial evidence retained; final archive/checksums not yet generated. [Continuation evidence](https://github.com/KRISHNACHAITANYAC007/InvestSmart/blob/4ecd3f9015fa63d60e3c6317d1bcf545844bb376/docs/preparation/PHASE3_PREQUANT_MARKET_CLOSURE_2026-12-16.md). Recounted 110 unique frozen IDs, 77 COMPLETE / 23 PARTIAL / 10 OPEN; no original criterion promotion. SEC-03 OPEN, C02 no replay, C03 offline, production NO-GO, Quant/AI HOLD until post-exam P10 and separate authorization, INR0.

# Market data integration and trust

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Provider — source of quotes/history.
2. Instrument identity — listing-specific identifier.
3. Freshness — age and validity of an observation.

[src/main/java/com/example/investsmart/market/MarketDataService.java](../../src/main/java/com/example/investsmart/market/MarketDataService.java) exposes getQuote by symbol or MarketInstrument, history, search, indices, heatmap, exchange status and classification methods. Tree inspection identifies MarketDataProvider, UpstoxMarketDataProvider and DemoMarketDataProvider. The provider implementation details and fallback policy remain to be reviewed.

```mermaid
flowchart LR
  U[Browser chart or market screen] --> M[MarketDataService]
  M --> P[MarketDataProvider interface]
  P --> A[Upstox provider]
  P --> B[Demo provider]
  M --> S[Consumer: display or validated execution]
```

Symbol is a human-friendly label; a listing-specific identity matters because similar names can refer to different instruments. Trading must separately validate the session and execution price. Do not substitute a missing quote with zero. Upstox credentials stay outside Git. Private owner-only authorized use is separate from public redistribution rights; no data licensing or live connectivity is certified here.

## Revision tree
Market data -> provider -> instrument identity -> freshness -> display/execution gates.


### 15 December 2026 — private-market isolation increment (unverified)
The explicit private-market profile and PrivateMarketAccess filter add a local, single-owner boundary after ordinary JWT authentication; separate loopback MySQL and local mail capture are required. Six targeted guard tests authored, not run. Seven read-only provider GET probes prepared, no requests made. Existing financial test scope unchanged; depth source absent and live derivative display unverified. See [private activation evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). Source basis: 644af248 plus this implementation increment; no live/production certification.


### 15 December 2026 — read-only provider entitlement evidence
Owner-local seven GET probes returned HTTP 200 and success/data-present true on 1a45e5b; evidence is response availability only, not raw data validity or protected app acceptance. Guard tests and actual runtime remain pending. See [sanitized evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). No source change or acceptance promotion.
