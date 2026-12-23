CREATE TABLE bank_accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(60) NOT NULL,
    number VARCHAR(30) NOT NULL,
    CONSTRAINT uk_bank_accounts_number UNIQUE (number)
);
INSERT INTO bank_accounts (name, number) VALUES ('Cuenta corriente', '2100177429'), ('Cuenta de ahorros', '3459342000');

CREATE TABLE sale_payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sale_id BIGINT NOT NULL,
    payment_date DATE NOT NULL,
    method VARCHAR(10) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    bank_account_id BIGINT NULL,
    reference_number VARCHAR(40) NULL,
    receipt_name VARCHAR(150) NULL,
    receipt_type VARCHAR(100) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT chk_payments_amount CHECK (amount > 0),
    CONSTRAINT fk_payments_sale FOREIGN KEY (sale_id) REFERENCES sales (id) ON DELETE CASCADE,
    CONSTRAINT fk_payments_account FOREIGN KEY (bank_account_id) REFERENCES bank_accounts (id) ON DELETE RESTRICT
);

-- The file lives apart so that listing payments never loads it.
CREATE TABLE payment_receipts (
    payment_id BIGINT PRIMARY KEY,
    content MEDIUMBLOB NOT NULL,
    CONSTRAINT fk_receipts_payment FOREIGN KEY (payment_id) REFERENCES sale_payments (id) ON DELETE CASCADE
);
