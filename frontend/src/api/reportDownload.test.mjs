import test from 'node:test';
import assert from 'node:assert/strict';
import {prepareReportDownload, downloadReport} from './reportDownload.js';

function response() {
    const summary = scope => ({scope, status:'VERIFIED_SUPPLIED_CHANGE', change:'-9007199254740993.25', reasonCodes:['SUPPLIED_JOURNAL_ONLY']});
    return {
        fromInclusive:'2026-11-25T05:00:00Z', toExclusive:'2026-11-25T06:00:00Z',
        coverage:{initialized:true, initializedAt:'2026-11-25T05:00:00Z', startsBeforeInitialization:false, completeFinancialHistory:false},
        limits:{selectedRowLimit:1000, rowsTruncated:false, fundingEvidenceTruncated:false},
        rows:Array.from({length:51}, (_, i) => ({ordinal:i+1, occurredAt:'2026-11-25T05:00:00Z',
            action:'SETTLED_CREDIT', amount:i===0 ? null : '9007199254740993.25', interpretationStatus:'SETTLED_CREDIT', reasonCodes:[]})),
        directChanges:['SELECTED_JOURNAL_SETTLED_CHANGE','SELECTED_JOURNAL_RESERVED_CHANGE'].map(summary),
        groupedChanges:['SELECTED_GROUPED_SETTLED_CHANGE','SELECTED_GROUPED_RESERVED_CHANGE'].map(summary),
        unavailableScopes:['COMPLETE_ACCOUNT_EXPENSES','ACCOUNT_PROFIT_LOSS','HISTORICAL_BALANCES'].map(scope => ({scope,status:'UNAVAILABLE',reasonCodes:['HISTORY_NOT_CERTIFIED']})),
    };
}

test('download includes all loaded rows, exact money and only the selected alternative', () => {
    const report = response();
    report.groupedChanges[0].change = '0.00';
    const original = structuredClone(report);
    const prepared = prepareReportDownload(report, 'grouped');
    const data = JSON.parse(prepared.content);
    assert.equal(data.rows.length, 51);
    assert.equal(data.rows[0].amount, null);
    assert.equal(data.rows[50].amount, '9007199254740993.25');
    assert.equal(data.selectedChanges[0].change, '0.00');
    assert.equal(data.selectedChanges[1].change, '-9007199254740993.25');
    assert.ok(data.selectedChanges.every(b => b.scope.startsWith('SELECTED_GROUPED_')));
    assert.equal(data.directChanges, undefined);
    assert.equal(data.groupedChanges, undefined);
    assert.equal(data.coverage.completeFinancialHistory, false);
    assert.ok(data.warnings.some(w => w.includes('not profit')));
    assert.equal(data.unavailableScopes.length, 3);
    assert.equal(prepared.filename, 'investsmart-journal-2026-11-25-2026-11-25-grouped.json');
    assert.deepEqual(report, original);
    const direct = JSON.parse(prepareReportDownload(report, 'direct').content);
    assert.ok(direct.selectedChanges.every(b => b.scope.startsWith('SELECTED_JOURNAL_')));
});

test('explicit allowlist excludes extra internal metadata at every level', () => {
    const report = response();
    for (const object of [report, report.coverage, report.limits, report.rows[0], report.directChanges[0], report.groupedChanges[0], report.unavailableScopes[0]]) {
        object.privateProof = 'PRIVATE_MARKER';
        object.userId = 'PRIVATE_ACCOUNT';
    }
    for (const mode of ['direct','grouped']) {
        const {content} = prepareReportDownload(report, mode);
        assert.ok(!content.includes('PRIVATE_MARKER'));
        assert.ok(!content.includes('PRIVATE_ACCOUNT'));
        assert.ok(!content.includes('privateProof'));
    }
});

