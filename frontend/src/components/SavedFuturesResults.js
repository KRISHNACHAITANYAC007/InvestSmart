import {createElement as h} from 'react';
import {reportMoney} from '../api/reportPresentation.js';
import {validSavedFuturesPortfolio} from '../api/savedFuturesPortfolio.js';

export default function SavedFuturesResults({data,page=0}){
    if(!validSavedFuturesPortfolio(data))return h('p',{role:'alert'},'Saved futures evidence is unavailable.');
    if(data.status!=='VERIFIED_SAVED_POSITIONS')return h('p',{role:'status'},data.status==='INCOMPLETE_EVIDENCE'?
        'Saved futures records do not reconcile. Unavailable is not zero.':
        'The saved futures lifecycle limit was exceeded. No partial positions or totals are shown.');
    if(data.positions.length===0)return h('p',{role:'status'},'No active positions in the bounded saved futures evidence.');
    return h('div',{className:'portfolio-holdings'},h('p',null,'Stored virtual futures may include explicit owner-local simulated margins, charges and settlement prices; not exchange-authoritative.'),data.positions.slice(page*5,page*5+5).map((p,index)=>
        h('article',{className:'portfolio-holding-card',key:page*5+index},
            h('h4',null,p.contractKey+' · '+p.side),
            h('dl',null,...[
                ['Units',p.units],['Stored expiry',p.expiry],['Saved status',p.status==='MARGIN_DEFICIT'?'Margin deficit':'Open'],
                ['Reserved margin (not profit)',reportMoney(p.reservedMargin)],['Posted variation (not unrealized P&L)',reportMoney(p.postedVariation)],
                ['Recorded fees',reportMoney(p.recordedFees)]
            ].map(([label,value])=>h('div',{key:label},h('dt',null,label),h('dd',null,value)))))));
}
