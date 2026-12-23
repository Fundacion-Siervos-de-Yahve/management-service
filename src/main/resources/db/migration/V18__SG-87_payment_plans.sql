-- Null while the units have not left the stock (a payment plan that is not paid in full).
ALTER TABLE sales ADD COLUMN delivered_at DATE NULL;
UPDATE sales SET delivered_at = sale_date;
