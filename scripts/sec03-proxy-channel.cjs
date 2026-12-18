"use strict";
function channel(token) {
    if (!/^[A-Za-z0-9_-]{43}$/.test(token || "")) throw new Error("Private proxy channel unavailable");
    return function attach(headers) {
        for (const name of Object.keys(headers)) {
            if (name.toLowerCase() === "x-sec03-proxy") delete headers[name];
        }
        headers["x-sec03-proxy"] = token;
        return headers;
    };
}
module.exports = channel;
