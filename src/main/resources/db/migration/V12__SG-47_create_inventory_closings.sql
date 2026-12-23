-- A closing is a snapshot of the stock and value at the end of a month. It is never edited.
CREATE TABLE inventory_closings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    period CHAR(7) NOT NULL,
    closing_date DATE NOT NULL,
    closed_at DATETIME(6) NOT NULL,
    automatic BOOLEAN NOT NULL,
    total_quantity BIGINT NOT NULL,
    total_value DECIMAL(14, 2) NOT NULL,
    CONSTRAINT uk_closings_period UNIQUE (period)
);

-- Lines copy the article data so later changes do not alter the snapshot.
CREATE TABLE inventory_closing_lines (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    closing_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    supplier_code VARCHAR(20) NOT NULL,
    supplier_name VARCHAR(150) NOT NULL,
    full_code VARCHAR(60) NOT NULL,
    name VARCHAR(150) NOT NULL,
    variant VARCHAR(150) NULL,
    acquisition_type VARCHAR(30) NOT NULL,
    quantity BIGINT NOT NULL,
    total_value DECIMAL(14, 2) NOT NULL,
    CONSTRAINT fk_closing_lines_closing FOREIGN KEY (closing_id) REFERENCES inventory_closings (id) ON DELETE CASCADE,
    CONSTRAINT fk_closing_lines_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE RESTRICT
);
