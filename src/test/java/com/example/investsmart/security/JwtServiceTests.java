package com.example.investsmart.security;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class JwtServiceTests {
    // Public synthetic fixtures minted by unmodified JJWT0.12.6, never owner credentials.
    static final String[] LEGACY = {"eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJzeW50aGV0aWNAZXhhbXBsZS5pbnZhbGlkIiwianRpIjoic3ludGhldGljLXNlc3Npb24iLCJyb2xlIjoiVVNFUiIsImlhdCI6MTU3NzgzNjgwMCwiZXhwIjoyMjA4OTg4ODAwfQ.J_9CYzQ6wpmCHObZ4PIvpGXO2RuusvscGtpmR2Sup5k","eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiJzeW50aGV0aWNAZXhhbXBsZS5pbnZhbGlkIiwianRpIjoic3ludGhldGljLXNlc3Npb24iLCJyb2xlIjoiVVNFUiIsImlhdCI6MTU3NzgzNjgwMCwiZXhwIjoyMjA4OTg4ODAwfQ.PCXa5pgNwmbWfIjy10VzZbSTVcQ3preW2veEcV6qlRwp7gs-USEpMCDSxY4jC2nf","eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJzeW50aGV0aWNAZXhhbXBsZS5pbnZhbGlkIiwianRpIjoic3ludGhldGljLXNlc3Npb24iLCJyb2xlIjoiVVNFUiIsImlhdCI6MTU3NzgzNjgwMCwiZXhwIjoyMjA4OTg4ODAwfQ.AbDWkGq97xO4AKczuKCtk_T-WEakky0GTUKKeLVy97JlSXxGIcH-pSMj2muot8sUrIZ3tccpwH4yCjsx24orog"};
    final String key="j".repeat(32);
    final JwtService service=new JwtService(key);
    String token(){return service.sessionToken("synthetic@example.invalid","USER","synthetic-session",Instant.now().plusSeconds(300));}
    @Test void legacyJjwtSessionsRemainVerifiableWithoutKeyRotation(){
        int[] sizes={32,48,64};for(int i=0;i<sizes.length;i++){
            var jwt=new JwtService("j".repeat(sizes[i]));assertEquals("synthetic@example.invalid",jwt.extractEmail(LEGACY[i]));assertEquals("synthetic-session",jwt.sessionId(LEGACY[i]));
        }
    }
    @Test void newlyIssuedSessionsPreserveClaimsAndAlgorithm(){
        int[] sizes={32,48,64};String[] algorithms={"HS256","HS384","HS512"};
        for(int i=0;i<sizes.length;i++){var jwt=new JwtService("j".repeat(sizes[i]));var text=jwt.sessionToken("synthetic@example.invalid","USER","synthetic-session",Instant.now().plusSeconds(300));
            var decoded=JWT.decode(text);assertEquals(algorithms[i],decoded.getAlgorithm());assertEquals("USER",decoded.getClaim("role").asString());assertEquals("synthetic-session",jwt.sessionId(text));}
    }
    @Test void weakKeysAreRejected(){assertThrows(IllegalArgumentException.class,()->new JwtService("short"));}
    @Test void wrongSigningKeyIsRejected(){assertThrows(JWTVerificationException.class,()->new JwtService("x".repeat(32)).extractEmail(token()));}
    @Test void expiredSessionIsRejected(){var expired=service.sessionToken("synthetic@example.invalid","USER","id",Instant.now().minusSeconds(10));assertThrows(JWTVerificationException.class,()->service.sessionId(expired));}
    @Test void missingOrBlankRequiredClaimsAreRejected(){
        for(var text:new String[]{JWT.create().withSubject("synthetic@example.invalid").withJWTId("id").sign(Algorithm.HMAC256(key)),JWT.create().withExpiresAt(Instant.now().plusSeconds(300)).sign(Algorithm.HMAC256(key)),service.sessionToken(" ","USER","id",Instant.now().plusSeconds(300)),service.sessionToken("synthetic@example.invalid","USER"," ",Instant.now().plusSeconds(300))})assertThrows(JWTVerificationException.class,()->service.extractEmail(text));
    }
    @Test void unsupportedCompressionAndCriticalHeadersAreRejected(){
        for(var header:Map.of("zip","DEF","crit","unsupported").entrySet()){
            var text=JWT.create().withHeader(Map.of(header.getKey(),header.getValue())).withSubject("synthetic@example.invalid").withJWTId("id").withExpiresAt(Instant.now().plusSeconds(300)).sign(Algorithm.HMAC256(key));assertThrows(JWTVerificationException.class,()->service.extractEmail(text));
        }
    }
    @Test void malformedEncryptedAndOversizedFormatsAreRejected(){for(var text:new String[]{"", "not-a-token", "a.b.c.d.e", "a".repeat(8193)})assertThrows(JWTVerificationException.class,()->service.extractEmail(text));assertThrows(JWTVerificationException.class,()->service.extractEmail(null));}
}
