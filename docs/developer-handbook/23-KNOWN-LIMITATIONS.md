# Known limitations and honest claims

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Scope gate — explicit condition before moving forward.
2. Unavailable value — missing/unreconciled evidence, not zero.

| Item | Recorded state |
|---|---|
| Production | NO-GO |
| SEC-03 | OPEN |
| Quant/AI | HOLD until P10 and explicit authorization |
| Frozen acceptance | 77 complete / 23 partial / 10 open |
| Consolidated 97 MySQL | Unknown in reviewed freeze directive |
| Market data | Private authorized use separate from public display licensing |
| Handbook | First batch only; no complete subsystem audit |

Do not treat file presence, old README statements, generated examples, or standalone tests as full current acceptance. [docs/preparation/PREQUANT_SCOPE_FREEZE_2026-12-15.md](../../docs/preparation/PREQUANT_SCOPE_FREEZE_2026-12-15.md) is the controlling bounded work directive at the reviewed source. Newer owner-approved changes may supersede it; verify HEAD.

## Revision
Limitations -> evidence -> authorization -> no overclaim.


### 15 December 2026 — private-market isolation increment (unverified)
The explicit private-market profile and PrivateMarketAccess filter add a local, single-owner boundary after ordinary JWT authentication; separate loopback MySQL and local mail capture are required. Six targeted guard tests authored, not run. Seven read-only provider GET probes prepared, no requests made. Existing financial test scope unchanged; depth source absent and live derivative display unverified. See [private activation evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). Source basis: 644af248 plus this implementation increment; no live/production certification.
