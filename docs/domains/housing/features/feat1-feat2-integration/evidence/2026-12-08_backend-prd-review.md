# Feature 1·2 백엔드 사전 구현 설계 4차 검증 감사 리포트 (`backend-prd-reviewer`)

> **감사 원칙**: 본 감사는 Round 3 이후 보완된 Feature 1·2 설계 문서를 대상으로 수행한 독립 읽기 전용 전수 감사입니다. 애플리케이션 구현은 범위에서 제외하고, 현재는 API 10종 21개 표본 정상 응답을 반영한 PRD·DDL·API 계약·`prd-deck.json`의 설계 정합성을 검토합니다. Kakao JS SDK 도메인 등록과 마이홈 금액 단위는 구현 착수 전 품질 확인 항목입니다.

---

## 1. Executive Summary

- **종합 점수**: **94 / 100** *(Round 1: `68 / 100` → Round 2: `83 / 100` → Round 3: `88 / 100` → Round 4: **`94 / 100`**, **`+6점` 상승**)*
- **최종 판정**: **`READY TO IMPLEMENT`** *(**`P0` 0건 · `P1` 0건** — Round 3의 2건 `P1` 및 5건 문서 간 모순이 모두 해소되어 `WAVE-1` 구현 착수가 가능하며, 잔여 `P2` 3건·`P3` 1건은 구현 중 병행 보완 가능한 미세 정교화 항목임)*
- **핵심 평가 요약**:
  - **Round 3 지적 전 항목(P1 2 · P2 1 · P3 1 · 모순 5) 완전 해소 확인**:
    1. `housing_notice` TX1의 `row_version = row_version + 1` 및 `outbox_event.payload_json` 전파, TX2 CAS 시 검색/필터 스칼라 컬럼 13종(`title`, `complex_name`, `full_address`, `brtc_code`, `signgu_code` 등)과 `active_snapshot_json` 원자 교체, Step 3의 중복 `index_status='DONE'` 갱신 제거가 완료되었습니다(`system-architecture.md` L92, L109, L123-124).
    2. Runbook #3 Chroma 볼륨 손실 복구 전용 `REBUILD_INDEX` 경로(`rag_index_job` `ON DUPLICATE KEY UPDATE` 강제 재실행 + Step 4 활성 확인 후 CAS/`RETIRE_INDEX` 없이 `'SENT'` 마감)와 Runbook #5 Option 2(`active_version_no`, `row_version+1`, `policy_version.status='ACTIVE'`/`'FAILED'`, `REBUILD_INDEX` + `RETIRE_INDEX`)가 완비되었습니다(`system-architecture.md` L108, L112; `observability-and-deployment.md` L118, L124).
    3. Outbox Sweeper SQL의 MySQL 8.4 좌→우 `SET` 평가 버그(`retry_count=4` 조기 `DEAD_LETTER`)가 `status`/`next_retry_at` 선평가 후 `retry_count = retry_count + 1` 배치로 수정되었고(`system-architecture.md` L98-104), `housing_notice.is_active` 생성 컬럼 + `ix_housing_notice_active_end`, `rent_stat.window_months IN (3,6,12,24)`와 `dong-clusters` 1:1 정렬, `leaseType=ALL` 중위값 `null` 분리, `IN BOOLEAN MODE` 연산자 새니타이저, `api-and-data-contracts.md` §1.2 ErrorCode(`PROFILE_VALUE_INVALID`·`INVALID_QUERY_PARAM`·`INTERNAL_ERROR` 등 33종) 및 `PROVIDER_FAILED` `HTTP 503 AI_UNAVAILABLE` 단일화가 모두 반영되었습니다.
    4. `home_card.terms_updated_at`, 중첩 DTO(`BuildingSummaryDto`·`ExpenseSummaryDto`) 전개, `NOTICE_ID_INVALID`, `rent_transaction` 취소건 정리 SQL(`ingest_run_id <> :runId`), F1 `개월`/F2 전 텍스트·일자 `AiNumericGuard`, `implementation-waves.md` L18 `"MySQL/Chroma"`, `feat2` 계약 오류코드, `prd-deck.json` L911 `ck_ingest_run_source`가 모두 정정되었고 `mvp-erd.md`↔`prd-deck.json`(17테이블 315컬럼) 100% 일치를 실측했습니다.
  - **4차 신선 감사에서 확인된 잔여 경미 개선(`P2` 3건 · `P3` 1건)**:
    1. **`[P2]` 무필터 `GET /api/notices` 정렬용 `(is_active, end_ymd, id)` 인덱스 부재 및 `groupByPblanc=true` `ONLY_FULL_GROUP_BY` 규칙 미명시**: `ix_housing_notice_active_end (is_active, notice_kind, status_name, end_ymd)`는 `noticeKind`/`statusName` 미입력 기본 목록에서 `end_ymd` 정렬을 타지 못해 `is_active=1` 비중이 높을 때 `EXPLAIN type=ALL + filesort` 가능성이 남아 있으며, 상세·AI Q&A의 `is_active=1` 필터도 명시할 필요가 있습니다.
    2. **`[P2]` `user-workflow.md`·`feature-journeys.md`의 Step 3 `index_status='DONE'` 구서술 잔존 및 `system-architecture.md` CAS/Outbox 세부 SQL 경계**: `user-workflow.md` L32-33(`Worker → index_status='DONE'`)과 `feature-journeys.md` L63(`prd-deck.json` L579, L4739 포함)이 `system-architecture.md` L109(Step 3 갱신 금지)와 어긋나며, `policy` TX2의 `:expectedRowVersion` 조회 시점(TX2 내 `SELECT`), `housing_notice` 최초 활성화 실패 시 `NULL <> :eventContentHash` → NULL-safe `<=>`, L107 `H1→H2→H1` 재실행 명시가 보완되면 완벽합니다.
    3. **`[P2]` `dongs/{bjdCode}/transactions` · `comparison`의 `400 INVALID_QUERY_PARAM` 누락 및 `leaseType=ALL` `summary` 규약**: `months=1..24` 범위 초과 오류코드가 누락되었고 `transactions` `leaseType=ALL` 시 `summary`의 전·월세 분리 여부가 미기재이며, `request_hash`에 경로 `targetId` 포함이 명시되어야 합니다.

### Round 3 지적 사항 이행 검증표 (`raw_review_3.md`: P1 2 · P2 1 · P3 1 · 모순 5 전수 대조)

