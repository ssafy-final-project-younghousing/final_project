# Feature 4 ERD · 반환·상담·분석·인용 (MySQL 8.4)

| 항목 | 내용 |
|---|---|
| 상태 | `draft` |
| 버전 | `0.2.0` |
| 갱신일 | `2026-12-11` |
| 근거 | 원본 [`05-mysql-erd.html`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/05-mysql-erd.html), [`01-initial-feature-spec.pdf`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/01-initial-feature-spec.pdf) 4장, API 명세 [`feat3-feat4.yaml`](../../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml) (2026-12-11) |

개발자 B 원본의 10개 테이블 중 Feature 4 소유 5개다. 나머지(`lease`, `lease_version`, `move_in_check`, `reminder`)는 [Feature 3 ERD](../../feat3-lease-schedule/contracts/lease-erd.md)에 있다. MySQL DDL은 `WAVE-9` Flyway 마이그레이션에서 아래 초안을 기준으로 쓴다. 금액 컬럼은 원 단위(`DEC-40`), 소유권은 `lease`를 거쳐 `home_card.user_id`로 확인한다(`DEC-41`).

## 0.2.0 변경 요약 (2026-12-11)

API 명세 3단계(혼합 방식: 질문은 동기, 분석은 비동기)에 맞춰 보완했다. 타입·타임스탬프·CHECK 기준은 [Feature 3 ERD 0.2.0](../../feat3-lease-schedule/contracts/lease-erd.md)과 같다.

| 변경 | 이유 | 해소한 질문 |
|---|---|---|
| `consultation_case.status`, `failure_code` 추가 | 비동기 분석의 상태(`NEEDS_INFO`·`ANALYZING`·`COMPLETED`·`FAILED`)와 실패 사유 | `OQ-10`, `OQ-11` |
| `ai_analysis.model_version` 추가 | 원본 PRD 비기능 요구 "분석마다 모델 버전 보관" | `OQ-10` |
| `source_chunk.source_type`, `title` 추가 | 결과 화면의 근거 표시(법령/판례/안내, 조문명·사건번호) | `OQ-10` |
| `analysis_citation.quoted_text` 추가 | 답변이 인용한 구절. `source_chunk.content`의 일부와 일치할 때만 저장 (`DEC-32`) | |
| `refund.request_key`에 `Idempotency-Key` 헤더 값 저장 | 멱등 키를 헤더로 통일 (2026-12-11 결정). 본문 비교는 `amount`·`paid_on` 두 값으로 | |
| 반환금 초과 입력 거부 + 계약 행 잠금 | 원본 PRD R-1 "잔액 초과 입력은 저장 안 함" | `OQ-09` |
| 검색 색인: `source_chunk`가 원본, 임베딩은 Chroma 별도 컬렉션 | Spring AI `ChromaVectorStore`. Feature 2 정책 색인과 같은 Chroma 인스턴스, 다른 컬렉션(`deposit_legal_chunks`), 문서 ID = `chunk_id` | `OQ-13` |
| ID `BIGINT UNSIGNED`, `created_at`·`updated_at`, CHECK 제약 | Feature 3 ERD와 같은 기준 | |

## 관계

```text
lease (Feature 3)          1 ──o< N  refund               (입금 한 건당 한 행)
lease (Feature 3)          1 ──o< N  consultation_case    (사용자 사실은 facts로)
consultation_case          1 ──o< N  ai_analysis          (성공한 분석만. 재분석마다 한 행)
lease_version (Feature 3)  1 ──o< N  ai_analysis          (분석 기준 계약)
ai_analysis                1 ──o< N  analysis_citation    (답변 근거)
source_chunk               1 ──o< N  analysis_citation    (원문 인용)
source_chunk  ┄┄ chunk_id ┄┄  Chroma 컬렉션 deposit_legal_chunks (임베딩, DB 밖)
```

## 기능별 매핑

| 기능 | 테이블 | 기준 |
|---|---|---|
| 반환 | `refund` | 입금 한 건당 한 행. 반환 기록 삭제(오입력)는 물리 삭제 |
| 사실 수집 | `consultation_case` | 사용자가 답한 사실만 `facts`에 저장. 계약·반환·입주 체크 값은 조회할 때마다 다시 읽고, 분석할 때 `ai_analysis.input_snapshot`에 고정 |
| 결과·인용 | `ai_analysis`, `analysis_citation`, `source_chunk` | 분석은 `case_id`와 `lease_version_id`를 함께 참조. `case_revision`·`input_snapshot`으로 당시 사실과 잔액 보존 (`DEC-33`) |

