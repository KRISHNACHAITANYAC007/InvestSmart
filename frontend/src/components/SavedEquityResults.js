import {createElement as h} from 'react';
import {validSavedEquityPortfolio} from '../api/savedEquityPortfolio.js';

export default function SavedEquityResults({data,page=0}){
    if(!validSavedEquityPortfolio(data))return h('p',{role:'alert'},'Saved equity evidence is unavailable.');
    if(data.status!=='RECONCILED_SAVED_UNITS')return h('p',{role:'status'},data.status==='UNINITIALIZED'?
        'Settlement records have not been initialized. Existing holdings are not zero.':
        data.status==='INSTRUMENT_LIMIT_EXCEEDED'?'The saved equity instrument limit was exceeded. No partial positions are shown.':
        'Saved equity and reservation records do not reconcile. Unavailable is not zero.');
    if(data.positions.length===0)return h('p',{role:'status'},'No holdings in the bounded reconciled saved equity units.');
    return h('div',null,h('p',null,'Unreserved quantities are saved unit arithmetic, not an execution guarantee. Settled availability conservatively subtracts all pending sale reservations.'),
        h('div',{className:'portfolio-holdings'},data.positions.slice(page*5,page*5+5).map(p=>
            h('article',{className:'portfolio-holding-card',key:p.instrumentKey},h('h4',null,p.instrumentKey),
                h('dl',null,...[
                    ['Owned units',p.ownedUnits],['Settled units',p.settledUnits],['Pending delivery units',p.pendingDeliveryUnits],
                    ['Pending sale units',p.pendingSaleUnits],['Conditional sale units',p.conditionalSaleUnits],
                    ['Protected share units (includes covered calls)',p.protectedShareUnits],['Unreserved units',p.unreservedUnits],
                    ['Conservative unreserved settled units',p.unreservedSettledUnits],['Recorded intact lot cost (not a cash debit)',p.acquisitionCash===null?'Unavailable':'₹'+p.acquisitionCash]
                ].map(([label,value])=>h('div',{key:label},h('dt',null,label),h('dd',null,value))))))));
}
