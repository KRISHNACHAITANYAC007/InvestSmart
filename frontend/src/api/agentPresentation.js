// New agent responses use decimal strings; never convert money through a JS floating point number.
export function agentMoney(value) {
    if (typeof value !== "string" || !/^-?\d+(?:\.\d{1,2})?$/.test(value)) return "Unavailable";
    const negative = value.startsWith("-");
    const [raw, fraction = ""] = value.replace(/^-/, "").split(".");
    const digits = raw.replace(/^0+(?=\d)/, "");
    const tail = digits.slice(-3), prefix = digits.slice(0, -3).replace(/\B(?=(\d{2})+$)/g, ",");
    return `${negative ? "-" : ""}₹${prefix ? `${prefix},` : ""}${tail}.${fraction.padEnd(2, "0")}`;
}

export function createAgentRequestGate() {
    let active = null;
    return {
        begin() { active?.abort(); active = new AbortController(); return active; },
        cancel() { active?.abort(); active = null; },
        isCurrent(request) { return active === request && !request.signal.aborted; },
        finish(request) {
            if (active !== request || request.signal.aborted) return false;
            active = null; return true;
        }
    };
}
export function appendAgentReply(messages, reply) { return [...messages.slice(-5), reply]; }

const object = value => value !== null && typeof value === 'object' && !Array.isArray(value);
const text = (value, max = 2000) => typeof value === 'string' && value.length > 0 && value.length <= max;
const lines = value => Array.isArray(value) && value.length <= 32 && value.every(line => text(line));
const decimal = value => typeof value === 'string' && /^-?\d{1,24}(?:\.\d{1,2})?$/.test(value);
const nonnegative = value => decimal(value) && !value.startsWith('-');
const nullableMoney = value => value === null || decimal(value);
const percent = value => typeof value === 'string' && /^(?:100(?:\.0{1,2})?|(?:0|[1-9]\d?)(?:\.\d{1,2})?)$/.test(value);
const timestamp = value => {
    if (typeof value !== 'string' || !/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,9})?Z$/.test(value)) return false;
    const whole = value.slice(0,19) + 'Z';
    return Number.isFinite(Date.parse(whole)) && new Date(whole).toISOString() === whole.replace('Z','.000Z');
};

/** Shape/availability boundary, not a replacement for server financial calculations. */
export function validAgentReply(reply, topic) {
    if (!['OVERVIEW','UNREALIZED_PNL','CONCENTRATION'].includes(topic) || !object(reply)
        || reply.topic !== topic || reply.mode !== 'LOCAL_DETERMINISTIC' || !object(reply.analysis)) return false;
    const a = reply.analysis, evidence = a.evidence;
    if (!['COMPLETE_EQUITY_VIEW','EMPTY_EQUITY_VIEW','INCOMPLETE_VALUATION','INCOMPLETE_COST_HISTORY'].includes(a.status)
        || !nullableMoney(a.equityValue) || !nullableMoney(a.equityUnrealizedPnl) || !lines(a.explanation)
        || !object(evidence) || evidence.scope !== 'EQUITY_HOLDINGS_ONLY' || !timestamp(evidence.readAt)
        || !nullableMoney(evidence.equityValue) || !lines(evidence.limitations)
        || !Array.isArray(evidence.holdings) || evidence.holdings.length > 1000
        || !Array.isArray(a.largestListings) || a.largestListings.length > 3) return false;
    if (!evidence.holdings.every(row => object(row) && (row.instrumentKey === null || text(row.instrumentKey,120))
        && (row.symbol === null || text(row.symbol,120)) && Number.isInteger(row.quantity) && row.quantity > 0 && row.quantity <= 2147483647
        && (row.quoteAt === null || timestamp(row.quoteAt)) && nullableMoney(row.value) && nullableMoney(row.unrealizedPnl)
        && (row.equityWeightPercent === null || percent(row.equityWeightPercent))
        && ['AVAILABLE','UNAVAILABLE_OR_STALE'].includes(row.availability))) return false;
    if (!a.largestListings.every(row => object(row) && text(row.instrumentKey,120) && nonnegative(row.value) && percent(row.equityWeightPercent))) return false;
    if (a.status === 'INCOMPLETE_VALUATION') return a.equityValue === null && a.equityUnrealizedPnl === null && a.largestListings.length === 0;
    if (!nonnegative(a.equityValue) || !nonnegative(evidence.equityValue)) return false;
    if (a.status === 'EMPTY_EQUITY_VIEW') return evidence.holdings.length === 0 && a.largestListings.length === 0
        && /^0(?:\.0{1,2})?$/.test(a.equityValue) && /^0(?:\.0{1,2})?$/.test(a.equityUnrealizedPnl);
    return evidence.holdings.length > 0 && a.largestListings.length > 0
        && evidence.holdings.every(row => text(row.instrumentKey,120) && row.availability === 'AVAILABLE' && timestamp(row.quoteAt) && nonnegative(row.value))
        && (a.status === 'INCOMPLETE_COST_HISTORY' ? a.equityUnrealizedPnl === null : decimal(a.equityUnrealizedPnl));
}

export function agentFailureMessage(status) {
    if (status === 429) return 'Too many portfolio questions. Wait before trying again.';
    if (status === 401 || status === 403) return 'Portfolio access is unavailable. Check your session and permissions.';
    if (status === 423) return 'Your session is locked. Unlock it before asking again.';
    return 'Portfolio analysis is unavailable. Retry when the service is available.';
}
