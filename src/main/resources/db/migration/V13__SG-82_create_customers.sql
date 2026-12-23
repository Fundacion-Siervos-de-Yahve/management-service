CREATE TABLE customers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code INT NOT NULL,
    name VARCHAR(150) NOT NULL,
    national_id VARCHAR(20) NULL,
    address VARCHAR(255) NULL,
    phone VARCHAR(30) NULL,
    mobile VARCHAR(30) NULL,
    email VARCHAR(150) NULL,
    CONSTRAINT uk_customers_code UNIQUE (code),
    CONSTRAINT uk_customers_national_id UNIQUE (national_id)
);
