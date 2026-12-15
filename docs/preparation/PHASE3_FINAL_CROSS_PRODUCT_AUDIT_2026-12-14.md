# Cross-product financial closure — bounded checkpoint, 14 December 2026

**15 December 2026 — financing repayment and owner isolation (NOT exhausted).** Source `a3960d9d5002f876e11d0f5b275613e8b8db52d0`: owner-scoped accrual, shared lock before accrual writes, principal/interest history guards, and durable repayment-to-fill linkage for manual/automatic closure. SQLite synthetic checks 3915/3915 PASS, not H2/MySQL/Spring. Three added application regressions NOT RUN; baseline recount 45 changed main Java, two SQL files, 79 new tests across 22 classes (23 changed test classes). [Evidence](PHASE3_FINANCING_REPAYMENT_AUDIT_2026-12-15.md). Resume reverse expected-event completeness (MIS/option sale), expiry rounding provenance, receipt/export reconciliation and final authority/frozen review. Legacy UUID-only finance links not guessed. 110 unique IDs, 77 COMPLETE/23 PARTIAL/10 OPEN unchanged; INR0, SEC-03 OPEN, C02 no replay, C03 offline, Stage 5 separate, production NO-GO, Quant/AI HOLD.


**15 December 2026 — bounded named cash amount audit (NOT exhausted).** Source `a10604f97e4aad43c8e77d67c3a555bca9f73342`: exact named option sale and MIS close amount/action guard published; SQLite synthetic copied-query 8,102/8,102 PASS, not actual H2/MySQL/Spring. Two additional FundExecutionsTests regressions authored, NOT RUN (76 expected baseline additions across 22 classes; full recount pending), 45 changed main Java and two main SQL files retained. [Evidence and next action](PHASE3_NAMED_CASH_AMOUNT_AUDIT_2026-12-15.md). Resume at named financing amounts, reverse expected-event completeness, expiry rounding provenance and receipt/export reconciliation. No new authority rule or owner action identified in this unit. Recorded frozen acceptance remains 77 COMPLETE/23 PARTIAL/10 OPEN; INR0, C02 no replay, C03 offline, SEC-03 OPEN, Stage 5 separate, production NO-GO, Quant/AI HOLD.


**14 December 2026 — named cash receipts and historical payment completion increment (NOT a final exhaustion declaration).** Source `444044af2f6afa288258cbcd4125341e3c74470a`: 45 changed main Java files, 2 main SQL files, 74 added application @Test methods in 22 classes (23 changed test classes including existing fixture update); no actual application pass verified. Preserved concurrent checkpoint 1cb2441 and all Stage 5 changes. d6cc909 named financing/MIS/futures/secured-option payment historical identity; 444044a legacy option sale/expiry, MIS return/profit/loss/fee and finance repayment/loss owner linkage. Exact normalized closed-reference SQL 491/491 and product cash identity 204/204 SQLite PASS, plus exact JDK rerun 111,132/111,132 prefix, 87,990/87,990 aggregate, secured orphan SQL 290/290. No H2/MySQL/Spring acceptance. [Updated cross-product evidence](PHASE3_FINAL_CROSS_PRODUCT_AUDIT_2026-12-14.md). 110 unique IDs, 77 COMPLETE/23 PARTIAL/10 OPEN. Generic immediate equity PAYMENT UUID lacks durable order linkage; do not infer from amount or timestamps. Remaining receipt/export and cash-event amount/linkage review not certified exhaustive. INR0, SEC-03 OPEN, C02 no replay, C03 offline, Stage 5 separate, production NO-GO, Quant/AI HOLD.


Independent work NOT certified exhausted. Previous directly linked closed-product and historical funding gaps addressed. Source d6cc909769f4fcda5cd3f834012592861f6053e8, baseline 0f028e53e856a6b61f05893510e2ff46b380016c: 44 changed main Java files, 2 main SQL files, 73 added @Test methods across 22 classes; no new application pass verified. Source changes are not runtime acceptance.

