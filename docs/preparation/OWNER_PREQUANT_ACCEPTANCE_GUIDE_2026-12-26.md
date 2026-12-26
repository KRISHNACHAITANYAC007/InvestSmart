**CURRENT OWNER POLICY —26 December2026 (supersedes old entry ordering):** [Essential Q01–Q13 gate](ESSENTIAL_QUANT_ENTRY_GATE.md) controls isolated generated-only Quant/AI entry;110/110 is retained for final integrated acceptance, not the current entry prerequisite. [All33 deferrals and safeguards](DEFERRED_33_ACCEPTANCE_REGISTER.md) preserve77 COMPLETE/23 PARTIAL/10 OPEN without promotions. The current mission authorizes isolation foundation only; actual strategies/backtesting/ML/LLM/RAG or integration require a separate new explicit owner authorization (Q13 HOLD).₹0, no owner financial writes or credit release, no credentials/provider/model/network in research, no public deployment. SEC-03 OPEN; production NO-GO. Personal learning statuses unchanged.

**Historical checkpoints and original acceptance wording below:** old core-first/110-before-Quant scheduling statements are superseded for isolated entry only; accepted evidence, original requirement conditions, financial preservation, security and later activation/deployment restrictions remain intact.

# Owner guide: what remains before InvestSmart Quant/AI

Start here after reading JWT_SECURITY_AND_RELEASE_2026-12-26.md. This is a procedure guide; DEPLOYMENT_CHECKLIST.md remains the canonical owner-dependency register. Do not repeat previously accepted backup, credential, token-unit, desktop or learning-foundation checks without new evidence. This guide does not authorize financial writes, calendar activation, credential rotation, public deployment or Quant/AI.

Personal steps alone cannot close the 33 unfinished requirements. External authority and technical integration must also be completed. The former110-before-entry ordering is superseded:110/110 remains final integrated acceptance; current isolated entry follows ESSENTIAL_QUANT_ENTRY_GATE.md with separate scoped owner readiness/feature authorization. Current77/23/10 is not full project acceptance. Production hosting, public domains, production SMTP and production cutover are separate later requirements; buying them is not a new prerequisite for private generated-only learning preparation.

## 1. Confirm the source safely (PowerShell)

```powershell
Set-Location 'C:\Users\ckris\IdeaProjects\InvestSmart'
git status --short
git branch --show-current
git fetch origin
git rev-parse HEAD
git rev-parse origin/work/v3-progress-20261127
```

Expected: status prints nothing; branch is work/v3-progress-20261127; the two SHAs match the final pushed checkpoint. If status is not empty, preserve that work and stop before updating source or launching. If your clean checkout is behind, use git pull --ff-only origin work/v3-progress-20261127, then compare again. Never reset, clean, force-pull or switch to main to resolve a mismatch.

## 2. Read the evidence; do not repeat engineering tests yourself

Open JWT_SECURITY_AND_RELEASE_2026-12-26.md, its results JSON and PREQUANT_UNFINISHED_33_AUDIT_2026-12-26.md. Expected: every test has an executed result or an explicit blocked/not-run status; no conditional skip is called a pass. Check the current report's release status, rather than an older archive. A validated private package still does not approve production or complete trusted-data acceptance.

Optional check of the delivered archive after copying/downloading it (this is not a new Quant/AI gate):

```powershell
Get-FileHash -Algorithm SHA256 -LiteralPath 'C:\Users\ckris\Documents\Codex\2026-12-26\github-plugin-github-openai-curated-remote\outputs\InvestSmart-v2-fCuk6q.tar.gz'
```

Expected SHA256:440fd487090cbaba7d3898fe7ac1008ffcf2785bdb63f4f8e8feab662320945e (case-insensitive). Change only the path if you moved the archive. A mismatch means stop using that copy.

## 3. Optional retained private desktop, for read-only observation

Start Docker Desktop normally. Check availability and conflicts:

```powershell
docker info --format '{{.ServerVersion}}'
Get-NetTCPConnection -State Listen -LocalPort 8080,5173 -ErrorAction SilentlyContinue |
    Select-Object LocalAddress,LocalPort,OwningProcess
```

Expected: Docker reports a version. Before a fresh launcher invocation, 8080 and 5173 are free. If occupied, identify the service yourself; do not kill unknown processes. Do not start the ordinary Spring/old local configuration against original MySQL.

Only when you want to resume the retained private lab:

```powershell
powershell -NoProfile -File scripts/Start-PrivateMarket.ps1 -SameCheckout -FreshLab
```

Expected: private access regressions succeed, dedicated DB/mail are healthy, and private URLs are printed. The existing Fresh Lab volume and keys are reused; the flag does not erase it. Leave the launcher terminal open. Do not use UpdateTokenOnly unless a new actual token failure is established; prior token-connectivity acceptance is retained. Never put credentials in chat.

In a second terminal:

```powershell
(Invoke-RestMethod 'http://127.0.0.1:8080/health').status
Get-NetTCPConnection -State Listen -LocalPort 8080,5173 |
    Select-Object LocalAddress,LocalPort
```

Expected: UP and loopback listeners. Open http://localhost:5173 in your browser. Sign in normally with the existing private-owner account and personally handle any factor prompt. A previously expired session requiring normal sign-in is not a request to reset the account or key.

Read Funds, Holdings, Orders and Reports only. Confirm the retained restricted credit is still INR873.50 and existing history remains present. The earlier recorded five tickets were 2 FILLED / 2 REPLACED / 1 CANCELLED; treat any owner activity since that checkpoint separately. Do not press Buy, Sell, Close, Deposit, Settle, Activate calendar, Replace credentials, Reset or Delete. Report only non-sensitive status/error text and whether records match your prior evidence. Existing accepted owner observations need no repeat solely because this guide exists.

