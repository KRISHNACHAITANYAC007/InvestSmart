import {useState,useRef,useEffect} from "react";
import api from "../api/api.js";
import {currentSessionEpoch,publishAccountChange} from "../context/sessionLifetime.js";
import {practicePnl,validPracticeLots} from "../api/futuresPractice.js";
import {freshPositionQuote,validFuturesRequestId,validLotBatchId,validLotBatchReceipt,validLimitRequestId,validLimitReceipt} from "../api/futuresRecovery.mjs";
const base="/market/private/futures/simulation";
const cash=value=>value==null?"Unavailable":Number(value).toLocaleString("en-IN",{style:"currency",currency:"INR",maximumFractionDigits:2});
const decimal=value=>Number(value).toFixed(2);
const openState=p=>["OPEN","MARGIN_DEFICIT"].includes(p.status);
const indexContract=c=>c&&["NSE_INDEX|Nifty 50","NSE_INDEX|Nifty Bank"].includes(c.underlyingKey);
const validPrice=v=>/^(0|[1-9][0-9]{0,7})([.][0-9]{1,2})?$/.test(v)&&Number(v)>0&&Number(v)<=10000000;
export default function LocalFuturesTrading({selected,marketBusy}){
    const [lots,setLots]=useState("1"),[side,setSide]=useState("LONG"),[preview,setPreview]=useState(null),[pending,setPending]=useState(null);
    const [history,setHistory]=useState(null),[offset,setOffset]=useState(0),[position,setPosition]=useState(null),[quote,setQuote]=useState(null),[scenario,setScenario]=useState("");
    const [busy,setBusy]=useState(false),[message,setMessage]=useState(""),[recoveryId,setRecoveryId]=useState("");
    const [quoteNow,setQuoteNow]=useState(Date.now),[splitLots,setSplitLots]=useState(false),[batch,setBatch]=useState(null);
    const [limitPrice,setLimitPrice]=useState(""),[pendingLimit,setPendingLimit]=useState(null),[activeLimit,setActiveLimit]=useState(null),[limitPreview,setLimitPreview]=useState(null);
    const [limitRows,setLimitRows]=useState(null),[limitOffset,setLimitOffset]=useState(0);
    useEffect(()=>{if(!quote)return;const timer=setInterval(()=>setQuoteNow(Date.now()),1000);return ()=>clearInterval(timer);},[quote]);
    const active=useRef(null);useEffect(()=>()=>active.current?.abort(),[]);
    const canAct=!busy&&!marketBusy;
    const validLots=validPracticeLots(lots,selected?.lotSize)&&(!splitLots||(Number(lots)>=2&&Number(lots)<=5));
    function updatePosition(p){setPosition(p);setBatch(old=>old&&old.positions.some(row=>row.id===p.id)?{...old,positions:old.positions.map(row=>row.id===p.id?p:row)}:old);}
    const accountChanged=epoch=>publishAccountChange(epoch,()=>window.dispatchEvent(new Event("investsmart-account-changed")));
    async function run(action,write=false){
        if(active.current||marketBusy)return;
        const controller=new AbortController();active.current=controller;const epoch=currentSessionEpoch();
        const current=()=>!controller.signal.aborted&&epoch===currentSessionEpoch();
        const options={signal:controller.signal,timeout:20000};
        setBusy(true);setMessage("");if(write)setHistory(null);
        try{await action(write?{timeout:20000}:options,current);}
        catch(e){if(current())setMessage(e.response?.status===404?"Wallet simulation disabled or position unavailable. Enable the verified owner-local simulation profile.":e.response?.status===409?"Quote/estimate changed, or intent conflicted. Reconcile the saved request before retrying.":e.response?.status===400?"Invalid intent or insufficient settled funds.":e.response?.status===503?"Simulation unavailable: check fresh trade, limit condition, reviewed calendar, initialized settlement account or next mark evidence.": "Outcome unavailable. Retain the request ID and refresh saved positions before retrying. No automatic retry.");}
        finally{if(write)accountChanged(epoch);if(active.current===controller)active.current=null;if(current())setBusy(false);}
    }
    function loadHistory(next=0){
        void run(async(o,current)=>{const {data}=await api.get(base,{...o,params:{offset:next}});if(current()){setHistory(data);setOffset(next);}});
    }
    function recoverRequest(){
        const id=recoveryId.trim();if(!validFuturesRequestId(id))return;
        void run(async(o,current)=>{
            const isBatch=validLotBatchId(id),isLimit=validLimitRequestId(id);
            const {data}=await api.get(base+(isLimit?"/limits/":(isBatch?"/lots":"")+"/requests/")+encodeURIComponent(id),o);
            if(data.requestId!==id||(isBatch&&!validLotBatchReceipt(data,id))||(isLimit&&!validLimitReceipt(data,id)))throw Error("Wrong request");
            if(current()){
                if(isLimit){selectLimit(data);if(pendingLimit?.requestId===id)setPendingLimit(null);}
                else if(isBatch){setBatch(data);selectPosition(data.positions[0]);}
                else {setBatch(null);selectPosition(data);}
                if(pending?.intent.requestId===id){setPending(null);setPreview(null);}
                setMessage("Recovered committed simulation request. No new order submitted.");
            }
        });
    }
    function selectLimit(row){
        setActiveLimit(row);setLimitPreview(null);
        if(row.position){setBatch(null);selectPosition(row.position);}
    }
    function saveLimitRow(row){
        selectLimit(row);setLimitRows(old=>old&&old.some(x=>x.requestId===row.requestId)?old.map(x=>x.requestId===row.requestId?row:x):null);
    }
    function loadLimits(next=0){
        void run(async(o,current)=>{
            const {data}=await api.get(base+"/limits",{...o,params:{offset:next}});
            if(!Array.isArray(data)||data.length>10||!data.every(row=>validLimitReceipt(row,row?.requestId)))throw Error("Invalid limit history");
            if(current()){setLimitRows(data);setLimitOffset(next);}
        });
    }
    function createLimit(){
        if(!pendingLimit&&(!indexContract(selected)||!validPracticeLots(lots,selected.lotSize)||!validPrice(limitPrice)))return;
        const intent=pendingLimit??{requestId:"limit-"+crypto.randomUUID(),instrumentKey:selected.instrumentKey,side,units:String(Number(lots)*selected.lotSize),limitPrice:decimal(limitPrice)};
        if(!window.confirm("Save a manual DAY "+intent.side+" limit intent at "+cash(intent.limitPrice)+" for "+intent.units+" units? No funds reserved, no automatic fill and no broker order."))return;
        setPendingLimit(intent);setRecoveryId(intent.requestId);
        void run(async(o,current)=>{
            const {data}=await api.post(base+"/limits/create",intent,o);
            if(!validLimitReceipt(data,intent.requestId)||data.instrumentKey!==intent.instrumentKey||data.side!==intent.side||data.units!==Number(intent.units)||Number(data.limitPrice)!==Number(intent.limitPrice))throw Error("Invalid limit receipt");
            if(current()){saveLimitRow(data);setPendingLimit(null);setMessage("Saved manual limit intent "+data.requestId+". No funds reserved.");}
        },true);
    }
    function previewSavedLimit(){
        if(activeLimit?.status!=="PENDING")return;
        const row=activeLimit;setLimitPreview(null);
        void run(async(o,current)=>{
            const {data}=await api.get(base+"/limits/"+row.requestId+"/preview",o);
            if(data.instrumentKey!==row.instrumentKey||data.units!==row.units||data.side!==row.side
                ||!validPrice(String(data.price))||(row.side==="LONG"?Number(data.price)>Number(row.limitPrice):Number(data.price)<Number(row.limitPrice)))throw Error("Invalid limit estimate");
            if(current())setLimitPreview({id:row.requestId,data});
        });
    }
    function confirmLimit(){
        if(activeLimit?.status!=="PENDING"||limitPreview?.id!==activeLimit.requestId||!limitPreview.data.affordable)return;
        const row=activeLimit,estimate=limitPreview.data;
        if(!window.confirm("Confirm virtual opening at "+cash(estimate.price)+"? Reserve "+cash(estimate.margin)+", simulated fee "+cash(estimate.fee)+". Price must still satisfy the saved limit and exact confirmation."))return;
        setRecoveryId(row.requestId);
        void run(async(o,current)=>{
            const {data}=await api.post(base+"/limits/"+row.requestId+"/fill",{confirmedPrice:decimal(estimate.price),confirmedTotal:decimal(estimate.total),policy:estimate.policy},o);
            if(!validLimitReceipt(data,row.requestId)||data.status!=="FILLED")throw Error("Invalid limit fill");
            if(current()){saveLimitRow(data);setMessage("Simulated limit fill saved. Refresh wallet and positions.");}
        },true);
    }
    function cancelLimit(){
        if(!["PENDING","EXPIRED"].includes(activeLimit?.status))return;
        const row=activeLimit;if(!window.confirm("Cancel or record expiry of this unfilled manual limit intent? No wallet release is needed."))return;
        setRecoveryId(row.requestId);
        void run(async(o,current)=>{
            const {data}=await api.post(base+"/limits/"+row.requestId+"/cancel",{acknowledgement:"CANCEL_SIMULATED_LIMIT"},o);
            if(!validLimitReceipt(data,row.requestId)||!["CANCELLED","EXPIRED"].includes(data.status))throw Error("Invalid cancellation receipt");
            if(current()){saveLimitRow(data);setMessage("Limit intent "+data.status.toLowerCase()+". No new position.");}
        },true);
    }
    function prepare(){
        if(!indexContract(selected)||!validLots||pending)return;
        const isBatch=splitLots;
        const intent={requestId:(isBatch?"batch-":"")+crypto.randomUUID(),instrumentKey:selected.instrumentKey,side,units:String(Number(lots)*selected.lotSize)};
        setPreview(null);
        void run(async(o,current)=>{const {data}=await api.post(base+(isBatch?"/lots":"")+"/preview",intent,o);
            if(data.instrumentKey!==intent.instrumentKey||data.units!==Number(intent.units)||data.side!==intent.side)throw Error("Invalid estimate");
            if(current())setPreview({intent,data,isBatch});
        });
    }
    function confirmOpen(){
        const ticket=pending??preview;
        if(!ticket||!ticket.data.affordable||(!pending&&selected?.instrumentKey!==ticket.intent.instrumentKey))return;
        if(!window.confirm("Open simulated "+ticket.intent.side+" "+ticket.intent.units+" units"+(ticket.isBatch?" as separate one-lot positions, each charged its own opening and closing fee":"")+" at "+cash(ticket.data.price)+"? Reserve "+cash(ticket.data.margin)+", charge "+cash(ticket.data.fee)+". No broker order. Margin, fee and settlement assumptions are simulated."))return;
        setPending(ticket);setRecoveryId(ticket.intent.requestId);
        void run(async(o,current)=>{
            const {data}=await api.post(base+(ticket.isBatch?"/lots":"")+"/open",{...ticket.intent,confirmedPrice:decimal(ticket.data.price),confirmedTotal:decimal(ticket.data.total),policy:ticket.data.policy},o);
            if(data.requestId!==ticket.intent.requestId||data.instrumentKey!==ticket.intent.instrumentKey||data.units!==Number(ticket.intent.units)||data.side!==ticket.intent.side||(ticket.isBatch&&!validLotBatchReceipt(data,ticket.intent.requestId,ticket.intent)))throw Error("Unconfirmed");
            if(current()){setBatch(ticket.isBatch?data:null);selectPosition(ticket.isBatch?data.positions[0]:data);setPreview(null);setPending(null);setMessage("Saved simulated "+(ticket.isBatch?"lot batch: "+data.requestId:"position: "+data.id)+". Refresh history for wallet balance.");}
        },true);
    }
    function selectPosition(p){setPosition(p);setQuote(null);setScenario("");}
    function refreshPositionQuote(){
        if(!position||!openState(position))return;
        const id=position.id;setQuote(null);
        void run(async(o,current)=>{const {data}=await api.get(base+"/"+id+"/quote",o);
            if(data.instrumentKey!==position.instrumentKey)throw Error("Wrong contract");
            if(current()){setQuoteNow(Date.now());setQuote(data);}
        });
    }
    function close(){
        if(!position||!openState(position)||!freshPositionQuote(quote,position.instrumentKey))return;
        if(!window.confirm("Confirm full virtual closure at "+cash(quote.lastPrice)+"? Price must still match a fresh server quote. Simulated fees apply."))return;
        const id=position.id;
        void run(async(o,current)=>{const {data}=await api.post(base+"/"+id+"/close",{confirmedPrice:decimal(quote.lastPrice)},o);
            if(data.id!==id||data.status!=="CLOSED")throw Error("Unconfirmed closure");
            if(current()){updatePosition(data);setQuote(null);setMessage("Full selected-position closure saved. Refresh positions and wallet.");}
        },true);
    }
    function mark(){
        if(!position?.nextMarkDate||!validPrice(scenario)||!openState(position))return;
        const id=position.id,date=position.nextMarkDate,price=scenario;
        if(!window.confirm("Post an explicitly hypothetical scenario mark for "+date+" at "+cash(price)+"? This changes the virtual wallet and cannot be undone. It is NOT an exchange settlement price."))return;
        void run(async(o,current)=>{const {data}=await api.post(base+"/"+id+"/scenario-mark",{date,scenarioPrice:price,acknowledgement:"SIMULATION_NOT_EXCHANGE_SETTLEMENT"},o);
            if(data.id!==id||!data.marks?.some(m=>m.date===date))throw Error("Unconfirmed mark");
            if(current()){updatePosition(data);setQuote(null);setScenario("");setMessage("Simulation mark saved. Refresh wallet and history.");}
        },true);
    }
    const estimate=preview?.data;
    const quoteFresh=position&&freshPositionQuote(quote,position.instrumentKey,quoteNow);
    const pnl=quoteFresh&&openState(position)?practicePnl(position.side,position.units,position.lastPrice,quote.lastPrice):null;
    return <section className="market-starter-section" aria-label="Owner wallet futures simulation">
        <h2>Wallet-integrated futures simulation</h2>
        <p>Index futures only. Market-price reference is a fresh Upstox last trade, not an executable quote. The configured margin, tick, charges and manual daily/final settlement prices are hypothetical. Virtual wallet only; no actual broker order or automatic liquidation.</p>
        <p>Open and close 09:15–15:30 IST (conservative simulation window), reviewed trading calendar required through expiry. Manual scenario marks after 15:45 IST, in sequence. Stock futures are read-only.</p>
        <button type="button" disabled={!canAct} onClick={()=>loadHistory()}>Refresh saved positions and balance</button>
        <div><label>Recover committed request <input value={recoveryId} maxLength={80} disabled={!canAct} onChange={e=>setRecoveryId(e.target.value)}/></label>{" "}
            <button type="button" disabled={!canAct||!validFuturesRequestId(recoveryId.trim())} onClick={recoverRequest}>Find saved request</button>
            <p>Read-only recovery by request ID. No provider call or new order. A missing result is not permission to submit a different request after an uncertain outcome.</p></div>
        {history&&<p>Account-wide settled cash: {cash(history.settled)} · Account-wide reserved cash: {cash(history.reserved)} · {history.initialized?"Initialized settlement account":"Settlement account not initialized; opening disabled"}</p>}
        {indexContract(selected)&&<>
            <h3>New simulated market position · {selected.tradingSymbol}</h3>
            <label>Side <select value={side} disabled={!canAct||!!pending} onChange={e=>{setSide(e.target.value);setPreview(null);}}><option>LONG</option><option>SHORT</option></select></label>{" "}
            <label>Lots <input value={lots} inputMode="numeric" disabled={!canAct||!!pending} onChange={e=>{setLots(e.target.value);setPreview(null);}}/></label>{" "}
            <span>{validPracticeLots(lots,selected.lotSize)?Number(lots)*selected.lotSize:0} units</span>{" "}
            <label><input type="checkbox" checked={splitLots} disabled={!canAct||!!pending} onChange={e=>{setSplitLots(e.target.checked);setPreview(null);}}/> Open as separately closable lots (2–5 lots)</label>{" "}
            {splitLots&&<p>One independent position per lot, each with its own simulated opening and closing fee and daily marks. All lots open atomically. Existing single positions cannot be split.</p>}
            <button type="button" disabled={!canAct||!!pending||!validLots} onClick={prepare}>Preview fresh price and margin</button>
            {estimate&&preview.intent.instrumentKey===selected.instrumentKey&&<dl>
                <dt>Reference price</dt><dd>{cash(estimate.price)}</dd><dt>Notional</dt><dd>{cash(estimate.notional)}</dd>
                <dt>Simulated initial margin</dt><dd>{cash(estimate.margin)}</dd><dt>Simulated aggregate opening fee</dt><dd>{cash(estimate.fee)}</dd>
                <dt>Total required</dt><dd>{cash(estimate.total)}</dd><dt>Settled cash</dt><dd>{cash(estimate.settled)}</dd>
                <dt>Policy</dt><dd>{estimate.policy}</dd><dt>Opening eligibility</dt><dd>{estimate.affordable?"Sufficient at preview":"Insufficient, uninitialized, or existing futures margin deficit"}</dd>
            </dl>}
        </>}
        {(pending||preview&&preview.intent.instrumentKey===selected?.instrumentKey)&&<div>
            <p>Request ID: {(pending??preview).intent.requestId} — retain for recovery.</p>
            <button type="button" disabled={!canAct||!(pending??preview).data.affordable} onClick={confirmOpen}>{pending?"Retry identical confirmed intent":"Confirm virtual opening"}</button>
            {pending&&<button type="button" disabled={!canAct} onClick={()=>{setMessage("Review saved history for the request ID before creating any new intent.");setPending(null);setPreview(null);}}>Clear ticket after reconciliation</button>}
        </div>}
        <section aria-label="Manual DAY limit simulation">
            <h3>Manual DAY limit intents</h3>
            <p>LONG requires a fresh last trade at or below the limit; SHORT requires one at or above it. An intent does not reserve funds or match automatically; refresh and explicitly confirm a qualifying simulated opening during the same session. Unfilled intents expire at 15:30 IST.</p>
            {indexContract(selected)&&<div><label>Limit price for {side} {lots} lot(s) <input inputMode="decimal" value={limitPrice} disabled={!canAct||!!pendingLimit} onChange={e=>setLimitPrice(e.target.value)}/></label>{" "}
                <button type="button" disabled={!canAct||!!pendingLimit||!validPracticeLots(lots,selected.lotSize)||!validPrice(limitPrice)||splitLots} onClick={createLimit}>Save manual DAY limit</button>
                {splitLots&&<p>Separate-lot batch mode is not supported for limit intents.</p>}</div>}
            {pendingLimit&&<div><p>Uncertain limit creation request: {pendingLimit.requestId}. Recover or retry this exact intent only.</p><button type="button" disabled={!canAct} onClick={createLimit}>Retry identical limit intent</button></div>}
            <button type="button" disabled={!canAct} onClick={()=>loadLimits()}>Refresh saved limit history</button>
            {limitRows&&<><ul>{limitRows.map(row=><li key={row.requestId}><button type="button" disabled={!canAct} onClick={()=>selectLimit(row)}>{row.instrumentKey} · {row.side} · {row.units} units · {cash(row.limitPrice)} · {row.status}</button></li>)}</ul>
                {limitRows.length===0&&<p>No limit intents on this page.</p>}
                <button type="button" disabled={!canAct||limitOffset===0} onClick={()=>loadLimits(Math.max(0,limitOffset-10))}>Previous</button>{" "}
                <button type="button" disabled={!canAct||limitRows.length<10||limitOffset>=10000} onClick={()=>loadLimits(limitOffset+10)}>Next</button></>}
            {activeLimit&&<div><p>Selected intent {activeLimit.requestId} · {activeLimit.status} · {activeLimit.side} · {cash(activeLimit.limitPrice)} · Session {activeLimit.sessionDate}</p>
                {activeLimit.status==="PENDING"&&<button type="button" disabled={!canAct} onClick={previewSavedLimit}>Check fresh price and margin</button>}
                {limitPreview?.id===activeLimit.requestId&&<div><p>Reference {cash(limitPreview.data.price)} · Margin {cash(limitPreview.data.margin)} · Fee {cash(limitPreview.data.fee)} · Total {cash(limitPreview.data.total)}</p>
                    <button type="button" disabled={!canAct||!limitPreview.data.affordable} onClick={confirmLimit}>Confirm simulated limit fill</button></div>}
                {["PENDING","EXPIRED"].includes(activeLimit.status)&&<button type="button" disabled={!canAct} onClick={cancelLimit}>{activeLimit.status==="EXPIRED"?"Record expiry":"Cancel unfilled intent"}</button>}
                {activeLimit.position&&<button type="button" disabled={!canAct} onClick={()=>selectPosition(activeLimit.position)}>Inspect linked position</button>}</div>}
        </section>
        {history&&<><h3>Saved simulated positions</h3>
            {history.positions.length===0?<p>No positions on this page.</p>:<div className="market-table-scroll"><table className="market-equities-table"><thead><tr><th>Contract</th><th>Side</th><th>Units</th><th>State</th><th>Margin</th><th>Posted net</th><th>Details</th></tr></thead>
                <tbody>{history.positions.map(p=><tr key={p.id}><td>{p.instrumentKey}</td><td>{p.side}</td><td>{p.units}</td><td>{p.status}</td><td>{cash(p.reservedMargin)}</td><td>{cash(p.postedNet)}</td><td><button type="button" disabled={!canAct} onClick={()=>selectPosition(p)}>Inspect</button></td></tr>)}</tbody>
            </table></div>}
            <button type="button" disabled={!canAct||offset===0} onClick={()=>loadHistory(Math.max(0,offset-10))}>Previous</button>{" "}
            <button type="button" disabled={!canAct||history.positions.length<10||offset>=10000} onClick={()=>loadHistory(offset+10)}>Next</button>
        </>}
        {batch&&<section aria-label="Saved lot batch"><h3>Lot batch · {batch.requestId}</h3>
            <p>Choose a single lot below to close or mark it independently. This is not a split of an existing position.</p>
            <ul>{batch.positions.map(p=><li key={p.id}><button type="button" disabled={!canAct} onClick={()=>selectPosition(p)}>{p.units} units · {p.status} · {p.requestId}</button></li>)}</ul>
        </section>}
        {position&&<section aria-label="Selected simulated position">
            <h3>{position.instrumentKey} · {position.side} · {position.status}</h3>
            <dl><dt>Position ID</dt><dd>{position.id}</dd><dt>Request ID</dt><dd>{position.requestId}</dd><dt>Units</dt><dd>{position.units}</dd>
                <dt>Opened at</dt><dd>{new Date(position.openedAt).toLocaleString("en-IN",{timeZone:"Asia/Kolkata"})} IST</dd><dt>Entry</dt><dd>{cash(position.entryPrice)}</dd><dt>Opening fee</dt><dd>{cash(position.openingFee)}</dd><dt>Last posted mark</dt><dd>{cash(position.lastPrice)}</dd>
                <dt>Reserved margin</dt><dd>{cash(position.reservedMargin)}</dd><dt>Posted variation</dt><dd>{cash(position.postedVariation)}</dd>
                <dt>Recorded simulated charges</dt><dd>{cash(position.recordedFees)}</dd><dt>Posted net</dt><dd>{cash(position.postedNet)}</dd>
                <dt>Next scenario mark</dt><dd>{position.nextMarkDate??"Unavailable / terminal"}</dd></dl>
            {openState(position)&&<>
                <button type="button" disabled={!canAct} onClick={refreshPositionQuote}>Refresh position price</button>
                {quote&&<p>Last trade {cash(quote.lastPrice)} · {new Date(quote.lastTradeAt).toLocaleString("en-IN",{timeZone:"Asia/Kolkata"})} IST · {quoteFresh?"Unposted variation "+cash(pnl):"Reference expired or clock inconsistent; refresh before valuation or close."}</p>}
                <button type="button" disabled={!canAct||!quoteFresh} onClick={close}>Confirm full simulated close</button>
                {position.nextMarkDate&&<div><label>Hypothetical settlement price for {position.nextMarkDate} <input inputMode="decimal" value={scenario} disabled={!canAct} onChange={e=>setScenario(e.target.value)}/></label>{" "}
                    <button type="button" disabled={!canAct||!validPrice(scenario)} onClick={mark}>Post scenario mark {position.nextMarkDate===position.expiry?"(final settlement)":""}</button>
                    <p>Scenario only, not authoritative daily or final settlement. This changes the virtual wallet; no automatic mark or liquidation.</p></div>}
            </>}
            <h4>Selected position cash lifecycle</h4><p>Opening, daily scenario marks and terminal closure are reconciled stored receipts, not an additional cash balance or exchange contract note. Combined financial reports retain their own bounded coverage.</p>
            {position.marks?.length>0&&<div className="market-table-scroll"><table className="market-equities-table"><thead><tr><th>Scenario date</th><th>Price</th><th>Variation</th><th>Fee</th><th>Margin spent</th><th>Uncovered loss</th><th>Margin added</th><th>Margin released</th><th>Margin after</th></tr></thead><tbody>{position.marks.map(m=><tr key={m.date}><td>{m.date}</td><td>{cash(m.price)}</td><td>{cash(m.variation)}</td><td>{cash(m.fee)}</td><td>{cash(m.marginSpent)}</td><td>{cash(m.uncoveredLoss)}</td><td>{cash(m.marginAdded)}</td><td>{cash(m.marginReleased)}</td><td>{cash(m.marginAfter)}</td></tr>)}</tbody></table></div>}
            {position.closure&&<p>Closed {position.closure.date} at {cash(position.closure.price)} · Final variation {cash(position.closure.variation)} · Fee {cash(position.closure.fee)} · Margin spent {cash(position.closure.marginSpent)} · Uncovered loss {cash(position.closure.uncoveredLoss)} · Released {cash(position.closure.marginReleased)}</p>}
        </section>}
        {busy&&<p role="status">Checking virtual futures evidence…</p>}{message&&<p role="status">{message}</p>}
    </section>;
}
