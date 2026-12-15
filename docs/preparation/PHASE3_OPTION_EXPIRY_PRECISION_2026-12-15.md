# Option expiry precision and reverse cash evidence — 15 December 2026

Bounded implementation, not financial exhaustion. Parent 2dec922ed319b36b91d4997b05efa423438208b3.

New option expiry writes persist the exact expiry-date educational underlying close (decimal text) and original cost basis on the owned settlement order. Aggregate intrinsic payout rounds once after multiplying units, separately from displayed unit price; the cash/realized amount is not reconstructed from rounded unit price. Invalid or unrepresentable inputs fail transactionally. Nullable migration 20261215_option_expiry_basis.sql, local schema compatibility, managed readiness check and both fresh schema baselines updated. No backfill or provider/authority activation.

Saved cash now checks exact basis, cash amount, realized amount, owned journal and obligation, action, restricted policy, NSE/FNO and expiry trade date. Zero exact cash requires no named cash entry. Legacy rows without basis use mathematically compatible HALF_UP rounding intervals; this is not exact provenance. A zero displayed price without cash could be historical zero or missing sub-paise aggregate, and cannot be resolved without original precision. Strictly pre-opening legacy rows without cash evidence remain outside reconciliation. Missing both nullable basis fields cannot be distinguished from a historical row solely by those fields; no full-history certification.

Actual local JDK 21 run of OptionExpiryCash.java (SHA-256 48bf205fce33d28e984f2579018e41e08d131144120d91b8765dbd4010f051e6): 1,026,005 arithmetic/legacy interval/input assertions passed. This is standalone arithmetic, NOT application or migration validation. Two authored application regressions, NOT RUN. Managed MySQL migration and H2 schema validation pending Codex. No new owner action. 77 COMPLETE/23 PARTIAL/10 OPEN unchanged; Quant/AI HOLD, SEC-03 OPEN, C02 no replay, C03 offline, production NO-GO, INR0, Stage 5 separate.

Resume remaining cross-product receipt/fee/export reconciliation and final authority/exhaustion review.
