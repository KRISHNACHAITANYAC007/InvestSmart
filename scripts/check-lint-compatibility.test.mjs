import { test } from 'node:test';
import assert from 'node:assert/strict';
import { resolve, sep } from 'node:path';
import { normalizeResults, requireIsolatedWorkspace } from './check-lint-compatibility.mjs';
test('diagnostic normalization preserves severity, messages, locations and fixes across workspace roots', () => {
    const diagnostic = { ruleId:'no-unused-vars',severity:2,message:'unused',line:2,column:3,endLine:2,endColumn:8,fix:{range:[1,4],text:'x'} };
    const a=resolve('target/a'),b=resolve('target/b');
    const first=normalizeResults([{filePath:a+sep+'src'+sep+'a.js',messages:[diagnostic],errorCount:1}],a);
    assert.deepEqual(first,normalizeResults([{filePath:b+sep+'src'+sep+'a.js',messages:[diagnostic],errorCount:1}],b));
    assert.equal(first[0].filePath,'src/a.js');assert.deepEqual(first[0].messages,[diagnostic]);
});
test('fixture runner refuses source workspace rather than writing fixture files into live frontend', () => {
    assert.throws(()=>requireIsolatedWorkspace(resolve('frontend')),/isolated/);
});

test('pristine checkout without target rejects fixture writes with the isolation diagnostic', async () => {
    const {mkdtempSync, mkdirSync, readFileSync, writeFileSync, existsSync, rmSync} = await import('node:fs');
    const {tmpdir} = await import('node:os');
    const {pathToFileURL} = await import('node:url');
    const root = mkdtempSync(resolve(tmpdir(), 'investsmart-lint-pristine-'));
    try {
        mkdirSync(resolve(root, 'scripts')); mkdirSync(resolve(root, 'frontend'));
        const module = resolve(root, 'scripts/check-lint-compatibility.mjs');
        writeFileSync(module, readFileSync(new URL('./check-lint-compatibility.mjs', import.meta.url)));
        const guard = (await import(pathToFileURL(module).href)).requireIsolatedWorkspace;
        assert.throws(() => guard(resolve(root, 'frontend')), /isolated/);
        assert.equal(existsSync(resolve(root, 'target')), false);
        assert.deepEqual((await import('node:fs')).readdirSync(resolve(root, 'frontend')), []);
    } finally { rmSync(root, {recursive:true, force:true}); }
});
