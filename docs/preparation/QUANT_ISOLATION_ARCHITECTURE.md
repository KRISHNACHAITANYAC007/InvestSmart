# Isolated research foundation v1

Current authority is foundation-only. No strategy, backtesting engine, ML, LLM, RAG, trading connector, web endpoint, Spring bean, database table or paid dependency was added. Personal educational/₹0 scope. See ESSENTIAL_QUANT_ENTRY_GATE.md for current entry status and QUANT_OWNER_AUTHORIZATION.md for the separate feature decision.

## Existing architecture and decision

The Spring/React/MySQL application owns authenticated wallets, holdings, orders, settlements, reports and provider credentials. Existing quant classes are provisional/offline; ResearchExecutionSettings imports trading.PaperPolicy, and the existing importer can describe unverified provider responses. Those classes and the application classpath are **not** admitted to this boundary. Existing code is preserved but no strategy/importer is executed.

The new research-boundary/src module compiles independently with javac --release21 --limit-modules java.base. Its JAR contains only BoundaryContract, its validated metadata record and BoundaryMain. jdeps must report java.base. No Maven, Spring, JDBC, MySQL, broker SDK, models or application classes are present. Python's standard-library launcher provides a future interoperable orchestration seam; JSON/CSV are language-neutral data contracts, not code/eval or a new Python service.

```mermaid
flowchart LR
  A[Existing authenticated Spring / React / MySQL app] -->|no connector or mounts| X[Boundary excludes application]
  G[Trusted host launcher generates synthetic fixture] --> V[Bounded provenance/data validator]
  V --> C[Nonroot read-only network-none Java-base container]
  C --> R[Allowlisted deterministic receipt]
  R --> S[Separate ignored research run directory]
```

Host: scripts/verify-research-boundary.py accepts no user-selected input paths/commands, provider options, capital source or credentials. It generates only its own synthetic fixture in target/research-boundary/<unique-id>. This directory is separate from all financial state and ignored by Git. The application JAR and any retained configuration/data are not mounted. Receipt-only storage is not a financial ledger. Future backtesting must use a new independent virtual account/ledger; current metadata merely declares independent initial virtual capital 100000.00 and does not implement a ledger or backtest.

The launcher compiles an explicit two-source allowlist, checks exact JAR classes/module dependencies, pins an already-local volume-free Java 21 runtime by image digest and refuses remote Docker endpoints. It does not pull an image or install infrastructure. Docker is created but not started until inspection verifies: network none, no host ports/PID/IPC namespace, nonroot65534, read-only root, all capabilities dropped, no-new-privileges,128MiB/1CPU/32PID bounds, log driver none, no automatic removal, exact Java command, and exactly two read-only generated mounts. Container env names cannot contain credentials/provider/JVM override names. The host subprocess environment is allowlisted; no secret values are logged.

BoundaryMain independently checks UID/capabilities/no-new-privileges, interfaces, denied loopback/TEST-NET connections, no Docker socket, root-write failure and exact input inventory. It validates synthetic metadata and emits only a fixed receipt schema. The host validates that exact receipt, exit and configuration after execution, repeats the run, and requires identical output. 20-second attach timeout bounds a stalled probe. Explicit cleanup checks the unique label and removes only the new container; no --rm/-v/prune or Docker volume deletion.

## Threat model and limits

No path to real or paper orders, cancel/modify APIs, wallet/holding/settlement/history writers or auth sessions exists in this concrete runtime: no network, app classpath, DB module, credentials, host account files, Docker socket or model tools. Existing app authentication/authorization is not disabled or bypassed. Unfinished trading products cannot act through this foundation. A future AI component gets no financial tool by default; nothing here registers one.

Docker shares the host kernel. Trusted host, Docker daemon, source compiler and pinned local image are assumptions; this is not protection from a malicious administrator/host compromise or a claim about arbitrary future code. The launcher is a bounded validator/probe, not a general-purpose untrusted-code runner. A future program, external dataset, added mount, network/provider/model permission or output field requires review and targeted tests before use.

SEC-03 remains OPEN: old exposure/custody/production requirements are not cleared. They are nonblocking for this no-owner-data/no-credential process only. Any later connection to the application, original databases, secrets, real market data, network services or hosted model requires its applicable SEC-03/data/auth gates first. No original key rotation, credential reuse clearance or production approval is inferred.

## Future integration contracts (not implemented)

Research results may later cross an authenticated, owner-scoped read-only DTO interface after explicit approval and data-rights review. Research has no direct SQL writer and no automatic execution endpoint. Any future paper/trading integration is a separate project phase with fresh authorization, real source/calendars, existing user locks/idempotent journals and original 110 acceptance gates. A research signal/result must never serve as an order or authorization. No integration code is present now.

A future dataset ingress process must be outside the sandbox, independently authorized and credential-protected; only reviewed, minimized data artifacts may enter. Do not add a provider CLI or its credential store to this runtime. Experiment storage must remain separate from application financial schemas. Python interoperability may consume versioned artifacts after validation; do not introduce a server/queue/database until an approved unit needs one.
