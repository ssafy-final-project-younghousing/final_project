# Decision Log · Feature 3·4 통합 (`feat3-feat4-integration`)

| 항목 | 내용 |
|---|---|
| 상태 | `agreed` (`DEC-37`, `DEC-40`~`DEC-50`, `DEC-52`, `DEC-53`) · `superseded` (`DEC-38`, `DEC-39`) |
| 버전 | `2.1.0` |
| 갱신일 | `2026-12-17` |
| 근거 | [`2026-12-08_developer-b-source-review.md`](../evidence/2026-12-08_developer-b-source-review.md) "Feature 1·2 정본과 어긋나는 점", API 명세 [`feat3-feat4.yaml`](../../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml) 작성 과정의 합의 (2026-12-11) |

두 기능에 걸친 결정만 둔다. 기능 하나에만 해당하는 결정은 [Feature 3 결정 로그](../../feat3-lease-schedule/reasoning/decision-log.md)(`DEC-21`~`DEC-27`)와 [Feature 4 결정 로그](../../feat4-deposit-refund-ai/reasoning/decision-log.md)(`DEC-28`~`DEC-36`)에 있다.

## 2026-12-17 확정 (만료 알림 · 계정 관리 · `DEC-52`, `DEC-53`)

| ID | 주제 | 결정 | 대체·해소 | 상태 |
|---|---|---|---|---|
| `DEC-52` | 만료 알림 시점과 채널 | **앱 안 알림만** 둔다(문자·푸시·메일 없음). 계약 종료일 **60·30·7일 전 한국 시각 오전 9시**를 `reminder.due_at`(UTC)으로 잡는다. 계약 등록·갱신·종료일 수정(PATCH) 때 현재 이력 기준으로 다시 잡고, 이미 지난 시점은 등록하지 않는다. 1분마다 시각이 지난 `PENDING`을 `SENT`(도착)로 바꾸고, `GET /api/reminders`와 일정·알림 화면에서 보여 준다. 알림 기능 전에 등록한 계약은 앱 시작 때 한 번 채운다. | `OQ-07` | `agreed` |
| `DEC-53` | 닉네임 수정 · 탈퇴 | `PATCH /api/users/me`로 닉네임(1~20자)을 바꾼다. 닉네임은 **가입 때만** 카카오 값을 쓰고 이후 로그인에서는 덮어쓰지 않는다(프로필 이미지만 갱신). `DELETE /api/users/me`는 [`auth-erd.md`](../contracts/auth-erd.md) 규칙대로 처리하고, 탈퇴 이벤트(`UserWithdrawn`)는 **같은 트랜잭션 안에서 동기로** 처리해 Feature 3 계약 논리 삭제·대기 알림 취소가 실패하면 탈퇴도 되돌린다. 카카오 unlink는 Admin 키가 설정되면 커밋 뒤에 추가한다. | | `agreed` |

## 2026-12-13 확정 (API 명세 정본 전환 · `DEC-50`)

| ID | 주제 | 결정 | 대체·해소 | 상태 |
|---|---|---|---|---|
| `DEC-50` | API 명세 정본 | 컨트롤러가 구현된 API의 정본은 코드(springdoc 생성 문서)다. [`feat3-feat4.yaml`](../../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml)은 구현 전 API의 정본이자 초기 설계 기록이며, 구현된 API는 YAML을 더 이상 고치지 않는다. | 2026-12-11 "API 요청·응답의 정본은 `feat3-feat4.yaml`"을 구현 전 API로 한정 | `agreed` |

## 2026-12-11 확정 (API 명세 작성 · `DEC-42`~`DEC-49`)

Swagger(OpenAPI 3.1) 명세를 design-first로 만들면서 확정했다. 원칙은 **Feature 3·4가 Feature 1·2 규약에 맞춘다**이며, Feature 1·2 문서는 바꾸지 않는다. API 요청·응답의 정본은 이제 [`feat3-feat4.yaml`](../../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml)이다.

