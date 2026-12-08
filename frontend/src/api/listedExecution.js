import {validSipId,validSipDate} from './sipSchedule.js';
const exact=(v,p)=>typeof v==='string'&&p.test(v)&&!/[\r\n]/.test(v);
const money=v=>exact(v,/^(0|[1-9][0-9]{0,16})\.[0-9]{2}$/);
const cents=v=>BigInt(v.replace('.',''));
export const validListedRequestId=v=>exact(v,/^[a-z0-9-]{16,80}$/);
export function validListedIntent(v){
    return !!v&&validListedRequestId(v.requestId)&&['ETF','BOND'].includes(v.product)&&exact(v.instrumentKey,/^(NSE|BSE)_EQ\|IN[A-Z0-9]{10}$/)&&['BUY','SELL'].includes(v.side)&&exact(v.units,/^[1-9][0-9]{0,6}$/)&&BigInt(v.units)<=1000000n;
}
export function validListedExecution(v){
    if(!validListedIntent(v)||!validSipId(v.id)||!['PENDING','POSTED','CANCELLED'].includes(v.status)||!money(v.price)||!money(v.fees)||!money(v.cash)||cents(v.price)<=0n||cents(v.price)>1000000000n||cents(v.cash)<=0n||!validSipDate(v.tradeDate)||!validSipDate(v.settlementDate)||v.settlementDate<=v.tradeDate||(v.product==='ETF'?v.maturity!==null:!validSipDate(v.maturity)||v.maturity<=v.settlementDate))return false;
    const gross=cents(v.price)*BigInt(v.units);
    return cents(v.cash)===(v.side==='BUY'?gross+cents(v.fees):gross-cents(v.fees))&&(v.status==='POSTED'?money(v.gross)&&cents(v.gross)===gross:v.gross===null);
}
export function listedIdentityMatches(v,intent){
    return validListedExecution(v)&&validListedIntent(intent)&&['requestId','product','instrumentKey','side','units'].every(k=>v[k]===intent[k]);
}
export function listedOperationMatches(v,intent,operation){
    return listedIdentityMatches(v,intent)&&(operation==='stage'?['PENDING','POSTED','CANCELLED'].includes(v.status):operation==='apply'?v.status==='POSTED':operation==='cancel'&&v.status==='CANCELLED');
}

export function validListedHistoryFilter(v){
    return !!v&&['ETF','BOND'].includes(v.product)&&exact(v.isin,/^IN[A-Z0-9]{10}$/);
}
export function validListedHistoryPage(v,filter,after=null,limit=25){
    if(!validListedHistoryFilter(filter)||(after!==null&&!validListedRequestId(after))||!Number.isInteger(limit)||limit<1||limit>50||!v||!Array.isArray(v.rows)||v.rows.length>limit)return false;
    let previous=after;
    const ids=new Set();
    for(const row of v.rows){
        if(!validListedExecution(row)||row.product!==filter.product||row.instrumentKey.slice(7)!==filter.isin||(previous!==null&&row.requestId<=previous)||ids.has(row.id))return false;
        ids.add(row.id);previous=row.requestId;
    }
    return v.next===null||(v.rows.length===limit&&validListedRequestId(v.next)&&v.next===previous);
}

/** Reconstruct only the original allowlisted operation and exact intent; never accept saved prices as input. */
export function listedRetryRequest(uncertain){
    if(!uncertain||!['stage','apply','cancel'].includes(uncertain.operation)||!validListedIntent(uncertain.intent))return null;
    const {requestId,product,instrumentKey,side,units}=uncertain.intent;
    return {operation:uncertain.operation,intent:{requestId,product,instrumentKey,side,units}};
}
