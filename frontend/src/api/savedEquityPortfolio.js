const units=v=>Number.isSafeInteger(v)&&v>=0&&v<=10000000000;
export function validSavedEquityPortfolio(data){
    if(!data||data.instrumentLimit!==20||!Array.isArray(data.positions)||data.positions.length>20)return false;
    if(data.status!=='RECONCILED_SAVED_UNITS')return ['UNINITIALIZED','INSTRUMENT_LIMIT_EXCEEDED','INCOMPLETE_EVIDENCE'].includes(data.status)&&data.positions.length===0;
    const keys=new Set();
    return data.positions.every(p=>{
        if(!p||typeof p.instrumentKey!=='string'||!/^(NSE|BSE)_EQ\|[A-Z0-9]{1,100}$/.test(p.instrumentKey)||keys.has(p.instrumentKey)||
            ![p.ownedUnits,p.settledUnits,p.pendingDeliveryUnits,p.pendingSaleUnits,p.conditionalSaleUnits,p.protectedShareUnits,p.unreservedUnits,p.unreservedSettledUnits].every(units)||
            p.ownedUnits===0||p.ownedUnits!==p.settledUnits+p.pendingDeliveryUnits||p.protectedShareUnits>p.settledUnits||(p.acquisitionCash!==null&&(typeof p.acquisitionCash!=='string'||!/^(0|[1-9][0-9]{0,24})\.[0-9]{2}$/.test(p.acquisitionCash)||p.acquisitionCash==='0.00')))return false;
        const reserved=p.pendingSaleUnits+p.conditionalSaleUnits+p.protectedShareUnits;
        if(reserved>p.ownedUnits||p.unreservedUnits!==p.ownedUnits-reserved||
            p.unreservedSettledUnits!==Math.max(0,p.settledUnits-reserved))return false;
        keys.add(p.instrumentKey);return true;
    });
}
