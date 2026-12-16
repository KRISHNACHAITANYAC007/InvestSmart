// Client-side guard only. Server time, identity and owner evidence remain authoritative.
export const validFuturesRequestId=id=>typeof id==="string"&&/^[a-z0-9-]{16,80}$/.test(id);
export function freshPositionQuote(quote,key,now=Date.now()){
    if(!quote||quote.instrumentKey!==key||!Number.isFinite(now)||typeof quote.lastTradeAt!=="string"||typeof quote.receivedAt!=="string")return false;
    const trade=Date.parse(quote.lastTradeAt),received=Date.parse(quote.receivedAt);
    return Number.isFinite(trade)&&Number.isFinite(received)&&trade<=received&&received<=now&&now-trade<=60000&&now-received<=30000;
}
