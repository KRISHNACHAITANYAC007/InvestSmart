"use strict";

const https = require("node:https");
const http = require("node:http");
const fs = require("node:fs");
const path = require("node:path");
const crypto = require("node:crypto");
const attachChannel = require("./sec03-proxy-channel.cjs")(process.env.SEC03_PROXY_TOKEN);
delete process.env.SEC03_PROXY_TOKEN;

const root = path.resolve(__dirname, "../frontend/dist");

const manifestBytes = fs.readFileSync(
    path.join(__dirname, "sec03-frontend-integrity.json")
);

const manifestHash = crypto.createHash("sha256")
    .update(manifestBytes).digest("hex").toUpperCase();

if (manifestHash !==
    "2B0787476D551C1DEBA7BC8A846D3451DD7C548CFC24157F6BD73A600C3F623E") {
    throw new Error("Frontend manifest integrity failure");
}

const manifest = JSON.parse(
    manifestBytes.toString("utf8").replace(/^\uFEFF/, "")
);

const verifiedAssets = new Map();

for (const entry of manifest) {
    const relative = entry.Path.replace(/\\/g, "/");

    if (!/^[A-Za-z0-9_./-]+$/.test(relative) ||
        relative.split("/").some(part =>
            !part || part === "." || part === "..") ||
        verifiedAssets.has(relative) ||
        !/^[A-Fa-f0-9]{64}$/.test(entry.SHA256)) {
        throw new Error("Invalid frontend manifest entry");
    }

    verifiedAssets.set(
        relative,
        entry.SHA256.toUpperCase()
    );
}

if (verifiedAssets.size !== 20 ||
    !verifiedAssets.has("index.html")) {
    throw new Error("Unexpected frontend manifest");
}
const pfx = process.env.SEC03_PFX_PATH || path.join(
    process.env.LOCALAPPDATA,
    "InvestSmart-Security",
    "SEC03-HTTPS",
    "localhost.pfx"
);
if (process.env.SEC03_PFX_PATH) {
    const allowed = fs.realpathSync(path.join(process.env.LOCALAPPDATA, "InvestSmart-Security", "Acceptance-Evidence"));
    const actual = fs.realpathSync(pfx);
    if (path.dirname(actual) !== allowed || !/^https-[a-f0-9]{32}\.pfx$/.test(path.basename(actual))) throw new Error("Invalid private TLS custody path");
    delete process.env.SEC03_PFX_PATH;
}

const mime = {
    ".html": "text/html; charset=utf-8",
    ".js": "application/javascript",
    ".css": "text/css",
    ".svg": "image/svg+xml",
    ".png": "image/png",
    ".ico": "image/x-icon",
    ".woff2": "font/woff2",
    ".json": "application/json"
};

function reject(res, status) {
    res.writeHead(status, {
        "Cache-Control": "no-store"
    });
    res.end();
}

