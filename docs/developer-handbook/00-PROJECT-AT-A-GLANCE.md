# InvestSmart at a glance

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Paper trading — practice financial transactions with virtual money.
2. Full-stack application — browser interface, backend business logic and database.
3. Evidence gates — separate code existence, test execution, acceptance and authorization.

InvestSmart is my educational Indian-market investment simulator. I developed it collaboratively with GPT and Codex assistance. I should be able to explain its design and reproduce the reasoning independently; I do not claim to have written every line unaided.

| Layer | Responsibility | Source |
|---|---|---|
| React | Screens, forms, charts, client routing | [frontend/src/App.jsx](../../frontend/src/App.jsx) |
| Spring Boot | Authentication, validation, financial rules, API | [src/main/java/com/example/investsmart/controller/OrderController.java](../../src/main/java/com/example/investsmart/controller/OrderController.java) |
| Persistence | JPA entities and repositories plus JDBC financial tables | [src/main/java/com/example/investsmart/repository/UserRepository.java](../../src/main/java/com/example/investsmart/repository/UserRepository.java) |
| Accounting | Shared funding, lots and journal operations | [src/main/java/com/example/investsmart/settlement/SettlementAccounting.java](../../src/main/java/com/example/investsmart/settlement/SettlementAccounting.java) |
| External data | Market quotes and instrument identity | [src/main/java/com/example/investsmart/market/MarketDataService.java](../../src/main/java/com/example/investsmart/market/MarketDataService.java) |

The product is not a real brokerage. An order record does not submit a real trade. The current pre-Quant freeze allows bounded corrections and private authorized data work, not feature expansion. The recorded matrix is 77 complete / 23 partial / 10 open out of 110; production NO-GO and SEC-03 open. Read [docs/preparation/PREQUANT_SCOPE_FREEZE_2026-12-15.md](../../docs/preparation/PREQUANT_SCOPE_FREEZE_2026-12-15.md) before making claims.

## Revision
```text
InvestSmart
  Interface -> API -> services -> persistence
  Financial integrity -> owner lock -> transaction -> evidence
  Release -> explicit gates -> no production claim
```
