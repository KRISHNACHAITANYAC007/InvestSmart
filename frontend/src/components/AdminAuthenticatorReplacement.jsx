import { useRef, useState } from "react";
import api from "../api/api.js";
import { currentSessionEpoch } from "../context/sessionLifetime.js";

export default function AdminAuthenticatorReplacement() {
    const [pending,setPending]=useState(null), [saved,setSaved]=useState(false);
    const [busy,setBusy]=useState(false), [error,setError]=useState(""), [notice,setNotice]=useState("");
    const flight=useRef(false);
    async function run(work) {
        if(flight.current)return;
        flight.current=true; setBusy(true);setError("");setNotice("");
        try { await work(); }
        catch(failure) { setError(failure.response?.data?.message || "Could not confirm the request. If completion is uncertain, try signing in with the replacement authenticator before attempting another replacement."); }
        finally { flight.current=false;setBusy(false); }
    }
    function start(event) {
        event.preventDefault();const form=event.currentTarget, data=new FormData(form), epoch=currentSessionEpoch();
        form.reset();
        return run(async()=>{
            const {data:result}=await api.post("/auth/mfa-replacement/start",{password:data.get("password"),code:data.get("code")});
            if(epoch===currentSessionEpoch()){setPending(result);setSaved(false);}
        });
    }
    function finish(event) {
        event.preventDefault();if(!saved||!pending)return;
        const form=event.currentTarget, data=new FormData(form), epoch=currentSessionEpoch();form.reset();
        return run(async()=>{
            await api.post("/auth/mfa-replacement/finish",{challenge:pending.challenge,code:data.get("code"),recoveryCodesSaved:true});
            setPending(null);setSaved(false);
            if(epoch===currentSessionEpoch())window.dispatchEvent(new Event("investsmart-session-ended"));
        });
    }
    function cancel() {
        if(!pending)return;
        return run(async()=>{
            await api.post("/auth/mfa-replacement/cancel",{token:pending.challenge});
            setPending(null);setSaved(false);setNotice("Replacement cancelled. Discard the proposed authenticator entry and recovery codes.");
        });
    }
    return <section className="account-panel"><h2>Replace administrator authenticator</h2>
        <p className="account-muted">Your current authenticator remains valid until you confirm the replacement. You need your password and a fresh code from the current authenticator. Completing replacement revokes every session and invalidates old recovery codes.</p>
        {error&&<p role="alert" className="account-error">{error}</p>}{notice&&<p role="status">{notice}</p>}
        {!pending ? <form onSubmit={start}>
            <label>Current password<input name="password" type="password" autoComplete="current-password" maxLength={100} required disabled={busy}/></label>
            <label>Current authenticator code<input name="code" inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={6} required disabled={busy}/></label>
            <button className="ui-button" disabled={busy}>Start replacement</button>
        </form> : <>
            <p>Within five minutes, add a separate time-based account in your authenticator app using this setup key. Do not delete your previous entry yet.</p>
            <p><code>{pending.secret}</code></p>
            <h3>Proposed recovery codes</h3><p>Save all ten securely offline before confirming. These codes become valid only after successful replacement. Do not send them to anyone.</p>
            <ul>{pending.recoveryCodes.map((code,index)=><li key={index}><code>{code}</code></li>)}</ul>
            <form onSubmit={finish}>
                <label><input type="checkbox" checked={saved} onChange={event=>setSaved(event.target.checked)} required disabled={busy}/> I have saved the proposed recovery codes securely.</label>
                <label>Code from replacement authenticator<input name="code" inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={6} required disabled={busy}/></label>
                <button className="ui-button primary" disabled={busy||!saved}>Confirm replacement and sign out</button>
                <button className="ui-button" type="button" disabled={busy} onClick={cancel}>Cancel replacement</button>
            </form>
            <p className="account-muted">If the challenge expires, discard the proposed entry and codes. Sign in with the original authenticator and start again. If the completion response is lost, try the replacement authenticator with a fresh code; never delete the original until sign-in is verified.</p>
            <button className="ui-button" type="button" disabled={busy} onClick={()=>{setPending(null);setSaved(false);setError("");setNotice("Local setup details cleared. An unconfirmed server challenge expires after five minutes.");}}>Clear local setup details</button>
        </>}
    </section>;
}
