# Implementation Waves · Feature 3 (`WAVE-8`, `WAVE-10`)

Wave ID는 Feature 1·2(`WAVE-1`~`WAVE-7`)에 이어 붙였다. 순서는 원본의 구현 우선순위(1순위 계약 → 2순위 상담 → 3순위 후속)를 따른다. `WAVE-9`(2순위 · 보증금 상담)는 [Feature 4](../../feat4-deposit-refund-ai/delivery/implementation-waves.md)에 있다.

| Wave | 목표 | 선행 | 소유 모듈 | 게이트 |
|---|---|---|---|---|
| `WAVE-8` | 1순위 · 계약 MVP: 집 카드 연결(`B-01`), 계약 등록(`B-02`), 상세(`B-03`), 입주 체크(`B-04`), 삭제(`B-06`), 조건 수정(`B-11`), 내 계약(`B-12`). Flyway로 `lease`·`lease_version`·`move_in_check` 추가 | Feature 1 `WAVE-2`(`home_card`), 공통 규칙 `DEC-37`~`DEC-41`(확정) | `lease` | `REQ-19`~`REQ-23` 통과, 재조회 값 유지 |
| `WAVE-10` | 3순위 · 후속: 계약 갱신 이력(`B-05`), `reminder` 예약·취소·발송 | `WAVE-9` (핵심 상담 흐름 검증) | `lease`, `reminder` | `REQ-24` 통과, 동시 갱신 `409`, `OQ-07` 합의 |

`WAVE-10`의 Feature 4 몫(모델 튜닝 효과 검증)은 [Feature 4 Wave](../../feat4-deposit-refund-ai/delivery/implementation-waves.md)에 있다.

## 우선순위 근거 (원본)

- **1순위 · MVP · 계약**: 집 카드 연결, 계약 등록·상세, 입주 체크. 상담이 이 값을 사용하므로 먼저 구현한다.
- **3순위 · 후속 · 일정**: 갱신 이력, 알림 예약·취소와 발송. 최초 계약만으로도 상담이 가능하므로 핵심 흐름을 검증한 뒤 추가한다.
