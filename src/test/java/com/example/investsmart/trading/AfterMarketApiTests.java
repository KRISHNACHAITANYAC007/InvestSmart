package com.example.investsmart.trading;

import com.example.investsmart.entity.User;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.security.SecurityAccounts;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="investsmart.paper.amo.api-enabled=true") @ActiveProfiles("test") @AutoConfigureMockMvc(print=MockMvcPrint.NONE)
class AfterMarketApiTests {
    static final String ROUTE="/orders/after-market",ID="00000000-0000-0000-0000-000000000001";
    static final String BODY="{\"requestId\":\"00000000-0000-0000-0000-000000000002\",\"stockId\":1,\"instrumentKey\":\"NSE_EQ|INE000000001\",\"quantity\":1,\"limitPrice\":100.05}";
    @Autowired MockMvc mvc;@Autowired UserRepository users;@Autowired SecurityAccounts security;@Autowired JdbcTemplate db;
    @MockitoBean AfterMarketOrders orders;
    User owner;Cookie session;
    @BeforeEach void setup(){owner=new User();owner.setEmail(UUID.randomUUID()+"@example.invalid");owner.setRole("USER");owner.setEmailVerified(true);owner.setVirtualBalance(new BigDecimal("10000"));owner=users.saveAndFlush(owner);session=new Cookie(SecurityAccounts.COOKIE,security.issue(owner,new MockHttpServletRequest(),new MockHttpServletResponse()));reset(orders);}
    @AfterEach void cleanup(){db.update("DELETE FROM trusted_device_locks WHERE session_id IN (SELECT id FROM auth_sessions WHERE user_id=?)",owner.getId());db.update("DELETE FROM auth_sessions WHERE user_id=?",owner.getId());db.update("DELETE FROM security_events WHERE user_id=?",owner.getId());users.deleteById(owner.getId());}
    @Test void anonymousAndCsrfDenialsNeverReachService()throws Exception{
        mvc.perform(get(ROUTE)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(ROUTE).cookie(session).contentType("application/json").content(BODY)).andExpect(status().isForbidden()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(delete(ROUTE+"/"+ID).cookie(session)).andExpect(status().isForbidden());verifyNoInteractions(orders);
    }
    @Test void routesUseSessionIdentityAndExplicitDtos()throws Exception{
        var view=new AfterMarketOrders.View(ID,"request-id","QUEUED",new BigDecimal("100.08"));
        when(orders.submit(eq(owner.getEmail()),any())).thenReturn(view);when(orders.cancel(owner.getEmail(),ID)).thenReturn(view);
        when(orders.list(owner.getEmail(),25,0)).thenReturn(List.of(new AfterMarketOrders.Detail(ID,"request-id",1,"NSE_EQ|INE000000001",1,new BigDecimal("100.05"),view.reservedCash(),"QUEUED",null,null,null)));
        mvc.perform(post(ROUTE).cookie(session).with(csrf().asHeader()).contentType("application/json").content(BODY)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(ID)).andExpect(header().string("Cache-Control","no-store"));
        verify(orders).submit(eq(owner.getEmail()),argThat(v->v.limitPrice().equals(new BigDecimal("100.05"))&&v.quantity()==1&&v.stockId()==1));
        mvc.perform(get(ROUTE).cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$[0].instrumentKey").value("NSE_EQ|INE000000001")).andExpect(jsonPath("$[0].userId").doesNotExist());
        mvc.perform(get(ROUTE+"/"+ID).cookie(session)).andExpect(status().isOk());verify(orders).inspect(owner.getEmail(),ID);
        mvc.perform(delete(ROUTE+"/"+ID).cookie(session).with(csrf().asHeader())).andExpect(status().isOk());verify(orders).cancel(owner.getEmail(),ID);
    }
    @Test void strictBoundsSelectorsAndJsonTypesRejectBeforeService()throws Exception{
        for(String query:new String[]{"userId=1","limit=101","limit=0","offset=10001","offset=-1","limit=1&limit=2"})mvc.perform(get(ROUTE+"?"+query).cookie(session)).andExpect(status().isBadRequest());
        for(String body:List.of(BODY.replace("100.05","\"100.05\""),BODY.replace("\"quantity\":1","\"quantity\":1.5"),BODY.replace("}",",\"userId\":1}"),BODY.replace("}",",\"quantity\":2}"),"{}","null",BODY+" {}"))mvc.perform(post(ROUTE).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isBadRequest());
        mvc.perform(delete(ROUTE+"/"+ID).cookie(session).with(csrf().asHeader()).param("userId","1")).andExpect(status().isBadRequest());verifyNoInteractions(orders);
    }
    @Test void ownershipFailuresPropagateWithoutLeakingDetails()throws Exception{
        when(orders.inspect(owner.getEmail(),ID)).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"Order not found."));
        mvc.perform(get(ROUTE+"/"+ID).cookie(session)).andExpect(status().isNotFound()).andExpect(header().string("Pragma","no-cache"));
    }
    @Test void limiterAndSuspendedSessionBlockBeforeService()throws Exception{
        for(int i=0;i<30;i++)mvc.perform(delete(ROUTE+"/"+ID).cookie(session).with(csrf().asHeader())).andExpect(status().isOk());clearInvocations(orders);
        mvc.perform(delete(ROUTE+"/"+ID).cookie(session).with(csrf().asHeader())).andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));verifyNoInteractions(orders);
        owner.setAccountStatus("SUSPENDED");users.saveAndFlush(owner);mvc.perform(get(ROUTE).cookie(session)).andExpect(status().isUnauthorized());verifyNoInteractions(orders);
    }
    @Test void fillReceiptProjectionUsesExactDecimalStrings()throws Exception{
        when(orders.inspect(owner.getEmail(),ID)).thenReturn(new AfterMarketOrders.Detail(ID,"request-id",1,"NSE_EQ|INE000000001",1,new BigDecimal("100.05"),new BigDecimal("0.00"),"FILLED",new BigDecimal("90.00"),new BigDecimal("0.05"),null));
        mvc.perform(get(ROUTE+"/"+ID).cookie(session)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.fillPrice").value("90.00")).andExpect(jsonPath("$.fillFee").value("0.05")).andExpect(jsonPath("$.userId").doesNotExist());
    }
}
