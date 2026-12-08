package com.example.investsmart.investment;

import java.util.Locale;
import java.util.Objects;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.stereotype.Component;
import com.example.investsmart.exception.BadRequestException;

/** Serializes explicit catalog classification and new listed executions across accounts.
 * This is a consistency gate, not a source of authorized classification or alias evidence.
 * Financial callers acquire the existing user lock first. Catalog callers never acquire a user lock.
 */
@Component
public final class ListedIdentityBoundary {
    private final JdbcTemplate db;
    public ListedIdentityBoundary(JdbcTemplate db){this.db=Objects.requireNonNull(db);}

    public static void lock(JdbcTemplate db){
        if(!TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("Instrument identity requires a transaction.");
        if(!Integer.valueOf(1).equals(db.queryForObject("SELECT id FROM paper_listed_identity_mutex WHERE id=1 FOR UPDATE",Integer.class)))
            throw new IllegalStateException("Instrument identity lock unavailable.");
    }
    private static String canonical(String value){
        if(value==null)return null;
        String v=value.toUpperCase(Locale.ROOT);
        return v.matches("IN[A-Z0-9]{10}")?v:null;
    }
    private static String keyIsin(String key){
        if(key==null)return null;
        String v=key.toUpperCase(Locale.ROOT);
        return v.matches("(NSE|BSE)_EQ\\|IN[A-Z0-9]{10}")?v.substring(7):null;
    }
    public void requireCatalogWrite(String key,String isin){
        String a=keyIsin(key),b=canonical(isin);
        if(a!=null&&b!=null&&!a.equals(b))throw new BadRequestException("Conflicting explicit listing identities.");
        String id=a!=null?a:b;
        if(id==null)return; // Do not guess an ISIN from a legacy symbol.
        lock(db);
        if(!db.queryForList("SELECT id FROM paper_listed_executions WHERE isin=? LIMIT 1 FOR UPDATE",String.class,id).isEmpty()
            ||!db.queryForList("SELECT id FROM paper_listed_pending WHERE isin=? LIMIT 1 FOR UPDATE",String.class,id).isEmpty())
            throw new BadRequestException("Listing conflicts with existing ETF or bond history.");
    }
    /** New reviewed physical option openings only. Historical obligations are not cancelled or reclassified.
     * Caller holds the shared user lock and then the identity mutex.
     * Numeric exchange aliases require an explicit saved ISIN, never a guessed symbol.
     */
    public static boolean availableForDerivative(JdbcTemplate db,String deliverable){
        String id=keyIsin(deliverable);
        var aliases=db.query("SELECT isin FROM stocks WHERE instrument_key=? FOR UPDATE",(rs,n)->rs.getString(1),deliverable);
        for(String value:aliases){
            String explicit=canonical(value);
            if(explicit==null)continue;
            if(id!=null&&!id.equals(explicit))return false;
            id=explicit;
        }
        if(id==null)return true; // Existing reviewed contracts without an explicit ISIN are not inferred.
        return db.queryForList("SELECT id FROM paper_listed_executions WHERE isin=? LIMIT 1 FOR UPDATE",String.class,id).isEmpty()
            &&db.queryForList("SELECT id FROM paper_listed_pending WHERE isin=? LIMIT 1 FOR UPDATE",String.class,id).isEmpty();
    }
    private static boolean derivativeHistoryAbsent(JdbcTemplate db,String isin){
        for(String table:java.util.List.of("paper_secured_put_openings","paper_covered_call_openings")){
            if(!db.queryForList("SELECT id FROM "+table+" WHERE deliverable_key IN (?,?) LIMIT 1 FOR UPDATE",
                String.class,"NSE_EQ|"+isin,"BSE_EQ|"+isin).isEmpty())return false;
        }
        return true;
    }
    public static boolean availableForListed(JdbcTemplate db,String isin,String product){
        // Caller holds the identity lock. Current locking reads avoid a stale MySQL snapshot.
        return db.queryForList("SELECT id FROM stocks WHERE UPPER(isin)=? OR UPPER(instrument_key) IN (?,?) LIMIT 1 FOR UPDATE",
                Long.class,isin,"NSE_EQ|"+isin,"BSE_EQ|"+isin).isEmpty()
            &&db.queryForList("SELECT id FROM paper_listed_executions WHERE isin=? AND product<>? LIMIT 1 FOR UPDATE",
                String.class,isin,product).isEmpty()
            &&db.queryForList("SELECT id FROM paper_listed_pending WHERE isin=? AND product<>? LIMIT 1 FOR UPDATE",
                String.class,isin,product).isEmpty() && derivativeHistoryAbsent(db,isin);
    }
}
