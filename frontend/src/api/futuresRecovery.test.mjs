import test from "node:test";
import assert from "node:assert/strict";
import {validFuturesRequestId,freshPositionQuote,validLotBatchId,validLotBatchReceipt,validLimitRequestId,validLimitReceipt} from "./futuresRecovery.mjs";
test("recovery identifiers are bounded and cannot inject path separators",()=>{
    assert.equal(validFuturesRequestId("12345678-1234-1234-1234-123456789012"),true);
    for(const v of [null,"short","../1234567890123456","A".repeat(16),"1".repeat(81)])assert.equal(validFuturesRequestId(v),false);
});
test("only a recent selected-contract quote can enable unposted variation or close",()=>{
    const now=Date.parse("2026-12-16T05:00:30Z");
    const quote={instrumentKey:"NSE_FO|123",lastTradeAt:"2026-12-16T04:59:30Z",receivedAt:"2026-12-16T05:00:00Z"};
    assert.equal(freshPositionQuote(quote,quote.instrumentKey,now),true);
    assert.equal(freshPositionQuote(quote,quote.instrumentKey,now+1),false);
    assert.equal(freshPositionQuote(quote,"NSE_FO|456",now),false);
    for(const q of [{...quote,receivedAt:"2026-12-16T05:01:00Z"},{...quote,lastTradeAt:"2026-12-16T05:00:01Z"},{...quote,lastTradeAt:null},null])
        assert.equal(freshPositionQuote(q,quote.instrumentKey,now),false);
});

test("lot batch receipt must contain every distinct expected lot",()=>{
    const id="batch-12345678-1234-1234-1234-123456789012",key="NSE_FO|123";
    const intent={requestId:id,instrumentKey:key,side:"LONG",units:"10"};
    const batch={requestId:id,instrumentKey:key,side:"LONG",units:10,positions:[1,2].map(i=>({id:"position-"+i,requestId:id+"-lot-"+i+"-of-2",instrumentKey:key,side:"LONG",units:5,lotSize:5}))};
    assert.equal(validLotBatchId(id),true);assert.equal(validLotBatchReceipt(batch,id,intent),true);
    assert.equal(validLotBatchReceipt({...batch,positions:[batch.positions[0]]},id,intent),false);
    assert.equal(validLotBatchReceipt({...batch,positions:[batch.positions[0],{...batch.positions[1],id:batch.positions[0].id}]},id,intent),false);
    assert.equal(validLotBatchReceipt(batch,id,{...intent,units:"15"}),false);
});

test("limit receipt cannot claim a fill outside the price limit or without a linked position",()=>{
    const id="limit-12345678-1234-1234-1234-123456789012",key="NSE_FO|123";
    const row={requestId:id,instrumentKey:key,side:"LONG",units:10,lotSize:5,limitPrice:100,status:"PENDING",position:null};
    const pos={requestId:id,instrumentKey:key,side:"LONG",units:10,lotSize:5,entryPrice:99};
    assert.equal(validLimitRequestId(id),true);assert.equal(validLimitReceipt(row,id),true);
    assert.equal(validLimitReceipt({...row,status:"FILLED",position:pos},id),true);
    assert.equal(validLimitReceipt({...row,status:"FILLED",position:{...pos,entryPrice:101}},id),false);
    assert.equal(validLimitReceipt({...row,status:"FILLED"},id),false);
    assert.equal(validLimitReceipt({...row,position:pos},id),false);
});
