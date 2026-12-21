ALTER TABLE source_chunk
  ADD FULLTEXT INDEX ft_source_chunk_relevance (title, locator, content) WITH PARSER ngram;

CREATE TABLE consultation_exchange (
  exchange_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id BIGINT UNSIGNED NOT NULL,
  case_id BIGINT UNSIGNED NOT NULL,
  context_version CHAR(64) NOT NULL,
  request_key VARCHAR(80) NOT NULL,
  question TEXT NOT NULL,
  answer TEXT NOT NULL,
  citations JSON NOT NULL,
  model_version VARCHAR(100) NULL,
  status VARCHAR(40) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (exchange_id),
  UNIQUE KEY uq_consultation_request (user_id, case_id, request_key),
  KEY ix_consultation_context (user_id, case_id, context_version, exchange_id),
  CONSTRAINT fk_exchange_case FOREIGN KEY (case_id) REFERENCES consultation_case(case_id) ON DELETE CASCADE,
  CONSTRAINT ck_exchange_status CHECK (status IN ('ANSWERED', 'NO_RELEVANT_EVIDENCE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
