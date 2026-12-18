package com.example.investsmart.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Additional acceptance-only boundary; normal authentication and CSRF remain active. */
@Component @Profile("sec03-acceptance") @Order(Ordered.HIGHEST_PRECEDENCE)
public class AcceptanceBoundary extends OncePerRequestFilter {
    private final String proxyToken;
    public AcceptanceBoundary(Environment env) {
        proxyToken=System.getProperty("sec03.proxy.token","");
        if(!proxyToken.matches("[A-Za-z0-9_-]{43}"))throw new IllegalStateException("Private proxy channel unavailable.");
        if (!Arrays.equals(env.getActiveProfiles(),new String[]{"sec03-acceptance"})
            || !"true".equals(System.getProperty("sec03.guard.passed")))
            throw new IllegalStateException("Use the guarded acceptance launcher only.");
        for(var entry:Map.of("spring.datasource.url","jdbc:mysql://127.0.0.1:13313/investsmart_original_rekey_stage",
            "server.address","127.0.0.1","server.port","18448","spring.jpa.hibernate.ddl-auto","validate",
            "investsmart.security.initialize-schema","false","investsmart.public-url","https://localhost:18447").entrySet())
            if(!entry.getValue().equals(env.getProperty(entry.getKey()))) throw new IllegalStateException("Acceptance configuration rejected.");
    }
    static boolean proxyAuthorized(HttpServletRequest req,String expected) {
        var headers=req.getHeaders("X-Sec03-Proxy");
        if(headers==null||!headers.hasMoreElements())return false;
        String value=headers.nextElement();
        return !headers.hasMoreElements() && value.length()==expected.length()
            && java.security.MessageDigest.isEqual(value.getBytes(java.nio.charset.StandardCharsets.US_ASCII),expected.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }
    public static boolean allowed(String method,String path) {
        return switch(method) {
            case "GET" -> Set.of(
                "/health",
                "/users/me",
                "/users/me/sessions",
                "/auth/csrf",
                "/auth/lock-status",
                "/auth/passkeys"
                ,"/auth/phone/code"
            ).contains(path);

            case "POST" -> Set.of(
                "/auth/login",
                "/auth/logout",
                "/auth/mfa",
                "/auth/mfa-replacement/start",
                "/auth/mfa-replacement/finish",
                "/auth/mfa-replacement/cancel",
                "/auth/lock",
                "/auth/unlock/options",
                "/auth/unlock",
                "/auth/passkeys/registration/options",
                "/auth/passkeys/registration",
                "/users/me/reauthenticate",
                "/users/me/sessions/revoke-others"
                ,"/auth/phone/display/options","/auth/phone/display","/auth/phone/close",
                "/auth/phone/verify","/auth/phone/login/options","/auth/phone/login"
            ).contains(path);

            case "DELETE" ->
                path.matches("/users/me/sessions/[A-Za-z0-9_-]+");

            default -> false;
        };
    }
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws IOException,ServletException {
        if(!Set.of("127.0.0.1","0:0:0:0:0:0:0:1","::1").contains(req.getRemoteAddr()) || !proxyAuthorized(req,proxyToken) || !allowed(req.getMethod(),req.getRequestURI())) {
            res.setStatus(403);res.setContentType("application/json");res.getWriter().write("{\"message\":\"Unavailable during authentication acceptance\"}");return;
        }
        chain.doFilter(req,res);
    }
}
