import {useEffect,useState} from 'react';
import api from '../api/api.js';
import {validListedPortfolio} from '../api/listedPortfolio.js';
import SavedListedResults from './SavedListedResults.js';

export default function SavedListedPortfolio(){
    const [request,setRequest]=useState(0),[data,setData]=useState(null),[busy,setBusy]=useState(true),[error,setError]=useState(''),[page,setPage]=useState(0);
    useEffect(()=>{
        const controller=new AbortController();
        api.get('/portfolio/saved-listed',{signal:controller.signal}).then(({data})=>{
            if(controller.signal.aborted)return;
            if(!validListedPortfolio(data))throw Error('Invalid saved portfolio response');
            setData(data);
        }).catch(failure=>{
            if(controller.signal.aborted)return;
            setError(failure.response?.status===429?'Too many requests. Try again later.':failure.response?.status===423?'Unlock your session before reading saved holdings.':'Saved ETF and bond evidence is unavailable.');
        }).finally(()=>{if(!controller.signal.aborted)setBusy(false);});
        return ()=>controller.abort();
    },[request]);
    function refresh(){setData(null);setPage(0);setError('');setBusy(true);setRequest(n=>n+1);}
    const pages=Math.ceil((data?.positions.length??0)/5);
    return <section aria-labelledby="saved-listed-title">
        <h2 id="saved-listed-title">Saved ETF and bond holdings</h2>
        <p>Educational paper investments from saved reconciled records only. No live price, current value, average cost or profit is inferred. Do not add these figures to the existing portfolio totals.</p>
        <button type="button" className="ui-button" disabled={busy} onClick={refresh}>Reload saved evidence</button>
        {busy&&<p role="status">Reading saved investment evidence…</p>}
        {error&&<p role="alert">{error}</p>}
        {data&&<SavedListedResults data={data} page={page}/>}
        {pages>1&&<nav aria-label="Saved investment pages"><button type="button" disabled={page===0} onClick={()=>setPage(p=>p-1)}>Previous</button><span> Page {page+1} of {pages} </span><button type="button" disabled={page+1>=pages} onClick={()=>setPage(p=>p+1)}>Next</button></nav>}
    </section>;
}
