-- Feature 4 · 보증금 반환 기록 (consultation-erd.md 0.2.0)
-- Feature 3 계약 상세(B-03)가 반환 내역·미반환액을 읽으므로 계약 테이블과 함께 먼저 만든다.
-- request_key에는 Idempotency-Key 헤더 값을 저장한다 (DEC-43).

CREATE TABLE refund (
  refund_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  lease_id BIGINT UNSIGNED NOT NULL,
  amount BIGINT UNSIGNED NOT NULL,
  paid_on DATE NOT NULL,
  request_key VARCHAR(80) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (refund_id),
  UNIQUE KEY uk_refund_request (lease_id, request_key),
  CONSTRAINT fk_refund_lease FOREIGN KEY (lease_id) REFERENCES lease (lease_id),
  CONSTRAINT ck_refund_amount CHECK (amount > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
