# Concurrency, locking and double spending

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Race condition — result depends on interleaving.
2. Pessimistic write lock — acquire an exclusive database lock before modifying.
3. Atomicity — a transaction succeeds as one unit or rolls back.
4. Isolation — limits visibility and interference between transactions.

[src/main/java/com/example/investsmart/repository/UserRepository.java](../../src/main/java/com/example/investsmart/repository/UserRepository.java) declares PESSIMISTIC_WRITE for findByEmailForUpdate and findByIdForUpdate. [src/main/java/com/example/investsmart/service/WalletService.java](../../src/main/java/com/example/investsmart/service/WalletService.java) deposits and withdraws inside transactions, locks owner, checks active status, prepares accounting, validates a positive amount with at most two decimal places, and calls accounting. OrderService uses the same owner lock. SettlementAccounting requires an existing transaction.

```mermaid
sequenceDiagram
  participant A as Request A
  participant D as User row
  participant B as Request B
  A->>D: Acquire write lock (balance 1000)
  B->>D: Try write lock (wait)
  A->>D: Spend 800, commit
  D-->>B: Acquire lock, balance 200
  B->>D: Reject spend 800
```

Without the shared lock both requests could observe ₹1,000 and incorrectly approve ₹800 each. Different user rows may proceed independently, but shared resources, database isolation and deadlocks still matter. Lock duration can increase latency; optimistically checking a version column and retrying is an alternative, not a verified choice in this project.

Rollback example: if accounting.pay succeeds and a participating holding save throws a runtime exception, the transaction should roll back the debit too. Confirm using application and real-MySQL tests; a standalone arithmetic check cannot establish this. Avoid claiming Java synchronized alone protects multiple server instances.

## Revision tree
Concurrency -> race -> shared owner lock -> transaction -> rollback -> deadlock/retry review.
