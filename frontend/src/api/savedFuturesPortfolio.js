const money=v=>typeof v==='string'&&/^(0|[1-9]\d{0,24})\.\d{2}$/.test(v);
const signed=v=>money(v)||(typeof v==='string'&&v.startsWith('-')&&money(v.slice(1))&&v!=='-0.00');
const date=v=>typeof v==='string'&&/^\d{4}-\d{2}-\d{2}$/.test(v)&&
    Number.isFinite(Date.parse(v+'T00:00:00Z'))&&new Date(v+'T00:00:00Z').toISOString().slice(0,10)===v;
export function validSavedFuturesPortfolio(data){
    if(!data||data.positionLimit!==10||data.markLimit!==1000||!Array.isArray(data.positions)||data.positions.length>10)return false;
    if(data.status!=='VERIFIED_SAVED_POSITIONS')return ['POSITION_LIMIT_EXCEEDED','MARK_LIMIT_EXCEEDED','INCOMPLETE_EVIDENCE'].includes(data.status)&&data.positions.length===0;
    return data.positions.every(p=>!!p&&typeof p.contractKey==='string'&&/^(NSE|BSE)_FO\|[0-9]{1,30}$/.test(p.contractKey)&&
        ['LONG','SHORT'].includes(p.side)&&Number.isSafeInteger(p.units)&&p.units>=1&&p.units<=1000000&&date(p.expiry)&&
        ['OPEN','MARGIN_DEFICIT'].includes(p.status)&&money(p.reservedMargin)&&signed(p.postedVariation)&&money(p.recordedFees));
}