## 테이블 정의

### `refund` 보증금 반환 기록

| 키 | 컬럼 | 타입 | NULL | 설명 |
|---|---|---|---|---|
| PK | `refund_id` | `BIGINT UNSIGNED` | N | |
| FK | `lease_id` | `BIGINT UNSIGNED` | N | |
| | `amount` | `BIGINT UNSIGNED` | N | 반환받은 금액 (원), 1 이상 |
| | `paid_on` | `DATE` | N | 반환받은 날짜 |
| | `request_key` | `VARCHAR(80)` | N | `Idempotency-Key` 헤더 값 |
| | `created_at` *(0.2.0)* | `DATETIME(6)` | N | |

### `consultation_case` 상담 사건

| 키 | 컬럼 | 타입 | NULL | 설명 |
|---|---|---|---|---|
| PK | `case_id` | `BIGINT UNSIGNED` | N | |
| FK | `lease_id` | `BIGINT UNSIGNED` | N | |
| | `status` *(0.2.0)* | `VARCHAR(20)` | N | `NEEDS_INFO`, `ANALYZING`, `COMPLETED`, `FAILED` |
| | `revision` | `INT UNSIGNED` | N | 사실이 바뀔 때마다 1 증가, 초기값 `0` (`DEC-34`) |
| | `facts` | `JSON` | N | 사용자 사실. 예 `{"MOVE_OUT_DATE": {"state": "KNOWN", "value": "2026-12-31"}, "SENIOR_RIGHTS": {"state": "UNKNOWN"}}` |
| | `failure_code` *(0.2.0)* | `VARCHAR(40)` | Y | `FAILED`일 때 `AI_UNAVAILABLE`, `AI_TIMEOUT`, `CITATION_UNVERIFIED` |
| | `created_at` *(0.2.0)* | `DATETIME(6)` | N | |
| | `updated_at` *(0.2.0)* | `DATETIME(6)` | N | |

### `ai_analysis` AI 분석 결과

| 키 | 컬럼 | 타입 | NULL | 설명 |
|---|---|---|---|---|
| PK | `analysis_id` | `BIGINT UNSIGNED` | N | |
| FK | `case_id` | `BIGINT UNSIGNED` | N | |
| FK | `lease_version_id` | `BIGINT UNSIGNED` | N | 분석 기준 계약 |
| | `case_revision` | `INT UNSIGNED` | N | 분석 당시 사건 `revision` |
| | `input_snapshot` | `JSON` | N | 당시 계약 값·미반환액·사실 전체 |
| | `result` | `JSON` | N | API 명세 `AnalysisResult` 구조 (판단·조건·절차·판례 차이·추가 확인·면책 문구) |
| | `model_version` *(0.2.0)* | `VARCHAR(100)` | N | 예 `deposit-consult:qwen3-8b-q4` |
| | `created_at` *(0.2.0)* | `DATETIME(6)` | N | |

Feature 1·2의 `ai_analysis_log`(AI 호출 기록)와 이름이 비슷하지만 다른 테이블이다. 실패한 분석은 이 테이블에 남기지 않고 `consultation_case.status`·`failure_code`로만 표시한다.

### `source_chunk` 법령·기관 자료 조각

| 키 | 컬럼 | 타입 | NULL | 설명 |
|---|---|---|---|---|
| PK | `chunk_id` | `BIGINT UNSIGNED` | N | Chroma 문서 ID와 같은 값 |
| | `source_type` *(0.2.0)* | `VARCHAR(20)` | N | `LAW`(법령), `PRECEDENT`(판례), `GUIDE`(HUG 등 기관 안내) |
| | `title` *(0.2.0)* | `VARCHAR(255)` | N | 법령명·조문, 사건번호, 안내 문서 제목 |
| | `source_version` | `VARCHAR(40)` | N | 법령 시행일, 판례 선고일 또는 자료 버전 |
| | `locator` | `VARCHAR(100)` | N | 조문 번호 또는 페이지 |
| | `source_url` | `VARCHAR(500)` | N | 원문 링크 |
| | `content` | `MEDIUMTEXT` | N | 검색할 본문, 인용 대조용 (`DEC-32`) |
| | `created_at` *(0.2.0)* | `DATETIME(6)` | N | |

### `analysis_citation` 답변 인용

| 키 | 컬럼 | 타입 | NULL | 설명 |
|---|---|---|---|---|
| PK, FK | `analysis_id` | `BIGINT UNSIGNED` | N | |
| PK, FK | `chunk_id` | `BIGINT UNSIGNED` | N | |
| | `quoted_text` *(0.2.0)* | `TEXT` | N | 답변이 인용한 구절. `chunk.content`에 그대로 들어 있어야 저장 |

