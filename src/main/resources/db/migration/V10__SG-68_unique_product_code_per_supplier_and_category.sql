-- The article number is now sequential per supplier AND category (full code = supplier + category + number),
-- so the uniqueness of the (code, variant) pair moves from the supplier to the supplier + category.
-- The index is replaced in a single statement because the foreign key on supplier_id needs an index starting with it.
ALTER TABLE products
    DROP INDEX uk_products_supplier_code_variant,
    ADD CONSTRAINT uk_products_supplier_category_code_variant UNIQUE (supplier_id, category_id, code, variant_key);
