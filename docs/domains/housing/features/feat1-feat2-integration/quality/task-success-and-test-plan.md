# 요구사항 추적 및 검증 계획 · Feature 1·2 (`REQ-01` ~ `REQ-18`)

| 항목 | 내용 |
|---|---|
| 상태 | `review` (수용 기준 채택 · 애플리케이션 테스트 미실행) |
| 버전 | `1.0.0` |
| 갱신일 | `2026-12-08` |
| 연계 전략 | [보안·신뢰성·테스트 전략](../../../../../engineering/security-reliability-testing.md) |

---

## 1. 기능·비기능 수용 기준 (`REQ-01` ~ `REQ-18`)

| ID | 우선순위 | 요구사항 | API / 테이블 근거 | 검증 방식 |
|---|---|---|---|---|
| `REQ-01` | P0 | 카카오 주소 선택 → `b_code`/`bun`/`ji` 추출(좌표 미저장) + 동 클러스터 조회 | `GET /api/addresses/search`, `GET /api/map/dong-clusters`, `legal_dong` | integration · 미실행 |
| `REQ-02` | P0 | 건축HUB `15134735` 표제부 조회·30일 캐시(위반건축물 임의 생성 금지) | `GET /api/buildings/lookup`, `building_ledger` | contract · 미실행 |
| `REQ-03` | P0 | 관심 주택 카드 등록·목록·상세·수정(`PATCH`)·소프트 삭제(`Idempotency-Key` `409` 충돌, IDOR 404 방어) | `GET/POST /api/home-cards`, `GET/PATCH/DELETE /api/home-cards/{id}`, `home_card` | integration · 미실행 |
| `REQ-04` | P0 | 국토부 4종 `lease_type` 분리 적재(`dedupe_hash+seq`)·`rent_stat`·Web↔Batch Caffeine 무효화 | `rent_transaction`, `rent_stat`, `ingest_run`, `/internal/v1/cache/evict` | integration · 미실행 |
| `REQ-05` | P0 | 4종 주택유형 비교(전용 3종 ±10% / 단독·다가구 `SINGLE_FAMILY` 전체 동 분포, 표본<5 `INSUFFICIENT`) | `GET /api/home-cards/{id}/comparison` | E2E + EXPLAIN · 미실행 |
| `REQ-06` | P0 | 월세·관리비·대출원금·연금리·상환방식 계산 및 스냅샷 조회·저장(차감 없음) | `POST /api/expenses/preview`, `GET/POST .../expenses`, `expense_analysis` | unit + integration · 미실행 |
| `REQ-07` | P0 | AI 주거비 분석(`comparison.sampleCount<5` 보류, PII 마스킹, 본문 파싱 `AiNumericGuard` 후검증) | `POST /api/home-cards/{id}/ai-analysis`, `ai_analysis_log` | unit + contract · 미실행 |
| `REQ-08` | P0 | 선택 프로필(다중 관심지역 `preferredRegions`) 저장(정확 소득 미수집) 및 기준중위소득 조회 | `GET/PUT /api/housing-profile`, `GET /api/reference/median-income`, `user_profile`, `median_income_reference` | contract · 미실행 |
| `REQ-09` | P0 | 복지로 이종 XML 파서(`15108347` vs `15090532` 36건 전수), 자동규칙(`DONE`), 전국 정책(`region_sido IS NULL`) | `policy`, `policy_version`, `policy_resource`, `policy_rule` | integration · 미실행 |
| `REQ-10` | P0 | Outbox `SKIP LOCKED` + `PROCESSING(>5m)` 회수 → Chroma 색인 → 단조 `active_version_no` CAS + `RETIRE_INDEX` | `outbox_event`, `rag_index_job`, `policy` | integration (동시성) · 미실행 |
| `REQ-11` | P0 | 3상태 규칙 매칭(`LIKELY`/`REVIEW_REQUIRED`/`NOT_ELIGIBLE`) 및 `ngram` FULLTEXT 검색 | `GET /api/policies/recommendations`, `GET /api/policies/search` | unit + EXPLAIN · 미실행 |
| `REQ-12` | P0 | 정책 원문 4블록·신청단계·필요서식·URL allowlist·고정버전 조회 | `GET /api/policies/{id}` | contract · 미실행 |
| `REQ-13` | P0 | 마이홈 `15108420` `active_snapshot_json`/`pending_snapshot_json` 격리 수집 · `groupByPblanc` & 32/27필드 상세 | `GET /api/notices`, `GET /api/notices/{id}`, `housing_notice` | integration · 미실행 |
| `REQ-14` | P0 | AI 정책/공고 원문 인용 Q&A (Chroma `target_id==targetVersionId` 하드 필터, 공고 메타범위 고지) | `POST /api/policies/{id}/ai-qa`, `POST /api/notices/{id}/ai-qa`, `ai_analysis_log` | contract + pytest · 미실행 |
| `REQ-15` | P0 | F1/F2/Python AI 상호 장애 격리 및 부분 실패(`PARTIAL_FAILED`/`STALE`) 표시 | 전체 조회 API, `ingest_run` | failure · 미실행 |
| `REQ-16` | P0 | F3 전달 `HousingContext v1.1.0` 스키마·만료·소유권·고정버전 재검증 | `contracts/feat3-handoff.md` | contract · 미실행 |
| `REQ-17` | P1 | Flyway `V1`~`V6` 순방향 마이그레이션 및 MyBatis `${}` 미사용 정적 게이트 | `contracts/mvp-erd.md` | CI static + Testcontainers · 미실행 |
| `REQ-18` | P1 | `X-Request-Id` 전파, 구조화 JSON 로깅, 쿼터(100/일) 및 `DEAD_LETTER` 알람 | `docs/infrastructure/observability-and-deployment.md` | integration + monitoring · 미실행 |

