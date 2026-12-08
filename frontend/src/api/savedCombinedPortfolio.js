import {validFundPortfolio} from './fundPortfolio.js';
import {validListedPortfolio} from './listedPortfolio.js';
import {validSavedFuturesPortfolio} from './savedFuturesPortfolio.js';
import {validSavedSecuredOptionPortfolio} from './savedSecuredOptionPortfolio.js';
import {validSavedEquityPortfolio} from './savedEquityPortfolio.js';
import {validSavedCashPortfolio} from './savedCashPortfolio.js';

export function validSavedCombinedPortfolio(data){
    return !!data&&data.format==='investsmart-saved-combined-portfolio-v1'&&
        data.completeAccountPortfolio===false&&validFundPortfolio(data.funds)&&validListedPortfolio(data.listed)&&validSavedFuturesPortfolio(data.futures)&&validSavedSecuredOptionPortfolio(data.securedOptions)&&validSavedEquityPortfolio(data.equity)&&validSavedCashPortfolio(data.cash);
}
export function savedCombinedPageCount(data){
    return validSavedCombinedPortfolio(data)?Math.ceil(Math.max(data.funds.positions.length,data.listed.positions.length,data.futures.positions.length,data.securedOptions.positions.length,data.equity.positions.length)/5):0;
}
