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
