# API · Data Contracts · Feature 1·2 (24 REST Endpoints + 4 Internal APIs)

> **2026-12-14 추가 계약:** [월 부담 시뮬레이터·조건 변경 비교](../specs/2026-12-14_v1.0_simulation-comparison.md). 기존 본문의 API 수는 기본 계약이며, 확장 3개를 포함한 전체 REST는 27개입니다. 신규 계약은 설계이며 구현 완료를 뜻하지 않습니다.

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `1.4.0` |
| 갱신일 | `2026-12-08` |
| 근거 | [2026-12-08 10개 외부 API 전수 감사](../evidence/2026-12-08_external-api-full-audit.md), [17테이블 ERD 정본](mvp-erd.md), [시스템 아키텍처](../../../../../architecture/system-architecture.md), [보안·신뢰성·테스트](../../../../../engineering/security-reliability-testing.md) |

---

## 2026-12-15 컨트롤러 계약 검토판

[27개 컨트롤러·Swagger 실행 및 화면 매핑](../specs/2026-12-15_v1.1_controller-openapi-contract.md)이 현재 코드 계약 검토판입니다. 기존 24개 REST + 확장 3개이며, 아래 과거 내부 HTTP/Python 구상은 현재 구현 대상이 아닙니다. Spring AI/Ollama를 Java 서비스 안에서 호출합니다. 외부 호출·수집·DB·산식·도메인별 오류는 후속 구현 이슈에서 검증하며, 설계 프로필의 기본 검증 오류는 `INVALID_REQUEST`입니다.

## 1. 공통 계약 규약 (Envelope · Pagination · Auth · Idempotency · 단위 환산 · ErrorCode)

- **성공 응답 Envelope**: `{ "data": <object>, "meta": { "requestId": "<uuid>", "asOf": "<ISO-8601 UTC|null>", "status": "NORMAL|STALE|DEGRADED" } }`
- **실패 응답 Envelope**: `{ "error": { "code": "<ERROR_CODE>", "message": "<한국어 안내>", "requestId": "<uuid>", "fields": [{ "field": "...", "reason": "..." }] } }`
- **표준 페이징 구조**: 목록 페이징을 지원하는 모든 엔드포인트(`transactions`, `home-cards`, `expenses`, `policies/search`, `notices`)는 동일하게 `{ items: [...], page: 0, size: 20, total: 123, hasMore: true }`를 반환한다(`size` 상한 기본 50).
- **인증 주체(AuthN)**: Spring Security가 공통 Auth 모듈(개발자 B)이 발급한 **Bearer JWT**(`sub`/`userId`, `exp<=1h`) 또는 게이트웨이 HttpOnly Session에서 `auth_user_id` (`BIGINT UNSIGNED`)를 추출한다. 요청 바디/쿼리의 `userId`는 받지 않으며 무시한다. 타인 소유 리소스 조회·수정·삭제는 모두 `404`로 통일해 IDOR 열거를 차단한다.
- **멱등성(`Idempotency-Key` + `request_hash`)**: `POST /api/home-cards`, `POST /api/home-cards/{id}/expenses`, `POST /api/home-cards/{id}/ai-analysis`, `POST /api/policies/{id}/ai-qa`, `POST /api/notices/{id}/ai-qa`는 `Idempotency-Key` 헤더(UUID/최대 80자)를 지원한다.
  - 동일 키 + 동일 `request_hash` 재요청 → 기존 응답 재생(200/201).
  - 동일 키 + 상이한 `request_hash`, 또는 소프트 삭제된 카드 키 재사용 → **`409 IDEMPOTENCY_CONFLICT`**.
  - 일시 AI 장애(`status = 'PROVIDER_FAILED'`) 기록 시에는 `idempotency_key = NULL`로 저장해 동일 키 수동 재시도를 영구 차단하지 않으며, 클라이언트에는 항상 **`HTTP 503 AI_UNAVAILABLE` (`ErrorEnvelope`)** 로 응답한다.
- **화폐·원문 필드·정밀도 규약**:
  - `home_card`, `rent_transaction`, `rent_stat`, `expense_analysis`는 **만원 정수(`1만원 = 10,000원`)**를 저장하며, `median_income_reference`는 원 단위(`원`), `housing_notice`는 정규화 원 단위(`min_deposit_won`, `min_monthly_rent_won`), 숫자형 원천(`min_deposit_raw`, `min_monthly_rent_raw` `BIGINT`), **계약금·중도금·잔금 원문 문자열(`min_down_payment_raw`, `min_mid_payment_raw`, `min_balance_raw` `VARCHAR(120)`)**을 저장한다.
  - 대출 월 납입액(`BigDecimal`) 계산은 원 단위 산출 후 `10,000원`으로 나누어 **`RoundingMode.HALF_UP` 만원 정수 반올림**한다.

### 1.2 통합 표준 ErrorCode 카탈로그

