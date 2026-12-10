# 보안 · 신뢰성 · 테스트 전략 · Feature 1·2

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `1.3.0` |
| 갱신일 | `2026-12-08` |
| 범위 | 인증/인가·CORS/CSRF·프록시·탈퇴 경계, `user_question` PII 마스킹·F1/F2 `AiNumericGuard` 분리, 10대 장애 시나리오, 회귀·`EXPLAIN`·부하 테스트 |
| 관련 정본 | [시스템 아키텍처](../architecture/system-architecture.md), [17테이블 ERD 정본](../domains/housing/features/feat1-feat2-integration/contracts/mvp-erd.md), [API 계약 정본](../domains/housing/features/feat1-feat2-integration/contracts/api-and-data-contracts.md) |

---

## 1. 보안 및 데이터 보호 설계 (Security & Trust Boundaries)

### 1.1 인증 · 인가 · CORS/CSRF · 탈퇴 및 프록시 경계 (AuthN / AuthZ)
- **Principal 계약**: 공통 Auth 모듈(개발자 B 소유)이 발급하고 Feature 1·2 Spring Security Filter가 검증하는 **Bearer JWT (`HS256` `AUTH_JWT_SECRET` 또는 `RS256` `AUTH_JWT_PUBLIC_KEY` JWKS)** — 필수 클레임 `sub`/`userId` (`BIGINT UNSIGNED`), `exp <= 1h` — 로 `auth_user_id`를 주입한다. API 요청 바디나 쿼리의 `userId`는 절대 신뢰하지 않으며 무시한다.
  - 게이트웨이 HttpOnly Session 쿠키 방식을 병용/전환하는 경우 `CookieCsrfTokenRepository`(`X-XSRF-TOKEN` 헤더) 및 `SameSite=Lax; HttpOnly; Secure` 쿠키 속성을 필수로 강제한다.
- **CORS 및 리버스 프록시 신뢰 경계**:
  - `CORS_ALLOWED_ORIGINS` 화이트리스트(`Access-Control-Allow-Credentials: true` 시 `*` 전면 금지)만 허용한다.
  - `server.forward-headers-strategy=FRAMEWORK` 및 `server.tomcat.remoteip.internal-proxies` 신뢰 CIDR을 제한해 클라이언트가 위조한 `X-Forwarded-For` 헤더로 Bucket4j IP Rate Limit을 우회하지 못하게 차단한다.
- **IDOR 방어**: `home_card`, `expense_analysis`, `ai_analysis_log` 조회·수정·삭제는 반드시 `WHERE id = #{id} AND user_id = #{authUserId}` 조건을 강제하고, 타인 소유 또는 미존재 리소스 모두 `404 HOME_CARD_NOT_FOUND` (또는 `404 EXPENSE_NOT_FOUND`)로 동일 응답하여 ID 존재 여부를 노출하지 않는다.
- **비로그인 → 로그인 저장 전환 & 회원 탈퇴 정리**:
  - 비로그인 사용자가 `POST /api/expenses/preview` 또는 정책 필터로 체험한 값은 브라우저 메모리에만 유지하고, 로그인 직후 사용자가 저장을 선택할 때 `POST /api/home-cards` · `PUT /api/housing-profile`로 명시적 이관한다.
  - 회원 탈퇴 이벤트/요청 수신 시 `user_profile`은 즉시 삭제하고, `home_card`는 소프트 삭제(`deleted_at`) 후 보존 만료 시 **자식 `expense_analysis` 선삭제 뒤 부모 `home_card`를 물리 삭제**하며, `ai_analysis_log.user_id`는 비식별 처리 또는 30일 이내 일괄 파기한다.
