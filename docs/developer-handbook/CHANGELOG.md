# Handbook changelog

## 2026-12-15 — initial source-backed batch
- Source checkpoint: `7de6517ab9782617067cd93d054be37be5b31541`.
- Added overview, architecture, stack, history, backend buy, frontend routing, core database ERD, security, finance and financial subsystem map, first API reference, concurrency, market data, tests, deployment, interview bank (48), pitch, exercises, Quant boundary, limitations, 30-day plan and glossary.
- Review coverage remains partial; next steps in [coverage matrix](COVERAGE-MATRIX.md).
- No application code changes, test execution, acceptance promotion or Quant/AI activation.


### 15 December 2026 — private-market isolation increment (unverified)
The explicit private-market profile and PrivateMarketAccess filter add a local, single-owner boundary after ordinary JWT authentication; separate loopback MySQL and local mail capture are required. Six targeted guard tests authored, not run. Seven read-only provider GET probes prepared, no requests made. Existing financial test scope unchanged; depth source absent and live derivative display unverified. See [private activation evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). Source basis: 644af248 plus this implementation increment; no live/production certification.


### 15 December 2026 — read-only provider entitlement evidence
Owner-local seven GET probes returned HTTP 200 and success/data-present true on 1a45e5b; evidence is response availability only, not raw data validity or protected app acceptance. Guard tests and actual runtime remain pending. See [sanitized evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). No source change or acceptance promotion.


### 15 December 2026 — targeted security evidence
Owner-local Maven screenshot: 48/48 passed, zero failures/errors/skips, exit 0; SecurityIntegrationTests 40/40. Prescribed source 1a45e5b, HEAD and remaining per-class XML confirmation pending. Actual private runtime and live integration not yet accepted. See [scoped evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). No application change or frozen criterion promotion.


### 15 December 2026 — live H2 harness correction
The first selected live test context failed on MySQL inline INDEX in SecuritySchema because H2 was not in MySQL mode. LiveMarketDataTests now uses MODE=MySQL and DB_CLOSE_ON_EXIT=FALSE, matching the existing isolated test configuration. No main source/schema changes or assertion weakening. Corrective six-method run pending; see [evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md).


### 15 December 2026 — private market launch preparation
Owner-local six live integration methods passed on prescribed 760c929. Existing WebAuthn/mail canonicalization requires localhost; private profile/guard/fixture now use that exact origin, sockets remain IPv4 loopback. New startup helper and guard rerun pending. No live UI or acceptance promotion. See [evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md).


### 15 December 2026 — private launcher token persistence
Source `dc1bba472280da7fc733d732c90a68d9e152053e`. Added encrypted owner-local persistence and explicit rotation; no API, database schema, finance, frontend or production gate changes. Windows runtime and UI verification pending.
