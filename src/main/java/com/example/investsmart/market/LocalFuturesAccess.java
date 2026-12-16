package com.example.investsmart.market;

import com.example.investsmart.security.SecurityAccounts;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.Arrays;
import org.springframework.core.env.Environment;

/** Endpoint-level defense for both owner-only catalog modes. No financial writes. */
final class LocalFuturesAccess {
    private LocalFuturesAccess() {}
    static boolean allowed(Environment env,HttpServletRequest request,Principal principal) {
        var profiles=Arrays.asList(env.getActiveProfiles());
        boolean privateMode=profiles.contains("private-market");
        if(privateMode ? profiles.size()!=1 :
            !profiles.contains("local-market-preview")||profiles.contains("prod")
                ||profiles.contains("production")||profiles.contains("test"))return false;
        if(!"127.0.0.1".equals(env.getProperty("server.address"))
            ||!"none".equals(env.getProperty("server.forward-headers-strategy"))
            ||!"https://api.upstox.com".equals(env.getProperty("upstox.api.base-url"))
            ||!"127.0.0.1".equals(request.getRemoteAddr()))return false;
        for(String header: new String[]{"Forwarded","X-Forwarded-For","X-Forwarded-Host","X-Forwarded-Proto","X-Forwarded-Port","X-Real-IP"})
            if(request.getHeader(header)!=null)return false;
        String owner=SecurityAccounts.normalize(env.getProperty("investsmart.private-market.owner-email",""));
        return owner.matches("[^\\s@<>]+@[^\\s@<>]+\\.[^\\s@<>]+") && principal!=null
            && owner.equals(SecurityAccounts.normalize(principal.getName()));
    }
}
