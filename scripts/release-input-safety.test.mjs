import { test } from 'node:test';
import assert from 'node:assert/strict';
import { mkdtempSync, mkdirSync, writeFileSync, symlinkSync, linkSync, rmSync, lstatSync, readdirSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { resolve } from 'node:path';
import { scanReleaseInput, checksumPayloads } from './release-input-safety.mjs';

function fixture(run) {
    const base = mkdtempSync(resolve(tmpdir(), 'release-input-safety-'));
    const root = resolve(base, 'checkout'), outside = resolve(base, 'outside');
    mkdirSync(root); mkdirSync(outside);
    writeFileSync(resolve(outside,'fixture.txt'),'synthetic');
    try { run(root,outside); } finally { rmSync(base,{recursive:true,force:true}); }
}
// Exact former traversal rule, retained here only to reproduce the old false accepts.
function oldFilesUnder(root) {
    const files = [];
    for (const name of readdirSync(root)) {
        const path = resolve(root, name), stat = lstatSync(path);
        if (stat.isSymbolicLink()) throw new Error('Symbolic links are not allowed in release inputs');
        if (stat.isDirectory()) files.push(...oldFilesUnder(path)); else if (stat.isFile()) files.push(path);
    }
    return files.sort();
}
test('linked ancestor beneath checkout cannot expose an outside tree',()=>fixture((root,outside)=>{
    symlinkSync(outside,resolve(root,'frontend'),process.platform==='win32'?'junction':'dir');
    const source=resolve(root,'frontend/fixture.txt');
    assert.equal(lstatSync(source).isSymbolicLink(),false); // former leaf check missed the link
    assert.throws(()=>scanReleaseInput(root,source),/Symbolic links/);
}));
test('shared hard-linked payload cannot be copied',()=>fixture((root,outside)=>{
    linkSync(resolve(outside,'fixture.txt'),resolve(root,'fixture.txt'));
    assert.equal(oldFilesUnder(root).length,1);
    assert.throws(()=>scanReleaseInput(root,root),/shared files/);
}));
test('nested links, escaped source and linked root fail closed',()=>fixture((root,outside)=>{
    mkdirSync(resolve(root,'assets'));
    symlinkSync(outside,resolve(root,'assets/link'),process.platform==='win32'?'junction':'dir');
    assert.throws(()=>scanReleaseInput(root,root),/Symbolic links/);
    assert.throws(()=>scanReleaseInput(root,outside),/escapes checkout/);
    const linked=resolve(root,'assets/link');
    assert.throws(()=>scanReleaseInput(linked,linked),/Symbolic links/);
}));
test('normal inputs preserve file names and include empty directories for path-only guards',()=>fixture((root)=>{
    mkdirSync(resolve(root,'assets')); mkdirSync(resolve(root,'assets/empty'));
    writeFileSync(resolve(root,'assets/fixture.txt'),'synthetic');
    const result=scanReleaseInput(root,resolve(root,'assets'));
    assert.equal(result.files.length,1);
    assert.equal(result.paths.length,3);
}));
test('checksum inventory includes nested SHA256SUMS and suffix-matching payload names',()=>fixture((root)=>{
    mkdirSync(resolve(root,'assets'));
    for(const name of ['SHA256SUMS','assets/SHA256SUMS','assets/otherSHA256SUMS','fixture.txt'])writeFileSync(resolve(root,name),'synthetic');
    assert.equal(oldFilesUnder(root).filter(path=>!path.endsWith('SHA256SUMS')).length,1);
    assert.deepEqual(checksumPayloads(root).map(x=>x.name),['assets/SHA256SUMS','assets/otherSHA256SUMS','fixture.txt']);
}));
test('manifest rejects ambiguous path names on POSIX', {skip:process.platform==='win32'},()=>fixture((root)=>{
    writeFileSync(resolve(root,'bad\nname'),'synthetic');
    assert.throws(()=>checksumPayloads(root),/checksum pathname/);
}));
