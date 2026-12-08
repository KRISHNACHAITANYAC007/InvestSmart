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
