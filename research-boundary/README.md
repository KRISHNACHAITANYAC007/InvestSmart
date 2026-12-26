# Research isolation foundation

Standalone Java21/base-only module, outside the Spring/Maven application source tree. No new dependencies, provider, model, SQL/JDBC, strategy, backtester or financial ledger. Python standard-library orchestration; versioned plain data artifacts for future interoperability.

The supported command from the repository root is python scripts/verify-research-boundary.py. It accepts no external arguments, generates its own synthetic fixture, compiles an explicit source/class allowlist, inspects a local image and two locked Docker containers before/after execution, validates receipts and writes ignored evidence under target/research-boundary. No Docker volume deletion, owner DB or credential use. No network or application classpath is admitted.

Read docs/preparation/ESSENTIAL_QUANT_ENTRY_GATE.md and QUANT_ISOLATION_ARCHITECTURE.md. Actual features require separate owner authorization. This module is a concrete bounded validation/probe foundation, not a generic untrusted-code executor or a blanket certificate for future research code. Keep the original110 final criteria intact.
