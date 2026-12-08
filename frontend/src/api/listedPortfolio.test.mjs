import test from 'node:test';
import assert from 'node:assert/strict';
import React from 'react';
import {renderToStaticMarkup} from 'react-dom/server';
import {validListedPortfolio} from './listedPortfolio.js';
import SavedListedResults from '../components/SavedListedResults.js';
const position=()=>({product:'ETF',isin:'INE000000001',ownedUnits:4,reservedUnits:1,availableUnits:3,pendingPurchaseUnits:2,pendingPurchaseCash:'9007199254740993.25',acquisitionCash:null});
const fixture=()=>({format:'investsmart-listed-portfolio-v1',status:'VERIFIED_SAVED_HOLDINGS',completeAccountPortfolio:false,instrumentLimit:20,positions:[position()]});
test('saved holdings reject contradictory units, unsupported scope and imprecise cash',()=>{
    assert.ok(validListedPortfolio(fixture()));
    for(const change of [p=>p.availableUnits=4,p=>p.reservedUnits=5,p=>p.pendingPurchaseCash=4,p=>p.pendingPurchaseUnits=0,p=>p.acquisitionCash='0.00',p=>p.ownedUnits=0]){
        const data=fixture();change(data.positions[0]);assert.equal(validListedPortfolio(data),false);
    }
    const duplicate=fixture();duplicate.positions.push(position());assert.equal(validListedPortfolio(duplicate),false);
    const bad=fixture();bad.completeAccountPortfolio=true;assert.equal(validListedPortfolio(bad),false);
});
test('saved holdings present exact cash and unknown acquisition cost without internal metadata',()=>{
    const data=fixture();data.positions[0].privateProof='PRIVATE_MARKER';
    const html=renderToStaticMarkup(React.createElement(SavedListedResults,{data}));
    for(const value of ['Owned units','Reserved sale units','Pending purchase units','₹9,00,71,99,25,47,40,993.25','Unavailable'])assert.ok(html.includes(value),value);
    assert.ok(!html.includes('PRIVATE_MARKER'));
    data.status='INCOMPLETE_EVIDENCE';data.positions=[];assert.ok(renderToStaticMarkup(React.createElement(SavedListedResults,{data})).includes('Unavailable is not zero'));
    data.status='INSTRUMENT_LIMIT_EXCEEDED';assert.ok(renderToStaticMarkup(React.createElement(SavedListedResults,{data})).includes('No partial totals'));
});
test('saved holdings page only the loaded snapshot',()=>{
    const data=fixture();data.positions=Array.from({length:6},(_,i)=>({...position(),isin:'INE00000000'+(i+1)}));
    assert.ok(validListedPortfolio(data));
    const html=renderToStaticMarkup(React.createElement(SavedListedResults,{data,page:1}));
    assert.ok(html.includes('INE000000006'));assert.ok(!html.includes('INE000000001'));
});
