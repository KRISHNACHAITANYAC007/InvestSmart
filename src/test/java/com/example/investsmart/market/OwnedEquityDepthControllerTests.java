package com.example.investsmart.market;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.WatchlistRepository;
import com.example.investsmart.security.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OwnedEquityDepthControllerTests {
    static final String KEY="NSE_EQ|INE000000001";
    static final Instant NOW=Instant.parse("2026-12-08T06:00:00Z");
    static EquityDepthPolicy.Observation book(String key,Instant observed){
        return new EquityDepthPolicy.Observation(key,observed,List.of(new EquityDepthPolicy.Level(new BigDecimal("100.10"),Long.MAX_VALUE)),
            List.of(new EquityDepthPolicy.Level(new BigDecimal("100.20"),2)));
    }
    @Test void exactEvidenceAndStaleOrUnauthorizedDataNeverDisclosesLevels(){
        var valid=OwnedEquityDepthController.evaluate(KEY,new OwnedEquityDepthController.Evidence(true,true,book(KEY,NOW)),NOW);
        assertEquals("AVAILABLE",valid.status());assertEquals("100.10",valid.bids().getFirst().price());
        assertEquals(Long.toString(Long.MAX_VALUE),valid.bids().getFirst().quantity());
        for(var e:List.of(new OwnedEquityDepthController.Evidence(false,true,book(KEY,NOW)),
            new OwnedEquityDepthController.Evidence(true,false,book(KEY,NOW)),
            new OwnedEquityDepthController.Evidence(true,true,book("BSE_EQ|INE000000001",NOW)),
            new OwnedEquityDepthController.Evidence(true,true,book(KEY,NOW.plusSeconds(1))),
            new OwnedEquityDepthController.Evidence(true,true,book(KEY,NOW.minusSeconds(61))))){
            var v=OwnedEquityDepthController.evaluate(KEY,e,NOW);
            assertNotEquals("AVAILABLE",v.status());assertTrue(v.bids().isEmpty());assertTrue(v.asks().isEmpty());assertNull(v.observedAt());
        }
        assertEquals("STALE",OwnedEquityDepthController.evaluate(KEY,new OwnedEquityDepthController.Evidence(true,true,book(KEY,NOW.minusSeconds(61))),NOW).status());
        var boundary=OwnedEquityDepthController.evaluate(KEY,new OwnedEquityDepthController.Evidence(true,true,book(KEY,NOW.minusSeconds(60))),NOW);
        assertEquals("STALE",boundary.status());assertTrue(boundary.bids().isEmpty());assertTrue(boundary.asks().isEmpty());
        assertEquals("UNSUPPORTED",OwnedEquityDepthController.evaluate("NSE_INDEX|NIFTY",null,NOW).status());
    }
    @Test @SuppressWarnings("unchecked") void defaultOffSourceAndForeignWatchlistFailWithoutAdapterInvocation(){
        var watchlists=mock(WatchlistRepository.class);var accounts=mock(SecurityAccounts.class);var events=mock(SecurityEvents.class);
        ObjectProvider<OwnedEquityDepthController.Source> source=mock(ObjectProvider.class);
        var u=mock(User.class);when(u.getId()).thenReturn(7L);when(u.getEmail()).thenReturn("owner@example.invalid");
        when(accounts.user("owner")).thenReturn(u);
        var stock=new Stock();stock.setId(9L);stock.setInstrumentKey(KEY);
        var saved=new Watchlist();saved.setStock(stock);
        when(watchlists.findByUserIdAndStockId(7L,9L)).thenReturn(Optional.of(saved));
        var controller=new OwnedEquityDepthController(watchlists,accounts,events,source,false);
        var request=new MockHttpServletRequest();
        assertEquals(401,assertThrows(ResponseStatusException.class,()->controller.read(null,request,9)).getStatusCode().value());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->controller.read(()->"owner",request,10)).getStatusCode().value());
        assertEquals("UNAVAILABLE",controller.read(()->"owner",request,9).status());
        request.addParameter("owner","8");
        assertEquals(400,assertThrows(ResponseStatusException.class,()->controller.read(()->"owner",request,9)).getStatusCode().value());
        verifyNoInteractions(source);
    }
}
