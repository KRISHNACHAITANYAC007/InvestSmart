// Depth is a provider-response snapshot, never executable market evidence.
export function depthForContract(depth,key){
    if(typeof key!=="string"||!depth||depth.instrumentKey!==key||depth.executable!==false||depth.exchangeBookAt!==null)return null;
    if(!Array.isArray(depth.bids)||!Array.isArray(depth.asks)||depth.bids.length>5||depth.asks.length>5)return null;
    if(depth.status==="STALE_PROVIDER_RESPONSE")return depth.bids.length===0&&depth.asks.length===0?depth:null;
    return depth.status==="BOOK_FRESHNESS_UNVERIFIED"&&depth.bids.length>0&&depth.asks.length>0?depth:null;
}
