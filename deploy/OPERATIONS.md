# InvestSmart operations and recovery

Use this runbook with the approved candidate and [deployment checklist](../DEPLOYMENT_CHECKLIST.md). Keep production deployment and provider activation subject to their existing approvals. The Stage 3 synthetic restore, encrypted-factor and restart results apply to that tested backend and schema. Backup schedules, custody, alerts and recovery on the eventual host require separate verification there.

## Backup integrity, retention and custody

1. Use a protected MySQL login path or operator secret injection. Dump the intended schema with `mysqldump --login-path=investsmart-backup --single-transaction --no-tablespaces --set-gtid-purged=OFF investsmart`. Coordinate any concurrent DDL separately. Use the approved quiesced maintenance window for migration or rollback backups. Require a successful command exit and a nonempty result before admitting the backup. [MySQL dump options](https://dev.mysql.com/doc/refman/8.4/en/mysqldump.html)
2. Encrypt the dump before retaining or transferring it. In the protected backup directory, write an integrity manifest for the encrypted artifact with `sha256sum investsmart.sql.enc > SHA256SUMS`. Record the checksum through authenticated backup metadata, separate from the stored copy. Before decryption or restoration, verify the expected digest from that metadata and run `sha256sum -c SHA256SUMS`. A digest match is an integrity check. Restore and reconciliation establish recoverability.
3. Record the UTC capture time, schema migration ledger, exact release/archive digest, server version, key-version identifier, verification status and storage location in a private inventory. Keep the protected inventory and encrypted copies outside the app host and Docker volumes. Hold the most recent verified recovery point and the last verified pre-migration recovery point until their successors pass integrity and restore checks. Agree recovery-point and recovery-time objectives and a retention schedule before expiry automation. Preserve incident holds and historical journals. Track backup age, verification age and remaining storage. Test retrieval of the encrypted artifact and key with the designated custodian.
4. Store the application `SECURITY_ENCRYPTION_KEY` separately in approved restricted custody. Keep the precise version matching each retained dump; it decrypts authenticator factors and queued mail. Maintain separately protected access and recovery instructions, and record the custodian and a tested retrieval procedure. Keep the database password, backup-encryption key and JWT signing key distinct. Never copy key material into archives, SQL, logs, evidence, environment templates or chat. A key mismatch blocks rollback until the correct version is recovered. Rotate signing state and invalidate sessions as part of the approved recovery plan before reopening.

## Logs and monitoring

Production and private staging inherit the `local` Docker logging driver with a `10m` rotation threshold, three files and compression per service. Check it on newly created containers using `docker inspect --format '{{json .HostConfig.LogConfig}}' <container>`. Recreation is required to apply a driver change. Leave engine-wide settings and retained containers alone. The limit covers container stdout/stderr managed by that driver. Monitor database binlogs, Docker build/cache storage, Caddy data, mounted volumes and backup storage separately. [Docker local logging driver](https://docs.docker.com/engine/logging/drivers/local/)

Leave production Hibernate SQL/bind tracing, SMTP debug and Caddy request access logging disabled. Keep operational evidence to UTC time, service, status code, duration, count, sanitized event category and an internal incident reference. Strip request bodies, credentials, tokens, query strings, cookies, individual addresses/identities, SQL values, mail content, recovery details and raw stack traces before sharing. Review the default runtime log sample privately at the eventual host and run the repository's redacted scanner on any evidence destined for GitHub. Restrict access to operator logs and incident records. Preserve SEC-03 as open.

| Signal | Check and response |
| --- | --- |
| App, proxy and database | Check Compose backend/MySQL health and trusted `GET /api/health` through the exact HTTPS origin. App health checks include a read of the database and settlement mutex. A public response should remain generic. Use existing operator access for instance and database metrics. Escalate persistent unhealthy status, restart loops, connection saturation or proxy/TLS failure. |
| Background jobs | Use the protected Admin Operations service health or the aggregate query below for enabled paper and T+1 jobs. Compare successful-completion age with the configured cadence and prior failure count. Confirm intent and instrumentation before alerting on an absent row for a disabled or uninstrumented worker. Keep stale settlement obligations pending until reviewed calendar and data evidence is available. Never manually replay a financial write on ambiguous status. |
| Disk and volumes | Use `df -h` and `df -i` on the actual Docker data and backup mounts, `docker system df` for engine usage, and the database operator's metrics for tablespace and binlog growth. Alert on capacity and projected exhaustion before the maintenance window. Choose host-specific thresholds and confirm enough free capacity for a full restore plus transient build/log storage. Investigate before any cleanup. Never prune retained volumes or truncate active database files. |
| Mail failures | Check `/api/auth/mail-status` for configured/delivery-issue status, then the protected Admin view or aggregate queue counters. Investigate persistent pending mail, oldest age and exhausted attempts. The application records bounded error codes and stops automatic retries after five attempts. Verify exact origin, SMTP authentication, required STARTTLS and sender settings privately. Request a fresh approved verification/recovery message after correction. Actual mailbox receipt is a separate test. |
| Security events | Review protected Admin Security and Audit views for recent access denials, authentication failures and unresolved alerts. Track baseline movement in aggregate and investigate unexpected spikes or high-severity alerts promptly. Freeze affected access and preserve scoped redacted evidence using the incident procedure. Do not dump identities, raw routes or audit reasons for metrics. |

For operational snapshots, use a dedicated read-only monitoring identity with restricted access to the required columns or equivalent operator-owned views. This SQL returns only aggregate operational data. Keep the result private until reviewed for sharing.

```sql
START TRANSACTION READ ONLY;
SELECT service_name, last_started_at, last_completed_at, last_success_at,
       last_failure_at, failure_count
FROM admin_runtime_health ORDER BY service_name;
SELECT COUNT(*) AS pending, COALESCE(SUM(attempts >= 5), 0) AS exhausted,
       MIN(created_at) AS oldest_pending
FROM mail_outbox WHERE sent = FALSE;
SELECT f.error_code, COUNT(*) AS unsent_failures
FROM mail_delivery_failures f JOIN mail_outbox m ON m.id = f.mail_id
WHERE m.sent = FALSE GROUP BY f.error_code;
SELECT event_type, COUNT(*) AS events
FROM security_events WHERE occurred_at >= CURRENT_TIMESTAMP - INTERVAL 15 MINUTE
GROUP BY event_type;
SELECT severity, COUNT(*) AS unresolved_alerts
FROM security_alerts WHERE status <> 'RESOLVED' GROUP BY severity;
COMMIT;
```

## Migration and coordinated rollback

1. Record the current image/archive digests, database and schema versions, expected financial reconciliation totals, and the paired application-encryption key version. Pause writes and all applicable workers. Create and verify the matched backup set before migration.
2. Restore into a separate schema/instance. Inspect migration ledger and actual schema, then use the approved forward steps in [DEPLOYMENT.md](../DEPLOYMENT.md). Compare data, migrations and runtime health. Never apply fresh initialization over existing data. Treat partial DDL execution as potentially persistent and reconcile the actual schema before a retry.
3. On failure, keep ingress and workers paused. Retain the failed state separately for investigation. Restore the verified pre-change backup into a clean target and use the matching application image, config and key version. Reconcile account, journal, allocation and order counts and totals, and verify an authorized protected-session and factor recovery against the intended key. Resolve any post-backup writes before reopening. Obtain the existing operational approval to return traffic and schedulers. Stage 3 already demonstrated this recovery material on synthetic fixtures; repeat only for a changed recovery path or an actual-host verification gap.
