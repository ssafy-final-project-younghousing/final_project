> 현재 실행 기준: [로컬 시연 구성](../../deploy/README.md). 아래 Python/Ollama/Chroma·구 ERD·구 CI 설명은 과거 설계이며 현재 구현 완료를 뜻하지 않습니다. 2026-12-21 현재는 Spring GMS·MySQL RAG·GitHub Actions를 사용하고, 외부 배포는 사용자 요청으로 보류했습니다.

# 관측성 · 배포 · 마이그레이션 · 운영 런북 · Feature 1·2

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `1.3.0` |
| 갱신일 | `2026-12-08` |
| 범위 | 구조화 로깅, 메트릭·알람, GitHub Actions CI/CD, Graceful Shutdown, 배치 스케줄·12개월 백필·보존 정책, Flyway, 런북 |
| 관련 정본 | [시스템 아키텍처](../architecture/system-architecture.md), [보안·신뢰성·테스트](../engineering/security-reliability-testing.md), [17테이블 ERD 정본](../domains/housing/features/feat1-feat2-integration/contracts/mvp-erd.md) |

---

## 1. 관측성 설계 (Observability)

### 1.1 분산 추적 및 상관 ID (`Correlation ID`)
- **HTTP 진입점**: Vue 3 SPA 또는 API Gateway가 보낸 `X-Request-Id` 헤더가 없으면 Spring `CorrelationFilter`가 UUID를 생성해 MDC `correlationId`에 주입하고 응답 헤더 및 `ErrorEnvelope.error.requestId` / `SuccessEnvelope.meta.requestId`로 반환한다.
- **서비스 간 전파**: Spring → Python FastAPI 및 Batch → Web `/internal/v1/cache/evict` 호출 시 `X-Request-Id`와 W3C `traceparent` 헤더를 전파한다. 비동기 파이프라인은 `outbox_event.trace_id`와 `ai_analysis_log.request_id`에 기록해 배치·Outbox·AI 추론을 단일 ID로 역추적한다.

### 1.2 구조화 JSON 로깅 규약 (Spring + Python FastAPI 공통)
- **Spring Boot (`web`/`batch`)**: JSON 형식으로 출력하며 필수 필드는 `{ "ts", "level", "service", "correlationId", "module", "userIdHash", "ingestRunId", "eventId", "durationMs", "status", "errorCode", "msg" }`다.
- **Python FastAPI (`service="housing-ai"`)**: `X-Request-Id`와 `traceparent`를 `correlationId`로 동일 JSON 스키마에 남기고, `/metrics` 엔드포인트(`python_ai_requests_total`, `python_rag_index_duration_seconds`, `chroma_collection_documents`)를 Prometheus 스크래핑 대상으로 노출한다.
- 인증키, `Authorization` 헤더, 원문 `servDtlLink` 쿼리 토큰, 사용자 상세 주소 및 PII(주민등록번호·연락처·계좌번호)는 로그 출력 전 마스킹한다.

### 1.3 핵심 메트릭 및 알람 기준 (Micrometer / Prometheus)

