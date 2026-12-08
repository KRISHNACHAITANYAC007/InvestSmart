import {validFundPortfolio} from './fundPortfolio.js';
import {validListedPortfolio} from './listedPortfolio.js';

export function validSavedCombinedPortfolio(data){
    return !!data&&data.format==='investsmart-saved-combined-portfolio-v1'&&
        data.completeAccountPortfolio===false&&validFundPortfolio(data.funds)&&validListedPortfolio(data.listed);
}
export function savedCombinedPageCount(data){
    return validSavedCombinedPortfolio(data)?Math.ceil(Math.max(data.funds.positions.length,data.listed.positions.length)/5):0;
}
