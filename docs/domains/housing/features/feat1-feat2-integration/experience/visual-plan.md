# 시각화 계획과 실행 근거 · Feature 1·2

| 그림 | 독자 질문과 답 | 근거 | 상태 |
|---|---|---|---|
| **17테이블 인터랙티브 도메인 ERD** | 10개 외부 API의 모든 스키마가 4대 도메인 17개 테이블에 어떻게 연결되는가? 테이블 클릭 시 연결된 FK·복합 FK·논리 조인·DDL 제약을 인스펙터로 추적한다. | `contracts/mvp-erd.md`, `evidence/2026-12-08_external-api-full-audit.json` | 10개 API 매핑 반영 · DB 미실행 |
| **시스템 아키텍처 & Outbox-CAS 시퀀스** | 외부 호출·MySQL 로컬 TX·Outbox `SKIP LOCKED`(+5m 회수)·Chroma·단조 `active_version_no` CAS가 어떻게 격리되는가? | `docs/architecture/system-architecture.md`, `contracts/api-and-data-contracts.md` | 설계 채택 · 미구현 |
| **F3 전달 경계 (`HousingContext v1.1.0`)** | 어떤 최소 참조(`homeCardId`, `buildingLedgerId`, `expenseAnalysisId`, `policyRefs`, `housingNoticeRefs`)만 F3로 전달되는가? | `contracts/feat3-handoff.md` | 계약 채택 · 연동 미구현 |
| **화면 이동 그래프 + 사전 진입 2화면·핵심 8화면·등록 패널·P2 상담 패널 (16:10 / 390px)** | 홈에서 집 탐색과 지원 추천으로 어떻게 갈라지고, 지도·등록·계산·원문 상세로 어떻게 이어지는가? 어느 화면에서든 선택 상담을 열고 돌아올 수 있는가? 정적 선과 이동 원이 같은 SVG 경로를 따라가는가? | `experience/user-workflow.md`, `experience/scenarios-and-wireframes.md`, `evidence/2026-12-08_housing-ux-benchmark.md`, `prd-deck.json` | 인터랙티브 목업 · 지도·가격·상담 답변은 가상 예시 · 상담 API 미확정 |
| **14개 기능 탭 + 42장면 레일** | 채택 14개 기능의 입력·정상·예외 42장면과 API·DB 추적을 어떻게 한 번에 하나씩 읽는가? | `experience/feature-journeys.md`, `prd-deck.json` | 설계 채택 · 미구현 |
