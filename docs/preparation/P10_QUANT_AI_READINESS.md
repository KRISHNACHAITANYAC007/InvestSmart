# P10 — Quant/AI readiness review

**11 December 2026 — independent implementation and proposed readiness separation.** Release path guard c952d3d (4/4 Node), linked-file scanner fix 105ad926 (8/8 Node plus disposable Git before/after proof), synthetic financial invariants 8072527 (31,000 assertions in 1,000 deterministic iterations, four exact policy classes). Full integration and Windows/Docker/Maven validation remain pending. Separate [110-row S0/S1/L/P proposal](PHASE3_PROPOSED_QUANT_SYNTHETIC_READINESS_110.md) is NOT approved; no frozen criterion changed. Original 77/23/10 and 4/16 unchanged, SEC-03 OPEN, production NO-GO, Quant/AI HOLD, INR 0, C02/O02 preserved. [Evidence](PHASE3_MAX_INDEPENDENT_CHECKPOINT_2026-12-11.md).
Prepared 9 December 2026; no learner completion, implementation, live API or activation. Sources: [Quant learning guide](../../QUANT_ENGINE_LEARNING_GUIDE.md), [AI roadmap](../../AI_LEARNING_ROADMAP.md), [foundation review](../../PRE_QUANT_AI_FOUNDATION_REVIEW.md), [integration design](../../QUANT_ENGINE_AI_INTEGRATION.md), [current core checklist](../../BEFORE_QUANT_AI_CHECKLIST.md), [canonical resume gate](../../DEPLOYMENT_CHECKLIST.md). Earlier 2 December deferral text is historical under 7 December core-first steering in AGENTS.md.

## What is actually required before resumption
Preserve current hold: complete the approved core-first acceptance sequence (or an explicitly authorized scope decision), then obtain explicit owner learning-readiness confirmation and separate authorization to resume. Foundation review of three essential checks already passed 2 December; do not repeat or mistake that for personal learning. The current independent core development closure is not full core acceptance. No particular course hours, certificate or completion of every topic are newly required. Quant guide marks QL topics Not confirmed; AI roadmap's personal topics remain Not Started absent explicit confirmation. Study can be independent of routine permitted work, but this explicit hold is not lifted by a generic continuation. Record a dated owner statement of readiness and only explicitly confirmed topics when authorized. This is a suggested review sequence, not additional gates.

## Quant review for the next bounded synthetic research ledger
Use small hand-calculated or separate scratch fixtures only. The proposed next unit is a long-only synthetic cash/holdings ledger, not a live trader or finished backtest. QL01–05 are the useful immediate foundations; QL06–08 are relevant for later units, not a prerequisite to finish before the first ledger.

