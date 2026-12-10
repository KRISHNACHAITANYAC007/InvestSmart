# Phase 3 — full GitHub Linux synthetic capacity acceptance
10 December 2026. **PASS — isolated synthetic HTTP application + MySQL scope only.** Owner's approved one-time run completed, not a new dispatch by this session.

## Evidence and integrity
- [Run 48454508629](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/48454508629), job 148838913217, attempt 1, workflow_dispatch, completed success. Exact approved head f5bfca214f676bad21d630334f7d1a20082a1f4e, work/v3-progress-20261127; fully verified implementation 5ab6592cfba8a6964963d9105b9238c49d9c52d8 unchanged. Run 02:11:44–02:56:46 UTC (07:41:44–08:26:46 IST), 45m02s including setup/packaging/cleanup.
- Raw job log retrieved (23,885 characters, 288 lines). Protected-file guard succeeded. Runner image ubuntu-26.04 release 20261129.15, Node 24.22.3, Java 21; JVM evidence reports 21.0.13.1, Linux, 4 available CPUs, heap max 805,306,368 bytes. Required-container packaging succeeded (backend, frontend build/test/audit/lint, release tests), log explicitly reports isolated MySQL 8.4, restore/restart and packaged HTTPS/SPA/CSRF success. No actual release archive uploaded in this run, so no new independent release payload checksum claim. Action v4/Node20 deprecation warnings are non-fatal; record for later maintenance, not a capacity failure.
- [Aggregate evidence artifact 16360263202](https://github.com/KRISHNACHAITANYAC007/InvestSmart/actions/runs/48454508629/artifacts/16360263202): downloaded 39,857-byte ZIP; computed SHA-256 5faf4e961a8a01067e929d5d72b2e77607ff772cb7743735b491df0bfb36679f matches GitHub metadata and log. ZIP CRC clean. Inspected result, progress, 480 JVM samples, 35 minute summaries, analyzer JSON, 345 container samples from exact smoke workspace (six files). Expires 24 December 2026 02:56:39 UTC. Bounded pattern scan of six files returned no JWT/private-key/GitHub-token/AWS-key-ID matches; no raw evidence, private IDs or credentials republished. This report preserves redacted aggregate evidence beyond artifact retention.
- Independently parsed the ZIP with Python and asserted session count, duration, request counts, phase p95 limits, error rate, status totals, monitoring spans/gaps, container coverage, no missing evidence, reconciliation and analyzer PASS. Recomputed CPU/heap/DB/GC statistics. Did not rerun load, inspect live database or execute a second copy of analyzer; actual CI analyzer JSON was inspected and its key criteria independently cross-checked.

## Workload
| Metric | Steady | Burst | Acceptance |
|---|---:|---:|---|
| Synthetic authenticated sessions | 100 | 100 | PASS |
| Configured seconds | 1800 | 300 | PASS |
| Target requests/s | 30 | 60 | PASS |
| Scheduled | 54,001 | 18,001 | PASS (>=54,000/18,000) |
| Read p95 ms | 6.644258 | 7.107212 | PASS (<=500) |
| Mutation p95 ms | 30.631222 | 31.728136 | PASS (<=2000) |
| Unexpected errors | 0 | 0 | PASS (<1%) |
| Rate limited | 0 | 0 | PASS |
| Measured JVM span seconds | 1794.986 | 295.000 | PASS (>=1790/290) |
| JVM samples | 360 | 60 | PASS |

Cooldown 300s, 60 samples, measured 295.150s (>=290). Total 72,002 scheduled, 72,002 recorded HTTP 200 responses; zero timeouts, busy drops, unexpected errors and rate limits. All 480 telemetry samples report zero errors/drops/timeouts/rate limits. Aggregate read/write p95 6.769828/31.048143ms. Separate warmup p95 76.637797/438.09631ms; excluded from timed acceptance. Minute summaries total 72,001 requests (steady 54,000, burst 18,001); periodic progress ends at 72,001 before final completion; final aggregate and last cooldown telemetry agree 72,002. This is a periodic reporting boundary, not a missing final response. Financial reconciliation true; source assertions cover each synthetic account's balance less fees, zero Delivery holdings, zero remaining intraday positions/collateral, zero remaining settlement allocations. Database rows are not independently exported, so acceptance is based on executed assertions rather than re-reading account data.

## Monitoring and resource review
| Metric | Observed | Disposition |
|---|---:|---|
| JVM sample count / max gap | 480 / 5.047s | PASS <=20s |
| Container sample count / max gap | 345 / 7.156s | PASS <=30s |
| Coverage | starts 30.074s before first JVM sample; ends 1.412s after last | PASS |
| Process CPU peak | 13.33% | no sustained >70% |
| System CPU sampled peak | 31.11% | no evident saturation |
| Heap peak / max | 118,974,512 / 805,306,368 bytes (14.77%) | no samples >80% |
| JVM threads peak | 145 | recorded |
| Hikari active peak / max | 2 / 12 | no samples >80% |
| Hikari pending | 0 | PASS |
| Database connections peak | 13 | recorded |
| MySQL Max_used_connections | 21 | recorded server-side high-water |
| Threads_running sampled peak | 3 | recorded |
| InnoDB row lock waits | 303 -> 306 (+3) | observed |
| InnoDB row lock time | 48,958 -> 48,974 ms (+16) | observed |
| Container CPU peak | 75.23% (one sample >70; other container peak 0.27%) | no sustained signal; Docker CPU percentage differs from whole-host fraction |
| Container memory max | 3.19% (other 0.08%) | recorded |
| Post-GC growth | -2.6206%; 355 GC-change samples | NO_GROWTH_SIGNAL_IN_THIS_RUN |

Container block I/O counters and process counts inspected; busiest sampled container ended 74.4 MB read / 3.77 GB write as reported by Docker. Counters alone do not certify disk latency/saturation or network capacity. Early vs late steady mean minute p95 read 6.870/6.611ms and write 32.071/30.931ms. Analyzer: fullDuration=true, workload=PASS, monitoring=PASS, capacityAcceptance=PASS, fullContainerCoverage=true, missingEvidence=[]; 2400 sampled seconds, zero sustained process CPU >70s, zero heap/pool >80s, zero pending. Early/late sampled post-GC bytes 58,700,746.67 / 57,162,426.67; finite sampled GC behavior does not establish absence of leaks.

## Gate reconciliation
CAP-01/02 PASS for exact isolated synthetic scope; CAP-03 continuous resource monitoring PASS here, actual-host disk/network and resource certification remains open; CAP-05 isolation verified; CAP-04 provider quota review open; REL-01 required-container check passed, independent release payload/actual host/device/explicit launch gates separate. No repeat GitHub benchmark required for this snapshot unless relevant implementation or evidence changes. Previous interrupted Windows run remains historical invalid evidence; no need to retry it. Scoped security authorization consumed; overall SEC-03 remains OPEN (historical exposure and future custody), no credential remediation or production changes. Production NO-GO. Core checklist ten active sections remains 77 complete, 23 partial, 10 open of 110: no standalone benchmark-only checkbox, combined acceptance still depends on trusted data/device/host evidence. Quant/AI learning hold unchanged. Next independent work only when new authoritative source evidence or a genuine defect is available; canonical DEPLOYMENT_CHECKLIST.md owns dependencies. No new spend, paid runner, code change, CI dispatch, deployment or scope expansion.
