# PRD: Feature 1·2 통합 · 청년 주거 안심 AI 비서

> **2026-12-14 추가 계약:** [월 부담 시뮬레이터·조건 변경 비교](./specs/2026-12-14_v1.0_simulation-comparison.md). 기존 본문의 API 수는 기본 계약이며, 확장 3개를 포함한 전체 REST는 27개입니다. 신규 계약은 설계이며 구현 완료를 뜻하지 않습니다.

> 상태: `In Review` · 2026-12-08 재검증 기준 10개 외부 API 21개 호출 표본 모두 HTTP 200·업무 정상. 4대 도메인 17테이블 MySQL 8.4 DDL, 24개 사용자/공개 REST API + 4개 내부 서비스 API, 사전 진입 2화면 + 핵심 8화면·14기능·42장면 정본 · 시각화 보고서는 [`prd.html`](./prd.html)이다. 실제 DB 적재 완료를 뜻하지는 않는다.

---

## 1. Executive Summary

첫 독립을 준비하는 대학생·사회초년생이 관심 주택의 **주변 실거래 시세(4종 주택유형)와 건축물대장 정보**를 확인하고, **월세·관리비·대출금·금리를 반영한 월 지출**을 계산한 뒤, **복지로·마이홈의 주거지원 정책·공공임대/분양 공고를 원문과 함께 탐색**하는 웹 서비스다. 지역·월 부담·정책 후보를 함께 설명하는 AI 주거 상담은 선택 기능으로 설계한다.

설계는 [기획서 초안](../../../../../청년주거안심AI비서_기획서_초안.pdf)의 모든 요구사항을 빠짐없이 수용하되, **외부 호출과 DB 트랜잭션의 분리**, **Transactional Outbox(`SKIP LOCKED` + 5분 회수) + Chroma 벡터 색인/회수(`UPSERT`/`RETIRE`) + 단조 `active_version_no` CAS 원자 전환**, **F1/F2/Python AI 간 완전한 실패 격리**를 아키텍처 핵심 불변식으로 고정한다. AI 해설은 P2 선택 기능이며 기본 조회·계산·원문 확인은 AI 없이 완료된다.

### 수치 근거 모드

현재 `prd-deck.json`의 `benchmarkMode`는 `planned`다. API 실응답 표본과 설계 범위는 기능 동작 확인 근거이지 전·후 성능 개선의 대조군이 아니다. 따라서 현재 보고서에는 `-142.9%` 같은 변화율을 표시하지 않고 측정 예정 항목만 보여준다. 운영에서 동일 조건·기간·표본과 기준선을 확보하면 `measured`로 바꾸고, 아직 측정 질문만 있는 초안은 `draft`로 둔다. `benchmarkMode` 규칙은 Agent Toolkit의 PRD 빌더 시각 엔진 계약과 동일하게 적용한다.

---

## 2. 기획서 대비 핵심 보강 사항 (2026-12-08 감사 반영)

1. **누락되었던 기획서 핵심 엔티티·기능 전면 복원**:
   - **Feature 1**: 건축HUB 건축물대장(`15134735` → `building_ledger` 30일 캐시), 단독/다가구·아파트 전월세(`15126472`, `15126474`) 포함 4종 비교, 사전 집계 테이블 `rent_stat`, 대출원금·연금리·상환방식을 계산하는 `expense_analysis`, AI 주거비 분석 및 숫자 후검증 `ai_analysis_log`를 정식으로 포함한다.
   - **Feature 2**: 복지로 1:N 신청 단계(`applmetList`)·필요 서식(`basfrmList` PDF/HWP)·문의/법령(`policy_resource`), 3상태 규칙 엔진(`policy_rule`), 기준중위소득 고시표(`median_income_reference`), 마이홈 공공주택 모집공고(`15108420` → `housing_notice`), `outbox_event` + `rag_index_job` + `policy.row_version` CAS 원자 전환 및 AI 공고 원문 Q&A를 정식으로 포함한다.
2. **외부 API 실측 기반 오진 정정 및 갭 해소**:
   - **Kakao Local REST 3종(`address.json`, `keyword.json`, `coord2regioncode.json`) 모두 HTTP 200 검증 완료**: 이전 401 대기 및 `region_3depth_name` 누락 오진을 폐기했다. 전체 주소 검색 시 건축HUB 5개 조회키(`sggCode`, `bjdongCode`, `platGbCd`, `bun`, `ji`)가 모두 추출됨을 확인했다.
   - **전남광주 개편 코드(`12210`~`12330`) 실증 완료**: 과거 `29xxx` 0건 문제는 2026 광주 행정개편(`전남광주통합특별시`) 코드 전환이었음을 국토부 실거래(`16/13/30`건)와 카카오 응답으로 확정했다.
   - **위반건축물·단독/다가구·마이홈 단위 가드레일**: 건축HUB 명세에 위반건축물 필드가 없어 임의 배지를 금지한다. 단독/다가구는 `totalFloorAr`를 별도 저장한다. 21개 호출 표본은 모두 정상이며 `G-1`~`G-3`은 단위·커버리지 추가 확인 게이트다.