- **엔드포인트 접근 정책 (24개 사용자/공개 REST + 4개 내부 서비스 API)**:
  - **공개 읽기 허용(비로그인 탐색 가능, 11개)**: `GET /api/map/dong-clusters`, `GET /api/map/dongs/{bjdCode}/transactions`, `GET /api/addresses/search`, `GET /api/buildings/lookup`, `POST /api/expenses/preview` (stateless), `GET /api/policies/recommendations` (선택 인증: 비로그인 시 쿼리 필터/일반 조회, 로그인 시 저장 프로필 fallback), `GET /api/policies/search`, `GET /api/policies/{policyId}`, `GET /api/notices`, `GET /api/notices/{noticeId}`, `GET /api/reference/median-income`.
  - **인증 필수 (`401 AUTH_REQUIRED`, 13개)**: `GET /api/home-cards`, `POST /api/home-cards`, `GET /api/home-cards/{homeCardId}`, `PATCH /api/home-cards/{homeCardId}`, `DELETE /api/home-cards/{homeCardId}`, `GET /api/home-cards/{homeCardId}/comparison`, `GET /api/home-cards/{homeCardId}/expenses`, `POST /api/home-cards/{homeCardId}/expenses`, `POST /api/home-cards/{homeCardId}/ai-analysis`, `GET /api/housing-profile`, `PUT /api/housing-profile`, `POST /api/policies/{policyId}/ai-qa`, `POST /api/notices/{noticeId}/ai-qa`.
  - **내부 서비스 API (`X-Internal-Token` 필수 · 외부 Ingress `/internal/**` 차단, 4개)**: Python FastAPI 3개 (`/internal/v1/rag/index-jobs`, `/internal/v1/ai/housing-analysis`, `/internal/v1/ai/policy-qa`) + Web Caffeine 무효화 1개 (`POST /internal/v1/cache/evict`).

### 1.2 SQL Injection · 비밀키 · 외부 URL · AI PII Scrubber
- **MyBatis 파라미터 바인딩 & FTS 검색어 새니타이저**: 모든 XML/어노테이션 매퍼는 `#{param}` PreparedStatement 바인딩만 사용하며 `${param}` 문자열 치환을 전면 금지한다. 정렬(`sort`) 파라미터는 Java `enum` 화이트리스트로 매핑하고, `MATCH(...) AGAINST(#{sanitizedQ} IN BOOLEAN MODE)` 호출 전 사용자 검색어에서 Boolean 연산자(`+ - * < > ( ) ~ @ "`)를 제거/이스케이프하며 정제 후 2자 미만이면 `400 INVALID_QUERY_PARAM`(또는 필터 미적용)으로 처리해 SQL `1064` 문법 오류를 차단한다.
- **비밀키 관리**: `DATA_GO_KR_SERVICE_KEY`, `KAKAO_REST_API_KEY`, `INTERNAL_AI_TOKEN`, `LLM_API_KEY`, `AUTH_JWT_SECRET`/`AUTH_JWT_PUBLIC_KEY`는 `.env` 또는 배포 환경 Secret Manager에서만 주입한다. 애플리케이션 로그·API 응답·예외 메시지·테스트 fixture에 키 원문이 남지 않도록 HTTP 헤더/쿼리 파라미터 마스킹 필터를 적용한다.
- **외부 링크 Allowlist (Open Redirect / XSS 방어)**: `policy.detail_url`, `policy_resource.resource_url`, `housing_notice.notice_url`/`pc_url`/`mobile_url` 적재·반환 시 스킴(`https://`, `http://`)과 공공기관 도메인 허용 목록(`.go.kr`, `.or.kr`, `myhome.go.kr`, `bokjiro.go.kr`, `nhuf.molit.go.kr`, `law.go.kr`)을 검증한다. `javascript:` 등 비허용 스킴은 적재 단계에서 거부한다.
- **개인정보 최소화 & `ai-gateway` PII Scrubber**:
  - 정확 소득 금액(원 단위), 주민등록번호, 계약서 원문, 임대인 정보, 카카오 지오코딩 `(x, y)` 좌표는 어떠한 테이블에도 저장하지 않는다.
  - 사용자가 입력한 자유 질문(`focusQuestion`, `userQuestion`) 및 컨텍스트는 **`ai-gateway` 진입 직후 PII Scrubber**가 주민등록번호, 휴대전화번호, 계좌/카드 번호, 상세 호수 패턴을 정규식 마스킹(`***`)하며, **마스킹된 문자열만 `ai_analysis_log.user_question` 컬럼과 `prompt_snapshot_json` 저장 및 Python LLM 전송에 사용한다** (`user_question` 원문 PII 저장 금지).

