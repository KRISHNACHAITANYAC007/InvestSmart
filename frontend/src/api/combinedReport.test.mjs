import test from 'node:test';
import assert from 'node:assert/strict';
import React from 'react';
import {renderToStaticMarkup} from 'react-dom/server';
import CombinedReportResults from '../pages/CombinedReportResults.js';
import {downloadPreparedReport} from './reportDownload.js';
import {validCombinedReport,prepareCombinedDownload,assignmentFields} from './combinedReport.js';
function fixture(){
    const bucket=scope=>({scope,status:'VERIFIED_SUPPLIED_CHANGE',change:'0.00',reasonCodes:['SUPPLIED_JOURNAL_ONLY']});
    const journal={fromInclusive:'2026-11-25T05:00:00Z',toExclusive:'2026-11-25T06:00:00Z',coverage:{initialized:true,initializedAt:'2026-11-25T05:00:00Z',startsBeforeInitialization:false,completeFinancialHistory:false},limits:{selectedRowLimit:1000,rowsTruncated:false,fundingEvidenceTruncated:false},rows:[{ordinal:1,occurredAt:'2026-11-25T05:00:00Z',action:'SETTLED_CREDIT',amount:'9007199254740993.25',interpretationStatus:'SETTLED_CREDIT',reasonCodes:[]}],directChanges:['SELECTED_JOURNAL_SETTLED_CHANGE','SELECTED_JOURNAL_RESERVED_CHANGE'].map(bucket),groupedChanges:['SELECTED_GROUPED_SETTLED_CHANGE','SELECTED_GROUPED_RESERVED_CHANGE'].map(bucket),unavailableScopes:['COMPLETE_ACCOUNT_EXPENSES','ACCOUNT_PROFIT_LOSS','HISTORICAL_BALANCES'].map(scope=>({scope,status:'UNAVAILABLE',reasonCodes:['HISTORY_NOT_CERTIFIED']}))};
    return {format:'investsmart-combined-financial-v1',simulation:'EDUCATIONAL_PAPER_ONLY',currency:'INR',completeAccountFinancialHistory:false,journal,
        assignment:{scope:'STORED_ASSIGNMENT_LIFECYCLES',status:'VERIFIED_SELECTED_LIFECYCLES',amounts:{assignmentCount:1,...Object.fromEntries(assignmentFields.map(k=>[k,'0.00'])),grossPremium:'9007199254740993.25',openingFees:'0.01',assignmentFees:'0.02',netPremium:'9007199254740993.22',equityPurchaseNotional:'500.00',originalCashCollateral:'500.02',collateralSpent:'500.02'}},
        futures:{scope:'STORED_FUTURES_LIFECYCLES',status:'VERIFIED_SELECTED_LIFECYCLES',amounts:{positionCount:1,markCount:2,postedVariation:'-100.00',recordedFees:'2.00',postedVariationLessFees:'-102.00',reservedMargin:'0.00'}}};
}
test('combined contract rejects contradictory scopes, decimal arithmetic and limits',()=>{
    const r=fixture();assert.ok(validCombinedReport(r,{from:r.journal.fromInclusive,to:r.journal.toExclusive}));
    for(const alter of [r=>r.assignment.amounts.netPremium='9007199254740993.23',r=>r.futures.amounts.postedVariationLessFees='-98.00',r=>r.assignment.amounts.grossPremium=10,r=>r.futures.amounts.positionCount=11,r=>r.futures.amounts.markCount=1001,r=>r.assignment.amounts.assignmentCount=0,r=>r.assignment.scope='PERIOD',r=>r.completeAccountFinancialHistory=true,r=>r.futures.amounts.reservedMargin='-1.00']){
        const bad=fixture();alter(bad);assert.equal(validCombinedReport(bad),false);assert.throws(()=>prepareCombinedDownload(bad,'direct'));
    }
    assert.equal(validCombinedReport(r,{from:r.journal.fromInclusive,to:'2026-11-26T00:00:00Z'}),false);
});
test('assignment display and export require exact collateral and transfer conservation',()=>{
    for(const alter of [
        a=>a.originalCashCollateral='500.03',
        a=>a.additionalCashPaid='0.01',
        a=>a.equitySaleNotional='1.00',
        a=>{a.equityPurchaseNotional='0.00';a.collateralSpent='0.02';a.originalCashCollateral='0.02';}
    ]){
        const r=fixture();alter(r.assignment.amounts);
        assert.equal(validCombinedReport(r),false);assert.throws(()=>prepareCombinedDownload(r,'direct'));
        assert.ok(renderToStaticMarkup(React.createElement(CombinedReportResults,{report:r})).includes('Combined evidence is unavailable'));
    }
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

test('combined renderer separates lifecycle evidence, unknown amounts and exact signed money',()=>{
    const r=fixture();r.limitations=['PRIVATE_MARKER'];r.assignment.amounts.privateId='PRIVATE_MARKER';
    let html=renderToStaticMarkup(React.createElement(CombinedReportResults,{report:r}));
    assert.ok(html.includes('not total economic P&amp;L'));assert.ok(html.includes('-₹102.00'));assert.ok(html.includes('₹0.00'));assert.ok(!html.includes('PRIVATE_MARKER'));
    r.futures.status='MARK_LIMIT_EXCEEDED';r.futures.amounts=null;
    html=renderToStaticMarkup(React.createElement(CombinedReportResults,{report:r}));
    assert.ok(html.includes('Futures mark limit reached'));assert.ok(html.includes('Unavailable is not zero'));assert.ok(!html.includes('-₹102.00'));
    r.assignment.amounts.netPremium='1.00';assert.ok(renderToStaticMarkup(React.createElement(CombinedReportResults,{report:r})).includes('Combined evidence is unavailable'));
});
test('loaded combined download uses projected JSON and releases temporary browser resources',async()=>{
    const calls=[];const link={click(){calls.push('click');},remove(){calls.push('remove');}};
    const environment={Blob,document:{createElement(){return link;},body:{appendChild(){calls.push('append');}}},
        URL:{createObjectURL(blob){calls.push(blob);return 'blob:synthetic';},revokeObjectURL(){calls.push('revoke');}},
        setTimeout(fn){calls.push(fn);}};
    const r=fixture();downloadPreparedReport(prepareCombinedDownload(r,'direct'),environment);
    assert.equal(JSON.parse(await calls[0].text()).assignment.amounts.netPremium,'9007199254740993.22');
    assert.ok(link.download.endsWith('-direct.json'));assert.equal(calls.at(-1),'remove');calls.find(v=>typeof v==='function')();assert.equal(calls.at(-1),'revoke');
});

test('coupon and redemption sections remain separate in screen and loaded export',()=>{
    const r=fixture();
    r.coupons={scope:'SAVED_COUPON_CREDITS_IN_POSTING_PERIOD',status:'VERIFIED_SAVED_PAYMENTS',amounts:{paymentCount:1,postedIncome:'10.50'}};
    r.redemptions={scope:'SAVED_REDEMPTION_CREDITS_IN_POSTING_PERIOD',status:'VERIFIED_SAVED_REDEMPTIONS',amounts:{receiptCount:1,redeemedUnits:2,proceeds:'200.00',acquisitionCash:null,privateId:'PRIVATE_MARKER'}};
    assert.ok(validCombinedReport(r));
    const saved=JSON.parse(prepareCombinedDownload(r,'direct').content);
    assert.equal(saved.coupons.amounts.postedIncome,'10.50');assert.equal(saved.redemptions.amounts.proceeds,'200.00');
    assert.equal(saved.redemptions.amounts.acquisitionCash,null);assert.equal(saved.redemptions.amounts.privateId,undefined);
    const html=renderToStaticMarkup(React.createElement(CombinedReportResults,{report:r}));
    assert.ok(html.includes('Redemption proceeds (not profit)'));assert.ok(html.includes('Unavailable'));assert.ok(html.includes('₹10.50'));
    assert.ok(saved.warnings.some(w=>w.includes('20 saved coupon records and 20 saved redemption receipts')));
    const limited=structuredClone(r);
    limited.coupons.status='COUPON_LIMIT_EXCEEDED';limited.coupons.amounts=null;
    limited.redemptions.status='REDEMPTION_LIMIT_EXCEEDED';limited.redemptions.amounts=null;
    const limitedHtml=renderToStaticMarkup(React.createElement(CombinedReportResults,{report:limited}));
    assert.ok(limitedHtml.includes('Saved coupon record limit reached'));
    assert.ok(limitedHtml.includes('Saved redemption receipt limit reached'));
    assert.equal(JSON.parse(prepareCombinedDownload(limited,'direct').content).redemptions.amounts,null);
    r.journal.directChanges[0].reasonCodes=['FUNDING_LIMIT','PRIVATE_MARKER'];
    assert.deepEqual(JSON.parse(prepareCombinedDownload(r,'direct').content).journal.selectedChanges[0].reasonCodes,['FUNDING_LIMIT','EVIDENCE_UNAVAILABLE']);
    r.redemptions.amounts.redeemedUnits=0;assert.equal(validCombinedReport(r),false);
    r.redemptions.amounts.redeemedUnits=2;r.coupons.amounts.postedIncome='0.00';assert.equal(validCombinedReport(r),false);
    const old=JSON.parse(prepareCombinedDownload(fixture(),'direct').content);
    assert.equal(old.coupons.amounts,null);assert.equal(old.redemptions.amounts,null);
});

test('option terminal results stay separate and exact in display and loaded export',()=>{
    const r=fixture();
    r.optionTerminals={scope:'STORED_OPTION_BUYBACK_AND_EXPIRY_LIFECYCLES',status:'VERIFIED_SELECTED_LIFECYCLES',amounts:{buybackCount:1,expiryCount:1,grossPremium:'40.00',openingFees:'6.00',terminalFees:'4.00',buybackCost:'40.00',netOptionPnl:'-10.00',privateId:'PRIVATE_MARKER'}};
    assert.ok(validCombinedReport(r));const saved=JSON.parse(prepareCombinedDownload(r,'direct').content);
    assert.equal(saved.optionTerminals.amounts.netOptionPnl,'-10.00');assert.equal(saved.optionTerminals.amounts.privateId,undefined);
    assert.ok(renderToStaticMarkup(React.createElement(CombinedReportResults,{report:r})).includes('Net selected option P&amp;L'));
    for(const change of [{netOptionPnl:'-9.00'},{buybackCount:0},{expiryCount:10}]){
        const bad=structuredClone(r);Object.assign(bad.optionTerminals.amounts,change);assert.equal(validCombinedReport(bad),false);
    }
    r.optionTerminals.status='OPTION_TERMINAL_LIMIT_EXCEEDED';r.optionTerminals.amounts=null;
    assert.ok(validCombinedReport(r));assert.equal(JSON.parse(prepareCombinedDownload(r,'direct').content).optionTerminals.amounts,null);
    assert.equal(JSON.parse(prepareCombinedDownload(fixture(),'direct').content).optionTerminals.amounts,null);
});

test('fund and SIP cash scope remains separate and exact in display and export',()=>{
    const r=fixture();
    r.funds={scope:'SAVED_FUND_EXECUTIONS_IN_APPLICATION_PERIOD',status:'VERIFIED_SAVED_EXECUTIONS',amounts:{directPurchaseCount:1,sipPurchaseCount:1,redemptionCount:1,directPurchaseCash:'100.00',sipPurchaseCash:'100.00',redemptionProceeds:'61.00',recordedFees:'2.73',privateId:'PRIVATE_MARKER'}};
    assert.ok(validCombinedReport(r));
    const saved=JSON.parse(prepareCombinedDownload(r,'direct').content);
    assert.equal(saved.funds.amounts.redemptionProceeds,'61.00');assert.equal(saved.funds.amounts.privateId,undefined);
    assert.ok(renderToStaticMarkup(React.createElement(CombinedReportResults,{report:r})).includes('Net redemption proceeds (not profit)'));
    r.funds.amounts.directPurchaseCount=0;assert.equal(validCombinedReport(r),false);
    r.funds.status='FUND_HISTORY_LIMIT_EXCEEDED';r.funds.amounts=null;
    assert.ok(validCombinedReport(r));assert.equal(JSON.parse(prepareCombinedDownload(r,'direct').content).funds.amounts,null);
    assert.equal(JSON.parse(prepareCombinedDownload(fixture(),'direct').content).funds.amounts,null);
});

test('listed ETF and bond executions preserve exact separate cash and refuse invalid evidence',()=>{
    const r=fixture();
    r.listed={scope:'SAVED_LISTED_EXECUTIONS_IN_APPLICATION_PERIOD',status:'VERIFIED_SAVED_EXECUTIONS',amounts:{
        etf:{purchaseCount:1,saleCount:1,purchaseCash:'402.00',saleProceeds:'329.00',recordedFees:'3.00',privateId:'PRIVATE_MARKER'},
        bond:{purchaseCount:1,saleCount:0,purchaseCash:'9007199254740993.25',saleProceeds:'0.00',recordedFees:'1.00'}}};
    assert.ok(validCombinedReport(r));
    const saved=JSON.parse(prepareCombinedDownload(r,'direct').content);
    assert.equal(saved.listed.amounts.etf.saleProceeds,'329.00');
    assert.equal(saved.listed.amounts.bond.purchaseCash,'9007199254740993.25');
    assert.equal(saved.listed.amounts.etf.privateId,undefined);
    const html=renderToStaticMarkup(React.createElement(CombinedReportResults,{report:r}));
    assert.ok(html.includes('ETF purchases and sales'));assert.ok(html.includes('Bond purchases and sales'));
    assert.ok(html.includes('Net sale proceeds (not profit)'));assert.ok(html.includes('₹329.00'));
    const bad=structuredClone(r);bad.listed.amounts.etf.saleCount=0;assert.equal(validCombinedReport(bad),false);
    bad.listed.amounts.etf.saleCount=1000;assert.equal(validCombinedReport(bad),false);
    r.listed.status='LISTED_HISTORY_LIMIT_EXCEEDED';r.listed.amounts=null;
    assert.ok(validCombinedReport(r));assert.equal(JSON.parse(prepareCombinedDownload(r,'direct').content).listed.amounts,null);
    assert.equal(JSON.parse(prepareCombinedDownload(fixture(),'direct').content).listed.amounts,null);
});
