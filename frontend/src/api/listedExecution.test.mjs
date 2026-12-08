import test from 'node:test';
import assert from 'node:assert/strict';
import {validListedIntent,validListedExecution,listedOperationMatches,listedIdentityMatches,validListedHistoryPage,listedRetryRequest} from './listedExecution.js';
const intent={requestId:'listed-request-0001',product:'ETF',instrumentKey:'NSE_EQ|INE000000001',side:'BUY',units:'4'};
const pending={...intent,id:'00000000-0000-4000-8000-000000000001',status:'PENDING',price:'100.00',gross:null,fees:'2.00',cash:'402.00',tradeDate:'2026-12-07',settlementDate:'2026-12-09',maturity:null};
test('strict listed request identity and quantity',()=>{
    assert.ok(validListedIntent(intent));
    for(const units of ['0','01','1.0','1e2','1000001',4,'4\n'])assert.ok(!validListedIntent({...intent,units}));
    assert.ok(!validListedIntent({...intent,instrumentKey:'NSE_EQ:INE000000001'}));
});
test('pending and settled cash evidence is conserved',()=>{
    assert.ok(validListedExecution(pending));assert.ok(listedOperationMatches(pending,intent,'stage'));assert.ok(!listedOperationMatches(pending,intent,'apply'));
    const posted={...pending,status:'POSTED',gross:'400.00'};
    assert.ok(listedOperationMatches(posted,intent,'apply'));
    for(const changed of [{cash:'400.00'},{gross:'399.00'},{maturity:'2027-01-01'},{settlementDate:pending.tradeDate},{price:100}])assert.ok(!validListedExecution({...posted,...changed}));
    assert.ok(!listedIdentityMatches(posted,{...intent,units:'5'}));
});
test('bond sale and cancellation evidence',()=>{
    const sell={...pending,product:'BOND',side:'SELL',maturity:'2027-12-09',cash:'398.00'};
    assert.ok(validListedExecution(sell));assert.ok(listedOperationMatches({...sell,status:'CANCELLED'},sell,'cancel'));
    assert.ok(!validListedExecution({...sell,maturity:null}));assert.ok(!validListedExecution({...sell,cash:'402.00'}));
});

test('bounded history validates instrument and cursor order',()=>{
    const filter={product:'ETF',isin:'INE000000001'};
    const next={...pending,requestId:'listed-request-0002',id:'00000000-0000-4000-8000-000000000002'};
    assert.ok(validListedHistoryPage({rows:[pending],next:pending.requestId},filter,null,1));
    assert.ok(validListedHistoryPage({rows:[next],next:null},filter,pending.requestId,1));
    assert.ok(!validListedHistoryPage({rows:[next,pending],next:null},filter,null,2));
    assert.ok(!validListedHistoryPage({rows:[pending,pending],next:null},filter,null,2));
    assert.ok(!validListedHistoryPage({rows:[pending,{...next,id:pending.id}],next:null},filter,null,2));
    assert.ok(!validListedHistoryPage({rows:[pending],next:next.requestId},filter,null,1));
    assert.ok(!validListedHistoryPage({rows:[pending],next:null},{...filter,isin:'INE000000002'}));
    assert.ok(!validListedHistoryPage({rows:[pending],next:null},filter,pending.requestId));
});

test('uncertain listed recovery keeps only the original operation and intent',()=>{
    for(const operation of ['stage','apply','cancel']){
        const original={operation,intent:{...intent,price:'100.00',owner:123}};
        const retry=listedRetryRequest(original);
        assert.deepEqual(retry,{operation,intent});
        assert.notEqual(retry.intent,original.intent);
    }
    for(const value of [null,{operation:'../apply',intent},{operation:'apply',intent:{...intent,requestId:''}},{operation:'cancel',intent:{...intent,units:'0'}}])assert.equal(listedRetryRequest(value),null);
});
