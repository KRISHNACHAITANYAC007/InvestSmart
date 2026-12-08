import {validReport} from './reportPresentation.js';
import {prepareReportDownload} from './reportDownload.js';

const VERIFIED='VERIFIED_SELECTED_LIFECYCLES';
const object=v=>v!==null&&typeof v==='object'&&!Array.isArray(v);
const count=(v,max)=>Number.isInteger(v)&&v>=0&&v<=max;
const money=(v,signed=false)=>typeof v==='string'&&/^-?(0|[1-9]\d{0,19})\.\d{2}$/.test(v)&&v!=='-0.00'&&(signed||!v.startsWith('-'));
const cents=v=>BigInt(v.replace('.',''));
export const assignmentFields=Object.freeze(['grossPremium','openingFees','assignmentFees','netPremium','equityPurchaseNotional','equitySaleNotional','originalCashCollateral','collateralSpent','collateralReleased','additionalCashPaid','assignmentCashReceived']);
export const futuresFields=Object.freeze(['postedVariation','recordedFees','postedVariationLessFees','reservedMargin']);
export const optionTerminalFields=Object.freeze(['grossPremium','openingFees','terminalFees','buybackCost','netOptionPnl']);
const optionTerminalScope='STORED_OPTION_BUYBACK_AND_EXPIRY_LIFECYCLES';
const incomplete=['INCOMPLETE_EVIDENCE','INVALID_EVIDENCE'];
function section(value,scope,statuses,check){
    if(!object(value)||value.scope!==scope)return false;
    return value.status===VERIFIED?object(value.amounts)&&check(value.amounts):statuses.includes(value.status)&&value.amounts===null;
}
function assignment(a){
    return count(a.assignmentCount,100)&&assignmentFields.every(k=>money(a[k],k==='netPremium'))&&
        cents(a.grossPremium)-cents(a.openingFees)-cents(a.assignmentFees)===cents(a.netPremium)&&
        cents(a.originalCashCollateral)===cents(a.collateralSpent)+cents(a.collateralReleased)&&
        cents(a.collateralSpent)+cents(a.additionalCashPaid)===cents(a.equityPurchaseNotional)+cents(a.assignmentFees)&&
        cents(a.assignmentCashReceived)===cents(a.equitySaleNotional)&&
        (a.assignmentCount===0||cents(a.equityPurchaseNotional)+cents(a.equitySaleNotional)>0n)&&
        (a.assignmentCount!==0||assignmentFields.every(k=>a[k]==='0.00'));
}
function futures(a){
    return count(a.positionCount,10)&&count(a.markCount,1000)&&futuresFields.every(k=>money(a[k],k==='postedVariation'||k==='postedVariationLessFees'))&&
        cents(a.postedVariation)-cents(a.recordedFees)===cents(a.postedVariationLessFees)&&
        (a.positionCount!==0||(a.markCount===0&&futuresFields.every(k=>a[k]==='0.00')));
}
function optionTerminals(a){
    return count(a.buybackCount,10)&&count(a.expiryCount,10)&&a.buybackCount+a.expiryCount<=10&&
        optionTerminalFields.every(k=>money(a[k],k==='netOptionPnl'))&&
        cents(a.grossPremium)-cents(a.openingFees)-cents(a.terminalFees)-cents(a.buybackCost)===cents(a.netOptionPnl)&&
        (a.buybackCount!==0||a.buybackCost==='0.00')&&
        (a.buybackCount+a.expiryCount!==0||optionTerminalFields.every(k=>a[k]==='0.00'));
}
const couponScope='SAVED_COUPON_CREDITS_IN_POSTING_PERIOD',redemptionScope='SAVED_REDEMPTION_CREDITS_IN_POSTING_PERIOD';
function periodSection(value,scope,verified,limit,check){
    // Older v1 responses lack these additive sections. Missing evidence is never zero.
    if(value===undefined)return true;
    if(!object(value)||value.scope!==scope)return false;
    return value.status===verified?object(value.amounts)&&check(value.amounts):[...incomplete,limit].includes(value.status)&&value.amounts===null;
}
const fundScope='SAVED_FUND_EXECUTIONS_IN_APPLICATION_PERIOD';
const fundFields=['directPurchaseCount','sipPurchaseCount','redemptionCount','directPurchaseCash','sipPurchaseCash','redemptionProceeds','recordedFees'];
function funds(a){
    const counts=[a.directPurchaseCount,a.sipPurchaseCount,a.redemptionCount];
    const cash=[a.directPurchaseCash,a.sipPurchaseCash,a.redemptionProceeds];
    return counts.every(n=>count(n,1000))&&counts.reduce((x,y)=>x+y,0)<=1000&&
        cash.every((v,i)=>money(v)&&(counts[i]===0?v==='0.00':cents(v)>0n))&&money(a.recordedFees)&&
        (counts.some(n=>n>0)||a.recordedFees==='0.00');
}
const listedScope='SAVED_LISTED_EXECUTIONS_IN_APPLICATION_PERIOD';
const listedFields=['purchaseCount','saleCount','purchaseCash','saleProceeds','recordedFees'];
function listedProduct(a){
    return object(a)&&count(a.purchaseCount,1000)&&count(a.saleCount,1000)&&money(a.purchaseCash)&&money(a.saleProceeds)&&money(a.recordedFees)&&
        (a.purchaseCount===0?a.purchaseCash==='0.00':cents(a.purchaseCash)>0n)&&
        (a.saleCount===0?a.saleProceeds==='0.00':cents(a.saleProceeds)>0n)&&
        (a.purchaseCount+a.saleCount>0||a.recordedFees==='0.00');
}
function listed(a){
    return listedProduct(a.etf)&&listedProduct(a.bond)&&
        a.etf.purchaseCount+a.etf.saleCount+a.bond.purchaseCount+a.bond.saleCount<=1000;
}
function coupons(a){return count(a.paymentCount,20)&&money(a.postedIncome)&&(a.paymentCount===0?a.postedIncome==='0.00':cents(a.postedIncome)>0n);}
function redemptions(a){
    return count(a.receiptCount,20)&&count(a.redeemedUnits,200000000000)&&a.redeemedUnits>=a.receiptCount&&
        a.redeemedUnits<=10000000000*a.receiptCount&&money(a.proceeds)&&(a.acquisitionCash===null||money(a.acquisitionCash))&&
        (a.receiptCount===0?a.proceeds==='0.00'&&a.acquisitionCash==='0.00':
            cents(a.proceeds)>0n&&(a.acquisitionCash===null||cents(a.acquisitionCash)>0n));
}
export function validCombinedReport(data,range){
    return object(data)&&data.format==='investsmart-combined-financial-v1'&&data.simulation==='EDUCATIONAL_PAPER_ONLY'&&data.currency==='INR'&&
        data.completeAccountFinancialHistory===false&&validReport(data.journal,range)&&
        section(data.assignment,'STORED_ASSIGNMENT_LIFECYCLES',incomplete,assignment)&&
        section(data.futures,'STORED_FUTURES_LIFECYCLES',[...incomplete,'POSITION_LIMIT_EXCEEDED','MARK_LIMIT_EXCEEDED'],futures)&&
        periodSection(data.coupons,couponScope,'VERIFIED_SAVED_PAYMENTS','COUPON_LIMIT_EXCEEDED',coupons)&&
        periodSection(data.redemptions,redemptionScope,'VERIFIED_SAVED_REDEMPTIONS','REDEMPTION_LIMIT_EXCEEDED',redemptions)&&
        periodSection(data.optionTerminals,optionTerminalScope,VERIFIED,'OPTION_TERMINAL_LIMIT_EXCEEDED',optionTerminals)&&
        periodSection(data.funds,fundScope,'VERIFIED_SAVED_EXECUTIONS','FUND_HISTORY_LIMIT_EXCEEDED',funds)&&
        periodSection(data.listed,listedScope,'VERIFIED_SAVED_EXECUTIONS','LISTED_HISTORY_LIMIT_EXCEEDED',listed);
}
function project(section,fields){
    return {scope:section.scope,status:section.status,amounts:section.amounts===null?null:Object.fromEntries(fields.map(k=>[k,section.amounts[k]]))};
}
function projectListed(section){
    if(!section||section.amounts===null)return {scope:listedScope,status:section?.status??'INCOMPLETE_EVIDENCE',amounts:null};
    const amounts=Object.fromEntries(['etf','bond'].map(p=>[p,Object.fromEntries(listedFields.map(k=>[k,section.amounts[p][k]]))]));
    return {scope:listedScope,status:section.status,amounts};
}
/** Exact loaded response, no fresh request or arbitrary metadata. */
export function prepareCombinedDownload(report,mode){
    if(!validCombinedReport(report))throw Error('A valid loaded combined report is required.');
    const journal=JSON.parse(prepareReportDownload(report.journal,mode).content);
    const data={format:'investsmart-loaded-combined-financial-v1',simulation:'EDUCATIONAL_PAPER_ONLY',currency:'INR',completeAccountFinancialHistory:false,
        journal,assignment:project(report.assignment,['assignmentCount',...assignmentFields]),futures:project(report.futures,['positionCount','markCount',...futuresFields]),
        coupons:project(report.coupons??{scope:couponScope,status:'INCOMPLETE_EVIDENCE',amounts:null},['paymentCount','postedIncome']),
        redemptions:project(report.redemptions??{scope:redemptionScope,status:'INCOMPLETE_EVIDENCE',amounts:null},['receiptCount','redeemedUnits','proceeds','acquisitionCash']),
        optionTerminals:project(report.optionTerminals??{scope:optionTerminalScope,status:'INCOMPLETE_EVIDENCE',amounts:null},['buybackCount','expiryCount',...optionTerminalFields]),
        funds:project(report.funds??{scope:fundScope,status:'INCOMPLETE_EVIDENCE',amounts:null},fundFields),
        listed:projectListed(report.listed),
        warnings:['Journal covers only the requested UTC period. Assignment and futures figures describe stored lifecycles, NOT period totals.',
            'Journal and product measures overlap. Do not add them. Assignment net premium is not total economic P&L.',
            'Coupon income and redemption proceeds cover the selected posting period. Redemption proceeds are not profit; acquisition cash includes fees and dirty price and may be unavailable.',
            'Option buyback and unassigned expiry results describe at most 10 stored terminal lifecycles, not period totals; they exclude assignments and open positions.',
            'Fund execution cash and embedded fees cover local application time, not cost basis or profit. Do not subtract fees again. At most 1000 saved fund executions are reconciled.',
            'ETF and bond purchase cash and net sale proceeds already reflect fees; pending reservations, coupons and maturity receipts are excluded. No cost basis or profit is inferred.',
            'Unavailable is not zero. No complete account history, account P&L, historical balances, unrealized P&L, tax or account expense total.',
            'Limits: 1000 journal rows, 1000 trade records, 100 assignments, 10 futures positions, 1000 aggregate marks, 20 saved coupon records and 20 saved redemption receipts. Database scan cost not certified.',
            'This file reflects the loaded response, not a new server snapshot. Amounts are exact decimal strings.']};
    return {filename:`investsmart-combined-${journal.fromInclusive.slice(0,10)}-${journal.toExclusive.slice(0,10)}-${mode}.json`,content:JSON.stringify(data,null,2)+'\n'};
}
