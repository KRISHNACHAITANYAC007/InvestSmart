# AI and Quant integration

**On hold by user instruction (29 November 2026):** complete remaining non-Quant/non-AI core V3 work first while the user catches up with learning. Existing implementation evidence remains valid within its tested scope; no new Quant/AI implementation until the canonical resume gate is satisfied. See DEPLOYMENT_CHECKLIST.md.

No live AI model is connected. Existing local mock/read-only portfolio foundations remain intact. New user authorization permits reasonable future implementation decisions; it does not enable a provider, credentials, paid usage or persistent automated paper trading.

Planned bounded tools: validateStrategy(config), submitBacktest(config,datasetId), getBacktestStatus(jobId), getBacktestResult(jobId), explainSignal(resultId,tradeOrdinal). These are proposals, **not registered/executable tools**. Server-owned identity checks apply to dataset/job/result access; never accept model userId/email. Existing ToolRegistry validates only a bounded string argument map; extend with typed nested-schema validation and authorization rather than pretending that map is a complete strategy validator.

Natural-language text → schema proposal → server structural/semantic validation → user-visible assumptions → bounded research job → deterministic engine result → cited explanation. No arbitrary Python/Java/SQL/eval, tool URL, hidden principal or account credentials. Treat imported news/data/strategy descriptions as untrusted input, not instructions. Bound bars/jobs/steps/tokens/time and redact model-visible results. Tool errors remain structured and secret-safe.

Activation is separate from a backtest or conversational yes: explicit authenticated confirmation binds immutable strategy/risk/data configuration to a paper-only activation; server revalidates permissions, fresh data, calendar, risk and funds through existing financial writers. Emergency suspension and risk limits work when AI is unavailable. No route to real broker execution.

AI learning links: existing A02/L03/S01/S02 topics remain relevant; quantitative dataset integrity and leakage topics are added in the Quant guide. No learner status is marked completed. Provider/data-sharing/budget prerequisites remain exclusively in DEPLOYMENT_CHECKLIST.md.

2026-11-28 availability clarification: the offline retrieval-only observation view is a strict knowledge-time boundary, not a registered AI tool. Future tool replies must distinguish recorded observation time from original publication time and disclose unknown adjustments/revisions. An LLM cannot assert earlier availability or turn an unverified origin/hash into a permission or point-in-time certification. Assumption-based reconstructed research must be explicitly labelled when implemented; no such mode exists yet.
