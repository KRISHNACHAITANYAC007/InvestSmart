package com.example.investsmart.investment;

import com.example.investsmart.entity.User;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.security.SecurityAccounts;
import com.example.investsmart.settlement.SettlementTestCleanup;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.*;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:sip-management-http;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
    "investsmart.paper.sips.api-enabled=true","investsmart.paper.sips.recovery-enabled=true"})
@ActiveProfiles("test") @AutoConfigureMockMvc(print=MockMvcPrint.NONE) @Import(SipManagementApiTests.Config.class)
class SipManagementApiTests {
    static final Instant NOW=Instant.parse("2026-12-08T05:00:00Z");
    static final String ROOT="/investments/sip-schedules";
    @TestConfiguration static class Config {
        @Bean AtomicReference<Instant> sipHttpNow(){return new AtomicReference<>(NOW);}
        @Bean @Primary Clock sipHttpClock(AtomicReference<Instant> now){return new Clock(){
            public ZoneId getZone(){return ZoneOffset.UTC;}
            public Clock withZone(ZoneId zone){return Clock.fixed(now.get(),zone);}
            public Instant instant(){return now.get();}
        };}
    }
    @Autowired MockMvc mvc;@Autowired UserRepository users;@Autowired SecurityAccounts security;@Autowired JdbcTemplate db;
    @Autowired AtomicReference<Instant> now;
    User owner,other;
    User user(){
        var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);
        u.setVirtualBalance(new BigDecimal("1000.00"));return users.saveAndFlush(u);
    }
    Cookie cookie(User u){return new Cookie(SecurityAccounts.COOKIE,security.issue(u,new MockHttpServletRequest(),new MockHttpServletResponse()));}
    @BeforeEach void setup(){now.set(NOW);owner=user();other=user();}
    @AfterEach void cleanup(){
        for(var u:List.of(owner,other)){
            db.update("DELETE FROM paper_sip_occurrences WHERE user_id=?",u.getId());
            db.update("DELETE FROM paper_sip_schedules WHERE user_id=?",u.getId());
            db.update("DELETE FROM trusted_device_locks WHERE session_id IN (SELECT id FROM auth_sessions WHERE user_id=?)",u.getId());
            db.update("DELETE FROM auth_sessions WHERE user_id=?",u.getId());
            db.update("DELETE FROM security_events WHERE user_id=?",u.getId());
            SettlementTestCleanup.account(db,u.getId());users.deleteById(u.getId());
        }
    }
    String create(UUID id,String due){return "{\"id\":\""+id+"\",\"scheme\":\"synthetic-1\",\"amount\":\"100.01\",\"firstDue\":\""+due+"\"}";}
    @Test void ownedManagementStrictBoundaryAndCashInvariant()throws Exception{
        var id=UUID.randomUUID();var a=cookie(owner);var b=cookie(other);var body=create(id,"2026-12-08");
        mvc.perform(get(ROOT)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(ROOT).cookie(a).contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(post(ROOT).cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk())
            .andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.amount").value("100.01")).andExpect(jsonPath("$.revision").value("0")).andExpect(jsonPath("$.owner").doesNotExist());
        mvc.perform(post(ROOT).cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk());
        mvc.perform(get(ROOT).cookie(b)).andExpect(status().isOk()).andExpect(jsonPath("$.schedules.length()").value(0));
        mvc.perform(get(ROOT+"/"+id).cookie(b)).andExpect(status().isNotFound());
        mvc.perform(post(ROOT+"/"+id+"/cancel").cookie(b).with(csrf().asHeader()).contentType("application/json").content("{\"revision\":\"0\"}")).andExpect(status().isNotFound());
        mvc.perform(post(ROOT).cookie(b).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isConflict());
        mvc.perform(get(ROOT+"?limit=51").cookie(a)).andExpect(status().isBadRequest());
        mvc.perform(get(ROOT+"?limit=1&limit=2").cookie(a)).andExpect(status().isBadRequest());
        mvc.perform(post(ROOT+"/"+id+"/revise").cookie(a).with(csrf().asHeader()).contentType("application/json").content("{\"revision\":\"0\",\"amount\":\"200.02\",\"nextDue\":\"2026-12-09\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.revision").value("1"));
        mvc.perform(post(ROOT+"/"+id+"/cancel").cookie(a).with(csrf().asHeader()).contentType("application/json").content("{\"revision\":\"0\"}")).andExpect(status().isConflict());
        mvc.perform(post(ROOT+"/"+id+"/cancel").cookie(a).with(csrf().asHeader()).contentType("application/json").content("{\"revision\":\"1\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false)).andExpect(jsonPath("$.revision").value("2"));
        mvc.perform(get(ROOT+"?limit=1").cookie(a)).andExpect(status().isOk()).andExpect(jsonPath("$.schedules[0].active").value(false));
        assertEquals(0,users.findById(owner.getId()).orElseThrow().getVirtualBalance().compareTo(new BigDecimal("1000.00")));
        assertEquals(0,users.findById(other.getId()).orElseThrow().getVirtualBalance().compareTo(new BigDecimal("1000.00")));
        assertEquals(0L,db.queryForObject("SELECT COUNT(*) FROM paper_fund_executions WHERE user_id IN (?,?)",Long.class,owner.getId(),other.getId()));
        assertEquals(0L,db.queryForObject("SELECT COUNT(*) FROM paper_sip_occurrences WHERE user_id IN (?,?)",Long.class,owner.getId(),other.getId()));
    }
    @Test void occurrenceHistoryIsOwnedBoundedAndRefusesCorruptIdentity()throws Exception{
        var id=UUID.randomUUID();var a=cookie(owner);var b=cookie(other);String due="2026-12-08",path=ROOT+"/"+id+"/occurrences";
        mvc.perform(post(ROOT).cookie(a).with(csrf().asHeader()).contentType("application/json").content(create(id,due))).andExpect(status().isOk());
        var at=java.sql.Timestamp.from(NOW);
        db.update("INSERT INTO paper_sip_occurrences(schedule_id,user_id,due_date,revision,scheme,amount,request_id,nav_date,next_due,review_version,status,created_at,updated_at) VALUES(?,?,?,?,?,?,?,?,?,?,'PENDING',?,?)",
            id.toString(),owner.getId(),LocalDate.parse(due),0,"synthetic-1",new BigDecimal("100.01"),"sip-"+id+"-"+due,LocalDate.parse(due),LocalDate.parse(due).plusDays(30),"synthetic-review",at,at);
        mvc.perform(get(path)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(get(path).cookie(b)).andExpect(status().isNotFound());
        mvc.perform(get(path).cookie(a).param("limit","26")).andExpect(status().isBadRequest());
        mvc.perform(get(path).cookie(a).param("before","2026-02-30")).andExpect(status().isBadRequest());
        mvc.perform(get(path).cookie(a).param("limit","1","2")).andExpect(status().isBadRequest());
        mvc.perform(get(path).cookie(a)).andExpect(status().isOk()).andExpect(jsonPath("$.occurrences[0].requestId").value("sip-"+id+"-"+due))
            .andExpect(jsonPath("$.occurrences[0].amount").value("100.01")).andExpect(jsonPath("$.occurrences[0].status").value("PENDING"))
            .andExpect(jsonPath("$.occurrences[0].owner").doesNotExist());
        mvc.perform(get(path+"/"+due).cookie(a)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"));
        mvc.perform(get(path).cookie(a).param("before",due)).andExpect(status().isOk()).andExpect(jsonPath("$.occurrences.length()").value(0));
        db.update("UPDATE paper_sip_occurrences SET request_id='corrupted-identity' WHERE schedule_id=?",id.toString());
        try{mvc.perform(get(path).cookie(a)).andExpect(status().isServiceUnavailable());}
        finally{db.update("UPDATE paper_sip_occurrences SET request_id=? WHERE schedule_id=?","sip-"+id+"-"+due,id.toString());}
        mvc.perform(post(ROOT+"/"+id+"/cancel").cookie(a).with(csrf().asHeader()).contentType("application/json").content("{\"revision\":\"0\"}")).andExpect(status().isOk());
        mvc.perform(get(path+"/"+due).cookie(a)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals(0L,db.queryForObject("SELECT COUNT(*) FROM paper_fund_executions WHERE user_id=?",Long.class,owner.getId()));
    }
    @Test void lockedCookieCannotReadOrChangeScheduleOrOccurrenceHistory()throws Exception{
        var id=UUID.randomUUID();var a=cookie(owner);var foreign=cookie(other);String due="2026-12-08",path=ROOT+"/"+id;
        mvc.perform(post(ROOT).cookie(a).with(csrf().asHeader()).contentType("application/json").content(create(id,due))).andExpect(status().isOk());
        long uid=owner.getId();String sid=db.queryForObject("SELECT id FROM auth_sessions WHERE user_id=?",String.class,uid);
        db.update("INSERT INTO trusted_device_locks(session_id,locked_at) VALUES(?,?)",sid,java.sql.Timestamp.from(NOW));
        for(String endpoint:List.of(ROOT,path,path+"/occurrences",path+"/occurrences/"+due))
            mvc.perform(get(endpoint).cookie(a)).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(ROOT).cookie(a).with(csrf().asHeader()).contentType("application/json").content(create(UUID.randomUUID(),due))).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(path+"/revise").cookie(a).with(csrf().asHeader()).contentType("application/json").content("{\"revision\":\"0\",\"amount\":\"200.02\",\"nextDue\":\"2026-12-09\"}")).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(path+"/cancel").cookie(a).with(csrf().asHeader()).contentType("application/json").content("{\"revision\":\"0\"}")).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        assertEquals(1L,db.queryForObject("SELECT COUNT(*) FROM paper_sip_schedules WHERE user_id=?",Long.class,uid));
        assertEquals(0L,db.queryForObject("SELECT COUNT(*) FROM paper_sip_occurrences WHERE user_id=?",Long.class,uid));
        assertEquals(0L,db.queryForObject("SELECT COUNT(*) FROM paper_fund_executions WHERE user_id=?",Long.class,uid));
        assertEquals(0,users.findById(uid).orElseThrow().getVirtualBalance().compareTo(new BigDecimal("1000.00")));
        var fresh=cookie(owner);
        mvc.perform(get(path).cookie(fresh)).andExpect(status().isOk()).andExpect(jsonPath("$.revision").value("0")).andExpect(jsonPath("$.amount").value("100.01")).andExpect(jsonPath("$.active").value(true));
        mvc.perform(post(path+"/cancel").cookie(fresh).with(csrf().asHeader()).contentType("application/json").content("{\"revision\":\"0\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mvc.perform(get(path).cookie(foreign)).andExpect(status().isNotFound());
    }
    @Test void exactCreationReplayAfterDueDateDoesNotCreateNewOverdueSchedule()throws Exception{
        var id=UUID.randomUUID();var a=cookie(owner);var body=create(id,"2026-12-08");
        mvc.perform(post(ROOT).cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk());
        now.set(NOW.plusSeconds(86400));a=cookie(owner);
        mvc.perform(post(ROOT).cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id.toString()));
        mvc.perform(post(ROOT).cookie(a).with(csrf().asHeader()).contentType("application/json").content(create(UUID.randomUUID(),"2026-12-08"))).andExpect(status().isBadRequest());
        assertEquals(1L,db.queryForObject("SELECT COUNT(*) FROM paper_sip_schedules WHERE user_id=?",Long.class,owner.getId()));
    }
}
