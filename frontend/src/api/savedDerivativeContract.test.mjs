import test from 'node:test';
import assert from 'node:assert/strict';
import {validSavedFuture,validSavedFutureDetail,validSavedOption,validSavedDerivativePage,savedDerivativeDetailPath,sameSavedDerivativeIdentity} from './savedDerivativeContract.js';
const id='00000000-0000-0000-0000-000000000001';
const future={id,contractKey:'NSE_FO|123',side:'LONG',units:10,expiry:'2026-12-18',state:'OPEN',reservedMargin:'600.00',postedVariation:'100.00',recordedFees:'2.00',postedVariationLessFees:'98.00'};
const mark={date:'2026-12-07',price:'110.00',variation:'100.00',fee:'0.00',marginAfter:'600.00',state:'OPEN'};
const detail={position:future,marks:[mark],closure:null,completeFinancialHistory:false,limitation:'Saved evidence only.'};
const option={id,kind:'SECURED_PUT',state:'OPEN',contractKey:'NSE_FO|123',deliverableKey:'NSE_EQ|ABC',units:10,expiry:'2026-12-18',strike:'100.00',grossPremium:'20.00',openingFee:'2.00',originalCashCollateral:'1000.00',outstandingCashCollateral:'1000.00',outstandingShareCollateral:0,terminalDate:null,terminalFee:null,buybackCost:null,collateralSpent:null,collateralReleased:null,additionalPaid:null,assignmentNotional:null,assignmentCashReceived:null,sharesReleased:0,sharesDelivered:0,sharesReceived:0,netOptionPnl:null,assignmentNetPremium:null};
test('future list rejects duplicate identities, invalid keys and inexact monetary arithmetic',()=>{
    assert.equal(validSavedFuture(future),true);
    assert.equal(validSavedDerivativePage([future],'futures'),true);
    assert.equal(validSavedDerivativePage([future,future],'futures'),false);
    assert.equal(validSavedFuture({...future,contractKey:'123'}),false);
    assert.equal(validSavedFuture({...future,postedVariationLessFees:'98.01'}),false);
    assert.equal(validSavedFuture({...future,recordedFees:2}),false);
    assert.equal(savedDerivativeDetailPath('futures',future),'/portfolio/saved-derivatives/futures/'+id);
});
test('selected futures detail checks identity, chronological marks, variation and coverage limitation',()=>{
    assert.equal(validSavedFutureDetail(detail,id),true);
    assert.equal(validSavedFutureDetail(detail,'00000000-0000-0000-0000-000000000002'),false);
    assert.equal(validSavedFutureDetail({...detail,marks:[mark,mark]},id),false);
    assert.equal(validSavedFutureDetail({...detail,marks:[{...mark,variation:'99.00'}]},id),false);
    assert.equal(validSavedFutureDetail({...detail,completeFinancialHistory:true},id),false);
});
test('secured option opening and terminal evidence conserve cash and shares',()=>{
    assert.equal(validSavedOption(option),true);
    assert.equal(validSavedOption({...option,outstandingCashCollateral:'999.99'}),false);
    const assigned={...option,state:'ASSIGNED',outstandingCashCollateral:'0.00',terminalDate:'2026-12-18',terminalFee:'2.00',collateralSpent:'1000.00',collateralReleased:'0.00',additionalPaid:'2.00',assignmentNotional:'1000.00',assignmentCashReceived:'0.00',sharesReceived:10,assignmentNetPremium:'16.00'};
    assert.equal(validSavedOption(assigned),true);
    assert.equal(validSavedOption({...assigned,assignmentCashReceived:'1000.00'}),false);
    assert.equal(validSavedOption({...assigned,collateralReleased:'0.01'}),false);
    assert.equal(validSavedOption({...assigned,netOptionPnl:'16.00'}),false);
    const expired={...option,state:'EXPIRED_UNASSIGNED',outstandingCashCollateral:'0.00',terminalDate:'2026-12-18',terminalFee:'2.00',collateralSpent:'2.00',collateralReleased:'998.00',additionalPaid:'0.00',netOptionPnl:'16.00'};
    assert.equal(validSavedOption(expired),true);
    assert.equal(validSavedOption({...expired,netOptionPnl:'18.00'}),false);
    assert.equal(validSavedDerivativePage([option,option],'options'),false);
    assert.equal(savedDerivativeDetailPath('options',option),'/portfolio/saved-derivatives/options/SECURED_PUT/'+id);
});

test('terminal dates respect contract expiry without inferring a terminal outcome',()=>{
    const assigned={...option,state:'ASSIGNED',outstandingCashCollateral:'0.00',terminalDate:'2026-12-21',terminalFee:'2.00',collateralSpent:'1000.00',collateralReleased:'0.00',additionalPaid:'2.00',assignmentNotional:'1000.00',assignmentCashReceived:'0.00',sharesReceived:10,assignmentNetPremium:'16.00'};
    assert.ok(validSavedOption(assigned));
    assert.equal(validSavedOption({...assigned,terminalDate:'2026-12-17'}),false);
    const expiry={...option,state:'EXPIRED_UNASSIGNED',outstandingCashCollateral:'0.00',terminalDate:option.expiry,terminalFee:'2.00',collateralSpent:'2.00',collateralReleased:'998.00',additionalPaid:'0.00',netOptionPnl:'16.00'};
    assert.ok(validSavedOption(expiry));assert.equal(validSavedOption({...expiry,terminalDate:'2026-12-19'}),false);
    const close={...expiry,state:'BOUGHT_BACK',terminalDate:'2026-12-17',buybackCost:'10.00',collateralSpent:'12.00',collateralReleased:'988.00',netOptionPnl:'6.00'};
    assert.ok(validSavedOption(close));assert.equal(validSavedOption({...close,terminalDate:option.expiry}),false);
});

test('saved derivative acknowledgement cannot change immutable economic terms',()=>{
    assert.ok(sameSavedDerivativeIdentity(future,{...future,reservedMargin:'700.00'}));
    assert.equal(sameSavedDerivativeIdentity(future,{...future,side:'SHORT'}),false);
    assert.ok(sameSavedDerivativeIdentity(option,option));
    for(const changed of [{...option,strike:'99.00'},{...option,grossPremium:'21.00'},{...option,openingFee:'3.00'},
        {...option,originalCashCollateral:'1100.00',outstandingCashCollateral:'1100.00'},{...option,deliverableKey:'NSE_EQ|XYZ'}]){
        assert.ok(validSavedOption(changed));
        assert.equal(sameSavedDerivativeIdentity(option,changed),false);
    }
    const expiry={...option,state:'EXPIRED_UNASSIGNED',terminalDate:option.expiry,outstandingCashCollateral:'0.00',terminalFee:'2.00',collateralSpent:'2.00',collateralReleased:'998.00',additionalPaid:'0.00',netOptionPnl:'16.00'};
    assert.ok(sameSavedDerivativeIdentity(option,expiry));
});
