import { useEffect, useRef, useState } from "react";
import api from "../api/api.js";
import {currentSessionEpoch,publishAccountChange} from "../context/sessionLifetime.js";
import { createOwnedSnapshotLoader } from "../api/ownedSnapshot.js";

const money = value => Number(value).toLocaleString("en-IN", { style: "currency", currency: "INR" });
export default function ConditionalOrderList() {
    const [{value:orders,loading,failed},setSnapshot]=useState({value:null,loading:true,failed:false});
    const [error,setError]=useState(""),[busy,setBusy]=useState(false);
    const loaderRef=useRef(null),mutation=useRef(false);
    useEffect(()=>{
        const loader=createOwnedSnapshotLoader(api,"/orders/conditional",Array.isArray,setSnapshot);
        loaderRef.current=loader;
        const load=()=>{if(!mutation.current)void loader.reload();};
        const invalidate=()=>{loader.clear();load();};
        load();const timer=setInterval(load,30000);
        window.addEventListener("investsmart-account-changed",invalidate);
        return()=>{loader.dispose();loaderRef.current=null;clearInterval(timer);window.removeEventListener("investsmart-account-changed",invalidate);};
    },[]);
    async function cancel(id){
        const loader=loaderRef.current;
        if(!loader||mutation.current||!orders?.some(o=>o.id===id&&o.status==="PENDING"))return;
        const epoch=currentSessionEpoch();
        mutation.current=true;setBusy(true);setError("");loader.clear();
        try{await api.delete(`/orders/conditional/${encodeURIComponent(id)}`);}
        catch{if(loaderRef.current===loader)setError("Cancellation could not be confirmed. Read saved status before deciding whether to retry.");}
        finally{
            mutation.current=false;
            if(loaderRef.current===loader){
                setBusy(false);
            }
            publishAccountChange(epoch,()=>window.dispatchEvent(new Event("investsmart-account-changed")));
        }
    }
    return <section className="conditional-orders"><h2>Equity limit &amp; stop-loss orders</h2><p>Day orders expire at 15:30 IST. Filled orders appear in trade history below. Buy cash and sell shares stay reserved while pending.</p>{error&&<p role="alert">{error}</p>}{failed&&<p role="alert">Conditional order status unavailable. Refresh before placing a replacement order.</p>}<button type="button" className="ui-button" disabled={busy||loading} onClick={()=>{setError("");void loaderRef.current?.reload();}}>Refresh conditional orders</button>{orders===null?<p role="status">{busy?"Checking cancellation…":loading?"Loading conditional orders…":"Saved conditional orders unavailable."}</p>:!orders.length?<p>No conditional equity orders.</p>:orders.map(o=><article className="order-card" key={o.id}><strong>{o.symbol} · {o.side} · {o.order_kind}</strong><p>{o.units} shares · Limit/trigger {money(o.trigger_price)} · Reserved cash {money(o.reserved_cash)} · {o.status}</p>{o.status==="PENDING"&&<button className="ui-button" disabled={busy} onClick={()=>cancel(o.id)}>Cancel pending order</button>}</article>)}</section>;
}