## Implementation
- 543f5e2 secured option orphan opening/collateral/terminal/premium/assignment evidence; combined and portfolio views withhold affected evidence.
- b5f3c7c chronological allocation and original reusable-credit prefix guards; same timestamp bucket is unordered; impossible earlier balances rejected.
- b22240c reservation/paid-spend evidence requires complete owned history even after closure; funding journal without owned slice rejected; valid unfunded zero reference still allowed.
- b49dded/e7bebae closed direct product and fund/listed purchase identities checked in saved cash projection; unknown historical allocation kind rejected; regression fixtures remove only deliberately fabricated fully refunded histories.
- Concurrent d6cc909 adds named financing, MIS, futures and secured derivative payment identities; retained and counted, not independently application-tested. Generic legacy payment references cannot be assumed to identify an order.

## Actual checks
- Exact JDK 21.0.12.1 prefix helper/harness: 111,132/111,132 PASS; prior aggregate 87,990/87,990 rerun PASS (not new). Git blobs fc40674eb522e82df29ce1e24325a4024f3914a1, 71e53315bf53ef760b8425588a986712074a9617, b3805e01cf6640521643fe56e0f899cfda6aaf19.
- Exact secured orphan SQL from 543f5e2 source blob 819e3c9aec79cb92348b3be16978439815478783: SQLite 290/290 PASS, CONCAT UDF, harness SHA256 5d1639b8879ea694ed129be45ecd8e0906cd8391360efd1203d7f2dca6764f1a.
- Copied closed-ref and missing-slice SQL predicates from e7bebae: SQLite 504/504 PASS, synthetic tables, CONCAT UDF, harness SHA256 74e60464b89d0a14732a8cd99c4599421b8e6167b41958df6a3a1c9fe72e07ff. 794 new SQLite assertions in this checkpoint; these do not cover concurrent additional named namespaces or actual H2/MySQL/JDBC. Java prefix harness committed; SQLite harnesses local only. Maven/MySQL/Docker unavailable; no application compilation or pass claimed. Existing source and runtime evidence preserved.

