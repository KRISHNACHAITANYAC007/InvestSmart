import test from 'node:test';
import assert from 'node:assert/strict';
import {validFuturesOpeningIntent,validFuturesOpening} from './futuresOpeningContract.js';
const intent={requestId:'future-request-0001',contractKey:'NSE_FO|123',side:'LONG',units:'10'};
const result={requestId:intent.requestId,entryPrice:'100.00',initialMargin:'600.00',openingFee:'2.00',openedDate:'2026-12-08',
    detail:{position:{id:'00000000-0000-4000-8000-000000000001',contractKey:intent.contractKey,side:'LONG',units:10,expiry:'2026-12-18',state:'OPEN',
        reservedMargin:'600.00',postedVariation:'0.00',recordedFees:'2.00',postedVariationLessFees:'-2.00'},marks:[],closure:null,completeFinancialHistory:false,limitation:'Saved evidence only'}};
test('paper futures intent accepts only canonical string units and identity',()=>{
    assert.equal(validFuturesOpeningIntent(intent),true);
    for(const invalid of [{...intent,units:10},{...intent,units:'010'},{...intent,units:'1000001'},{...intent,price:'1.00'},{...intent,side:'BUY'},{...intent,requestId:'UPPERCASE-REQUEST'}])assert.equal(validFuturesOpeningIntent(invalid),false);
});
test('saved opening verifies same intent and exact opening evidence',()=>{
    assert.equal(validFuturesOpening(result,intent.requestId,intent),true);
    assert.equal(validFuturesOpening(result,intent.requestId,{...intent,side:'SHORT'}),false);
    for(const invalid of [{...result,initialMargin:'599.00'},{...result,openingFee:'1.00'},{...result,openedDate:'2026-12-18'},{...result,entryPrice:100}])assert.equal(validFuturesOpening(invalid,intent.requestId),false);
});
test('saved opening verifies marked price variation and fees',()=>{
    const marked=structuredClone(result);
    marked.detail.marks=[{date:'2026-12-08',price:'110.00',variation:'100.00',fee:'1.00',marginAfter:'600.00',state:'OPEN'}];
    Object.assign(marked.detail.position,{postedVariation:'100.00',recordedFees:'3.00',postedVariationLessFees:'97.00'});
    assert.equal(validFuturesOpening(marked,intent.requestId),true);
    assert.equal(validFuturesOpening({...marked,entryPrice:'101.00'},intent.requestId),false);
});
