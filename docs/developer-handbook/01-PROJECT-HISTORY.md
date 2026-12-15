# Project history and evidence

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Checkpoint — immutable commit identifying source.
2. Regression — a defect returning after a change.
3. Scope freeze — bounded work with unchanged safety gates.

| Checkpoint | Recorded milestone |
|---|---|
| `0f028e53e856a6b61f05893510e2ff46b380016c` | Financial comparison baseline in handoff |
| `630459f4e38b6201dd5e4a481b72292794c922e9` | Bounded independent financial audit handoff; 88 authored methods, not yet fully executed at that point |
| `fa8eecd50cd0bdf1f38f7ae7b230ae3e98ba8a66` | Recorded focused Spring/H2 execution: 436 tests; 83 of 88 tracked methods passed initially, five subsequently corrected and rerun |
| `ec862cfca3ddccd9773082a2dc13dc6b75680ba3` | Last targeted MySQL assignment rerun reported passed; consolidated 97-test result unknown in freeze directive |
| `7de6517ab9782617067cd93d054be37be5b31541` | Scope freeze checkpoint reviewed for this handbook |

This chronology is based on [PROJECT_HANDOFF.md](../../PROJECT_HANDOFF.md) and [docs/preparation/PREQUANT_SCOPE_FREEZE_2026-12-15.md](../../docs/preparation/PREQUANT_SCOPE_FREEZE_2026-12-15.md), not a complete audit of git history. Do not convert authored test count into passed tests. The root README includes older feature descriptions; use current code and dated evidence to resolve apparent conflicts.

Interview story: explain how independent evidence narrowed a defect, targeted reruns validated the correction, and remaining full-suite gates stayed open. Do not invent personal debugging actions.

## Revision tree
History -> baseline -> financial correction -> targeted tests -> scope freeze.
