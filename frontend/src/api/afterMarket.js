export const amoStatuses = Object.freeze({QUEUED:'Queued',FILLED:'Filled',CANCELLED:'Cancelled',EXPIRED:'Expired',REJECTED:'Rejected'});
export function amoTicket(stock,quantity,price,requestId){
    if(!stock||!Number.isSafeInteger(stock.id)||stock.id<1||! /^(NSE|BSE)_EQ\|[A-Z0-9]{1,100}$/.test(stock.instrumentKey)||! /^[1-9]\d{0,6}$/.test(quantity)||Number(quantity)>1000000||! /^\d{1,8}(?:\.\d{1,2})?$/.test(price)||Number(price)<=0||Number(price)>10000000||! /^[a-zA-Z0-9-]{16,80}$/.test(requestId))throw Error('Choose a listing, whole quantity and positive price with at most two decimal places.');
    return Object.freeze({requestId,stockId:stock.id,instrumentKey:stock.instrumentKey,quantity:Number(quantity),limitPrice:Number(price)});
}
const cash=value=>(typeof value==='string'||typeof value==='number')&&/^\d+(?:\.\d{1,2})?$/.test(String(value))&&Number(value)<=10000000000020;
export function validAmoRows(rows){return Array.isArray(rows)&&rows.length<=25&&rows.every(row=>row&&/^[0-9a-f-]{36}$/i.test(row.id)&&typeof row.requestId==='string'&&row.requestId.length<=80&&Object.hasOwn(amoStatuses,row.status)&&typeof row.instrumentKey==='string'&&/^(NSE|BSE)_EQ\|[A-Z0-9._:-]{1,100}$/.test(row.instrumentKey)&&Number.isSafeInteger(row.quantity)&&row.quantity>0&&cash(row.limitPrice)&&cash(row.reservedCash));}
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