## v1.6 — bounded official authority review, 14 December 2026
- IPO-06: SEBI [ICDR FAQ, updated 15 May 2025](https://www.sebi.gov.in/sebi_data/faqfiles/may-2025/1747290561386.pdf), printed pp42–43, visually inspected, ASBA Q3–7. Funds blocked, debit on allotment and unblock otherwise; individual UPI mechanism limit INR 500,000, retail category INR 200,000; above INR 200,000 through INR 500,000 individual falls in NII category. FAQ guidance, not substituted for governing ICDR, issue documents or actual mandate evidence. No live IPO integration or universal allocation.
- EQ-01: [NSE equity market trading system](https://www.nseindia.com/static/products-services/equity-market-trading-system), updated 28 February 2024. Price/time priority, stop sell triggers at/below threshold, buy at/above; activation distinct from fill, DAY expires at session end, IOC cancels unfilled remainder. Historical page marks GTC/GTD and AON/MF unavailable. Simulated broker GTT is not exchange GTC; no actual eligibility, tick units or fill inferred.
- EQ-04: [SEBI/HO/MRD/MRD-PoD-3/P/CIR/2024/1](https://www.sebi.gov.in/sebi_data/attachdocs/jan-2024/1704466451731.pdf), 5 January 2024, pp1–2 visually inspected. Eligible retail/institutional short selling, delivery obligations/no naked shorts, institutional intraday square-off prohibited, eligible F&O securities subject to review, investor-class disclosure distinction. No broker margin or square-off window inferred.
- CAL-05: [NCL MFSS](https://www.nseclearing.in/clearing-settlement/mutual-funds), updated 10 March 2026. Direct investor settlement since 1 July 2022; AMC defines schedule, NCL facilitates. Platform HLIQUID subscription 09:00–13:00; ordinary 09:00–14:30, funds T and units T+1; ordinary redemption 09:00–15:00, units cutoff 16:30 T, funds T+1–T+8 on platform table; overnight redemption 09:00–19:00, units cutoff 19:15, funds T+1. Operational schedule is not universal scheme NAV cutoff or statutory payment deadline. Scheme/realized funds/holidays/AMC posting evidence mandatory.
- CAL-04: [NCL debt settlement cycle](https://www.nseclearing.in/clearing-settlement/debt-segment/order-matching-platform---settlement-cycle), updated 16 November 2021, states retail debt platform T+2. Historical scoped evidence; reconcile newer T+1 DvP III and exact venue/segment before activation. Official DS77280/MFSS77278 retrieval failed; complete 2027 venue/segment schedules not located in bounded official search, no nonpublication assertion. [NCL holidays](https://www.nseclearing.in/resources/holidays). No invented dates, fees, NAV, delivery or allocation. Prior gates retained.

## Frozen requirements: all 33 non-complete rows
| Requirement | State | Primary remaining category |
|---|---|---|
| CORE-FROZEN-014 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-015 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-016 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-017 | PARTIAL | Integrated application acceptance; trusted prerequisites retained |
| CORE-FROZEN-018 | PARTIAL | Existing owner/device evidence dependency; no new action identified |
| CORE-FROZEN-020 | OPEN | Integrated application acceptance; trusted prerequisites retained |
| CORE-FROZEN-030 | PARTIAL | Existing owner/device evidence dependency; no new action identified |
| CORE-FROZEN-042 | OPEN | Integrated application acceptance; trusted prerequisites retained |
| CORE-FROZEN-052 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-054 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-055 | PARTIAL | Existing owner/device evidence dependency; no new action identified |
| CORE-FROZEN-057 | OPEN | Integrated application acceptance; trusted prerequisites retained |
| CORE-FROZEN-061 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-063 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-064 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-065 | OPEN | Integrated application acceptance; trusted prerequisites retained |
| CORE-FROZEN-069 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-075 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-076 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-077 | OPEN | Integrated application acceptance; trusted prerequisites retained |
| CORE-FROZEN-085 | OPEN | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-087 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-092 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-093 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-094 | OPEN | Integrated application acceptance; trusted prerequisites retained |
| CORE-FROZEN-100 | PARTIAL | External authority/authorized evidence plus exact candidate verification |
| CORE-FROZEN-101 | OPEN | Integrated application acceptance; trusted prerequisites retained |
| CORE-FROZEN-102 | PARTIAL | Integrated application acceptance; trusted prerequisites retained |
| CORE-FROZEN-104 | PARTIAL | Integrated application acceptance; trusted prerequisites retained |
| CORE-FROZEN-105 | OPEN | Integrated application acceptance; trusted prerequisites retained |
| CORE-FROZEN-108 | PARTIAL | Existing owner/device evidence dependency; no new action identified |
| CORE-FROZEN-109 | PARTIAL | Integrated application acceptance; trusted prerequisites retained |
| CORE-FROZEN-110 | OPEN | Integrated application acceptance; trusted prerequisites retained |

110 unique IDs, 77 COMPLETE, 23 PARTIAL, 10 OPEN unchanged. Categories based on existing matrix, not new owner obligations. Latest source regressions are implementation authored, application execution pending.

## Regression inventory relative to 0f028e53e856a6b61f05893510e2ff46b380016c
- FundExecutionsTests.java (7): savedPurchaseRequiresExactClosedSettledAllocation, orphanFundAllocationBlocksDifferentSchemeButNotOtherOwner, savedCashRejectsChargeReservationWithWrongFundingPolicy, sipSavedProgressRejectsDivergentNextDueAndAmount, savedCashRejectsUnrecognizedAndSynchronousOrphanReservations, savedCashWithholdsOrphanOwnedOrderReservationsAcrossKinds, closedNamedPaymentWithoutProductCannotCertifySavedCash.
- IpoAccountingTests.java (6): staleAndOutOfOrderObservationsCannotReplaceSavedMetadataOrSpend, invalidInitialReceiptCannotReserveOrCreateApplication, invalidObservationCannotAdvanceSavedFutureAllotment, olderListingCannotCreateHoldingsOrOrder, corruptIpoReservationCannotCancelReplayOrSettle, corruptedAllottedCostCannotCreateUnpaidHoldings.
- IpoSettlementJobTests.java (2): staleOrOlderListingDoesNotImportCatalogOrPromote, conflictingListingIdentityCannotImportCatalogOrPromote.
- ListedExecutionsTests.java (1): savedCouponRejectsCrossBondRedemptionPaymentIdentityConflict.
- OptionTradingTests.java (3): changedOptionLotsCannotReplayPriorReservation, inconsistentOptionReservationCannotCancelOrFill, optionDisposalRoundsProportionalCostExactlyOnce.
- ConditionalOrdersTests.java (3): changedConditionalRequestCannotReplayAnotherEconomicOrder, inconsistentConditionalReservationCannotCancelOrFill, savedCashWithholdsOrderLedgerMismatchAndRecoversWithoutWrites.
- OrderServiceCapacityTests.java (1): sellCapacityRejectsOverflowAndInvalidReservations.
- OrderServiceListingTests.java (3): aggregateHoldingOverflowRejectsBuyBeforeLedgerPayment, combinedSellReservationsCannotWrapAndPermitDisposal, fractionalPaisePriceCannotProduceRoundedEquityReceipt.
- PortfolioAnalyticsCalculatorTests.java (3): duplicateCompletedIdentityCannotCertifyMatchingQuantity, unidentifiedCompletedOrderCannotCertifyPerformance, proportionalCostBasisPreservesHalfPaiseBeforeDisplayRounding.
- CombinedTradeServiceTests.java (1): orphanSecuredPremiumWithholdsOwnedOptionSummaryWithoutInventingPosition.
- IntradayEvidenceReconcilerTests.java (1): strictTimestampConflictAndPartialChronologyAreNotCertified.
- IntradayEvidenceServiceTests.java (1): savedCloseBeforeOpeningCannotCertifyMatchedTotals.
- SettlementFundsTests.java (17): corruptedPendingCreditCannotCreateCashAtSettlement, invalidRestrictedCreditCannotSettleAsPartialCash, corruptedPendingRefundCannotExceedSourceAmountOrConsumeReservation, refundCannotCreditCashFromRestrictedSettledSource, withinRangeCorruptCreditCannotFundOrSettle, missingCreditOriginCannotSettleOrReplay, missingAllocationSliceCannotSpendReleaseOrReplay, sourceCannotTemporarilyOverallocateEvenWhenFinalPendingTotalMatches, allocationCannotSpendBeforeLaterReserveEvenWhenFinalTotalMatches, wrongFundingJournalFingerprintBlocksResolutionAndReplay, settledOnlyFundingFingerprintCannotAuthorizePendingCreditSlices, reserveJournalMayPrecedeNewAllocationCreationAcrossTimestampBoundary, missingSiblingFundingSliceCannotResolveRemainingAllocation, settledSourceCannotRefundAgainstInflatedButSelfConsistentAllocation, matchingReservationAmountCannotHideMissingFundingHistory, paidSpendCannotAuthorizeDeliveryFromCorruptedCreditSource, zeroReservationCannotHideDeletedClosedFundingHistory.
- TicketFeeServiceTests.java (1): matchingFeeSumCannotCertifyNoncontiguousLegs.
- TicketFeeSliceReconcilerTests.java (1): matchingFeeAndUnitsCannotCertifyMissingLegOrdinal.
- AfterMarketExecutionTests.java (2): mismatchedOwnedReservationCannotFillEvenWithFreshQuote, savedTerminalReplayRejectsCorruptedFillWithoutRepeatingMoney.
- AfterMarketOrdersTests.java (1): reducedSavedReservationCannotStrandCashOnCancelExpiryOrReplay.
- BasketOrdersTests.java (1): savedBasketRejectsWrongTicketSideAndResidualReservation.
- CoveredCallPositionsTests.java (4): missingCoveredOpeningLeavesDetectableOwnedCollateralAndPremiumEvidence, savedBuybackRejectsInconsistentPriceAndJournalOnInspectAndReplay, savedExpiryRejectsCorruptReleaseOnInspectAndReplay, savedAssignmentRejectsCorruptEquityOrderOnInspectAndReplay.
- FuturesPositionsTests.java (5): futuresMarginRequiresExactSettledAllocationForMarkCloseAndReport, futuresReplayAndNextTransitionRejectCorruptedCashJournal, futuresSavedClosureRejectsCorruptedVariation, orphanFuturesOpeningAndJournalCannotCertifyEmptyCombinedTotals, orphanFuturesVariationEventCannotCertifyEmptyCombinedTotals.
- IntradayTradingTests.java (4): changedIntradayRequestCannotReplayOpeningAsAnotherTrade, futureMarkCannotCertifyAggregateValuation, inconsistentMisReservationCannotCancelOrFill, corruptedSavedIntradayEventCannotReplayCompletedTicket.
- PaperTradingTests.java (5): changedPaperRequestCannotReplayCompletedCashTrade, inconsistentPaperReservationCannotCancelOrFill, corruptedSavedIcebergFillCannotReplayOrExecuteNextLeg, originalGttValiditySurvivesActivationAndAmbiguousHistoryCannotReplay, replacedUnfilledTicketRetainsSourceFreeRecovery.
- PortfolioServiceTests.java: existing fixture adjustment; include in targeted execution.

Provisional focused command (use configured Maven runner and profiles): `mvn -Dtest=FundExecutionsTests,IpoAccountingTests,IpoSettlementJobTests,ListedExecutionsTests,OptionTradingTests,ConditionalOrdersTests,OrderServiceCapacityTests,OrderServiceListingTests,PortfolioAnalyticsCalculatorTests,PortfolioServiceTests,CombinedTradeServiceTests,IntradayEvidenceReconcilerTests,IntradayEvidenceServiceTests,SettlementFundsTests,TicketFeeServiceTests,TicketFeeSliceReconcilerTests,AfterMarketExecutionTests,AfterMarketOrdersTests,BasketOrdersTests,CoveredCallPositionsTests,FuturesPositionsTests,IntradayTradingTests,PaperTradingTests test`. Then full backend, actual MySQL, migration/restore, concurrency, query cost, frontend/browser and report/export verification. This is an inventory, not final Codex prompt.

## Remaining scope and gates
Independent cross-product receipt/export audit not certified exhaustive, especially direct-equity generic PAYMENT linkage and financing/MIS closing event references; verify existing durable identity before changing schema, do not invent historical joins. Additional work must be evidence-driven rather than speculative. Actual application compatibility and DB locking/query cost require runtime. External provider licensing/exact tick, reviewed trading and settlement schedules, instrument/issuer/scheme/fee/receipt evidence and trusted lifecycle acceptance remain gated. No new owner action identified. INR0, no real trades/deployment/unlicensed feed, no force push, no C02 replay, C03 offline, SEC-03 OPEN, Stage 5 separate, G04 partial/G07/C04 gated, production NO-GO, Quant/AI HOLD. Final consolidated Codex prompt withheld.


## Continuation — 444044a, exact-source verification and named cash identity

Source `444044af2f6afa288258cbcd4125341e3c74470a` (baseline 0f028e53e856a6b61f05893510e2ff46b380016c). Recount 45 changed main Java files, two main SQL files, **74** added application regressions in 22 classes; 23 changed test classes. Latest GitHub push workflow lookup returned zero runs. No application compilation or test execution verified.

- d6cc909769f4fcda5cd3f834012592861f6053e8: extend the existing closed historical reference check to eight named payment namespaces (FINANCE_OPEN, MIS_OPEN, FUTURES_OPEN, SECURED_PUT_OPEN, COVERED_CALL_OPEN, SECURED_CLOSE, SECURED_EXPIRY, SECURED_ASSIGN). Require retained owned product record; MIS must be a filled MIS ticket. Generic legacy PAYMENT stays opaque, not falsely linked. New FundExecutionsTests.closedNamedPaymentWithoutProductCannotCertifySavedCash.
- 444044af2f6afa288258cbcd4125341e3c74470a: new SavedProductCashIdentity rejects owned named pending/settled cash or charge entries with no matching filled legacy option sale/expiry or owned MIS CLOSE/financing REPAY event and position. Both original cash obligations and journal keys participate, so missing product cannot be hidden by valid final wallet/ledger conservation. New FundExecutionsTests.orphanIntradayReturnCannotCertifyCashEvenWhenWalletAndJournalAgree. No new financial calculation or cash mutation.
- Exact published historical reference predicate (normalized whitespace; source blob 60d79960ec6926336af424063e79d1e97bdb8285, FNV-1a 94c53715, 22 binds): SQLite 491/491 PASS; synthetic allocation-only, journal-only, both, missing/owned/foreign/wrong ID, status/side, literal underscore, unknown kind and opaque legacy namespace. Local harness SHA256 77349619fdc5333a868fb130ecbc054054ee1b266f48ff8bc49dc3060a139363.
- Exact published named cash identity predicate (normalized whitespace; source blob b0570aeaeb29cc9e67d5a417f61e3fd13c06cea6, FNV-1a 2af140e2, 6 binds): SQLite 204/204 PASS; missing/foreign/owned/wrong event, missing/foreign position, obligation-only and journal-only, unrelated names. Local harness SHA256 bcc5580c019052ef1d0374a7a8ef9e15b7519c1cc2324760a5e4a249cde570d9. CONCAT UDF used in both harnesses. No dialect/runtime equivalence claimed.
- Re-executed exact previously published Java helpers with matching Git blob hashes: 111,132 prefix checks and 87,990 aggregate checks PASS. Re-executed exact secured-option SQL 290/290 PASS. These are reruns, not additional independent unique cases. Do not aggregate overlapping 491/491 and older 504/504 SQL cases as distinct coverage.

FundExecutionsTests now has eight added methods: savedPurchaseRequiresExactClosedSettledAllocation, orphanFundAllocationBlocksDifferentSchemeButNotOtherOwner, savedCashRejectsChargeReservationWithWrongFundingPolicy, sipSavedProgressRejectsDivergentNextDueAndAmount, savedCashRejectsUnrecognizedAndSynchronousOrphanReservations, savedCashWithholdsOrphanOwnedOrderReservationsAcrossKinds, orphanIntradayReturnCannotCertifyCashEvenWhenWalletAndJournalAgree, closedNamedPaymentWithoutProductCannotCertifySavedCash. All other class inventories and provisional targeted command above remain valid; actual runtime results must be attached to exact integrated candidate.

Additional authority corroboration: [SEBI ASBA/UPI FAQ, April 2022, p1 Q3–6](https://www.sebi.gov.in/sebi_data/faqfiles/apr-2022/1649405387200.pdf), visually inspected: INR 500,000 individual intermediary UPI limit distinct from INR 200,000 retail category, block/debit/unblock flow. Later May 2025 FAQ review in previous increment retained. [NSE pre-open session](https://www.nseindia.com/static/products-services/equity-market-pre-open), retrieved official content: special SL/IOC/DQ orders disallowed in pre-open; market and limit eligibility changes across order-entry periods; separate auction equilibrium from normal market. Exact session version and instrument eligibility required; no current source activation. SEBI Jan 5 2024 short-selling pp1–2 and NSE Feb 28 2024 order conditions rechecked as corroboration, not new distinct authority increments. No universal real-trade policy inferred.

**Exhaustion decision: NOT certified.** Remaining known independent audit: amounts and full event linkage for financing/MIS closing receipts, legacy-option paid receipt and unit conservation, generic immediate equity UUID linkage (no durable existing order reference; evaluate prospective linkage without fabricating historical joins), product-specific export reconciliation. Review existing receipt readers rather than repeat these identity guards. Actual integration, MySQL locking/dialect and query performance require Codex runtime; no final handoff yet. Frozen 77/23/10 unchanged; external source and owner gates unchanged. No new owner action, INR0.
