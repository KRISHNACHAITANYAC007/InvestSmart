package com.example.investsmart.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PrivateMarketAccessTests {
    private MockEnvironment environment() {
        var env = new MockEnvironment();
        env.setActiveProfiles(PrivateMarketAccess.PROFILE);
        return env.withProperty("server.address", "127.0.0.1")
            .withProperty("server.forward-headers-strategy", "none")
            .withProperty("spring.datasource.url", PrivateMarketAccess.DATABASE)
            .withProperty("spring.datasource.username", "private_user")
            .withProperty("spring.datasource.password", "unit-test-placeholder")
            .withProperty("investsmart.public-url", "http://localhost:5173")
            .withProperty("investsmart.cors.origins", "http://localhost:5173")
            .withProperty("upstox.api.base-url", "https://api.upstox.com")
            .withProperty("upstox.api.token", "unit-test-placeholder")
            .withProperty("spring.mail.host", "127.0.0.1")
            .withProperty("spring.mail.port", "1026")
            .withProperty("investsmart.private-market.owner-email", "owner@example.invalid");
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test void ordinaryProfilesRemainUnchanged() {
        var env = new MockEnvironment();
        env.setActiveProfiles("test");
        assertNull(PrivateMarketAccess.forEnvironment(env));
    }
    @Test void privateProfileMustBeExclusive() {
        var env = environment();
        env.setActiveProfiles("private-market", "prod");
        assertThrows(IllegalStateException.class, () -> PrivateMarketAccess.forEnvironment(env));
    }
    @Test void rejectsUnsafeOverridesAndMissingToken() {
        for (var key : List.of("server.address", "server.forward-headers-strategy",
                "spring.datasource.url", "spring.datasource.username", "spring.datasource.password",
                "investsmart.public-url", "investsmart.cors.origins", "upstox.api.base-url",
                "upstox.api.token", "spring.mail.host", "spring.mail.port",
                "investsmart.private-market.owner-email")) {
            var env = environment().withProperty(key, "");
            assertThrows(IllegalStateException.class, () -> PrivateMarketAccess.forEnvironment(env), key);
        }
        assertThrows(IllegalStateException.class, () -> PrivateMarketAccess.forEnvironment(
            environment().withProperty("spring.datasource.username", "root")));
    }

    private MockFilterChain request(String remote, String principal, boolean forwarded, int status) throws Exception {
        var filter = PrivateMarketAccess.forEnvironment(environment());
        var req = new MockHttpServletRequest("GET", "/market/quotes");
        req.setRemoteAddr(remote);
        if (forwarded) req.addHeader("X-Forwarded-For", "127.0.0.1");
        SecurityContextHolder.clearContext();
        if (principal != null) SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        filter.doFilter(req, response, chain);
        assertEquals(status, response.getStatus());
        assertEquals("no-store", response.getHeader("Cache-Control"));
        return chain;
    }

    @Test void onlyConfiguredOwnerPassesAuthenticatedRequests() throws Exception {
        assertNotNull(request("127.0.0.1", "OWNER@example.invalid", false, 200).getRequest());
        assertNull(request("127.0.0.1", "other@example.invalid", false, 403).getRequest());
    }
    @Test void rejectsRemoteAndForwardedRequestsEvenForOwner() throws Exception {
        assertNull(request("192.0.2.1", "owner@example.invalid", false, 403).getRequest());
        assertNull(request("127.0.0.1", "owner@example.invalid", true, 403).getRequest());
    }
    @Test void anonymousStillNeedsOrdinarySecurityChain() throws Exception {
        assertNotNull(request("127.0.0.1", null, false, 200).getRequest());
    }

    @Test void denialDiagnosticsAreFixedCategoriesAndPreservePrecedence() {
        var filter = PrivateMarketAccess.forEnvironment(environment());
        var owner = new UsernamePasswordAuthenticationToken("OWNER@example.invalid", null, List.of());
        var other = new UsernamePasswordAuthenticationToken("other@example.invalid", null, List.of());
        var req = new MockHttpServletRequest();
        req.setRemoteAddr("127.0.0.1");
        assertNull(filter.denialReason(req, owner));
        assertNull(filter.denialReason(req, null));
        assertEquals("NON_OWNER_PRINCIPAL", filter.denialReason(req, other));
        for (String header : List.of("Forwarded", "X-Forwarded-For", "X-Forwarded-Host", "X-Forwarded-Proto")) {
            var forwarded = new MockHttpServletRequest();
            forwarded.setRemoteAddr("127.0.0.1");
            forwarded.addHeader(header, "untrusted");
            assertEquals("FORWARDED_HEADER", filter.denialReason(forwarded, owner));
            assertEquals("FORWARDED_HEADER", filter.denialReason(forwarded, other));
            forwarded.setRemoteAddr("192.0.2.1");
            assertEquals("NON_IPV4_LOOPBACK", filter.denialReason(forwarded, other));
        }
        req.setRemoteAddr("::1");
        assertEquals("NON_IPV4_LOOPBACK", filter.denialReason(req, owner));
    }

    @Test void unauthenticatedMailIsRestrictedToPrivateLoopback() {
        var env = environment()
            .withProperty("spring.mail.properties.mail.smtp.auth", "false")
            .withProperty("spring.mail.properties.mail.smtp.starttls.enable", "false")
            .withProperty("spring.mail.properties.mail.smtp.starttls.required", "false");
        assertTrue(AccountMail.privateLoopbackMail(env,"127.0.0.1",1026,"",""));
        assertFalse(AccountMail.privateLoopbackMail(env,"smtp.example.invalid",1026,"",""));
        assertFalse(AccountMail.privateLoopbackMail(env,"127.0.0.1",587,"",""));
        assertFalse(AccountMail.privateLoopbackMail(env,"127.0.0.1",1026,"user",""));
        env.withProperty("spring.mail.properties.mail.smtp.auth","true");
        assertFalse(AccountMail.privateLoopbackMail(env,"127.0.0.1",1026,"",""));
        env.withProperty("spring.mail.properties.mail.smtp.auth","false");
        env.setActiveProfiles("private-market","prod");
        assertFalse(AccountMail.privateLoopbackMail(env,"127.0.0.1",1026,"",""));
        env.setActiveProfiles("prod");
        assertFalse(AccountMail.privateLoopbackMail(env,"127.0.0.1",1026,"",""));
    }
}
