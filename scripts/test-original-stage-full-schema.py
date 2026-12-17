"""Full tracked-schema, isolated MySQL stage rehearsal; strictly synthetic CI only."""
import hashlib
import hmac
import importlib.util
import os
from pathlib import Path
import re
import subprocess
import time

ROOT=Path(__file__).resolve().parent.parent
spec=importlib.util.spec_from_file_location("representative", ROOT/"scripts/test-original-stage-synthetic.py")
base=importlib.util.module_from_spec(spec)
spec.loader.exec_module(base)
stage,ref,container=base.stage,base.ref,base.container
old,new=base.old,base.new
token,other=base.token,base.other
phone_token="C"*42+"A"
phone_old="D"*42+"A"
def fp(value,key):
    return hmac.new(hashlib.sha256(key.encode()).digest(),value.encode(),hashlib.sha256).hexdigest()
def sql(text,db=None):
    if db not in (None,stage,ref): raise ValueError("Unexpected schema")
    args=["docker","exec","-i",container,"sh","-c",'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot --default-character-set=utf8mb4 --batch --skip-column-names "$@"',"sh"]
    if db: args.append(db)
    return subprocess.check_output(args,input=text.encode() if isinstance(text,str) else text).decode().strip()
def dump(db):
    assert db in (stage,ref)
    return subprocess.check_output(["docker","exec",container,"sh","-c",
        'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -uroot --default-character-set=utf8mb4 --single-transaction --no-tablespaces --set-gtid-purged=OFF --skip-comments --skip-dump-date --hex-blob --skip-extended-insert --order-by-primary "$@"',"sh",db])
def restore(db,payload):
    assert db in (stage,ref)
    sql(f"CREATE DATABASE {db} CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;")
    sql(payload,db)
def tables(db):
    return set(sql(f"SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA='{db}' AND TABLE_TYPE='BASE TABLE'").splitlines())
def run(*args,**kwargs):
    base.run(*args,**kwargs)
def wait_ready():
    for attempt in range(60):
        try:
            if sql("SELECT VERSION();")==os.environ["SEC03_STAGE_SERVER_VERSION"]: return
        except subprocess.CalledProcessError: pass
        time.sleep(2)
    raise AssertionError("MySQL restart unavailable")

