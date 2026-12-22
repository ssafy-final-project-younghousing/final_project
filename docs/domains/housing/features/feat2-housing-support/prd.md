# PRD: Feature 2 · 내 조건에 맞는 주거 지원 찾기 및 AI 안내

> **2026-12-14 추가 계약:** [임시 조건 변경·정책 전후 비교](../feat1-feat2-integration/specs/2026-12-14_v1.0_simulation-comparison.md). 기존 본문의 API 수는 기본 계약이며, 확장 3개를 포함한 전체 REST는 27개입니다. 신규 계약은 설계이며 구현 완료를 뜻하지 않습니다.

> 상태: `In Review` · 2026-12-08 복지로 지자체(`15108347`)·중앙부처(`15090532`) HTTP 200 실응답 검증 및 마이홈(`15108420`)·Outbox·RAG·CAS 설계 반영 · 통합 정본은 [`feat1-feat2-integration`](../feat1-feat2-integration/prd.md), 시각화는 [`prd.html`](./prd.html)이다.

## 1. Executive Summary

청년이 나이대·다중 관심지역·가구형태·소득구간을 선택 입력(또는 건너뛰기)하면 **복지로 지자체·중앙부처 주거지원 정책(`region_sido IS NULL` 전국 공통 포함)**과 **마이홈 공공주택(임대·분양) 모집공고** 중 후보를 추천한다. 정책 조건은 `policy_rule` 기반 **3상태(`LIKELY`/`REVIEW_REQUIRED`/`NOT_ELIGIBLE`)**로 보수적으로 판정하고, **Transactional Outbox(`SKIP LOCKED` + `PROCESSING > 5m` 회수) → Chroma 영구 볼륨 색인 → 단조 `active_version_no` CAS 원자 전환 및 `RETIRE_INDEX`**, 그리고 **`housing_notice.active_snapshot_json` 스냅샷 격리**로 신·구 기준 안내 혼재를 차단한다. 또한 **공고 원문·신청 단계(`applmetList`)·필요 서식(`basfrmList` PDF/HWP) 기반 AI 원문 인용 Q&A**를 제공한다.

## 2. 고객과 User Relief

대학생·사회초년생은 복지로(중앙·지자체)와 마이홈(공공임대·분양)이 나뉘어 있어 내 조건에 맞는 정책과 신청 서류를 찾느라 시간을 허비한다. 또한 자유 텍스트(`sprtTrgtCn`/`slctCritCn`)가 많아 섣불리 탈락시키면 진짜 수급 기회를 잃고, 정책 변경 중 색인이 안 된 상태로 노출되면 구·신 기준이 섞여 혼란이 생긴다.

## 3. User Flow (`S-05` → `S-06` → `S-07` / `S-08`)

| 단계 | 화면 | 기능 ID | 시스템 동작 | 예외 방어 |
|---|---|---|---|---|
| 1 | `S-05` 지원 프로필 | `F2-FEAT-01` | 기준중위소득(`median_income_reference`) 안내 + `user_profile` (다중 관심지역 포함) 선택 저장 | 건너뛰기 허용 · 정확 소득 미수집 |
| 2 | `S-06` 통합 추천·검색 | `F2-FEAT-03`, `F2-FEAT-05` | 복지로 3상태(`region_sido IS NULL` 포함) + 마이홈 `groupByPblanc`·`active_snapshot_json` 필터 | 비정형/공고 자격 `REVIEW_REQUIRED` |
| 3 | `S-07` 정책 상세·Q&A | `F2-FEAT-04`, `F2-FEAT-06` | 원문 4블록·`applmetList`·`basfrmList` PDF/HWP + Chroma(`target_id==targetVersionId`) Q&A | `SOURCE_MISSING` 시 링크만 · 고정 버전 유지 |
| 4 | `S-08` 공고 상세·Q&A | `F2-FEAT-05`, `F2-FEAT-06` | 마이홈 공고 32/27필드·URL + API 메타범위 고지 기반 AI 공고 Q&A | `amount_unit_verified=0` 단위 고지 |

## 4. Scope & Features

| ID | 기능 | 핵심 동작 | 검증 상태 |
|---|---|---|---|
| `F2-FEAT-01` | 선택 프로필 & 기준중위소득 | `user_profile` 부분 저장(정확 소득 미수집) + 고시표 제공 | 설계 채택 · 미구현 |
| `F2-FEAT-02` | 정책 수집·Outbox·RAG·CAS | 복지로 이종 XML 파서(`15108347` vs `15090532` 36건 전수), 자동규칙 `DONE` + Outbox → Chroma → 단조 CAS + `RETIRE_INDEX` | HTTP 200 실응답 검증 완료 |
| `F2-FEAT-03` | 3상태 매칭 규칙 엔진 | `policy_rule` 기반 `LIKELY`/`REVIEW_REQUIRED`/`NOT_ELIGIBLE` (`region_sido IS NULL` 전국·다중지역 포함) | HTTP 200 실응답 반영 |
| `F2-FEAT-04` | 정책 원문·신청단계·필요서식 | 원문 4블록 + `policy_resource`(`15090532` `applmetList`/`basfrmList`, `15108347` `wlfareInfoReld*`) | HTTP 200 실응답 반영 |
| `F2-FEAT-05` | 마이홈 모집공고 수집·조회 | `15108420` 32/27필드 `active_snapshot_json`/`pending_snapshot_json` 격리 적재 + `groupByPblanc` 목록 | Swagger A 확인 · 게이트 `G-2` |
| `F2-FEAT-06` | AI 공고·정책 원문 인용 Q&A | Chroma `target_id == targetVersionId` 하드 필터 기반 원문 인용(공고는 메타데이터 범위 고지 포함) | 설계 채택 · 미구현 |

**Out-of-Scope / Non-Goals**: 지원금 월세 자동 차감(구조화된 월 지원액 필드 부재), 법적·수급 확정 판정, 온통청년/LH 중복 API(미확정/중복), Kafka(MySQL Outbox로 충분).

## 5. API, ERD & Data Contract

- **사용 테이블 (Domain A/C/D)**: `ingest_run`, `median_income_reference`, `user_profile`, `policy`, `policy_version`, `policy_resource`, `policy_rule`, `housing_notice`, `outbox_event`, `rag_index_job`, `ai_analysis_log`.
- **내부 REST API (10개 엔드포인트)**: `GET/PUT /api/housing-profile`, `GET /api/reference/median-income`, `GET /api/policies/recommendations`, `GET /api/policies/search`, `GET /api/policies/{id}`, `POST /api/policies/{id}/ai-qa`, `GET /api/notices`, `GET /api/notices/{id}`, `POST /api/notices/{id}/ai-qa`.
- 상세 DDL 및 계약: [`contracts/api-and-data-contracts.md`](./contracts/api-and-data-contracts.md), [`../feat1-feat2-integration/contracts/mvp-erd.md`](../feat1-feat2-integration/contracts/mvp-erd.md).

## 6. Requirements, Failure Defense & Waves

- **요구사항 (`REQ-08`~`REQ-14`) 및 실패 방어 (`FAIL-05`~`FAIL-08`, `FAIL-11`~`FAIL-12`)**: [`quality/task-success-and-test-plan.md`](./quality/task-success-and-test-plan.md).
- **구현 Wave (`WAVE-1`, `WAVE-4`~`WAVE-7`)**: [`delivery/implementation-waves.md`](./delivery/implementation-waves.md).
