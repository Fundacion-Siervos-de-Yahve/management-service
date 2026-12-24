-- The file of a receipt now lives in a folder; the database keeps only where. The old payment_receipts
-- table is emptied by the application, which moves each file to the folder when it starts.
ALTER TABLE sale_payments ADD COLUMN receipt_file VARCHAR(100) NULL;