def seed():
    app=(ROOT/"deploy/mysql-init/001-app-schema.sql").read_text()
    security=(ROOT/"deploy/mysql-init/002-security-schema.sql").read_text()
    expected=set(re.findall(r"CREATE TABLE (?:IF NOT EXISTS )?([a-zA-Z0-9_]+)",app+security,re.I))
    assert len(expected)==77
    assert sql("SELECT VERSION();")==os.environ["SEC03_STAGE_SERVER_VERSION"]
    sql(f"CREATE DATABASE {ref} CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;")
    sql(app,ref);sql(security,ref)
    assert tables(ref)==expected
    for fixture in ("deploy/smoke/fixture.sql","scripts/fixtures/core-retained-v3.sql"):
        sql((ROOT/fixture).read_bytes(),ref)
    cipher=subprocess.check_output(["java","-cp",os.environ["STAGE_CLASSPATH"],"StageSyntheticCipher"]).decode().strip()
    sql(f"""
INSERT INTO users(id,name,email,password,role,virtual_balance,email_verified,account_status)
 VALUES(91003,'Synthetic owner','stage-owner@example.invalid','not-a-login-password','ADMIN',0,TRUE,'ACTIVE');
INSERT INTO owner_admin(singleton_id,user_id) VALUES(1,91003);
INSERT INTO admin_credentials(user_id,secret_cipher,last_step,recovery_hashes) VALUES(91003,'{cipher}',123,'{fp(other,old)}');
INSERT INTO phone_credentials(user_id,credential_hash,credential_id,user_handle,public_key_cose,signature_count,secret_cipher,last_step,recovery_hashes,ready,created_at)
 VALUES(91001,'{fp("synthetic-phone",old)}','synthetic-phone','{"B"*42+"A"}','synthetic-public-key',7,'{cipher}',123,'{fp(phone_old,old)}',TRUE,NOW());
INSERT INTO passkey_credentials(credential_hash,credential_id,user_id,user_handle,public_key_cose,signature_count,created_at)
 VALUES('{fp("synthetic-passkey",old)}','synthetic-passkey',91002,'{"A"*43}','synthetic-public-key',4,NOW());
INSERT INTO mail_outbox(id,recipient,subject_line,body_cipher,created_at) VALUES(91001,'fixture@example.invalid','synthetic','{cipher}',NOW());
INSERT INTO auth_actions(token_hash,user_id,purpose,expires_at,payload) VALUES(REPEAT('a',64),91003,'MFA_LOGIN',DATE_ADD(NOW(),INTERVAL 1 HOUR),'{cipher}');
INSERT INTO phone_actions(token_hash,user_id,purpose,payload,expires_at) VALUES(REPEAT('b',64),91001,'SYNTHETIC','{cipher}',DATE_ADD(NOW(),INTERVAL 1 HOUR));
INSERT INTO passkey_challenges(challenge_hash,user_id,session_id,purpose,request_cipher,expires_at)
 VALUES(REPEAT('c',64),91002,'synthetic-session','SYNTHETIC','{cipher}',DATE_ADD(NOW(),INTERVAL 1 HOUR));
INSERT INTO phone_sessions(id_hash,user_id,credential_hash,expires_at)
 VALUES(REPEAT('d',64),91001,'{fp("synthetic-phone",old)}',DATE_ADD(NOW(),INTERVAL 1 HOUR));
INSERT INTO trusted_device_locks(session_id,locked_at) VALUES('synthetic-session',NOW());
INSERT INTO security_events(id,occurred_at,event_type,user_id,subject_key,source_key) VALUES(91001,NOW(),'SYNTHETIC',91003,REPEAT('e',64),REPEAT('f',64));
INSERT INTO security_alerts(id,rule_name,subject_key,user_id,severity,status,occurrences,first_at,last_at)
 VALUES(91001,'SYNTHETIC',REPEAT('e',64),91003,'LOW','OPEN',1,NOW(),NOW());
INSERT INTO admin_audit(id,occurred_at,actor_id,target_id,action_name,reason)
 VALUES(91001,NOW(),91003,91001,'SYNTHETIC','synthetic preserved history');
""",ref)
    backup=dump(ref)
    path=ROOT/"target/full-stage-synthetic-backup.sql"
    path.write_bytes(backup)
    # Restore BOTH from the same immutable synthetic backup, rather than independently seeding mutable timestamps.
    sql(f"DROP DATABASE {ref};")
    restore(ref,backup);restore(stage,backup)
    assert tables(stage)==expected==tables(ref)
    assert dump(stage)==backup==dump(ref)
    sql((ROOT/"scripts/security_rekey_original_stage_epoch.sql").read_text())
    os.environ["SEC03_STAGE_BACKUP_PATH"]=str(path)
    os.environ["SEC03_STAGE_BACKUP_SHA256"]=hashlib.sha256(backup).hexdigest()
    os.environ["SEC03_STAGE_SERVER_UUID"]=sql("SELECT @@server_uuid;")
    print(f"PASS: {len(expected)} full managed tables independently restored, exact canonical dump parity.")
    return backup,len(expected)

