import {useEffect,useRef,useState} from 'react';
import api from '../api/api.js';
import {currentSessionEpoch,publishAccountChange} from '../context/sessionLifetime.js';
import {validDirectFundKey,validDirectFundRequest,validDirectFundExecution,directFundMatches} from '../api/fundExecution.js';
import SavedFundExecutionHistory from './SavedFundExecutionHistory.jsx';
import './FundExecutionManagement.css';

// Keep submitted financial writes alive across route changes, but retire obsolete UI reads.
const accountChanged=epoch=>publishAccountChange(epoch,()=>window.dispatchEvent(new Event('investsmart-account-changed')));

const root='/investments/fund-executions';
const initial={action:'PURCHASE',scheme:'',amount:''};
export default function FundExecutionManagement(){
    const [form,setForm]=useState(initial),[request,setRequest]=useState(null),[lookup,setLookup]=useState('');
    const [posted,setPosted]=useState(null),[busy,setBusy]=useState(false),[error,setError]=useState(''),[notice,setNotice]=useState('');
    const [historyRevision,setHistoryRevision]=useState(0),[historyScheme,setHistoryScheme]=useState('');
    const inFlight=useRef(null);
    useEffect(()=>()=>inFlight.current?.abort(),[]);
    async function apply(intent){
        if(inFlight.current||!validDirectFundRequest(intent))return;
        const controller=new AbortController();inFlight.current=controller;const epoch=currentSessionEpoch();const current=()=>!controller.signal.aborted&&epoch===currentSessionEpoch();setBusy(true);setError('');setNotice('');setPosted(null);setHistoryRevision(n=>n+1);
        try{
            const {data}=await api.post(root,intent,{timeout:20000}).finally(()=>accountChanged(epoch));
            if(!current())return;
            if(!directFundMatches(data,intent))throw Error('Invalid saved acknowledgement');
            setPosted(data);setRequest(null);setForm(initial);setHistoryScheme(data.scheme);setHistoryRevision(n=>n+1);setNotice('Reviewed, settled paper execution confirmed. No broker order or real payment was submitted.');
            
        }catch(e){
            if(current()){
                
                const status=e.response?.status;
                setError(status===503?'Reviewed settlement evidence is unavailable or the outcome is unconfirmed. No new request ID has been generated.':
                    status===409?'The request conflicts with existing evidence. Inspect its saved outcome before proceeding.':
                    'The requested execution could not be confirmed. Inspect the saved request before any further action.');
            }
        }finally{if(current()){inFlight.current=null;setBusy(false);}}
    }
    function submit(e){
        e.preventDefault();if(inFlight.current||request)return;
        const id=globalThis.crypto?.randomUUID?.();
        const intent={...form,requestId:id};
        if(!validDirectFundRequest(intent)){setError('Enter a valid scheme and a positive exact amount. Purchases allow two decimals; redemptions allow six.');return;}
        if(!window.confirm('Apply this paper execution only if independently reviewed, already settled evidence is available?'))return;
        setRequest(intent);setLookup(id);apply(intent);
    }
    async function inspect(){
        if(inFlight.current)return;
        const key=request?.requestId??lookup;
        if(!validDirectFundKey(key)){setError('Enter a valid direct fund request ID.');return;}
        const controller=new AbortController();inFlight.current=controller;const epoch=currentSessionEpoch();const current=()=>!controller.signal.aborted&&epoch===currentSessionEpoch();setBusy(true);setError('');setNotice('');setPosted(null);
        try{
            const {data}=await api.get(root+'/requests/'+key,{signal:controller.signal});
            if(!current())return;
            if(!validDirectFundExecution(data)||data.requestId!==key||(request&&!directFundMatches(data,request)))throw Error('Invalid saved evidence');
            setPosted(data);setRequest(null);setForm(initial);setHistoryScheme(data.scheme);setHistoryRevision(n=>n+1);setNotice('Saved settled execution verified.');
            if(request)accountChanged(epoch);
        }catch(e){
            if(current())setError(e.response?.status===404?'No matching owned saved execution is visible. This does not establish that an in-flight request failed.':'Saved evidence is unavailable or inconsistent.');
        }finally{if(current()){inFlight.current=null;setBusy(false);}}
    }
    function replay(){
        if(!request||inFlight.current)return;
        if(window.confirm('Replay the identical request ID and amount? This is not a new investment request.'))apply(request);
    }
    return <section className="fund-execution-management" aria-labelledby="fund-execution-heading">
        <h2 id="fund-execution-heading">Paper mutual fund execution</h2>
        <p>Only independently reviewed, already settled cash and units can be applied. This screen does not obtain NAV quotes, submit pending orders, predict returns or move real money.</p>
        <form onSubmit={submit}>
            <label>Action<select value={form.action} disabled={busy||!!request} onChange={e=>setForm({...form,action:e.target.value,amount:''})}><option value="PURCHASE">Purchase using virtual INR</option><option value="REDEMPTION">Redeem settled units</option></select></label>
            <label>Reviewed scheme key<input required maxLength={100} value={form.scheme} disabled={busy||!!request} onChange={e=>setForm({...form,scheme:e.target.value})}/></label>
            <label>{form.action==='PURCHASE'?'Virtual purchase budget (INR)':'Units to redeem'}<input required inputMode="decimal" maxLength={20} value={form.amount} disabled={busy||!!request} onChange={e=>setForm({...form,amount:e.target.value})}/></label>
            <button type="submit" disabled={busy||!!request}>Confirm reviewed execution</button>
        </form>
        <section aria-label="Saved request recovery">
            <h3>Inspect an owned saved request</h3>
            <p>Keep the request ID to inspect its exact outcome, including after returning to this screen.</p>
            <label>Request ID<input maxLength={80} value={lookup} disabled={busy||!!request} onChange={e=>setLookup(e.target.value)}/></label>
            <button type="button" disabled={busy} onClick={inspect}>Inspect saved execution</button>
            {request&&<><p>Pending confirmation for request ID: {request.requestId}</p><button type="button" disabled={busy} onClick={replay}>Replay identical request</button></>}
        </section>
        {busy&&<p role="status">Checking saved settlement evidence…</p>}
        {error&&<p role="alert">{error}</p>}{notice&&<p role="status">{notice}</p>}
        {!request&&!busy&&<SavedFundExecutionHistory key={historyRevision} initialScheme={historyScheme}/>}
        {posted&&<section aria-label="Confirmed saved execution"><h3>Confirmed saved execution</h3>
            <dl>{[['Execution ID',posted.id],['Request ID',posted.requestId],['Scheme',posted.scheme],['Action',posted.action],['Requested',posted.requested],['Units',posted.units],['Gross INR',posted.gross],['Fees INR',posted.fees],['Settled cash '+(posted.action==='PURCHASE'?'paid':'received')+' INR',posted.cash],['Unused budget INR',posted.unusedBudget],['NAV date',posted.navDate],['Settlement date',posted.settlementDate]].map(([label,value])=><div key={label}><dt>{label}</dt><dd>{value}</dd></div>)}</dl>
        </section>}
    </section>;
}
