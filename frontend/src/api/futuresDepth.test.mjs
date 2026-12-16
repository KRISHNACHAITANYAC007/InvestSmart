import test from "node:test";
import assert from "node:assert/strict";
import {depthForContract} from "./futuresDepth.mjs";
const key="NSE_FO|123";
const snapshot={instrumentKey:key,executable:false,exchangeBookAt:null,status:"BOOK_FRESHNESS_UNVERIFIED",bids:[{price:100,quantity:2}],asks:[{price:101,quantity:3}]};
test("only the selected contract's non-executable snapshot is eligible",()=>{
    assert.equal(depthForContract(snapshot,key),snapshot);
    assert.equal(depthForContract(snapshot,"NSE_FO|456"),null);
    assert.equal(depthForContract(snapshot,null),null);
    assert.equal(depthForContract(null,key),null);
});
test("reject executable, unknown or falsely fresh depth",()=>{
    for(const change of [{executable:true},{exchangeBookAt:"2026-12-16T05:00:00Z"},{status:"LIVE"},{bids:Array(6).fill(snapshot.bids[0])},{asks:[]}])
        assert.equal(depthForContract({...snapshot,...change},key),null);
});
test("stale responses never expose levels",()=>{
    const stale={...snapshot,status:"STALE_PROVIDER_RESPONSE",bids:[],asks:[]};
    assert.equal(depthForContract(stale,key),stale);
    assert.equal(depthForContract({...stale,bids:snapshot.bids},key),null);
});