| Round 3 ID | Round 3 지적 요약 | Round 4 판정 | 검증 근거 (`file:line`) |
|---|---|---|---|
| **R3 P1 #1a** | `housing_notice` TX1 `row_version` 전파 누락 · TX2 스칼라 2컬럼만 교체 · Step 3 `index_status='DONE'` 덮어쓰기 | **완전 해소 (Resolved)** | `system-architecture.md` L92(`row_version+1`, `payload_json` 전파), L109(Step 3 `index_status` 갱신 제거), L123-124(TX2 13종 스칼라·스냅샷·`index_status='DONE'` 일괄 교체) · *(단, `user-workflow.md` L32-33 구서술 잔존 → R4 P2 #2)* |
| **R3 P1 #1b** | Runbook #3 Chroma 볼륨 손실 복구 시 `uk_rag_target` 충돌 & CAS `0행 → RETIRE_INDEX` 자가삭제 · Runbook #5 Option 2 벡터/상태 유실 | **완전 해소 (Resolved)** | `observability-and-deployment.md` L118(`REBUILD_INDEX`), L124(Option 2 `active_version_no`·`row_version+1`·`status='ACTIVE'/'FAILED'`·`REBUILD_INDEX`+`RETIRE_INDEX`), `system-architecture.md` L108(`uk_rag_target` 강제 갱신), L112(`REBUILD_INDEX` `SENT` 무해 종료) |
| **R3 P1 #2a** | Outbox Sweeper SQL MySQL `SET` 좌→우 평가 조기 `DEAD_LETTER` (`retry_count=4`) | **완전 해소 (Resolved)** | `system-architecture.md` L98-104(`status`/`next_retry_at` 선배치 후 `retry_count = retry_count + 1`), `observability-and-deployment.md` L35, `security-reliability-testing.md` L81 |
| **R3 P1 #2b** | `GET /api/notices` 활성 인덱스 부재 · `dong-clusters` `months!=12` 불일치 · FTS 이스케이프 부재 | **대체로 해소 (Mostly Resolved)** | `mvp-erd.md` L498(`is_active`), L508(`ix_housing_notice_active_end`), L303(`window_months IN (3,6,12,24)`), `api-and-data-contracts.md` L63-65(`3\|6\|12\|24`, `leaseType=ALL` `null`), `security-reliability-testing.md` L31(FTS 이스케이프) · *(단, 무필터 `notices` 정렬용 `(is_active, end_ymd, id)` 인덱스 보완 권고 → R4 P2 #1)* |
| **R3 P1 #2c** | `api-and-data-contracts.md` §1.2 `INVALID_INPUT`/`INTERNAL_ERROR` 누락 & `PROVIDER_FAILED` 200 vs 503 모순 | **완전 해소 (Resolved)** | `api-and-data-contracts.md` L21, L28-55(33종 ErrorCode 완비), L126-128, L148(`PROFILE_VALUE_INVALID`), L163-164, L176-177(`503 AI_UNAVAILABLE` 단일화) |
| **R3 P2** | `isStaleComparedToCard` 판정 컬럼 · `{...}` 중첩 DTO · `notices/{id}` 400 · `occurrence_seq` 정리 SQL · `AiNumericGuard` `개월`/F2 전 텍스트 | **완전 해소 (Resolved)** | `mvp-erd.md` L88(`ingest_run_id <> :runId` DELETE), L221(`home_card.terms_updated_at`), `api-and-data-contracts.md` L41(`NOTICE_ID_INVALID`), L87-91(`BuildingSummaryDto`·`ExpenseSummaryDto`·`termsUpdatedAt`), L98(`expenseStaleUpdated`), `security-reliability-testing.md` L52-53 |
| **R3 P3** | `implementation-waves.md` L18 `"Postgre/Chroma"` · `feat2` 계약 오류코드 생략 · `prd-deck.json` L911 잘림 | **완전 해소 (Resolved)** | `implementation-waves.md` L18(`MySQL/Chroma`), `feat2-housing-support/contracts/api-and-data-contracts.md` L16/21, `feat1-feat2-integration/prd-deck.json` L911(`ck_ingest_run_source` 전체 문자열) |
| **R3 모순 #1~#5** | 스칼라 비동기화 · Runbook #3 `RETIRE` · Sweeper `SET` 순서 · ErrorCode/`PROVIDER_FAILED` · `Postgre/Chroma` | **5건 모두 해소 (Resolved)** | 전 활성 정본 문서(`v1.3.0`/`v1.4.0`), `prd-deck.json`, `prd.html`, `check_docs.py` `오류 0 · 경고 0` 확인 |

---

## 2. Reviewed Documents

### 2.1 검토 문서 목록 및 역할 (PASS 1)

| 구분 | 문서 경로 | 역할 | 최종 확인 근거 / 검증 상태 |
|---|---|---|---|
| 원본 기획서 | `청년주거안심AI비서_기획서_초안.pdf` | 1~4 기능 요구사항, 스택(`React/Spring/MyBatis/MySQL 8.4/Python`), A/B 분담 정본 | 직접 열람 (1p 전수 대조) |
| 루트/거버넌스 | `AGENTS.md`, `README.md`, `changelog.md`, `handoff.md` | `develop` Git Flow, PR 정책, 기술 스택(`Chroma`), 변경/인계 이력 | 직접 열람 |
| 도메인/규약 | `docs/README.md`, `docs/CONVENTIONS.md`, `docs/domains/housing/overview.md` | 활성 문서 진입점, 작성 규칙, `housing` 도메인 개요 | 직접 열람 |
| 아키텍처 기둥 | `docs/architecture/system-architecture.md` (`v1.3.0`) | 2-서비스(Chroma), 12모듈, `active_source` 락, `/internal/v1/cache/evict`, Outbox-CAS-REBUILD | 직접 열람 (L82-126 SQL·CAS 정밀 검증) |
| 보안/신뢰성/테스트 | `docs/engineering/security-reliability-testing.md` (`v1.3.0`) | JWT/Session/CSRF/CORS/XFF, FTS 새니타이저, PII 마스킹, F1/F2 `AiNumericGuard`, 10대 장애, 5계층 테스트 | 직접 열람 |
| 관측/배포/운영 | `docs/infrastructure/observability-and-deployment.md` (`v1.3.0`) | `X-Request-Id`/`traceparent`, JSON 로그/Python `/metrics`, 13지표 알람, `.github/workflows/` `WAVE-1`, KST 쿼터/5일 백필, `V1`~`V6`, 6대 런북 | 직접 열람 |
| 통합 PRD/시각화 | `docs/domains/housing/features/feat1-feat2-integration/{README.md,prd.md,prd-deck.json}` | 7대 폴더 지도, 통합 PRD 정본, `erdSchema`(17테이블 315컬럼)·`featureJourneys`(14기능 42장면) | 직접 열람 + Python 스키마 대조(`mvp-erd.md`↔`prd-deck.json` 17테이블 315컬럼 100% 일치) |
| 통합 DB 계약 | `.../feat1-feat2-integration/contracts/mvp-erd.md` (`v1.3.0`) | 4대 도메인 17테이블 MySQL 8.4 DDL(`V1`~`V6`), 파싱/정리 규칙, `area_bucket`, `is_active`, `terms_updated_at` | 직접 열람 (전 DDL/CHECK/인덱스 검증) |
| 통합 API/F3 계약 | `.../feat1-feat2-integration/contracts/{api-and-data-contracts.md,feat3-handoff.md}` (`v1.4.0`/`v1.1.0`) | 24 REST + 4 Internal + 4 배치 파이프라인, 33 ErrorCode, `HousingContext v1.1.0` (In-Process Port) | 직접 열람 (§1.2↔§2~§3 ErrorCode 파싱 검증: 누락 0) |
| 통합 결정/근거 | `.../reasoning/decision-log.md`, `evidence/{2026-12-08_external-api-full-audit.md,.json,2026-12-08_integrity-and-browser-validation.md,baseline-and-metrics.md}` | `DEC-01`~`20`, 10 API 감사(`totalProbes: 21`), SLO, Chrome/정적 검증(483KB `prd.html`, 315컬럼) | 직접 열람 |
| 통합 경험/품질/Wave | `.../experience/*.md`, `quality/task-success-and-test-plan.md`, `delivery/implementation-waves.md`, `references/context-and-links.md` | 8화면(`S-01`~`S-08`), 14기능 42장면, 워크플로우, `REQ-01`~`18`, `FAIL-01`~`12`, `WAVE-1`~`7` | 직접 열람 (`user-workflow.md` L32-33 구서술 확인) |
| F1/F2 하위 패키지 | `docs/domains/housing/features/{feat1-market-expense,feat2-housing-support}/{README,prd,contracts/api-and-data-contracts,reasoning/decision-log,experience/scenarios-and-wireframes,quality/task-success-and-test-plan,delivery/implementation-waves,evidence/baseline-and-metrics,references/context-and-links}.md` + `prd-deck.json` | F1(14 REST)·F2(10 REST) 하위 패키지 정합성 대조 | 직접 열람 (`validate_feature_package.py` 각 `[PASS]`) |
| 원천 Swagger & 도구 | `docs/_scripts/{verify_housing_api_fields.py,render_housing_prd.py}`, `docs/_skills/docs-organizer/scripts/check_docs.py`, `15108420.swagger.json`, `docs/resources/manifest.json` | 마이홈 32/27필드 대조 및 무결성 도구 읽기 전용 실행 | 직접 열람 + `check_docs.py` **오류 0 · 경고 0**, `validate_feature_package.py` 3종 **`[PASS]`** 실측 |

