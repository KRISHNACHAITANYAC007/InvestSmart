# Deployment architecture and safe operations

Source review: `7de6517ab9782617067cd93d054be37be5b31541` (15 December 2026). This is a first-pass learning chapter, not production or release certification. See [coverage](COVERAGE-MATRIX.md).

## Topics
1. Container — packaged process environment.
2. Health check — readiness/liveness signal.
3. Persistent volume — state retained outside container lifecycle.

```mermaid
flowchart LR
  U[Browser] --> W[Caddy web container]
  W --> B[Spring Boot backend]
  B --> M[(MySQL 8.4)]
  M --> V[Persistent mysql_data]
```

[deploy/compose.yaml](../../deploy/compose.yaml) defines MySQL on internal database network, backend on database and edge, web on edge. Backend waits on MySQL health; web waits on backend health. Backend has read-only filesystem and tmpfs. Web exposes 80/443; database has no published port in this compose file. Configuration comes from environment. See [DEPLOYMENT_CHECKLIST.md](../../DEPLOYMENT_CHECKLIST.md) for operational prerequisites, never paste secrets into docs. A health endpoint is not proof of financial correctness or security. Package evidence identifies one snapshot only.

## Revision tree
Deploy -> web -> backend -> private database -> volumes -> restore and release gates.


### 15 December 2026 — private-market isolation increment (unverified)
The explicit private-market profile and PrivateMarketAccess filter add a local, single-owner boundary after ordinary JWT authentication; separate loopback MySQL and local mail capture are required. Six targeted guard tests authored, not run. Seven read-only provider GET probes prepared, no requests made. Existing financial test scope unchanged; depth source absent and live derivative display unverified. See [private activation evidence](../preparation/PHASE3_PRIVATE_MARKET_ACTIVATION_2026-12-15.md). Source basis: 644af248 plus this implementation increment; no live/production certification.


## Private owner-local token storage
Source: [launcher](../../scripts/Start-PrivateMarket.ps1), `dc1bba472280da7fc733d732c90a68d9e152053e`. Windows DPAPI encrypts the saved Analytics Token for the current user, outside the repository. On later starts, only the backend launch receives the decrypted token; frontend startup precedes loading. The explicit update-only switch changes the saved credential; restart the backend to use it. DPAPI does not protect from malicious code running as the same Windows user; provider expiry/revocation still applies. This workflow is prepared, not Windows-tested.
