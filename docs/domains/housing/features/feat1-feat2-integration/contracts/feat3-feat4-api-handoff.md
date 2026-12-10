# Feature 3·4 API 및 데이터 전달 명세

> 목적: Feature 1·2 구현자가 Feature 3·4 구현자에게 제공해야 하는 조회 API, DTO, 참조 테이블, 소유권 경계를 정의한다.
>
> 기준 문서: Feature 3·4 담당자가 제공한 `00_PRD.html`, `01_화면정의서.html`, `02_사용자_워크플로우.html`, `03_MySQL_ERD.html` 및 본 Feature 1·2 통합 PRD.

## 1. 담당 범위

### Feature 1·2가 제공하는 것

- 사용자가 선택한 집 카드의 기본 정보
- 건물대장 요약 정보
- 저장된 월 지출 스냅샷
- 주변 실거래 비교 결과
- 연결된 복지정책·마이홈 공고의 참조 및 원문 링크
- Feature 3으로 전환할 때 사용하는 참조 envelope

### Feature 3·4가 소유하는 것

- 계약 등록·수정·삭제
- 계약 시작일·종료일·갱신일
- 입주 체크리스트·하자 메모·사진 메타데이터
- 반환 예정금·실제 반환금·미반환금 기록
- 계약별 알림 및 일정
- 보증금 반환 상담 세션·질문·답변

Feature 3·4는 `home_card`, `building_ledger`, `expense_analysis`를 다시 만들지 않는다. 해당 테이블은 Feature 1·2의 소유이며, Feature 3·4는 ID를 논리 참조한다.

## 2. Feature 3·4가 호출할 공개 API

### 2.1 집 카드 목록

```http
GET /api/home-cards?page=0&size=20
Authorization: Bearer <access-token>
```

사용 목적:

- 계약 등록 대상 선택
- 내 계약 화면에서 연결 가능한 집 목록 표시

응답 핵심:

```json
{
  "items": [
    {
      "homeCardId": 42,
      "cardLabel": "회사 근처 집",
      "addressText": "서울시 ...",
      "bjdCode": "1168010100",
      "propertyType": "OFFICETEL",
      "leaseType": "WOLSE",
      "areaM2": 23.4,
      "depositManwon": 10000,
      "monthlyRentManwon": 50,
      "maintenanceFeeManwon": 8,
      "buildingLedgerId": 108,
      "latestExpenseAnalysisId": 315,
      "termsUpdatedAt": "2026-12-08T02:00:00Z",
      "createdAt": "2026-12-08T02:00:00Z",
      "updatedAt": "2026-12-08T02:00:00Z"
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1,
  "hasMore": false
}
```

### 2.2 집 카드 상세

```http
GET /api/home-cards/{homeCardId}
Authorization: Bearer <access-token>
```

사용 목적:

- 계약 등록 전 집 정보 확인
- 계약 상세에서 계약 당시 기준 집 정보 표시
- 반환 상담에 전달할 주소·보증금·월세의 기준값 확인

응답:

```json
{
  "card": { "...HomeCardItem": "..." },
  "buildingSummary": {
    "buildingLedgerId": 108,
    "buildingName": "...",
    "mainPurposeName": "업무시설",
    "structureName": "철근콘크리트구조",
    "useApprovalYmd": "20200101",
    "groundFloors": 15,
    "undergroundFloors": 2,
    "householdCnt": 240,
    "totalAreaM2": 18400.5,
    "isViolationChecked": false,
    "cacheStatus": "HIT"
  },
  "latestExpenseSummary": {
    "expenseAnalysisId": 315,
    "totalMonthlyBurdenManwon": 82,
    "calculatedLoanPaymentManwon": 24,
    "isStaleComparedToCard": false,
    "createdAt": "2026-12-08T02:00:00Z"
  }
}
```

### 2.3 건물대장 요약 조회

```http
GET /api/buildings/lookup?sggCode={sggCode}&bjdongCode={bjdongCode}&platGbCd={platGbCd}&bun={bun}&ji={ji}
```

사용 목적:

- 계약 전 건물 정보 표시
- Feature 4 상담 화면의 건물 근거 표시

