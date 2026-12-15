# Technical Contracts · Feature 1 (`feat1-market-expense`, 14 REST Endpoints)

> **2026-12-14 추가 계약:** [월 부담 시뮬레이터·HF 참고 금리](../../feat1-feat2-integration/specs/2026-12-14_v1.0_simulation-comparison.md). 기존 본문의 API 수는 기본 계약이며, 확장 3개를 포함한 전체 REST는 27개입니다. 신규 계약은 설계이며 구현 완료를 뜻하지 않습니다.

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `1.2.0` |
| 갱신일 | `2026-12-08` |
| 통합 정본 | [`api-and-data-contracts.md`](../../feat1-feat2-integration/contracts/api-and-data-contracts.md), [`mvp-erd.md`](../../feat1-feat2-integration/contracts/mvp-erd.md) |

## 1. 내부 API 계약 (14개 엔드포인트)

| Method & Path | 인증/멱등 | 요청/응답 핵심 | 주요 오류 코드 |
|---|---|---|---|
| `GET /api/map/dong-clusters` | 공개 허용 | bounds 내 `UMD` 법정동·`leaseType`(기본 `WOLSE`, `ALL` 시 `null`+분리요약)·`months`(`3/6/12/24`)·`areaBucket` | `400 INVALID_BOUNDS`, `400 INVALID_QUERY_PARAM`, `500 INTERNAL_ERROR` |
| `GET /api/map/dongs/{bjdCode}/transactions` | 공개 허용 | 동별(`ri→umd` 롤업) 실거래 목록 `{ items, page, size, total, hasMore }`·분위 요약 | `400 INVALID_BJD_CODE`, `404 LEGAL_DONG_NOT_FOUND` |
| `GET /api/addresses/search` | 공개 · 분당 30회 | 카카오 주소 검색 프록시(`b_code`/`bun`/`ji`/`isDetailedParcel`, 좌표 비반환) | `400 ADDRESS_QUERY_INVALID`, `429 ADDRESS_RATE_LIMITED`, `502/504` |
| `GET /api/buildings/lookup` | 공개 · 30일 캐시 | `15134735` 다중 표제부 우선순위 + `ON DUPLICATE KEY UPDATE` · `ORDER BY fetched_at DESC LIMIT 1` (전유부 저장 제외) | `400 INVALID_PARCEL_KEY`, `404 BUILDING_NOT_FOUND`, `503` |
| `GET/POST /api/home-cards` · `GET/PATCH/DELETE /api/home-cards/{id}` | 필수 · `Idempotency-Key` + `request_hash` | 관심 주택 목록(`createdAt DESC`)·등록(`leaseType`·`termsUpdatedAt`)·상세(`BuildingSummaryDto`/`ExpenseSummaryDto`)·`PATCH`·삭제 | `400 HOME_CARD_VALIDATION`, `401 AUTH_REQUIRED`, `404 HOME_CARD_NOT_FOUND`, `409 IDEMPOTENCY_CONFLICT` |
| `GET /api/home-cards/{id}/comparison` | 필수 · 404 IDOR | 4종·`lease_type` 분리 비교(전용 3종 ±10% / 단독·다가구 `SINGLE_FAMILY` 동 전체 `area_bucket='ALL'`, 5건 미만 `INSUFFICIENT`) | `401 AUTH_REQUIRED`, `404 HOME_CARD_NOT_FOUND` |
| `POST /api/expenses/preview` · `GET/POST /api/home-cards/{id}/expenses` | preview 공개 / 이력·저장 필수(`Idempotency-Key` + `request_hash`) | 월세+관리비+대출원금·연금리·상환방식(`RoundingMode.HALF_UP`) 계산 및 `isStaleComparedToCard` 포함 이력/저장 | `400 EXPENSE_INPUT_INVALID`, `401 AUTH_REQUIRED`, `409 IDEMPOTENCY_CONFLICT` |
| `POST /api/home-cards/{id}/ai-analysis` | 필수 · 분당 10회 · `Idempotency-Key` | PII 마스킹(`user_question` 포함) + F1 전용 `AiNumericGuard`(`X억 Y만원`·`±1만원`), `PROVIDER_FAILED` `idempotency_key=NULL` 재시도 허용 | `400 AI_QUESTION_INVALID`, `401`, `409`, `429 AI_RATE_LIMITED`, `503 AI_UNAVAILABLE` |

## 2. 데이터 계약 및 DDL

- **핵심 테이블**: `legal_dong`, `ingest_run`, `building_ledger`, `home_card`, `rent_transaction`, `rent_stat`, `expense_analysis`, `ai_analysis_log`.
- **실거래 중복 방지 및 Lock**: XML 고유 ID 부재로 인해 `UNIQUE(source, sgg_code, deal_ym, dedupe_hash, occurrence_seq)`를 사용하며, 배치 배타 잠금은 `ingest_run.active_source` 생성 컬럼과 Web Cache Evict(`/internal/v1/cache/evict` + 30s 워터마크)로 처리한다.
- **전체 MySQL 8.4 DDL과 컬럼 제약**: [`../../feat1-feat2-integration/contracts/mvp-erd.md`](../../feat1-feat2-integration/contracts/mvp-erd.md)를 단일 정본으로 따른다.
