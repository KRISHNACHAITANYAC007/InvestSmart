const money=v=>typeof v==='string'&&/^(0|[1-9]\d{0,24})\.\d{2}$/.test(v);
const date=v=>typeof v==='string'&&/^\d{4}-\d{2}-\d{2}$/.test(v)&&
    Number.isFinite(Date.parse(v+'T00:00:00Z'))&&new Date(v+'T00:00:00Z').toISOString().slice(0,10)===v;
export function validSavedSecuredOptionPortfolio(data){
    if(!data||data.positionLimit!==10||!Array.isArray(data.positions)||data.positions.length>10)return false;
    if(data.status!=='VERIFIED_SAVED_POSITIONS')return ['POSITION_LIMIT_EXCEEDED','INCOMPLETE_EVIDENCE'].includes(data.status)&&data.positions.length===0;
    return data.positions.every(p=>!!p&&['COVERED_CALL','SECURED_PUT'].includes(p.kind)&&
        typeof p.contractKey==='string'&&/^(NSE|BSE)_FO\|[0-9]{1,30}$/.test(p.contractKey)&&
        typeof p.deliverableKey==='string'&&/^(NSE|BSE)_EQ\|[A-Z0-9]{1,100}$/.test(p.deliverableKey)&&
        p.contractKey.slice(0,3)===p.deliverableKey.slice(0,3)&&
        Number.isSafeInteger(p.units)&&p.units>=1&&p.units<=1000000&&date(p.expiry)&&
        p.outstandingShareCollateral===(p.kind==='COVERED_CALL'?p.units:0)&&
        money(p.strike)&&p.strike!=='0.00'&&money(p.outstandingCashCollateral)&&
        (p.kind==='COVERED_CALL'||BigInt(p.outstandingCashCollateral.replace('.',''))>=BigInt(p.strike.replace('.',''))*BigInt(p.units))&&money(p.grossPremium)&&money(p.openingFee));
}
