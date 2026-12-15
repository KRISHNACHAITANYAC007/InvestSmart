# Exact financial regression inventory — 15 December 2026

Source checkpoint `630459f4e38b6201dd5e4a481b72292794c922e9`, comparison baseline `0f028e53e856a6b61f05893510e2ff46b380016c`. Verified method-name set difference in all 23 changed test classes: **88 new @Test methods across 22 classes**, zero baseline @Test methods removed in those changed classes; PortfolioServiceTests fixture modified but no new method. This is an authored-test count, not a test execution. Preserve and verify each method in Surefire XML; if a subsequent HEAD changes the inventory, reconcile the exact diff first.

## FundExecutionsTests (17)
- `savedPurchaseRequiresExactClosedSettledAllocation`
- `orphanFundAllocationBlocksDifferentSchemeButNotOtherOwner`
- `savedCashRejectsChargeReservationWithWrongFundingPolicy`
- `sipSavedProgressRejectsDivergentNextDueAndAmount`
- `savedCashRejectsUnrecognizedAndSynchronousOrphanReservations`
- `savedCashWithholdsOrphanOwnedOrderReservationsAcrossKinds`
- `orphanIntradayReturnCannotCertifyCashEvenWhenWalletAndJournalAgree`
- `closedNamedPaymentWithoutProductCannotCertifySavedCash`
- `namedOptionSaleMustMatchOwnedExecutedAmount`
- `namedIntradayCashMustMatchSavedCloseAmounts`
- `linkedFinanceRepaymentRejectsMissingOrContradictoryCashEvidence`
- `reverseOptionSaleRequiresJournalAndObligationAfterOpening`
- `reverseMisCloseRequiresEveryNonzeroCashEvent`
- `exactExpiryBasisRequiresItsCashEvenWhenRoundedUnitPayoutIsZero`
- `cashTicketFeeRequiresOwnedFillAndNamedChargeInBothDirections`
- `cashReceiptRejectsIncorrectLegDistributionAndImpossibleTerminalState`
- `orphanFillWithoutFeeCannotCertifySavedCash`

## IpoAccountingTests (6)
- `staleAndOutOfOrderObservationsCannotReplaceSavedMetadataOrSpend`
- `invalidInitialReceiptCannotReserveOrCreateApplication`
- `invalidObservationCannotAdvanceSavedFutureAllotment`
- `olderListingCannotCreateHoldingsOrOrder`
- `corruptIpoReservationCannotCancelReplayOrSettle`
- `corruptedAllottedCostCannotCreateUnpaidHoldings`

## IpoSettlementJobTests (2)
- `staleOrOlderListingDoesNotImportCatalogOrPromote`
- `conflictingListingIdentityCannotImportCatalogOrPromote`

## ListedExecutionsTests (1)
- `savedCouponRejectsCrossBondRedemptionPaymentIdentityConflict`

## OptionTradingTests (4)
- `changedOptionLotsCannotReplayPriorReservation`
- `inconsistentOptionReservationCannotCancelOrFill`
- `optionDisposalRoundsProportionalCostExactlyOnce`
- `fractionalPaiseExpiryPersistsExactCloseAndCostWithSingleCashRounding`

## ConditionalOrdersTests (3)
- `changedConditionalRequestCannotReplayAnotherEconomicOrder`
- `inconsistentConditionalReservationCannotCancelOrFill`
- `savedCashWithholdsOrderLedgerMismatchAndRecoversWithoutWrites`

## OrderServiceCapacityTests (1)
- `sellCapacityRejectsOverflowAndInvalidReservations`

## OrderServiceListingTests (3)
- `aggregateHoldingOverflowRejectsBuyBeforeLedgerPayment`
- `combinedSellReservationsCannotWrapAndPermitDisposal`
- `fractionalPaisePriceCannotProduceRoundedEquityReceipt`

## PortfolioAnalyticsCalculatorTests (3)
- `duplicateCompletedIdentityCannotCertifyMatchingQuantity`
- `unidentifiedCompletedOrderCannotCertifyPerformance`
- `proportionalCostBasisPreservesHalfPaiseBeforeDisplayRounding`

## CombinedTradeServiceTests (1)
- `orphanSecuredPremiumWithholdsOwnedOptionSummaryWithoutInventingPosition`

## IntradayEvidenceReconcilerTests (1)
- `strictTimestampConflictAndPartialChronologyAreNotCertified`

