// Run: node scripts/verify-core-browser.mjs [installed Chromium executable]
// No live backend, authentication, provider or application configuration is used.
import fs from 'node:fs/promises';
import path from 'node:path';
import os from 'node:os';
import { spawn } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath, pathToFileURL } from 'node:url';
import assert from 'node:assert/strict';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const require = createRequire(path.join(root, 'frontend/package.json'));
const { createServer } = await import(pathToFileURL(require.resolve('vite')).href);
const { default: react } = await import(pathToFileURL(require.resolve('@vitejs/plugin-react')).href);
const closureOnly=process.argv.includes('--derivative-closure');
const marketLayoutOnly=process.argv.includes('--market-layout');
const sessionCleanupOnly=process.argv.includes('--session-cleanup');
const adminResidualOnly=process.argv.includes('--admin-residual');
const adminFocusOnly=process.argv.includes('--admin-focus');
const output = path.join(root, 'target/core-browser', ...(adminResidualOnly?['admin-residual']:adminFocusOnly?['admin-focus']:sessionCleanupOnly?['session-cleanup']:marketLayoutOnly?['market-layout']:closureOnly?['derivative-closure']:[]));
await fs.mkdir(output, { recursive: true });
const profile = await fs.mkdtemp(path.join(os.tmpdir(), 'investsmart-core-browser-'));
const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));
let browser, server, socket;
let browserStderr='',browserExit=null,launchError;
const checks = [], errors = [];
try {
    server = await createServer({ configFile: false, root: path.join(root, 'frontend'), define: {'import.meta.env.VITE_EQUITY_DEPTH_ENABLED':JSON.stringify(closureOnly?'true':'false'),'import.meta.env.VITE_LISTED_EXECUTION_WRITE_ENABLED':JSON.stringify('true'),'import.meta.env.VITE_DERIVATIVE_CLOSURE_ENABLED':JSON.stringify(closureOnly?'true':'false'),'import.meta.env.VITE_AMO_ENABLED':JSON.stringify(closureOnly?'true':'false'),'import.meta.env.VITE_BASKETS_ENABLED':JSON.stringify(closureOnly?'true':'false'),'import.meta.env.VITE_PRICE_ALERTS_ENABLED':JSON.stringify(closureOnly?'true':'false'),'import.meta.env.VITE_FUND_EXECUTION_ENABLED':JSON.stringify(closureOnly?'true':'false'),'import.meta.env.VITE_SIP_MANAGEMENT_ENABLED':JSON.stringify(closureOnly?'true':'false'),'import.meta.env.VITE_LISTED_EXECUTIONS_ENABLED':JSON.stringify(closureOnly?'true':'false'),'import.meta.env.VITE_SAVED_DERIVATIVES_ENABLED':JSON.stringify(closureOnly?'true':'false')}, plugins: [react(), {
        name: 'isolated-core-fixture', configureServer(vite) {
            vite.middlewares.use('/__core-check', async (_req, res) => {
                const entry = '/@fs/' + path.join(root, 'scripts/fixtures/core-browser.jsx').replaceAll('\\', '/');
                res.setHeader('Content-Type', 'text/html');
                res.end(await vite.transformIndexHtml('/__core-check', `<html><head><title>Synthetic core verification</title><meta name="viewport" content="width=device-width,initial-scale=1"></head><body><div id="root"></div><script type="module" src="${entry}"></script></body></html>`));
            });
        }
    }], server: { host: '127.0.0.1', port: 0, fs: { allow: [root] } } });
    await server.listen();
    const origin = `http://127.0.0.1:${server.httpServer.address().port}`;
    browser = spawn(process.argv[2] || 'google-chrome', ['--headless=new', '--remote-debugging-port=0', `--user-data-dir=${profile}`, '--no-first-run', 'about:blank'], { stdio: ['ignore','ignore','pipe'], windowsHide: true });
    browser.stderr.setEncoding('utf8');
    browser.stderr.on('data',chunk=>{browserStderr=(browserStderr+chunk).slice(-65536);});
    browser.on('error', error => { launchError = error; });
    browser.on('exit',(code,signal)=>{browserExit={code,signal};});
    let port;
    // Keep normal Chromium sandboxing. A slow runner gets a bounded startup window, not a security bypass.
    for (let i = 0; i < 300; i++) {
        if (launchError) throw launchError;
        if (browserExit) throw Error('Chromium exited before debugger startup: '+JSON.stringify(browserExit));
        try {
            const candidate=(await fs.readFile(path.join(profile,'DevToolsActivePort'),'utf8')).split('\n')[0];
            if (/^[0-9]+$/.test(candidate)&&Number(candidate)>0&&Number(candidate)<=65535){port=candidate;break;}
        }catch{/* DevToolsActivePort is created asynchronously. */}
        await sleep(100);
    }
    assert.ok(port, 'Chromium debugging endpoint started within 30 seconds');
    let target;
    for(let i=0;i<100;i++){
        if(launchError)throw launchError;
        if(browserExit)throw Error('Chromium exited before page discovery: '+JSON.stringify(browserExit));
        try {
            const response=await fetch(`http://127.0.0.1:${port}/json`,{signal:AbortSignal.timeout(1000)});
            if(response.ok)target=(await response.json()).find(item=>item.type==='page'&&typeof item.webSocketDebuggerUrl==='string');
        }catch{/* Debugger may still be starting. */}
        if(target)break;
        await sleep(100);
    }
    assert.ok(target,'Chromium debugger exposed a page target');
    socket = new WebSocket(target.webSocketDebuggerUrl);
    await new Promise((resolve, reject) => { socket.onopen = resolve; socket.onerror = reject; });
    let id = 0;
    const pending = new Map();
    socket.onmessage = event => {
        const data = JSON.parse(event.data);
        if (data.method === 'Runtime.exceptionThrown') errors.push(data.params.exceptionDetails.text);
        if(data.method==='Page.javascriptDialogOpening')void send('Page.handleJavaScriptDialog',{accept:data.params.type==='confirm'&&(/^(Cancel remaining reserved legs\?|Apply this paper execution only if independently reviewed|Cancel this paper SIP schedule\?|Cancel reviewed reservation\?|Request a full paper position closure\?)/.test(data.params.message))}).catch(e=>errors.push(e.message));
        if (data.id) { const item = pending.get(data.id); if (item) { clearTimeout(item.timer); pending.delete(data.id); data.error ? item.reject(Error(JSON.stringify(data.error))) : item.resolve(data.result); } }
    };
    const send = (method, params = {}) => new Promise((resolve, reject) => {
        const key = ++id;
        const timer = setTimeout(() => { pending.delete(key); reject(Error(`CDP timeout: ${method}`)); }, 15000);
        pending.set(key, { resolve, reject, timer }); socket.send(JSON.stringify({ id: key, method, params }));
    });
    const evaluate = async expression => {
        const result = await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true });
        if (result.exceptionDetails) throw Error(JSON.stringify(result.exceptionDetails));
        return result.result.value;
    };
    const wait = async expression => { for (let i = 0; i < 100; i++) { if (await evaluate(expression)) return; await sleep(50); } throw Error(`UI timeout: ${expression}`); };
    const click = text => evaluate(`Array.from(document.querySelectorAll('button')).find(b=>b.textContent===${JSON.stringify(text)}).click()`);
    const screenshot = async name => {
        const { data } = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: false });
        await fs.writeFile(path.join(output, name + '.png'), Buffer.from(data, 'base64'));
    };
    await send('Runtime.enable'); await send('Page.enable');
    const downloads=path.join(output,'downloads');
    await fs.rm(downloads,{recursive:true,force:true});await fs.mkdir(downloads,{recursive:true});
    await send('Page.setDownloadBehavior',{behavior:'allow',downloadPath:downloads});
    await send('Emulation.setDeviceMetricsOverride',{width:1280,height:900,deviceScaleFactor:1,mobile:false});
    await send('Page.navigate',{url:origin+'/__core-check'});
    await wait("!!document.querySelector('.reports-page')");
    if(adminResidualOnly){
        await send('Page.navigate',{url:origin+'/__core-check?shell=synthetic-admin'});
        const manage = "document.querySelector('.admin-manage-user')";
        const focus = "document.activeElement.matches('.admin-manage-user')";
        const namedHeading = "document.activeElement.tagName==='H2'&&document.activeElement.textContent==='Synthetic review account'";
        const listWaiting = "typeof window.coreFixture.releaseAdminList==='function'";
        const holdList = () => evaluate("window.coreFixture.holdAdminList=true");
        const releaseList = () => evaluate("window.coreFixture.releaseAdminList()");
        const waitForPoll = async () => {
            for (let i=0;i<160;i++) {
                if (await evaluate(listWaiting)) return;
                await sleep(250);
            }
            throw Error('Admin list polling did not request the next response');
        };
        const outcomes = [];
        const record = (name, actual, expected) => {
            const passed = JSON.stringify(actual)===JSON.stringify(expected);
            outcomes.push({name,status:passed?'PASS':'FAIL',actual,expected});
            if (passed) checks.push(name);
        };

        await wait("!!"+manage);
        await evaluate(manage+".focus();document.activeElement.click()");
        await wait("document.querySelector('.admin-panel h2')?.textContent==='Synthetic review account'");
        assert.equal(await evaluate(namedHeading),true);
        await holdList();
        await evaluate("history.back()");
        await wait(listWaiting);
        assert.equal(await evaluate("new URLSearchParams(location.search).has('id')"),false);
        await releaseList();
        await wait("!!"+manage);
        record('Browser Back restores Manage after a deferred users list response',await evaluate(focus),true);

        await evaluate("history.forward()");
        await wait("document.querySelector('.admin-panel h2')?.textContent==='Synthetic review account'");
        const forwardHeading = await evaluate(namedHeading);
        await holdList();
        await evaluate("history.back()");
        await wait(listWaiting);
        await releaseList();
        await wait("!!"+manage);
        record('Forward focuses the routed heading and a second Back restores Manage',
            [forwardHeading,await evaluate(focus)],[true,true]);

        await evaluate(manage+".focus()");
        await holdList();
        await waitForPoll();
        const pollingFocus = await evaluate(focus);
        await releaseList();
        await wait("!!"+manage+"&&!document.querySelector('.admin-panel [role=status]')");
        record('Automatic users list refresh retains the focused row during and after the response',
            [pollingFocus,await evaluate(focus)],[true,true]);

        await holdList();
        await evaluate("Array.from(document.querySelectorAll('.admin-toolbar button')).find(b=>b.textContent==='Refresh').focus();document.activeElement.click()");
        await wait(listWaiting);
        const refreshFocus = "document.activeElement.textContent==='Refresh'&&document.activeElement.matches('.admin-toolbar button')";
        const manualFocus = await evaluate(refreshFocus);
        await releaseList();
        await wait("!!"+manage+"&&!document.querySelector('.admin-panel [role=status]')");
        record('Explicit users list refresh retains keyboard focus on Refresh',
            [manualFocus,await evaluate(refreshFocus)],[true,true]);

        assert.equal(await evaluate("window.coreFixture.calls.filter(call=>call.url.startsWith('/admin/')&&call.method!=='get').length"),0);
        assert.deepEqual(errors,[]);
        const status=outcomes.every(outcome=>outcome.status==='PASS')?'PASS':'FAIL';
        await fs.writeFile(path.join(output,'results.json'),JSON.stringify({status,checks,outcomes},null,2));
        console.log(JSON.stringify({status,outcomes}));
        if (status==='FAIL') process.exitCode=1;
    }else if(adminFocusOnly){
        await send('Page.navigate',{url:origin+'/__core-check?shell=synthetic-admin'});
        await wait("!!document.querySelector('.admin-manage-user')");
        const nodes = async () => (await send('Accessibility.getFullAXTree')).nodes.filter(node => !node.ignored);
        const list = await nodes();
        assert.ok(list.some(node => node.role?.value==='region' && node.name?.value==='Admin records'));
        assert.ok(list.some(node => node.role?.value==='button' && node.name?.value==='Manage'));
        assert.equal(await evaluate("document.querySelector('.admin-table-scroll').tabIndex"),0);
        checks.push('Synthetic Admin list exposes a named keyboard-focusable region and a Manage button');

        await evaluate("document.querySelector('.admin-manage-user').focus();document.activeElement.click()");
        await wait("document.querySelector('.admin-panel h2')?.textContent==='Synthetic review account'");
        assert.equal(await evaluate("document.activeElement===document.querySelector('.admin-panel h2')"),true);
        assert.equal(await evaluate("new URLSearchParams(location.search).get('id')"),'44');
        assert.ok((await nodes()).some(node => node.role?.value==='heading' && node.name?.value==='Synthetic review account'));
        checks.push('Opening the routed Admin detail focuses its accessible heading');

        await click('← Back to users');
        await wait("!!document.querySelector('.admin-manage-user')");
        assert.equal(await evaluate("document.activeElement.matches('.admin-manage-user')"),true);
        assert.equal(await evaluate("window.coreFixture.calls.filter(call=>call.url.startsWith('/admin/')&&call.method!=='get').length"),0);
        checks.push('Back to users returns focus to the original Manage button without an Admin mutation');

        assert.deepEqual(errors,[]);
        await fs.writeFile(path.join(output,'results.json'),JSON.stringify({status:'PASS',checks},null,2));
        console.log(JSON.stringify({status:'PASS',checks}));
    }else if(sessionCleanupOnly){
        await send('Page.navigate',{url:origin+'/__core-check?shell=signed-in'});
        await wait("!!document.querySelector('.orders-page')");
        await evaluate("history.pushState({},'', '/reports');dispatchEvent(new PopStateEvent('popstate'));");
        await wait("!!document.querySelector('.reports-page')");
        await evaluate(`(()=>{
            const values=['2026-11-25T05:00','2026-11-25T06:00'];
            document.querySelectorAll('input[type=datetime-local]').forEach((input,index)=>{
                Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(input,values[index]);
                input.dispatchEvent(new Event('input',{bubbles:true}));
                input.dispatchEvent(new Event('change',{bubbles:true}));
            });
        })()`);
        await click('Show report');
        await wait("document.querySelector('main').innerText.includes('Selected settled-cash change')");
        await evaluate(`(()=>{
            const sibling=document.createElement('iframe');
            sibling.id='sign-out-context';
            sibling.src='/__core-check?shell=signed-in';
            document.body.append(sibling);
        })()`);
        await wait("!!document.querySelector('#sign-out-context').contentDocument?.querySelector('.navbar-logout')");
        await evaluate("document.querySelector('#sign-out-context').contentDocument.querySelector('.navbar-logout').click()");
        await wait("!!document.querySelector('#sign-out-context').contentDocument?.querySelector('.login-page')");
        assert.equal(await evaluate("document.querySelector('#sign-out-context').contentWindow.coreFixture.calls.filter(call=>call.method==='post'&&call.url==='/auth/logout').length"),1);
        checks.push('Originating synthetic context completes exactly one normal logout');
        await wait("location.pathname==='/login'&&!!document.querySelector('.login-page')");
        assert.equal(await evaluate("!!document.querySelector('.reports-page')||document.body.innerText.includes('Selected settled-cash change')"),false);
        assert.equal(await evaluate("window.coreFixture.calls.some(call=>call.method==='post'&&call.url==='/auth/logout')"),false);
        checks.push('Same-origin sibling context drops its rendered report after logout without reload or a second logout request');
        assert.deepEqual(errors,[]);
        await fs.writeFile(path.join(output,'results.json'),JSON.stringify({status:'PASS',checks},null,2));
        console.log(JSON.stringify({status:'PASS',checks}));
    }else if(marketLayoutOnly){
        await send('Page.navigate',{url:origin+'/__core-check?shell=signed-in'});
        await wait("!!document.querySelector('.orders-page')");
        await evaluate("window.coreFixture.mode='featured-layout';history.pushState({},'', '/market');dispatchEvent(new PopStateEvent('popstate'));");
        await wait("!!document.querySelector('.market-equities-table tbody tr')");
        for(const width of [400,320]){
            await send('Emulation.setDeviceMetricsOverride',{width,height:900,deviceScaleFactor:1,mobile:false});
            const layout=await evaluate("(()=>{const region=document.querySelector('.market-table-scroll');const pageFits=document.documentElement.scrollWidth===document.documentElement.clientWidth;const header=region.querySelector('.market-visually-hidden');region.focus();return {pageFits,headerContained:header.offsetParent===region,tableScrolls:region.scrollWidth>region.clientWidth,labelled:region.getAttribute('aria-label')==='Market equity quotes',focused:document.activeElement===region};})()");
            assert.deepEqual(layout,{pageFits:true,headerContained:true,tableScrolls:true,labelled:true,focused:true},'Featured equity table at '+width+' px');
            checks.push('Featured equity table at '+width+' px stays inside a labelled, focusable scroll region');
        }
        const escape = async () => {
            const key = {key:'Escape',code:'Escape',windowsVirtualKeyCode:27};
            await send('Input.dispatchKeyEvent',{type:'rawKeyDown',...key});
            await send('Input.dispatchKeyEvent',{type:'keyUp',...key});
        };
        await evaluate("document.querySelector('.menu-button').click()");
        await wait("!document.querySelector('#main-navigation').inert");
        await evaluate("document.querySelector('#main-navigation a').focus()");
        await escape();
        await wait("document.querySelector('#main-navigation').inert");
        assert.equal(await evaluate("document.activeElement.matches('.menu-button')"),true);
        checks.push('Escape closes app navigation and returns visible keyboard focus to its toggle');

        await evaluate("document.querySelector('.market-equities-table tbody a').click()");
        await wait("!!document.querySelector('.terminal-add-stock')");
        await evaluate("document.querySelector('.terminal-add-stock').focus();document.activeElement.click()");
        await wait("!!document.querySelector('.terminal-search-dialog[open]')");
        assert.equal(await evaluate("!!document.querySelector('.terminal-search-dialog[open] #chart-stock-search-title') && document.querySelector('.terminal-search-dialog').getAttribute('aria-labelledby')==='chart-stock-search-title' && !!document.activeElement.closest('.terminal-search-dialog')"),true);
        await escape();
        await wait("!document.querySelector('.terminal-search-dialog')");
        assert.equal(await evaluate("document.activeElement.matches('.terminal-add-stock')"),true);
        checks.push('Named chart search dialog receives focus and Escape restores it to Add stock');

        assert.deepEqual(errors,[]);
        await fs.writeFile(path.join(output,'results.json'),JSON.stringify({status:'PASS',checks},null,2));
        console.log(JSON.stringify({status:'PASS',checks}));
    }else if(closureOnly){
        await click('Fixture derivatives');
        await wait("!!document.querySelector('[aria-label=\"Saved positions\"]')");
        await click('Fixture change derivative kind');
        await wait("document.querySelector('main h2').textContent==='Saved secured options'&&!!document.querySelector('[aria-label=\"Saved positions\"]')");
        await click('Inspect');
        await wait("Array.from(document.querySelectorAll('button')).some(b=>b.textContent==='Request full paper closure'&&!b.disabled)");
        await evaluate("window.coreFixture.accountEvents=0;window.addEventListener('investsmart-account-changed',()=>window.coreFixture.accountEvents++);window.coreFixture.mode='derivative-lost-close'");
        await click('Request full paper closure');
        await wait("document.querySelector('main').innerText.includes('Closure was not confirmed')");
        assert.equal(await evaluate("!!document.querySelector('[aria-label=\"Saved positions\"]')"),false);
        assert.equal(await evaluate("!!document.querySelector('.saved-derivative-amounts')"),false);
        assert.equal(await evaluate('window.coreFixture.accountEvents'),1);
        await evaluate("window.coreFixture.mode='ready'");await click('Reload saved history');
        await wait("!!document.querySelector('[aria-label=\"Saved positions\"]')");
        await click('Inspect');await wait("document.querySelector('main').innerText.includes('Recorded terminal evidence')");
        assert.match(await evaluate("document.querySelector('.saved-derivative-detail').innerText"),/BOUGHT_BACK/);
        assert.equal(await evaluate('window.coreFixture.accountEvents'),2);
        assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.method==='post'&&c.url.endsWith('/close')).length"),1);
        assert.equal(await evaluate("Array.from(document.querySelectorAll('button')).some(b=>b.textContent==='Request full paper closure')"),false);
        await screenshot('recovered-option-closure');
        checks.push('Uncertain closure invalidates account and saved evidence; exact terminal read invalidates again without repeating write');
        // The same isolated opt-in process exercises the actual application entry links.
        // These Vite definitions are synthetic-only and do not enable any backend or deployed flag.
        await send('Page.navigate',{url:origin+'/__core-check?shell=signed-in'});
        await wait("!!document.querySelector('.app-layout .orders-list .order-card')");
        const navigateOptIn=route=>evaluate(`history.pushState(null,'','${route}');window.dispatchEvent(new PopStateEvent('popstate'))`);
        for(const [name,route,refresh,selector] of [
            ['amo','/orders/after-market','Refresh my orders','[aria-label="Saved paper orders"]'],
            ['basket','/orders/baskets','Refresh my baskets','[aria-label^="Saved basket legs "]'],
            ['alert','/alerts/price','Refresh my alerts and notifications','[aria-label="Saved price alerts"]']
        ]){
            await navigateOptIn('/orders');
            await wait("!!document.querySelector('.app-layout .orders-list .order-card')");
            const linkSelector='.app-layout a[href="'+route+'"]';
            await wait('!!document.querySelector('+JSON.stringify(linkSelector)+')');
            await evaluate('document.querySelector('+JSON.stringify(linkSelector)+').click()');
            await wait('location.pathname==='+JSON.stringify(route)+"&&!!document.querySelector('.app-layout .amo-page')");
            await wait(`Array.from(document.querySelectorAll('button')).some(b=>b.textContent===${JSON.stringify(refresh)}&&!b.disabled)`);
            await click(refresh);
            await wait('!!document.querySelector('+JSON.stringify(selector)+')');
            assert.ok((await evaluate('document.querySelector('+JSON.stringify(selector)+').innerText')).includes('NSE_EQ|INE000000001'));
            for(const width of [1280,768,400,320]){
                await send('Emulation.setDeviceMetricsOverride',{width,height:900,deviceScaleFactor:1,mobile:false});await sleep(150);
                assert.ok(await evaluate('document.documentElement.scrollWidth<=document.documentElement.clientWidth'),'actual '+name+' route overflow at '+width);
                assert.equal(await evaluate(`(()=>{const el=document.querySelector(${JSON.stringify(selector)});if(!el||el.tabIndex!==0)return false;el.focus();return document.activeElement===el;})()`),true,name+' route scroll region focus');
                await screenshot('actual-shell-'+name+'-'+width);
            }
            checks.push('Actual opt-in '+name+' entry link, protected route, saved listing, four viewport widths and labelled scroll focus');
        }
        // A committed cancellation must refresh the same account even after the source route unmounts.
        await evaluate("window.coreFixture.routeEvents=0;window.addEventListener('investsmart-account-changed',()=>window.coreFixture.routeEvents++)");
        for(const [name,route,refresh,selector,cancel] of [
            ['amo','/orders/after-market','Refresh my orders','[aria-label="Saved paper orders"]','Cancel paper order'],
            ['basket','/orders/baskets','Refresh my baskets','[aria-label^="Saved basket legs "]','Cancel remaining legs']
        ]){
            await navigateOptIn(route);
            await wait('location.pathname==='+JSON.stringify(route)+"&&!!document.querySelector('.app-layout .amo-page')");
            await wait(`Array.from(document.querySelectorAll('button')).some(b=>b.textContent===${JSON.stringify(refresh)}&&!b.disabled)`);
            await click(refresh);
            await wait('!!document.querySelector('+JSON.stringify(selector)+')');
            await evaluate("window.coreFixture.routeEvents=0;window.coreFixture.mode='route-cancel-delay'");
            await click(cancel);
            await wait('window.coreFixture.pending.length===1');
            await navigateOptIn('/orders');
            await wait("location.pathname==='/orders'&&!!document.querySelector('.app-layout .orders-list .order-card')");
            assert.equal(await evaluate('window.coreFixture.routeEvents'),0);
            await evaluate("window.coreFixture.mode='ready';window.coreFixture.pending.shift()()");
            await wait('window.coreFixture.routeEvents===1');
            await navigateOptIn(route);
            await wait('location.pathname==='+JSON.stringify(route)+"&&!!document.querySelector('.app-layout .amo-page')");
            await wait(`Array.from(document.querySelectorAll('button')).some(b=>b.textContent===${JSON.stringify(refresh)}&&!b.disabled)`);
            await click(refresh);
            await wait('!!document.querySelector('+JSON.stringify(selector)+')');
            assert.match(await evaluate('document.querySelector('+JSON.stringify(selector)+').innerText'),/cancelled/i);
            assert.equal(await evaluate(`Array.from(document.querySelectorAll('button')).some(b=>b.textContent===${JSON.stringify(cancel)})`),false);
            assert.equal(await evaluate(`window.coreFixture.calls.filter(c=>c.method==='delete'&&c.url.startsWith(${JSON.stringify(route+'/')})).length`),1);
            assert.equal(await evaluate('window.coreFixture.routeEvents'),1);
            checks.push('Actual '+name+' cancellation settles after same-session route exit; one account invalidation, one write, exact saved cancellation');
        }
        // Exercise real Portfolio tabs using the existing synthetic read fixtures.
        await navigateOptIn('/portfolio?tab=saved-combined');
        await wait("location.pathname==='/portfolio'&&document.querySelector('.main-content').innerText.includes('fund-1')");
        const fillOptIn=(selector,value)=>evaluate(`(()=>{const el=document.querySelector(${JSON.stringify(selector)});Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(el,${JSON.stringify(value)});el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));})()`);
        const portfolioTab=async(label,tab,selector)=>{
            await wait(`Array.from(document.querySelectorAll('.page-tabs button')).some(b=>b.textContent===${JSON.stringify(label)})`);
            await click(label);
            await wait(`location.pathname==='/portfolio'&&new URLSearchParams(location.search).get('tab')===${JSON.stringify(tab)}&&!!document.querySelector(${JSON.stringify(selector)})`);
            assert.equal(await evaluate(`Array.from(document.querySelectorAll('.page-tabs button')).find(b=>b.textContent===${JSON.stringify(label)}).getAttribute('aria-current')`),'page');
        };
        const portfolioWidths=async(name,selector,identity,focusRegion=false)=>{
            await wait('!!document.querySelector('+JSON.stringify(selector)+')');
            assert.ok((await evaluate('document.querySelector('+JSON.stringify(selector)+').innerText')).includes(identity),name+' exact saved identity');
            for(const width of [1280,768,400,320]){
                await send('Emulation.setDeviceMetricsOverride',{width,height:900,deviceScaleFactor:1,mobile:false});await sleep(150);
                assert.ok(await evaluate('document.documentElement.scrollWidth<=document.documentElement.clientWidth'),name+' actual portfolio overflow at '+width);
                if(focusRegion)assert.equal(await evaluate(`(()=>{const el=document.querySelector(${JSON.stringify(selector)});if(!el||el.tabIndex!==0)return false;el.focus();return document.activeElement===el;})()`),true,name+' scroll focus');
                await screenshot('actual-shell-'+name+'-'+width);
            }
            checks.push('Actual protected portfolio '+name+' tab, exact saved evidence and four viewport widths');
        };
        const settleInvestmentAfterRouteExit=async button=>{
            await evaluate("window.coreFixture.routeEvents=0;window.coreFixture.mode='route-investment-delay'");
            await click(button);
            await wait('window.coreFixture.pending.length===1');
            await navigateOptIn('/orders');
            await wait("location.pathname==='/orders'&&!!document.querySelector('.app-layout .orders-list .order-card')");
            assert.equal(await evaluate('window.coreFixture.routeEvents'),0);
            await evaluate("window.coreFixture.mode='ready';window.coreFixture.pending.shift()()");
            await wait('window.coreFixture.routeEvents===1');
        };
        const returnInvestment=async(tab,selector)=>{
            await navigateOptIn('/portfolio?tab='+tab);
            await wait(`location.pathname==='/portfolio'&&new URLSearchParams(location.search).get('tab')===${JSON.stringify(tab)}&&!!document.querySelector(${JSON.stringify(selector)})`);
        };
        await portfolioTab('Paper mutual fund execution','fund-executions','.fund-execution-management');
        await fillOptIn('#fund-history-heading ~ form input','synthetic-1');await click('Load saved history');
        await portfolioWidths('fund-history','[aria-label="Saved fund executions table"]','8.019000',true);
        await fillOptIn('.fund-execution-management > form input[maxlength="100"]','synthetic-1');
        await fillOptIn('.fund-execution-management > form input[maxlength="20"]','100.00');
        await settleInvestmentAfterRouteExit('Confirm reviewed execution');
        await returnInvestment('fund-executions','.fund-execution-management');
        await fillOptIn('[aria-label="Saved request recovery"] input',await evaluate('window.coreFixture.fundKey'));
        await click('Inspect saved execution');
        await wait('!!document.querySelector('+JSON.stringify('[aria-label="Confirmed saved execution"]')+')');
        assert.match(await evaluate("document.querySelector('.fund-execution-management').innerText"),/8[.]019000/);
        assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.method==='post'&&c.url==='/investments/fund-executions').length"),1);
        assert.equal(await evaluate('window.coreFixture.routeEvents'),1);
        checks.push('Actual fund execution survives route exit, invalidates account once, and recovers exact settled units without duplicate write');
        await portfolioTab('Paper SIP schedules','sip-schedules','.sip-management');
        await wait("!!document.querySelector('.sip-rows button')");
        await click('synthetic-1 — ₹100.00 — Active');
        await portfolioWidths('sip-occurrences','.sip-occurrence-scroll','PENDING',true);
        await portfolioTab('Paper ETF and bond requests','listed-executions','#listed-execution-title');
        await fillOptIn('.sip-management input[maxlength="12"]','INE000000001');await click('Read saved history');
        await portfolioWidths('listed-history','[aria-label="Saved request history"]','synthetic-listed-0001');
        await click('synthetic-listed-0001 — BUY 4 — PENDING');await click('Inspect exact saved outcome');
        const listedDetail='[aria-label="Saved listed investment evidence"]';
        await wait('!!document.querySelector('+JSON.stringify(listedDetail)+')');
        assert.ok((await evaluate('document.querySelector('+JSON.stringify(listedDetail)+').innerText')).includes('INE000000001'));
        await settleInvestmentAfterRouteExit('Cancel reviewed reservation');
        await returnInvestment('listed-executions','#listed-execution-title');
        await fillOptIn('.sip-management input[maxlength="12"]','INE000000001');
        await click('Read saved history');
        await wait('!!document.querySelector('+JSON.stringify('[aria-label="Saved request history"]')+')');
        await click('synthetic-listed-0001 — BUY 4 — CANCELLED');await click('Inspect exact saved outcome');
        await wait('!!document.querySelector('+JSON.stringify(listedDetail)+')');
        assert.match(await evaluate('document.querySelector('+JSON.stringify(listedDetail)+').innerText'),/CANCELLED/);
        assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.method==='post'&&c.url==='/investments/listed-executions/cancel').length"),1);
        assert.equal(await evaluate('window.coreFixture.routeEvents'),1);
        checks.push('Actual listed investment cancellation survives route exit, invalidates account once and recovers exact saved terminal state');
        await portfolioTab('Saved futures','saved-futures','#saved-derivative-title');
        await portfolioWidths('futures-history','[aria-label="Saved positions"]','NSE_FO|123',true);
        await portfolioTab('Saved secured options','saved-options','#saved-derivative-title');
        await portfolioWidths('option-history','[aria-label="Saved positions"]','NSE_FO|123',true);
        await click('Inspect');
        await wait("Array.from(document.querySelectorAll('button')).some(b=>b.textContent==='Request full paper closure'&&!b.disabled)");
        await settleInvestmentAfterRouteExit('Request full paper closure');
        await returnInvestment('saved-options','#saved-derivative-title');
        await wait('!!document.querySelector('+JSON.stringify('[aria-label="Saved positions"]')+')');
        await click('Inspect');
        await wait("document.querySelector('main').innerText.includes('Recorded terminal evidence')");
        assert.match(await evaluate("document.querySelector('.saved-derivative-detail').innerText"),/BOUGHT_BACK/);
        assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.method==='post'&&c.url.endsWith('/close')).length"),1);
        assert.equal(await evaluate('window.coreFixture.routeEvents'),1);
        checks.push('Actual secured derivative closure survives route exit, invalidates account once and recovers the terminal position');
        // The production Watchlist and listing picker use only the isolated synthetic adapter.
        const watchlistRoute='/market?tab=watchlist';
        const depthRegion='.watchlist-item [aria-label="Reviewed market depth"]';
        const bidRegion=depthRegion+' [aria-label="Bid levels"]';
        const askRegion=depthRegion+' [aria-label="Ask levels"]';
        const depthText=()=>evaluate('document.querySelector('+JSON.stringify(depthRegion)+').innerText');
        const waitDepth=()=>wait('!!document.querySelector('+JSON.stringify(depthRegion)+')&&Array.from(document.querySelectorAll('+JSON.stringify(depthRegion+' button')+')).some(b=>b.textContent==="Check market depth"&&!b.disabled)');
        const hasBids=()=>evaluate('!!document.querySelector('+JSON.stringify(bidRegion)+')');
        await navigateOptIn(watchlistRoute);
        await waitDepth();
        assert.equal(await hasBids(),false);
        await click('Check market depth');
        await wait('!!document.querySelector('+JSON.stringify(bidRegion)+')');
        assert.match(await depthText(),/100\.10/);
        assert.match(await depthText(),/9223372036854775807/);
        assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.url==='/market/depth/1').length"),1);
        for(const width of [1280,768,400,320]){
            await send('Emulation.setDeviceMetricsOverride',{width,height:900,deviceScaleFactor:1,mobile:false});await sleep(100);
            assert.ok(await evaluate('document.documentElement.scrollWidth<=document.documentElement.clientWidth'),'actual watchlist depth overflow at '+width);
            for(const selector of [bidRegion,askRegion]){
                assert.equal(await evaluate('(()=>{const el=document.querySelector('+JSON.stringify(selector)+');if(!el||el.tabIndex!==0)return false;el.focus();return document.activeElement===el;})()'),true,'actual depth region focus');
            }
            await screenshot('actual-watchlist-depth-'+width);
        }
        await evaluate("window.coreFixture.mode='depth-delay'");
        await click('Check market depth');
        await wait('window.coreFixture.pending.length===1');
        await wait("!!document.querySelector('button[aria-label=\"Change SYNTHETIC watchlist listing\"]')");
        await evaluate("document.querySelector('button[aria-label=\"Change SYNTHETIC watchlist listing\"]').click()");
        await wait("document.querySelectorAll('dialog[open] input[name=listing]').length===2");
        await evaluate("document.querySelectorAll('dialog[open] input[name=listing]')[1].click()");
        await click('Confirm listing');
        await wait("!document.querySelector('dialog[open]')&&document.querySelector('.watchlist-chart-link')?.getAttribute('href')?.includes('BSE_EQ')");
        await waitDepth();
        assert.equal(await hasBids(),false,'old listing levels must clear');
        await evaluate("window.coreFixture.mode='ready'");
        await click('Check market depth');
        await wait('!!document.querySelector('+JSON.stringify(bidRegion)+')');
        assert.match(await depthText(),/200\.10/);
        assert.doesNotMatch(await depthText(),/9223372036854775807/);
        assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.url==='/market/depth/2').length"),1);
        await evaluate("window.coreFixture.pending.shift()()");
        await sleep(200);
        assert.match(await depthText(),/200\.10/);
        assert.doesNotMatch(await depthText(),/100\.10|9223372036854775807/);
        for(const mode of ['depth-wrong','depth-stale']){
            await evaluate('window.coreFixture.mode='+JSON.stringify(mode));
            await click('Check market depth');
            await wait('document.querySelector('+JSON.stringify(depthRegion)+')?.innerText.includes("No levels are displayed")');
            assert.equal(await hasBids(),false);
        }
        await evaluate("window.coreFixture.mode='depth-delay'");
        await click('Check market depth');
        await wait('window.coreFixture.pending.length===1');
        await navigateOptIn('/orders');
        await wait("location.pathname==='/orders'&&!!document.querySelector('.orders-list .order-card')");
        await evaluate("window.coreFixture.mode='ready';window.coreFixture.pending.shift()()");
        await sleep(200);
        assert.equal(await hasBids(),false);
        await navigateOptIn(watchlistRoute);
        await waitDepth();
        assert.equal(await hasBids(),false,'route return must not restore stale snapshot');
        await click('Check market depth');
        await wait('!!document.querySelector('+JSON.stringify(bidRegion)+')');
        assert.match(await depthText(),/200\.10/);
        checks.push('Actual opt-in Watchlist route: exact synthetic depth, four viewport widths and focus, real listing picker replacement, late/wrong/stale snapshot refusal and fresh route return');
        await click('Sign out');
        await wait("location.pathname==='/login'&&!!document.querySelector('.login-page')");
        const privateCalls=await evaluate("window.coreFixture.calls.filter(c=>c.url.startsWith('/orders/after-market')||c.url.startsWith('/orders/baskets')||c.url.startsWith('/alerts/price')||c.url.startsWith('/investments/')||c.url.startsWith('/portfolio/saved-derivatives')||c.url==='/watchlist/me'||c.url.startsWith('/market/depth/')).length");
        for(const route of ['/orders/after-market','/orders/baskets','/alerts/price','/portfolio?tab=fund-executions','/portfolio?tab=sip-schedules','/portfolio?tab=listed-executions','/portfolio?tab=saved-futures','/portfolio?tab=saved-options','/market?tab=watchlist']){
            await navigateOptIn(route);
            await wait("location.pathname==='/login'&&!!document.querySelector('.login-page')");
            assert.equal(await evaluate("!!document.querySelector('.app-layout .amo-page')"),false);
        }
        assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.url.startsWith('/orders/after-market')||c.url.startsWith('/orders/baskets')||c.url.startsWith('/alerts/price')||c.url.startsWith('/investments/')||c.url.startsWith('/portfolio/saved-derivatives')||c.url==='/watchlist/me'||c.url.startsWith('/market/depth/')).length"),privateCalls);
        checks.push('Signed-out opt-in order, alert, portfolio and Watchlist routes do not read private projections');
        assert.deepEqual(errors,[]);
        await fs.writeFile(path.join(output,'results.json'),JSON.stringify({status:'PASS',checks,scope:'Isolated synthetic derivative closure and opt-in protected application routes; no backend or production flag or provider enabled.'},null,2));
        console.log(JSON.stringify({status:'PASS',checks}));
    }else{
    const setDates=()=>evaluate(`(()=>{const values=['2026-11-25T05:00','2026-11-25T06:00'];document.querySelectorAll('input[type=datetime-local]').forEach((el,i)=>{Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(el,values[i]);el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));});})()`);
    const visible=selector=>evaluate('!!document.querySelector('+JSON.stringify(selector)+')');
    const widths=async(name,selector)=>{
        for(const width of [1280,768,400,320]){
            await send('Emulation.setDeviceMetricsOverride',{width,height:900,deviceScaleFactor:1,mobile:false});await sleep(100);
            const layout=await evaluate(`(()=>{const limit=document.documentElement.clientWidth;return {client:limit,scroll:document.documentElement.scrollWidth,body:document.body.getBoundingClientRect().width,overflow:[...document.querySelectorAll('body *')].filter(el=>!el.closest('[role=region]')&&el.getBoundingClientRect().right>limit+1).slice(0,12).map(el=>({tag:el.tagName,classes:typeof el.className==='string'?el.className:'',right:Math.round(el.getBoundingClientRect().right)}))};})()`);
            await screenshot(name+'-'+width);
            assert.ok(layout.scroll<=layout.client,name+' overflow at '+width+': '+JSON.stringify(layout));
            assert.equal(await evaluate(`(()=>{const el=document.querySelector(${JSON.stringify(selector)});if(!el||el.tabIndex!==0)return false;el.focus();return document.activeElement===el;})()`),true,name+' scroll region focus');
        }
        checks.push(name+' desktop and narrow viewport layout; labelled scroll region focus');
    };
    await evaluate("document.querySelector('input[value=combined]').click()");
    await setDates();await click('Show report');
    await wait("!!document.querySelector('[aria-label=\"Selected report results\"]')");
    assert.match(await evaluate("document.querySelector('main').innerText"),/9,00,71,99,25,47,40,993.25/);
    assert.match(await evaluate("document.querySelector('main').innerText"),/ETF purchases and sales/);
    await click('Download loaded combined view (JSON)');
    let downloaded;
    for(let i=0;i<100;i++){downloaded=(await fs.readdir(downloads)).find(n=>n.endsWith('.json'));if(downloaded)break;await sleep(100);}
    assert.ok(downloaded,'actual browser JSON download');
    const saved=JSON.parse(await fs.readFile(path.join(downloads,downloaded),'utf8'));
    assert.equal(saved.listed.amounts.bond.purchaseCash,'9007199254740993.25');
    assert.equal(saved.funds.amounts.redemptionProceeds,'61.00');assert.equal(saved.journal.directChanges,undefined);
    assert.ok(!JSON.stringify(saved).includes('FIXTURE_PRIVATE_MARKER'));
    checks.push('Actual combined report JSON download and read-back preserves exact amounts and allowlist');
    await widths('combined-report','.report-table-scroll');
    await evaluate("window.coreFixture.mode='delay'");await click('Show report');
    await wait('window.coreFixture.pending.length===1');await click('Fixture switch account');
    await evaluate('window.coreFixture.pending.shift()()');await sleep(200);
    assert.equal(await visible('.report-table-scroll'),false);
    checks.push('Delayed private report cannot survive fixture account switch');
    for(const [screen,refresh,selector,cancel,recover] of [
        ['amo','Refresh my orders','[aria-label="Saved paper orders"]','Cancel paper order','Recover saved order'],
        ['basket','Refresh my baskets','[aria-label^="Saved basket legs "]','Cancel remaining legs','Recover saved basket'],
        ['alert','Refresh my alerts and notifications','[aria-label="Saved price alerts"]','Cancel alert','Inspect saved alert']
    ]){
        await click('Fixture '+screen);await wait("!!document.querySelector('.amo-page')");
        await wait(`Array.from(document.querySelectorAll('button')).some(b=>b.textContent===${JSON.stringify(refresh)}&&!b.disabled)`);
        await click(refresh);await wait('!!document.querySelector('+JSON.stringify(selector)+')');
        await widths(screen,selector);
        const contrast=await evaluate(`(()=>{
            const luminance=value=>{
                const rgb=value.match(/[\\d.]+/g).slice(0,3).map(n=>Number(n)/255);
                const linear=rgb.map(v=>v<=.04045?v/12.92:((v+.055)/1.055)**2.4);
                return .2126*linear[0]+.7152*linear[1]+.0722*linear[2];
            };
            return Array.from(document.querySelectorAll('.amo-page input:not(:disabled),.amo-page select:not(:disabled)')).map(el=>{
                const style=getComputedStyle(el);
                const fg=luminance(style.color),bg=luminance(style.backgroundColor);
                return {tag:el.tagName,fg:style.color,bg:style.backgroundColor,ratio:(Math.max(fg,bg)+.05)/(Math.min(fg,bg)+.05)};
            });
        })()`);
        assert.ok(contrast.length>=2,screen+' enabled form controls missing');
        assert.ok(contrast.every(c=>c.ratio>=4.5),screen+' form text contrast at 320px: '+JSON.stringify(contrast));
        checks.push(screen+' enabled form controls meet 4.5:1 text contrast at narrow viewport');
        await evaluate("window.coreFixture.mode='failure'");await click(refresh);
        await wait("!!document.querySelector('main [role=alert]')");
        assert.equal(await visible(selector),false);
        checks.push(screen+' failed refresh removes stale rows');
        await evaluate("window.coreFixture.mode='ready'");await click(refresh);await wait('!!document.querySelector('+JSON.stringify(selector)+')');
        await wait(`Array.from(document.querySelectorAll('button')).some(b=>b.textContent===${JSON.stringify(cancel)}&&!b.disabled)`);
        if(screen==='basket')await evaluate("window.coreFixture.mode='lost-cancel'");
        await click(cancel);
        if(screen==='basket'){
            await wait("!!document.querySelector('main [role=alert]')");assert.equal(await visible(selector),false);
            await evaluate("window.coreFixture.mode='ready'");await click(recover);
            await wait("document.querySelector('main').innerText.includes('Recovered saved basket: Cancelled')");
        }else{
            await wait(`Array.from(document.querySelectorAll('button')).some(b=>b.textContent===${JSON.stringify(refresh)}&&!b.disabled)`);
            await wait("document.querySelector('main').innerText.toLowerCase().includes('cancelled')");
        }
        await click(refresh);await wait('!!document.querySelector('+JSON.stringify(selector)+')');
        assert.equal(await evaluate(`Array.from(document.querySelectorAll('button')).some(b=>b.textContent===${JSON.stringify(cancel)})`),false);
        checks.push(screen+' terminal saved cancellation and lost-response recovery');
    }
    const fill=async(selector,value)=>evaluate(`(()=>{const el=document.querySelector(${JSON.stringify(selector)});Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(el,${JSON.stringify(value)});el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));})()`);
    const enabled=label=>wait(`Array.from(document.querySelectorAll('button')).some(b=>b.textContent===${JSON.stringify(label)}&&!b.disabled)`);
    await click('Fixture fund');await wait("!!document.querySelector('.fund-execution-management')");
    await fill('#fund-history-heading ~ form input','synthetic-1');await click('Load saved history');
    await wait("!!document.querySelector('[aria-label=\"Saved fund executions table\"]')");
    await widths('fund-history','[aria-label="Saved fund executions table"]');
    await fill('.fund-execution-management > form input[maxlength="100"]','synthetic-1');
    await fill('.fund-execution-management > form input[maxlength="20"]','100.00');
    await evaluate("window.coreFixture.mode='lost-investment'");await click('Confirm reviewed execution');
    await wait("document.querySelector('main').innerText.includes('Pending confirmation for request ID')");
    await enabled('Inspect saved execution');
    assert.equal(await visible('[aria-label="Saved fund executions table"]'),false);
    assert.equal(await evaluate("document.querySelector('.fund-execution-management > form button').disabled"),true);
    await evaluate("window.coreFixture.mode='ready'");await click('Inspect saved execution');
    await wait("!!document.querySelector('[aria-label=\"Confirmed saved execution\"]')");
    assert.match(await evaluate("document.querySelector('main').innerText"),/8\.019000/);
    checks.push('Fund uncertain mutation hides history and recovers exact settled units without retry');
    await click('Fixture sip');await wait("!!document.querySelector('.sip-rows button')");
    await click('synthetic-1 — ₹100.00 — Active');await wait("!!document.querySelector('.sip-occurrence-scroll')");
    await widths('sip-occurrences','.sip-occurrence-scroll');
    const sipLayout=await evaluate("(()=>{const el=document.querySelector('.sip-occurrence-scroll');return {client:el.clientWidth,scroll:el.scrollWidth,right:el.getBoundingClientRect().right,viewport:document.documentElement.clientWidth};})()");
    assert.ok(sipLayout.client>0&&sipLayout.scroll>sipLayout.client&&sipLayout.right<=sipLayout.viewport,'SIP occurrence columns remain accessible through contained horizontal scrolling: '+JSON.stringify(sipLayout));
    await evaluate("window.coreFixture.mode='lost-investment'");await click('Cancel schedule');
    await enabled('Inspect exact saved outcome');
    assert.equal(await visible('.sip-occurrence-scroll'),false);assert.equal(await visible('.sip-rows'),false);
    await evaluate("window.coreFixture.mode='ready'");await click('Inspect exact saved outcome');
    await wait("document.querySelector('main').innerText.includes('synthetic-1 — ₹100.00 — Inactive')");
    checks.push('SIP lost cancellation blocks stale schedule and occurrence reads until exact recovery');
    await click('Fixture listed');await wait("!!document.querySelector('#listed-execution-title')");
    await fill('.sip-management input[maxlength="12"]','INE000000001');await click('Read saved history');
    await wait("!!document.querySelector('[aria-label=\"Saved request history\"]')");
    await click('synthetic-listed-0001 — BUY 4 — PENDING');await click('Inspect exact saved outcome');
    await wait("!!document.querySelector('[aria-label=\"Saved listed investment evidence\"]')");
    await enabled('Cancel reviewed reservation');
    await evaluate("window.coreFixture.mode='lost-investment'");await click('Cancel reviewed reservation');
    await enabled('Inspect exact saved outcome');await wait("document.querySelector('main').innerText.includes('Outcome unconfirmed')");
    assert.equal(await visible('[aria-label="Saved request history"]'),false);
    assert.equal(await visible('[aria-label="Saved listed investment evidence"]'),false);
    await evaluate("window.coreFixture.mode='ready'");await click('Inspect exact saved outcome');
    await wait("document.querySelector('main').innerText.includes('Saved reservation cancelled.')");
    for(const width of [1280,768,400,320]){
        await send('Emulation.setDeviceMetricsOverride',{width,height:900,deviceScaleFactor:1,mobile:false});await sleep(100);
        assert.equal(await evaluate('document.documentElement.scrollWidth<=document.documentElement.clientWidth'),true,'listed overflow at '+width);
        await screenshot('listed-'+width);
    }
    checks.push('Listed exact cancellation recovery and responsive receipt; no automatic write retry');
    assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.method==='post'&&c.url.startsWith('/investments/')).length"),3);
    await click('Fixture depth');await enabled('Check market depth');await click('Check market depth');
    await wait("!!document.querySelector('[aria-label=\\\"Bid levels\\\"]')");
    assert.match(await evaluate("document.querySelector('main').innerText"),/9223372036854775807/);
    await widths('depth-bids','[aria-label="Bid levels"]');
    await widths('depth-asks','[aria-label="Ask levels"]');
    await click('Fixture change listing');assert.equal(await visible('[aria-label="Bid levels"]'),false);
    await evaluate("window.coreFixture.mode='depth-wrong'");await click('Check market depth');
    await wait("!!document.querySelector('main [role=alert]')");assert.equal(await visible('[aria-label="Ask levels"]'),false);
    await evaluate("window.coreFixture.mode='depth-delay'");await click('Check market depth');
    await wait('window.coreFixture.pending.length===1');await click('Fixture change listing');
    await evaluate('window.coreFixture.pending.shift()()');await sleep(200);
    assert.equal(await visible('[aria-label="Bid levels"]'),false);
    await evaluate("window.coreFixture.mode='depth-expiring'");await click('Check market depth');
    await wait("!!document.querySelector('[aria-label=\\\"Bid levels\\\"]')");
    await wait("document.querySelector('main').innerText.includes('Snapshot expired')");
    assert.equal(await visible('[aria-label="Bid levels"]'),false);assert.equal(await visible('[aria-label="Ask levels"]'),false);
    checks.push('Depth exact quantities, viewport/focus, listing changes, delayed response, mismatched identity and expiry');
    await click('Fixture derivatives');await wait("!!document.querySelector('[aria-label=\"Saved positions\"]')");
    await widths('saved-futures','[aria-label="Saved positions"]');
    await click('Inspect');await wait("!!document.querySelector('[aria-label=\"Saved daily marks\"]')");
    await widths('future-marks','[aria-label="Saved daily marks"]');
    assert.match(await evaluate("document.querySelector('main').innerText"),/Automatic liquidation is unsupported/);
    assert.equal(await evaluate("Array.from(document.querySelectorAll('button')).some(b=>b.textContent==='Request full paper closure')"),false);
    await evaluate("window.coreFixture.mode='derivative-delay'");await click('Inspect');
    await wait('window.coreFixture.pending.length===1');await click('Fixture change derivative kind');
    await evaluate('window.coreFixture.pending.shift()()');
    await wait("document.querySelector('main h2').textContent==='Saved secured options'&&!!document.querySelector('[aria-label=\"Saved positions\"]')");
    assert.equal(await visible('[aria-label="Saved daily marks"]'),false);
    await widths('saved-options','[aria-label="Saved positions"]');
    await evaluate("window.coreFixture.mode='derivative-wrong'");await click('Inspect');
    await wait("!!document.querySelector('.saved-derivative-detail [role=alert]')");
    assert.equal(await visible('.saved-derivative-amounts'),false);
    await evaluate("window.coreFixture.mode='ready'");await click('Inspect');
    await wait("!!document.querySelector('.saved-derivative-amounts')");
    assert.match(await evaluate("document.querySelector('.saved-derivative-detail').innerText"),/Original cash collateral/);
    await widths('option-detail','[aria-label="Saved positions"]');
    await click('Reload saved history');assert.equal(await visible('.saved-derivative-detail'),false);
    checks.push('Saved derivatives: marks, unsupported liquidation, default-off closure, cross-kind late response refusal and exact option identity');
    await click('Fixture portfolio');await wait("document.querySelector('main').innerText.includes('fund-1')");
    assert.match(await evaluate("document.querySelector('main').innerText"),/8\.019001/);
    assert.match(await evaluate("document.querySelector('main').innerText"),/No combined value, cost or profit/);
    assert.match(await evaluate("document.querySelector('main').innerText"),/Cash debt/);
    await click('Next');assert.match(await evaluate("document.querySelector('main').innerText"),/fund-6/);
    assert.doesNotMatch(await evaluate("document.querySelector('main').innerText"),/fund-1|Cash debt/);
    await click('Previous');
    for(const width of [1280,768,400,320]){
        await send('Emulation.setDeviceMetricsOverride',{width,height:900,deviceScaleFactor:1,mobile:false});await sleep(100);
        await screenshot('saved-combined-portfolio-'+width);
        assert.ok(await evaluate('document.documentElement.scrollWidth<=document.documentElement.clientWidth'),'saved combined portfolio overflow at '+width);
        assert.ok(await evaluate("(()=>{const b=document.querySelector('.saved-investment-portfolio nav button:last-child');b.focus();return document.activeElement===b&&b.getBoundingClientRect().height>=44;})()"));
    }
    await evaluate("window.coreFixture.mode='portfolio-invalid';window.dispatchEvent(new Event('investsmart-account-changed'))");
    await wait("!!document.querySelector('main [role=alert]')");assert.equal(await visible('.portfolio-holding-card'),false);
    await evaluate("window.coreFixture.mode='portfolio-partial'");await click('Reload saved evidence');
    await wait("document.querySelector('main').innerText.includes('Unavailable is not zero')");
    assert.match(await evaluate("document.querySelector('main').innerText"),/8\.019001/);
    await evaluate("window.coreFixture.mode='portfolio-delay';window.dispatchEvent(new Event('investsmart-account-changed'))");
    await wait('window.coreFixture.pending.length===1');assert.equal(await visible('.portfolio-holding-card'),false);
    await evaluate("window.coreFixture.mode='ready'");await click('Fixture switch account');
    await wait("document.querySelector('main').innerText.includes('fund-1')");
    await evaluate('window.coreFixture.pending.shift()()');await sleep(200);
    assert.doesNotMatch(await evaluate("document.querySelector('main').innerText"),/stale-fund-1/);
    checks.push('Combined saved portfolio exact units, no total inference, paging, focus, failed refresh, partial evidence and account isolation');
    await click('Fixture bond');await wait("!!document.querySelector('.bond-receipts')");
    await fill('.bond-receipts input[maxlength="12"]','INE000000002');
    await click('Read coupon history');await wait("!!document.querySelector('[aria-label=\"Saved coupon history\"]')");
    assert.match(await evaluate("document.querySelector('main').innerText"),/Posted paper income/);
    assert.match(await evaluate("document.querySelector('main').innerText"),/10\.50/);
    await fill('.bond-receipts input[maxlength="120"]','coupon-1');
    assert.equal(await visible('[aria-label="Saved coupon history"]'),false);
    await click('Inspect exact coupon receipt');await wait("!!document.querySelector('[aria-label=\"Exact saved coupon receipt\"]')");
    assert.match(await evaluate("document.querySelector('main').innerText"),/10\.50/);
    await evaluate("window.coreFixture.mode='bond-wrong'");await click('Inspect exact coupon receipt');
    await wait("!!document.querySelector('.bond-receipts [role=alert]')");assert.equal(await visible('[aria-label="Exact saved coupon receipt"]'),false);
    await evaluate("window.coreFixture.mode='ready'");await click('Read maturity receipt');
    await wait("!!document.querySelector('[aria-label=\"Saved maturity receipt\"]')");
    assert.match(await evaluate("document.querySelector('main').innerText"),/200\.00/);
    for(const width of [1280,768,400,320]){
        await send('Emulation.setDeviceMetricsOverride',{width,height:900,deviceScaleFactor:1,mobile:false});await sleep(100);
        await screenshot('bond-receipts-'+width);
        assert.ok(await evaluate('document.documentElement.scrollWidth<=document.documentElement.clientWidth'),'bond receipt overflow at '+width);
        assert.ok(await evaluate("(()=>{const b=document.querySelector('.bond-receipts button');b.focus();return document.activeElement===b&&b.getBoundingClientRect().height>=44;})()"));
    }
    await evaluate("window.coreFixture.mode='bond-missing'");await click('Read maturity receipt');
    await wait("document.querySelector('main').innerText.includes('No saved maturity receipt was found')");
    assert.doesNotMatch(await evaluate("document.querySelector('main').innerText"),/200\.00/);
    await evaluate("window.coreFixture.mode='bond-delay'");await click('Read coupon history');await wait('window.coreFixture.pending.length===1');
    await click('Fixture switch account');await evaluate('window.coreFixture.pending.shift()()');await sleep(200);
    assert.equal(await visible('[aria-label="Saved coupon history"]'),false);
    assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.url.includes('/listed-executions/bonds/')&&c.method!=='get').length"),0);
    checks.push('Bond receipt history, exact event identity, maturity, missing evidence, responsive controls and account isolation');
    await click('Fixture legacy');
    await wait("document.querySelector('[aria-label=\"Legacy account evidence\"] [role=status]')?.textContent==='Idle'&&document.querySelector('main').innerText.includes('order-')");
    const oldOwner=await evaluate('window.coreFixture.account');
    const oldBalance=oldOwner==='synthetic-a'?'12345':'67890';
    const nextOwner=oldOwner==='synthetic-a'?'synthetic-b':'synthetic-a';
    const nextBalance=nextOwner==='synthetic-a'?'12345':'67890';
    assert.match(await evaluate("document.querySelector('main').innerText"),new RegExp('Balance '+oldBalance));
    await evaluate("window.coreFixture.mode='legacy-delay'");await click('Reload legacy evidence');
    await wait('window.coreFixture.pending.length===1');
    await evaluate("window.coreFixture.mode='ready'");await click('Fixture switch account');
    await wait("document.querySelector('main').innerText.includes('Balance "+nextBalance+"')&&document.querySelector('main').innerText.includes('order-"+nextOwner+"')");
    await evaluate('window.coreFixture.pending.shift()()');await sleep(200);
    assert.doesNotMatch(await evaluate("document.querySelector('main').innerText"),new RegExp(oldBalance+'|order-'+oldOwner));
    await evaluate("window.coreFixture.mode='legacy-failure';window.dispatchEvent(new Event('investsmart-account-changed'))");
    await wait("document.querySelector('main').innerText.includes('Current account evidence is unavailable')");
    assert.match(await evaluate("document.querySelector('main').innerText"),/Balance unavailable/);
    assert.doesNotMatch(await evaluate("document.querySelector('main').innerText"),/order-synthetic/);
    await evaluate("window.coreFixture.mode='ready'");await click('Reload legacy evidence');
    await wait("document.querySelector('main').innerText.includes('Balance "+nextBalance+"')&&document.querySelector('main').innerText.includes('order-"+nextOwner+"')");
    await screenshot('protected-legacy-account-recovered');
    checks.push('Real protected subtree and legacy loader discard old owner responses and clear failed mutation evidence before recovery');
    await click('Fixture orders');
    await wait("!!document.querySelector('.orders-list .order-card')&&Array.from(document.querySelectorAll('button')).some(b=>b.textContent==='Cancel pending order'&&!b.disabled)");
    const orderOwner=await evaluate('window.coreFixture.account');
    assert.match(await evaluate("document.querySelector('.orders-list').innerText"),new RegExp('TRADE-'+orderOwner));
    await evaluate("window.coreFixture.mode='orders-delay'");
    await click('Refresh');await wait('window.coreFixture.pending.length===1');
    await evaluate("window.coreFixture.mode='orders-failure';window.dispatchEvent(new Event('investsmart-account-changed'))");
    await wait("document.querySelector('.orders-page').innerText.includes('Saved orders could not be verified.')");
    await evaluate('window.coreFixture.pending.shift()()');await sleep(200);
    assert.equal(await visible('.orders-list'),false);
    assert.doesNotMatch(await evaluate("document.querySelector('.orders-page').innerText"),/No paper orders yet/);
    await evaluate("window.coreFixture.mode='ready'");await click('Refresh');
    await wait("!!document.querySelector('.orders-list .order-card')");
    assert.match(await evaluate("document.querySelector('.orders-list').innerText"),new RegExp('TRADE-'+orderOwner));
    checks.push('Actual legacy Orders page refuses superseded history, distinguishes unavailable from empty and recovers saved rows');
    await evaluate("window.coreFixture.mode='conditional-lost';window.coreFixture.conditionalEvents=0;window.addEventListener('investsmart-account-changed',()=>window.coreFixture.conditionalEvents++)");
    await click('Cancel pending order');
    await wait("document.querySelector('.conditional-orders').innerText.includes('Saved conditional orders unavailable.')");
    assert.equal(await evaluate("Array.from(document.querySelectorAll('.conditional-orders button')).some(b=>b.textContent==='Cancel pending order')"),false);
    assert.doesNotMatch(await evaluate("document.querySelector('.conditional-orders').innerText"),/No conditional equity orders/);
    await evaluate("window.coreFixture.mode='ready'");await click('Refresh conditional orders');
    await wait("document.querySelector('.conditional-orders').innerText.includes('CANCELLED')");
    assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.method==='delete'&&c.url.startsWith('/orders/conditional/')).length"),1);
    assert.equal(await evaluate('window.coreFixture.conditionalEvents'),1);
    assert.equal(await evaluate("Array.from(document.querySelectorAll('.conditional-orders button')).some(b=>b.textContent==='Cancel pending order')"),false);
    await evaluate("document.querySelector('.conditional-orders article').scrollIntoView({block:'center',inline:'nearest'})");await sleep(200);
    assert.equal(await evaluate("(()=>{const r=document.querySelector('.conditional-orders article').getBoundingClientRect();return r.top>=0&&r.bottom<=innerHeight})()"),true);
    await screenshot('legacy-conditional-order-recovered');
    checks.push('Actual conditional order panel hides uncertain pending evidence and recovers exact cancellation without a repeated write');
    await wait("Array.from(document.querySelectorAll('.paper-activity button')).some(b=>b.textContent==='Cancel remaining'&&!b.disabled)");
    const paperOwner=await evaluate('window.coreFixture.account');
    assert.match(await evaluate("document.querySelector('.paper-activity').innerText"),new RegExp('PAPER-'+paperOwner));
    await evaluate("window.coreFixture.mode='paper-lost';window.coreFixture.paperEvents=0;window.addEventListener('investsmart-account-changed',()=>window.coreFixture.paperEvents++)");
    await click('Cancel remaining');
    await wait("document.querySelector('.paper-activity').innerText.includes('Activity could not be loaded.')");
    assert.equal(await evaluate("!!document.querySelector('.paper-activity .paper-metrics')"),false);
    assert.equal(await evaluate("Array.from(document.querySelectorAll('.paper-activity button')).some(b=>['Cancel remaining','Replace'].includes(b.textContent))"),false);
    assert.doesNotMatch(await evaluate("document.querySelector('.paper-activity').innerText"),/No paper tickets or linked exits yet/);
    await evaluate("window.coreFixture.mode='ready'");await click('Refresh activity');
    await wait("document.querySelector('.paper-activity').innerText.includes('CANCELLED')");
    assert.match(await evaluate("document.querySelector('.paper-activity').innerText"),new RegExp('PAPER-'+paperOwner));
    assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.method==='delete'&&c.url.startsWith('/orders/paper/')).length"),1);
    assert.equal(await evaluate('window.coreFixture.paperEvents'),1);
    assert.equal(await evaluate("Array.from(document.querySelectorAll('.paper-activity button')).some(b=>['Cancel remaining','Replace'].includes(b.textContent))"),false);
    await evaluate("document.querySelector('.paper-activity .paper-state.is-closed').scrollIntoView({block:'center',inline:'nearest'})");await sleep(200);
    assert.equal(await evaluate("(()=>{const r=document.querySelector('.paper-activity .paper-state.is-closed').getBoundingClientRect();return r.top>=0&&r.bottom<=innerHeight&&r.left>=0&&r.right<=innerWidth})()"),true);
    await screenshot('legacy-paper-activity-recovered');
    checks.push('Actual paper activity hides stale balances and controls after uncertain cancellation and recovers saved terminal evidence with one write');
    await send('Page.navigate',{url:origin+'/__core-check?shell=signed-in'});
    await wait("!!document.querySelector('.app-layout .orders-list .order-card')");
    assert.match(await evaluate("document.querySelector('.main-content').innerText"),/TRADE-synthetic-a/);
    assert.equal(await evaluate("document.querySelector('#main-navigation').inert"),true);
    assert.equal(await evaluate("!!document.querySelector('.app-layout a[href=\\\"/orders/after-market\\\"],.app-layout a[href=\\\"/orders/baskets\\\"],.app-layout a[href=\\\"/alerts/price\\\"]')"),false);
    checks.push('Default-off actual application hides AMO, basket and alert entry links');
    for(const width of [1280,768,400,320]){
        await send('Emulation.setDeviceMetricsOverride',{width,height:900,deviceScaleFactor:1,mobile:false});await sleep(150);
        assert.equal(await evaluate("document.documentElement.scrollWidth<=document.documentElement.clientWidth"),true,'actual shell overflow at '+width);
        await screenshot('actual-shell-orders-'+width);
    }
    await evaluate("document.querySelector('.menu-button').click()");
    await wait("document.querySelector('.menu-button').getAttribute('aria-expanded')==='true'&&!document.querySelector('#main-navigation').inert");
    await evaluate("document.querySelector('#main-navigation a[href=\"/orders\"]').focus()");
    assert.equal(await evaluate("document.activeElement.getAttribute('href')"),'/orders');
    await evaluate("window.dispatchEvent(new KeyboardEvent('keydown',{key:'Escape',bubbles:true}))");
    await wait("document.querySelector('.menu-button').getAttribute('aria-expanded')==='false'&&document.querySelector('#main-navigation').inert");
    checks.push('Actual App, AuthProvider, Layout and Orders route render synthetic owner evidence at four widths; navigation opens, focuses and closes');
    // Use the actual BrowserRouter, not the isolated component switcher.
    const navigateShell=route=>evaluate(`history.pushState(null,'','${route}');window.dispatchEvent(new PopStateEvent('popstate'))`);
    await navigateShell('/market?tab=watchlist');
    await wait("!!document.querySelector('.watchlist-item .watchlist-chart-link')");
    await wait("document.querySelector('.watchlist-refresh-button')?.textContent==='Refresh prices'");
    assert.equal(await visible('.watchlist-item [aria-label="Reviewed market depth"]'),false);
    assert.equal(await evaluate("window.coreFixture.calls.some(c=>c.url.startsWith('/market/depth/'))"),false);
    checks.push('Default-off actual Watchlist route renders saved listing without depth controls or depth reads');
    await navigateShell('/reports');
    await wait("location.pathname==='/reports'&&!!document.querySelector('.app-layout .reports-page')");
    await evaluate("document.querySelector('input[value=combined]').click()");
    await setDates();await click('Show report');
    await wait("!!document.querySelector('.app-layout .report-table-scroll')");
    assert.match(await evaluate("document.querySelector('.main-content').innerText"),/9,00,71,99,25,47,40,993.25/);
    await widths('actual-shell-combined-report','.report-table-scroll');
    await evaluate("window.coreFixture.mode='delay'");await click('Show report');
    await wait('window.coreFixture.pending.length===1');
    await navigateShell('/portfolio?tab=saved-combined');
    await wait("location.pathname==='/portfolio'&&document.querySelector('.main-content').innerText.includes('fund-1')");
    await evaluate("window.coreFixture.mode='ready';window.coreFixture.pending.shift()()");
    await sleep(200);
    assert.equal(await visible('.report-table-scroll'),false);
    assert.match(await evaluate("document.querySelector('.main-content').innerText"),/8\.019001/);
    assert.match(await evaluate("document.querySelector('.main-content').innerText"),/No combined value, cost or profit/);
    assert.equal(await evaluate("Array.from(document.querySelectorAll('.page-tabs button')).some(b=>['Paper mutual fund execution','Paper SIP schedules','Paper ETF and bond requests','Saved futures','Saved secured options'].includes(b.textContent))"),false);
    checks.push('Default-off actual portfolio hides opt-in investment and derivative tabs');
    for(const width of [1280,768,400,320]){
        await send('Emulation.setDeviceMetricsOverride',{width,height:900,deviceScaleFactor:1,mobile:false});await sleep(150);
        await screenshot('actual-shell-combined-portfolio-'+width);
        assert.ok(await evaluate('document.documentElement.scrollWidth<=document.documentElement.clientWidth'),'actual combined portfolio overflow at '+width);
    }
    await navigateShell('/reports');
    await wait("location.pathname==='/reports'&&!!document.querySelector('.app-layout .reports-page')");
    assert.equal(await visible('.report-table-scroll'),false);
    assert.equal(await evaluate("!!document.querySelector('input[type=datetime-local]').value"),false);
    checks.push('Actual report and combined portfolio routes preserve exact separate evidence; late report discarded on route exit and return');
    await navigateShell('/orders');
    await wait("!!document.querySelector('.app-layout .orders-list .order-card')");
    await click('Sign out');
    await wait("location.pathname==='/login'&&!!document.querySelector('.login-page')");
    assert.equal(await evaluate("!!document.querySelector('.app-layout')"),false);
    assert.doesNotMatch(await evaluate("document.body.innerText"),/TRADE-synthetic-a|PAPER-synthetic-a/);
    assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.method==='post'&&c.url==='/auth/logout').length"),1);
    await evaluate("history.pushState(null,'','/orders');window.dispatchEvent(new PopStateEvent('popstate'))");
    await wait("location.pathname==='/login'");
    assert.equal(await evaluate("!!document.querySelector('.app-layout')"),false);
    await screenshot('actual-shell-signed-out');
    checks.push('Actual shell sign out removes private evidence and refuses subsequent protected navigation; one synthetic logout');
    await send('Page.navigate',{url:origin+'/__core-check?shell=signed-in'});
    await wait("!!document.querySelector('.app-layout .orders-list .order-card')");
    await evaluate("window.coreFixture.mode='shell-expired'");
    await click('Refresh');
    await wait("location.pathname==='/login'&&!!document.querySelector('.login-page')");
    assert.equal(await evaluate("!!document.querySelector('.app-layout')"),false);
    assert.doesNotMatch(await evaluate("document.body.innerText"),/TRADE-synthetic-a|PAPER-synthetic-a/);
    assert.equal(await evaluate("window.coreFixture.calls.filter(c=>c.method==='post'&&c.url==='/auth/logout').length"),0);
    await screenshot('actual-shell-session-expired');
    checks.push('Actual current-session 401 intercept ends synthetic session and removes protected financial evidence');
    await send('Page.navigate',{url:origin+'/__core-check?shell=signed-out'});
    await wait("location.pathname==='/login'&&!!document.querySelector('.login-page')");
    for(const route of ['/reports','/portfolio?tab=saved-combined','/orders']){
        await navigateShell(route);
        await wait("location.pathname==='/login'&&!!document.querySelector('.login-page')");
        assert.equal(await visible('.app-layout'),false);
    }
    assert.equal(await evaluate("window.coreFixture.calls.some(c=>c.url==='/orders/me'||c.url==='/orders/paper'||c.url==='/orders/conditional'||c.url.startsWith('/reports/')||c.url.startsWith('/portfolio/'))"),false);
    checks.push('Actual initial signed-out deep route and subsequent protected report/portfolio/orders navigation never request private projections');
    assert.deepEqual(errors,[]);
    await fs.writeFile(path.join(output,'results.json'),JSON.stringify({status:'PASS',checks,scope:'Actual mounted React components in isolated Chromium with synthetic adapter, viewport and focus checks, real browser download; includes actual application router/shell with synthetic session adapter; not real server authentication, physical devices, trusted data or production acceptance.'},null,2));
    console.log(JSON.stringify({status:'PASS',checks}));
    }
} catch(error){
    const failure={status:'FAIL',checks,error:error instanceof Error?error.message:String(error),browserExit,scope:'Synthetic isolated Chromium acceptance; failure is not a pass.'};
    await fs.writeFile(path.join(output,'results.json'),JSON.stringify(failure,null,2));
    console.error(JSON.stringify(failure));
    throw error;
} finally {
    socket?.close();browser?.kill();
    // Keep bounded startup diagnostics; remove disposable debugger URLs from artifacts.
    await fs.writeFile(path.join(output,'chromium-stderr.log'),browserStderr.replace(/ws:\/\/127\.0\.0\.1:[0-9]+\/[^\s]+/g,'[local debugger URL]'));
    await server?.close();
    await fs.rm(profile,{recursive:true,force:true}).catch(()=>{});
}
