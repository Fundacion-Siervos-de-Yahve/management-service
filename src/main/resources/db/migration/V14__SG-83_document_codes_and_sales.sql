CREATE TABLE document_sequences (
    prefix VARCHAR(3) NOT NULL,
    sequence_year INT NOT NULL,
    last_number INT NOT NULL,
    PRIMARY KEY (prefix, sequence_year)
);

ALTER TABLE inventory_movements ADD COLUMN document_code VARCHAR(20) NULL;

-- Existing movements get one code each, in the order they were recorded.
UPDATE inventory_movements m
    JOIN (SELECT id, ROW_NUMBER() OVER (PARTITION BY direction, YEAR(movement_date) ORDER BY id) AS n
          FROM inventory_movements) x ON x.id = m.id
SET m.document_code = CONCAT(IF(m.direction = 'IN', 'IMC ', 'EMC '), DATE_FORMAT(m.movement_date, '%y'), '-',
                             IF(x.n < 1000, LPAD(x.n, 3, '0'), x.n));

INSERT INTO document_sequences (prefix, sequence_year, last_number)
SELECT IF(direction = 'IN', 'IMC', 'EMC'), YEAR(movement_date), COUNT(*)
FROM inventory_movements
GROUP BY IF(direction = 'IN', 'IMC', 'EMC'), YEAR(movement_date);

CREATE TABLE sales (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    number INT NOT NULL,
    sale_date DATE NOT NULL,
    customer_id BIGINT NOT NULL,
    status VARCHAR(12) NOT NULL,
    subtotal DECIMAL(12, 2) NOT NULL,
    transport DECIMAL(12, 2) NOT NULL,
    other_amount DECIMAL(12, 2) NOT NULL,
    donation DECIMAL(12, 2) NOT NULL,
    total DECIMAL(12, 2) NOT NULL,
    notes VARCHAR(500) NULL,
    cancelled_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_sales_number UNIQUE (number),
    CONSTRAINT fk_sales_customer FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE RESTRICT
);

CREATE TABLE sale_lines (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sale_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    full_code VARCHAR(60) NOT NULL,
    name VARCHAR(150) NOT NULL,
    variant VARCHAR(150) NULL,
    acquisition_type VARCHAR(30) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(10, 2) NOT NULL,
    unit_cost DECIMAL(10, 2) NULL,
    total DECIMAL(12, 2) NOT NULL,
    CONSTRAINT fk_sale_lines_sale FOREIGN KEY (sale_id) REFERENCES sales (id) ON DELETE CASCADE,
    CONSTRAINT fk_sale_lines_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE RESTRICT
);
