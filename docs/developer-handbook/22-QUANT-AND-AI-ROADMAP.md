# Quant and AI boundary

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Backtesting — historical simulation of rules.
2. Look-ahead bias — using future information improperly.
3. RAG — retrieval-augmented generation.

The source tree contains quant package files SimpleMovingAverage, ExponentialMovingAverage, RelativeStrengthIndex, MovingAverageCrossoverSignals, NextBarExecutionPlan and research diagnostics, plus a local agent foundation and mock provider. File presence does not mean live or approved integration. App.jsx gates the agent route to development and an explicit flag. Review [QUANT_ENGINE_MASTER_PLAN.md](../../QUANT_ENGINE_MASTER_PLAN.md) and [AI_LEARNING_ROADMAP.md](../../AI_LEARNING_ROADMAP.md) for existing proposals.

```mermaid
flowchart LR
  D[Planned isolated historical data] --> I[Indicators and signals]
  I --> E[Next-bar execution simulation]
  E --> R[Risk and performance analytics]
  R --> H[Optional future retrieval/AI explanation]
```

This is a conceptual planned learning architecture, not a deployed flow. P10 and separate explicit S0 approval remain required; disconnected synthetic S0 excludes application DB/accounts, provider and external APIs. Later integrations are not authorized by this handbook.

## Revision tree
Quant -> data -> signals -> execution -> risk -> optional AI; authorization first.