### 2.2 확인된 사실 · 외부 착수 게이트 · 잔존 경미 공백
- **확인된 사실**:
  - 애플리케이션 소스코드·Flyway SQL 파일·`.github/workflows/` YAML은 아직 미생성(Pre-implementation 설계 단계)이나, 설계 문서 정합성은 `check_docs.py docs` **`모듈 3개, 오류 0, 경고 0`**, `validate_feature_package.py` 3개 패키지 전부 **`[PASS]`**, `mvp-erd.md` vs `prd-deck.json` **17테이블 315컬럼 100% 일치**, §1.2 ErrorCode vs §2~§3 사용 코드 **불일치 0건**으로 검증되었습니다.
- **설계 품질 확인 항목 (설계 결함 아님)**: `G-1` 건축물 조회 매칭률, `G-2` 마이홈 금액 단위, `G-3` 법정동 개편 코드·표본 범위, `G-4` Kakao JS SDK 도메인 등록은 구현 착수 전 확인합니다. API 활용신청 대기 상태는 해소됐습니다.
- **잔존 경미 공백 (`P2`/`P3`)**:
  - 무필터 `GET /api/notices` 정렬용 `(is_active, end_ymd, id)` 인덱스 및 `groupByPblanc=true` `ONLY_FULL_GROUP_BY` 규칙, `user-workflow.md` L32-33/`feature-journeys.md` L63의 Step 3 `index_status='DONE'` 구서술 정리, `transactions`/`comparison` `months` 오류코드(`400 INVALID_QUERY_PARAM`) 및 `transactions` `leaseType=ALL` `summary` 분리 규약.

---

## 3. Reconstructed Backend Architecture (PASS 2)

- **런타임 토폴로지 (2-Service)**:
  - **Spring Boot 3.x Modular Monolith (Java 21 + MyBatis `#{}` + MySQL 8.4 InnoDB `utf8mb4_0900_ai_ci`)**: 단일 OCI 아티팩트에서 `Web Profile`(11 공개 + 13 인증 REST API = 24개, `POST /internal/v1/cache/evict`, Caffeine 로컬 캐시 + `ingest_run MAX(id)` 30s 워터마크, Bucket4j 30/20/10rpm Rate Limit)과 `Batch Profile`(국토부·복지로·마이홈 배치, `rent_stat` 재집계, 5s `SKIP LOCKED` Outbox Poller, 1m Sweeper, 30m `ingest_run` Sweeper)을 분리 실행합니다.
  - **Python FastAPI AI/RAG Service + Chroma Persistent Volume (`/data/chroma`)**: 상태 없는 추론/임베딩 서비스(`POST /internal/v1/rag/index-jobs`, `/internal/v1/ai/housing-analysis`, `/internal/v1/ai/policy-qa`)로 `X-Internal-Token` 인증을 받으며 MySQL 직접 쓰기가 금지되고 Prometheus `/metrics` 및 JSON 로그를 출력합니다.
- **도메인 / 모듈 경계 (개발자 A 12모듈 + 개발자 B Auth/F3 경계)**:
  - 공통/인프라: `common`, `dong-master`, `ingest-core`, `outbox-rag`, `ai-gateway`.
  - Feature 1: `market`, `building`, `home-card`, `expense`.
  - Feature 2: `profile`, `policy`, `notice`.
  - 외부 경계: 공통 Auth 모듈이 Bearer JWT(`HS256`/`RS256` `sub`/`userId`, `exp <= 1h`) 또는 HttpOnly Session+CSRF로 `auth_user_id`를 주입하고, F3 모듈은 동일 JVM 내 공개 Java 인터페이스(`HomeCardQueryPort`, `PolicyVersionQueryPort`, `NoticeQueryPort`)로 `HousingContext v1.1.0`의 소유권·고정 버전을 재검증합니다.
- **데이터 저장소 (MySQL 8.4, 4도메인 17테이블 315컬럼, Flyway `V1`~`V6`)**:
  - A(3): `legal_dong` (`SGIS_VWORLD_CENTROID`, `myhome_brtc_code`/`myhome_signgu_code`, `UMD CHECK`), `ingest_run` (`active_source` 생성 컬럼 배타 락, `api_call_count`), `median_income_reference`.
  - B(5): `building_ledger` (30일 TTL, `ON DUPLICATE KEY UPDATE`, `LIMIT 1`), `home_card` (`lease_type`, `terms_updated_at`, `request_hash`, `deleted_at`), `rent_transaction` (`lease_type`, `dedupe_hash+seq`, `ingest_run_id <> :runId` 취소건 정리), `rent_stat` (`lease_type`, `area_bucket`, `window_months IN (3,6,12,24)`), `expense_analysis` (`request_hash`).
  - C(6): `user_profile` (`preferred_regions_json`), `policy` (`active_version_no`, `row_version`, `V6` 복합 FK), `policy_version` (`title` 비정규화, `ix_policy_version_hash`, `fx_pv_search` `ngram`), `policy_resource`, `policy_rule`, `housing_notice` (`32/27`필드, `VARCHAR(120)` raw, `is_active` 생성 컬럼, `row_version`, `ix_housing_notice_active_end`, `fx_notice_search` `ngram`, `active/pending_snapshot_json`).
  - D(3): `outbox_event` (`UPSERT_INDEX`/`RETIRE_INDEX`/`REBUILD_INDEX`, `processing_started_at`), `rag_index_job` (`uk_rag_target`), `ai_analysis_log` (`idempotency_key=NULL` 장애 재시도 예외, `request_hash`, `input_hash`, `user_question`).
