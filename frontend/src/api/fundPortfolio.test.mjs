import test from 'node:test';
import assert from 'node:assert/strict';
import React from 'react';
import {renderToStaticMarkup} from 'react-dom/server';
import {validFundPortfolio} from './fundPortfolio.js';
import SavedFundResults from '../components/SavedFundResults.js';

const fixture=()=>({format:'investsmart-fund-portfolio-v1',status:'VERIFIED_SAVED_HOLDINGS',completeAccountPortfolio:false,
    schemeLimit:20,positions:[{scheme:'synthetic-1',ownedUnits:'1234567890123.000001',acquisitionCash:null}]});
test('fund portfolio rejects imprecise or contradictory evidence',()=>{
    assert.ok(validFundPortfolio(fixture()));
    for(const change of [p=>p.ownedUnits=8.019,p=>p.ownedUnits='0.000000',p=>p.ownedUnits='8.019',p=>p.acquisitionCash=10,
        p=>p.acquisitionCash='0.00',p=>p.scheme='UNKNOWN PRIVATE']){
        const data=fixture();change(data.positions[0]);assert.equal(validFundPortfolio(data),false);
    }
    const duplicate=fixture();duplicate.positions.push({...duplicate.positions[0]});assert.equal(validFundPortfolio(duplicate),false);
});
test('fund portfolio renders exact units, unavailable cash and bound states',()=>{
    const data=fixture();data.positions[0].privateEvidence='PRIVATE_MARKER';
    let html=renderToStaticMarkup(React.createElement(SavedFundResults,{data}));
    assert.ok(html.includes('1234567890123.000001'));assert.ok(html.includes('Unavailable'));assert.ok(!html.includes('PRIVATE_MARKER'));
    data.positions[0].acquisitionCash='100.00';html=renderToStaticMarkup(React.createElement(SavedFundResults,{data}));
    assert.ok(html.includes('₹100.00'));
    data.status='INCOMPLETE_EVIDENCE';assert.equal(validFundPortfolio(data),false);data.positions=[];
    assert.ok(renderToStaticMarkup(React.createElement(SavedFundResults,{data})).includes('Unavailable is not zero'));
    data.status='SCHEME_LIMIT_EXCEEDED';assert.ok(renderToStaticMarkup(React.createElement(SavedFundResults,{data})).includes('No partial totals'));
});
test('fund portfolio locally pages a bounded saved response',()=>{
    const data=fixture();data.positions=Array.from({length:6},(_,i)=>({...data.positions[0],scheme:'synthetic-'+(i+1)}));
    const html=renderToStaticMarkup(React.createElement(SavedFundResults,{data,page:1}));
    assert.ok(html.includes('synthetic-6'));assert.ok(!html.includes('synthetic-1'));
});