| HTTP | ErrorCode | 적용 대상 및 발생 조건 |
|---|---|---|
| `400` | `INVALID_BOUNDS` | `dong-clusters` 위경도 좌표 범위 오류 또는 `sw >= ne` 역전 |
| `400` | `INVALID_BJD_CODE` | `dongs/{bjdCode}/transactions` 10자리 법정동 코드 형식 오류 |
| `400` | `ADDRESS_QUERY_INVALID` | `addresses/search` 검색어 누락·100자 초과 |
| `400` | `INVALID_PARCEL_KEY` | `buildings/lookup` `sggCode`/`bjdongCode`/`bun`/`ji` 형식 오류 |
| `400` | `HOME_CARD_VALIDATION` | `POST/PATCH /api/home-cards` 필수값 누락·음수·`JEONSE`인데 `monthlyRent>0` 등 교차 검증 실패 |
| `400` | `EXPENSE_INPUT_INVALID` | `expenses/preview`·`POST expenses` 음수·금리 50% 초과·원리금균등 상환기간 누락 |
| `400` | `PROFILE_VALUE_INVALID` | `PUT /api/housing-profile` 허용 enum 외 값 또는 `preferredRegions` 5건 초과 |
| `400` | `INVALID_YEAR` | `GET /api/reference/median-income` 미지원 연도 파라미터 |
| `400` | `INVALID_PAGING` | `page < 0` 또는 `size` 범위(`1..50`) 초과 |
| `400` | `INVALID_QUERY_PARAM` | `dong-clusters` `months`(`3/6/12/24` 외) · FTS 2자 미만/불허 필터 파라미터 |
| `400` | `POLICY_ID_INVALID` | `policies/{policyId}` 경로 ID 형식 오류 |
| `400` | `NOTICE_ID_INVALID` | `notices/{noticeId}` 경로 ID 형식 오류 |
| `400` | `AI_QUESTION_INVALID` | `ai-analysis` / `ai-qa` 질문 2자 미만(빈 질문)·500자 초과 |
| `401` | `AUTH_REQUIRED` | 인증 필수 13개 API에 유효한 JWT/Session 부재 |
| `404` | `LEGAL_DONG_NOT_FOUND` | 존재하지 않는 `bjdCode` 조회 |
| `404` | `BUILDING_NOT_FOUND` | 건축HUB `15134735` 해당 필지 표제부 미존재 |
| `404` | `HOME_CARD_NOT_FOUND` | 본인 소유가 아니거나 삭제되었거나 미존재인 `homeCardId` (IDOR 통일 응답) |
| `404` | `EXPENSE_NOT_FOUND` | 본인 소유가 아니거나 미존재인 `expenseAnalysisId` |
| `404` | `POLICY_NOT_FOUND` / `POLICY_VERSION_NOT_FOUND` | 미존재 정책 ID 또는 해당 정책에 속하지 않는 `policyVersionId` |
| `404` | `NOTICE_NOT_FOUND` | 미존재 마이홈 공고 ID (`noticeId`) |
| `409` | `IDEMPOTENCY_CONFLICT` | 동일 `Idempotency-Key` + 상이 `request_hash` 또는 소프트 삭제 카드 키 재사용 |
| `410` | `POLICY_VERSION_UNAVAILABLE` | 원문 누락(`SOURCE_MISSING`) 또는 실패 처리된 정책 버전 |
| `429` | `ADDRESS_RATE_LIMITED` / `BUILDING_RATE_LIMITED` / `AI_RATE_LIMITED` | Bucket4j 분당 상한(30 / 20 / 10회) 초과 |
| `502`/`504` | `ADDRESS_PROVIDER_ERROR` / `ADDRESS_TIMEOUT` | 카카오 Local REST 오류 또는 3s 타임아웃 |
| `503` | `BUILDING_PROVIDER_UNAVAILABLE` / `POLICY_DATA_UNAVAILABLE` / `AI_UNAVAILABLE` / `SERVICE_UNAVAILABLE` | 건축HUB 장애·정책 DB 불가·Python AI 5xx/CB OPEN·Primary DB 장애 |
| `500` | `INTERNAL_ERROR` | 예기치 않은 서버 내부 오류 |

---

## 2. Feature 1 내부 REST API 계약 (14개 엔드포인트)

### 2.1 `GET /api/map/dong-clusters` (공개 허용)
- **목적**: 뷰포트(`swLat`, `swLng`, `neLat`, `neLng`) 내 법정동(`dong_level='UMD'`)별 실거래 표본 수와 중위 보증금/월세 반환 (`legal_dong` + `rent_stat` 캐시/인덱스 조회).
- **Query**: `swLat`, `swLng`, `neLat`, `neLng` (필수), `propertyType?` (`ALL|MULTI_FAMILY|OFFICETEL|SINGLE_FAMILY|APARTMENT`, 기본 `ALL`), **`leaseType?` (`WOLSE|JEONSE|ALL`, 기본 `WOLSE`)**, `areaBucket?` (`ALL|UNDER_20|20_40|40_60|OVER_60`, 기본 `ALL`), **`months` (`3|6|12|24`, 기본 `12` — `rent_stat.window_months` 사전집계 값과 1:1 일치)**.
  - `leaseType=ALL` 지정 시 `rent_stat`의 `JEONSE`·`WOLSE` 행을 각각 조인해 `wolseSummary`·`jeonseSummary`로 분리 반환하며, 최상위 `medianDepositManwon`·`medianRentManwon`은 `null`로 설정해 전·월세 혼합 왜곡을 금지한다.
- **200 data**: `{ leaseType, areaBucket, months, items: [{ bjdCode, sggCode, bjdongCode, sidoName, sigunguName, umdName, centerLat, centerLng, coordSource, txCount, medianDepositManwon: integer|null, medianRentManwon: integer|null, wolseSummary?: { txCount, medianDepositManwon, medianRentManwon }, jeonseSummary?: { txCount, medianDepositManwon }, sampleStatus }] }`
- **오류**: `400 INVALID_BOUNDS`, `400 INVALID_QUERY_PARAM`, `500 INTERNAL_ERROR`.

### 2.2 `GET /api/map/dongs/{bjdCode}/transactions` (공개 허용)
- **목적**: 법정동(또는 카카오 `coord2RegionCode` 실시간 법정동 판별 결과) 실거래 목록 및 임차유형별 통계 반환. (`리(RI)` 코드 전달 시 `LEFT(bjdCode,8)+'00'` `UMD`로 롤업)
- **Path / Query**: `bjdCode` (10자리 숫자), `propertyType?`, `leaseType?` (`WOLSE|JEONSE|ALL`, 기본 `WOLSE`), `months` (`1..24`, 기본 `12`), `page` (`0`), `size` (`20`, max `50`). **기본 정렬**: `dealDate DESC, id DESC`.
- **200 data**: `{ dong: { bjdCode, sggCode, bjdongCode, sidoName, sigunguName, umdName }, sampleStatus, sampleCount, summary: { minRentManwon, p25RentManwon, medianRentManwon, p75RentManwon, maxRentManwon, medianDepositManwon }, items: [{ id, propertyType, leaseType, buildingName, houseSubType, areaM2, areaKind: "EXCLUSIVE|TOTAL_FLOOR", floor, dealDate, depositManwon, monthlyRentManwon, contractType, useRrRight }], page, size, total, hasMore }`
- **오류**: `400 INVALID_BJD_CODE`, `400 INVALID_PAGING`, `404 LEGAL_DONG_NOT_FOUND`.

