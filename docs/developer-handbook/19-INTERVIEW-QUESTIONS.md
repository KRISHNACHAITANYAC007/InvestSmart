# Interview question bank — first 48

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Concise answer — answer directly.
2. Follow-up — demonstrate source-based reasoning.

Attempt each aloud before reading its answer. Each answer links to a supporting chapter/source trail; detailed follow-up answers are pending. This is 48 distinct initial questions, not the requested final 300.

### 1. Why is this paper trading?
**Answer:** No real broker orders; local financial simulation with virtual cash.

**Study:** [Source walkthrough](00-PROJECT-AT-A-GLANCE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 2. Why a layered architecture?
**Answer:** HTTP, business and persistence responsibilities differ; OrderController delegates to OrderService.

**Study:** [Source walkthrough](02-SYSTEM-ARCHITECTURE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 3. Why Java rather than Python?
**Answer:** Java fits typed transactional service and BigDecimal; Python is a reasonable future research tool, not a historical rationale claim.

**Study:** [Source walkthrough](03-TECHNOLOGY-STACK.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 4. Why MySQL over MongoDB?
**Answer:** Relational keys and transactional constraints naturally fit holdings/order relationships; MongoDB also has transactions.

**Study:** [Source walkthrough](03-TECHNOLOGY-STACK.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 5. What does OrderRequest accept?
**Answer:** stockId and positive quantity; no client execution price or user ID.

**Study:** [Source walkthrough](04-BACKEND-DEEP-DIVE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 6. Where does the order identity come from?
**Answer:** Authentication.getName in OrderController, not a user supplied owner field.

**Study:** [Source walkthrough](04-BACKEND-DEEP-DIVE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 7. Why HTTP 201?
**Answer:** Successful buy/sell creates an order record, returned by the controller.

**Study:** [Source walkthrough](10-API-REFERENCE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 8. What is constructor injection?
**Answer:** Supply dependencies through constructor; OrderService receives repositories and accounting.

**Study:** [Source walkthrough](04-BACKEND-DEEP-DIVE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 9. What is a DTO?
**Answer:** API boundary representation distinct from JPA entity; OrderRequest and OrderResponse.

**Study:** [Source walkthrough](04-BACKEND-DEEP-DIVE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 10. What protects against double spending?
**Answer:** Shared pessimistic user-row lock plus transactional validation and accounting.

**Study:** [Source walkthrough](11-CONCURRENCY-AND-TRANSACTIONS.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 11. What if two users buy concurrently?
**Answer:** Different owner locks can proceed independently; shared DB resources still contend.

**Study:** [Source walkthrough](11-CONCURRENCY-AND-TRANSACTIONS.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 12. What if the same user has two requests?
**Answer:** Second must wait and recheck available funds after first commits.

**Study:** [Source walkthrough](11-CONCURRENCY-AND-TRANSACTIONS.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 13. What if the holding save fails after payment?
**Answer:** Participating writes should roll back on propagated runtime failure; verify actual DB test.

**Study:** [Source walkthrough](11-CONCURRENCY-AND-TRANSACTIONS.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 14. Why not synchronized?
**Answer:** A JVM monitor does not coordinate independent backend instances; the database lock does.

**Study:** [Source walkthrough](11-CONCURRENCY-AND-TRANSACTIONS.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 15. What does MANDATORY propagation mean?
**Answer:** SettlementAccounting requires an existing transaction; it does not silently create an independent one.

**Study:** [Source walkthrough](09-FINANCIAL-IMPLEMENTATION.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 16. How do you prevent overflow of share quantity?
**Answer:** OrderService checks previous quantity plus requested quantity against Integer.MAX_VALUE.

**Study:** [Source walkthrough](04-BACKEND-DEEP-DIVE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 17. Why recheck execution price?
**Answer:** Client quotes may be stale or manipulated; service checks market session and execution price.

**Study:** [Source walkthrough](04-BACKEND-DEEP-DIVE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 18. What is WAC?
**Answer:** Remaining cost divided by units, e.g. ₹1650/15=₹110.

**Study:** [Source walkthrough](08-FINANCIAL-CONCEPTS.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 19. Realized versus unrealized P&L?
**Answer:** Closed-unit profit vs marked remaining holdings; example ₹120 realized and ₹165 unrealized.

**Study:** [Source walkthrough](08-FINANCIAL-CONCEPTS.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 20. Why BigDecimal?
**Answer:** Decimal financial precision with explicit rounding; avoid binary floating error.

**Study:** [Source walkthrough](08-FINANCIAL-CONCEPTS.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 21. What if completed history is inconsistent?
**Answer:** PortfolioAnalyticsCalculator detects duplicate/missing IDs and quantity mismatch; aggregate can be unavailable.

**Study:** [Source walkthrough](08-FINANCIAL-CONCEPTS.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 22. What does a reservation do?
**Answer:** Reduces available funds without treating the full amount as consumed; release unused funds.

**Study:** [Source walkthrough](08-FINANCIAL-CONCEPTS.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 23. Is IPO model probability real?
**Answer:** No. IpoApplicationTransactions uses min(1,1/demand), an educational proxy.

**Study:** [Source walkthrough](09-FINANCIAL-IMPLEMENTATION.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 24. Why SIP revision?
**Answer:** A saved version and due date identify occurrence context; exact replay/recovery code needs deeper review.

**Study:** [Source walkthrough](09-FINANCIAL-IMPLEMENTATION.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 25. What is a covered call?
**Answer:** Short call backed by owned units; do not confuse with an uncovered short.

**Study:** [Source walkthrough](08-FINANCIAL-CONCEPTS.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 26. Why futures margin is not notional?
**Answer:** Margin backs exposure; variation changes with price, e.g. 50×3=₹150.

**Study:** [Source walkthrough](08-FINANCIAL-CONCEPTS.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 27. What is CSRF?
**Answer:** Unauthorized cross-site request using browser credentials; mutations need token checks.

**Study:** [Source walkthrough](07-AUTHENTICATION-AND-SECURITY.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 28. Is the CSRF cookie HttpOnly?
**Answer:** SecurityConfig explicitly uses readable CSRF cookie; authentication cookie is a distinct credential.

**Study:** [Source walkthrough](07-AUTHENTICATION-AND-SECURITY.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 29. What does the JWT filter do?
**Answer:** Reads cookie, delegates authentication, sets role-bearing context, clears invalid context.

**Study:** [Source walkthrough](07-AUTHENTICATION-AND-SECURITY.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 30. Can a frontend route guard secure the API?
**Answer:** No. Backend authorization and owner checks must independently enforce access.

**Study:** [Source walkthrough](05-FRONTEND-DEEP-DIVE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 31. Why session epoch?
**Answer:** Reject a mutation if session changes during CSRF retrieval; avoids cross-session stale request continuation.

**Study:** [Source walkthrough](05-FRONTEND-DEEP-DIVE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 32. Why lazy-load screens?
**Answer:** Delay loading some page modules until needed; App.jsx uses lazy and Suspense.

**Study:** [Source walkthrough](05-FRONTEND-DEEP-DIVE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 33. Why feature flags?
**Answer:** Route visibility is conditional; it does not prove backend feature activation or acceptance.

**Study:** [Source walkthrough](05-FRONTEND-DEEP-DIVE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 34. What is a foreign key?
**Answer:** A relationship constraint, e.g. holdings.user_id references users.id.

**Study:** [Source walkthrough](06-DATABASE-DESIGN.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 35. Does FK guarantee sufficient funds?
**Answer:** No; monetary rules require accounting and transaction validation.

**Study:** [Source walkthrough](06-DATABASE-DESIGN.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 36. What is a migration?
**Answer:** Versioned SQL change; managed scripts and fresh schema need alignment.

**Study:** [Source walkthrough](06-DATABASE-DESIGN.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 37. What does report export return?
**Answer:** Fresh owner-scoped combined JSON with attachment headers; not cached previous UI snapshot.

**Study:** [Source walkthrough](10-API-REFERENCE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 38. How are report dates validated?
**Answer:** Exactly one canonical UTC from/to each, increasing, <=366 days, within supported bounds.

**Study:** [Source walkthrough](10-API-REFERENCE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 39. Why instrument identity rather than symbol alone?
**Answer:** A listing-specific key distinguishes instruments; avoid mixing quotes or holdings.

**Study:** [Source walkthrough](12-MARKET-DATA-INTEGRATION.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 40. Why not fake unavailable prices?
**Answer:** Zero is a real numeric value; missing data needs explicit unavailable semantics.

**Study:** [Source walkthrough](12-MARKET-DATA-INTEGRATION.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 41. Why H2 and MySQL tests?
**Answer:** H2 is fast; actual MySQL validates dialect and locking differences.

**Study:** [Source walkthrough](13-TESTING-AND-VERIFICATION.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 42. Can standalone arithmetic prove integration?
**Answer:** No; it does not execute Spring transaction or database lifecycle.

**Study:** [Source walkthrough](13-TESTING-AND-VERIFICATION.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 43. Is 97 MySQL confirmed?
**Answer:** Not in the reviewed freeze directive; targeted reruns are not consolidated pass.

**Study:** [Source walkthrough](13-TESTING-AND-VERIFICATION.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 44. How is database isolated in Compose?
**Answer:** Internal database network, no published DB port in the inspected compose file.

**Study:** [Source walkthrough](15-DEVOPS-AND-DEPLOYMENT.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 45. How would you scale to a million users?
**Answer:** Hypothetically profile, index, bound reads, cache non-sensitive market reads, partition carefully; no measured throughput claim.

**Study:** [Source walkthrough](02-SYSTEM-ARCHITECTURE.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 46. How did AI assist development?
**Answer:** Collaborative GPT/Codex assistance; explain actual code and personal understanding, not fictitious authorship.

**Study:** [Source walkthrough](20-PROJECT-INTERVIEW-PITCH.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 47. Is Quant live?
**Answer:** No claim of live activation; preview code and research classes exist, but authorization is on hold.

**Study:** [Source walkthrough](22-QUANT-AND-AI-ROADMAP.md). Follow-up: draw or trace the relevant boundary and name one failure case.

### 48. Is the application production ready?
**Answer:** No. Frozen acceptance remains incomplete and security/external prerequisites are open.

**Study:** [Source walkthrough](23-KNOWN-LIMITATIONS.md). Follow-up: draw or trace the relevant boundary and name one failure case.
