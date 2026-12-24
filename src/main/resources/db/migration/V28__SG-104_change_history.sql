CREATE TABLE change_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    entity_type VARCHAR(30) NOT NULL,
    entity_id BIGINT NOT NULL,
    entity_label VARCHAR(200) NOT NULL,
    field VARCHAR(60) NULL,
    old_value VARCHAR(500) NULL,
    new_value VARCHAR(500) NULL,
    changed_by VARCHAR(50) NULL,
    changed_at DATETIME(6) NOT NULL,
    INDEX idx_change_log_date (changed_at)
);
