import test from 'node:test';
import assert from 'node:assert/strict';
import React from 'react';
import {renderToStaticMarkup} from 'react-dom/server';
import {validSavedCombinedPortfolio,savedCombinedPageCount} from './savedCombinedPortfolio.js';
import SavedCombinedResults from '../components/SavedCombinedResults.js';

const fixture=()=>({format:'investsmart-saved-combined-portfolio-v1',completeAccountPortfolio:false,
    funds:{format:'investsmart-fund-portfolio-v1',completeAccountPortfolio:false,status:'VERIFIED_SAVED_HOLDINGS',schemeLimit:20,
        positions:[{scheme:'fund-1',ownedUnits:'8.019001',acquisitionCash:'100.00'}]},
    listed:{format:'investsmart-listed-portfolio-v1',completeAccountPortfolio:false,status:'VERIFIED_SAVED_HOLDINGS',instrumentLimit:20,
        positions:[{product:'ETF',isin:'INE000000001',ownedUnits:4,reservedUnits:1,availableUnits:3,pendingPurchaseUnits:2,pendingPurchaseCash:'201.00',acquisitionCash:'401.00'}]},
    futures:{status:'VERIFIED_SAVED_POSITIONS',positionLimit:10,markLimit:1000,positions:[{contractKey:'NSE_FO|12345',side:'LONG',units:10,expiry:'2026-12-31',status:'MARGIN_DEFICIT',reservedMargin:'0.00',postedVariation:'-100.25',recordedFees:'2.00'}]},
    securedOptions:{status:'VERIFIED_SAVED_POSITIONS',positionLimit:10,positions:[{kind:'COVERED_CALL',contractKey:'NSE_FO|12345',deliverableKey:'NSE_EQ|INE000000001',units:10,expiry:'2026-12-31',strike:'50.00',outstandingCashCollateral:'25.00',outstandingShareCollateral:10,grossPremium:'20.00',openingFee:'3.00'}]},
    equity:{status:'RECONCILED_SAVED_UNITS',instrumentLimit:20,positions:[{instrumentKey:'NSE_EQ|INE000000002',ownedUnits:15,settledUnits:12,pendingDeliveryUnits:3,pendingSaleUnits:2,conditionalSaleUnits:1,protectedShareUnits:5,unreservedUnits:7,unreservedSettledUnits:4,acquisitionCash:null}]},
    cash:{status:'SAVED_BALANCE_PROJECTION',completeFinancialHistory:false,amounts:{settledCash:'-12.00',reusableCredit:'0.00',restrictedCredit:'40.00',reservedCash:'525.00',cashDebt:'12.00',purchasableCash:'0.00',withdrawableCash:'0.00',pendingCashObligations:2,pendingDeliveryObligations:0}}});
test('combined scope rejects malformed nested evidence and account completeness',()=>{
    assert.ok(validSavedCombinedPortfolio(fixture()));
    for(const change of [d=>d.completeAccountPortfolio=true,d=>d.funds.positions[0].ownedUnits=8.019001,
        d=>d.listed.positions[0].availableUnits=4,d=>delete d.funds]){
        const data=fixture();change(data);assert.equal(validSavedCombinedPortfolio(data),false);
    }
});
test('combined view preserves exact units, separate scopes and unavailable evidence',()=>{
    const data=fixture();
    data.funds.positions[0].privateEvidence='PRIVATE_MARKER';
    let html=renderToStaticMarkup(React.createElement(SavedCombinedResults,{data}));
    assert.ok(html.includes('8.019001'));assert.ok(html.includes('INE000000001'));assert.ok(html.includes('₹201.00'));
    assert.ok(html.includes('No combined value'));assert.ok(!html.includes('PRIVATE_MARKER'));
    data.listed.status='INCOMPLETE_EVIDENCE';data.listed.positions=[];
    assert.ok(validSavedCombinedPortfolio(data));
    html=renderToStaticMarkup(React.createElement(SavedCombinedResults,{data}));
    assert.ok(html.includes('Unavailable is not zero'));assert.ok(html.includes('8.019001'));
});
test('combined view pages bounded sections without repeating positions',()=>{
    const data=fixture();
    data.funds.positions=Array.from({length:6},(_,i)=>({...data.funds.positions[0],scheme:'fund-'+(i+1)}));
    assert.equal(savedCombinedPageCount(data),2);
    const html=renderToStaticMarkup(React.createElement(SavedCombinedResults,{data,page:1}));
    assert.ok(html.includes('fund-6'));assert.ok(!html.includes('fund-1'));assert.ok(!html.includes('INE000000001'));
    assert.ok(html.includes('No more saved positions'));
});

