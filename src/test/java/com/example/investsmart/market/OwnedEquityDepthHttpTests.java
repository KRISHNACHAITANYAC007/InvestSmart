package com.example.investsmart.market;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import com.example.investsmart.security.SecurityAccounts;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.*;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Only synthetic, explicitly opted-in source; no provider is registered outside this test context. */
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:owned-depth-http;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
    "investsmart.paper.depth.api-enabled=true","investsmart.paper.depth.source-enabled=true"})
@ActiveProfiles("test") @AutoConfigureMockMvc(print=MockMvcPrint.NONE) @Import(OwnedEquityDepthHttpTests.Config.class)
class OwnedEquityDepthHttpTests {
    static class Reviewed implements OwnedEquityDepthController.Source {
        final AtomicInteger calls=new AtomicInteger();
        volatile boolean authorized=true;
        public OwnedEquityDepthController.Evidence observation(String key,Instant now){
            calls.incrementAndGet();
            var book=new EquityDepthPolicy.Observation(key,now,List.of(new EquityDepthPolicy.Level(new BigDecimal("100.00"),3)),
                List.of(new EquityDepthPolicy.Level(new BigDecimal("101.00"),5)));
            return new OwnedEquityDepthController.Evidence(authorized,true,book);
        }
    }
    @TestConfiguration static class Config {@Bean Reviewed depthTestSource(){return new Reviewed();}}
    @Autowired MockMvc mvc;@Autowired SecurityAccounts security;@Autowired UserRepository users;
    @Autowired StockRepository stocks;@Autowired WatchlistRepository watchlists;@Autowired Reviewed source;
    User user(){
        var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(new BigDecimal("1000.00"));
        return users.saveAndFlush(u);
    }
    Cookie cookie(User u){return new Cookie(SecurityAccounts.COOKIE,security.issue(u,new MockHttpServletRequest(),new MockHttpServletResponse()));}
    @Test void actualOwnerCookieNoStoreAndNoForeignOrClientEvidenceInvocation()throws Exception{
        var owner=user();var other=user();var a=cookie(owner);var b=cookie(other);
        var stock=new Stock();stock.setSymbol("DEPTHBSE");stock.setInstrumentKey("BSE_EQ|500209");stock.setIsin("INE009A01021");stock.setExchange("BSE");
        stock=stocks.saveAndFlush(stock);
        var row=new Watchlist();row.setUser(owner);row.setStock(stock);watchlists.saveAndFlush(row);
        String url="/market/depth/"+stock.getId();
        source.calls.set(0);source.authorized=true;
        try{
            mvc.perform(get(url)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
            mvc.perform(get(url).cookie(b)).andExpect(status().isNotFound()).andExpect(header().string("Cache-Control","no-store"));
            mvc.perform(get(url+"?owner="+owner.getId()).cookie(a)).andExpect(status().isBadRequest());
            assertEquals(0,source.calls.get());
            mvc.perform(get(url).cookie(a)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
                .andExpect(jsonPath("$.instrumentKey").value("BSE_EQ|500209")).andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.bids[0].price").value("100.00")).andExpect(jsonPath("$.asks[0].quantity").value("5"));
            assertEquals(1,source.calls.get());
            source.authorized=false;
            mvc.perform(get(url).cookie(a)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.bids.length()").value(0)).andExpect(jsonPath("$.asks.length()").value(0));
            assertEquals(2,source.calls.get());
            assertEquals(1,watchlists.findByUserId(owner.getId()).size());assertTrue(watchlists.findByUserId(other.getId()).isEmpty());
        }finally{source.authorized=true;source.calls.set(0);}
    }
}
