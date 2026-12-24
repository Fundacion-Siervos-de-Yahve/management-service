-- A line without article is a service written by hand, for example a restoration.
ALTER TABLE sale_lines
    MODIFY COLUMN product_id BIGINT NULL,
    MODIFY COLUMN acquisition_type VARCHAR(30) NULL;
