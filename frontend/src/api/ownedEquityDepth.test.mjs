import test from 'node:test';
import assert from 'node:assert/strict';
import {validOwnedDepth,depthExpiry} from './ownedEquityDepth.js';
const key='NSE_EQ|INE000000001',observedAt='2026-12-08T06:00:00Z',now=Date.parse(observedAt)+1000;
const book={instrumentKey:key,status:'AVAILABLE',observedAt,bids:[{price:'100.10',quantity:'9223372036854775807'}],asks:[{price:'100.20',quantity:'1'}]};
test('available depth preserves exact quantities and expires',()=>{
    assert.ok(validOwnedDepth(book,key,now));
    assert.equal(depthExpiry(book),Date.parse(observedAt)+60000);
    assert.ok(!validOwnedDepth(book,key,depthExpiry(book)));
    assert.ok(!validOwnedDepth(book,key,Date.parse(observedAt)-1));
    assert.ok(!validOwnedDepth(book,'BSE_EQ|INE000000001',now));
});
test('empty states cannot carry hidden levels or a quote timestamp',()=>{
    for(const status of ['UNAVAILABLE','STALE']){
        const empty={instrumentKey:key,status,observedAt:null,bids:[],asks:[]};
        assert.ok(validOwnedDepth(empty,key,now));
        assert.ok(!validOwnedDepth({...empty,bids:book.bids},key,now));
        assert.ok(!validOwnedDepth({...empty,observedAt},key,now));
    }
    assert.ok(validOwnedDepth({instrumentKey:null,status:'UNSUPPORTED',observedAt:null,bids:[],asks:[]},null,now));
});
test('reject crossed unordered oversized and malformed books',()=>{
    for(const bids of [[{price:'100.20',quantity:'1'}],[{price:'100.10',quantity:1}],
        [{price:'100.10',quantity:'9223372036854775808'}],[{price:'100.10',quantity:'1'},{price:'100.10',quantity:'2'}],
        Array.from({length:21},()=>book.bids[0]),[{price:'100.100',quantity:'1'}]]){
        assert.ok(!validOwnedDepth({...book,bids},key,now));
    }
});

test('numeric BSE listing is exact and cannot substitute for NSE or a different BSE listing',()=>{
    const bse={...book,instrumentKey:'BSE_EQ|500209'};
    assert.ok(validOwnedDepth(bse,bse.instrumentKey,now));
    assert.ok(!validOwnedDepth(bse,'BSE_EQ|500210',now));
    assert.ok(!validOwnedDepth({...bse,instrumentKey:'NSE_EQ|500209'},'NSE_EQ|500209',now));
});
