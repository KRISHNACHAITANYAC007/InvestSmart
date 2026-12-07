import {validReport} from './reportPresentation.js';

/** Export only the public report contract, never arbitrary response metadata. */
export function prepareReportDownload(report, mode) {
    if (!['direct', 'grouped'].includes(mode) || !validReport(report)) {
        throw Error('A valid loaded report is required.');
    }
    const bucket = value => ({scope:value.scope, status:value.status, change:value.change, reasonCodes:[...value.reasonCodes]});
    const {coverage, limits} = report;
    const data = {
        format:'investsmart-selected-journal-report-v1',
        simulation:'EDUCATIONAL_PAPER_ONLY',
        currency:'INR',
        fromInclusive:report.fromInclusive,
        toExclusive:report.toExclusive,
        cashChangeView:mode,
        warnings:[
            'Selected journal evidence only; complete financial history is not certified.',
            'Selected changes are not profit, expenses or opening/closing balances.',
            'Direct and grouped cash-change views are alternatives; do not add them together.',
            'Row amounts are magnitudes, not signed cash changes. Unavailable is not zero.',
            'All loaded rows are included, not just the displayed page. Truncation flags still apply.',
            'Money is represented by exact decimal strings; do not convert it to floating-point numbers.',
        ],
        coverage:{initialized:coverage.initialized, initializedAt:coverage.initializedAt,
            startsBeforeInitialization:coverage.startsBeforeInitialization, completeFinancialHistory:false},
        limits:{selectedRowLimit:limits.selectedRowLimit, rowsTruncated:limits.rowsTruncated,
            fundingEvidenceTruncated:limits.fundingEvidenceTruncated},
        selectedChanges:(mode === 'direct' ? report.directChanges : report.groupedChanges).map(bucket),
        rows:report.rows.map(row => ({ordinal:row.ordinal, occurredAt:row.occurredAt, action:row.action,
            amount:row.amount, interpretationStatus:row.interpretationStatus, reasonCodes:[...row.reasonCodes]})),
        unavailableScopes:report.unavailableScopes.map(value => ({scope:value.scope,
            status:value.status, reasonCodes:[...value.reasonCodes]})),
    };
    return {
        filename:`investsmart-journal-${report.fromInclusive.slice(0,10)}-${report.toExclusive.slice(0,10)}-${mode}.json`,
        content:JSON.stringify(data, null, 2) + '\n',
    };
}

/** User-initiated local download; no new API call, account lookup or browser storage. */
export function downloadReport(report, mode, environment = globalThis) {
    return downloadPreparedReport(prepareReportDownload(report, mode), environment);
}

/** Shared cleanup for explicitly validated and projected report data. */
export function downloadPreparedReport(prepared, environment = globalThis) {
    const {document, URL, Blob, setTimeout} = environment;
    const url = URL.createObjectURL(new Blob([prepared.content], {type:'application/json;charset=utf-8'}));
    let link;
    let scheduled = false;
    try {
        link = document.createElement('a');
        link.href = url;
        link.download = prepared.filename;
        document.body.appendChild(link);
        link.click();
        // Give the browser time to consume the URL; never retain it indefinitely.
        setTimeout(() => URL.revokeObjectURL(url), 1000);
        scheduled = true;
    } finally {
        link?.remove();
        if (!scheduled) URL.revokeObjectURL(url);
    }
}
