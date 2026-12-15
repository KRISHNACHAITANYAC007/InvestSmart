package com.example.investsmart.trading;
import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import com.example.investsmart.service.*;
import com.example.investsmart.market.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:paper-ticket-tests;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE","investsmart.basket.preview-enabled=true"}) @ActiveProfiles("test") @org.springframework.context.annotation.Import(PaperTradingTests.TimeConfig.class)
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc(print=org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
class PaperTradingTests {
    @Autowired com.example.investsmart.settlement.TicketFeeService feeEvidence;
    @Autowired com.example.investsmart.settlement.EquityLegacyService legacyEvidence;
    @Autowired com.example.investsmart.settlement.OptionLegacyService optionLegacyEvidence;
    @Test void feeEvidenceMatchesActualPartialAndCompletedIcebergWithoutDoubleCounting() {
        var ticket = new PaperTrading.Ticket(stock.getId(),null,null,9,"BUY","CASH","ICEBERG","LIMIT","DAY",
                new BigDecimal("100"),null,2,null,null,null,UUID.randomUUID().toString());
        String id = submit(ticket);
        paper.process(id);
        var partial = feeEvidence.read(user.getEmail(),id);
        assertEquals(com.example.investsmart.dto.TicketFeeEvidence.Verification.MATCHED,partial.verification());
        assertEquals(new BigDecimal("0.15"),partial.reconciledFee());
        paper.process(id); paper.process(id);
        var balance = users.findById(user.getId()).orElseThrow().getVirtualBalance();
        var complete = feeEvidence.read(user.getEmail(),id);
        assertEquals(com.example.investsmart.dto.TicketFeeEvidence.Verification.MATCHED,complete.verification());
        assertEquals(new BigDecimal("0.27"),complete.detailFee());
        assertEquals(new BigDecimal("0.27"),complete.recordedFee());
        assertEquals(new BigDecimal("0.27"),complete.reconciledFee());
        String fillId=db.queryForObject("SELECT id FROM paper_fills WHERE ticket_id=? AND leg_number=0",String.class,id);
        assertEquals(com.example.investsmart.dto.EquityLegacyEvidence.Verification.MATCHED_DUPLICATE,
                legacyEvidence.read(user.getEmail(),fillId).verification());
        assertEquals(complete,feeEvidence.read(user.getEmail(),id));
        assertEquals(balance,users.findById(user.getId()).orElseThrow().getVirtualBalance());
    }
    @Test void providerFailureIsReportedAsRetryable503WithoutLeakingDiagnosticsOrWritingOrders()throws Exception{
        when(market.getQuote(any(MarketInstrument.class))).thenThrow(new RuntimeException("private-provider-token-or-response"));
        var cookie=new jakarta.servlet.http.Cookie(com.example.investsmart.security.SecurityAccounts.COOKIE,accounts.issue(user,new org.springframework.mock.web.MockHttpServletRequest(),new org.springframework.mock.web.MockHttpServletResponse()));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/orders/paper/preview").cookie(cookie).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(json.writeValueAsString(ticket("CASH","MARKET",1,null,null,null))))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isServiceUnavailable())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Fresh executable market data")))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("private-provider"))));
        cash("10000");assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_tickets WHERE user_id=?",Integer.class,user.getId()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));
    }
    static class MutableClock extends Clock {Instant at=Instant.parse("2026-11-11T04:30:00Z");public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId z){return Clock.fixed(at,z);}public Instant instant(){return at;}}
    @org.springframework.boot.test.context.TestConfiguration static class TimeConfig {@org.springframework.context.annotation.Bean @org.springframework.context.annotation.Primary MutableClock paperClock(){return new MutableClock();}}
    @Autowired BasketPreviewService basketPreview;
    @Autowired com.example.investsmart.settlement.SettlementLots collateralLots;
    @Autowired org.springframework.transaction.PlatformTransactionManager collateralTx;
    @Test void deliveredCollateralSurvivesAutomaticOcoExitAndBlocksPaperSell(){
        submit(ticket("CASH","MARKET",10,null,null,null));
        db.update("UPDATE settlement_lots SET settled=TRUE WHERE user_id=? AND stock_id=?",user.getId(),stock.getId());
        new org.springframework.transaction.support.TransactionTemplate(collateralTx).executeWithoutResult(t->
            collateralLots.reserveDeliveredCollateral(user.getId(),stock.getId(),"collateral-paper-001",10));
        var sell=new PaperTrading.Ticket(stock.getId(),null,null,1,"SELL","CASH","REGULAR","LIMIT","DAY",new BigDecimal("100"),null,1,null,null,null,UUID.randomUUID().toString());
        assertThrows(RuntimeException.class,()->submit(sell));
        String parent=submit(ticket("CASH","MARKET",3,null,new BigDecimal("10"),new BigDecimal("10")));
        String stop=db.queryForObject("SELECT id FROM paper_tickets WHERE parent_id=? AND order_kind='STOP_LIMIT'",String.class,parent);
        quote("90");paper.process(stop);
        assertEquals("FILLED",order(stop).get("status"));
        assertEquals(10,holdings.findByUserIdAndStockId(user.getId(),stock.getId()).orElseThrow().getQuantity());
        assertEquals(10L,db.queryForObject("SELECT SUM(remaining_units) FROM settlement_lots WHERE user_id=? AND stock_id=? AND settled=TRUE",Long.class,user.getId(),stock.getId()));
    }
    @Autowired PaperTrading paper;@Autowired UserRepository users;@Autowired StockRepository stocks;@Autowired HoldingRepository holdings;@Autowired JdbcTemplate db;@Autowired MutableClock clock;@Autowired WalletService wallet;@Autowired OrderService legacy;@Autowired PortfolioService portfolio;
    @MockitoBean MarketDataService market;@MockitoBean NseMarketSessionService sessions;
    @MockitoBean com.example.investsmart.options.OptionMarket optionMarket;
    @Autowired org.springframework.test.web.servlet.MockMvc mvc;@Autowired com.example.investsmart.security.SecurityAccounts accounts;@Autowired tools.jackson.databind.ObjectMapper json;
    User user;Stock stock;
    @BeforeEach void setup(){clock.at=Instant.parse("2026-11-11T04:30:00Z");user=new User();user.setName("Paper ticket fixture");user.setEmail(UUID.randomUUID()+"@example.invalid");user.setRole("USER");user.setEmailVerified(true);user.setVirtualBalance(new BigDecimal("10000"));user=users.saveAndFlush(user);stock=new Stock();stock.setSymbol(UUID.randomUUID().toString());stock.setInstrumentKey("NSE_EQ|"+UUID.randomUUID());stock.setExchange("NSE");stock.setCurrentPrice(new BigDecimal("100"));stock=stocks.saveAndFlush(stock);quote("100");}
    @AfterEach void cleanup(){com.example.investsmart.settlement.SettlementTestCleanup.account(db,user.getId());for(String table:List.of("paper_fills","paper_finance_events","paper_tickets","paper_financing","option_orders","option_positions","auth_sessions","orders","holdings"))db.update("DELETE FROM "+table+" WHERE user_id=?",user.getId());users.deleteById(user.getId());stocks.deleteById(stock.getId());}
    void quote(String price){when(market.getQuote(any(MarketInstrument.class))).thenAnswer(call->new MarketQuote(stock.getSymbol(),new BigDecimal(price),null,clock.instant().atZone(com.example.investsmart.options.OptionMarket.INDIA).toLocalDateTime()).withInstrument(new MarketInstrument(stock.getInstrumentKey(),stock.getSymbol(),"Fixture","NSE")));}
    PaperTrading.Ticket ticket(String product,String kind,int quantity,String price,BigDecimal stop,BigDecimal target){return new PaperTrading.Ticket(stock.getId(),null,null,quantity,"BUY",product,"REGULAR",kind,"DAY",price==null?null:new BigDecimal(price),kind.startsWith("STOP")?new BigDecimal(price):null,1,stop,target,null,UUID.randomUUID().toString());}
    String submit(PaperTrading.Ticket t){return (String)paper.submit(user.getEmail(),t).get("id");}
    BigDecimal cash(){return users.findById(user.getId()).orElseThrow().getVirtualBalance();}
    void cash(String expected){assertEquals(0,cash().compareTo(new BigDecimal(expected)));}
    Map<String,Object> order(String id){return db.queryForMap("SELECT * FROM paper_tickets WHERE id=?",id);}
    @Test void previewAndDuplicateMarketExecutionReserveAndChargeOnce(){var t=ticket("CASH","MARKET",10,null,null,null);var preview=paper.preview(user.getEmail(),t);assertEquals(new BigDecimal("1050.32"),preview.get("requiredCash"));assertNotNull(preview.get("expiresAt"));cash("10000");String id=submit(t);assertEquals("FILLED",order(id).get("status"));paper.submit(user.getEmail(),t);cash("8999.70");assertEquals(10,holdings.findByUserIdAndStockId(user.getId(),stock.getId()).orElseThrow().getQuantity());assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_fills WHERE user_id=?",Integer.class,user.getId()));assertEquals(0,portfolio.getPortfolio(user.getId()).getTotalValue().compareTo(new BigDecimal("9999.70")));}
    @Test void icebergSequentialLegsCanBeCancelledWithoutRefundingFilledValue(){var t=new PaperTrading.Ticket(stock.getId(),null,null,9,"BUY","CASH","ICEBERG","MARKET","DAY",null,null,2,null,null,null,UUID.randomUUID().toString());String id=submit(t);assertEquals("PART_FILLED",order(id).get("status"));assertEquals(5,((Number)order(id).get("filled_units")).intValue());paper.cancel(user.getEmail(),id);paper.cancel(user.getEmail(),id);cash("9499.85");assertEquals(5,holdings.findByUserIdAndStockId(user.getId(),stock.getId()).orElseThrow().getQuantity());}
    @Test void icebergCompletesAllLegsOnceAndChargesEachFilledChild(){var t=new PaperTrading.Ticket(stock.getId(),null,null,9,"BUY","CASH","ICEBERG","LIMIT","DAY",new BigDecimal("100"),null,2,null,null,null,UUID.randomUUID().toString());String id=submit(t);paper.process(id);paper.process(id);paper.process(id);assertEquals("FILLED",order(id).get("status"));assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM paper_fills WHERE ticket_id=?",Integer.class,id));cash("9099.73");}
    @Test void changedPaperRequestCannotReplayCompletedCashTrade(){
        var original=ticket("CASH","MARKET",10,null,null,null);String id=submit(original);
        var changed=new PaperTrading.Ticket(stock.getId(),null,null,11,"BUY","CASH","REGULAR","MARKET","DAY",null,null,1,null,null,null,original.requestId());
        var mis=new PaperTrading.Ticket(stock.getId(),null,null,10,"BUY","MIS","REGULAR","MARKET","DAY",null,null,1,null,null,null,original.requestId());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->paper.submit(user.getEmail(),changed)).getStatusCode().value());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->paper.submit(user.getEmail(),mis)).getStatusCode().value());
        assertEquals(id,paper.submit(user.getEmail(),original).get("id"));cash("8999.70");
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_fills WHERE user_id=?",Integer.class,user.getId()));
    }
    @Test void gttStopGapClaimsOcoButRetainsSharesUntilLimitCanFill(){String parent=submit(ticket("CASH","MARKET",10,null,new BigDecimal("10"),new BigDecimal("10")));String stop=db.queryForObject("SELECT id FROM paper_tickets WHERE parent_id=? AND order_kind='STOP_LIMIT'",String.class,parent);quote("80");paper.process(stop);assertEquals("TRIGGERED",order(stop).get("status"));assertEquals("DAY",order(stop).get("validity"));assertEquals(10,((Number)order(stop).get("reserved_units")).intValue());assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_tickets WHERE parent_id=? AND status='OCO_CANCELLED'",Integer.class,parent));var sell=new com.example.investsmart.dto.OrderRequest();sell.setStockId(stock.getId());sell.setQuantity(1);assertThrows(RuntimeException.class,()->legacy.sellStock(user.getEmail(),sell));quote("90");paper.process(stop);paper.process(stop);cash("8999.43");assertEquals(new BigDecimal("900.00"),db.queryForObject("SELECT SUM(remaining_credit) FROM settlement_obligations WHERE user_id=? AND credit_policy='RESTRICTED'",BigDecimal.class,user.getId()));}
    @Test void stopLimitActivatesWithoutFillingAboveLimitAndBuyStopMarketIsProtected(){var sl=ticket("CASH","STOP_LIMIT",10,"110",null,null);String id=submit(sl);quote("120");paper.process(id);assertEquals("TRIGGERED",order(id).get("status"));assertEquals(0,((Number)order(id).get("filled_units")).intValue());quote("109");paper.process(id);assertEquals("FILLED",order(id).get("status"));}
    @Test void iocCancelsUnfilledReservationAndExpiryRefundsOnlyOnce(){var t=new PaperTrading.Ticket(stock.getId(),null,null,10,"BUY","CASH","REGULAR","LIMIT","IOC",new BigDecimal("90"),null,1,null,null,null,UUID.randomUUID().toString());String id=submit(t);assertEquals("CANCELLED",order(id).get("status"));cash("10000");String day=submit(ticket("CASH","LIMIT",10,"90",null,null));clock.at=Instant.parse("2026-11-11T10:01:00Z");paper.process(day);paper.process(day);cash("10000");}
    @Test void mtfInterestCatchupAndRepaymentAreIdempotentAndPreserveNetEquity(){submit(ticket("MTF","MARKET",10,null,null,null));cash("9499.70");assertTrue(holdings.findByUserId(user.getId()).isEmpty());String id=paper.financed().getFirst();assertEquals(0,portfolio.getPortfolio(user.getId()).getTotalValue().compareTo(new BigDecimal("9999.70")));clock.at=clock.at.plus(Duration.ofDays(1));paper.accruePosition(id);paper.accruePosition(id);assertEquals(new BigDecimal("0.16"),db.queryForObject("SELECT interest FROM paper_financing WHERE id=?",BigDecimal.class,id));paper.requestClose(user.getEmail(),id);paper.manage(id);cash("9999.24");assertEquals(0,db.queryForObject("SELECT quantity FROM paper_financing WHERE id=?",Integer.class,id));}
    @Test void coverClosesAtCutoffAndGapLossCanLeaveNegativeCash(){user.setVirtualBalance(new BigDecimal("525.32"));users.saveAndFlush(user);submit(ticket("COVER","MARKET",10,null,new BigDecimal("10"),null));cash("25.02");var withdrawal=new com.example.investsmart.dto.WalletRequest();withdrawal.setAmount(new BigDecimal("25.02"));wallet.withdraw(user.getEmail(),withdrawal);String id=paper.financed().getFirst();quote("1");paper.manage(id);cash("-490");assertThrows(ResponseStatusException.class,()->submit(ticket("CASH","MARKET",1,null,null,null)));}
    @Test void invalidReplacementRollsBackCancellationAndFunds(){String id=submit(ticket("CASH","LIMIT",10,"90",null,null));BigDecimal before=cash();assertThrows(ResponseStatusException.class,()->paper.edit(user.getEmail(),id,ticket("CASH","LIMIT",0,"90",null,null)));assertEquals("PENDING",order(id).get("status"));assertEquals(before,cash());}
    @Test void competingReservationsCannotDoubleSpend()throws Exception{user.setVirtualBalance(new BigDecimal("1000"));users.saveAndFlush(user);var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);Callable<Boolean> submit=()->{start.await();try{paper.submit(user.getEmail(),ticket("CASH","LIMIT",8,"100",null,null));return true;}catch(ResponseStatusException rejected){return false;}};try{var a=pool.submit(submit);var b=pool.submit(submit);start.countDown();assertEquals(1,(a.get(15,TimeUnit.SECONDS)?1:0)+(b.get(15,TimeUnit.SECONDS)?1:0));}finally{pool.shutdownNow();}}
    @Test void buyStopMarketCannotSpendAboveItsReservedPriceCeiling(){String id=submit(ticket("CASH","STOP_MARKET",10,"110",null,null));BigDecimal heldCash=cash();quote("120");paper.process(id);assertEquals("TRIGGERED",order(id).get("status"));assertEquals(heldCash,cash());quote("115");paper.process(id);assertEquals("FILLED",order(id).get("status"));cash("8849.65");}
    @Test void absoluteExitPricesArePreservedAndMtfExitsRepayTheirOwnPosition(){var t=new PaperTrading.Ticket(stock.getId(),null,null,10,"BUY","MTF","REGULAR","MARKET","DAY",null,null,1,null,null,null,UUID.randomUUID().toString(),new BigDecimal("90"),new BigDecimal("110"));String parent=submit(t);String target=db.queryForObject("SELECT id FROM paper_tickets WHERE parent_id=? AND order_kind='LIMIT'",String.class,parent);assertEquals(new BigDecimal("110.00"),order(target).get("limit_price"));quote("110");paper.process(target);assertEquals("FILLED",order(target).get("status"));assertEquals(0,db.queryForObject("SELECT SUM(quantity) FROM paper_financing WHERE user_id=?",Integer.class,user.getId()));cash("10099.37");}
    @Test void coverEntryCannotFillAfterItsClosureCutoff(){String id=submit(ticket("COVER","LIMIT",10,"90",new BigDecimal("10"),null));clock.at=Instant.parse("2026-11-11T09:51:00Z");quote("89");paper.process(id);assertEquals("EXPIRED",order(id).get("status"));cash("10000");assertTrue(paper.financed().stream().noneMatch(x->positionOwner(x)));}
    boolean positionOwner(String id){return db.queryForObject("SELECT user_id FROM paper_financing WHERE id=?",Long.class,id).equals(user.getId());}
    @Test void ownershipAndStaleQuoteChecksCannotMutateAnotherAccount(){String id=submit(ticket("CASH","LIMIT",10,"90",null,null));var other=new User();other.setName("Other");other.setEmail(UUID.randomUUID()+"@example.invalid");other.setRole("USER");other.setVirtualBalance(BigDecimal.ZERO);other=users.saveAndFlush(other);try{String email=other.getEmail();assertEquals(404,assertThrows(ResponseStatusException.class,()->paper.cancel(email,id)).getStatusCode().value());}finally{users.deleteById(other.getId());}BigDecimal before=cash();when(market.getQuote(any(MarketInstrument.class))).thenReturn(new MarketQuote(stock.getSymbol(),new BigDecimal("89"),null,clock.instant().minusSeconds(120).atZone(com.example.investsmart.options.OptionMarket.INDIA).toLocalDateTime()).withInstrument(new MarketInstrument(stock.getInstrumentKey(),stock.getSymbol(),"Fixture","NSE")));assertThrows(com.example.investsmart.exception.MarketStatusUnavailableException.class,()->paper.process(id));assertEquals(before,cash());assertEquals("PENDING",order(id).get("status"));}
    @Test void newSchemaMigrationIsRerunnableAndPreservesLegacyBalances()throws Exception{try(var connection=java.sql.DriverManager.getConnection("jdbc:h2:mem:paper-upgrade-"+UUID.randomUUID()+";MODE=MySQL")){var st=connection.createStatement();st.execute("CREATE TABLE users(id BIGINT PRIMARY KEY,virtual_balance DECIMAL(19,2))");st.execute("INSERT INTO users VALUES(1,1234.56)");var migration=new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(new org.springframework.core.io.ClassPathResource("db/migrations/20261111_paper_ticket.sql"));migration.populate(connection);migration.populate(connection);var rs=st.executeQuery("SELECT virtual_balance FROM users WHERE id=1");assertTrue(rs.next());assertEquals(new BigDecimal("1234.56"),rs.getBigDecimal(1));}}
    @Test void optionIcebergUsesLotsAndFreshDepthAndSharesOcoReservations(){
        var expiry=LocalDate.of(2026,11,18);var contract=new com.example.investsmart.options.OptionMarket.Contract("NSE_FO|123","Fixture CE",expiry,new BigDecimal("24000"),"CE",50,100);
        var q=new com.example.investsmart.options.OptionMarket.Quote(contract,new BigDecimal("10"),new BigDecimal("9"),new BigDecimal("10"),500,500,null,null,clock.instant());when(optionMarket.chain(expiry)).thenReturn(List.of(q));
        var t=new PaperTrading.Ticket(null,contract.instrumentKey(),expiry,150,"BUY","CASH","ICEBERG","MARKET","DAY",null,null,2,new BigDecimal("10"),new BigDecimal("10"),null,UUID.randomUUID().toString());String id=submit(t);assertEquals(100,((Number)order(id).get("filled_units")).intValue());paper.process(id);paper.process(id);cash("8499.55");assertEquals(150,db.queryForObject("SELECT units FROM option_positions WHERE user_id=?",Integer.class,user.getId()));assertEquals(150,db.queryForObject("SELECT SUM(reserved_units) FROM paper_tickets WHERE parent_id=?",Integer.class,id));
        for(String fillId:db.queryForList("SELECT id FROM paper_fills WHERE ticket_id=?",String.class,id)){
            var overlap=optionLegacyEvidence.read(user.getEmail(),fillId);
            assertEquals(com.example.investsmart.dto.OptionLegacyEvidence.Verification.MATCHED_DUPLICATE,overlap.verification());
            assertEquals(db.queryForObject("SELECT legacy_order_id FROM paper_fills WHERE id=?",String.class,fillId),overlap.duplicateOptionOrderId());
        }
        var sell=new com.example.investsmart.options.OptionTrading.Ticket(contract.instrumentKey(),expiry,"SELL","MARKET",1,null,UUID.randomUUID().toString());assertThrows(ResponseStatusException.class,()->optionsForTest().submit(user.getEmail(),sell));
    }
    @Autowired com.example.investsmart.options.OptionTrading optionTrading;
    com.example.investsmart.options.OptionTrading optionsForTest(){return optionTrading;}
    @Test void missingOptionDepthRollsBackTheNewReservation(){var expiry=LocalDate.of(2026,11,18);var contract=new com.example.investsmart.options.OptionMarket.Contract("NSE_FO|124","Fixture PE",expiry,new BigDecimal("24000"),"PE",50,100);when(optionMarket.chain(expiry)).thenReturn(List.of(new com.example.investsmart.options.OptionMarket.Quote(contract,BigDecimal.TEN,BigDecimal.TEN,BigDecimal.TEN,1,1,null,null,clock.instant())));assertThrows(ResponseStatusException.class,()->submit(new PaperTrading.Ticket(null,contract.instrumentKey(),expiry,50,"BUY","CASH","REGULAR","MARKET","DAY",null,null,1,null,null,null,UUID.randomUUID().toString())));cash("10000");assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_tickets WHERE user_id=?",Integer.class,user.getId()));}
    @Test void longInterestCatchupIsBoundedAndResumesWithoutDuplicateDates(){submit(ticket("MTF","MARKET",10,null,null,null));String id=paper.financed().getFirst();clock.at=clock.at.plus(Duration.ofDays(40));paper.accruePosition(id);assertEquals(31,db.queryForObject("SELECT COUNT(*) FROM paper_finance_events WHERE position_id=? AND event_type='INTEREST'",Integer.class,id));assertNull(paper.summary(user.getId()).get("value"));paper.accruePosition(id);paper.accruePosition(id);assertEquals(40,db.queryForObject("SELECT COUNT(*) FROM paper_finance_events WHERE position_id=? AND event_type='INTEREST'",Integer.class,id));assertEquals(new BigDecimal("6.40"),db.queryForObject("SELECT interest FROM paper_financing WHERE id=?",BigDecimal.class,id));}
    @Test void paperApiRequiresSessionAndCsrfAndReturnsServerPreview()throws Exception{
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/orders/paper")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
        var cookie=new jakarta.servlet.http.Cookie(com.example.investsmart.security.SecurityAccounts.COOKIE,accounts.issue(user,new org.springframework.mock.web.MockHttpServletRequest(),new org.springframework.mock.web.MockHttpServletResponse()));
        String body=json.writeValueAsString(ticket("CASH","LIMIT",10,"90",null,null));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/orders/paper").cookie(cookie).contentType("application/json").content(body)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/orders/paper/preview").cookie(cookie).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(body)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.requiredCash").value(900.27));
        cash("10000");mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/orders/paper").cookie(cookie).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(body)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.status").value("PENDING"));cash("9099.73");
    }
    @Test void ocoTriggerSurvivesAFillRejectionWithoutCommittingAFinancialMutation(){String parent=submit(ticket("CASH","MARKET",10,null,new BigDecimal("10"),new BigDecimal("10")));String stop=db.queryForObject("SELECT id FROM paper_tickets WHERE parent_id=? AND order_kind='STOP_LIMIT'",String.class,parent);var q90=new MarketQuote(stock.getSymbol(),new BigDecimal("90"),null,clock.instant().atZone(com.example.investsmart.options.OptionMarket.INDIA).toLocalDateTime()).withInstrument(new MarketInstrument(stock.getInstrumentKey(),stock.getSymbol(),"Fixture","NSE"));var q85=new MarketQuote(stock.getSymbol(),new BigDecimal("85"),null,q90.getLastUpdated()).withInstrument(new MarketInstrument(stock.getInstrumentKey(),stock.getSymbol(),"Fixture","NSE"));when(market.getQuote(any(MarketInstrument.class))).thenReturn(q90,q90,q85);assertThrows(RuntimeException.class,()->paper.process(stop));cash("8999.70");assertEquals("TRIGGERED",order(stop).get("status"));assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_tickets WHERE parent_id=? AND status='OCO_CANCELLED'",Integer.class,parent));quote("90");paper.process(stop);cash("8999.43");assertEquals(new BigDecimal("900.00"),db.queryForObject("SELECT SUM(remaining_credit) FROM settlement_obligations WHERE user_id=? AND credit_policy='RESTRICTED'",BigDecimal.class,user.getId()));}
    @Test void basketPreviewUsesActualTicketChecksAndOneReadOnlyLedgerSnapshot(){
        stock.setInstrumentKey("NSE_EQ|"+UUID.randomUUID().toString().replace("-","").toUpperCase(Locale.ROOT));stocks.saveAndFlush(stock);
        var second=new Stock();second.setSymbol(UUID.randomUUID().toString());second.setInstrumentKey("NSE_EQ|"+UUID.randomUUID().toString().replace("-","").toUpperCase(Locale.ROOT));second.setExchange("NSE");second.setCurrentPrice(new BigDecimal("100"));second=stocks.saveAndFlush(second);
        try{
            when(market.getQuote(any(MarketInstrument.class))).thenAnswer(call->{MarketInstrument instrument=call.getArgument(0);return new MarketQuote(instrument.getSymbol(),new BigDecimal("100"),null,clock.instant().atZone(com.example.investsmart.options.OptionMarket.INDIA).toLocalDateTime()).withInstrument(instrument);});
            var legs=List.of(new PaperBasketPreview.Leg(stock.getId(),stock.getInstrumentKey(),2,new BigDecimal("100")),new PaperBasketPreview.Leg(second.getId(),second.getInstrumentKey(),1,new BigDecimal("100")));
            assertEquals(PaperBasketPreview.Status.UNAVAILABLE,basketPreview.preview(user.getEmail(),legs).status());
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));
            verify(market,never()).getQuote(any(MarketInstrument.class));
            db.update("INSERT INTO settlement_accounts(user_id,opening_cash,settled_cash,initialized_at) VALUES(?,?,?,?)",user.getId(),new BigDecimal("300.09"),new BigDecimal("300.09"),java.sql.Timestamp.from(clock.instant()));
            var fit=basketPreview.preview(user.getEmail(),legs);
            assertEquals(PaperBasketPreview.Status.FITS_SNAPSHOT_CASH,fit.status());assertEquals(new BigDecimal("300.09"),fit.requiredCash());assertEquals(new BigDecimal("0.09"),fit.estimatedFees());
            db.update("UPDATE settlement_accounts SET settled_cash=? WHERE user_id=?",new BigDecimal("300.08"),user.getId());
            assertEquals(PaperBasketPreview.Status.INSUFFICIENT_SNAPSHOT_CASH,basketPreview.preview(user.getEmail(),legs).status());
            db.update("UPDATE settlement_accounts SET settled_cash=? WHERE user_id=?",new BigDecimal("-0.01"),user.getId());
            assertEquals(PaperBasketPreview.Status.INSUFFICIENT_SNAPSHOT_CASH,basketPreview.preview(user.getEmail(),legs).status());
            cash("10000");assertEquals(new BigDecimal("-0.01"),db.queryForObject("SELECT settled_cash FROM settlement_accounts WHERE user_id=?",BigDecimal.class,user.getId()));
            for(String table:List.of("paper_tickets","settlement_journal","settlement_allocations"))assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,user.getId()));
        }finally{stocks.deleteById(second.getId());}
    }
    @Test void basketPreviewRejectsMissingIdentityInactiveAccountAndUnavailableQuote(){
        stock.setInstrumentKey("NSE_EQ|"+UUID.randomUUID().toString().replace("-","").toUpperCase(Locale.ROOT));stocks.saveAndFlush(stock);quote("100");
        db.update("INSERT INTO settlement_accounts(user_id,opening_cash,settled_cash,initialized_at) VALUES(?,?,?,?)",user.getId(),new BigDecimal("10000"),new BigDecimal("10000"),java.sql.Timestamp.from(clock.instant()));
        var valid=List.of(new PaperBasketPreview.Leg(stock.getId(),stock.getInstrumentKey(),1,new BigDecimal("100")));
        var mismatched=List.of(new PaperBasketPreview.Leg(stock.getId(),"BSE_EQ|"+stock.getInstrumentKey().substring(7),1,new BigDecimal("100")));
        assertEquals(PaperBasketPreview.Status.UNAVAILABLE,basketPreview.preview("missing@example.invalid",valid).status());
        assertEquals(PaperBasketPreview.Status.UNAVAILABLE,basketPreview.preview(user.getEmail(),mismatched).status());
        when(market.getQuote(any(MarketInstrument.class))).thenThrow(new IllegalStateException("synthetic unavailable"));
        assertEquals(PaperBasketPreview.Status.UNAVAILABLE,basketPreview.preview(user.getEmail(),valid).status());
        user.setAccountStatus("SUSPENDED");users.saveAndFlush(user);
        clearInvocations(market);
        assertEquals(PaperBasketPreview.Status.UNAVAILABLE,basketPreview.preview(user.getEmail(),valid).status());verify(market,never()).getQuote(any(MarketInstrument.class));
        cash("10000");assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_tickets WHERE user_id=?",Integer.class,user.getId()));
    }
    @Test void inconsistentPaperReservationCannotCancelOrFill(){
        var request=ticket("CASH","LIMIT",10,"90",null,null);
        String id=submit(request);
        BigDecimal reserve=(BigDecimal)order(id).get("reserved_cash"),before=cash();
        db.update("UPDATE paper_tickets SET reserved_cash=? WHERE id=? AND user_id=?",reserve.subtract(BigDecimal.ONE),id,user.getId());
        try {
            assertThrows(RuntimeException.class,()->paper.cancel(user.getEmail(),id));
            assertThrows(RuntimeException.class,()->paper.submit(user.getEmail(),request));
            quote("80");assertThrows(RuntimeException.class,()->paper.process(id));
            assertEquals(before,cash());assertEquals("PENDING",order(id).get("status"));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_fills WHERE ticket_id=?",Integer.class,id));
        } finally {db.update("UPDATE paper_tickets SET reserved_cash=? WHERE id=? AND user_id=?",reserve,id,user.getId());}
        paper.cancel(user.getEmail(),id);paper.cancel(user.getEmail(),id);cash("10000");
    }
    @Test void corruptedSavedIcebergFillCannotReplayOrExecuteNextLeg(){
        var request=new PaperTrading.Ticket(stock.getId(),null,null,9,"BUY","CASH","ICEBERG","LIMIT","DAY",
                new BigDecimal("100"),null,2,null,null,null,UUID.randomUUID().toString());
        String id=submit(request);paper.process(id);
        BigDecimal before=cash();var saved=order(id);
        db.update("UPDATE paper_fills SET fee=fee+1 WHERE ticket_id=? AND leg_number=0",id);
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->paper.submit(user.getEmail(),request)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->paper.process(id)).getStatusCode().value());
            assertEquals(before,cash());
            assertEquals(saved.get("filled_units"),order(id).get("filled_units"));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_fills WHERE ticket_id=?",Integer.class,id));
        }finally{db.update("UPDATE paper_fills SET fee=fee-1 WHERE ticket_id=? AND leg_number=0",id);}
        assertEquals(id,paper.submit(user.getEmail(),request).get("id"));paper.process(id);
        assertEquals("FILLED",order(id).get("status"));
    }
    @Test void originalGttValiditySurvivesActivationAndAmbiguousHistoryCannotReplay(){
        String requestId=UUID.randomUUID().toString();
        var gtt=new PaperTrading.Ticket(stock.getId(),null,null,10,"BUY","CASH","REGULAR","STOP_LIMIT","GTT",new BigDecimal("110"),new BigDecimal("110"),1,null,null,null,requestId);
        var day=new PaperTrading.Ticket(stock.getId(),null,null,10,"BUY","CASH","REGULAR","STOP_LIMIT","DAY",new BigDecimal("110"),new BigDecimal("110"),1,null,null,null,requestId);
        String id=submit(gtt);quote("120");paper.process(id);
        assertEquals("TRIGGERED",order(id).get("status"));assertEquals("DAY",order(id).get("validity"));
        assertEquals("GTT",order(id).get("original_validity"));
        BigDecimal before=cash();
        assertEquals(id,paper.submit(user.getEmail(),gtt).get("id"));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->paper.submit(user.getEmail(),day)).getStatusCode().value());
        db.update("UPDATE paper_tickets SET original_validity=NULL WHERE id=?",id);
        assertEquals(503,assertThrows(ResponseStatusException.class,()->paper.submit(user.getEmail(),gtt)).getStatusCode().value());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->paper.submit(user.getEmail(),day)).getStatusCode().value());
        assertEquals(before,cash());paper.cancel(user.getEmail(),id);cash("10000");
    }

    @Test void replacedUnfilledTicketRetainsSourceFreeRecovery(){
        var original=ticket("CASH","LIMIT",10,"90",null,null);
        String id=submit(original);
        var replacement=ticket("CASH","LIMIT",10,"85",null,null);
        var next=paper.edit(user.getEmail(),id,replacement);
        BigDecimal before=cash();
        assertEquals("REPLACED",order(id).get("status"));
        assertEquals("REPLACED",paper.submit(user.getEmail(),original).get("status"));
        assertEquals(id,paper.submit(user.getEmail(),original).get("id"));
        assertEquals(next.get("id"),paper.submit(user.getEmail(),replacement).get("id"));
        assertEquals(before,cash());
        paper.cancel(user.getEmail(),(String)next.get("id"));cash("10000");
    }

    @Test void financingAccrualIgnoresForeignEventsAndRejectsCorruptOwnedHistory(){
        String ticket=submit(ticket("MTF","MARKET",10,null,null,null));
        String id=(String)order(ticket).get("position_id");
        long uid=user.getId(),foreign=uid+1000000L;
        String key=UUID.randomUUID().toString();
        db.update("INSERT INTO paper_finance_events(event_key,position_id,user_id,event_type,principal_delta,amount,occurred_at) VALUES(?,?,?,'BORROW',99999,1,?)",
            key,id,foreign,java.sql.Timestamp.from(clock.instant()));
        try{
            clock.at=clock.at.plus(Duration.ofDays(1));
            paper.accruePosition(id);
            assertEquals(new BigDecimal("0.16"),db.queryForObject("SELECT interest FROM paper_financing WHERE id=?",BigDecimal.class,id));
            db.update("UPDATE paper_financing SET principal=principal+1 WHERE id=?",id);
            clock.at=clock.at.plus(Duration.ofDays(1));
            var failure=assertThrows(ResponseStatusException.class,()->paper.accruePosition(id));
            assertEquals(503,failure.getStatusCode().value());
            assertEquals(new BigDecimal("0.16"),db.queryForObject("SELECT interest FROM paper_financing WHERE id=?",BigDecimal.class,id));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_finance_events WHERE position_id=? AND user_id=? AND event_type='INTEREST'",Integer.class,id,uid));
            db.update("UPDATE paper_financing SET principal=principal-1 WHERE id=?",id);
            paper.accruePosition(id);
            assertEquals(new BigDecimal("0.32"),db.queryForObject("SELECT interest FROM paper_financing WHERE id=?",BigDecimal.class,id));
        }finally{db.update("DELETE FROM paper_finance_events WHERE event_key=?",key);}
    }
    @Test void financingRepaymentUsesExactAutomaticAndManualFillIdentity(){
        for(boolean automatic:List.of(true,false)){
            String opening=submit(ticket("MTF","MARKET",10,null,null,null));
            String position=(String)order(opening).get("position_id");
            String exit;
            if(automatic){
                paper.requestClose(user.getEmail(),position);paper.manage(position);
                exit=db.queryForObject("SELECT id FROM paper_tickets WHERE user_id=? AND position_id=? AND side='SELL'",String.class,user.getId(),position);
            }else{
                var sell=new PaperTrading.Ticket(stock.getId(),null,null,10,"SELL","MTF","REGULAR","MARKET","DAY",null,null,1,null,null,position,UUID.randomUUID().toString());
                exit=submit(sell);
            }
            String fill=db.queryForObject("SELECT id FROM paper_fills WHERE ticket_id=?",String.class,exit);
            String key="FILL:"+fill;
            assertEquals(key,db.queryForObject("SELECT event_key FROM paper_finance_events WHERE user_id=? AND position_id=? AND event_type='REPAY'",String.class,user.getId(),position));
            assertEquals(new BigDecimal("499.70"),db.queryForObject("SELECT amount FROM settlement_obligations WHERE user_id=? AND source_key=?",BigDecimal.class,user.getId(),"FINANCE_CLOSE:"+key));
        }
    }

}
