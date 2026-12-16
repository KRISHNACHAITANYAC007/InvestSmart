import test from "node:test";
import assert from "node:assert/strict";
import {practicePnl,validPracticeLots} from "./futuresPractice.js";
test("long and short gross P/L, lot multiplication and decimal accuracy",()=>{
    assert.equal(practicePnl("LONG",65,25000.05,25001.15),71.5);
    assert.equal(practicePnl("SHORT",65,25000.05,25001.15),-71.5);
    assert.equal(validPracticeLots("2",65),true);
});
test("invalid lots or prices do not compute a trade",()=>{
    assert.equal(validPracticeLots("0",65),false);
    assert.equal(validPracticeLots("100000",65),false);
    assert.equal(practicePnl("LONG",65,0,12),null);
    assert.equal(practicePnl("BUY",65,12,13),null);
});
