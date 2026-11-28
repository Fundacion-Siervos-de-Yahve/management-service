-- V3__SG-27_refactor_catalog_keys_to_surrogate_ids.sql

-- =========================================================================
-- 1. REMOVE EXISTING FOREIGN KEY CONSTRAINTS (To allow structural changes)
-- =========================================================================
ALTER TABLE supplier_categories
DROP FOREIGN KEY fk_supplier_categories_supplier,
    DROP FOREIGN KEY fk_supplier_categories_category;


-- =========================================================================
-- 2. REFACTOR 'suppliers' TABLE
-- =========================================================================
ALTER TABLE suppliers
DROP PRIMARY KEY,
    ADD COLUMN id BIGINT AUTO_INCREMENT PRIMARY KEY FIRST,
    ADD UNIQUE KEY uk_suppliers_code (code);


ALTER TABLE categories
DROP PRIMARY KEY,
    ADD COLUMN id BIGINT AUTO_INCREMENT PRIMARY KEY FIRST,
    ADD UNIQUE KEY uk_categories_code (code);


-- Add new numeric ID columns matching the new surrogate keys
ALTER TABLE supplier_categories
    ADD COLUMN supplier_id BIGINT AFTER supplier_code,
    ADD COLUMN category_id BIGINT AFTER category_code;

-- Data Migration: Map current natural string codes to the newly generated sequential IDs
UPDATE supplier_categories sc
    JOIN suppliers s ON sc.supplier_code = s.code
    JOIN categories c ON sc.category_code = c.code
    SET sc.supplier_id = s.id,
        sc.category_id = c.id;

-- Enforce NOT NULL constraints now that data is safely migrated
ALTER TABLE supplier_categories
    MODIFY COLUMN supplier_id BIGINT NOT NULL,
    MODIFY COLUMN category_id BIGINT NOT NULL;

-- Drop old composite primary key, set new surrogate-based primary key, and drop deprecated columns
ALTER TABLE supplier_categories
DROP PRIMARY KEY,
    ADD PRIMARY KEY (supplier_id, category_id),
    DROP COLUMN supplier_code,
    DROP COLUMN category_code;


ALTER TABLE supplier_categories
    ADD CONSTRAINT fk_supplier_categories_supplier
        FOREIGN KEY (supplier_id) REFERENCES suppliers (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_supplier_categories_category
        FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT;