### 2.3 `GET /api/addresses/search` (공개 허용 · Rate Limit 분당 30회)
- **목적**: 카카오 `address.json` / `keyword.json` 결과를 서버 프록시에서 정규화해 반환. 좌표(`x`, `y`)는 저장·반환하지 않는다.
- **Query**: `query` (1~100자), `size` (`1..30`, 기본 `10`).
- **200 data**: `{ items: [{ addressText, roadAddressText, buildingName, bjdCode, sggCode, bjdongCode, platGbCd, bun, ji, umdName, isDetailedParcel }], hasMore }`
- **오류**: `400 ADDRESS_QUERY_INVALID`, `429 ADDRESS_RATE_LIMITED`, `502 ADDRESS_PROVIDER_ERROR`, `504 ADDRESS_TIMEOUT`.

### 2.4 `GET /api/buildings/lookup` (공개 허용 · 30일 TTL 캐시 · Rate Limit 분당 20회)
- **목적**: 건축HUB `15134735` (`getBrTitleInfo` / `getBrRecapTitleInfo`)에서 건물 용도·연면적·사용승인일·구조·세대수를 조회하고 `ON DUPLICATE KEY UPDATE`로 30일 캐싱한다. 다중 표제부 존재 시 총괄표제부 우선 → 없으면 최대 `totalAreaM2` 주건축물 표제부를 선택하며, **`ix_building_parcel` 필지 조회는 `ORDER BY fetched_at DESC LIMIT 1`** 로 1건만 반환한다. (`getBrExposPubuseAreaInfo` 전유부는 영속 저장 제외)
- **Query**: `sggCode` (5자리), `bjdongCode` (5자리), `platGbCd` (`0|1|2`, 기본 `0`), `bun` (1~4자리), `ji` (0~4자리, 기본 `0000`).
- **200 data**: `{ buildingLedgerId, mgmBldrgstPk, titleKind, buildingName, mainPurposeName, etcPurpose, structureName, useApprovalYmd, groundFloors, undergroundFloors, householdCnt, totalAreaM2, platAreaM2, isViolationChecked: false, noticeMessage: "건축HUB 공공 API는 위반건축물 여부를 제공하지 않으므로 계약 전 건축물대장 열람을 권장합니다.", fetchedAt, cacheStatus: "HIT|REFRESHED|STALE" }`
- **오류**: `400 INVALID_PARCEL_KEY`, `404 BUILDING_NOT_FOUND`, `429 BUILDING_RATE_LIMITED`, `503 BUILDING_PROVIDER_UNAVAILABLE`.

### 2.5~2.9 `home-card` CRUD (인증 필수 · 5개 · IDOR `404`)
- **공통 카드 DTO (`HomeCardItem`)**: `{ homeCardId, cardLabel, addressText, bjdCode, sggCode, bjdongCode, platGbCd, bun, ji, umdName, propertyType, leaseType: "JEONSE|WOLSE", areaM2, depositManwon, monthlyRentManwon, maintenanceFeeManwon, buildingLedgerId, latestExpenseAnalysisId, termsUpdatedAt, createdAt, updatedAt }`
- **중첩 요약 DTO**:
  - `BuildingSummaryDto`: `{ buildingLedgerId, buildingName, mainPurposeName, structureName, useApprovalYmd, groundFloors, undergroundFloors, householdCnt, totalAreaM2, isViolationChecked: false, cacheStatus: "HIT|REFRESHED|STALE" }`
  - `ExpenseSummaryDto`: `{ expenseAnalysisId, totalMonthlyBurdenManwon, calculatedLoanPaymentManwon, isStaleComparedToCard, createdAt }`
- **`leaseType` 교차 검증 & `isStaleComparedToCard`**: `POST`/`PATCH` 시 `leaseType` 미지정이면 `monthlyRentManwon == 0 ? 'JEONSE' : 'WOLSE'` 자동 판정; `JEONSE`↔`0`, `WOLSE`↔`>0` 불일치 시 `400 HOME_CARD_VALIDATION`. 조건 필드(`propertyType`/`leaseType`/`areaM2`/`depositManwon`/`monthlyRentManwon`/`maintenanceFeeManwon`) 변경 시에만 `home_card.terms_updated_at`을 갱신해 `isStaleComparedToCard = (home_card.terms_updated_at > expense_analysis.created_at)`를 결정론적으로 판정한다(`cardLabel`만 변경 시 `false` 유지).

