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
        positions:[{product:'ETF',isin:'INE000000001',ownedUnits:4,reservedUnits:1,availableUnits:3,pendingPurchaseUnits:2,pendingPurchaseCash:'201.00',acquisitionCash:'401.00'}]}});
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
