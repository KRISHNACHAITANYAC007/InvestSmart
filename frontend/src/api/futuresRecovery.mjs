// Client-side guard only. Server time, identity and owner evidence remain authoritative.
export const validFuturesRequestId=id=>typeof id==="string"&&/^[a-z0-9-]{16,80}$/.test(id);
export function freshPositionQuote(quote,key,now=Date.now()){
    if(!quote||quote.instrumentKey!==key||!Number.isFinite(now)||typeof quote.lastTradeAt!=="string"||typeof quote.receivedAt!=="string")return false;
    const trade=Date.parse(quote.lastTradeAt),received=Date.parse(quote.receivedAt);
    return Number.isFinite(trade)&&Number.isFinite(received)&&trade<=received&&received<=now&&now-trade<=60000&&now-received<=30000;
}

export const validLotBatchId=id=>typeof id==="string"&&/^batch-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/.test(id);
export function validLotBatchReceipt(batch,requestId,intent=null){
    if(!validLotBatchId(requestId)||batch?.requestId!==requestId||!Array.isArray(batch.positions)||batch.positions.length<2||batch.positions.length>5)return false;
    if(intent&&(batch.instrumentKey!==intent.instrumentKey||batch.side!==intent.side||batch.units!==Number(intent.units)))return false;
    const ids=new Set(),count=batch.positions.length,lot=batch.positions[0]?.lotSize;
    if(!Number.isSafeInteger(lot)||lot<1||batch.units!==lot*count)return false;
    return batch.positions.every((p,i)=>{
        if(!p||typeof p.id!=="string"||!p.id||ids.has(p.id)||p.requestId!==requestId+"-lot-"+(i+1)+"-of-"+count||p.instrumentKey!==batch.instrumentKey||p.side!==batch.side||p.units!==lot||p.lotSize!==lot)return false;
        ids.add(p.id);return true;
    });
}

export const validLimitRequestId=id=>typeof id==="string"&&/^limit-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/.test(id);
export function validLimitReceipt(row,id){
    if(!validLimitRequestId(id)||row?.requestId!==id||!["LONG","SHORT"].includes(row.side)||!["PENDING","CANCELLED","EXPIRED","FILLED"].includes(row.status)
        ||!Number.isSafeInteger(row.units)||row.units<1||!Number.isSafeInteger(row.lotSize)||row.lotSize<1||row.units%row.lotSize!==0||!Number.isFinite(Number(row.limitPrice))||Number(row.limitPrice)<=0)return false;
    const p=row.position;
    if(row.status!=="FILLED")return p==null;
    return !!p&&p.requestId===id&&p.instrumentKey===row.instrumentKey&&p.side===row.side&&p.units===row.units&&p.lotSize===row.lotSize&&Number.isFinite(Number(p.entryPrice))&&Number(p.entryPrice)>0
        &&(row.side==="LONG"?Number(p.entryPrice)<=Number(row.limitPrice):Number(p.entryPrice)>=Number(row.limitPrice));
}
