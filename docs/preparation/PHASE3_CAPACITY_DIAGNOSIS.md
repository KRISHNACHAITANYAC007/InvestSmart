# Phase 3 — benchmark interruption diagnosis (9 December 2026)

The first owner-session full Windows attempt on a3d360a stopped after 150 scheduled requests, zero reported unexpected errors/drops/timeouts and successful warmup. The first synchronous metric sample is scheduled at request 150 in the steady phase. A slow database/OS metrics sample is therefore a plausible contributor, not a proven cause; clock reversal, wall gap, scheduler lag, host load and other factors remain possible. The previous generic exception did not distinguish these cases, and no first-minute progress file existed. Do not infer Windows hardware failure or application capacity from this run.

Independent test-only improvements:
- Keep exactly the prior continuity rejection conditions (clock reversal, wall gap >20 seconds, scheduler lag >2 seconds), no backlog replay or threshold relaxation. Record fixed reason, wall delta, scheduler lag, phase and timing/count of the most recent completed periodic workload sample in aggregate failed-result JSON. No private identifiers or raw exception details.
- Analyzer now emits a blocked/inconclusive result when early-abort evidence files are absent; malformed present evidence still fails closed. Historical generic results report UNKNOWN, not an invented trigger. The full-duration, latency/error, reconciliation and monitoring requirements remain unchanged.
- Add regression coverage for boundary equality, reason precedence and partial workspace/legacy failure cases. The existing core CI now runs the analyzer contract tests and npm low-level audit, and triggers on relevant dependency/diagnostic paths as well as its own file. This is ordinary isolated regression, not full capacity dispatch.
- Verify normal CI on the exact candidate before another owner task. Full benchmark remains blocked by the applicable SEC-03/runner prerequisites; prefer an explicitly approved isolated Linux run once those are resolved. Do not auto-retry the Windows workload or publish raw logs.

Existing report is preserved in [Phase 2 evidence](PHASE2_OWNER_SESSION_RESULTS.md). New full-workload result not produced. No production or financial runtime changes.