| Method & Path | 요청 / 쿼리 상세 | 응답 스키마 & 기본 정렬 | 주요 오류 |
|---|---|---|---|
| `2.5` `GET /api/home-cards` | Query: `page` (`0`), `size` (`20`, max `50`) | `{ items: [HomeCardItem], page, size, total, hasMore }` · 기본정렬 `createdAt DESC, id DESC` (`deleted_at IS NULL`) | `400 INVALID_PAGING`, `401 AUTH_REQUIRED` |
| `2.6` `POST /api/home-cards` | Header `Idempotency-Key?` · Body `{ cardLabel?, addressText, bjdCode, sggCode, bjdongCode, platGbCd?, bun?, ji?, umdName, propertyType, leaseType?, areaM2, depositManwon, monthlyRentManwon, maintenanceFeeManwon?, buildingLedgerId? }` | `201 { card: HomeCardItem, buildingSummary?: BuildingSummaryDto }` (외부 호출 TX 밖) | `400 HOME_CARD_VALIDATION`, `401 AUTH_REQUIRED`, `409 IDEMPOTENCY_CONFLICT` |
| `2.7` `GET /api/home-cards/{homeCardId}` | Path `homeCardId` (`BIGINT`) | `200 { card: HomeCardItem, buildingSummary?: BuildingSummaryDto, latestExpenseSummary?: ExpenseSummaryDto }` | `401 AUTH_REQUIRED`, `404 HOME_CARD_NOT_FOUND` |
| `2.8` `PATCH /api/home-cards/{homeCardId}` | Body 부분수정 `{ cardLabel?, propertyType?, leaseType?, areaM2?, depositManwon?, monthlyRentManwon?, maintenanceFeeManwon?, buildingLedgerId? }` | `200 { card: HomeCardItem, expenseStaleUpdated: boolean }` (조건 변경 시 `terms_updated_at` 갱신) | `400 HOME_CARD_VALIDATION`, `401 AUTH_REQUIRED`, `404 HOME_CARD_NOT_FOUND` |
| `2.9` `DELETE /api/home-cards/{homeCardId}` | Path `homeCardId` (`BIGINT`) | `204 No Content` (`deleted_at = UTC_TIMESTAMP(6)` 소프트 삭제; 동일 `Idempotency-Key` 재사용 시 `409`) | `401 AUTH_REQUIRED`, `404 HOME_CARD_NOT_FOUND` |

### 2.10 `GET /api/home-cards/{homeCardId}/comparison` (인증 필수 · 소유권 `404` 격리)
- **목적**: 저장 카드와 같은 시군구·법정동·주택유형·**임차유형(`home_card.lease_type`)**·기간 기준으로 실거래를 비교한다.
  - `MULTI_FAMILY`, `OFFICETEL`, `APARTMENT`: 전용면적(`exclu_area_m2`) **±10%** 범위.
  - `SINGLE_FAMILY` (단독·다가구): `15126472`가 건물 전체 `totalFloorAr`만 제공하므로 `areaTolerancePct: null`로 두고 **동일 `(sgg_code, umd_name, SINGLE_FAMILY, lease_type)` 동 전체 분포**(`area_bucket='ALL'`)를 비교한다.
- **Query**: `months` (`1..24`, 기본 `12`), `limit` (`1..50`, 기본 `20`). **기본 정렬**: `dealDate DESC, id DESC`.
- **200 data**: `{ homeCardId, status: "NORMAL|INSUFFICIENT|UNAVAILABLE", asOf, sampleCount, leaseType, areaBasis: "EXCLUSIVE|BUILDING_TOTAL_FLOOR", criteria: { propertyType, leaseType, areaBucket, sggCode, umdName, months, areaM2, areaTolerancePct }, summary: { depositP25Manwon, depositMedianManwon, depositP75Manwon, rentMinManwon, rentP25Manwon, rentMedianManwon, rentP75Manwon, rentMaxManwon }, buildingSummary?, items: [{ id, buildingName, areaM2, areaKind, floor, dealDate, depositManwon, monthlyRentManwon, contractType, useRrRight }] }`
- **판정**: `sampleCount >= 5` → `NORMAL`; `1..4` → `INSUFFICIENT` (판단 보류); `0` → `UNAVAILABLE`.
- **오류**: `400 INVALID_PAGING`, `401 AUTH_REQUIRED`, `404 HOME_CARD_NOT_FOUND`.

### 2.11~2.13 `POST /api/expenses/preview`, `GET/POST /api/home-cards/{homeCardId}/expenses` (3개)
- **요청 (Preview / Save 공통)**: `{ monthlyRentManwon, maintenanceFeeManwon, loanPrincipalManwon, loanAnnualRatePct, loanRepaymentType: "INTEREST_ONLY|EQUAL_P_I|MANUAL", loanTermMonths?, manualLoanPaymentManwon?, incomeBand? }`
  - `MANUAL`이면 `manualLoanPaymentManwon`을 필수로 받고 `expense_analysis.manual_loan_payment_manwon`에 입력 원값을 보존한다. 다른 상환방식이면 이 값은 `null`이어야 한다. 계산 결과 `calculated_loan_payment_manwon`은 별도 저장한다.
- **계산 공식 (`BigDecimal`, 만원 정수 `RoundingMode.HALF_UP`)**:
  - `INTEREST_ONLY`: `round_half_up(loanPrincipalManwon * (loanAnnualRatePct / 100) / 12)`
  - `EQUAL_P_I`: `r = (loanAnnualRatePct / 100) / 12`, `PMT = P * r * (1+r)^n / ((1+r)^n - 1)` (`r == 0`이면 `P / n`)
  - `MANUAL`: `manualLoanPaymentManwon` · `totalMonthlyBurdenManwon = monthlyRentManwon + maintenanceFeeManwon + calculatedLoanPaymentManwon` (지원금 자동 차감 없음)
- **`ExpenseSnapshotDto`**: `{ expenseAnalysisId?, homeCardId?, monthlyRentManwon, maintenanceFeeManwon, loanPrincipalManwon, loanAnnualRatePct, loanRepaymentType, loanTermMonths, manualLoanPaymentManwon, calculatedLoanPaymentManwon, totalMonthlyBurdenManwon, incomeBand, comparisonSampleCount, comparisonMedianRentManwon, isStaleComparedToCard, createdAt }`
- **`2.11` `POST /api/expenses/preview`** (공개): `200 ExpenseSnapshotDto` (`expenseAnalysisId=null`). 오류: `400 EXPENSE_INPUT_INVALID`.
- **`2.12` `GET /api/home-cards/{homeCardId}/expenses`** (인증 · 소유권 `404`): Query `page`, `size`, 기본정렬 `createdAt DESC, id DESC` → `200 { items: [ExpenseSnapshotDto], page, size, total, hasMore }`. 오류: `400 INVALID_PAGING`, `401 AUTH_REQUIRED`, `404 HOME_CARD_NOT_FOUND`.
- **`2.13` `POST /api/home-cards/{homeCardId}/expenses`** (인증 · `Idempotency-Key` + `request_hash`): `201 ExpenseSnapshotDto`. 오류: `400 EXPENSE_INPUT_INVALID`, `401 AUTH_REQUIRED`, `404 HOME_CARD_NOT_FOUND`, `409 IDEMPOTENCY_CONFLICT`.

