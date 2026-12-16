package com.example.investsmart.market;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import static org.junit.jupiter.api.Assertions.*;

class LocalFuturesAccessTests {
    private MockEnvironment env(String... profiles) {
        var env=new MockEnvironment().withProperty("server.address","127.0.0.1")
            .withProperty("server.forward-headers-strategy","none")
            .withProperty("upstox.api.base-url","https://api.upstox.com")
            .withProperty("investsmart.private-market.owner-email","owner@example.invalid");
        env.setActiveProfiles(profiles);
        return env;
    }
    private MockHttpServletRequest request(){
        var request=new MockHttpServletRequest();request.setRemoteAddr("127.0.0.1");return request;
    }
    @Test void onlyConfiguredOwnerOnLoopback() {
        var env=env("local","local-market-preview");
        assertTrue(LocalFuturesAccess.allowed(env,request(),()->"OWNER@example.invalid"));
        assertFalse(LocalFuturesAccess.allowed(env,request(),()->"other@example.invalid"));
        assertFalse(LocalFuturesAccess.allowed(env,request(),null));
        env.setProperty("investsmart.private-market.owner-email","");
        assertFalse(LocalFuturesAccess.allowed(env,request(),()->"owner@example.invalid"));
    }
    @Test void rejectsNonlocalAndForwarding(){
        var env=env("local-market-preview");var request=request();
        request.setRemoteAddr("192.0.2.1");
        assertFalse(LocalFuturesAccess.allowed(env,request,()->"owner@example.invalid"));
        request.setRemoteAddr("127.0.0.1");request.addHeader("X-Forwarded-For","127.0.0.1");
        assertFalse(LocalFuturesAccess.allowed(env,request,()->"owner@example.invalid"));
        env.setProperty("server.address","0.0.0.0");
        assertFalse(LocalFuturesAccess.allowed(env,request(),()->"owner@example.invalid"));
    }
    @Test void refusesOrdinaryAndProductionProfilesOrWrongProvider(){
        assertFalse(LocalFuturesAccess.allowed(env("local"),request(),()->"owner@example.invalid"));
        assertFalse(LocalFuturesAccess.allowed(env("local-market-preview","prod"),request(),()->"owner@example.invalid"));
        assertFalse(LocalFuturesAccess.allowed(env("private-market","local"),request(),()->"owner@example.invalid"));
        assertTrue(LocalFuturesAccess.allowed(env("private-market"),request(),()->"owner@example.invalid"));
        var env=env("local-market-preview");env.setProperty("upstox.api.base-url","http://localhost:9999");
        assertFalse(LocalFuturesAccess.allowed(env,request(),()->"owner@example.invalid"));
    }
}
