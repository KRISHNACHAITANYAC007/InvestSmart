package com.example.investsmart.market;

import java.math.BigDecimal;

/** Internal provider observation, not order permission or an assertion of live tradability.
 * rawTickSize keeps provider units unchanged until an explicitly verified unit adapter is applied. */
public record EquityListingClassification(String exchange,String instrumentKey,String isin,String segment,
        String instrumentType,String securityType,int lotSize,int quantityMultiplier,int freezeQuantity,
        BigDecimal rawTickSize,String sourceSha256) {}
