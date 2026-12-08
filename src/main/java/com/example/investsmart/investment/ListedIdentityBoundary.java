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
    /** Shared legacy acquisition boundary. Caller has already locked the acquiring user.
     * Explicit identity conflicts are global; this exposes no other account details.
     */
    public static void requireLegacyStockAcquisition(JdbcTemplate db,long stockId){
        lock(db);
        record Identity(String key,String isin){}
        var rows=db.query("SELECT instrument_key,isin FROM stocks WHERE id=? FOR UPDATE",
            (rs,n)->new Identity(rs.getString(1),rs.getString(2)),stockId);
        if(rows.size()!=1)throw new BadRequestException("Saved listing unavailable.");
        var row=rows.getFirst();
        String embedded=keyIsin(row.key()),explicit=canonical(row.isin());
        if(row.isin()!=null&&explicit==null)
            throw new BadRequestException("Saved listing has invalid explicit identity.");
        if(embedded!=null&&explicit!=null&&!embedded.equals(explicit))
            throw new BadRequestException("Conflicting explicit listing identities.");
        String isin=embedded!=null?embedded:explicit;
        if(isin==null)return; // Unresolved legacy aliases remain a separate evidence gate.
        if(!db.queryForList("SELECT id FROM paper_listed_executions WHERE isin=? LIMIT 1 FOR UPDATE",String.class,isin).isEmpty()
            ||!db.queryForList("SELECT id FROM paper_listed_pending WHERE isin=? LIMIT 1 FOR UPDATE",String.class,isin).isEmpty())
            throw new BadRequestException("Listed investment history conflicts with legacy equity acquisition.");
    }
    /** IPO delivery must match the reviewed ISIN against the current persisted listing,
     * not an earlier ORM snapshot. The caller already holds the owner lock. */
    public void requireIpoDelivery(long stockId,String expectedIsin){
        lock(db);
        record Listing(String key,String exchange,String isin){}
        var rows=db.query("SELECT instrument_key,exchange,isin FROM stocks WHERE id=? FOR UPDATE",
            (rs,n)->new Listing(rs.getString(1),rs.getString(2),rs.getString(3)),stockId);
        String expected=canonical(expectedIsin);
        if(expected==null||rows.size()!=1)throw new BadRequestException("IPO listing identity does not match.");
        var row=rows.getFirst();
        String key=row.key(),embedded=keyIsin(key),explicit=canonical(row.isin());
        if(key==null||!(key.startsWith("NSE_EQ|")||key.startsWith("BSE_EQ|"))||
            (row.exchange()!=null&&!key.startsWith(row.exchange()+"_EQ|"))||
            (row.isin()!=null&&!expected.equals(explicit))||
            (embedded!=null&&!expected.equals(embedded))||
            (embedded==null&&!expected.equals(explicit)))
            throw new BadRequestException("IPO listing identity does not match.");
    }
    public void lockCatalog(){lock(db);}
    /** Compare the managed snapshot to current database values before writing provider prices.
     * Caller takes the catalog mutex before any stock row locks. No provider I/O follows this check.
     */
    public java.util.Set<Long> changedQuoteSnapshots(java.util.List<com.example.investsmart.entity.Stock> stocks){
        record QuoteRow(long id,String symbol,String key,String exchange,String isin,java.math.BigDecimal price,
            java.math.BigDecimal previous,java.math.BigDecimal high,java.math.BigDecimal low,java.time.LocalDateTime updated){}
        var changed=new java.util.HashSet<Long>();
        var ids=stocks.stream().map(com.example.investsmart.entity.Stock::getId).filter(Objects::nonNull).distinct().sorted().toList();
        var current=new java.util.HashMap<Long,QuoteRow>();
        final int batchSize=500;
        for(int offset=0;offset<ids.size();offset+=batchSize){
            var batch=ids.subList(offset,Math.min(offset+batchSize,ids.size()));
            String placeholders=String.join(",",java.util.Collections.nCopies(batch.size(),"?"));
            var rows=db.query("SELECT id,symbol,instrument_key,exchange,isin,current_price,previous_close,day_high,day_low,market_data_updated_at FROM stocks WHERE id IN ("+placeholders+") ORDER BY id FOR UPDATE",
                (rs,n)->{
                    String key=rs.getString(3),exchange=rs.getString(4),isin=rs.getString(5);
                    if(exchange==null)exchange=key!=null&&key.startsWith("BSE_")?"BSE":"NSE";
                    if(isin==null&&key!=null&&key.startsWith("NSE_EQ|"))isin=key.substring(7);
                    return new QuoteRow(rs.getLong(1),rs.getString(2),key,exchange,isin,rs.getBigDecimal(6),rs.getBigDecimal(7),rs.getBigDecimal(8),rs.getBigDecimal(9),
                        rs.getObject(10,java.time.LocalDateTime.class));
                },batch.toArray());
            for(var row:rows)current.put(row.id(),row);
        }
        for(var stock:stocks){
            var row=current.get(stock.getId());
            if(row==null||!Objects.equals(row.symbol(),stock.getSymbol())||!Objects.equals(row.key(),stock.getInstrumentKey())||
                !Objects.equals(row.exchange(),stock.getExchange())||!Objects.equals(row.isin(),stock.getIsin())||
                !samePrice(row.price(),stock.getCurrentPrice())||!samePrice(row.previous(),stock.getPreviousClose())||
                !samePrice(row.high(),stock.getDayHigh())||!samePrice(row.low(),stock.getDayLow())||
                !Objects.equals(row.updated(),stock.getMarketDataUpdatedAt()))
                changed.add(stock.getId());
        }
        return changed;
    }
    private static boolean samePrice(java.math.BigDecimal a,java.math.BigDecimal b){
        return a==null?b==null:b!=null&&a.compareTo(b)==0;
    }
    /** Recheck the exact persisted legacy identity after all provider I/O, using a current locking read. */
    public void requireAliasAttachment(Long stockId,String symbol,String oldKey,String oldIsin,String key,String isin){
        if(oldKey!=null || (oldIsin!=null && !Objects.equals(canonical(oldIsin),canonical(isin))))
            throw new BadRequestException("Conflicting legacy listing identity.");
        requireCatalogWrite(key,isin);
        record Existing(String symbol,String key,String isin){}
        var rows=db.query("SELECT symbol,instrument_key,isin FROM stocks WHERE id=? FOR UPDATE",
            (rs,n)->new Existing(rs.getString(1),rs.getString(2),rs.getString(3)),stockId);
        if(rows.size()!=1||!Objects.equals(rows.getFirst(),new Existing(symbol,oldKey,oldIsin)))
            throw new BadRequestException("Legacy listing changed during quote lookup.");
        if(!db.queryForList("SELECT id FROM stocks WHERE instrument_key=? AND id<>? LIMIT 1 FOR UPDATE",Long.class,key,stockId).isEmpty())
            throw new BadRequestException("Listing already belongs to another stock.");
    }
    /** Verify the existing explicit identity with a current locking read before reimport. */
    public void requireExistingCatalogIdentity(long stockId,String key,String exchange,String isin){
        record Existing(String key,String exchange,String isin){}
        var rows=db.query("SELECT instrument_key,exchange,isin FROM stocks WHERE id=? FOR UPDATE",
            (rs,n)->new Existing(rs.getString(1),rs.getString(2),rs.getString(3)),stockId);
        if(rows.size()!=1)throw new BadRequestException("Saved listing no longer exists.");
        var row=rows.getFirst();
        String expected=canonical(isin),embedded=keyIsin(key);
        if(expected==null||!Objects.equals(key,row.key())||
            (embedded!=null&&!embedded.equals(expected))||
            (row.exchange()!=null&&!Objects.equals(exchange,row.exchange()))||
            (row.isin()!=null&&!expected.equals(canonical(row.isin()))))
            throw new BadRequestException("Conflicting saved listing identity.");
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
    /** Verify a persisted deliverable under the identity mutex using a current locking read.
     * Existing covered-call disposals can proceed without creating new listed/legacy overlap.
     */
    public static boolean currentDeliverable(JdbcTemplate db,long stockId,String key,String exchange){
        record Listing(String key,String exchange,String isin){}
        var rows=db.query("SELECT instrument_key,exchange,isin FROM stocks WHERE id=? FOR UPDATE",
            (rs,n)->new Listing(rs.getString(1),rs.getString(2),rs.getString(3)),stockId);
        if(rows.size()!=1||key==null||!key.equals(rows.getFirst().key()))return false;
        var row=rows.getFirst();
        String storedExchange=row.exchange()==null?(key.startsWith("BSE_")?"BSE":"NSE"):row.exchange();
        if(!exchange.equals(storedExchange))return false;
        String embedded=keyIsin(key),explicit=canonical(row.isin());
        return embedded==null||row.isin()==null||embedded.equals(explicit);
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
