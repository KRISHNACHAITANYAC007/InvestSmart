# ₹0 research-data policy —26 December 2026

Initial execution mode is **launcher-generated synthetic only**. No provider client, external file-path input, owner records, model call or internet ingress exists in boundary v1. A manifest label or digest proves neither origin nor legal permission; the current launcher itself generates its input. Do not relabel provider data as synthetic. Q12 passes only in this narrow mode.

| Data class | Current runtime | Future admission requirement |
|---|---|---|
| Generated synthetic fixture | Allowed | Source/generator version, seed, UTC event/availability/as-of, digest, synthetic universe/adjustment labels; no real instrument/account data. |
| Owner-provided dataset | Rejected | Owner's ability to grant the needed rights, exact intended private uses, source lineage and quality/privacy review; explicit approved ingress change. Possession is not permission. |
| Official historical source | Rejected | Exact licence/terms, scope, retention/derived/redistribution constraints, source date/version and reviewed dataset. Public accessibility does not establish reuse rights. |
| Upstox read-only source | Rejected initially | Official policy plus applicable account entitlement/rates and exact intended-use review; separate credential-protected ingress. No trade/account APIs or secrets in the sandbox. |
| Zerodha Kite CLI source | Rejected initially | CLI-specific access/terms and applicable usage permissions verified before any proposed ingress. No CLI binary/config/token store or write-capable tool in research. |

The [current Upstox usage policy](https://upstox.com/developer/api-documentation/api-usage-policy/) permits private analysis, local retention and stored-data backtesting/ML research within its conditions; public display/redistribution is restricted. This does not automatically approve a particular dataset, hosted-model upload or training workflow. No Upstox requests are made in this mission, and the runtime remains synthetic-only despite this useful published policy evidence.

The [official Kite CLI reference](https://github.com/zerodha/kite-cli/blob/main/docs/CLI_REFERENCE.md) includes both read and write/raw-request capabilities; default previews are not a sandbox guarantee. [Kite Connect terms](https://kite.trade/terms/) restrict public display and virtual/mock trading uses. Do not assume that every Connect permission/constraint maps identically to CLI access, that free access permits retention/training, or that the CLI is an enforced read-only credential. Obtain exact applicable clarification where needed. No install, login, credential access, broker call or purchase is authorized here.

## Provenance and quality contract

Current fixed manifest: schema, sourceKind, sourceId, rights, generatedAt, asOf, initialVirtualCapital, seed, adjustments, universe and sha256. Strict keys, duplicates, sizes, timestamp shape and decimal bounds are enforced; unknown fields, unsupported source kinds and changed bytes fail closed. CSV fields are event_time,available_at,value. This is a tiny quality/provenance fixture, not a real OHLC dataset or a backtest. Missing/blank/non-numeric values, wrong columns, duplicate/out-of-order events, availability before event or after asOf are rejected. There is no silent interpolation, zero filling, forward filling or assumed calendar.

For future real datasets additionally require provider/instrument/venue/timezone/interval identifiers, publication and retrieval clocks, coverage/calendar and missing-session explanation, revision/adjustment policy, corporate-action lineage, point-in-time universe/delisted membership, retention and use permissions, review identity/date and source artefact digests. Store original and normalized forms separately only if permitted. Hashes establish byte continuity, not truth or authorization. Never infer settlement days from calendar days or book freshness from response time.

Look-ahead protection needs the information actually available at each decision time, not just sorted timestamps. Avoid future-adjusted series, revised fundamentals or future corporate-action knowledge leaking backwards; preserve versions and point-in-time availability. Survivorship protection requires the historical universe and delisted/renamed instruments, not today's constituents. Passing boundary fixture checks does not certify either bias is eliminated in a future experiment. Strategies/backtests and their numerical validation remain separately authorized future work.

## Storage, privacy and reproducibility

Current target/research-boundary/<run-id> stores generated inputs, a tiny standalone JAR and allowlisted receipt/evidence. It is ignored by Git and separate from all financial schemas/owner backup archives; no database is introduced. Record source hashes, JAR digest, runtime image ID, manifest/data digest, seed and exact scope. Two concrete sandbox runs must produce identical semantic receipts. The fixed JAR entry date supports rebuild traceability; no timing-dependent result or random owner-derived seed is used. Future Python code can consume validated JSON/CSV artifacts; no pickle, eval, executable dataset, arbitrary import or model-generated command is allowed by this foundation.

Only minimized rights-approved data may enter any future research storage. Never copy owner identifiers, credentials, auth/recovery tokens, private DB dumps or broker configuration into inputs/results/logs/model prompts. Runtime environment and output fields are allowlisted. Provider data must not be committed, redistributed or sent to an external model without an explicit applicable right and separate owner decision. Local synthetic receipts have no market-data redistribution rights to infer. No live API or model access is unlocked by a provenance label.

No paid data, infrastructure, subscription upgrade or token rotation is required for the initial mode. Stop rather than spend or fabricate permission when a future source cannot be admitted under the ₹0 policy. Source-policy changes, new ingestion capabilities or stored-data use require a new review and targeted negative tests before activation.
