# Practical exercises: first set

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Trace — follow an execution path.
2. Invariant — property that should remain true.

## Exercises
1. Given ₹1,000 and a buy of 3 at ₹100, trace OrderService until the order save. Identify the request reference, entity updates and transaction boundary.
2. Draw the shared owner lock schedule for two ₹800 buys with ₹1,000 cash.
3. Calculate cost basis and P&L after buys of 10 @ 100 and 5 @ 130, then sale of 4 @ 140.
4. Inspect OrderController.getUserOrders. Explain why taking userId from the URL is not sufficient authorization.
5. Construct an invalid report range and identify its rejection path.
6. Sketch SQL joining holdings to stocks for one owned user using a bound parameter; avoid assuming unreviewed columns.
7. Explain why the agent route is not a live AI deployment.

## Solutions (attempt first)
1. Controller -> findByEmailForUpdate -> active/prepare -> stock/session/quantity/price -> accounting.pay/purchase same reference -> save holding/user/order. Simplified ₹700.
2. First commits ₹200 remaining; second rechecks and fails. See concurrency chapter.
3. WAC ₹110; realized ₹120 gross; remaining cost ₹1,210.
4. accounts.requireOwner checks authenticated identity against requested owner.
5. from >= to triggers invalid() and HTTP 400; duplicate parameters also invalid.
6. `SELECT h.stock_id,h.quantity FROM holdings h JOIN stocks s ON s.id=h.stock_id WHERE h.user_id=?`; authorization must precede query.
7. App.jsx requires DEV and VITE_AGENT_PREVIEW; further backend/runtime approval needed.

## Revision
Trace -> invariant -> failure -> evidence.
