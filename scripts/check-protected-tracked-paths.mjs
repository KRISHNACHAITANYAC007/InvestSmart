import { spawnSync } from 'node:child_process';
import { resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { privateReleasePath } from './private-release-paths.mjs';

/** Inspect tracked path names only; never read file contents or print matching paths. */
export function protectedTrackedPaths(cwd = process.cwd()) {
    const result = spawnSync('git', ['ls-files', '-z'], { cwd, encoding: 'utf8', windowsHide: true, maxBuffer: 16 * 1024 * 1024, timeout: 30000 });
    if (result.error || result.status !== 0) throw new Error('Tracked-path inventory failed.');
    const paths = result.stdout.split('\0').filter(Boolean);
    if (paths.some(privateReleasePath)) throw new Error('Protected local configuration detected; no file contents or matching paths printed.');
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
    try { protectedTrackedPaths(); console.log('PASS: tracked-path protection.'); }
    catch (error) { console.error(error.message); process.exitCode = 1; }
}