| 메트릭 이름 | 타입 | 라벨 | 알람 임계치 (Alert Rule) |
|---|---|---|---|
| `http.server.requests` | Timer | `uri`, `status`, `method` | 5xx 비율 >= 2% (5분) 또는 비교/지도 API p95 > 500ms |
| `hikaricp.connections.pending` | Gauge | `pool` | 대기 스레드 >= 5건 (1분 이상 지속 시 DB 풀 포화 P2 알람) |
| `housing.ingest.runs` | Counter | `source`, `status` | `FAILED` 2회 연속 또는 `PARTIAL_FAILED` 비율 > 20% |
| `housing.data.freshness.hours` | Gauge | `source` | 직전 성공 `finished_at` 경과 **> 36시간** 지속 시 Warning |
| `housing.external.calls` | Timer/Counter | `provider`, `http_status`, `business_status` | Kakao/건축HUB 4xx/5xx 급증 또는 `KEY_NOT_SUBSCRIBED` |
| `housing.external.quota.daily` | Gauge | `provider` (`15090532`, 실거래 등) | **KST 자정(`+09:00`)** 기준 `ingest_run.api_call_count`(청크별 중도 증분) 합계가 `DAILY_QUOTA_<SOURCE>`의 **80% 도달 시 Warning**, 95% 자동 차단 |
| `housing.outbox.pending` | Gauge | `aggregate_type` | `NEW`/`RETRY` 적체 100건 이상 또는 최장 대기 > 10분 |
| `housing.outbox.processing_stale` | Gauge | `aggregate_type` | `PROCESSING` 상태 `processing_started_at` **5분 초과 >= 1건** 시 P2 알람 및 `SET` 안전 순서 Sweeper 회수 확인 |
| `housing.outbox.dead_letter` | Counter | `aggregate_type`, `event_type` | **>= 1건 발생 시 즉시 P1 알람** |
| `housing.rag.jobs` | Timer/Counter | `target_type`, `job_type`, `status` | Python RAG 실패율 >= 10% (10분) |
| `chroma.disk.usage.ratio` | Gauge | `volume` (`/data/chroma`) | 영구 볼륨 사용률 **> 80%** 지속 시 P2 디스크 확장 경고 |
| `housing.ai.guardrail.blocked` | Counter | `analysis_type` | `AiNumericGuard` 차단(`GUARDRAIL_BLOCKED`) 비율 > 15% |
| `cache.gets` | Counter | `cache`, `result` (`hit`/`miss`) | `dong-clusters` 캐시 히트율 < 60% |

---

## 2. 배포 · 스케줄 · 마이그레이션 · 환경 설정

### 2.1 CI/CD 파이프라인 단계 (GitHub Actions 정본 · `WAVE-1` 조기 구축)
- 본 저장소의 CI/CD 정본은 **GitHub Actions (`.github/workflows/`)** 이며, 초기 구버전 `.gitlab-ci.yml` 설정은 아카이브/폐기되어 더 이상 사용하지 않는다.
- 핵심 정적·스키마 검증(`check_docs.py`, MyBatis `${}` 금지 정적 검사, Testcontainers Flyway `V1`~`V6` 검증)은 **`WAVE-1` 착수 시점에 `.github/workflows/`에 먼저 구성**하여 전 개발 주기(`WAVE-1`~`7`)의 PR을 자동 방어한다.
1. **Build & Static Gate**: Java 21 컴파일 + Spotless/Checkstyle + **MyBatis `${}` 금지 정적 검사** + Python Ruff/Mypy.
2. **Test Gate**: JUnit 5 단위 테스트 + Testcontainers MySQL 8.4 DDL/`EXPLAIN`/통합 테스트 + WireMock 외부 API 계약 테스트 + Python pytest (Chroma 메타데이터 필터 테스트 포함).
3. **Package & Security Scan**: Spring Boot OCI 이미지(`web`/`batch` 동일 아티팩트, 프로파일만 분리) 및 Python FastAPI 이미지 빌드.
4. **Staging Deploy & Migration Dry-Run**: Flyway 검증 및 스모크 테스트 후 Production Rolling/Blue-Green 배포.

### 2.2 헬스체크 분리 (`Liveness` vs `Readiness`) 및 Graceful Shutdown (`SIGTERM`)
- `/actuator/health/liveness`: JVM 프로세스 및 스레드풀 상태만 확인.
- `/actuator/health/readiness`:
  - **필수(`CRITICAL`)**: MySQL 8.4 DB 커넥션, 로컬 디스크.
  - **격리(`DEGRADED` 허용)**: Python FastAPI AI + Chroma 헬스 지표는 별도 커스텀 `HealthIndicator`로 노출하되, AI 장애가 로드밸런서의 Web 인스턴스 트래픽 차단(503 전체 다운)을 유발하지 않도록 readiness 그룹에서 분리한다.
