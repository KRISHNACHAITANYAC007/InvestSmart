# System architecture

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Layered architecture — separate HTTP, business logic and persistence.
2. Dependency injection — supply collaborators rather than construct them everywhere.
3. Trust boundary — independently validate data crossing into a protected system.

```mermaid
flowchart LR
  U[Browser React] --> A[Axios API client]
  A --> S[Spring Security filter chain]
  S --> C[REST controllers]
  C --> B[Business services]
  B --> R[JPA repositories]
  B --> F[SettlementAccounting]
  F --> D[(MySQL)]
  R --> D
  B --> M[MarketDataService]
  M --> P[MarketDataProvider]
  P --> X[Upstox or demo provider]
```

The core is a single Spring Boot application, not a microservice fleet. Controllers translate HTTP and authenticated identity; services coordinate domain decisions; JPA maps ordinary entities and JDBC handles additional financial persistence. An external market quote is evidence, not authority to debit money. Accounting must run inside the application transaction.

Example: a buy request reaches `OrderController.buyStock`, delegates to `OrderService.buyStock`, acquires the owner lock, checks session and quote, then coordinates payment, acquisition and saves. See [backend](04-BACKEND-DEEP-DIVE.md). A report goes through a different read path with no simulated trade.

Tradeoff: one deployable application reduces infrastructure and distributed commit complexity; its database and backend can become bottlenecks. Separating services across a network would require a new consistency design, not just moving packages.

## Revision tree
Architecture -> client / security / controllers / services / JPA + JDBC / provider.
