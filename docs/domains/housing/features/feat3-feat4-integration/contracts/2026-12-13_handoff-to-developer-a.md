# 인수인계 · 개발자 B → 개발자 A (Feature 3·4 API 확정 사항)

| 항목 | 내용 |
|---|---|
| 작성일 | `2026-12-13` |
| 대상 | 개발자 A (Feature 1·2) |
| 정본 | API 명세 [`feat3-feat4.yaml`](../../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml) (be 실행 후 `/swagger-ui.html`), 결정 로그 [`DEC-42`~`DEC-49`](../reasoning/decision-log.md) |

Feature 3·4 API 명세(20개)를 확정했습니다. **Feature 1·2 규약에 F3·4를 맞췄기 때문에 A가 바꿀 코드는 없습니다.** 아래 "요청 사항" 4개만 확인 부탁드립니다.

## 1. F1·F2 규약에 맞춘 것

| 항목 | 결정 |
|---|---|
| 경로 | 모두 `/api` 접두사 (`/api/leases/{leaseId}` 등). 원래의 `/leases`(`DEC-38`)는 폐기 |
| 멱등 | `Idempotency-Key` 헤더. 원래의 본문 `request_key`(`DEC-39`)는 폐기 |
| JSON | camelCase, 성공 `{ data, meta }`, 실패 `{ error: { code, message, requestId, fields } }` |
| 오류 코드 | 겹치는 코드는 같은 이름: `HOME_CARD_NOT_FOUND`, `AI_RATE_LIMITED`, `AI_UNAVAILABLE`, `INTERNAL_ERROR` |
| 스택 | 프런트 **Vue 3**, AI는 **Spring AI(Ollama) + Chroma** (별도 Python 서비스 없음) |

## 2. handoff 문서와 다르게 정한 것

[`feat3-feat4-api-handoff.md`](../../feat1-feat2-integration/contracts/feat3-feat4-api-handoff.md) 5장의 제안 경로 대신 F3·4 문서의 이름을 유지했습니다 (해당 문서도 "F3·4 담당자가 확정"으로 둠).

| handoff 제안 | 확정 |
|---|---|
| `/api/contracts/{contractId}` | `/api/leases/{leaseId}` |
| `POST .../move-in-checks` | `PUT /api/leases/{leaseId}/checks/{checkType}` (`MOVE_IN_REPORT`, `FIXED_DATE`) |
| `POST .../renewals` | `POST /api/leases/{leaseId}/versions` |
| `POST .../deposit-returns` | `POST /api/leases/{leaseId}/refunds` |
| `POST /api/consultations/{id}/messages` | `POST /api/consultations/{caseId}/answers` (채팅이 아니라 질문-답변 구조) |
| 계약 등록 시 `GET /api/home-cards/{id}`로 재검증 | 같은 앱 안의 `HomeCardQueryPort` 호출 (self-HTTP 없음) |

상담은 **질문은 동기, AI 분석은 비동기 + 폴링**입니다 (`NEEDS_INFO → ANALYZING → COMPLETED/FAILED`).

## 3. 요청 사항 (A 확인 필요)

**① `HomeCardQueryPort` 메서드 2개** — F1 코드라 A가 구현하거나 시그니처를 합의해 주세요. 상세는 [`erd-overview.md`](./erd-overview.md#feature-1에-요청할-포트-메서드-2026-12-11--협의-필요).

```java
Optional<HomeCardRef> findByIdForOwner(long homeCardId, long userId); // 소프트 삭제된 카드 포함
List<HomeCardRef> findAllByOwner(long userId);                        // 소프트 삭제된 카드 포함
record HomeCardRef(long homeCardId, long userId, String cardLabel, String addressText,
                   int depositManwon, Instant deletedAt) {}
```
이유: 집 카드를 소프트 삭제해도 연결된 계약(보증금 분쟁 기록)은 계속 보여야 하고, `lease`에 `user_id`가 없어 "내 계약 전체"는 집 카드 목록으로 찾습니다. 포트가 생기기 전까지 B는 가짜 어댑터로 개발합니다.

**② `home_card` 물리 삭제 시점** — `lease.home_id`는 물리 FK 없는 논리 참조로 바꿨습니다. 탈퇴 후 보존 만료로 `home_card`를 물리 삭제할 때 B 쪽 계약도 함께 지우려 하니, 삭제 시점(이벤트 또는 배치)을 알려 주세요.

**③ Chroma 컬렉션 이름** — 같은 Chroma 인스턴스를 쓰고 F4는 `deposit_legal_chunks` 컬렉션을 씁니다. F2 정책 색인 컬렉션 이름이 겹치지 않는지 확인 부탁드립니다.

**④ F1·F2 문서 정리** — F1·F2 문서와 통합 PRD HTML에 `React SPA`, `Python FastAPI` 전제가 남아 있습니다. B는 F1·F2 문서를 수정하지 않았으니 A가 정리해 주세요.

## 4. 인증 (B 소유, A가 쓰는 부분)

- 카카오 로그인 → 자체 Access JWT(Bearer, `sub` = `users.user_id`, 1시간). Refresh는 HttpOnly 쿠키.
- F1·F2 테이블의 `user_id`는 [`users.user_id`](./auth-erd.md)를 논리 참조합니다. 인증 사용자 ID는 JWT `sub`에서만 꺼내 쓰면 됩니다.
- 탈퇴하면 탈퇴 이벤트를 발행합니다. F1·F2 데이터 정리는 기존 보안 문서 규칙대로 A 쪽에서 처리합니다.
