import test from "node:test";
import assert from "node:assert/strict";
import { agentMoney, createAgentRequestGate, appendAgentReply, validAgentReply, agentFailureMessage } from "./agentPresentation.js";

function reply() {
    return {topic:'OVERVIEW',mode:'LOCAL_DETERMINISTIC',analysis:{status:'COMPLETE_EQUITY_VIEW',
        equityValue:'9007199254740993.25',equityUnrealizedPnl:'-12.50',
        largestListings:[{instrumentKey:'SYNTHETIC',value:'9007199254740993.25',equityWeightPercent:'100.00'}],
        explanation:['Educational paper simulation.'],evidence:{readAt:'2026-11-28T05:00:00.123456789Z',scope:'EQUITY_HOLDINGS_ONLY',
            equityValue:'9007199254740993.25',limitations:['Not whole-account performance.'],
            holdings:[{instrumentKey:'SYNTHETIC',symbol:'SYNTHETIC',quantity:1,quoteAt:'2026-11-28T05:00:00Z',
                value:'9007199254740993.25',unrealizedPnl:'-12.50',equityWeightPercent:'100.00',availability:'AVAILABLE'}]}}};
}

test('validates exact local topic, bounded evidence and complete/incomplete/empty states',()=>{
    const complete=reply(),before=structuredClone(complete);
    assert.equal(validAgentReply(complete,'OVERVIEW'),true); assert.deepEqual(complete,before);
    const cost=reply();cost.analysis.status='INCOMPLETE_COST_HISTORY';cost.analysis.equityUnrealizedPnl=null;
    cost.analysis.evidence.holdings[0].unrealizedPnl=null;assert.equal(validAgentReply(cost,'OVERVIEW'),true);
    const missing=reply();Object.assign(missing.analysis,{status:'INCOMPLETE_VALUATION',equityValue:null,equityUnrealizedPnl:null,largestListings:[]});
    Object.assign(missing.analysis.evidence,{equityValue:null});Object.assign(missing.analysis.evidence.holdings[0],{instrumentKey:null,symbol:null,quoteAt:null,value:null,unrealizedPnl:null,equityWeightPercent:null,availability:'UNAVAILABLE_OR_STALE'});
    assert.equal(validAgentReply(missing,'OVERVIEW'),true);
    const empty=reply();Object.assign(empty.analysis,{status:'EMPTY_EQUITY_VIEW',equityValue:'0.00',equityUnrealizedPnl:'0.00',largestListings:[]});
    Object.assign(empty.analysis.evidence,{equityValue:'0.00',holdings:[]});assert.equal(validAgentReply(empty,'OVERVIEW'),true);
});

test('rejects malformed/mismatched replies and inconsistent unavailable states before rendering',()=>{
    for(const mutate of [r=>r.topic='CONCENTRATION',r=>r.mode='LIVE_MODEL',r=>r.analysis=null,
        r=>r.analysis.explanation=[{}],r=>r.analysis.largestListings=[null],r=>r.analysis.status='BUY_NOW',
        r=>r.analysis.evidence.holdings=[null],r=>r.analysis.equityValue=12,
        r=>r.analysis.evidence.scope='ALL_ACCOUNTS',r=>r.analysis.evidence.readAt='2026-02-30T05:00:00Z',
        r=>r.analysis.evidence.holdings[0].quantity=1.5,r=>r.analysis.largestListings[0].equityWeightPercent='100.01',
        r=>r.analysis.status='INCOMPLETE_VALUATION',r=>r.analysis.status='EMPTY_EQUITY_VIEW',
        r=>r.analysis.status='INCOMPLETE_COST_HISTORY',r=>r.analysis.evidence.holdings[0].value=null]){
        const data=reply();mutate(data);assert.equal(validAgentReply(data,'OVERVIEW'),false);
    }
    for(const value of [null,{},[],{analysis:{}}])assert.equal(validAgentReply(value,'OVERVIEW'),false);
    assert.equal(validAgentReply(reply(),'EXECUTE_ORDER'),false);
});

