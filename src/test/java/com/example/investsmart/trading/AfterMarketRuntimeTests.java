package com.example.investsmart.trading;
import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import com.example.investsmart.security.SecurityAccounts;
import java.math.BigDecimal;
import java.util.UUID;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties={"investsmart.paper.amo.runtime-enabled=true","investsmart.paper.amo.api-enabled=true"}) @ActiveProfiles("test") @AutoConfigureMockMvc(print=MockMvcPrint.NONE)
class AfterMarketRuntimeTests {
    @Autowired MockMvc mvc;@Autowired UserRepository users;@Autowired StockRepository stocks;@Autowired JdbcTemplate db;@Autowired SecurityAccounts security;
    @Autowired AfterMarketSettings settings;@Autowired AfterMarketJobs jobs;@Autowired ReviewedEquitySessionFiles sessions;
    @Test void explicitRuntimeWithMissingReviewsStaysUnavailableWithoutMoneyMutation()throws Exception{
        assertFalse(settings.verifiedUnits());assertTrue(sessions.next("NSE").isEmpty());assertTrue(sessions.current("NSE",java.time.Instant.now()).isEmpty());
        var user=new User();user.setEmail(UUID.randomUUID()+"@example.invalid");user.setRole("USER");user.setEmailVerified(true);user.setVirtualBalance(new BigDecimal("10000"));user=users.saveAndFlush(user);
        var stock=new Stock();stock.setSymbol(UUID.randomUUID().toString());stock.setInstrumentKey("NSE_EQ|INE000000001");stock.setIsin("INE000000001");stock.setExchange("NSE");stock=stocks.saveAndFlush(stock);
        try{
            var cookie=new Cookie(SecurityAccounts.COOKIE,security.issue(user,new MockHttpServletRequest(),new MockHttpServletResponse()));
            mvc.perform(get("/orders/after-market").cookie(cookie)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
            String body="{\"requestId\":\""+UUID.randomUUID()+"\",\"stockId\":"+stock.getId()+",\"instrumentKey\":\"NSE_EQ|INE000000001\",\"quantity\":1,\"limitPrice\":100.00}";
            mvc.perform(post("/orders/after-market").cookie(cookie).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isServiceUnavailable());jobs.run();
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_amo_queue WHERE user_id=?",Integer.class,user.getId()));assertEquals(0,users.findById(user.getId()).orElseThrow().getVirtualBalance().compareTo(new BigDecimal("10000")));
        }finally{db.update("DELETE FROM auth_sessions WHERE user_id=?",user.getId());db.update("DELETE FROM security_events WHERE user_id=?",user.getId());users.deleteById(user.getId());stocks.deleteById(stock.getId());}
    }
}
