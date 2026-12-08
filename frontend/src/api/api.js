import axios from "axios";
import { currentSessionEpoch, shouldEndSession, createSessionCsrfGuard } from "../context/sessionLifetime.js";
import { resolveApiBaseUrl } from "./apiBaseUrl.js";

const api = axios.create({ baseURL: resolveApiBaseUrl(import.meta.env.VITE_API_URL), withCredentials: true, withXSRFToken: true });
const csrfTokenFor = createSessionCsrfGuard(async () => (await api.get("/auth/csrf")).data.token);
api.interceptors.request.use(async config => {
    config.investsmartSessionEpoch = currentSessionEpoch();
    if (!["get", "head", "options"].includes((config.method || "get").toLowerCase())) {
        config.headers["X-XSRF-TOKEN"] = await csrfTokenFor(config.investsmartSessionEpoch);
        if (config.investsmartSessionEpoch !== currentSessionEpoch()) throw new Error("Session changed before request authorization.");
    }
    return config;
});
api.interceptors.response.use(response => response, failure => {
    if (shouldEndSession(failure.config, failure.response?.status)) window.dispatchEvent(new Event("investsmart-session-ended"));
    return Promise.reject(failure);
});
export default api;
