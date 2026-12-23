CREATE TABLE proformas (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    number INT NOT NULL,
    proforma_year INT NOT NULL,
    proforma_date DATE NOT NULL,
    customer_id BIGINT NOT NULL,
    transport DECIMAL(12, 2) NOT NULL,
    other_amount DECIMAL(12, 2) NOT NULL,
    total DECIMAL(12, 2) NOT NULL,
    notes VARCHAR(500) NULL,
    sale_id BIGINT NULL,
    CONSTRAINT uk_proformas_number UNIQUE (proforma_year, number),
    CONSTRAINT fk_proformas_customer FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE RESTRICT,
    CONSTRAINT fk_proformas_sale FOREIGN KEY (sale_id) REFERENCES sales (id) ON DELETE SET NULL
);

CREATE TABLE proforma_lines (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    proforma_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    full_code VARCHAR(60) NOT NULL,
    name VARCHAR(150) NOT NULL,
    variant VARCHAR(150) NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(10, 2) NOT NULL,
    total DECIMAL(12, 2) NOT NULL,
    CONSTRAINT fk_proforma_lines_proforma FOREIGN KEY (proforma_id) REFERENCES proformas (id) ON DELETE CASCADE,
    CONSTRAINT fk_proforma_lines_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE RESTRICT
);