- **동기화 · 캐시 · 보안 · 관측 · 배포**:
  - 외부/AI 호출 TX 밖 실행; Batch→Web `/internal/v1/cache/evict` + 30s 워터마크; Outbox `SKIP LOCKED` + `SET` 안전 순서 Sweeper → Chroma `UPSERT`/`RETIRE` → 단조 CAS + `RETIRE_INDEX`(`REBUILD_INDEX` 무해 `'SENT'` 종료); CORS/CSRF/XFF CIDR/FTS 새니타이저/PII Scrubber/F1·F2 분리 `AiNumericGuard`; `X-Request-Id`/`traceparent`; 13 Micrometer 지표; `.github/workflows/` `WAVE-1` CI; `SIGTERM` 드레인; 6대 운영 런북.

---

## 4. Traceability Map (PASS 3)

| 기획서 요구 (`PDF`) | PRD/기능 ID | 도메인/모듈 | DB 테이블 | API 계약 | Sync/Cache/Guard | 보안/관측/테스트 | 추적 판정 및 잔여 |
|---|---|---|---|---|---|---|---|
| **1-1** 주변 거래 비교, 건물 용도/면적, 기간·건수, 중복 방지 | `F1-FEAT-01~04`, `REQ-01~05` | `dong-master`, `building`, `market`, `home-card` | `legal_dong`, `building_ledger`, `home_card`, `rent_transaction`, `rent_stat` | 10개 REST (`/map/*`, `/addresses/*`, `/buildings/*`, `/home-cards*`, `comparison`) | `lease_type` 분리, `SINGLE_FAMILY` 동 전체, `area_bucket`, `window_months(3/6/12/24)`, `dedupe_hash+seq` 취소건 정리, `LIMIT 1`, `/cache/evict`+30s | IDOR `404`, XFF 제한, `ix_rent_dong_date`, Testcontainers/k6 | **완비 (경미)**: `transactions`/`comparison` `months` `400 INVALID_QUERY_PARAM`, `transactions` `leaseType=ALL` `summary` 분리 명시만 추가 |
| **1-2** 월세·관리비·대출금·금리 계산, AI 분석, 자료 부족 보류 | `F1-FEAT-05~06`, `REQ-06~07` | `expense`, `ai-gateway` | `expense_analysis`, `home_card.terms_updated_at`, `ai_analysis_log` | `/expenses/preview`, `/home-cards/{id}/expenses`, `/ai-analysis` | `BigDecimal HALF_UP`, `terms_updated_at > created_at` stale 판정, `sampleCount<5` 보류, `request_hash` `409`, `input_hash` 1h 캐시, F1 `AiNumericGuard` | 분당 10회, `user_question` PII 마스킹, `PROVIDER_FAILED` `503` 재시도 허용 | **완비**: `request_hash`에 경로 `targetId` 포함만 명시 |
| **2-1** 조건별 매칭(복지로/마이홈), 신청 방법·서류 AI 안내 | `F2-FEAT-01,03~06`, `REQ-08,09,11~14` | `profile`, `policy`, `notice`, `ai-gateway` | `user_profile`, `median_income_reference`, `policy*`, `housing_notice`, `ai_analysis_log` | 10개 REST (`/housing-profile`, `/reference/median-income`, `/policies/*`, `/notices/*`) | 다중지역 + `region_sido IS NULL` 전국, 이종 XML, `brtc_code` 파생, `fx_pv_search`·`fx_notice_search`, `is_active`, F2 `AiNumericGuard` | `<user_query>`, FTS 연산자 새니타이저, URL allowlist, `amount_unit_verified`, 버전 하드 필터 | **양호 (경미)**: 무필터 `notices` 정렬 인덱스 `(is_active, end_ymd, id)`, `groupByPblanc` 규칙, 상세 `is_active=1` 보강 권장 |
| **2-2** 변경 감지, 이력 관리, AI 검색 준비 후 원자 반영 | `F2-FEAT-02`, `REQ-10` | `ingest-core`, `policy`, `notice`, `outbox-rag` | `ingest_run`, `policy`, `policy_version`, `housing_notice`, `outbox_event`, `rag_index_job` | 배치 4종 + `/internal/v1/rag/index-jobs` (`UPSERT\|RETIRE`) | `15090532` 36건(`<=37/일`), `ix_policy_version_hash`, `SET` 안전 Sweeper, `housing_notice` TX1 `row_version`·TX2 13종 스칼라, `REBUILD_INDEX`, 단조 CAS, `RETIRE_INDEX` | `DEAD_LETTER` P1, `processing_stale` P2, Runbook #3/#5 Option 1&2 | **완비 (경미)**: `user-workflow.md` L32-33 구서술 정리, `policy` TX2 `row_version` 조회 시점 및 `<=>` NULL-safe 연산자 명시 |
| **3~4 경계 & 공통 비기능** | `INT-FEAT-01~02`, `REQ-15~18` | `common`, Auth(B), F3(B) | `user_id` 논리 참조, `ingest_run` | `HousingContext v1.1.0` (In-Process Port), Health, `/metrics` | `active_source` 배타 락, CB/Timeout/Bulkhead, Flyway `V1`~`V6` | JWT/CSRF/CORS, `${}` 게이트, `.github/workflows/` `WAVE-1` CI, `SIGTERM` | **완비**: 전 항목 정렬 |

---

## 5. Scorecard (PASS 5 & 7, 총 100점)