### 2.14 `POST /api/home-cards/{homeCardId}/ai-analysis` (인증 필수 · Rate Limit 분당 10회 · `Idempotency-Key`)
- **요청**: `{ expenseAnalysisId?, focusQuestion? }` (`focusQuestion` 2~500자 또는 생략, PII 마스킹 후 `user_question` 및 `prompt_snapshot_json` 저장).
- **실행 흐름**:
  1. **`comparison.sampleCount < 5`** 이면 Python AI를 호출하지 않고 `ai_analysis_log(status='DEFERRED_INSUFFICIENT_DATA')` 기록 후 `200 { status: "DEFERRED_INSUFFICIENT_DATA", reason: "동일 조건 거래 표본이 5건 미만이어서 AI 시세 판단을 보류합니다.", sampleCount }` 반환.
  2. `Idempotency-Key` + `request_hash` (`409` 충돌) 및 `(user_id, 'F1_HOUSING_EXPENSE', target_id, input_hash)` 1시간 이내 성공 이력(`ix_ai_log_cache`) 검사 (`PROVIDER_FAILED` 이력은 `idempotency_key=NULL`로 저장해 재시도 허용).
  3. Python `/internal/v1/ai/housing-analysis` 호출(8s timeout, TX 밖; 타임아웃/5xx/CB OPEN 시 DB에 `PROVIDER_FAILED` · `idempotency_key=NULL` 기록 후 **`HTTP 503 AI_UNAVAILABLE` (`ErrorEnvelope`) 반환**).
  4. **F1 전용 `AiNumericGuard`**: 응답 텍스트(`pros`, `cautions`, `preContractChecklist`) 전체에서 숫자+단위(`원/만원/억원/X억 Y만원/%/㎡/건/년/개월`)를 추출해 서버 `comparison`·`building`·`expense` DTO + 1차 파생 차분(`±1만원`/`±0.1%`/`±0.1㎡`/`건`·`년`·`개월` 정확)과 대조, 실패 시 `GUARDRAIL_BLOCKED`.
- **200 data**: `{ logId, status: "SUCCEEDED|DEFERRED_INSUFFICIENT_DATA|GUARDRAIL_BLOCKED", pros: [...], cautions: [...], preContractChecklist: [...], groundedNumbers: { myRentManwon, medianRentManwon, sampleCount, totalMonthlyBurdenManwon }, disclaimer: "입력값과 공공 실거래 기반 참고 안내이며 확정 판단이 아닙니다." }`
- **오류**: `400 AI_QUESTION_INVALID`, `401 AUTH_REQUIRED`, `404 HOME_CARD_NOT_FOUND`, `404 EXPENSE_NOT_FOUND`, `409 IDEMPOTENCY_CONFLICT`, `429 AI_RATE_LIMITED`, `503 AI_UNAVAILABLE`.

---

## 3. Feature 2 내부 REST API 계약 (10개 엔드포인트)

### 3.1~3.2 `GET /api/housing-profile`, `PUT /api/housing-profile` (인증 필수 · 2개)
- **DTO (`HousingProfileDto`)**: `{ exists, ageBand?: "UNDER_19|AGE_19_34|AGE_35_39|AGE_40_PLUS", birthYear?, regionSido?, regionSigungu?, bjdCode?, preferredRegions?: [{ regionSido, regionSigungu?, bjdCode? }], householdType?: "SINGLE|YOUTH_SINGLE|NEWLYWED|MULTI_CHILD|GENERAL", householdSize?, incomeBand?: "BELOW_50|BETWEEN_50_100|BETWEEN_100_150|ABOVE_150", isHomeless?: boolean, updatedAt? }`
- **`PUT /api/housing-profile`**: `preferredRegions` 최대 5건, 생략/`null` 조건 해제, 정확 소득(원) 미수집 (`200 HousingProfileDto`). 오류: `400 PROFILE_VALUE_INVALID`, `401 AUTH_REQUIRED`.

### 3.3 `GET /api/reference/median-income` (공개 · Caffeine 24h 캐시)
- **Query**: `year?` (4자리 연도, 미지정 시 최신 적재 `base_year`).
- **200 data**: `{ baseYear, sourceNotice, items: [{ householdSize, medianMonthlyWon, pct50Won, pct100Won, pct150Won }] }` (`householdSize ASC`).
- **오류**: `400 INVALID_YEAR`.

### 3.4 `GET /api/policies/recommendations` (선택 인증)
- **Query**: 비로그인 또는 프로필 오버라이드용 선택 파라미터 `ageBand?`, `regionSido?`, `regionSigungu?`, `householdType?`, `householdSize?`, `incomeBand?`, `isHomeless?`, `source?` (`BOKJIRO_LOCAL|BOKJIRO_NATIONAL`), `page` (`0`), `size` (`20`, max `50`). **기본 정렬**: `matchStateRank ASC` (`LIKELY`→`REVIEW_REQUIRED`→`NOT_ELIGIBLE`), `lastCheckedAt DESC`.
- **매칭 규칙**: `policy.region_sido IS NULL`(중앙부처 전국)은 지역 탈락 제외; `user_profile.preferred_regions_json` 중 1개라도 지자체 정책과 일치하면 지역 충족; 자유 텍스트/미입력 항목은 `REVIEW_REQUIRED`.
- **200 data**: `{ asOf, profileCompleteness, items: [{ policyId, policyVersionId, versionNo, title, source, regionSido, regionSigungu, supportCycle, provisionType, onlineApplyYn, matchState: "LIKELY|REVIEW_REQUIRED|NOT_ELIGIBLE", ruleChecks: [{ ruleKey, checkResult, evidenceExcerpt }], detailUrl, effectiveStartYmd, effectiveEndYmd, lastCheckedAt }], page, size, total, hasMore }`
- **오류**: `400 PROFILE_VALUE_INVALID`, `400 INVALID_PAGING`, `503 POLICY_DATA_UNAVAILABLE`.

