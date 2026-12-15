# Technology stack and tradeoffs

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Java — statically typed application language.
2. Spring Boot — dependency injection and application framework.
3. MySQL — relational database.
4. React — component-based UI.

| Technology | Verified declaration | Why useful / tradeoff |
|---|---|---|
| Java 21 | [pom.xml](../../pom.xml) | Types, BigDecimal, JVM tooling; more boilerplate than Python |
| Spring Boot 4.1.2 | pom.xml | MVC, security, transactions, validation; framework lifecycle must be understood |
| Spring Data JPA + JDBC | pom.xml and OrderService | Entity CRUD plus explicit SQL; need transaction consistency |
| MySQL 8.4 | [deploy/compose.yaml](../../deploy/compose.yaml) | Relationships and transactional writes; migrations need care |
| H2 | pom.xml test scope | Fast tests; not proof of MySQL dialect or lock behavior |
| React ^19.2.8 | [frontend/package.json](../../frontend/package.json) | Reusable screens; stale state and effects require care |
| Vite ^8.3.8 | frontend/package.json | Build/dev workflow |
| Axios ^1.21.1 | frontend/package.json | Interceptors and credentialed requests |
| Lightweight Charts ^5.2.1 | frontend/package.json | Financial chart rendering |
| JJWT 0.12.6 | pom.xml | JWT support; signing alone is not session revocation |

Versions are declarations, not separately verified installed versions. Java vs Python: Java fits the existing transactional service; Python is attractive for numerical research later. MySQL vs MongoDB: a relational model naturally represents owned holdings and foreign keys, though MongoDB can also support transactions. These are engineering rationales, not a claim about undocumented historical choices.

## Revision tree
Stack -> JVM / framework / relational store / client / tests / packaging.
