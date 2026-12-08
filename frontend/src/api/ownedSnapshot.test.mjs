import test from "node:test";
import assert from "node:assert/strict";
import {createOwnedSnapshotLoader} from "./ownedSnapshot.js";
function deferred(){let resolve,reject;const promise=new Promise((a,b)=>{resolve=a;reject=b;});return {promise,resolve,reject};}
test("clearing actionable owned evidence prevents an old pending read from restoring it",async()=>{
    let state;const old=deferred(),recovery=deferred();
    const reads=[Promise.resolve({data:[{id:1,status:"PENDING"}]}),old.promise,recovery.promise,Promise.resolve({data:[{id:1,status:"CANCELLED"}]})];
    const loader=createOwnedSnapshotLoader({get:()=>reads.shift()},"/orders/conditional",Array.isArray,s=>{state=s;});
    await loader.reload();assert.equal(state.value[0].status,"PENDING");
    const stale=loader.reload();loader.clear();assert.equal(state.value,null);
    const fresh=loader.reload();old.resolve({data:[{id:1,status:"PENDING"}]});await stale;
    assert.equal(state.value,null);
    recovery.reject(Error("offline"));await fresh;
    assert.deepEqual(state,{value:null,loading:false,failed:true});
    await loader.reload();assert.equal(state.value[0].status,"CANCELLED");
    loader.dispose();
});
test("malformed owned evidence fails unavailable; a verified empty result remains distinct",async()=>{
    let state;const late=deferred();
    const reads=[Promise.resolve({data:null}),Promise.resolve({data:[]}),late.promise];
    const loader=createOwnedSnapshotLoader({get:()=>reads.shift()},"/orders/conditional",Array.isArray,s=>{state=s;});
    await loader.reload();assert.equal(state.failed,true);assert.equal(state.value,null);
    await loader.reload();assert.deepEqual(state.value,[]);assert.equal(state.failed,false);
    const work=loader.reload();loader.dispose();late.resolve({data:[{id:1}]});await work;assert.equal(state.value,null);
});
