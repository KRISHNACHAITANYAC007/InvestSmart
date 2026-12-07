import {validReport} from './reportPresentation.js';
import {prepareReportDownload} from './reportDownload.js';

const VERIFIED='VERIFIED_SELECTED_LIFECYCLES';
const object=v=>v!==null&&typeof v==='object'&&!Array.isArray(v);
const count=(v,max)=>Number.isInteger(v)&&v>=0&&v<=max;
const money=(v,signed=false)=>typeof v==='string'&&/^-?(0|[1-9]\d{0,19})\.\d{2}$/.test(v)&&v!=='-0.00'&&(signed||!v.startsWith('-'));
const cents=v=>BigInt(v.replace('.',''));
export const assignmentFields=Object.freeze(['grossPremium','openingFees','assignmentFees','netPremium','equityPurchaseNotional','equitySaleNotional','originalCashCollateral','collateralSpent','collateralReleased','additionalCashPaid','assignmentCashReceived']);
export const futuresFields=Object.freeze(['postedVariation','recordedFees','postedVariationLessFees','reservedMargin']);
const incomplete=['INCOMPLETE_EVIDENCE','INVALID_EVIDENCE'];
function section(value,scope,statuses,check){
    if(!object(value)||value.scope!==scope)return false;
    return value.status===VERIFIED?object(value.amounts)&&check(value.amounts):statuses.includes(value.status)&&value.amounts===null;
}
function assignment(a){
    return count(a.assignmentCount,100)&&assignmentFields.every(k=>money(a[k],k==='netPremium'))&&
        cents(a.grossPremium)-cents(a.openingFees)-cents(a.assignmentFees)===cents(a.netPremium)&&
        (a.assignmentCount!==0||assignmentFields.every(k=>a[k]==='0.00'));
}
function futures(a){
    return count(a.positionCount,10)&&count(a.markCount,1000)&&futuresFields.every(k=>money(a[k],k==='postedVariation'||k==='postedVariationLessFees'))&&
        cents(a.postedVariation)-cents(a.recordedFees)===cents(a.postedVariationLessFees)&&
        (a.positionCount!==0||(a.markCount===0&&futuresFields.every(k=>a[k]==='0.00')));
}
export function validCombinedReport(data,range){
    return object(data)&&data.format==='investsmart-combined-financial-v1'&&data.simulation==='EDUCATIONAL_PAPER_ONLY'&&data.currency==='INR'&&
        data.completeAccountFinancialHistory===false&&validReport(data.journal,range)&&
        section(data.assignment,'STORED_ASSIGNMENT_LIFECYCLES',incomplete,assignment)&&
        section(data.futures,'STORED_FUTURES_LIFECYCLES',[...incomplete,'POSITION_LIMIT_EXCEEDED','MARK_LIMIT_EXCEEDED'],futures);
}
function project(section,fields){
    return {scope:section.scope,status:section.status,amounts:section.amounts===null?null:Object.fromEntries(fields.map(k=>[k,section.amounts[k]]))};
}
/** Exact loaded response, no fresh request or arbitrary metadata. */
export function prepareCombinedDownload(report,mode){
    if(!validCombinedReport(report))throw Error('A valid loaded combined report is required.');
    const journal=JSON.parse(prepareReportDownload(report.journal,mode).content);
    const known=new Set(['HISTORY_NOT_CERTIFIED','OTHER_PRODUCT_COVERAGE_UNVERIFIED','PORTFOLIO_METHOD_NOT_RECONCILED','SELECTED_ROW_ONLY','INVALID_ACTION','UNSUPPORTED_ACTION','EVIDENCE_UNAVAILABLE','SELECTED_COMPLETE_GROUPS_ONLY_NO_ACCOUNT_TOTAL','SUPPLIED_JOURNAL_ONLY']);
    for(const row of [...journal.rows,...journal.selectedChanges,...journal.unavailableScopes]){
        row.reasonCodes=[...new Set(row.reasonCodes.map(code=>known.has(code)?code:'EVIDENCE_UNAVAILABLE'))];
    }
    const data={format:'investsmart-loaded-combined-financial-v1',simulation:'EDUCATIONAL_PAPER_ONLY',currency:'INR',completeAccountFinancialHistory:false,
        journal,assignment:project(report.assignment,['assignmentCount',...assignmentFields]),futures:project(report.futures,['positionCount','markCount',...futuresFields]),
        warnings:['Journal covers only the requested UTC period. Assignment and futures figures describe stored lifecycles, NOT period totals.',
            'Journal and product measures overlap. Do not add them. Assignment net premium is not total economic P&L.',
            'Unavailable is not zero. No complete account history, account P&L, historical balances, unrealized P&L, tax or account expense total.',
            'Limits: 1000 journal rows, 1000 trade records, 100 assignments, 10 futures positions, 1000 aggregate marks. Database scan cost not certified.',
            'This file reflects the loaded response, not a new server snapshot. Amounts are exact decimal strings.']};
    return {filename:`investsmart-combined-${journal.fromInclusive.slice(0,10)}-${journal.toExclusive.slice(0,10)}-${mode}.json`,content:JSON.stringify(data,null,2)+'\n'};
}
