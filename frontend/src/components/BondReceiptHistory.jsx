import {useEffect,useRef,useState} from 'react';
import api from '../api/api.js';
import './BondReceiptHistory.css';
import {validBondIsin,validCouponHistory,validCouponReceipt,validCouponEventId,validRedemptionReceipt} from '../api/bondReceipts.js';

function Details({pairs}){
    return <dl>{pairs.map(([label,value])=><div key={label}><dt>{label}</dt><dd>{value??'Not posted'}</dd></div>)}</dl>;
}
export default function BondReceiptHistory(){
    const [isin,setIsin]=useState(''),[eventId,setEventId]=useState(''),[result,setResult]=useState(null),[error,setError]=useState(''),[busy,setBusy]=useState(false);
    const active=useRef(null);
    useEffect(()=>()=>active.current?.abort(),[]);
    async function read(kind){
        if(active.current)return;
        setResult(null);
        if(!validBondIsin(isin)){setError('Enter an exact bond ISIN.');return;}
        if(kind==='coupon-receipt'&&!validCouponEventId(eventId)){setError('Enter the exact coupon event ID.');return;}
        const requestedEvent=eventId,controller=new AbortController();active.current=controller;
        setBusy(true);setResult(null);setError('');
        try{
            const {data}=await api.get('/investments/listed-executions/bonds/'+encodeURIComponent(isin)+'/'+kind,{
                signal:controller.signal,...(kind==='coupon-receipt'?{params:{eventId:requestedEvent}}:{})});
            if(controller.signal.aborted)return;
            if(!(kind==='coupons'?validCouponHistory(data,isin):kind==='coupon-receipt'?validCouponReceipt(data,isin,requestedEvent):validRedemptionReceipt(data,isin)))throw Error('Invalid receipt evidence');
            setResult({kind,data,isin,eventId:requestedEvent});
        }catch(failure){
            if(!controller.signal.aborted){
                if((kind==='redemption'||kind==='coupon-receipt')&&failure.response?.status===404)setResult({kind,data:null,isin,eventId:requestedEvent});
                else setError('Saved bond evidence is unavailable or could not be verified.');
            }
        }finally{if(!controller.signal.aborted){active.current=null;setBusy(false);}}
    }
    return <section className="bond-receipts" aria-labelledby="bond-receipt-title"><h3 id="bond-receipt-title">Saved bond receipts</h3>
        <p>Read recorded entitlements and actual posted paper receipts only. No payment or maturity value is predicted.</p>
        <form onSubmit={e=>{e.preventDefault();read('coupons');}}>
            <label>Bond ISIN<input required maxLength={12} disabled={busy} value={isin} onChange={e=>{setIsin(e.target.value);setResult(null);setError('');}}/></label>
            <button type="submit" disabled={busy}>Read coupon history</button>
            <button type="button" disabled={busy} onClick={()=>read('redemption')}>Read maturity receipt</button>
            <label>Exact coupon event ID<input maxLength={120} disabled={busy} value={eventId} onChange={e=>{setEventId(e.target.value);setResult(null);setError('');}}/></label>
            <button type="button" disabled={busy} onClick={()=>read('coupon-receipt')}>Inspect exact coupon receipt</button>
        </form>
        {busy&&<p role="status">Checking saved bond evidence…</p>}{error&&<p role="alert">{error}</p>}
        {result?.kind==='coupons'&&<section aria-label="Saved coupon history"><h4>Coupon history — {result.isin}</h4>
            {result.data.length===0?<p>No saved coupon records.</p>:result.data.map(c=><article key={c.id}><h5>{c.eventId} — {c.status==='PAID'?'Posted paper income':'Entitled, not paid'}</h5>
                <Details pairs={[[ 'Receipt ID',c.id],['Record cutoff',c.recordCutoff],['Payment date',c.paymentDate],['Maturity',c.maturity],['Eligible units',c.units],['Reviewed rate (INR)',c.rate],['Amount (INR)',c.amount],['Paid at',c.paidAt],['Posted at',c.postedAt]]}/></article>)}
        </section>}
        {result?.kind==='coupon-receipt'&&<section aria-label="Exact saved coupon receipt"><h4>Coupon receipt — {result.eventId}</h4>
            {result.data===null?<p>No matching saved coupon receipt was found. This does not establish any future entitlement or payment.</p>:<><p>{result.data.status==='PAID'?'Posted paper income':'Entitled, not paid'}</p>
                <Details pairs={[[ 'Receipt ID',result.data.id],['ISIN',result.isin],['Record cutoff',result.data.recordCutoff],['Payment date',result.data.paymentDate],['Maturity',result.data.maturity],['Eligible units',result.data.units],['Reviewed rate (INR)',result.data.rate],['Amount (INR)',result.data.amount],['Paid at',result.data.paidAt],['Posted at',result.data.postedAt]]}/></>}
        </section>}
        {result?.kind==='redemption'&&<section aria-label="Saved maturity receipt"><h4>Maturity receipt — {result.isin}</h4>
            {result.data===null?<p>No saved maturity receipt was found. This is not a forecast or confirmation of future payment.</p>:<Details pairs={[[ 'Receipt ID',result.data.id],['Event',result.data.eventId],['Maturity',result.data.maturity],['Redeemed units',result.data.units],['Reviewed rate (INR)',result.data.rate],['Posted proceeds (INR)',result.data.amount],['Reconciled coupon count',result.data.couponCount],['Paid at',result.data.paidAt],['Posted at',result.data.postedAt]]}/>}
        </section>}
    </section>;
}
