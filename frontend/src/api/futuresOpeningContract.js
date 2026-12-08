import {validSavedFutureDetail} from './savedDerivativeContract.js';

export const futuresOpeningPath='/portfolio/saved-derivatives/futures/openings';
export const validOpeningKey=v=>typeof v==='string'&&/^[a-z0-9-]{16,80}$/.test(v);
const money=v=>typeof v==='string'&&/^(0|[1-9][0-9]{0,16})[.][0-9]{2}$/.test(v);
const cents=v=>BigInt(v.replace('.',''));
const date=v=>typeof v==='string'&&/^[0-9]{4}-[0-9]{2}-[0-9]{2}$/.test(v)&&Number.isFinite(Date.parse(v+'T00:00:00Z'))&&new Date(v+'T00:00:00Z').toISOString().slice(0,10)===v;
export function validFuturesOpeningIntent(r){
    return !!r&&Object.keys(r).length===4&&validOpeningKey(r.requestId)&&typeof r.contractKey==='string'&&/^(NSE|BSE)_FO[|][0-9]{1,30}$/.test(r.contractKey)&&
        ['LONG','SHORT'].includes(r.side)&&typeof r.units==='string'&&/^[1-9][0-9]{0,6}$/.test(r.units)&&Number(r.units)<=1000000;
}
export function validFuturesOpening(v,key,intent=null){
    if(!v||!validOpeningKey(key)||v.requestId!==key||!money(v.entryPrice)||!money(v.initialMargin)||!money(v.openingFee)||
        cents(v.entryPrice)<=0n||cents(v.initialMargin)<=0n||!date(v.openedDate)||!validSavedFutureDetail(v.detail,v.detail?.position?.id))return false;
    const p=v.detail.position;
    if(intent&&(!validFuturesOpeningIntent(intent)||intent.requestId!==key||p.contractKey!==intent.contractKey||p.side!==intent.side||String(p.units)!==intent.units))return false;
    if(v.openedDate>=p.expiry)return false;
    let previous=cents(v.entryPrice),fees=cents(v.openingFee);
    for(const mark of [...v.detail.marks,...(v.detail.closure?[v.detail.closure]:[])]){
        const price=cents(mark.price),variation=(price-previous)*BigInt(p.units)*(p.side==='LONG'?1n:-1n);
        if(mark.date<v.openedDate||variation!==cents(mark.variation))return false;
        previous=price;fees+=cents(mark.fee);
    }
    return fees===cents(p.recordedFees)&&
        (v.detail.marks.length>0||v.detail.closure!==null||p.reservedMargin===v.initialMargin);
}
