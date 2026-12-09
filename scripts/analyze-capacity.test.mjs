import {test} from 'node:test';
import assert from 'node:assert/strict';
import {analyze,analyzeWorkspace} from './analyze-capacity.mjs';
import {mkdtempSync,writeFileSync,rmSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
test('missing resource evidence cannot certify monitoring or leak acceptance',()=>{
    const a=analyze({fullDuration:false,thresholdsPassed:true,financialReconciliation:true},[],[],[]);
    assert.equal(a.monitoring,'BLOCKED');assert.equal(a.memory.assessment,'INCONCLUSIVE');assert.equal(a.fullDuration,false);
});
test('financial failure remains failed despite good latency and resource data',()=>{
    const a=analyze({thresholdsPassed:true,financialReconciliation:false},[],[],[]);assert.equal(a.workload,'FAIL');
});
test('growth across GC observations requests investigation',()=>{
    const samples=Array.from({length:8},(_,i)=>({wallMillis:i*5000,phase:'steady',gc:[{count:i}],memoryPools:[{postGcUsed:100+i*25}],hikari:{active:1,max:12},database:[{Variable_name:'Threads_connected',Value:'2'}],heapUsed:200,heapMax:1000}));
    samples.push({...samples[0],wallMillis:40000,phase:'cooldown'});
    const a=analyze({completed:true,fullDuration:false,thresholdsPassed:true,financialReconciliation:true},samples,[],[{ok:true,at:new Date(0).toISOString()},{ok:true,at:new Date(5000).toISOString()}]);
    assert.equal(a.monitoring,'PASS');assert.equal(a.memory.assessment,'INVESTIGATE');
    assert.equal(a.fullDuration,false);assert.equal(a.capacityAcceptance,'BLOCKED');
});
test('an interrupted result cannot certify workload, capacity or memory despite optimistic flags',()=>{
    const a=analyze({completed:true,interrupted:true,fullDuration:true,thresholdsPassed:true,financialReconciliation:true},[],[],[]);
    assert.equal(a.workload,'FAIL');assert.equal(a.capacityAcceptance,'BLOCKED');assert.equal(a.memory.assessment,'INCONCLUSIVE');
});
test('missing completion and missing database telemetry fail closed',()=>{
    const a=analyze({thresholdsPassed:true,financialReconciliation:true},[{wallMillis:0,phase:'steady',gc:[],database:[],hikari:{max:12,active:0}}],[],[]);
    assert.equal(a.workload,'FAIL');assert.equal(a.monitoring,'BLOCKED');
});
test('only a complete continuous full workload can certify capacity',()=>{
    const samples=Array.from({length:480},(_,i)=>({wallMillis:i*5000,phase:i<360?'steady':i<420?'burst':'cooldown',heapUsed:100,heapMax:1000,hikari:{max:12,active:0},database:[{Variable_name:'Threads_connected',Value:'2'}],gc:[{count:i}],memoryPools:[{postGcUsed:100}]}));
    const containers=samples.map(s=>({at:new Date(s.wallMillis).toISOString(),ok:true}));
    const result={completed:true,fullDuration:true,thresholdsPassed:true,financialReconciliation:true,steady:{seconds:1800,scheduled:54000},burst:{seconds:300,scheduled:18000}};
    assert.equal(analyze(result,samples,[],containers).capacityAcceptance,'PASS');
    const short=analyze(result,samples,[],containers.slice(0,2));
    assert.equal(short.fullContainerCoverage,false);assert.equal(short.monitoring,'BLOCKED');assert.equal(short.capacityAcceptance,'BLOCKED');
    const late=analyze(result,samples,[],containers.slice(10));
    assert.equal(late.fullContainerCoverage,false);assert.equal(late.capacityAcceptance,'BLOCKED');
    const wrongWindow=containers.map(c=>({...c,at:new Date(Date.parse(c.at)+3_600_000).toISOString()}));
    assert.equal(analyze(result,samples,[],wrongWindow).capacityAcceptance,'BLOCKED');
    const interrupted=[...containers];interrupted[200]={...interrupted[200],at:new Date(1_900_000).toISOString()};
    assert.equal(analyze(result,samples,[],interrupted).capacityAcceptance,'BLOCKED');
});
test('host suspension gap blocks monitoring acceptance',()=>{
    const base={wallMillis:0,phase:'steady',hikari:{active:1,max:12},database:[],gc:[]};
    const a=analyze({},[base,{...base,phase:'cooldown',wallMillis:90000}],[],[{ok:true}]);
    assert.equal(a.monitoring,'BLOCKED');assert.equal(a.maxSampleGapSeconds,90);
});
test('interrupted first-minute run produces blocked analysis rather than missing-file exception',()=>{
    const workspace=mkdtempSync(join(tmpdir(),'capacity-partial-'));
    try{
        writeFileSync(join(workspace,'http-capacity-result.json'),JSON.stringify({completed:false,interrupted:true,scheduled:150,continuityReason:'SCHEDULER_LAG_EXCEEDED',continuityWallGapMillis:2500,continuityScheduleLagNanos:2500000000,continuityPhase:'steady',lastSampleDurationNanos:2480000000,lastSampleScheduled:150}));
        const a=analyzeWorkspace(workspace);
        assert.equal(a.capacityAcceptance,'BLOCKED');assert.equal(a.monitoring,'BLOCKED');assert.equal(a.workload,'FAIL');
        assert.equal(a.fullDuration,false);assert.equal(a.memory.assessment,'INCONCLUSIVE');
        assert.equal(a.missingEvidence.length,3);assert.ok(a.missingEvidence.includes('http-capacity-minutes.jsonl'));
        assert.equal(a.interruption.reason,'SCHEDULER_LAG_EXCEEDED');assert.equal(a.interruption.lastSampleScheduled,150);
    }finally{rmSync(workspace,{recursive:true,force:true});}
});
test('historical interruption does not invent a continuity trigger',()=>{
    const workspace=mkdtempSync(join(tmpdir(),'capacity-legacy-'));
    try{
        writeFileSync(join(workspace,'http-capacity-result.json'),JSON.stringify({completed:false,interrupted:true,scheduled:150}));
        const a=analyzeWorkspace(workspace);
        assert.equal(a.capacityAcceptance,'BLOCKED');assert.equal(a.interruption.reason,'UNKNOWN');
        assert.equal(a.interruption.wallGapMillis,null);assert.equal(a.interruption.lastSampleDurationNanos,null);
    }finally{rmSync(workspace,{recursive:true,force:true});}
});
test('missing result is blocked and malformed existing evidence is rejected',()=>{
    const workspace=mkdtempSync(join(tmpdir(),'capacity-missing-'));
    try{
        const a=analyzeWorkspace(workspace);assert.equal(a.capacityAcceptance,'BLOCKED');assert.equal(a.missingEvidence.length,4);
        writeFileSync(join(workspace,'http-capacity-result.json'),'not json');
        assert.throws(()=>analyzeWorkspace(workspace),SyntaxError);
    }finally{rmSync(workspace,{recursive:true,force:true});}
});
