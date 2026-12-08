import {validSipId,validSipScheme,validSipDate} from './sipSchedule.js';

const purchase=/^(0|[1-9][0-9]{0,16})([.][0-9]{1,2})?$/;
const redemption=/^(0|[1-9][0-9]{0,12})([.][0-9]{1,6})?$/;
const cash=/^(0|[1-9][0-9]{0,16})[.][0-9]{2}$/;
const units=/^(0|[1-9][0-9]{0,12})[.][0-9]{6}$/;
const matches=(v,re)=>typeof v==='string'&&re.test(v)&&!/[\r\n]/.test(v);
const scaled=(v,scale)=>{const [whole,fraction='']=v.split('.');return BigInt(whole)*10n**BigInt(scale)+BigInt(fraction.padEnd(scale,'0'));};
export function validDirectFundKey(v){return matches(v,/^[a-z0-9-]{16,80}$/)&&!v.startsWith('sip-');}
export function validDirectFundAmount(v,action){
    return (action==='PURCHASE'||action==='REDEMPTION')&&matches(v,action==='PURCHASE'?purchase:redemption)&&scaled(v,action==='PURCHASE'?2:6)>0n;
}
export function validDirectFundRequest(v){
    return !!v&&validDirectFundKey(v.requestId)&&validSipScheme(v.scheme)&&validDirectFundAmount(v.amount,v.action);
}
function validSavedFundKey(v){
    if(validDirectFundKey(v?.requestId))return true;
    const key=v?.requestId;
    return typeof key==='string'&&key.length===51&&key.startsWith('sip-')&&validSipId(key.slice(4,40))&&key[40]==='-'&&
        validSipDate(key.slice(41))&&v.action==='PURCHASE'&&validSipDate(v.navDate)&&key.slice(41)<=v.navDate;
}
export function validSavedFundExecution(v){
    if(!v||!validSipId(v.id)||!validSavedFundKey(v)||!validSipScheme(v.scheme)||
        !['PURCHASE','REDEMPTION'].includes(v.action)||!matches(v.requested,v.action==='PURCHASE'?cash:units)||
        !matches(v.units,units)||!['gross','fees','cash','unusedBudget'].every(k=>matches(v[k],cash))||
        !validSipDate(v.navDate)||!validSipDate(v.settlementDate)||v.navDate>v.settlementDate)return false;
    const gross=scaled(v.gross,2),fees=scaled(v.fees,2),paid=scaled(v.cash,2),unused=scaled(v.unusedBudget,2),quantity=scaled(v.units,6);
    if(gross<=0n||paid<=0n||quantity<=0n)return false;
    return v.action==='PURCHASE'?gross+fees===paid&&paid+unused===scaled(v.requested,2):
        gross-fees===paid&&unused===0n&&quantity===scaled(v.requested,6);
}
export function validDirectFundExecution(v){return validSavedFundExecution(v)&&validDirectFundKey(v.requestId);}
export const fundHistoryPageSize=25;
export function validFundHistoryPage(page,scheme){
    if(!validSipScheme(scheme)||!page||!Array.isArray(page.executions)||typeof page.hasMore!=='boolean'||
        page.executions.length>fundHistoryPageSize||(page.hasMore&&page.executions.length!==fundHistoryPageSize))return false;
    const ids=new Set(),requests=new Set();
    return page.executions.every(row=>{
        if(!validSavedFundExecution(row)||row.scheme!==scheme||ids.has(row.id)||requests.has(row.requestId))return false;
        ids.add(row.id);requests.add(row.requestId);return true;
    });
}
export function directFundMatches(result,request){
    if(!validDirectFundExecution(result)||!validDirectFundRequest(request)||result.requestId!==request.requestId||
        result.scheme!==request.scheme||result.action!==request.action)return false;
    const scale=request.action==='PURCHASE'?2:6;
    return scaled(result.requested,scale)===scaled(request.amount,scale);
}
