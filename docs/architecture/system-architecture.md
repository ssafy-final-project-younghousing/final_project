# 시스템 아키텍처 · Feature 1·2 백엔드 및 AI 파이프라인

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `1.3.0` |
| 갱신일 | `2026-12-08` |
| 범위 | Feature 1·2 백엔드 모듈러 모놀리스(Spring Boot 3.x / Java 21 / MyBatis / MySQL 8.4) + Python FastAPI AI/RAG(Chroma) |
| 관련 정본 | [17테이블 ERD 정본](../domains/housing/features/feat1-feat2-integration/contracts/mvp-erd.md), [API 계약 정본](../domains/housing/features/feat1-feat2-integration/contracts/api-and-data-contracts.md) |

---

## 1. 전체 런타임 토폴로지

기획서 스택(`React SPA`, `Spring Boot`, `MyBatis`, `MySQL 8.4`, `Python`)에 맞춰 **Spring Boot 모듈러 모놀리스(Web API + Batch Worker 프로파일 분리 실행)** 와 **Python FastAPI + Chroma(단일 영구 볼륨 벡터 DB)** 의 2-서비스 구조로 구성한다. (`pgvector`는 PostgreSQL 이중 운영 부담을 피하기 위해 채택하지 않고, MySQL 원문 기반 전체 재색인이 가능한 Chroma 영구 볼륨을 정본으로 확정한다.)

```text
[React SPA]
   │  HTTPS JSON (Internal REST /api/*)
   │  (브라우저 지도 렌더링만 Kakao Map Web JS SDK 직접 호출; 좌표 미저장)
   ▼
[Spring Boot 3.x Modular Monolith (Java 21 + MyBatis)]
   ├── Web Profile  : 24개 사용자/공개 REST API · Caffeine 로컬 캐시 · Bucket4j Rate Limit
   ├── Batch Profile: 공공 API 배치 수집 · rent_stat 집계 · Outbox Poller (SKIP LOCKED)
   │    └─► POST /internal/v1/cache/evict (X-Internal-Token) ─► Web Caffeine 즉시 무효화
   │
   ├──► [MySQL 8.4 InnoDB (17 Tables)]
   │       ▲  (Spring Boot 단일 소유; Python은 MySQL 직접 쓰기 금지)
   └──► [Python FastAPI AI/RAG Service + Chroma Persistent Volume (/data/chroma)]
           ├── /internal/v1/rag/index-jobs      (UPSERT / RETIRE 벡터 동기화)
           ├── /internal/v1/ai/housing-analysis (주거비 장단점·확인사항 생성)
           └── /internal/v1/ai/policy-qa        (공고 원문 기반 Q&A + 인용 반환)
```

### 아키텍처 핵심 불변 원칙
1. **외부 API 호출과 DB 트랜잭션 분리**: 국토부·건축HUB·복지로·마이홈·카카오·Python AI 호출은 DB 커넥션을 점유한 트랜잭션 밖에서 실행하고, 정규화된 결과 저장만 짧은 로컬 트랜잭션으로 커밋한다.
2. **단일 DB 소유권**: MySQL 8.4의 17개 테이블은 Spring Boot만 읽고 쓴다. Python AI 서비스는 상태 없는 추론·임베딩 엔진이며, 영속 이력(`rag_index_job`, `ai_analysis_log`)과 벡터 색인 결과 확정은 Spring Boot가 트랜잭션으로 제어한다.
3. **실패 격리 (Bulkhead)**: Feature 1과 Feature 2는 서로의 테이블에 물리 FK를 걸거나 교차 `UPDATE`하지 않으며, Python AI 장애 시에도 거래 비교·건물대장·월 부담 계산·정책/공고 원문 조회는 100% 정상 동작한다.

---

## 2. 백엔드 모듈 경계 및 의존 방향 (개발자 A 소유)

