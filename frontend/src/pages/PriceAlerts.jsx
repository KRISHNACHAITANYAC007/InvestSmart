import {useEffect,useRef,useState} from 'react';
import {useAuth} from '../context/useAuth.js';
import api from '../api/api.js';
import {priceAlertRequest,validAlertRows,validNotices,alertAcknowledged,cancelAcknowledged,alertConditionLabel,alertError,validAlertRequestId,alertRecoveryMatches} from '../api/priceAlerts.js';
import './AfterMarketOrders.css';
const route='/alerts/price';
function SessionAlerts(){
    const [stocks,setStocks]=useState([]),[stock,setStock]=useState(''),[rule,setRule]=useState('AT_OR_ABOVE'),[price,setPrice]=useState(''),[hours,setHours]=useState('24');
    const [rows,setRows]=useState(null),[notices,setNotices]=useState(null),[page,setPage]=useState(0),[noticePage,setNoticePage]=useState(0),[pending,setPending]=useState(null),[busy,setBusy]=useState(false),[error,setError]=useState(''),[message,setMessage]=useState(''),[listingError,setListingError]=useState('');
    const [lookup,setLookup]=useState(''),[saved,setSaved]=useState(null);
    const mounted=useRef(true),active=useRef(null);
    useEffect(()=>{mounted.current=true;const controller=new AbortController();
        api.get('/stocks',{signal:controller.signal}).then(({data})=>{if(!controller.signal.aborted&&Array.isArray(data))setStocks(data.filter(s=>Number.isSafeInteger(s.id)&&/^(NSE|BSE)_EQ\|[A-Z0-9]{1,100}$/.test(s.instrumentKey)).slice(0,1000));}).catch(()=>{if(!controller.signal.aborted)setListingError('Saved listings are unavailable. Refresh the page before creating an alert.');});
        return()=>{mounted.current=false;controller.abort();active.current?.abort();};},[]);
    async function load(controller,p=page,n=noticePage){
        const [a,h]=await Promise.all([api.get(route,{params:{limit:25,offset:p*25},signal:controller.signal}),api.get(route+'/notifications',{params:{limit:25,offset:n*25},signal:controller.signal})]);
        if(!mounted.current||controller.signal.aborted)return;
        if(!validAlertRows(a.data)||!validNotices(h.data))throw Error('Invalid response');
        setRows(a.data);setNotices(h.data);setPage(p);setNoticePage(n);
    }
    async function run(action){
        if(active.current)return;const controller=new AbortController();active.current=controller;setBusy(true);setError('');setMessage('');
        try{await action(controller);}catch(failure){if(mounted.current&&!controller.signal.aborted)setError(alertError(failure.response?.status));}
        finally{if(mounted.current)setBusy(false);if(active.current===controller)active.current=null;}
    }
    function refresh(p=page,n=noticePage){void run(async controller=>{setSaved(null);setRows(null);setNotices(null);await load(controller,p,n);});}
    function submit(event){event.preventDefault();if(active.current)return;let ticket=pending;try{ticket??=priceAlertRequest(stocks.find(s=>String(s.id)===stock),rule,price,hours,crypto.randomUUID());}catch(failure){setError(failure.message);return;}
        setPending(ticket);setLookup(ticket.requestId);setSaved(null);void run(async controller=>{const response=await api.post(route,ticket,{signal:controller.signal,timeout:20000});
            if(!mounted.current||controller.signal.aborted)return;if(!alertAcknowledged(response.data,ticket))throw Error('Uncertain request');
            setPending(null);setSaved(response.data);setMessage('Alert saved: '+response.data.state+'. A saved alert is not a guaranteed notification.');setRows(null);setNotices(null);await load(controller,0,0);});}
    function inspectRequest(event){
        event.preventDefault();const request=pending?.requestId??lookup;
        if(!validAlertRequestId(request)){setError('Enter the original lowercase request ID.');return;}
        void run(async controller=>{
            setSaved(null);
            const {data}=await api.get(route+'/requests/'+encodeURIComponent(request),{signal:controller.signal});
            if(!mounted.current||controller.signal.aborted)return;
            if(!alertRecoveryMatches(data,request,pending))throw Error('Invalid saved evidence');
            setSaved(data);setPending(null);setMessage('Exact saved alert confirmed: '+data.state+'.');
        });
    }
    function cancel(row){void run(async controller=>{setSaved(null);setRows(null);setNotices(null);const {data}=await api.delete(route+'/'+encodeURIComponent(row.id),{signal:controller.signal,timeout:20000});if(!mounted.current||controller.signal.aborted)return;if(!cancelAcknowledged(data,row))throw Error('Uncertain cancellation');
        setSaved(data);setLookup(data.requestId);setMessage('Alert state: '+data.state+'.');setRows(null);setNotices(null);await load(controller);});}
    return <section className="amo-page" aria-labelledby="alert-title"><h1 id="alert-title">Price alerts and notifications</h1>
        <p>Educational price alerts only. A verified fresh trade may trigger one saved in-app notification. Missing, stale or unauthorized data cannot trigger an alert. No real order, email, SMS or push delivery is created.</p>
        <form onSubmit={submit}><label>Equity listing<select required disabled={busy||pending!==null} value={stock} onChange={e=>setStock(e.target.value)}><option value="">Choose a saved listing</option>{stocks.map(s=><option key={s.id} value={s.id}>{s.symbol} ({s.instrumentKey})</option>)}</select></label>
        <label>Condition<select value={rule} disabled={busy||pending!==null} onChange={e=>setRule(e.target.value)}><option value="AT_OR_ABOVE">At or above</option><option value="AT_OR_BELOW">At or below</option></select></label>
        <label>Price (INR)<input required inputMode="decimal" disabled={busy||pending!==null} value={price} onChange={e=>setPrice(e.target.value)}/></label>
        <label>Expires in<select value={hours} disabled={busy||pending!==null} onChange={e=>setHours(e.target.value)}><option value="1">1 hour</option><option value="24">1 day</option><option value="168">7 days</option><option value="720">30 days</option></select></label>
        <button className="ui-button" type="submit" disabled={busy}>{pending?'Retry same alert request':'Create price alert'}</button></form>
        <form onSubmit={inspectRequest}><h2>Recover an exact saved alert</h2>
        <label>Original request ID<input required maxLength={80} value={pending?.requestId??lookup} disabled={busy||pending!==null} onChange={e=>{setLookup(e.target.value);setSaved(null);}}/></label>
        <button type="submit" disabled={busy}>Inspect saved alert</button></form>
        {saved&&<article aria-label="Exact saved alert evidence"><p>Request: {saved.requestId}</p><p>Listing: {saved.instrumentKey} — {alertConditionLabel(saved.condition)} INR {saved.threshold}</p><p>Expires: {saved.expiresAt} — {saved.state}</p></article>}
        {listingError&&<p role="alert">{listingError}</p>}{pending&&<p role="status">Request outcome not confirmed. Keep the request ID. Inspect or retry the same alert; an unavailable lookup does not prove it was never created.</p>}{busy&&<p role="status">Reading saved alerts…</p>}{error&&<p role="alert">{error}</p>}{message&&<p role="status">{message}</p>}
        <button className="ui-button" type="button" disabled={busy} onClick={()=>refresh()}>Refresh my alerts and notifications</button>
        <h2>Saved alerts</h2>{rows===null?<p>Load saved alerts to see their current state.</p>:rows.length===0?<p>No alerts on this page.</p>:<div className="amo-scroll" tabIndex={0} role="region" aria-label="Saved price alerts"><table><caption>Your saved alert states</caption><thead><tr><th scope="col">Listing</th><th scope="col">Condition</th><th scope="col">Price (INR)</th><th scope="col">Expires (UTC)</th><th scope="col">State</th><th scope="col">Action</th></tr></thead><tbody>{rows.map(row=><tr key={row.id}><td>{row.instrumentKey}</td><td>{alertConditionLabel(row.condition)}</td><td>{row.threshold}</td><td>{row.expiresAt}</td><td>{row.state}</td><td>{row.state==='ACTIVE'&&<button className="ui-button" disabled={busy} onClick={()=>cancel(row)}>Cancel alert</button>}</td></tr>)}</tbody></table></div>}
        <nav aria-label="Saved alert pages"><button disabled={busy||page===0} onClick={()=>refresh(page-1,noticePage)}>Previous alerts</button><span> Page {page+1} </span><button disabled={busy||rows?.length!==25||page>=4000} onClick={()=>refresh(page+1,noticePage)}>Next alerts</button></nav>
        <h2>In-app notification history</h2>{notices===null?<p>Refresh to read your saved notifications.</p>:notices.length===0?<p>No triggered alerts on this page.</p>:<div className="amo-scroll" tabIndex={0} role="region" aria-label="Saved notification history"><table><caption>Verified saved trigger history — one row per triggered alert</caption><thead><tr><th scope="col">Listing</th><th scope="col">Condition</th><th scope="col">Threshold (INR)</th><th scope="col">Observed price (INR)</th><th scope="col">Trade time (UTC)</th><th scope="col">Triggered (UTC)</th></tr></thead><tbody>{notices.map(row=><tr key={row.alertId}><td>{row.instrumentKey}</td><td>{alertConditionLabel(row.condition)}</td><td>{row.threshold}</td><td>{row.price}</td><td>{row.observedAt}</td><td>{row.triggeredAt}</td></tr>)}</tbody></table></div>}
        <nav aria-label="Notification pages"><button disabled={busy||noticePage===0} onClick={()=>refresh(page,noticePage-1)}>Previous notifications</button><span> Page {noticePage+1} </span><button disabled={busy||notices?.length!==25||noticePage>=4000} onClick={()=>refresh(page,noticePage+1)}>Next notifications</button></nav>
    </section>;
}
export default function PriceAlerts(){const {user}=useAuth();return <SessionAlerts key={user?.id??user?.email??'signed-out'}/>;}
