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
