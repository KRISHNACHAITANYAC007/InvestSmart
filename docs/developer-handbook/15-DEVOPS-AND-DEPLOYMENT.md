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