- **Cooperative Graceful Shutdown (`SIGTERM`)**:
  - **Web Profile**: `server.shutdown=graceful`, `spring.lifecycle.timeout-per-shutdown-phase=30s`로 진행 중인 HTTP 요청만 완료하고 신규 트래픽 유입을 차단한다.
  - **Batch Profile**: `SIGTERM` 수신 시 Shutdown Hook이 신규 시군구 반복 및 `outbox_event` 신규 폴링을 즉시 중단하고, 진행 중인 단일 시군구 커밋 TX 또는 단일 Python RAG 호출(`<= 15s`)만 완료한 뒤 안전하게 `ingest_run` 상태를 마감한다(비정상 강제 종료 시에는 30m `ingest_run` Sweeper · 5m `PROCESSING` Sweeper가 복구).

### 2.3 배치 크론 스케줄 · 12개월 초기 백필 · 데이터 보존 정책

| 주기 / 시각 (KST) | 대상 작업 | 호출 예산 및 정합성 규칙 |
|---|---|---|
| **매일 02:00** | 국토부 전월세 4종 증분 적재 + `rent_stat` 재집계 | 당월·전월 호출(**229+ 시군구 × 4종 × 2개월 = `1,832+` 기본 호출**, KST 자정 기준 일 5,000건 `DAILY_QUOTA_RTMS` 한도 내 청크별 `api_call_count` 증분) → `POST /internal/v1/cache/evict` + 워터마크 |
| **매일 03:00** | 복지로 중앙부처 `15090532` 동기화 | 목록(`1 call`) + 등록 주거 카테고리 전수(`최대 36건` → **일 `<= 37 calls`**, 100건 한도 내 전수 점검; `api_call_count` 기록) |
| **매일 03:20** | 복지로 지자체 `15108347` 동기화 | 54건+ 목록 조회 후 `content_hash` / `source_modified_ymd` 변경 건만 버전 생성 |
| **매일 03:40** | 마이홈 `15108420` 임대·분양 공고 동기화 | `active_snapshot_json`/`pending_snapshot_json` 분리 적재 + 변경분 `UPSERT_INDEX` 발행 |
| **매일 04:00** | 데이터 보존(Retention) 배치 정리 | 아래 보존 정책 기준 만료 데이터 아카이브/물리 삭제 |
| **매월 1일 01:00** | `legal_dong` 개편 코드 점검 · 연도별 `median_income_reference` 점검 | 광주(`29xxx → 12xxx`) 등 개편 코드 및 신규 고시 중위소득 검증 |
| **매 5초 / 매 1분** | Outbox Poller (`SKIP LOCKED`) / Sweeper (`PROCESSING > 5m`) | 최대 20건 배치 폴링 + 5분 초과 크래시 회수 + `RETIRE_INDEX` 처리 |

- **12개월 초기 백필(Initial Backfill) 쿼터 분산**: 전국 229개 시군구 × 4종 × 12개월은 `11,000+` 호출이 필요하므로 `ingest_run.api_call_count` 합계 기준 **일일 최대 5,000 호출 상한**으로 5일간 분할 적재한다(1일차: 서울·수도권·광역시 핵심구 최근 3개월 우선 적재 → 2~5일차: 전국·과거 월 순차 백필).
- **데이터 보존(Retention) 정책**:
  - `outbox_event`: `status = 'SENT'` 완료 후 **14일** 경과 시 물리 삭제 (`DEAD_LETTER`는 운영 해결 전까지 보존).
  - `ai_analysis_log`: 생성 후 **90일** 경과 이력 파기 (익명 카운터 메트릭만 Prometheus로 유지).
  - `home_card` (소프트 삭제분 `deleted_at IS NOT NULL`): **30일** 유예 후 FK 순서에 따라 **자식 `expense_analysis`를 먼저 DELETE한 뒤 부모 `home_card`를 물리 삭제**한다(`fk_expense_home_card`).

### 2.4 Flyway 마이그레이션 순서 및 롤백 전략 (`V1` ~ `V6`)
MySQL 8.4 DDL은 암묵적 커밋(Implicit Commit)이 발생하므로 **순환 FK 충돌을 피하고 무중단 롤백이 가능한 확장(Expand-only) 순서**를 고정한다.

