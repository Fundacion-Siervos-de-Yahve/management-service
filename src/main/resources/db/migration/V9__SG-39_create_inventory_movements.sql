CREATE TABLE inventory_movements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    direction VARCHAR(10) NOT NULL,
    reason VARCHAR(30) NOT NULL,
    quantity INT NOT NULL,
    movement_date DATE NOT NULL,
    reference VARCHAR(255) NULL,
    unit_cost DECIMAL(10, 2) NULL,
    acquisition_type VARCHAR(30) NOT NULL,
    related_movement_id BIGINT NULL,
    created_at DATETIME(6) NOT NULL,

    KEY idx_movements_product_date (product_id, movement_date, id),
    CONSTRAINT chk_movements_quantity_positive CHECK (quantity > 0),
    CONSTRAINT chk_movements_unit_cost_non_negative CHECK (unit_cost IS NULL OR unit_cost >= 0),
    CONSTRAINT fk_movements_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE RESTRICT,
    CONSTRAINT fk_movements_related FOREIGN KEY (related_movement_id) REFERENCES inventory_movements (id) ON DELETE RESTRICT
);
