package com.example.investsmart.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderServiceCapacityTests {
    @Test void sellCapacityRejectsOverflowAndInvalidReservations() {
        assertFalse(OrderService.canSell(10, 2147483647L, 2147483647L, 0, 1));
        assertFalse(OrderService.canSell(1, Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE, 1));
        assertFalse(OrderService.canSell(5, -1L, 0L, 0, 1));
        assertFalse(OrderService.canSell(5, 0L, -1L, 0, 1));
        assertFalse(OrderService.canSell(5, 0L, 0L, -1, 1));
        assertFalse(OrderService.canSell(null, 0L, 0L, 0, 1));
        assertFalse(OrderService.canSell(5, null, 0L, 0, 1));
        assertFalse(OrderService.canSell(5, 0L, null, 0, 1));
        assertFalse(OrderService.canSell(10, 3L, 2L, 4, 2));
        assertTrue(OrderService.canSell(10, 3L, 2L, 4, 1));
        assertTrue(OrderService.canSell(Integer.MAX_VALUE, 0L, 0L, 0, Integer.MAX_VALUE));
    }

}