### 1.3 Rate Limiting · 멱등성 충돌 · AI 가드레일 (`AiNumericGuard`)
- **API 남용 및 외부 쿼터 방어 (Bucket4j Token Bucket)**:
  - `GET /api/addresses/search` (Kakao 프록시): 신뢰 프록시 기반 추출 IP/사용자당 분당 30회 (`429 ADDRESS_RATE_LIMITED`).
  - `GET /api/buildings/lookup` (건축HUB 캐시 미스 시 호출): 사용자당 분당 20회 (`429 BUILDING_RATE_LIMITED`).
  - `POST /api/home-cards/{id}/ai-analysis`, `POST /api/policies/{id}/ai-qa`, `POST /api/notices/{id}/ai-qa`: 사용자당 분당 10회 (`429 AI_RATE_LIMITED`) + `Idempotency-Key`와 **`request_hash` (`409` 충돌 검증)** 로 요청 재시도를 방어하고, 동일 `(user_id, analysis_type, target_id, input_hash)` 기준 1시간 이내 성공 이력은 `ai_analysis_log` 캐시(`ix_ai_log_cache`)를 재반환해 LLM 비용 폭증을 막는다.
- **멱등성 (`Idempotency-Key` + `request_hash`) 충돌 및 일시 장애 예외**:
  - 지원 API: `POST /api/home-cards`, `POST /api/home-cards/{id}/expenses`, `POST /api/home-cards/{id}/ai-analysis`, `POST /api/policies/{id}/ai-qa`, `POST /api/notices/{id}/ai-qa`.
  - 동일 `(user_id, idempotency_key)`와 동일 `request_hash`(SHA-256)면 저장된 200/201 결과를 재반환한다.
  - **동일 키 + 다른 `request_hash` 요청은 `409 IDEMPOTENCY_CONFLICT`** 를 반환한다. 또한 소프트 삭제(`deleted_at IS NOT NULL`)된 카드의 `Idempotency-Key` 재사용 요청도 재생성이 아닌 `409 IDEMPOTENCY_CONFLICT`를 반환한다(새 생성에는 새 키 발급 필수).
  - **일시 AI 장애(`PROVIDER_FAILED`, HTTP `503 AI_UNAVAILABLE`) 예외**: Python AI 타임아웃/장애로 `status='PROVIDER_FAILED'`를 기록할 때는 **`idempotency_key = NULL`로 저장**(또는 기존 `PROVIDER_FAILED` 행 재실행 허용)해 사용자가 동일 키로 수동 재시도하는 경로를 영구 차단하지 않는다.
