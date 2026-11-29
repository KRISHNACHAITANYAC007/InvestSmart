import {createElement as h} from 'react';
import {reportMoney} from '../api/reportPresentation.js';
import ReportEvidenceNotes from './ReportEvidenceNotes.js';
const actions={SETTLED_CREDIT:'Settled credit',WITHDRAW:'Withdrawal',PENDING_CREDIT:'Pending credit',RESERVE:'Reservation',SPEND:'Reserved spend',RELEASE:'Refund',SETTLE:'Settlement transfer',REALIZED_CHARGE:'Combined charge',LINK_DELIVERIES:'Delivery information'};
const meanings={SETTLED_CREDIT:'Settled-credit record.',WITHDRAWAL:'Withdrawal record.',PENDING_CREDIT:'Pending credit; not settled cash.',RESERVATION:'Funds set aside; not spending.',RESERVED_SPEND:'Spending from reserved funds.',REFUND:'Refund record; source evidence may be incomplete.',SETTLEMENT_TRANSFER:'Transfer between cash buckets; not new income.',COMPOSITE_CHARGE:'Combined charge; use the selected cash-change view.',DELIVERY_METADATA:'Delivery information; not a cash movement.',UNSUPPORTED:'Unsupported record; no cash meaning established.',INVALID:'Invalid evidence; no cash meaning established.'};
export default function ReportResults({report,mode,page}){
    const buckets=mode==='direct'?report.directChanges:report.groupedChanges;
    return h('section',{'aria-label':'Selected report results'},
        h('p',null,`UTC range: ${report.fromInclusive} to ${report.toExclusive} (end excluded).`),
        !report.coverage.initialized&&h('p',{role:'status'},'This account has no settlement opening record. Cash changes are unavailable.'),
        report.coverage.startsBeforeInitialization&&h('p',{role:'status'},'This range starts before the account opening record. Earlier history is not certified.'),
        (report.limits.rowsTruncated||report.limits.fundingEvidenceTruncated)&&h('p',{role:'status'},'Evidence limit reached. These results are incomplete; narrow the date range. Unavailable amounts are not zero.'),
        h('dl',{className:'report-changes'},['SETTLED_CHANGE','RESERVED_CHANGE'].map((suffix,i)=>{const bucket=buckets.find(b=>b.scope?.endsWith(suffix));return h('div',{key:suffix},h('dt',null,i===0?'Selected settled-cash change':'Selected reserved-cash change'),h('dd',null,bucket?.status==='VERIFIED_SUPPLIED_CHANGE'?reportMoney(bucket.change):'Unavailable'));})),
        h('p',null,'These selected changes are not profit, expenses or opening/closing balances. Complete account totals and historical balances are unavailable.'),
        h(ReportEvidenceNotes,{buckets,unavailableScopes:report.unavailableScopes}),
        report.rows.length===0?h('p',null,'No saved journal rows in this range. This does not certify complete history.'):
            h('div',{className:'report-table-scroll',tabIndex:0,role:'region','aria-label':'Saved journal rows'},h('table',null,
                h('caption',null,'Saved journal rows · amounts are magnitudes, not signed cash changes'),
                h('thead',null,h('tr',null,['Row','Time (UTC)','Action','Magnitude','Record meaning'].map(text=>h('th',{key:text,scope:'col'},text)))),
                h('tbody',null,report.rows.slice(page*50,page*50+50).map(row=>h('tr',{key:row.ordinal},h('td',null,row.ordinal),h('td',null,row.occurredAt),h('td',null,actions[row.action]??'Unknown action'),h('td',null,reportMoney(row.amount)),h('td',null,meanings[row.interpretationStatus]??'Evidence unavailable; no cash meaning established.')))))));
}
