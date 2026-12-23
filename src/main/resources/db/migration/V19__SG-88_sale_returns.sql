CREATE TABLE sale_returns (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sale_id BIGINT NOT NULL,
    return_date DATE NOT NULL,
    refund DECIMAL(12, 2) NOT NULL,
    returned_value DECIMAL(12, 2) NOT NULL,
    notes VARCHAR(500) NULL,
    CONSTRAINT fk_returns_sale FOREIGN KEY (sale_id) REFERENCES sales (id) ON DELETE CASCADE
);

ALTER TABLE sale_lines ADD COLUMN returned_quantity INT NOT NULL DEFAULT 0;
