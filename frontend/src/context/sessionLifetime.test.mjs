import test from "node:test";
import assert from "node:assert/strict";
import { advanceSessionEpoch, currentSessionEpoch, createSessionReadGuard, protectedAccountKey, shouldEndSession } from "./sessionLifetime.js";

test("old session discovery and refresh cannot repopulate an ended or replaced session", () => {
    const guard = createSessionReadGuard();
    const initial = guard.begin();
    advanceSessionEpoch();
    assert.equal(guard.isCurrent(initial), false);
    const oldRefresh = guard.begin();
    const newerRefresh = guard.begin();
    assert.equal(guard.isCurrent(oldRefresh), false);
    assert.equal(guard.isCurrent(newerRefresh), true);
    advanceSessionEpoch();
    assert.equal(guard.isCurrent(newerRefresh), false);
    const recovery = guard.begin();
    assert.equal(guard.isCurrent(recovery), true);
    guard.invalidate();
    assert.equal(guard.isCurrent(recovery), false);
});

test("an old account request's late unauthorized response cannot end a newer session", () => {
    const config = { url: "/portfolio/me", investsmartSessionEpoch: currentSessionEpoch() };
    assert.equal(shouldEndSession(config, 401), true);
    advanceSessionEpoch();
    assert.equal(shouldEndSession(config, 401), false);
    const fresh = { ...config, investsmartSessionEpoch: currentSessionEpoch() };
    assert.equal(shouldEndSession(fresh, 401), true);
    assert.equal(shouldEndSession(fresh, 403), false);
    for (const url of ["/auth/login", "/users/me/password", "/users/me/reauthenticate"]) {
        assert.equal(shouldEndSession({ ...fresh, url }, 401), false);
    }
});

test("protected subtree identity is stable for balance updates and distinct for account or role changes", () => {
    const owner = { id: 1, email: "one@example.test", role: "USER", virtualBalance: 500 };
    assert.equal(protectedAccountKey(owner), protectedAccountKey({ ...owner, virtualBalance: 400 }));
    assert.notEqual(protectedAccountKey(owner), protectedAccountKey({ ...owner, id: 2 }));
    assert.notEqual(protectedAccountKey(owner), protectedAccountKey({ ...owner, role: "ADMIN" }));
    assert.notEqual(protectedAccountKey({ email: "a@example.test" }), protectedAccountKey({ email: "b@example.test" }));
});