## IntradayEvidenceServiceTests (1)
- `savedCloseBeforeOpeningCannotCertifyMatchedTotals`

## SettlementFundsTests (17)
- `corruptedPendingCreditCannotCreateCashAtSettlement`
- `invalidRestrictedCreditCannotSettleAsPartialCash`
- `corruptedPendingRefundCannotExceedSourceAmountOrConsumeReservation`
- `refundCannotCreditCashFromRestrictedSettledSource`
- `withinRangeCorruptCreditCannotFundOrSettle`
- `missingCreditOriginCannotSettleOrReplay`
- `missingAllocationSliceCannotSpendReleaseOrReplay`
- `sourceCannotTemporarilyOverallocateEvenWhenFinalPendingTotalMatches`
- `allocationCannotSpendBeforeLaterReserveEvenWhenFinalTotalMatches`
- `wrongFundingJournalFingerprintBlocksResolutionAndReplay`
- `settledOnlyFundingFingerprintCannotAuthorizePendingCreditSlices`
- `reserveJournalMayPrecedeNewAllocationCreationAcrossTimestampBoundary`
- `missingSiblingFundingSliceCannotResolveRemainingAllocation`
- `settledSourceCannotRefundAgainstInflatedButSelfConsistentAllocation`
- `matchingReservationAmountCannotHideMissingFundingHistory`
- `paidSpendCannotAuthorizeDeliveryFromCorruptedCreditSource`
- `zeroReservationCannotHideDeletedClosedFundingHistory`

## TicketFeeServiceTests (1)
- `matchingFeeSumCannotCertifyNoncontiguousLegs`

## TicketFeeSliceReconcilerTests (1)
- `matchingFeeAndUnitsCannotCertifyMissingLegOrdinal`

## AfterMarketExecutionTests (3)
- `mismatchedOwnedReservationCannotFillEvenWithFreshQuote`
- `savedTerminalReplayRejectsCorruptedFillWithoutRepeatingMoney`
- `savedAmoFeeIsEmbeddedInExactSpendNotASeparateCharge`

## AfterMarketOrdersTests (1)
- `reducedSavedReservationCannotStrandCashOnCancelExpiryOrReplay`

## BasketOrdersTests (2)
- `savedBasketRejectsWrongTicketSideAndResidualReservation`
- `savedBasketFeeIsEmbeddedInExactSpendAndFrozenTerms`

## CoveredCallPositionsTests (4)
- `missingCoveredOpeningLeavesDetectableOwnedCollateralAndPremiumEvidence`
- `savedBuybackRejectsInconsistentPriceAndJournalOnInspectAndReplay`
- `savedExpiryRejectsCorruptReleaseOnInspectAndReplay`
- `savedAssignmentRejectsCorruptEquityOrderOnInspectAndReplay`

## FuturesPositionsTests (5)
- `futuresMarginRequiresExactSettledAllocationForMarkCloseAndReport`
- `futuresReplayAndNextTransitionRejectCorruptedCashJournal`
- `futuresSavedClosureRejectsCorruptedVariation`
- `orphanFuturesOpeningAndJournalCannotCertifyEmptyCombinedTotals`
- `orphanFuturesVariationEventCannotCertifyEmptyCombinedTotals`

## IntradayTradingTests (4)
- `changedIntradayRequestCannotReplayOpeningAsAnotherTrade`
- `futureMarkCannotCertifyAggregateValuation`
- `inconsistentMisReservationCannotCancelOrFill`
- `corruptedSavedIntradayEventCannotReplayCompletedTicket`

## PaperTradingTests (7)
- `changedPaperRequestCannotReplayCompletedCashTrade`
- `inconsistentPaperReservationCannotCancelOrFill`
- `corruptedSavedIcebergFillCannotReplayOrExecuteNextLeg`
- `originalGttValiditySurvivesActivationAndAmbiguousHistoryCannotReplay`
- `replacedUnfilledTicketRetainsSourceFreeRecovery`
- `financingAccrualIgnoresForeignEventsAndRejectsCorruptOwnedHistory`
- `financingRepaymentUsesExactAutomaticAndManualFillIdentity`