| 모듈 | 책임 | 소유 테이블 (Write) | 타 모듈 읽기 참조 (Interface 경유) |
|---|---|---|---|
| `common` | Envelope, `ErrorCode`, `X-Request-Id` MDC, `BigDecimal` `HALF_UP`, URL allowlist, `Idempotency` | 없음 | - |
| `dong-master` | `legal_dong` SGIS/VWorld 중심점 시드·개편 코드 변환(`29xxx→12xxx`)·`ri`→`umd` 롤업 | `legal_dong` | - |
| `ingest-core` | `ingest_run` 생명주기·InnoDB `active_source` 배타 락·일일 쿼터(`api_call_count`) 추적 | `ingest_run` | - |
| `market` | 국토부 4종 XML 페이지네이션(`numOfRows=1000`) 수집·`dedupe_hash+seq`·`lease_type`·`rent_stat` 재집계 | `rent_transaction`, `rent_stat` | `dong-master`, `ingest-core` |
| `building` | 카카오 주소 프록시, 건축HUB `15134735` 다중 표제부 우선순위(총괄→최대 연면적 주건물)·30일 TTL `ON DUPLICATE KEY UPDATE` | `building_ledger` | `dong-master`, `ingest-core` |
| `home-card` | 관심 주택 등록·목록·수정(`PATCH`)·소프트 삭제, `building_ledger_id` 연결 | `home_card` | `dong-master`, `building` |
| `expense` | 순수 월 부담 계산(월세+관리비+대출금·금리), 분석 스냅샷 저장 | `expense_analysis` | `home-card`, `market` |
| `policy` | 복지로 2종 XML(`15108347` vs `15090532` 이종 태그 파서)·`policy_resource`·`policy_rule`·CAS 전환 | `policy`, `policy_version`, `policy_resource`, `policy_rule`, `median_income_reference` | `ingest-core`, `profile` |
| `notice` | 마이홈 `15108420` 임대·분양 수집·`active_snapshot_json`/`pending_snapshot_json` 격리·조회 | `housing_notice` | `ingest-core`, `dong-master` |
| `profile` | 사용자 선택 프로필(`preferred_regions_json` 다중 지역 지원, 정확 소득 미수집) upsert | `user_profile` | - |
| `outbox-rag` | `outbox_event` `SKIP LOCKED` 폴링 + `PROCESSING` 5분 크래시 회수 + `RETIRE_INDEX` + CAS 게이트 | `outbox_event`, `rag_index_job` | `policy`, `notice`, Python RAG Adapter |
| `ai-gateway` | F1 주거비 AI 분석, F2 정책/공고 Q&A, PII 마스킹, `input_hash` 캐시, `AiNumericGuard` | `ai_analysis_log` | `home-card`, `market`, `building`, `expense`, `policy`, `notice` |

### 개발자 B(기능 3~4 및 인증 모듈)와의 경계
- **인증 주체(Principal)**: 공통 Auth 모듈이 Bearer JWT(또는 게이트웨이 HttpOnly Session)를 검증해 `auth_user_id` (`BIGINT UNSIGNED`)를 Spring Security Context로 주입한다.
- **Feature 3 전달 경계**: React SPA가 `HousingContext v1.1.0`을 F3 엔드포인트로 전달하면, 동일 Spring Boot 모듈러 모놀리스 내 F3 백엔드 모듈은 F1/F2 모듈 공개 Java 인터페이스(`HomeCardQueryPort`, `PolicyVersionQueryPort`, `NoticeQueryPort`)를 통해 `auth_user_id` 소유권과 고정 `policyVersionId`를 재검증한다(네트워크 self-HTTP 왕복 불필요).

---

## 3. 동기화 · 캐시 무효화 · InnoDB 배타 락 전략

### 3.1 `rent_stat` 사전 집계 + 프로세스 분리 환경 Caffeine 무효화
1. **사전 집계**: 거래 적재 배치 종료 시 영향받은 `(sgg_code, umd_name, property_type, lease_type, area_bucket)`에 대해서만 `rent_stat`을 증분 재계산한다.
2. **프로세스 간 캐시 무효화 (Web ↔ Batch 분리 대응)**: `Batch`와 `Web`은 별도 JVM 프로세스이므로 스프링 내부 `ApplicationEvent`에만 의존하지 않는다.
   - **(1차 즉시 무효화)**: `Batch` 완료 시 `POST {WEB_INTERNAL_URL}/internal/v1/cache/evict` (`X-Internal-Token`)를 호출해 Web Caffeine 캐시를 즉시 비운다.
   - **(2차 안전망 워터마크)**: `Web`은 Caffeine 캐시 키 prefix에 30초 TTL로 캐싱하는 `SELECT COALESCE(MAX(id), 0) FROM ingest_run WHERE status IN ('SUCCEEDED','PARTIAL_FAILED')` 워터마크 ID를 포함해, HTTP 알림이 유실되어도 최대 30초 내 자동 무효화된다.
