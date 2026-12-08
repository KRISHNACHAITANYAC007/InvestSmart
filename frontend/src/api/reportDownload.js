import {validReport} from './reportPresentation.js';

// Public diagnostic vocabulary from JournalPeriodReportMapper and PeriodSummaryEligibility.
// Never reflect an arbitrary server diagnostic into an exported file.
const knownReasons=new Set([
    'SUPPLIED_JOURNAL_ONLY','HISTORY_NOT_CERTIFIED','OTHER_PRODUCT_COVERAGE_UNVERIFIED','PORTFOLIO_METHOD_NOT_RECONCILED',
    'INPUT_UNAVAILABLE','CONTRADICTORY_EVIDENCE','STALE_ASSESSMENT','ACCOUNT_NOT_INITIALIZED','BEFORE_INITIALIZATION',
    'JOURNAL_LIMIT','FUNDING_LIMIT','GROUPING_UNAVAILABLE','UNSUPPORTED_ACTION','INVALID_ACTION','MISSING_FUNDING',
    'CONFLICTING_FUNDING','UNKNOWN_REFUND_DESTINATION','COMPOSITE_EFFECT_OUTSIDE_DIRECT_SCOPE',
    'GROUP_SOURCE_UNAVAILABLE','GROUP_SOURCE_LIMIT','GROUP_SOURCE_CONFLICT','GLOBAL_GROUP_PARTITION_CONFLICT',
    'CHARGE_CHILD_OUTSIDE_PERIOD','MALFORMED_GROUP_SOURCE','INVALID_GROUP_CHANGE','GROUP_CHANGE_LIMIT',
    'DIRECT_CHANGE_UNAVAILABLE_OR_INVALID','SELECTED_COMPLETE_GROUPS_ONLY_NO_ACCOUNT_TOTAL','EVIDENCE_UNAVAILABLE','SELECTED_ROW_ONLY',
]);
const safeReasons=codes=>[...new Set(codes.map(code=>knownReasons.has(code)?code:'EVIDENCE_UNAVAILABLE'))];

/** Export only the public report contract, never arbitrary response metadata. */
export function prepareReportDownload(report, mode) {
    if (!['direct', 'grouped'].includes(mode) || !validReport(report)) {
        throw Error('A valid loaded report is required.');
    }
    const bucket = value => ({scope:value.scope, status:value.status, change:value.change, reasonCodes:safeReasons(value.reasonCodes)});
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
            amount:row.amount, interpretationStatus:row.interpretationStatus, reasonCodes:safeReasons(row.reasonCodes)})),
        unavailableScopes:report.unavailableScopes.map(value => ({scope:value.scope,
            status:value.status, reasonCodes:safeReasons(value.reasonCodes)})),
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