## 4. Finish only genuinely missing personal/device observations

Use P07_MANUAL_TEST_GUIDE.md and the relevant M02–M19 records to identify unproven subchecks. Preserve accepted outcomes. Remaining examples include physical Android/iPhone behavior where required, native browser zoom, actual assistive-technology checks, pre-verification protected-route denial where still unproven, and trusted-product display parity. Test only the applicable missing cases.

Financial lifecycle, unverified-user, MFA replacement/removal and account-isolation mutation tests require a separately identified disposable manual fixture and controlled factors. Do not use retained owner financial records for these tests. An engineer must first provide the fixture, exact pinned build, expected rows/totals and approved secure device origin. No command in this guide creates or authorizes such a context. If it is not available, record BLOCKED rather than testing the owner account or bypassing TLS/factor prompts. Do not point a phone at localhost and assume it reaches the desktop, expose the private app to the LAN, disable certificate validation or set up a public tunnel.

Expected missing-case observations: a cancelled/wrong factor never grants protected access; a valid factor grants only the intended identity; a regular user cannot access Admin; logout removes protected projections in both tabs; keyboard focus, native zoom and narrow layouts retain usable controls; rendered trusted figures match independently accepted read-only reports. Record each case independently, not an aggregate claim of full acceptance.

## 5. Supply the available authoritative inputs (no secrets or invented rules)

Provide existing official references, dated provider replies or privately reviewed evidence when available. Do not resend answered tick-unit questions or buy access merely for this guide. The exact33-row audit identifies which input blocks which requirement:

| Family | Input still needed before engineering can finish trusted acceptance |
|---|---|
| AMO and baskets | Current executable per-listing ticks/quantity/classification, authorized quote/session observations, permitted use and reviewed settlement dates. Confirmed equity paise units are already answered. |
| Alerts | Derived-use/polling rights, quota and fresh trade timestamp evidence. |
| Depth | Permitted five-level source and defensible book/source freshness and session semantics; response time is not automatically exchange-book time. |
| Futures and secured options | Supported contract, quantity/margin/fees, mark/close precedence, expiry/assignment/settlement events and applicable liquidation policy. |
| Funds/SIPs | Scheme-specific NAV/cutoff/fee/allotment/redemption/posting and due-occurrence authority. |
| ETFs/bonds | Eligible ISIN/listing, executable price basis, fees/settlement and issuer coupon/maturity events. |

Expected evidence: source URL or document identity/date/checksum, exact supported scope, review outcome and missing limitations. Quotes alone do not establish rights or execution rules. Keep account profiles, tokens, private exports and financial contents out of Git/chat. Missing authority is an external blocker, not something you must fabricate.

Calendar review/import/activation is a distinct controlled operation. This mission does not authorize it on retained data or permit release of INR873.50. You may supply reviewed provenance without activating anything. Subsequent source adapters and populated lifecycle/reconciliation tests are engineering work after the inputs are accepted.

## 6. Resolve applicable security residuals without repeating completed remediation

Read the current SEC-03 row in DEPLOYMENT_CHECKLIST.md. Provide only genuinely missing or changed non-secret custody/exposure evidence. Prior dummy/no-reuse/known-sharing and backup/rotation attestations are retained. Do not rotate keys or passwords again for a checkbox. Production secret provisioning and original DB cutover remain separately authorized, outside this private mission. Overall SEC-03 remains OPEN unless its exact applicable criteria are proven.

## 7. Record evidence in a small checklist

For each missing case record: frozen ID/subcheck, source commit/package digest, fixture identity (synthetic/retained read-only), device/browser/date, expected result, observed result, PASS/FAIL/BLOCKED and remaining limitation. Screenshots must omit identities, balances where unnecessary, codes, recovery material, tokens and URLs containing secrets. Never upload a raw private report as acceptance evidence.

An engineer then integrates accepted source inputs, fixes any demonstrated defects, runs the affected exact-source tests, reconciles all 110 original rows and confirms whether every core condition is actually satisfied. Your personal checks cannot substitute for that work. Zero promotions are automatic.

## 8. Your learning/readiness decision comes last

Once the applicable original core gate is actually accepted, review P10_QUANT_AI_READINESS.md. Existing foundation review is already complete; no new course, certificate, study-hour quota or automatic learner-topic completion is imposed. Personally state which readiness topics you have reviewed and whether you feel ready. Then provide a separate explicit authorization for the next bounded Quant/AI unit and its isolation boundary. Do not interpret this pre-Quant continuation as either statement. Until then Quant/AI remains HOLD.

## Exactly what you personally still need to do

1. Provide the genuinely missing protected/physical-device observations in step 4, in a verified disposable/secure context when required.
2. Supply available authoritative references/permission evidence in step 5; unavailable provider or issuer facts remain external dependencies.
3. Complete only the applicable unproven SEC-03 evidence in step 6, without repeating rotations or disclosing secrets.
4. Review the completed110-row evidence after engineering closes the source-dependent integration and final acceptance.
5. Personally confirm learning readiness and separately authorize the next bounded Quant/AI unit, as described in step 8.

You do not need to place another owner order, release restricted credit, reset the database, rerun accepted synthetic suites, purchase production hosting or rotate credentials to continue this independent engineering work. Current constraints and unresolved dependencies mean Quant/AI cannot start merely by completing the read-only desktop procedure.
