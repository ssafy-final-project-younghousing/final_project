# Feature 4 ERD · 반환·상담·분석·인용 (MySQL 8.4)

| 항목 | 내용 |
|---|---|
| 상태 | `draft` |
| 버전 | `0.1.0` |
| 갱신일 | `2026-12-08` |
| 근거 | 원본 [`05-mysql-erd.html`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/05-mysql-erd.html), [`01-initial-feature-spec.pdf`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/01-initial-feature-spec.pdf) 4장 |

개발자 B 원본의 10개 테이블 중 Feature 4 소유 5개다. 나머지(`lease`, `lease_version`, `move_in_check`, `reminder`)는 [Feature 3 ERD](../../feat3-lease-schedule/contracts/lease-erd.md)에 있다. 보완 컬럼은 이 문서에서 `source_chunk.content`다. MySQL DDL은 `WAVE-9` Flyway 마이그레이션에서 Feature 1·2 형식에 맞춰 작성한다. 금액 컬럼은 원 단위 `bigint`(`DEC-40`), 소유권은 `lease`를 거쳐 `home_card.user_id`로 확인한다(`DEC-41`).

## 관계

```text
lease (Feature 3)          1 ──o< N  refund               (입금 한 건당 한 행)
lease (Feature 3)          1 ──o< N  consultation_case    (퇴거일·등기 권리·보증 가입을 facts로)
consultation_case          1 ──o< N  ai_analysis          (상담 분석)
lease_version (Feature 3)  1 ──o< N  ai_analysis          (분석 기준 계약)
ai_analysis                1 ──o< N  analysis_citation    (답변 근거)
source_chunk               1 ──o< N  analysis_citation    (원문 인용)
```

## 기능별 매핑

| 기능 | 테이블 | 기준 |
|---|---|---|
| 반환·사실 확인 | `refund`, `consultation_case` | 입금 한 건당 한 행. 상담 사건은 퇴거일·등기상 권리·보증 가입 여부를 `facts`로 보관 |
| 결과·인용 | `ai_analysis`, `analysis_citation`, `source_chunk` | 분석은 `case_id`와 `lease_version_id`를 함께 참조. `case_revision`·`input_snapshot`으로 당시 사실과 잔액 보존. 인용은 `analysis_id` + `chunk_id` |

## 테이블 정의

### `refund` 보증금 반환 기록

| 키 | 컬럼 | 타입 | 설명 |
|---|---|---|---|
| PK | `refund_id` | `bigint` | |
| FK | `lease_id` | `bigint` | |
| | `amount` | `bigint` | 반환받은 금액 (원) |
| | `paid_on` | `date` | 반환받은 날짜 |
| | `request_key` | `string` | 중복 요청 식별 |

### `consultation_case` 상담 사건

| 키 | 컬럼 | 타입 | 설명 |
|---|---|---|---|
| PK | `case_id` | `bigint` | |
| FK | `lease_id` | `bigint` | |
| | `revision` | `int` | 사실관계 변경 번호 |
| | `facts` | `json` | 퇴거일·등기 권리·보증 가입 등 |

### `ai_analysis` AI 분석 결과

| 키 | 컬럼 | 타입 | 설명 |
|---|---|---|---|
| PK | `analysis_id` | `bigint` | |
| FK | `case_id` | `bigint` | |
| FK | `lease_version_id` | `bigint` | 분석 기준 계약 |
| | `case_revision` | `int` | 분석 당시 사건 버전 |
| | `input_snapshot` | `json` | 당시 잔액과 확인한 사실 |
| | `result` | `json` | 판단·보호 조건·회수 절차·추가 질문 |

Feature 1·2의 `ai_analysis_log`(AI 호출 기록)와 이름이 비슷하지만 다른 테이블이다. 관계는 `OQ-12`.

### `source_chunk` 법령·기관 자료 조각

| 키 | 컬럼 | 타입 | 설명 |
|---|---|---|---|
| PK | `chunk_id` | `bigint` | |
| | `source_version` | `string` | 법령 시행일 또는 자료 버전 |
| | `locator` | `string` | 조문 번호 또는 페이지 |
| | `source_url` | `string` | 원문 링크 |
| | `content` *(보완)* | `text` | 검색할 본문, 인용 대조용 (`DEC-32`) |

### `analysis_citation` 답변 인용

| 키 | 컬럼 | 타입 | 설명 |
|---|---|---|---|
| PK, FK | `analysis_id` | `bigint` | |
| PK, FK | `chunk_id` | `bigint` | |

결과와 원문 조각을 연결한다.

## 제약과 정합성

| 대상 | 규칙 | 결정 |
|---|---|---|
| `refund` | `UNIQUE (lease_id, request_key)`. 같은 키·같은 본문은 `200` + 기존 결과, 다른 본문은 `409` | `DEC-29` |
| 미반환액 | 현재 `deposit` − `SUM(refund.amount)`. 서버만 계산 (48,000,000 − 40,000,000 = 8,000,000) | `DEC-28` |
| `ai_analysis` | 답변과 `analysis_citation`을 한 트랜잭션으로 저장 | `DEC-30` |
| `source_chunk.content` | RAG 검색과 인용 대조에 쓸 본문 (보완 컬럼) | `DEC-32` |

## 이전 안(설계요약)에만 있던 컬럼

`consultation_case.status`, `ai_analysis.model_version`, `source_chunk.source_type`·`effective_date`는 기준 안에 없다. 추가 여부는 `OQ-10`. 차이 전체는 [원본 검토 기록](../../feat3-feat4-integration/evidence/2026-12-08_developer-b-source-review.md#원본-사이의-차이-이전-안--기준-안).
