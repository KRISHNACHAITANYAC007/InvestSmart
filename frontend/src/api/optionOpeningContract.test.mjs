import test from 'node:test';
import assert from 'node:assert/strict';
import {validOptionOpeningIntent,validOptionOpening} from './optionOpeningContract.js';
const intent={requestId:'option-request-0001',contractKey:'NSE_FO|123',kind:'COVERED_CALL',units:'10'};
const result={requestId:intent.requestId,openedDate:'2026-12-08',position:{
    id:'00000000-0000-4000-8000-000000000001',kind:intent.kind,state:'OPEN',contractKey:intent.contractKey,deliverableKey:'NSE_EQ|INE123',units:10,expiry:'2026-12-18',
    strike:'50.00',grossPremium:'20.00',openingFee:'3.00',originalCashCollateral:'25.00',outstandingCashCollateral:'25.00',outstandingShareCollateral:10,
    terminalDate:null,terminalFee:null,buybackCost:null,collateralSpent:null,collateralReleased:null,additionalPaid:null,assignmentNotional:null,assignmentCashReceived:null,
    sharesReleased:0,sharesDelivered:0,sharesReceived:0,netOptionPnl:null,assignmentNetPremium:null}};
test('option intent accepts only secured kind and exact units',()=>{
    assert.equal(validOptionOpeningIntent(intent),true);
    for(const bad of [{...intent,kind:'NAKED_CALL'},{...intent,units:10},{...intent,units:'010'},{...intent,units:'1000001'},{...intent,collateral:'0.00'}])assert.equal(validOptionOpeningIntent(bad),false);
});
test('covered call saved opening must preserve intent and collateral evidence',()=>{
    assert.equal(validOptionOpening(result,intent.requestId,intent.kind,intent),true);
    assert.equal(validOptionOpening(result,intent.requestId,'SECURED_PUT'),false);
    for(const bad of [{...result,openedDate:'2026-12-18'},{...result,position:{...result.position,outstandingShareCollateral:9}},{...result,position:{...result.position,grossPremium:'0.00'}}])assert.equal(validOptionOpening(bad,intent.requestId,intent.kind),false);
});
test('cash-secured put response refuses insufficient cash or pledged shares',()=>{
    const put={...result,position:{...result.position,kind:'SECURED_PUT',originalCashCollateral:'500.00',outstandingCashCollateral:'500.00',outstandingShareCollateral:0}};
    assert.equal(validOptionOpening(put,intent.requestId,'SECURED_PUT',{...intent,kind:'SECURED_PUT'}),true);
    assert.equal(validOptionOpening({...put,position:{...put.position,originalCashCollateral:'499.00',outstandingCashCollateral:'499.00'}},intent.requestId,'SECURED_PUT'),false);
    assert.equal(validOptionOpening({...put,position:{...put.position,outstandingShareCollateral:1}},intent.requestId,'SECURED_PUT'),false);
});
