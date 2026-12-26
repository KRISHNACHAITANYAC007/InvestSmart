"""Full fresh/runtime MySQL baseline and synthetic retention acceptance. No operator DB inputs."""
import difflib
import hashlib
import json
import os
import pathlib
import re
import secrets
import subprocess
import time
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
DB = "investsmart_release_synthetic"
RUNTIME = "investsmart_runtime_synthetic"
RESTORE = "investsmart_restore_synthetic"
MIGRATED = "investsmart_migrated_synthetic"
OUT = ROOT / "target" / "core-full-schema-evidence.json"
NAME = "investsmart-core-schema-" + secrets.token_hex(8)
ROOT_PASSWORD = secrets.token_hex(32)
APP_PASSWORD = secrets.token_hex(32)
APP_USER = "release_fixture"
LABEL = "investsmart.scope=full-schema-synthetic"
MAVEN = [str(ROOT / "mvnw.cmd")] if os.name == "nt" else ["sh", str(ROOT / "mvnw")]

def isolated_environment(source):
    allowed = set("PATH PATHEXT SYSTEMROOT WINDIR COMSPEC TEMP TMP USERPROFILE HOME HOMEDRIVE HOMEPATH APPDATA LOCALAPPDATA PROGRAMDATA PROGRAMFILES PROGRAMFILES(X86) COMMONPROGRAMFILES COMMONPROGRAMFILES(X86) JAVA_HOME MAVEN_HOME M2_HOME LANG LC_ALL".split())
    env = {key: value for key, value in source.items() if key.upper() in allowed}
    if os.name == "nt":
        env["DOCKER_CONTEXT"] = "desktop-linux"
    return env


def run(args, *, data=None, env=None, timeout=180, visible=False):
    result = subprocess.run(args, input=data, stdout=None if visible else subprocess.PIPE,
                            stderr=None if visible else subprocess.PIPE,
                            env=isolated_environment(os.environ) if env is None else env,
                            cwd=ROOT, timeout=timeout, check=False)
    if result.returncode:
        raise RuntimeError(f"Isolated step failed: {args[0]} {args[1]} ({result.returncode})")
    return result.stdout or b""

def docker(*args, **kwargs):
    return run(["docker", *args], **kwargs)

def sql(query, db=None):
    command = ["exec", "-i", NAME, "sh", "-c",
               'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot --default-character-set=utf8mb4 --batch --skip-column-names "$@"', "sh"]
    if db:
        if db not in {DB, RUNTIME, RESTORE, MIGRATED}:
            raise ValueError("Unexpected database")
        command.append(db)
    return docker(*command, data=query.encode() if isinstance(query, str) else query)