| 버전 | 생성 대상 | 의도 및 주의사항 |
|---|---|---|
| `V1__init_common_master.sql` | `legal_dong`, `ingest_run`, `median_income_reference` | 공간/행정코드(`SGIS/VWorld` `center_lat/lng` + `UMD CHECK`)·배치 생성 컬럼 락·기준중위소득 마스터 선행 생성 |
| `V2__init_feat1_tables.sql` | `building_ledger`, `home_card`, `rent_transaction`, `rent_stat`, `expense_analysis` | `building_ledger → home_card`, `ingest_run → rent_transaction`, `home_card → expense_analysis` 순차 FK 생성 |
| `V3__init_feat2_policy_tables.sql` | `user_profile`, `policy` (FK 없이), `policy_version`, `policy_resource`, `policy_rule` | `policy.active_version_id`는 `NULL` 허용으로 생성하고 FK는 `V6`로 연기 (`ngram` FULLTEXT 포함) |
| `V4__init_feat2_notice_table.sql` | `housing_notice` | 마이홈 공고 32/27개 확장 필드 및 `active_snapshot_json`/`pending_snapshot_json` 격리 컬럼 생성 |
| `V5__init_outbox_rag_ai_tables.sql` | `outbox_event`, `rag_index_job`, `ai_analysis_log` | `PROCESSING` Sweeper 인덱스, `job_type` 포함 `uk_rag_target`, `uk_ai_log_idem` 인덱스 생성 |
| `V6__add_policy_active_version_fk.sql` | `ALTER TABLE policy ADD CONSTRAINT fk_policy_active_version FOREIGN KEY (id, active_version_id) REFERENCES policy_version(policy_id, id)` | `policy`와 `policy_version` 양방향 참조 순환 생성 방지 |

- **롤백 정책**: 애플리케이션 코드 롤백 시 직전 버전 JAR가 `V1~V6` 스키마를 그대로 읽을 수 있도록 하위 호환 컬럼 삭제/변경을 배포와 동시에 수행하지 않는다.

### 2.5 환경 설정 및 비밀키 매트릭스

| 변수 / 설정 | 필수 | 위치 | 용도 |
|---|---|---|---|
| `SPRING_DATASOURCE_URL` / `USERNAME` / `PASSWORD` | 필수 | 서버 Secret / `.env` | MySQL 8.4 연결 |
| `AUTH_JWT_SECRET` (또는 `AUTH_JWT_PUBLIC_KEY`) | 필수(Web) | Web Secret / `.env` | 개발자 B Auth 모듈 Bearer JWT 서명 검증 (`sub`/`userId` 추출) |
| `CORS_ALLOWED_ORIGINS` | 필수(Web) | Web 환경변수 | 허용 프론트엔드 Origin 화이트리스트 (`*` 금지) |
| `FORWARD_HEADERS_STRATEGY=FRAMEWORK` | 필수(Web) | `application-prod.yml` | 신뢰 리버스 프록시(`internal-proxies`) IP만 XFF 인정 |
| `DATA_GO_KR_SERVICE_KEY` | 필수(Batch/Web) | Batch·Web Secret / `.env` | 공공데이터 9종 호출 (URL 디코딩 후 `UriComponentsBuilder` 단일 인코딩) |
| `KAKAO_REST_API_KEY` | 필수(Web) | Web Secret / `.env` | 서버 프록시 `address.json` / `keyword.json` / `coord2regioncode.json` |
| `INTERNAL_AI_BASE_URL` / `INTERNAL_AI_TOKEN` | AI 사용 시 필수 | Web·Batch·Python `.env` | Spring ↔ Python FastAPI 내부 인증 |
| `WEB_INTERNAL_URL` | 필수(Batch) | Batch `.env` | 배치 완료 후 Web `POST /internal/v1/cache/evict` 호출 대상 |
| `CHROMA_PERSIST_DIR` (`/data/chroma`) / `CHROMA_URL` | Python RAG 필수 | Python `.env` / PVC | 단일 영구 볼륨 벡터 인덱스 저장 경로 |
| `LLM_API_KEY` / `EMBEDDING_MODEL` | Python AI 필수 | Python `.env` | 주거비 분석·정책 Q&A·RAG 임베딩 (프론트/Spring 노출 금지) |

---

## 3. 운영 런북 (Operational Runbooks)

