import {useEffect,useRef,useState} from 'react';
import api from '../api/api.js';
import {currentSessionEpoch,publishAccountChange} from '../context/sessionLifetime.js';
import {futuresOpeningPath,validOpeningKey,validFuturesOpeningIntent,validFuturesOpening} from '../api/futuresOpeningContract.js';
import {optionOpeningPath,validOptionKind,validOptionOpeningIntent,validOptionOpening} from '../api/optionOpeningContract.js';
import {reportMoney} from '../api/reportPresentation.js';

// Keep submitted financial writes alive across route changes, but retire obsolete UI reads.
const accountChanged=epoch=>publishAccountChange(epoch,()=>window.dispatchEvent(new Event('investsmart-account-changed')));

export default function FuturesOpeningForm({onConfirmed,onUnconfirmed,disabled=false,options=false}){
    const [key,setKey]=useState(''),[contractKey,setContractKey]=useState(''),[side,setSide]=useState('LONG'),[optionKind,setOptionKind]=useState('SECURED_PUT'),[units,setUnits]=useState('');
    const [pending,setPending]=useState(null),[result,setResult]=useState(null),[busy,setBusy]=useState(false),[message,setMessage]=useState('');
    const active=useRef(null);
    useEffect(()=>()=>active.current?.abort(),[]);
    const intent=options?{requestId:key,contractKey,kind:optionKind,units}:{requestId:key,contractKey,side,units};
    const path=options?optionOpeningPath:futuresOpeningPath;
    const validIntent=options?validOptionOpeningIntent:validFuturesOpeningIntent;
    function generate(){
        if(disabled||pending||active.current)return;
        setKey(crypto.randomUUID());setResult(null);setMessage('');
    }
    async function perform(write){
        if(disabled||active.current)return;
        const request=pending??intent,requestKey=request.requestId;
        if(!validOpeningKey(requestKey)||(options&&!validOptionKind(request.kind))||(write&&!validIntent(request)))return;
        if(write&&!window.confirm('Request this paper opening for '+request.units+' units of '+request.contractKey+' ('+(request.kind??request.side)+')? Keep request ID '+requestKey+' for recovery. No live order is sent.'))return;
        const controller=new AbortController();active.current=controller;const epoch=currentSessionEpoch();const current=()=>!controller.signal.aborted&&epoch===currentSessionEpoch();
        if(write)setPending(request);
        setBusy(true);setMessage('');setResult(null);
        try{
            const {data}=write?await api.post(path,request,{timeout:20000}).finally(()=>accountChanged(epoch)):
                await api.get(path+(options?'/'+encodeURIComponent(request.kind):'')+'/'+encodeURIComponent(requestKey),{signal:controller.signal,timeout:20000});
            if(!current())return;
            if(!(options?validOptionOpening(data,requestKey,request.kind,write||pending?request:null):validFuturesOpening(data,requestKey,write||pending?request:null)))throw Error('Unconfirmed opening');
            setResult(data);setPending(null);
            setMessage('Saved paper opening reconciled. Review current position state below.');
            onConfirmed();
            if(!write&&pending)accountChanged(epoch);
        }catch(e){
            if(!current())return;
            if(write)onUnconfirmed?.();
            setMessage(!write&&e.response?.status===404?'No saved opening was found for this request. This does not prove that an earlier request cannot still finish.':
                'Opening outcome is unavailable or unconfirmed. Keep the same request ID; inspect or explicitly retry identical intent. No automatic retry was sent.');
        }finally{
            if(active.current===controller)active.current=null;
            if(current())setBusy(false);
        }
    }
    return <section aria-label={options?"Paper secured option opening":"Paper futures opening"} className="saved-derivative-detail">
        <h3>Request reviewed paper {options?'secured option':'futures'} opening</h3>
        <p>Only independently reviewed server evidence can open a paper position. This form accepts no price, margin or execution evidence. Save the request ID before submitting.</p>
        <form onSubmit={e=>{e.preventDefault();void perform(true);}}>
            <label>Request ID <input value={key} onChange={e=>{setKey(e.target.value);setResult(null);}} maxLength={80} disabled={busy||!!pending||disabled}/></label>
            <button type="button" onClick={generate} disabled={busy||!!pending||disabled}>Generate new request ID</button>
            <label>Contract key <input value={contractKey} onChange={e=>setContractKey(e.target.value)} maxLength={37} placeholder="NSE_FO|12345" disabled={busy||!!pending||disabled}/></label>
            {options?<label>Secured kind <select value={optionKind} onChange={e=>{setOptionKind(e.target.value);setResult(null);}} disabled={busy||!!pending||disabled}><option value="SECURED_PUT">Cash-secured put</option><option value="COVERED_CALL">Covered call</option></select></label>:
            <label>Side <select value={side} onChange={e=>setSide(e.target.value)} disabled={busy||!!pending||disabled}><option>LONG</option><option>SHORT</option></select></label>}
            <label>Units <input value={units} onChange={e=>setUnits(e.target.value)} inputMode="numeric" maxLength={7} disabled={busy||!!pending||disabled}/></label>
            <button type="submit" disabled={busy||disabled||!!result||!validIntent(pending??intent)}>{pending?'Retry identical request':'Request paper opening'}</button>
            <button type="button" disabled={busy||disabled||!validOpeningKey(key)} onClick={()=>void perform(false)}>Inspect saved request</button>
        </form>
        {busy&&<p role="status">Checking saved paper evidence…</p>}
        {message&&<p role="status">{message}</p>}
        {result&&(options?<dl>
            <dt>Position ID</dt><dd>{result.position.id}</dd><dt>State</dt><dd>{result.position.state}</dd>
            <dt>Opened date</dt><dd>{result.openedDate}</dd><dt>Gross premium (restricted on opening)</dt><dd>{reportMoney(result.position.grossPremium)}</dd>
            <dt>Original cash collateral</dt><dd>{reportMoney(result.position.originalCashCollateral)}</dd><dt>Outstanding shares pledged</dt><dd>{result.position.outstandingShareCollateral}</dd><dt>Opening fee</dt><dd>{reportMoney(result.position.openingFee)}</dd>
        </dl>:<dl>
            <dt>Position ID</dt><dd>{result.detail.position.id}</dd><dt>State</dt><dd>{result.detail.position.state}</dd>
            <dt>Opened date</dt><dd>{result.openedDate}</dd><dt>Entry price</dt><dd>{reportMoney(result.entryPrice)}</dd>
            <dt>Initial margin</dt><dd>{reportMoney(result.initialMargin)}</dd><dt>Opening fee</dt><dd>{reportMoney(result.openingFee)}</dd>
        </dl>)}
    </section>;
}
