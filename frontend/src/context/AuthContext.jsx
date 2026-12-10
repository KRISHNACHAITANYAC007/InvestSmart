import { useEffect, useRef, useState } from "react";
import { AuthContext } from "./authContext.js";
import api from "../api/api.js";
import { advanceSessionEpoch, currentSessionEpoch, createSessionReadGuard, reconcileSessionIdentity } from "./sessionLifetime.js";

export function AuthProvider({ children }) {
    const [user, setUser] = useState(null), [loading, setLoading] = useState(true);
    const guard = useRef(createSessionReadGuard()), identity = useRef(null);
    const signOutChannel = useRef(null);
    const replaceSession = value => {
        advanceSessionEpoch();
        guard.current.invalidate();
        identity.current = value;
        setUser(value);
        setLoading(false);
    };
    const refresh = async () => {
        const read = guard.current.begin();
        const { data } = await api.get("/users/me");
        if (!guard.current.isCurrent(read)) throw new Error("Session changed during account refresh.");
        reconcileSessionIdentity(identity.current, data);
        identity.current = data;
        setUser(data);
        setLoading(false);
        return data;
    };
    useEffect(() => {
        localStorage.removeItem("token");
        const controller = new AbortController();
        const reads = guard.current, read = reads.begin();
        api.get("/users/me", { signal: controller.signal }).then(({ data }) => {
            if (!controller.signal.aborted && reads.isCurrent(read)) { identity.current = data; setUser(data); }
        }).catch(() => {
            if (!controller.signal.aborted && reads.isCurrent(read)) { identity.current = null; setUser(null); }
        }).finally(() => {
            if (!controller.signal.aborted && reads.isCurrent(read)) setLoading(false);
        });
        const ended = () => {
            advanceSessionEpoch();
            reads.invalidate();
            identity.current = null;
            setUser(null);
            setLoading(false);
        };
        window.addEventListener("investsmart-session-ended", ended);
        const channel = typeof BroadcastChannel === "function" ? new BroadcastChannel("investsmart-session") : null;
        signOutChannel.current = channel;
        channel?.addEventListener("message", event => {
            if (event.data === "signed-out") ended();
        });
        return () => {
            controller.abort();
            reads.invalidate();
            window.removeEventListener("investsmart-session-ended", ended);
            channel?.close();
            signOutChannel.current = null;
        };
    }, []);
    const logout = async () => {
        const epoch = currentSessionEpoch();
        await api.post("/auth/logout");
        if (epoch === currentSessionEpoch()) {
            replaceSession(null);
            signOutChannel.current?.postMessage("signed-out");
        }
    };
    const login = value => { replaceSession(value); };
    return <AuthContext.Provider value={{ user, loading, isAuthenticated: !!user, login, logout, refresh }}>{children}</AuthContext.Provider>;
}
