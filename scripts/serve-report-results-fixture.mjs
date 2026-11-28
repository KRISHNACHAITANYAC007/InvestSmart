import path from 'node:path';
import {createRequire} from 'node:module';
import {fileURLToPath,pathToFileURL} from 'node:url';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
const require=createRequire(path.join(root,'frontend/package.json'));
const {createServer}=await import(pathToFileURL(require.resolve('vite')).href);
const {default:react}=await import(pathToFileURL(require.resolve('@vitejs/plugin-react')).href);
const server=await createServer({configFile:false,root:path.join(root,'frontend'),plugins:[react(),{name:'synthetic-report-display',configureServer(vite){vite.middlewares.use(async(req,res,next)=>{
    const url=new URL(req.url,'http://127.0.0.1');const scenario=['complete','unavailable','empty','truncated'].includes(url.searchParams.get('case'))?url.searchParams.get('case'):'complete';if(url.pathname!=='/__report-results'&&url.pathname!=='/__report-frame')return next();
    const entry='/@fs/'+path.join(root,'scripts/fixtures/report-results-browser.jsx').replaceAll('\\','/');
    const body=url.pathname==='/__report-frame'?`<div id="root"></div><script type="module" src="${entry}"></script>`:`<h1>Local synthetic report layout</h1><p>No backend or real account is used.</p><nav>${['complete','unavailable','empty','truncated'].map(name=>`<a href="?case=${name}&width=${url.searchParams.get('width')==='320'?'320':'960'}">${name}</a> `).join('')} <a href="?width=320&case=${scenario}">320px view</a> <a href="?width=960&case=${scenario}">Desktop view</a></nav><iframe title="Synthetic report result viewport" width="${url.searchParams.get('width')==='320'?320:960}" height="850" src="/__report-frame?case=${scenario}"></iframe>`;
    res.setHeader('Content-Type','text/html');res.end(await vite.transformIndexHtml(url.pathname,`<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><title>Synthetic report layout</title></head><body>${body}</body></html>`));
});}}],server:{host:'127.0.0.1',port:0,fs:{allow:[root]}}});
await server.listen();console.log(`http://127.0.0.1:${server.httpServer.address().port}/__report-results`);