| ID | 주제 | 결정 | 대체·해소 | 상태 |
|---|---|---|---|---|
| `DEC-42` | API 경로 | 모든 API에 **`/api` 접두사**. 경로 변수는 리소스 이름을 붙인다: `/api/homes/{homeCardId}/leases`, `/api/leases/{leaseId}`, `/api/consultations/{caseId}`. 리소스 이름은 테이블과 같은 `lease`·`consultation`을 유지한다 (handoff 문서의 `/api/contracts` 제안은 쓰지 않음). | `DEC-38` 대체 | `agreed` |
| `DEC-43` | 멱등 키 | **`Idempotency-Key` 헤더** (UUID 권장, 최대 80자). 반환금 기록은 필수(값은 `refund.request_key`에 저장), 계약 등록은 선택(`lease.idempotency_key`). 같은 키 + 같은 본문이면 처음 응답을 같은 상태 코드로 재생, 다른 본문이면 `409 IDEMPOTENCY_CONFLICT`. | `DEC-39` 대체 | `agreed` |
| `DEC-44` | JSON 표기와 응답 형식 | 필드는 **camelCase**. 성공 `{ data, meta }`, 실패 `{ error: { code, message, requestId, fields } }` 봉투를 Feature 1·2와 같게 쓴다. 겹치는 오류 코드(`HOME_CARD_NOT_FOUND`, `AI_RATE_LIMITED`, `AI_UNAVAILABLE` 등)는 같은 이름을 쓴다. DB 컬럼은 snake_case 그대로다. | | `agreed` |
| `DEC-45` | 인증 | **카카오 소셜 로그인 + 자체 JWT**. Access JWT는 Bearer(`sub` = `users.user_id`, `exp` ≤ 1시간), Refresh 토큰은 HttpOnly 쿠키 + 재발급마다 교체(재사용 감지 시 전부 무효화). 테이블은 [인증 ERD](../contracts/auth-erd.md). | | `agreed` |
| `DEC-46` | 기술 스택 | 프런트는 **Vue 3 SPA**(React 아님). AI는 별도 Python 서비스 없이 **Spring AI(Ollama) + Chroma**로 Spring Boot 안에서 처리한다. 파인튜닝 학습·평가(`WAVE-10`)만 오프라인 Python 작업이다. | | `agreed` |
| `DEC-47` | 상담 진행 방식 | **질문은 동기, 분석은 비동기.** 빠진 필수 사실은 서버가 정해진 목록으로 판별해 하나씩 묻고, 사실이 다 모이면 백그라운드에서 분석한다. fe는 `GET /api/consultations/{caseId}`를 폴링한다. 상태: `NEEDS_INFO`, `ANALYZING`, `COMPLETED`, `FAILED`. | `OQ-10`, `OQ-11` 해소 | `agreed` |
| `DEC-48` | 집 카드 연동 | 계약 응답에 **현재 집 요약**을 담는다(`HomeCardQueryPort`로 조회, 스냅샷 컬럼 없음). 집 카드가 소프트 삭제되어도 계약은 계속 보이고 소유자 확인에는 삭제된 집 카드의 `user_id`도 쓴다. `lease.home_id`는 물리 FK 없는 논리 참조다. Feature 1에 필요한 포트 메서드는 [통합 ERD](../contracts/erd-overview.md#feature-1에-요청할-포트-메서드-2026-12-11--협의-필요)에 요청 사항으로 정리했다. | | `agreed` · F1 협의 필요 |
| `DEC-49` | 원본에 없던 API 추가 | `GET /api/leases`(내 계약 전체), `PATCH /api/leases/{leaseId}`(현재 조건 오타 수정, `revision` 확인), `DELETE /api/leases/{leaseId}/refunds/{refundId}`(오입력 삭제), `GET /api/leases/{leaseId}/consultations`(상담 목록), `POST /api/consultations/{caseId}/analyses`(재분석). 하자 메모·사진은 넣지 않는다. | | `agreed` |

### 함께 해소한 기능별 열린 질문

| ID | 결정 | 반영 문서 |
|---|---|---|
| `OQ-08` | `checkType`은 `MOVE_IN_REPORT`(전입신고), `FIXED_DATE`(확정일자) 두 개로 시작 | [Feature 3 ERD 0.2.0](../../feat3-lease-schedule/contracts/lease-erd.md) |
| `OQ-09` | 반환금이 미반환액보다 크면 `400 REFUND_EXCEEDS_REMAINING`. 서버가 계약 행을 잠근 뒤 검증(원본 PRD R-1 "초과 입력은 저장 안 함") | [Feature 4 ERD 0.2.0](../../feat4-deposit-refund-ai/contracts/consultation-erd.md) |
| `OQ-10` | `consultation_case.status`·`failure_code`, `ai_analysis.model_version`, `source_chunk.source_type`·`title` 추가 | Feature 4 ERD 0.2.0 |
| `OQ-11` | `DEC-47` | API 명세 |
| `OQ-12` | AI에는 상담 사실과 금액만 보냄(실명·주소·계좌 제외). 분석 시작 요청은 사용자당 분당 10회(`429 AI_RATE_LIMITED`). 원문과 일치하는 인용만 저장 | API 명세 `Consultations` 태그 |
| `OQ-13` | `source_chunk`(MySQL)가 원본, 임베딩은 Chroma의 별도 컬렉션 `deposit_legal_chunks`(문서 ID = `chunk_id`) | Feature 4 ERD 0.2.0 |

그 밖에 계약 기간 규칙을 `endDate > startDate`(같은 날짜 불가, 원본 PRD C-2 기준)로, `revision` 초기값을 `0`으로 정했다.

## 2026-12-08 확정 (열린 질문 `OQ-01`~`OQ-05` 해소)

원본 설계안과 Feature 1·2 정본이 어긋나던 5개 항목을 2026-12-08 기능 3·4 문서 정리 요청에서 확정했다. 4개는 원본 설계를 유지하고, 소유권 확인은 정본을 따른다. 이 중 `DEC-38`, `DEC-39`는 2026-12-11 `DEC-42`, `DEC-43`으로 대체되었다.

| ID | 주제 | 결정 | 대체한 질문 | 상태 |
|---|---|---|---|---|
| `DEC-37` | 집 카드 키 | 계약이 집 카드를 가리키는 컬럼 이름은 원본대로 **`home_id`**. 값은 Feature 1 `home_card.id`다. (API 필드 이름은 `DEC-44`에 따라 `homeCardId`, 물리 FK는 `DEC-48`에 따라 두지 않음) | `OQ-01` | `agreed` |
| `DEC-38` | API 경로 | ~~Feature 3·4 API는 원본대로 `/leases`, `/homes/{id}/leases`, `/consultations/{id}/...`를 쓴다. `/api` 접두사를 붙이지 않는다.~~ | `OQ-02` | `superseded` → `DEC-42` |
| `DEC-39` | 멱등 키 | ~~원본대로 본문 `request_key`를 쓴다. 적용 범위는 반환금 기록, 저장 단위는 `UNIQUE(lease_id, request_key)`.~~ | `OQ-05` | `superseded` → `DEC-43` |
| `DEC-40` | 금액 단위 | Feature 3·4의 모든 금액은 **원 단위 정수**(`bigint`, JSON 정수)다. Feature 1 집 카드의 만원 단위 값(`deposit_manwon` 등)을 보여 주거나 옮길 때는 ×10,000으로 바꾼다. | `OQ-04` | `agreed` |
| `DEC-41` | 계약 소유자 확인 | **Feature 1·2 정본을 따른다.** `auth_user_id`는 공통 Auth 모듈의 JWT에서만 얻고 요청 본문·쿼리의 `userId`는 무시한다. 계약 소유자 = `lease.home_id`가 가리키는 `home_card.user_id`. 상담·반환·체크·이력은 `lease`를 거쳐 같은 소유자를 확인한다. 로그인 API를 뺀 모든 API는 인증 필수(`401 AUTH_REQUIRED`), 타인 소유·삭제·미존재는 모두 `404`로 통일한다. `lease`에 `user_id` 컬럼을 따로 두지 않는다. | `OQ-03` | `agreed` |

## 결정에 따른 영향 (사실)

- `DEC-42`·`DEC-43`: Feature 1·2와 경로 접두사·멱등 방식이 같아져, SPA·게이트웨이·Spring 라우팅이 `/api` 하나만 받으면 된다.
- `DEC-41`·`DEC-48`: Feature 3 백엔드는 `home_card` 소유권을 [`feat3-handoff.md`](../../feat1-feat2-integration/contracts/feat3-handoff.md)의 `HomeCardQueryPort`(같은 Spring Boot 안의 공개 포트)로 확인한다. 상담 AI는 DB를 직접 읽지 않고 Spring Boot가 넘긴 입력만 쓴다.
- `DEC-46`: Feature 1·2 문서와 공용 아키텍처 문서에는 Python FastAPI 서비스 전제가 남아 있다. Feature 1·2 문서는 Feature 1·2 담당자가 정리한다.

## 남은 열린 질문

| ID | 질문 | 담당 패키지 |
|---|---|---|
| `OQ-06` | 계약 등록 진입 시 `HousingContext v1.1.0`으로 주소를 자동 입력할까? (현재 명세는 `homeCardId`만 받음) | [Feature 3](../../feat3-lease-schedule/README.md#4-열린-질문) |
