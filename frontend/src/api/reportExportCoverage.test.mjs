import test from 'node:test';
import assert from 'node:assert/strict';
import {prepareReportDownload} from './reportDownload.js';
import {validReport} from './reportPresentation.js';

function fixture() {
    const bucket=scope=>({scope,status:'VERIFIED_SUPPLIED_CHANGE',change:'9007199254740993.25',reasonCodes:['SUPPLIED_JOURNAL_ONLY']});
    return {fromInclusive:'2026-11-25T05:00:00Z',toExclusive:'2026-11-25T06:00:00Z',
        coverage:{initialized:true,initializedAt:'2026-11-25T05:00:00Z',startsBeforeInitialization:false,completeFinancialHistory:false},
        limits:{selectedRowLimit:1000,rowsTruncated:false,fundingEvidenceTruncated:false},
        rows:[{ordinal:1,occurredAt:'2026-11-25T05:00:00.000000001Z',action:'SETTLED_CREDIT',amount:'9007199254740993.25',interpretationStatus:'SETTLED_CREDIT',reasonCodes:[]}],
        directChanges:['SELECTED_JOURNAL_SETTLED_CHANGE','SELECTED_JOURNAL_RESERVED_CHANGE'].map(bucket),
        groupedChanges:['SELECTED_GROUPED_SETTLED_CHANGE','SELECTED_GROUPED_RESERVED_CHANGE'].map(bucket),
        unavailableScopes:['COMPLETE_ACCOUNT_EXPENSES','ACCOUNT_PROFIT_LOSS','HISTORICAL_BALANCES'].map(scope=>({scope,status:'UNAVAILABLE',reasonCodes:['HISTORY_NOT_CERTIFIED']}))};
}
function unavailable(report){for(const b of [...report.directChanges,...report.groupedChanges]){b.status='UNAVAILABLE';b.change=null;}}
test('contradictory coverage fails closed in both export alternatives',()=>{
    for(const mode of ['direct','grouped']){
        const report=fixture();report.coverage.initializedAt='2026-11-25T05:00:00.000000001Z';
        assert.equal(validReport(report),false);assert.throws(()=>prepareReportDownload(report,mode));
        report.coverage.startsBeforeInitialization=true;
        assert.throws(()=>prepareReportDownload(report,mode));
        unavailable(report);
        const saved=JSON.parse(prepareReportDownload(report,mode).content);
        assert.equal(saved.coverage.initializedAt,report.coverage.initializedAt);
        assert.equal(saved.coverage.startsBeforeInitialization,true);
        assert.ok(saved.selectedChanges.every(b=>b.status==='UNAVAILABLE'&&b.change===null));
    }
});
test('valid boundary exports preserve exact money and never combine alternatives',()=>{
    for(const mode of ['direct','grouped']){
        const report=fixture();report.coverage.initializedAt='2026-11-25T04:59:59.999999999Z';
        const saved=JSON.parse(prepareReportDownload(report,mode).content);
        assert.deepEqual(saved.selectedChanges,report[mode+'Changes']);
        assert.equal(saved.rows[0].amount,report.rows[0].amount);
        assert.equal(saved.rows[0].occurredAt,report.rows[0].occurredAt);
        assert.equal(saved.directChanges,undefined);assert.equal(saved.groupedChanges,undefined);
        assert.equal(saved.coverage.completeFinancialHistory,false);
    }
});
