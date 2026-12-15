# Named product cash amount audit — 15 December 2026

Bounded implementation increment; NOT final exhaustion. Parent acf1ea4803257c347adca6fab86cc13486a11fa0; financial comparison baseline 0f028e53e856a6b61f05893510e2ff46b380016c. Existing 45 changed main Java and two SQL files retained (this changes an already modified Java file). Two additional application regression methods authored in FundExecutionsTests, NOT RUN. Previous register recorded 74 added tests across 22 classes; expected 76 after this increment, pending independent full baseline recount.

## Demonstrated defect and correction
Named option-sale and MIS cash references previously proved owned product existence only. A valid ledger fingerprint and matching wallet could coexist with inconsistent product amounts. SavedProductCashIdentity now retains amount and action in the union (contradictory journal and obligation amounts cannot deduplicate), compares option-sale proceeds with exact persisted fill price times units, and compares MIS profit, return, excess loss and fee with the stored close event and correct journal action. Ownership is retained. This is a read-only evidence guard, no cash repair or new market rule. Expiry payout is not recomputed from rounded saved unit price; financing amount/reverse missing-event and full receipt/export review remain independent work. Generic immediate equity UUID linkage still cannot be inferred.

## Verification
Independent SQLite copied query with synthetic tables, CONCAT UDF and integer-paise inputs: 8,102/8,102 assertions PASS, covering correct/wrong amounts, action mismatches, other owner isolation and obligation/journal divergence. Not H2, MySQL, JPA or actual application acceptance. Maven/Docker/MySQL executables unavailable. Added namedOptionSaleMustMatchOwnedExecutedAmount and namedIntradayCashMustMatchSavedCloseAmounts; run FundExecutionsTests with the existing targeted Maven suite. No application test pass asserted.

77 COMPLETE, 23 PARTIAL, 10 OPEN remain the recorded frozen acceptance status. No promotion. INR0, C02 no replay, C03 offline, SEC-03 OPEN, Stage 5 separate, production NO-GO, Quant/AI HOLD.

Resume at named financing repayment/loss amounts, reverse expected cash-event completeness with historical compatibility, legacy expiry rounding provenance, receipt/export reconciliation and full frozen requirement review. No final Codex handoff yet.
