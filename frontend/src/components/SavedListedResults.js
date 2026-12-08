import {createElement as h} from 'react';
import {reportMoney} from '../api/reportPresentation.js';
import {validListedPortfolio} from '../api/listedPortfolio.js';

export default function SavedListedResults({data,page=0}){
    if(!validListedPortfolio(data))return h('p',{role:'alert'},'Saved investment evidence is unavailable.');
    if(data.status!=='VERIFIED_SAVED_HOLDINGS')return h('p',{role:'status'},data.status==='INSTRUMENT_LIMIT_EXCEEDED'?
        'The 20-instrument evidence limit was exceeded. No partial totals are shown.':
        'Supporting saved records are inconsistent or incomplete. Unavailable is not zero.');
    if(data.positions.length===0)return h('p',{role:'status'},'No saved ETF or bond positions or pending purchases. This is not your entire portfolio.');
    return h('div',{className:'portfolio-holdings'},data.positions.slice(page*5,page*5+5).map(p=>
        h('article',{className:'portfolio-holding-card',key:p.isin},
            h('h3',null,p.product+' · '+p.isin),
            h('dl',null,...[
                ['Owned units',p.ownedUnits],['Reserved sale units',p.reservedUnits],['Available units',p.availableUnits],
                ['Pending purchase units',p.pendingPurchaseUnits],['Reserved purchase cash',reportMoney(p.pendingPurchaseCash)],
                ['Acquisition cash (not current value)',p.acquisitionCash===null?'Unavailable':reportMoney(p.acquisitionCash)]
            ].map(([label,value])=>h('div',{key:label},h('dt',null,label),h('dd',null,value)))))));
}
