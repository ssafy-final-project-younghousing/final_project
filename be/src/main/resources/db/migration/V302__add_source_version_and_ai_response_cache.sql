ALTER TABLE housing_support_catalog ADD COLUMN content_hash CHAR(64) NULL;
CREATE TABLE housing_ai_response (
 id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT UNSIGNED NOT NULL,
 feature VARCHAR(20) NOT NULL,
 resource_id BIGINT UNSIGNED NOT NULL,
 idempotency_key VARCHAR(80) NOT NULL,
 request_hash CHAR(64) NOT NULL,
 payload JSON NOT NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 UNIQUE KEY uk_housing_ai_idem(user_id,feature,idempotency_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
