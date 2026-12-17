-- Feature 4 · 상담·분석·인용 (consultation-erd.md 0.2.0)
-- 생성 순서는 FK 방향을 따른다: consultation_case → source_chunk → ai_analysis → analysis_citation

CREATE TABLE consultation_case (
  case_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  lease_id BIGINT UNSIGNED NOT NULL,
  status VARCHAR(20) NOT NULL,
  revision INT UNSIGNED NOT NULL DEFAULT 0,
  facts JSON NOT NULL,
  failure_code VARCHAR(40) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (case_id),
  KEY ix_consultation_lease (lease_id, created_at),
  KEY ix_consultation_status (status, updated_at),
  CONSTRAINT fk_consultation_lease FOREIGN KEY (lease_id) REFERENCES lease (lease_id),
  CONSTRAINT ck_consultation_status CHECK (status IN ('NEEDS_INFO', 'ANALYZING', 'COMPLETED', 'FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE source_chunk (
  chunk_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  source_type VARCHAR(20) NOT NULL,
  title VARCHAR(255) NOT NULL,
  source_version VARCHAR(40) NOT NULL,
  locator VARCHAR(100) NOT NULL,
  source_url VARCHAR(500) NOT NULL,
  content MEDIUMTEXT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (chunk_id),
  KEY ix_source_chunk_type (source_type, source_version),
  CONSTRAINT ck_source_chunk_type CHECK (source_type IN ('LAW', 'PRECEDENT', 'GUIDE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE ai_analysis (
  analysis_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  case_id BIGINT UNSIGNED NOT NULL,
  lease_version_id BIGINT UNSIGNED NOT NULL,
  case_revision INT UNSIGNED NOT NULL,
  input_snapshot JSON NOT NULL,
  result JSON NOT NULL,
  model_version VARCHAR(100) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (analysis_id),
  KEY ix_ai_analysis_case (case_id, created_at),
  CONSTRAINT fk_ai_analysis_case FOREIGN KEY (case_id) REFERENCES consultation_case (case_id),
  CONSTRAINT fk_ai_analysis_version FOREIGN KEY (lease_version_id) REFERENCES lease_version (lease_version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE analysis_citation (
  analysis_id BIGINT UNSIGNED NOT NULL,
  chunk_id BIGINT UNSIGNED NOT NULL,
  quoted_text TEXT NOT NULL,
  PRIMARY KEY (analysis_id, chunk_id),
  CONSTRAINT fk_citation_analysis FOREIGN KEY (analysis_id) REFERENCES ai_analysis (analysis_id),
  CONSTRAINT fk_citation_chunk FOREIGN KEY (chunk_id) REFERENCES source_chunk (chunk_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;