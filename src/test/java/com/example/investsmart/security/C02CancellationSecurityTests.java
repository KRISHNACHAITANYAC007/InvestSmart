package com.example.investsmart.security;

import com.example.investsmart.config.SecurityConfig;
import com.example.investsmart.controller.ConditionalOrderController;
import com.example.investsmart.entity.User;
import com.example.investsmart.service.ConditionalOrders;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * C02 denial discrimination using the actual production security chain and conditional
 * controller, but mocked authentication, security-event storage and order service.
 * No Spring Boot application startup, data source, order, ledger or financial write.
 * Does not reproduce the original Windows browser or prove its historical 403 cause.
 */
@SpringJUnitWebConfig(C02CancellationSecurityTests.Config.class)
class C02CancellationSecurityTests {
    static final String ORIGIN = "http://127.0.0.1:5173";
    static final String ROUTE = "/orders/conditional/diagnostic-only";
    static final String SESSION = "synthetic-session";
    static final String OWNER = "synthetic-owner@example.invalid";

    @Configuration(proxyBeanMethods=false)
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, JwtAuthenticationFilter.class, ConditionalOrderController.class, TokenProbe.class})
    static class Config {
        @Bean SecurityAccounts accounts(){return mock(SecurityAccounts.class);}
        @Bean SecurityEvents events(){return mock(SecurityEvents.class);}
        @Bean ConditionalOrders orders(){return mock(ConditionalOrders.class);}
    }
    // Same token-access contract as AuthController, without its unrelated dependencies.
    @RestController
    static class TokenProbe {
        @GetMapping("/auth/csrf")
        Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken());}
    }
    @Autowired WebApplicationContext context;
    @Autowired SecurityAccounts accounts;
    @Autowired SecurityEvents events;
    @Autowired ConditionalOrders orders;
    MockMvc mvc;

    @BeforeEach void setup(){
        reset(accounts,events,orders);
        var owner=new User();owner.setEmail(OWNER);owner.setRole("USER");
        when(accounts.authenticate(eq(SESSION),any(HttpServletRequest.class))).thenAnswer(invocation->{
            HttpServletRequest request=invocation.getArgument(1);
            request.setAttribute("userId",1L);
            return owner;
        });
        when(events.source(any(HttpServletRequest.class))).thenReturn("synthetic-source");
        mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }
    Cookie session(){return new Cookie(SecurityAccounts.COOKIE,SESSION);}
    Cookie token()throws Exception{
        var result=mvc.perform(get("/auth/csrf").header("Origin",ORIGIN)).andExpect(status().isOk()).andReturn();
        var cookie=result.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(cookie);
        String value=com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(),"$.token");
        assertEquals(cookie.getValue(),value);
        return cookie;
    }
    void preflight()throws Exception{
        mvc.perform(options(ROUTE).header("Origin",ORIGIN)
            .header("Access-Control-Request-Method","DELETE")
            .header("Access-Control-Request-Headers","x-xsrf-token"))
            .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin",ORIGIN))
            .andExpect(header().string("Access-Control-Allow-Credentials","true"));
        verifyNoInteractions(orders);
    }
    @Test void normalPreflightAndMatchingCookieHeaderReachMockCancellationOnce()throws Exception{
        var csrf=token();preflight();
        mvc.perform(delete(ROUTE).header("Origin",ORIGIN).cookie(session(),csrf)
            .header("X-XSRF-TOKEN",csrf.getValue())).andExpect(status().isOk());
        verify(orders).cancel(OWNER,"diagnostic-only");
        verifyNoMoreInteractions(orders);
    }
    @Test void successfulPreflightDoesNotAuthorizeMismatchedDelete()throws Exception{
        var csrf=token();var different=token();assertNotEquals(csrf.getValue(),different.getValue());preflight();
        mvc.perform(delete(ROUTE).header("Origin",ORIGIN).cookie(session(),csrf)
            .header("X-XSRF-TOKEN",different.getValue())).andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value("Access denied or security token missing. Refresh and retry."));
        verifyNoInteractions(orders);
        verify(events).record(eq("ACCESS_DENIED"),isNull(),any(),any(HttpServletRequest.class),eq("Protected operation denied"));
    }
    @Test void absentHeaderOrCookieFailsClosedWithoutReachingMockService()throws Exception{
        var csrf=token();
        mvc.perform(delete(ROUTE).header("Origin",ORIGIN).cookie(session(),csrf))
            .andExpect(status().isForbidden());
        mvc.perform(delete(ROUTE).header("Origin",ORIGIN).cookie(session())
            .header("X-XSRF-TOKEN",csrf.getValue())).andExpect(status().isForbidden());
        verifyNoInteractions(orders);
    }
    @Test void matchingCsrfDoesNotAuthorizeSignedOutRequest()throws Exception{
        var csrf=token();
        mvc.perform(delete(ROUTE).header("Origin",ORIGIN).cookie(csrf)
            .header("X-XSRF-TOKEN",csrf.getValue())).andExpect(status().isUnauthorized());
        verifyNoInteractions(orders);
    }
    @Test void disallowedOriginIsRejectedEvenWithMatchingCookieHeader()throws Exception{
        var csrf=token();
        mvc.perform(delete(ROUTE).header("Origin","http://127.0.0.1:59999").cookie(session(),csrf)
            .header("X-XSRF-TOKEN",csrf.getValue())).andExpect(status().isForbidden());
        verifyNoInteractions(orders);
    }
    @Test void laterNewTokenDoesNotProveEarlierMatchingRequestWasInvalid()throws Exception{
        var first=token();
        mvc.perform(delete(ROUTE).header("Origin",ORIGIN).cookie(session(),first)
            .header("X-XSRF-TOKEN",first.getValue())).andExpect(status().isOk());
        var later=token(); // Deliberately omit old cookie to model a new token issuance.
        assertNotEquals(first.getValue(),later.getValue());
        verify(orders).cancel(OWNER,"diagnostic-only");
        verifyNoMoreInteractions(orders);
    }
}
