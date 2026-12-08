const unsigned=v=>typeof v==='string'&&/^(0|[1-9]\d{0,24})\.\d{2}$/.test(v);
const signed=v=>unsigned(v)||(typeof v==='string'&&v.startsWith('-')&&unsigned(v.slice(1))&&v!=='-0.00');
const cents=v=>BigInt(v.replace('.',''));
const count=v=>Number.isSafeInteger(v)&&v>=0&&v<=10000000000;
export function validSavedCashPortfolio(data){
    if(!data||data.completeFinancialHistory!==false)return false;
    if(data.status!=='SAVED_BALANCE_PROJECTION')return ['UNINITIALIZED','INCOMPLETE_EVIDENCE'].includes(data.status)&&data.amounts===null;
    const a=data.amounts;
    if(!a||!signed(a.settledCash)||![a.reusableCredit,a.restrictedCredit,a.reservedCash,a.cashDebt,a.purchasableCash,a.withdrawableCash].every(unsigned)||
        !count(a.pendingCashObligations)||!count(a.pendingDeliveryObligations))return false;
    const settled=cents(a.settledCash);
    return cents(a.cashDebt)===(settled<0n?-settled:0n)&&cents(a.withdrawableCash)===(settled<0n?0n:settled)&&
        cents(a.purchasableCash)===(settled<0n?0n:settled+cents(a.reusableCredit));
}
