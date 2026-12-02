package com.example.investsmart.trading;

import com.example.investsmart.market.EquityListingClassification;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.*;
import org.springframework.transaction.support.*;

/** Unregistered immutable source store, not a user-facing API. No financial rows are written.
 * Duplicate-key recovery happens after the failed transaction has rolled back, never within it. */
public final class BrokerListingObservationRepository {
    private final JdbcTemplate db;private final TransactionTemplate write;
    public BrokerListingObservationRepository(JdbcTemplate db,PlatformTransactionManager transactions){
        this.db=db;write=new TransactionTemplate(transactions);write.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }
    public void save(BrokerListingObservation observation){
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("Source storage must run outside financial transactions.");
        Objects.requireNonNull(observation);var c=observation.classification();String version=observation.decision().version();
        try{write.executeWithoutResult(tx->db.update("""
            INSERT INTO paper_amo_listing_observations(version_id,exchange_code,instrument_key,isin,segment_code,
             instrument_type,security_type,lot_size,quantity_multiplier,freeze_quantity,raw_tick_size,
             classification_sha256,suspension_sha256,classification_at,suspension_at,suspended)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,version,c.exchange(),c.instrumentKey(),c.isin(),c.segment(),c.instrumentType(),c.securityType(),c.lotSize(),c.quantityMultiplier(),c.freezeQuantity(),
            c.rawTickSize().stripTrailingZeros().toPlainString(),c.sourceSha256(),observation.suspensionHash(),Timestamp.from(observation.classificationAt()),Timestamp.from(observation.suspensionAt()),observation.suspended()));
        }catch(DuplicateKeyException duplicate){
            var saved=find(version).orElseThrow(()->new IllegalStateException("Stored observation missing after duplicate."));
            if(!saved.decision().equals(observation.decision()))throw new IllegalStateException("Stored observation conflicts with source facts.");
        }
    }
    public Optional<BrokerListingObservation> find(String version){
        if(version==null||!version.matches("amo-listing-v1:[0-9a-f]{64}"))throw new IllegalArgumentException("Invalid internal observation version.");
        var rows=db.query("SELECT * FROM paper_amo_listing_observations WHERE version_id=?",(r,n)->{
            try{
                var c=new EquityListingClassification(r.getString("exchange_code"),r.getString("instrument_key"),r.getString("isin"),r.getString("segment_code"),r.getString("instrument_type"),r.getString("security_type"),
                    r.getInt("lot_size"),r.getInt("quantity_multiplier"),r.getInt("freeze_quantity"),new BigDecimal(r.getString("raw_tick_size")),r.getString("classification_sha256"));
                var observation=new BrokerListingObservation(c,r.getString("suspension_sha256"),r.getTimestamp("classification_at").toInstant(),r.getTimestamp("suspension_at").toInstant(),r.getBoolean("suspended"));
                if(!version.equals(observation.decision().version()))throw new IllegalStateException("Stored observation checksum conflict.");return observation;
            }catch(IllegalArgumentException invalid){throw new IllegalStateException("Stored observation is invalid.");}
        },version);
        return rows.isEmpty()?Optional.empty():Optional.of(rows.getFirst());
    }
}
