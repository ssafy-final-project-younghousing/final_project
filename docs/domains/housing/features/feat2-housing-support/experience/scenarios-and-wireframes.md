# Feature 2 화면 및 시나리오 (`S-05` ~ `S-08`)

통합 정본 [`../../feat1-feat2-integration/experience/screen-definition.md`](../../feat1-feat2-integration/experience/screen-definition.md) 및 [`prd.html`](../../feat1-feat2-integration/prd.html#user-wireframes)과 1:1로 일치한다.

| 화면 | 기능 ID | 핵심 흐름 | 예외 및 가드레일 |
|---|---|---|---|
| `S-05` 지원 프로필 | `F2-FEAT-01` | 기준중위소득 고시표 참고해 나이·다중 관심지역(`preferredRegions`)·가구·소득구간 선택 저장(`PUT /api/housing-profile`) | 건너뛰기 허용 · 정확 소득 미저장 |
| `S-06` 정책·모집공고 통합 추천 | `F2-FEAT-03`, `F2-FEAT-05` | 복지로 중앙/지자체(`region_sido IS NULL` 포함 3상태) + 마이홈 `groupByPblanc`·`active_snapshot_json` 필터 | 비정형 조건·공고 `REVIEW_REQUIRED` |
| `S-07` 정책 상세 & AI Q&A | `F2-FEAT-04`, `F2-FEAT-06` | 원문 4블록 + 신청단계 + `basfrmList` 서식 링크 + Chroma(`target_id==targetVersionId`) Q&A | `SOURCE_MISSING` 시 링크만 · 버전 고정 |
| `S-08` 공공주택 모집공고 상세 & Q&A | `F2-FEAT-05`, `F2-FEAT-06` | 마이홈 공고 32/27필드·공식 URL + API 메타범위 고지 AI Q&A | `amount_unit_verified=0` 단위 고지 |


> **2026-12-14 추가 흐름:** [월 부담 시뮬레이터·조건 변경 비교](../../feat1-feat2-integration/experience/2026-12-14_v1.0_simulation-comparison-flow.md). 기존 화면·API 번호는 기본 계약이고 확장은 별도 정본을 따릅니다.
