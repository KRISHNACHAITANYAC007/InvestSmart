const test=require("node:test");
const assert=require("node:assert/strict");
const channel=require("./sec03-proxy-channel.cjs");
test("fails closed without canonical secret",()=>{
    for(const v of [undefined,"","a".repeat(42),"a".repeat(44),"!".repeat(43)])assert.throws(()=>channel(v));
});
test("replaces all client supplied proxy header spellings",()=>{
    const token="a".repeat(43),headers={"X-Sec03-Proxy":"evil","x-sec03-proxy":"evil",cookie:"kept"};
    assert.deepEqual(channel(token)(headers),{"x-sec03-proxy":token,cookie:"kept"});
});
