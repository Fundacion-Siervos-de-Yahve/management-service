ALTER TABLE sale_lines ADD COLUMN supplier_paid_amount DECIMAL(12, 2) NULL;

UPDATE sale_lines SET supplier_paid_amount = (quantity - returned_quantity) * COALESCE(unit_cost, 0)
WHERE supplier_paid_date IS NOT NULL;

-- Credit with a supplier that was taken off a later payment.
CREATE TABLE supplier_credit_uses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    supplier_id BIGINT NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    use_date DATE NOT NULL,
    created_by VARCHAR(50) NULL,
    CONSTRAINT fk_credit_uses_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (id) ON DELETE RESTRICT
);
