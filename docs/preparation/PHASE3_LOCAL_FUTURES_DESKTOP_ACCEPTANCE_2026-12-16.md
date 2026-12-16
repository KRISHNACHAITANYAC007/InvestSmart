# Owner-local futures — verified synthetic milestone and desktop acceptance

## Evidence recorded 16 December 2026

Tested application commit: `fd093ef8710f5fb69ef381a723f834d2a567b04a` on `work/v3-progress-20261127`. Owner-supplied Windows terminal transcript confirms the fast-forward and exact-HEAD guarded script. The previous dcab825 compilation failure was a Java local-variable name collision in AdminService; the tested correction only renamed the loop variable.

| Batch | Tests | Result | Finish IST |
| --- | ---: | --- | --- |
| LocalFuturesSimulationIntegrationTests (H2) | 10 | PASS | 21:08:23 |
| LocalFuturesSimulationControllerTests | 2 | PASS | 21:08:23 |
| Node depth, practice and recovery helpers | 9 | PASS | before MySQL schema |
| Vite production build (252 modules) | — | PASS | before MySQL schema |
| FuturesSchemaMySqlTests | 3 | PASS | 21:09:59 |
| LocalFuturesSimulationMySqlTests | 10 | PASS | 21:10:46 |
| FuturesServiceMySqlTests | 1 | PASS | 21:12:10 |

35/35 tests, zero failures/errors/skips; all four Maven invocations BUILD SUCCESS. 349 main and 205 test sources compiled. Docker 29.9.3; MySQL 8.4.13, database investsmart_journal_synthetic with separately allocated loopback ports, not owner DB. Schema upgrade and replay verified including new local futures limit migration. Core lifecycle includes restart, dump/restore, reporting, concurrency and reviewed transitions. Adapter includes independently closable lots, manual limit fill/cancel/expiry, owner isolation, replay, and admin rollback/deletion. Final script PASS recorded. Exact raw XML not independently ingested by GPT; script reported the fresh expected counts, and transcript is owner-provided. No generated passwords or tokens retained. Warnings: Vite 585.21 kB bundle, Mockito agent/deprecations, future Spring test configuration behavior; core connection invalidations appeared during deliberate container restart and the test passed. Earlier 951fe1e 52 Java/5 Node pass retained separately; do not add overlapping counts as unique tests. No rerun of these passing cases unless application source changes or new defect evidence warrants it.

## Desktop acceptance — next bounded work, not yet executed

Keep original IntelliJ project, MySQL accounts, credentials and normal npm run dev. No new database, broker order, scheduler override, synthetic calendar installation or balance alteration. Before ordinary startup with the new additive table, verify an existing usable owner DB backup or perform the established backup procedure; do not apply managed migration against owner DB or overwrite it. Do not activate public or private-market profile. Preserve existing profiles, append local-market-preview, retain existing locally configured token and owner email; never paste tokens or email in screenshots. Set LOCAL_FUTURES_SIMULATION_ENABLED=true only for this owner-local launch after synthetic verification; retain default simulation margin and fee policy. Restart ordinary backend and frontend as usual. Stop if the backend is not bound to 127.0.0.1, if profile is wrong, or if other configuration is unexpectedly changed.

### A — Read-only screen acceptance (can be attempted after hours)
1. Open normal local browser URL and sign in using existing verified configured owner. Markets > Futures. Search NIFTY, select a contract, refresh price, show 30-day daily chart; note exact contract and quote last-trade timestamp. Existing price/chart owner confirmation is retained, this is exact-candidate refresh.
2. Select D5 snapshot; record selected contract, response generated/received times, status and visible bid/ask rows only (no account, token or network headers). An unavailable/stale/empty response is a recorded limitation; never treat displayed levels as live exchange book or executable liquidity.
3. Change to a different contract (e.g. BANKNIFTY search/select); previous depth must disappear before fetching the new D5. Record both selected identities. Do not repeatedly poll or force freshness.
4. In Wallet-integrated futures simulation, use Refresh saved positions and balance, then Refresh saved limit history. Note whether settlement account is initialized; verify saved positions, wallet balances and absence of unexpected changes. Missing calendar/account eligibility is a blocker, not a reason to initialize by a fake trade or install a synthetic calendar. No confirmations, scenario marks, cancellation, order submission or wallet adjustment in stage A.
5. Inspect Dashboard / Portfolio futures and Reports for status labels, existing saved history and conservative totals. Record unavailable/unknown states instead of interpreting them as zero. Sign out; no further action if read-only evidence is sufficient for current stage.

### B — Explicitly authorized paper-only lifecycle (separate market-session work)
Requires fresh selected index-futures last trade (<=60 seconds, receipt <=30 seconds), reviewed NSE FNO calendar with coverage through selected contract expiry, initialized settlement account, sufficient settled cash, no existing deficit, exact owner consent and a baseline snapshot of positions and wallet. Conservative 09:15–15:30 IST only; no current-session writes after cutoff. Real-market D5 is not execution evidence. Review exact preview notional, simulated margin, fees and total, retain request ID before confirmation. Use only an agreed virtual quantity (one lot unless a separately approved multi-lot scenario). Reconcile opening, history, dashboard/portfolio, wallet and full close or record unresolved exposure. If quote changes or result uncertain, recover the same request ID and do not create another. Never force an exit with an invented price, use manual scenario marks to conceal a discrepancy, or silently adjust funds. Batch exits, limit scenarios and manual MTM require separate explicit owner action and cannot be assumed from synthetic tests. No writes authorized by this worksheet alone.

### Evidence boundary
A screenshot/owner report can substantiate UI checks but not provider exchange-book freshness, production licensing or exchange-authoritative margin/tick/tariff/clearing settlement. No auto-matching, no stock delivery, no legacy position splitting, no full trade-journal certification. Owner actual browser/D5 checks pending; calendar and wallet prerequisites may block stage B. Remaining final security/release and post-exam P10 separate. Frozen 77 COMPLETE / 23 PARTIAL / 10 OPEN; SEC-03 OPEN; production NO-GO; Quant/AI HOLD; INR0.
