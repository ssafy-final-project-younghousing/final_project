# Technical Contracts · Feature 4 (`feat4-deposit-refund-ai`, 7 REST Endpoints + 법제처 API)

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `0.2.0` |
| 갱신일 | `2026-12-11` |
| 근거 | 원본 [`01-initial-feature-spec.pdf`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/01-initial-feature-spec.pdf), [`03-screen-definition.html`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/03-screen-definition.html), [통합 결정 로그](../../feat3-feat4-integration/reasoning/decision-log.md) `DEC-42`~`DEC-49` |

Vue 3 SPA → Spring Boot → MyBatis → MySQL 8.4. 상담 AI는 Spring AI(Ollama) + Chroma로 Spring Boot 안에서 처리한다 (`DEC-46`). **요청·응답·오류의 정본은 OpenAPI 명세 [`feat3-feat4.yaml`](../../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml)의 `Refunds`·`Consultations` 태그다.** 공통 규칙은 [Feature 3·4 공통 규칙](../../feat3-feat4-integration/contracts/api-and-data-contracts.md). 7개 API 모두 인증 필수다.

## 1. 내부 API 요약

| Method & Path | 화면 | 요청 | 성공 응답 | 규칙 |
|---|---|---|---|---|
| `POST /api/leases/{leaseId}/refunds` | `B-07` | `paidOn`, `amount` + **필수** `Idempotency-Key` | `201` `refundId`, `totalRefunded`, `remaining` | 계약 행 잠금 후 미반환액 검증, 초과는 `400 REFUND_EXCEEDS_REMAINING`(`OQ-09`). 같은 키·본문은 처음 결과 재생, 다른 본문 `409` (`DEC-29`, `DEC-43`) |
| `DELETE /api/leases/{leaseId}/refunds/{refundId}` | 오입력 삭제 | 경로에 반환 기록 ID | `204` | 물리 삭제, 계약 행 잠금. 끝난 상담 결과는 당시 값 유지 |
| `GET /api/leases/{leaseId}/consultations` | `B-03` | 경로에 계약 ID | `200` 상담 목록(상태·판단) | 최신순 |
| `POST /api/leases/{leaseId}/consultations` | `B-08` | `moveOutDate`(필수), `seniorRights`, `depositInsurance` | `201` 상담(`status` + 첫 `question` 또는 분석 시작) | 계약·반환·입주 체크 자동 반영. 빠진 필수 사실은 서버가 하나씩 질문 (`DEC-34`, `DEC-47`) |
| `POST /api/consultations/{caseId}/answers` | `B-09` | `questionId`, `value` 또는 `unknown=true` | `200` 다음 질문 또는 `ANALYZING` | `facts` 반영, `revision` 증가. 마지막 답변이면 분석 시작 |
| `GET /api/consultations/{caseId}` | `B-10` | 경로에 상담 ID | `200` `status`, 사실, 최신 `analysis`(결과·인용) 또는 `failure` | `ANALYZING` 동안 2초 간격 폴링. 원문과 일치하는 인용만 (`DEC-32`) |
| `POST /api/consultations/{caseId}/analyses` | 재분석 | 없음 | `202` `ANALYZING` | `COMPLETED`·`FAILED`일 때만. 이전 분석은 보존 |

### 상담 상태

```text
NEEDS_INFO ──(답변)──► … ──(마지막 답변)──► ANALYZING ──► COMPLETED
                                                     └──► FAILED ──(재분석)──► ANALYZING
COMPLETED ──(재분석)──► ANALYZING
```

### 필수 사실과 질문 규칙

| 사실 (`FactKey`) | 출처 | 질문 조건 |
|---|---|---|
| `DEPOSIT`, `REMAINING`, `LEASE_START_DATE`, `LEASE_END_DATE` | 계약 (자동) | 묻지 않음 |
| `MOVE_IN_REPORT_DATE`, `FIXED_DATE` | 입주 체크 (자동) | `B-04`에 값이 없을 때만 |
| `MOVE_OUT_DATE` | 사용자 (`B-08` 필수) | "모름" 불가 |
| `SENIOR_RIGHTS` | 사용자 | `B-08`에서 보내지 않았을 때 |
| `SENIOR_MORTGAGE_DATE` | 사용자 | 선순위 권리가 `NONE`이 아닐 때 |
| `DEPOSIT_INSURANCE` | 사용자 | `B-08`에서 보내지 않았을 때 |

