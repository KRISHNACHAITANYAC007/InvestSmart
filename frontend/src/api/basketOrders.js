const id=v=>typeof v==='string'&&/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/.test(v);
const requestKey=v=>typeof v==='string'&&/^[a-z0-9-]{16,80}$/.test(v);
const key=v=>typeof v==='string'&&/^(NSE|BSE)_EQ\|[A-Z0-9]{1,100}$/.test(v);
const money=v=>typeof v==='string'&&/^(0|[1-9]\d{0,16})\.\d{2}$/.test(v);
const cents=v=>BigInt(v.replace('.',''));
const quantity=v=>Number.isSafeInteger(v)&&v>=1&&v<=1000000;
const stockId=v=>Number.isSafeInteger(v)&&v>0;
export const basketLabels=Object.freeze({RESERVED:'Reserved',PART_FILLED:'Part filled',FILLED:'Filled',PARTIAL_SUCCESS:'Partial success',CANCELLED:'Cancelled',EXPIRED:'Expired',REJECTED:'Rejected',CLOSED_NO_FILL:'Closed without fill'});
export function basketRequest(drafts,stocks,requestId){
    if(!requestKey(requestId)||!Array.isArray(drafts)||drafts.length<1||drafts.length>10)throw Error('Choose 1–10 distinct listings.');
    const legs=drafts.map(d=>{
        const stock=stocks.find(s=>String(s.id)===d.stock);
        if(!stockId(stock?.id)||!key(stock.instrumentKey)||! /^[1-9]\d{0,6}$/.test(d.quantity)||!quantity(Number(d.quantity))||! /^\d{1,8}(?:\.\d{1,2})?$/.test(d.price)||Number(d.price)<=0||Number(d.price)>10000000)throw Error('Each leg needs a listing, whole quantity and a positive limit with at most two decimals.');
        return Object.freeze({stockId:stock.id,instrumentKey:stock.instrumentKey,quantity:Number(d.quantity),limitPrice:Number(d.price)});
    });
    if(new Set(legs.map(l=>l.stockId)).size!==legs.length||new Set(legs.map(l=>l.instrumentKey)).size!==legs.length)throw Error('Choose different listings for each leg.');
    return Object.freeze({requestId,legs:Object.freeze(legs)});
}
function fillEvidence(l){
    if(l.status!=='FILLED')return l.fillPrice===null&&l.fillFee===null&&l.fillValue===null;
    return money(l.fillPrice)&&money(l.fillFee)&&money(l.fillValue)&&cents(l.fillPrice)>0n&&cents(l.fillPrice)<=cents(l.limitPrice)&&cents(l.fillValue)===cents(l.fillPrice)*BigInt(l.quantity);
}
function state(legs){
    const filled=legs.filter(l=>l.status==='FILLED').length,reserved=legs.filter(l=>l.status==='RESERVED').length;
    if(filled===legs.length)return 'FILLED';
    if(reserved)return filled?'PART_FILLED':'RESERVED';
    if(filled)return 'PARTIAL_SUCCESS';
    return legs.every(l=>l.status===legs[0].status)?legs[0].status:'CLOSED_NO_FILL';
}
export function validBasket(v){
    if(!v||!id(v.id)||!requestKey(v.requestId)||!Array.isArray(v.legs)||v.legs.length<1||v.legs.length>10)return false;
    const legs=v.legs;
    return legs.every((l,i)=>l&&id(l.id)&&l.ordinal===i&&stockId(l.stockId)&&key(l.instrumentKey)&&quantity(l.quantity)&&money(l.limitPrice)&&cents(l.limitPrice)>0n&&cents(l.limitPrice)<=1000000000n&&money(l.reservedCash)&&['RESERVED','FILLED','CANCELLED','EXPIRED','REJECTED'].includes(l.status)&&(l.status==='RESERVED'?cents(l.reservedCash)>0n:cents(l.reservedCash)===0n)&&fillEvidence(l))&&
        new Set(legs.map(l=>l.id)).size===legs.length&&new Set(legs.map(l=>l.stockId)).size===legs.length&&new Set(legs.map(l=>l.instrumentKey)).size===legs.length&&state(legs)===v.status;
}
export function validBasketPage(rows){return Array.isArray(rows)&&rows.length<=25&&rows.every(validBasket)&&new Set(rows.map(r=>r.id)).size===rows.length&&new Set(rows.map(r=>r.requestId)).size===rows.length;}
export function basketAcknowledged(row,request){return !!(request&&validBasket(row)&&row.requestId===request.requestId&&row.legs.length===request.legs.length&&row.legs.every((l,i)=>{const expected=request.legs[i];return l.stockId===expected.stockId&&l.instrumentKey===expected.instrumentKey&&l.quantity===expected.quantity&&l.limitPrice===expected.limitPrice.toFixed(2);}));}
export function basketRecoveryPath(requestId){
    if(!requestKey(requestId))throw Error('Enter the exact saved basket request ID.');
    return '/orders/baskets/requests/'+encodeURIComponent(requestId);
}
export function recoveredBasket(row,requestId,attempt=null){
    return requestKey(requestId)&&validBasket(row)&&row.requestId===requestId&&(!attempt||basketAcknowledged(row,attempt));
}
export function basketCancelled(row,prior){return validBasket(row)&&validBasket(prior)&&row.id===prior.id&&row.requestId===prior.requestId&&row.legs.length===prior.legs.length&&row.legs.every((l,i)=>{const p=prior.legs[i];return l.id===p.id&&l.stockId===p.stockId&&l.instrumentKey===p.instrumentKey&&l.quantity===p.quantity&&l.limitPrice===p.limitPrice&&l.status!=='RESERVED'&&(p.status==='RESERVED'||(p.status===l.status&&p.fillPrice===l.fillPrice&&p.fillFee===l.fillFee&&p.fillValue===l.fillValue));});}
export function basketMessage(status){return status===503?'Reviewed basket execution or saved evidence is unavailable. Keep the same request and refresh saved baskets.':status===429?'Too many requests. Wait before retrying.':status===401||status===403||status===423?'Check your sign-in or session before retrying.':status===400||status===409?'Request not accepted. Check the basket details.':'Outcome uncertain. Refresh or retry the same request; do not submit a duplicate.';}
