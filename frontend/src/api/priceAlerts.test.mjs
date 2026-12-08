import {test} from 'node:test';
import assert from 'node:assert/strict';
import {priceAlertRequest,validAlertRows,validNotices,alertAcknowledged,cancelAcknowledged,validAlertRequestId,alertRecoveryMatches} from './priceAlerts.js';
const id='00000000-0000-0000-0000-000000000001',requestId='00000000-0000-0000-0000-000000000002',instrumentKey='NSE_EQ|INE000000001',now=Date.parse('2026-12-07T05:00:00Z');
const ticket=priceAlertRequest({id:1,instrumentKey},'AT_OR_ABOVE','100.05','1',requestId,now);
const alert={...ticket,id,instrumentKey,threshold:'100.05',createdAt:'2026-12-07T05:00:00Z',state:'ACTIVE',revision:0,lastAccepted:null};
const notice={alertId:id,instrumentKey,condition:'AT_OR_ABOVE',threshold:'100.05',price:'101.00',observedAt:'2026-12-07T05:01:00Z',triggeredAt:'2026-12-07T05:01:01Z'};
test('bounded immutable request excludes owner and quote fields',()=>{assert.ok(Object.isFrozen(ticket));assert.deepEqual(Object.keys(ticket).sort(),['condition','expiresAt','requestId','stockId','threshold']);assert.equal(ticket.expiresAt,'2026-12-07T06:00:00Z');for(const invalid of ['0','100.001','1e2','10000001'])assert.throws(()=>priceAlertRequest({id:1,instrumentKey},'AT_OR_ABOVE',invalid,'1',requestId,now));});
test('exact acknowledgement and cancellation cannot accept a different request or an active result',()=>{assert.ok(alertAcknowledged(alert,ticket));assert.equal(alertAcknowledged({...alert,threshold:'100.06'},ticket),false);assert.equal(cancelAcknowledged(alert,alert),false);assert.ok(cancelAcknowledged({...alert,state:'CANCELLED',revision:1},alert));assert.equal(validAlertRows([alert,alert]),false);assert.equal(validAlertRows([{...alert,state:'TRIGGERED'}]),false);});
test('only unique matching saved notices with exact amount and ordered times enter display',()=>{assert.ok(validNotices([notice]));for(const row of [{...notice,price:101},{...notice,price:'99.00'},{...notice,observedAt:'2026-12-07T05:02:00Z'},{...notice,instrumentKey:'OTHER'}])assert.equal(validNotices([row]),false);assert.equal(validNotices([notice,notice]),false);});

test('exact request recovery validates identity and original intent',()=>{
    assert.ok(validAlertRequestId(requestId));assert.equal(validAlertRequestId(requestId+'\n'),false);
    assert.ok(alertRecoveryMatches(alert,requestId));assert.ok(alertRecoveryMatches(alert,requestId,ticket));
    assert.equal(alertRecoveryMatches({...alert,requestId:id},requestId),false);
    assert.equal(alertRecoveryMatches({...alert,threshold:'100.06'},requestId,ticket),false);
    assert.ok(alertRecoveryMatches({...alert,state:'CANCELLED',revision:1},requestId,ticket));
});

test('contradictory revisions and sub-millisecond timestamps never confirm recovery',()=>{
    for(const row of [{...alert,revision:1},{...alert,state:'CANCELLED',revision:0},{...alert,state:'EXPIRED',revision:2},
        {...alert,createdAt:'2026-12-07T05:00:00.000002Z',revision:1,lastAccepted:'2026-12-07T05:00:00.000001Z'}])
        assert.equal(alertRecoveryMatches(row,requestId,ticket),false);
    assert.equal(validNotices([{...notice,observedAt:'2026-12-07T05:01:01.000002Z',triggeredAt:'2026-12-07T05:01:01.000001Z'}]),false);
    const cancelled={...alert,state:'CANCELLED',revision:1};
    assert.ok(cancelAcknowledged(cancelled,alert));
    for(const row of [{...cancelled,stockId:2},{...cancelled,threshold:'100.06'},{...cancelled,expiresAt:'2026-12-07T07:00:00Z'}])
        assert.equal(cancelAcknowledged(row,alert),false);
    const accepted={...alert,revision:1,lastAccepted:'2026-12-07T05:01:00.000002Z'};
    assert.equal(cancelAcknowledged({...accepted,state:'CANCELLED',revision:2,lastAccepted:'2026-12-07T05:01:00.000001Z'},accepted),false);
});

 test('normalized impossible UTC dates never confirm saved alerts or notices',()=>{
    for(const value of ['2026-02-30T05:00:00Z','2026-12-07T24:00:00Z','2026-04-31T05:00:00Z']){
        assert.equal(validAlertRows([{...alert,createdAt:value}]),false);
        assert.equal(validNotices([{...notice,observedAt:value}]),false);
    }
    assert.ok(validAlertRows([alert]));
});
