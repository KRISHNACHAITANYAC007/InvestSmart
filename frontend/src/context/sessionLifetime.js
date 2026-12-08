// Client-only lifetime markers; never substitute for server-side authentication.
let sessionEpoch = 0;
export function currentSessionEpoch() { return sessionEpoch; }
export function advanceSessionEpoch() { return ++sessionEpoch; }
export function createSessionReadGuard() {
    let revision = 0;
    return {
        begin() { return { epoch: currentSessionEpoch(), revision: ++revision }; },
        isCurrent(read) { return read.epoch === currentSessionEpoch() && read.revision === revision; },
        invalidate() { revision++; }
    };
}
export function protectedAccountKey(user) {
    return JSON.stringify([user.id ?? null, user.email ?? null, user.role ?? null]);
}
export function shouldEndSession(config, status) {
    return status === 401 && config?.investsmartSessionEpoch === currentSessionEpoch()
        && !config.url?.startsWith("/auth/")
        && !["/users/me/password", "/users/me/reauthenticate"].includes(config.url);
}
