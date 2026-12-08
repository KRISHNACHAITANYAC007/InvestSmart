import {useEffect,useRef,useState,useCallback} from 'react';
import {useAuth} from '../context/useAuth.js';
import {currentSessionEpoch,publishAccountChange} from '../context/sessionLifetime.js';
import api from '../api/api.js';
import {basketRequest,basketLabels,validBasketPage,basketAcknowledged,basketCancelled,basketMessage,basketRecoveryPath,recoveredBasket} from '../api/basketOrders.js';
import {reportMoney} from '../api/reportPresentation.js';
import './AfterMarketOrders.css';
import './BasketOrders.css';
const route='/orders/baskets';
const blank=()=>({stock:'',quantity:'1',price:''});
// A route change cancels reads, not an already submitted financial write. Publish only in the originating session.
const accountChanged=epoch=>publishAccountChange(epoch,()=>window.dispatchEvent(new Event('investsmart-account-changed')));
function SessionBaskets(){
    const [stocks,setStocks]=useState([]),[drafts,setDrafts]=useState([blank()]),[rows,setRows]=useState([]),[offset,setOffset]=useState(0);
    const [attempt,setAttempt]=useState(null),[busy,setBusy]=useState(false),[loading,setLoading]=useState(false),[loaded,setLoaded]=useState(false);
    const [error,setError]=useState(''),[listingError,setListingError]=useState(''),[message,setMessage]=useState('');
    const [lookupKey,setLookupKey]=useState(''),[recovered,setRecovered]=useState(null);
    const active=useRef(null),read=useRef(null),pending=useRef(null),mounted=useRef(false);
    function remember(value){pending.current=value;setAttempt(value);}
    const load=useCallback(async(page=0)=>{
        read.current?.abort();const controller=new AbortController();read.current=controller;setRecovered(null);setLoading(true);setLoaded(false);setRows([]);
        try{
            const {data}=await api.get(route,{params:{limit:25,offset:page},signal:controller.signal});
            if(!mounted.current||controller.signal.aborted)return;
            if(!validBasketPage(data))throw Error('Invalid saved baskets');
            setRows(data);setOffset(page);setLoaded(true);setError('');
            const recovered=data.find(row=>basketAcknowledged(row,pending.current));
            if(recovered){pending.current=null;setAttempt(null);setMessage('Recovered basket: '+basketLabels[recovered.status]+'. No duplicate was submitted.');}
        }catch(failure){if(mounted.current&&!controller.signal.aborted){setRows([]);setLoaded(false);setError(basketMessage(failure.response?.status));}}
        finally{if(mounted.current&&!controller.signal.aborted)setLoading(false);}
    },[]);
    useEffect(()=>{
        mounted.current=true;const controller=new AbortController();
        api.get('/stocks',{signal:controller.signal}).then(({data})=>{if(!controller.signal.aborted&&Array.isArray(data))setStocks(data.filter(s=>Number.isSafeInteger(s.id)&&s.id>0&&/^(NSE|BSE)_EQ\|[A-Z0-9]{1,100}$/.test(s.instrumentKey)).slice(0,1000));}).catch(()=>{if(!controller.signal.aborted)setListingError('Saved listings unavailable. Existing baskets can still be managed.');});
        Promise.resolve().then(()=>{if(!controller.signal.aborted)void load(0);});
        return()=>{mounted.current=false;controller.abort();active.current?.abort();read.current?.abort();};
    },[load]);
    function edit(index,field,value){setDrafts(old=>old.map((d,i)=>i===index?{...d,[field]:value}:d));}
    async function submit(event){
        event.preventDefault();if(active.current)return;
        const retry=pending.current!==null;let ticket=pending.current;
        if(!ticket){try{ticket=basketRequest(drafts,stocks,crypto.randomUUID());}catch(failure){setError(failure.message);return;}}
        if(!window.confirm('Submit or retry this exact virtual cash limit-buy basket? No real order is placed.'))return;
        read.current?.abort();setLoading(false);setLoaded(false);setRows([]);remember(ticket);setLookupKey(ticket.requestId);setRecovered(null);setBusy(true);setError('');setMessage('');
        const controller=new AbortController();active.current=controller;const epoch=currentSessionEpoch();const current=()=>mounted.current&&!controller.signal.aborted&&epoch===currentSessionEpoch();
        try{
            const {data}=await api.post(route,ticket,{timeout:20000}).finally(()=>accountChanged(epoch));
            if(!current())return;
            if(!basketAcknowledged(data,ticket))throw Error('Uncertain submission');
            remember(null);setMessage('Saved basket: '+basketLabels[data.status]+'. Reserved is not filled.');
            await load(0);
        }catch(failure){if(current()&&pending.current===ticket){setError(basketMessage(failure.response?.status));if(!retry&&[400,409].includes(failure.response?.status))remember(null);}}
        finally{if(active.current===controller)active.current=null;if(current())setBusy(false);}
    }
    async function recover(event){
        event.preventDefault();if(active.current)return;
        const key=lookupKey.trim();let path;
        try{path=basketRecoveryPath(key);}catch(failure){setError(failure.message);return;}
        const controller=new AbortController();active.current=controller;const epoch=currentSessionEpoch();const current=()=>mounted.current&&!controller.signal.aborted&&epoch===currentSessionEpoch();setBusy(true);setError('');setMessage('');setRecovered(null);
        try{
            const {data}=await api.get(path,{signal:controller.signal,timeout:20000});
            if(!current())return;
            const ticket=pending.current?.requestId===key?pending.current:null;
            if(!recoveredBasket(data,key,ticket))throw Error('Saved basket does not match the requested identity or intent.');
            setRecovered(data);
            if(ticket){remember(null);accountChanged(epoch);}
            setMessage('Recovered saved basket: '+basketLabels[data.status]+'. No order was submitted.');
        }catch(failure){if(current())setError(failure.response?.status===404?'No saved basket found for this request ID. An uncertain submission remains locked; retry only the identical request.':basketMessage(failure.response?.status));}
        finally{if(active.current===controller)active.current=null;if(current())setBusy(false);}
    }
    async function cancel(row){
        if(active.current||loading||!loaded||!window.confirm('Cancel remaining reserved legs? Filled legs stay filled.'))return;
        setRecovered(null);setLookupKey(row.requestId);setLoaded(false);setRows([]);
        const controller=new AbortController();active.current=controller;const epoch=currentSessionEpoch();const current=()=>mounted.current&&!controller.signal.aborted&&epoch===currentSessionEpoch();setBusy(true);setError('');setMessage('');
        try{
            const {data}=await api.delete(route+'/'+encodeURIComponent(row.id),{timeout:20000}).finally(()=>accountChanged(epoch));
            if(!current())return;
            if(!basketCancelled(data,row))throw Error('Uncertain cancellation');
            setMessage('Saved basket: '+basketLabels[data.status]+'.');await load(offset);
        }catch(failure){if(current()){setLoaded(false);setRows([]);setError(basketMessage(failure.response?.status));}}
        finally{if(active.current===controller)active.current=null;if(current())setBusy(false);}
    }
    const disabled=busy||attempt!==null;
    return <section className="amo-page basket-page" aria-labelledby="basket-title">
        <h1 id="basket-title">Paper basket orders</h1><p>Educational virtual-money limit buys, up to ten distinct equity listings. Each leg may fill separately. New reservations require reviewed listing and session evidence; no real orders are placed.</p>
        <form onSubmit={submit} className="basket-form">
            {drafts.map((d,i)=><fieldset key={i} disabled={disabled}><legend>Leg {i+1}</legend>
                <label>Equity listing<select required value={d.stock} onChange={e=>edit(i,'stock',e.target.value)}><option value="">Choose saved listing</option>{stocks.map(s=><option key={s.id} value={s.id}>{s.symbol||s.instrumentKey} ({s.exchange||s.instrumentKey.split('_')[0]})</option>)}</select></label>
                <label>Quantity<input required inputMode="numeric" value={d.quantity} onChange={e=>edit(i,'quantity',e.target.value)}/></label>
                <label>Maximum price (INR)<input required inputMode="decimal" value={d.price} onChange={e=>edit(i,'price',e.target.value)}/></label>
                <button type="button" disabled={drafts.length===1} onClick={()=>setDrafts(old=>old.filter((_,j)=>j!==i))}>Remove leg {i+1}</button>
            </fieldset>)}
            <button type="button" disabled={disabled||drafts.length>=10} onClick={()=>setDrafts(old=>[...old,blank()])}>Add leg</button>
            <button type="submit" disabled={busy||(!attempt&&stocks.length===0)}>{attempt?'Retry same basket':'Submit paper basket'}</button>
        </form>
        {listingError&&<p role="alert">{listingError}</p>}{attempt&&<p role="status">Outcome pending. Request ID: {attempt.requestId}. Retry preserves the same request identifier and details.</p>}
        {error&&<p role="alert">{error}</p>}{message&&<p role="status">{message}</p>}{(busy||loading)&&<p role="status">Checking saved baskets…</p>}
        <form onSubmit={recover} aria-label="Recover exact saved basket">
            <label>Saved basket request ID<input required value={lookupKey} disabled={busy} onChange={e=>{setLookupKey(e.target.value);setRecovered(null);}} autoComplete="off"/></label>
            <button type="submit" disabled={busy}>Recover saved basket</button>
        </form>
        {recovered&&<article><h2>Recovered basket — {basketLabels[recovered.status]}</h2><p>Reference: {recovered.requestId}</p>
            <div className="amo-scroll" tabIndex={0} role="region" aria-label="Recovered basket legs"><table><caption>Recovered saved legs</caption><thead><tr><th scope="col">Listing</th><th scope="col">Quantity</th><th scope="col">Limit</th><th scope="col">Reserved cash</th><th scope="col">Fill price</th><th scope="col">Fill value</th><th scope="col">Fill fee</th><th scope="col">State</th></tr></thead><tbody>{recovered.legs.map(l=><tr key={l.id}><td>{l.instrumentKey}</td><td>{l.quantity}</td><td>{reportMoney(l.limitPrice)}</td><td>{reportMoney(l.reservedCash)}</td><td>{l.fillPrice===null?'—':reportMoney(l.fillPrice)}</td><td>{l.fillValue===null?'—':reportMoney(l.fillValue)}</td><td>{l.fillFee===null?'—':reportMoney(l.fillFee)}</td><td>{basketLabels[l.status]}</td></tr>)}</tbody></table></div>
        </article>}
        <button disabled={busy||loading} onClick={()=>void load(offset)}>Refresh my baskets</button>
        {loaded&&!rows.length&&<p>No saved baskets on this page.</p>}
        {rows.map(row=><article key={row.id} className="basket-saved"><h2>Basket — {basketLabels[row.status]}</h2><p>Reference: {row.requestId}</p>
            <div className="amo-scroll" tabIndex={0} role="region" aria-label={"Saved basket legs "+row.requestId}><table><caption>Saved basket legs</caption><thead><tr><th scope="col">Listing</th><th scope="col">Quantity</th><th scope="col">Limit</th><th scope="col">Reserved cash</th><th scope="col">Fill price</th><th scope="col">Fill value</th><th scope="col">Fill fee</th><th scope="col">State</th></tr></thead><tbody>
            {row.legs.map(l=><tr key={l.id}><td>{l.instrumentKey}</td><td>{l.quantity}</td><td>{reportMoney(l.limitPrice)}</td><td>{reportMoney(l.reservedCash)}</td><td>{l.fillPrice===null?'—':reportMoney(l.fillPrice)}</td><td>{l.fillValue===null?'—':reportMoney(l.fillValue)}</td><td>{l.fillFee===null?'—':reportMoney(l.fillFee)}</td><td>{basketLabels[l.status]}</td></tr>)}</tbody></table></div>
            {row.legs.some(l=>l.status==='RESERVED')&&<button disabled={busy||loading} onClick={()=>void cancel(row)}>Cancel remaining legs</button>}
        </article>)}
        <nav aria-label="Basket pages"><button disabled={busy||loading||offset===0} onClick={()=>void load(offset-25)}>Previous</button><span>Page {offset/25+1}</span><button disabled={busy||loading||!loaded||rows.length<25||offset>=10000} onClick={()=>void load(offset+25)}>Next</button></nav>
    </section>;
}
export default function BasketOrders(){const {user}=useAuth();return <SessionBaskets key={user?.id??user?.email??'signed-out'}/>;}
