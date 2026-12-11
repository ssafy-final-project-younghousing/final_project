# Feature 3 ERD · 계약·이력·입주 체크·알림 (MySQL 8.4)

| 항목 | 내용 |
|---|---|
| 상태 | `draft` |
| 버전 | `0.2.0` |
| 갱신일 | `2026-12-11` |
| 근거 | 원본 [`05-mysql-erd.html`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/05-mysql-erd.html), [`01-initial-feature-spec.pdf`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/01-initial-feature-spec.pdf) 4장, API 명세 [`feat3-feat4.yaml`](../../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml) (2026-12-11) |

개발자 B 원본의 10개 테이블 중 Feature 3 소유 4개다. 나머지 5개(`refund`, `consultation_case`, `ai_analysis`, `source_chunk`, `analysis_citation`)는 [Feature 4 ERD](../../feat4-deposit-refund-ai/contracts/consultation-erd.md), 인증 테이블(`users`, `refresh_token`)은 [인증 ERD](../../feat3-feat4-integration/contracts/auth-erd.md)에 있다. MySQL DDL은 `WAVE-8` Flyway 마이그레이션에서 아래 초안을 기준으로 쓴다.

## 0.2.0 변경 요약 (2026-12-11)

API 명세와 대조해 명세가 약속한 동작을 DB가 보장하도록 보완했다.

| 변경 | 이유 |
|---|---|
| `lease.idempotency_key`, `request_hash` 추가 | `POST /api/leases`의 `Idempotency-Key` 처리. Feature 1 `home_card`와 같은 방식 |
| `UNIQUE (lease_id, check_type)` **확정** (제안 → 확정) | `PUT /api/leases/{leaseId}/checks/{checkType}` 덮어쓰기의 전제 |
| `lease.home_id`는 **물리 FK 없는 논리 참조** | Feature 1은 탈퇴 후 보존 기간이 끝나면 `home_card`를 물리 삭제한다. 물리 FK는 이를 막는다. [F1 ERD](../../feat1-feat2-integration/contracts/mvp-erd.md) 머리말과 handoff 문서도 논리 참조로 정의 |
| ID 타입 `BIGINT UNSIGNED` | `home_card.id`(`BIGINT UNSIGNED`)와 맞춤 |
| `created_at`, `updated_at` 추가 | `PATCH`로 현재 이력을 고친 시각을 남김. Feature 1·2 테이블 관례 |
| CHECK 제약 추가 | 금액 `>= 0`, `end_date > start_date`, enum 값을 DB에서도 막음 |
| 종료일 규칙 `end_date > start_date` | 원본 PRD C-2("종료일 ≤ 시작일이면 400")를 따름. 이전 문서의 "종료일 < 시작일이면 400"을 대체 |

## 관계

```text
home_card (Feature 1)  1 ──o< N  lease                 (home_id → home_card.id, 논리 참조 · 물리 FK 없음)
lease                  1 ──< N   lease_version         (최초·갱신 조건 한 건씩)
lease                  1 ──o< N  move_in_check         (항목 하나가 한 행)
lease_version          1 ──o< N  reminder              (3순위 · 후속)
lease                  1 ──o< N  refund, consultation_case   (Feature 4)
lease_version          1 ──o< N  ai_analysis           (Feature 4, 분석 기준 계약)
```

## 테이블 정의

### `lease` 계약

| 키 | 컬럼 | 타입 | NULL | 설명 |
|---|---|---|---|---|
| PK | `lease_id` | `BIGINT UNSIGNED` | N | |
| 논리 | `home_id` | `BIGINT UNSIGNED` | N | 집 카드 참조. 값은 `home_card.id` (`DEC-37`). 물리 FK 없음 |
| | `revision` | `INT UNSIGNED` | N | 동시 수정 확인용, 초기값 `0` (`DEC-22`) |
| | `idempotency_key` *(0.2.0)* | `VARCHAR(80)` | Y | `Idempotency-Key` 헤더 값 |
| | `request_hash` *(0.2.0)* | `CHAR(64)` | Y | 요청 본문 SHA-256. 같은 키 + 다른 본문 판별 |
| | `deleted_at` | `DATETIME(6)` | Y | 논리 삭제 시각 (`DEC-23`) |
| | `created_at` *(0.2.0)* | `DATETIME(6)` | N | |
| | `updated_at` *(0.2.0)* | `DATETIME(6)` | N | |

### `lease_version` 계약 이력

| 키 | 컬럼 | 타입 | NULL | 설명 |
|---|---|---|---|---|
| PK | `lease_version_id` | `BIGINT UNSIGNED` | N | |
| FK | `lease_id` | `BIGINT UNSIGNED` | N | |
| | `version_no` | `INT UNSIGNED` | N | 계약별 이력 번호, 1부터 |
| | `deposit` | `BIGINT UNSIGNED` | N | 실제 보증금 (원) |
| | `monthly_rent` | `BIGINT UNSIGNED` | N | 월세 (원) |
| | `start_date` | `DATE` | N | |
| | `end_date` | `DATE` | N | `start_date`보다 늦어야 함 |
| | `created_at` *(0.2.0)* | `DATETIME(6)` | N | |
| | `updated_at` *(0.2.0)* | `DATETIME(6)` | N | `PATCH`(오타 수정) 때 갱신 |

