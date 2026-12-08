import {useEffect,useRef,useState} from 'react';
import api from '../api/api.js';
import {validSipId,validSipScheme,validSipAmount,validSipDate,validSipView,validSipPage,sipMutationMatches,sipPageSize,sipRecoveryRequest} from '../api/sipSchedule.js';
import './SipManagement.css';
import SipOccurrenceHistory from './SipOccurrenceHistory.jsx';

const root='/investments/sip-schedules';
const empty={scheme:'',amount:'',due:''};
export default function SipManagement(){
    const [page,setPage]=useState(null),[after,setAfter]=useState(null),[refresh,setRefresh]=useState(0);
    const [selected,setSelected]=useState(null),[form,setForm]=useState(empty);
    const [busy,setBusy]=useState(true),[working,setWorking]=useState(false),[error,setError]=useState(''),[notice,setNotice]=useState('');
    const [uncertain,setUncertain]=useState(null);
    const [creationId,setCreationId]=useState(''),[lookupId,setLookupId]=useState('');
    const mutation=useRef(null);
    useEffect(()=>{
        const controller=new AbortController();
        api.get(root,{params:{limit:sipPageSize,...(after?{after}:{})},signal:controller.signal}).then(({data})=>{
            if(controller.signal.aborted)return;
            if(!validSipPage(data,after))throw Error('Invalid SIP page');
            setPage(data);
        }).catch(()=>{if(!controller.signal.aborted){setPage(null);setError('Saved SIP schedules are unavailable.');}}).finally(()=>{if(!controller.signal.aborted)setBusy(false);});
        return ()=>controller.abort();
    },[after,refresh]);
    useEffect(()=>()=>mutation.current?.abort(),[]);
    function reload(cursor=null){
        setBusy(true);setPage(null);setSelected(null);setForm(empty);setCreationId('');setError('');setAfter(cursor);setRefresh(n=>n+1);
    }
    function choose(row){
        setSelected(row);setForm({scheme:row.scheme,amount:row.amount,due:row.nextDue??''});setError('');setNotice('');
    }
    async function submit(operation){
        if(mutation.current||uncertain||busy)return;
        if(operation!=='cancel'&&(!validSipScheme(form.scheme)||!validSipAmount(form.amount)||!validSipDate(form.due))){
            setError('Enter a scheme key, a positive exact amount (up to two decimals), and a valid date.');return;
        }
        const prior=selected;
        if(operation!=='create'&&!prior?.active)return;
        const id=operation==='create'?creationId:prior.id;
        if(!validSipId(id)){setError('Generate or enter the original schedule ID first.');return;}
        if(!window.confirm((operation==='cancel'?'Cancel this paper SIP schedule?':'Save this paper SIP schedule intent?')+' Keep schedule ID '+id+' for recovery. No investment execution is requested.'))return;
        const body=operation==='create'?{id,scheme:form.scheme,amount:form.amount,firstDue:form.due}:operation==='revise'?{revision:prior.revision,amount:form.amount,nextDue:form.due}:{revision:prior.revision};
        const request=sipRecoveryRequest({id,operation,body,prior});if(!request){setError('Invalid schedule intent.');return;}
        const controller=new AbortController();mutation.current=controller;setWorking(true);setError('');setNotice('');
        try{
            const {data}=await api.post(request.path,request.body,{signal:controller.signal,timeout:20000});
            if(controller.signal.aborted)return;
            if(!sipMutationMatches(data,operation,body,prior))throw Error('Invalid acknowledgement');
            reload();setNotice('Paper schedule '+(operation==='cancel'?'cancelled':'saved')+'. No investment execution was requested.');
        }catch(e){
            if(!controller.signal.aborted){
                if([400,401,403,404,409,415,423,429].includes(e.response?.status)){
                    setError('Schedule request rejected. Refresh saved schedules before making another change.');setPage(null);setSelected(null);setForm(empty);setBusy(true);setRefresh(n=>n+1);
                }else{
                    setUncertain({id,operation,body,prior});setPage(null);setSelected(null);setForm(empty);setError('The outcome is uncertain. Inspect the exact schedule before taking further action. Do not submit a duplicate.');
                }
            }
        }finally{if(!controller.signal.aborted){mutation.current=null;setWorking(false);}}
    }
    async function inspectUncertain(){
        if(!uncertain||mutation.current)return;
        const controller=new AbortController();mutation.current=controller;setWorking(true);setError('');
        try{
            const {data}=await api.get(root+'/'+uncertain.id,{signal:controller.signal});
            if(controller.signal.aborted)return;
            if(!validSipView(data)||data.id!==uncertain.id)throw Error('Invalid schedule');
            if(!sipMutationMatches(data,uncertain.operation,uncertain.body,uncertain.prior)){
                setError('The saved schedule does not confirm the requested change. Further changes remain blocked in this view.');return;
            }
            setUncertain(null);reload();setNotice('The saved schedule confirms the requested change.');
        }catch{if(!controller.signal.aborted)setError('The exact outcome is still unconfirmed. No automatic retry has been made.');}
        finally{if(!controller.signal.aborted){mutation.current=null;setWorking(false);}}
    }
    async function retryUncertain(){
        if(!uncertain||mutation.current)return;
        const intent=uncertain,request=sipRecoveryRequest(intent);
        if(!request||!window.confirm('Retry the identical saved request for schedule '+intent.id+'? No new schedule ID or different revision will be submitted.'))return;
        const controller=new AbortController();mutation.current=controller;setWorking(true);setError('');
        try{
            const {data}=await api.post(request.path,request.body,{signal:controller.signal,timeout:20000});
            if(controller.signal.aborted)return;
            if(!sipMutationMatches(data,intent.operation,intent.body,intent.prior))throw Error('Invalid retry acknowledgement');
            setUncertain(null);reload();setNotice('The identical request returned a matching saved schedule.');
        }catch{if(!controller.signal.aborted)setError('Retry did not confirm the outcome. Inspect the same schedule; no other change has been submitted.');}
        finally{if(mutation.current===controller)mutation.current=null;if(!controller.signal.aborted)setWorking(false);}
    }
    async function lookupSaved(){
        if(mutation.current||uncertain||!validSipId(lookupId))return;
        const id=lookupId,controller=new AbortController();mutation.current=controller;setWorking(true);setError('');setNotice('');
        try{
            const {data}=await api.get(root+'/'+id,{signal:controller.signal,timeout:20000});
            if(controller.signal.aborted)return;
            if(!validSipView(data)||data.id!==id)throw Error('Invalid schedule identity');
            choose(data);setNotice('Saved schedule loaded. This read does not confirm any earlier change unless the saved fields match the original intent.');
        }catch{if(!controller.signal.aborted){setSelected(null);setForm(empty);setError('Saved schedule unavailable. A missing record does not prove an earlier request cannot finish.');}}
        finally{if(mutation.current===controller)mutation.current=null;if(!controller.signal.aborted)setWorking(false);}
    }
    const locked=busy||working||!!uncertain||!page;
    return <section className="sip-management" aria-labelledby="sip-heading">
        <h2 id="sip-heading">Paper SIP schedules</h2>
        <p>Manage schedule intent only. No live NAV, investment execution, automatic recurrence or payment is provided by this screen.</p>
        <button type="button" disabled={working||!!uncertain} onClick={()=>reload()}>Refresh schedules</button>
        {busy&&<p role="status">Loading saved schedules…</p>}
        {error&&<p role="alert">{error}</p>}{notice&&<p role="status">{notice}</p>}
        {uncertain&&<div><p>Request schedule ID: {uncertain.id}</p><button type="button" disabled={working} onClick={inspectUncertain}>Inspect exact saved outcome</button><button type="button" disabled={working} onClick={retryUncertain}>Retry identical request</button></div>}
        <label>Find saved schedule by ID<input value={lookupId} maxLength={36} disabled={working||!!uncertain||busy||!page} onChange={e=>setLookupId(e.target.value)}/></label>
        <button type="button" disabled={working||!!uncertain||busy||!page||!validSipId(lookupId)} onClick={lookupSaved}>Inspect schedule ID</button>
        {page&&<>
            {!page.schedules.length?<p>No schedules on this page.</p>:<ul className="sip-rows">{page.schedules.map(row=><li key={row.id}><button type="button" disabled={locked} aria-pressed={selected?.id===row.id} onClick={()=>choose(row)}>{row.scheme} — ₹{row.amount} — {row.active?'Active':'Inactive'}</button><span>Next due: {row.nextDue??'None'} · Revision {row.revision}</span></li>)}</ul>}
            <nav aria-label="SIP schedule pages"><button type="button" disabled={locked||!after} onClick={()=>reload()}>First page</button><button type="button" disabled={locked||!page.nextCursor} onClick={()=>reload(page.nextCursor)}>Next page</button></nav>
            <button type="button" disabled={locked} onClick={()=>{setSelected(null);setForm(empty);setCreationId('');setNotice('');setError('');}}>New schedule</button>
            {selected&&<SipOccurrenceHistory key={selected.id+':'+selected.revision} schedule={selected}/>}
            {selected&&!selected.active?<p>Inactive schedule; management actions are unavailable.</p>:<form onSubmit={e=>{e.preventDefault();submit(selected?'revise':'create');}}>
                <h3>{selected?'Revise selected schedule':'Create schedule'}</h3>
                {!selected&&<><label>Schedule ID (keep for recovery)<input required maxLength={36} value={creationId} disabled={locked} onChange={e=>setCreationId(e.target.value)}/></label><button type="button" disabled={locked} onClick={()=>{const id=globalThis.crypto?.randomUUID?.();if(validSipId(id))setCreationId(id);else setError('Secure identifier generation is unavailable.');}}>Generate new ID</button></>}
                <label>Scheme key<input required maxLength={100} value={form.scheme} disabled={locked||!!selected} onChange={e=>setForm({...form,scheme:e.target.value})}/></label>
                <label>Virtual amount (INR)<input required inputMode="decimal" maxLength={20} value={form.amount} disabled={locked} onChange={e=>setForm({...form,amount:e.target.value})}/></label>
                <label>{selected?'Next due date':'First due date'}<input required type="date" value={form.due} disabled={locked} onChange={e=>setForm({...form,due:e.target.value})}/></label>
                <button type="submit" disabled={locked||(!selected&&!validSipId(creationId))}>{selected?'Confirm revision':'Confirm creation'}</button>
                {selected&&<button type="button" disabled={locked} onClick={()=>submit('cancel')}>Cancel schedule</button>}
            </form>}
        </>}
        {working&&<p role="status">Checking schedule request…</p>}
    </section>;
}
