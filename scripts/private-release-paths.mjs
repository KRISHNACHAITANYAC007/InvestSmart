// Path-only guard. Never return a private pathname or read file contents.
export function privateReleasePath(path) {
    const parts = String(path).replaceAll('\\', '/').toLowerCase().split('/').filter(Boolean);
    return parts.some(name => name === '.c03-private' || name === '.codex'
        || /^\.env/.test(name) || /\.env$/.test(name) || /^application-local\./.test(name)
        || name === 'test.http' || /\.(?:key|p12|pfx|pem)$/.test(name));
}

export function assertPublicReleasePaths(paths) {
    if (paths.some(privateReleasePath)) throw new Error('Private configuration or key material was found in release inputs');
}
