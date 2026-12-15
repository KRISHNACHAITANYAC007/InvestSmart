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
