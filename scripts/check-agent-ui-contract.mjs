import {readFileSync} from 'node:fs';
import {createHash} from 'node:crypto';
import {validAgentReply} from '../frontend/src/api/agentPresentation.js';

try {
    const paths=process.argv.slice(2);
    if(paths.length!==1)throw Error();
    const source=readFileSync(paths[0],'utf8'), reply=JSON.parse(source);
    if(!validAgentReply(reply,'OVERVIEW') || reply.analysis.status!=='EMPTY_EQUITY_VIEW'
        || reply.analysis.evidence.holdings.length!==0)throw Error();
    console.log(JSON.stringify({contractAccepted:true,sha256:createHash('sha256').update(source).digest('hex'),
        status:reply.analysis.status,holdings:0,scope:'Synthetic empty-account MockMvc response accepted by production frontend guard; no rendered/live-model acceptance.'}));
} catch {
    console.error('Agent UI contract rejected: missing or incompatible synthetic response; contents not printed.');
    process.exitCode=1;
}
