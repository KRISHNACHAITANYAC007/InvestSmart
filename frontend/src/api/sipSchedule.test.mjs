import test from 'node:test';
import assert from 'node:assert/strict';
import {validSipView,validSipPage,validSipAmount,validSipDate,validSipRevision,sipMutationMatches} from './sipSchedule.js';
const id='00000000-0000-4000-8000-000000000001';
const row={id,scheme:'fund.demo',amount:'9007199254740993.01',revision:'0',active:true,nextDue:'2027-02-28'};
test('SIP exact decimals, calendar dates and revisions reject unsafe or invalid evidence',()=>{
    assert.ok(validSipView(row));assert.ok(validSipAmount('0.01'));assert.ok(validSipDate('2028-02-29'));
    for(const v of ['0','0.00','1e2','01','1.001','1\n',1])assert.equal(validSipAmount(v),false);
    for(const v of ['2027-02-29','2027-04-31','2027-01-01\n'])assert.equal(validSipDate(v),false);
    assert.equal(validSipRevision('9223372036854775808'),false);
    assert.equal(validSipView({...row,active:false}),false);
});
test('SIP page refuses duplicate, unordered and inconsistent cursors',()=>{
    assert.ok(validSipPage({schedules:[row],nextCursor:null}));
    assert.equal(validSipPage({schedules:[row,row],nextCursor:null}),false);
    assert.equal(validSipPage({schedules:[row],nextCursor:id}),false);
    assert.equal(validSipPage({schedules:[row],nextCursor:null},id),false);
});
test('SIP mutation acknowledgement must match exact intended identity and revision',()=>{
    const req={id,scheme:row.scheme,amount:row.amount,firstDue:row.nextDue};
    assert.ok(sipMutationMatches(row,'create',req));
    assert.equal(sipMutationMatches({...row,amount:'9007199254740993.02'},'create',req),false);
    assert.ok(sipMutationMatches({...row,revision:'1',active:false,nextDue:null},'cancel',{revision:'0'},row));
    assert.equal(sipMutationMatches({...row,revision:'2',active:false,nextDue:null},'cancel',{revision:'0'},row),false);
    assert.ok(sipMutationMatches({...row,revision:'1',amount:'12.00'},'revise',{revision:'0',amount:'12',nextDue:row.nextDue},row));
});

import {validSipOccurrence,validSipOccurrencePage} from './sipSchedule.js';
const scheduleId='00000000-0000-4000-8000-000000000010';
const occurrence={scheduleId,due:'2026-12-08',revision:'0',scheme:'synthetic-1',amount:'100.01',
    requestId:'sip-'+scheduleId+'-2026-12-08',navDate:'2026-12-09',nextDue:'2027-01-08',status:'PENDING',fundId:null,lastFailure:503};
test('saved SIP occurrence validates deterministic owner schedule identity and status evidence',()=>{
    assert.equal(validSipOccurrence(occurrence,scheduleId),true);
    assert.equal(validSipOccurrence({...occurrence,status:'CANCELLED'},scheduleId),true);
    assert.equal(validSipOccurrence({...occurrence,status:'POSTED',fundId:'00000000-0000-4000-8000-000000000011',lastFailure:null},scheduleId),true);
    for(const bad of [{...occurrence,requestId:'different'},{...occurrence,status:'POSTED'},{...occurrence,lastFailure:500},{...occurrence,navDate:'2026-12-07'},{...occurrence,amount:100.01}])assert.equal(validSipOccurrence(bad,scheduleId),false);
});
test('saved SIP occurrence page requires descending unique due dates and selected schedule',()=>{
    const earlier={...occurrence,due:'2026-12-07',requestId:'sip-'+scheduleId+'-2026-12-07'};
    assert.equal(validSipOccurrencePage({occurrences:[occurrence,earlier],nextCursor:null},scheduleId),true);
    assert.equal(validSipOccurrencePage({occurrences:[earlier,occurrence],nextCursor:null},scheduleId),false);
    assert.equal(validSipOccurrencePage({occurrences:[occurrence,occurrence],nextCursor:null},scheduleId),false);
    assert.equal(validSipOccurrencePage({occurrences:[occurrence],nextCursor:occurrence.due},scheduleId),false);
    assert.equal(validSipOccurrencePage({occurrences:[occurrence],nextCursor:null},scheduleId,occurrence.due),false);
});

import {sipRecoveryRequest} from './sipSchedule.js';
test('SIP recovery retains original creation identity and rejects additional authority',()=>{
    const original={id,operation:'create',body:{id,scheme:row.scheme,amount:row.amount,firstDue:row.nextDue}};
    assert.deepEqual(sipRecoveryRequest(original),{path:'/investments/sip-schedules',body:original.body});
    assert.equal(sipRecoveryRequest({...original,body:{...original.body,id:scheduleId}}),null);
    assert.equal(sipRecoveryRequest({...original,body:{...original.body,nav:'100.00'}}),null);
});
test('SIP recovery retains original revision and never targets another schedule',()=>{
    const original={id,operation:'revise',prior:row,body:{revision:'0',amount:'12.00',nextDue:row.nextDue}};
    assert.deepEqual(sipRecoveryRequest(original),{path:'/investments/sip-schedules/'+id+'/revise',body:original.body});
    assert.equal(sipRecoveryRequest({...original,id:scheduleId}),null);
    assert.equal(sipRecoveryRequest({...original,body:{...original.body,revision:'1'}}),null);
    assert.deepEqual(sipRecoveryRequest({id,operation:'cancel',prior:row,body:{revision:'0'}}),{path:'/investments/sip-schedules/'+id+'/cancel',body:{revision:'0'}});
});
