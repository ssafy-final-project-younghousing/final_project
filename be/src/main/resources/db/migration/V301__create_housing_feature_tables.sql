-- Feature 1·2. Provider cache contains only verified, ingested source data; no demo seeds.
CREATE TABLE home_card (
 id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT UNSIGNED NOT NULL,
 payload JSON NOT NULL,
 request_hash CHAR(64) NOT NULL,
 idempotency_key VARCHAR(80) NOT NULL,
 created_at DATETIME(6) NOT NULL,
 updated_at DATETIME(6) NOT NULL,
 deleted_at DATETIME(6),
 UNIQUE KEY uk_home_user_idem(user_id,idempotency_key),
 KEY ix_home_owner(user_id,deleted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE housing_expense (
 id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
 home_card_id BIGINT UNSIGNED NOT NULL,
 user_id BIGINT UNSIGNED NOT NULL,
 payload JSON NOT NULL,
 request_hash CHAR(64) NOT NULL,
 idempotency_key VARCHAR(80) NOT NULL,
 UNIQUE KEY uk_expense_user_idem(user_id,idempotency_key),
 KEY ix_expense_home(home_card_id,user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE housing_source_cache (
 cache_key VARCHAR(200) NOT NULL PRIMARY KEY,
 payload JSON NOT NULL,
 source_url VARCHAR(2048) NOT NULL,
 checked_at DATETIME(6) NOT NULL,
 expires_at DATETIME(6)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE housing_profile (
 user_id BIGINT UNSIGNED NOT NULL PRIMARY KEY,
 payload JSON NOT NULL,
 updated_at DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE housing_support_catalog (
 id BIGINT UNSIGNED NOT NULL,
 kind VARCHAR(20) NOT NULL,
 version_id BIGINT UNSIGNED NOT NULL,
 title VARCHAR(500) NOT NULL,
 source VARCHAR(80) NOT NULL,
 region_sido VARCHAR(80),
 region_sigungu VARCHAR(80),
 list_payload JSON NOT NULL,
 detail_payload JSON NOT NULL,
 rules_payload JSON,
 source_url VARCHAR(2048) NOT NULL,
 checked_at DATETIME(6) NOT NULL,
 PRIMARY KEY(kind,id,version_id),
 KEY ix_support_kind(kind,title)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
