# API reference: verified initial endpoints

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. REST endpoint — HTTP method and path.
2. Principal — authenticated identity.
3. DTO — request/response contract.

| Method / path | Request | Result / access |
|---|---|---|
| POST /orders/buy | stockId, positive quantity | 201 OrderResponse, authenticated |
| POST /orders/sell | stockId, positive quantity | 201 OrderResponse, authenticated |
| GET /orders/me | none | own order list |
| GET /orders/user/{userId} | numeric ID | explicit owner check, then list |
| GET /reports/journal-period | from,to | mapped owned journal report |
| GET /reports/combined-financial | from,to | mapped owned combined report |
| GET /reports/combined-financial/export | from,to | fresh JSON attachment, same combined mapper |
| GET /health | none | permitted by security configuration |

Sources: [src/main/java/com/example/investsmart/controller/OrderController.java](../../src/main/java/com/example/investsmart/controller/OrderController.java), [src/main/java/com/example/investsmart/reports/ReportController.java](../../src/main/java/com/example/investsmart/reports/ReportController.java), [src/main/java/com/example/investsmart/config/SecurityConfig.java](../../src/main/java/com/example/investsmart/config/SecurityConfig.java).

ReportController requires exactly one from and to query parameter, canonical UTC whole-second timestamps, increasing range up to 366 days, within the explicit supported 1970–2038 limits. It requires active authenticated user and rate-limits. Example: from=2026-12-01T00:00:00Z and to=2026-12-02T00:00:00Z. Export uses attachment disposition and nosniff. It recomputes an owned snapshot rather than using a cached previous report. Range inclusion semantics require service-level review.

Illustrative buy body: `{"stockId":12,"quantity":3}`. Mutations require authentication and CSRF. No credentials in examples. Full API catalog and response fields are still pending.

## Revision tree
API -> identity -> DTO -> status -> owned reports -> error handling.
