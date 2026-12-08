# 채택 14개 기능별 세부 UX·흐름·추적 계약 (42장면)

| 항목 | 내용 |
|---|---|
| 상태 | `review` · 14개 채택 기능 · 42개 세부 장면 · 애플리케이션 미구현 |
| 정본 데이터 | [`../prd-deck.json`](../prd-deck.json) `featureJourneys` |
| 탐색 | 기능의 입력·정상·예외 42장면은 이 문서가 정본이며, 화면 이동은 [`prd.html` 사용자 흐름](../prd.html#prd-user-flow)에서 본다. |

---

## F1-FEAT-01 · 지도 탐색·주소 선택
- **흐름**: 지도 동 클러스터 클릭 또는 주소 검색 → 법정동·지번 키(`b_code`/`bun`/`ji`) 추출 → 건물·집 조건 입력
- **입력 (`F1-FEAT-01-I`)**: 지도 bounds / 클릭 좌표 / 검색어 입력. 4종 주택유형(`전체/연립다세대/오피스텔/단독·다가구/아파트`) 토글 제공.
- **정상 (`F1-FEAT-01-R`)**: 해당 법정동 실거래 목록과 중위 월세 표시. 주소 선택 시 `b_code`·`bun`·`ji`·`mountain_yn` 추출(카카오 좌표 미저장).
- **예외 (`F1-FEAT-01-E`)**: 시군구 단위 불완전 주소(`isDetailedParcel=false`) 시 지번·도로명 재선택 안내; 표본 5건 미만 `INSUFFICIENT` 배너; Rate Limit 429 방어.
- **API / DB**: `GET /api/map/dong-clusters`, `GET /api/map/dongs/{bjdCode}/transactions`, `GET /api/addresses/search` · Read `legal_dong`, `rent_stat`, `rent_transaction`.

## F1-FEAT-02 · 건축물대장 건물 정보 조회·캐싱
- **흐름**: 지번 키 확인 → `building_ledger` 캐시 조회 → 미스/만료 시 건축HUB `15134735` 호출 → 표제부 요약 표시
- **입력 (`F1-FEAT-02-I`)**: 카카오 주소 또는 직접 선택한 `sggCode`, `bjdongCode`, `platGbCd`, `bun`, `ji`.
- **정상 (`F1-FEAT-02-R`)**: 주용도(`main_purpose_name`), 연면적, 사용승인일, 지상/지하 층수, 세대수·호수 표시 및 30일 TTL 캐시 저장.
- **예외 (`F1-FEAT-02-E`)**: 위반건축물 여부는 API 미제공이므로 임의 배지 금지("계약 전 건축물대장 직접 확인" 고지); 건축HUB 장애 시 `STALE` 캐시 또는 `BUILDING_UNAVAILABLE`로 카드 저장은 계속 진행.
- **API / DB**: `GET /api/buildings/lookup` · Read/Write `building_ledger`.

## F1-FEAT-03 · 내 집 카드 저장·관리
- **흐름**: 주소·건물 연결 확인 → 유형·면적·보증금·월세·관리비 입력 → `Idempotency-Key` 검증 → `home_card` 저장/수정(`PATCH`)
- **입력 (`F1-FEAT-03-I`)**: `propertyType` 4종, `leaseType?` (`JEONSE`/`WOLSE`), `cardLabel?`, `areaM2 > 0`, `depositManwon`/`monthlyRentManwon`/`maintenanceFeeManwon >= 0`.
- **정상 (`F1-FEAT-03-R`)**: 단일 로컬 트랜잭션으로 `home_card` INSERT/PATCH/소프트 삭제(`deleted_at`) 후 비교·월지출 화면 이동.
- **예외 (`F1-FEAT-03-E`)**: 동일 키+동일 `request_hash` 재응답, 상이 바디/삭제 카드 재사용 `409 IDEMPOTENCY_CONFLICT`; 타인 카드 접근 `404` IDOR 격리.
- **API / DB**: `GET/POST /api/home-cards`, `GET/PATCH/DELETE /api/home-cards/{id}` · Read/Write `home_card`.

## F1-FEAT-04 · 주변 실거래 비교 (4종 주택유형)
- **흐름**: 카드 조회 → `rent_stat`/`rent_transaction` 4종·`lease_type` 분리 비교 → 분위 막대·계약표 확인
- **입력 (`F1-FEAT-04-I`)**: `homeCardId`, 조회 기간(`months` 1~24, 기본 12).
- **정상 (`F1-FEAT-04-R`)**: 연립다세대·오피스텔·아파트는 전용면적 ±10%, 단독/다가구는 호실 면적 미제공으로 `(sgg_code, umd_name, SINGLE_FAMILY, lease_type)` 전체 동 분포를 비교해 p25/p50/p75 분위와 계약표 반환.
- **예외 (`F1-FEAT-04-E`)**: 표본 1~4건 `INSUFFICIENT`, 0건 `UNAVAILABLE`; 배치 재실행은 `dedupe_hash + occurrence_seq`로 멱등.
- **API / DB**: `GET /api/home-cards/{id}/comparison` · Read `home_card`, `rent_stat`, `rent_transaction`, `building_ledger`.

## F1-FEAT-05 · 월 지출 계산 (월세·관리비·대출금·금리)
- **흐름**: 카드 월세/관리비 불러오기 → 대출원금·연금리·상환방식(`INTEREST_ONLY`/`EQUAL_P_I`/`MANUAL`) 입력 → 계산·스냅샷 저장
- **입력 (`F1-FEAT-05-I`)**: `monthlyRentManwon`, `maintenanceFeeManwon`, `loanPrincipalManwon`, `loanAnnualRatePct`, `loanRepaymentType`, `loanTermMonths`, 선택 `incomeBand`.
- **정상 (`F1-FEAT-05-R`)**: 서버 `BigDecimal` 공식으로 월 대출납입액 및 총 월 고정비 합산, 미리보기(stateless) 또는 `expense_analysis` 저장(`201`).
- **예외 (`F1-FEAT-05-E`)**: 음수·금리 50% 초과·상환기간 누락 `400` 검증(입력 유지); 지원금 자동 차감 절대 금지.
- **API / DB**: `POST /api/expenses/preview`, `GET/POST /api/home-cards/{id}/expenses` · Read/Write `expense_analysis`.

## F1-FEAT-06 · AI 주거비 해설 및 계약 전 확인 안내 (P2 선택 기능)

`S-04`의 월 지출 계산은 이 기능 없이 완결된다. 사용자가 전역 상담에서 해설을 요청할 때만 아래 AI 흐름을 호출한다.
- **흐름**: 비교(`comparison.sampleCount >= 5`)·건물·월지출 DTO 수집 → 캐시 확인 → PII 마스킹 → Python AI → 본문 파싱 `AiNumericGuard` 후검증
- **입력 (`F1-FEAT-06-I`)**: `homeCardId`, `expenseAnalysisId?`, `focusQuestion?`.
- **정상 (`F1-FEAT-06-R`)**: 가격 장단점, 주변 시세 대비 보증금 수준·관리비·건물 용도 기반 계약 전 확인사항 반환 및 `ai_analysis_log(SUCCEEDED)` 기록.
- **예외 (`F1-FEAT-06-E`)**: `comparison.sampleCount < 5`이면 LLM 미호출(`DEFERRED_INSUFFICIENT_DATA`); 본문 숫자 대조(`±1만원`) 불일치 시 `GUARDRAIL_BLOCKED`로 AI 문구 숨김; Python AI 장애 시 계산/비교 수치만 정상 유지.
- **API / DB**: `POST /api/home-cards/{id}/ai-analysis` → Python `/internal/v1/ai/housing-analysis` · Write `ai_analysis_log`.

## F2-FEAT-01 · 선택 프로필 & 기준중위소득 안내
- **흐름**: 기준중위소득 고시표 확인 → 나이대·생년·지역·가구형태·가구원수·소득구간·무주택여부 선택 저장(또는 건너뛰기)
- **입력 (`F2-FEAT-01-I`)**: 모든 필드 선택 입력; 생략·`null`은 해제, 정확 소득(원) 미수집.
- **정상 (`F2-FEAT-01-R`)**: `user_profile` 단일 row upsert 및 `median_income_reference` 기반 구간 안내.
- **예외 (`F2-FEAT-01-E`)**: 비로그인/건너뛰기는 write 없이 전체 추천 화면으로 이동.
- **API / DB**: `GET /api/reference/median-income`, `GET/PUT /api/housing-profile` · Read `median_income_reference` / Write `user_profile`.

## F2-FEAT-02 · 정책 수집·변경감지·Outbox·RAG 원자 전환
- **흐름**: 복지로 이종 XML 목록/상세(`15090532` 일 36건 전수 <= 37 calls/일) → 자동규칙(`rule_status='DONE'`) → `outbox_event` → Chroma → 단조 CAS 전환 + `RETIRE_INDEX`
- **입력 (`F2-FEAT-02-I`)**: 배치 스케줄러(`BOKJIRO_LOCAL`, `BOKJIRO_NATIONAL`) + `ingest_run.active_source` InnoDB 배타 락.
- **정상 (`F2-FEAT-02-R`)**: `rule_status='DONE' AND index_status='DONE'` 검증 뒤 `row_version`·`active_version_no < :newVersionNo` 단조 CAS로 전환하고 직전 버전 벡터를 `RETIRE_INDEX`로 회수.
- **예외 (`F2-FEAT-02-E`)**: 원문 누락 시 `SOURCE_MISSING`; RAG 실패 시 최대 5회 재시도 후 `DEAD_LETTER`, 사용자에게는 기존 `ACTIVE` 버전 계속 제공.
- **API / DB**: 복지로 2종 배치 · Write `ingest_run`, `policy`, `policy_version`, `policy_resource`, `policy_rule`, `outbox_event`, `rag_index_job`.

## F2-FEAT-03 · 3상태 정책 매칭 규칙 엔진
- **흐름**: 프로필(또는 쿼리) 로드 → 활성 `policy_version` + `policy_rule` 평가 → `LIKELY` / `REVIEW_REQUIRED` / `NOT_ELIGIBLE` 산출
- **입력 (`F2-FEAT-03-I`)**: 선택 프로필 또는 검색 필터.
- **정상 (`F2-FEAT-03-R`)**: 구조화 규칙(`AGE_RANGE`, `REGION_SIDO`, `HOUSEHOLD_TYPE`, `INCOME_BAND`)만 판정하고, 비정형 문구는 `REVIEW_REQUIRED` + `evidence_excerpt` 근거 표시.
- **예외 (`F2-FEAT-03-E`)**: 프로필 미입력이나 조건 미상 시 탈락 단정 금지(`REVIEW_REQUIRED`).
- **API / DB**: `GET /api/policies/recommendations`, `GET /api/policies/search` · Read `user_profile`, `policy`, `policy_version`, `policy_rule`.

## F2-FEAT-04 · 정책 원문·신청단계·필요 서식 조회
- **흐름**: 추천 선택 → `policyId` + 선택 `policyVersionId` 조회 → 원문 4블록 + `policy_resource` 렌더링
- **입력 (`F2-FEAT-04-I`)**: `policyId`, 선택 `policyVersionId`.
- **정상 (`F2-FEAT-04-R`)**: 원문 4단, 신청 단계(`applmetList`), 필요 서식 다운로드(`basfrmList`), 문의처·법령, 목록에서 확보한 `detail_url` 제공.
- **예외 (`F2-FEAT-04-E`)**: URL allowlist 위반 링크 차단; `SOURCE_MISSING` 버전은 `410` 또는 공식 링크만 반환.
- **API / DB**: `GET /api/policies/{id}` · Read `policy`, `policy_version`, `policy_resource`.

## F2-FEAT-05 · 마이홈 공공주택 모집공고 수집·조회
- **흐름**: `15108420` 임대(32필드)·분양(27필드) 수집 → `pending_snapshot_json` 격리 색인 → `active_snapshot_json` 원자 교체 & 목록/상세 조회
- **입력 (`F2-FEAT-05-I`)**: 지역(`brtcCode`/`signguCode`), 공고종류(`RENTAL|SALE`), 상태(`sttusNm`), `groupByPblanc`(기본 `true`), 키워드.
- **정상 (`F2-FEAT-05-R`)**: 모집일정·공급기관·공급호수·임대보증금/월임대료·공식 URL 제공.
- **예외 (`F2-FEAT-05-E`)**: `amount_unit_verified=0`일 때 원문 금액 확인 안내 고지; 자격 필드가 없으므로 매칭은 `REVIEW_REQUIRED` 고정.
- **API / DB**: `GET /api/notices`, `GET /api/notices/{id}` · Read/Write `housing_notice`, `outbox_event`.

## F2-FEAT-06 · AI 공고·정책 원문 인용 Q&A (P2 선택 기능)

`S-07`·`S-08`은 원문·서식·공식 링크를 기본으로 표시한다. AI 질문은 전역 상담에서 사용자가 선택할 때만 실행한다.
- **흐름**: 사용자 질문 → `request_hash`(409 멱등)·`input_hash`(1h 캐시) & PII 마스킹 → Chroma(`target_id == targetVersionId` 하드 필터) 검색·답변 → 인용 청크·서식 링크 반환
- **입력 (`F2-FEAT-06-I`)**: `userQuestion` (2~500자), `policyVersionId?`.
- **정상 (`F2-FEAT-06-R`)**: 해당 버전/공고 벡터 청크만 검색해 신청 방법·필요 서류(공고는 API 메타데이터 범위 고지 포함)를 인용과 함께 답변하고 `ai_analysis_log` 저장.
- **예외 (`F2-FEAT-06-E`)**: 프롬프트 인젝션 구분자 격리; Python AI 장애 시 원문 4블록·`basfrmList`·공식 링크 정상 유지.
- **API / DB**: `POST /api/policies/{id}/ai-qa`, `POST /api/notices/{id}/ai-qa` → Python `/internal/v1/ai/policy-qa` · Write `ai_analysis_log`.

## INT-FEAT-01 · 최소 참조 통합 (`HousingContext v1.1.0`)
- **흐름**: 홈 병렬 조회 → 집·건물·월지출·정책·공고 참조 조합 → F3 계약 등록 시 `HousingContext v1.1.0` 전달
- **입력 (`INT-FEAT-01-I`)**: `HomeCardRef` (`homeCardId`, `buildingLedgerId`, `expenseAnalysisId`), `PolicyRef[]`, `HousingNoticeRef[]`.
- **정상 (`INT-FEAT-01-R`)**: SPA navigation state(15분 TTL)로 최소 ID만 전달; F3는 고정 `policyVersionId` 재검증.
- **예외 (`INT-FEAT-01-E`)**: 만료/권한 실패 시 F1/F2 데이터 보존 및 F3 단독 재선택 안내; 민감정보·AI 대화 비전달.
- **API / DB**: 병렬 GET 조합 · 통합 테이블 없음.

## INT-FEAT-02 · 장애 격리·쿼터 보호·가드레일
- **흐름**: 독립 Circuit Breaker / 배치 락 → 부분 실패 `PARTIAL_FAILED` & `STALE` 표시 → 일 100건 쿼터·AI 비용 보호
- **입력 (`INT-FEAT-02-I`)**: 기능별 `asOf`, `ingest_run.status`, `outbox_event.status`, 일일 호출 카운터.
- **정상 (`INT-FEAT-02-R`)**: 한쪽 배치/AI 장애 시 다른 기능 100% 정상 제공; 영향 영역만 `STALE`/`DEGRADED` 표시.
- **예외 (`INT-FEAT-02-E`)**: `15090532` 36건 일일 전수 점검(`<= 37 calls/일`) + DB `api_call_count` 80% 경고; `outbox_event DEAD_LETTER` 알람 및 수동 재처리.
- **API / DB**: 전역 Fault Boundary · `ingest_run`, `outbox_event`, `ai_analysis_log`.
