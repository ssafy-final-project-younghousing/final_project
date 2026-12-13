-- Feature 3 · 계약·이력·입주 체크·알림 (lease-erd.md 0.2.0)
-- 버전 번호: Feature 1·2는 V1~, Feature 3은 V100~, Feature 4는 V200~ 를 쓴다.
-- lease.home_id는 Feature 1 home_card.id를 가리키는 논리 참조다 (물리 FK 없음, DEC-48).

CREATE TABLE lease (
  lease_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  home_id BIGINT UNSIGNED NOT NULL,
  revision INT UNSIGNED NOT NULL DEFAULT 0,
  idempotency_key VARCHAR(80) NULL,
  request_hash CHAR(64) NULL,
  deleted_at DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (lease_id),
  UNIQUE KEY uk_lease_idem (home_id, idempotency_key),
  KEY ix_lease_home_active (home_id, deleted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE lease_version (
  lease_version_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  lease_id BIGINT UNSIGNED NOT NULL,
  version_no INT UNSIGNED NOT NULL,
  deposit BIGINT UNSIGNED NOT NULL,
  monthly_rent BIGINT UNSIGNED NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (lease_version_id),
  UNIQUE KEY uk_lease_version_no (lease_id, version_no),
  CONSTRAINT fk_lease_version_lease FOREIGN KEY (lease_id) REFERENCES lease (lease_id),
  CONSTRAINT ck_lease_version_period CHECK (end_date > start_date),
  CONSTRAINT ck_lease_version_no CHECK (version_no >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE move_in_check (
  check_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  lease_id BIGINT UNSIGNED NOT NULL,
  check_type VARCHAR(30) NOT NULL,
  confirmed_date DATE NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (check_id),
  UNIQUE KEY uk_move_in_check_type (lease_id, check_type),
  CONSTRAINT fk_move_in_check_lease FOREIGN KEY (lease_id) REFERENCES lease (lease_id),
  CONSTRAINT ck_move_in_check_type CHECK (check_type IN ('MOVE_IN_REPORT', 'FIXED_DATE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3순위 · 알림 등록은 OQ-07(시점·채널) 합의 후. 지금은 삭제·갱신 때 대기 알림 취소만 쓴다.
CREATE TABLE reminder (
  reminder_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  lease_version_id BIGINT UNSIGNED NOT NULL,
  due_at DATETIME(6) NOT NULL,
  status VARCHAR(10) NOT NULL DEFAULT 'PENDING',
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (reminder_id),
  KEY ix_reminder_due (status, due_at),
  CONSTRAINT fk_reminder_version FOREIGN KEY (lease_version_id) REFERENCES lease_version (lease_version_id),
  CONSTRAINT ck_reminder_status CHECK (status IN ('PENDING', 'SENT', 'CANCELED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