### `move_in_check` 입주 체크리스트

| 키 | 컬럼 | 타입 | NULL | 설명 |
|---|---|---|---|---|
| PK | `check_id` | `BIGINT UNSIGNED` | N | |
| FK | `lease_id` | `BIGINT UNSIGNED` | N | |
| | `check_type` | `VARCHAR(30)` | N | `MOVE_IN_REPORT`(전입신고), `FIXED_DATE`(확정일자) (`OQ-08` 해소) |
| | `confirmed_date` | `DATE` | N | 확인한 날짜 |
| | `created_at` *(0.2.0)* | `DATETIME(6)` | N | |
| | `updated_at` *(0.2.0)* | `DATETIME(6)` | N | 덮어쓸 때 갱신 |

### `reminder` 알림 일정 · 3순위

| 키 | 컬럼 | 타입 | NULL | 설명 |
|---|---|---|---|---|
| PK | `reminder_id` | `BIGINT UNSIGNED` | N | |
| FK | `lease_version_id` | `BIGINT UNSIGNED` | N | |
| | `due_at` | `DATETIME(6)` | N | 알림 예정 시각 |
| | `status` | `VARCHAR(10)` | N | `PENDING`(대기), `SENT`(발송), `CANCELED`(취소) |
| | `created_at` *(0.2.0)* | `DATETIME(6)` | N | |
| | `updated_at` *(0.2.0)* | `DATETIME(6)` | N | |

## 제약과 정합성

| 대상 | 규칙 | 결정 |
|---|---|---|
| `lease_version` | `UNIQUE (lease_id, version_no)`. 현재 조건 = 가장 큰 `version_no` | `DEC-21` |
| `lease.revision` | `PATCH`·갱신 때 조건부 `UPDATE`. 영향 행 0이면 `409 LEASE_REVISION_CONFLICT` | `DEC-22` |
| `lease.deleted_at` | 논리 삭제. 삭제 시 `PENDING` `reminder`를 `CANCELED`로 | `DEC-23` |
| `move_in_check` | `UNIQUE (lease_id, check_type)` **확정**. `PUT`은 `INSERT … ON DUPLICATE KEY UPDATE` | `DEC-24` |
| `lease` 멱등 | `UNIQUE (home_id, idempotency_key)`. 키를 보내지 않은 요청(`NULL`)은 매번 새 계약 (MySQL UNIQUE는 NULL 중복 허용) | API 명세 |
| 반환금 잠금 | 반환 기록 시 `SELECT … FROM lease WHERE lease_id = ? FOR UPDATE`로 계약 행을 잠근 뒤 미반환액 검증 (`OQ-09` 해소). `PATCH`로 보증금을 낮출 때도 같은 행 잠금 아래에서 반환 합계와 비교 | API 명세 |
| CHECK | `deposit >= 0`, `monthly_rent >= 0`(UNSIGNED), `end_date > start_date`, `check_type IN (…)`, `reminder.status IN (…)` | 0.2.0 |

## DDL 초안 (`WAVE-8` Flyway 기준)

```sql
CREATE TABLE lease (
  lease_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  home_id BIGINT UNSIGNED NOT NULL,            -- home_card.id 논리 참조 (물리 FK 없음)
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
  CONSTRAINT fk_lease_version_lease FOREIGN KEY (lease_id) REFERENCES lease(lease_id),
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
  CONSTRAINT fk_move_in_check_lease FOREIGN KEY (lease_id) REFERENCES lease(lease_id),
  CONSTRAINT ck_move_in_check_type CHECK (check_type IN ('MOVE_IN_REPORT','FIXED_DATE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3순위 · WAVE-10
CREATE TABLE reminder (
  reminder_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  lease_version_id BIGINT UNSIGNED NOT NULL,
  due_at DATETIME(6) NOT NULL,
  status VARCHAR(10) NOT NULL DEFAULT 'PENDING',
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (reminder_id),
  KEY ix_reminder_due (status, due_at),
  CONSTRAINT fk_reminder_version FOREIGN KEY (lease_version_id) REFERENCES lease_version(lease_version_id),
  CONSTRAINT ck_reminder_status CHECK (status IN ('PENDING','SENT','CANCELED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
```

## Feature 1·2 정본과의 연결

- 컬럼 이름은 원본대로 `home_id`, 가리키는 대상은 `home_card(id)`다 (`DEC-37`). API 필드 이름은 `homeCardId`다.
- `lease`에 `user_id`를 따로 두지 않는다. 소유자는 `home_card.user_id`로 확인한다 (`DEC-41`). 경로와 Feature 1에 요청할 포트 메서드는 [통합 ERD](../../feat3-feat4-integration/contracts/erd-overview.md#소유권-확인-경로-dec-41).
- 집 카드가 소프트 삭제되어도 계약은 계속 보이고, 소유자 확인에는 삭제된 집 카드의 `user_id`도 쓴다 (2026-12-11 결정).
- 금액 컬럼(`deposit`, `monthly_rent`)은 원 단위다 (`DEC-40`). 집 카드의 `deposit_manwon`은 응답에서 ×10,000으로 바꾼다.
