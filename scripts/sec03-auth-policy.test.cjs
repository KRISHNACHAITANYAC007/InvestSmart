const test=require("node:test"),assert=require("node:assert/strict"),fs=require("node:fs"),path=require("node:path"),crypto=require("node:crypto");
const read=name=>fs.readFileSync(path.join(__dirname,name));
const policy=JSON.parse(read("sec03-auth-table-policy.candidate.json"));
const old=JSON.parse(read("sec03-auth-table-policy.json").toString().replace(/^\uFEFF/,""));
const protectedTables=read("sec03-protected-tables.txt").toString().replace(/^\uFEFF/,"").trim().split(/\r?\n/);
test("candidate preserves exact baseline policy and all 78 table identities",()=>{
 assert.equal(crypto.createHash("sha256").update(read("sec03-auth-table-policy.json")).digest("hex").toUpperCase(),policy.baselinePolicySha256);
 const all=[...protectedTables,...policy.unchanged,...policy.historyInsertOnly,...Object.keys(policy.controlled),policy.alerts.table];
 assert.equal(all.length,78);assert.equal(new Set(all).size,78);
 assert.deepEqual([...all].sort(),[...protectedTables,...Object.keys(old)].sort());
 assert.equal(policy.status,"OWNER_APPROVED_ACTIVE_GRANTS");
});
test("users/mutex/financial data and local mail remain protected",()=>{
 assert.ok(protectedTables.includes("users"));assert.ok(protectedTables.includes("owner_admin"));
 for(const table of ["security_mutex","mail_outbox","mail_action_links","mail_delivery_failures"])assert.ok(policy.unchanged.includes(table));
 for(const table of protectedTables)assert.equal(policy.controlled[table],undefined);
});
test("phone credential identity and recovery custody cannot be changed",()=>{
 const p=policy.controlled.phone_credentials;
 assert.equal(p.insert,false);assert.equal(p.delete,false);
 assert.deepEqual(p.update,["signature_count","last_used_at","last_step"]);
 assert.equal(policy.controlled.phone_actions.delete,false);
 assert.deepEqual(policy.controlled.phone_actions.update,["used","payload"]);
});
test("historical deletion and permanent-credential deletion prohibited",()=>{
 assert.deepEqual(policy.historyInsertOnly,["admin_audit","security_events"]);
 for(const table of ["admin_credentials","passkey_credentials","auth_sessions","auth_actions","passkey_challenges"])assert.equal(policy.controlled[table].delete,false);
 assert.equal(policy.alerts.delete,false);
 assert.deepEqual(policy.alerts.update,["occurrences","last_at","seen","status"]);
});
test("actual Java grant generator exactly matches reviewed column-level policy",()=>{
 const {spawnSync}=require("node:child_process");
 const classes=fs.mkdtempSync(path.join(require("node:os").tmpdir(),"investsmart-grants-"));
 let run;
 try {
  const sources=["SecurityAcceptanceBaseline.java","SecurityAcceptanceAccount.java"].map(name=>path.join(__dirname,name));
  const compile=spawnSync("javac",["--release","21","-d",classes,...sources],{encoding:"utf8",windowsHide:true});
  assert.equal(compile.status,0,compile.stderr);
  run=spawnSync("java",["-cp",classes,"SecurityAcceptanceAccount","--print-grants-v2"],{encoding:"utf8",windowsHide:true});
  assert.equal(run.status,0,run.stderr);
 } finally { fs.rmSync(classes,{recursive:true,force:true}); }
 const target=" TO 'sec03_acceptance'@'%'",schema=" ON investsmart_original_rekey_stage.";
 const expected=["GRANT SELECT, LOCK TABLES ON investsmart_original_rekey_stage.*"+target];
 for(const [table,rule] of Object.entries({...policy.controlled,security_alerts:policy.alerts})){
  const permissions=[];if(rule.insert)permissions.push("INSERT");
  if(rule.update.length)permissions.push("UPDATE ("+rule.update.join(",")+")");
  if(rule.delete)permissions.push("DELETE");
  expected.push("GRANT "+permissions.join(", ")+schema+table+target);
 }
 for(const table of policy.historyInsertOnly)expected.push("GRANT INSERT"+schema+table+target);
 assert.deepEqual(run.stdout.trim().split(/\r?\n/).sort(),expected.sort());
});
