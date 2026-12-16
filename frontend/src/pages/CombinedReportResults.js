import {createElement as h} from 'react';
import {reportMoney} from '../api/reportPresentation.js';
import {validCombinedReport} from '../api/combinedReport.js';
const statuses={INCOMPLETE_EVIDENCE:'Supporting evidence is incomplete.',INVALID_EVIDENCE:'Saved evidence is inconsistent.',POSITION_LIMIT_EXCEEDED:'Futures position limit reached.',MARK_LIMIT_EXCEEDED:'Futures mark limit reached.',COUPON_LIMIT_EXCEEDED:'Saved coupon record limit reached.',REDEMPTION_LIMIT_EXCEEDED:'Saved redemption receipt limit reached.',OPTION_TERMINAL_LIMIT_EXCEEDED:'Saved option terminal limit reached.',FUND_HISTORY_LIMIT_EXCEEDED:'Saved fund execution history limit reached.',LISTED_HISTORY_LIMIT_EXCEEDED:'Saved listed execution history limit reached.'};
const assignmentLabels={assignmentCount:'Verified assignments',grossPremium:'Gross premium',openingFees:'Opening fees',assignmentFees:'Assignment fees',netPremium:'Net premium (not total P&L)',equityPurchaseNotional:'Equity purchase notional',equitySaleNotional:'Equity sale notional',originalCashCollateral:'Original cash collateral',collateralSpent:'Collateral spent',collateralReleased:'Collateral released',additionalCashPaid:'Additional cash paid',assignmentCashReceived:'Assignment cash received'};
const futuresLabels={positionCount:'Verified positions',markCount:'Posted marks',postedVariation:'Posted variation',recordedFees:'Recorded fees',postedVariationLessFees:'Posted variation less fees',reservedMargin:'Reserved margin'};
function periodProduct(title,section,verified,labels,description){
    const amounts=section?.status===verified?section.amounts:null;
    return h('section',{className:'report-product-summary','aria-label':title},h('h3',null,title),h('p',null,description),
        amounts===null||amounts===undefined?h('p',{role:'status'},'Unavailable is not zero. '+(statuses[section?.status]??'Supporting evidence is unavailable or incomplete.')):
        h('dl',null,Object.entries(labels).map(([key,label])=>h('div',{key},h('dt',null,label),
            h('dd',null,amounts[key]===null?'Unavailable':key.endsWith('Count')||key==='redeemedUnits'?amounts[key]:reportMoney(amounts[key]))))));
}
const listedLabels={purchaseCount:'Completed purchases',saleCount:'Completed sales',purchaseCash:'Purchase cash (including fees)',saleProceeds:'Net sale proceeds (not profit)',recordedFees:'Recorded fees (already reflected in cash)'};
function listedProduct(report,key,title){
    const section=report.listed;
    return periodProduct(title,section?{status:section.status,amounts:section.amounts?.[key]??null}:undefined,
        'VERIFIED_SAVED_EXECUTIONS',listedLabels,'Saved executions by local application time in the selected UTC period. Pending reservations, coupons and maturity receipts are excluded. No cost basis or profit is inferred.');
}
function product(title,section,labels){
    const content=section.status!=='VERIFIED_SELECTED_LIFECYCLES'
        ?h('p',{role:'status'},'Unavailable. '+(statuses[section.status]??'Supporting evidence is unavailable.')+' Unavailable is not zero.')
        :h('dl',null,Object.entries(labels).map(([key,label])=>h('div',{key},h('dt',null,label),h('dd',null,key.endsWith('Count')?section.amounts[key]:reportMoney(section.amounts[key])))));
    return h('section',{className:'report-product-summary','aria-label':title},h('h3',null,title),
        h('p',null,'Stored lifecycle evidence as of the loaded response; not restricted to the selected journal period.'),content);
}
export default function CombinedReportResults({report}){
    if(!validCombinedReport(report))return h('p',{role:'alert'},'Combined evidence is unavailable.');
    return h('section',{'aria-label':'Stored product financial evidence'},
        h('h2',null,'Separate product evidence'),
        h('p',null,'Do not add journal changes to these figures or sum notional, collateral and premium measures. Assignment net premium is not total economic P&L.'),
        h('p',null,'No complete account history, total account profit, historical balances, unrealized profit or tax figures are available. Futures totals can include owner-local simulated margins, charges and settlement marks, not exchange-authoritative data.'),
        h('p',null,'Evidence limits: 100 assignments, 10 futures positions, 1,000 marks, 20 saved coupon records and 20 saved redemption receipts; database scan cost is not certified.'),
        product('Option assignments',report.assignment,assignmentLabels),product('Futures',report.futures,futuresLabels),
        periodProduct('Option buybacks and unassigned expiries',report.optionTerminals,'VERIFIED_SELECTED_LIFECYCLES',{buybackCount:'Verified buybacks',expiryCount:'Verified unassigned expiries',grossPremium:'Gross premium',openingFees:'Opening fees',terminalFees:'Terminal fees',buybackCost:'Buyback cost',netOptionPnl:'Net selected option P&L'},'Stored results for at most ten buybacks and unassigned expiries, not journal-period or total account P&L. Excludes assignments and open positions.'),
        periodProduct('Mutual fund and SIP executions',report.funds,'VERIFIED_SAVED_EXECUTIONS',{directPurchaseCount:'Direct purchases',sipPurchaseCount:'SIP purchases',redemptionCount:'Redemptions',directPurchaseCash:'Direct purchase cash (including fees)',sipPurchaseCash:'SIP purchase cash (including fees)',redemptionProceeds:'Net redemption proceeds (not profit)',recordedFees:'Recorded fees (already reflected in cash)'},'Saved fund executions by local application time in the selected UTC period. At most 1,000 owner executions are reconciled. No cost basis or profit is inferred.'),
        listedProduct(report,'etf','ETF purchases and sales'),listedProduct(report,'bond','Bond purchases and sales'),
        periodProduct('Bond coupon income',report.coupons,'VERIFIED_SAVED_PAYMENTS',{paymentCount:'Verified payments',postedIncome:'Posted coupon income'},'Saved virtual coupon credits in the selected UTC posting period. Already included in journal cash changes.'),
        periodProduct('Bond redemption proceeds',report.redemptions,'VERIFIED_SAVED_REDEMPTIONS',{receiptCount:'Verified receipts',redeemedUnits:'Redeemed units',proceeds:'Redemption proceeds (not profit)',acquisitionCash:'Acquisition cash (including fees and dirty price)'},'Saved virtual redemption credits in the selected UTC posting period. Acquisition cash is unavailable when earlier sales require a cost-basis allocation.'));
}
