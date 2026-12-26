# Research isolation foundation

Source parent3e264516;26-Dec owner-authorized foundation only. Current entry is [Q01–Q13](../preparation/ESSENTIAL_QUANT_ENTRY_GATE.md); the original110 final conditions remain77/23/10. This chapter adds no strategies, backtest, ML, LLM, RAG or financial integration. Personal learner topics are unchanged.

| Component | Responsibility | Financial/database authority |
|---|---|---|
| [BoundaryContract](../../research-boundary/src/com/example/investsmart/researchboundary/BoundaryContract.java) | Strict generated-synthetic provenance/size/UTC/availability/decimal contract | None; java.base only |
| [BoundaryMain](../../research-boundary/src/com/example/investsmart/researchboundary/BoundaryMain.java) | Verify actual nonroot/no-network/read-only environment and produce fixed receipt | No app classes, SQL/JDBC, account data or provider/model credentials |
| [Python launcher](../../scripts/verify-research-boundary.py) | Compile explicit source/class allowlist, inspect before start, generate input, repeat2 sealed runs, store receipt | Local Docker only; no user-chosen command/path, app runtime or volume deletion |
| Existing Spring/React/MySQL | Authenticated personal paper-trading state | Unchanged; not imported, mounted or contacted by research |

```mermaid
flowchart LR
  F[Generated synthetic fixture] --> V[Strict validator]
  V --> J[Java-base-only sealed container]
  J --> R[Allowlisted receipt and provenance]
  A[Owner financial app] -. no connector .-> J
```

No application table, API or migration was added. target/research-boundary/<id> is independent ignored storage; the100000.00 virtual-capital field is synthetic metadata, not the owner's settled cash, pending credit or a functioning ledger. Existing INR873.50 is neither read nor released. Python interoperability is through versioned JSON/CSV, not an embedded interpreter or a service with application credentials.

Targeted proof:24 standalone Java checks,10 Python tests,2 actual repeated Docker runs with identical receipts; inspected image/mount/env/network/process controls and java.base-only JAR. Existing1188 backend/200 frontend/MySQL6/package101 evidence is retained and was not rerun for these unrelated standalone files. See [verification report](../preparation/RESEARCH_BOUNDARY_VERIFICATION_2026-12-26.md) for exact execution and scope.

The boundary is only this trusted-source validator/probe on a trusted host/daemon. It is not protection against host-root compromise or arbitrary future code, and does not authorize future features. Changing source inventory/data/network/model/application capabilities requires review and targeted proof. SEC-03 remains OPEN; its relevant residuals block any later credential/data integration. The current runtime rejects every non-synthetic source kind, including owner files and provider responses.

Interview Q&A: Why separate compilation rather than a Spring profile? A profile still exposes application libraries/configuration; this JAR has only three known classes and java.base. Why both inspection and a runtime probe? Inspection establishes intended mount/network/identity constraints before execution; the process also verifies actual effective restrictions. Why is a source digest not permission? It establishes byte continuity, while legal use still needs a source-specific review. Why not mount a broker CLI in read-only mode? A CLI can hold credentials and write-capable commands; it has no place in this credential-free environment. Why keep all110 rows? Deferral changes order, not final completion or factual evidence.
