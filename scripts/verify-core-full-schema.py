"""Full fresh/runtime MySQL baseline and synthetic retention acceptance. No operator DB inputs."""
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
OUT = ROOT / "target" / "core-full-schema-evidence.json"
NAME = "investsmart-core-schema-" + secrets.token_hex(8)
ROOT_PASSWORD = secrets.token_hex(32)
APP_PASSWORD = secrets.token_hex(32)
APP_USER = "release_fixture"

def run(args, *, data=None, env=None, timeout=180, visible=False):
    result = subprocess.run(args, input=data, stdout=None if visible else subprocess.PIPE,
                            stderr=None if visible else subprocess.PIPE, env=env,
                            cwd=ROOT, timeout=timeout, check=False)
    if result.returncode:
        raise RuntimeError(f"Isolated step failed: {args[0]} {args[1]} ({result.returncode})")
    return result.stdout or b""

def docker(*args, **kwargs):
    return run(["docker", *args], **kwargs)

def sql(query, db=None):
    command = ["exec", "-i", NAME, "sh", "-c",
               'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot --batch --skip-column-names "$@"', "sh"]
    if db:
        if db not in {DB, RUNTIME, RESTORE}:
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

def schema(db):
    # Compare structural metadata, not mutable statistics, timestamps or auto-increment counters.
    queries = [
        ("TABLES", "TABLE_NAME,ENGINE,TABLE_COLLATION", "TABLE_NAME"),
        ("COLUMNS", "TABLE_NAME,ORDINAL_POSITION,COLUMN_NAME,COLUMN_TYPE,IS_NULLABLE,COLUMN_DEFAULT,EXTRA,COLLATION_NAME", "TABLE_NAME,ORDINAL_POSITION"),
        ("STATISTICS", "TABLE_NAME,INDEX_NAME,NON_UNIQUE,SEQ_IN_INDEX,COLUMN_NAME,SUB_PART,INDEX_TYPE", "TABLE_NAME,INDEX_NAME,SEQ_IN_INDEX"),
        ("TABLE_CONSTRAINTS", "TABLE_NAME,CONSTRAINT_NAME,CONSTRAINT_TYPE,ENFORCED", "TABLE_NAME,CONSTRAINT_NAME"),
        ("KEY_COLUMN_USAGE", "TABLE_NAME,CONSTRAINT_NAME,ORDINAL_POSITION,COLUMN_NAME,REFERENCED_TABLE_NAME,REFERENCED_COLUMN_NAME", "TABLE_NAME,CONSTRAINT_NAME,ORDINAL_POSITION"),
    ]
    chunks = [sql(f"SELECT {cols} FROM information_schema.{table} WHERE TABLE_SCHEMA='{db}' ORDER BY {order};") for table, cols, order in queries]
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
                  'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -uroot "$@"', "sh", *options, db)

def data_fingerprint(db):
    # Sort single-row INSERT statements to avoid storage-order differences for tables without PKs.
    rows = sorted(line for line in dump(db, True).splitlines() if line.startswith(b"INSERT INTO "))
    counts = {}
    for table in tables(db):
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

def main():
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.unlink(missing_ok=True)
    try:
        env = {**os.environ, "MYSQL_ROOT_PASSWORD": ROOT_PASSWORD, "MYSQL_PASSWORD": APP_PASSWORD,
               "MYSQL_USER": APP_USER, "MYSQL_DATABASE": DB}
        docker("run", "--detach", "--name", NAME, "--publish", "127.0.0.1::3306",
               "-e", "MYSQL_ROOT_PASSWORD", "-e", "MYSQL_PASSWORD", "-e", "MYSQL_USER",
               "-e", "MYSQL_DATABASE", "mysql:8.4", env=env, timeout=300)
        ready()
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
        test_env = dict(os.environ)
        for key in ["V2_TEST_DB_URL", "V2_TEST_DB_USERNAME", "V2_TEST_DB_PASSWORD", "V2_LOAD_TEST"]:
            test_env.pop(key, None)
        test_env.update(V2_TEST_DB_URL=f"jdbc:mysql://127.0.0.1:{match[1]}/{DB}?allowPublicKeyRetrieval=true&useSSL=false",
                        V2_TEST_DB_USERNAME=APP_USER, V2_TEST_DB_PASSWORD=APP_PASSWORD)
        run(["mvn", "-B", "-ntp", "-Dspring.profiles.active=test", "-Dtest=MySqlReleaseTests", "test"],
            env=test_env, timeout=600, visible=True)
        report = ROOT / "target/surefire-reports/TEST-com.example.investsmart.deployment.MySqlReleaseTests.xml"
        totals = {k:int(ET.parse(report).getroot().attrib[k]) for k in ("tests","failures","errors","skipped")}
        if totals != dict(tests=6, failures=0, errors=0, skipped=0):
            raise RuntimeError("Expected six actual legacy MySQL tests without skips")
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
            "mysqlVersion":sql("SELECT VERSION();").decode().strip(), "legacyTests":totals,
            "schemaTables":len(tables(DB)), "schemaSha256":hashlib.sha256(baseline_schema).hexdigest(),
            "rowCounts":before["counts"], "rowSha256":before["sha256"],
            "freshRuntimeParity":"PASS","dumpRestore":"PASS","restartOriginalAndRestore":"PASS"}, indent=2)+"\n")
        print("PASS: complete schema, six MySQL tests, populated synthetic dump/restore and restart")
    finally:
        if docker("ps", "-a", "--filter", "name=^/"+NAME+"$", "--format", "{{.Names}}").decode().strip() == NAME:
            docker("rm", "-f", "-v", NAME)

if __name__ == "__main__":
    main()
