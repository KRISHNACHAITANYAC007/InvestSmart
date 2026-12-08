import {useEffect,useState} from 'react';
import api from '../api/api.js';
import {validListedPortfolio} from '../api/listedPortfolio.js';
import SavedListedResults from './SavedListedResults.js';
import {validFundPortfolio} from '../api/fundPortfolio.js';
import SavedFundResults from './SavedFundResults.js';
import {validSavedCombinedPortfolio,savedCombinedPageCount} from '../api/savedCombinedPortfolio.js';
import SavedCombinedResults from './SavedCombinedResults.js';

const views={
    combined:{endpoint:'/portfolio/saved-combined',title:'Combined saved investments',validate:validSavedCombinedPortfolio,Results:SavedCombinedResults},
    listed:{endpoint:'/portfolio/saved-listed',title:'Saved ETF and bond holdings',validate:validListedPortfolio,Results:SavedListedResults},
    funds:{endpoint:'/portfolio/saved-funds',title:'Saved mutual fund and SIP holdings',validate:validFundPortfolio,Results:SavedFundResults},
};

export default function SavedListedPortfolio({kind='listed'}){
    const view=views[kind];
    const Results=view.Results;
    const [request,setRequest]=useState(0),[data,setData]=useState(null),[busy,setBusy]=useState(true),[error,setError]=useState(''),[page,setPage]=useState(0);
    useEffect(()=>{
        const controller=new AbortController();
        api.get(view.endpoint,{signal:controller.signal}).then(({data})=>{
            if(controller.signal.aborted)return;
            if(!view.validate(data))throw Error('Invalid saved portfolio response');
            setData(data);
        }).catch(failure=>{
            if(controller.signal.aborted)return;
            setError(failure.response?.status===429?'Too many requests. Try again later.':failure.response?.status===423?'Unlock your session before reading saved holdings.':'Saved investment evidence is unavailable.');
        }).finally(()=>{if(!controller.signal.aborted)setBusy(false);});
        return ()=>controller.abort();
    },[request,view]);
    function refresh(){setData(null);setPage(0);setError('');setBusy(true);setRequest(n=>n+1);}
    const pages=kind==='combined'?savedCombinedPageCount(data):Math.ceil((data?.positions.length??0)/5);
    return <section aria-labelledby="saved-listed-title">
        <h2 id="saved-listed-title">{view.title}</h2>
        {kind==='funds'&&<p>Posted SIP purchases are included in mutual fund units once; future scheduled purchases are not holdings.</p>}
        <p>Educational paper investments from saved reconciled records only. No live price, current value, average cost or profit is inferred. Do not add these figures to the existing portfolio totals.</p>
        <button type="button" className="ui-button" disabled={busy} onClick={refresh}>Reload saved evidence</button>
        {busy&&<p role="status">Reading saved investment evidence…</p>}
        {error&&<p role="alert">{error}</p>}
        {data&&<Results data={data} page={page}/>}
        {pages>1&&<nav aria-label="Saved investment pages"><button type="button" disabled={page===0} onClick={()=>setPage(p=>p-1)}>Previous</button><span> Page {page+1} of {pages} </span><button type="button" disabled={page+1>=pages} onClick={()=>setPage(p=>p+1)}>Next</button></nav>}
    </section>;
}
