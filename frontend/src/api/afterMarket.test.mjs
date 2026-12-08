import test from 'node:test';import assert from 'node:assert/strict';import {amoTicket,validAmoRows,amoDefinitiveFailure,amoMessage} from './afterMarket.js';
test('paper ticket keeps original request identity and exact supported cents',()=>{const ticket=amoTicket({id:1,instrumentKey:'NSE_EQ|INE000000001'},'2','100.05','00000000-0000-0000-0000-000000000001');assert.equal(ticket.limitPrice,100.05);assert.equal(ticket.quantity,2);assert(Object.isFrozen(ticket));assert.equal(ticket.requestId,'00000000-0000-0000-0000-000000000001');assert.throws(()=>amoTicket({id:1,instrumentKey:'NSE_EQ|INE000000001'},'2','100.051',ticket.requestId));});
test('unknown outcomes stay retryable while unsupported replies never look filled',()=>{assert.equal(amoDefinitiveFailure(undefined),false);assert.equal(amoDefinitiveFailure(500),false);assert.equal(amoDefinitiveFailure(503),false);assert.equal(amoDefinitiveFailure(429),false);assert.match(amoMessage(500),/same request/);assert.equal(validAmoRows([{id:'00000000-0000-0000-0000-000000000001',requestId:'test-request-0001',stockId:1,instrumentKey:'NSE_EQ|INE000000001',quantity:1,limitPrice:'100.00',reservedCash:'100.03',status:'QUEUED'}]),true);assert.equal(validAmoRows([{status:'SUCCESS'}]),false);assert.equal(validAmoRows(Array(26).fill({})),false);});

import {resolveAmoAttempt} from './afterMarket.js';
const original=amoTicket({id:1,instrumentKey:'NSE_EQ|INE000000001'},'2','100.05','00000000-0000-0000-0000-000000000001');
const saved={...original,id:'00000000-0000-0000-0000-000000000002',limitPrice:'100.05',reservedCash:'200.16',status:'QUEUED'};
test('refresh recovers the exact uncertain request in queued or terminal state',()=>{for(const status of ['QUEUED','FILLED','CANCELLED','EXPIRED']){const row={...saved,status,reservedCash:status==='QUEUED'?saved.reservedCash:'0.00',...(status==='FILLED'?{fillPrice:'90.00',fillFee:'0.05'}:{})};assert.equal(resolveAmoAttempt(original,[row]),row);}assert.equal(original.requestId,saved.requestId);});
test('missing or foreign request on a bounded page never clears an uncertain attempt',()=>{assert.equal(resolveAmoAttempt(original,[]),null);assert.equal(resolveAmoAttempt(original,[{...saved,requestId:'other-request-id'}]),null);});
test('same request with changed financial payload or ambiguous records cannot resolve',()=>{for(const delta of [{stockId:2},{instrumentKey:'BSE_EQ|INE000000001'},{quantity:3},{limitPrice:'100.06'},{status:'SUCCESS'}])assert.equal(resolveAmoAttempt(original,[{...saved,...delta}]),null);assert.equal(resolveAmoAttempt(original,[saved,saved]),null);});

import {amoFill,amoWaiting} from './afterMarket.js';
test('actual fill price and fee require a complete filled receipt',()=>{assert.deepEqual(amoFill({...saved,status:'FILLED',fillPrice:'90.00',fillFee:'0.05'}),{price:'90.00',fee:'0.05'});assert.equal(amoFill({...saved,status:'FILLED',fillPrice:'90.00',fillFee:null}),null);assert.equal(amoFill({...saved,fillPrice:'90.00',fillFee:'0.05'}),null);});
test('waiting messages never reflect unknown backend text',()=>{assert.match(amoWaiting({...saved,waitingReason:'LIMIT_PRICE'}),/above your limit/);assert.equal(amoWaiting({...saved,waitingReason:'private text'}),'Waiting for verified execution conditions.');assert.equal(amoWaiting({...saved,status:'FILLED',waitingReason:'private text'}),'');});

test('waiting labels reject inherited keys and non-string reasons',()=>{for(const reason of ['constructor','__proto__','toString','hasOwnProperty',['FRESH_QUOTE'],null,42,{},undefined])assert.equal(amoWaiting({...saved,waitingReason:reason}),'Waiting for verified execution conditions.');assert.equal(amoWaiting({...saved,waitingReason:'FRESH_QUOTE'}),'Waiting for a fresh quote.');});

