import { test } from 'node:test';
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, mkdirSync, writeFileSync, rmSync, readFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, resolve } from 'node:path';
import { protectedTrackedPaths } from './check-protected-tracked-paths.mjs';

const repoIgnore = readFileSync(new URL('../.gitignore', import.meta.url), 'utf8');

function fixture(run) {
    const root = mkdtempSync(resolve(tmpdir(), 'investsmart-path-guard-'));
    function git(...args) { assert.equal(spawnSync('git', args, { cwd: root }).status, 0); }
    function put(path, tracked = true) {
        const file = resolve(root, path); mkdirSync(dirname(file), { recursive: true });
        writeFileSync(file, 'synthetic fixture only'); if (tracked) git('add', '-f', '--', path);
    }
    try { git('init', '-q'); run(root, put); }
    finally { rmSync(root, { recursive: true, force: true }); }
}
test('only tracked paths are inspected and public template remains valid', () => fixture((root, put) => {
    put('deploy/production.env.example'); put('src/ordinary.js'); put('.c03-private/local.env', false);
    assert.doesNotThrow(() => protectedTrackedPaths(root));
}));
test('tracked lab state, secret containers and scratch are blocked with redacted diagnostics', () => {
    for (const path of ['nested/.c03-private/state.json', 'assets/root.P12', 'deploy/private.env', 'src/main/test.http', 'application-local.yml', 'keys/private.pem']) {
        fixture((root, put) => { put(path); assert.throws(() => protectedTrackedPaths(root), error => {
            assert.match(error.message, /Protected local configuration/); assert.equal(error.message.includes(path), false); return true;
        }); });
    }
});
test('inventory failure is not reported as a clean scan', () => {
    const root = mkdtempSync(resolve(tmpdir(), 'investsmart-no-git-'));
    try { assert.throws(() => protectedTrackedPaths(root), /Tracked-path inventory failed/); }
    finally { rmSync(root, { recursive: true, force: true }); }
});

test('Git ignore rejects case variants of private paths and preserves ordinary files', () => fixture((root, put) => {
    writeFileSync(resolve(root, '.gitignore'), repoIgnore);
    for (const path of ['src/main/.C03-PRIVATE/state.json', 'src/main/PRIVATE.ENV', 'src/main/TEST.HTTP', 'src/main/APPLICATION-LOCAL.YML', 'frontend/public/.ENV.local', 'src/main/test.http', 'src/main/ROOT.PEM']) {
        put(path, false);
        assert.equal(spawnSync('git', ['check-ignore', '-q', '--', path], { cwd: root }).status, 0, path);
    }
    for (const path of ['src/main/ordinary.js', 'deploy/production.env.example', 'frontend/public/icon.svg']) {
        put(path, false);
        assert.equal(spawnSync('git', ['check-ignore', '-q', '--', path], { cwd: root }).status, 1, path);
    }
}));
