-- V5__SG-30_update_products_and_create_price_history.sql

-- =========================================================================
-- 1. ADJUST 'products' TABLE TO MATCH ENTITY
-- =========================================================================

-- Drop old unique constraints on code and quito_code (since variants share them)
ALTER TABLE products
    DROP INDEX uk_products_code,
    DROP INDEX uk_products_quito_code;

-- Add new columns (sku, variant, current_cost_price, utility)
ALTER TABLE products
    ADD COLUMN sku VARCHAR(20) NOT NULL AFTER quito_code,
    ADD COLUMN variant VARCHAR(150) NULL AFTER name,
    ADD COLUMN current_cost_price DECIMAL(10, 2) NOT NULL AFTER current_sale_price,
    ADD COLUMN utility DECIMAL(10, 2) NOT NULL AFTER current_cost_price,
    ADD UNIQUE KEY uk_products_sku (sku);

-- Align column lengths, nullability, and ENUM -> VARCHAR for JPA compatibility
ALTER TABLE products
    MODIFY COLUMN code VARCHAR(20) NOT NULL,
    MODIFY COLUMN quito_code VARCHAR(20) NULL,
    MODIFY COLUMN current_sale_price DECIMAL(10, 2) NOT NULL,
    MODIFY COLUMN acquisition_type VARCHAR(30) NOT NULL;

-- Make supplier_category_id nullable (matches @JoinColumn without nullable = false)
ALTER TABLE products
    DROP FOREIGN KEY fk_products_supplier_category_id;

ALTER TABLE products
    MODIFY COLUMN supplier_category_id BIGINT NULL;

ALTER TABLE products
    ADD CONSTRAINT fk_products_supplier_category_id
    FOREIGN KEY (supplier_category_id) REFERENCES supplier_categories (id) ON DELETE RESTRICT;

-- =========================================================================
-- 2. CREATE 'product_price_history' TABLE
-- =========================================================================

CREATE TABLE IF NOT EXISTS product_price_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    previous_price DECIMAL(10, 2) NOT NULL,
    new_price DECIMAL(10, 2) NOT NULL,
    previous_cost DECIMAL(10, 2) NOT NULL,
    new_cost DECIMAL(10, 2) NOT NULL,
    utility DECIMAL(10, 2) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    batch_id BIGINT NULL,

    KEY idx_price_history_product (product_id),
    KEY idx_price_history_batch (batch_id),
    CONSTRAINT fk_price_history_product
    FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
);