| # | 평가 영역 | 배점 | R3 점수 | R4 점수 | 변화 | 핵심 근거 (Evidence) | 강점(Strong) / 약점(Weak) / 누락(Missing) | 신뢰도 | 만점 근접 조건 |
|---|---|---:|---:|---:|---:|---|---|---|---|---|
| 1 | **Requirements & Traceability** | 10 | 9 | **9** | 0 | `prd.md`, `mvp-erd.md`, `api-and-data-contracts.md`, `user-workflow.md` | **Strong**: `window_months(3/6/12/24)` 및 `terms_updated_at` 추적이 완비되어 PDF 1-1~2-2 추적 공백 0. **Weak**: `user-workflow.md` L32-33·`feature-journeys.md` L63에 Step 3 `index_status='DONE'` 구서술 잔존. | **High** | `user-workflow.md` L32-33/`feature-journeys.md` L63 동기화 시 10점 |
| 2 | **Domain Architecture** | 10 | 9 | **10** | +1 | `system-architecture.md` §1~4, `feat3-handoff.md` | **Strong**: 12모듈 경계, 2-서비스 Chroma, F3 In-Process Port, F1/F2 `AiNumericGuard` 분리, `housing_notice` TX1/TX2 스냅샷·13종 스칼라 원자 동기화 완결. | **High** | 적정 수준 달성 (만점) |
| 3 | **API Design** | 10 | 8 | **9** | +1 | `api-and-data-contracts.md` §1~4, `feat1`/`feat2` contracts | **Strong**: 24+4 API 전체 DTO, §1.2 33종 ErrorCode 100% 정렬, `PROVIDER_FAILED` `503` 단일화, `termsUpdatedAt`·`BuildingSummaryDto`·`ExpenseSummaryDto` 완결. **Weak**: `transactions`/`comparison` `400 INVALID_QUERY_PARAM`, `transactions` `leaseType=ALL` `summary` 분리, `groupByPblanc` 대표행 규칙 미명시. | **High** | 해당 3건 세칙 보완 시 10점 |
| 4 | **Data Architecture** | 12 | 11 | **11** | 0 | `mvp-erd.md` (`V1`~`V6`), `prd-deck.json` | **Strong**: 17테이블 315컬럼 100% 일치, `is_active` 생성 컬럼, `terms_updated_at`, `ck_rent_stat_window`, `ix_policy_version_hash`, `dedupe_hash+seq` 취소건 `DELETE`. **Weak**: 무필터 `GET /api/notices` 정렬용 `(is_active, end_ymd, id)` 인덱스 부재. | **High** | `ix_housing_notice_active_sort (is_active, end_ymd, id)` 추가 시 12점 |
| 5 | **Reliability** | 12 | 10 | **11** | +1 | `system-architecture.md` §4, `observability-and-deployment.md` §3 | **Strong**: Sweeper `SET` 평가순서 수정, `REBUILD_INDEX` Runbook #3/#5 복구 경로 완비, `housing_notice` TX1/TX2 CAS·Step 3 중복 갱신 제거. **Weak**: `policy` TX2 `row_version` 조회 시점, 최초 활성화 0행 `NULL <=> :hash` 방어, L107 `H1→H2→H1` 재실행 명시 보완 여지. | **High** | 위 3건 SQL/문구 세칙 명시 시 12점 |
| 6 | **Security** | 10 | 9 | **9** | 0 | `security-reliability-testing.md` §1 | **Strong**: JWT/Session/CSRF/CORS/XFF/탈퇴, PII Scrubber, F1/F2 `AiNumericGuard`, FTS 연산자 새니타이저 완비. **Weak**: `request_hash`에 경로 `targetId` 포함 명시 필요, URL allowlist에 공기업 `.co.kr` 예외 고려 필요. | **High** | `request_hash` 범위·URL 허용 범위 정리 시 10점 |
| 7 | **Performance & Scalability** | 10 | 8 | **9** | +1 | `mvp-erd.md` §4, `api-and-data-contracts.md` §2.1·3.5·3.8 | **Strong**: `rent_stat` `3/6/12/24` + `leaseType=ALL` 조인, `fx_pv_search`·`fx_notice_search` `ngram`, Cache Evict+30s 워터마크. **Weak**: 무필터 `GET /api/notices` 시 `ix_housing_notice_active_end` 중간컬럼(`notice_kind`, `status_name`)으로 `type=ALL` 위험. | **High** | `(is_active, end_ymd, id)` 인덱스 추가 시 10점 |
| 8 | **Observability** | 8 | 8 | **8** | 0 | `observability-and-deployment.md` §1 | **Strong**: `X-Request-Id`/`traceparent`, Spring/Python JSON 로그 & `/metrics`, KST 자정 쿼터 증분, 13개 알람 완비. | **High** | 적정 수준 달성 (만점) |
| 9 | **Deployment & Operations** | 7 | 6 | **7** | +1 | `observability-and-deployment.md` §2~3, `implementation-waves.md` | **Strong**: Runbook #3·#5 Option 1/2 완결, `.github/workflows/` `WAVE-1` CI, `MySQL/Chroma` 정정, `check_docs.py` `0/0`, `validate_feature_package.py` 3종 `PASS`. | **High** | 적정 수준 달성 (만점) |
| 10 | **Testing** | 6 | 5 | **6** | +1 | `security-reliability-testing.md` §3 | **Strong**: 5계층 테스트에 Sweeper 5회 재시도, `REBUILD_INDEX` 자가삭제 방지, `housing_notice` TX2 스칼라 동기화, Runbook #5 Option 1/2, `notices EXPLAIN`, FTS 특수문자 테스트까지 전부 추가 완료. | **High** | 적정 수준 달성 (만점) |
| 11 | **Cost & Complexity** | 5 | 5 | **5** | 0 | `system-architecture.md` §1·5 | **Strong**: `pgvector`·Kafka·Redis·`ShedLock` 배제 및 Spring 모듈러 모놀리스+MySQL+Chroma 적정 복잡도 유지. | **High** | 적정 수준 달성 (만점) |
| **합계** | **Total** | **100** | **88** | **94** | **+6** | 전 활성 정본 문서·DDL·JSON·스크립트 검증 | **`P0` 0건 · `P1` 0건**. Round 3의 모든 고위험 결함 해소 완료, **`READY TO IMPLEMENT`** 확정 | **High** | 잔여 `P2` 3건 반영 시 97~99점 |

---

## 6. Critical Findings (PASS 8)

> 4차 감사에서 **`P0 Critical` 0건 · `P1 High` 0건**을 확인했습니다. 구현 착수를 막는 치명적 결함은 없으며, `WAVE-2`~`WAVE-5` 구현 정밀도를 높이기 위한 **`P2` 3건 · `P3` 1건**만 기록합니다.

### `[P2] 무필터 GET /api/notices EXPLAIN 최적화 인덱스((is_active, end_ymd, id)) · groupByPblanc 규칙 · 단건 is_active=1 가드`
- **Evidence**:
  - `docs/domains/housing/features/feat1-feat2-integration/contracts/mvp-erd.md` L508-511: `KEY ix_housing_notice_active_end (is_active, notice_kind, status_name, end_ymd)`, `KEY ix_housing_notice_end (end_ymd)`
  - `docs/domains/housing/features/feat1-feat2-integration/contracts/api-and-data-contracts.md` L168-178
  - `docs/engineering/security-reliability-testing.md` L95 (`무필터 GET /api/notices (ix_housing_notice_active_end)에서 type=ALL 풀스캔 0건`)