---

## 3. 전체 사용자 흐름 및 8개 웹 화면 (`S-01` ~ `S-08`)

**코드 읽는 법:** `S`는 Screen(화면)이며 `S-02A`는 `S-02`에서 여는 등록 드로어다. `F1`은 지도·거래·지출, `F2`는 정책·공고, `INT`는 통합 기능이다. `FEAT`는 기능(Feature), 마지막 숫자는 영역 안의 순번이다. `F2-FEAT-02`는 정책 수집·버전 전환 기능을 가리키며 사용자 화면 번호가 아니다.

사전 진입 `S-00A`는 선택형 조사, `S-00B`는 지도/시군구 검색 방식 선택이다. 두 경로는 `S-02`의 동 거래 탐색에서 합류한다. 사용자가 직접 제공하는 값·저장 위치·React→Spring→외부 API/내부 Python AI 경계는 [사용자 입력·서비스 경계 계약](./contracts/user-input-and-boundaries.md)을 따른다.

10종 API의 설계용 표본은 모두 호출 가능하다. 다만 **API만으로 기능 입력이 모두 충족되는 것은 아니다**. 관심 주택의 실제 계약 조건·관리비·대출 조건과 정책 매칭에 필요한 선택 프로필은 사용자에게 받고, 기준중위소득 고시표·법정동 지도 중심좌표는 별도 공공 근거로 관리한다. 마이홈 보증금·월세의 화폐 단위는 실응답과 공식 설명의 교차 확인 전 정규화 환산을 확정하지 않는다.

홈 `S-01`에서 집 탐색과 정책·공고 추천으로 분기한다. 집 탐색은 `S-02 지도·시세` → `S-02A 관심 주택 등록 드로어` → `S-03 주변 거래 비교` → `S-04 월 지출·AI 분석`으로 진행한다. 정책·공고 추천은 홈에서 `S-06`으로 바로 들어갈 수 있고, 조건을 더 입력할 때 `S-05 지원 프로필`을 거친다. `S-06`의 정책과 공고는 각각 `S-07`, `S-08` 상세로 이어진다. [사용자 흐름](./experience/user-workflow.md)에 분기와 예외를 정리했다.

| 화면 | 소속 | 목적 | 주요 API |
|---|---|---|---|
| `S-01` 안심 홈 | 통합 | F1/F2 독립 요약 및 `asOf`·장애 격리 표시 | `GET /api/home-cards`, `GET /api/policies/recommendations`, `GET /api/notices` |
| `S-02` 지도·시세 탐색 | F1 | 육각형 동 클러스터·주소 검색·건물 조회; 등록은 `S-02A` 드로어 | `GET /api/map/dong-clusters`, `GET /api/map/dongs/{bjdCode}/transactions`, `GET /api/addresses/search`, `GET /api/buildings/lookup` |
| `S-02A` 관심 주택 등록 드로어 | F1 | 선택 동 위에서 계약 입력 후 저장; 저장 뒤 비교로 이동 | `POST/PATCH /api/home-cards` |
| `S-03` 주변 거래 비교 & 건물 정보 | F1 | 4종 실거래 분위·계약표 + 건축HUB 표제부 요약 | `GET /api/home-cards/{id}`, `GET /api/home-cards/{id}/comparison`, `GET /api/buildings/lookup` |
| `S-04` 월 지출 계산 | F1 | 월세·관리비·대출금·금리 계산과 항목별 근거 표시 | `POST /api/expenses/preview`, `GET/POST /api/home-cards/{id}/expenses` |
| `S-05` 지원 프로필 | F2 | 기준중위소득 표 참고 + 선택 프로필 저장(건너뛰기) | `GET /api/reference/median-income`, `GET/PUT /api/housing-profile` |
| `S-06` 정책·모집공고 통합 추천 | F2 | 복지로 3상태 + 마이홈 임대·분양 공고 필터·검색 | `GET /api/policies/recommendations`, `GET /api/policies/search`, `GET /api/notices` |
| `S-07` 정책 상세 | F2 | 원문 4블록·신청단계·필요 서식 PDF/HWP와 공식 링크 | `GET /api/policies/{id}` |
| `S-08` 모집공고 상세 | F2 | 마이홈 공고 일정·공급호수·임대조건·공식 URL | `GET /api/notices/{id}` |