### 3.5 `GET /api/policies/search` (공개 · 표준 페이징)
- **Query**: `q?`, `regionSido?`, `regionSigungu?`, `source?` (`BOKJIRO_LOCAL|BOKJIRO_NATIONAL`), `lifeTag?`, `themeTag?`, `onlineOnly?` (`boolean`), `page` (`0`), `size` (`20`, max `50`).
- **실행계획 및 입력 새니타이저 규약**: `q` 입력 시 Boolean 연산자(`+ - * < > ( ) ~ @ "`)를 제거/이스케이프한 뒤 정제 문자열 2자 미만이면 `400 INVALID_QUERY_PARAM` 반환; 2자 이상이면 `policy p JOIN policy_version pv ON pv.id = p.active_version_id`에서 비정규화 `pv.title` 포함 **단일 테이블 `MATCH(pv.title, pv.summary_text, pv.target_text, pv.benefit_text) AGAINST(#{sanitizedQ} IN BOOLEAN MODE)` (`fx_pv_search` `ngram`)** 만 사용해 2테이블 `OR` 풀스캔을 방지한다. **기본 정렬**: `relevance DESC, pv.last_checked_at DESC`.
- **200 data**: `{ items: [{ policyId, policyVersionId, versionNo, title, source, regionSido, regionSigungu, deptName, supportCycle, provisionType, onlineApplyYn, summarySnippet, detailUrl, effectiveStartYmd, effectiveEndYmd, lastCheckedAt }], page, size, total, hasMore }`
- **오류**: `400 INVALID_QUERY_PARAM`, `400 INVALID_PAGING`, `503 POLICY_DATA_UNAVAILABLE`.

### 3.6 `GET /api/policies/{policyId}` (공개)
- **Query**: `policyVersionId?` (F3 고정 버전 재조회 지원; 미지정 시 `policy.active_version_id` 사용).
- **200 data**: `{ policyId, policyVersionId, versionNo, title, source, regionSido, regionSigungu, deptName, supportCycle, provisionType, applyMethod, onlineApplyYn, detailUrl, sourceModifiedYmd, effectiveStartYmd, effectiveEndYmd, blocks: { summaryText, targetText, selectionText, benefitText, applicationText, contactText }, resources: [{ id, resourceType: "APPLY_STEP|REQUIRED_FORM|CONTACT|WEBSITE|BASE_LAW", title, description, resourceUrl, displayOrder }], lastCheckedAt }`
- **오류**: `400 POLICY_ID_INVALID`, `404 POLICY_NOT_FOUND`, `404 POLICY_VERSION_NOT_FOUND`, `410 POLICY_VERSION_UNAVAILABLE`.

### 3.7 `POST /api/policies/{policyId}/ai-qa` (인증 필수 · Rate Limit 분당 10회 · `Idempotency-Key`)
- **요청**: `{ policyVersionId?, userQuestion }` (`userQuestion` 2~500자, PII 마스킹 적용).
- **가드레일 (F2 전용)**: Chroma `target_type='POLICY_VERSION' AND target_id == targetVersionId` 하드 필터로 검색된 청크·`policy_version` 전 텍스트/일자 필드·`policy_resource` 수치와만 대조(`citations.length >= 1` 필수; F1 DTO 대조 금지). AI 장애 시 `idempotency_key=NULL` · `PROVIDER_FAILED` 저장 후 `HTTP 503 AI_UNAVAILABLE` 반환.
- **200 data**: `{ logId, policyId, policyVersionId, status: "SUCCEEDED|GUARDRAIL_BLOCKED", answer, citations: [{ resourceId?, sectionLabel, excerpt, sourceUrl }], requiredForms: [{ title, downloadUrl }], disclaimer: "공고 원문 기반 안내이며 최종 자격 결정은 주관기관 심사에 따릅니다." }`
- **오류**: `400 AI_QUESTION_INVALID`, `401 AUTH_REQUIRED`, `404 POLICY_NOT_FOUND`, `404 POLICY_VERSION_NOT_FOUND`, `409 IDEMPOTENCY_CONFLICT`, `410 POLICY_VERSION_UNAVAILABLE`, `429 AI_RATE_LIMITED`, `503 AI_UNAVAILABLE`.

### 3.8~3.9 `GET /api/notices`, `GET /api/notices/{noticeId}` (공개 · 마이홈 `15108420` · 2개)
- **`GET /api/notices`**: **`WHERE is_active = 1` 선두 인덱스 `ix_housing_notice_active_end (is_active, notice_kind, status_name, end_ymd)`** 와 동기화된 `active_snapshot_json`만 조회해 무필터 기본 목록에서도 풀스캔(`type=ALL`) 0건 보장 (`q` 입력 시 Boolean 연산자 제거·2자 이상 검증 후 `fx_notice_search` `ngram` 사용).
  - **Query**: `noticeKind?` (`RENTAL|SALE`), `brtcCode?`, `signguCode?`, `statusName?`, `q?`, `groupByPblanc` (`true` 기본: `(notice_kind, pblanc_id)` 대표 그룹화; `false` 호별 row), `page` (`0`), `size` (`20`, max `50`). **기본 정렬**: `endYmd ASC, id DESC`.
  - **200 data**: `{ items: [{ noticeId, noticeKind, pblancId, houseSn, title, statusName, supplyInsttName, houseTypeName, supplyTypeName, brtcCode, brtcName, signguCode, signguName, complexName, beginYmd, endYmd, winnerAnnounceYmd, totalSupplyCount, unitOptionCount, minDepositWon, minMonthlyRentWon, amountUnitVerified, noticeUrl, activeVersionNo, lastCheckedAt }], page, size, total, hasMore }`. 오류: `400 INVALID_QUERY_PARAM`, `400 INVALID_PAGING`.
