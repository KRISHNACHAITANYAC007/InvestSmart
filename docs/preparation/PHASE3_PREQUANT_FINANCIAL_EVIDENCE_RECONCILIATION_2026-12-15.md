# Pre-Quant financial evidence reconciliation — 15 December 2026

## Disposition
Bounded synthetic financial regression and existing cross-product/report evidence reconciliation PASS. No new runtime execution or application changes in this reconciliation. No exhaustive audit restart. Tested source ec862cfca3ddccd9773082a2dc13dc6b75680ba3; compared to HEAD 2b063c259d23d7b3ed51e912958d24ffb5b17520: only documentation changes, including the developer handbook. Scope: owner-approved pre-Quant closure, not public deployment, live financial authority, complete financial history or final integrated Financial + Quant + AI acceptance.

## Exact-source evidence
| Batch | Discovered | Passed | Skipped | Failures/errors | Owner-recorded exit |
|---|---:|---:|---:|---:|---:|
| core-mysql | 97 | 97 | 0 | 0 | 0 |
| full | 1244 | 1119 | 125 | 0 | 0 |
| supplemental-legacy | 6 | 6 | 0 | 0 | 0 |
| supplemental-amo | 7 | 7 | 0 | 0 | 0 |
| Total executions | 1354 | 1229 | 125 | 0 | — |

Reconciled uploaded CSVs: 213 selected unique run/class XML manifest entries; 1354 testcase rows; 88/88 named added financial regression methods in 22 classes matched exact full-suite PASS; 110/110 gated V3 MySQL method identities matched exact separate-batch PASS. Remaining 15 skipped methods: 6 V2_TEST_DB_URL, 8 investsmart.live-check, 1 V2_LOAD_TEST. Not counted as exact-source passes. Original XML files stay on owner laptop; uploaded CSV hashes/coverage verified, raw XML hashes not independently recomputed. Carryover XML duplicates were excluded by exact Maven per-suite counts; no new rerun required on that basis.

Uploaded CSV SHA256:
- verified-testcases.csv: 932deb5a46d61c5b3b05998b9e74ccdb558e9a67f915a046635d9024b279cb9c
- verified-xml-manifest.csv: 50658e6bea5dd44eece5092e34af1457ab7fd5350ee06692f092b96e6f0b285c

## Cross-product and reporting evidence
Reviewed actual test implementations at ec862cf and matched owner-uploaded PASS identities.
- FundServiceMySqlTests (9/9): allApprovedProductsShareOneCashAccountAndRecover covers fund, SIP, listed/bond, basket, AMO, alerts, futures, secured puts/calls, shared reservations, concurrent submissions/cancellations, cross-owner denials, rejected request unchanged snapshots, restart, deletion rollback/restore and final saved financial report/portfolio checks. Explicit synthetic terminal balance 1066.00, reserved 1125.00, restricted 40.00; no complete-history or live-price claim. combinedPortfolioKeepsBothProductScopesAndCorruptionSeparate verifies fund/ETF separate exact amounts, foreign-owner isolation and fail-closed corruption without writes; concurrentFundAndEtfPurchasesCannotDoubleSpendSharedSettledCash and simultaneousSipAndEtfReservationConserveCashAndRecoverWithoutSources passed.
- SecuredOptionAssignmentServiceMySqlTests (15/15): assignmentRaceRollbackOtherCollateralAndRestore checks equity/option/cash projections, competing collateral, owner isolation and corrupted evidence; savedCashMixedSourcesRollbackRestartAndRestore checks funding rollback, restart, restore and tamper rejection. Query budget 28 SELECT-prefix / 29 including CTE on corrected fixture, bounded noise cases as recorded in prior test evidence.
- ListedServiceMySqlTests (24/24): lifecycle, coupon, redemption, reservation, identity, restart/restore and bounded report methods passed, including couponReportReusesVerifiedHistoryAcrossSameInstrumentCutoffs.
- ReportApiTests (16/16): combinedAndExportHideIdentitiesPreserveScopesAndNeverMutateFinancialRows asserts JSON/export exact equality, private-field exclusion, no-store and unchanged financial rows; auth/owner/quota/error tests passed. CombinedFinancialReportMapperTests (9/9) verifies amount/fee/scope projection and malformed/incomplete evidence handling.
- CombinedTradeServiceTests (14/14): combinedFinancialReadUsesOneSnapshotAndKeepsScopesSeparate verifies independent read-only REPEATABLE_READ snapshot and separate product/journal totals; complete-account-history explicitly false. SettlementFundsTests (42/42), FundExecutionsTests (29/29), ListedExecutionsTests (23/23), PortfolioAnalyticsCalculatorTests (11/11), ReportingIndexMySqlTests (3/3), ReportingQueryCostMySqlTests (2/2), SettlementJournalMySqlTests (1/1) provide supporting integrity, query and recovery results.

