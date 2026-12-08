const keyPattern=/^(?:NSE_EQ\|IN[A-Z0-9]{10}|BSE_EQ\|(?:IN[A-Z0-9]{10}|[0-9]{6}))$/;
const exact=(value,pattern)=>typeof value==='string'&&pattern.test(value)&&!/[\r\n]/.test(value);
const validKey=key=>exact(key,keyPattern);
const priceCents=value=>exact(value,/^(0|[1-9][0-9]{0,7})\.[0-9]{2}$/)?BigInt(value.replace('.','')):null;
const quantityValid=value=>exact(value,/^[1-9][0-9]{0,18}$/)&&BigInt(value)<=9223372036854775807n;
function prices(levels,descending){
    if(!Array.isArray(levels)||levels.length===0||levels.length>20)return null;
    const values=[];
    for(const row of levels){
        const price=priceCents(row?.price);
        if(price===null||price<=0n||price>1000000000n||!quantityValid(row?.quantity))return null;
        const previous=values.at(-1);
        if(previous!==undefined&&(descending?previous<=price:previous>=price))return null;
        values.push(price);
    }
    return values;
}
export function depthExpiry(view){
    if(view?.status!=='AVAILABLE'||!exact(view.observedAt,/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,9})?Z$/))return null;
    const observed=Date.parse(view.observedAt);
    return Number.isFinite(observed)?observed+60000:null;
}
export function validOwnedDepth(view,expectedKey,now=Date.now()){
    if(!view||view.instrumentKey!==expectedKey||!['AVAILABLE','UNAVAILABLE','STALE','UNSUPPORTED'].includes(view.status))return false;
    if(view.status!=='AVAILABLE')return view.observedAt===null&&Array.isArray(view.bids)&&view.bids.length===0&&Array.isArray(view.asks)&&view.asks.length===0&&
        (view.status==='UNSUPPORTED'?!validKey(expectedKey):validKey(expectedKey));
    const expiry=depthExpiry(view);
    if(!validKey(expectedKey)||!Number.isFinite(now)||expiry===null||expiry<=now||expiry-60000>now)return false;
    const bids=prices(view.bids,true),asks=prices(view.asks,false);
    return !!bids&&!!asks&&bids[0]<asks[0];
}
