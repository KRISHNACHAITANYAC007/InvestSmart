export function reportMoney(value) {
    if(typeof value!=="string"||! /^-?\d+\.\d{2}$/.test(value))return "Unavailable";
    const [whole,fraction]=value.replace(/^-/ ,"").split(".");
    const tail=whole.slice(-3),prefix=whole.slice(0,-3).replace(/\B(?=(\d{2})+$)/g,",");
    return `${value.startsWith("-")?"-":""}₹${prefix?prefix+",":""}${tail}.${fraction}`;
}
export function reportRange(from,to){
    const parse=value=>{if(!/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/.test(value))throw Error("Enter both dates and times in UTC.");const iso=value+":00Z";const time=Date.parse(iso);if(!Number.isFinite(time)||new Date(time).toISOString()!==iso.replace("Z",".000Z"))throw Error("Enter valid UTC dates and times.");return {iso,time};};
    const start=parse(from),end=parse(to);
    if(start.time>=end.time||end.time-start.time>366*86400000||start.time<Date.parse("1970-01-01T00:00:01Z")||end.time>Date.parse("2038-01-19T03:14:07Z"))throw Error("Choose an increasing UTC range of at most 366 days within 1970–2038.");
    return {from:start.iso,to:end.iso};
}
export function reportGate(){let active=null;return {begin(){active?.abort();active=new AbortController();return active;},cancel(){active?.abort();active=null;},current(request){return active===request&&!request.signal.aborted;}};}
const object=value=>value!==null&&typeof value==='object'&&!Array.isArray(value);
const codes=value=>Array.isArray(value)&&value.length<=32&&value.every(code=>typeof code==='string'&&/^[A-Z_]{1,80}$/.test(code));
const timestamp=value=>{if(typeof value!=='string'||!/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,9})?Z$/.test(value))return false;const whole=value.slice(0,19)+'Z';return Number.isFinite(Date.parse(whole))&&new Date(whole).toISOString()===whole.replace('Z','.000Z');};
const magnitude=value=>typeof value==='string'&&/^(0|[1-9]\d{0,16})\.\d{2}$/.test(value);
const change=value=>typeof value==='string'&&/^-?(0|[1-9]\d{0,19})\.\d{2}$/.test(value);
// Preserve the action/kind pairing emitted by JournalActionClassifier and the public mapper.
const rowKinds=new Map([['SETTLED_CREDIT','SETTLED_CREDIT'],['WITHDRAW','WITHDRAWAL'],['PENDING_CREDIT','PENDING_CREDIT'],['RESERVE','RESERVATION'],['SPEND','RESERVED_SPEND'],['RELEASE','REFUND'],['SETTLE','SETTLEMENT_TRANSFER'],['REALIZED_CHARGE','COMPOSITE_CHARGE'],['LINK_DELIVERIES','DELIVERY_METADATA'],['PURCHASE_LOT','LOT_ACQUISITION_METADATA'],['UNKNOWN','UNSUPPORTED']]);
function rowMeaning(row){
    if(!rowKinds.has(row.action))return false;
    if(row.interpretationStatus==='INVALID')return row.action!=='UNKNOWN'&&row.amount===null;
    // The mapper can retain an unclassified row without assigning financial meaning.
    if(row.interpretationStatus==='UNSUPPORTED')return true;
    return row.interpretationStatus===rowKinds.get(row.action);
}
function buckets(value,scopes,limited){
    if(!Array.isArray(value)||value.length!==scopes.length||new Set(value.map(b=>b?.scope)).size!==scopes.length)return false;
    return value.every(b=>object(b)&&scopes.includes(b.scope)&&codes(b.reasonCodes)&&
        (b.status==='UNAVAILABLE'?b.change===null:b.status==='VERIFIED_SUPPLIED_CHANGE'&&!limited&&change(b.change)));
}
export function validReport(data,requestedRange){
    if(!object(data)||!timestamp(data.fromInclusive)||!timestamp(data.toExclusive)||data.fromInclusive.includes('.')||data.toExclusive.includes('.'))return false;
    const from=Date.parse(data.fromInclusive),to=Date.parse(data.toExclusive);
    if(from>=to||to-from>366*86400000||from<Date.parse('1970-01-01T00:00:01Z')||to>Date.parse('2038-01-19T03:14:07Z'))return false;
    if(requestedRange&&(data.fromInclusive!==requestedRange.from||data.toExclusive!==requestedRange.to))return false;
    const coverage=data.coverage,limits=data.limits;
    if(!object(coverage)||coverage.completeFinancialHistory!==false||typeof coverage.initialized!=='boolean'||typeof coverage.startsBeforeInitialization!=='boolean'||(coverage.initialized?!timestamp(coverage.initializedAt):coverage.initializedAt!==null))return false;
    // Match the server Instant comparison, including sub-millisecond initialization times.
    const initializedAfterStart=coverage.initialized&&(coverage.initializedAt.slice(0,19)>data.fromInclusive.slice(0,19)||(coverage.initializedAt.slice(0,19)===data.fromInclusive.slice(0,19)&&/[1-9]/.test(coverage.initializedAt.slice(19,-1))));
    if(coverage.startsBeforeInitialization!==initializedAfterStart)return false;
    if(!object(limits)||limits.selectedRowLimit!==1000||typeof limits.rowsTruncated!=='boolean'||typeof limits.fundingEvidenceTruncated!=='boolean')return false;
    if(!Array.isArray(data.rows)||data.rows.length>1000||!data.rows.every((row,i)=>object(row)&&row.ordinal===i+1&&timestamp(row.occurredAt)&&Date.parse(row.occurredAt)>=from&&Date.parse(row.occurredAt)<to&&rowMeaning(row)&&(row.amount===null||magnitude(row.amount))&&codes(row.reasonCodes)))return false;
    const limited=!coverage.initialized||coverage.startsBeforeInitialization||limits.rowsTruncated||limits.fundingEvidenceTruncated;
    if(!buckets(data.directChanges,['SELECTED_JOURNAL_SETTLED_CHANGE','SELECTED_JOURNAL_RESERVED_CHANGE'],limited)||!buckets(data.groupedChanges,['SELECTED_GROUPED_SETTLED_CHANGE','SELECTED_GROUPED_RESERVED_CHANGE'],limited))return false;
    const unavailable=['COMPLETE_ACCOUNT_EXPENSES','ACCOUNT_PROFIT_LOSS','HISTORICAL_BALANCES'];
    return Array.isArray(data.unavailableScopes)&&data.unavailableScopes.length===3&&new Set(data.unavailableScopes.map(b=>b?.scope)).size===3&&data.unavailableScopes.every(b=>object(b)&&unavailable.includes(b.scope)&&b.status==='UNAVAILABLE'&&codes(b.reasonCodes));
}