- **AI Prompt Injection & 환각 방어**:
  - 사용자 자유 질문(`focusQuestion`/`userQuestion`, 최대 500자)은 `<user_query>` 구분자로 격리하고, 시스템 프롬프트에 "입력 DTO와 검색된 공식 청크 외부의 금액·자격 단정 금지"를 고정한다.
  - **F1 표본 부족 AI 판단 보류 기준 통일**: 일반 `rent_stat` 버킷이 아니라 **`GET /api/home-cards/{homeCardId}/comparison`과 동일 조건(시군구·동·주택유형·임차유형 `lease_type`·최근 N개월·전용 3종 ±10% / 단독·다가구 전체 동)으로 산출된 `comparison.sampleCount < 5`** 일 때 Python AI를 호출하지 않고 `DEFERRED_INSUFFICIENT_DATA`를 반환한다.
  - **결정론적 `AiNumericGuard` 알고리즘 (F1 / F2 도메인 분리)**:
    - **F1 (`F1_HOUSING_EXPENSE`)**: LLM의 비신뢰 `quotedNumbers[]`를 쓰지 않고 AI 응답(`pros`, `cautions`, `preContractChecklist`) 전체에서 정규식으로 숫자+단위 토큰(`원`, `만원`, `억원`, 복합 `X억 Y만원`, `%`, `㎡`, `년`, `개월`, `건`)을 추출한다. 목록 번호(`1.`, `2.`)와 연도 표기(`2026년`)를 제외한 뒤, `X억 Y만원 → (X×10,000 + Y)만원`, `원 → /10,000만원`으로 단위를 정규화하여 서버 `comparison`·`building`·`expense` DTO 허용 수치 집합 및 1차 파생 차분(`내 보증금/월세 - 중위값`, `총 월 지출` 합계 등)과 **`±1만원` / `±0.1%` / `±0.1㎡` / `건`·`년`·`개월` 정확 일치** 기준으로 대조한다.
    - **F2 (`F2_POLICY_QA` / `F2_NOTICE_QA`)**: F2 응답 `answer`는 F1 DTO(`comparison·building·expense`)와 절대 대조하지 않고, **해당 질의에 검색된 Chroma RAG 청크 · `policy_version` 전 텍스트/일자 필드(`summary_text`, `target_text`, `selection_text`, `benefit_text`, `application_text`, `contact_text`, `source_crtr_yr`, `effective_start/end_ymd`) · `policy_resource` · `housing_notice.active_snapshot_json` 내 출처 수치 집합**과만 대조하며 동시에 `citations.length >= 1` 인용 존재를 검증한다.
    - F1·F2 모두 미허용 수치(또는 F2 인용 부재)가 1건이라도 검출되면 `ai_analysis_log.status='GUARDRAIL_BLOCKED'`로 기록하고 AI 텍스트를 숨긴 채 서버 계산 수치/원문 4블록만 노출한다.

---

## 2. 외부 연동 회복탄력성 및 10대 장애 시나리오

### 2.1 외부 의존성별 Timeout · Retry · Circuit Breaker 정책

| 의존성 | Connect / Read Timeout | Retry 정책 | Circuit Breaker | 장애 시 Fallback |
|---|---|---|---|---|
| 국토부 전월세 4종 (배치) | 3s / 15s | 5xx·Timeout 최대 3회 (1s→2s→4s + jitter) | 실패율 50% (20호출) → 60s OPEN | 해당 시군구 `ingest_run(FAILED)` 기록, 직전 적재 거래 유지 |
| 건축HUB `15134735` (실시간 조회/캐시) | 2s / 5s | 5xx·Timeout 최대 1회 (300ms) | 실패율 50% (10호출) → 30s OPEN | 만료된 `building_ledger` 캐시가 있으면 `STALE` 표기와 함께 반환, 없으면 `BUILDING_UNAVAILABLE` (카드 저장 미차단) |
| Kakao Local REST (주소 프록시) | 1.5s / 3s | Timeout 1회 | 실패율 50% (10호출) → 30s OPEN | `502/504` 반환; 지도 클릭(`coord2RegionCode`) 또는 수동 시군구/동 선택 fallback |
| 복지로 2종 (배치 · `15090532` 일 100건 보호) | 3s / 15s | 5xx·Timeout 최대 2회 (403/429 즉시 중단) | 연속 3회 403/429 즉시 중단 | `ingest_run.api_call_count`(KST 자정 기준) 추적. `15090532` 36건 일일 전수 점검(`<= 37 calls/일`); 한도 임박 시 목록 점검만 수행 |
| 마이홈 `15108420` (배치) | 3s / 10s | 5xx·Timeout 최대 2회 | 실패율 50% → 60s OPEN | `housing_notice.active_snapshot_json` 직전 스냅샷 유지(`STALE` 표시) |
| Python FastAPI AI / Chroma | 2s / 8s (AI) · 2s / 15s (RAG) | AI 질의 재시도 안 함(사용자 수동 재시도); RAG Outbox 지수 백오프 최대 5회 | 실패율 50% (10호출) → 30s OPEN | F1: 서버 계산 월지출·시세표 정상 노출(`AI_UNAVAILABLE`); F2: 원문 4블록·`basfrmList` 정상 노출; RAG: 기존 `ACTIVE` 버전/스냅샷 유지 |

