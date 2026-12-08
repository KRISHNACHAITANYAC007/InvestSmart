import axios from "axios";
import { currentSessionEpoch, shouldEndSession } from "../context/sessionLifetime.js";
import { resolveApiBaseUrl } from "./apiBaseUrl.js";

const api = axios.create({ baseURL: resolveApiBaseUrl(import.meta.env.VITE_API_URL), withCredentials: true, withXSRFToken: true });
let csrfRequest;
api.interceptors.request.use(async config => {
    config.investsmartSessionEpoch = currentSessionEpoch();
    if (!["get", "head", "options"].includes((config.method || "get").toLowerCase())) {
        if (!csrfRequest) csrfRequest = api.get("/auth/csrf").finally(() => { csrfRequest = null; });
        const { data } = await csrfRequest;
        config.headers["X-XSRF-TOKEN"] = data.token;
    }
    return config;
});
api.interceptors.response.use(response => response, failure => {
    if (shouldEndSession(failure.config, failure.response?.status)) window.dispatchEvent(new Event("investsmart-session-ended"));
    return Promise.reject(failure);
});
export default api;
