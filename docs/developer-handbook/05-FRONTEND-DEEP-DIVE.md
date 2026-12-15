# Frontend: routing and request security

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Component — reusable interface unit.
2. Route — URL mapped to a page.
3. Interceptor — shared request/response processing.
4. Session epoch — identifies the current client-side session lifetime.

```mermaid
flowchart TD
  App[App.jsx] --> Pub[Login Register Legal pages]
  App --> Main[ProtectedRoute + Layout + Outlet]
  Main --> D[Dashboard Market Portfolio Orders Reports]
  Main --> F[Flagged alerts AMO baskets]
  Main --> A[Admin protected route]
  App --> Chart[Protected chart terminal]
  D --> API[api.js Axios client]
  API --> Backend[Spring API]
```

[frontend/src/App.jsx](../../frontend/src/App.jsx) uses BrowserRouter, lazy loading and Suspense; MainLayout nests ProtectedRoute, Layout and Outlet. Reports is lazy-loaded. Alerts, AMO and basket routes check respective VITE flags. Agent route requires development mode and VITE_AGENT_PREVIEW. Admin is nested behind an admin-specific ProtectedRoute. Chart identity keys include symbol and instrumentKey; this resets the component when listing changes.

[frontend/src/api/api.js](../../frontend/src/api/api.js) sets withCredentials and withXSRFToken, captures currentSessionEpoch on requests, fetches CSRF from /auth/csrf before non-read methods, and rejects if the epoch changed while waiting. A response failure may dispatch investsmart-session-ended.

Example: a stale request started by account A must not continue as account B after logout/sign-in. The epoch check reduces that client-side race; backend authorization remains necessary. Route guards are user experience, not the final security boundary. [frontend/src/components/TradeOrderTicket.jsx](../../frontend/src/components/TradeOrderTicket.jsx) delegates to PaperTicket, so do not assume the legacy /orders/buy controller is the current ticket UI path. BuyBox is a static example component with hardcoded price, not evidence of the active trading workflow.

## Revision tree
Frontend -> routes -> protected layout -> pages -> API -> cookies/CSRF/epoch.