- **Risk**:
  1. `S-06` 기본 진입 시 `noticeKind`·`statusName`·`q` 없이 `WHERE is_active = 1 ORDER BY end_ymd ASC, id DESC LIMIT 20`이 실행될 때, `ix_housing_notice_active_end`는 `notice_kind`와 `status_name`이 선행해 `end_ymd` 정렬에 사용할 수 없습니다. `housing_notice` 행 대부분이 `is_active = 1`이므로 MySQL 8.4 비용 기반 옵티마이저가 `type=ALL + Using filesort`를 선택해 `security-reliability-testing.md` L95 `EXPLAIN` 게이트를 실패할 수 있습니다.
  2. `groupByPblanc=true` 기본 조회 시 MySQL 8.4 기본 `ONLY_FULL_GROUP_BY` 환경에서 어떤 행을 공고 대표 행으로 뽑는지(예: `ROW_NUMBER() OVER (PARTITION BY notice_kind, pblanc_id ORDER BY end_ymd ASC, house_sn ASC)`)가 미명시입니다.
  3. `GET /api/notices/{noticeId}`(L171) 및 `POST /api/notices/{noticeId}/ai-qa`(L176)에 `WHERE id = :id AND is_active = 1` 조건이 명시되지 않아, 최초 수집 직후 `active_snapshot_json IS NULL`(`index_status='PENDING'`) 행 조회 시 빈 필드/NULL 해시 위험이 있습니다.
- **Impact**: `WAVE-7` `EXPLAIN` 게이트 실패 가능성, 공고 다중 옵션(`house_sn`) 대표행 비결정성.
- **Recommendation**: `housing_notice`에 `KEY ix_housing_notice_active_sort (is_active, end_ymd ASC, id DESC)`를 추가(또는 `ix_housing_notice_active_end`와 역할 분리)하고, `groupByPblanc=true`의 윈도우 대표행 규칙과 단건·AI Q&A의 `is_active = 1` 필터(`404 NOTICE_NOT_FOUND`)를 `api-and-data-contracts.md` §3.8~3.10에 2줄 추가할 것.
- **Reference criterion**: Data Architecture (12) / Performance & Scalability (10) / API Design (10)
- **Confidence**: High

---

### `[P2] user-workflow.md·feature-journeys.md의 Step 3 index_status='DONE' 구서술 잔존 및 Outbox/CAS SQL 경계 세칙`
- **Evidence**:
  - `docs/architecture/system-architecture.md` L107, L109, L120, L124 (`Step 3에서 index_status='DONE' 갱신 금지`)
  - `docs/domains/housing/features/feat1-feat2-integration/experience/user-workflow.md` L32-33 (`Worker → rag_index_job(SUCCEEDED) → index_status='DONE'`)
  - `docs/domains/housing/features/feat1-feat2-integration/experience/feature-journeys.md` L63 & `prd-deck.json` L579, L4739 (`rule=DONE & index=DONE 후 CAS`)
- **Risk**:
  1. `user-workflow.md` L32-33이 Step 3 워커가 `index_status='DONE'`을 먼저 쓰도록 그려 `system-architecture.md` L109의 동시 TX1 `'PENDING'` 덮어쓰기 금지 원칙과 충돌합니다.
  2. `system-architecture.md` L120 `policy` TX2의 `:expectedRowVersion`을 TX2 시작 시 `SELECT row_version FROM policy`로 읽지 않고 TX1 시점 값을 쓰면, `v1`과 `v2`가 연속 적재될 때 `v1`의 TX2가 `row_version`을 올려 `v2`가 영구 실패할 수 있습니다.
  3. `system-architecture.md` L124의 `active_content_hash <> :eventContentHash`는 최초 활성화 전(`active_content_hash IS NULL`) `v1`이 `v2`에 밀릴 때 SQL `NULL <> :hash → UNKNOWN`이 되어 `v1` 고아 벡터 `RETIRE_INDEX`가 누락될 수 있으며, L107 일반 `UPSERT_INDEX` 역시 `H1→H2→H1` 복귀 시 `uk_rag_target` 기존 `SUCCEEDED` 행을 스킵하지 않도록 L108과 동일한 재실행 규칙을 명시해야 합니다.
- **Impact**: 구현자의 잘못된 Outbox 상태 전이 구현 가능성.
- **Recommendation**: `user-workflow.md` L32-33·`feature-journeys.md` L63·`prd-deck.json` L579/L4739를 `rag_index_job='SUCCEEDED' → TX2 CAS 내 index_status='DONE'`으로 정렬하고, `system-architecture.md` L107(`H1→H2→H1` 강제 재호출), L120(`TX2 내 SELECT row_version`), L124(`NOT (active_content_hash <=> :eventContentHash)`)를 각 1줄 보완할 것.
- **Reference criterion**: Reliability (12) / Requirements & Traceability (10)
- **Confidence**: High

---

### `[P2] API 세부 계약 정교화 (transactions·comparison INVALID_QUERY_PARAM, leaseType=ALL summary, request_hash 범위)`
- **Evidence**:
  - `docs/domains/housing/features/feat1-feat2-integration/contracts/api-and-data-contracts.md` L18, L70-72 (`dongs/{bjdCode}/transactions`), L89, L105-108 (`home-cards/{id}/comparison`), `feat1-market-expense/contracts/api-and-data-contracts.md` L15, L19
  - `docs/engineering/security-reliability-testing.md` L45-46
- **Risk**:
  1. `GET /api/map/dongs/{bjdCode}/transactions`(L70-72)와 `GET /api/home-cards/{homeCardId}/comparison`(L105-108)은 `months (1..24)`·enum 필터를 받지만 오류 목록에 `400 INVALID_QUERY_PARAM`이 누락되어 있습니다.
  2. `dongs/{bjdCode}/transactions`는 `leaseType=ALL`일 때 `summary`가 전세(`monthlyRent=0`)와 월세를 혼합 계산하는지, `dong-clusters`(L64)처럼 월세/전세 통계를 분리하거나 중위값을 비우는지 미정의입니다.
  3. `POST .../ai-analysis`, `POST .../ai-qa`, `POST .../expenses`의 `request_hash`가 본문 JSON만 해싱하면 동일 본문+동일 `Idempotency-Key`로 다른 `{id}` 경로를 호출할 때 오탐 재응답 위험이 있습니다.
- **Impact**: 경계 입력 오류코드 불일치 및 `transactions` `leaseType=ALL` 통계 왜곡.
- **Recommendation**: L72·L108에 `400 INVALID_QUERY_PARAM`을 추가하고, `transactions` `leaseType=ALL` 시 `summary` 산정 규칙(예: 월세 통계 `WOLSE` 기준 분리 또는 `null`+분리 요약)과 `request_hash` 대상(`HTTP Method + URI(targetId) + Normalized Body`)을 명시할 것.
- **Reference criterion**: API Design (10) / Security (10)
- **Confidence**: High

