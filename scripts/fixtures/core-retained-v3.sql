-- Synthetic retention evidence only. Never run against an operator database.
-- One fund purchase and its exact posted SIP linkage; one pending listed purchase.
INSERT INTO paper_fund_executions(id,user_id,request_id,execution_id,scheme,action_code,requested_amount,units,unit_scale,nav_price,gross,fees,cash,unused_budget,nav_date,settlement_date,nav_version,terms_version,execution_version,cash_rounding,nav_published_at,posted_at,applied_at)
VALUES('retained-fund',91002,'retained-sip-request','retained-fund-execution','SYNTHETIC-FUND','PURCHASE',100,4,6,25,100,0,100,0,'2026-11-01','2026-11-02','synthetic-nav','synthetic-terms','synthetic-execution','HALF_UP','2026-11-01 10:00:00','2026-11-02 10:00:00','2026-11-02 10:00:00');
INSERT INTO paper_sip_schedules(id,user_id,scheme,amount,revision,active,next_due,created_at,updated_at)
VALUES('retained-sip',91002,'SYNTHETIC-FUND',100,0,TRUE,'2026-12-01','2026-11-01 09:00:00','2026-11-02 10:00:00');
INSERT INTO paper_sip_occurrences(schedule_id,user_id,due_date,revision,scheme,amount,request_id,nav_date,next_due,review_version,status,fund_id,created_at,updated_at)
VALUES('retained-sip',91002,'2026-11-01',0,'SYNTHETIC-FUND',100,'retained-sip-request','2026-11-01','2026-12-01','synthetic-review','POSTED','retained-fund','2026-11-01 09:00:00','2026-11-02 10:00:00');
INSERT INTO paper_listed_pending(id,user_id,request_id,execution_id,product,instrument_key,isin,units,lot_size,max_units,basis,price,fees,cash,trade_date,settlement_date,terms_version,execution_version,calendar_version,executed_at,created_at,updated_at,status,side_code)
VALUES('retained-etf',91002,'retained-etf-request','retained-etf-execution','ETF','NSE_EQ|INE000000001','INE000000001',2,1,100,'INR_PER_UNIT',5,0,10,'2026-11-01','2026-11-02','synthetic-terms','synthetic-execution','synthetic-calendar','2026-11-01 10:00:00','2026-11-01 10:00:00','2026-11-01 10:00:00','PENDING','BUY');
