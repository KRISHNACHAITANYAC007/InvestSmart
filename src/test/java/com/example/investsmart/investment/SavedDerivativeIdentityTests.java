package com.example.investsmart.investment;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SavedDerivativeIdentityTests {
    @Test void literalSeparatorAndCompleteContractIdentityAreRequired(){
        assertTrue(SavedDerivativeService.contractKey("NSE_FO|12345"));
        assertTrue(SavedDerivativeService.contractKey("BSE_FO|987"));
        assertFalse(SavedDerivativeService.contractKey("12345"));
        assertFalse(SavedDerivativeService.contractKey("NSE_FO"));
        assertFalse(SavedDerivativeService.contractKey("NSE_FO\\123"));
        assertFalse(SavedDerivativeService.contractKey("NSE_FO|abc"));
        assertFalse(SavedDerivativeService.contractKey(null));
    }
    @Test void deliverableKeysAreEquityIdentitiesNotBareSymbols(){
        assertTrue(SavedDerivativeService.deliverableKey("NSE_EQ|INE000000001"));
        assertTrue(SavedDerivativeService.deliverableKey("BSE_EQ|ABC"));
        assertFalse(SavedDerivativeService.deliverableKey("ABC"));
        assertFalse(SavedDerivativeService.deliverableKey("NSE_EQ|abc"));
        assertFalse(SavedDerivativeService.deliverableKey("NSE_FO|123"));
        assertFalse(SavedDerivativeService.deliverableKey(null));
    }
}
