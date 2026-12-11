import {test} from 'node:test';
import assert from 'node:assert/strict';
import {scanText} from './check-secret-exposure.mjs';
test('credential findings never reproduce values',()=>{
    const value='sensitive-fixture-not-a-real-credential';
    const result=scanText(`jwt.secret=${value}\n{"password":"${value}"}`,'scratch.http');
    assert.equal(result.length,2);assert.equal(JSON.stringify(result).includes(value),false);
});
test('provider-looking tokens are indicators and are never returned',()=>{
    const token='ghp_'+'a'.repeat(36);const result=scanText(token,'settings.txt');
    assert.equal(result[0].kind,'provider-token');assert.equal(JSON.stringify(result).includes(token),false);
});
test('environment placeholders are not literal credentials and fixtures remain reviewable',()=>{
    assert.equal(scanText('JWT_SECRET=${JWT_SECRET}\nDB_PASSWORD=\nPUBLIC_URL=https://example.invalid\nSMTP_PASSWORD=\nMAIL_FROM=sender@example.invalid','config.properties').length,0);
    const findings=scanText('{"password":"fixture-only"}','src/test/example.java');
    assert.equal(findings[0].context,'fixture-or-template-review');
});
test('C03 and application secret assignments are detected without values',()=>{
    const keys=['C03_DB_PASSWORD','C03_DB_ROOT_PASSWORD','C03_JWT_SECRET','C03_ENCRYPTION_KEY','MYSQL_PASSWORD','MYSQL_ROOT_PASSWORD','UPSTOX_API_TOKEN','AI_CHAT_API_KEY','spring.mail.password','investsmart.security.encryption-key','investsmart.ai.api-key'];
    const value='synthetic-only-not-a-secret';
    const input=keys.map((key,i)=>i%2===0?`  export ${key}=${value}`:`  ${key}: "${value}"`).join('\n');
    const result=scanText(input,'synthetic.env');
    assert.equal(result.length,keys.length);
    assert.deepEqual(result.map(f=>f.line),keys.map((_,i)=>i+1));
    assert.ok(result.every(f=>f.kind==='secret-property'&&f.context==='review-required'));
    assert.equal(JSON.stringify(result).includes(value),false);
});
test('empty values and complete placeholder expressions are distinct from literal prefixes',()=>{
    const input=['C03_DB_PASSWORD=${C03_DB_PASSWORD:?required}','  C03_JWT_SECRET: "${C03_JWT_SECRET}"','C03_ENCRYPTION_KEY=""','MYSQL_PASSWORD= # unset','AI_CHAT_API_KEY={{ secrets.AI_CHAT_API_KEY }}','UPSTOX_API_TOKEN=$(read-token)','C03_DB_ROOT_PASSWORD=synthetic-${SUFFIX}'].join('\n');
    const result=scanText(input,'sample.env');
    assert.equal(result.length,1);assert.equal(result[0].line,7);assert.equal(JSON.stringify(result).includes('synthetic-'),false);
});
test('encrypted and DSA PEM private-key headers are indicators',()=>{
    const headers=['ENCRYPTED','DSA','RSA','EC','OPENSSH'].map(kind=>`-----BEGIN ${kind} PRIVATE KEY-----`);
    const result=scanText(headers.join('\n'),'test-key.pem');
    assert.equal(result.length,headers.length);assert.ok(result.every(f=>f.kind==='private-key'));
    assert.ok(headers.every(h=>!JSON.stringify(result).includes(h)));
});
test('quoted hash-prefixed literals are not mistaken for comments',()=>{
    const result=scanText('C03_DB_PASSWORD="#synthetic-only"\nC03_DB_ROOT_PASSWORD=# comment','sample.env');
    assert.equal(result.length,1);assert.equal(result[0].line,1);assert.equal(JSON.stringify(result).includes('synthetic-only'),false);
});
