# Implementation Waves · Feature 4 (`WAVE-9`, `WAVE-10`)

Wave ID는 Feature 3(`WAVE-8`)에 이어 붙였다. 순서는 원본의 구현 우선순위(1순위 계약 → 2순위 상담 → 3순위 후속)를 따른다.

| Wave | 목표 | 선행 | 소유 모듈 | 게이트 |
|---|---|---|---|---|
| `WAVE-9` | 2순위 · 보증금 상담 MVP: 반환금 기록(`B-07`), 상담 시작(`B-08`), 추가 질문(`B-09`), 결과·인용(`B-10`). Flyway로 Feature 4 테이블 5개 추가, 법제처 연동과 `source_chunk` 적재 | Feature 3 `WAVE-8` (계약 MVP), `G-5`, `OQ-09`·`OQ-11` 합의 | `refund`, `consultation`, Python 상담 에이전트 | `REQ-25`~`REQ-28` 통과, 재전송 잔액 동일, 부족 사례 질문 발생 |
| `WAVE-10` | 3순위 · 후속: 상담 모델 파인튜닝(Qwen3-8B QLoRA)과 튜닝 효과 검증 | `WAVE-9`, `G-6` | Python 학습·평가 | `REQ-29` 통과, 학습·평가 사건 중복 0 |

`WAVE-10`의 Feature 3 몫(계약 갱신 이력·알림)은 [Feature 3 Wave](../../feat3-lease-schedule/delivery/implementation-waves.md)에 있다.

## 우선순위 근거 (원본)

- **2순위 · MVP · 상담**: 반환 입력, 잔액 계산, 추가 질문, 조건별 보호 범위와 회수 절차·출처 표시. 계약 값(1순위)을 쓰므로 계약 다음에 구현한다.
- **3순위 · 후속**: 설계요약은 "모델 튜닝 효과 검증"을 후속 개발로 둔다. `WAVE-9`는 베이스 모델 + RAG로 먼저 흐름을 완성할 수 있다(제안).
