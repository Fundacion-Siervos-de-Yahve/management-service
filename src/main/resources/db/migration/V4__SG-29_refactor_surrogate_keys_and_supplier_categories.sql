-- V4__SG-29_refactor_surrogate_keys_and_supplier_categories.sql

-- =========================================================================
-- 1. BREAK RELATIONSHIPS AND UNLINK TABLES FIRST
-- =========================================================================

-- Drop the foreign key from the 'products' table to unlock 'supplier_categories'
ALTER TABLE products
DROP FOREIGN KEY fk_products_supplier_category;

-- Drop the foreign keys on 'supplier_categories' pointing to 'suppliers' and 'categories'
-- to completely free up the primary key index
ALTER TABLE supplier_categories
DROP FOREIGN KEY fk_supplier_categories_supplier,
    DROP FOREIGN KEY fk_supplier_categories_category;


-- =========================================================================
-- 2. REFACTOR 'supplier_categories' TO SURROGATE KEY MODEL
-- =========================================================================

-- Now that all links are broken, we can safely drop the composite primary key
ALTER TABLE supplier_categories
DROP PRIMARY KEY;

-- Add the unique surrogate auto-increment ID as the new Primary Key
ALTER TABLE supplier_categories
    ADD COLUMN id BIGINT AUTO_INCREMENT PRIMARY KEY FIRST;

-- Restore uniqueness constraints on the business data columns
ALTER TABLE supplier_categories
    ADD UNIQUE KEY uk_supplier_id_category_id (supplier_id, category_id);


-- =========================================================================
-- 3. REBUILD ALL FOREIGN KEY CONSTRAINTS WITH THE SURROGATE MODEL
-- =========================================================================

-- Re-establish relationships for 'supplier_categories'
ALTER TABLE supplier_categories
    ADD CONSTRAINT fk_supplier_categories_supplier
        FOREIGN KEY (supplier_id) REFERENCES suppliers (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_supplier_categories_category
        FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT;

-- Add the new surrogate foreign key column to 'products' and link them
ALTER TABLE products
    ADD COLUMN supplier_category_id BIGINT NOT NULL AFTER acquisition_type,
    ADD CONSTRAINT fk_products_supplier_category_id
        FOREIGN KEY (supplier_category_id) REFERENCES supplier_categories (id) ON DELETE RESTRICT;

-- Cleanup the deprecated column from 'products' schema
ALTER TABLE products
DROP COLUMN supplier_category_code;
