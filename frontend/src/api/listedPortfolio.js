const count=(v,max)=>Number.isSafeInteger(v)&&v>=0&&v<=max;
const cash=v=>typeof v==='string'&&/^(0|[1-9]\d{0,24})\.\d{2}$/.test(v);
const positive=v=>v!=='0.00';
export function validListedPortfolio(data){
    if(!data||data.format!=='investsmart-listed-portfolio-v1'||data.completeAccountPortfolio!==false||
        data.instrumentLimit!==20||!Array.isArray(data.positions)||data.positions.length>20)return false;
    if(data.status!=='VERIFIED_SAVED_HOLDINGS')return ['INCOMPLETE_EVIDENCE','INSTRUMENT_LIMIT_EXCEEDED'].includes(data.status)&&data.positions.length===0;
    const ids=new Set();
    return data.positions.every(p=>{
        if(!p||!['ETF','BOND'].includes(p.product)||typeof p.isin!=='string'||!/^IN[A-Z0-9]{10}$/.test(p.isin)||ids.has(p.isin)||
            !count(p.ownedUnits,10000000000)||!count(p.reservedUnits,p.ownedUnits)||!count(p.availableUnits,p.ownedUnits)||
            p.availableUnits!==p.ownedUnits-p.reservedUnits||!count(p.pendingPurchaseUnits,1000000000)||
            !cash(p.pendingPurchaseCash)||(p.pendingPurchaseUnits===0)!==(p.pendingPurchaseCash==='0.00')||
            (p.acquisitionCash!==null&&!cash(p.acquisitionCash))||
            (p.ownedUnits===0?p.acquisitionCash!=='0.00':p.acquisitionCash!==null&&!positive(p.acquisitionCash))||
            (p.ownedUnits===0&&p.pendingPurchaseUnits===0))return false;
        ids.add(p.isin);return true;
    });
}
