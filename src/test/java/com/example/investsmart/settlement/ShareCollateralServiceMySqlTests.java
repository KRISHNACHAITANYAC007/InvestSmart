package com.example.investsmart.settlement;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import com.example.investsmart.trading.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.sql.init.mode=always","spring.sql.init.schema-locations=file:deploy/mysql-init/001-app-schema.sql,file:deploy/mysql-init/002-security-schema.sql","spring.jpa.hibernate.ddl-auto=validate","investsmart.security.initialize-schema=false"})
@ActiveProfiles("test") @Import(ShareCollateralServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_SHARE_COLLATERAL_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class ShareCollateralServiceMySqlTests {
    static String databaseUrl;
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00Z");
    static final LocalDate DATE=LocalDate.of(2026,12,7);
    @TestConfiguration static class Config{
        @Bean @Primary Clock collateralClock(){return Clock.fixed(NOW,ZoneOffset.UTC);}
    }
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry)throws Exception{
        SettlementJournalMySqlTests.startStable();var source=SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120));databaseUrl=source.getUrl();
        registry.add("spring.datasource.url",source::getUrl);registry.add("spring.datasource.username",source::getUsername);
        registry.add("spring.datasource.password",source::getPassword);registry.add("spring.datasource.driver-class-name",()->"com.mysql.cj.jdbc.Driver");
        registry.add("spring.jpa.database-platform",()->"org.hibernate.dialect.MySQLDialect");
    }
    @AfterAll static void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}

    @MockitoBean com.example.investsmart.market.MarketDataService market;
    @MockitoBean com.example.investsmart.service.NseMarketSessionService sessions;
    @MockitoBean com.example.investsmart.options.OptionMarket options;
    @Autowired UserRepository users;@Autowired JdbcTemplate db;@Autowired SettlementAccounting accounting;
    @Autowired SettlementLots lots;@Autowired SettlementCalendar calendar;@Autowired PlatformTransactionManager transactions;
    @Autowired StockRepository stocks;@Autowired HoldingRepository holdings;
    @Autowired com.example.investsmart.service.OrderService orders;
    @Autowired com.example.investsmart.service.ConditionalOrders conditional;
    @Autowired PaperTrading paper;@Autowired javax.sql.DataSource pooledSource;
    static BigDecimal money(String value){return new BigDecimal(value);}
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(money("1000.00"));return users.saveAndFlush(u);}
    void initialize(User u){new TransactionTemplate(transactions).executeWithoutResult(s->accounting.prepare(users.findByIdForUpdate(u.getId()).orElseThrow()));}
    int count(String table,long uid){return db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,uid);}
    private <T> List<T> race(Callable<T> one,Callable<T> two)throws Exception{
        var pool=Executors.newFixedThreadPool(2);var barrier=new CyclicBarrier(2);
        try{
            var a=pool.submit(()->{barrier.await(10,TimeUnit.SECONDS);return one.call();});
            var b=pool.submit(()->{barrier.await(10,TimeUnit.SECONDS);return two.call();});
            return List.of(a.get(30,TimeUnit.SECONDS),b.get(30,TimeUnit.SECONDS));
        }finally{pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
    }
    private boolean attempt(Runnable action){try{action.run();return true;}catch(IllegalArgumentException|com.example.investsmart.exception.BadRequestException|ResponseStatusException rejected){return false;}}
    private byte[] backup()throws Exception{return SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),null,"exec","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysqldump","--user=journal_test","--single-transaction","--skip-lock-tables","--no-tablespaces","--set-gtid-purged=OFF",SettlementJournalMySqlTests.DATABASE).getBytes(StandardCharsets.UTF_8);}
    private void restore(byte[] dump)throws Exception{SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),dump,"exec","--interactive","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysql","--user=journal_test",SettlementJournalMySqlTests.DATABASE);}
    Stock stock;
    void quote(String price){
        org.mockito.Mockito.when(market.getQuote(org.mockito.ArgumentMatchers.any(com.example.investsmart.market.MarketInstrument.class)))
            .thenAnswer(c->new com.example.investsmart.market.MarketQuote(stock.getSymbol(),money(price),null,NOW.atZone(SettlementCalendar.INDIA).toLocalDateTime())
                .withInstrument(new com.example.investsmart.market.MarketInstrument(stock.getInstrumentKey(),stock.getSymbol(),"Synthetic","NSE")));
    }
    void delivered(User u,int count){
        // Synthetic paper acquisition, recorded in the normal delivered-lot ledger, with an exact aggregate projection.
        new TransactionTemplate(transactions).executeWithoutResult(s->{
            var locked=users.findByIdForUpdate(u.getId()).orElseThrow();accounting.prepare(locked);
            accounting.deliver(locked,"synthetic-delivery-"+u.getId(),stock.getId(),count,money("100.00").multiply(BigDecimal.valueOf(count)));
            var h=new Holding();h.setUser(locked);h.setStock(stock);h.setQuantity(count);holdings.saveAndFlush(h);
        });
    }
    SettlementLots.Collateral reserve(User u,String ref,int count){
        return new TransactionTemplate(transactions).execute(s->lots.reserveDeliveredCollateral(u.getId(),stock.getId(),ref,count));
    }
    long protectedCount(User u){return new TransactionTemplate(transactions).execute(s->lots.protectedUnits(u.getId(),stock.getId()));}
    com.example.investsmart.dto.OrderRequest request(int count){
        var req=new com.example.investsmart.dto.OrderRequest();req.setStockId(stock.getId());req.setQuantity(count);return req;
    }
    int held(User u){return holdings.findByUserIdAndStockId(u.getId(),stock.getId()).orElseThrow().getQuantity();}
    PaperTrading.Ticket sellTicket(int quantity,String variety,int legs,String limit){
        return new PaperTrading.Ticket(stock.getId(),null,null,quantity,"SELL","CASH",variety,"LIMIT","DAY",money(limit),null,legs,null,null,null,UUID.randomUUID().toString());
    }
    String submit(User u,PaperTrading.Ticket t){return (String)paper.submit(u.getEmail(),t).get("id");}
    Map<String,Object> row(String id){return db.queryForMap("SELECT * FROM paper_tickets WHERE id=?",id);}
    Map<String,Object> snapshot(long uid){
        var rows=new LinkedHashMap<String,Object>();
        for(String table:List.of("paper_share_collateral","holdings","settlement_accounts","settlement_lots","settlement_lot_events","settlement_journal","settlement_allocations","settlement_allocation_events","settlement_obligations","paper_tickets","paper_fills","orders","equity_pending_orders"))
            rows.put(table,db.queryForList("SELECT * FROM "+table+" WHERE user_id=? ORDER BY 1,2,3",uid));
        rows.put("wallet",db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,uid));return rows;
    }
    @Test @Timeout(300) void concurrentSalesPartialFillsReplacementRollbackRestartRestore()throws Exception{
        assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        stock=new Stock();stock.setSymbol("COLLATERAL");stock.setInstrumentKey("NSE_EQ|INE123456789");stock.setExchange("NSE");stock.setCurrentPrice(money("100.00"));stock=stocks.saveAndFlush(stock);quote("100.00");
        calendar.activate(new ReviewedCalendar("NSE","EQUITY","https://example.invalid/share-calendar.csv","f".repeat(64),
            List.of(new ReviewedCalendar.Day(DATE,true,true,"synthetic"),new ReviewedCalendar.Day(DATE.plusDays(1),true,true,"synthetic"))),"TEST","Synthetic equity settlement calendar");
        var competitor=user();delivered(competitor,10);
        var result=race(()->attempt(()->reserve(competitor,"collateral-race-001",7)),()->attempt(()->orders.sellStock(competitor.getEmail(),request(7))));
        assertNotEquals(result.getFirst(),result.getLast());
        if(result.getFirst()){assertEquals(7L,protectedCount(competitor));assertEquals(10,held(competitor));}
        else{assertEquals(0L,protectedCount(competitor));assertEquals(3,held(competitor));}
        var owner=user();delivered(owner,10);long uid=owner.getId();
        var initial=snapshot(uid);
        assertThrows(IllegalStateException.class,()->new TransactionTemplate(transactions).executeWithoutResult(t->{
            lots.reserveDeliveredCollateral(uid,stock.getId(),"collateral-rollback",4);throw new IllegalStateException("synthetic outer failure");
        }));
        assertEquals(initial,snapshot(uid));
        var duplicate=race(()->reserve(owner,"collateral-mysql-01",4),()->reserve(owner,"collateral-mysql-01",4));
        var p=duplicate.getFirst();assertEquals(p,duplicate.getLast());assertEquals(1,count("paper_share_collateral",uid));
        assertThrows(IllegalArgumentException.class,()->reserve(owner,"collateral-mysql-01",5));
        assertEquals(4L,protectedCount(owner));
        assertFalse(attempt(()->orders.sellStock(owner.getEmail(),request(7))));
        var conditionalOrder=conditional.submit(owner.getEmail(),new com.example.investsmart.service.ConditionalOrders.Ticket(stock.getId(),6,"SELL","LIMIT",money("120.00"),UUID.randomUUID().toString()));
        assertFalse(attempt(()->reserve(owner,"collateral-pending-01",1)));
        assertFalse(attempt(()->orders.sellStock(owner.getEmail(),request(1))));
        conditional.cancel(owner.getEmail(),(String)conditionalOrder.get("id"));
        String iceberg=submit(owner,sellTicket(6,"ICEBERG",2,"100.00"));paper.process(iceberg);
        assertEquals("PART_FILLED",row(iceberg).get("status"));assertEquals(3,((Number)row(iceberg).get("reserved_units")).intValue());
        assertEquals(7,held(owner));assertFalse(attempt(()->orders.sellStock(owner.getEmail(),request(1))));
        paper.cancel(owner.getEmail(),iceberg);paper.cancel(owner.getEmail(),iceberg);
        String pending=submit(owner,sellTicket(3,"REGULAR",1,"120.00"));
        assertFalse(attempt(()->paper.edit(owner.getEmail(),pending,sellTicket(4,"REGULAR",1,"120.00"))));
        assertEquals("PENDING",row(pending).get("status"));
        String replacement=(String)paper.edit(owner.getEmail(),pending,sellTicket(2,"REGULAR",1,"120.00")).get("id");
        assertEquals("REPLACED",row(pending).get("status"));paper.cancel(owner.getEmail(),replacement);
        assertEquals(7,held(owner));assertEquals(4L,protectedCount(owner));
        var saved=snapshot(uid);byte[] dump=backup();assertTrue(dump.length>1000);
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(saved,snapshot(uid));assertEquals(p,reserve(owner,p.referenceId(),4));
        orders.sellStock(owner.getEmail(),request(3));assertEquals(4,held(owner));assertFalse(attempt(()->orders.sellStock(owner.getEmail(),request(1))));
        restore(dump);assertEquals(saved,snapshot(uid));assertEquals(7,held(owner));assertEquals(p,reserve(owner,p.referenceId(),4));
        assertEquals(saved,snapshot(uid));assertEquals(4L,protectedCount(owner));
    }
}
