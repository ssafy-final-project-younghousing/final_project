# Evidence & Baseline Metrics · Feature 3

원본 자료 목록, 원본 사이의 차이, Feature 1·2 정본과 어긋나는 점은 [`2026-12-08_developer-b-source-review.md`](../../feat3-feat4-integration/evidence/2026-12-08_developer-b-source-review.md)를 따른다. 원본 7건은 [`feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/)에 받은 그대로 보관한다 (Feature 3·4 통합 패키지).

Feature 3은 외부 API를 쓰지 않는다. 아래 목표는 원본의 MVP 완료 기준을 측정 가능한 형태로 옮긴 것이며, 구현 전이라 측정값은 없다.

| 대상 | 원본 기준 (사실) | 구현 후 목표 지표 (제안) |
|---|---|---|
| 계약 등록·상세 | 저장 후 다시 열어도 보증금·기간·확인 날짜가 유지되어야 한다 | 등록 → 재조회 왕복 테스트에서 값 불일치 0건 |
| 계약 + 첫 이력 | 한 트랜잭션으로 저장 | 이력 없는 `lease` 행 0건 |
| 동시 수정 | `revision` 불일치 시 `409` | 동시 갱신 2건 중 정확히 1건만 성공 |
| 계약 삭제 | 논리 삭제 + 대기 알림 취소 | 삭제된 계약의 `대기` 알림 0건 |
| 갱신 알림 (후속) | 기존 알림 취소 + 새 알림 등록 한 트랜잭션 | 계약당 `대기` 알림이 현재 이력에만 존재 |
