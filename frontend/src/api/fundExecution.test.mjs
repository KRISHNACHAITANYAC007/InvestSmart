import test from 'node:test';
import assert from 'node:assert/strict';
import {validDirectFundAmount,validDirectFundRequest,validDirectFundExecution,directFundMatches,validSavedFundExecution,validFundHistoryPage} from './fundExecution.js';
const result={id:'00000000-0000-4000-8000-000000000001',requestId:'fund-request-0001',scheme:'demo-fund',action:'PURCHASE',requested:'100.01',units:'8.019000',gross:'99.00',fees:'1.00',cash:'100.00',unusedBudget:'0.01',navDate:'2026-12-07',settlementDate:'2026-12-09'};
test('paper fund requests enforce canonical identity and exact action-specific amount',()=>{
    assert.ok(validDirectFundAmount('9007199254740993.01','PURCHASE'));assert.ok(validDirectFundAmount('0.000001','REDEMPTION'));
    for(const v of [1,'0','1e2','1.001','1\n','01'])assert.equal(validDirectFundAmount(v,'PURCHASE'),false);
    assert.equal(validDirectFundRequest({requestId:'sip-reserved-0000001',scheme:'demo-fund',action:'PURCHASE',amount:'1'}),false);
});
test('paper purchase acknowledgement conserves budget and cash exactly',()=>{
    assert.ok(validDirectFundExecution(result));
    assert.equal(validDirectFundExecution({...result,unusedBudget:'0.02'}),false);
    assert.equal(validDirectFundExecution({...result,gross:'99.01'}),false);
    assert.equal(validDirectFundExecution({...result,settlementDate:'2026-12-06'}),false);
    assert.ok(directFundMatches(result,{requestId:result.requestId,scheme:result.scheme,action:'PURCHASE',amount:'100.01'}));
    assert.equal(directFundMatches(result,{requestId:result.requestId,scheme:'different',action:'PURCHASE',amount:'100.01'}),false);
});
test('redemption acknowledgement conserves units and received cash without pending proceeds',()=>{
    const redemption={...result,action:'REDEMPTION',requested:'1.000000',units:'1.000000',gross:'12.35',fees:'0.35',cash:'12.00',unusedBudget:'0.00'};
    assert.ok(validDirectFundExecution(redemption));
    assert.equal(validDirectFundExecution({...redemption,units:'1.000001'}),false);
    assert.equal(validDirectFundExecution({...redemption,cash:'12.01'}),false);
    assert.ok(directFundMatches(redemption,{requestId:redemption.requestId,scheme:redemption.scheme,action:'REDEMPTION',amount:'1'}));
});

test('saved fund history accepts bound SIP purchase identity but not direct execution replay',()=>{
    const sip={...result,requestId:'sip-00000000-0000-4000-8000-000000000001-2026-12-06'};
    assert.ok(validSavedFundExecution(sip));
    assert.equal(validDirectFundExecution(sip),false);
    assert.equal(validSavedFundExecution({...sip,requestId:sip.requestId.replace('2026-12-06','2026-12-08')}),false);
    assert.equal(validSavedFundExecution({...sip,action:'REDEMPTION'}),false);
    assert.ok(validFundHistoryPage({executions:[sip],hasMore:false},sip.scheme));
});
test('bounded history refuses wrong scheme, duplicate rows and false continuation',()=>{
    const page={executions:[result],hasMore:false};
    assert.ok(validFundHistoryPage(page,result.scheme));
    assert.equal(validFundHistoryPage(page,'foreign-scheme'),false);
    assert.equal(validFundHistoryPage({...page,executions:[result,result]},result.scheme),false);
    assert.equal(validFundHistoryPage({...page,hasMore:true},result.scheme),false);
    assert.equal(validFundHistoryPage({...page,executions:[{...result,cash:'100.01'}]},result.scheme),false);
});
