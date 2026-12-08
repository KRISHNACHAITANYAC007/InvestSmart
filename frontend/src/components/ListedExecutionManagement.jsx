import {useEffect,useRef,useState} from 'react';
import api from '../api/api.js';
import {currentSessionEpoch,publishAccountChange} from '../context/sessionLifetime.js';
import {validListedRequestId,validListedIntent,validListedExecution,listedIdentityMatches,listedOperationMatches,validListedHistoryFilter,validListedHistoryPage,listedRetryRequest} from '../api/listedExecution.js';
import './SipManagement.css';
import BondReceiptHistory from './BondReceiptHistory.jsx';

// Keep submitted financial writes alive across route changes, but retire obsolete UI reads.
const accountChanged=epoch=>publishAccountChange(epoch,()=>window.dispatchEvent(new Event('investsmart-account-changed')));
const root='/investments/listed-executions';
const enabled=import.meta.env.VITE_LISTED_EXECUTION_WRITE_ENABLED==='true';
const empty={requestId:'',product:'ETF',instrumentKey:'',side:'BUY',units:''};
const descriptions={stage:'Stage reviewed reservation',apply:'Apply reviewed settled delivery',cancel:'Cancel reviewed reservation'};
function Evidence({row}){
    return <article aria-label="Saved listed investment evidence"><h3>{row.product} — {row.side} — {row.status}</h3>
        <p>{row.status==='PENDING'?'Reservation only; not delivered holdings or sale proceeds.':row.status==='CANCELLED'?'Saved reservation cancelled.':'Saved settled delivery recorded.'}</p>
        <dl>{[['Request ID',row.requestId],['Record ID',row.id],['Instrument key',row.instrumentKey],['Units',row.units],['Reviewed price (INR)',row.price],['Posted gross (INR)',row.gross??'Not posted'],['Fees (INR)',row.fees],['Reviewed cash amount (INR)',row.cash],['Trade date',row.tradeDate],['Settlement date',row.settlementDate],['Maturity',row.maturity??'Not applicable']].map(([label,value])=><div key={label}><dt>{label}</dt><dd>{value}</dd></div>)}</dl></article>;
}
export default function ListedExecutionManagement(){
    const [form,setForm]=useState(empty),[lookup,setLookup]=useState(''),[result,setResult]=useState(null),[uncertain,setUncertain]=useState(null);
    const [working,setWorking]=useState(false),[error,setError]=useState(''),[notice,setNotice]=useState('');
    const [historyFilter,setHistoryFilter]=useState({product:'ETF',isin:''}),[historyPage,setHistoryPage]=useState(null);
    const active=useRef(null);
    useEffect(()=>()=>active.current?.abort(),[]);
    function edit(patch){setForm(p=>({...p,...patch}));setResult(null);setError('');setNotice('');}
    async function mutate(operation){
        if(active.current||uncertain||!enabled)return;
        if(!validListedIntent(form)){setError('Enter an exact request ID, instrument key, product, side and whole units.');return;}
        if(!window.confirm(descriptions[operation]+'? No real order or payment is sent.'))return;
        const intent={...form},controller=new AbortController();active.current=controller;const epoch=currentSessionEpoch();const current=()=>!controller.signal.aborted&&epoch===currentSessionEpoch();
        setWorking(true);setError('');setNotice('');setResult(null);setHistoryPage(null);setLookup(intent.requestId);
        try{
            const {data}=await api.post(root+'/'+operation,intent,{timeout:20000}).finally(()=>accountChanged(epoch));
            if(!current())return;
            if(!listedOperationMatches(data,intent,operation))throw Error('Invalid acknowledgement');
            setResult(data);setNotice('Saved request state confirmed.');
        }catch{if(current()){setUncertain({intent,operation});setError('Outcome unconfirmed. Inspect the original request ID before further operations. No automatic retry.');}}
        finally{if(current()){active.current=null;setWorking(false);}}
    }
    async function inspect(){
        const id=uncertain?.intent.requestId??lookup;
        if(active.current||!validListedRequestId(id)){setError('Enter the original request ID.');return;}
        const controller=new AbortController();active.current=controller;const epoch=currentSessionEpoch();const current=()=>!controller.signal.aborted&&epoch===currentSessionEpoch();setWorking(true);setError('');setNotice('');setResult(null);
        try{
            const {data}=await api.get(root+'/requests/'+id,{signal:controller.signal});
            if(!current())return;
            if(!validListedExecution(data)||data.requestId!==id||(uncertain&&!listedIdentityMatches(data,uncertain.intent)))throw Error('Invalid evidence');
            setResult(data);
            if(uncertain&&!listedOperationMatches(data,uncertain.intent,uncertain.operation)){setError('Saved state does not confirm the requested operation. Further writes remain blocked in this view.');return;}
            setUncertain(null);setForm({requestId:data.requestId,product:data.product,instrumentKey:data.instrumentKey,side:data.side,units:data.units});setNotice('Exact saved state confirmed.');if(uncertain)accountChanged(epoch);
        }catch{if(current())setError('Unable to confirm the saved request. This does not prove no operation occurred.');}
        finally{if(current()){active.current=null;setWorking(false);}}
    }
    async function retryUncertain(){
        if(active.current||!enabled)return;
        const request=listedRetryRequest(uncertain);
        if(!request||!window.confirm('Retry the identical '+request.operation+' request '+request.intent.requestId+'? No new request ID or changed terms will be submitted.'))return;
        const controller=new AbortController();active.current=controller;const epoch=currentSessionEpoch();const current=()=>!controller.signal.aborted&&epoch===currentSessionEpoch();
        setWorking(true);setError('');setNotice('');setResult(null);
        try{
            const {data}=await api.post(root+'/'+request.operation,request.intent,{timeout:20000}).finally(()=>accountChanged(epoch));
            if(!current())return;
            if(!listedOperationMatches(data,request.intent,request.operation))throw Error('Invalid retry acknowledgement');
            setResult(data);setUncertain(null);setNotice('Identical request state confirmed.');
        }catch{if(current())setError('Retry did not confirm the outcome. Inspect the original request ID; further changes remain blocked.');}
        finally{if(current()){active.current=null;setWorking(false);}}
    }
    async function readHistory(after=null){
        if(active.current||uncertain)return;
        if(!validListedHistoryFilter(historyFilter)){setError('Enter an exact product and ISIN.');return;}
        const filter={...historyFilter},controller=new AbortController();active.current=controller;
        setWorking(true);setError('');setNotice('');setHistoryPage(null);
        try{
            const {data}=await api.get(root,{signal:controller.signal,params:{...filter,limit:25,...(after===null?{}:{after})}});
            if(controller.signal.aborted)return;
            if(!validListedHistoryPage(data,filter,after,25))throw Error('Invalid history');
            setHistoryPage(data);
        }catch{if(!controller.signal.aborted)setError('Saved history is unavailable or could not be verified.');}
        finally{if(!controller.signal.aborted){active.current=null;setWorking(false);}}
    }
    const locked=working||!!uncertain;
    return <section className="sip-management" aria-labelledby="listed-execution-title"><h2 id="listed-execution-title">Paper ETF and bond requests</h2>
        <p>Independently reviewed eligible reservations and settled deliveries only. No live prices, broker orders, coupon or maturity payments.</p>
        <form onSubmit={e=>{e.preventDefault();readHistory();}}><h3>Saved ETF and bond history</h3>
            <label>History product<select value={historyFilter.product} disabled={locked} onChange={e=>{setHistoryFilter(p=>({...p,product:e.target.value}));setHistoryPage(null);}}><option>ETF</option><option>BOND</option></select></label>
            <label>Exact ISIN<input required maxLength={12} value={historyFilter.isin} disabled={locked} onChange={e=>{setHistoryFilter(p=>({...p,isin:e.target.value}));setHistoryPage(null);}}/></label>
            <button type="submit" disabled={locked}>Read saved history</button>
        </form>
        {historyPage&&<div aria-label="Saved request history">{historyPage.rows.length===0?<p>No saved requests on this page.</p>:<ul>{historyPage.rows.map(row=><li key={row.id}><button type="button" disabled={locked} onClick={()=>{setLookup(row.requestId);setResult(null);setNotice('Request ID selected. Inspect the exact saved outcome before acting.');}}>{row.requestId} — {row.side} {row.units} — {row.status}</button></li>)}</ul>}
            {historyPage.next!==null&&<button type="button" disabled={locked} onClick={()=>readHistory(historyPage.next)}>Next history page</button>}
        </div>}
        {!working&&!uncertain&&<BondReceiptHistory/>}
        {enabled&&<form onSubmit={e=>e.preventDefault()}><h3>Reviewed request intent</h3>
            <label>Request ID<input required maxLength={80} value={form.requestId} disabled={locked} onChange={e=>edit({requestId:e.target.value})}/></label>
            <button type="button" disabled={locked} onClick={()=>{const id=globalThis.crypto?.randomUUID?.();if(validListedRequestId(id))edit({requestId:id});else setError('Secure request ID unavailable.');}}>Generate request ID</button>
            <p>Keep the ID for recovery. Do not generate another ID for an uncertain request.</p>
            <label>Product<select value={form.product} disabled={locked} onChange={e=>edit({product:e.target.value})}><option>ETF</option><option>BOND</option></select></label>
            <label>Instrument key<input required maxLength={19} value={form.instrumentKey} disabled={locked} onChange={e=>edit({instrumentKey:e.target.value})}/></label>
            <label>Side<select value={form.side} disabled={locked} onChange={e=>edit({side:e.target.value})}><option>BUY</option><option>SELL</option></select></label>
            <label>Whole units<input required inputMode="numeric" maxLength={7} value={form.units} disabled={locked} onChange={e=>edit({units:e.target.value})}/></label>
            {Object.entries(descriptions).map(([key,label])=><button key={key} type="button" disabled={locked} onClick={()=>mutate(key)}>{label}</button>)}</form>}
        <form onSubmit={e=>{e.preventDefault();inspect();}}><h3>Inspect saved request</h3><label>Original request ID<input required maxLength={80} value={uncertain?.intent.requestId??lookup} disabled={locked} onChange={e=>setLookup(e.target.value)}/></label><button type="submit" disabled={working}>Inspect exact saved outcome</button></form>
        {uncertain&&enabled&&<button type="button" disabled={working} onClick={retryUncertain}>Retry identical request</button>}
        {working&&<p role="status">Checking saved evidence…</p>}{error&&<p role="alert">{error}</p>}{notice&&<p role="status">{notice}</p>}{result&&<Evidence row={result}/>}</section>;
}
