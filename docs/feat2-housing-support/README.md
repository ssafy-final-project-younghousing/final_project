# Feature 2 · 내 조건에 맞는 주거 지원 찾기

| 항목 | 값 |
|---|---|
| 상태 | draft |
| 작성일 | 2026-11-30 |
| 갱신일 | 2026-12-01 |
| 근거 | [API 조사](evidence/2026-11-30_data-go-kr-api-survey.md), [경쟁 서비스 조사](evidence/2026-11-30_competitor-research.md) |

기획서 기준: 조건별 매칭·AI 안내, 최신 정책 정보 제공(변경 감지, 이력 관리, 색인 동기화).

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
| 설계 결정(ADR) | [adr/](adr/README.md) | [0002 Outbox](adr/0002-mysql-outbox-polling.md), [0003 활성 전환](adr/0003-policy-version-activation-gate.md) |

## 범위와 우선순위

| ID | 기능 | 우선순위 |
|---|---|---|
| F2-1 | 프로필 점진 입력 | P0 |
| F2-2 | 정책 수집 (공공 API, 해시로 변경 감지) | P0 |
| F2-3 | 조건 매칭 (조건별 3상태 → 정책별 3결과) | P0 |
| F2-4 | 정책 상세·신청 안내 (원문 링크 P0, RAG 안내 P1) | P0 / P1 |
| F2-5 | 직접 검색·필터 (필터 P0, 키워드 P1) | P0 |
| F2-6 | 버전 · Outbox · 색인 동기화 (정합성 쇼케이스) | P1 앞 |
| F2-7 | 정책 변경 알림 | P2 |
| F2-8 | 관리자 승인 화면, LLM 후보 발굴 | P2 |
| F2-9 | 자연어 에이전트 | P2 |

## 쓰는 외부 API

온통청년 청년정책, 마이홈 모집공고, LH 분양임대공고, 사회보장정보원 복지서비스 → [API 카탈로그](specs/2026-11-30_v0.1_api-catalog.md)

## 열린 질문

[결정 로그](specs/2026-11-30_v0.1_decision-log.md#열린-질문) 참고. 규칙 엔진 상세 설계가 가장 큰 후속 과제이며, 자격 조건이 자유 텍스트라는 점이 그 설계의 출발점입니다.

## 다른 기능과의 접점

[Feature 1·2 접점](../feat1-feat2-integration/specs/2026-11-30_v0.1_integration-points.md)

이전 버전(superseded): [PRD v0.1](specs/2026-11-30_v0.1_prd.md)