Earlier aa086d50 owner-local actual protected report/export A/B fixture and Stage 5 desktop acceptance remain scoped historical evidence (24/24 manual checks; two synthetic journal amounts 10.25/99.00, matching JSON export, isolation, logout revocation and unchanged selected rows). Comparison aa086d50..ec862cf shows only FundExecutions and BondCoupons changed in main Java, plus test/schema-harness/docs edits; no frontend change. Both main changes combine existing owner-scoped integrity predicates into bounded SQL reads; current actual fund/listed/combined/API tests pass. Reuse the earlier desktop and protected HTTP evidence within its original scope; do not imply full corrected-runtime browser acceptance. No additional demonstrated pre-Quant cross-product defect or essential missing synthetic scenario identified in this bounded review. Full trusted lifecycle/device/combined Financial+Quant+AI acceptance remains deferred.

## Schema, release and capacity
- Corrected schema evidence at 355b90bc: MySQL 8.4.13, six actual MySqlReleaseTests passed, 76 tables, fresh/runtime parity, dump/restore/restart, managed historical row retention, 31 migrations applied and 31 replay skipped. Source script explicitly selects MySqlReleaseTests with V2_TEST_DB_URL. Compare 355b90bc..ec862cf: only BondCoupons main Java, three test files and documentation; schema/migrations/harness unchanged. Reuse corrected schema/legacy acceptance at recorded scope; six release methods are earlier-candidate passes, not exact ec862cf passes. Final packaged runtime smoke/release evidence remains PRE-05/06 if applicable.
- Prior Linux synthetic capacity acceptance: run 48454508629, exact earlier head f5bfca214f676bad21d630334f7d1a20082a1f4e; 100 sessions, 72002 scheduled/HTTP 200, no unexpected errors, recorded p95 and monitoring accepted within that earlier synthetic scope. Retain historical evidence; no repeat capacity campaign under scope freeze; current exact-source capacity and intended-host acceptance remain later applicable requirements.
- Eight live checks remain gated for authorized private read-only data; do not blindly enable every gated method. Review actual endpoint entitlement and quota before any call; report unavailable capabilities truthfully.
- Original Stage 3 archive is candidate-specific. No final archive for corrected candidate certified yet. Existing operations/logging evidence is earlier scope. Final technical packaging and essential safety/isolation review pending.

## Stop and next action
PRE-01 bounded regression inventory and PRE-02 core/supplemental/schema scope reconciled; PRE-03 bounded synthetic cross-product and report reconciliation complete. No redundant test rerun or application changes authorized absent demonstrated invalidation. Proceed to private owner-only market data PRE-05 within existing limits, then final safety, release archive/manifest, PRE-07/08 reconciliation and P10 after exams. External authority, SEC-03 OPEN, C02 no replay, C03 offline, INR0, production NO-GO and Quant/AI HOLD unchanged. Frozen original matrix remains 77 complete/23 partial/10 open (110); no acceptance promotion. Full raw local evidence and exact packaged-runtime verification are distinct from this review.