- **`GET /api/notices/{noticeId}`**: `active_snapshot_json` 기준 마이홈 **32개(임대)/27개(분양) 전체 필드** 반환:
  - **200 data**: `{ noticeId, noticeKind, pblancId, houseSn, beforePblancId, statusName, title, supplyInsttName, houseTypeName, supplyTypeName, brtcCode, brtcName, signguCode, signguName, fullAddress, roadName, refLegalDongName, pnu, complexName, heatMethodName, totalHouseholdCount, supplyHoCount, rcritPblancYmd, beginYmd, endYmd, winnerAnnounceYmd, totalSupplyCount, minDepositRaw, minMonthlyRentRaw, minDownPaymentRaw, minMidPaymentRaw, minBalanceRaw, minDepositWon, minMonthlyRentWon, amountUnitVerified, unitNoticeMessage, noticeUrl, pcUrl, mobileUrl, contactText, activeVersionNo, lastCheckedAt }`. 오류: `400 NOTICE_ID_INVALID`, `404 NOTICE_NOT_FOUND`.

### 3.10 `POST /api/notices/{noticeId}/ai-qa` (인증 필수 · Rate Limit 분당 10회 · `Idempotency-Key`)
- **요청**: `{ userQuestion }` (`2~500자`, PII 마스킹 적용).
- **가드레일 & 범위 투명성**: Chroma `target_type='HOUSING_NOTICE' AND target_id == noticeId AND content_hash == activeContentHash` 하드 필터 및 F2 `AiNumericGuard`(`active_snapshot_json` + 검색 청크 대조) 적용. AI 장애 시 `idempotency_key=NULL` · `PROVIDER_FAILED` 저장 후 `HTTP 503 AI_UNAVAILABLE` 반환.
- **200 data**: `{ logId, noticeId, activeVersionNo, status: "SUCCEEDED|GUARDRAIL_BLOCKED", answer, citations: [{ sectionLabel, excerpt, sourceUrl }], metadataScopeNotice: "마이홈 공고 기본·임대조건 API 메타데이터 기준 안내이며 상세 자격·평면도는 공식 공고 URL 확인이 필요합니다.", disclaimer: "공고 메타데이터 기반 안내이며 최종 자격 결정은 공급기관 공고문에 따릅니다." }`
- **오류**: `400 NOTICE_ID_INVALID`, `400 AI_QUESTION_INVALID`, `401 AUTH_REQUIRED`, `404 NOTICE_NOT_FOUND`, `409 IDEMPOTENCY_CONFLICT`, `429 AI_RATE_LIMITED`, `503 AI_UNAVAILABLE`.

---

## 4. Spring Boot ↔ 내부 서비스 API 계약 (`/internal/v1/*`, 4개)

- 공통 헤더: `X-Internal-Token` (Web·Batch·Python 공유 시크릿), `X-Request-Id`, `traceparent`. 외부 Nginx/Ingress에서 `/internal/**` 경로는 `403/404` 차단한다.
- **버전 격리 검색 불변식**: `/internal/v1/ai/policy-qa`는 Chroma 벡터 검색 시 반드시 메타데이터 하드 필터 **`target_type == request.targetType AND target_id == request.targetVersionId`** (공고의 경우 `target_id == noticeId AND content_hash == activeContentHash`)를 강제해 비동기 `RETIRE_INDEX` 완료 전이라도 직전 `SUPERSEDED` 버전 청크가 절대 검색·인용되지 않도록 보장한다.

| Method & Path | 호출자 → 수신자 | Timeout | 요청 핵심 | 응답 / 동작 |
|---|---|---|---|---|
| `POST /internal/v1/rag/index-jobs` | Outbox Worker → Python RAG | 15s | `{ eventId, action: "UPSERT"\|"RETIRE", targetType, targetId, contentHash, title?, sections?: [...] }` (`REBUILD_INDEX`는 `UPSERT`로 호출) | `{ status: "SUCCEEDED", chunkCount, embeddingModel }` (`RETIRE`는 구버전 벡터 삭제) |
| `POST /internal/v1/ai/housing-analysis` | `ai-gateway` → Python AI | 8s | `{ requestId, homeCard, comparisonSummary, buildingLedger?, expense, focusQuestion? }` | `{ pros: [], cautions: [], preContractChecklist: [], modelName }` (숫자 검증은 Spring F1 `AiNumericGuard` 본문 파싱) |
| `POST /internal/v1/ai/policy-qa` | `ai-gateway` → Python AI | 8s | `{ requestId, targetType, targetId, targetVersionId?, contentHash?, title, userQuestion, structuredResources: [...] }` | `{ answer, citations: [...], modelName }` (숫자 검증은 Spring F2 `AiNumericGuard` 청크/전 텍스트 대조) |
| `POST /internal/v1/cache/evict` | Batch Profile → Web Profile | 3s | `{ scope: "ALL"\|"RENT_STAT"\|"MEDIAN_INCOME", ingestRunId, evictedAt }` | `200 { evictedCaches: [...] }` (Web Caffeine 즉시 무효화) |

---

## 5. 외부 배치·동기화 계약 (4개 파이프라인)

