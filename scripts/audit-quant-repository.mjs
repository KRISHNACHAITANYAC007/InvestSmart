import {spawnSync} from 'node:child_process';
import {readFileSync,writeFileSync,mkdirSync} from 'node:fs';
import {createHash} from 'node:crypto';
const listed=spawnSync('git',['ls-files','-z'],{encoding:'utf8',windowsHide:true});if(listed.status!==0)throw Error('Cannot inventory tracked repository');
const paths=listed.stdout.split('\0').filter(p=>p&&(/\.(java|jsx?|mjs|css|sql|md)$/.test(p)||p.endsWith('pom.xml')||p.endsWith('package.json')));
const files=paths.map(path=>{const source=readFileSync(path,'utf8');return {path,lines:source.split('\n').length,sha256:createHash('sha256').update(source).digest('hex'),headings:path.endsWith('.md')?[...source.matchAll(/^#{1,3} (.+)$/gm)].map(m=>m[1]):undefined,package:path.endsWith('.java')?source.match(/^package ([^;]+);/m)?.[1]:undefined};});
mkdirSync('target',{recursive:true});writeFileSync('target/quant-repository-audit.json',JSON.stringify({scope:'Tracked-file static inventory and fingerprints; not a claim of complete semantic/security review. Ignored credentials/scratch/node_modules excluded.',files},null,2));console.log(JSON.stringify({inventoriedFiles:files.length,java:files.filter(f=>f.path.endsWith('.java')).length,documents:files.filter(f=>f.path.endsWith('.md')).length,scope:'Static inventory only; detailed review remains incremental.'}));