### 선택 기능: 전역 주거 상담 (`S-09` 표본)

핵심 8화면의 계산·원문 확인은 AI 없이 완결된다. 우측 아래 **‘주거 상담 열기’** 버튼은 어느 화면에서든 선택적으로 `S-09` 상담 패널을 열고 닫으면 이전 화면으로 돌아간다. 상담은 사용자가 고른 지도 클러스터 안의 후보 지역, `S-04`에서 계산한 월 부담, `S-06`의 정책 후보를 함께 살펴본다. 사용자가 월 부담·정책 후보·거래 근거의 중요도를 정하면 서버가 같은 기준으로 후보를 정렬하고, AI는 **정렬 근거와 출처를 설명**한다. 통근·치안처럼 현재 데이터가 없는 항목은 점수에 넣지 않는다. 표본 5건 미만, 금액 단위 미검증, 정책 원문 누락, 자격 미확정 시 확정 순위·수급 보장을 표현하지 않는다.

`S-09`는 **P2 선택 설계·미구현**이며 핵심 8화면과 확정된 24+4 API 계약의 수에 포함하지 않는다. 기존 `F1-FEAT-06` AI 주거비 해설, `F2-FEAT-06` 원문 Q&A도 P2 선택 기능으로 낮춘다. `S-07`·`S-08`에 AI 입력창을 강제하지 않고 상담 패널에서 필요할 때 질문한다. 전역 상담의 `POST /api/advisor/ask`는 아래 계약 문서의 **제안 초안**으로 별도 표기하며 구현 확정 전에는 현재 API 수에 합산하지 않는다.

상세 설계: [`experience/screen-definition.md`](./experience/screen-definition.md), [`experience/screen-api-traceability.md`](./experience/screen-api-traceability.md), [`experience/feature-journeys.md`](./experience/feature-journeys.md).

---

## 4. 채택 기능 카탈로그 (`14개 기능 · 42장면`)

**모든 14개 기능(`F1-FEAT-01`~`06`, `F2-FEAT-01`~`06`, `INT-FEAT-01`~`02`)은 채택된 설계이며, 애플리케이션 코드는 미구현이다.**

| 영역 | 기능 ID | 기능명 | 핵심 동작 및 DB/API 연결 |
|---|---|---|---|
| F1 | `F1-FEAT-01` | 지도 탐색·주소 선택 | 공공 `legal_dong` + Kakao Map JS SDK + REST 프록시(`b_code`/`bun`/`ji` 추출, 좌표 미저장) |
| F1 | `F1-FEAT-02` | 건축물대장 건물 조회·캐싱 | 건축HUB `15134735` 다중 표제부 우선순위(총괄→최대연면적) `ON DUPLICATE KEY UPDATE` 30일 캐싱(위반 배지 금지) |
| F1 | `F1-FEAT-03` | 내 집 카드 저장·관리 | `home_card` 생성·조회·수정(`PATCH`)·소프트 삭제(`Idempotency-Key` + `request_hash` + 소유권 404 격리) |
| F1 | `F1-FEAT-04` | 주변 실거래 비교 | 국토부 4종 `lease_type` 분리 적재 + `rent_stat` 재집계 (전용 3종 ±10% / 단독·다가구 동 전체 분포) |
| F1 | `F1-FEAT-05` | 월 지출 계산 | 월세+관리비+대출원금·연금리·상환방식(`BigDecimal`) 순수 계산 및 `expense_analysis` 스냅샷 |
| F1 | `F1-FEAT-06` | AI 주거비 해설 · P2 선택 | 기본 월 지출 계산과 분리한다. 선택 호출 시 `comparison.sampleCount < 5` 미호출(`DEFERRED`) 및 본문 파싱 `AiNumericGuard` 검증 |
| F2 | `F2-FEAT-01` | 선택 프로필 & 기준중위소득 | `user_profile` 다중 관심지역 포함 선택 저장(정확 소득 미수집) + `median_income_reference` 고시표 안내 |
| F2 | `F2-FEAT-02` | 정책 수집·Outbox·RAG·CAS | 복지로 2종 이종 XML(`15108347` vs `15090532`) + 자동규칙 + `outbox_event` → Chroma → 단조 CAS + `RETIRE_INDEX` |
| F2 | `F2-FEAT-03` | 3상태 매칭 규칙 엔진 | `region_sido IS NULL` 전국 공통 포함 `LIKELY` / `REVIEW_REQUIRED` / `NOT_ELIGIBLE` 평가 |
| F2 | `F2-FEAT-04` | 정책 원문·서식 상세 | 원문 4블록·`applmetList`·`basfrmList` PDF/HWP 서식·URL allowlist·고정 `policyVersionId` 조회 |
| F2 | `F2-FEAT-05` | 마이홈 모집공고 수집·조회 | `15108420` `active_snapshot_json`/`pending_snapshot_json` 격리 수집 · `groupByPblanc` 목록 및 32/27필드 상세 |
| F2 | `F2-FEAT-06` | AI 공고·정책 원문 Q&A · P2 선택 | 기본 상세 화면과 분리한다. 선택 질문 시 Chroma `target_id == targetVersionId` 하드 필터 기반 원문 인용·서식 링크 제공(`ai_analysis_log`) |
| 통합 | `INT-FEAT-01` | 최소 참조 통합 | 홈 병렬 조회 + F3 `HousingContext v1.1.0` (15분 TTL, 모듈러 모놀리스 In-Process Port 재검증) |
| 통합 | `INT-FEAT-02` | 장애 격리·쿼터·가드레일 | `active_source` 배치 락, `/internal/v1/cache/evict` + 30s 워터마크, `15090532` 36건 일일 점검, `DEAD_LETTER` 복구 |

