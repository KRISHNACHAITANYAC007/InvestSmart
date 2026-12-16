import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { closeSync, existsSync, mkdirSync, mkdtempSync, openSync, readFileSync, readSync, readdirSync, writeFileSync } from 'node:fs';
import { homedir } from 'node:os';
import { basename, dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { privateReleasePath } from './private-release-paths.mjs';
import { checksumPayloads, scanReleaseInput } from './release-input-safety.mjs';

// Windows owner-local tooling. No owner app credentials, DB targets or opt-in test flags are inherited.
const allowed = new Set('PATH PATHEXT SYSTEMROOT WINDIR COMSPEC TEMP TMP USERPROFILE HOME HOMEDRIVE HOMEPATH APPDATA LOCALAPPDATA PROGRAMDATA PROGRAMFILES PROGRAMFILES(X86) COMMONPROGRAMFILES COMMONPROGRAMFILES(X86) JAVA_HOME MAVEN_HOME M2_HOME LANG LC_ALL'.split(' '));
export function isolatedEnvironment(source) {
    const env = Object.fromEntries(Object.entries(source).filter(([key, value]) => allowed.has(key.toUpperCase()) && typeof value === 'string'));
    env.DOCKER_CONTEXT = 'desktop-linux';
    return env;
}
export function parseArgs(args) {
    if (![2, 3].includes(args.length) || args[0] !== '--expected-head' || !/^[0-9a-f]{40}$/.test(args[1]) || (args.length === 3 && args[2] !== '--package'))
        throw Error('Usage: node scripts/prepare-prequant-release.mjs --expected-head <full Git SHA> [--package]');
    return { head: args[1], package: args.length === 3 };
}
export function safeArchiveNames(names) {
    const seen = new Set(), folded = new Set();
    for (const name of names) {
        const path = name.replace(/^\.\//, '').replace(/\/$/, '');
        if (!path || path === '.') { if (name !== './' && name !== '.') throw Error('Unsafe archive root'); continue; }
        if (/^[A-Za-z]:|[\\:\x00-\x1f\x7f]/.test(path) || path.startsWith('/') || path.split('/').some(part => !part || /[. ]$/.test(part) || /^(?:con|prn|aux|nul|com[1-9]|lpt[1-9])(?:\.|$)/i.test(part)) || privateReleasePath(path) || folded.has(path.toLowerCase()))
            throw Error('Unsafe or duplicate archive entry');
        seen.add(path); folded.add(path.toLowerCase());
    }
    return seen;
}
function sha256(path) {
    const hash = createHash('sha256'), fd = openSync(path, 'r'), bytes = Buffer.alloc(1024 * 1024);
    try { for (let n; (n = readSync(fd, bytes, 0, bytes.length, null)) > 0;) hash.update(bytes.subarray(0, n)); }
    finally { closeSync(fd); }
    return hash.digest('hex');
}
function checked(program, args, cwd, env, visible = false) {
    const result = spawnSync(program, args, { cwd, env, encoding: 'utf8', windowsHide: true, maxBuffer: 16 * 1024 * 1024, stdio: visible ? 'inherit' : 'pipe' });
    if (result.error || result.status !== 0) throw Error(`${program === process.execPath ? 'Node release pipeline' : program} failed; preserve the worktree and inspect private logs.`);
    return result.stdout || '';
}
export function verifyPayloads(root) {
    const manifest = checksumPayloads(root).map(({ path, name }) => `${sha256(path)}  ${name}`).join('\n') + '\n';
    if (readFileSync(join(root, 'SHA256SUMS'), 'utf8') !== manifest) throw Error('Extracted payload checksum mismatch');
    const readiness = JSON.parse(readFileSync(join(root, 'readiness.json'), 'utf8'));
    if (readiness.releasePackageValidated !== true || readiness.productionLaunchApproved !== false) throw Error('Required-container package not validated or launch flag unexpected');
    if (scanReleaseInput(root, root).paths.some(privateReleasePath)) throw Error('Protected release pathname');
    return { payloads: checksumPayloads(root).length };
}
function run(root, args) {
    if (process.platform !== 'win32') throw Error('This handoff is for the owner Windows Docker Desktop environment.');
    const options = parseArgs(args), env = isolatedEnvironment(process.env);
    const git = (args, cwd = root) => checked('git', args, cwd, env);
    if (git(['rev-parse', 'HEAD']).trim() !== options.head || git(['branch', '--show-current']).trim() !== 'work/v3-progress-20261127') throw Error('Unexpected source HEAD or branch');
    git(['diff', '--quiet', 'HEAD', '--']); // tracked changes only; the original checkout is not modified
    const tracked = git(['ls-tree', '-r', '--name-only', '-z', options.head]).split('\0').filter(Boolean);
    if (!tracked.length || tracked.some(privateReleasePath)) throw Error('Protected tracked path or empty inventory');
    const tree = git(['rev-parse', `${options.head}^{tree}`]).trim();
    const workspace = mkdtempSync(join(homedir(), 'InvestSmart-prequant-'));
    console.log(`Retained private worktree: ${workspace}`);
    git(['worktree', 'add', '--detach', workspace, options.head]);
    if (git(['rev-parse', 'HEAD'], workspace).trim() !== options.head || git(['status', '--porcelain'], workspace).trim()) throw Error('Detached worktree not pristine');
    const out = join(workspace, 'target', 'prequant-freeze'); mkdirSync(out, { recursive: true });
    const source = join(out, `InvestSmart-source-${options.head.slice(0, 12)}.zip`);
    git(['archive', '--format=zip', '--prefix=InvestSmart/', '-o', source, options.head], workspace);
    const digest = sha256(source);
    writeFileSync(source + '.sha256', `${digest}  ${basename(source)}\n`);
    const receipt = { sourceCommit: options.head, gitTree: tree, sourceArchive: basename(source), sourceSha256: digest, sourceArchivePrivateOnly: true, releasePackageValidated: false, productionLaunchApproved: false };
    const receiptPath = join(out, 'prequant-manifest.json');
    writeFileSync(receiptPath, JSON.stringify(receipt, null, 2) + '\n');
    if (options.package) {
        // Reject unreviewed user Maven settings; use empty npm configs instead of inheriting npm credentials/settings.
        if (existsSync(join(homedir(), '.m2', 'settings.xml'))) throw Error('User Maven settings need private review before packaging');
        const userConfig = join(out, 'empty-user-npmrc'), globalConfig = join(out, 'empty-global-npmrc');
        writeFileSync(userConfig, ''); writeFileSync(globalConfig, '');
        env.NPM_CONFIG_USERCONFIG = userConfig; env.NPM_CONFIG_GLOBALCONFIG = globalConfig;
        const endpoint = checked('docker', ['context', 'inspect', 'desktop-linux', '--format', '{{.Endpoints.docker.Host}}'], workspace, env).trim();
        if (!/^npipe:\/\/\/\/\.\/pipe\/dockerDesktopLinuxEngine$/i.test(endpoint)) throw Error('Expected local Docker Desktop Linux named pipe');
        checked(process.execPath, ['scripts/build-v2-release.mjs', '--require-containers'], workspace, env, true);
        const releases = join(workspace, 'target', 'releases');
        const archives = readdirSync(releases).filter(name => name.endsWith('.tar.gz'));
        if (archives.length !== 1) throw Error('Expected exactly one new release archive');
        const archive = join(releases, archives[0]), outer = sha256(archive);
        if (readFileSync(archive + '.sha256', 'utf8').trim() !== `${outer}  ${archives[0]}`) throw Error('Outer checksum mismatch');
        const names = checked('tar', ['-tzf', archive], workspace, env).split(/\r?\n/).filter(Boolean);
        const entries = safeArchiveNames(names);
        const types = checked('tar', ['-tvzf', archive], workspace, env).split(/\r?\n/).filter(Boolean);
        if (types.length !== names.length || types.some(line => !/^[d-]/.test(line))) throw Error('Unexpected nonregular tar entry');
        for (const required of ['SHA256SUMS', 'readiness.json', 'backend/app.jar', 'frontend/dist/index.html']) if (!entries.has(required)) throw Error('Required release payload missing');
        const verify = mkdtempSync(join(out, 'verify-'));
        checked('tar', ['-xzf', archive, '-C', verify], workspace, env);
        const { payloads } = verifyPayloads(verify);
        if (git(['rev-parse', 'HEAD'], workspace).trim() !== options.head || git(['status', '--porcelain', '--untracked-files=no'], workspace).trim()) throw Error('Tracked source changed during package checks');
        Object.assign(receipt, { runtimeArchive: archives[0], runtimeSha256: outer, verifiedPayloads: payloads, releasePackageValidated: true });
        writeFileSync(receiptPath, JSON.stringify(receipt, null, 2) + '\n');
    }
    console.log(`Private manifest: ${receiptPath}`);
    console.log(options.package ? 'PASS: exact-source runtime package and checksum verification; production NO-GO.' : 'PASS: private source freeze only; runtime package not validated.');
}
if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
    try { run(resolve(dirname(fileURLToPath(import.meta.url)), '..'), process.argv.slice(2)); }
    catch (error) { console.error(error.message); process.exitCode = 1; }
}