---

## 2. 실패 방어 검증 시나리오 (`FAIL-01` ~ `FAIL-12`)

| ID | 위험 | 방어 메커니즘 | 검증 상태 |
|---|---|---|---|
| `FAIL-01` | 외부 API timeout / 장애 | TX 밖 호출 + Timeout/CB + `ingest_run(FAILED)` + LKG `STALE` 응답 | 미실행 |
| `FAIL-02` | 실거래 중복 또는 동조건 계약 유실 | `dedupe_hash + occurrence_seq` 복합 고유키 `uk_rent_dedupe` | 미실행 |
| `FAIL-03` | 표본 부족 시 AI/시세 왜곡 | `comparison.sampleCount < 5` `INSUFFICIENT` + AI 호출 차단(`DEFERRED_INSUFFICIENT_DATA`) | 미실행 |
| `FAIL-04` | AI 숫자 환각(없는 금액/금리) | 본문 정규식 추출·단위 정규화 `AiNumericGuard` 대조 실패 시 `GUARDRAIL_BLOCKED` 기록 후 AI 문구 숨김 | 미실행 |
| `FAIL-05` | 정책/공고 변경 중 신구 안내 혼재 | `outbox_event` → Chroma 완료 후 단조 CAS + `RETIRE_INDEX` + `active_snapshot_json` 격리 | 미실행 |
| `FAIL-06` | `15090532` 일 100건 쿼터 초과 | 36건 전수 `<= 37 calls/일` + DB `api_call_count` + 80% 경고 + `429/403` 즉시 배치 중단 | 미실행 |
| `FAIL-07` | 복지로 `servDtlLink` / 원문 누락 | 목록에서 `detail_url` 선점; 본문 누락 버전 `SOURCE_MISSING`(활성화 차단) | 미실행 |
| `FAIL-08` | Python AI 서비스 다운 | Circuit Breaker OPEN; F1/F2 핵심 조회/저장 100% 정상 동작 유지 | 미실행 |
| `FAIL-09` | 중복 POST 요청(더블 클릭) | `Idempotency-Key` 헤더 + `uk_home_card_idem` / `uk_expense_idem` | 미실행 |
| `FAIL-10` | 건축HUB 위반건축물 오안내 | 위반 필드 부재 명문화 + 배지 생성 금지 + 직접 열람 권장 고지 | 미실행 |
| `FAIL-11` | Outbox 영구 실패 | 5회 지수 백오프 후 `DEAD_LETTER` 격리 + P1 알람 + 런북 재처리 | 미실행 |
| `FAIL-12` | 마이홈 금액 단위(`rentGtn`) 오해 | `amount_unit_verified=0` 가드 + `G-2` 실응답 검수 전 단정 금지 | 미실행 |