주의:

- 좌표는 제공하지 않는다.
- 건축HUB API는 위반건축물 여부를 제공하지 않으므로 `isViolationChecked=false`와 안내문을 그대로 표시한다.
- 30일 캐시 결과일 수 있으므로 `cacheStatus`, `fetchedAt`을 함께 표시한다.

### 2.4 월 지출 스냅샷 목록

```http
GET /api/home-cards/{homeCardId}/expenses?page=0&size=20
Authorization: Bearer <access-token>
```

사용 목적:

- 계약 등록 시점의 월 부담 참고
- 계약 상세·반환 상담에서 당시 월세·관리비·대출부담 확인

응답 핵심:

```json
{
  "items": [
    {
      "expenseAnalysisId": 315,
      "homeCardId": 42,
      "monthlyRentManwon": 50,
      "maintenanceFeeManwon": 8,
      "loanPrincipalManwon": 5000,
      "loanAnnualRatePct": 3.2,
      "loanRepaymentType": "EQUAL_P_I",
      "loanTermMonths": 240,
      "manualLoanPaymentManwon": null,
      "calculatedLoanPaymentManwon": 24,
      "totalMonthlyBurdenManwon": 82,
      "isStaleComparedToCard": false,
      "createdAt": "2026-12-08T02:00:00Z"
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1,
  "hasMore": false
}
```

### 2.5 주변 실거래 비교

```http
GET /api/home-cards/{homeCardId}/comparison?months=12&limit=20
Authorization: Bearer <access-token>
```

사용 목적:

- 계약 당시 주변 시세 근거 표시
- 보증금 반환 상담 시 계약금액과 주변 거래 분포를 참고정보로 표시

응답 핵심:

```json
{
  "homeCardId": 42,
  "status": "NORMAL",
  "asOf": "2026-12-08T02:00:00Z",
  "sampleCount": 18,
  "leaseType": "WOLSE",
  "areaBasis": "EXCLUSIVE",
  "criteria": {
    "propertyType": "OFFICETEL",
    "areaM2": 23.4,
    "areaTolerancePct": 10,
    "months": 12
  },
  "summary": {
    "depositP25Manwon": 8500,
    "depositMedianManwon": 9500,
    "depositP75Manwon": 10500,
    "rentMinManwon": 45,
    "rentMedianManwon": 50,
    "rentP75Manwon": 58
  },
  "buildingSummary": { "...BuildingSummaryDto": "..." },
  "items": []
}
```

`status`가 `INSUFFICIENT` 또는 `UNAVAILABLE`이면 Feature 3·4는 판단을 확정하지 않고 “참고 데이터 부족” 상태로 표시한다.

### 2.6 API와 테이블의 매핑

| API | Feature 1·2 조회 원천 | Feature 3·4가 보관할 값 |
|---|---|---|
| `GET /api/home-cards` | `home_card` + 선택적 `building_ledger` | 선택된 `homeCardId`와 화면 표시용 snapshot |
| `GET /api/home-cards/{id}` | `home_card`, `building_ledger`, 최신 `expense_analysis` | 계약 생성 시 참조 ID와 계약 당시 표시 snapshot |
| `GET /api/home-cards/{id}/expenses` | `expense_analysis` | 상담 사실에 포함할 때 `input_snapshot`에 복사 |
| `GET /api/home-cards/{id}/comparison` | `rent_transaction`·`rent_stat` 집계 결과 | `asOf`, `sampleCount`, `criteria`, `summary`만 상담 근거로 기록 |
| `GET /api/buildings/lookup` | `building_ledger` 또는 30일 캐시 조회 | `buildingLedgerId`, `cacheStatus`, `fetchedAt` |
| `GET /api/policies/{id}?policyVersionId=...` | `policy`, `policy_version`, `policy_resource`, `policy_rule` | `policyId`, `policyVersionId`, 공식 URL·인용 근거 |
| `GET /api/notices/{id}` | `housing_notice` | `noticeId`, `activeVersionNo`, 공식 URL·공고 기준일 |

