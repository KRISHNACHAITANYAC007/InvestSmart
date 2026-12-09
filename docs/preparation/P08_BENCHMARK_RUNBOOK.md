# P08 — Capacity benchmark operator runbook (not executed)
Prepared 9 December 2026. Canonical permission and SEC-03 requirements: [DEPLOYMENT_CHECKLIST.md](../../DEPLOYMENT_CHECKLIST.md). Read [CAPACITY.md](../../deploy/CAPACITY.md), [CAP/SCALE requirements](../../DEPLOYMENT_REQUIREMENTS.md), [runner](../../scripts/check-v2-containers.mjs), [Windows wrapper](../../scripts/run-v2-capacity.ps1), [analyzer](../../scripts/analyze-capacity.mjs), [test](../../src/test/java/com/example/investsmart/deployment/HttpCapacityTests.java) and [manual-only CI definition](../../.github/workflows/capacity.yml). No run or dispatch authorized here.

## 1. Stop/go prerequisites
Complete private SEC-03 review first ([P06](P06_PRIVATE_SEC03_REVIEW.md)); unresolved private review blocks benchmark/hosting under canonical checklist. No secret access in chat. Obtain explicit approved uninterrupted isolated window/host; preferred Linux source checkout with Docker working, Java 21, Node 24, loopback port 18443 free, adequate disk and memory, one backend worker. Trial baseline for later isolated VPS is 4 vCPU/8 GiB Linux persistent SSD, not a certified minimum. Exact free disk/RAM requirement and available host/budget are unknown. Use exact approved source, synthetic database/actors only, no existing account DB, no upstream Upstox/SMTP, no real orders; real per-source/per-user limits unchanged. Ensure no protected scratch/env files in published candidate, no secrets in logs. On Windows require policy-approved/signed route, AC, lid open, no manual sleep; no execution-policy bypass or persistent power/lock changes. Previous Restricted policy rejected probe; runtime not verified. Previous hkZvM9 interrupted by 1396s gap, drops/timeouts; invalid, not capacity proof.

## 2. Exact sequence (future owner-approved execution)
From repository root, verify clean intended source and record commit, host specs and versions privately. Existing release-build path (used in manual CI to package and verify exact candidate) is:

```sh
node scripts/build-v2-release.mjs --require-containers
```

Stop if packaging/verification fails. On approved Linux, unset short-smoke overrides and execute canonical command:
```sh
env -u V2_LOAD_STEADY_SECONDS -u V2_LOAD_BURST_SECONDS node scripts/check-v2-containers.mjs --capacity
```
On approved Windows instead (after packaging), from root:
```powershell
powershell.exe -NoProfile -File scripts/run-v2-capacity.ps1 -ProbeOnly
powershell.exe -NoProfile -File scripts/run-v2-capacity.ps1
```
Second command only after successful 10-second AC/scoped power probe. Wrapper sets 1800/300 and restores environment and power requests in finally. Probe is not capacity evidence. Do not run both platforms unnecessarily. Runner creates uniquely named disposable MySQL Compose project, validates loopback, runs real HTTP test on random port; monitor and cleanup scoped to project. Never remove existing volumes. On failure keep private partial evidence and stop; do not replay missed workload or shorten to pass.

Identify newly created target/release-checks/smoke-* workspace from this run (not older). Existing analyzer command (replace placeholders with exact private paths):
```sh
node scripts/analyze-capacity.mjs <new-smoke-workspace> <private-analysis.json>
```
This generates the independent result; inspect JSON, not merely exit code. A short smoke (20s/15s override) is diagnostic only and fullDuration=false. Manual workflow capacity.yml is workflow_dispatch, Ubuntu, 90-minute timeout, 14-day artifacts; no dispatch, paid CI or rerun in this preparation.

## 3. Acceptance and evidence
100 preauthenticated synthetic sessions; ten-worker warmup separate; 30 req/s for 1800s (>=54000 scheduled), 60 req/s for 300s (>=18000), 300s cooldown. Runbook says roughly 40 minutes including startup/checks; packaging/host delays unknown, actual elapsed may exceed that (timed phases alone total 40 min including cooldown). No guaranteed duration. Read p95 <=500ms and mutation p95 <=2000ms in each phase; unexpected errors strictly <1%; rate-limits separately reported; financial reconciliation true (fees, balances, no remaining Delivery holdings/collateral/positions or reservation leakage). No replay on suspend: wall gap >20s or scheduler lag >2s aborts. Analyzer requires completed=true, interrupted not true, threshold and reconciliation true, fullDuration=true; steady measured span >=1790s, burst >=290s, cooldown >=290s, monotonic samples, valid JVM/Hikari/database/GC, valid container samples, JVM gap <=20s and container gap <=30s. Require workload=PASS, monitoring=PASS, capacityAcceptance=PASS. Missing or incomplete metrics -> BLOCKED; shortened run not accepted. Review sustained CPU >70%, heap/pool >80%, pending connections, disk/DB/network pressure; post-GC growth >20% -> INVESTIGATE, insufficient samples -> INCONCLUSIVE; no-growth signal is not proof of no leak. Do not claim CAP-04 quota acceptance from synthetic run. Repeat on separately approved isolated actual host/staging before any capacity claim; local test is HTTP+MySQL, not packaged Caddy/TLS/frontend/provider/device certification. No multi-worker expansion.

Save privately: exact source, host/OS/JDK/Node/Docker versions, resource limits, date, run workspace, exit status; target/http-capacity-result.json, http-capacity-progress.json, http-capacity-metrics.jsonl, http-capacity-minutes.jsonl and workspace container-metrics.jsonl plus analyzer JSON; Windows target/capacity-power-preflight.json; record artifact checksum if retained. Review for secrets before sharing; return only aggregate phase counts, p95/errors/drops/timeouts, continuity/gaps, reconciliation, memory assessment, resource observations and PASS/FAIL/BLOCKED. No raw logs, tokens or account IDs. Canonical checklist decides actual gates. No benchmark performed and no new acceptance.
