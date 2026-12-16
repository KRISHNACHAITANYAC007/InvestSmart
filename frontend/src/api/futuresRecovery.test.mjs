import test from "node:test";
import assert from "node:assert/strict";
import {validFuturesRequestId,freshPositionQuote} from "./futuresRecovery.mjs";
test("recovery identifiers are bounded and cannot inject path separators",()=>{
    assert.equal(validFuturesRequestId("12345678-1234-1234-1234-123456789012"),true);
    for(const v of [null,"short","../1234567890123456","A".repeat(16),"1".repeat(81)])assert.equal(validFuturesRequestId(v),false);
});
test("only a recent selected-contract quote can enable unposted variation or close",()=>{
    const now=Date.parse("2026-12-16T05:00:30Z");
    const quote={instrumentKey:"NSE_FO|123",lastTradeAt:"2026-12-16T04:59:30Z",receivedAt:"2026-12-16T05:00:00Z"};
    assert.equal(freshPositionQuote(quote,quote.instrumentKey,now),true);
    assert.equal(freshPositionQuote(quote,quote.instrumentKey,now+1),false);
    assert.equal(freshPositionQuote(quote,"NSE_FO|456",now),false);
    for(const q of [{...quote,receivedAt:"2026-12-16T05:01:00Z"},{...quote,lastTradeAt:"2026-12-16T05:00:01Z"},{...quote,lastTradeAt:null},null])
        assert.equal(freshPositionQuote(q,quote.instrumentKey,now),false);
});