응답 DTO에 없는 DB 컬럼은 계약상 제공되지 않는다. 특히 `rent_transaction` 원본 행, `user_profile` 원문, 공공 API 원문 XML/JSON 전체는 Feature 3·4의 입력 스키마가 아니다.

### 2.7 정책·공고 참조

계약 또는 반환 상담 화면에서 연결된 정책·공고의 공식 원문을 보여줄 때만 호출한다.

```http
GET /api/policies/{policyId}?policyVersionId={policyVersionId}
GET /api/notices/{noticeId}
```

정책은 `policyVersionId`를 전달받은 경우 해당 버전을 고정해 재조회한다. 최신 버전으로 자동 교체하지 않는다.

공고·정책 API는 최종 자격이나 법률적 판단을 확정하지 않는다. Feature 4 상담 결과에도 공식 원문 링크와 면책 문구를 유지한다.

## 3. Feature 3 전환용 참조 envelope

계약 등록 화면으로 이동할 때 React navigation state 또는 서버 간 내부 계약으로 아래 참조만 전달한다.

```json
{
  "schemaVersion": "1.1.0",
  "generatedAt": "2026-12-08T03:00:00Z",
  "expiresAt": "2026-12-08T03:15:00Z",
  "homeCardRef": {
    "homeCardId": 42,
    "buildingLedgerId": 108,
    "expenseAnalysisId": 315,
    "asOf": "2026-12-08T02:00:00Z",
    "status": "NORMAL"
  },
  "policyRefs": [
    {
      "policyId": 501,
      "policyVersionId": 8801,
      "title": "청년 월세 지원",
      "source": "LOCAL_WELFARE",
      "asOf": "2026-12-08T02:00:00Z",
      "sourceUrl": "https://example.go.kr/policy/501"
    }
  ],
  "housingNoticeRefs": [
    {
      "noticeId": 701,
      "activeVersionNo": 3,
      "title": "청년 공공임대 모집공고",
      "endYmd": "2026-12-31",
      "sourceUrl": "https://example.go.kr/notice/701"
    }
  ]
}
```

위 JSON의 주소·정책명·금액은 구조를 설명하기 위한 예시다. 실제 구현에서는 F1·2 API 응답값을 사용하며, `sourceUrl`은 F1·2가 저장한 공식 링크만 전달한다.

Feature 3 백엔드는 envelope를 신뢰하지 않고 다음을 재검증한다.

1. 인증 사용자와 `homeCardId`의 소유권
2. `buildingLedgerId`, `expenseAnalysisId`의 연결 관계
3. `policyVersionId`의 존재와 사용 가능 여부
4. `expiresAt` 15분 만료 여부
5. 지원하지 않는 `schemaVersion` 여부

## 4. 테이블 참조와 소유권

### 4.1 Feature 3·4가 읽을 수 있는 Feature 1·2 테이블

아래 테이블은 Feature 1·2가 소유한다. Feature 3·4는 DB에서 직접 수정하지 않고, 반드시 공개 API 또는 내부 `HousingContext`로 읽는다.

