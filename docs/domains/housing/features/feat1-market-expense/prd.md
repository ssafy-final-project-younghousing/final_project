# PRD: Feature 1 · 관심 주택 등록과 AI 주거비 분석

> **2026-12-14 추가 계약:** [월 부담 시뮬레이터·HF 참고 금리](../feat1-feat2-integration/specs/2026-12-14_v1.0_simulation-comparison.md). 기존 본문의 API 수는 기본 계약이며, 확장 3개를 포함한 전체 REST는 27개입니다. 신규 계약은 설계이며 구현 완료를 뜻하지 않습니다.

> 상태: `In Review` · 2026-12-08 실응답(`15126473`, `15126475`, Kakao Local HTTP 200) 및 Swagger 정본(`15134735`, `15126472`, `15126474`) 반영 · 통합 정본은 [`feat1-feat2-integration`](../feat1-feat2-integration/prd.md), 시각화는 [`prd.html`](./prd.html)이다.

## 1. Executive Summary

청년 임차인이 웹 지도와 주소 검색으로 관심 주택을 찾아 **`building_ledger`(건축HUB 표제부) 건물 용도·면적과 함께 `home_card`로 등록**하고, **국토부 4종 전월세 실거래 비교**, **월세·관리비·대출원금·금리를 반영한 월 지출 계산**, **AI 주거비 분석(가격 장단점·계약 전 확인사항)**까지 연결한다.

## 2. 고객과 User Relief

첫 독립을 준비하는 대학생·사회초년생은 원룸·다세대·오피스텔의 적정 시세, 건축물 용도(근린생활시설/오피스텔/주택 구분), 대출 이자를 포함한 실제 월 지출을 따로 계산해야 한다. Feature 1은 실거래 표본과 건물 대장, 순수 계산 공식을 서버에서 먼저 확정한 뒤 AI가 그 수치만 근거로 해설하며, 표본이 5건 미만이면 판단을 보류한다.

## 3. User Flow (`S-02` → `S-03` → `S-04`)

| 단계 | 화면 | 기능 ID | 시스템 동작 | 예외 방어 |
|---|---|---|---|---|
| 1 | `S-02` 지도·주소 | `F1-FEAT-01`, `F1-FEAT-02` | 동 클러스터 클릭·주소 검색(`b_code`/`bun`/`ji` 추출) → 건축HUB `15134735` 30일 캐시 조회 | 시군구 불완전 주소 재검색 · 위반건축물 배지 금지 |
| 2 | `S-02` 카드 등록·수정 | `F1-FEAT-03` | `POST / PATCH /api/home-cards` (`Idempotency-Key` + `request_hash`, 단일 로컬 TX) | 중복/충돌 `409` · 타인 `404` IDOR 격리 |
| 3 | `S-03` 거래 비교 | `F1-FEAT-04` | `rent_stat`·`rent_transaction` 4종·`lease_type` 분리 조회(단독/다가구 동 전체 분포) + 표제부 요약 | `sampleCount < 5` `INSUFFICIENT` 판단 보류 |
| 4 | `S-04` 월 지출 & AI | `F1-FEAT-05`, `F1-FEAT-06` | `BigDecimal` 월 지출 계산·저장 → PII 마스킹 & Python AI → 본문 파싱 `AiNumericGuard` | `comparison.sampleCount < 5` AI 미호출 |

## 4. Scope & Features

| ID | 기능 | 핵심 동작 | 검증 상태 |
|---|---|---|---|
| `F1-FEAT-01` | 지도 탐색·주소 선택 | 공공 `legal_dong` + Kakao Map JS SDK + REST 프록시(좌표 미저장) | Kakao REST 200 검증 완료 / JS SDK `G-4` |
| `F1-FEAT-02` | 건축물대장 건물 조회·캐싱 | `15134735` 다중 표제부 우선순위 `ON DUPLICATE KEY UPDATE` 30일 캐시(`building_ledger`) | Swagger A 확인 · 활용신청 게이트 `G-1` |
| `F1-FEAT-03` | 내 집 카드 저장·관리 | `home_card` 등록·목록·단건·수정(`PATCH`)·소프트 삭제 (`card_label`, `409 IDEMPOTENCY_CONFLICT`) | 설계 채택 · 미구현 |
| `F1-FEAT-04` | 주변 실거래 비교 | 국토부 4종(`15126473`/`75`/`72`/`74`) `lease_type` 분리 + `rent_stat` (단독/다가구 동 전체 분포) | 2종 HTTP 200 검증 · 2종 게이트 `G-3` |
| `F1-FEAT-05` | 월 지출 계산 | 월세+관리비+대출원금·연금리·상환방식(`INTEREST_ONLY`/`EQUAL_P_I`/`MANUAL`) | 설계 채택 · 미구현 |
| `F1-FEAT-06` | AI 주거비 분석 | `comparison.sampleCount < 5` 보류, PII 마스킹, 본문 파싱 `AiNumericGuard` 후검증 | 설계 채택 · 미구현 |

**Out-of-Scope / Non-Goals**: 위반건축물 임의 판정(공공 API 미제공), 카카오 `(x,y)` 좌표 DB 저장(`geo_cache`), 지원금 자동 차감, Redis 조기 도입.

## 5. API, ERD & Data Contract

- **사용 테이블 (Domain A/B/D)**: `legal_dong`, `ingest_run`, `building_ledger`, `home_card`, `rent_transaction`, `rent_stat`, `expense_analysis`, `ai_analysis_log`.
- **내부 REST API (14개 엔드포인트)**: `GET /api/map/dong-clusters`, `GET /api/map/dongs/{bjdCode}/transactions`, `GET /api/addresses/search`, `GET /api/buildings/lookup`, `GET/POST /api/home-cards`, `GET/PATCH/DELETE /api/home-cards/{id}`, `GET /api/home-cards/{id}/comparison`, `POST /api/expenses/preview`, `GET/POST /api/home-cards/{id}/expenses`, `POST /api/home-cards/{id}/ai-analysis`. (Batch→Web `/internal/v1/cache/evict` + 30s 워터마크)
- 상세 DDL 및 계약: [`contracts/api-and-data-contracts.md`](./contracts/api-and-data-contracts.md), [`../feat1-feat2-integration/contracts/mvp-erd.md`](../feat1-feat2-integration/contracts/mvp-erd.md).

## 6. Requirements, Failure Defense & Waves

- **요구사항 (`REQ-01`~`REQ-07`) 및 실패 방어 (`FAIL-01`~`FAIL-04`, `FAIL-09`~`FAIL-10`)**: [`quality/task-success-and-test-plan.md`](./quality/task-success-and-test-plan.md).
- **구현 Wave (`WAVE-1`~`WAVE-3`, `WAVE-6`~`WAVE-7`)**: [`delivery/implementation-waves.md`](./delivery/implementation-waves.md).
