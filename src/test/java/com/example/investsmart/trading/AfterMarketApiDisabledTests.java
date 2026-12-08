package com.example.investsmart.trading;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @ActiveProfiles("test")
class AfterMarketApiDisabledTests {
    @Autowired ApplicationContext context;
    @Test void defaultHasNoRouteOrFinancialService(){assertTrue(context.getBeansOfType(AfterMarketOrderController.class).isEmpty());assertTrue(context.getBeansOfType(AfterMarketOrders.class).isEmpty());}
    @Test void defaultHasNoPriceAlertRouteOrWorker(){assertTrue(context.getBeansOfType(PriceAlertController.class).isEmpty());assertTrue(context.getBeansOfType(PriceAlerts.class).isEmpty());assertTrue(context.getBeansOfType(PriceAlertWorker.class).isEmpty());}
    @Test void defaultHasNoBasketRouteRecoveryOrSource(){
        assertTrue(context.getBeansOfType(BasketOrderController.class).isEmpty());
        assertTrue(context.getBeansOfType(BasketOrders.class).isEmpty());
        assertTrue(context.getBeansOfType(BasketSubmissionGateway.class).isEmpty());
        assertTrue(context.getBeansOfType(BasketWorker.class).isEmpty());
    }
    @Test void missingServiceFailsUnavailableBeforeFinancialWork(){
        var accounts=org.mockito.Mockito.mock(com.example.investsmart.security.SecurityAccounts.class);
        var events=org.mockito.Mockito.mock(com.example.investsmart.security.SecurityEvents.class);
        var user=new com.example.investsmart.entity.User();user.setEmail("synthetic@example.invalid");
        org.mockito.Mockito.when(accounts.user(user.getEmail())).thenReturn(user);
        var controller=new AfterMarketOrderController(context.getBeanProvider(AfterMarketOrders.class),context.getBeanProvider(AfterMarketSubmissionGateway.class),accounts,events);
        var failure=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->controller.list(()->user.getEmail(),new org.springframework.mock.web.MockHttpServletRequest()));
        assertEquals(503,failure.getStatusCode().value());
    }
}
