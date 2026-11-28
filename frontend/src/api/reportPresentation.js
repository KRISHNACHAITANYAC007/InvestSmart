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
export function validReport(data){return data&&data.coverage?.completeFinancialHistory===false&&data.limits?.selectedRowLimit===1000&&Array.isArray(data.rows)&&data.rows.length<=1000&&Array.isArray(data.directChanges)&&Array.isArray(data.groupedChanges);}
