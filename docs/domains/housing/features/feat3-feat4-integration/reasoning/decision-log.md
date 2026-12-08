# Decision Log · Feature 3·4 통합 (`feat3-feat4-integration`)

| 항목 | 내용 |
|---|---|
| 상태 | `agreed` (`DEC-37`~`DEC-41`) |
| 버전 | `1.0.0` |
| 갱신일 | `2026-12-08` |
| 근거 | [`2026-12-08_developer-b-source-review.md`](../evidence/2026-12-08_developer-b-source-review.md) "Feature 1·2 정본과 어긋나는 점" |

두 기능에 걸친 결정만 둔다. 기능 하나에만 해당하는 결정은 [Feature 3 결정 로그](../../feat3-lease-schedule/reasoning/decision-log.md)(`DEC-21`~`DEC-27`)와 [Feature 4 결정 로그](../../feat4-deposit-refund-ai/reasoning/decision-log.md)(`DEC-28`~`DEC-36`)에 있다.

## 2026-12-08 확정 (열린 질문 `OQ-01`~`OQ-05` 해소)

원본 설계안과 Feature 1·2 정본이 어긋나던 5개 항목을 2026-12-08 기능 3·4 문서 정리 요청에서 확정했다. 4개는 원본 설계를 유지하고, 소유권 확인은 정본을 따른다.

| ID | 주제 | 결정 | 대체한 질문 | 상태 |
|---|---|---|---|---|
| `DEC-37` | 집 카드 키 | 계약이 집 카드를 가리키는 컬럼과 요청 필드 이름은 원본대로 **`home_id`**. 값은 Feature 1 `home_card.id`이고, FK 대상도 `home_card(id)`다. | `OQ-01` | `agreed` |
| `DEC-38` | API 경로 | Feature 3·4 API는 원본대로 **`/leases`**, `/homes/{id}/leases`, `/consultations/{id}/...`를 쓴다. `/api` 접두사를 붙이지 않는다. | `OQ-02` | `agreed` |
| `DEC-39` | 멱등 키 | 원본대로 **본문 `request_key`**를 쓴다. 적용 범위는 원본 정의대로 반환금 기록(`POST /leases/{id}/refunds`), 저장 단위는 `UNIQUE(lease_id, request_key)`. | `OQ-05` | `agreed` |
| `DEC-40` | 금액 단위 | Feature 3·4의 모든 금액은 **원 단위 정수**(`bigint`, JSON 정수)다. Feature 1 집 카드의 만원 단위 값(`deposit_manwon` 등)을 보여 주거나 옮길 때는 ×10,000으로 바꾼다. | `OQ-04` | `agreed` |
| `DEC-41` | 계약 소유자 확인 | **Feature 1·2 정본을 따른다.** `auth_user_id`는 공통 Auth 모듈의 JWT/Session에서만 얻고 요청 본문·쿼리의 `userId`는 무시한다. 계약 소유자 = `lease.home_id`가 가리키는 `home_card.user_id`. 상담·반환·체크·이력은 `lease`를 거쳐 같은 소유자를 확인한다. 10개 API 모두 인증 필수(`401 AUTH_REQUIRED`), 타인 소유·삭제·미존재는 모두 `404`로 통일한다. `lease`에 `user_id` 컬럼을 따로 두지 않는다. | `OQ-03` | `agreed` |

## 결정에 따른 영향 (사실)

- `DEC-38`: Feature 1·2(`/api/...`)와 Feature 3·4(`/leases` 등)의 경로 접두사가 다르다. SPA와 게이트웨이·Spring 라우팅이 두 접두사를 모두 받아야 한다.
- `DEC-39`: 멱등 처리 방식이 두 가지가 된다. Feature 1·2는 헤더 `Idempotency-Key` + `request_hash`, Feature 3·4는 본문 `request_key`다. 계약 등록(`POST /leases`) 등 반환금 외 API의 멱등 처리는 원본에 정의가 없고 이번 결정의 범위도 아니다.
- `DEC-41`: Feature 3 백엔드는 `home_card` 소유권을 [`feat3-handoff.md`](../../feat1-feat2-integration/contracts/feat3-handoff.md)의 `HomeCardQueryPort`(같은 Spring Boot 안의 공개 포트)로 확인한다. Python 상담 에이전트는 DB를 직접 읽지 않고 Spring Boot가 넘긴 입력만 쓴다([시스템 아키텍처](../../../../../architecture/system-architecture.md)의 단일 DB 소유권 원칙).

## 남은 열린 질문

| ID | 질문 | 담당 패키지 |
|---|---|---|
| `OQ-06` | 계약 등록 진입 시 `HousingContext v1.1.0`으로 주소를 자동 입력할까? | [Feature 3](../../feat3-lease-schedule/README.md#4-열린-질문) |
| `OQ-07` | 만료 알림 시점과 채널 | Feature 3 |
| `OQ-08` | `check_type` 값 목록 | Feature 3 |
| `OQ-09` | 반환 누계가 보증금을 넘는 입력 처리와 계약 행 잠금 | [Feature 4](../../feat4-deposit-refund-ai/README.md#4-열린-질문) |
| `OQ-10` | `consultation_case.status`, `ai_analysis.model_version` 추가 | Feature 4 |
| `OQ-11` | 상담 API 동기/비동기 | Feature 4 |
| `OQ-12` | Feature 1·2 AI 가드레일 적용 | Feature 4 |
| `OQ-13` | `source_chunk` 색인 저장소 | Feature 4 |
