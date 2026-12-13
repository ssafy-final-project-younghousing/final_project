# Technical Contracts · 인증·Feature 3·4 공통 규칙과 API 카탈로그 (20 REST Endpoints)

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `2.0.0` |
| 갱신일 | `2026-12-11` |
| 근거 | [통합 결정 로그](../reasoning/decision-log.md) `DEC-37`, `DEC-40`~`DEC-49`, [원본 검토 기록](../evidence/2026-12-08_developer-b-source-review.md) |

인증, Feature 3, Feature 4가 함께 따르는 규칙과 API 20개의 목록이다. **요청·응답·오류의 정본은 OpenAPI 명세 [`feat3-feat4.yaml`](../../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml)이다.** 로컬에서 be를 띄우면 `http://localhost:8080/swagger-ui.html`에서 볼 수 있다. 기능별 요약은 [Feature 3 계약](../../feat3-lease-schedule/contracts/api-and-data-contracts.md), [Feature 4 계약](../../feat4-deposit-refund-ai/contracts/api-and-data-contracts.md).

## 1. 공통 규칙

Feature 3·4는 Feature 1·2 규약([F1·F2 계약](../../feat1-feat2-integration/contracts/api-and-data-contracts.md) 1장)에 맞춘다.

| 항목 | 규칙 | 결정 |
|---|---|---|
| 스택 | Vue 3 SPA → Spring Boot → MyBatis → MySQL 8.4. 상담 AI는 Spring AI(Ollama) + Chroma로 Spring Boot 안에서 처리 | `DEC-46` |
| 경로 | `/api` 접두사. 경로 변수는 `{homeCardId}`, `{leaseId}`, `{refundId}`, `{caseId}` | `DEC-42` |
| 본문 | JSON, 필드는 camelCase. 성공 `{ data, meta }`, 실패 `{ error: { code, message, requestId, fields } }` | `DEC-44` |
| 집 카드 키 | DB 컬럼 `lease.home_id`, API 필드 `homeCardId`. 값은 Feature 1 `home_card.id` (논리 참조) | `DEC-37`, `DEC-48` |
| 금액 | 원 단위 정수. 집 카드 만원 값은 ×10,000 변환 | `DEC-40` |
| 날짜 | `YYYY-MM-DD`. 시각은 ISO-8601 UTC | 원본 |
| 인증 | 로그인 API를 뺀 모든 API는 `Authorization: Bearer <accessToken>` 필수. 사용자 ID는 JWT `sub`에서만 얻고 본문·쿼리의 `userId`는 무시 | `DEC-41`, `DEC-45` |
| 소유권 | `lease.home_id` → `home_card.user_id = 로그인 사용자`. 하위 리소스는 `lease`를 거쳐 확인. 타인 소유·삭제·미존재는 모두 `404`. 집 카드가 소프트 삭제되어도 계약은 보임 | `DEC-41`, `DEC-48` |
| 멱등 | `Idempotency-Key` 헤더. 반환금 기록 필수, 계약 등록 선택. 같은 키 + 같은 본문은 처음 응답 재생, 다른 본문은 `409` | `DEC-43` |
| 동시 수정 | 계약 조건 변경(`PATCH`, 갱신)은 `revision` 확인, 불일치 `409`. 반환금 기록·삭제와 보증금 변경은 계약 행 잠금 | `DEC-22`, `OQ-09` |
| 트랜잭션 | 외부 API·AI 호출은 DB 트랜잭션 밖. 결과와 인용은 한 트랜잭션 | `DEC-30` |

## 2. 공통 오류

전체 ErrorCode 카탈로그는 명세 `info.description`에 있다.

| HTTP | 대표 코드 |
|---|---|
| `400` | `LEASE_VALIDATION`, `REFUND_VALIDATION`, `REFUND_EXCEEDS_REMAINING`, `CONSULTATION_VALIDATION` |
| `401` | `AUTH_REQUIRED`, `AUTH_REFRESH_INVALID`, `KAKAO_CODE_INVALID` |
| `404` | `HOME_CARD_NOT_FOUND`(Feature 1·2와 같은 코드), `LEASE_NOT_FOUND`, `REFUND_NOT_FOUND`, `CONSULTATION_NOT_FOUND` |
| `409` | `LEASE_REVISION_CONFLICT`, `IDEMPOTENCY_CONFLICT`, `CONSULTATION_STATE_CONFLICT` |
| `429` | `AI_RATE_LIMITED` (Feature 1·2와 같은 코드) |
| `502`·`500` | `KAKAO_PROVIDER_ERROR`, `INTERNAL_ERROR`(모든 API 공통) |
| 상담 분석 실패 | HTTP 오류가 아니라 `status=FAILED` + `failure.code`(`AI_UNAVAILABLE`, `AI_TIMEOUT`, `CITATION_UNVERIFIED`) |