function handle(req, res) {
    const names = new Set();
    for (let i = 0; i < req.rawHeaders.length; i += 2) {
        const name = req.rawHeaders[i].toLowerCase();
        if (names.has(name)) return reject(res, 400);
        names.add(name);
    }
    if (req.socket.remoteAddress !== "127.0.0.1" ||
        req.headers.host !== "localhost:18447") {
        return reject(res, 403);
    }

    const raw = req.url || "";

    if (!raw.startsWith("/") ||
        raw.startsWith("//") ||
        /\\|%2f|%5c|%2e|%00/i.test(raw)) {
        return reject(res, 400);
    }

    const rawPath = raw.split("?")[0];

    if (rawPath.includes("%") ||
        rawPath.includes(":") ||
        rawPath.includes("#") ||
        rawPath.includes("//") ||
        rawPath.split("/").some(part =>
            part === "." || part === ".." ||
            /[. ]$/.test(part))) {
        return reject(res, 400);
    }

    if (req.headers.origin &&
        req.headers.origin !== "https://localhost:18447") {
        return reject(res, 403);
    }

    let url;

    try {
        url = new URL(raw, "https://localhost:18447");
    } catch {
        return reject(res, 400);
    }

    if (url.pathname.startsWith("/api/")) {
        const headers = { ...req.headers };

        const nominated = String(headers.connection || "")
            .toLowerCase().split(",")
            .map(value => value.trim());

        for (const name of nominated) {
            if (name) delete headers[name];
        }

        for (const name of Object.keys(headers)) {
            if (name.startsWith("x-forwarded-") ||
                ["forwarded", "connection", "upgrade",
                 "proxy-authorization", "proxy-connection",
                 "keep-alive", "te", "trailer",
                 "transfer-encoding"].includes(name)) {
                delete headers[name];
            }
        }

        headers.host = "localhost:18447";
        attachChannel(headers);

        const upstream = http.request({
            hostname: "127.0.0.1",
            port: 18448,
            method: req.method,
            path: url.pathname.slice(4) + url.search,
            headers,
            timeout: 15000
        }, response => {
            const output = { ...response.headers };

            const nominated = String(output.connection || "")
                .toLowerCase().split(",")
                .map(value => value.trim());

            for (const name of [
                ...nominated, "connection", "upgrade",
                "proxy-authenticate", "proxy-authorization",
                "proxy-connection", "keep-alive", "te",
                "trailer", "transfer-encoding"
            ]) {
                if (name) delete output[name];
            }

            response.on("error", () => res.destroy());
            response.on("aborted", () => res.destroy());
            delete output.connection;
            delete output["keep-alive"];
            delete output["transfer-encoding"];

            res.writeHead(response.statusCode, output);
            response.pipe(res);
        });

        upstream.on("timeout", () => upstream.destroy());

        upstream.on("error", () => {
            if (!res.headersSent) reject(res, 502);
            else res.destroy();
        });

        req.on("aborted", () => upstream.destroy());
        req.on("error", () => upstream.destroy());

        res.on("close", () => {
            if (!res.writableFinished) upstream.destroy();
        });
        req.pipe(upstream);
        return;
    }

    if (!["GET", "HEAD"].includes(req.method)) {
        return reject(res, 405);
    }

    let file = path.resolve(root, "." + url.pathname);

    if (file !== root && !file.startsWith(root + path.sep)) {
        return reject(res, 403);
    }

    if (!fs.existsSync(file) || !fs.statSync(file).isFile()) {
        if (path.extname(url.pathname)) {
            return reject(res, 404);
        }
        file = path.join(root, "index.html");
    }

    try {
        const realRoot = fs.realpathSync(root);
        const realFile = fs.realpathSync(file);

        const relative = path.relative(realRoot, realFile);

        if (!relative ||
            relative === ".." ||
            relative.startsWith(".." + path.sep) ||
            path.isAbsolute(relative)) {
            return reject(res, 403);
        }

        file = realFile;
    } catch {
        return reject(res, 404);
    }

    let content;

    try {
        const relative = path.relative(
            fs.realpathSync(root), file
        ).split(path.sep).join("/");

        const expected = verifiedAssets.get(relative);

        if (!expected) return reject(res, 404);

        content = fs.readFileSync(file);

        const actual = crypto.createHash("sha256")
            .update(content).digest("hex").toUpperCase();

        if (actual !== expected) {
            return reject(res, 503);
        }
    } catch {
        return reject(res, 503);
    }

    res.writeHead(200, {
        "Content-Type":
            mime[path.extname(file)] || "application/octet-stream",
        "Cache-Control": "no-store",
        "X-Content-Type-Options": "nosniff"
    });

    if (req.method === "HEAD") return res.end();

    res.end(content);
}

let password = "";

process.stdin.setEncoding("utf8");
process.stdin.on("data", chunk => password += chunk);

process.stdin.on("end", () => {
    try {
        const server = https.createServer({
            pfx: fs.readFileSync(pfx),
            passphrase: password,
            minVersion: "TLSv1.2"
        }, handle);

        password = "";

        server.on("error", () => {
            console.error("BLOCKED: HTTPS listener failed.");
            process.exitCode = 1;
        });

        server.listen(18447, "127.0.0.1", () => {
            console.log("PASS: SEC03 HTTPS proxy listening.");
        });
    } catch {
        console.error("BLOCKED: HTTPS initialization failed.");
        process.exitCode = 1;
    }
});
