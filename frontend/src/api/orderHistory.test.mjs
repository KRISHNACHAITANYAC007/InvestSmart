import test from "node:test";
import assert from "node:assert/strict";
import {createOrderHistoryLoader} from "./orderHistory.js";
function deferred(){let resolve,reject;const promise=new Promise((a,b)=>{resolve=a;reject=b;});return {promise,resolve,reject};}
test("financial invalidation removes old order history, refuses late reads and recovers exact saved rows",async()=>{
    const older=deferred(),recovery=deferred();let state;
    const reads=[Promise.resolve({data:[{id:1}]}),older.promise,recovery.promise,Promise.resolve({data:[{id:2}]})];
    const signals=[];
    const loader=createOrderHistoryLoader({get:(url,{signal})=>{assert.equal(url,"/orders/me");signals.push(signal);return reads.shift();}},s=>{state=s;});
    await loader.reload();assert.deepEqual(state.orders,[{id:1}]);
    const prior=loader.reload(),fresh=loader.invalidate();
    assert.equal(signals[1].aborted,true);assert.equal(state.orders,null);assert.equal(state.loading,true);
    older.resolve({data:[{id:1}]});await prior;assert.equal(state.orders,null);
    recovery.reject(new Error("network"));await fresh;
    assert.equal(state.orders,null);assert.match(state.error,/unavailable/);assert.equal(state.loading,false);
    await loader.reload();assert.deepEqual(state.orders,[{id:2}]);assert.equal(state.error,"");
    loader.dispose();
});
test("verified empty history differs from invalid payload and disposed reads",async()=>{
    let state;const late=deferred();
    const reads=[Promise.resolve({data:[]}),Promise.resolve({data:null}),late.promise];
    const loader=createOrderHistoryLoader({get:()=>reads.shift()},s=>{state=s;});
    await loader.reload();assert.deepEqual(state.orders,[]);
    await loader.reload();assert.equal(state.orders,null);assert.match(state.error,/unavailable/);
    const work=loader.reload();loader.dispose();late.resolve({data:[{id:3}]});await work;
    assert.equal(state.orders,null);
});
