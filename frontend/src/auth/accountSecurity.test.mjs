import test from "node:test";
import assert from "node:assert/strict";
import { trustedDeviceEligible, loadTrustedDevice } from "./accountSecurity.js";
test("only verified regular users are eligible", () => {
    for (const user of [null, {}, {role:"ADMIN",emailVerified:true}, {role:"USER",emailVerified:false}, {role:"OTHER",emailVerified:true}]) assert.equal(trustedDeviceEligible(user),false);
    assert.equal(trustedDeviceEligible({role:"USER",emailVerified:true}),true);
});
test("administrator never calls the passkey endpoint or platform probe", async () => {
    const forbidden = () => assert.fail("administrator must not request regular-user passkeys");
    await loadTrustedDevice(false,{get:forbidden},forbidden,new AbortController().signal,{setPasskeys:forbidden,setPlatformAvailable:forbidden,onError:forbidden});
});
test("regular user receives the passkey settings and platform capability", async () => {
    const calls=[]; const signal=new AbortController().signal;
    await loadTrustedDevice(true,{get:async (path,options)=>{assert.equal(options.signal,signal); calls.push(path);return {data:[{id:"synthetic"}]};}},async()=>true,signal,{setPasskeys:data=>calls.push(data),setPlatformAvailable:value=>calls.push(value),onError:()=>assert.fail()});
    assert.deepEqual(calls,["/auth/passkeys",[{id:"synthetic"}],true]);
});
test("aborted settings cannot update a subsequent account", async () => {
    const controller=new AbortController(); let resolve;
    const pending=new Promise(r=>{resolve=r;});
    const forbidden=()=>assert.fail("retired account updated");
    const work=loadTrustedDevice(true,{get:()=>pending},()=>pending,controller.signal,{setPasskeys:forbidden,setPlatformAvailable:forbidden,onError:forbidden});
    controller.abort();resolve({data:[]});await work;
});
