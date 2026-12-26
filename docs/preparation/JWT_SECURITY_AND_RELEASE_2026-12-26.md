# JWT security and private release verification — 26 December 2026

Source baseline c38e4aeea84acb21f1b3c3dbacdabdc0adef52e0 on work/v3-progress-20261127. Initial checkout was clean; fetched origin without reset or branch switching. Verification uses a separate detached worktree with allowlisted environment, no application-local settings, no owner database targets or credentials. Current exact results and tested source hashes are in JWT_SECURITY_RELEASE_RESULTS_2026-12-26.json. Final pushed HEAD is recorded in the delivery receipt and final response.

## Security decision

The JJWT [advisory](https://github.com/advisories/GHSA-j78m-9g88-c867) lists no patched version. Merely asserting that the application uses signed claims, disabling an unused feature, suppressing the advisory or lowering the audit threshold would not satisfy the existing all-severity gate. None of those approaches was used.

The application needs local HMAC-signed session JWS, not JWE or compression. Replaced all three JJWT dependencies with Auth0 java-jwt 4.6.2, which [supports Java 21](https://github.com/auth0/java-jwt) and includes the [published timestamp-handling fix](https://github.com/auth0/java-jwt/security/advisories/GHSA-cg7w-5cc2-f2xm). No custom cryptographic implementation, owner-key change, credential reset, DB migration or token conversion was introduced.

JwtService preserves the configured UTF-8 key and previous key-length-based HS256/384/512 selection, subject/session/role/issued-at/expiry fields. Synthetic tokens minted by unmodified JJWT 0.12.6 verify at all three key lengths. This is compatibility evidence, not a replay of owner tokens. The service requires signed bounded session input and subject/session/expiry, rejects unsupported compression/critical headers, and the filter translates the replacement library's invalid-token exceptions into unauthenticated requests. Actual server-side session revocation, user/role checks and authorization remain in SecurityAccounts and the existing security configuration.

The first edited candidate mistakenly retained one JJWT runtime declaration. The unchanged audit caught it and packaging failed closed. That failure is preserved. The corrected POM and resolved tree contain no JJWT; unmodified OSV scan141 packages/0 findings PASS. No audit code, allowlist or severity threshold changed. Zero known findings in that scan is not a guarantee of absence of unknown vulnerabilities. SEC-03 remains OPEN for its separate original criteria.

## Additional independently executable defects fixed

The private frontend release workspace omitted privateMarketOrigin.js despite vite.config.js importing it. Actual staged frontend tests failed188/190 on the missing import. The staging allowlist now includes that public helper, and the isolation regression actually imports a generated config/helper while continuing to exclude private env and live native dependencies. Corrective complete frontend200/200 PASS.

The no-network staging probe used docker run --rm, which can delete image-created anonymous volumes automatically. Removed that option; explicit container-only cleanup preserves volumes. Added a positive allow/deny probe regression that asserts no automatic/explicit volume-deletion options. Focused staging6/6 and release-tooling13/13 PASS; full tooling94 passed/1 Windows skip/0 failures.

## Execution evidence

The required-container runner and independent verification both completed successfully; the exact execution table and private archive receipt are below. Runs overlap and must not be added together. Earlier candidate failures remain failures in their scopes. The separate prior checkpoint's MySQL120-test, full-schema32-migration/77-table and72 synthetic browser evidence is retained; these are not new executions or physical/trusted-data acceptance.

All application, financial API/schema and market-data activation boundaries remain unchanged. Only synthetic/disposable databases are used. No owner database, holding, trade, order, settlement credit, encryption key or credential was read or changed; no Docker volume was deleted. In particular INR873.50 restricted credit was untouched. No Quant/AI implementation, public deployment or main merge.

## Individual acceptance audit and remaining work

See [all 33 individual dispositions](PREQUANT_UNFINISHED_33_AUDIT_2026-12-26.md) and its full original-field JSON. Frozen110 IDs/wording/statuses remain intact: 77 COMPLETE/23 PARTIAL/10 OPEN; zero promotions. Package/regression proof is a technical contribution to102/104/108/109, not proof of their remaining trusted/protected acceptance. No currently independently closable original unfinished row was established by this session's evidence.

OWNER: genuinely missing protected/physical-device cases and applicable non-secret SEC-03 evidence, followed by review and eventual personal learning-readiness/authorization. EXTERNAL: listing/quote/session/calendar/rights/quota, derivative settlement/assignment, scheme NAV/posting and issuer-event evidence identified per row. TECHNICAL: source adapters and exact trusted lifecycle/reconciliation integration after those inputs and controlled fixture contexts are accepted, then final110-row acceptance. Categories overlap; a source-dependent engineering task is not safely executable by inventing its input. Missing external facts are not personally executable checkboxes.

Use [the owner guide](OWNER_PREQUANT_ACCEPTANCE_GUIDE_2026-12-26.md) for exact safe commands, expected results, evidence format and manual procedures. DEPLOYMENT_CHECKLIST.md remains the canonical owner-dependency register. No repeated order, credit release, completed backup/rotation or production purchase is requested. Production NO-GO; Quant/AI HOLD. Personal actions alone cannot close all 33 items or authorize Quant/AI.

## Restart

From C:\Users\ckris\IdeaProjects\InvestSmart, inspect status/branch/HEAD and fetch without resetting. Read this report, the owner guide, the 33-row audit and DEPLOYMENT_CHECKLIST.md. Use the guide's normal private Fresh Lab startup only when the owner wants read-only observation; do not start the ordinary original-DB configuration. New factors, mutation fixtures and phone secure origins are not implicitly provisioned or authorized by a guide.

For engineering verification use a clean isolated worktree without local app settings or inherited DB/provider/JVM overrides. The standard command node scripts/build-v2-release.mjs --require-containers enforces backend verification, resolved audit, isolated frontend install/audit/lint/tests/build, tooling and disposable container/HTTPS checks; it must fail on any unmet gate. Do not reuse a failed candidate's PASS claims. Artifact checks must verify outer checksum, safe entries, every payload digest and runtime JAR inventory. Retained synthetic volumes are not automatically deleted.

## Final exact results

| Execution | Passed | Failures/errors | Skipped | Scope |
|---|---:|---:|---:|---|
| Targeted JWT/security/private guard |62|0/0|0|8 JWT methods,46 security integration,8 private guards |
| Full Maven backend |1188|0/0|136|1324 discovered; conditional skips never counted as passes |
| Complete frontend |200|0|0|All src Node tests in disposable installed frontend |
| Packaged frontend subset |190|0|0|Separate overlapping API/auth run |
| Full tooling |94|0|1|95 discovered; Windows-only POSIX pathname case skipped |
| Package release-tooling subset |86|0|1|87 discovered; separate overlapping run |
| Actual disposable MySQL release |6|0/0|0|Authenticated funds/session lifecycle |
| npm audit; lint; production build |PASS|0 findings|N/A|Executed by standard package runner |
| OSV resolved backend scan |141 packages|0 matches|N/A|Unmodified scanner; no JJWT artifacts |
| Package startup/restore/restart |PASS|0 failed checks|N/A|Synthetic records and factor retention; no owner DB |
| Trusted private-CA HTTPS |PASS|0 failed checks|N/A|SPA routes, browser headers, secure CSRF cookie, missing-CSRF403, body-limit413 |
| Staging direct-peer allow/deny |PASS|0 failed checks|N/A|Forwarded-address spoof does not bypass direct denial; no-network probes |
| Independent archive/payload checks |101 payloads|0 mismatches|N/A|Outer checksum, safe entries, payload digests, JAR inspection |

Initial failed stages: first candidate backend passed but audit failed on the residual JJWT declaration; second candidate backend/audit passed but staged frontend188/190 failed on2 missing-import tests. Both failures and corrective commands are preserved in the JSON. Tooling subsets and backend runs overlap; no combined inflated pass count is claimed. Prior financial/full-schema/browser evidence is retained, not rerun or broadened.

Private runtime archive: InvestSmart-v2-fCuk6q.tar.gz. SHA256:440fd487090cbaba7d3898fe7ac1008ffcf2785bdb63f4f8e8feab662320945e. Independent receipt confirms101 payloads, java-jwt 4.6.2,0 JJWT runtime JARs, releasePackageValidated=true and productionLaunchApproved=false. The archive remains private; the output copy is for the owner. Final session documentation evolved after packaging; the archive's readiness manifest and tested implementation hashes define its verified runtime scope. No public launch or actual-host/device acceptance is inferred.

All9 changed implementation/test files are byte-identical to the isolated verified checkout; SHA256 values are in the JSON. Protected tracked-path check and git diff --check passed. No changes to advisory scanner code. Resolve this report's exact pushed commit with git log -1 --format=%H -- docs/preparation/JWT_SECURITY_AND_RELEASE_2026-12-26.md; the delivery receipt/final response records it explicitly.

Remaining independent work is input-dependent integration/acceptance from the 33-row audit, not another speculative audit or a repeat of passing suites. No currently demonstrated software defect or package failure remains in the executed scopes. New authoritative input or an actual failed acceptance case can reopen the appropriate task. This is not total110 completion.

## Changed files

- BEFORE_QUANT_AI_CHECKLIST.md
- DEPENDENCY_SECURITY_REPORT.md
- DEPLOYMENT_CHECKLIST.md
- PROJECT_HANDOFF.md
- PROJECT_OVERVIEW.md
- RELEASE_READINESS_REPORT.md
- V3_SIMPLE_CHECKLIST.md
- WORK_QUEUE.md
- docs/developer-handbook/07-AUTHENTICATION-AND-SECURITY.md
- docs/developer-handbook/CHANGELOG.md
- docs/developer-handbook/COVERAGE-MATRIX.md
- docs/developer-handbook/README.md
- docs/preparation/JWT_SECURITY_AND_RELEASE_2026-12-26.md
- docs/preparation/JWT_SECURITY_RELEASE_RESULTS_2026-12-26.json
- docs/preparation/OWNER_PREQUANT_ACCEPTANCE_GUIDE_2026-12-26.md
- docs/preparation/PREQUANT_CONTINUATION_2026-12-26.md
- docs/preparation/PREQUANT_UNFINISHED_33_AUDIT_2026-12-26.json
- docs/preparation/PREQUANT_UNFINISHED_33_AUDIT_2026-12-26.md
- pom.xml
- scripts/build-v2-release.mjs
- scripts/build-v2-release.test.mjs
- scripts/check-v2-staging-container.mjs
- scripts/check-v2-staging.test.mjs
- src/main/java/com/example/investsmart/security/JwtAuthenticationFilter.java
- src/main/java/com/example/investsmart/security/JwtService.java
- src/test/java/com/example/investsmart/security/JwtServiceTests.java
- src/test/java/com/example/investsmart/security/SecurityIntegrationTests.java
