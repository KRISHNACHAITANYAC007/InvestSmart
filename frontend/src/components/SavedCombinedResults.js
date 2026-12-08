import {createElement as h} from 'react';
import {validSavedCombinedPortfolio} from '../api/savedCombinedPortfolio.js';
import SavedFundResults from './SavedFundResults.js';
import SavedListedResults from './SavedListedResults.js';
import SavedFuturesResults from './SavedFuturesResults.js';
import SavedSecuredOptionResults from './SavedSecuredOptionResults.js';
import SavedEquityResults from './SavedEquityResults.js';
import SavedCashResults from './SavedCashResults.js';

export default function SavedCombinedResults({data,page=0}){
    if(!validSavedCombinedPortfolio(data))return h('p',{role:'alert'},'Combined saved investment evidence is unavailable.');
    const section=(heading,scope,Results)=>h('section',null,h('h3',null,heading),
        ['VERIFIED_SAVED_HOLDINGS','VERIFIED_SAVED_POSITIONS','RECONCILED_SAVED_UNITS'].includes(scope.status)&&scope.positions.length>0&&page*5>=scope.positions.length?
            h('p',null,'No more saved positions in this section on this page.'):h(Results,{data:scope,page}));
    return h('div',null,
        h('p',null,'One saved snapshot. Mutual fund units already include posted SIP purchases; scheduled future purchases are not holdings.'),
        h('p',null,'These saved scopes are not a complete account portfolio. No combined value, cost or profit is calculated.'),
        section('Mutual funds and posted SIPs',data.funds,SavedFundResults),
        section('ETFs and bonds',data.listed,SavedListedResults),
        section('Active saved futures',data.futures,SavedFuturesResults),
        section('Active saved secured options',data.securedOptions,SavedSecuredOptionResults),
        section('Saved equity units',data.equity,SavedEquityResults),
        page===0?h('section',null,h('h3',null,'Saved cash and settlement'),h(SavedCashResults,{data:data.cash})):null);
}
