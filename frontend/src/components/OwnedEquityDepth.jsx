import {useEffect,useRef,useState} from 'react';
import api from '../api/api.js';
import {depthExpiry,validOwnedDepth} from '../api/ownedEquityDepth.js';

function Levels({label,rows}){
    return <div style={{overflowX:'auto',minWidth:0,maxWidth:'100%'}} tabIndex={0} role="region" aria-label={label}>
        <table><caption>{label}</caption><thead><tr><th scope="col">Price (INR)</th><th scope="col">Quantity</th></tr></thead>
            <tbody>{rows.map(row=><tr key={row.price}><th scope="row">{row.price}</th><td>{row.quantity}</td></tr>)}</tbody></table>
    </div>;
}
export default function OwnedEquityDepth({stockId,instrumentKey}){
    // A changed listing must not retain another instrument's snapshot or in-flight request.
    return <DepthSnapshot key={JSON.stringify([stockId,instrumentKey])} stockId={stockId} instrumentKey={instrumentKey}/>;
}
function DepthSnapshot({stockId,instrumentKey}){
    const [snapshot,setSnapshot]=useState(null),[busy,setBusy]=useState(false),[error,setError]=useState('');
    const active=useRef(null);
    useEffect(()=>()=>active.current?.abort(),[]);
    useEffect(()=>{
        const expiry=depthExpiry(snapshot);
        if(expiry===null)return;
        const clear=()=>setSnapshot(old=>old===snapshot?{instrumentKey:old.instrumentKey,status:'STALE',observedAt:null,bids:[],asks:[]}:old);
        const timer=setTimeout(clear,Math.max(0,expiry-Date.now()));
        const check=()=>{if(Date.now()>=expiry)clear();};
        document.addEventListener('visibilitychange',check);window.addEventListener('focus',check);
        return ()=>{clearTimeout(timer);document.removeEventListener('visibilitychange',check);window.removeEventListener('focus',check);};
    },[snapshot]);
    async function load(){
        if(active.current||!Number.isSafeInteger(stockId)||stockId<1)return;
        const controller=new AbortController();active.current=controller;setBusy(true);setSnapshot(null);setError('');
        try{
            const {data}=await api.get('/market/depth/'+stockId,{signal:controller.signal});
            if(controller.signal.aborted)return;
            if(!validOwnedDepth(data,instrumentKey))throw Error('Invalid depth response');
            setSnapshot(data);
        }catch{if(!controller.signal.aborted)setError('Reviewed market depth is unavailable. No levels are displayed.');}
        finally{if(!controller.signal.aborted){active.current=null;setBusy(false);}}
    }
    return <section aria-label="Reviewed market depth" style={{minWidth:0,maxWidth:"100%",overflowWrap:"anywhere"}}>
        <h3>Market depth</h3><p>Display-only reviewed snapshot. No orders or inferred levels.</p>
        <button type="button" disabled={busy} onClick={load}>{busy?'Loading depth…':'Check market depth'}</button>
        {busy&&<p role="status">Checking reviewed evidence…</p>}
        {error&&<p role="alert">{error}</p>}
        {snapshot&&snapshot.status!=='AVAILABLE'&&<p role="status">{snapshot.status==='STALE'?'Snapshot expired. Refresh to check reviewed evidence.':snapshot.status==='UNSUPPORTED'?'Market depth is unsupported for this instrument.':'Reviewed market depth is unavailable.'}</p>}
        {snapshot?.status==='AVAILABLE'&&<><p>Observed at <time dateTime={snapshot.observedAt}>{snapshot.observedAt}</time> (UTC)</p>
            <Levels label="Bid levels" rows={snapshot.bids}/><Levels label="Ask levels" rows={snapshot.asks}/></>}
    </section>;
}
