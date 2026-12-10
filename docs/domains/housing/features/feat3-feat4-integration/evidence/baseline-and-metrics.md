# Evidence & Baseline Metrics · Feature 3·4 통합

| 기록 | 내용 |
|---|---|
| [`2026-12-08_developer-b-source-review.md`](./2026-12-08_developer-b-source-review.md) | 개발자 B 원본 7건 목록과 기준 우선순위, 원본 사이의 차이, Feature 1·2 정본과 어긋나는 점 (이후 `DEC-37`~`DEC-41`로 확정) |
| [`raw/2026-12-07_developer-b-originals/`](./raw/2026-12-07_developer-b-originals/) | 원본 7건을 받은 그대로 보관 (파일 이름만 영문으로 바꿈) |

기능별 지표는 [Feature 3](../../feat3-lease-schedule/evidence/baseline-and-metrics.md), [Feature 4](../../feat4-deposit-refund-ai/evidence/baseline-and-metrics.md) 문서에 있다. 아래는 두 기능을 함께 봐야 하는 목표이며, 구현 전이라 측정값은 없다.

| 대상 | 원본 기준 (사실) | 구현 후 목표 지표 (제안) |
|---|---|---|
| MVP 전체 흐름 | 한 계약을 등록한 사용자가 부분 반환을 기록하고 근거가 있는 상담 결과까지 확인 | `REQ-30` E2E 8단계 통과 |
| 재입력 없음 | 선택한 계약 ID를 유지해 상담 때 주소·보증금을 다시 입력하지 않음 | 상담 화면에서 주소·보증금 입력 필드 0개 |
| 소유권 | (정본) 타인 소유 리소스는 `404`로 통일 | 타 사용자 호출 10개 API 모두 `404` |
