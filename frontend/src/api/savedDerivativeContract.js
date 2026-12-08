const id=v=>typeof v==='string'&&/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/.test(v);
const money=v=>typeof v==='string'&&/^(0|[1-9][0-9]{0,24})[.][0-9]{2}$/.test(v);
const signed=v=>money(v)||(typeof v==='string'&&v.startsWith('-')&&v!=='-0.00'&&money(v.slice(1)));
const cents=v=>BigInt(v.replace('.',''));
const zero='0.00';
const date=v=>typeof v==='string'&&/^[0-9]{4}-[0-9]{2}-[0-9]{2}$/.test(v)&&Number.isFinite(Date.parse(v+'T00:00:00Z'))&&new Date(v+'T00:00:00Z').toISOString().slice(0,10)===v;
const units=v=>Number.isSafeInteger(v)&&v>=1&&v<=1000000;
const count=v=>Number.isSafeInteger(v)&&v>=0&&v<=1000000;
const contract=v=>typeof v==='string'&&/^(NSE|BSE)_FO[|][0-9]{1,30}$/.test(v);
const deliverable=v=>typeof v==='string'&&/^(NSE|BSE)_EQ[|][A-Z0-9]{1,100}$/.test(v);
const futureStates=['OPEN','MARGIN_DEFICIT','CLOSED','SETTLED'];
const optionStates=['OPEN','BOUGHT_BACK','EXPIRED_UNASSIGNED','ASSIGNED'];
export const savedDerivativePageSize=10;
export function validSavedFuture(p){
    return !!p&&id(p.id)&&contract(p.contractKey)&&['LONG','SHORT'].includes(p.side)&&units(p.units)&&date(p.expiry)&&
        futureStates.includes(p.state)&&money(p.reservedMargin)&&signed(p.postedVariation)&&money(p.recordedFees)&&signed(p.postedVariationLessFees)&&
        cents(p.postedVariation)-cents(p.recordedFees)===cents(p.postedVariationLessFees)&&
        (!['CLOSED','SETTLED'].includes(p.state)||p.reservedMargin===zero);
}
const mark=m=>!!m&&date(m.date)&&money(m.price)&&cents(m.price)>0n&&signed(m.variation)&&money(m.fee)&&money(m.marginAfter)&&['OPEN','MARGIN_DEFICIT','SETTLED'].includes(m.state);
const closure=c=>!!c&&date(c.date)&&money(c.price)&&cents(c.price)>0n&&signed(c.variation)&&money(c.fee)&&money(c.marginReleased);
export function validSavedFutureDetail(v,selectedId){
    if(!v||!validSavedFuture(v.position)||v.position.id!==selectedId||v.completeFinancialHistory!==false||
        typeof v.limitation!=='string'||v.limitation.length<1||v.limitation.length>500||!Array.isArray(v.marks)||v.marks.length>1000)return false;
    const p=v.position,marks=v.marks,c=v.closure;
    if(!marks.every((m,i)=>mark(m)&&m.date<=p.expiry&&(i===0||marks[i-1].date<m.date)&&
        (m.state==='SETTLED'?m.date===p.expiry&&m.marginAfter===zero&&i===marks.length-1:m.date<p.expiry)))return false;
    const last=marks.at(-1);
    if(p.state==='CLOSED'){
        if(!closure(c)||c.date>=p.expiry||(last&&(last.state==='SETTLED'||c.date<=last.date)))return false;
    }else if(c!==null)return false;
    if(p.state==='SETTLED'&&last?.state!=='SETTLED')return false;
    if(['OPEN','MARGIN_DEFICIT'].includes(p.state)&&((last&&(last.state!==p.state||last.marginAfter!==p.reservedMargin))||(!last&&p.state!=='OPEN')))return false;
    const variation=marks.reduce((sum,m)=>sum+cents(m.variation),0n)+(c?cents(c.variation):0n);
    const fees=marks.reduce((sum,m)=>sum+cents(m.fee),0n)+(c?cents(c.fee):0n);
    return variation===cents(p.postedVariation)&&fees<=cents(p.recordedFees);
}
const absent=(p,keys)=>keys.every(k=>p[k]===null);
export function validSavedOption(p){
    if(!p||!id(p.id)||!['SECURED_PUT','COVERED_CALL'].includes(p.kind)||!optionStates.includes(p.state)||
        !contract(p.contractKey)||!deliverable(p.deliverableKey)||p.contractKey.slice(0,3)!==p.deliverableKey.slice(0,3)||!units(p.units)||!date(p.expiry)||
        !['strike','grossPremium','openingFee','originalCashCollateral','outstandingCashCollateral'].every(k=>money(p[k]))||
        cents(p.strike)<=0n||!['outstandingShareCollateral','sharesReleased','sharesDelivered','sharesReceived'].every(k=>count(p[k])))return false;
    const call=p.kind==='COVERED_CALL',n=BigInt(p.units),original=cents(p.originalCashCollateral),strike=cents(p.strike);
    if(!call&&original<strike*n)return false;
    if(p.state==='OPEN'){
        return p.outstandingCashCollateral===p.originalCashCollateral&&p.outstandingShareCollateral===(call?p.units:0)&&
            p.sharesReleased===0&&p.sharesDelivered===0&&p.sharesReceived===0&&
            absent(p,['terminalDate','terminalFee','buybackCost','collateralSpent','collateralReleased','additionalPaid','assignmentNotional','assignmentCashReceived','netOptionPnl','assignmentNetPremium']);
    }
    if(!date(p.terminalDate)||p.outstandingCashCollateral!==zero||p.outstandingShareCollateral!==0||
        !['terminalFee','collateralSpent','collateralReleased','additionalPaid'].every(k=>money(p[k]))||
        cents(p.collateralSpent)+cents(p.collateralReleased)!==original)return false;
    const fee=cents(p.terminalFee),paid=cents(p.collateralSpent)+cents(p.additionalPaid),
        premium=cents(p.grossPremium)-cents(p.openingFee)-fee;
    if(p.state==='ASSIGNED'){
        return p.terminalDate>=p.expiry&&absent(p,['buybackCost','netOptionPnl'])&&money(p.assignmentNotional)&&money(p.assignmentCashReceived)&&signed(p.assignmentNetPremium)&&
            cents(p.assignmentNotional)===strike*n&&cents(p.assignmentCashReceived)===(call?strike*n:0n)&&
            paid===fee+(call?0n:strike*n)&&cents(p.assignmentNetPremium)===premium&&p.sharesReleased===0&&
            p.sharesDelivered===(call?p.units:0)&&p.sharesReceived===(call?0:p.units);
    }
    const closed=p.state==='BOUGHT_BACK';
    if(closed?p.terminalDate>=p.expiry:p.terminalDate!==p.expiry)return false;
    if(closed?!money(p.buybackCost):p.buybackCost!==null)return false;
    const cost=closed?cents(p.buybackCost):0n;
    return absent(p,['assignmentNotional','assignmentCashReceived','assignmentNetPremium'])&&signed(p.netOptionPnl)&&
        paid===cost+fee&&cents(p.netOptionPnl)===premium-cost&&p.sharesReleased===(call?p.units:0)&&p.sharesDelivered===0&&p.sharesReceived===0;
}
export function validSavedDerivativePage(rows,kind){
    const validate=kind==='futures'?validSavedFuture:kind==='options'?validSavedOption:null;
    return !!validate&&Array.isArray(rows)&&rows.length<=savedDerivativePageSize&&rows.every(validate)&&
        new Set(rows.map(p=>kind==='futures'?p.id:p.kind+':'+p.id)).size===rows.length;
}
export function savedDerivativeDetailPath(kind,row){
    if(kind==='futures'&&validSavedFuture(row))return '/portfolio/saved-derivatives/futures/'+encodeURIComponent(row.id);
    if(kind==='options'&&validSavedOption(row))return '/portfolio/saved-derivatives/options/'+encodeURIComponent(row.kind)+'/'+encodeURIComponent(row.id);
    throw Error('Invalid saved derivative identity.');
}

// A saved position may change lifecycle state, but its economic identity must not change.
export function sameSavedDerivativeIdentity(a,b){
    if(!a||!b||a.id!==b.id||a.contractKey!==b.contractKey||a.units!==b.units||a.expiry!==b.expiry||a.kind!==b.kind||a.side!==b.side)return false;
    if(a.kind!==undefined)return validSavedOption(a)&&validSavedOption(b)&&['deliverableKey','strike','grossPremium','openingFee','originalCashCollateral'].every(k=>a[k]===b[k]);
    return validSavedFuture(a)&&validSavedFuture(b);
}
