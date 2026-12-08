import {validSipId,validSipDate} from './sipSchedule.js';
const exact=(v,p)=>typeof v==='string'&&p.test(v)&&!/[\r\n]/.test(v);
export const validBondIsin=v=>exact(v,/^IN[A-Z0-9]{10}$/);
export const validCouponEventId=v=>exact(v,/^[A-Za-z0-9_.:-]{1,120}$/);
const instant=v=>exact(v,/^\d{4}-\d{2}-\d{2}T(?:[01]\d|2[0-3]):[0-5]\d:[0-5]\d(?:\.\d{1,6})?Z$/)&&validSipDate(v.slice(0,10));
const key=v=>v.slice(0,19)+(v.slice(19,-1).replace('.','')).padEnd(6,'0');
const notBefore=(a,b)=>instant(a)&&instant(b)&&key(a)>=key(b);
const day=v=>new Date(Date.parse(v)+19800000).toISOString().slice(0,10);
function common(v,isin){
    if(!v||!validBondIsin(isin)||v.isin!==isin||!validSipId(v.id)||!validCouponEventId(v.eventId)||
        !validSipDate(v.maturity)||!Number.isSafeInteger(v.units)||v.units<1||v.units>10000000000||
        !exact(v.rate,/^(0|[1-9]\d{0,12})\.\d{6}$/)||!exact(v.amount,/^(0|[1-9]\d{0,16})\.\d{2}$/))return false;
    const rate=BigInt(v.rate.replace('.','')),amount=BigInt(v.amount.replace('.',''));
    return rate>0n&&amount>0n&&rate*BigInt(v.units)===amount*10000n;
}
export function validCouponHistory(rows,isin){
    if(!validBondIsin(isin)||!Array.isArray(rows)||rows.length>20)return false;
    const ids=new Set(),events=new Set();let previous=null;
    for(const row of rows){
        if(!common(row,isin)||ids.has(row.id)||events.has(row.eventId)||!instant(row.recordCutoff)||!validSipDate(row.paymentDate)||
            row.paymentDate<day(row.recordCutoff)||row.paymentDate>row.maturity)return false;
        if(previous!==null&&(!notBefore(row.recordCutoff,previous.recordCutoff)||(key(row.recordCutoff)===key(previous.recordCutoff)&&row.id<=previous.id)))return false;
        if(row.status==='ENTITLED'){if(row.paidAt!==null||row.postedAt!==null)return false;}
        else if(row.status!=='PAID'||!notBefore(row.paidAt,row.recordCutoff)||!notBefore(row.postedAt,row.paidAt)||day(row.paidAt)<row.paymentDate)return false;
        ids.add(row.id);events.add(row.eventId);previous=row;
    }
    return true;
}
export function validCouponReceipt(row,isin,eventId){
    return validCouponEventId(eventId)&&row?.eventId===eventId&&validCouponHistory([row],isin);
}
export function validRedemptionReceipt(v,isin){
    return common(v,isin)&&Number.isInteger(v.couponCount)&&v.couponCount>=0&&v.couponCount<=100&&
        instant(v.paidAt)&&notBefore(v.postedAt,v.paidAt)&&day(v.paidAt)>=v.maturity;
}
