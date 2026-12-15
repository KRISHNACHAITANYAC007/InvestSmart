# Backend: a real equity buy walkthrough

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. DTO — validated data crossing the API boundary.
2. Controller — maps HTTP requests to service calls.
3. Transaction — group of database changes committed or rolled back.
4. Repository — access to persistent entities.

Read these in order: [src/main/java/com/example/investsmart/dto/OrderRequest.java](../../src/main/java/com/example/investsmart/dto/OrderRequest.java), [src/main/java/com/example/investsmart/controller/OrderController.java](../../src/main/java/com/example/investsmart/controller/OrderController.java), [src/main/java/com/example/investsmart/service/OrderService.java](../../src/main/java/com/example/investsmart/service/OrderService.java), [src/main/java/com/example/investsmart/repository/UserRepository.java](../../src/main/java/com/example/investsmart/repository/UserRepository.java), [src/main/java/com/example/investsmart/settlement/SettlementAccounting.java](../../src/main/java/com/example/investsmart/settlement/SettlementAccounting.java).

`OrderRequest` requires stockId and a positive integer quantity. It does not accept an owner identity or an execution price. The controller obtains the identity from Authentication, calls the service, returns HTTP 201 with OrderResponse, and records rejected order events before rethrowing runtime failures.

```mermaid
sequenceDiagram
  participant C as Client
  participant O as OrderController
  participant S as OrderService
  participant U as UserRepository
  participant A as SettlementAccounting
  participant D as Database
  C->>O: POST /orders/buy
  O->>S: buyStock(authenticated email, request)
  S->>U: findByEmailForUpdate
  U->>D: pessimistic write lock
  S->>A: prepare(user)
  Note over S: Check active account, stock, session, quantity, fresh price and balance
  S->>A: pay and purchase with shared reference
  S->>D: Save holding, user, completed order
  S-->>O: Order
  O-->>C: 201 OrderResponse
```

Code excerpt (from OrderService):
```java
String reference = accounting.request();
accounting.pay(user,reference,totalAmount,false);
accounting.purchase(user,reference,stock.getId(),quantity,totalAmount,stock.getExchange());
```

Example: ₹1,000 available, 3 units at ₹100 => ₹300 notional, ₹700 remaining in this simplified legacy path, 3 extra shares. Other paper ticket paths can have fees/reservations. Existing holdings are updated; new holdings are created. An integer overflow guard rejects quantities beyond supported range. Limit overload rejects a price above maximumPrice. Sell begins with the same owner lock and checks the holding; the full sell/funding lifecycle requires deeper review.

Why not let the controller directly update the database? It would mix transport with business invariants and encourage duplicate logic. Why not trust the client's price? It can be stale or modified. Transaction rollback applies to participating database writes on a propagated runtime failure; external calls and logs are not magically undone.

## Revision tree
Buy -> DTO -> controller -> lock -> validate -> pay/purchase -> holding/order -> response.
