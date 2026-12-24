ALTER TABLE sale_returns
    ADD COLUMN refund_method VARCHAR(10) NULL,
    ADD COLUMN bank_account_id BIGINT NULL,
    ADD CONSTRAINT fk_returns_account FOREIGN KEY (bank_account_id) REFERENCES bank_accounts (id) ON DELETE RESTRICT;

ALTER TABLE sales
    ADD COLUMN cancel_refund DECIMAL(12, 2) NULL,
    ADD COLUMN cancel_refund_method VARCHAR(10) NULL,
    ADD COLUMN cancel_refund_account_id BIGINT NULL,
    ADD CONSTRAINT fk_sales_refund_account FOREIGN KEY (cancel_refund_account_id) REFERENCES bank_accounts (id) ON DELETE RESTRICT;

-- Money already taken back with earlier cancellations and returns is assumed to have left as cash.
UPDATE sale_returns SET refund_method = 'CASH' WHERE refund > 0;

UPDATE sales s
SET cancel_refund = (SELECT COALESCE(SUM(p.amount), 0) FROM sale_payments p WHERE p.sale_id = s.id),
    cancel_refund_method = 'CASH'
WHERE s.status = 'CANCELLED';
