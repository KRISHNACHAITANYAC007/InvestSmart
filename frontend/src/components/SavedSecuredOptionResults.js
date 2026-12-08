import {createElement as h} from 'react';
import {reportMoney} from '../api/reportPresentation.js';
import {validSavedSecuredOptionPortfolio} from '../api/savedSecuredOptionPortfolio.js';

export default function SavedSecuredOptionResults({data,page=0}){
    if(!validSavedSecuredOptionPortfolio(data))return h('p',{role:'alert'},'Saved secured option evidence is unavailable.');
    if(data.status!=='VERIFIED_SAVED_POSITIONS')return h('p',{role:'status'},data.status==='INCOMPLETE_EVIDENCE'?
        'Saved secured option records do not reconcile. Unavailable is not zero.':
        'The saved secured option lifecycle limit was exceeded. No partial positions or totals are shown.');
    if(data.positions.length===0)return h('p',{role:'status'},'No active positions in the bounded saved secured option evidence.');
    return h('div',{className:'portfolio-holdings'},data.positions.slice(page*5,page*5+5).map((p,index)=>
        h('article',{className:'portfolio-holding-card',key:page*5+index},
            h('h4',null,p.kind==='COVERED_CALL'?'Covered call':'Cash-secured put'),
            h('dl',null,...[
                ['Contract',p.contractKey],['Deliverable',p.deliverableKey],['Units',p.units],['Reviewed expiry',p.expiry],
                ['Strike',reportMoney(p.strike)],['Outstanding cash collateral',reportMoney(p.outstandingCashCollateral)],
                ['Outstanding share collateral',p.outstandingShareCollateral],['Gross opening premium (not profit)',reportMoney(p.grossPremium)],
                ['Opening fee',reportMoney(p.openingFee)]
            ].map(([label,value])=>h('div',{key:label},h('dt',null,label),h('dd',null,value)))))));
}
