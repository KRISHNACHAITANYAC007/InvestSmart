package com.example.investsmart.settlement;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.concurrent.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;

class DeliveredShareCollateralTests {
    SettlementFundsTests f;
    SettlementLots lots;
    @BeforeEach void setup(){
        f=new SettlementFundsTests();f.setup();
        lots=new SettlementLots(f.db,f.funds,f.calendar,Clock.fixed(SettlementFundsTests.BEFORE,ZoneOffset.UTC));
        f.db.execute("ALTER TABLE equity_pending_orders ADD stock_id BIGINT");
        f.db.execute("ALTER TABLE equity_pending_orders ADD units INT");
        f.db.execute("ALTER TABLE equity_pending_orders ADD side VARCHAR(8)");
        f.db.execute("ALTER TABLE paper_tickets ADD stock_id BIGINT");
        f.db.execute("ALTER TABLE paper_tickets ADD position_id VARCHAR(36)");
        f.db.execute("ALTER TABLE paper_tickets ADD reserved_units INT");
        f.get(()->lots.units(1,5));
        f.get(()->lots.deliverSettled(1,"reviewed-delivery","reviewed-delivery",5,10,new BigDecimal("100.00")));
        f.db.update("UPDATE holdings SET quantity=23 WHERE user_id=1 AND stock_id=5");
    }
    SettlementLots.Collateral reserve(String ref,int quantity){return f.get(()->lots.reserveDeliveredCollateral(1,5,ref,quantity));}
    @Test void legacyOpeningCannotBePledgedAndPendingSellsCountConservatively(){
        assertThrows(IllegalArgumentException.class,()->reserve("collateral-too-many",11));
        f.db.update("INSERT INTO equity_pending_orders(id,user_id,reserved_cash,status,stock_id,units,side) VALUES('pending',1,0,'PENDING',5,3,'SELL')");
        f.db.update("INSERT INTO paper_tickets(id,user_id,reserved_cash,status,stock_id,reserved_units) VALUES('ticket',1,0,'TRIGGERED',5,2)");
        assertThrows(IllegalArgumentException.class,()->reserve("collateral-overlap1",6));
        var p=reserve("collateral-allowed1",5);
        assertEquals(p,reserve(p.referenceId(),5));assertThrows(IllegalArgumentException.class,()->reserve(p.referenceId(),4));
        assertEquals(5L,f.get(()->lots.protectedUnits(1,5)));
        assertEquals(0L,f.get(()->lots.protectedUnits(2,5)));
        assertEquals(0L,f.get(()->lots.protectedUnits(1,6)));
    }
    @Test void disposalLeavesProtectedReviewedLotsAndCanUseUnsettledRemainder(){
        reserve("collateral-reserve1",8);
        f.get(()->lots.purchase(1,"pending-buy","pending-buy",5,4,new BigDecimal("40.00"),"NSE",SettlementFundsTests.TRADE));
        assertThrows(IllegalArgumentException.class,()->f.get(()->lots.dispose(1,"oversell",5,20)));
        var sold=f.get(()->lots.dispose(1,"sale",5,19));
        assertEquals(new SettlementLots.Disposal(15,4),sold);
        assertEquals(new SettlementLots.Units(8,0),f.get(()->lots.units(1,5)));
        assertEquals(sold,f.get(()->lots.dispose(1,"sale",5,19)));
        assertThrows(IllegalArgumentException.class,()->f.get(()->lots.dispose(1,"another-sale",5,1)));
        assertEquals(8L,f.get(()->lots.protectedUnits(1,5)));
    }
    @Test void duplicateReservationsSerializeAndFailedOuterTransactionLeavesNoCollateral()throws Exception{
        assertThrows(IllegalStateException.class,()->f.run(()->{lots.reserveDeliveredCollateral(1,5,"collateral-rollback",8);throw new IllegalStateException("synthetic");}));
        assertEquals(0L,f.get(()->lots.protectedUnits(1,5)));
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{
            Callable<SettlementLots.Collateral> task=()->{start.await();return reserve("collateral-race-001",8);};
            var a=pool.submit(task);var b=pool.submit(task);start.countDown();
            assertEquals(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS));
            assertThrows(IllegalArgumentException.class,()->reserve("collateral-race-002",3));
            assertEquals(8L,f.get(()->lots.protectedUnits(1,5)));
        }finally{pool.shutdownNow();}
    }
    @Test void mismatchedAggregateFailsClosed(){
        f.db.update("UPDATE holdings SET quantity=24 WHERE user_id=1 AND stock_id=5");
        assertThrows(IllegalArgumentException.class,()->reserve("collateral-mismatch",1));
    }
    @Test void migrationMatchesBothBaselinesAndReplays()throws Exception{
        String sql=Files.readString(Path.of("src/main/resources/db/migrations/20261207_share_collateral.sql")).replace("\r\n","\n").strip();
        for(String p:new String[]{"src/main/resources/db/security-schema.sql","deploy/mysql-init/002-security-schema.sql"})
            assertTrue(Files.readString(Path.of(p)).replace("\r\n","\n").contains(sql));
        var p=reserve("collateral-schema01",8);
        new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(new org.springframework.core.io.ClassPathResource("db/migrations/20261207_share_collateral.sql")).execute(f.fixture.source);
        assertEquals(p,reserve(p.referenceId(),8));
        assertThrows(org.springframework.dao.DataAccessException.class,()->f.db.update("UPDATE paper_share_collateral SET units=0 WHERE id=?",p.id()));
    }
}
