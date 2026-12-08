const units=v=>typeof v==='string'&&/^(0|[1-9]\d{0,12})\.\d{6}$/.test(v)&&v!=='0.000000';
const cash=v=>typeof v==='string'&&/^(0|[1-9]\d{0,24})\.\d{2}$/.test(v)&&v!=='0.00';
export function validFundPortfolio(data){
    if(!data||data.format!=='investsmart-fund-portfolio-v1'||data.completeAccountPortfolio!==false||
        data.schemeLimit!==20||!Array.isArray(data.positions)||data.positions.length>20)return false;
    if(data.status!=='VERIFIED_SAVED_HOLDINGS')return ['INCOMPLETE_EVIDENCE','SCHEME_LIMIT_EXCEEDED'].includes(data.status)&&data.positions.length===0;
    const schemes=new Set();
    return data.positions.every(p=>{
        if(!p||typeof p.scheme!=='string'||!/^[a-z0-9_.:-]{1,100}$/.test(p.scheme)||schemes.has(p.scheme)||
            !units(p.ownedUnits)||(p.acquisitionCash!==null&&!cash(p.acquisitionCash)))return false;
        schemes.add(p.scheme);return true;
    });
}
