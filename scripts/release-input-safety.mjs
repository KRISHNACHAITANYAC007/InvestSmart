import { lstatSync, readdirSync } from 'node:fs';
import { isAbsolute, relative, resolve, sep } from 'node:path';

// Static input checks only: the checkout must not be concurrently modified.
function safeStat(path) {
    const stat = lstatSync(path);
    if (stat.isSymbolicLink()) throw new Error('Symbolic links are not allowed in release inputs');
    if (!stat.isDirectory() && (!stat.isFile() || stat.nlink !== 1))
        throw new Error('Nonregular or shared files are not allowed in release inputs');
    return stat;
}

/** Inspect every component below the checkout root before copying or reading payloads. */
export function scanReleaseInput(root, source) {
    root = resolve(root); source = resolve(source);
    const rel = relative(root, source);
    if (isAbsolute(rel) || rel === '..' || rel.startsWith('..' + sep)) throw new Error('Release input escapes checkout');
    if (!safeStat(root).isDirectory()) throw new Error('Release input root must be a directory');
    let current = root;
    for (const component of rel.split(sep).filter(Boolean)) {
        current = resolve(current, component);
        safeStat(current);
    }
    const files = [], paths = [];
    function visit(path) {
        const stat = safeStat(path);
        paths.push(relative(root, path));
        if (stat.isDirectory()) for (const name of readdirSync(path)) visit(resolve(path, name));
        else files.push(path);
    }
    visit(source);
    return { files: files.sort(), paths: paths.sort() };
}

/** The root manifest alone is excluded. Nested or suffix-matching files are payloads. */
export function checksumPayloads(root) {
    root = resolve(root);
    return scanReleaseInput(root, root).files.filter(path => path !== resolve(root, 'SHA256SUMS')).map(path => {
        const name = relative(root, path).split(sep).join('/');
        if (/[\\\r\n\x00-\x1f\x7f]/.test(name)) throw new Error('Unsupported release checksum pathname');
        return { path, name };
    });
}
