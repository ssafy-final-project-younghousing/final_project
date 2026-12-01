# Feature 1 · 주변 거래 비교와 월 지출 분석

| 항목 | 값 |
|---|---|
| 상태 | draft |
| 작성일 | 2026-11-30 |
| 갱신일 | 2026-12-01 |
| 근거 | [API 조사](evidence/2026-11-30_data-go-kr-api-survey.md), [경쟁 서비스 조사](evidence/2026-11-30_competitor-research.md) |

기획서 기준: 관심 주택 등록과 AI 주거비 분석 (주변 거래 비교·건물 정보, 월 지출 계산·AI 분석).

## 문서 지도 (현재 최신)

| 종류 | 위치 | 최신 |
|---|---|---|
| PRD (요구사항 정의서) | [specs/](specs/) | [v0.2 2026-12-01](specs/2026-12-01_v0.2_prd.md) |
| 결정 로그 | [specs/](specs/) | [v0.1 2026-11-30](specs/2026-11-30_v0.1_decision-log.md) |
| API 카탈로그 | [specs/](specs/) | [v0.1 2026-11-30](specs/2026-11-30_v0.1_api-catalog.md) |
| 데이터 필요 목록 (종결 상태) | [specs/](specs/) | [v0.1 2026-11-30](specs/2026-11-30_v0.1_data-need-ledger.md) |
| 추적표 (기능·화면·API·테이블) | [specs/](specs/) | [v0.1 2026-11-30](specs/2026-11-30_v0.1_traceability.md) |
| 스키마 근거 | [integration](../feat1-feat2-integration/specs/) | [근거 대조표 v0.1](../feat1-feat2-integration/specs/2026-11-30_v0.1_schema-evidence-map.md) |
| 조사 근거 | [evidence/](evidence/README.md) | [명세 직접 확인](evidence/2026-11-30_data-go-kr-spec-fetch.md), [API 조사](evidence/2026-11-30_data-go-kr-api-survey.md), [경쟁 서비스](evidence/2026-11-30_competitor-research.md) |
| 리포트 | [reports/](reports/README.md) | 단독 리포트 없음. 합본은 [integration 리포트 v0.1](../feat1-feat2-integration/reports/2026-11-30_v0.1_feat1-2-design/index.html) |
| 설계 결정(ADR) | [adr/](adr/README.md) | 없음 (공통 ADR은 [integration](../feat1-feat2-integration/adr/README.md)) |

## 범위와 우선순위

| ID | 기능 | 우선순위 |
|---|---|---|
| F1-1 | 지역 지도 탐색 (동 단위 시세 클러스터) | P0 |
| F1-2 | 내 집 카드 등록 (주소 검색 → 건물 매칭 → 입력) | P0 |
| F1-3 | 주변 거래 비교 (동·±5㎡·12개월·5건, 판단 보류) | P0 |
| F1-6 | 월 지출 분석 (필수 4항목, 선택 확장) | P0 |
| F1-4 | 건물 정보 패널 (건축물대장) | P1 |
| F1-5 | 후보 2~3개 비교 | P1 |
| F1-7 | AI 해설 (facts만 근거, 숫자 후검증) | P1 |

## 쓰는 외부 API

국토부 단독다가구·오피스텔·연립다세대 전월세, 건축HUB 건축물대장, 카카오 로컬·지도 → [API 카탈로그](specs/2026-11-30_v0.1_api-catalog.md)

## 열린 질문

[결정 로그](specs/2026-11-30_v0.1_decision-log.md#열린-질문) 참고. 가장 급한 것은 샘플 호출로 응답 필드를 확인하는 것(S-1). 연립다세대 API 존재는 확인됨.

## 다른 기능과의 접점

[Feature 1·2 접점](../feat1-feat2-integration/specs/2026-11-30_v0.1_integration-points.md), [Feature 3·4로 넘기는 데이터](../feat1-feat2-integration/specs/2026-12-01_v0.2_handoff-to-feat3-4.md)

이전 버전(superseded): [PRD v0.1](specs/2026-11-30_v0.1_prd.md)
