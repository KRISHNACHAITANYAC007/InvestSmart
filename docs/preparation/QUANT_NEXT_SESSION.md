# Next session: exactly how to begin

1. Read ESSENTIAL_QUANT_ENTRY_GATE.md, QUANT_ISOLATION_ARCHITECTURE.md, RESEARCH_DATA_GOVERNANCE.md and RESEARCH_BOUNDARY_VERIFICATION_2026-12-26.md. Q01–Q12 are scoped technical evidence; Q13 is still pending for actual features. The original 77/23/10 remains final integrated acceptance, not the new isolated-entry prerequisite.
2. If personally ready, send the separate concrete authorization described in QUANT_OWNER_AUTHORIZATION.md. Suggested first unit: an independent virtual-capital ledger over synthetic events only. An example in a document or a generic “continue” is not feature authorization.
3. From PowerShell, check source without resetting:

```powershell
Set-Location 'C:\Users\ckris\IdeaProjects\InvestSmart'
git status --short
git branch --show-current
git fetch origin
git rev-parse HEAD
git rev-parse origin/work/v3-progress-20261127
```

Expected: clean tree, requested branch, matching final published SHAs. Preserve unexpected work. Do not start Spring, a provider CLI or original MySQL to run isolated research.

4. Recheck the concrete boundary when code/image/input inventory changes, or before the newly authorized unit's first run:

```powershell
python -m unittest discover -s scripts -p test_research_boundary.py -v
python scripts/verify-research-boundary.py
```

Expected:10 Python tests OK; launcher prints status PASS, javaChecks24, sandboxRuns2 and a new ignored evidence.json path. This command runs only generated fixture validation/probes; it does not run strategies/backtests/models. Docker Desktop and existing local eclipse-temurin:21-jre must be available; no image download or spending fallback. Failure is a blocker, not permission to disable the controls or use the app classpath. Do not repeat accepted app suites, backups, owner orders or credential rotations without a relevant change.

5. The engineer verifies the exact owner-approved scope and evidence, implements only that bounded unit under the same restrictions, tests its new deterministic invariants, and updates the handoff. New code cannot simply be added to the source allowlist without corresponding inventory/boundary review. Any provider/model/network/app integration remains separately blocked.

Production remains NO-GO. No step releases INR873.50, activates a calendar, changes owner records, completes personal learning topics or authorizes actual Quant/AI features during the present foundation mission.