| Topic | Review / free resource (as linked in guide) | Practical exercise |
|---|---|---|
| QL01 trustworthy candles/time | [Upstox candle schema](https://upstox.com/developer/api-documentation/v3/get-historical-candle-data/) | Check OHLC high/low bounds, ordered UTC instants and missing vs zero volume; explain why digest is not permission. |
| QL02 provenance/datasets | [CFA investment model validation](https://rpc.cfainstitute.org/-/media/documents/article/rf-brief/investment-model-validation.pdf) | Two one-minute sessions 03:45–03:47Z expect four bars, not overnight minutes. Distinguish retrieval time, publication, adjustments, session vs settlement calendar and rights. |
| QL03 indicators | [Fidelity EMA guide](https://www.fidelity.com/learning-center/trading-investing/technical-analysis/technical-indicator-guide/ema) | SMA(3) [10,12,14,16] gives warmup,warmup,12,14. EMA(3) [10,12,14,20,10] gives warmup,warmup,12,16,13; append future bar and compare prefix. |
| QL04 strategy/backtest | CFA validation above | At signal close 12 next open 9 next close 8, candidate price 9 only under stated zero-latency synthetic assumption. Cash 100, buy 5 at 9 with fee 1 -> cash 54, units 5; sell 2 at 10 fee 1 -> cash 73, units 3. Reject sell 4, unaffordable buy, duplicate application; compare exact replay. Candidate is not fill. |
| QL05 return/risk | [NIST time-series assumptions](https://www.itl.nist.gov/div898/handbook/pmc/section4/pmc442.htm) | Equity 100→120→90 gives 20%, -25% period returns and -25% peak drawdown; explain zero variance/undefined ratio, no trade vs zero return. |
| QL06 jobs/paper automation (later) | Quant guide QL06 | Trace crash after reserve before fill; identify journal, locks, idempotency and recovery; no activation. |
| QL07 AI tooling (when integrating) | [Function calling](https://developers.openai.com/api/docs/guides/function-calling) | Reject tool request with another user's ID; model explains deterministic metric or unavailable, never computes authority or activates strategy. |
| QL08 research/ML (later) | CFA and NIST above | Chronological train/validation/test, baseline, transaction costs, survivorship and multiple-testing example; do not randomly split time series. |

Existing offline contracts enforce shape, grid comparison, retrieval-time availability, conservative gap resets, typed request and next-contiguous-open timing. researchReady=false; no certified dataset, ledger, fills, returns or AI tool registration. Real-data research additionally requires reviewed provenance, calendar, adjustment and rights; no study exercise grants them.

## AI P0 concepts to review (not a newly imposed course-completion gate)
Roadmap order F01→F02→L01→L02→S01→S02→L03→I01→O01→T01→A01→A02→A03. For next Quant/AI integration specifically prioritize L03/A02/A03/S01/S02/T01 with QL02/04/07; the 2 December review establishes scoped owned consented equity evidence and deterministic numerical authority, not complete feature or learner acceptance. Use roadmap's stable SRC links below; historically reviewed, not re-opened in this task.

| ID | Resource | Short synthetic exercise |
|---|---|---|
| F01 | [SRC01 Google LLM intro](https://developers.google.com/machine-learning/crash-course/llm) | Distinguish AI/ML/deep learning/LLM, draw where model belongs. |
| F02 | [SRC03 text generation](https://developers.openai.com/api/docs/guides/text) | Explain token/context limits and truncation; cap a mock prompt. |
| L01 | SRC03 | Trace mocked JSON request/response, timeout and error; no key. |
| L02 | SRC03 | Given a stale quote, write grounded reply refusing current-price claim. |
| S01 | [SRC07 OWASP](https://genai.owasp.org/llm-top-10/) | Label exact vs unavailable balance/price, cite deterministic source/time; do not invent return. |
| S02 | SRC07 | Reject prompt injection, cross-user ID, consent withdrawal and sensitive context. |
| L03 | [SRC04 structured outputs](https://developers.openai.com/api/docs/guides/structured-outputs) | Validate typed metric/status, reject extra keys and malformed/unsupported number. |
| I01 | [AI roadmap secure integration card](../../AI_LEARNING_ROADMAP.md) | Diagram React→authenticated Spring principal→owned service→bounded DTO; model never chooses user. |
| O01 | [SRC09 pricing](https://developers.openai.com/api/docs/pricing) | Estimate mock token budget, limit retry and rate; no paid requests. |
| T01 | [SRC08 evals](https://developers.openai.com/api/docs/guides/evals) | Build five local cases: valid, missing, stale, injected and wrong-account; expect refusal or exact sourced reply. |
| A01 | [SRC06 effective agents](https://www.anthropic.com/research/building-effective-agents) | Distinguish single request, bounded workflow and agent. |
| A02 | [SRC05 function calling](https://developers.openai.com/api/docs/guides/function-calling) | Allowlist read-only tool, reject arbitrary arguments/actions, return minimized result. |
| A03 | SRC06 | Draw bounded plan→tool→result→answer; max steps, timeout, failure and human approval for consequences. |

Flow: reviewed dataset → deterministic strategy/ledger → versioned result → principal-bound, consented minimized tool reply → explanation. Never let LLM compute authoritative cash, execute orders, select another account or invent Sharpe. Existing local mock/read-only foundations stay unchanged/default-off. P1 I02 context/memory, I03 streaming/cancellation, I04 observability, R01 retrieval decision, W01 Java tooling can wait until approved feature needs them. P2 F03 transformer internals, F04 fine-tuning, R02 conditional document RAG, A04 ReAct, I05 persistent memory, A05 durable graphs/multi-agent/local models are optional literacy; no new infrastructure required. No model/provider activation or personal topic completion.

Safe readiness reply after owner acceptance review: date; ready to resume yes/no; topics personally studied and understood (IDs only, optionally synthetic exercise results); remaining gaps/questions. No real dataset/account information or API keys. Explicit yes does not itself authorize deployment, trusted data, persistent strategy or provider activation.
