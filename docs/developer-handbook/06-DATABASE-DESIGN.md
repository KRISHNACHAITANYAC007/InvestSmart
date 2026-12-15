# Database design: core entities and schema sources

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Primary key — unique row identity.
2. Foreign key — link to another row.
3. Migration — versioned schema change.
4. Entity — Java mapping to persistent data.

```mermaid
erDiagram
  USERS ||--o{ HOLDINGS : owns
  STOCKS ||--o{ HOLDINGS : identifies
  USERS ||--o{ ORDERS : places
  STOCKS ||--o{ ORDERS : identifies
  USERS ||--o{ WATCHLISTS : owns
  STOCKS ||--o{ WATCHLISTS : tracks
```

This core ERD reflects explicit foreign keys in [deploy/mysql-init/001-app-schema.sql](../../deploy/mysql-init/001-app-schema.sql); it is not the full financial schema.

| Table | Purpose | Verified relationships |
|---|---|---|
| users | Account | Parent of holdings/orders/watchlists |
| stocks | Instrument record | Parent of holdings/orders/watchlists |
| holdings | Owned unit quantity | user_id and stock_id FKs |
| orders | Trade record | user_id and stock_id FKs |
| watchlists | Saved instruments | user_id and stock_id FKs |
| market_price_history | Price history | Column/constraint review pending |
| saved_interests | Saved investment interests | Column/constraint review pending |
| ipo_applications | IPO application state | Column/constraint review pending |

[src/main/java/com/example/investsmart/entity/Holding.java](../../src/main/java/com/example/investsmart/entity/Holding.java) maps holdings, an identity-generated Long id, ManyToOne user and stock, Integer quantity. A synthetic row might be (id=1, user_id=7, stock_id=12, quantity=3). Exact SQL types, unique constraints, indexes and other financial/security tables must be cataloged against fresh schema plus every applicable migration and runtime schema; this chapter is intentionally partial.

Normalization reduces duplicate user/stock details. Foreign keys do not alone enforce sufficient funds or ensure one legitimate settlement. Those are business invariants. The project uses managed SQL scripts under [migrations](../../src/main/resources/db/migrations) and fresh MySQL initialization under [mysql-init](../../deploy/mysql-init); don't assume an automatic migration tool.

## Revision tree
DB -> entities -> PK/FK -> constraints -> indexes -> transactions -> schema lifecycle.
