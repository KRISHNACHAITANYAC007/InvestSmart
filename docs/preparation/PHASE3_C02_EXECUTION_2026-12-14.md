# C02 independent execution evidence — 14 December 2026

**GPT follow-up:** [C02.20 independent audit and nonfinancial diagnostics](PHASE3_C02_20_INDEPENDENT_AUDIT_2026-12-14.md). Original execution evidence below is unchanged; no new live measurement or financial write. C02.17 OPEN, C02.18 PARTIAL, cause unconfirmed, further attempt not authorized.

C02 remains **PARTIAL**. The single synthetic catalog entry and ₹100 reservation succeeded. The separate authenticated profiles and MySQL showed the expected A/B difference. The single cancellation request returned HTTP 403 and the saved A order remained `PENDING`. Successful cancellation and the corresponding release require further evidence. This report is the input for GPT's C02.20 audit. The 110 original requirements remain at 77 complete, 23 partial and 10 open.

## Scope and live prerequisites

- Verified the branch at `10f2ba67961617093cf848b7606ae7d1357ee3bb` before execution and used the preserved runtime at `172a516a033deeed695e5f33609434523934ed12`. Checked the running JAR SHA-256 `3626d4453688ebc902912e51401cd5eaff289410c6dd1039cc411e8608193c18` and frontend index SHA-256 `67291b89efe889c218bca363d636b016e9ac4c737c6e14f61cb2d4660c6286f9`. The newer offline calendar importer did not change the C02 routes or accounting path.
- Recovered the stopped C02 stack using the existing MySQL and Mailpit containers, preserved database and browser profiles, and the original private configuration. Tested loopback Vite, API and Mailpit HTTP with 200/200/200, and the signed-out protected API with 401. Observed ten established connections to the isolated MySQL listener. Verified 26 explicit disabled flags, including the scheduler that processes paper equity day orders, a blank provider token, a loopback provider sink and zero non-loopback Java sockets. C03 remained offline with its two volumes preserved.
- Verified the 14 December NSE Capital Market session against the exchange schedule, holiday circular, explicit settlement-cycle trade date and applicable listing notice. The primary exchange schedule established the normal 09:15–15:30 IST session. A live exchange status API result was unavailable. The application separately rejects a day-order reservation at or after 15:30 IST. Rechecked actual IST immediately before the write. The isolated database had zero active reviewed calendar versions. The audited settled-cash reservation and release path has no reviewed-calendar lookup. The financial scope excluded fills, settlement and calendar activation. [Market timings](https://www.nseindia.in/static/market-data/market-timings), [holiday circular](https://nsearchives.nseindia.com/content/circulars/CMTR71775.pdf), [trade date in annex A](https://nsearchives.nseindia.com/content/circulars/CMPT77281.pdf#page=2), [listing notice](https://nsearchives.nseindia.com/content/circulars/CML77936.pdf).
- Owner signed in privately in three different Chrome profiles. Verified three active factor-complete sessions in read-only aggregate MySQL, qualifying A and B as the approved active, verified synthetic ordinary accounts. Independently confirmed A through the authenticated current-account endpoint, B through the protected account screen in its separate window, and Admin through the protected Admin workspace. The existing bounded approval explicitly covers the replacement pair. The baseline had ₹100,000 available per account, zero conditional reserve, holdings, allocations, conditional orders, journal rows and fills. The catalog was empty.

## Live Admin accessibility

Observed the authenticated Users table and the `Admin records` accessible region. Forward Tab reached the region with visible focus and Right Arrow moved the table horizontally while the page stayed in place. Managed only the authorized fixture row. Enter on its focused Manage control opened the routed detail. Tab entered the detail controls and reverse Tab reached Back to users. Enter on Back to users and browser Back returned to the initiating Manage button with visible focus. Forward restored the detail route and the Users refresh retained the filtered row and records region. The native bridge did not reliably expose the webpage's active element, so exact programmatic heading focus and focus retention during keyboard Refresh remain unverified independently. The owner's earlier six reported passes and the earlier targeted Chromium checks remain separate evidence. No change to any account or Admin setting.

## C02.14–C02.19

| Item | Status | Verified result |
|---|---|---|
| C02.14 | Scoped pass | The empty catalog required setup. One guarded `POST /stocks` returned HTTP 201 in the live Admin profile at about 09:25 IST. MySQL then showed one listing and exactly one match for the approved `C02LOCAL` synthetic equity. For this catalog call only, used a temporary local same-origin page that gated the normal API on the designated role, empty catalog, CSRF and IST. Removed the page after use. |
| C02.15 | Scoped pass | Account A sent one conditional BUY LIMIT for one unit at ₹100 through the normal local application endpoint. HTTP 200 at 09:27:09 IST returned `PENDING` and ₹100 reserved. The read-only ledger query and live Orders card confirmed the saved amount and status. |
| C02.16 | Scoped pass for the observed differential | A's live Orders view showed the pending fixture card. B's separate authenticated Orders view showed no conditional equity orders, and B's dashboard showed ₹100,000 available. MySQL independently confirmed the different cash, reserve, allocation, order and journal data by owner. |
| C02.17 | Open | Clicked Cancel once in the normal Orders UI with response interception scoped to the exact order. The UI showed “Checking cancellation…” and cleared the old snapshot. Navigated to Account during that state. A harmless XHR diagnostic established that Chrome classified the paused CORS preflight under the same interception rule. Located the original paused OPTIONS response (HTTP 200) and continued it. Intercepted and released the original DELETE response (HTTP 403). MySQL recorded one access denial for the exact order route without attributing it to the order owner. The fresh owned GET returned HTTP 200 and recovered one saved `PENDING` order with ₹100 reserved. No second click or fallback write was sent. Cleared the temporary browser interception rules. |
| C02.18 | Partial | The baseline and exact reserve reconciled. Three later MySQL reads retained one `RESERVE` for the same A-owned order and zero `RELEASE` rows or fills. No restoration of available cash is established. B remained unchanged. |
| C02.19 | Evidence published | Documentation-only checkpoint. Release status, acceptance counts and original criteria are unchanged. |

## Exact ledger checkpoints

The same read-only MySQL collector ran against the isolated database. Its journal aggregation joins on the persisted order reference and the owning account. Amounts below are in INR.

| Checkpoint (IST) | Account | Available | Conditional reserve | Remaining allocation | Owned order | Matching journal | Holdings / fills |
|---|---|---:|---:|---:|---|---|---:|
| Before catalog and order | A | 100,000.00 | 0.00 | 0.00 | 0 | 0 | 0 / 0 |
| Before catalog and order | B | 100,000.00 | 0.00 | 0.00 | 0 | 0 | 0 / 0 |
| 09:27:18 after reservation | A | 99,900.00 | 100.00 | 100.00 | 1 PENDING | 1 RESERVE for 100.00 | 0 / 0 |
| 09:27:18 after reservation | B | 100,000.00 | 0.00 | 0.00 | 0 | 0 | 0 / 0 |
| 09:28:56, 09:30:56 and 09:34:28 after the UI attempt | A | 99,900.00 | 100.00 | 100.00 | 1 PENDING | 1 RESERVE for 100.00, 0 RELEASE | 0 / 0 |
| 09:28:56, 09:30:56 and 09:34:28 after the UI attempt | B | 100,000.00 | 0.00 | 0.00 | 0 | 0 | 0 / 0 |

A has one settlement account created by the normal reserve path. B has zero. The catalog count stayed at one matching entry. Verification included state observations and the scratch read-only PowerShell ledger collector. Prior regression suites were retained without reruns. Publication includes aggregate evidence only.

## C02.20 audit handoff

Accept only the observed scopes above. Treat the original HTTP 403 as a failed cancellation and the existing order as pending until a fresh owned read and matched journal show a saved terminal state. The worker is disabled in the approved runtime, so the cutoff alone provides no evidence of automatic release. The captured request had a CSRF header whose value differed from a later normal authenticated CSRF read. The evidence does not establish which security check produced the denial. Investigate the 403 in an isolated non-financial reproduction before any newly authorized live cancellation. For that reproduction, scope the delay to the actual response and continue the OPTIONS preflight immediately. Preserve the existing order and its evidence. This audit requires no new owner sign-in. A further write would require review of the used attempt and its authorization under [the canonical C02 gate](../../DEPLOYMENT_CHECKLIST.md#c02-residual-single-d5-owner-session).

Accounts, databases, volumes and prior acceptance evidence were preserved. C03 held offline. Spend ₹0. The December 29 target remains conditional. SEC-03 remains open, production remains no-go and Quant/AI remains held. No provider activation or real orders.
