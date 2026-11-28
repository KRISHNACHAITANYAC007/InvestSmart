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
