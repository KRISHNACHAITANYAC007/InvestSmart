import test from "node:test";
import assert from "node:assert/strict";
import { advanceSessionEpoch, currentSessionEpoch, createSessionReadGuard, protectedAccountKey, shouldEndSession, createSessionCsrfGuard, reconcileSessionIdentity, publishAccountChange } from "./sessionLifetime.js";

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

test("CSRF reads are shared only within an epoch; an old write cannot resume in a new account", async () => {
    const reads = [];
    const tokenFor = createSessionCsrfGuard(() => new Promise(resolve => reads.push(resolve)));
    const oldEpoch = currentSessionEpoch();
    const old = tokenFor(oldEpoch);
    const same = tokenFor(oldEpoch);
    const oldRejected = assert.rejects(old, /Session changed/);
    const sameRejected = assert.rejects(same, /Session changed/);
    await Promise.resolve();
    assert.equal(reads.length, 1);
    advanceSessionEpoch();
    const newEpoch = currentSessionEpoch();
    const fresh = tokenFor(newEpoch);
    await Promise.resolve();
    assert.equal(reads.length, 2);
    reads[0]("old-token");
    await Promise.all([oldRejected, sameRejected]);
    const sharedFresh = tokenFor(newEpoch);
    await Promise.resolve();
    assert.equal(reads.length, 2, "old completion must not clear the new pending token");
    reads[1]("new-token");
    assert.deepEqual(await Promise.all([fresh, sharedFresh]), ["new-token", "new-token"]);
    await assert.rejects(tokenFor(oldEpoch), /Session changed/);
    assert.equal(reads.length, 2);
});

test("a rejected CSRF read is not cached and a later same-session attempt can recover", async () => {
    let calls = 0;
    const tokenFor = createSessionCsrfGuard(async () => {
        if (++calls === 1) throw new Error("unavailable");
        return "recovered";
    });
    const epoch = currentSessionEpoch();
    await assert.rejects(tokenFor(epoch), /unavailable/);
    assert.equal(await tokenFor(epoch), "recovered");
    assert.equal(calls, 2);
});

test("refresh identity changes retire the old request epoch without retiring balance-only updates", () => {
    const first = {id: 1, email: "a@example.test", role: "USER", balance: 100};
    const initial = currentSessionEpoch();
    assert.equal(reconcileSessionIdentity(first, {...first, balance: 20}), initial);
    const guard = createSessionReadGuard(), previousRead = guard.begin();
    const next = reconcileSessionIdentity(first, {...first, id: 2});
    assert.equal(next, initial + 1);
    assert.equal(guard.isCurrent(previousRead), false);
    assert.equal(shouldEndSession({url:"/orders/me",investsmartSessionEpoch:initial},401), false);
    assert.equal(reconcileSessionIdentity({...first,id:2}, null), next + 1);
});
test("late financial acknowledgement can invalidate same-session navigation but not another session", () => {
    const epoch = currentSessionEpoch(), published = [];
    assert.equal(publishAccountChange(epoch, () => published.push("same")), true);
    advanceSessionEpoch();
    assert.equal(publishAccountChange(epoch, () => published.push("old")), false);
    assert.equal(publishAccountChange(currentSessionEpoch(), () => published.push("new")), true);
    assert.deepEqual(published, ["same","new"]);
});