| 테이블 | F3·4가 받는 식별자 | 허용 컬럼/DTO | 용도 | 관계 성격 |
|---|---|---|---|---|
| `home_card` | `homeCardId` | `id`, `user_id`(서버 검증용), `card_label`, `address_text`, `bjd_code`, `sgg_code`, `bjdong_code`, `property_type`, `lease_type`, `area_m2`, `deposit_manwon`, `monthly_rent_manwon`, `maintenance_fee_manwon`, `building_ledger_id`, `terms_updated_at`, `updated_at` | 계약 대상 집의 기준 정보 | `home_card.id → lease.home_id` 논리 handoff |
| `building_ledger` | `buildingLedgerId` 또는 `home_card.building_ledger_id` | `id`, `mgm_bldrgst_pk`, `sgg_code`, `bjdong_code`, `plat_gb_cd`, `bun`, `ji`, `building_name`, `main_purpose_name`, `use_approval_ymd`, `ground_floors`, `hhld_cnt`, `total_area_m2`, `expires_at` | 계약·상담 시 건물 근거와 캐시 기준일 표시 | `home_card.building_ledger_id → building_ledger.id` 물리 FK |
| `expense_analysis` | `expenseAnalysisId` 또는 `homeCardId` 최신값 | `id`, `home_card_id`, `monthly_rent_manwon`, `maintenance_fee_manwon`, `loan_principal_manwon`, `loan_annual_rate_pct`, `loan_repayment_type`, `loan_term_months`, `calculated_loan_payment_manwon`, `total_monthly_burden_manwon`, `comparison_sample_count`, `created_at` | 계약 등록 전 월 부담 참고, 상담 사실 snapshot | `home_card.id → expense_analysis.home_card_id` 물리 FK |
| `rent_transaction` | 직접 노출하지 않음 | `/comparison`의 `sampleCount`, `asOf`, `criteria`, `summary`, 선택 거래 목록 DTO만 | 계약금액·주변 시세 비교 참고 | 원천 테이블 직접 참조 금지 |
| `rent_stat` | 직접 노출하지 않음 | `/comparison`의 분위수·표본 기준 DTO만 | 시세 집계 기준 표시 | 원천 테이블 직접 참조 금지 |
| `policy` | `policyId` | `id`, `source`, `external_id`, `title`, `region_sido`, `region_sigungu`, `dept_name`, `detail_url`, `active_version_id`, `active_version_no` | 연결 정책의 식별·소유 기관·최신 활성 버전 확인 | `policy.id → policy_version.policy_id` 물리 FK |
| `policy_version` | `policyVersionId` | `id`, `policy_id`, `version_no`, `title`, `content_hash`, `effective_start_ymd`, `effective_end_ymd`, `summary_text`, `target_text`, `selection_text`, `benefit_text`, `application_text`, `contact_text`, `status`, `activated_at` | 상담 답변의 정책 버전 고정·근거 표시 | `policy_version.id → policy_resource/rule` 1:N |
| `policy_resource` | `policyVersionId` 응답에 포함 | `resource_type`, `display_order`, `service_code`, `title`, `description`, `resource_url` | 신청·법령·문의 공식 링크 | 정책 버전 하위 리소스 |
| `policy_rule` | `policyVersionId` 응답에 포함 | `rule_key`, `operator`, `rule_value_json`, `rule_origin`, `is_mandatory`, `evidence_excerpt` | 상담 시 매칭 근거를 참고정보로 표시 | 자격 확정이 아닌 판정 근거 |
| `housing_notice` | `noticeId` | `id`, `notice_kind`, `pblanc_id`, `house_sn`, `title`, `supply_instt_name`, `house_type_name`, `full_address`, `rcrit_pblanc_ymd`, `begin_ymd`, `end_ymd`, `notice_url`, `pc_url`, `mobile_url`, `is_active`, `active_version_no`, `amount_unit_verified` | 공고 원문·공식 링크·공고 기준일 표시 | F2 소유 snapshot read-only |

`user_profile`은 전체 행을 넘기지 않는다. 정책 매칭 결과에서 필요한 지역·가구 유형·소득 구간의 **판정 결과와 근거만** DTO로 전달하며, 생년·정확 소득·주거취약 원문은 F3·4에 제공하지 않는다.

### 4.2 Feature 3·4가 새로 소유하고 저장하는 테이블

| 테이블 | 주요 키/참조 | 책임 |
|---|---|---|
| `lease` | `lease_id PK`, `home_id` 논리 참조 | `home_card`와 연결된 계약의 생명주기·삭제 상태 |
| `lease_version` | `lease_version_id PK`, `lease_id FK` | 보증금·월세·계약 시작/종료일의 버전 이력 |
| `move_in_check` | `check_id PK`, `lease_id FK` | 입주 체크 항목·확인일 |
| `reminder` | `reminder_id PK`, `lease_version_id FK` | 만료·갱신·반환 일정 알림 |
| `refund` | `refund_id PK`, `lease_id FK`, `request_key UK` | 반환 예정·실제 입금·멱등 처리 |
| `consultation_case` | `case_id PK`, `lease_id FK` | 반환 상담 사건과 사용자가 제출한 사실 |
| `ai_analysis` | `analysis_id PK`, `case_id FK`, `lease_version_id FK` | 특정 상담 revision·계약 버전에 고정된 분석 결과 |
| `source_chunk` | `chunk_id PK` | 법령·기관 원문 검색 조각 |
| `analysis_citation` | `(analysis_id, chunk_id) PK/FK` | AI 답변과 공식 원문 조각의 인용 관계 |