test('journal export sanitizes unknown diagnostic values in every section and preserves public reasons', () => {
    const report=response();
    const sections=[report.rows[0],...report.directChanges,...report.groupedChanges,...report.unavailableScopes];
    for(const section of sections)section.reasonCodes=['FUNDING_LIMIT','PRIVATE_MARKER','ANOTHER_PRIVATE_MARKER','FUNDING_LIMIT'];
    const original=structuredClone(report);
    for(const mode of ['direct','grouped']){
        const {content}=prepareReportDownload(report,mode);
        assert.ok(!content.includes('PRIVATE_MARKER'));
        const saved=JSON.parse(content);
        for(const section of [saved.rows[0],...saved.selectedChanges,...saved.unavailableScopes])
            assert.deepEqual(section.reasonCodes,['FUNDING_LIMIT','EVIDENCE_UNAVAILABLE']);
    }
    assert.deepEqual(report,original);
});

test('incomplete evidence stays unavailable and never becomes zero', () => {
    const report = response();
    report.limits.rowsTruncated = true;
    report.limits.fundingEvidenceTruncated = true;
    for (const bucket of [...report.directChanges,...report.groupedChanges]) {
        bucket.status = 'UNAVAILABLE'; bucket.change = null;
    }
    const data = JSON.parse(prepareReportDownload(report,'direct').content);
    assert.equal(data.limits.rowsTruncated, true);
    assert.equal(data.limits.fundingEvidenceTruncated, true);
    assert.ok(data.selectedChanges.every(b => b.status === 'UNAVAILABLE' && b.change === null));
    report.rows = [];
    report.coverage.initialized = false; report.coverage.initializedAt = null;
    assert.deepEqual(JSON.parse(prepareReportDownload(report,'direct').content).rows, []);
});

test('invalid reports, unknown view and fabricated complete totals are rejected', () => {
    for (const report of [null, {}, {...response(), rows:[{}]}, {...response(), coverage:{...response().coverage,completeFinancialHistory:true}}]) {
        assert.throws(() => prepareReportDownload(report,'direct'));
    }
    for (const mode of ['both','../private',null,undefined]) assert.throws(() => prepareReportDownload(response(),mode));
});

function browser({failClick=false}={}) {
    const calls=[];
    const link={click(){calls.push('click');if(failClick)throw Error('synthetic click failure');},remove(){calls.push('remove');}};
    const environment={Blob,document:{createElement(tag){assert.equal(tag,'a');return link;},body:{appendChild(value){assert.equal(value,link);calls.push('append');}}},
        URL:{createObjectURL(blob){calls.push(blob);return 'blob:fixture';},revokeObjectURL(url){assert.equal(url,'blob:fixture');calls.push('revoke');}},
        setTimeout(callback,delay){assert.equal(delay,1000);calls.push(callback);}};
    return {calls,link,environment};
}

test('local download uses JSON Blob and releases its temporary link and URL', async () => {
    const {calls,link,environment}=browser();
    downloadReport(response(),'direct',environment);
    assert.equal(link.download,'investsmart-journal-2026-11-25-2026-11-25-direct.json');
    assert.equal(link.href,'blob:fixture');
    assert.equal(calls[0].type,'application/json;charset=utf-8');
    assert.equal(JSON.parse(await calls[0].text()).rows.length,51);
    assert.equal(calls.at(-1),'remove');
    const cleanup=calls.find(value=>typeof value==='function');
    cleanup(); assert.equal(calls.at(-1),'revoke');
});

test('failed click releases temporary resources and invalid reports allocate nothing', () => {
    const failed=browser({failClick:true});
    assert.throws(()=>downloadReport(response(),'direct',failed.environment));
    assert.deepEqual(failed.calls.slice(-2),['remove','revoke']);
    assert.ok(!failed.calls.some(value=>typeof value==='function'));
    const invalid=browser();
    assert.throws(()=>downloadReport(null,'direct',invalid.environment));
    assert.deepEqual(invalid.calls,[]);
});