## 3. API 카탈로그

| # | Method & Path | 소유 | 화면 | 출처 | 우선순위 |
|---|---|---|---|---|---|
| 1 | `POST /api/auth/kakao/login` | 공통 Auth | 로그인 | 2026-12-11 | 1순위 |
| 2 | `POST /api/auth/refresh` | 공통 Auth | (자동) | 2026-12-11 | 1순위 |
| 3 | `POST /api/auth/logout` | 공통 Auth | | 2026-12-11 | 1순위 |
| 4 | `GET /api/users/me` | 공통 Auth | | 2026-12-11 | 1순위 |
| 5 | `DELETE /api/users/me` | 공통 Auth | 탈퇴 | 2026-12-11 | 2순위 |
| 6 | `GET /api/homes/{homeCardId}/leases` | Feature 3 | `B-01` | 연결 제안 | 1순위 |
| 7 | `GET /api/leases` | Feature 3 | `B-12` | `DEC-49` | 1순위 |
| 8 | `POST /api/leases` | Feature 3 | `B-02` | 기능서 명세 | 1순위 |
| 9 | `GET /api/leases/{leaseId}` | Feature 3 | `B-03` | 연결 제안 | 1순위 |
| 10 | `PATCH /api/leases/{leaseId}` | Feature 3 | `B-11` | `DEC-49` | 1순위 |
| 11 | `PUT /api/leases/{leaseId}/checks/{checkType}` | Feature 3 | `B-04` | 연결 제안 | 1순위 |
| 12 | `DELETE /api/leases/{leaseId}` | Feature 3 | `B-06` | 연결 제안 | 1순위 |
| 13 | `POST /api/leases/{leaseId}/versions` | Feature 3 | `B-05` | 기능서 명세 | 3순위 |
| 14 | `POST /api/leases/{leaseId}/refunds` | Feature 4 | `B-07` | 기능서 명세 | 2순위 |
| 15 | `DELETE /api/leases/{leaseId}/refunds/{refundId}` | Feature 4 | 오입력 삭제 | `DEC-49` | 2순위 |
| 16 | `GET /api/leases/{leaseId}/consultations` | Feature 4 | `B-03` | `DEC-49` | 2순위 |
| 17 | `POST /api/leases/{leaseId}/consultations` | Feature 4 | `B-08` | 기능서 명세 | 2순위 |
| 18 | `POST /api/consultations/{caseId}/answers` | Feature 4 | `B-09` | 연결 제안 | 2순위 |
| 19 | `GET /api/consultations/{caseId}` | Feature 4 | `B-10` | 연결 제안 | 2순위 |
| 20 | `POST /api/consultations/{caseId}/analyses` | Feature 4 | 재분석 | `DEC-49` | 2순위 |

외부 API(법제처 `lawSearch.do`, `lawService.do`)는 Feature 4만 쓴다: [Feature 4 계약 2장](../../feat4-deposit-refund-ai/contracts/api-and-data-contracts.md#2-외부-api--법제처-국가법령정보-공동활용).

## 4. 기능 사이에 오가는 데이터

| 방향 | 데이터 | 규칙 |
|---|---|---|
| Feature 1 → 3 | `home_card.id`(`homeCardId`로 받음), 소유자, 집 이름·주소·제시 보증금 | `HomeCardQueryPort`로 조회 (`DEC-41`, `DEC-48`). 필요한 메서드는 [통합 ERD](./erd-overview.md#feature-1에-요청할-포트-메서드-2026-12-11--협의-필요). `HousingContext v1.1.0` 사용 여부는 `OQ-06` |
| Feature 1 → 3 | 제시 보증금 (`deposit_manwon`) | 계약 보증금과 다른 값 (`DEC-25`). 응답 `homeCard.offeredDeposit`에 ×10,000 값 (`DEC-40`) |
| Feature 3 → 4 | `leaseId`, 현재 조건(보증금·기간), 입주 체크 | 상담 사실에 자동 반영, 다시 묻지 않음 (`DEC-24`) |
| Feature 4 → 3 | 반환 누계, 미반환액 | `GET /api/leases/{leaseId}` 응답에 서버 계산값 포함 (`DEC-28`) |

## 5. 데이터 계약

- Feature 3·4 테이블 관계: [`erd-overview.md`](./erd-overview.md). 인증 테이블: [`auth-erd.md`](./auth-erd.md).