## Changed production Java (47)
- src/main/java/com/example/investsmart/investment/BondCoupons.java
- src/main/java/com/example/investsmart/investment/FundExecutions.java
- src/main/java/com/example/investsmart/investment/IpoApplicationTransactions.java
- src/main/java/com/example/investsmart/investment/IpoObservationOrder.java
- src/main/java/com/example/investsmart/investment/IpoSettlementJob.java
- src/main/java/com/example/investsmart/investment/SavedCashConservation.java
- src/main/java/com/example/investsmart/investment/SavedCashPortfolioEvidence.java
- src/main/java/com/example/investsmart/investment/SavedFuturesPortfolioEvidence.java
- src/main/java/com/example/investsmart/investment/SavedOrderReservationEvidence.java
- src/main/java/com/example/investsmart/investment/SavedPaperFeeCashEvidence.java
- src/main/java/com/example/investsmart/investment/SavedProductCashIdentity.java
- src/main/java/com/example/investsmart/investment/SavedSecuredOptionPortfolioEvidence.java
- src/main/java/com/example/investsmart/investment/SipProgressPolicy.java
- src/main/java/com/example/investsmart/investment/SipSchedules.java
- src/main/java/com/example/investsmart/options/OptionExpiryCash.java
- src/main/java/com/example/investsmart/options/OptionTrading.java
- src/main/java/com/example/investsmart/security/SecuritySchema.java
- src/main/java/com/example/investsmart/service/ConditionalOrders.java
- src/main/java/com/example/investsmart/service/OrderService.java
- src/main/java/com/example/investsmart/service/PortfolioAnalyticsCalculator.java
- src/main/java/com/example/investsmart/settlement/CombinedFinancialService.java
- src/main/java/com/example/investsmart/settlement/IntradayEvidenceReconciler.java
- src/main/java/com/example/investsmart/settlement/IntradayEvidenceRepository.java
- src/main/java/com/example/investsmart/settlement/ReservedUnitCapacity.java
- src/main/java/com/example/investsmart/settlement/SettlementAccounting.java
- src/main/java/com/example/investsmart/settlement/SettlementCreditEvidence.java
- src/main/java/com/example/investsmart/settlement/SettlementFundingHistory.java
- src/main/java/com/example/investsmart/settlement/SettlementFundingInvariant.java
- src/main/java/com/example/investsmart/settlement/SettlementFunds.java
- src/main/java/com/example/investsmart/settlement/TicketFeeService.java
- src/main/java/com/example/investsmart/settlement/TicketFeeSliceReconciler.java
- src/main/java/com/example/investsmart/trading/AfterMarketExecution.java
- src/main/java/com/example/investsmart/trading/AfterMarketOrders.java
- src/main/java/com/example/investsmart/trading/BasketOrders.java
- src/main/java/com/example/investsmart/trading/FuturesDecisionReconciliation.java
- src/main/java/com/example/investsmart/trading/FuturesEarlyClosure.java
- src/main/java/com/example/investsmart/trading/FuturesMarginAllocation.java
- src/main/java/com/example/investsmart/trading/FuturesMarking.java
- src/main/java/com/example/investsmart/trading/FuturesPositionReport.java
- src/main/java/com/example/investsmart/trading/IntradayTrading.java
- src/main/java/com/example/investsmart/trading/PaperTrading.java
- src/main/java/com/example/investsmart/trading/SavedPaperReceiptEvidence.java
- src/main/java/com/example/investsmart/trading/SecuredOptionAssignment.java
- src/main/java/com/example/investsmart/trading/SecuredOptionEarlyClosure.java
- src/main/java/com/example/investsmart/trading/SecuredOptionExpiry.java
- src/main/java/com/example/investsmart/trading/SecuredOptionOrphanEvidence.java
- src/main/java/com/example/investsmart/trading/SecuredOptionStatus.java

## SQL (4)
- deploy/mysql-init/002-security-schema.sql
- src/main/resources/db/migrations/20261214_paper_original_validity.sql
- src/main/resources/db/migrations/20261215_option_expiry_basis.sql
- src/main/resources/db/security-schema.sql

## Other non-document changes
- docs/preparation/financial-authority-v1-checks.mjs
- scripts/FinancialPolicyBoundaryChecks.java
- scripts/FundPolicyStandaloneChecks.java
- scripts/FuturesMarkStandaloneChecks.java
- scripts/IpoObservationOrderChecks.java
- scripts/ReservedUnitCapacityChecks.java
- scripts/SettlementCreditEvidenceChecks.java
- scripts/SettlementFundingInvariantChecks.java
- scripts/SettlementFundingPrefixChecks.java
- scripts/SipProgressStandaloneChecks.java
- scripts/financial-fee-bond-authority-checks.mjs
- scripts/verify-core-full-schema.py
