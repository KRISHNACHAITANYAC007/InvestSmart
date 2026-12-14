// Non-financial browser diagnostic: real application Axios client, a disposable
// browser profile, and an inert loopback CSRF comparison endpoint. No app backend,
// database, orders, accounts, provider, or live authentication. No token values logged.
import fs from 'node:fs/promises';
import os from 'node:os';
import path from 'node:path';
import http from 'node:http';
import { randomUUID } from 'node:crypto';
import { spawn } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath, pathToFileURL } from 'node:url';
import assert from 'node:assert/strict';

const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
const require=createRequire(path.join(root,'frontend/package.json'));
const {createServer}=await import(pathToFileURL(require.resolve('vite')).href);
const profile=await fs.mkdtemp(path.join(os.tmpdir(),'investsmart-c02-cors-'));
const sleep=ms=>new Promise(resolve=>setTimeout(resolve,ms));
let vite,browser,socket,frontendOrigin,browserExit,launchError;
let observations=[],paused=[],pauseErrors=[],activeCase='',rotated=false,network=[];
const api=http.createServer((req,res)=>{
    const url=new URL(req.url,'http://127.0.0.1');
    const cookie=(req.headers.cookie||'').split(';').map(s=>s.trim()).find(s=>s.startsWith('XSRF-TOKEN='))?.slice('XSRF-TOKEN='.length);
    res.setHeader('Access-Control-Allow-Origin',frontendOrigin);
    res.setHeader('Access-Control-Allow-Credentials','true');
    res.setHeader('Access-Control-Allow-Methods','GET,DELETE,OPTIONS');
    res.setHeader('Access-Control-Allow-Headers','Content-Type,X-XSRF-TOKEN');
    res.setHeader('Access-Control-Max-Age','0');
    res.setHeader('Cache-Control','no-store');
    // Axios also attaches the XSRF header to a subsequent safe token GET, so
    // its cross-origin preflight must be served by the inert fixture, not 404.
    if(req.method==='OPTIONS'&&url.pathname==='/auth/csrf'){res.writeHead(200).end();return;}
    if(req.method==='GET'&&url.pathname==='/auth/csrf'){
        const token=cookie||randomUUID();
        if(!cookie)res.setHeader('Set-Cookie','XSRF-TOKEN='+token+'; Path=/; SameSite=Lax');
        res.setHeader('Content-Type','application/json');
        res.end(JSON.stringify({token}));return;
    }
    if(url.pathname!=='/probe'){res.writeHead(404).end();return;}
    if(req.method==='OPTIONS'){observations.push({method:'OPTIONS',status:200});res.writeHead(200).end();return;}
    if(req.method==='DELETE'){
        const match=!!cookie&&cookie===req.headers['x-xsrf-token'];
        const status=match?200:403;
        observations.push({method:'DELETE',status,headerCookieMatch:match});
        res.writeHead(status,{'Content-Type':'application/json'}).end(JSON.stringify({probe:true}));return;
    }
    res.writeHead(405).end();
});
try{
    await new Promise((resolve,reject)=>{api.once('error',reject);api.listen(0,'127.0.0.1',resolve);});
    const apiOrigin='http://127.0.0.1:'+api.address().port;
    vite=await createServer({configFile:false,envDir:false,root:path.join(root,'frontend'),
        define:{'import.meta.env.VITE_API_URL':JSON.stringify(apiOrigin)},
        plugins:[{name:'c02-nonfinancial-probe',configureServer(server){
            server.middlewares.use('/__c02-diagnostic',async(_req,res)=>{
                res.setHeader('Content-Type','text/html');
                res.end(await server.transformIndexHtml('/__c02-diagnostic',
                    '<html><title>C02 nonfinancial probe</title><body><script type="module">import api from "/src/api/api.js";window.c02Probe={run:async()=>{try{return {status:(await api.delete("/probe")).status}}catch(e){return {status:e.response?.status||0,name:e.name,code:e.code,message:String(e.message).slice(0,180)}}},token:async()=> (await api.get("/auth/csrf")).data.token,rawMismatch:async()=> (await fetch('+JSON.stringify(apiOrigin+'/probe')+',{method:"DELETE",credentials:"include",headers:{"X-XSRF-TOKEN":"deliberately-mismatched-synthetic-header"}})).status};</script></body></html>'));
            });
        }}],server:{host:'127.0.0.1',port:0,fs:{allow:[root]}}});
    await vite.listen();frontendOrigin='http://127.0.0.1:'+vite.httpServer.address().port;
    browser=spawn(process.argv[2]||'google-chrome',['--headless=new','--remote-debugging-port=0','--user-data-dir='+profile,'--no-first-run','about:blank'],{stdio:['ignore','ignore','ignore'],windowsHide:true});
    browser.on('error',e=>{launchError=e;});browser.on('exit',(code,signal)=>{browserExit={code,signal};});
    let port,target;
    for(let i=0;i<300;i++){
        if(launchError)throw launchError;
        if(browserExit)throw Error('Chromium exited before debugger startup');
        try{const p=(await fs.readFile(path.join(profile,'DevToolsActivePort'),'utf8')).split('\n')[0];if(/^\d+$/.test(p)){port=Number(p);break;}}catch{}
        await sleep(100);
    }
    assert.ok(port,'isolated Chromium debugger started');
    for(let i=0;i<100;i++){
        try{const response=await fetch('http://127.0.0.1:'+port+'/json',{signal:AbortSignal.timeout(1000)});if(response.ok)target=(await response.json()).find(x=>x.type==='page'&&x.webSocketDebuggerUrl);}catch{}
        if(target)break;await sleep(100);
    }
    assert.ok(target,'isolated page discovered');
    socket=new WebSocket(target.webSocketDebuggerUrl);
    await new Promise((resolve,reject)=>{socket.onopen=resolve;socket.onerror=reject;});
    let id=0;const pending=new Map();
    const send=(method,params={})=>new Promise((resolve,reject)=>{
        const key=++id,timer=setTimeout(()=>{pending.delete(key);reject(Error('CDP timeout: '+method));},15000);
        pending.set(key,{resolve,reject,timer});socket.send(JSON.stringify({id:key,method,params}));
    });
    async function handlePause(e){
        const method=e.request.method;
        paused.push({method,resourceType:e.resourceType,status:e.responseStatusCode});
        try{
            if(method==='OPTIONS'&&activeCase==='rotate-during-preflight'){
                const result=await send('Network.setCookie',{name:'XSRF-TOKEN',value:randomUUID(),url:apiOrigin+'/auth/csrf',path:'/',sameSite:'Lax'});
                assert.equal(result.success,true);rotated=true;
            }
            // Delays are test-only. In the intended recovery method OPTIONS is never held.
            if(method==='DELETE'||(method==='OPTIONS'&&activeCase==='hold-preflight'))await sleep(150);
            await send('Fetch.continueResponse',{requestId:e.requestId});
        }catch(e){pauseErrors.push(e.message);}
    }
    socket.onmessage=event=>{
        const data=JSON.parse(event.data);
        if(data.id){const item=pending.get(data.id);if(item){clearTimeout(item.timer);pending.delete(data.id);data.error?item.reject(Error('CDP command failed')):item.resolve(data.result);}}
        if(data.method==='Fetch.requestPaused')void handlePause(data.params);
        if(data.method==='Network.requestWillBeSent'&&data.params.request.url.startsWith(apiOrigin))network.push({method:data.params.request.method,path:new URL(data.params.request.url).pathname});
        if(data.method==='Network.loadingFailed')network.push({failed:data.params.errorText,blocked:data.params.blockedReason,cors:data.params.corsErrorStatus?.corsError});
    };
    const evaluate=async expression=>{
        const result=await send('Runtime.evaluate',{expression,returnByValue:true,awaitPromise:true});
        if(result.exceptionDetails)throw Error('Browser diagnostic evaluation failed');
        return result.result.value;
    };
    await send('Runtime.enable');await send('Page.enable');await send('Network.enable');
    const results=[];
    for(const name of ['delete-response-only','hold-preflight','forced-mismatch-control','rotate-during-preflight','later-token-reissue']){
        await send('Fetch.disable');
        await send('Network.clearBrowserCookies');
        observations=[];paused=[];pauseErrors=[];network=[];rotated=false;activeCase=name;
        await send('Page.navigate',{url:frontendOrigin+'/__c02-diagnostic?case='+name});
        let ready=false;for(let i=0;i<200;i++){try{if(await evaluate('!!window.c02Probe&&location.search==="?case='+name+'"')){ready=true;break;}}catch{}await sleep(100);}
        assert.ok(ready,'actual API module loaded');
        await send('Fetch.enable',{patterns:[{urlPattern:apiOrigin+'/probe*',requestStage:'Response'}]});
        // Initialize the test-only CSRF cookie, then use the actual client's fresh-token interceptor.
        assert.equal(await evaluate('window.c02Probe.token().then(t=>typeof t==="string")'),true);
        const result=await evaluate(name==='forced-mismatch-control'?'window.c02Probe.rawMismatch()':'window.c02Probe.run()');
        const status=typeof result==='number'?result:result.status;
        if(!observations.length||status===0)console.log(JSON.stringify({case:name,result,network,paused,pauseErrors}));
        let laterTokenDiffers=null;
        if(name==='later-token-reissue'){
            await evaluate('window.c02Probe.token().then(t=>{window.previousSyntheticToken=t;return true})');
            await send('Network.deleteCookies',{name:'XSRF-TOKEN',url:apiOrigin+'/auth/csrf'});
            laterTokenDiffers=await evaluate('window.c02Probe.token().then(t=>t!==window.previousSyntheticToken)');
        }
        assert.deepEqual(pauseErrors,[]);
        assert.deepEqual(observations.map(x=>x.method),['OPTIONS','DELETE'],'one preflight and one inert request only');
        assert.deepEqual(paused.map(x=>x.method),['OPTIONS','DELETE'],'method-specific interception sees both responses');
        assert.equal(paused[0].status,200);
        const receipt=observations[1];
        assert.equal(status,receipt.status);
        assert.equal(status,receipt.headerCookieMatch?200:403);
        if(name==='forced-mismatch-control')assert.equal(status,403);
        else if(name!=='rotate-during-preflight')assert.equal(status,200);
        if(name==='rotate-during-preflight')assert.equal(rotated,true);
        if(name==='later-token-reissue')assert.equal(laterTokenDiffers,true);
        const row={case:name,status,headerCookieMatch:receipt.headerCookieMatch,preflightResourceType:paused[0].resourceType,rotated,laterTokenDiffers,requests:observations.length};
        results.push(row);console.log(JSON.stringify(row));
    }
    console.log(JSON.stringify({status:'PASS',cases:results.length,financialWrites:0,scope:'real client + synthetic loopback comparison endpoint, not original 403'}));
}finally{
    socket?.close();if(browser&&!browserExit)browser.kill();
    await vite?.close();api.closeAllConnections();await new Promise(resolve=>api.close(resolve));
    // A fresh temp profile created by this script only; never a user browser profile.
    for(let i=0;i<10;i++){try{await fs.rm(profile,{recursive:true,force:true});break;}catch{await sleep(100);}}
}
