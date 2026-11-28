-- V2__SG-27_create_product_catalog.sql

-- 1. Suppliers
CREATE TABLE IF NOT EXISTS suppliers (
    code VARCHAR(20) PRIMARY KEY,
    name VARCHAR(150) NOT NULL
);

-- 2. Shared categories
CREATE TABLE IF NOT EXISTS categories (
    code VARCHAR(20) PRIMARY KEY,
    name VARCHAR(100) NOT NULL
);

-- 3. Supplier-specific category codes
CREATE TABLE IF NOT EXISTS supplier_categories (
    supplier_code VARCHAR(20) NOT NULL,
    category_code VARCHAR(20) NOT NULL,
    supplier_category_code VARCHAR(40) NOT NULL,

    PRIMARY KEY (supplier_code, category_code),
    UNIQUE KEY uk_supplier_categories_code (supplier_category_code),

    CONSTRAINT fk_supplier_categories_supplier
    FOREIGN KEY (supplier_code)
    REFERENCES suppliers (code),

    CONSTRAINT fk_supplier_categories_category
    FOREIGN KEY (category_code)
    REFERENCES categories (code)
);

-- 4. Extend the products table created in V1
ALTER TABLE products
    ADD COLUMN code VARCHAR(50) NULL,
    ADD COLUMN quito_code VARCHAR(50) NULL,
    ADD COLUMN current_sale_price DECIMAL(10, 2) NULL,
    ADD COLUMN acquisition_type
        ENUM('QUITO', 'GYE_COMPRADA', 'GYE_CONSIGNACION') NULL,
    ADD COLUMN supplier_category_code VARCHAR(40) NULL,
    ADD UNIQUE KEY uk_products_code (code),
    ADD UNIQUE KEY uk_products_quito_code (quito_code),
    ADD KEY idx_products_name (name),
    ADD CONSTRAINT fk_products_supplier_category
        FOREIGN KEY (supplier_category_code)
        REFERENCES supplier_categories (supplier_category_code);
