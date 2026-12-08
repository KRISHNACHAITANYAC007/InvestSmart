import {useEffect,useRef,useState} from 'react';
import api from '../api/api.js';
import {currentSessionEpoch,publishAccountChange} from '../context/sessionLifetime.js';
import {validSavedDerivativePage,validSavedFutureDetail,validSavedOption,savedDerivativeDetailPath,savedDerivativePageSize,sameSavedDerivativeIdentity} from '../api/savedDerivativeContract.js';
import {reportMoney} from '../api/reportPresentation.js';
import './SavedDerivativeHistory.css';
import FuturesOpeningForm from './FuturesOpeningForm.jsx';

// Keep submitted financial writes alive across route changes, but retire obsolete UI reads.
const accountChanged=epoch=>publishAccountChange(epoch,()=>window.dispatchEvent(new Event('investsmart-account-changed')));

const root='/portfolio/saved-derivatives';
const openingEnabled=import.meta.env.VITE_FUTURES_OPENING_ENABLED==='true';
const optionOpeningEnabled=import.meta.env.VITE_OPTION_OPENING_ENABLED==='true';
const closureEnabled=import.meta.env.VITE_DERIVATIVE_CLOSURE_ENABLED==='true';
const money=v=>v===null?'Not applicable':reportMoney(v);
const message=e=>e.response?.status===429?'Too many requests. Try again later.':e.response?.status===423?'Unlock your session before continuing.':'Saved derivative evidence is unavailable.';
function Amounts({items}){
    return <dl className="saved-derivative-amounts">{items.map(([label,value])=><div key={label}><dt>{label}</dt><dd>{money(value)}</dd></div>)}</dl>;
}
function FuturesDetail({detail}){
    const [markPage,setMarkPage]=useState(0);
    const size=20;
    return <>
        <p>{detail.limitation}</p>
        {detail.position.state==='MARGIN_DEFICIT'&&<p role="status">Saved margin deficit. Automatic liquidation is unsupported; this position remains subject to reviewed posted settlement or authorized full paper closure. No liquidation price or date is inferred.</p>}
        <Amounts items={ [['Reserved margin',detail.position.reservedMargin],['Posted variation',detail.position.postedVariation],['Recorded fees',detail.position.recordedFees],['Posted variation less fees',detail.position.postedVariationLessFees]] }/>
        <h4>Saved daily marks</h4>
        {!detail.marks.length?<p>No saved daily marks.</p>:<>
            <div className="saved-derivative-scroll" tabIndex={0} role="region" aria-label="Saved daily marks"><table><caption>Recorded daily settlement evidence</caption><thead><tr>{['Date','Price','Variation','Fee','Margin after','State'].map(t=><th key={t} scope="col">{t}</th>)}</tr></thead><tbody>
                {detail.marks.slice(markPage*size,(markPage+1)*size).map(m=><tr key={m.date}><th scope="row">{m.date}</th><td>{money(m.price)}</td><td>{money(m.variation)}</td><td>{money(m.fee)}</td><td>{money(m.marginAfter)}</td><td>{m.state}</td></tr>)}
            </tbody></table></div>
            <nav aria-label="Daily marks pages"><button type="button" disabled={!markPage} onClick={()=>setMarkPage(p=>p-1)}>Previous marks</button><span>Page {markPage+1} of {Math.ceil(detail.marks.length/size)}</span><button type="button" disabled={(markPage+1)*size>=detail.marks.length} onClick={()=>setMarkPage(p=>p+1)}>Next marks</button></nav>
        </>}
        {detail.closure&&<><h4>Recorded early closure — {detail.closure.date}</h4><Amounts items={ [['Closure price',detail.closure.price],['Closure variation',detail.closure.variation],['Closure fee',detail.closure.fee],['Margin released',detail.closure.marginReleased]] }/></>}
    </>;
}
function OptionDetail({position:p}){
    return <>
        <p>{p.kind==='COVERED_CALL'?'Covered call':'Cash-secured put'} · deliverable {p.deliverableKey}</p>
        <Amounts items={ [['Strike',p.strike],['Gross premium',p.grossPremium],['Opening fee',p.openingFee],['Original cash collateral',p.originalCashCollateral],['Outstanding cash collateral',p.outstandingCashCollateral]] }/>
        <p>Outstanding share collateral: {p.outstandingShareCollateral}</p>
        {p.state!=='OPEN'&&<><h4>Recorded terminal evidence — {p.terminalDate}</h4><Amounts items={ [['Terminal fee',p.terminalFee],['Buyback cost',p.buybackCost],['Collateral spent',p.collateralSpent],['Collateral released',p.collateralReleased],['Additional payment',p.additionalPaid],['Assignment notional',p.assignmentNotional],['Assignment cash received',p.assignmentCashReceived],['Net option P&L (non-assignment)',p.netOptionPnl],['Assignment net premium (not total P&L)',p.assignmentNetPremium]] }/>
        <p>Shares released: {p.sharesReleased} · delivered: {p.sharesDelivered} · received: {p.sharesReceived}</p></>}
    </>;
}
export default function SavedDerivativeHistory({kind}){
    return <DerivativeHistory key={kind} kind={kind}/>;
}
function DerivativeHistory({kind}){
    const futures=kind==='futures';
    const [offset,setOffset]=useState(0),[revision,setRevision]=useState(0),[rows,setRows]=useState(null),[busy,setBusy]=useState(true),[error,setError]=useState('');
    const [selected,setSelected]=useState(null),[detail,setDetail]=useState(null),[detailBusy,setDetailBusy]=useState(false),[detailError,setDetailError]=useState('');
    const [closing,setClosing]=useState(false),[notice,setNotice]=useState('');
    const detailRequest=useRef(null),closeRequest=useRef(null),uncertainClosure=useRef(null);
    useEffect(()=>{
        const controller=new AbortController();
        api.get(root+'/'+kind,{params:{limit:savedDerivativePageSize,offset},signal:controller.signal}).then(({data})=>{
            if(controller.signal.aborted)return;
            if(!validSavedDerivativePage(data,kind))throw Error('Invalid saved derivative response');
            setRows(data);
        }).catch(e=>{if(!controller.signal.aborted){setRows(null);setError(message(e));}}).finally(()=>{if(!controller.signal.aborted)setBusy(false);});
        return ()=>controller.abort();
    },[kind,offset,revision]);
    useEffect(()=>()=>{detailRequest.current?.abort();closeRequest.current?.abort();},[]);
    function refresh(page=offset){
        detailRequest.current?.abort();
        setSelected(null);setDetail(null);setDetailBusy(false);setDetailError('');setNotice('');
        setRows(null);setBusy(true);setError('');setOffset(page);setRevision(v=>v+1);
    }
    function validDetail(data,row){
        if(futures)return validSavedFutureDetail(data,row.id)&&sameSavedDerivativeIdentity(data.position,row);
        return validSavedOption(data)&&sameSavedDerivativeIdentity(data,row);
    }
    async function inspect(row){
        if(closeRequest.current)return;
        detailRequest.current?.abort();
        const controller=new AbortController();detailRequest.current=controller;const epoch=currentSessionEpoch();const current=()=>!controller.signal.aborted&&epoch===currentSessionEpoch();
        setSelected(row);setDetail(null);setDetailError('');setDetailBusy(true);setNotice('');
        try{
            const {data}=await api.get(savedDerivativeDetailPath(kind,row),{signal:controller.signal});
            if(!current())return;
            if(!validDetail(data,row))throw Error('Invalid selected derivative');
            setDetail(data);
            const inspected=futures?data.position:data;
            if(uncertainClosure.current&&sameSavedDerivativeIdentity(inspected,uncertainClosure.current)&&inspected.state===(futures?'CLOSED':'BOUGHT_BACK')){
                uncertainClosure.current=null;
                accountChanged(epoch);
            }
        }catch(e){if(current())setDetailError(message(e));}
        finally{if(current())setDetailBusy(false);if(detailRequest.current===controller)detailRequest.current=null;}
    }
    const position=detail?(futures?detail.position:detail):null;
    const canClose=position&&(futures?['OPEN','MARGIN_DEFICIT'].includes(position.state):position.state==='OPEN');
    async function closePosition(){
        if(!closureEnabled||!canClose||closeRequest.current||!selected)return;
        if(!window.confirm('Request a full paper position closure? Only reviewed execution evidence can complete this simulated transaction.'))return;
        const controller=new AbortController();closeRequest.current=controller;const epoch=currentSessionEpoch();const current=()=>!controller.signal.aborted&&epoch===currentSessionEpoch();
        setClosing(true);setNotice('');setDetailError('');
        try{
            const {data}=await api.post(savedDerivativeDetailPath(kind,selected)+'/close',undefined,{timeout:20000}).finally(()=>accountChanged(epoch));
            if(!current())return;
            const terminal=futures?data?.position:data;
            if(!validDetail(data,selected)||terminal.state!==(futures?'CLOSED':'BOUGHT_BACK'))throw Error('Closure outcome not reconciled');
            uncertainClosure.current=null;setDetail(data);setRows(old=>old?.map(row=>sameSavedDerivativeIdentity(row,selected)?terminal:row)??null);
            setNotice('Saved terminal evidence confirmed. Reload your portfolio to review any other balances.');
            
        }catch{
            if(current()){
                uncertainClosure.current=selected;setDetail(null);setRows(null);
                setDetailError('Closure was not confirmed. Reload saved evidence before any further request; no automatic retry was sent.');
                
            }
        }finally{if(closeRequest.current===controller)closeRequest.current=null;if(current())setClosing(false);}
    }
    return <section className="saved-derivative-history" aria-labelledby="saved-derivative-title">
        <h2 id="saved-derivative-title">{futures?'Saved futures positions':'Saved secured options'}</h2>
        <p>Paper-money lifecycle evidence only. No live quote, current valuation or unsupported profit is inferred.</p>
        {futures&&openingEnabled&&<FuturesOpeningForm key="futures" disabled={closing} onConfirmed={()=>refresh(0)} onUnconfirmed={()=>refresh(0)}/>}
        {!futures&&optionOpeningEnabled&&<FuturesOpeningForm key="options" options disabled={closing} onConfirmed={()=>refresh(0)} onUnconfirmed={()=>refresh(0)}/>}
        <button type="button" disabled={busy||closing} onClick={()=>refresh(0)}>Reload saved history</button>
        {busy&&<p role="status">Reading saved positions…</p>}
        {error&&<p role="alert">{error}</p>}
        {rows&&rows.length===0&&<p>No saved positions on this page.</p>}
        {rows&&rows.length>0&&<div className="saved-derivative-scroll" tabIndex={0} role="region" aria-label="Saved positions"><table><caption>Saved positions</caption><thead><tr>{['Contract','Side or kind','Units','Expiry','State','Reserved cash','Action'].map(t=><th key={t} scope="col">{t}</th>)}</tr></thead><tbody>
            {rows.map(row=><tr key={row.kind?row.kind+':'+row.id:row.id}><th scope="row">{row.contractKey}</th><td>{row.side??row.kind}</td><td>{row.units}</td><td>{row.expiry}</td><td>{row.state}</td><td>{money(futures?row.reservedMargin:row.outstandingCashCollateral)}</td><td><button type="button" disabled={closing} aria-label={'Inspect '+row.contractKey+' '+row.id} onClick={()=>inspect(row)}>Inspect</button></td></tr>)}
        </tbody></table></div>}
        <nav aria-label="Saved derivative pages"><button type="button" disabled={busy||closing||offset===0} onClick={()=>refresh(offset-savedDerivativePageSize)}>Previous</button><span>Page {Math.floor(offset/savedDerivativePageSize)+1}</span><button type="button" disabled={busy||closing||!rows||rows.length<savedDerivativePageSize||offset>=10000} onClick={()=>refresh(offset+savedDerivativePageSize)}>Next</button></nav>
        {selected&&<section aria-labelledby="saved-derivative-detail-title" className="saved-derivative-detail">
            <h3 id="saved-derivative-detail-title">Position {selected.contractKey}</h3>
            {detailBusy&&<p role="status">Reading selected position…</p>}
            {detailError&&<p role="alert">{detailError}</p>}
            {notice&&<p role="status">{notice}</p>}
            {position&&<><p>State: {position.state} · {position.units} units · expiry {position.expiry}</p>
                {futures?<FuturesDetail key={position.id+':'+position.state+':'+detail.marks.length} detail={detail}/>:<OptionDetail position={position}/>}
                {canClose&&closureEnabled&&<button type="button" disabled={closing} onClick={closePosition}>{closing?'Confirming saved closure…':'Request full paper closure'}</button>}
                {canClose&&!closureEnabled&&<p>Paper closure controls are not enabled.</p>}
            </>}
        </section>}
    </section>;
}
