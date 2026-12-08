import {createElement as h} from 'react';
import {reportMoney} from '../api/reportPresentation.js';
import {validSavedCashPortfolio} from '../api/savedCashPortfolio.js';

export default function SavedCashResults({data}){
    if(!validSavedCashPortfolio(data))return h('p',{role:'alert'},'Saved cash evidence is unavailable.');
    if(data.status!=='SAVED_BALANCE_PROJECTION')return h('p',{role:'status'},data.status==='UNINITIALIZED'?
        'Settlement cash records have not been initialized. Cash is not assumed to be zero.':
        'Saved cash and wallet records do not reconcile. Unavailable is not zero.');
    const a=data.amounts;
    return h('div',null,h('p',null,'Saved balance projection only, not a full journal audit. Reserved cash already includes product allocations: do not add futures margin or option collateral to it.'),
        h('dl',null,...[
            ['Settled cash (signed)',reportMoney(a.settledCash)],['Reusable pending credit',reportMoney(a.reusableCredit)],
            ['Restricted pending credit',reportMoney(a.restrictedCredit)],['Aggregate reserved cash',reportMoney(a.reservedCash)],
            ['Cash debt',reportMoney(a.cashDebt)],['Purchasable cash projection',reportMoney(a.purchasableCash)],
            ['Withdrawable cash projection',reportMoney(a.withdrawableCash)],['Pending cash obligations',a.pendingCashObligations],
            ['Pending share deliveries',a.pendingDeliveryObligations]
        ].map(([label,value])=>h('div',{key:label},h('dt',null,label),h('dd',null,value)))));
}
