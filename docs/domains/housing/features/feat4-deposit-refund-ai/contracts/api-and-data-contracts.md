# Technical Contracts · Feature 4 (`feat4-deposit-refund-ai`, 4 REST Endpoints + 법제처 API)

| 항목 | 내용 |
|---|---|
| 상태 | `draft` |
| 버전 | `0.1.0` |
| 갱신일 | `2026-12-08` |
| 근거 | 원본 [`01-initial-feature-spec.pdf`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/01-initial-feature-spec.pdf), [`03-screen-definition.html`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/03-screen-definition.html), [원본 검토 기록](../../feat3-feat4-integration/evidence/2026-12-08_developer-b-source-review.md) |

React → Spring Boot → MyBatis → MySQL 8.4, 상담은 Python 에이전트로 전달한다. 요청·응답 본문은 JSON, 금액은 원 단위 정수, 날짜는 `YYYY-MM-DD`. 모두 구현 전 설계안이다. 경로(`DEC-38`, `/api` 접두사 없음), 멱등 키(`DEC-39`, 본문 `request_key`), 금액 단위(`DEC-40`), 인증·소유권(`DEC-41`)은 [Feature 3·4 공통 규칙](../../feat3-feat4-integration/contracts/api-and-data-contracts.md)을 따른다. 4개 API 모두 인증 필수다.

## 1. 내부 API 계약

| Method & Path | 근거 | 요청 | 성공 응답 | 규칙 |
|---|---|---|---|---|
| `POST /leases/{id}/refunds` | 기능서 명세 | `paid_on`, `amount`, `request_key` | `201` `refund_id`, `total_refunded`, `remaining` | 서버가 누적 반환액·미반환액 계산(`DEC-28`). 같은 키·본문 `200` + 기존 결과, 다른 본문 `409`(`DEC-29`) |
| `POST /leases/{id}/consultations` | 기능서 명세 | `facts` 객체: 퇴거일, 전입·확정일자, 등기 권리, 보증 가입 중 확인한 값 | `201` `case_id`, `status` + 정보 부족 시 `questions`, 완료 시 `result`·`citations` | 계약·반환·입주 체크 자동 반영. 입력 확정 후 트랜잭션 종료, 그 뒤 외부 호출(`DEC-30`). 동기/비동기는 `OQ-11` |
| `POST /consultations/{id}/answers` | 연결 제안 | `question_id`, `answer`(값 또는 "모름") | `200` 다음 질문 또는 `result` | `facts` 반영, `revision` 증가(`DEC-34`) |
| `GET /consultations/{id}` | 연결 제안 | 경로에 상담 ID | `200` `status`, `result`, `citations` | 원문과 일치하는 인용만 포함(`DEC-32`) |

### 공통 오류

| 코드 | 의미 |
|---|---|
| `400` | 입력값 오류 |
| `401` | `AUTH_REQUIRED`: 유효한 JWT/Session 없음 (`DEC-41`) |
| `404` | 계약(또는 상담) 없음. 타인 소유·삭제된 것도 같은 응답 (`DEC-41`) |
| `409` | 같은 `request_key`에 다른 본문, 또는 `revision` 충돌 |

AI·외부 API 장애 시 오류 코드는 원본에 없다. Feature 1·2의 `503 AI_UNAVAILABLE`, `429` 호출 제한을 따를지는 `OQ-12`.

### 예시 (원본 반환금 검증 예시)

```jsonc
// POST /leases/7/refunds   (현재 보증금 48,000,000)
{ "paid_on": "2026-12-20", "amount": 40000000, "request_key": "b7e1c2d4-..." }
// → 201
{ "refund_id": 3, "total_refunded": 40000000, "remaining": 8000000 }
// 같은 request_key + 같은 본문 재전송 → 200 + 위와 같은 결과
// 같은 request_key + 다른 amount       → 409
```

### `result` 내용 (원본 B-10 표시 항목)

미반환액, 판단 결과(청구 가능 / 청구가 어려움 / 추가 확인 필요), 판단에 쓴 사실과 조건, 관련 법령·판례, 회수 절차와 준비 서류, 판례와의 차이. JSON 필드 이름은 원본에 없어 구현 때 정한다. `ai_analysis.result`(json)에 판단·보호 조건·회수 절차·추가 질문을 저장한다.

## 2. 외부 API · 법제처 국가법령정보 공동활용

호스트 `www.law.go.kr`. 인증값 `OC`는 서버에서 관리하고 문서·커밋에 남기지 않는다. 필드는 원본이 인용한 공식 가이드 기준이며 이 정리에서 직접 확인하지 않았다(게이트 `G-5`).

| 용도 | Method & Path | 조회 조건 | 받는 데이터 |
|---|---|---|---|
| 연혁 검색 | `GET /DRF/lawSearch.do` | `OC`, `target=lsHistory`, `type=HTML`, `query=법령명` | 법령 연혁 목록(HTML). 사건 시점에 적용할 버전 후보 확인 |
| 조문 조회 | `GET /DRF/lawService.do` | `OC`, `target=eflawjosub`, `type=JSON`, `MST`(법령 마스터 번호), `efYd`(시행일), `JO`(6자리 조 번호) | 법령명, 시행일, 조문 내용(JSON). 답변과 인용문 대조 |

판례 목록·본문, 법령 본문·조항호목 조회 가이드 링크는 [`context-and-links.md`](../references/context-and-links.md).

## 3. 데이터 계약

- 테이블 5개(`refund`, `consultation_case`, `ai_analysis`, `source_chunk`, `analysis_citation`): [`consultation-erd.md`](./consultation-erd.md).
- 계약·이력·입주 체크(`lease`, `lease_version`, `move_in_check`)는 Feature 3: [`lease-erd.md`](../../feat3-lease-schedule/contracts/lease-erd.md).
- RAG·파인튜닝 데이터와 모델: [`ai-rag-and-tuning.md`](./ai-rag-and-tuning.md).
