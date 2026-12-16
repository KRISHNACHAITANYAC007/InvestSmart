**16 December 2026 — owner-local futures lot exits, manual DAY limit intents and MySQL handoff (new Java candidate NOT RUN).** Source `c21210b16bf90edd46dda91329330ecb1e6f6cbc`: atomic 2–5 separately funded one-lot positions (per-lot fees and independent marks/closures; no splitting existing positions), durable manual limit intent PENDING/CANCELLED/EXPIRED/FILLED with no reservation or automatic matching, fresh qualifying LTP and exact owner confirmation before virtual opening, owner-scoped recovery, and detailed cash lifecycle. Optional additive `20261216_local_futures_limits.sql` mirrored in runtime/fresh schemas. Owner-supplied terminal evidence for earlier 951fe1e: 52/52 Java, 5/5 Node, frontend build PASS, no skips; new exact Node recovery/receipt helpers 4/4 PASS, six additional Java integration methods and disposable MySQL adapter suite NOT RUN. No real authority/physical settlement or actual D5 freshness acceptance. See [evidence, limitations and next verification](https://github.com/KRISHNACHAITANYAC007/InvestSmart/blob/work/v3-progress-20261127/docs/preparation/PHASE3_LOCAL_FUTURES_LIMITS_AND_LOT_BATCH_2026-12-16.md). Frozen 77/23/10; SEC-03 OPEN; production NO-GO; Quant/AI HOLD; INR0.

**16 December 2026 — owner-local futures integration candidate; runtime acceptance pending.** Source `19811d0e4cde5c2f9ffaa9203d916499e1badb21` preserves concurrent `e083149` portfolio/replay changes. Wallet-integrated index LONG/SHORT, full close and explicit sequential scenario MTM/expiry use the existing paper engine; simulation policy remains opt-in/default-off, no stock delivery, limit execution, partial closure, automatic liquidation or authoritative settlement. D5 is a non-executable provider snapshot with exchange-book freshness unverified; cross-contract display fixed. Exact Node 22.16.0 helper/test Git blobs matched: 3/3 PASS; application/Java/build/browser NOT RUN on this candidate. Frozen 77 COMPLETE / 23 PARTIAL / 10 OPEN; SEC-03 OPEN, production NO-GO, Quant/AI HOLD, INR0. [Evidence and remaining verification](../preparation/PHASE3_LOCAL_FUTURES_INTEGRATION_2026-12-16.md).

# Financial subsystem map and lifecycle

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Shared accounting — common mutation interface.
2. Idempotency — repeat the same identified request without another economic effect.
3. Recovery — resume persisted work with bounded operations and validation.

[src/main/java/com/example/investsmart/settlement/SettlementAccounting.java](../../src/main/java/com/example/investsmart/settlement/SettlementAccounting.java) is transaction MANDATORY. It exposes prepare/project, reserve/spend/release, requireReserved/requireSpent, pay/credit/withdraw/fee, pending, purchase/sell/deliver and request. It expects a surrounding transaction; its UUID request() is not by itself a client replay protocol.

| Product | Source reviewed at class/method surface | Next deep-dive |
|---|---|---|
| IPO | [src/main/java/com/example/investsmart/investment/IpoApplicationTransactions.java](../../src/main/java/com/example/investsmart/investment/IpoApplicationTransactions.java) apply/cancel/settle/promote; owner lock; modelProbability min(1,1/demand) | Exact allotment, refund and listing guard |
| AMO | [src/main/java/com/example/investsmart/trading/AfterMarketOrders.java](../../src/main/java/com/example/investsmart/trading/AfterMarketOrders.java) submit/cancel/expire/replay | Dispatch/recovery status and fee receipts |
| Basket | [src/main/java/com/example/investsmart/trading/BasketOrders.java](../../src/main/java/com/example/investsmart/trading/BasketOrders.java) submit/cancel/expire/replay, per-leg view | Leg independence and reserved cash |
| Futures | [src/main/java/com/example/investsmart/trading/FuturesEarlyClosure.java](../../src/main/java/com/example/investsmart/trading/FuturesEarlyClosure.java) close; owner lock | Marking, margin and terminal provenance |
| Secured options | [src/main/java/com/example/investsmart/trading/SecuredOptionEarlyClosure.java](../../src/main/java/com/example/investsmart/trading/SecuredOptionEarlyClosure.java) close/inspect, COVERED_CALL and SECURED_PUT | Collateral, expiry, assignment |
| Funds | [src/main/java/com/example/investsmart/investment/FundExecutions.java](../../src/main/java/com/example/investsmart/investment/FundExecutions.java) apply/inspectRequest/history | NAV evidence, precision, settlement |
| SIP | [src/main/java/com/example/investsmart/investment/SipSchedules.java](../../src/main/java/com/example/investsmart/investment/SipSchedules.java) create/revise/cancel/prepare/execute; revision and due date | Occurrence idempotency and worker recovery |
| ETF/bond | [src/main/java/com/example/investsmart/investment/ListedExecutions.java](../../src/main/java/com/example/investsmart/investment/ListedExecutions.java) stage/cancel/recover; owner plus identity lock | Pending buy/sell, coupon/redemption |
| Alerts | [src/main/java/com/example/investsmart/trading/PriceAlerts.java](../../src/main/java/com/example/investsmart/trading/PriceAlerts.java) create/cancel/evaluate, owned history/notifications | Quote observation/expiry, no trading implication |

These are source-backed starting points, not activation or acceptance claims.

```mermaid
flowchart LR
  R[Owned request] --> V[Validate and lock]
  V --> E[Evidence and reservation]
  E --> P[Persist outcome]
  P --> I[Inspect or replay by identity]
  E --> X[Unavailable or rejected]
```

The diagram is a conceptual pattern across deferred products, not one shared enum. Example: SIP revision distinguishes the saved schedule version from a prepared occurrence; retrying an occurrence should not imply a new purchase. Read code before asserting exact behavior. A quote alone cannot authorize a trade where policy, identity or calendar evidence is absent.

## Revision tree
Products -> equity/IPO -> deferred tickets -> derivatives -> funds/SIP -> listed -> saved evidence.
