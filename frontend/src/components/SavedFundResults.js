import {createElement as h} from 'react';
import {reportMoney} from '../api/reportPresentation.js';
import {validFundPortfolio} from '../api/fundPortfolio.js';

export default function SavedFundResults({data,page=0}){
    if(!validFundPortfolio(data))return h('p',{role:'alert'},'Saved fund evidence is unavailable.');
    if(data.status!=='VERIFIED_SAVED_HOLDINGS')return h('p',{role:'status'},data.status==='SCHEME_LIMIT_EXCEEDED'?
        'The 20-scheme evidence limit was exceeded. No partial totals are shown.':
        'Supporting saved fund records are inconsistent or incomplete. Unavailable is not zero.');
    if(data.positions.length===0)return h('p',{role:'status'},'No saved mutual fund holdings. This is not your entire portfolio.');
    return h('div',{className:'portfolio-holdings'},data.positions.slice(page*5,page*5+5).map(p=>
        h('article',{className:'portfolio-holding-card',key:p.scheme},
            h('h3',null,p.scheme),
            h('dl',null,h('dt',null,'Owned fractional units'),h('dd',null,p.ownedUnits),
                h('dt',null,'Acquisition cash (not current value)'),
                h('dd',null,p.acquisitionCash===null?'Unavailable':reportMoney(p.acquisitionCash))))));
}
