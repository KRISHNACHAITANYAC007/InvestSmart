import {readFileSync} from 'node:fs';
import {createHash} from 'node:crypto';
import {validReport} from '../frontend/src/api/reportPresentation.js';
try{
    const paths=process.argv.slice(2);if(paths.length!==2)throw Error();
    const checks=paths.map(path=>{const text=readFileSync(path,'utf8');const data=JSON.parse(text);if(!validReport(data,{from:'2026-11-25T05:00:00Z',to:'2026-11-25T05:00:01Z'}))throw Error();return {sha256:createHash('sha256').update(text).digest('hex'),initialized:data.coverage.initialized,rows:data.rows.length};});
    if(!checks.some(c=>c.initialized&&c.rows===1)||!checks.some(c=>!c.initialized&&c.rows===0))throw Error();
    console.log(JSON.stringify({contractAccepted:true,checks,scope:'Synthetic MockMvc JSON accepted by production frontend validator; no rendered or live-account acceptance.'}));
}catch{console.error('Report UI contract rejected: missing or incompatible synthetic responses; source contents not printed.');process.exitCode=1;}
