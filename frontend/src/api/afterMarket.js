export const amoStatuses = Object.freeze({QUEUED:'Queued',FILLED:'Filled',CANCELLED:'Cancelled',EXPIRED:'Expired',REJECTED:'Rejected'});
export function amoTicket(stock,quantity,price,requestId){
    if(!stock||!Number.isSafeInteger(stock.id)||stock.id<1||! /^(NSE|BSE)_EQ\|[A-Z0-9]{1,100}$/.test(stock.instrumentKey)||! /^[1-9]\d{0,6}$/.test(quantity)||Number(quantity)>1000000||! /^\d{1,8}(?:\.\d{1,2})?$/.test(price)||Number(price)<=0||Number(price)>10000000||! /^[a-zA-Z0-9-]{16,80}$/.test(requestId))throw Error('Choose a listing, whole quantity and positive price with at most two decimal places.');
    return Object.freeze({requestId,stockId:stock.id,instrumentKey:stock.instrumentKey,quantity:Number(quantity),limitPrice:Number(price)});
}
const cash=value=>(typeof value==='string'||typeof value==='number')&&/^\d+(?:\.\d{1,2})?$/.test(String(value))&&Number(value)<=10000000000020;
const orderId=value=>typeof value==='string'&&/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value);
const requestId=value=>typeof value==='string'&&/^[a-z0-9-]{16,80}$/.test(value);
const statusAndReservation=value=>typeof value.status==='string'&&Object.hasOwn(amoStatuses,value.status)&&cash(value.reservedCash)&&(value.status==='QUEUED'?Number(value.reservedCash)>0:Number(value.reservedCash)===0);
const mutationView=value=>value!==null&&typeof value==='object'&&!Array.isArray(value)&&orderId(value.id)&&requestId(value.requestId)&&statusAndReservation(value);
// A malformed or ambiguous page cannot confirm an uncertain request or offer cancellation.
export function validAmoRows(rows){return Array.isArray(rows)&&rows.length<=25&&rows.every(row=>mutationView(row)&&Number.isSafeInteger(row.stockId)&&row.stockId>0&&typeof row.instrumentKey==='string'&&/^(NSE|BSE)_EQ\|[A-Z0-9._:-]{1,100}$/.test(row.instrumentKey)&&Number.isSafeInteger(row.quantity)&&row.quantity>0&&row.quantity<=1000000&&cash(row.limitPrice)&&Number(row.limitPrice)>0&&Number(row.limitPrice)<=10000000&&(row.status==='FILLED'?amoFill(row)!==null:row.fillPrice==null&&row.fillFee==null))&&new Set(rows.map(row=>row.id.toLowerCase())).size===rows.length&&new Set(rows.map(row=>row.requestId)).size===rows.length;}
// Mutations return the compact server View, not the economic Detail used for list recovery.
export function amoSubmitAcknowledged(value,attempt){return !!(attempt&&mutationView(value)&&value.requestId===attempt.requestId);}
export function amoCancelAcknowledged(value,row){return !!(row&&mutationView(value)&&value.id===row.id&&value.requestId===row.requestId&&value.status!=='QUEUED');}
export function amoMessage(status){return status===503?'Reviewed market data is unavailable. Keep this request and retry; refresh saved orders to check its state.':status===429?'Too many requests. Wait before retrying.':status===401||status===403||status===423?'Check your sign-in or unlock your session before retrying.':status===400||status===409?'The order could not be accepted. Check its details and refresh your orders.':'The outcome is uncertain. Refresh orders or retry this same request; do not create a duplicate.';}
export function amoDefinitiveFailure(status){return [400,409].includes(status);}

// Only an exact owned saved record resolves an uncertain submission. A missing page is not rejection.
export function resolveAmoAttempt(attempt,rows){
    if(!attempt||!validAmoRows(rows))return null;
    const found=rows.filter(row=>row.requestId===attempt.requestId);
    if(found.length!==1)return null;
    const row=found[0];
    return row.stockId===attempt.stockId&&row.instrumentKey===attempt.instrumentKey&&row.quantity===attempt.quantity&&Number(row.limitPrice)===attempt.limitPrice?row:null;
}

export function amoRecoveryPath(key){
    if(!requestId(key))throw Error('Enter the exact saved AMO request ID.');
    return '/orders/after-market/requests/'+encodeURIComponent(key);
}
export function recoveredAmo(row,key,attempt=null){
    return requestId(key)&&validAmoRows([row])&&row.requestId===key&&(!attempt||resolveAmoAttempt(attempt,[row])!==null);
}
export function amoFill(row){return row.status==='FILLED'&&cash(row.fillPrice)&&Number(row.fillPrice)>0&&Number(row.fillPrice)<=Number(row.limitPrice)&&cash(row.fillFee)?{price:row.fillPrice,fee:row.fillFee}:null;}
const waitLabels=Object.freeze({SCHEDULED_OPEN:'Waiting for the reviewed opening time.',ACCOUNT_UNAVAILABLE:'Account is unavailable for execution.',LISTING_UNAVAILABLE:'Listing evidence is unavailable.',REVIEWED_SESSION:'Waiting for a reviewed session.',LIVE_SESSION:'Waiting for an open market.',FRESH_QUOTE:'Waiting for a fresh quote.',CURRENT_RULES:'Current contract rules are unavailable.',FROZEN_RULES:'Saved contract evidence is unavailable.',CONTRACT_CHANGED:'Contract rules changed; execution is on hold.',LIMIT_PRICE:'Current price is above your limit.',QUOTE_TICK:'Quote does not match the price step.',SETTLEMENT_CALENDAR:'Waiting for reviewed settlement dates.',HOLDING_LIMIT:'Position limit prevents execution.'});
export function amoWaiting(row){const reason=row.waitingReason;return row.status==='QUEUED'?(typeof reason==='string'&&Object.hasOwn(waitLabels,reason)?waitLabels[reason]:'Waiting for verified execution conditions.'):'';}

// A compact mutation response is not economic evidence. Require the exact saved detail before confirming it.
export function amoConfirmedMutation(detail,compact,intent,prior=null){
    if(!mutationView(compact)||!recoveredAmo(detail,compact.requestId,intent)||detail.id!==compact.id)return false;
    if(prior&&(!validAmoRows([prior])||prior.id!==detail.id||prior.requestId!==detail.requestId||prior.stockId!==detail.stockId||prior.instrumentKey!==detail.instrumentKey||prior.quantity!==detail.quantity||Number(prior.limitPrice)!==Number(detail.limitPrice)||detail.status==='QUEUED'))return false;
    if(compact.status==='QUEUED')return detail.status!=='QUEUED'||Number(compact.reservedCash)===Number(detail.reservedCash);
    return compact.status===detail.status;
}