1. **실거래 배치 (`15126473`, `15126475`, `15126472`, `15126474`)**: `ingest_run.active_source` InnoDB 배타 락 획득 → 시군구×월 XML 호출(TX 밖, `numOfRows=1000` 페이지네이션, 청크별 KST 기준 `api_call_count` 누적) → `15126472` `totalFloorAr` 결측/0 행 `skipped_count` 사전 격리 → `deposit`/`preDeposit` 쉼표 제거 + `lease_type`(`JEONSE`/`WOLSE`) 분류 → `dedupe_hash + occurrence_seq` 멱등 upsert (`ingest_run_id = :runId`) → 무오류 완주 시 `DELETE FROM rent_transaction WHERE source=:src AND sgg_code=:sgg AND deal_ym=:ym AND ingest_run_id <> :runId` 취소건 정리 → `area_bucket`/`window_months(3/6/12/24)` `rent_stat` 재집계 → `POST /internal/v1/cache/evict` + 워터마크.
2. **건축HUB 조회 (`15134735`)**: `home_card` 생성 또는 `GET /api/buildings/lookup` 시 `ORDER BY fetched_at DESC LIMIT 1`로 30일 TTL `building_ledger` 캐시 조회 후 미스/만료 시에만 API 호출(TX 밖) → 다중 표제부 우선순위 적용 후 `ON DUPLICATE KEY UPDATE` upsert.
3. **복지로 정책 배치 (`15108347`, `15090532`)**: `15108347` (`<wlfareInfoDtlCd>`/`<wlfareInfoReldNm>`/`<wlfareInfoReldCn>`, `<applmetList>` 미제공)과 `15090532` (`<servSeCode>`/`<servSeDetailNm>`/`<servSeDetailLink>`, `<applmetList>`, `<basfrmList>`)의 이종 XML 파서를 분리 적용한다. `15090532`는 주거(`36건`) 일일 전수 점검(`<= 37 calls/일`) 및 `api_call_count`를 기록한다. 현재 `ACTIVE`/최신 버전과 `content_hash`가 다를 때(또는 Runbook #5/`CURATED_RULE` 명시 재발행 시 `ix_policy_version_hash` 비고유 인덱스 허용) `policy_version(title, INDEXING, rule_status='DONE')` + `outbox_event(UPSERT_INDEX)`를 커밋 → `PROCESSING > 5m` Sweeper(`status` 선평가 후 `retry_count+1`) → Chroma 완료 후 단조 `active_version_no` CAS 전환 및 직전 버전 `RETIRE_INDEX` 발행(복구용 `REBUILD_INDEX`는 강제 재색인 후 `'SENT'` 마감).
4. **마이홈 공고 배치 (`15108420`)**: 임대/분양 목록 조회 → `legal_dong` (`brtcNm`/`signguNm` + `LEFT(pnu,5)`) 기반 `brtc_code`/`signgu_code` 파생 → TX1에서 `version_no = version_no + 1`, `row_version = row_version + 1`, `pending_snapshot_json`, `index_status='PENDING'`, `outbox_event(UPSERT_INDEX, { contentHash, versionNo, rowVersion })` 커밋 → RAG 색인 완료 시 TX2가 `WHERE id = :id AND row_version = :expected AND content_hash = :eventContentHash AND active_version_no < :eventVersionNo`로 `active_snapshot_json` 및 **모든 검색·필터 스칼라 컬럼(`title`, `complex_name`, `full_address`, `brtc_code`, `signgu_code`, `status_name`, `begin_ymd`, `end_ymd`, `min_deposit_won`, `min_monthly_rent_won`, `notice_url`)** 을 원자 교체 + 이전 다른 해시 `RETIRE_INDEX` 발행(`REBUILD_INDEX`는 CAS/`RETIRE` 스킵).

## 선택 기능 제안: 전역 주거 상담 (`S-09`, P2 · 계약 미확정)

아래는 기존 확정 **24+4 API 계약 수에 포함하지 않는 제안**이다. `S-04` 계산과 `S-07`·`S-08` 원문 조회는 이 기능 없이 완결된다. 기존 `POST /api/home-cards/{id}/ai-analysis`, `POST /api/policies/{id}/ai-qa`, `POST /api/notices/{id}/ai-qa`는 P2 선택 호출로 분류하고 상세 화면에서 자동 호출하지 않는다.

- **제안 엔드포인트**: `POST /api/advisor/ask` (인증·Rate Limit·Idempotency-Key·PII 마스킹은 설계 확정 시 기존 AI 계약과 정합화).
- **요청 후보**: `{ question, selectedBjdCodes: string[], homeCardId?, expenseAnalysisId?, weights: { monthlyBurden, policyCandidates, transactionEvidence } }`. 가중치는 각각 0~100, 합계 100. 클라이언트가 가격·자격·정책 버전의 수치를 임의로 보내지 않고 서버가 소유권과 최신 승인 스냅샷을 재조회한다.
- **응답 후보**: `{ status: "SUCCEEDED|INSUFFICIENT_EVIDENCE|UNAVAILABLE", rankedAreas?: [{ bjdCode, score, reasons, transactionSampleCount, monthlyBurdenWon?, policyCandidateCount, asOf }], answer?, citations: [{ sourceType, sourceId, versionId?, sourceUrl?, asOf }], caveats: string[] }`. `rankedAreas`는 사용자가 선택한 클러스터 범위 안에서 서버의 명시적 가중 규칙으로만 산출한다. AI는 순위를 임의 변경하지 않고 근거를 설명한다.
- **보수적 경계**: 거래 표본 5건 미만, 금액 단위 미검증, 정책 원문·자격 근거 부재 시 해당 비교를 보류한다. `LIKELY`는 수급 확정이 아니며, 통근·치안·시설 접근성처럼 현재 수집하지 않는 데이터는 점수에 넣지 않는다. AI 장애 시 상담만 실패하고 지도·지출 계산·정책 원문은 유지한다.
