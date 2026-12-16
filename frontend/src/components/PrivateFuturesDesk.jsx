import {useState} from "react";
import api from "../api/api.js";

export default function PrivateFuturesDesk(){
    const [symbol,setSymbol]=useState("NIFTY");
    const [result,setResult]=useState(null);
    const [busy,setBusy]=useState(false);
    const [error,setError]=useState("");
    async function search(event){
        event.preventDefault();
        if(busy)return;
        setResult(null);setError("");setBusy(true);
        try{
            const {data}=await api.get("/market/private/futures",{params:{symbol:symbol.trim().toUpperCase()}});
            if(data?.source!=="UPSTOX_INSTRUMENT_SEARCH"||!Array.isArray(data.contracts))throw new Error("Unavailable");
            setResult(data);
        }catch{
            setError("Contract metadata unavailable. Check the owner-local preview configuration and provider access. No prices or synthetic contracts substituted.");
        }finally{setBusy(false);}
    }
    return <section className="market-starter-section" aria-labelledby="private-futures-title">
        <h2 id="private-futures-title">Futures contract catalog</h2>
        <p>Owner-local read-only discovery. Search NIFTY, BANKNIFTY or an NSE equity ticker. No orders or executable prices. The backend requires the private or local market preview profile.</p>
        <form onSubmit={search}>
            <label htmlFor="private-futures-symbol">Underlying symbol</label>{" "}
            <input id="private-futures-symbol" value={symbol} maxLength={30} required
                disabled={busy} onChange={event=>{setSymbol(event.target.value);setResult(null);setError("");}}/>{" "}
            <button type="submit" disabled={busy}>{busy?"Searching…":"Search contracts"}</button>
        </form>
        {error&&<p role="alert">{error}</p>}
        {result&&<>
            <p role="status">Upstox instrument search · response received {result.receivedAt} · not exchange freshness. Prices unavailable.</p>
            {result.contracts.length===0?<p>No exact matching contracts in the response.</p>:
                <div className="market-table-scroll" role="region" aria-label="Futures metadata" tabIndex={0}>
                    <table className="market-equities-table">
                        <thead><tr><th>Contract</th><th>Expiry</th><th>Lot size</th><th>Provider tick (unit unverified)</th></tr></thead>
                        <tbody>{result.contracts.map(contract=><tr key={contract.instrumentKey}>
                            <td>{contract.tradingSymbol}<small> {contract.instrumentKey}</small></td>
                            <td>{contract.expiry}</td><td>{contract.lotSize}</td><td>{contract.providerTickSize}</td>
                        </tr>)}</tbody>
                    </table>
                </div>}
        </>}
    </section>;
}
