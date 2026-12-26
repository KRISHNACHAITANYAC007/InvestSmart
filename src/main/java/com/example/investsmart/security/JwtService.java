package com.example.investsmart.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Local HMAC session JWS only. No encryption, compression or remote keys. */
@Service
public class JwtService {
    private final Algorithm algorithm;
    public JwtService(@Value("${jwt.secret}") String secret) {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < 32) throw new IllegalArgumentException("JWT signing key must contain at least 32 UTF-8 bytes");
        // Preserve the previous key-length-based signing algorithm; no key rotation.
        algorithm = key.length >= 64 ? Algorithm.HMAC512(key)
                : key.length >= 48 ? Algorithm.HMAC384(key) : Algorithm.HMAC256(key);
    }
    public String sessionToken(String email, String role, String sessionId, Instant expires) {
        return JWT.create().withSubject(email).withJWTId(sessionId).withClaim("role", role)
                .withIssuedAt(Instant.now()).withExpiresAt(expires).sign(algorithm);
    }
    public String sessionId(String token) { return verified(token).getId(); }
    public String extractEmail(String token) { return verified(token).getSubject(); }
    private DecodedJWT verified(String token) {
        if (token == null || token.length() > 8192) throw new JWTVerificationException("Invalid session token size");
        var jwt = JWT.require(algorithm).withClaimPresence("exp").withClaimPresence("sub")
                .withClaimPresence("jti").build().verify(token);
        if (!jwt.getHeaderClaim("zip").isMissing() || !jwt.getHeaderClaim("crit").isMissing()
                || jwt.getSubject() == null || jwt.getSubject().isBlank()
                || jwt.getId() == null || jwt.getId().isBlank())
            throw new JWTVerificationException("Unsupported session token");
        return jwt;
    }
}