### Out-of-Scope / Non-Goals
- 지원금 자동 차감(복지로·마이홈에 구조화된 월 지원액 없음), Kafka/Redis(현 단계 MySQL Outbox + Caffeine으로 충분하며 ADR-0004 승격 조건 명시), 카카오 좌표 DB 저장(`geo_cache`), 정확 소득·주민번호 저장, 법적 확정 판정, Feature 3·4(개발자 B 영역) 직접 구현.

---

## 5. 10개 외부 API 검증 현황 및 17테이블 ERD 요약

- **실응답 HTTP 200·업무 정상 검증 완료 (10종, 21개 표본)**: 국토부 전월세 4종, 건축HUB 3개 오퍼레이션, 복지로 2종 목록·상세, 마이홈 임대·분양, 법정동, Kakao Local 3개 오퍼레이션. 호출별 표본·필드 존재 여부는 [감사 JSON](./evidence/2026-12-08_external-api-full-audit.json)을 따른다.
- **설계 단계 확인 사항**: `G-1` 건축물 조회 매칭률, `G-2` 마이홈 금액 단위, `G-3` 법정동 개편 코드 및 지역·기간 표본 범위.
- **4대 도메인 17개 테이블** (정식 DDL과 Flyway `V1`~`V6` 순서는 [`contracts/mvp-erd.md`](./contracts/mvp-erd.md)):
  - **Domain A (공통, 3)**: `legal_dong`, `ingest_run`, `median_income_reference`
  - **Domain B (Feature 1, 5)**: `building_ledger`, `home_card`, `rent_transaction`, `rent_stat`, `expense_analysis`
  - **Domain C (Feature 2, 6)**: `user_profile`, `policy`, `policy_version`, `policy_resource`, `policy_rule`, `housing_notice`
  - **Domain D (Outbox·RAG·AI, 3)**: `outbox_event`, `rag_index_job`, `ai_analysis_log`

---

## 6. 아키텍처·보안·관측·구현 Wave

- **백엔드 구조**: Spring Boot 3.x 모듈러 모놀리스(12개 세부 모듈) + MyBatis(`#{}` 바인딩 강제) + Caffeine + Python FastAPI AI/RAG 서비스. 상세: [`system-architecture.md`](../../../../architecture/system-architecture.md).
- **보안·장애 복구**: IDOR `404` 격리, Bucket4j Rate Limit, URL Allowlist, 10대 장애 시나리오 대응, Testcontainers MySQL 8.4 통합 테스트. 상세: [`security-reliability-testing.md`](../../../../engineering/security-reliability-testing.md).
- **관측성·배포·런북**: `X-Request-Id` 전파, JSON 로그, 일 100건 쿼터·`DEAD_LETTER` 알람, `/actuator/health/readiness` AI 격리, Flyway `V1`~`V6` 및 운영 런북. 상세: [`observability-and-deployment.md`](../../../../infrastructure/observability-and-deployment.md).
- **요구사항·실패방어 (`REQ-01`~`18`, `FAIL-01`~`12`)**: [`quality/task-success-and-test-plan.md`](./quality/task-success-and-test-plan.md).
- **구현 Wave (`WAVE-1`~`7`)**: [`delivery/implementation-waves.md`](./delivery/implementation-waves.md).
- **F3 전달 계약 (`HousingContext v1.1.0`)**: [`contracts/feat3-handoff.md`](./contracts/feat3-handoff.md).
- **백엔드 설계 최종 감사 (`backend-prd-reviewer`, 94/100 · `READY TO IMPLEMENT`)**: [`evidence/2026-12-08_backend-prd-review.md`](./evidence/2026-12-08_backend-prd-review.md).
