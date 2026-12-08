package com.example.investsmart.trading;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import com.example.investsmart.security.SecurityAccounts;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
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

@SpringBootTest(properties={"investsmart.paper.alerts.runtime-enabled=true","investsmart.paper.alerts.api-enabled=true","spring.datasource.url=jdbc:h2:mem:price-alert-api;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"})
@ActiveProfiles("test") @AutoConfigureMockMvc(print=MockMvcPrint.NONE)
class PriceAlertApiTests {
    static final String ROUTE="/alerts/price";
    @Autowired MockMvc mvc;@Autowired UserRepository users;@Autowired StockRepository stocks;@Autowired SecurityAccounts security;@Autowired JdbcTemplate db;@Autowired PriceAlerts alerts;@Autowired Clock clock;
    User owner,other;Stock stock;Cookie session,foreign;
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(new BigDecimal("1000"));return users.saveAndFlush(u);}
    Cookie cookie(User u){return new Cookie(SecurityAccounts.COOKIE,security.issue(u,new MockHttpServletRequest(),new MockHttpServletResponse()));}
    @BeforeEach void setup(){
        owner=user();other=user();session=cookie(owner);foreign=cookie(other);
        stock=new Stock();stock.setSymbol("ALERTAPI");stock.setExchange("NSE");stock.setInstrumentKey("NSE_EQ|INE000000001");stock.setIsin("INE000000001");stock=stocks.saveAndFlush(stock);
    }
    @AfterEach void cleanup(){
        for(var u:List.of(owner,other)){
            long uid=u.getId();db.update("DELETE FROM paper_price_alert_history WHERE user_id=?",uid);db.update("DELETE FROM paper_price_alerts WHERE user_id=?",uid);
            db.update("DELETE FROM trusted_device_locks WHERE session_id IN (SELECT id FROM auth_sessions WHERE user_id=?)",uid);db.update("DELETE FROM auth_sessions WHERE user_id=?",uid);db.update("DELETE FROM security_events WHERE user_id=?",uid);users.deleteById(uid);
        }stocks.deleteById(stock.getId());
    }
    String body(String request,Instant expiry){return "{\"requestId\":\""+request+"\",\"stockId\":"+stock.getId()+",\"condition\":\"AT_OR_ABOVE\",\"threshold\":100.05,\"expiresAt\":\""+expiry+"\"}";}
    @Test void ownedLifecycleHistoryExactDecimalsAndNoFinancialMutation()throws Exception{
        String key=UUID.randomUUID().toString();Instant expiry=clock.instant().plusSeconds(600).truncatedTo(ChronoUnit.SECONDS);String body=body(key,expiry);
        mvc.perform(get(ROUTE)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(ROUTE).cookie(session).contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(post(ROUTE).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.threshold").value("100.05")).andExpect(jsonPath("$.state").value("ACTIVE")).andExpect(jsonPath("$.ownerId").doesNotExist());
        var v=alerts.list(owner.getEmail(),25,0).getFirst();UUID id=v.snapshot().definition().id();
        mvc.perform(post(ROUTE).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id.toString()));
        mvc.perform(get(ROUTE+"/"+id).cookie(foreign)).andExpect(status().isNotFound());
        mvc.perform(delete(ROUTE+"/"+id).cookie(foreign).with(csrf().asHeader())).andExpect(status().isNotFound());
        mvc.perform(get(ROUTE).cookie(foreign)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        var triggered=alerts.evaluate(owner.getId(),id,new PriceAlertPolicy.Observation(stock.getInstrumentKey(),new BigDecimal("101.00"),clock.instant()));
        assertEquals(PriceAlertTransition.State.TRIGGERED,triggered.snapshot().state());
        mvc.perform(get(ROUTE+"/notifications").cookie(session)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$[0].alertId").value(id.toString())).andExpect(jsonPath("$[0].price").value("101.00")).andExpect(jsonPath("$[0].userId").doesNotExist());
        mvc.perform(get(ROUTE+"/notifications").cookie(foreign)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(delete(ROUTE+"/"+id).cookie(session).with(csrf().asHeader())).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("TRIGGERED"));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,owner.getId()));
    }
    @Test void contradictoryTriggerReceiptsCannotBeDisplayedOrRecovered()throws Exception{
        String key=UUID.randomUUID().toString();
        Instant expiry=clock.instant().plusSeconds(600).truncatedTo(ChronoUnit.SECONDS);
        var initial=alerts.create(owner.getEmail(),key,stock.getId(),PriceAlertPolicy.Condition.AT_OR_ABOVE,new BigDecimal("100.05"),expiry);
        var id=initial.snapshot().definition().id();
        alerts.evaluate(owner.getId(),id,new PriceAlertPolicy.Observation(stock.getInstrumentKey(),new BigDecimal("101.00"),clock.instant()));
        assertEquals(PriceAlertTransition.State.TRIGGERED,alerts.inspect(owner.getEmail(),id).snapshot().state());
        db.update("UPDATE paper_price_alert_history SET quote_price=? WHERE alert_id=?",new BigDecimal("99.00"),id.toString());
        for(String path:List.of(ROUTE,ROUTE+"/"+id,ROUTE+"/requests/"+key,ROUTE+"/notifications"))
            mvc.perform(get(path).cookie(session)).andExpect(status().isServiceUnavailable());
        mvc.perform(get(ROUTE+"/notifications").cookie(foreign)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(post(ROUTE).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body(key,expiry))).andExpect(status().isServiceUnavailable());
        mvc.perform(delete(ROUTE+"/"+id).cookie(session).with(csrf().asHeader())).andExpect(status().isServiceUnavailable());
        db.update("UPDATE paper_price_alert_history SET quote_price=? WHERE alert_id=?",new BigDecimal("101.00"),id.toString());
        mvc.perform(get(ROUTE+"/notifications").cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        db.update("DELETE FROM paper_price_alert_history WHERE alert_id=?",id.toString());
        mvc.perform(get(ROUTE+"/requests/"+key).cookie(session)).andExpect(status().isServiceUnavailable());
        mvc.perform(get(ROUTE+"/notifications").cookie(session)).andExpect(status().isServiceUnavailable());
    }
    @Test void exactRequestLookupIsOwnedAndSurvivesTerminalState()throws Exception{
        String key=UUID.randomUUID().toString();String body=body(key,clock.instant().plusSeconds(600).truncatedTo(ChronoUnit.SECONDS));
        String path=ROUTE+"/requests/"+key;
        mvc.perform(get(path)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(get(path).cookie(session)).andExpect(status().isNotFound());
        mvc.perform(post(ROUTE).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk());
        var id=alerts.inspectRequest(owner.getEmail(),key).snapshot().definition().id();
        mvc.perform(get(path).cookie(session)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.id").value(id.toString())).andExpect(jsonPath("$.requestId").value(key));
        mvc.perform(get(path).cookie(foreign)).andExpect(status().isNotFound());
        mvc.perform(get(path).cookie(session).param("owner","1")).andExpect(status().isBadRequest());
        mvc.perform(get(ROUTE+"/requests/bad").cookie(session)).andExpect(status().isBadRequest());
        mvc.perform(delete(ROUTE+"/"+id).cookie(session).with(csrf().asHeader())).andExpect(status().isOk());
        mvc.perform(get(path).cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("CANCELLED"));
        assertEquals(1,alerts.list(owner.getEmail(),25,0).size());
        assertTrue(alerts.list(other.getEmail(),25,0).isEmpty());
    }
    @Test void lockedCookieCannotReadOrMutateSavedAlerts()throws Exception{
        String key=UUID.randomUUID().toString();
        Instant expiry=clock.instant().plusSeconds(600).truncatedTo(ChronoUnit.SECONDS);
        var v=alerts.create(owner.getEmail(),key,stock.getId(),PriceAlertPolicy.Condition.AT_OR_ABOVE,new BigDecimal("100.05"),expiry);
        var id=v.snapshot().definition().id();
        long uid=owner.getId();
        String sid=db.queryForObject("SELECT id FROM auth_sessions WHERE user_id=?",String.class,uid);
        db.update("INSERT INTO trusted_device_locks(session_id,locked_at) VALUES(?,?)",sid,java.sql.Timestamp.from(clock.instant()));
        for(String path:List.of(ROUTE,ROUTE+"/notifications",ROUTE+"/"+id,ROUTE+"/requests/"+key))
            mvc.perform(get(path).cookie(session)).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(ROUTE).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body(UUID.randomUUID().toString(),expiry))).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(delete(ROUTE+"/"+id).cookie(session).with(csrf().asHeader())).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        assertEquals(v.snapshot(),alerts.inspect(owner.getEmail(),id).snapshot());
        assertEquals(1,alerts.list(owner.getEmail(),25,0).size());
        assertTrue(alerts.notifications(owner.getEmail(),25,0).isEmpty());
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,uid));
        var fresh=cookie(owner);
        mvc.perform(delete(ROUTE+"/"+id).cookie(fresh).with(csrf().asHeader())).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("CANCELLED"));
        mvc.perform(get(ROUTE+"/requests/"+key).cookie(fresh)).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("CANCELLED"));
        mvc.perform(get(ROUTE+"/requests/"+key).cookie(foreign)).andExpect(status().isNotFound());
    }
    @Test void disallowClientQuoteOwnerAndDuplicateFields()throws Exception{
        String body=body(UUID.randomUUID().toString(),clock.instant().plusSeconds(600).truncatedTo(ChronoUnit.SECONDS));
        for(String invalid:List.of(body.replace("}",",\"price\":101}"),body.replace("}",",\"ownerId\":1}"),body.replace("}",",\"threshold\":101}"),body+" {}",body.replace("100.05","\"100.05\"")))
            mvc.perform(post(ROUTE).cookie(session).with(csrf().asHeader()).contentType("application/json").content(invalid)).andExpect(status().isBadRequest());
        for(String query:List.of("ownerId=1","limit=0","limit=101","limit=1&limit=2"))mvc.perform(get(ROUTE+"?"+query).cookie(session)).andExpect(status().isBadRequest());
        assertTrue(alerts.list(owner.getEmail(),25,0).isEmpty());
    }
}
