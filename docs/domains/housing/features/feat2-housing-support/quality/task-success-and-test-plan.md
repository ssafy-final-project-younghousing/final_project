# Task Success & Test Plan · Feature 2 (`REQ-08` ~ `REQ-14`)

통합 추적표 [`../../feat1-feat2-integration/quality/task-success-and-test-plan.md`](../../feat1-feat2-integration/quality/task-success-and-test-plan.md) 기준 Feature 2 범위다.

| ID | 요구사항 | API / 테이블 | 검증 방식 |
|---|---|---|---|
| `REQ-08` | 선택 프로필(다중 관심지역)·기준중위소득 고시표 | `GET/PUT /api/housing-profile`, `GET /api/reference/median-income`, `user_profile`, `median_income_reference` | contract · 미실행 |
| `REQ-09` | 복지로 이종 XML 파서(`15108347`/`15090532` 36건), 자동규칙, 전국(`region_sido IS NULL`) | `policy`, `policy_version`, `policy_resource`, `policy_rule` | integration · 미실행 |
| `REQ-10` | Outbox `SKIP LOCKED` (`+5m` 회수) → Chroma 색인 → 단조 `active_version_no` CAS + `RETIRE_INDEX` | `outbox_event`, `rag_index_job`, `policy` | integration(동시성) · 미실행 |
| `REQ-11` | 3상태 매칭 규칙 엔진 및 `ngram` FULLTEXT 검색 | `GET /api/policies/recommendations`, `GET /api/policies/search` | unit + EXPLAIN · 미실행 |
| `REQ-12` | 정책 원문 4블록·서식·URL allowlist·고정 버전 | `GET /api/policies/{id}` | contract · 미실행 |
| `REQ-13` | 마이홈 `15108420` `active_snapshot_json` 격리 수집·`groupByPblanc`·32/27필드 조회 | `GET /api/notices`, `GET /api/notices/{id}`, `housing_notice` | integration · 미실행 |
| `REQ-14` | AI 정책/공고 원문 인용 Q&A(Chroma 버전 하드 필터 · 메타범위 고지) | `POST /api/policies/{id}/ai-qa`, `POST /api/notices/{id}/ai-qa`, `ai_analysis_log` | contract + pytest · 미실행 |

실패 방어(`FAIL-05`, `FAIL-06`, `FAIL-07`, `FAIL-08`, `FAIL-11`, `FAIL-12`) 및 10대 장애 시나리오는 [`security-reliability-testing.md`](../../../../../engineering/security-reliability-testing.md)를 따른다.