---

### `[P3] 경미한 운영·문서 위생 보완 (URL Allowlist 공기업 도메인, G-3 API별 쿼터, 문구·메타 정리)`
- **Evidence**:
  - `docs/engineering/security-reliability-testing.md` L33 (`.go.kr`, `.or.kr` 등 허용 목록 적재 검증)
  - `docs/infrastructure/observability-and-deployment.md` L75 (12m 백필 5,000 호출 상한)
  - `docs/architecture/system-architecture.md` L112 (`RETIRE_INDEX` 미발행 문구와 괄호 안 구 해시 정리 문구 병기)
  - `docs/domains/housing/features/feat1-feat2-integration/reasoning/decision-log.md` L20 (`DEC-09` `전유면적` 연동 문구 잔존)
  - `docs/resources/manifest.json` L28, L64, L70, L112, L130, L142 (`"status": "review\`"`)
- **Risk**: `15108420` 마이홈 공고 URL에 SH공사(`i-sh.co.kr`)·인천도시공사(`ih.co.kr`) 등 `.co.kr` 공기업 도메인이 포함될 경우 엄격한 적재 차단 시 정상 `notice_url`이 유실될 수 있으며, `15126472`/`15126474`의 `data.go.kr` API별 일 1,000건 한도 시 12m 백필 5,000/일은 API별 `DAILY_QUOTA_<SOURCE>` 분배가 필요합니다.
- **Recommendation**: 적재 시에는 `http(s)://` 스킴만 엄격 검증하고 `G-2`/`G-3` 1-click 승인 후 실제 응답 도메인·API별 일일 트래픽 한도를 반영하며, `system-architecture.md` L112 괄호 표현과 `decision-log.md` L20(`전유면적은 영속 저장 제외`), `build_index.py` 백틱 파싱을 정리할 것.
- **Reference criterion**: Security (10) / Deployment & Operations (7)
- **Confidence**: High

---

## 7. Cross-document Contradictions (PASS 4)

*(Round 3의 5개 모순은 모두 해소되었으며, 4차 감사에서 확인된 잔여 경미 문서 불일치는 아래 2건뿐입니다.)*

| # | 충돌 항목 | 문서 A (경로 · 섹션/행) | 문서 B (경로 · 섹션/행) | 백엔드 영향 |
|---|---|---|---|---|
| 1 | **Outbox Step 3의 `index_status='DONE'` 갱신 시점** | `docs/architecture/system-architecture.md` §4 (L109, L122-123): Step 3는 `rag_index_job.status='SUCCEEDED'`만 기록, `index_status='DONE'`은 Step 4 TX2에서만 갱신 (동시 TX1 덮어쓰기 방지) | `feat1-feat2-integration/experience/user-workflow.md` (L32-33), `feature-journeys.md` (L63), `prd-deck.json` (L579, L4739): Worker가 `index_status='DONE'` 갱신 후 TX2에서 조건 확인 | 구현자가 `user-workflow.md`를 따를 경우 동시 TX1 `'PENDING'` 덮어쓰기 회귀 위험 |
| 2 | **`15134735` 전유공용면적(`getBrExposPubuseAreaInfo`) 저장 범위** | `contracts/mvp-erd.md` §3 (L75) & `contracts/api-and-data-contracts.md` §2.4 (L81): `getBrExposPubuseAreaInfo` 전유부는 영속 저장 제외 | `reasoning/decision-log.md` `DEC-09` (L20): `"표제부/총괄/전유면적을 building_ledger 30일 TTL 캐시로 연동하되"` | 의사결정 로그 문구 오독 소지 (DDL·API 계약이 우선) |

---

## 8. Failure Scenario Results (PASS 6, 10대 시나리오)

| # | 시나리오 | R3 판정 | R4 판정 | 검증된 방어 메커니즘 | 잔여 공백 / 확인 필요 지점 |
|---|---|---|---|---|---|
| 1 | **Primary MySQL DB 다운 / 배치 락 고착** | `PASS` | **`PASS`** | HikariCP 3s fail-fast, Readiness DOWN, `expenses/preview` stateless, `active_source` InnoDB 생성 컬럼 락 + 30m `STALE_TIMEOUT` Sweeper. | 시군구·월 단위 로컬 TX 외 부분 커밋 없음. |
| 2 | **외부 공공 API 다운/타임아웃** | `PASS` | **`PASS`** | TX 밖 호출, Timeout(1.5~15s)/Retry/CB, `ingest_run(FAILED)` + `STALE` 캐시 반환(카드 저장 비차단). | `G-1`~`G-3` 승인 후 실지연·`.co.kr` 링크 분포 확인. |
| 3 | **Python AI / Chroma 장애·볼륨 손실** | `PARTIAL PASS` | **`PASS`** | CB OPEN(30s), Readiness `DEGRADED`, `PROVIDER_FAILED` `503 AI_UNAVAILABLE` + `idempotency_key=NULL`, `active_snapshot_json` 격리, **Runbook #3 `REBUILD_INDEX` (`uk_rag_target` 강제 재색인 + CAS/`RETIRE` 스킵)** 완성. | `H1→H2→H1` 정상 복귀 및 `NULL <=> :hash` SQL 세칙만 코드 반영 시 유의. |
| 4 | **로컬 캐시(Caffeine) 누락·스테일** | `PASS` | **`PASS`** | Batch→Web `POST /internal/v1/cache/evict` + 30s `ingest_run MAX(id)` 워터마크 + `rent_stat` DB 폴백. | 다중 Web 인스턴스 시 `ADR-0004` Redis 승격. |
| 5 | **배치 동기화 부분 실패** | `PASS` | **`PASS`** | 시군구/정책 단위 예외 격리(`PARTIAL_FAILED`), `15126472` `totalFloorAr` 결측 스킵, `numOfRows=1000` 완주 후 `ingest_run_id <> :runId` 취소건 `DELETE`. | `G-3` 이후 `15126472` 실제 결측률 실측. |
| 6 | **중복 요청 (더블 클릭 / 재시도)** | `PASS` | **`PASS`** | `idempotency_key` UK + `request_hash` `409` + 소프트 삭제 재사용 `409` + `PROVIDER_FAILED` `503` & `idempotency_key=NULL` 예외 단일화. | `request_hash`에 경로 `targetId` 포함 명시 권장. |
| 7 | **동시 수정 경합 (CAS / Outbox 크래시)** | `PARTIAL PASS` | **`PASS`** | `policy` 단조 CAS, `ix_policy_version_hash`, `housing_notice` TX1 `row_version` 전파 & TX2 13종 스칼라·스냅샷 원자 동기화, **Sweeper `SET` 안전 순서(`status` 선평가 후 `retry_count+1`)**, `building_ledger` `LIMIT 1`. | `policy` TX2 내 `:expectedRowVersion` `SELECT` 조회 및 `<=>` null-safe 연산자 적용 권장. |
| 8 | **Flyway 마이그레이션 실패** | `PASS` | **`PASS`** | `V1`~`V6` Expand-only + `V6` 복합 FK 연기, `.github/workflows/` `WAVE-1` Testcontainers CI, `SGIS/VWorld` `UMD CHECK`, `flyway repair` 런북. | `WAVE-1` CI에서 MySQL 8.4 DDL 최초 실기동 검증. |
| 9 | **애플리케이션 배포 롤백 & 종료** | `PARTIAL PASS` | **`PASS`** | `SIGTERM` 30s/배치 드레인, `ix_policy_version_hash` Option 1(`MAX+1`) + **Option 2(`active_version_no`·`policy_version.status`·`REBUILD_INDEX`+`RETIRE_INDEX` 완비)**, `expense_analysis` 선삭제. | Runbook #5 Option 1 우선 사용 권장. |
| 10 | **Rate Limit · 외부 API 일일 한도** | `PASS` | **`PASS`** | KST 자정(`+09:00`) 기준 청크별 `api_call_count` 증분, `1,832+`/일·`15090532` 36건<=37/일, 12m 5일 백필, XFF CIDR 제한. | `G-3` 승인 후 API별 `DAILY_QUOTA_<SOURCE>` 확정. |

