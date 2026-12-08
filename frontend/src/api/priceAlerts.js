const key=v=>typeof v==='string'&&/^(NSE|BSE)_EQ\|[A-Z0-9]{1,100}$/.test(v);
const id=v=>typeof v==='string'&&/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(v);
const requestId=v=>typeof v==='string'&&/^[a-z0-9-]{16,80}$/.test(v);
const money=v=>typeof v==='string'&&/^(0|[1-9]\d{0,7})\.\d{2}$/.test(v)&&Number(v)>0&&Number(v)<=10000000;
const timestamp=v=>typeof v==='string'&&/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,9})?Z$/.test(v)&&Number.isFinite(Date.parse(v));
const condition=v=>['AT_OR_ABOVE','AT_OR_BELOW'].includes(v);
const state=v=>['ACTIVE','TRIGGERED','CANCELLED','EXPIRED'].includes(v);
const object=v=>v!==null&&typeof v==='object'&&!Array.isArray(v);
export const alertConditionLabel=v=>v==='AT_OR_ABOVE'?'At or above':'At or below';
export function priceAlertRequest(stock,rule,threshold,hours,request,now=Date.now()){
    if(!stock||!Number.isSafeInteger(stock.id)||stock.id<1||!key(stock.instrumentKey)||!condition(rule)||!requestId(request)||!['1','24','168','720'].includes(hours)||typeof threshold!=='string'||!/^\d{1,8}(?:\.\d{1,2})?$/.test(threshold)||Number(threshold)<=0||Number(threshold)>10000000||!Number.isFinite(now))throw Error('Choose a saved listing, condition, positive price to two decimals and expiry.');
    const expiresAt=new Date(Math.floor(now/1000)*1000+Number(hours)*3600000).toISOString().replace('.000Z','Z');
    return Object.freeze({requestId:request,stockId:stock.id,condition:rule,threshold:Number(threshold),expiresAt});
}
export function validAlert(v){return object(v)&&id(v.id)&&requestId(v.requestId)&&Number.isSafeInteger(v.stockId)&&v.stockId>0&&key(v.instrumentKey)&&condition(v.condition)&&money(v.threshold)&&timestamp(v.createdAt)&&timestamp(v.expiresAt)&&Date.parse(v.createdAt)<Date.parse(v.expiresAt)&&state(v.state)&&Number.isSafeInteger(v.revision)&&v.revision>=0&&(v.lastAccepted===null||timestamp(v.lastAccepted)&&Date.parse(v.lastAccepted)>=Date.parse(v.createdAt)&&Date.parse(v.lastAccepted)<Date.parse(v.expiresAt))&&(v.state!=='TRIGGERED'||v.lastAccepted!==null&&v.revision>0);}
export function validAlertRows(rows){return Array.isArray(rows)&&rows.length<=25&&rows.every(validAlert)&&new Set(rows.map(v=>v.id.toLowerCase())).size===rows.length&&new Set(rows.map(v=>v.requestId)).size===rows.length;}
export function validNotices(rows){return Array.isArray(rows)&&rows.length<=25&&rows.every(v=>object(v)&&id(v.alertId)&&key(v.instrumentKey)&&condition(v.condition)&&money(v.threshold)&&money(v.price)&&timestamp(v.observedAt)&&timestamp(v.triggeredAt)&&Date.parse(v.observedAt)<=Date.parse(v.triggeredAt)&&(v.condition==='AT_OR_ABOVE'?Number(v.price)>=Number(v.threshold):Number(v.price)<=Number(v.threshold)))&&new Set(rows.map(v=>v.alertId.toLowerCase())).size===rows.length;}
export function alertAcknowledged(v,attempt){return validAlert(v)&&!!attempt&&v.requestId===attempt.requestId&&v.stockId===attempt.stockId&&v.condition===attempt.condition&&Number(v.threshold)===attempt.threshold&&v.expiresAt===attempt.expiresAt;}
export function cancelAcknowledged(v,row){return validAlert(v)&&!!row&&v.id===row.id&&v.requestId===row.requestId&&v.state!=='ACTIVE';}
export function alertError(status){return status===429?'Too many requests. Wait before trying again.':status===503?'Price alerts are unavailable. No quote or delivery is guaranteed.':status===401||status===403||status===423?'Check your sign-in or unlock your session.':status===400||status===409?'Check the alert details and saved state.':'The outcome could not be confirmed. Refresh or retry the same request.';}

export function validAlertRequestId(v){return requestId(v)&&!/[\r\n]/.test(v);}
export function alertRecoveryMatches(v,request,attempt=null){return validAlertRequestId(request)&&validAlert(v)&&v.requestId===request&&(attempt===null||alertAcknowledged(v,attempt));}
