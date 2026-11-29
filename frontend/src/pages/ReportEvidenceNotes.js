import {createElement as h} from 'react';

const labels={SELECTED_JOURNAL_SETTLED_CHANGE:'Selected settled-cash change',SELECTED_JOURNAL_RESERVED_CHANGE:'Selected reserved-cash change',SELECTED_GROUPED_SETTLED_CHANGE:'Selected settled-cash change',SELECTED_GROUPED_RESERVED_CHANGE:'Selected reserved-cash change',COMPLETE_ACCOUNT_EXPENSES:'Complete account expenses',ACCOUNT_PROFIT_LOSS:'Account profit or loss',HISTORICAL_BALANCES:'Historical balances'};
const reasons={
    SUPPLIED_JOURNAL_ONLY:'Only selected journal rows are covered.',
    HISTORY_NOT_CERTIFIED:'Complete financial history has not been certified.',
    OTHER_PRODUCT_COVERAGE_UNVERIFIED:'Records for every account product have not been verified.',
    PORTFOLIO_METHOD_NOT_RECONCILED:'The portfolio calculation has not been reconciled with this report.',
    ACCOUNT_NOT_INITIALIZED:'The account opening record is missing.',BEFORE_INITIALIZATION:'The range includes time before the account opening record.',
    JOURNAL_LIMIT:'The saved-row limit was reached; narrow the date range.',FUNDING_LIMIT:'The funding-evidence limit was reached; narrow the date range.',
    MISSING_FUNDING:'Supporting funding records are missing.',CONFLICTING_FUNDING:'Supporting funding records conflict.',
    UNKNOWN_REFUND_DESTINATION:'The destination of a refund is unknown.',
    CONTRADICTORY_EVIDENCE:'Some supporting records disagree.',STALE_ASSESSMENT:'The supplied assessment is no longer current.',
    UNSUPPORTED_ACTION:'Some actions are not supported by this summary.',INVALID_ACTION:'Some records cannot be interpreted safely.',
    COMPOSITE_EFFECT_OUTSIDE_DIRECT_SCOPE:'Combined-charge effects are outside the direct-row summary.',
    SELECTED_COMPLETE_GROUPS_ONLY_NO_ACCOUNT_TOTAL:'Only complete selected charge groups are covered; this is not an account total.',
    CHARGE_CHILD_OUTSIDE_PERIOD:'A supporting charge record lies outside the selected range.',
    GROUP_SOURCE_LIMIT:'The charge-group evidence limit was reached.',GROUP_CHANGE_LIMIT:'The grouped-change limit was reached.',
    GROUP_SOURCE_CONFLICT:'Supporting charge-group records conflict.',GLOBAL_GROUP_PARTITION_CONFLICT:'Charge groups cannot be separated consistently.',
};

/** Fixed text only; unknown diagnostic codes are never reflected into the screen. */
export default function ReportEvidenceNotes({buckets,unavailableScopes=[]}) {
    return h('details',null,h('summary',null,'Report scope and evidence'),
        h('p',null,'Unavailable is not zero. These notes describe saved evidence, not a complete account statement.'),
        [...buckets,...unavailableScopes].map((bucket,index)=>h('section',{key:index},
            h('h3',null,labels[bucket.scope]??'Report figure'),
            h('p',null,bucket.status==='VERIFIED_SUPPLIED_CHANGE'?'Verified selected change only.':'Unavailable.'),
            h('ul',null,[...new Set((bucket.reasonCodes?.length?bucket.reasonCodes:['EVIDENCE_UNAVAILABLE'])
                .map(code=>reasons[code]??'Supporting evidence is unavailable or has not been verified.'))]
                .map((text,i)=>h('li',{key:i},text))))));
}