### 2.2 10대 장애 시나리오 대응표 (`backend-prd-reviewer` 기준)

| # | 시나리오 | 탐지 및 방어 메커니즘 | 기대 동작 및 데이터 정합성 |
|---|---|---|---|
| 1 | **Primary MySQL DB 다운 / 배치 락 고착** | HikariCP connection timeout 3s + `/actuator/health/readiness` DOWN + `ingest_run.active_source` 생성 컬럼 InnoDB 배타 락 (`GET_LOCK` 미사용) | 모든 쓰기/DB 읽기 `503 SERVICE_UNAVAILABLE` fail-fast; 부분 커밋 없음. 순수 계산 `POST /api/expenses/preview`는 stateless 동작. 30m+ `RUNNING` 락은 Sweeper가 `STALE_TIMEOUT` 회수. |
| 2 | **외부 공공 API 다운/타임아웃** | 트랜잭션 밖 호출 + Read Timeout(3~15s) + `ingest_run(FAILED)` | 사용자 요청은 배치를 기다리지 않음. 직전 성공 데이터(`asOf` 명시)로 `STALE` 응답. |
| 3 | **Python AI / Chroma 장애·볼륨 손실** | Circuit Breaker OPEN + Readiness `DEGRADED` 격리 + `housing_notice` `active_snapshot_json`/`pending_snapshot_json` CAS + `REBUILD_INDEX` 전용 복구 경로 | F1 거래 비교/월부담 계산, F2 정책·공고 `active_snapshot_json` 조회 100% 정상. `PROVIDER_FAILED` 시 `503 AI_UNAVAILABLE` 반환 + `idempotency_key=NULL`. Chroma 손실 시 `REBUILD_INDEX`로 CAS/`RETIRE` 자가삭제 없이 무손실 재색인. |
| 4 | **로컬 캐시(Caffeine) 누락·스테일 (Web↔Batch 분리)** | 배치 종료 `POST /internal/v1/cache/evict` 즉시 무효화 + `ingest_run MAX(id)` 30초 TTL 워터마크 키 + 10분 TTL + DB Fallback | HTTP 알림이 유실되어도 최대 30초 이내 캐시 자동 전환; 미스 시 `rent_stat` 인덱스 조회로 투명 폴백. |
| 5 | **배치 동기화 부분 실패** | 시군구/정책 단위 예외 격리 + `15126472` `totalFloorAr` 결측 행 `skipped_count` 스킵 + 무오류 완주 시 `ingest_run_id <> :runId` 취소건 정리 | 성공한 시군구·정책은 커밋 유지, 취소/삭제된 구 거래 잔여 행 없이 멱등 재실행. |
| 6 | **중복 요청 (더블 클릭 / 재시도 / AI 중복)** | `home_card`·`expense_analysis`·`ai_analysis_log` UK + `request_hash` 검증 + `PROVIDER_FAILED` 예외(`idempotency_key=NULL`, HTTP `503`) + `dedupe_hash+seq` + `rag_index_job` UK | 동일 `Idempotency-Key` + 동일 `request_hash` 재시도 시 동일 200/201 응답(단 `503` 장애 시 수동 재시도 허용), 상이 바디/삭제 카드 재사용 시 `409`; 수집·RAG 재실행 시 row 수 불변. |
| 7 | **동시 수정 경합 · Outbox 크래시 · 건축HUB 경합** | `policy` 단조 CAS + `housing_notice` TX1 `row_version` 전파 & TX2 전체 스칼라·스냅샷 원자 동기화 + Sweeper MySQL `SET` 안전 순서(`status` 선평가 후 `retry_count+1`) + `building_ledger` `LIMIT 1` | 구버전 역전 차단, 5회 전체 재시도 보장(4회 조기 격리 없음), 정정 공고 검색/필터 컬럼 원자 일치. |
| 8 | **Flyway 마이그레이션 실패 / 법정동 좌표 누락** | Testcontainers MySQL 8.4 사전 검증(`WAVE-1` CI 포함) + Expand-only DDL + `flyway_schema_history` 복구 런북 + `legal_dong` `SGIS/VWorld` `UMD CHECK` | 암묵적 커밋 DDL 실패 시 백업 복원/원인 패치(임의 `out_of_order` 금지); 모든 읍면동 지도 마커 `center_lat/lng` 100% 보장. |
| 9 | **애플리케이션 배포 롤백 & Graceful Shutdown** | Blue/Green + `server.shutdown=graceful(30s)` + Batch 드레인 + Runbook #5 Option 1(`MAX+1`) & Option 2(`active_version_no`+`REBUILD_INDEX`+`RETIRE_INDEX`) + `expense_analysis` 선삭제 | `SIGTERM` 안전 드레인, Option 1/Option 2 모두 벡터·상태 유실 없이 즉시 롤백 가능. |
| 10 | **Rate Limit · 외부 API 일일 한도 · 12m 백필** | KST 자정(`+09:00`) 기준 `api_call_count` 청크별 증분 + 일일 증분 `1,832+`/일(`<=5,000` 한도)·`15090532` 36건 전수 + XFF CIDR 제한 + 12m 5일 백필 | 쿼터 80% 경고 / 95% 또는 `429` 시 `UPSTREAM_QUOTA_EXCEEDED` 기록 후 중단; `X-Forwarded-For` 스푸핑 차단. |

