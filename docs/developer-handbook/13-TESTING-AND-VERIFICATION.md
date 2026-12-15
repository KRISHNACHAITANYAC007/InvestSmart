# Testing: read evidence without overstating it

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Unit test — isolated behavior.
2. Integration test — interactions between real components.
3. Regression — safeguard for an observed defect.
4. Acceptance — evidence that a scoped requirement was met.

| Evidence recorded by freeze directive | Scope |
|---|---|
| 1119 passed / 125 skipped | Earlier backend run, not necessarily exact current source |
| 13/13 | Supplemental scope |
| 76 tables / 31 migrations | Earlier schema lifecycle evidence; not inventory of every SQL file |
| 187 frontend and 65 Chromium | Earlier scoped evidence |
| 24/24 Stage 5 | Owner-confirmed desktop scope |
| 10 original MySQL nonpasses corrected; last assignment 1/1 | Targeted reruns; full 97-test result unknown |

Source: [docs/preparation/PREQUANT_SCOPE_FREEZE_2026-12-15.md](../../docs/preparation/PREQUANT_SCOPE_FREEZE_2026-12-15.md). No application tests run for this handbook change. H2 can catch many service errors but cannot prove MySQL-specific lock/dialect behavior. SQLite standalone copied predicates do not certify Spring transaction behavior.

Testing exercise: seed virtual ₹1,000, launch two independent requests each spending ₹800, assert at most one succeeds and inspect journal, holding and balance. This is an exercise, not a claim about a specific test method. Next review actual test inventory and exact assertions.

## Revision tree
Tests -> unit -> H2 -> MySQL -> browser -> acceptance -> gates.


### 15 December 2026 — private-market isolation increment (unverified)
The explicit private-market profile and PrivateMarketAccess filter add a local, single-owner boundary after ordinary JWT authentication; separate loopback MySQL and local mail capture are required. Six targeted guard tests authored, not run. Seven read-only provider GET probes prepared, no requests made. Existing financial test scope unchanged; depth source absent and live derivative display unverified. See [private activation evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). Source basis: 644af248 plus this implementation increment; no live/production certification.


### 15 December 2026 — read-only provider entitlement evidence
Owner-local seven GET probes returned HTTP 200 and success/data-present true on 1a45e5b; evidence is response availability only, not raw data validity or protected app acceptance. Guard tests and actual runtime remain pending. See [sanitized evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). No source change or acceptance promotion.


### 15 December 2026 — targeted security evidence
Owner-local Maven screenshot: 48/48 passed, zero failures/errors/skips, exit 0; SecurityIntegrationTests 40/40. Prescribed source 1a45e5b, HEAD and remaining per-class XML confirmation pending. Actual private runtime and live integration not yet accepted. See [scoped evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). No application change or frozen criterion promotion.


### 15 December 2026 — live H2 harness correction
The first selected live test context failed on MySQL inline INDEX in SecuritySchema because H2 was not in MySQL mode. LiveMarketDataTests now uses MODE=MySQL and DB_CLOSE_ON_EXIT=FALSE, matching the existing isolated test configuration. No main source/schema changes or assertion weakening. Corrective six-method run pending; see [evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md).
