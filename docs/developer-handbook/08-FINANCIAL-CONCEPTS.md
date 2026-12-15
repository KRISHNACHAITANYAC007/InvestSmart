# Financial concepts with worked examples

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Notional — quantity times price.
2. Weighted average cost (WAC) — accumulated cost per remaining unit.
3. Realized P&L — profit/loss on closed units.
4. Unrealized P&L — current value minus remaining cost.
5. Collateral — resources reserved to cover an obligation.

These examples teach finance and do not assert exact fees, settlement dates or current market rules. The app is a simulator.

| Instrument | Synthetic example |
|---|---|
| Equity | Buy 10 @ ₹100, then 5 @ ₹130: cost ₹1,650, WAC ₹110. Sell 4 @ ₹140: gross realized P&L ₹120; remaining 11 units cost ₹1,210. At ₹125, unrealized ₹165. |
| Long option | 50 units at ₹12 premium => ₹600 premium. Strike ₹100, expiry proxy ₹115 for call => gross payoff ₹750, P&L ₹150 before charges. |
| Covered call | Own 50 shares, write call with strike ₹120 for ₹5/unit: ₹250 premium; covered shares must remain protected from incompatible sale. |
| Secured put | Strike ₹100, 50 units: gross assignment exposure ₹5,000, separate premium/fees; actual collateral rules require code review. |
| Futures | Long 50 units, mark from ₹100 to ₹103: +₹150 variation before charges; margin is not full notional. |
| Mutual fund | ₹1,000 / ₹40 NAV = 25 units before adjustments; NAV is not an intraday exchange quote. |
| SIP | Repeated purchases ₹1,000 at NAV ₹40 and ₹50 yield 25 + 20 = 45 units (simplified). |
| ETF | 10 exchange-listed units @ ₹120 => ₹1,200 notional. |
| Bond | ₹1,000 face value, illustrative annual 8% coupon => ₹80/year, not necessarily yield. |
| IPO | 100 shares × ₹120 upper band => ₹12,000 reserved. Allocation 10 shares × ₹118 => ₹1,180 cost and ₹10,820 released, illustrative. |

Wallet example: ₹10,000 available; reserve ₹3,000 => ₹7,000 available and ₹3,000 reserved. Consume ₹2,400 and release ₹600 => ₹7,600 available; no remaining reservation. This is a simplified cash conservation model, not every pending-credit bucket.

The actual legacy portfolio calculator sorts completed orders by ID, checks missing/duplicate IDs and quantities, and returns unavailable aggregate P&L if inconsistent. See [src/main/java/com/example/investsmart/service/PortfolioAnalyticsCalculator.java](../../src/main/java/com/example/investsmart/service/PortfolioAnalyticsCalculator.java). Money arithmetic uses BigDecimal, not binary floating point. Rounding intermediate values too soon can distort totals. Exact per-product rounding and journal rules are a later coverage task.

## Revision tree
Finance -> notional -> WAC -> realized/unrealized -> derivatives -> funds -> listed investments -> reservations.
