# InvestSmart — personal project mastery

Snapshot: [b9dd2a58](https://github.com/KRISHNACHAITANYAC007/InvestSmart/commit/b9dd2a58871909a46c84343b23c94a36a8a10245), 21 December 2026. Documentation only. Start here, not with the raw commit list.

## What has happened so far?
- [Complete reachable history](01-Commit-History.md): 754 commits from September 1 to December 21, 2026, oldest first.
- [Tracked file inventory](02-File-Inventory.md): locate implementation, tests and operational evidence.
- [Project overview](../../PROJECT_OVERVIEW.md), [V3 feature inventory](../../V3_FEATURE_INVENTORY.md), [frozen acceptance matrix](../preparation/PHASE3_FROZEN_110_COMPLETION_MATRIX.md).
- [Latest verification](../preparation/FINAL_PREQUANT_MISSION_2026-12-21.md): recorded MySQL 188 discovered, 187 passed, one skipped; Maven and packaging success. Frozen 77 complete / 23 partial / 10 open. Production cutover unauthorized; Quant/AI HOLD; SEC-03 OPEN. These are recorded results, not newly executed tests.

## Read the existing textbook in this order
The repository already contains a developer handbook. Reuse it rather than duplicating it. Its original source review is December 15; later dated additions do not establish exhaustive coverage of the latest code.

| Topic | Chapter |
|---|---|
| Overview | [00](../developer-handbook/00-PROJECT-AT-A-GLANCE.md) |
| History | [01](../developer-handbook/01-PROJECT-HISTORY.md) |
| Architecture | [02](../developer-handbook/02-SYSTEM-ARCHITECTURE.md) |
| Stack and prerequisites | [03](../developer-handbook/03-TECHNOLOGY-STACK.md) |
| Java backend and order flow | [04](../developer-handbook/04-BACKEND-DEEP-DIVE.md) |
| React frontend | [05](../developer-handbook/05-FRONTEND-DEEP-DIVE.md) |
| Database | [06](../developer-handbook/06-DATABASE-DESIGN.md) |
| Authentication | [07](../developer-handbook/07-AUTHENTICATION-AND-SECURITY.md) |
| Financial formulas | [08](../developer-handbook/08-FINANCIAL-CONCEPTS.md) |
| Product lifecycles | [09](../developer-handbook/09-FINANCIAL-IMPLEMENTATION.md) |
| REST APIs | [10](../developer-handbook/10-API-REFERENCE.md) |
| Locks and transactions | [11](../developer-handbook/11-CONCURRENCY-AND-TRANSACTIONS.md) |
| Market data | [12](../developer-handbook/12-MARKET-DATA-INTEGRATION.md) |
| Tests | [13](../developer-handbook/13-TESTING-AND-VERIFICATION.md) |
| Docker and operations | [15](../developer-handbook/15-DEVOPS-AND-DEPLOYMENT.md) |
| Settlement and test isolation | [Operations](../developer-handbook/operations/settlement-integrity-and-test-isolation.md) |
| Limitations | [23](../developer-handbook/23-KNOWN-LIMITATIONS.md) |
| Exercises | [21](../developer-handbook/21-PRACTICAL-CODE-WALKTHROUGHS.md) |
| Interviews | [19](../developer-handbook/19-INTERVIEW-QUESTIONS.md) |
| Coverage gaps | [Matrix](../developer-handbook/COVERAGE-MATRIX.md) |

## How to recover independent understanding
For each feature, read its chapter, open the actual source, trace one request, calculate expected state by hand, identify one failure case, then explain it without AI. Make small exercises only in an isolated disposable environment; never experiment on retained financial data.

Start with the equity buy example: OrderRequest -> OrderController -> OrderService -> UserRepository owner lock -> SettlementAccounting -> persisted holding and order. This is the handbook's legacy equity path; newer ticket flows have separate fees and reservations. For 3 units at 100 from 1000 cash, simplified notional is 300 and remaining cash 700 before fees. Explain why client-supplied price and owner identity cannot be trusted, and why a transaction and lock are needed.

## Limits of this addition
The history and path inventory cover the pinned V3 ancestry and tree, not unmerged branches or local-only work. Existing chapters are first-pass source reviews; this addition does not claim every method or feature has been independently audited. No application code, runtime, credentials, database or acceptance status changed. No new Quant/AI work. Use the coverage matrix to identify unresolved learning gaps.
