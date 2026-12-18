"use strict";
const test=require("node:test"),assert=require("node:assert/strict"),fs=require("node:fs"),http=require("node:http"),vm=require("node:vm"),path=require("node:path");
const source=fs.readFileSync(path.join(__dirname,"sec03-https-proxy.cjs"),"utf8").split('let password = "";')[0]+"\nmodule.exports=handle;";
const token="b".repeat(43);
function handler(tamper){
 const module={exports:{}};
 const fakeFs=new Proxy(fs,{get(target,key){if(key!=="readFileSync")return target[key];return (file,...args)=>{
   const data=target.readFileSync(file,...args);
   if(tamper && String(file).endsWith(tamper))return Buffer.concat([Buffer.from(data),Buffer.from("tampered")]);
   return data;
 };}});
 vm.runInNewContext(source,{module,__dirname,Buffer,URL,console,process:{env:{LOCALAPPDATA:process.env.LOCALAPPDATA,SEC03_PROXY_TOKEN:token}},require:name=>name==="node:fs"?fakeFs:require(name)});
 return module.exports;
}
function listen(s,port=0){return new Promise((resolve,reject)=>{s.once("error",reject);s.listen(port,"127.0.0.1",()=>resolve(s.address().port));});}
function close(s){return new Promise(resolve=>s.close(resolve));}
function request(port,url,headers={}){return new Promise((resolve,reject)=>{http.get({hostname:"127.0.0.1",port,path:url,headers:{host:"localhost:18447",...headers}},res=>{let body="";res.on("data",b=>body+=b);res.on("end",()=>resolve({status:res.statusCode,body}));}).on("error",reject);});}
function rawRequest(port,headers){return new Promise((resolve,reject)=>{
 const socket=require("node:net").connect(port,"127.0.0.1",()=>socket.write("GET / HTTP/1.1\r\n"+headers+"\r\nConnection: close\r\n\r\n"));let text="";
 socket.setTimeout(5000,()=>socket.destroy(new Error("raw request timeout")));
 socket.on("data",data=>text+=data);socket.on("error",reject);socket.on("end",()=>resolve(Number(/^HTTP\/1\.[01] (\d+)/.exec(text)?.[1])));
});}
test("runtime proxy routes and fail-closed integrity checks",async()=>{
 let upstream;
 const proxy=http.createServer(handler());const port=await listen(proxy);
 try{
  assert.equal((await request(port,"/")).status,200);
  assert.equal((await request(port,"/account")).status,200);
  assert.equal((await request(port,"/",{host:"evil.invalid"})).status,403);
  assert.equal((await request(port,"/",{origin:"https://evil.invalid"})).status,403);
  assert.equal(await rawRequest(port,"Host: localhost:18447\r\nHost: evil.invalid"),400);
  assert.equal(await rawRequest(port,"Host: localhost:18447\r\nOrigin: https://localhost:18447\r\nOrigin: https://evil.invalid"),400);
  for(const url of ["/../secret","/%2e%2e/secret","//evil","/a%2fb","/a\\b"])assert.equal((await request(port,url)).status,400);
  assert.equal((await request(port,"/api/health")).status,502);
  upstream=http.createServer((req,res)=>{assert.equal(req.headers["x-sec03-proxy"],token);assert.equal(req.headers["x-forwarded-host"],undefined);res.end("mock-only");});
  await listen(upstream,18448);
  assert.equal((await request(port,"/api/health",{"x-sec03-proxy":"client-forgery","x-forwarded-host":"evil"})).body,"mock-only");
  assert.equal((await request(port,"/api/health",{"connection":"x-sec03-proxy","x-sec03-proxy":"client-forgery"})).body,"mock-only");
 }finally{await close(proxy);if(upstream)await close(upstream);}
 const tampered=http.createServer(handler("index.html"));const tp=await listen(tampered);
 try{assert.equal((await request(tp,"/")).status,503);}finally{await close(tampered);}
 assert.throws(()=>handler("sec03-frontend-integrity.json"),/integrity/);
});