- **Redis 승격 조건 (ADR-0004 유지)**: (1) Web 다중 인스턴스(2대 이상) 스케일아웃 시 분산 캐시·Rate Limit 공유가 필요하거나, (2) 실측 비교 p95 > 300ms 병목 발생 시 Redis로 승격한다.

### 3.2 배치 중복 실행 방지 (HikariCP 안전한 InnoDB 생성 컬럼 배타 락)
- 커넥션 풀(HikariCP)에서 세션 단위 `GET_LOCK`이 커넥션 반환·재연결로 풀리는 위험을 없애기 위해, `ingest_run` 테이블의 생성 컬럼 `active_source VARCHAR(40) AS (IF(status='RUNNING', source, NULL)) STORED` + `UNIQUE KEY uk_ingest_running_source (active_source)`로 스토리지 레벨에서 소스당 동시 실행을 1개로 강제한다.
- 비정상 종료(`SIGKILL`/OOM)로 30분 이상 방치된 `RUNNING` row는 다음 실행 시 Sweep 잡이 `FAILED (error_code='STALE_TIMEOUT')`로 마감해 락을 회수한다.

---

## 4. Transactional Outbox · RAG 동기화 (`UPSERT` / `RETIRE`) · 단조 CAS 원자 전환

```text
1. [배치 TX1 - 짧은 로컬 트랜잭션]
   - 복지로/마이홈 API 호출 (TX 밖).
   - 자동 규칙 파서(META_TAG + UNSTRUCTURED 폴백) 실행 후 rule_status='DONE' 확정.
     (선택적 CURATED_RULE 정교화 시에도 반드시 신규 policy_version을 추가해 아래 파이프라인 통과)
   - **(중복 버전 억제 규칙)**: `policy_version`의 `ix_policy_version_hash (policy_id, content_hash)`는 비고유 인덱스이므로, 배치는 **현재 `ACTIVE` 또는 직전 최신 `version_no`의 `content_hash`** 와 동일할 때만 스킵한다. 따라서 Runbook #5 긴급 롤백(직전 `SUPERSEDED` 원문 복사 후 `version_no = MAX+1` 재발행)이나 `CURATED_RULE` 단독 개정 시에도 `policy_version` 재발행이 중복 키 오류 없이 동작한다.
   - content_hash 변경 시:
     (a) policy_version INSERT (status='INDEXING', rule_status='DONE', index_status='PENDING')
     (b) policy_resource / policy_rule INSERT
     (c) outbox_event INSERT (aggregate_type='POLICY_VERSION', event_type='UPSERT_INDEX', status='NEW')
     (마이홈 공고 변경 시: TX1은 `pending_snapshot_json`에 전체 스칼라·메타 스냅샷을 저장하고 `version_no = version_no + 1`, `row_version = row_version + 1`, `index_status='PENDING'`을 커밋한다. 기존 활성 행의 검색·필터 스칼라 컬럼(`title`, `complex_name`, `full_address`, `brtc_code`, `signgu_code` 등)은 TX1에서 덮어쓰지 않고 신규 행 최초 `INSERT` 시에만 초기 적재한다. `outbox_event.payload_json`에는 `{ "contentHash", "versionNo", "rowVersion" }`을 기록한다.)

2. [Outbox Poller (5초 주기) + PROCESSING 5분 타임아웃 회수(1분 주기)]
   - SELECT * FROM outbox_event WHERE status IN ('NEW','RETRY') AND next_retry_at <= UTC_TIMESTAMP(6)
     ORDER BY id LIMIT 20 FOR UPDATE SKIP LOCKED
   - UPDATE outbox_event SET status='PROCESSING', processing_started_at=UTC_TIMESTAMP(6)
   - 별도 1분 Sweeper (**MySQL `SET` 좌→우 평가 순서로 인한 조기 `DEAD_LETTER` 버그를 막기 위해 `status`/`next_retry_at`를 `retry_count = retry_count + 1`보다 앞에 배치**):
     UPDATE outbox_event
       SET status = IF(retry_count + 1 >= 5, 'DEAD_LETTER', 'RETRY'),
           next_retry_at = DATE_ADD(UTC_TIMESTAMP(6), INTERVAL POW(2, LEAST(retry_count + 1, 5)) * 10 SECOND),
           retry_count = retry_count + 1,
           processing_started_at = NULL
     WHERE status = 'PROCESSING' AND processing_started_at < UTC_TIMESTAMP(6) - INTERVAL 5 MINUTE.

3. [Python RAG Index Worker (TX 밖 HTTP 호출)]
   - 일반 `UPSERT_INDEX`/`RETIRE_INDEX`: `INSERT ... ON DUPLICATE KEY UPDATE` (`source_event_id` 멱등키, `job_type='UPSERT'|'RETIRE'`) 후 Python `/internal/v1/rag/index-jobs` 호출.
   - Runbook #3/#5 전용 `REBUILD_INDEX`: `uk_rag_target` 기완료(`SUCCEEDED`) 이력이 존재해도 `INSERT INTO rag_index_job (...) VALUES (...) ON DUPLICATE KEY UPDATE source_event_id = VALUES(source_event_id), status = 'RUNNING', started_at = UTC_TIMESTAMP(6), finished_at = NULL, error_message = NULL`로 갱신한 뒤 Python `action='UPSERT'`를 강제 실행한다.
   - 성공 시 `rag_index_job.status='SUCCEEDED'`만 기록한다. (대상 테이블의 `index_status='DONE'` 갱신은 아래 Step 4 TX2에서만 수행해 동시 TX1의 `'PENDING'` 상태를 덮어쓰지 않는다.)

4. [단조 증가 CAS 원자 전환 · REBUILD_INDEX 무해 종료 · 구버전 벡터 회수(RETIRE_INDEX)]
   - **`REBUILD_INDEX` 분기 (장애 복구/Chroma 재색인 자가삭제 방지)**: 대상이 여전히 현재 활성 상태(`policy.active_version_id == :targetId` 또는 `housing_notice.active_content_hash == :eventContentHash AND active_version_no == :eventVersionNo`)인지 확인한 뒤 `outbox_event.status='SENT'`로만 마감한다. **CAS 교체나 `RETIRE_INDEX`는 절대 발행하지 않는다.** (이미 구버전으로 밀려났다면 `'SENT'` 처리 또는 구 해시만 정리.)
   - **정책 (`UPSERT_INDEX`)**: `rule_status='DONE'` 검증 후
     UPDATE policy
       SET active_version_id = :newVersionId,
           active_version_no = :newVersionNo,
           row_version = row_version + 1,
           updated_at = UTC_TIMESTAMP(6)
     WHERE id = :policyId
       AND row_version = :expectedRowVersion
       AND active_version_no < :newVersionNo
     영향 행=1이면: 직전 ACTIVE 버전 `'SUPERSEDED'`, 새 버전 `status='ACTIVE', index_status='DONE'`, `outbox_event='SENT'`, 직전 버전 벡터 삭제용 `outbox_event(event_type='RETIRE_INDEX')`를 같은 TX에 INSERT.
   - **공고 (`UPSERT_INDEX`)**: `UPDATE housing_notice SET active_snapshot_json = pending_snapshot_json, title = :pTitle, complex_name = :pComplex, full_address = :pAddr, brtc_code = :pBrtcCode, brtc_name = :pBrtcNm, signgu_code = :pSignguCode, signgu_name = :pSignguNm, status_name = :pStatus, begin_ymd = :pBeginYmd, end_ymd = :pEndYmd, min_deposit_won = :pMinDepWon, min_monthly_rent_won = :pMinRentWon, notice_url = :pUrl, active_content_hash = :eventContentHash, active_version_no = :eventVersionNo, row_version = row_version + 1, index_status = 'DONE' WHERE id = :noticeId AND row_version = :expectedRowVersion AND content_hash = :eventContentHash AND active_version_no < :eventVersionNo`.
     영향 행=1이면 직전 `active_content_hash` (달랐을 때만) 에 대해 `RETIRE_INDEX` 발행. 영향 행=0이면 **최신 `active_content_hash <> :eventContentHash`인 경우에만** 뒤처진 `:eventContentHash`를 `RETIRE_INDEX`로 정리한다(동일 해시면 삭제 금지).
   - 실패 시 지수 백오프(최대 5회) 후 'DEAD_LETTER' 격리, 기존 ACTIVE 버전/스냅샷 유지.
```

---

## 5. 비용 및 복잡성 적정성 (Cost & Complexity)

- **왜 Kafka/Redis/MSA/PostgreSQL을 쓰지 않는가**: 일간 변경 건수 수백 건과 현재 팀 규모(개발자 A·B)에서는 MySQL `outbox_event` + InnoDB 생성 컬럼 배타 락 + Caffeine 워터마크 무효화 + Chroma 영구 볼륨만으로 운영 복잡도 없이 데이터 정합성을 달성한다.
