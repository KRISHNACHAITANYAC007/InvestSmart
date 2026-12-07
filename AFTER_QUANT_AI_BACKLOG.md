# Work moved after Quant and AI

Updated: 7 December 2026. User-approved priority change.

These features are unfinished and deferred, not cancelled or completed. They no longer block resuming scoped Quant/AI development. Preserve their existing code, default-off settings and verification evidence. On 7 December the owner explicitly reactivated reports, basket orders and price alerts alongside AMO, before Quant/AI. Their unfinished requirements and evidence now live in BEFORE_QUANT_AI_CHECKLIST.md. Market depth, other products and release-wide checks remain deferred. Assess final release scope before deployment. Feature-specific financial/data/security checks remain required before enabling each feature.

Reports here means complete period reports and report/export UI acceptance. The existing equity-only AI reader does not need whole-account reporting; future AI questions about fees, interest or complete account returns must wait for verified supporting readers and must otherwise say unavailable. Quant backtests need their own tested research ledger, costs, sessions and data provenance, not a completed AMO or derivatives product.

## Deferred work and preserved status

AMO, financial reports, basket orders and price alerts are active by explicit owner instruction; see [BEFORE_QUANT_AI_CHECKLIST.md](BEFORE_QUANT_AI_CHECKLIST.md). This is a priority change, not completion.

## **Order-book information (market depth)**

- [ ] Show buy/sell levels only when permitted data is available; mark missing or stale data clearly.

## **Futures practice**

- [ ] Finish paper contracts, required funds, daily gains/losses and expiry using authorized contract data.
- [ ] Verify accounting, risk limits, concurrent changes and recovery.

## **Secured option selling**

- [ ] Finish the supported paper positions backed by the required shares or cash.
- [ ] Prevent reserved collateral from being reused and check expiry/closure accounting.

## **Mutual funds and SIPs**

- [ ] Finish supported fund purchases using verified fund prices and trading/settlement rules.
- [ ] Make scheduled investments safe against retries, failures and duplicate purchases.

## **Additional eligible ETFs and bonds**

- [ ] Extend the existing product services where required eligibility, terms and price data are available.
- [ ] Verify product-specific accounting and show unavailable states when required evidence is missing.

## **Core completion checks**

- [ ] Complete each core item above, or record an explicitly agreed release deferral without calling it done.
- [ ] Run combined financial, ownership, security, data-quality and performance checks on the exact core candidate.
- [ ] Verify retained accounts, migrated/fresh schemas, restart, backup restoration and retries.
- [ ] Finish relevant rendered desktop/mobile, keyboard and accessibility checks.
- [ ] Reconcile this checklist with the V3 checklist, feature inventory, handoff and work queue.


Historical completion and exact tests: [PROJECT_HANDOFF.md](PROJECT_HANDOFF.md). Overall V3 scope: [V3_FEATURE_INVENTORY.md](V3_FEATURE_INVENTORY.md). Owner dependencies remain only in [DEPLOYMENT_CHECKLIST.md](DEPLOYMENT_CHECKLIST.md).