import {amoSubmitAcknowledged,amoCancelAcknowledged} from './afterMarket.js';
const acknowledgement={id:saved.id,requestId:original.requestId,status:'QUEUED',reservedCash:'200.16'};
test('submit acknowledges only a structurally valid compact response matching the request',()=>{assert(amoSubmitAcknowledged(acknowledgement,original));assert(amoSubmitAcknowledged({...acknowledgement,status:'FILLED',reservedCash:0},original));for(const response of [null,{requestId:original.requestId,status:'QUEUED'},{...acknowledgement,id:'------------------------------------'},{...acknowledgement,requestId:'another-request-id'},{...acknowledgement,status:'SUCCESS'},{...acknowledgement,status:['QUEUED']},{...acknowledgement,reservedCash:null},{...acknowledgement,reservedCash:-1}])assert.equal(amoSubmitAcknowledged(response,original),false);});
test('cancel acknowledges the exact saved order and request only in a terminal state',()=>{for(const status of ['CANCELLED','FILLED','REJECTED','EXPIRED'])assert(amoCancelAcknowledged({...acknowledgement,status,reservedCash:0},saved));for(const response of [acknowledgement,{status:'CANCELLED'},{...acknowledgement,status:'CANCELLED',id:'00000000-0000-0000-0000-000000000003'},{...acknowledgement,status:'CANCELLED',requestId:'another-request-id'},{...acknowledgement,status:'CANCELLED',reservedCash:null}])assert.equal(amoCancelAcknowledged(response,saved),false);});

test('saved order page rejects malformed identifiers, statuses, quantities, prices and duplicate rows',()=>{for(const delta of [{id:'------------------------------------'},{requestId:'short'},{stockId:0},{stockId:null},{status:['QUEUED']},{quantity:1000001},{limitPrice:'0.00'},{limitPrice:'10000000.01'}])assert.equal(validAmoRows([{...saved,...delta}]),false,JSON.stringify(delta));assert.equal(validAmoRows([saved,saved]),false);assert.equal(validAmoRows([saved,{...saved,id:'00000000-0000-0000-0000-000000000003'}]),false);assert.equal(validAmoRows([saved,{...saved,requestId:'different-request-id'}]),false);});
test('saved rows and mutation replies fail closed on contradictory reservation states',()=>{for(const delta of [{status:'QUEUED',reservedCash:'0.00'},{status:'CANCELLED',reservedCash:'200.16'},{status:'FILLED',reservedCash:'0.01'}]){assert.equal(validAmoRows([{...saved,...delta}]),false,JSON.stringify(delta));assert.equal(amoSubmitAcknowledged({...acknowledgement,...delta},original),false);assert.equal(resolveAmoAttempt(original,[{...saved,...delta}]),null);}assert.equal(amoCancelAcknowledged({...acknowledgement,status:'CANCELLED',reservedCash:'200.16'},saved),false);});

import {amoRecoveryPath,recoveredAmo} from './afterMarket.js';
test('exact AMO recovery path and response match saved request and complete original intent',()=>{
    assert.equal(amoRecoveryPath(original.requestId),'/orders/after-market/requests/'+original.requestId);
    for(const invalid of ['short','../'+original.requestId,original.requestId+'?owner=1'])assert.throws(()=>amoRecoveryPath(invalid));
    assert.ok(recoveredAmo(saved,original.requestId,original));assert.ok(recoveredAmo(saved,original.requestId));
    assert.equal(recoveredAmo({...saved,quantity:3},original.requestId,original),false);
    assert.equal(recoveredAmo(saved,'another-request-id'),false);
});

test('filled saved rows require a reconciled receipt and never resolve an uncertain attempt on missing evidence',()=>{
    const filled={...saved,status:'FILLED',reservedCash:'0.00',fillPrice:'90.00',fillFee:'0.05'};
    assert.ok(validAmoRows([filled]));assert.equal(resolveAmoAttempt(original,[filled]),filled);
    for(const delta of [{fillPrice:null},{fillPrice:'100.06'},{fillFee:null},{fillFee:'-0.01'}]){
        const bad={...filled,...delta};assert.equal(validAmoRows([bad]),false);assert.equal(resolveAmoAttempt(original,[bad]),null);
    }
    assert.equal(validAmoRows([{...saved,fillPrice:'90.00',fillFee:'0.05'}]),false);
});

import {amoConfirmedMutation} from './afterMarket.js';
test('compact AMO acknowledgement requires exact persisted economics and a complete terminal receipt',()=>{
    assert.ok(amoConfirmedMutation(saved,acknowledgement,original));
    const filled={...saved,status:'FILLED',reservedCash:'0.00',fillPrice:'90.00',fillFee:'0.05'};
    const terminal={...acknowledgement,status:'FILLED',reservedCash:'0.00'};
    assert.ok(amoConfirmedMutation(filled,acknowledgement,original));
    assert.ok(amoConfirmedMutation(filled,terminal,null,saved));
    for(const detail of [{...filled,quantity:3},{...filled,limitPrice:'100.06'},{...filled,fillFee:null},{...filled,id:'00000000-0000-0000-0000-000000000003'},saved])assert.equal(amoConfirmedMutation(detail,terminal,original),false);
    assert.equal(amoConfirmedMutation({...saved,reservedCash:'201.00'},acknowledgement,original),false);
    assert.equal(amoConfirmedMutation({...filled,status:'CANCELLED',fillPrice:null,fillFee:null},terminal,null,saved),false);
    assert.equal(amoConfirmedMutation({...filled,stockId:2},terminal,null,saved),false);
});
