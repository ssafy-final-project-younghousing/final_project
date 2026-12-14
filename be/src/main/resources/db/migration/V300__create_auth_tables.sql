-- 공통 Auth · 사용자와 Refresh 토큰 (auth-erd.md 0.1.0)
-- 버전 번호: Feature 1·2는 V1~, Feature 3은 V100~, Feature 4는 V200~, 공통 Auth는 V300~ 를 쓴다.
-- 다른 테이블은 users.user_id를 논리 참조한다 (물리 FK는 같은 모듈의 refresh_token만).
-- refresh_token에는 토큰 원문이 아니라 SHA-256 해시만 저장한다.

CREATE TABLE users (
  user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  provider VARCHAR(20) NOT NULL,
  provider_user_id VARCHAR(64) NULL,
  nickname VARCHAR(50) NOT NULL,
  profile_image_url VARCHAR(500) NULL,
  last_login_at DATETIME(6) NOT NULL,
  deleted_at DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (user_id),
  UNIQUE KEY uk_users_provider (provider, provider_user_id),
  CONSTRAINT ck_users_provider CHECK (provider IN ('KAKAO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE refresh_token (
  token_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id BIGINT UNSIGNED NOT NULL,
  token_hash CHAR(64) NOT NULL,
  family_id CHAR(36) NOT NULL,
  expires_at DATETIME(6) NOT NULL,
  revoked_at DATETIME(6) NULL,
  replaced_by_token_id BIGINT UNSIGNED NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (token_id),
  UNIQUE KEY uk_refresh_token_hash (token_hash),
  KEY ix_refresh_token_user_active (user_id, revoked_at),
  KEY ix_refresh_token_expires (expires_at),
  CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES users(user_id),
  CONSTRAINT fk_refresh_token_replaced FOREIGN KEY (replaced_by_token_id) REFERENCES refresh_token(token_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
