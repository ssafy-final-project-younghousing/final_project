# Technical Contracts · Feature 3·4 공통 규칙과 API 카탈로그 (10 REST Endpoints)

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `1.0.0` |
| 갱신일 | `2026-12-08` |
| 근거 | [통합 결정 로그](../reasoning/decision-log.md) `DEC-37`~`DEC-41`, [원본 검토 기록](../evidence/2026-12-08_developer-b-source-review.md) |

Feature 3·4가 함께 따르는 규칙과 API 10개의 목록이다. 엔드포인트별 요청·응답 상세는 기능 패키지 계약이 원본이다: [Feature 3 계약](../../feat3-lease-schedule/contracts/api-and-data-contracts.md), [Feature 4 계약](../../feat4-deposit-refund-ai/contracts/api-and-data-contracts.md).

## 1. 공통 규칙

| 항목 | 규칙 | 결정 |
|---|---|---|
| 스택 | React SPA → Spring Boot → MyBatis → MySQL 8.4. 상담은 Spring Boot가 Python 에이전트를 호출 | 원본 |
| 경로 | `/leases`, `/homes/{id}/leases`, `/consultations/{id}/...`. `/api` 접두사 없음 | `DEC-38` |
| 집 카드 키 | 요청·컬럼 이름 `home_id`, 값은 Feature 1 `home_card.id` | `DEC-37` |
| 금액 | 원 단위 정수. 집 카드 만원 값은 ×10,000 변환 | `DEC-40` |
| 날짜 | `YYYY-MM-DD` | 원본 |
| 본문 | JSON, 필드는 원본대로 `snake_case` (`lease_id`, `monthly_rent` 등) | 원본 |
| 인증 | 10개 API 모두 인증 필수. `auth_user_id`는 JWT/Session에서만 얻고 본문·쿼리의 `userId`는 무시 | `DEC-41` |
| 소유권 | `lease.home_id` → `home_card.user_id = auth_user_id`. 하위 리소스(이력·체크·반환·상담)는 `lease`를 거쳐 확인. 타인 소유·삭제·미존재는 모두 `404` | `DEC-41` |
| 멱등 | 반환금 기록은 본문 `request_key`, `UNIQUE(lease_id, request_key)`. 같은 키·본문 `200` + 기존 결과, 다른 본문 `409` | `DEC-39`, `DEC-29` |
| 트랜잭션 | 외부 API·AI 호출은 DB 트랜잭션 밖. 결과와 인용은 한 트랜잭션 | `DEC-30` |

## 2. 공통 오류

| HTTP | 의미 | 근거 |
|---|---|---|
| `400` | 입력값 오류 | 원본 |
| `401` | `AUTH_REQUIRED`: 유효한 JWT/Session 없음 | 정본 (`DEC-41`) |
| `404` | 계약·상담 없음. 타인 소유와 삭제된 리소스도 같은 응답 (IDOR 열거 차단) | 원본 + 정본 (`DEC-41`) |
| `409` | `revision` 충돌, 또는 같은 `request_key`에 다른 본문 | 원본 |

정본은 `HOME_CARD_NOT_FOUND`처럼 오류 코드 문자열도 정의한다. Feature 3·4의 코드 문자열(예: 계약 없음, 상담 없음)은 원본에 없어 구현 때 정본 형식으로 정한다.

## 3. API 카탈로그

| # | Method & Path | 소유 | 화면 | 원본 근거 | 우선순위 |
|---|---|---|---|---|---|
| 1 | `GET /homes/{id}/leases` | Feature 3 | `B-01` | 연결 제안 | 1순위 |
| 2 | `POST /leases` | Feature 3 | `B-02` | 기능서 명세 | 1순위 |
| 3 | `GET /leases/{id}` | Feature 3 | `B-03` | 연결 제안 | 1순위 |
| 4 | `PUT /leases/{id}/checks/{type}` | Feature 3 | `B-04` | 연결 제안 | 1순위 |
| 5 | `DELETE /leases/{id}` | Feature 3 | `B-06` | 연결 제안 | 1순위 |
| 6 | `POST /leases/{id}/versions` | Feature 3 | `B-05` | 기능서 명세 | 3순위 |
| 7 | `POST /leases/{id}/refunds` | Feature 4 | `B-07` | 기능서 명세 | 2순위 |
| 8 | `POST /leases/{id}/consultations` | Feature 4 | `B-08` | 기능서 명세 | 2순위 |
| 9 | `POST /consultations/{id}/answers` | Feature 4 | `B-09` | 연결 제안 | 2순위 |
| 10 | `GET /consultations/{id}` | Feature 4 | `B-10` | 연결 제안 | 2순위 |

외부 API(법제처 `lawSearch.do`, `lawService.do`)는 Feature 4만 쓴다: [Feature 4 계약 2장](../../feat4-deposit-refund-ai/contracts/api-and-data-contracts.md#2-외부-api--법제처-국가법령정보-공동활용).

## 4. 기능 사이에 오가는 데이터

| 방향 | 데이터 | 규칙 |
|---|---|---|
| Feature 1 → 3 | `home_card.id` (`home_id`로 받음), 소유자 `user_id` | 소유권은 `HomeCardQueryPort`로 확인 (`DEC-41`). `HousingContext v1.1.0` 사용 여부는 `OQ-06` |
| Feature 1 → 3 | 제시 보증금 (`deposit_manwon`) | 계약 보증금과 다른 값 (`DEC-25`). 표시할 때 ×10,000 (`DEC-40`) |
| Feature 3 → 4 | `lease_id`, 현재 `lease_version`(보증금·기간), `move_in_check` | 상담 `facts`에 자동 반영, 다시 묻지 않음 (`DEC-24`) |
| Feature 4 → 3 | 반환 누계, 미반환액 | `GET /leases/{id}` 응답에 서버 계산값 포함 (`DEC-28`) |

## 5. 데이터 계약

전체 10개 테이블의 관계는 [`erd-overview.md`](./erd-overview.md).
