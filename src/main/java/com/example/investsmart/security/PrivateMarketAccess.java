package com.example.investsmart.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Additional single-owner boundary for the explicitly selected private market runtime.
 * Never register this filter globally or use it as a replacement for normal authentication.
 */
public final class PrivateMarketAccess extends OncePerRequestFilter {
    public static final String PROFILE = "private-market";
    public static final String DATABASE = "jdbc:mysql://127.0.0.1:13309/investsmart_private_market";
    private final String ownerEmail;

    private PrivateMarketAccess(String ownerEmail) { this.ownerEmail = ownerEmail; }

    public static PrivateMarketAccess forEnvironment(Environment env) {
        if (!Arrays.asList(env.getActiveProfiles()).contains(PROFILE)) return null;
        if (!Arrays.equals(env.getActiveProfiles(), new String[]{PROFILE}))
            throw new IllegalStateException("Private market mode requires its own exclusive profile.");
        require(env, "server.address", "127.0.0.1");
        require(env, "server.forward-headers-strategy", "none");
        require(env, "spring.datasource.url", DATABASE);
        require(env, "investsmart.public-url", "http://localhost:5173");
        require(env, "investsmart.cors.origins", "http://localhost:5173");
        require(env, "upstox.api.base-url", "https://api.upstox.com");
        require(env, "spring.mail.host", "127.0.0.1");
        require(env, "spring.mail.port", "1026");
        if (env.getProperty("spring.datasource.username", "").isBlank()
                || "root".equalsIgnoreCase(env.getProperty("spring.datasource.username", "").trim())
                || env.getProperty("spring.datasource.password", "").isBlank())
            throw new IllegalStateException("Private market mode needs dedicated non-root database credentials.");
        if (env.getProperty("upstox.api.token", "").isBlank())
            throw new IllegalStateException("Private market mode needs a locally supplied read-only Analytics Token.");
        String owner = SecurityAccounts.normalize(env.getProperty("investsmart.private-market.owner-email", ""));
        if (!owner.matches("[^\\s@<>]+@[^\\s@<>]+\\.[^\\s@<>]+"))
            throw new IllegalStateException("Private market mode needs one configured owner email.");
        return new PrivateMarketAccess(owner);
    }

    private static void require(Environment env, String key, String expected) {
        if (!expected.equals(env.getProperty(key)))
            throw new IllegalStateException("Invalid private market isolation setting: " + key);
    }

    String denialReason(HttpServletRequest request, org.springframework.security.core.Authentication auth) {
        if (!"127.0.0.1".equals(request.getRemoteAddr())) return "NON_IPV4_LOOPBACK";
        if (request.getHeader("Forwarded") != null
                || request.getHeader("X-Forwarded-For") != null
                || request.getHeader("X-Forwarded-Host") != null
                || request.getHeader("X-Forwarded-Proto") != null) return "FORWARDED_HEADER";
        if (auth != null && !(auth instanceof AnonymousAuthenticationToken)
                && auth.isAuthenticated() && !ownerEmail.equals(SecurityAccounts.normalize(auth.getName())))
            return "NON_OWNER_PRINCIPAL";
        return null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store");
        var auth = SecurityContextHolder.getContext().getAuthentication();
        String denial = denialReason(request, auth);
        if (denial != null) {
            // Fixed categories only: no address, principal, request path, headers or credentials.
            logger.debug("Private market access denied: " + denial);
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.getWriter().write("{\"status\":403,\"message\":\"Private market access denied.\"}");
            return;
        }
        // The existing SecurityFilterChain still requires a verified authenticated user
        // for all market, watchlist, chart and investment routes.
        chain.doFilter(request, response);
    }
}
