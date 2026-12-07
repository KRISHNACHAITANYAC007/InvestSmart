import test from 'node:test';
import assert from 'node:assert/strict';
import {validCombinedReport,prepareCombinedDownload,assignmentFields} from './combinedReport.js';
function fixture(){
    const bucket=scope=>({scope,status:'VERIFIED_SUPPLIED_CHANGE',change:'0.00',reasonCodes:['SUPPLIED_JOURNAL_ONLY']});
    const journal={fromInclusive:'2026-11-25T05:00:00Z',toExclusive:'2026-11-25T06:00:00Z',coverage:{initialized:true,initializedAt:'2026-11-25T05:00:00Z',startsBeforeInitialization:false,completeFinancialHistory:false},limits:{selectedRowLimit:1000,rowsTruncated:false,fundingEvidenceTruncated:false},rows:[{ordinal:1,occurredAt:'2026-11-25T05:00:00Z',action:'SETTLED_CREDIT',amount:'9007199254740993.25',interpretationStatus:'SETTLED_CREDIT',reasonCodes:[]}],directChanges:['SELECTED_JOURNAL_SETTLED_CHANGE','SELECTED_JOURNAL_RESERVED_CHANGE'].map(bucket),groupedChanges:['SELECTED_GROUPED_SETTLED_CHANGE','SELECTED_GROUPED_RESERVED_CHANGE'].map(bucket),unavailableScopes:['COMPLETE_ACCOUNT_EXPENSES','ACCOUNT_PROFIT_LOSS','HISTORICAL_BALANCES'].map(scope=>({scope,status:'UNAVAILABLE',reasonCodes:['HISTORY_NOT_CERTIFIED']}))};
    return {format:'investsmart-combined-financial-v1',simulation:'EDUCATIONAL_PAPER_ONLY',currency:'INR',completeAccountFinancialHistory:false,journal,
        assignment:{scope:'STORED_ASSIGNMENT_LIFECYCLES',status:'VERIFIED_SELECTED_LIFECYCLES',amounts:{assignmentCount:1,...Object.fromEntries(assignmentFields.map(k=>[k,'0.00'])),grossPremium:'9007199254740993.25',openingFees:'0.01',assignmentFees:'0.02',netPremium:'9007199254740993.22'}},
        futures:{scope:'STORED_FUTURES_LIFECYCLES',status:'VERIFIED_SELECTED_LIFECYCLES',amounts:{positionCount:1,markCount:2,postedVariation:'-100.00',recordedFees:'2.00',postedVariationLessFees:'-102.00',reservedMargin:'0.00'}}};
}
test('combined contract rejects contradictory scopes, decimal arithmetic and limits',()=>{
    const r=fixture();assert.ok(validCombinedReport(r,{from:r.journal.fromInclusive,to:r.journal.toExclusive}));
    for(const alter of [r=>r.assignment.amounts.netPremium='9007199254740993.23',r=>r.futures.amounts.postedVariationLessFees='-98.00',r=>r.assignment.amounts.grossPremium=10,r=>r.futures.amounts.positionCount=11,r=>r.futures.amounts.markCount=1001,r=>r.assignment.amounts.assignmentCount=0,r=>r.assignment.scope='PERIOD',r=>r.completeAccountFinancialHistory=true,r=>r.futures.amounts.reservedMargin='-1.00']){
        const bad=fixture();alter(bad);assert.equal(validCombinedReport(bad),false);assert.throws(()=>prepareCombinedDownload(bad,'direct'));
    }
    assert.equal(validCombinedReport(r,{from:r.journal.fromInclusive,to:'2026-11-26T00:00:00Z'}),false);
});
test('unavailable never becomes zero and contradictory values fail closed',()=>{
    const r=fixture();r.futures.status='MARK_LIMIT_EXCEEDED';assert.equal(validCombinedReport(r),false);r.futures.amounts=null;
    assert.ok(validCombinedReport(r));assert.equal(JSON.parse(prepareCombinedDownload(r,'grouped').content).futures.amounts,null);
});
test('loaded combined export preserves exact decimals, one cash view and excludes metadata',()=>{
    const r=fixture();r.privateId='PRIVATE_MARKER';r.assignment.amounts.privateId='PRIVATE_MARKER';r.futures.privateId='PRIVATE_MARKER';r.limitations=['PRIVATE_MARKER'];r.journal.rows[0].reasonCodes=['PRIVATE_MARKER'];
    const original=structuredClone(r);const {content,filename}=prepareCombinedDownload(r,'grouped');const saved=JSON.parse(content);
    assert.equal(saved.assignment.amounts.netPremium,'9007199254740993.22');assert.equal(saved.futures.amounts.postedVariationLessFees,'-102.00');
    assert.equal(saved.journal.directChanges,undefined);assert.ok(saved.journal.selectedChanges.every(b=>b.scope.startsWith('SELECTED_GROUPED_')));
    assert.ok(!content.includes('PRIVATE_MARKER'));assert.ok(filename.endsWith('-grouped.json'));assert.deepEqual(r,original);
});
