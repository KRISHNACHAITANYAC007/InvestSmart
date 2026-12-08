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
/** Refreshes that discover another identity must retire the previous session lifetime. */
export function reconcileSessionIdentity(previous, next) {
    const key = value => value == null ? null : protectedAccountKey(value);
    if (key(previous) !== key(next)) advanceSessionEpoch();
    return currentSessionEpoch();
}

/** An acknowledgement may arrive after navigation; publish only within its original session. */
export function publishAccountChange(epoch, publish) {
    if (epoch !== currentSessionEpoch()) return false;
    publish();
    return true;
}

export function shouldEndSession(config, status) {
    return status === 401 && config?.investsmartSessionEpoch === currentSessionEpoch()
        && !config.url?.startsWith("/auth/")
        && !["/users/me/password", "/users/me/reauthenticate"].includes(config.url);
}

/** Share an in-flight CSRF read only within its session; never dispatch a delayed old write. */
export function createSessionCsrfGuard(fetchToken) {
    let pending;
    return async function tokenFor(epoch) {
        if (epoch !== currentSessionEpoch()) throw new Error("Session changed before request authorization.");
        if (!pending || pending.epoch !== epoch) {
            const read = { epoch };
            pending = read;
            read.promise = Promise.resolve().then(fetchToken).finally(() => {
                if (pending === read) pending = undefined;
            });
        }
        const token = await pending.promise;
        if (epoch !== currentSessionEpoch()) throw new Error("Session changed before request authorization.");
        return token;
    };
}
