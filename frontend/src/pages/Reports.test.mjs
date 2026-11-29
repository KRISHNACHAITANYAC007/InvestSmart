import test from 'node:test';
import assert from 'node:assert/strict';

import React from 'react';
import {renderToStaticMarkup} from 'react-dom/server';
import ReportResults from './ReportResults.js';
test('report result markup preserves unknown/zero, hides unknown actions and pages locally',async()=>{
        const report={fromInclusive:'2026-11-25T05:00:00Z',toExclusive:'2026-11-26T05:00:00Z',coverage:{initialized:false},limits:{rowsTruncated:true,fundingEvidenceTruncated:false},rows:Array.from({length:51},(_,i)=>({ordinal:i+1,occurredAt:`saved-time-${i}`,action:'private-action-marker',amount:null})),directChanges:[],groupedChanges:[{scope:'SELECTED_GROUPED_SETTLED_CHANGE',status:'UNAVAILABLE',change:null},{scope:'SELECTED_GROUPED_RESERVED_CHANGE',status:'VERIFIED_SUPPLIED_CHANGE',change:'0.00'}]};
        const html=renderToStaticMarkup(React.createElement(ReportResults,{report,mode:'grouped',page:1}));
        assert.ok(html.includes('Unavailable'));assert.ok(html.includes('₹0.00'));assert.ok(html.includes('Evidence limit reached'));assert.ok(html.includes('Unknown action'));assert.ok(!html.includes('private-action-marker'));assert.ok(html.includes('saved-time-50'));assert.ok(!html.includes('saved-time-49'));assert.ok(html.includes('not profit'));
        const empty=renderToStaticMarkup(React.createElement(ReportResults,{report:{...report,rows:[]},mode:'direct',page:0}));assert.ok(empty.includes('No saved journal rows'));assert.ok(empty.includes('does not certify complete history'));

});

test('record meanings distinguish pending, reserved and metadata amounts without exposing unknown statuses',()=>{
    const report={fromInclusive:'2026-11-25T05:00:00Z',toExclusive:'2026-11-26T05:00:00Z',coverage:{initialized:true},limits:{},directChanges:[],groupedChanges:[],
        rows:['PENDING_CREDIT','RESERVATION','SETTLEMENT_TRANSFER','DELIVERY_METADATA','private-status-marker'].map((interpretationStatus,i)=>({ordinal:i+1,occurredAt:'2026-11-25T05:00:00Z',action:'UNKNOWN',amount:i===4?null:'10.00',interpretationStatus}))};
    const html=renderToStaticMarkup(React.createElement(ReportResults,{report,mode:'direct',page:0}));
    for(const text of ['Record meaning','not settled cash','not spending','not new income','not a cash movement','no cash meaning established','Unavailable'])assert.ok(html.includes(text));
    assert.ok(!html.includes('private-status-marker'));
    assert.ok(html.includes('not profit'));
});
