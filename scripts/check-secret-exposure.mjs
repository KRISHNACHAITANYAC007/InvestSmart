import {spawnSync} from 'node:child_process';
import {readFileSync,writeFileSync,lstatSync,realpathSync} from 'node:fs';
import {resolve,isAbsolute} from 'node:path';
import {fileURLToPath} from 'node:url';

// Never return matching text, credentials, identities, or raw Git diagnostics.
export function scanText(text,path){
    const findings=[];
    const patterns=[
        ['jwt',/\beyJ[A-Za-z0-9_-]{12,}\.[A-Za-z0-9_-]{12,}\.[A-Za-z0-9_-]{12,}/g],
        ['private-key',/-----BEGIN (?:RSA |EC |OPENSSH |ENCRYPTED |DSA )?PRIVATE KEY-----/g],
        ['provider-token',/\b(?:ghp_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{30,}|AKIA[A-Z0-9]{16}|AIza[A-Za-z0-9_-]{35}|sk-(?:proj-)?[A-Za-z0-9_-]{32,})/g],
        ['password-field',/["'](?:password|currentPassword|newPassword)["']\s*:\s*["']([^"'\r\n]+)["']/gi],
        ['secret-property',/^[ \t]*(?:export[ \t]+)?(?:spring\.datasource\.password|spring\.mail\.password|jwt\.secret|upstox\.api\.token|investsmart\.security\.encryption-key|investsmart\.ai\.api-key|(?:DB|SMTP|MYSQL|MYSQL_ROOT)_PASSWORD|JWT_SECRET|SECURITY_ENCRYPTION_KEY|UPSTOX_API_TOKEN|AI_CHAT_API_KEY|C03_(?:DB_PASSWORD|DB_ROOT_PASSWORD|JWT_SECRET|ENCRYPTION_KEY))[ \t]*[=:][ \t]*([^\r\n]+)/gmi]
    ];
    for(const [kind,pattern] of patterns)for(const match of text.matchAll(pattern)){
        const value=match[1]||match[0];
        if(kind==='secret-property'){
            const trimmed=value.trim();
            const quoted=/^(["'])(.*)\1$/.exec(trimmed);
            const literal=quoted?.[2]??trimmed;
            if(!literal||(!quoted&&literal.startsWith('#'))||/^(?:\$\{[^{}]*\}|\{\{[^{}]*\}\}|\$\([^()]*\))$/.test(literal))continue;
        }else if(value.includes('${')||value.includes('{{')||value.trim().startsWith('$(')||/^\s*(?:#|$)/.test(value))continue;
        findings.push({path,line:text.slice(0,match.index).split('\n').length,kind,context:/src\/test\/|\.test\.|\.example$/.test(path)?'fixture-or-template-review':'review-required'});
    }
    return findings;
}
function git(args,input){
    const r=spawnSync('git',args,{input,encoding:null,windowsHide:true,timeout:60000,maxBuffer:64*1024*1024});
    if(r.error||r.status!==0)throw Error('Git exposure scan failed; no raw diagnostics reproduced');
    return r.stdout;
}
/** Static working-tree scan only. Never traverse symlinks/junctions or shared hard links. */
export function scanCurrentFiles(paths,root=process.cwd()){
    const current=[],skipped=[],base=realpathSync(root);
    for(const path of new Set(paths)){
        const parts=path.split('/');
        if(isAbsolute(path)||path.includes('\\')||parts.some(part=>!part||part==='.'||part==='..')){skipped.push({path,reason:'unsafe-path'});continue;}
        let file=base,stat,reason=null;
        for(const part of parts){
            file=resolve(file,part);
            try{stat=lstatSync(file);}catch(error){
                if(error.code==='ENOENT'||error.code==='ENOTDIR'){reason='missing';break;}
                throw Error('Working-tree path inspection failed; no raw diagnostics reproduced');
            }
            if(stat.isSymbolicLink()){reason='symbolic-link';break;}
        }
        if(reason){skipped.push({path,reason});continue;}
        if(!stat.isFile()){skipped.push({path,reason:'not-regular-file'});continue;}
        if(stat.nlink>1){skipped.push({path,reason:'shared-hard-link'});continue;}
        if(stat.size>2*1024*1024){skipped.push({path,reason:'size-limit'});continue;}
        const bytes=readFileSync(file);if(bytes.includes(0)){skipped.push({path,reason:'binary'});continue;}
        current.push(...scanText(bytes.toString('utf8'),path));
    }
    return {current,skipped};
}
export function review(){
    const paths=git(['ls-files','--cached','--others','--exclude-standard','-z']).toString().split('\0').filter(Boolean);
    const {current,skipped}=scanCurrentFiles(paths);
    const objects=git(['rev-list','--objects','--all']).toString().trim().split('\n').map(line=>{const at=line.indexOf(' ');return {id:at<0?line:line.slice(0,at),path:at<0?'':line.slice(at+1)};});
    const inventory=git(['cat-file','--batch-check=%(objectname) %(objecttype) %(objectsize)'],Buffer.from(objects.map(o=>o.id).join('\n')+'\n')).toString().trim().split('\n');
    const blobs=[];
    for(let i=0;i<inventory.length;i++){const [id,type,size]=inventory[i].split(' ');if(type==='blob'){if(Number(size)<=2*1024*1024)blobs.push({...objects[i],id,size:Number(size)});else skipped.push({path:objects[i].path,blob:id,reason:'history-size-limit'});}}
    const history=[];let binaryHistory=0;
    if(blobs.length){const batch=git(['cat-file','--batch'],Buffer.from(blobs.map(o=>o.id).join('\n')+'\n'));let offset=0;
        for(const blob of blobs){const end=batch.indexOf(10,offset);if(end<0)throw Error('Incomplete Git blob response');const header=batch.subarray(offset,end).toString().split(' ');if(header[0]!==blob.id||header[1]!=='blob'||Number(header[2])!==blob.size)throw Error('Unexpected Git blob response');const bytes=batch.subarray(end+1,end+1+blob.size);if(bytes.length!==blob.size)throw Error('Truncated Git blob');offset=end+1+blob.size+1;if(bytes.includes(0)){binaryHistory++;continue;}history.push(...scanText(bytes.toString('utf8'),blob.path).map(f=>({...f,blob:blob.id})));}
    }
    return {at:new Date().toISOString(),reachableCommits:Number(git(['rev-list','--all','--count']).toString()),historyBlobs:blobs.length,binaryHistory,current,history,skipped,scope:'Current tracked/nonignored regular text (excluding links) and all locally reachable Git blobs up to2MiB; static workspace only, not race-safe against concurrent path replacement; no remote fetch, unreachable objects, Git-LFS contents or unknown-secret guarantee. Findings require private review; fixtures are not automatically waived.'};
}
if(process.argv[1]&&resolve(process.argv[1])===fileURLToPath(import.meta.url)){
    try {const report=review();writeFileSync(process.argv[2]||'target/secret-exposure-review.json',JSON.stringify(report,null,2));console.log(JSON.stringify({reachableCommits:report.reachableCommits,historyBlobs:report.historyBlobs,currentFindings:report.current.length,historyFindings:report.history.length}));}
    catch {console.error('Exposure review incomplete; no secret values or raw diagnostics printed.');process.exitCode=1;}
}
