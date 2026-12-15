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