### 결과 (`AnalysisResult`, 원본 `B-10` 표시 항목)

`judgement`(`CLAIMABLE`·`DIFFICULT`·`NEEDS_MORE_INFO`, `DEC-31`), `summary`, `remaining`(서버 계산), `usedFactKeys`, `conditions`(보호 조건과 충족 여부), `procedures`(회수 절차와 준비 서류), `precedentComparisons`(판례와의 차이), `pendingChecks`(추가 확인 사항), `disclaimer`. 근거는 `citations`(법령·판례·기관 안내, `quotedText`)로 따로 담는다. `ai_analysis.result`(json)에 저장한다.

### 주요 오류

| HTTP | 코드 |
|---|---|
| `400` | `REFUND_VALIDATION`, `REFUND_EXCEEDS_REMAINING`, `CONSULTATION_VALIDATION` |
| `401` | `AUTH_REQUIRED` |
| `404` | `LEASE_NOT_FOUND`, `REFUND_NOT_FOUND`, `CONSULTATION_NOT_FOUND` |
| `409` | `IDEMPOTENCY_CONFLICT`, `CONSULTATION_STATE_CONFLICT` |
| `429` | `AI_RATE_LIMITED` (분석 시작 요청, 사용자당 분당 10회, `OQ-12`) |
| 분석 실패 | HTTP 오류가 아니라 `status=FAILED`와 `failure.code`(`AI_UNAVAILABLE`, `AI_TIMEOUT`, `CITATION_UNVERIFIED`) |

### 예시 (원본 반환금 검증 예시)

```jsonc
// POST /api/leases/7/refunds   (Idempotency-Key: b7e1c2d4-… · 현재 보증금 48,000,000)
{ "paidOn": "2026-12-20", "amount": 40000000 }
// → 201
{ "data": { "refundId": 3, "totalRefunded": 40000000, "remaining": 8000000 }, "meta": { … } }
// 같은 키 + 같은 본문 재전송 → 201 + 위와 같은 결과
// 같은 키 + 다른 amount       → 409 IDEMPOTENCY_CONFLICT
// amount 9,000,000 (미반환액 초과) → 400 REFUND_EXCEEDS_REMAINING
```

## 2. 외부 API · 법제처 국가법령정보 공동활용

호스트 `www.law.go.kr`. 인증값 `OC`는 서버에서 관리하고 문서·커밋에 남기지 않는다. 필드는 원본이 인용한 공식 가이드 기준이며 이 정리에서 직접 확인하지 않았다(게이트 `G-5`).

| 용도 | Method & Path | 조회 조건 | 받는 데이터 |
|---|---|---|---|
| 연혁 검색 | `GET /DRF/lawSearch.do` | `OC`, `target=lsHistory`, `type=HTML`, `query=법령명` | 법령 연혁 목록(HTML). 사건 시점에 적용할 버전 후보 확인 |
| 조문 조회 | `GET /DRF/lawService.do` | `OC`, `target=eflawjosub`, `type=JSON`, `MST`(법령 마스터 번호), `efYd`(시행일), `JO`(6자리 조 번호) | 법령명, 시행일, 조문 내용(JSON). 답변과 인용문 대조 |

판례 목록·본문, 법령 본문·조항호목 조회 가이드 링크는 [`context-and-links.md`](../references/context-and-links.md).

## 3. 데이터 계약

- 테이블 5개(`refund`, `consultation_case`, `ai_analysis`, `source_chunk`, `analysis_citation`)의 컬럼, 제약, DDL 초안: [`consultation-erd.md`](./consultation-erd.md).
- 계약·이력·입주 체크(`lease`, `lease_version`, `move_in_check`)는 Feature 3: [`lease-erd.md`](../../feat3-lease-schedule/contracts/lease-erd.md).
- RAG·파인튜닝 데이터와 모델: [`ai-rag-and-tuning.md`](./ai-rag-and-tuning.md).