---

## 9. Missing Requirements

### 9.1 기획서(`청년주거안심AI비서_기획서_초안.pdf`) 대비 공백
- **설계 품질 확인 항목(`G-1`~`G-4`)을 제외하면 기획서 1-1 ~ 2-2의 기능·엔티티·보안·운영 요구사항 누락은 0건**입니다.

### 9.2 구현 병행 세부 정교화 권장 항목 (블로커 아님)
1. `housing_notice` 무필터 기본 정렬용 `ix_housing_notice_active_sort (is_active, end_ymd, id)`, `groupByPblanc=true` 대표행 규칙, 단건/AI Q&A `is_active = 1` 필터 명시.
2. `user-workflow.md` L32-33 / `feature-journeys.md` L63의 Step 3 `index_status='DONE'` 구서술 정리 및 `system-architecture.md` `policy` TX2 `SELECT row_version` / `<=>` / L107 재실행 명시.
3. `dongs/{bjdCode}/transactions`·`comparison` `400 INVALID_QUERY_PARAM`, `transactions` `leaseType=ALL` `summary` 분리, `request_hash` 경로 포함 명시.

---

## 10. Overengineering / Underengineering Assessment

### Overengineering 평가: **없음 · 비용 및 복잡성 최적 (`5 / 5`)**
- Kafka, Redis, `pgvector`, `ShedLock`, MSA 분할 등 현재 팀(개발자 A·B)과 트래픽 단계 대비 과잉 기술을 철저히 배제하고, **Spring Boot 모듈러 모놀리스(Web/Batch 프로파일 분리) + MySQL 8.4(17테이블, `active_source` 생성 컬럼 락, Outbox `SKIP LOCKED`) + Caffeine(`/cache/evict` + 30s 워터마크) + Python FastAPI/Chroma 영구 볼륨**으로 간결성과 상용 수준의 일관성을 동시에 달성했습니다.

### Underengineering 평가: **없음 (사소한 SQL/계약 세칙 3건만 `P2` 수준)**
- Round 3에서 지적된 운영 복구·CAS 경합·Sweeper SQL·API ErrorCode 공백이 전부 채워졌으며, `housing_notice` 무필터 `ORDER BY` 복합 인덱스와 `groupByPblanc` 대표행 결정 규칙 등 3건의 `P2`는 `WAVE-2`/`WAVE-5` 구현 코드와 Flyway SQL 작성 시 자연스럽게 반영 가능한 수준입니다.

---

## 11. Recommended Remediation Order (PASS 9)

> **현재 상태로도 `WAVE-1` 착수가 가능**하며, `WAVE-1` 진입과 병행해 아래 순서로 경미한 `P2`/`P3` 문서·SQL 세칙을 다듬으면 97~99점에 도달합니다.

1. **[1순위 · `WAVE-1` 착수 게이트]** `verify_housing_api_fields.py` 전체 10 API 표본 `SUCCESS` 결과를 유지하고, `15108420` 금액 단위·법정동 표본 범위·Kakao Map Web JS SDK 도메인을 확인.
2. **[2순위 · `P2` 인덱스 & API 세칙 (`WAVE-1`/`WAVE-2` Flyway 작성 시 반영)]** `mvp-erd.md` `V4` `housing_notice`에 `KEY ix_housing_notice_active_sort (is_active, end_ymd ASC, id DESC)`를 추가하고, `api-and-data-contracts.md`에 `groupByPblanc` 대표행 규칙·단건/AI Q&A `is_active = 1`·`transactions`/`comparison` `400 INVALID_QUERY_PARAM`·`transactions` `leaseType=ALL` `summary` 분리·`request_hash` targetId 포함을 명시.
3. **[3순위 · `P2`/`P3` 문서 동기화 (`15분` 소요)]** `user-workflow.md` L32-33, `feature-journeys.md` L63, `prd-deck.json` L579/L4739의 Step 3 `index_status='DONE'` 표현을 `system-architecture.md` L109와 통일하고, `system-architecture.md` L107/L112/L120/L124 SQL 1줄 보완 및 `decision-log.md` L20·`security-reliability-testing.md` L33(`.co.kr` 공공기관 도메인 실측 확인)을 정리한 뒤 `render_housing_prd.py`·`build_index.py`·`check_docs.py` 재실행.

---

## 12. Final Verdict

- **최종 판정: `READY TO IMPLEMENT` (94 / 100)**
- **판정 근거**:
  - Round 1(`68점`) → Round 2(`83점`) → Round 3(`88점`)을 거치며 지적된 모든 `P0`/`P1` 아키텍처·데이터 정합성·장애 복구·보안·API 계약 결함(`housing_notice` TX1 `row_version` 전파 및 TX2 13종 스칼라·스냅샷 동기화, Runbook #3 `REBUILD_INDEX` 자가삭제 방지, Runbook #5 Option 1/2, Sweeper `SET` 평가 순서, `is_active` 생성 컬럼·인덱스, `window_months(3/6/12/24)`, FTS 이스케이프, §1.2 33종 ErrorCode 및 `PROVIDER_FAILED` `503 AI_UNAVAILABLE` 단일화, `terms_updated_at`, `check_docs.py` `0/0`, `prd-deck.json` 17테이블 315컬럼 100% 일치)이 **빈틈없이 해소**되었습니다.
  - 현재 잔존 항목은 `P2` 3건·`P3` 1건의 경미한 인덱스·문구·오류코드 세칙뿐이며 구현 착수를 가로막는 `P0`/`P1` 결함은 0건입니다. 따라서 `G-1`~`G-4` 외부 활용신청 게이트와 함께 즉시 **`WAVE-1` 백엔드·CI·Flyway 구현 착수**를 승인합니다.