---

## 3. 테스트 전략 및 품질 게이트

| 레벨 | 도구 | 핵심 검증 대상 |
|---|---|---|
| **단위 테스트 (Unit)** | JUnit 5, AssertJ, pytest | `BigDecimal` 대출 상환액(`HALF_UP`), `lease_type` 분류·`deposit` 파싱·`dedupe_hash` 결정성, 3상태 규칙(`region_sido IS NULL` 포함), **F1(`X억 Y만원`·`±1만원`) vs F2(RAG 청크/원문 4블록) `AiNumericGuard` 분리 검증**, **`user_question` PII 마스킹**, URL allowlist |
| **통합 테스트 (Integration)** | Testcontainers MySQL 8.4 + WireMock | Flyway `V1`~`V6` · `WAVE-1` CI 게이트, **`outbox_event` Sweeper 5회 정확한 재시도 + `REBUILD_INDEX` 자가삭제 방지(Runbook #3) + `housing_notice` TX2 전체 스칼라 동기화**, **Runbook #5 Option 1/2 롤백**, Web↔Batch Cache Evict, `building_ledger` `LIMIT 1`, JWT/CSRF · `409` · `503 PROVIDER_FAILED` 재시도, **FTS `+ - * ( ) "` 특수문자 새니타이저** |
| **계약·RAG 격리 테스트 (Contract)** | Spring MockMvc + JSON Schema + pytest (Chroma) | **24개 사용자/공개 REST + 4개 내부 서비스 API** 전체 DTO·`ErrorCode`·`503 AI_UNAVAILABLE`, F3 In-Process Port, **Chroma `target_id == targetVersionId` · 무인용 `GUARDRAIL_BLOCKED` · `RETIRE_INDEX` ZERO 인용** |
| **인덱스·성능 실행계획 게이트 (`EXPLAIN`)** | MySQL 8.4 `EXPLAIN` + k6 | 지도 뷰포트(`ix_legal_dong_coords`), 동별 거래(`ix_rent_dong_date`), `SINGLE_FAMILY` 동 전체, **`policy_version.fx_pv_search` & `housing_notice.fx_notice_search` & 무필터 `GET /api/notices` (`ix_housing_notice_active_end`)에서 `type=ALL` 풀스캔 0건**; `dong-clusters` p95 <= 150ms/400ms |
| **장애 주입 (Failure)** | WireMock Fault + Toxiproxy | 외부 XML timeout·403·빈 원문(`SOURCE_MISSING`), Python AI 500/timeout 시 F1·F2 정상 동작 격리, Batch `PARTIAL_FAILED` 재시도 멱등성 |
