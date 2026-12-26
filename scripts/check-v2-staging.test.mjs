import { test } from 'node:test';
import assert from 'node:assert/strict';
import { validateStaging } from './check-v2-staging.mjs';
import { checkStagingRestriction } from './check-v2-staging-container.mjs';
const errors = allowlist => validateStaging({ STAGING_ALLOWED_CIDRS: allowlist }).filter(message => message.startsWith('STAGING_ALLOWED_CIDRS'));

test('staging probes check direct-peer allow and deny and preserve Docker volumes', () => {
    const calls = [];
    const command = (program, args) => {
        calls.push(args);
        const status = args.includes('investsmart-v2-smoke-fixture-restriction-allow') ? 200 : 403;
        return { status: 0, stderr: `HTTP/1.1 ${status}` };
    };
    checkStagingRestriction(command, 'synthetic-image', '.', 'investsmart-v2-smoke-fixture');
    assert.equal(calls.filter(args => args[0] === 'exec').length, 2);
    assert.equal(calls.filter(args => args[0] === 'rm').length, 2);
    assert.ok(calls.every(args => !args.includes('--rm') && !args.includes('--volumes') && !args.includes('-v')));
});
test('staging accepts bounded IPv4 and IPv6 tester allowlists', () => {
    assert.deepEqual(errors('192.0.2.5 198.51.100.0/24 2001:db8::5/128'), []);
});
test('staging fails closed for absent, global, malformed and injected allowlists', () => {
    for (const input of ['', '0.0.0.0/0', '::/0', '0.0.0.0', '::', '192.0.0.0/8', 'example.org', '192.0.2.5/33', '2001:db8::/129', '192.0.2.5/32/1', '192.0.2.5\nrespond /api 200']) assert.ok(errors(input).length, 'Unsafe allowlist accepted');
});
test('staging diagnostics never echo supplied configuration', () => {
    assert.equal(validateStaging({ STAGING_ALLOWED_CIDRS: 'private-value', DB_PASSWORD: 'private-value' }).join(' ').includes('private-value'), false);
});
test('Compose staging additionally requires the root secret while runtime-only mode does not',()=>{
    assert.ok(validateStaging({}, {compose:true}).includes('Missing MYSQL_ROOT_PASSWORD'));
    assert.equal(validateStaging({}).includes('Missing MYSQL_ROOT_PASSWORD'),false);
});

test('staging rejects ambiguous IPv6 aliases and interface zones', () => {
    for (const input of ['0:0:0:0:0:0:0:0', '0:0:0:0:0:0:0:0/128', '::ffff:192.0.2.5/64', '::FFFF:c000:205/128', 'fe80::1%eth0']) assert.ok(errors(input).length, 'Ambiguous allowlist accepted');
    assert.deepEqual(errors('192.0.2.5/32 2001:0db8:0:0:0:0:0:5/128'), []);
});
