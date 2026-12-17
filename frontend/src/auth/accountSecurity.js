export function trustedDeviceEligible(user) {
    return user?.role === "USER" && user.emailVerified === true;
}
export async function loadTrustedDevice(eligible, api, probe, signal, { setPasskeys, setPlatformAvailable, onError }) {
    if (!eligible || signal.aborted) return;
    await Promise.all([
        api.get("/auth/passkeys", { signal }).then(({data}) => { if (!signal.aborted) setPasskeys(data); }).catch(() => { if (!signal.aborted) onError(); }),
        probe().then(available => { if (!signal.aborted) setPlatformAvailable(available); }).catch(() => { if (!signal.aborted) setPlatformAvailable(false); })
    ]);
}
