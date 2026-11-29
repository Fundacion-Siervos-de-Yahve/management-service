-- Products reference supplier and category directly; supplier_categories, sku and numeric batch ids go away.
ALTER TABLE products
    ADD COLUMN supplier_id BIGINT NULL,
    ADD COLUMN category_id BIGINT NULL;

UPDATE products p
    JOIN supplier_categories sc ON sc.id = p.supplier_category_id
SET p.supplier_id = sc.supplier_id,
    p.category_id = sc.category_id;

ALTER TABLE products
    DROP FOREIGN KEY fk_products_supplier_category_id;

ALTER TABLE products
    DROP INDEX uk_products_group_variant,
    DROP COLUMN supplier_category_id,
    DROP COLUMN sku,
    MODIFY COLUMN supplier_id BIGINT NOT NULL,
    MODIFY COLUMN category_id BIGINT NOT NULL,
    ADD CONSTRAINT fk_products_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT,
    ADD CONSTRAINT uk_products_supplier_code_variant UNIQUE (supplier_id, code, variant_key);

DROP TABLE supplier_categories;

-- batch_id becomes a UUID (old numeric values are meaningless, so they are discarded)
UPDATE product_price_history SET batch_id = NULL;
ALTER TABLE product_price_history
    DROP INDEX idx_price_history_batch,
    MODIFY COLUMN batch_id CHAR(36) NULL,
    ADD INDEX idx_price_history_batch (batch_id);
