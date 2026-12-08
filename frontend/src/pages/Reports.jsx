import {useEffect,useState} from "react";
import {useAuth} from "../context/useAuth.js";
import api from "../api/api.js";
import {reportGate,reportRange,validReport} from "../api/reportPresentation.js";
import "./Reports.css";
import ReportResults from "./ReportResults.js";
import {downloadReport,downloadPreparedReport} from "../api/reportDownload.js";
import {validCombinedReport,prepareCombinedDownload} from "../api/combinedReport.js";
import CombinedReportResults from "./CombinedReportResults.js";

function SessionReports(){
    const [from,setFrom]=useState(""),[to,setTo]=useState(""),[report,setReport]=useState(null),[busy,setBusy]=useState(false),[error,setError]=useState(""),[mode,setMode]=useState("grouped"),[page,setPage]=useState(0);
    const [gate]=useState(reportGate);
    const [kind,setKind]=useState("journal"),[combined,setCombined]=useState(null);
    useEffect(()=>{return ()=>gate.cancel();},[gate]);
    function clear(){gate.cancel();setBusy(false);setReport(null);setCombined(null);setError("");setPage(0);}
    function download(){setError("");try{if(combined)downloadPreparedReport(prepareCombinedDownload(combined,mode));else downloadReport(report,mode);}catch{setError("The download could not be prepared. Try loading the report again.");}}
    async function load(event){event.preventDefault();clear();let params;try{params=reportRange(from,to);}catch(failure){setError(failure.message);return;}
        const request=gate.begin();setBusy(true);
        try{const {data}=await api.get(kind==="combined"?"/reports/combined-financial":"/reports/journal-period",{params,signal:request.signal});if(!gate.current(request))return;
            if(kind==="combined"){if(!validCombinedReport(data,params))throw Error("invalid response");setCombined(data);setReport(data.journal);}
            else{if(!validReport(data,params))throw Error("invalid response");setReport(data);}}
        catch(failure){if(gate.current(request))setError(failure.response?.status===429?"Too many report requests. Wait before trying again.":failure.response?.status===423?"Your session is locked. Unlock it before requesting a report.":"The report is unavailable. Check your session and try again.");}
        finally{if(gate.current(request))setBusy(false);}
    }
    return <section className="reports-page" aria-labelledby="reports-title"><h1 id="reports-title">Paper-money reports</h1><p>Saved financial evidence for your account. Educational paper simulation only.</p>
        <fieldset><legend>Report type</legend>{[["journal","Journal period"],["combined","Combined saved product financial evidence"]].map(([value,label])=><label key={value}><input type="radio" name="report-kind" value={value} checked={kind===value} onChange={()=>{clear();setKind(value);}} />{label}</label>)}</fieldset>
        <form onSubmit={load} className="report-form"><label>Start (UTC)<input required type="datetime-local" value={from} onChange={e=>{clear();setFrom(e.target.value);}} /></label><label>End (UTC, excluded)<input required type="datetime-local" value={to} onChange={e=>{clear();setTo(e.target.value);}} /></label><button className="ui-button" disabled={busy} type="submit">Show report</button><button className="ui-button" type="button" onClick={clear}>{busy?"Cancel request":"Clear report"}</button></form>
        <p>Use UTC times. Maximum range: 366 days. Up to 1,000 saved rows; changing dates clears the previous result. Reports are not automatically refreshed or saved in this browser.</p>
        <fieldset><legend>Cash-change view</legend>{[["grouped","Count complete charge groups once"],["direct","Direct rows only"]].map(([value,label])=><label key={value}><input type="radio" name="report-mode" value={value} checked={mode===value} onChange={()=>setMode(value)} />{label}</label>)}<p>These are alternative views. Use one at a time; do not add them together.</p></fieldset>
        {busy&&<p role="status">Reading your saved report…</p>}{error&&<p role="alert">{error}</p>}
        {report&&<><button type="button" className="ui-button" onClick={download}>{combined?"Download loaded combined view (JSON)":"Download selected view (JSON)"}</button><p>The file contains private financial information. It includes all loaded journal rows and the selected cash-change view, with evidence-limit warnings. {combined&&"Stored option, futures, mutual fund, SIP, ETF and bond figures are included separately, from the same loaded response; this download does not refresh the report."} Clearing this page does not delete saved files.</p>{combined&&<CombinedReportResults report={combined} />}<ReportResults report={report} mode={mode} page={page} />{report.rows.length>50&&<nav aria-label="Report rows"><button disabled={page===0} onClick={()=>setPage(p=>p-1)}>Previous rows</button><span> Page {page+1} of {Math.ceil(report.rows.length/50)} </span><button disabled={(page+1)*50>=report.rows.length} onClick={()=>setPage(p=>p+1)}>Next rows</button></nav>}</>}
    </section>;
}
export default function Reports(){const {user}=useAuth();return <SessionReports key={user?.id??user?.email??"signed-out"} />;}