def main():
    backup,table_count=seed()
    baseline=dump(stage)
    dry=["--dry-run-original-stage"];execute=["--execute-original-stage"]
    old_prompt=[("Existing key (hidden):",old)]
    approvals=old_prompt+[("Replacement key, at least 32 characters (hidden):",new),
        ("approved backup SHA-256:","APPROVE ORIGINAL STAGE "+os.environ["SEC03_STAGE_BACKUP_SHA256"]),
        ("FRESH STAGE KEY AND CODES ONLY:","FRESH STAGE KEY AND CODES ONLY")]
    creds=approvals+[("admin_credentials user 91003 #1 (hidden):",token),
                     ("phone_credentials user 91001 #1 (hidden):",phone_token)]
    run(dry,old_prompt,"PASS: old-key inventory")
    run(dry,[("Existing key (hidden):","synthetic-wrong-key")],"BLOCKED:",1)
    run(dry,[],"BLOCKED:",1,{"DB_URL":"jdbc:mysql://127.0.0.1:13312/investsmart_rekey_disposable"})
    run(dry,[],"BLOCKED:",1,{"SEC03_STAGE_BACKUP_SHA256":"0"*64})
    run(dry,old_prompt,"BLOCKED:",1,{"SEC03_STAGE_SERVER_UUID":"00000000-0000-0000-0000-000000000000"})
    run(dry,[],"BLOCKED:",1,{"SEC03_STAGE_SERVER_VERSION":"9.7.3"})
    run(dry,[],"BLOCKED:",1,{"SEC03_STAGE_SERVER_VERSION":""})
    wrong_version="8.4.0" if os.environ["SEC03_STAGE_SERVER_VERSION"]=="9.7.2" else "9.7.2"
    run(dry,old_prompt,"BLOCKED:",1,{"SEC03_STAGE_SERVER_VERSION":wrong_version})
    assert dump(stage)==baseline and dump(ref)==backup
    sql(f"CREATE PROCEDURE {ref}.stage_forbidden() SELECT 1;")
    run(dry,old_prompt,"BLOCKED:",1)
    sql(f"DROP PROCEDURE {ref}.stage_forbidden;")
    sql(f"CREATE EVENT {ref}.stage_forbidden ON SCHEDULE AT CURRENT_TIMESTAMP + INTERVAL 1 DAY DO SELECT 1;")
    run(dry,old_prompt,"BLOCKED:",1)
    sql(f"DROP EVENT {ref}.stage_forbidden;")
    sql(f"UPDATE {ref}.settlement_accounts SET settled_cash=999.99 WHERE user_id=91002;")
    run(dry,old_prompt,"BLOCKED:",1)
    sql(f"UPDATE {ref}.settlement_accounts SET settled_cash=90 WHERE user_id=91002;")
    assert dump(ref)==backup
    assert dump(stage)==baseline
    run(execute+["--inject-rollback"],creds,"PASS: exact staged injection")
    assert dump(stage)==baseline and dump(ref)==backup
    run(execute,creds+[("COMMIT ORIGINAL STAGE ONLY:","DECLINE")],"BLOCKED:",1)
    assert dump(stage)==baseline and dump(ref)==backup
    run(dry,old_prompt,"PASS: old-key inventory")
    run(execute,creds+[("COMMIT ORIGINAL STAGE ONLY:","COMMIT ORIGINAL STAGE ONLY")],"PASS: original-data staging copy rekey committed")
    committed=dump(stage)
    assert committed!=baseline and dump(ref)==backup
    assert tables(stage)==tables(ref)|{"security_key_epoch"} and len(tables(ref))==table_count
    # Independently compute new fingerprints; old recovery tokens cannot match replacement hashes.
    assert sql("SELECT recovery_hashes FROM admin_credentials",stage)==fp(token,new)
    assert sql("SELECT recovery_hashes FROM phone_credentials",stage)==fp(phone_token,new)
    assert sql("SELECT credential_hash FROM passkey_credentials",stage)==fp("synthetic-passkey",new)
    assert sql("SELECT credential_hash FROM phone_credentials",stage)==fp("synthetic-phone",new)
    assert sql("SELECT user_handle,signature_count FROM passkey_credentials",stage)==("A"*43+"\t4")
    assert sql("SELECT user_handle,signature_count FROM phone_credentials",stage)==("B"*42+"A\t7")
    for query in ("SELECT secret_cipher FROM admin_credentials","SELECT secret_cipher FROM phone_credentials","SELECT body_cipher FROM mail_outbox"):
        value=sql(query,stage)
        subprocess.run(["java","-cp",os.environ["STAGE_CLASSPATH"],"StageSyntheticCipher","--verify-replacement"],input=value.encode(),check=True)
    assert sql("SELECT COUNT(*) FROM auth_sessions WHERE revoked=FALSE",stage)=="0"
    assert sql("SELECT COUNT(*) FROM auth_actions WHERE used=FALSE OR payload IS NOT NULL",stage)=="0"
    assert sql("SELECT COUNT(*) FROM phone_actions WHERE used=FALSE OR payload IS NOT NULL",stage)=="0"
    assert sql("SELECT COUNT(*) FROM passkey_challenges WHERE used=FALSE OR request_cipher<>''",stage)=="0"
    assert sql("SELECT COUNT(*) FROM phone_sessions",stage)=="0"
    assert sql("SELECT COUNT(*) FROM trusted_device_locks",stage)=="0"
    assert sql("SELECT settled_cash FROM settlement_accounts WHERE user_id=91002",stage)=="90.00"
    run(execute,approvals,"PASS: migration already committed")
    run(dry,old_prompt,"BLOCKED:",1)
    assert dump(stage)==committed
    subprocess.run(["docker","restart",container],check=True,stdout=subprocess.DEVNULL)
    wait_ready()
    assert dump(stage)==committed and dump(ref)==backup
    run(execute,approvals,"PASS: migration already committed")
    # Disaster recovery exercises both verified source and committed backup restores; synthetic schema only.
    sql(f"DROP DATABASE {stage};")
    restore(stage,backup)
    sql((ROOT/"scripts/security_rekey_original_stage_epoch.sql").read_text())
    assert dump(stage)==baseline
    run(dry,old_prompt,"PASS: old-key inventory")
    sql(f"DROP DATABASE {stage};")
    restore(stage,committed)
    assert dump(stage)==committed and dump(ref)==backup
    run(execute,approvals,"PASS: migration already committed")
    print("PASS: 20 full-schema invocation checks, 3 independent ciphertext checks, exact rollback/cancel/repeat/restart/disaster-restore parity and retained credentials/ledger.")

if __name__=="__main__": main()
