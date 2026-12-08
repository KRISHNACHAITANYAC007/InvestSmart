import test from 'node:test';
import assert from 'node:assert/strict';
import {basketRequest,validBasket,validBasketPage,basketAcknowledged,basketCancelled} from './basketOrders.js';
const req='basket-request-0001',id='00000000-0000-0000-0000-000000000001',legId='00000000-0000-0000-0000-000000000002';
const stocks=[{id:1,instrumentKey:'NSE_EQ|ABC'}];
const draft={stock:'1',quantity:'2',price:'100.05'};
const row=()=>({id,requestId:req,status:'RESERVED',legs:[{id:legId,ordinal:0,stockId:1,instrumentKey:'NSE_EQ|ABC',quantity:2,limitPrice:'100.05',reservedCash:'200.16',status:'RESERVED'}]});
test('request is bounded, exact and replay stable',()=>{
    const ticket=basketRequest([draft],stocks,req);
    assert.ok(Object.isFrozen(ticket.legs[0]));assert.ok(basketAcknowledged(row(),ticket));
    assert.throws(()=>basketRequest([draft,draft],stocks,req));
    assert.throws(()=>basketRequest([{...draft,price:'100.001'}],stocks,req));
    const mismatch=row();mismatch.legs[0].quantity=3;assert.equal(basketAcknowledged(mismatch,ticket),false);
});
test('basket page rejects contradictory states, amounts and duplicates',()=>{
    assert.ok(validBasketPage([row()]));assert.equal(validBasketPage([row(),row()]),false);
    for(const change of [v=>v.status='FILLED',v=>v.legs[0].reservedCash='0.00',v=>v.legs[0].ordinal=1,v=>v.legs[0].limitPrice=100.05]){
        const bad=row();change(bad);assert.equal(validBasket(bad),false);
    }
});
test('cancel acknowledgement preserves immutable details and terminal outcomes',()=>{
    const prior=row(),closed=row();closed.status='CANCELLED';closed.legs[0].status='CANCELLED';closed.legs[0].reservedCash='0.00';
    assert.ok(basketCancelled(closed,prior));assert.equal(basketCancelled(prior,prior),false);
    closed.legs[0].limitPrice='100.06';assert.equal(basketCancelled(closed,prior),false);
});
