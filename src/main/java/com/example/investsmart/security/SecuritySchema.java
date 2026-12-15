package com.example.investsmart.security;

import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

/** Local/test convenience only. Managed deployments apply the versioned migration explicitly. */
@Component
public class SecuritySchema {
    public SecuritySchema(DataSource dataSource,@Value("${investsmart.security.initialize-schema:true}") boolean initialize) {
        if(initialize){new ResourceDatabasePopulator(new ClassPathResource("db/security-schema.sql")).execute(dataSource);ensureColumn(dataSource,"auth_sessions","factor_completed","BOOLEAN NOT NULL DEFAULT FALSE");ensureColumn(dataSource,"auth_sessions","last_activity_at","TIMESTAMP NULL");var db=new org.springframework.jdbc.core.JdbcTemplate(dataSource);if(ensureColumn(dataSource,"paper_futures_marks","decision_sha256","VARCHAR(64) NULL"))db.update("UPDATE paper_futures_marks SET decision_sha256=(SELECT d.evidence_sha256 FROM paper_futures_decisions d WHERE d.position_id=paper_futures_marks.position_id AND d.user_id=paper_futures_marks.user_id AND d.session_date=paper_futures_marks.mark_date) WHERE EXISTS (SELECT 1 FROM paper_futures_decisions d WHERE d.position_id=paper_futures_marks.position_id AND d.user_id=paper_futures_marks.user_id AND d.session_date=paper_futures_marks.mark_date)");if(ensureColumn(dataSource,"paper_futures_closures","decision_sha256","VARCHAR(64) NULL"))db.update("UPDATE paper_futures_closures SET decision_sha256=(SELECT d.evidence_sha256 FROM paper_futures_decisions d WHERE d.position_id=paper_futures_closures.position_id AND d.user_id=paper_futures_closures.user_id AND d.session_date=paper_futures_closures.close_date) WHERE EXISTS (SELECT 1 FROM paper_futures_decisions d WHERE d.position_id=paper_futures_closures.position_id AND d.user_id=paper_futures_closures.user_id AND d.session_date=paper_futures_closures.close_date)");ensureListedOrigin(dataSource);ensureListedSales(dataSource);ensureSipLink(dataSource);ensureColumn(dataSource,"paper_tickets","original_validity","VARCHAR(8) NULL");ensureColumn(dataSource,"option_orders","expiry_close_basis","VARCHAR(128) NULL");ensureColumn(dataSource,"option_orders","expiry_cost_basis","DECIMAL(19,2) NULL");db.update("UPDATE auth_sessions SET last_activity_at=created_at WHERE last_activity_at IS NULL");}
        else { var db=new org.springframework.jdbc.core.JdbcTemplate(dataSource);for(String table:java.util.List.of("auth_sessions","phone_credentials","phone_actions","phone_sessions","auth_actions","passkey_credentials","passkey_challenges","trusted_device_locks","admin_credentials","owner_admin","security_events","security_alerts","admin_audit","security_mutex","equity_pending_orders","option_positions","option_orders","mail_outbox","mail_action_links","mail_delivery_failures","admin_balance_adjustments","admin_listing_overrides","admin_runtime_health","paper_tickets","paper_fills","paper_financing","paper_finance_events","settlement_calendar_versions","settlement_calendar_days","settlement_calendar_active","settlement_calendar_audit","settlement_calendar_mutex","settlement_accounts","settlement_obligations","settlement_lots","settlement_allocations","settlement_journal","settlement_allocation_events","settlement_lot_events","settlement_dependencies","settlement_checks","paper_intraday_positions","paper_intraday_events","paper_baskets","paper_basket_legs","paper_price_alerts","paper_price_alert_history","paper_futures_positions","paper_secured_option_assignments","paper_secured_option_expiries","paper_secured_option_closures","paper_covered_call_openings","paper_secured_put_openings","paper_share_collateral","paper_futures_marks","paper_futures_closures","paper_futures_decisions","paper_fund_executions","paper_sip_schedules","paper_listed_executions","paper_listed_identity_mutex","paper_listed_pending","paper_listed_sale_reservations","paper_sip_occurrences","paper_amo_queue"))db.queryForList("SELECT * FROM "+table+" WHERE 1=0");db.queryForList("SELECT pending_id FROM paper_listed_executions WHERE 1=0");db.queryForList("SELECT side_code FROM paper_listed_pending WHERE 1=0");db.queryForList("SELECT factor_completed FROM auth_sessions WHERE 1=0");db.queryForList("SELECT decision_sha256 FROM paper_futures_marks WHERE 1=0");db.queryForList("SELECT decision_sha256 FROM paper_futures_closures WHERE 1=0");db.queryForList("SELECT original_validity FROM paper_tickets WHERE 1=0");db.queryForList("SELECT expiry_close_basis,expiry_cost_basis FROM option_orders WHERE 1=0"); }
    }
    private void ensureListedOrigin(DataSource source){
        if(ensureColumn(source,"paper_listed_executions","pending_id","VARCHAR(36) NULL")){
            var db=new org.springframework.jdbc.core.JdbcTemplate(source);
            db.update("""
                UPDATE paper_listed_executions SET pending_id=id
WHERE side_code='BUY' AND EXISTS (
 SELECT 1 FROM paper_listed_pending p WHERE p.id=paper_listed_executions.id
 AND p.user_id=paper_listed_executions.user_id AND p.request_id=paper_listed_executions.request_id
 AND p.execution_id=paper_listed_executions.execution_id AND p.status='POSTED'
)
                """);
            db.execute("ALTER TABLE paper_listed_executions ADD CONSTRAINT ck_listed_pending_origin CHECK(pending_id IS NULL OR (pending_id=id AND side_code='BUY'))");
        }
    }
    private void ensureListedSales(DataSource source){
        if(ensureColumn(source,"paper_listed_pending","side_code","VARCHAR(4) NOT NULL DEFAULT 'BUY'")){
            var db=new org.springframework.jdbc.core.JdbcTemplate(source);
            String drop;
            try(var c=source.getConnection()){
                drop=c.getMetaData().getDatabaseProductName().toLowerCase(java.util.Locale.ROOT).contains("mysql")?" DROP CHECK ":" DROP CONSTRAINT ";
            }catch(java.sql.SQLException e){throw new IllegalStateException("Could not inspect listed sale schema.",e);}
            db.execute("ALTER TABLE paper_listed_pending"+drop+"ck_listed_pending_cash");
            db.execute("ALTER TABLE paper_listed_pending ADD CONSTRAINT ck_listed_pending_cash CHECK(price>0 AND price<=10000000 AND fees>=0 AND cash>0 AND ((side_code='BUY' AND cash=price*units+fees) OR (side_code='SELL' AND cash=price*units-fees)))");
            db.execute("ALTER TABLE paper_listed_executions"+drop+"ck_listed_pending_origin");
            db.execute("ALTER TABLE paper_listed_executions ADD CONSTRAINT ck_listed_pending_origin CHECK(pending_id IS NULL OR pending_id=id)");
        }
    }
    private void ensureSipLink(DataSource source){
        try(var c=source.getConnection()){
            var meta=c.getMetaData();boolean unique=false,linked=false;
            for(String table:java.util.List.of("paper_fund_executions","PAPER_FUND_EXECUTIONS"))
                try(var rows=meta.getIndexInfo(c.getCatalog(),null,table,true,false)){
                    while(rows.next()){String name=rows.getString("INDEX_NAME");if(name!=null&&name.toLowerCase(java.util.Locale.ROOT).startsWith("uq_fund_sip_identity"))unique=true;}
                }
            for(String table:java.util.List.of("paper_sip_occurrences","PAPER_SIP_OCCURRENCES"))
                try(var rows=meta.getImportedKeys(c.getCatalog(),null,table)){
                    while(rows.next())if("fk_sip_fund_owner".equalsIgnoreCase(rows.getString("FK_NAME")))linked=true;
                }
            try(var statement=c.createStatement()){
                if(!unique&&!linked)statement.execute("ALTER TABLE paper_fund_executions ADD CONSTRAINT uq_fund_sip_identity UNIQUE(id,user_id,request_id)");
                if(!linked)statement.execute("ALTER TABLE paper_sip_occurrences ADD CONSTRAINT fk_sip_fund_owner FOREIGN KEY(fund_id,user_id,request_id) REFERENCES paper_fund_executions(id,user_id,request_id)");
            }
        }catch(java.sql.SQLException failure){throw new IllegalStateException("Could not ensure local SIP fund ownership link.",failure);}
    }
    private boolean ensureColumn(DataSource dataSource,String table,String column,String definition){try(var connection=dataSource.getConnection()){var metadata=connection.getMetaData();for(String tableName:java.util.List.of(table,table.toUpperCase(java.util.Locale.ROOT)))for(String columnName:java.util.List.of(column,column.toUpperCase(java.util.Locale.ROOT)))try(var columns=metadata.getColumns(connection.getCatalog(),null,tableName,columnName)){if(columns.next())return false;}try(var statement=connection.createStatement()){statement.execute("ALTER TABLE "+table+" ADD COLUMN "+column+" "+definition);return true;}}catch(java.sql.SQLException failure){throw new IllegalStateException("Could not ensure Admin V2 schema column "+table+"."+column,failure);}}
}
