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

## 주변 생활 시설 (2026-12-21 구현)

- `GET /api/places/nearby?latitude=37.484&longitude=126.93&category=SW8&radius=1000`
- 위도 33~39, 경도 124~132, 반경 100~2000m(기본1000). category: `APT` 아파트, `OFFICETEL` 오피스텔, `SW8` 지하철(기본), `CS2` 편의점, `MT1` 마트, `HP8` 병원, `PM9` 약국, `PK6` 주차장.
- 응답 `data`: `category`, `items`, `hasMore`, `source=OPENSTREETMAP|KAKAO_LOCAL`. 각 시설: `id`, `name`, `address`, `latitude`, `longitude`, `distanceMeters`(직선 거리, m), `sourceUrl`(OSM 또는 카카오맵 상세).
- 주택 응답의 각 장소에 `trades`를 추가한다. 국토부 당월 신고 자료에서 시군구·법정동·지번·유형이 같은 전세와 월세 각 최근 1건(TransactionItem, 금액 만원)을 제공한다. null은 조회 불가, 빈 배열은 해당 기간 일치 없음이다. 정렬은 계약일 내림차순이다. 실시간 매물 가격이 아니다.
- 주택은 거리순 최대 30곳, 기타 시설은 최대 15곳. `hasMore=true`는 추가 시설이 존재함을 나타내며 화면은 반환된 건수를 표시한다. 빈 결과는200/빈items, 잘못된 입력400, 키 미설정·공급자 오류·타임아웃503. 외부 오류 본문·키는 노출하지 않는다.
- 좌표 응답 `/api/addresses/coordinates`는 `precision=DONG_CENTER|PARCEL`을 추가로 반환한다. 동 중심이면 화면에 해당 기준을 명시한다.
- 지도 탐색·집 상세의 공통 LocationMap에서 선택 주소를 좌표로 변환한 뒤 호출한다. 동 단위 입력은 동 중심이며 개별 건물 위치로 표현하지 않는다. 보행 거리·시설 운영 여부는 확정하지 않는다.
- REST키는 서버에서만 사용, 동일 질의는10분/최대200개 메모리 캐시. Overpass 장애나 빈 결과 시 카카오 Local을 사용한다. MapLibre/OpenFreeMap 초기화 실패 시 Leaflet/OSM 대체 지도에 동일한 마커를 표시한다(지도 출처 표시). 양쪽 실패 시 시설 목록·상세 링크는 유지하고 실패/빈결과/로딩/재시도를 분리한다. 범주·주소 변경과 화면 이탈 시 이전 요청을 취소한다.
- 근거: [카카오 Local 공식 API](https://developers.kakao.com/docs/ko/local/dev-guide#search-by-category). Swagger 구현 정본 `/v3/api-docs`에 노출한다.
