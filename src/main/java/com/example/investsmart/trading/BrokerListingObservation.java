package com.example.investsmart.trading;

import com.example.investsmart.market.EquityListingClassification;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;

/** Immutable facts for future durable evidence storage. Hashes identify trusted source observations;
 * they do not authenticate the provider. No database write or order authorization occurs here. */
public record BrokerListingObservation(EquityListingClassification classification,String suspensionHash,
        Instant classificationAt,Instant suspensionAt,boolean suspended) {
    public BrokerListingObservation {
        if(classification==null||classificationAt==null||suspensionAt==null||!hash(suspensionHash)||!hash(classification.sourceSha256())
            ||!("NSE".equals(classification.exchange())||"BSE".equals(classification.exchange()))||classification.instrumentKey()==null
            ||!classification.instrumentKey().matches(classification.exchange()+"_EQ\\|[A-Z0-9]{1,100}")
            ||classification.isin()==null||!classification.isin().matches("[A-Z]{2}[A-Z0-9]{9}[0-9]")
            ||classification.segment()==null||!classification.segment().matches("[A-Z_]{1,16}")
            ||classification.instrumentType()==null||!classification.instrumentType().matches("[A-Z_]{1,16}")
            ||classification.securityType()==null||!classification.securityType().matches("[A-Z_]{1,24}")
            ||classification.lotSize()<1||classification.lotSize()>1_000_000_000||classification.quantityMultiplier()<1||classification.quantityMultiplier()>1_000_000_000||classification.freezeQuantity()<1||classification.freezeQuantity()>1_000_000_000
            ||classification.rawTickSize()==null||classification.rawTickSize().signum()<=0||classification.rawTickSize().precision()>18
            ||classification.rawTickSize().scale()>8||classification.rawTickSize().scale()< -8)throw new IllegalArgumentException("Invalid broker listing observation.");
        // Match the existing whole-second financial schema; rounding down cannot extend freshness.
        classificationAt=classificationAt.truncatedTo(ChronoUnit.SECONDS);suspensionAt=suspensionAt.truncatedTo(ChronoUnit.SECONDS);
    }
    public AfterMarketListingEligibility.Evidence decision(){
        var c=classification;var until=classificationAt.plusSeconds(300).isBefore(suspensionAt.plusSeconds(300))?classificationAt.plusSeconds(300):suspensionAt.plusSeconds(300);
        boolean allowed=(c.exchange()+"_EQ").equals(c.segment())&&"EQ".equals(c.instrumentType())&&"NORMAL".equals(c.securityType())
            &&c.lotSize()==1&&c.quantityMultiplier()==1&&!suspended;
        String material="broker-listing-observation-v2\n"+c.exchange()+"\n"+c.instrumentKey()+"\n"+c.isin()+"\n"+c.segment()+"\n"+c.instrumentType()+"\n"+c.securityType()
            +"\n"+c.lotSize()+"\n"+c.quantityMultiplier()+"\n"+c.freezeQuantity()+"\n"+c.rawTickSize().stripTrailingZeros().toPlainString()+"\n"+suspended
            +"\n"+c.sourceSha256()+"\n"+suspensionHash+"\n"+classificationAt+"\n"+suspensionAt+"\n"+until;
        try{String version="amo-listing-v1:"+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(material.getBytes(StandardCharsets.UTF_8)));
            return new AfterMarketListingEligibility.Evidence(c.exchange(),c.instrumentKey(),c.segment(),c.instrumentType(),version,classificationAt,until,allowed);
        }catch(NoSuchAlgorithmException impossible){throw new IllegalStateException("SHA-256 unavailable.");}
    }
    private static boolean hash(String value){return value!=null&&value.matches("[0-9a-f]{64}");}
}
