import React,{useState} from 'react';
import {createRoot} from 'react-dom/client';
import {AuthContext} from '../../frontend/src/context/authContext.js';
import api from '../../frontend/src/api/api.js';
import {assignmentFields} from '../../frontend/src/api/combinedReport.js';
import ProtectedRoute from '../../frontend/src/ProtectedRoute.jsx';
import App from '../../frontend/src/App.jsx';
import {AuthProvider} from '../../frontend/src/context/AuthContext.jsx';
import {MemoryRouter} from 'react-router-dom';
import Orders from '../../frontend/src/pages/Orders.jsx';
import useAccountData from '../../frontend/src/hooks/useAccountData.js';
import Reports from '../../frontend/src/pages/Reports.jsx';
import AfterMarketOrders from '../../frontend/src/pages/AfterMarketOrders.jsx';
import BasketOrders from '../../frontend/src/pages/BasketOrders.jsx';
import PriceAlerts from '../../frontend/src/pages/PriceAlerts.jsx';
import FundExecutionManagement from '../../frontend/src/components/FundExecutionManagement.jsx';
import SipManagement from '../../frontend/src/components/SipManagement.jsx';
import ListedExecutionManagement from '../../frontend/src/components/ListedExecutionManagement.jsx';
import BondReceiptHistory from '../../frontend/src/components/BondReceiptHistory.jsx';
import SavedListedPortfolio from '../../frontend/src/components/SavedListedPortfolio.jsx';
import '../../frontend/src/pages/Portfolio.css';
import SavedDerivativeHistory from '../../frontend/src/components/SavedDerivativeHistory.jsx';
import OwnedEquityDepth from '../../frontend/src/components/OwnedEquityDepth.jsx';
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
const watchlistListings=[
    {...stock,companyName:'Synthetic company',isin:'INE000000001'},
    {...stock,id:2,instrumentKey:'BSE_EQ|INE000000001',exchange:'BSE',companyName:'Synthetic company',isin:'INE000000001'}
];
let savedListing=watchlistListings[0];
let amo={id,requestId,stockId:1,instrumentKey,quantity:2,limitPrice:'100.05',reservedCash:'200.16',status:'QUEUED'};
let basket={id,requestId,status:'RESERVED',legs:[{id:'00000000-0000-0000-0000-000000000002',ordinal:0,stockId:1,instrumentKey,quantity:2,limitPrice:'100.05',reservedCash:'200.16',status:'RESERVED',fillPrice:null,fillFee:null,fillValue:null}]};
let alert={id,requestId,stockId:1,instrumentKey,threshold:'100.05',condition:'AT_OR_ABOVE',createdAt:'2026-12-07T05:00:00Z',expiresAt:'2026-12-07T06:00:00Z',state:'ACTIVE',revision:0,lastAccepted:null};
const scheme='synthetic-1',fundKey='synthetic-fund-0001',listedKey='synthetic-listed-0001',sipId='00000000-0000-4000-8000-000000000010';
let fund={id:'00000000-0000-4000-8000-000000000011',requestId:fundKey,scheme,action:'PURCHASE',requested:'100.00',units:'8.019000',gross:'99.00',fees:'1.00',cash:'100.00',unusedBudget:'0.00',navDate:'2026-12-07',settlementDate:'2026-12-09'};
let listed={id:'00000000-0000-4000-8000-000000000012',requestId:listedKey,product:'ETF',instrumentKey,side:'BUY',units:'4',status:'PENDING',price:'100.00',gross:null,fees:'2.00',cash:'402.00',tradeDate:'2026-12-07',settlementDate:'2026-12-09',maturity:null};
let sip={id:sipId,scheme,amount:'100.00',revision:'0',active:true,nextDue:'2027-01-08'};
const occurrence={scheduleId:sipId,due:'2026-12-08',revision:'0',scheme,amount:'100.00',requestId:'sip-'+sipId+'-2026-12-08',navDate:'2026-12-09',nextDue:'2027-01-08',status:'PENDING',fundId:null,lastFailure:503};
const portfolioFixture=()=>({format:'investsmart-saved-combined-portfolio-v1',completeAccountPortfolio:false,
    funds:{format:'investsmart-fund-portfolio-v1',completeAccountPortfolio:false,status:'VERIFIED_SAVED_HOLDINGS',schemeLimit:20,
        positions:[{scheme:'fund-1',ownedUnits:'8.019001',acquisitionCash:'100.00'}]},
    listed:{format:'investsmart-listed-portfolio-v1',completeAccountPortfolio:false,status:'VERIFIED_SAVED_HOLDINGS',instrumentLimit:20,
        positions:[{product:'ETF',isin:'INE000000001',ownedUnits:4,reservedUnits:1,availableUnits:3,pendingPurchaseUnits:2,pendingPurchaseCash:'201.00',acquisitionCash:'401.00'}]},
    futures:{status:'VERIFIED_SAVED_POSITIONS',positionLimit:10,markLimit:1000,positions:[{contractKey:'NSE_FO|12345',side:'LONG',units:10,expiry:'2026-12-31',status:'MARGIN_DEFICIT',reservedMargin:'0.00',postedVariation:'-100.25',recordedFees:'2.00'}]},
    securedOptions:{status:'VERIFIED_SAVED_POSITIONS',positionLimit:10,positions:[{kind:'COVERED_CALL',contractKey:'NSE_FO|12345',deliverableKey:'NSE_EQ|INE000000001',units:10,expiry:'2026-12-31',strike:'50.00',outstandingCashCollateral:'25.00',outstandingShareCollateral:10,grossPremium:'20.00',openingFee:'3.00'}]},
    equity:{status:'RECONCILED_SAVED_UNITS',instrumentLimit:20,positions:[{instrumentKey:'NSE_EQ|INE000000002',ownedUnits:15,settledUnits:12,pendingDeliveryUnits:3,pendingSaleUnits:2,conditionalSaleUnits:1,protectedShareUnits:5,unreservedUnits:7,unreservedSettledUnits:4,acquisitionCash:null}]},
    cash:{status:'SAVED_BALANCE_PROJECTION',completeFinancialHistory:false,amounts:{settledCash:'-12.00',reusableCredit:'0.00',restrictedCredit:'40.00',reservedCash:'525.00',cashDebt:'12.00',purchasableCash:'0.00',withdrawableCash:'0.00',pendingCashObligations:2,pendingDeliveryObligations:0}}});
