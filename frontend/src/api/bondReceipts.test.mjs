import test from 'node:test';
import assert from 'node:assert/strict';
import {validCouponHistory,validRedemptionReceipt} from './bondReceipts.js';
const isin='INE000000002',common={id:'00000000-0000-4000-8000-000000000001',isin,eventId:'coupon-1',maturity:'2026-12-09',units:2,rate:'5.250000',amount:'10.50'};
const entitled={...common,status:'ENTITLED',recordCutoff:'2026-12-08T05:00:00.000001Z',paymentDate:'2026-12-09',paidAt:null,postedAt:null};
const paid={...entitled,status:'PAID',paidAt:'2026-12-09T05:00:00Z',postedAt:'2026-12-09T05:00:00.000001Z'};
test('coupon history preserves entitlement versus actual payment and exact arithmetic',()=>{
    assert.ok(validCouponHistory([entitled],isin));assert.ok(validCouponHistory([paid],isin));
    for(const changed of [{amount:'10.51'},{isin:'INE000000003'},{paidAt:paid.paidAt},{units:'2'},{rate:'5.25'},{recordCutoff:'2026-02-30T05:00:00Z'}])assert.ok(!validCouponHistory([{...entitled,...changed}],isin));
    assert.ok(!validCouponHistory([paid,paid],isin));
    assert.ok(!validCouponHistory([{...paid,postedAt:'2026-12-09T04:59:59.999999Z'}],isin));
    assert.ok(!validCouponHistory(Array(21).fill(entitled),isin));
});
test('redemption is posted evidence, not a predicted maturity value',()=>{
    const receipt={...common,eventId:'maturity',rate:'100.000000',amount:'200.00',couponCount:1,paidAt:paid.paidAt,postedAt:paid.postedAt};
    assert.ok(validRedemptionReceipt(receipt,isin));
    for(const changed of [{couponCount:101},{amount:'199.99'},{paidAt:'2026-12-08T05:00:00Z'},{postedAt:null}])assert.ok(!validRedemptionReceipt({...receipt,...changed},isin));
});
