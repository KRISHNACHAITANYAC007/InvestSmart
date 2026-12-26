**CURRENT OWNER POLICY —26 December2026 (supersedes old entry ordering):** [Essential Q01–Q13 gate](docs/preparation/ESSENTIAL_QUANT_ENTRY_GATE.md) controls isolated generated-only Quant/AI entry;110/110 is retained for final integrated acceptance, not the current entry prerequisite. [All33 deferrals and safeguards](docs/preparation/DEFERRED_33_ACCEPTANCE_REGISTER.md) preserve77 COMPLETE/23 PARTIAL/10 OPEN without promotions. The current mission authorizes isolation foundation only; actual strategies/backtesting/ML/LLM/RAG or integration require a separate new explicit owner authorization (Q13 HOLD).₹0, no owner financial writes or credit release, no credentials/provider/model/network in research, no public deployment. SEC-03 OPEN; production NO-GO. Personal learning statuses unchanged.

**Historical checkpoints and original acceptance wording below:** old core-first/110-before-Quant scheduling statements are superseded for isolated entry only; accepted evidence, original requirement conditions, financial preservation, security and later activation/deployment restrictions remain intact.

# Essential review before Quant and AI

Reviewed: 2 December 2026. Review of existing source only; no feature activation.

## Portfolio helper boundary

AgentPortfolioController accepts only a supported topic and explicit consent, derives identity from the authenticated principal, checks active status and applies request limits. Existing security filters require session and CSRF. AgentConfiguration restricts the local mock to dev/test without prod and requires explicit flags; it supplies no live model adapter.

PortfolioReadTool invokes the existing portfolio reader using the resolved server email and an exact empty getMyPortfolio argument schema. Account selectors are forbidden. It uses a read-only new transaction, limits holdings to1000, verifies listing/value consistency and permits quote observations only within the prior60seconds/future5seconds. Missing/stale data withholds valuation; incomplete cost history withholds P&L. PortfolioAnalysisService labels every result equity-only and distinguishes missing values from zero; it does not calculate daily/realized/whole-account returns or place orders.

Frontend agentPresentation.js validates bounded local replies and handles decimal money as strings. AgentConversation.jsx cancels superseded requests, clears consent/history and keys the conversation by account. These source/protocol checks do not certify rendered UI or physical devices. No private portfolio is sent to a model by this flow.

Reviewed source: src/main/java/com/example/investsmart/chat/agent/{AgentPortfolioController,AgentConfiguration,PortfolioReadTool,PortfolioAnalysisService,ToolRegistry}.java; frontend/src/api/agentPresentation.js; frontend/src/pages/AgentConversation.jsx.

## Quant inputs and interfaces

QuantCandleSeries validates bounded immutable bars and versions content. UpstoxResearchCandleImporter parses supplied responses offline; origin/hash alone grants no data rights or authenticity. RetrievalOnlyResearchView makes data visible only at its evidenced retrieval time, without inventing historical publication/adjustment/revision facts. ResearchSessionCoverage compares explicit supplied sessions. ResearchDatasetDiagnostics always returns researchReady=false and preserves uncertainty.

OfflineResearchRequest combines a series, typed SMA/EMA crossover configuration, explicit ResearchExecutionSettings and fixed bounded units into a versioned hash. ResearchExecutionSettings supplies adverse slippage, fees and an initial-capital allocation bound as research assumptions; it is not a real broker fee model or account writer. NextBarExecutionPlan produces candidate timing only, cancels gaps/missing next bars and explicitly assumes zero latency. It has no fills, affordability decisions, holdings, cash ledger, account route or worker.

After the learning resume gate, the next bounded Quant implementation can build a separate synthetic long-only research cash/holdings ledger using these interfaces. It must independently prove affordability including costs, no negative cash/short/leverage, exit quantity limits, deterministic results, position limits and no future-data influence. That ledger is not implemented or accepted by this review. Trusted real-data research remains unavailable until applicable provenance/session/adjustment/rights checks pass. AMO, futures/funds and full account reporting are not dependencies for this isolated synthetic unit.

For AI continuation, use the existing owned equity evidence/analysis contracts first; no unsupported whole-account fee/interest/performance answers. Any future live adapter needs its own bounded transport, privacy, consent and safety verification before activation. Quant tools are not registered with AI.

## Verification scope

All three essential checks completed for the stated scope. Backend package command: .\mvnw.cmd -q -Dtest=com.example.investsmart.quant.*,AgentFoundationTests,AgentPortfolioApiTests,PortfolioAnalysisServiceTests,FreshSchemaTests,SecurityIntegrationTests,PaperTradingTests,PaperPolicyTests,WalletServiceTests,WalletConcurrencyTests,SettlementFundsTests,SettlementProcessingTests package (explicit native exit0). Fresh selected XML:22suites,187tests,0failures/errors/skips; boot JAR generated. Log/manifest: target/prequant-foundation-backend.log and target/prequant-foundation-backend-result.json.

Sequential direct check: .\mvnw.cmd -q -Dtest=PortfolioReadToolTests test (explicit native exit0),8tests/0failures/errors/skips. Log/manifest: target/prequant-owned-tool.log and target/prequant-owned-tool-result.json. Combined selected backend verification:195tests, with no duplicated selected suite.

Frontend commands from frontend: node --test src/api/*.test.mjs (63tests/0failures), npm.cmd run lint, npm.cmd run build; each exit0. Evidence: target/prequant-foundation-frontend.log and target/prequant-foundation-frontend-result.json. This is a targeted foundation check, not full final-release regression or a new release-certified archive.

This is a prerequisite review, not learning completion, a finished backtester, a full repository semantic audit, retained-database migration/restore proof, rendered/device acceptance or release approval. Existing accounts and runtime configuration were not changed. The learning hold and canonical resume gate remain in DEPLOYMENT_CHECKLIST.md. Independent product work stays in AFTER_QUANT_AI_BACKLOG.md.
