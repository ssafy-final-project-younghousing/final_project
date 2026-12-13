# Implementation Waves · Feature 3·4 통합 (`WAVE-8` ~ `WAVE-10`)

Wave별 상세는 [Feature 3 Wave](../../feat3-lease-schedule/delivery/implementation-waves.md)와 [Feature 4 Wave](../../feat4-deposit-refund-ai/delivery/implementation-waves.md)가 원본이다. 여기는 두 기능의 순서와 의존만 모은다.

| Wave | 기능 | 목표 | 선행 | 통과 기준 |
|---|---|---|---|---|
| `WAVE-8` | Feature 3 | 1순위 · 계약 MVP (`B-01`~`B-04`, `B-06`), `lease`·`lease_version`·`move_in_check` | Feature 1 `WAVE-2` (`home_card`), 공통 규칙 `DEC-37`~`DEC-41` 확정됨 | `REQ-19`~`REQ-23`, `REQ-31` (Feature 3 API 5개) |
| `WAVE-9` | Feature 4 | 2순위 · 상담 MVP (`B-07`~`B-10`), Feature 4 테이블 5개, 법제처 연동 | `WAVE-8`, 게이트 `G-5`, `OQ-09`·`OQ-11` | `REQ-25`~`REQ-28`, `REQ-30` (MVP 전체 E2E), `REQ-31` |
| `WAVE-10` | Feature 3 + 4 | 3순위 · 후속: 갱신 이력·알림 (F3), 파인튜닝 효과 검증 (F4) | `WAVE-9`, `OQ-07`, 게이트 `G-6` | `REQ-24`, `REQ-29` |

```text
[F1 WAVE-2 home_card] ─► WAVE-8 (F3 계약 MVP) ─► WAVE-9 (F4 상담 MVP · MVP 완료) ─► WAVE-10 (갱신·알림 / 튜닝 검증)
```

순서 근거 (원본): 상담이 계약 값을 쓰므로 계약을 먼저 만들고, 최초 계약만으로도 상담이 가능하므로 갱신·알림은 핵심 흐름을 검증한 뒤 추가한다.