## 제약과 정합성

| 대상 | 규칙 | 결정 |
|---|---|---|
| `refund` | `UNIQUE (lease_id, request_key)`. 같은 키 + 같은 `amount`·`paid_on`이면 처음 결과(`201`), 값이 다르면 `409 IDEMPOTENCY_CONFLICT` | `DEC-29` |
| 반환금 초과 | 계약 행을 `SELECT … FOR UPDATE`로 잠근 뒤 `amount <= 미반환액` 검증, 넘으면 `400 REFUND_EXCEEDS_REMAINING`. 반환 기록 삭제와 Feature 3 `PATCH`(보증금 변경)도 같은 잠금 | `OQ-09` 해소 |
| 미반환액 | 현재 `deposit` − `SUM(refund.amount)`. 서버만 계산 (48,000,000 − 40,000,000 = 8,000,000) | `DEC-28` |
| 상담 상태 전이 | `NEEDS_INFO → ANALYZING → COMPLETED / FAILED`, `COMPLETED·FAILED → ANALYZING`(재분석). 그 밖의 전이는 `409 CONSULTATION_STATE_CONFLICT`. `ANALYZING`으로 바꾸는 `UPDATE`는 현재 상태를 조건으로 걸어 중복 분석을 막음 | API 명세 |
| `ai_analysis` | 답변과 `analysis_citation`을 한 트랜잭션으로 저장하고 같은 트랜잭션에서 `status = COMPLETED` | `DEC-30` |
| 인용 검증 | `quoted_text`가 `source_chunk.content`에 포함될 때만 저장. 검증을 통과한 근거가 하나도 없으면 `FAILED` + `CITATION_UNVERIFIED` | `DEC-32` |
| 분석 중 멈춤 | 앱이 재시작되어 `ANALYZING`이 남으면, 시작 후 일정 시간(예 5분)이 지난 건은 `FAILED` + `AI_TIMEOUT`으로 바꿈 (**제안**) | |
| CHECK | `refund.amount > 0`, `consultation_case.status IN (…)`, `source_chunk.source_type IN (…)` | 0.2.0 |

## DDL 초안 (`WAVE-9` Flyway 기준)

```sql
CREATE TABLE refund (
  refund_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  lease_id BIGINT UNSIGNED NOT NULL,
  amount BIGINT UNSIGNED NOT NULL,
  paid_on DATE NOT NULL,
  request_key VARCHAR(80) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (refund_id),
  UNIQUE KEY uk_refund_request (lease_id, request_key),
  CONSTRAINT fk_refund_lease FOREIGN KEY (lease_id) REFERENCES lease(lease_id),
  CONSTRAINT ck_refund_amount CHECK (amount > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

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
  CONSTRAINT fk_consultation_lease FOREIGN KEY (lease_id) REFERENCES lease(lease_id),
  CONSTRAINT ck_consultation_status CHECK (status IN ('NEEDS_INFO','ANALYZING','COMPLETED','FAILED'))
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
  CONSTRAINT ck_source_chunk_type CHECK (source_type IN ('LAW','PRECEDENT','GUIDE'))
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
  CONSTRAINT fk_ai_analysis_case FOREIGN KEY (case_id) REFERENCES consultation_case(case_id),
  CONSTRAINT fk_ai_analysis_version FOREIGN KEY (lease_version_id) REFERENCES lease_version(lease_version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE analysis_citation (
  analysis_id BIGINT UNSIGNED NOT NULL,
  chunk_id BIGINT UNSIGNED NOT NULL,
  quoted_text TEXT NOT NULL,
  PRIMARY KEY (analysis_id, chunk_id),
  CONSTRAINT fk_citation_analysis FOREIGN KEY (analysis_id) REFERENCES ai_analysis(analysis_id),
  CONSTRAINT fk_citation_chunk FOREIGN KEY (chunk_id) REFERENCES source_chunk(chunk_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
```

## 이전 안(설계요약)에만 있던 컬럼

설계요약의 `consultation_case.status`, `ai_analysis.model_version`, `source_chunk.source_type`은 0.2.0에서 추가했다. `source_chunk.effective_date`는 `source_version`으로 대신한다. 차이 전체는 [원본 검토 기록](../../feat3-feat4-integration/evidence/2026-12-08_developer-b-source-review.md#원본-사이의-차이-이전-안--기준-안).
