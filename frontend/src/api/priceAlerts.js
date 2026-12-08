const key=v=>typeof v==='string'&&/^(NSE|BSE)_EQ\|[A-Z0-9]{1,100}$/.test(v);
const id=v=>typeof v==='string'&&/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(v);
const requestId=v=>typeof v==='string'&&/^[a-z0-9-]{16,80}$/.test(v);
const money=v=>typeof v==='string'&&/^(0|[1-9]\d{0,7})\.\d{2}$/.test(v)&&Number(v)>0&&Number(v)<=10000000;
const timestamp=v=>typeof v==='string'&&/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,9})?Z$/.test(v)&&Number.isFinite(Date.parse(v))&&new Date(Date.parse(v)).toISOString().slice(0,19)===v.slice(0,19);
const condition=v=>['AT_OR_ABOVE','AT_OR_BELOW'].includes(v);
const state=v=>['ACTIVE','TRIGGERED','CANCELLED','EXPIRED'].includes(v);
const object=v=>v!==null&&typeof v==='object'&&!Array.isArray(v);
export const alertConditionLabel=v=>v==='AT_OR_ABOVE'?'At or above':'At or below';
export function priceAlertRequest(stock,rule,threshold,hours,request,now=Date.now()){
    if(!stock||!Number.isSafeInteger(stock.id)||stock.id<1||!key(stock.instrumentKey)||!condition(rule)||!requestId(request)||!['1','24','168','720'].includes(hours)||typeof threshold!=='string'||!/^\d{1,8}(?:\.\d{1,2})?$/.test(threshold)||Number(threshold)<=0||Number(threshold)>10000000||!Number.isFinite(now))throw Error('Choose a saved listing, condition, positive price to two decimals and expiry.');
    const expiresAt=new Date(Math.floor(now/1000)*1000+Number(hours)*3600000).toISOString().replace('.000Z','Z');
    return Object.freeze({requestId:request,stockId:stock.id,condition:rule,threshold:Number(threshold),expiresAt});
}
// Compare UTC timestamps at their supplied precision, not only Date.parse's milliseconds.
const preciseTime=v=>{const [whole,fraction='']=v.slice(0,-1).split('.');return whole+'.'+fraction.padEnd(9,'0');};
const cmpTime=(a,b)=>preciseTime(a).localeCompare(preciseTime(b));
const validRevision=v=>v.state==='ACTIVE'?(v.revision===0)===(v.lastAccepted===null):
    v.state==='TRIGGERED'?v.revision>0&&v.lastAccepted!==null:
    v.revision>0&&(v.revision===1)===(v.lastAccepted===null);
export function validAlert(v){return object(v)&&id(v.id)&&requestId(v.requestId)&&Number.isSafeInteger(v.stockId)&&v.stockId>0&&key(v.instrumentKey)&&condition(v.condition)&&money(v.threshold)&&timestamp(v.createdAt)&&timestamp(v.expiresAt)&&cmpTime(v.createdAt,v.expiresAt)<0&&state(v.state)&&Number.isSafeInteger(v.revision)&&v.revision>=0&&(v.lastAccepted===null||timestamp(v.lastAccepted)&&cmpTime(v.lastAccepted,v.createdAt)>=0&&cmpTime(v.lastAccepted,v.expiresAt)<0)&&validRevision(v);}
export function validAlertRows(rows){return Array.isArray(rows)&&rows.length<=25&&rows.every(validAlert)&&new Set(rows.map(v=>v.id.toLowerCase())).size===rows.length&&new Set(rows.map(v=>v.requestId)).size===rows.length;}
export function validNotices(rows){return Array.isArray(rows)&&rows.length<=25&&rows.every(v=>object(v)&&id(v.alertId)&&key(v.instrumentKey)&&condition(v.condition)&&money(v.threshold)&&money(v.price)&&timestamp(v.observedAt)&&timestamp(v.triggeredAt)&&cmpTime(v.observedAt,v.triggeredAt)<=0&&(v.condition==='AT_OR_ABOVE'?Number(v.price)>=Number(v.threshold):Number(v.price)<=Number(v.threshold)))&&new Set(rows.map(v=>v.alertId.toLowerCase())).size===rows.length;}
export function alertAcknowledged(v,attempt){return validAlert(v)&&!!attempt&&v.requestId===attempt.requestId&&v.stockId===attempt.stockId&&v.condition===attempt.condition&&Number(v.threshold)===attempt.threshold&&v.expiresAt===attempt.expiresAt;}
export function cancelAcknowledged(v,row){return validAlert(v)&&!!row&&validAlert(row)&&v.id===row.id&&v.requestId===row.requestId&&v.stockId===row.stockId&&v.instrumentKey===row.instrumentKey&&v.condition===row.condition&&v.threshold===row.threshold&&cmpTime(v.createdAt,row.createdAt)===0&&cmpTime(v.expiresAt,row.expiresAt)===0&&v.state!=='ACTIVE'&&v.revision>=row.revision&&(row.state!=='ACTIVE'?v.state===row.state&&v.revision===row.revision&&v.lastAccepted===row.lastAccepted:v.revision>row.revision&&(row.lastAccepted===null||v.lastAccepted!==null&&cmpTime(v.lastAccepted,row.lastAccepted)>=0));}
export function alertError(status){return status===429?'Too many requests. Wait before trying again.':status===503?'Price alerts are unavailable. No quote or delivery is guaranteed.':status===401||status===403||status===423?'Check your sign-in or unlock your session.':status===400||status===409?'Check the alert details and saved state.':'The outcome could not be confirmed. Refresh or retry the same request.';}

export function validAlertRequestId(v){return requestId(v)&&!/[\r\n]/.test(v);}
export function alertRecoveryMatches(v,request,attempt=null){return validAlertRequestId(request)&&validAlert(v)&&v.requestId===request&&(attempt===null||alertAcknowledged(v,attempt));}
