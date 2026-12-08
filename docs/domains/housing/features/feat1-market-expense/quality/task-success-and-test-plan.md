# Task Success & Test Plan · Feature 1 (`REQ-01` ~ `REQ-07`)

통합 추적표 [`../../feat1-feat2-integration/quality/task-success-and-test-plan.md`](../../feat1-feat2-integration/quality/task-success-and-test-plan.md) 기준 Feature 1 범위다.

| ID | 요구사항 | API / 테이블 | 검증 방식 |
|---|---|---|---|
| `REQ-01` | 주소 선택(`b_code`/`bun`/`ji` 추출)·동 클러스터 | `GET /api/addresses/search`, `GET /api/map/dong-clusters`, `legal_dong` | integration · 미실행 |
| `REQ-02` | 건축HUB `15134735` 조회·30일 캐시(위반 배지 금지) | `GET /api/buildings/lookup`, `building_ledger` | contract · 미실행 |
| `REQ-03` | 관심 주택 등록·목록·상세·수정(`PATCH`)·삭제(`Idempotency-Key` `409`, 404 IDOR) | `GET/POST /api/home-cards`, `GET/PATCH/DELETE /api/home-cards/{id}`, `home_card` | integration · 미실행 |
| `REQ-04` | 국토부 4종 `lease_type` 분리 적재(`dedupe_hash+seq`) 및 Web↔Batch 캐시 무효화 | `rent_transaction`, `rent_stat`, `ingest_run`, `/internal/v1/cache/evict` | integration · 미실행 |
| `REQ-05` | 4종·`lease_type` 비교(단독/다가구 동 전체 분포, 5건 미만 `INSUFFICIENT`) | `GET /api/home-cards/{id}/comparison` | E2E + EXPLAIN · 미실행 |
| `REQ-06` | 월세·관리비·대출원금·연금리 `BigDecimal` 계산·조회·저장 | `POST /api/expenses/preview`, `GET/POST .../expenses`, `expense_analysis` | unit + integration · 미실행 |
| `REQ-07` | AI 주거비 분석(`comparison.sampleCount<5` 보류, PII 마스킹, `AiNumericGuard`) | `POST /api/home-cards/{id}/ai-analysis`, `ai_analysis_log` | unit + contract · 미실행 |

실패 방어(`FAIL-01`, `FAIL-02`, `FAIL-03`, `FAIL-04`, `FAIL-09`, `FAIL-10`) 및 10대 장애 시나리오는 [`security-reliability-testing.md`](../../../../../engineering/security-reliability-testing.md)를 따른다.