def ready():
    for _ in range(90):
        try:
            if docker("exec", NAME, "sh", "-c", 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -h127.0.0.1 -uroot --batch --skip-column-names -e "SELECT VERSION()"').decode().startswith("8.4."):
                return
        except RuntimeError:
            pass
        time.sleep(2)
    raise RuntimeError("Isolated MySQL 8.4 did not become ready")

def schema(db, *, migration_comparison=False):
    # Compare structural metadata, not mutable statistics, timestamps or auto-increment counters.
    queries = [
        ("TABLES", "TABLE_NAME,ENGINE,TABLE_COLLATION", "TABLE_NAME"),
        ("COLUMNS", "TABLE_NAME,ORDINAL_POSITION,COLUMN_NAME,COLUMN_TYPE,IS_NULLABLE,COLUMN_DEFAULT,EXTRA,COLLATION_NAME", "TABLE_NAME,ORDINAL_POSITION"),
        ("STATISTICS", "TABLE_NAME,INDEX_NAME,NON_UNIQUE,SEQ_IN_INDEX,COLUMN_NAME,SUB_PART,INDEX_TYPE", "TABLE_NAME,INDEX_NAME,SEQ_IN_INDEX"),
        ("TABLE_CONSTRAINTS", "TABLE_NAME,CONSTRAINT_NAME,CONSTRAINT_TYPE,ENFORCED", "TABLE_NAME,CONSTRAINT_NAME"),
        ("KEY_COLUMN_USAGE", "TABLE_NAME,CONSTRAINT_NAME,ORDINAL_POSITION,COLUMN_NAME,REFERENCED_TABLE_NAME,REFERENCED_COLUMN_NAME", "TABLE_NAME,CONSTRAINT_NAME,ORDINAL_POSITION"),
    ]
    if migration_comparison:
        # ALTER may append a column rather than placing it at the fresh DDL ordinal.
        # Compare by name; retain composite index and FK ordinal positions.
        queries[1] = ("COLUMNS", "TABLE_NAME,COLUMN_NAME,COLUMN_TYPE,IS_NULLABLE,COLUMN_DEFAULT,EXTRA,COLLATION_NAME", "TABLE_NAME,COLUMN_NAME")
    exclude = " AND TABLE_NAME<>'investsmart_migrations'" if migration_comparison else ""
    chunks = [sql(f"SELECT {cols} FROM information_schema.{table} WHERE TABLE_SCHEMA='{db}'{exclude} ORDER BY {order};") for table, cols, order in queries]
    chunks.append(sql(f"SELECT CONSTRAINT_NAME,CHECK_CLAUSE FROM information_schema.CHECK_CONSTRAINTS WHERE CONSTRAINT_SCHEMA='{db}' ORDER BY CONSTRAINT_NAME;"))
    chunks.append(sql(f"SELECT CONSTRAINT_NAME,TABLE_NAME,REFERENCED_TABLE_NAME,UPDATE_RULE,DELETE_RULE FROM information_schema.REFERENTIAL_CONSTRAINTS WHERE CONSTRAINT_SCHEMA='{db}' ORDER BY TABLE_NAME,CONSTRAINT_NAME;"))
    return b"\n-- section --\n".join(chunks)

def tables(db):
    return sql(f"SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA='{db}' AND TABLE_TYPE='BASE TABLE' ORDER BY TABLE_NAME;").decode().splitlines()

def dump(db, data_only=False):
    options = ["--single-transaction", "--no-tablespaces", "--set-gtid-purged=OFF",
               "--skip-comments", "--skip-dump-date", "--hex-blob"]
    if data_only:
        options += ["--no-create-info", "--skip-triggers", "--skip-extended-insert", "--order-by-primary"]
    return docker("exec", NAME, "sh", "-c",
                  'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -uroot --default-character-set=utf8mb4 "$@"', "sh", *options, db)

def legacy_dump_row(line, suffix_count):
    if not suffix_count:
        return line
    suffix = b",NULL" * suffix_count + b");"
    if not line.endswith(suffix):
        raise RuntimeError("Managed upgrade populated a historical nullable provenance column")
    return line[:-len(suffix)] + b");"

def legacy_column_order(db, table):
    if not re.fullmatch(r"[a-zA-Z0-9_]+", table):
        raise RuntimeError("Unexpected table name")
    return sql(f"SELECT COLUMN_NAME FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='{db}' AND TABLE_NAME='{table}' ORDER BY ORDINAL_POSITION;").decode().splitlines()

def data_fingerprint(db, selected=None, *, legacy_suffixes=None):
    # Sort single-row INSERT statements to avoid storage-order differences for tables without PKs.
    # Only the managed historical comparison may remove verified appended NULL provenance fields.
    rows = []
    for line in dump(db, True).splitlines():
        if not line.startswith(b"INSERT INTO "):
            continue
        table = line.split(b"`", 2)[1].decode()
        if selected is not None and table not in selected:
            continue
        rows.append(legacy_dump_row(line, (legacy_suffixes or {}).get(table, 0)))
    rows.sort()
    counts = {}
    for table in tables(db):
        if selected is not None and table not in selected:
            continue
        if not re.fullmatch(r"[a-zA-Z0-9_]+", table):
            raise RuntimeError("Unexpected table name")
        counts[table] = int(sql(f"SELECT COUNT(*) FROM `{table}`;", db))
    if sum(counts.values()) != len(rows):
        raise RuntimeError("Dump row count does not match table counts")
    return {"counts": counts, "sha256": hashlib.sha256(b"\n".join(rows)).hexdigest()}

def initialize(db, baseline):
    sql(f"CREATE DATABASE {db};")
    sql((ROOT / "deploy/mysql-init/001-app-schema.sql").read_bytes(), db)
    sql((ROOT / baseline).read_bytes(), db)

def forward_migrations(port, env):
    # Historical baseline from d667858d7830ac6d023ff05677bd55dc099146b8.
    # The fixture is an exact tracked SQL blob, never an operator database.
    baseline = ROOT / "scripts/fixtures/core-pre-v3-security-schema.sql"
    assert run(["git","hash-object",str(baseline)]).decode().strip() == "0c90bfa6d765a91cfcbcd791f8f817fb8b89ad34"
    assert run(["git","hash-object","deploy/mysql-init/001-app-schema.sql"]).decode().strip() == "db30c9e1e264dcd918291372a7d18c482bb50285"
    initialize(MIGRATED, str(baseline.relative_to(ROOT)))
    sql((ROOT / "deploy/smoke/fixture.sql").read_bytes(), MIGRATED)
    legacy_tables = set(tables(MIGRATED))
    before = data_fingerprint(MIGRATED, legacy_tables)
    # These two forward migrations add nullable provenance, intentionally not backfilled.
    # Preserve all original dump bytes and verify the exact appended column identities/order.
    nullable_additions = {"paper_tickets": ["original_validity"],
                          "option_orders": ["expiry_close_basis", "expiry_cost_basis"]}
    old_columns = {table: legacy_column_order(MIGRATED, table) for table in nullable_additions}
    for table, additions in nullable_additions.items():
        if not old_columns[table] or not before["counts"].get(table) or any(c in old_columns[table] for c in additions):
            raise RuntimeError("Expected populated pre-provenance historical fixture: " + table)
    ordered = ["20261127_reporting_period_indexes.sql","20261129_amo_queue.sql","20261130_amo_expiry_index.sql","20261130_amo_listing_eligibility.sql","20261202_amo_listing_observations.sql","20261202_amo_contract_terms.sql","20261207_basket_orders.sql","20261207_price_alerts.sql","20261207_futures_positions.sql","20261207_futures_marks.sql","20261207_futures_terminal_closures.sql","20261207_secured_put_openings.sql","20261207_share_collateral.sql","20261207_covered_call_openings.sql","20261207_secured_option_closures.sql","20261207_secured_option_expiries.sql","20261207_secured_option_assignments.sql","20261208_futures_decision_provenance.sql","20261208_futures_event_review_marker.sql","20261208_paper_fund_executions.sql","20261208_paper_sip_schedules.sql","20261208_paper_sip_z_fund_owner.sql","20261208_paper_listed_executions.sql","20261208_paper_listed_z_identity_mutex.sql","20261208_paper_listed_zz_pending.sql","20261208_paper_listed_zzz_pending_origin.sql","20261208_paper_listed_zzzz_pending_sales.sql","20261208_paper_listed_zzzzz_bond_coupons.sql","20261208_paper_listed_zzzzzz_bond_redemptions.sql","20261214_paper_original_validity.sql","20261215_option_expiry_basis.sql","20261216_local_futures_limits.sql"]
    directory = ROOT / "src/main/resources/db/migrations"
    expected = {p.name for p in directory.glob("*.sql") if p.name[:8] >= "20261127"}
    if set(ordered) != expected or len(ordered) != len(expected):
        raise RuntimeError("Explicit migration order must cover every V3 migration exactly once")
    # Exercise the actual managed ledger, not a substitute SQL runner.
    sql(f"GRANT ALL PRIVILEGES ON {MIGRATED}.* TO '{APP_USER}'@'%';")
    cp_file = ROOT / "target/core-migration-classpath.txt"
    run([*MAVEN,"-B","-ntp","dependency:build-classpath","-DincludeScope=runtime",
         "-Dmdep.outputFile="+str(cp_file)], env=env, timeout=300, visible=True)
    cp = str(ROOT / "target/classes")+os.pathsep+cp_file.read_text().strip()
    migration_env = dict(env, DB_URL=f"jdbc:mysql://127.0.0.1:{port}/{MIGRATED}?allowPublicKeyRetrieval=true&useSSL=false",
                         DB_USERNAME=APP_USER, DB_PASSWORD=APP_PASSWORD)
    command = ["java","-cp",cp,"com.example.investsmart.deployment.MigrationLedger"]
    for name in ordered:
        run(command+["--apply",name,"--backup-confirmed","--writes-stopped"], env=migration_env)
    def ledger():
        return sql("SELECT version_name,checksum_sha256,state FROM investsmart_migrations ORDER BY version_name;", MIGRATED)
    expected_ledger = "".join(f"{name}\t{hashlib.sha256((directory/name).read_text().replace(chr(13)+chr(10),chr(10)).encode()).hexdigest()}\tAPPLIED\n" for name in sorted(ordered)).encode()
    if ledger() != expected_ledger:
        raise RuntimeError("Managed ledger exact version/checksum/state mismatch")
    fresh_metadata = schema(DB, migration_comparison=True)
    migrated_metadata = schema(MIGRATED, migration_comparison=True)
    if fresh_metadata != migrated_metadata:
        # Only structural metadata from disposable synthetic schemas; no rows or credentials.
        diff = list(difflib.unified_diff(fresh_metadata.decode().splitlines(),
                    migrated_metadata.decode().splitlines(), fromfile="fresh", tofile="managed", n=1))
        print("Managed schema mismatch (first 120 metadata diff lines):", flush=True)
        for line in diff[:120]:
            print(line, flush=True)
        print(f"Total metadata diff lines: {len(diff)}", flush=True)
        raise RuntimeError("Managed upgrade and fresh schema differ")
    for table, additions in nullable_additions.items():
        if legacy_column_order(MIGRATED, table) != old_columns[table] + additions:
            raise RuntimeError("Unexpected managed historical column order: " + table)
    if data_fingerprint(MIGRATED, legacy_tables,
                        legacy_suffixes={table: len(columns) for table, columns in nullable_additions.items()}) != before:
        raise RuntimeError("Managed upgrade changed retained legacy rows")
    after = data_fingerprint(MIGRATED)
    for name in ordered:
        output = run(command+["--apply",name,"--backup-confirmed","--writes-stopped"], env=migration_env)
        if b"already recorded; skipped." not in output:
            raise RuntimeError("Managed migration replay was not skipped")
    if data_fingerprint(MIGRATED) != after or ledger() != expected_ledger:
        raise RuntimeError("Migration replay changed rows or ledger")
    return {"status":"PASS","historicalBaseline":"d667858d7830ac6d023ff05677bd55dc099146b8",
            "applied":len(ordered),"replaySkipped":len(ordered),"legacyTables":len(legacy_tables),
            "legacyRowSha256":before["sha256"],"ledgerSha256":hashlib.sha256(expected_ledger).hexdigest(),
            "metadataParity":"PASS","retainedLegacyRows":"PASS","legacyNullableColumns":nullable_additions,"replay":"PASS"}

def cleanup():
    if docker("ps", "-a", "--filter", "name=^/"+NAME+"$", "--format", "{{.Names}}").decode().strip() == NAME:
        labels = json.loads(docker("inspect", "--format", "{{json .Config.Labels}}", NAME))
        if labels.get("investsmart.scope") != "full-schema-synthetic":
            raise RuntimeError("Refusing cleanup of an unrecognized container")
        # Preserve anonymous volumes: this runner never deletes Docker volumes.
        docker("rm", "-f", NAME)


def main():
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.unlink(missing_ok=True)
    try:
        env = {**isolated_environment(os.environ), "MYSQL_ROOT_PASSWORD": ROOT_PASSWORD, "MYSQL_PASSWORD": APP_PASSWORD,
               "MYSQL_USER": APP_USER, "MYSQL_DATABASE": DB}
        docker("run", "--detach", "--name", NAME, "--label", LABEL, "--publish", "127.0.0.1::3306",
               "-e", "MYSQL_ROOT_PASSWORD", "-e", "MYSQL_PASSWORD", "-e", "MYSQL_USER",
               "-e", "MYSQL_DATABASE", "mysql:8.4", env=env, timeout=300)
        ready()
        # MySQL stores literal introducers in CHECK metadata using the DDL session encoding.
        # Match the JDBC migration client without rewriting or normalizing any CHECK clause.
        if sql("SELECT @@character_set_client, @@character_set_connection;").strip() != b"utf8mb4\tutf8mb4":
            raise RuntimeError("Isolated SQL client must use utf8mb4")
        sql((ROOT / "deploy/mysql-init/001-app-schema.sql").read_bytes(), DB)
        sql((ROOT / "deploy/mysql-init/002-security-schema.sql").read_bytes(), DB)
        initialize(RUNTIME, "src/main/resources/db/security-schema.sql")
        baseline_schema = schema(DB)
        if not baseline_schema or baseline_schema != schema(RUNTIME):
            raise RuntimeError("Fresh and runtime full-schema metadata differ")
        required = {"users", "holdings", "orders", "settlement_accounts", "paper_tickets",
                    "paper_fund_executions", "paper_sip_schedules", "paper_listed_pending"}
        if not required.issubset(tables(DB)):
            raise RuntimeError("Missing core baseline tables")
        binding = docker("port", NAME, "3306/tcp").decode().strip()
        match = re.fullmatch(r"127\.0\.0\.1:([0-9]+)", binding)
        if not match or not 0 < int(match[1]) <= 65535:
            raise RuntimeError("Expected exactly one loopback database binding")
        test_env = isolated_environment(os.environ)
        for key in ["V2_TEST_DB_URL", "V2_TEST_DB_USERNAME", "V2_TEST_DB_PASSWORD", "V2_LOAD_TEST"]:
            test_env.pop(key, None)
        test_env.update(V2_TEST_DB_URL=f"jdbc:mysql://127.0.0.1:{match[1]}/{DB}?allowPublicKeyRetrieval=true&useSSL=false",
                        V2_TEST_DB_USERNAME=APP_USER, V2_TEST_DB_PASSWORD=APP_PASSWORD)
        run([*MAVEN, "-B", "-ntp", "-Dspring.profiles.active=test", "-Dtest=MySqlReleaseTests", "test"],
            env=test_env, timeout=600, visible=True)
        report = ROOT / "target/surefire-reports/TEST-com.example.investsmart.deployment.MySqlReleaseTests.xml"
        totals = {k:int(ET.parse(report).getroot().attrib[k]) for k in ("tests","failures","errors","skipped")}
        if totals != dict(tests=6, failures=0, errors=0, skipped=0):
            raise RuntimeError("Expected six actual legacy MySQL tests without skips")
        run([*MAVEN, "-B", "-ntp", "-Dspring.profiles.active=test", "-Dtest=MfaReplacementMySqlTests", "test"],
            env=test_env, timeout=600, visible=True)
        mfa_report = ROOT / "target/surefire-reports/TEST-com.example.investsmart.deployment.MfaReplacementMySqlTests.xml"
        mfa_totals = {k:int(ET.parse(mfa_report).getroot().attrib[k]) for k in ("tests","failures","errors","skipped")}
        if mfa_totals != dict(tests=1, failures=0, errors=0, skipped=0):
            raise RuntimeError("Expected actual MySQL owner MFA concurrency and rollback test without skips")
        migration_evidence = forward_migrations(match[1], test_env)
        # Populate independent synthetic retention rows; no production records or real data.
        sql((ROOT / "deploy/smoke/fixture.sql").read_bytes(), DB)
        sql((ROOT / "scripts/fixtures/core-retained-v3.sql").read_bytes(), DB)
        before = data_fingerprint(DB)
        for table in required:
            if before["counts"].get(table,0) < 1:
                raise RuntimeError("Missing populated retention fixture: "+table)
        original_dump = dump(DB)
        sql(f"CREATE DATABASE {RESTORE};")
        sql(original_dump, RESTORE)
        if schema(RESTORE) != baseline_schema or data_fingerprint(RESTORE) != before:
            raise RuntimeError("Restored schema or synthetic retained rows differ")
        docker("restart", NAME)
        ready()
        if schema(DB) != baseline_schema or data_fingerprint(DB) != before:
            raise RuntimeError("Restart changed original schema or retained rows")
        if schema(RESTORE) != baseline_schema or data_fingerprint(RESTORE) != before:
            raise RuntimeError("Restart changed restored schema or retained rows")
        OUT.write_text(json.dumps({"scope":"synthetic complete fresh/runtime baseline, legacy authenticated operations and populated SQL retention fixture; not retained operator data or production certification",
            "mysqlVersion":sql("SELECT VERSION();").decode().strip(), "legacyTests":totals, "ownerMfaTests":mfa_totals,
            "schemaTables":len(tables(DB)), "schemaSha256":hashlib.sha256(baseline_schema).hexdigest(),
            "rowCounts":before["counts"], "rowSha256":before["sha256"],
            "freshRuntimeParity":"PASS","dumpRestore":"PASS","restartOriginalAndRestore":"PASS","managedUpgrade":migration_evidence}, indent=2)+"\n")
        print("PASS: complete schema, six MySQL tests, populated synthetic dump/restore and restart")
    finally:
        cleanup()

if __name__ == "__main__":
    main()
