package com.example.investsmart.security;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AcceptanceBoundaryTests {
    @Test void existingPhoneLoginAllowedButEnrollmentReplacementAndRecoveryBlocked(){
        for(String path:new String[]{"/auth/phone/display/options","/auth/phone/display","/auth/phone/close","/auth/phone/verify","/auth/phone/login/options","/auth/phone/login"})assertTrue(AcceptanceBoundary.allowed("POST",path));
        for(String path:new String[]{"/auth/phone/pair","/auth/phone/registration/options","/auth/phone/registration","/auth/phone/acknowledge","/auth/phone/replacement","/auth/phone/recover","/users/me/phone/replace"})assertFalse(AcceptanceBoundary.allowed("POST",path));
    }
    @Test void privateChannelRejectsDirectWrongAndDuplicateHeaders(){
        String token="a".repeat(43);
        var req=new org.springframework.mock.web.MockHttpServletRequest();
        assertFalse(AcceptanceBoundary.proxyAuthorized(req,token));
        req.addHeader("X-Sec03-Proxy","wrong");
        assertFalse(AcceptanceBoundary.proxyAuthorized(req,token));
        req.removeHeader("X-Sec03-Proxy");req.addHeader("X-Sec03-Proxy",token);
        assertTrue(AcceptanceBoundary.proxyAuthorized(req,token));
        req.addHeader("X-Sec03-Proxy",token);
        assertFalse(AcceptanceBoundary.proxyAuthorized(req,token));
    }

    @Test
    void permitsRequiredAuthentication() {
        assertTrue(AcceptanceBoundary.allowed("POST", "/auth/login"));
        assertTrue(AcceptanceBoundary.allowed("POST", "/auth/mfa"));
        assertTrue(AcceptanceBoundary.allowed("POST", "/auth/logout"));
        assertTrue(AcceptanceBoundary.allowed("GET", "/auth/csrf"));
        assertTrue(AcceptanceBoundary.allowed("GET", "/users/me"));
        assertTrue(AcceptanceBoundary.allowed("POST", "/auth/unlock"));
    }

    @Test
    void blocksFinancialOperations() {
        assertFalse(AcceptanceBoundary.allowed("POST", "/orders"));
        assertFalse(AcceptanceBoundary.allowed("POST", "/wallet/deposit"));
        assertFalse(AcceptanceBoundary.allowed("GET", "/portfolio/me"));
        assertFalse(AcceptanceBoundary.allowed("POST", "/orders/conditional"));
    }

    @Test
    void blocksUnapprovedAccountChanges() {
        assertFalse(AcceptanceBoundary.allowed("POST", "/auth/register"));
        assertFalse(AcceptanceBoundary.allowed("POST", "/auth/reset-password"));
        assertFalse(AcceptanceBoundary.allowed("POST", "/users/me/password"));
        assertFalse(AcceptanceBoundary.allowed("POST", "/auth/forgot-password"));
    }

    @Test
    void rejectsUnknownRoutesAndMethods() {
        assertFalse(AcceptanceBoundary.allowed("POST", "/auth/unknown"));
        assertFalse(AcceptanceBoundary.allowed("GET", "/auth/login"));
        assertFalse(AcceptanceBoundary.allowed("PUT", "/users/me"));
        assertFalse(AcceptanceBoundary.allowed("GET", "/admin/overview"));
    }
}
