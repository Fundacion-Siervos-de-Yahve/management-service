-- V6__SG-36_add_unique_product_variant.sql

-- A (supplier_category, code) group can hold only one product per variant label,
-- and only one product without variant. NULL/blank variants are mapped to '' so
-- that MySQL's "NULLs are never equal" rule does not bypass the constraint.
-- Comparison is case-insensitive through the table collation.
ALTER TABLE products
    ADD COLUMN variant_key VARCHAR(150) GENERATED ALWAYS AS (COALESCE(NULLIF(TRIM(variant), ''), '')) STORED,
    ADD CONSTRAINT uk_products_group_variant UNIQUE (supplier_category_id, code, variant_key);
