import { test } from 'node:test';
import assert from 'node:assert/strict';
import { privateReleasePath, assertPublicReleasePaths } from './private-release-paths.mjs';

test('private lab state is rejected at any nesting depth and on either path separator', () => {
    for (const path of ['frontend/public/.c03-private/data.json', 'src\\main\\.C03-PRIVATE\\state', '.c03-private']) {
        assert.equal(privateReleasePath(path), true);
    }
});
test('private configuration, request scratch and key containers fail closed', () => {
    for (const path of ['.env', 'assets/.env.production', 'deploy/production.env', 'lab/private.env', 'BOOT-INF/classes/application-local.yml', 'src/main/test.http', 'assets/root.key', 'assets/KEY.P12', 'assets/private.pfx', 'assets/private.pem']) {
        assert.equal(privateReleasePath(path), true);
    }
});
test('explicit public templates and ordinary source paths remain eligible', () => {
    for (const path of ['deploy/production.env.example', 'application-prod.properties', 'assets/application.js', 'db/migrations/example.sql', 'docs/private-key-policy.md', 'src/main/public.crt']) {
        assert.equal(privateReleasePath(path), false);
    }
    assert.doesNotThrow(() => assertPublicReleasePaths(['deploy/production.env.example', 'assets/application.js']));
});
test('rejection diagnostics never reveal the offending path', () => {
    const path = 'private-name/.c03-private/synthetic-key';
    assert.throws(() => assertPublicReleasePaths(['index.html', path]), error => {
        assert.match(error.message, /Private configuration/);
        assert.equal(error.message.includes(path), false);
        return true;
    });
});

test('private directory ancestors and local agent configuration fail closed', () => {
    for (const path of ['src/main/.env.local/fixture.json', 'frontend/public/cache.PEM/fixture.json', 'src/main/.CODEX/config.json', 'src/main/application-local.yml/fixture.json', 'src/main/test.http/fixture.json', 'assets/cache.env/fixture.json', 'src\\main\\.CoDeX\\fixture.json']) {
        assert.equal(privateReleasePath(path), true);
        assert.throws(() => assertPublicReleasePaths([path]), error => !error.message.includes(path));
    }
    assert.equal(privateReleasePath('assets/codex/fixture.json'), false);
});