test('bounds response arrays/text and numeric strings without floating-point money conversion',()=>{
    for(const mutate of [r=>r.analysis.evidence.holdings=Array(1001).fill(r.analysis.evidence.holdings[0]),
        r=>r.analysis.explanation=Array(33).fill('line'),r=>r.analysis.explanation=['x'.repeat(2001)],
        r=>r.analysis.equityValue='1'.repeat(25),r=>r.analysis.equityValue='1.001',
        r=>r.analysis.equityValue='1e9',r=>r.analysis.evidence.holdings[0].quoteAt='offsetless',
        r=>r.analysis.largestListings=Array(4).fill(r.analysis.largestListings[0])]){
        const data=reply();mutate(data);assert.equal(validAgentReply(data,'OVERVIEW'),false);
    }
});

test('error messages are fixed by status and cannot reflect private server text',()=>{
    for(const status of [undefined,400,401,403,404,423,429,500,503,'private-server-marker']){
        const message=agentFailureMessage(status);assert.equal(typeof message,'string');assert.ok(!message.includes('private-server-marker'));
    }
    assert.match(agentFailureMessage(429),/Wait/);assert.match(agentFailureMessage(423),/locked/);
});
test("cancelled or old account requests cannot publish a late reply or finish a newer request", async () => {
    const oldSession = createAgentRequestGate(); const first = oldSession.begin();
    let resolve; const response = new Promise(done => { resolve = done; });
    const visible = [];
    const waiting = response.then(data => { if (oldSession.isCurrent(first)) visible.push(data); });
    oldSession.cancel(); const second = oldSession.begin();
    resolve("old private evidence"); await waiting;
    assert.deepEqual(visible, []); assert.equal(first.signal.aborted, true);
    assert.equal(oldSession.finish(first), false); assert.equal(oldSession.isCurrent(second), true);
    oldSession.cancel();
    const newSession = createAgentRequestGate(); const current = newSession.begin();
    assert.equal(oldSession.isCurrent(second), false); assert.equal(newSession.isCurrent(current), true);
    assert.equal(newSession.finish(current), true);
});
test("in-memory replies drop older evidence after six responses", () => {
    let replies = [];
    for (let i = 0; i < 10; i++) replies = appendAgentReply(replies, { id: i });
    assert.deepEqual(replies.map(reply => reply.id), [4, 5, 6, 7, 8, 9]);
});
test("agent money preserves decimal precision and missing data", () => {
    assert.equal(agentMoney("99999999999999999.99"), "₹99,99,99,99,99,99,99,999.99");
    assert.equal(agentMoney("-1234.5"), "-₹1,234.50");
    for (const value of [null, undefined, 12, "NaN", "1.001", "<script>"]) assert.equal(agentMoney(value), "Unavailable");
});
test("portfolio reply renders escaped evidence, timestamps and explicit unavailable data", async () => {
    const { createServer } = await import("vite");
    const server = await createServer({ cacheDir: "node_modules/.vite-agent-tests", server: { middlewareMode: true }, appType: "custom" });
    try {
        const { PortfolioReply } = await server.ssrLoadModule("/src/pages/AgentConversation.jsx");
        const { createElement } = await import("react");
        const { renderToStaticMarkup } = await import("react-dom/server");
        const html = renderToStaticMarkup(createElement(PortfolioReply, { analysis: {
            status: "INCOMPLETE_VALUATION", equityValue: null, equityUnrealizedPnl: null, largestListings: [],
            evidence: { readAt: "2026-11-23T05:00:00Z", holdings: [{ instrumentKey: "synthetic", symbol: "<img src=x onerror=alert(1)>", quantity: 1, value: null, quoteAt: null, availability: "UNAVAILABLE_OR_STALE" }] },
            explanation: ["Educational paper simulation.", "No daily cause established."]
        } }));
        assert.match(html, /Unavailable/); assert.match(html, /2026-11-23T05:00:00Z/);
        assert.match(html, /&lt;img/); assert.doesNotMatch(html, /<img/); assert.match(html, /<summary>/);
    } finally { await server.close(); }
});
