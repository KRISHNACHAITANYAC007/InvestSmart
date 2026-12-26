**Final26-Dec JWT/package verification (parent c38e4aee):** targeted62, backend1188, frontend200 and packaged MySQL6 passed;136 backend conditional skips and1 tooling Windows skip retained. OSV141/0; private package/startup/HTTPS and independent101 payload checks passed. No JJWT runtime JARs; no gate waiver. Auth diagram/DB/API/financial contracts unchanged; synthetic old-token compatibility is not owner authentication or device acceptance. Exact tested source hashes and limitations: [session report](../preparation/JWT_SECURITY_AND_RELEASE_2026-12-26.md).

**26 December JWT replacement candidate (source parent c38e4aee):** JwtService uses Auth0 java-jwt4.6.2 and a constructor-injected unchanged signing secret; HS256/384/512 selection preserves prior key-length behavior. Bounded8KiB JWS input, required subject/session/expiry, no compression/critical headers, and filter exception translation fail closed. Synthetic old-JJWT interoperability and actual HTTP invalid-cookie/normal-session tests are included in targeted62/62 PASS. Full regression/audit/package pending; owner runtime and physical-factor acceptance not claimed. No DB/API schema or financial rule changes. See [session evidence](../preparation/JWT_SECURITY_AND_RELEASE_2026-12-26.md).

**17 December 2026 — WebAuthn key-rotation continuity guard implemented; Upstox tick unit clarified.** `PasskeyService` and `PhoneVerification` now prefer registered persisted WebAuthn user handles, preventing new HMAC-key derivation from altering an existing authenticator's identity. New fail-closed pure helper and synthetic Java21 regression **12/12 PASS**; Spring/Maven/MySQL not run. Upstox developer Ketan confirmed equity `tick_size` raw 5 = ₹0.05 for NSE_EQ, BSE_EQ and instrument JSON; current preview /100 calculation already correct, not broker-order authority. This **does not complete encryption-key rotation**: credential hashes, encrypted factors/mail, recovery codes and historical security HMAC dependencies remain. [Exact 17-Dec evidence](docs/preparation/PHASE3_WEBAUTHN_TICK_CONTINUITY_2026-12-17.md). Frozen 77/23/10, SEC-03 OPEN, production NO-GO, Quant/AI HOLD, C02 no replay, C03 offline, INR0.

# Authentication and security boundaries

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Authentication — establish identity.
2. Authorization — determine permitted operations.
3. CSRF — unwanted authenticated browser request.
4. HttpOnly cookie — inaccessible to ordinary JavaScript.

```mermaid
sequenceDiagram
  participant B as Browser
  participant S as SecurityConfig
  participant F as JwtAuthenticationFilter
  participant A as SecurityAccounts
  participant C as Controller
  B->>S: Request with session cookie
  S->>F: Authenticate
  F->>A: authenticate(cookie, request)
  A-->>F: User or no identity
  F->>S: Security context with role
  S->>S: Authorization and CSRF policy
  S->>C: Authorized request
```

Conceptual order, not an exact Spring filter trace. [src/main/java/com/example/investsmart/security/JwtAuthenticationFilter.java](../../src/main/java/com/example/investsmart/security/JwtAuthenticationFilter.java) reads SecurityAccounts.COOKIE, authenticates through SecurityAccounts, assigns ROLE_ plus role, and clears context for invalid JWT/argument exceptions. [src/main/java/com/example/investsmart/config/SecurityConfig.java](../../src/main/java/com/example/investsmart/config/SecurityConfig.java) configures stateless Spring sessions, credentialed CORS with allowed origins, cookie CSRF repository and a readable CSRF cookie (distinct from authentication cookie). /admin/** requires ADMIN; generic /users/** is denied except explicit /users/me paths; /health GET and specified auth endpoints are permitted. Unauthenticated requests produce 401 or locked-session 423; denied operations produce 403.

Example: possessing another user's numeric ID must not grant access. OrderController.getUserOrders calls accounts.requireOwner before fetching. Admin role checks are not a substitute for owner registry/MFA requirements; detailed login, registration, email, passkey and revocation code review remains pending.

JWT vs server-side session: stateless filter configuration does not mean no server-side security records. JWT is a signed credential, not proof of current authorization or revocation status by itself. CSRF and CORS solve different problems. HttpOnly mitigates cookie theft via script but does not eliminate XSS. SEC-03 remains open; no security certification.

## Revision tree
Security -> authentication -> session/CSRF -> role -> owner -> denial/audit.


### 15 December 2026 — private-market isolation increment (unverified)
The explicit private-market profile and PrivateMarketAccess filter add a local, single-owner boundary after ordinary JWT authentication; separate loopback MySQL and local mail capture are required. Six targeted guard tests authored, not run. Seven read-only provider GET probes prepared, no requests made. Existing financial test scope unchanged; depth source absent and live derivative display unverified. See [private activation evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). Source basis: 644af248 plus this implementation increment; no live/production certification.


### 15 December 2026 — targeted security evidence
Owner-local Maven screenshot: 48/48 passed, zero failures/errors/skips, exit 0; SecurityIntegrationTests 40/40. Prescribed source 1a45e5b, HEAD and remaining per-class XML confirmation pending. Actual private runtime and live integration not yet accepted. See [scoped evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). No application change or frozen criterion promotion.


### 15 December 2026 — private market launch preparation
Owner-local six live integration methods passed on prescribed 760c929. Existing WebAuthn/mail canonicalization requires localhost; private profile/guard/fixture now use that exact origin, sockets remain IPv4 loopback. New startup helper and guard rerun pending. No live UI or acceptance promotion. See [evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md).
