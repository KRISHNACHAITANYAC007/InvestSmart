import test from "node:test";
import assert from "node:assert/strict";
import {validPaperActivity} from "./paperActivity.js";
import {createOwnedSnapshotLoader} from "./ownedSnapshot.js";
const saved=(status="PENDING")=>({summary:{reserved:100,principal:0,interest:0,fees:0,value:null},orders:[{id:"ticket",status}],positions:[],intradayPositions:[],fills:[]});
test("paper activity requires the complete saved envelope, including empty collections",()=>{
    assert.equal(validPaperActivity(saved()),true);
    assert.equal(validPaperActivity({...saved(),orders:[]}),true);
    assert.equal(validPaperActivity({...saved(),intradayPositions:undefined}),false);
    assert.equal(validPaperActivity({...saved(),orders:[null]}),false);
    assert.equal(validPaperActivity({...saved(),summary:{reserved:100}}),false);
});
test("paper mutation invalidation refuses delayed pending evidence and recovers saved terminal activity",async()=>{
    let state,resolveOld;
    const old=new Promise(resolve=>{resolveOld=resolve;});
    const reads=[Promise.resolve({data:saved()}),old,Promise.reject(new Error("unavailable")),Promise.resolve({data:saved("CANCELLED")})];
    // Attach a rejection handler immediately, before the delayed read is resolved.
    reads[2].catch(()=>{});
    const loader=createOwnedSnapshotLoader({get:()=>reads.shift()},"/orders/paper",validPaperActivity,value=>{state=value;});
    await loader.reload();assert.equal(state.value.orders[0].status,"PENDING");
    const stale=loader.reload();loader.clear();
    resolveOld({data:saved()});await stale;assert.equal(state.value,null);
    await loader.reload();assert.equal(state.failed,true);assert.equal(state.value,null);
    await loader.reload();assert.equal(state.value.orders[0].status,"CANCELLED");
    loader.dispose();
});
