# Feature 1 화면 및 시나리오 (`S-02` ~ `S-04`)

통합 정본 [`../../feat1-feat2-integration/experience/screen-definition.md`](../../feat1-feat2-integration/experience/screen-definition.md) 및 [`prd.html`](../../feat1-feat2-integration/prd.html#user-wireframes)과 1:1로 일치한다.

| 화면 | 기능 ID | 핵심 흐름 | 예외 및 가드레일 |
|---|---|---|---|
| `S-02` 지도·시세 탐색 & 등록 | `F1-FEAT-01`, `F1-FEAT-02`, `F1-FEAT-03` | 4종·임차유형 토글 지도 핀 클릭 또는 주소 검색(`b_code`/`bun`/`ji`) → `building_ledger` 조회 → `home_card` 저장/수정(`PATCH`) | 불완전 시군구 주소 재선택 · 표본<5 `INSUFFICIENT` · 좌표 미저장 |
| `S-03` 주변 거래 비교 & 건물 정보 | `F1-FEAT-04`, `F1-FEAT-02` | 동·유형·`lease_type` 분위(`p25/p50/p75`)와 실거래 표 + 건축HUB 표제부 요약 확인 | 단독/다가구 동 전체 분포 · 위반건축물 직접 열람 고지 |
| `S-04` 월 지출 & AI 주거비 분석 | `F1-FEAT-05`, `F1-FEAT-06` | 월세·관리비·대출원금·연금리·상환방식 계산 저장 → PII 마스킹 & AI 장단점·확인사항 조회 | `comparison.sampleCount<5` 보류 · `AiNumericGuard` 차단 |


> **2026-12-14 추가 흐름:** [월 부담 시뮬레이터·조건 변경 비교](../../feat1-feat2-integration/experience/2026-12-14_v1.0_simulation-comparison-flow.md). 기존 화면·API 번호는 기본 계약이고 확장은 별도 정본을 따릅니다.
