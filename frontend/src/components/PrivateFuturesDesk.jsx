import {useState,useRef,useEffect,lazy,Suspense} from "react";
import api from "../api/api.js";
import {currentSessionEpoch} from "../context/sessionLifetime.js";
import {practicePnl,validPracticeLots} from "../api/futuresPractice.js";
import "./PrivateFuturesDesk.css";
import LocalFuturesTrading from "./LocalFuturesTrading.jsx";
import {depthForContract} from "../api/futuresDepth.mjs";
const Chart=lazy(()=>import("./MarketCandlestickChart.jsx"));
const base="/market/private/futures";
const money=value=>value==null?"Unavailable":Number(value).toLocaleString("en-IN",{style:"currency",currency:"INR",maximumFractionDigits:4});
const fmt=value=>value==null?"Unavailable":new Date(value).toLocaleString("en-IN",{timeZone:"Asia/Kolkata"});
export default function PrivateFuturesDesk(){
    const [symbol,setSymbol]=useState("NIFTY"),[catalog,setCatalog]=useState(null),[selected,setSelected]=useState(null);
    const [quote,setQuote]=useState(null),[history,setHistory]=useState([]),[period,setPeriod]=useState("1M"),[depth,setDepth]=useState(null);
    const [busy,setBusy]=useState(false),[message,setMessage]=useState("");
    const [lots,setLots]=useState("1"),[side,setSide]=useState("LONG"),[practice,setPractice]=useState(null);
    const active=useRef(null);
    useEffect(()=>()=>active.current?.abort(),[]);
    async function request(kind,params){
        if(active.current)return;
        const controller=new AbortController();active.current=controller;
        const epoch=currentSessionEpoch();const current=()=>!controller.signal.aborted&&epoch===currentSessionEpoch();
        setBusy(true);setMessage("");
        try{
            const {data}=await api.get(base+(kind==="catalog"?"":"/"+kind),{params,signal:controller.signal,timeout:15000});
            if(!current())return;
            if(kind==="catalog"){
                if(data?.source!=="UPSTOX_INSTRUMENT_SEARCH"||!Array.isArray(data.contracts))throw Error("Catalog unavailable");
                setCatalog(data);
            }else if(kind==="quote"){
                if(data?.instrumentKey!==params.instrumentKey||!(Number(data.lastPrice)>0)||!Number.isFinite(Date.parse(data.lastTradeAt)))throw Error("Quote unavailable");
                setQuote(data);
            }else if(kind==="depth"){
                if(!depthForContract(data,params.instrumentKey))throw Error("Depth unavailable");
                setDepth(data);
            }else{
                if(data?.instrumentKey!==params.instrumentKey||data.period!==params.period||!Array.isArray(data.history))throw Error("Chart unavailable");
                setHistory(data.history);
                if(data.history.length===0)setMessage("No candles returned for this period.");
            }
        }catch(e){
            if(current())setMessage(e.response?.status===409?"Search contracts again before requesting data.":e.response?.status===429?"Provider or application rate limit. Wait before refreshing.":"Data unavailable. Check local preview configuration, provider access, or wait before trying again.");
        }finally{
            if(active.current===controller)active.current=null;
            if(current())setBusy(false);
        }
    }
    function search(event){
        event.preventDefault();if(busy)return;
        setCatalog(null);setSelected(null);setQuote(null);setHistory([]);setDepth(null);setPractice(null);
        void request("catalog",{symbol:symbol.trim().toUpperCase()});
    }
    function select(contract){
        setSelected(contract);setQuote(null);setHistory([]);setDepth(null);setPractice(null);setLots("1");setMessage("");
    }
    function refreshQuote(){if(!selected||busy)return;setQuote(null);void request("quote",{instrumentKey:selected.instrumentKey});}
    function loadChart(next){if(!selected||busy)return;setPeriod(next);setHistory([]);void request("chart",{instrumentKey:selected.instrumentKey,period:next});}
    function openPractice(){
        if(!selected||!quote||practice||!validPracticeLots(lots,selected.lotSize)||practicePnl(side,Number(lots)*selected.lotSize,quote.lastPrice,quote.lastPrice)===null)return;
        setPractice({side,units:Number(lots)*selected.lotSize,entry:quote.lastPrice,at:quote.lastTradeAt,closed:false});
    }
    function closePractice(){
        if(!practice||practice.closed||!quote||Date.parse(quote.lastTradeAt)<Date.parse(practice.at)||practicePnl(practice.side,practice.units,practice.entry,quote.lastPrice)===null)return;
        setPractice({...practice,exit:quote.lastPrice,exitAt:quote.lastTradeAt,closed:true});
    }
    const selectedDepth=depthForContract(depth,selected?.instrumentKey);
    return <section className="market-starter-section private-futures-desk" aria-labelledby="private-futures-title">
        <h2 id="private-futures-title">Futures market</h2>
        <p>Owner-local Upstox market snapshots. No broker orders. Prices are last trades, not executable quotes.</p>
        <form onSubmit={search}>
            <label htmlFor="private-futures-symbol">Underlying symbol</label>{" "}
            <input id="private-futures-symbol" value={symbol} maxLength={30} required disabled={busy} onChange={e=>setSymbol(e.target.value)}/>{" "}
            <button type="submit" disabled={busy}>Search contracts</button>
        </form>
        {busy&&<p role="status">Loading provider data…</p>}
        {message&&<p role="alert">{message}</p>}
        {catalog&&<><p>Catalog received {fmt(catalog.receivedAt)} IST. Raw tick unit unverified.</p>
            {catalog.contracts.length===0?<p>No matching contracts.</p>:<div className="market-table-scroll" role="region" aria-label="Futures contracts" tabIndex={0}>
                <table className="market-equities-table"><thead><tr><th>Contract</th><th>Expiry</th><th>Lot size</th><th>Raw tick</th><th>Details</th></tr></thead>
                <tbody>{catalog.contracts.map(contract=><tr key={contract.instrumentKey}><td>{contract.tradingSymbol}</td><td>{contract.expiry}</td><td>{contract.lotSize}</td><td>{contract.providerTickSize}</td><td><button type="button" disabled={busy} onClick={()=>select(contract)}>Select</button></td></tr>)}</tbody></table>
            </div>}
        </>}
        {selected&&<section className="market-starter-section">
            <h3>{selected.tradingSymbol}</h3><p>{selected.instrumentKey} · Lot {selected.lotSize} · Expiry {selected.expiry}</p>
            <button type="button" disabled={busy} onClick={refreshQuote}>Refresh price</button>{" "}
            <button type="button" disabled={busy} onClick={()=>loadChart("1D")}>Today · 5 min</button>{" "}
            <button type="button" disabled={busy} onClick={()=>loadChart("1M")}>30 days · Daily</button>{" "}
            <button type="button" disabled={busy} onClick={()=>{setDepth(null);void request("depth",{instrumentKey:selected.instrumentKey});}}>D5 snapshot</button>
            {quote&&<dl><dt>Last traded price</dt><dd>{money(quote.lastPrice)}</dd><dt>Last trade (IST)</dt><dd>{fmt(quote.lastTradeAt)}</dd><dt>Received (IST)</dt><dd>{fmt(quote.receivedAt)}</dd><dt>Net change</dt><dd>{money(quote.netChange)}</dd><dt>Volume</dt><dd>{quote.volume??"Unavailable"}</dd><dt>Open interest</dt><dd>{quote.openInterest??"Unavailable"}</dd></dl>}
            {history.length>0&&<Suspense fallback={<p>Loading chart…</p>}><Chart history={history} period={period} loading={false} theme="light" latestPrice={quote?.lastPrice}/></Suspense>}
            {selectedDepth&&<section aria-label="Five-level market depth">
                <h3>Provider D5 snapshot (as of response time) — not executable</h3>
                <p>Response generated {fmt(selectedDepth.responseGeneratedAt)} IST · received {fmt(selectedDepth.receivedAt)} IST. Exchange-book freshness is unverified; no order-fill inference.</p>
                {selectedDepth.status==="STALE_PROVIDER_RESPONSE"?<p>Stale provider response — levels withheld.</p>:<div className="market-table-scroll"><table className="market-equities-table">
                    <thead><tr><th>Bid price</th><th>Bid quantity</th><th>Orders</th><th>Ask price</th><th>Ask quantity</th><th>Orders</th></tr></thead>
                    <tbody>{Array.from({length:Math.max(selectedDepth.bids.length,selectedDepth.asks.length)},(_,i)=><tr key={i}>
                        <td>{money(selectedDepth.bids[i]?.price)}</td><td>{selectedDepth.bids[i]?.quantity??"—"}</td><td>{selectedDepth.bids[i]?.orders??"—"}</td>
                        <td>{money(selectedDepth.asks[i]?.price)}</td><td>{selectedDepth.asks[i]?.quantity??"—"}</td><td>{selectedDepth.asks[i]?.orders??"—"}</td></tr>)}</tbody>
                </table></div>}
            </section>}
            <h3>Practice long / short</h3>
            <p>Session-only hypothetical positions using selected last-trade snapshots. No wallet, margin, fees, settlement, order execution or portfolio writes. Refresh the price to mark or close a practice position.</p>
            <label>Side <select value={side} disabled={!!practice||busy} onChange={e=>setSide(e.target.value)}><option>LONG</option><option>SHORT</option></select></label>{" "}
            <label>Lots <input inputMode="numeric" value={lots} disabled={!!practice||busy} onChange={e=>setLots(e.target.value)}/></label>{" "}
            <button type="button" disabled={!quote||!!practice||busy||!validPracticeLots(lots,selected.lotSize)||practicePnl(side,Number(lots)*selected.lotSize,quote?.lastPrice,quote?.lastPrice)===null} onClick={openPractice}>Open practice position</button>
            {practice&&<><p>{practice.side} · {practice.units} units · Entry {money(practice.entry)} at {fmt(practice.at)} IST</p>
                <p>{practice.closed?"Closed hypothetical gross P/L":"Hypothetical gross P/L"}: {practice.closed||quote?money(practicePnl(practice.side,practice.units,practice.entry,practice.closed?practice.exit:quote.lastPrice)):"Refresh price"}</p>
                <button type="button" disabled={practice.closed||!quote||busy||Date.parse(quote?.lastTradeAt)<Date.parse(practice.at)||practicePnl(practice.side,practice.units,practice.entry,quote?.lastPrice)===null} onClick={closePractice}>Close practice position</button>{" "}
                <button type="button" disabled={busy} onClick={()=>setPractice(null)}>Reset practice</button>
            </>}

        </section>}
        <LocalFuturesTrading selected={selected} marketBusy={busy}/>
    </section>;
}
