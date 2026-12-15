# Interview pitches

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## 30 seconds
I developed InvestSmart, an educational paper-trading and investment simulator, with AI-assisted development. It uses React, Java Spring Boot and MySQL. The part I focus on is financial correctness: ownership checks, transactional wallet and holding changes, shared pessimistic locks, and evidence-aware reporting. It simulates transactions rather than submitting real broker orders, and public deployment remains gated.

## Two-minute version
Start with the problem: investors need a practice environment to understand orders and portfolio performance without risking real money. Explain the frontend routes and authenticated API. Draw the architecture from [chapter 02](02-SYSTEM-ARCHITECTURE.md). Walk through the equity buy in [chapter 04](04-BACKEND-DEEP-DIVE.md), explaining why the price is checked on the backend and why the user row is locked. Demonstrate the ₹1,000 double-spending scenario. Explain P&L availability when history is inconsistent. Mention broader financial product paths without claiming all are enabled. Finish with what remains: consolidated evidence, authorized data and deployment gates.

## Resume draft (verify before use)
- Developed an AI-assisted educational investing simulator with Java 21, Spring Boot, React and MySQL, implementing authenticated paper-trading workflows and transactional financial accounting.
- Designed around owner-scoped access, pessimistic database locking and shared settlement operations; studied and validated tradeoffs through recorded regression evidence.

Do not claim personally authored every implementation, live execution, benchmark throughput or production adoption.

## Revision
Problem -> architecture -> hardest invariant -> evidence -> limitations -> next work.
