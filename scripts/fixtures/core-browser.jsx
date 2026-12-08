import React,{useState} from 'react';
import {createRoot} from 'react-dom/client';
import {AuthContext} from '../../frontend/src/context/authContext.js';
import api from '../../frontend/src/api/api.js';
import {assignmentFields} from '../../frontend/src/api/combinedReport.js';
import Reports from '../../frontend/src/pages/Reports.jsx';
import AfterMarketOrders from '../../frontend/src/pages/AfterMarketOrders.jsx';
import BasketOrders from '../../frontend/src/pages/BasketOrders.jsx';
import PriceAlerts from '../../frontend/src/pages/PriceAlerts.jsx';
import '../../frontend/src/index.css';
import '../../frontend/src/styles/ui.css';

function fixture(){
    const bucket=scope=>({scope,status:'VERIFIED_SUPPLIED_CHANGE',change:'0.00',reasonCodes:['SUPPLIED_JOURNAL_ONLY']});
    const journal={fromInclusive:'2026-11-25T05:00:00Z',toExclusive:'2026-11-25T06:00:00Z',coverage:{initialized:true,initializedAt:'2026-11-25T05:00:00Z',startsBeforeInitialization:false,completeFinancialHistory:false},limits:{selectedRowLimit:1000,rowsTruncated:false,fundingEvidenceTruncated:false},rows:[{ordinal:1,occurredAt:'2026-11-25T05:00:00Z',action:'SETTLED_CREDIT',amount:'9007199254740993.25',interpretationStatus:'SETTLED_CREDIT',reasonCodes:[]}],directChanges:['SELECTED_JOURNAL_SETTLED_CHANGE','SELECTED_JOURNAL_RESERVED_CHANGE'].map(bucket),groupedChanges:['SELECTED_GROUPED_SETTLED_CHANGE','SELECTED_GROUPED_RESERVED_CHANGE'].map(bucket),unavailableScopes:['COMPLETE_ACCOUNT_EXPENSES','ACCOUNT_PROFIT_LOSS','HISTORICAL_BALANCES'].map(scope=>({scope,status:'UNAVAILABLE',reasonCodes:['HISTORY_NOT_CERTIFIED']}))};
    return {format:'investsmart-combined-financial-v1',simulation:'EDUCATIONAL_PAPER_ONLY',currency:'INR',completeAccountFinancialHistory:false,journal,
        assignment:{scope:'STORED_ASSIGNMENT_LIFECYCLES',status:'VERIFIED_SELECTED_LIFECYCLES',amounts:{assignmentCount:1,...Object.fromEntries(assignmentFields.map(k=>[k,'0.00'])),grossPremium:'9007199254740993.25',openingFees:'0.01',assignmentFees:'0.02',netPremium:'9007199254740993.22',equityPurchaseNotional:'500.00',originalCashCollateral:'500.02',collateralSpent:'500.02'}},
        futures:{scope:'STORED_FUTURES_LIFECYCLES',status:'VERIFIED_SELECTED_LIFECYCLES',amounts:{positionCount:1,markCount:2,postedVariation:'-100.00',recordedFees:'2.00',postedVariationLessFees:'-102.00',reservedMargin:'0.00'}}};
}
const combined=fixture();
combined.funds={scope:'SAVED_FUND_EXECUTIONS_IN_APPLICATION_PERIOD',status:'VERIFIED_SAVED_EXECUTIONS',amounts:{directPurchaseCount:1,sipPurchaseCount:1,redemptionCount:1,directPurchaseCash:'100.00',sipPurchaseCash:'100.00',redemptionProceeds:'61.00',recordedFees:'2.73'}};
combined.listed={scope:'SAVED_LISTED_EXECUTIONS_IN_APPLICATION_PERIOD',status:'VERIFIED_SAVED_EXECUTIONS',amounts:{etf:{purchaseCount:1,saleCount:1,purchaseCash:'402.00',saleProceeds:'329.00',recordedFees:'3.00'},bond:{purchaseCount:1,saleCount:0,purchaseCash:'9007199254740993.25',saleProceeds:'0.00',recordedFees:'1.00'}}};
combined.optionTerminals={scope:'STORED_OPTION_BUYBACK_AND_EXPIRY_LIFECYCLES',status:'VERIFIED_SELECTED_LIFECYCLES',amounts:{buybackCount:1,expiryCount:1,grossPremium:'40.00',openingFees:'6.00',terminalFees:'4.00',buybackCost:'40.00',netOptionPnl:'-10.00'}};
combined.coupons={scope:'SAVED_COUPON_CREDITS_IN_POSTING_PERIOD',status:'VERIFIED_SAVED_PAYMENTS',amounts:{paymentCount:1,postedIncome:'10.50'}};
combined.redemptions={scope:'SAVED_REDEMPTION_CREDITS_IN_POSTING_PERIOD',status:'VERIFIED_SAVED_REDEMPTIONS',amounts:{receiptCount:1,redeemedUnits:2,proceeds:'200.00',acquisitionCash:null}};
combined.privateMarker='FIXTURE_PRIVATE_MARKER';
const id='00000000-0000-0000-0000-000000000001',requestId='synthetic-request-0001',instrumentKey='NSE_EQ|INE000000001';
const stock={id:1,instrumentKey,symbol:'SYNTHETIC',exchange:'NSE'};
let amo={id,requestId,stockId:1,instrumentKey,quantity:2,limitPrice:'100.05',reservedCash:'200.16',status:'QUEUED'};
let basket={id,requestId,status:'RESERVED',legs:[{id:'00000000-0000-0000-0000-000000000002',ordinal:0,stockId:1,instrumentKey,quantity:2,limitPrice:'100.05',reservedCash:'200.16',status:'RESERVED',fillPrice:null,fillFee:null,fillValue:null}]};
let alert={id,requestId,stockId:1,instrumentKey,threshold:'100.05',condition:'AT_OR_ABOVE',createdAt:'2026-12-07T05:00:00Z',expiresAt:'2026-12-07T06:00:00Z',state:'ACTIVE',revision:0,lastAccepted:null};
window.coreFixture={mode:'ready',calls:[],pending:[]};
// No network fallback. Only synthetic fixture responses.
api.defaults.adapter=async config=>{
    const f=window.coreFixture;
    f.calls.push({url:config.url,method:config.method});
    const ok=data=>({data:structuredClone(data),status:200,config});
    if(config.url==='/auth/csrf')return ok({token:'synthetic'});
    if(config.url==='/stocks')return ok([stock]);
    if(f.mode==='delay'&&config.url.startsWith('/reports/'))await new Promise(resolve=>f.pending.push(resolve));
    if(f.mode==='failure')throw {response:{status:503},config};
    if(config.method==='delete'){
        let result;
        if(config.url==='/orders/after-market/'+id){amo={...amo,status:'CANCELLED',reservedCash:'0.00'};result={id,requestId,status:amo.status,reservedCash:amo.reservedCash};}
        else if(config.url==='/orders/baskets/'+id){basket={...basket,status:'CANCELLED',legs:basket.legs.map(l=>({...l,status:'CANCELLED',reservedCash:'0.00'}))};result=basket;}
        else if(config.url==='/alerts/price/'+id){alert={...alert,state:'CANCELLED',revision:1};result=alert;}
        else throw Error('Unexpected synthetic mutation');
        if(f.mode==='lost-cancel')throw {response:{status:503},config};
        return ok(result);
    }
    if(config.method!=='get')throw {response:{status:503},config};
    if(config.url==='/orders/after-market/requests/'+requestId)return ok(amo);
    if(config.url==='/orders/baskets/requests/'+requestId)return ok(basket);
    if(config.url==='/alerts/price/requests/'+requestId)return ok(alert);
    if(config.url==='/reports/combined-financial')return ok(combined);
    if(config.url==='/reports/journal-period')return ok(combined.journal);
    if(config.url==='/orders/after-market')return ok([amo]);
    if(config.url==='/orders/baskets')return ok([basket]);
    if(config.url==='/alerts/price')return ok([alert]);
    if(config.url==='/alerts/price/notifications')return ok([]);
    throw Error('Unexpected synthetic request: '+config.url);
};
function Fixture(){
    const [screen,setScreen]=useState('report'),[user,setUser]=useState({id:'synthetic-a'});
    const View={report:Reports,amo:AfterMarketOrders,basket:BasketOrders,alert:PriceAlerts}[screen];
    return <AuthContext.Provider value={{user}}><nav aria-label="Fixture controls" style={{display:'flex',flexWrap:'wrap',gap:8}}>
        {['report','amo','basket','alert'].map(s=><button key={s} onClick={()=>{window.coreFixture.mode='ready';setScreen(s);}}>Fixture {s}</button>)}
        <button onClick={()=>setUser({id:'synthetic-b'})}>Fixture switch account</button>
    </nav><main><View key={screen}/></main></AuthContext.Provider>;
}
createRoot(document.getElementById('root')).render(<Fixture/>);
