import test from 'node:test';
import assert from 'node:assert/strict';
import { mkdtempSync, writeFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { createHash } from 'node:crypto';
import { isolatedEnvironment, parseArgs, safeArchiveNames, verifyPayloads } from './prepare-prequant-release.mjs';

test('only explicit operating system variables are inherited, Docker remains local', () => {
    const env = isolatedEnvironment({ Path: 'path', JAVA_HOME: 'java', DB_URL: 'private', UPSTOX_API_TOKEN: 'private', SMTP_PASSWORD: 'private', V2_TEST_DB_URL: 'private', V3_FUTURES_MYSQL: 'true', DOCKER_HOST: 'remote', DOCKER_CONTEXT: 'remote', SPRING_PROFILES_ACTIVE: 'local', NODE_OPTIONS: 'unexpected', NPM_CONFIG_USERCONFIG: 'unexpected' });
    assert.deepEqual(env, { Path: 'path', JAVA_HOME: 'java', DOCKER_CONTEXT: 'desktop-linux' });
});
test('exact full commit and explicit package flag only', () => {
    const head = 'a'.repeat(40);
    assert.deepEqual(parseArgs(['--expected-head', head]), { head, package: false });
    assert.deepEqual(parseArgs(['--expected-head', head, '--package']), { head, package: true });
    for (const args of [[], ['--expected-head', 'main'], ['--expected-head', head, '--deploy'], ['--package', head]]) assert.throws(() => parseArgs(args));
});
test('archive inventory accepts ordinary entries and rejects escapes and private material', () => {
    assert.deepEqual([...safeArchiveNames(['./', './backend/', './backend/app.jar', './SHA256SUMS'])], ['backend', 'backend/app.jar', 'SHA256SUMS']);
    for (const name of ['../evil', '/evil', 'C:/evil', './a/../evil', './a//b', './a\\b', './a/.env', './test.http', './a\nname', './a:stream', './a/NUL.txt', './a/trailing.']) assert.throws(() => safeArchiveNames([name]));
    assert.throws(() => safeArchiveNames(['./a', 'a']));
    assert.throws(() => safeArchiveNames(['./A', 'a']));
});
test('independent extracted manifest detects modification and rejects launch approval', () => {
    const root = mkdtempSync(join(tmpdir(), 'prequant-check-'));
    try {
        const write = (name, value) => writeFileSync(join(root, name), value);
        const ready = JSON.stringify({ releasePackageValidated: true, productionLaunchApproved: false });
        const hash = value => createHash('sha256').update(value).digest('hex');
        write('readiness.json', ready); write('sample.txt', 'fixture');
        write('SHA256SUMS', `${hash(ready)}  readiness.json\n${hash('fixture')}  sample.txt\n`);
        assert.deepEqual(verifyPayloads(root), { payloads: 2 });
        write('sample.txt', 'tampered'); assert.throws(() => verifyPayloads(root));
        write('sample.txt', 'fixture');
        const bad = JSON.stringify({ releasePackageValidated: true, productionLaunchApproved: true });
        write('readiness.json', bad); write('SHA256SUMS', `${hash(bad)}  readiness.json\n${hash('fixture')}  sample.txt\n`);
        assert.throws(() => verifyPayloads(root));
    } finally { rmSync(root, { recursive: true, force: true }); }
});
