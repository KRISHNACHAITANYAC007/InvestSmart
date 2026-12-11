# Phase 3G C02 independent acceptance checkpoint

## Replacement approval and NSE equity date check

**11 December 2026 follow-up.** The owner explicitly confirmed that the existing bounded paper-only fixture approval covers the independently verified replacement A and B. Scope remains one guarded synthetic catalog entry if needed, one INR 100.00 conditional BUY LIMIT reservation on A, and one tested cancellation with a fresh owned read. No previous account or database can be replaced, reset or removed.

**Calendar evidence.** The official November 4 NSE Clearing circular was recovered. Annexure A explicitly lists Monday, 14 December 2026 as a normal rolling T+1 trade date, settlement number 2026235, with settlement on Tuesday, 15 December. The NSE 2026 capital-market holiday notice and the checked January addendum contain no closure for that date. A focused search turned up no amendment affecting that date at this checkpoint. This identifies the next documented candidate. Confirm the session against current notices before submitting. [NSE Clearing December schedule CMPT77281](https://nsearchives.nseindia.com/content/circulars/CMPT77281.pdf#page=2), [NSE capital-market holiday circular CMTR71775](https://nsearchives.nseindia.com/content/circulars/CMTR71775.pdf), [NSE trading-holiday addendum CMTR72260](https://nsearchives.nseindia.com/content/circulars/CMTR72260.pdf).

**Runtime calendar.** A read-only MySQL query returned zero calendar versions, zero active calendars and zero active NSE/EQUITY rows covering 12–18 December. Catalog, holdings, conditional-order and settlement-journal row counts were still zero. Source inspection distinguished the reservation/cancellation of existing settled cash from fill and settlement processing. The bounded reserve and release paths do not look up an active settlement calendar. Keep fill/settlement paths outside this test. The absence of a runtime calendar remains a limitation for broader acceptance. Verify any applicable project review prerequisite before proceeding. No CSV, calendar import or activation was performed. See [calendar review](P02_CALENDAR_REVIEW.md).

**Execution.** Today's check was at 17:56 IST, after cutoff. No catalog write, reservation, cancellation or ledger mutation occurred. The owner will reopen Admin privately. Recheck A/B's live sessions and starter ledgers before the first write, and obtain recent guarded Admin authentication for the catalog only if required. C02.15–C02.18 remain pending execution and C02.20's final audit awaits that evidence. The original read-only and owner evidence below retain their original scope.

11 December 2026, approximately 17:45–17:54 IST. Branch `work/v3-progress-20261127`. **C02 PARTIAL.** The isolated runtime, both replacement ordinary Chrome sessions and their clean starting ledgers passed independent read-only verification. The Admin session issuance was independently corroborated in MySQL. The owner's six live Admin accessibility passes retain their attested status.

## Source and runtime

- Starting live and scratch-clone HEAD `9a4ab665d73e393be147ac46fc8bd60fca8dd5ad`, confirmed by GitHub compare and `git ls-remote`. It is four Markdown-only commits ahead of tested source `172a516a033deeed695e5f33609434523934ed12`. The existing IDE checkout at `623e09227f3b48de9544c2aa373f020ad75c77c6` and its pre-existing untracked `node_modules/` were left in place. The publication commit records the final GitHub HEAD.
- Live Java and Vite Preview bound only to IPv4 loopback at 8080 and 5173, respectively. The designated MySQL and Mailpit bindings were loopback 13308, 1026 and 8026. The Java listener owned ten established connections to the designated MySQL endpoint. At inspection, Java and Vite had zero observed established non-loopback connections. Status probes returned frontend 200, backend health 200, signed-out `/users/me` 401 and Mailpit 200. The backend ran under the preserved launcher.
- The archived backend JAR SHA-256 matched `3626D4453688EBC902912E51401CD5EAFF289410C6DD1039CC411E8608193C18`. The served frontend HTML matched the recorded `67291B89EFE889C218BCA363D636B016E9AC4C737C6E14F61CB2D4660C6286F9`, and all three referenced frontend assets matched the archived build. All 26 intended off flags were present and false in Java. The conditional order worker is covered by `investsmart.options.scheduler.enabled=false`. The provider token was blank, the provider and Java proxy settings pointed to loopback sinks, SMTP used the designated Mailpit and schema startup used validation with SQL initialization disabled.

## Protected sessions and starter ledgers

| Session | Independent evidence | Result |
|---|---|---|
| Replacement A | Chrome Account & security matched fixture A. Its wallet displayed INR 100,000.00 available and INR 0.00 reserved. Its Orders view showed no executions or conditional equity orders. MySQL confirmed one factor-complete session record for an active verified ordinary user. | PASS |
| Replacement B | Account & security matched fixture B from a separate Chrome window while A remained authenticated. Its portfolio displayed INR 100,000.00 and Orders showed no executions or conditional equity orders. MySQL confirmed an independent factor-complete session record for an active verified ordinary user. | PASS |
| Designated Admin | The designated database held one unrevoked factor-complete Admin session record with activity during the sitting. The session passed its normal 15-minute expiry by the final probe. The protected Admin route and AX/focus behavior were unavailable in the inspected Chrome sessions. | Session issuance corroborated. Live AX pending. |

Both A and B had INR 100,000.00 starting virtual cash, INR 0.00 conditional reserve, and zero holdings, conditional orders, executions, settlement journal entries, settlement accounts, allocations and obligations in an account-specific read-only snapshot. A separate post-browser snapshot confirmed the same amounts and zero rows. The isolated schema also had zero catalog entries and zero pending conditional orders. MySQL session timestamps were interpreted in the Windows JVM's India Standard Time convention for the expiry check. The initial UTC-only comparison overestimated the remaining lifetime. The owner-reported six Admin checks and the seven earlier synthetic Chromium results are preserved. [Owner acceptance evidence](./PHASE3_C02_OWNER_ACCEPTANCE_RESULTS.md) · [Prior residual execution](PHASE3_C02_RESIDUAL_EXECUTION_RESULTS.md)

The earlier write approval describes the already designated A/B fixtures. The latest canonical checkpoint requires explicit coverage for their replacements. This sitting established the replacement pair's identity, synthetic status, roles, separation and ledger eligibility. The pending scope confirmation and private Admin access are recorded in the [canonical deployment checklist](../../DEPLOYMENT_CHECKLIST.md#c02-residual-single-d5-owner-session).

## Residual checklist

| ID | Outcome | Evidence or blocker |
|---|---|---|
| C02.14 | Read-only prep complete. Live setup deferred. | The catalog is empty. The previously prepared synthetic equity has a matching key and stock identity under the source validation rule. The catalog identity mutex exists and the proposed identity had zero conflicting pending or executed ETF/bond rows. Guarded `POST /stocks` uses Admin access, recent password and authenticator verification, the normal identity guard and no provider call. Zero setup writes. |
| C02.15 | BLOCKED | At 17:50:58 IST on Friday, 11 December, the service's 15:30 IST cutoff for the day order had passed. The isolated database had zero active reviewed settlement calendars. Obtain evidence of an eligible trading day for the next attempt. Zero reservations or request submissions. |
| C02.16 | Starter checks passed. Differentiated isolation BLOCKED. | Separate browser contexts and owned empty order lists were observed. The planned A-only reservation is needed to substantiate differing owned records, cash and journal visibility. |
| C02.17 | BLOCKED | The approved pending A order does not exist. Zero cancellation requests, response interception or recovery attempts. |
| C02.18 | Baseline reconciliation passed. Post-mutation reconciliation BLOCKED. | Both ledgers stayed at INR 100,000.00 available, INR 0.00 reserved and zero journal events or fills. There is no reservation or release to reconcile. |
| C02.19 | Scoped checkpoint published | This documentation-only commit records actual evidence and outstanding acceptance. C02.20, GPT's independent final audit, remains pending. |

## Bounded runbook for GPT audit

1. Review the exact source and publication diff. Retain the owner attestation and prior synthetic runs as separate evidence.
2. Once the [canonical gates](../../DEPLOYMENT_CHECKLIST.md#c02-residual-single-d5-owner-session) are satisfied, recheck the runtime, authenticated context, ledger, catalog and actual time on an eligible trading day before 15:30 IST. Use the guarded one-entry catalog path only if the fixture is still needed.
3. Submit one synthetic conditional BUY LIMIT for one unit at INR 100.00 on A through the normal local path. A should show INR 99,900.00 available, INR 100.00 reserved, one owned pending order and one matching reserve event. B should remain at INR 100,000.00 available and INR 0.00 reserved with its order and journal still empty.
4. Delay the response to one normal A cancellation, navigate away and recover via a fresh owned GET. Expect CANCELLED, A restored to INR 100,000.00 available and INR 0.00 reserved, one matching INR 100.00 release, zero fills or duplicate postings and B's baseline intact. Preserve resulting ledger and fixture evidence.

Verification used GitHub comparison, `git ls-remote`, `git diff`, `docker ps`, Windows listener and process inspection, artifact SHA-256 checks and served-asset parity, status-only HTTP, Chrome signed-in read views, and MySQL `START TRANSACTION READ ONLY` with `ROLLBACK`. No app regression suite reruns or new implementation changes. Zero catalog, order, cash or administrative mutations by Codex. Existing accounts, databases, volumes and prior acceptance evidence were preserved. Published evidence omits account identifiers, session material and credentials.

**77 complete / 23 partial / 10 open. SEC-03 OPEN. Production NO-GO. INR 0. Quant/AI HOLD.**