const future={id,contractKey:'NSE_FO|123',side:'LONG',units:10,expiry:'2026-12-18',state:'MARGIN_DEFICIT',reservedMargin:'600.00',postedVariation:'-100.00',recordedFees:'2.00',postedVariationLessFees:'-102.00'};
const futureDetail={position:future,marks:[{date:'2026-12-07',price:'110.00',variation:'-100.00',fee:'0.00',marginAfter:'600.00',state:'MARGIN_DEFICIT'}],closure:null,completeFinancialHistory:false,limitation:'Saved evidence only.'};
let option={id,kind:'SECURED_PUT',state:'OPEN',contractKey:'NSE_FO|123',deliverableKey:'NSE_EQ|ABC',units:10,expiry:'2026-12-18',strike:'100.00',grossPremium:'20.00',openingFee:'2.00',originalCashCollateral:'1000.00',outstandingCashCollateral:'1000.00',outstandingShareCollateral:0,terminalDate:null,terminalFee:null,buybackCost:null,collateralSpent:null,collateralReleased:null,additionalPaid:null,assignmentNotional:null,assignmentCashReceived:null,sharesReleased:0,sharesDelivered:0,sharesReceived:0,netOptionPnl:null,assignmentNetPremium:null};
window.coreFixture={mode:'ready',calls:[],pending:[],fundKey,listedKey,sipId,account:'synthetic-a'};
const cancelledConditional=new Set(), cancelledPaper=new Set();
const shellMode=new URLSearchParams(window.location.search).get('shell');
const adminShell=shellMode==='synthetic-admin';
let shellSignedIn=adminShell||shellMode==='signed-in';
if(shellMode)window.history.replaceState(null,'',adminShell?'/admin?tab=users':'/orders');
const adminUser={id:44,name:'Synthetic review account',email:'fixture-user@example.invalid',role:'USER'};