### 4.3 통합 관계와 금지할 관계

```text
home_card (F1) ──논리 handoff: homeCardId──> lease (F3)
building_ledger (F1) ──home_card.building_ledger_id──> home_card
home_card (F1) ──home_card_id──> expense_analysis (F1)
lease (F3) ──1:N──> lease_version / move_in_check / refund / consultation_case
lease_version (F3) ──1:N──> reminder
consultation_case (F4) ──1:N──> ai_analysis
ai_analysis (F4) ──N:M──> source_chunk (analysis_citation 경유)
policy_version / housing_notice (F2) ──policyRefs·housingNoticeRefs──> 상담 화면
```

- F3·4의 `lease.home_id`는 `home_card.id`를 의미하지만 DB 물리 FK로 강제하지 않는 논리 참조다. 계약 생성·수정마다 인증 사용자, 삭제 여부, 최신 `updated_at`을 서버에서 재검증한다.
- `building_ledger_id`, `expense_analysis_id`도 계약 테이블에 복사해 원본을 대체하지 않는다. 계약 시점의 표시값이 필요하면 F3·4 소유 snapshot 컬럼에 별도로 저장하고 원본 ID를 함께 보존한다.
- `rent_transaction`, `rent_stat`, `policy_version`, `housing_notice`에 F3·4가 직접 INSERT/UPDATE/DELETE하거나 외부 API를 직접 호출하지 않는다.
- `policyRefs`와 `housingNoticeRefs`는 `policyVersionId`, `noticeId`, `asOf`, `sourceUrl`만 전달하며, 상담 결과가 최신 정책으로 자동 갱신되지 않도록 버전을 고정한다.

`rent_transaction`, `rent_stat`, `policy*`, `housing_notice`에 Feature 3·4가 직접 쓰기 작업을 하면 안 된다.

## 5. Feature 3·4가 별도로 정의해야 하는 API

현재 Feature 1·2 PRD에는 계약·반환금 테이블의 쓰기 API가 포함되어 있지 않다. 친구가 만든 화면을 구현하려면 Feature 3·4에서 아래 API를 별도 소유·정의한다.

```http
POST   /api/contracts
GET    /api/contracts
GET    /api/contracts/{contractId}
PATCH  /api/contracts/{contractId}
DELETE /api/contracts/{contractId}

POST   /api/contracts/{contractId}/move-in-checks
POST   /api/contracts/{contractId}/renewals
POST   /api/contracts/{contractId}/deposit-returns

POST   /api/contracts/{contractId}/consultations
POST   /api/consultations/{consultationId}/messages
GET    /api/consultations/{consultationId}
```

위 API의 요청·응답과 테이블은 Feature 3·4 담당자가 확정한다. 단, 계약 생성 요청에는 최소한 `homeCardId`를 포함하고, 서버에서 Feature 1·2의 `GET /api/home-cards/{homeCardId}`로 소유권과 기준값을 재검증한다.

## 6. 제공하지 않는 데이터

- 공공데이터포털 서비스 키와 Kakao 키
- 주민등록번호·정확한 소득 원문
- Kakao 좌표 `x`, `y`
- Feature 1·2의 AI 대화 원문
- 외부 API 원본 XML 전체
- 사용자의 `user_profile` 전체 원본

## 7. 기존 정본 참조 위치

- 전체 API 상세: [`api-and-data-contracts.md`](api-and-data-contracts.md)
- Feature 3 전환 envelope: [`feat3-handoff.md`](feat3-handoff.md)
- 전체 테이블·컬럼·제약: [`mvp-erd.md`](mvp-erd.md)
- 화면별 API 추적: [`screen-api-traceability.md`](../experience/screen-api-traceability.md)
- 전체 PRD HTML: [`prd.html`](../prd.html)
