# Technical Contracts · Feature 2 (`feat2-housing-support`, 10 REST Endpoints)

> **2026-12-14 추가 계약:** [임시 조건 변경·정책 전후 비교](../../feat1-feat2-integration/specs/2026-12-14_v1.0_simulation-comparison.md). 기존 본문의 API 수는 기본 계약이며, 확장 3개를 포함한 전체 REST는 27개입니다. 신규 계약은 설계이며 구현 완료를 뜻하지 않습니다.

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `1.2.0` |
| 갱신일 | `2026-12-08` |
| 통합 정본 | [`api-and-data-contracts.md`](../../feat1-feat2-integration/contracts/api-and-data-contracts.md), [`mvp-erd.md`](../../feat1-feat2-integration/contracts/mvp-erd.md) |

## 1. 내부 API 계약 (10개 엔드포인트)

| Method & Path | 인증/멱등 | 요청/응답 핵심 | 주요 오류 코드 |
|---|---|---|---|
| `GET / PUT /api/housing-profile` | 필수 · `user_id` PK upsert | 저장 프로필 조회 및 나이대·생년·기본지역·다중 관심지역(`preferredRegions`, 최대 5)·가구·소득구간·무주택 선택 저장 | `400 PROFILE_VALUE_INVALID`, `401 AUTH_REQUIRED` |
| `GET /api/reference/median-income` | 공개 · Caffeine 24h | 연도·가구원수별 기준중위소득(50/100/150%) 고시표 | `400 INVALID_YEAR` |
| `GET /api/policies/recommendations` | 선택 인증 | `policy_rule` + `preferredRegions` + 전국 정책(`region_sido IS NULL`) 3상태(`LIKELY`/`REVIEW_REQUIRED`/`NOT_ELIGIBLE`) | `400 PROFILE_VALUE_INVALID`, `400 INVALID_PAGING`, `503 POLICY_DATA_UNAVAILABLE` |
| `GET /api/policies/search` | 공개 · 표준 페이징 | `policy_version.fx_pv_search` 단일 테이블 `ngram`(Boolean 연산자 새니타이징 · 2자 이상) · `relevance DESC` | `400 INVALID_QUERY_PARAM`, `400 INVALID_PAGING` |
| `GET /api/policies/{id}` | 공개 | 원문 4블록 + `policy_resource` + `effectiveStart/EndYmd` + 고정버전(`policyVersionId?`) | `400 POLICY_ID_INVALID`, `404 POLICY_NOT_FOUND`, `410 POLICY_VERSION_UNAVAILABLE` |
| `POST /api/policies/{id}/ai-qa` | 필수 · 분당 10회 · `Idempotency-Key` | PII 마스킹 + Chroma 하드 필터 + **F2 `AiNumericGuard`(청크/전 텍스트 대조·인용 필수)**, `503 AI_UNAVAILABLE` 시 재시도 허용 | `400 AI_QUESTION_INVALID`, `401`, `409`, `429 AI_RATE_LIMITED`, `503 AI_UNAVAILABLE` |
| `GET /api/notices` · `GET /api/notices/{id}` | 공개 | `WHERE is_active=1` 선두 인덱스 `ix_housing_notice_active_end`, `fx_notice_search` `ngram`, `groupByPblanc=true`, 임대 32/분양 27 필드 | `400 INVALID_QUERY_PARAM`, `400 NOTICE_ID_INVALID`, `404 NOTICE_NOT_FOUND` |
| `POST /api/notices/{id}/ai-qa` | 필수 · 분당 10회 · `Idempotency-Key` | 마이홈 공고 메타데이터·Chroma 청크 F2 가드 AI Q&A (`503 AI_UNAVAILABLE` 재시도 허용 · 첨부 PDF 미포함 고지) | `400 NOTICE_ID_INVALID`, `400 AI_QUESTION_INVALID`, `401`, `404 NOTICE_NOT_FOUND`, `409`, `429`, `503 AI_UNAVAILABLE` |

## 2. 이종 XML · Outbox · Chroma · 단조 CAS 원자 전환 계약

- **복지로 이종 XML & 쿼터**: 지자체(`15108347`, `<wlfareInfoDtlCd>/<wlfareInfoReld*>`, `<applmetList>` 미제공)와 중앙부처(`15090532`, `<servSe*>` + `<applmetList>` + `<basfrmList>`) 파서를 분리하고, `15090532` 36건 일일 전수 점검(`<= 37 calls/일`) 및 **KST 자정 기준 청크별 `ingest_run.api_call_count` 증분**을 추적한다.
- **정책·공고 변경 시**: `policy_version`의 비고유 `ix_policy_version_hash`를 전제로 직전 ACTIVE/최신 `version_no` 해시와 다를 때(또는 Runbook #5/`CURATED_RULE` 재발행 시) `policy_version(title, INDEXING, DONE)` + `outbox_event(UPSERT_INDEX)`를 커밋한다. 마이홈 공고 TX1은 `legal_dong` 기반 지역코드 파생과 `pending_snapshot_json` + `version_no+1` + `row_version+1`을 커밋한다.
- **Chroma 색인 & 단조 CAS & `REBUILD_INDEX`**: Outbox Worker가 `SKIP LOCKED` (`+5m` Sweeper · `status` 선평가 후 `retry_count+1`)로 폴링해 Chroma(`/data/chroma`)에 색인한 뒤, 정책은 단조 `active_version_no`, 공고는 `row_version`·`content_hash`·`active_version_no` CAS로 모든 검색/필터 스칼라 컬럼(`title`, `complex_name`, `full_address`, `brtc_code`, `signgu_code`, `status_name`, `end_ymd` 등)을 원자 교체한다. Runbook #3/#5 `REBUILD_INDEX`는 `uk_rag_target` 강제 재색인 후 CAS/`RETIRE_INDEX` 없이 `'SENT'` 마감한다.
- **전체 MySQL 8.4 DDL**: [`../../feat1-feat2-integration/contracts/mvp-erd.md`](../../feat1-feat2-integration/contracts/mvp-erd.md).

### 2026-12-23 개인 조건별 추천 순서
GET /api/policies/recommendations의 items[].matchedTopics는 입력 조건과 정책명·요약·지원 대상에서 공통으로 찾은 주제 문자열 배열이다. 개인 조건이 없으면 빈 배열이며 기존 순서를 유지한다. 개인 조건이 있으면 자격 판정 그룹, 주제 관련도 순으로 정렬한 후 페이지를 나눈다. 주제 일치는 ruleChecks나 matchState를 변경하지 않는다.