// No network fallback. Only synthetic fixture responses.
api.defaults.adapter=async config=>{
    const f=window.coreFixture;
    f.calls.push({url:config.url,method:config.method});
    const ok=data=>({data:structuredClone(data),status:200,config});
    if(config.url==='/auth/csrf')return ok({token:'synthetic'});
    if(shellMode){
        if(config.url==='/users/me'&&config.method==='get'){
            if(!shellSignedIn)throw {response:{status:401},config};
            return ok({id:'synthetic-a',email:'synthetic@example.invalid',role:adminShell?'ADMIN':'USER',name:'Synthetic account'});
        }
        if(config.url==='/auth/lock-status')return ok({locked:false,canUnlock:false});
        if(config.url==='/auth/logout'&&config.method==='post'){shellSignedIn=false;return ok({message:'Signed out'});}
        if(!shellSignedIn&&config.url!=='/auth/lock-status')throw {response:{status:401},config};
        if(f.mode==='shell-expired'&&config.url==='/orders/me'){shellSignedIn=false;throw {response:{status:401},config};}
    }
    if(adminShell&&config.method==='get'){
        if(config.url==='/admin/overview')return ok({users:1});
        if(config.url==='/admin/users'){
            if(f.holdAdminList){
                f.holdAdminList=false;
                await new Promise(resolve=>{f.releaseAdminList=resolve;});
                delete f.releaseAdminList;
            }
            return ok({items:[adminUser],totalItems:1,totalPages:1});
        }
        if(config.url==='/admin/users/44')return ok({
            user:{...adminUser,accountStatus:'ACTIVE',emailVerified:true},
            portfolio:{balance:100000,holdingsValue:0,holdings:[]},
            sessions:[],balanceAdjustments:[],activity:[],orders:[],applications:[],alerts:[]
        });
    }
    if(config.url==='/stocks')return ok([stock]);
    if(shellMode&&f.mode==='featured-layout'&&config.url==='/market/indices')return ok([]);
    if(shellMode&&config.url==='/market/featured')return ok({items:f.mode==='featured-layout'?[{...watchlistListings[0],currentPrice:100,previousClose:99}]:[],stale:false});
    if(shellMode&&config.method==='get'&&config.url==='/watchlist/me'){
        const {id,...listing}=savedListing;
        return ok([{...listing,id:101,stockId:id,currentPrice:100,previousClose:99,dayLow:98,dayHigh:102}]);
    }
    if(shellMode&&config.method==='get'&&config.url==='/market/listings')return ok(watchlistListings);
    if(shellMode&&config.method==='get'&&config.url==='/market/quotes/SYNTHETIC')return ok({currentPrice:100});
    if(shellMode&&config.method==='post'&&config.url==='/stocks/import'){
        const body=JSON.parse(config.data);
        const listing=watchlistListings.find(item=>item.instrumentKey===body.instrumentKey&&item.symbol===body.symbol);
        if(!listing)throw Error('Unknown synthetic listing');
        return ok(listing);
    }
    if(shellMode&&config.method==='post'&&config.url==='/watchlist'){
        const listing=watchlistListings.find(item=>item.id===config.params?.stockId);
        if(!listing)throw Error('Unknown synthetic watchlist membership');
        savedListing=listing;
        return ok({message:'Synthetic watchlist updated'});
    }
    if(config.url==='/market/quotes/refresh')return ok({staleSymbols:[]});
    if(config.method==='get'&&config.url==='/orders/paper'){
        const key='paper-'+f.account, cancelled=cancelledPaper.has(key);
        if(f.mode==='paper-lost')throw {response:{status:503},config};
        return ok({summary:{reserved:cancelled?0:200,principal:0,interest:0,fees:0,value:0},positions:[],intradayPositions:[],orders:[{id:key,symbol:'PAPER-'+f.account,stock_id:1,instrument_key:stock.instrumentKey,product:'CASH',variety:'REGULAR',side:'BUY',order_kind:'LIMIT',validity:'DAY',quantity:2,filled_units:0,legs:1,filled_legs:0,status:cancelled?'CANCELLED':'PENDING',reserved_cash:cancelled?0:200,fees:0}],fills:[]});
    }
    if(config.method==='delete'&&config.url.startsWith('/orders/paper/')){
        const key='paper-'+f.account;
        if(f.mode!=='paper-lost'||config.url!=='/orders/paper/'+key||cancelledPaper.has(key))throw Error('Unexpected paper cancellation');
        cancelledPaper.add(key);
        throw {response:{status:503},config};
    }
    if(config.method==='get'&&config.url==='/orders/conditional'){
        if(f.mode==='conditional-lost')throw {response:{status:503},config};
        const key='conditional-'+f.account;
        return ok([{id:key,symbol:'CONDITIONAL-'+f.account,side:'BUY',order_kind:'LIMIT',units:2,trigger_price:100,reserved_cash:cancelledConditional.has(key)?0:200,status:cancelledConditional.has(key)?'CANCELLED':'PENDING'}]);
    }
    if(config.method==='delete'&&config.url.startsWith('/orders/conditional/')){
        const key='conditional-'+f.account;
        if(f.mode!=='conditional-lost'||config.url!=='/orders/conditional/'+key||cancelledConditional.has(key))throw Error('Unexpected conditional cancellation');
        cancelledConditional.add(key);
        throw {response:{status:503},config};
    }
    if(config.url==='/portfolio/me'||config.url==='/orders/me'){
        const owner=f.account, mode=f.mode;
        if(mode==='legacy-failure')throw {response:{status:503},config};
        if(mode==='legacy-delay'&&config.url==='/portfolio/me')await new Promise(resolve=>f.pending.push(resolve));
        if(mode==='orders-delay'&&config.url==='/orders/me')await new Promise(resolve=>f.pending.push(resolve));
        if(mode==='orders-failure'&&config.url==='/orders/me')throw {response:{status:503},config};
        return ok(config.url==='/portfolio/me'?{balance:owner==='synthetic-a'?12345:67890}:[{id:'order-'+owner,symbol:'TRADE-'+owner,companyName:'Synthetic trade',orderType:'BUY',quantity:1,price:100,totalAmount:100,status:'COMPLETED'}]);
    }
    if(config.method==='get'&&config.url.startsWith('/investments/listed-executions/bonds/')){
        const receipt={id:'00000000-0000-4000-8000-000000000021',isin:'INE000000002',eventId:'coupon-1',maturity:'2026-12-09',units:2,rate:'5.250000',amount:'10.50',status:'PAID',recordCutoff:'2026-12-08T05:00:00.000001Z',paymentDate:'2026-12-09',paidAt:'2026-12-09T05:00:00Z',postedAt:'2026-12-09T05:00:00.000001Z'};
        if(f.mode==='bond-missing')throw {response:{status:404},config};
        if(f.mode==='bond-delay')await new Promise(resolve=>f.pending.push(resolve));
        if(config.url.endsWith('/coupons'))return ok([receipt]);
        if(config.url.endsWith('/coupon-receipt'))return ok(f.mode==='bond-wrong'?{...receipt,eventId:'other-event'}:receipt);
        if(config.url.endsWith('/redemption'))return ok({...receipt,eventId:'maturity',rate:'100.000000',amount:'200.00',couponCount:1});
        throw Error('Unexpected synthetic bond read');
    }
    if(config.url==='/portfolio/saved-combined'){
        const data=portfolioFixture();
        data.funds.positions=Array.from({length:6},(_,i)=>({...data.funds.positions[0],scheme:'fund-'+(i+1)}));
        if(f.mode==='portfolio-invalid')data.cash.amounts.cashDebt='0.00';
        if(f.mode==='portfolio-partial'){data.listed.status='INCOMPLETE_EVIDENCE';data.listed.positions=[];}
        if(f.mode==='portfolio-delay'){data.funds.positions[0].scheme='stale-fund-1';await new Promise(resolve=>f.pending.push(resolve));}
        return ok(data);
    }
    const derivativeRoot='/portfolio/saved-derivatives';
    if(config.url===derivativeRoot+'/futures')return ok([future]);
    if(config.url===derivativeRoot+'/options')return ok([option]);
    if(config.url===derivativeRoot+'/futures/'+id){
        if(f.mode==='derivative-delay')await new Promise(resolve=>f.pending.push(resolve));
        return ok(futureDetail);
    }
    if(config.method==='post'&&config.url===derivativeRoot+'/options/SECURED_PUT/'+id+'/close'){
        const lost=f.mode==='derivative-lost-close';
        if(!lost&&f.mode!=='route-investment-delay')throw Error('Unexpected synthetic closure');
        if(!lost)await new Promise(resolve=>f.pending.push(resolve));
        option={...option,state:'BOUGHT_BACK',outstandingCashCollateral:'0.00',terminalDate:'2026-12-17',terminalFee:'2.00',buybackCost:'10.00',collateralSpent:'12.00',collateralReleased:'988.00',additionalPaid:'0.00',netOptionPnl:'6.00'};
        if(lost)throw {response:{status:503},config};
        return ok(option);
    }
    if(config.url===derivativeRoot+'/options/SECURED_PUT/'+id)return ok(f.mode==='derivative-wrong'?{...option,strike:'99.00'}:option);
    if(config.url.startsWith('/market/depth/')){
        const key=config.url.endsWith('/2')?'BSE_EQ|INE000000001':'NSE_EQ|INE000000001';
        const second=key.startsWith('BSE_EQ|')&&shellMode;
        const view={instrumentKey:key,status:'AVAILABLE',observedAt:new Date(Date.now()-(f.mode==='depth-stale'?61000:f.mode==='depth-expiring'?59000:0)).toISOString(),bids:[{price:second?'200.10':'100.10',quantity:second?'42':'9223372036854775807'}],asks:[{price:second?'200.20':'100.20',quantity:'1'}]};
        if(f.mode==='depth-wrong')view.instrumentKey='BSE_EQ|500209';
        if(f.mode==='depth-delay')await new Promise(resolve=>f.pending.push(resolve));
        return ok(view);
    }
    if(f.mode==='delay'&&config.url.startsWith('/reports/'))await new Promise(resolve=>f.pending.push(resolve));
    if(f.mode==='failure')throw {response:{status:503},config};
    if(config.method==='post'){
        const body=JSON.parse(config.data);
        if(config.url==='/investments/fund-executions'&&body.scheme===scheme&&body.amount==='100.00'&&body.action==='PURCHASE'){
            if(f.mode==='route-investment-delay')await new Promise(resolve=>f.pending.push(resolve));
            fund={...fund,requestId:body.requestId};window.coreFixture.fundKey=body.requestId;
            if(f.mode==='lost-investment')throw {response:{status:503},config};
            return ok(fund);
        }
        if(config.url==='/investments/sip-schedules/'+sipId+'/cancel'&&body.revision===sip.revision){
            sip={...sip,revision:'1',active:false,nextDue:null};
            if(f.mode==='lost-investment')throw {response:{status:503},config};
            return ok(sip);
        }
        if(config.url==='/investments/listed-executions/cancel'&&body.requestId===listedKey&&body.product==='ETF'&&body.instrumentKey===instrumentKey&&body.side==='BUY'&&body.units==='4'){
            if(f.mode==='route-investment-delay')await new Promise(resolve=>f.pending.push(resolve));
            listed={...listed,status:'CANCELLED'};
            if(f.mode==='lost-investment')throw {response:{status:503},config};
            return ok(listed);
        }
        throw Error('Unexpected synthetic investment mutation: '+config.url);
    }
    if(config.method==='delete'){
        if(f.mode==='route-cancel-delay'&&(config.url==='/orders/after-market/'+id||config.url==='/orders/baskets/'+id))await new Promise(resolve=>f.pending.push(resolve));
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
    if(config.url==='/investments/fund-executions')return ok({executions:[fund],hasMore:false});
    if(config.url==='/investments/fund-executions/requests/'+fund.requestId)return ok(fund);
    if(config.url==='/investments/listed-executions')return ok({rows:[listed],next:null});
    if(config.url==='/investments/listed-executions/requests/'+listedKey)return ok(listed);
    if(config.url==='/investments/sip-schedules')return ok({schedules:[sip],nextCursor:null});
    if(config.url==='/investments/sip-schedules/'+sipId)return ok(sip);
    if(config.url==='/investments/sip-schedules/'+sipId+'/occurrences')return ok({occurrences:[occurrence],nextCursor:null});
    if(config.url==='/reports/combined-financial')return ok(combined);
    if(config.url==='/reports/journal-period')return ok(combined.journal);
    if(config.url==='/orders/after-market')return ok([amo]);
    if(config.url==='/orders/baskets')return ok([basket]);
    if(config.url==='/alerts/price')return ok([alert]);
    if(config.url==='/alerts/price/notifications')return ok([]);
    throw Error('Unexpected synthetic request: '+config.url);
};
function PortfolioFixture(){return <SavedListedPortfolio kind="combined"/>;}
function DerivativeFixture(){
    const [kind,setKind]=useState('futures');
    return <><button onClick={()=>setKind(v=>v==='futures'?'options':'futures')}>Fixture change derivative kind</button><SavedDerivativeHistory kind={kind}/></>;
}
function DepthFixture(){
    const [second,setSecond]=useState(false);
    return <><button onClick={()=>setSecond(v=>!v)}>Fixture change listing</button><OwnedEquityDepth stockId={second?2:1} instrumentKey={second?'BSE_EQ|INE000000001':'NSE_EQ|INE000000001'}/></>;
}
function LegacyAccountFixture(){
    const {portfolio,orders,loading,refreshing,error,reload}=useAccountData({includeOrders:true});
    return <section aria-label="Legacy account evidence">
        <button onClick={()=>void reload()}>Reload legacy evidence</button>
        <p role="status">{loading?'Loading':refreshing?'Refreshing':'Idle'}</p>
        <p>{portfolio===null?'Balance unavailable':'Balance '+portfolio.balance}</p>
        <p>{orders.map(order=>order.id).join(' ')}</p>
        {error&&<p role="alert">{error}</p>}
    </section>;
}
function OrdersFixture(){return <MemoryRouter initialEntries={['/orders']}><Orders/></MemoryRouter>;}
function Fixture(){
    const [screen,setScreen]=useState('report'),[user,setUser]=useState({id:'synthetic-a'});
    const View={report:Reports,amo:AfterMarketOrders,basket:BasketOrders,alert:PriceAlerts,fund:FundExecutionManagement,sip:SipManagement,listed:ListedExecutionManagement,depth:DepthFixture,derivatives:DerivativeFixture,portfolio:PortfolioFixture,bond:BondReceiptHistory,legacy:LegacyAccountFixture,orders:OrdersFixture}[screen];
    return <AuthContext.Provider value={{user}}><nav aria-label="Fixture controls" style={{display:'flex',flexWrap:'wrap',gap:8}}>
        {['report','amo','basket','alert','fund','sip','listed','depth','derivatives','portfolio','bond','legacy','orders'].map(s=><button key={s} onClick={()=>{window.coreFixture.mode='ready';setScreen(s);}}>Fixture {s}</button>)}
        <button onClick={()=>{const next=user.id==='synthetic-a'?'synthetic-b':'synthetic-a';window.coreFixture.account=next;setUser({id:next});}}>Fixture switch account</button>
    </nav><main><ProtectedRoute><View key={screen}/></ProtectedRoute></main></AuthContext.Provider>;
}
createRoot(document.getElementById('root')).render(shellMode?<AuthProvider><App/></AuthProvider>:<Fixture/>);
