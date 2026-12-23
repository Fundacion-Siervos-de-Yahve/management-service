-- NULL means it was done by the system, or before users existed.
ALTER TABLE inventory_movements ADD COLUMN created_by VARCHAR(50) NULL;
ALTER TABLE inventory_closings ADD COLUMN created_by VARCHAR(50) NULL;
ALTER TABLE product_price_history ADD COLUMN created_by VARCHAR(50) NULL;
ALTER TABLE products ADD COLUMN created_by VARCHAR(50) NULL, ADD COLUMN updated_by VARCHAR(50) NULL;
ALTER TABLE sales ADD COLUMN created_by VARCHAR(50) NULL, ADD COLUMN cancelled_by VARCHAR(50) NULL;
ALTER TABLE sale_lines ADD COLUMN supplier_paid_by VARCHAR(50) NULL;
ALTER TABLE sale_payments ADD COLUMN created_by VARCHAR(50) NULL;
ALTER TABLE sale_returns ADD COLUMN created_by VARCHAR(50) NULL;
ALTER TABLE proformas ADD COLUMN created_by VARCHAR(50) NULL, ADD COLUMN updated_by VARCHAR(50) NULL;
