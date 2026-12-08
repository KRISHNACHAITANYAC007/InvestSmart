import {validSavedOption} from './savedDerivativeContract.js';
import {validOpeningKey} from './futuresOpeningContract.js';
export const optionOpeningPath='/portfolio/saved-derivatives/options/openings';
export const validOptionKind=v=>['COVERED_CALL','SECURED_PUT'].includes(v);
const date=v=>typeof v==='string'&&/^[0-9]{4}-[0-9]{2}-[0-9]{2}$/.test(v)&&Number.isFinite(Date.parse(v+'T00:00:00Z'))&&new Date(v+'T00:00:00Z').toISOString().slice(0,10)===v;
export function validOptionOpeningIntent(r){
    return !!r&&Object.keys(r).length===4&&validOpeningKey(r.requestId)&&validOptionKind(r.kind)&&
        typeof r.contractKey==='string'&&/^(NSE|BSE)_FO[|][0-9]{1,30}$/.test(r.contractKey)&&
        typeof r.units==='string'&&/^[1-9][0-9]{0,6}$/.test(r.units)&&Number(r.units)<=1000000;
}
export function validOptionOpening(v,key,kind,intent=null){
    if(!v||!validOpeningKey(key)||v.requestId!==key||!validOptionKind(kind)||!date(v.openedDate)||!validSavedOption(v.position))return false;
    const p=v.position;
    if(p.kind!==kind||v.openedDate>=p.expiry||p.grossPremium==='0.00'||(p.terminalDate!==null&&p.terminalDate<v.openedDate))return false;
    return !intent||(validOptionOpeningIntent(intent)&&intent.requestId===key&&p.contractKey===intent.contractKey&&p.kind===intent.kind&&String(p.units)===intent.units);
}