1. **방치된 `ingest_run(RUNNING)` 배타 락 정리**: 배치 비정상 종료(`SIGKILL`/OOM)로 30분 이상 `RUNNING`이 남아 `uk_ingest_running_source (active_source)` 락이 풀리지 않을 때, 자동 Sweeper가 `status='FAILED', error_code='STALE_TIMEOUT', finished_at=UTC_TIMESTAMP(6)`로 마감한다(수동 실행도 동일 조건 `WHERE status='RUNNING' AND started_at < UTC_TIMESTAMP(6) - INTERVAL 30 MINUTE`).
2. **Outbox `PROCESSING(>5m)` 회수 및 `DEAD_LETTER` 복구**: 워커 크래시로 5분 초과 `PROCESSING`이 남으면 1분 Sweeper가 `RETRY`로 되돌린다. `DEAD_LETTER`로 격리된 건은 Python RAG 복구 후 `UPDATE outbox_event SET status='RETRY', retry_count=0, next_retry_at=UTC_TIMESTAMP(6) WHERE status='DEAD_LETTER' AND id IN (...)`로 재발행한다(`rag_index_job` 멱등키 보장).
3. **Chroma 영구 볼륨(`/data/chroma`) 백업 및 손실 시 전체 재색인**:
   - **일일 백업**: 매일 `04:30` Chroma 정지 또는 스냅샷 API/PV 스냅샷으로 `/data/chroma` 증분 백업.
   - **손실 복구**: 벡터 DB가 손상·소실되어도 원문 정본은 MySQL 8.4에 전량 보존되어 있으므로, 빈 Chroma 볼륨 마운트 후 관리 스크립트로 `policy_version(status='ACTIVE')` 전량과 `housing_notice(is_active = 1)` 전량에 대해 **`outbox_event(event_type='REBUILD_INDEX', status='NEW')`** 를 일괄 재발행한다(`rag_index_job` `ON DUPLICATE KEY UPDATE` 강제 재색인 · CAS/`RETIRE_INDEX` 스킵으로 100% 무손실 복구).
4. **Flyway 마이그레이션 실패 및 `flyway_schema_history` 복구**:
   - 모든 마이그레이션 전 `mysqldump` 논리 스냅샷을 취득한다.
   - MySQL DDL 실패 시 `flyway.outOfOrder=true`를 임의 활성화하지 않는다. 실패 원인 DDL을 점검하고 부분 적용된 잔여 객체 또는 사전 스냅샷에서 복원한 뒤, 수정된 동일 버전 SQL로 `flyway repair` → 재배포를 수행한다.
5. **정책 잘못된 버전 긴급 롤백**:
   - **표준 경로 (Option 1 · 권장)**: `policy_version`의 비고유 `ix_policy_version_hash`를 전제로 직전 정상 `SUPERSEDED` 버전의 `content_hash`·원문·자료를 복사해 **`version_no = MAX + 1` 복구 버전으로 재발행**한다(Outbox `UPSERT_INDEX` → 자동 CAS 전환 + 기존 불량 버전 `RETIRE_INDEX`).
   - **긴급 수동 SQL 경로 (Option 2)**: 즉시 복원이 필요하면 운영 SQL로 `policy.active_version_id`와 **`policy.active_version_no`**, `policy.row_version = row_version + 1`을 직전 정상 버전 값으로 함께 되돌리고, 직전 버전 **`policy_version.status = 'ACTIVE'`** · 문제 버전 `status = 'FAILED'`로 바꾼 뒤, **직전 정상 버전에 대한 `outbox_event('POLICY_VERSION', 'REBUILD_INDEX')`(이미 `RETIRE_INDEX`로 삭제된 벡터 재적재)** 와 문제 버전에 대한 `outbox_event('POLICY_VERSION', 'RETIRE_INDEX')`를 반드시 함께 발행한다.
6. **행정구역 개편 코드 추가 (`legal_dong`)**:
   - 행안부 `15077871` 동기화 또는 수동 마이그레이션으로 개편 `bjd_code`·`sgg_code`와 `SGIS/VWorld` 중심점(`center_lat/lng`)을 적재한 뒤, 해당 `sgg_code`에 대해서만 실거래 배치를 백필한다(예: 광주 `29xxx → 12210~12330`).
