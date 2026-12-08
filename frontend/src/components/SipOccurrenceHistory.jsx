import {useEffect,useState} from 'react';
import api from '../api/api.js';
import {sipOccurrencePageSize,validSipOccurrencePage} from '../api/sipSchedule.js';

const root='/investments/sip-schedules';
const failure=v=>v===400?'Saved request rejected':v===409?'Saved conflict':v===503?'Reviewed evidence unavailable':'No recorded failure';
export default function SipOccurrenceHistory({schedule}){
    const [before,setBefore]=useState(null),[version,setVersion]=useState(0),[page,setPage]=useState(null),[busy,setBusy]=useState(true),[error,setError]=useState('');
    useEffect(()=>{
        const controller=new AbortController();
        api.get(root+'/'+encodeURIComponent(schedule.id)+'/occurrences',{params:{limit:sipOccurrencePageSize,...(before?{before}:{})},signal:controller.signal})
            .then(({data})=>{
                if(controller.signal.aborted)return;
                if(!validSipOccurrencePage(data,schedule.id,before)||data.occurrences.some(row=>row.scheme!==schedule.scheme))throw Error('Invalid occurrence history');
                setPage(data);
            }).catch(()=>{if(!controller.signal.aborted){setPage(null);setError('Saved SIP occurrence evidence is unavailable.');}})
            .finally(()=>{if(!controller.signal.aborted)setBusy(false);});
        return ()=>controller.abort();
    },[schedule.id,schedule.scheme,before,version]);
    function load(cursor=null){setPage(null);setBusy(true);setError('');setBefore(cursor);setVersion(v=>v+1);}
    return <section aria-label="Saved SIP occurrences">
        <h3>Saved occurrence history</h3>
        <p>Only recorded occurrences are shown. A missing date is not proof of execution or a missed payment. No catch-up investment is requested.</p>
        <button type="button" disabled={busy} onClick={()=>load()}>Reload occurrence history</button>
        {busy&&<p role="status">Reading saved occurrences…</p>}{error&&<p role="alert">{error}</p>}
        {page&&(page.occurrences.length===0?<p>No saved occurrences on this page.</p>:<div className="sip-occurrence-scroll" tabIndex={0} role="region" aria-label="Saved occurrence table">
            <table><caption>Recorded SIP outcomes</caption><thead><tr>{['Due date','Amount (INR)','State','Reviewed NAV date','Saved failure','Request ID','Fund execution ID'].map(x=><th key={x} scope="col">{x}</th>)}</tr></thead>
            <tbody>{page.occurrences.map(row=><tr key={row.due}><th scope="row">{row.due}</th><td>₹{row.amount}</td><td>{row.status}</td><td>{row.navDate}</td><td>{failure(row.lastFailure)}</td><td>{row.requestId}</td><td>{row.fundId??'Not posted'}</td></tr>)}</tbody></table>
        </div>)}
        {page&&<nav aria-label="SIP occurrence pages"><button type="button" disabled={busy||!before} onClick={()=>load()}>First page</button><button type="button" disabled={busy||!page.nextCursor} onClick={()=>load(page.nextCursor)}>Older occurrences</button></nav>}
    </section>;
}
