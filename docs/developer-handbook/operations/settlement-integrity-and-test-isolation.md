# Settlement calendar integrity and test database isolation

Source candidate: final mission based on b7f6bb5 (21 December 2026). Verification is recorded in ../../preparation/FINAL_PREQUANT_MISSION_2026-12-21.md; do not infer full certification.

SettlementCalendar activates a complete, explicitly reviewed CSV per exchange and segment. Trading-open and settlement-open flags are independent. next() requires the trade date inside coverage, a trading-open date and an explicitly covered later settlement-open date. Cutoff is 18:00 Asia/Kolkata, a simulation policy rather than a broker payout promise. Missing/expired coverage never falls back to weekdays. Version rows must retain their imported count and first/last dates; incomplete restored inventory returns COVERAGE_MISSING before selecting any settlement date. The bounded1830-row inventory check intentionally runs at lookup time rather than trusting an import-time cache.

SettlementFunds keeps restricted T+1 credit out of reusable buying power and withdrawals. Cash release requires READY calendar coverage, cutoff reached, settled delivery dependencies and one idempotent journal posting inside the user transaction. No runtime calendar was activated in this mission. The owner's pending873.50 credit remains pending; a test fixture with that amount is entirely synthetic.

Relevant implementation: src/main/java/com/example/investsmart/settlement/SettlementCalendar.java and SettlementFunds.java. Regressions: SettlementCalendarTests and SettlementFundsTests; actual MySQL lifecycle suites additionally cover migrations, transactional races and restart/restore in separately generated containers.

SyntheticDatabaseTarget is test-only. Release/MFA/capacity tests require an exact loopback synthetic schema URL and reject retained ports3306,13309,13311,13313, leading-zero port aliases, malformed ports and extra connection options. It is an additional safeguard, not authorization to run a test against an existing container. Each test environment must still prove newly created container/volume identity before destructive setup.

The SEC03 runtime HTTP proxy test checks the real production manifest pin, then runs the same route/channel/asset-tamper logic using generated20-asset fixture files in a temporary directory. It no longer depends on frontend/dist being the frozen acceptance build. Production code and pinned hashes are unchanged; rebuilding frontend still does not reauthorize the frozen guarded acceptance launcher.

Interview checks: Why is import validation insufficient after a partial restore? What distinguishes settlement holidays from trading holidays? Why is restricted credit not withdrawable? What makes repeated settlement release idempotent? Why does a safe schema name not make port3306 safe for a destructive test? Why must a proxy test exercise integrity checks with independent fixtures?