test('futures section rejects malformed amounts and terminal positions, and displays deficit separately',()=>{
    const data=fixture();assert.ok(validSavedCombinedPortfolio(data));
    const html=renderToStaticMarkup(React.createElement(SavedCombinedResults,{data}));
    assert.ok(html.includes('Margin deficit'));assert.ok(html.includes('12345'));assert.ok(html.includes('100.25'));
    for(const mutate of [p=>p.status='CLOSED',p=>p.reservedMargin='-1.00',p=>p.postedVariation=1,p=>p.expiry='2026-02-30']){
        const bad=fixture();mutate(bad.futures.positions[0]);assert.equal(validSavedCombinedPortfolio(bad),false);
    }
    data.futures.status='MARK_LIMIT_EXCEEDED';data.futures.positions=[];
    assert.ok(validSavedCombinedPortfolio(data));
    const bounded=renderToStaticMarkup(React.createElement(SavedCombinedResults,{data}));
    assert.ok(bounded.includes('No partial positions'));assert.ok(bounded.includes('8.019001'));
});

test('secured option evidence preserves separate cash and share collateral and rejects invalid coverage',()=>{
    const data=fixture();assert.ok(validSavedCombinedPortfolio(data));
    const html=renderToStaticMarkup(React.createElement(SavedCombinedResults,{data}));
    assert.ok(html.includes('Covered call'));assert.ok(html.includes('Outstanding share collateral'));
    assert.ok(html.includes('Gross opening premium (not profit)'));
    for(const mutate of [p=>p.outstandingShareCollateral=9,p=>p.kind='SECURED_PUT',p=>p.outstandingCashCollateral=25,p=>p.strike='0.00',p=>p.deliverableKey='BSE_EQ|ABC']){
        const bad=fixture();mutate(bad.securedOptions.positions[0]);assert.equal(validSavedCombinedPortfolio(bad),false);
    }
    data.securedOptions.positions[0].kind='SECURED_PUT';data.securedOptions.positions[0].outstandingShareCollateral=0;
    data.securedOptions.positions[0].outstandingCashCollateral='500.00';
    data.securedOptions.positions[0].deliverableKey='NSE_EQ|INE123456789';
    assert.ok(validSavedCombinedPortfolio(data));
    data.securedOptions.status='INCOMPLETE_EVIDENCE';data.securedOptions.positions=[];
    const partial=renderToStaticMarkup(React.createElement(SavedCombinedResults,{data}));
    assert.ok(partial.includes('Saved secured option records do not reconcile'));assert.ok(partial.includes('8.019001'));
});

test('saved equity reconciles quantities without treating protected shares as available',()=>{
    const data=fixture();assert.ok(validSavedCombinedPortfolio(data));
    const html=renderToStaticMarkup(React.createElement(SavedCombinedResults,{data}));
    assert.ok(html.includes('Pending delivery units'));assert.ok(html.includes('Protected share units'));
    assert.ok(html.includes('Conservative unreserved settled units'));
    for(const mutate of [p=>p.ownedUnits=14,p=>p.unreservedUnits=8,p=>p.unreservedSettledUnits=5,p=>p.acquisitionCash=100,p=>p.protectedShareUnits=13]){
        const bad=fixture();mutate(bad.equity.positions[0]);assert.equal(validSavedCombinedPortfolio(bad),false);
    }
    data.equity.status='UNINITIALIZED';data.equity.positions=[];
    assert.ok(validSavedCombinedPortfolio(data));
    const partial=renderToStaticMarkup(React.createElement(SavedCombinedResults,{data}));
    assert.ok(partial.includes('Existing holdings are not zero'));assert.ok(partial.includes('8.019001'));
});

test('saved cash preserves debt and rejects invalid or double-counted balance arithmetic',()=>{
    const data=fixture();assert.ok(validSavedCombinedPortfolio(data));
    const html=renderToStaticMarkup(React.createElement(SavedCombinedResults,{data}));
    assert.ok(html.includes('Cash debt'));assert.ok(html.includes('Aggregate reserved cash'));assert.ok(html.includes('12.00'));
    for(const mutate of [a=>a.cashDebt='0.00',a=>a.purchasableCash='40.00',a=>a.withdrawableCash='12.00',a=>a.restrictedCredit=-1,a=>a.reservedCash='-1.00']){
        const bad=fixture();mutate(bad.cash.amounts);assert.equal(validSavedCombinedPortfolio(bad),false);
    }
    data.cash.status='INCOMPLETE_EVIDENCE';data.cash.amounts=null;
    assert.ok(validSavedCombinedPortfolio(data));
    assert.ok(renderToStaticMarkup(React.createElement(SavedCombinedResults,{data})).includes('Saved cash and wallet records do not reconcile'));
});


test('equity displays only exact positive recorded intact lot costs',()=>{
    const data=fixture();data.equity.positions[0].acquisitionCash='1500.00';
    assert.ok(validSavedCombinedPortfolio(data));
    const html=renderToStaticMarkup(React.createElement(SavedCombinedResults,{data}));
    assert.ok(html.includes('Recorded intact lot cost'));assert.ok(html.includes('₹1500.00'));
    for(const amount of ['0.00','-1.00','1.001','01.00',1500]){
        data.equity.positions[0].acquisitionCash=amount;assert.equal(validSavedCombinedPortfolio(data),false);
    }
});
