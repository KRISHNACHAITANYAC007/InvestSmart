import {useEffect,useRef,useState} from 'react';
import api from '../api/api.js';
import {validSipScheme} from '../api/sipSchedule.js';
import {validFundHistoryPage,fundHistoryPageSize} from '../api/fundExecution.js';

const root='/investments/fund-executions';
export default function SavedFundExecutionHistory({initialScheme=''}){
    const [scheme,setScheme]=useState(initialScheme),[loadedScheme,setLoadedScheme]=useState(''),[offset,setOffset]=useState(0);
    const [page,setPage]=useState(null),[busy,setBusy]=useState(false),[error,setError]=useState('');
    const active=useRef(null);
    useEffect(()=>()=>active.current?.abort(),[]);
    async function load(key,start){
        if(!validSipScheme(key)||!Number.isInteger(start)||start<0||start>10000){setError('Enter a valid scheme key.');return;}
        active.current?.abort();const controller=new AbortController();active.current=controller;
        setBusy(true);setPage(null);setError('');
        try{
            const {data}=await api.get(root,{params:{scheme:key,offset:start,limit:fundHistoryPageSize},signal:controller.signal});
            if(controller.signal.aborted)return;
            if(!validFundHistoryPage(data,key))throw Error('Invalid saved fund history');
            setLoadedScheme(key);setOffset(start);setPage(data);
        }catch{if(!controller.signal.aborted)setError('Saved fund history is unavailable or inconsistent.');}
        finally{if(!controller.signal.aborted){active.current=null;setBusy(false);}}
    }
    return <section aria-labelledby="fund-history-heading">
        <h3 id="fund-history-heading">Saved fund execution history</h3>
        <p>Read reconciled, settled executions for one owned scheme. This is not a current valuation or a complete account report. Pages can change when new executions post; reload the first page to refresh.</p>
        <form onSubmit={e=>{e.preventDefault();load(scheme,0);}}>
            <label>Scheme key for history<input required maxLength={100} disabled={busy} value={scheme} onChange={e=>{setScheme(e.target.value);setPage(null);setError('');}}/></label>
            <button type="submit" disabled={busy}>Load saved history</button>
        </form>
        {busy&&<p role="status">Loading saved execution history…</p>}
        {error&&<p role="alert">{error}</p>}
        {page&&<>
            <p>Scheme: {loadedScheme} · Page {Math.floor(offset/fundHistoryPageSize)+1}</p>
            {!page.executions.length?<p>No saved executions on this page.</p>:<div style={{overflowX:'auto'}} tabIndex={0} role="region" aria-label="Saved fund executions table">
                <table><caption>Owned settled fund executions</caption><thead><tr>{['Origin','Action','Request ID','Units','Gross INR','Fees INR','Settled cash INR','NAV date','Settlement date'].map(label=><th key={label} scope="col">{label}</th>)}</tr></thead>
                <tbody>{page.executions.map(row=><tr key={row.id}><td>{row.requestId.startsWith('sip-')?'SIP':'Direct'}</td><td>{row.action}</td><th scope="row">{row.requestId}</th><td>{row.units}</td><td>{row.gross}</td><td>{row.fees}</td><td>{row.cash}</td><td>{row.navDate}</td><td>{row.settlementDate}</td></tr>)}</tbody></table>
            </div>}
            <nav aria-label="Saved execution history pages">
                <button type="button" disabled={busy||offset===0} onClick={()=>load(loadedScheme,Math.max(0,offset-fundHistoryPageSize))}>Previous page</button>
                <button type="button" disabled={busy||!page.hasMore||offset+fundHistoryPageSize>10000} onClick={()=>load(loadedScheme,offset+fundHistoryPageSize)}>Next page</button>
            </nav>
        </>}
    </section>;
}
