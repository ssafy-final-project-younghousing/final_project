# PRD: Feature 4 · 보증금 반환 관리와 AI 법률 상담

> 상태: `draft` · 2026-12-07 개발자 B 원본(초기기능서·기능서 웹판·화면정의서·워크플로우·ERD)을 정리한 구현 전 설계안 · 팀 합의 전 · 근거는 [원본 검토 기록](../feat3-feat4-integration/evidence/2026-12-08_developer-b-source-review.md), 시각화는 [`prd.html`](./prd.html)이다.

## 1. Executive Summary

보증금을 일부만 돌려받은 청년이 **입금일·금액을 기록하면 서버가 미반환액을 계산**하고(보증금 − 반환 누계), 같은 계약 정보로 **AI 상담을 시작**한다. 상담은 저장된 계약·반환·입주 체크를 불러오고 퇴거일·등기상 권리·보증 가입 여부만 보완하며, 결론에 꼭 필요한데 빠진 사실은 하나씩 묻는다. AI는 **법령·판례 RAG**로 찾은 근거로 **청구 가능 / 청구가 어려움 / 추가 확인 필요** 중 하나를 고르고, 회수 절차와 준비 서류, 판례와의 차이를 **원문과 일치하는 인용**과 함께 보여 준다. 금액은 Spring이 계산하고 AI는 판단과 설명만 맡으며, **법적 확정 판단은 제공하지 않는다**.

## 2. 고객과 User Relief

계약이 끝났는데 보증금 일부를 못 받은 청년은 얼마가 남았는지, 전입신고·확정일자·등기 권리·반환보증으로 어디까지 보호되는지, 반환 요청·보증기관 청구·분쟁조정 중 무엇부터 해야 하는지 알기 어렵다. Feature 4는 계약 상세에 이미 있는 값으로 상담을 시작해 다시 입력하게 하지 않고, 모르는 사실은 "추가 확인 필요"로 남겨 섣부른 결론을 피하며, 근거 조문·판례 원문을 함께 보여 준다.

## 3. User Flow (`B-03` → `B-07` → `B-08` → `B-09` → `B-10`)

| 단계 | 화면 | 기능 ID | 시스템 동작 | 예외 방어 |
|---|---|---|---|---|
| 1 | `B-07` 반환금 기록 | `F4-FEAT-01` | `POST /api/leases/{leaseId}/refunds`: 입금 한 건당 한 행, 누적 반환액·미반환액 반환 | 같은 `Idempotency-Key`·본문은 처음 결과 재생, 다른 본문 `409`. 미반환액 초과 `400` |
| 2 | `B-08` 상담 시작 | `F4-FEAT-02` | `POST /api/leases/{leaseId}/consultations`: 계약·반환·입주 체크 자동 반영 + 퇴거일·등기 권리·보증 가입 보완 | 입력 확정 후 DB 트랜잭션 종료, 그 뒤 법제처·AI 호출 |
| 3 | `B-09` 추가 질문 | `F4-FEAT-03` | `POST /api/consultations/{caseId}/answers`: 답변을 `facts`에 반영, `revision` 증가 | "모름"이면 해당 조건은 "추가 확인 필요" |
| 4 | `B-10` 상담 결과 | `F4-FEAT-04`, `F4-FEAT-05` | `GET /api/consultations/{caseId}`: 판단·미반환액·사실과 조건·법령·판례·회수 절차·판례와의 차이 | 인용이 검색된 원문과 일치할 때만 표시 |

## 4. Scope & Features

| ID | 기능 | 핵심 동작 | 검증 상태 |
|---|---|---|---|
| `F4-FEAT-01` | 반환금 기록·미반환액 | `refund`(입금 한 건당 한 행) + `UNIQUE(lease_id, request_key)`, 미반환액 = 현재 `deposit` − `SUM(amount)` | 기능서 명세 · 미구현 |
| `F4-FEAT-02` | 상담 시작 | `consultation_case.facts`(json)에 퇴거일·전입·확정일자·등기 권리·보증 가입, `201 · caseId, status` + 첫 질문 또는 분석 시작(비동기, `DEC-47`) | 기능서 명세 · 미구현 |
| `F4-FEAT-03` | 추가 질문 | 결론에 필요한데 빠진 사실만 하나씩 질문, 답변 또는 "모름" | 연결 제안 · 미구현 |
| `F4-FEAT-04` | 법령·판례 RAG와 출처 확인 | 법제처 연혁(`lsHistory`)으로 사건 시점 버전 확인 → 조문(`eflawjosub`) 조회, 판례 목록·본문, HUG 안내. 인용을 `source_chunk` 원문과 대조 | 공식 명세 미확인 · 게이트 `G-5` |
| `F4-FEAT-05` | 상담 결과 | 3종 판단 + 미반환액 + 판단에 쓴 사실·조건 + 법령·판례 + 회수 절차·준비 서류 + 판례와의 차이. `ai_analysis`와 `analysis_citation`을 한 트랜잭션으로 저장 | 연결 제안 · 미구현 |
| `F4-FEAT-06` | 상담 모델 파인튜닝 | Qwen3-8B 후보, QLoRA 4비트, AI Hub `71723` 우선 검토. 같은 사건은 학습·평가에 나눠 넣지 않음 | 데이터 확인 전 · 게이트 `G-6` |

**Out-of-Scope / Non-Goals**: 법적 확정 판단·소송 대리, 배당을 통한 회수 예상액 산정(선순위 권리·배당 재원 미확인 시 "산정 보류"), 등기부등본 자동 조회, 반환보증 가입 여부 자동 조회(사용자가 확인해 입력), 내용증명·지급명령 서류 자동 작성.

## 5. API, ERD & Data Contract

- **사용 테이블**: `refund`, `consultation_case`, `ai_analysis`, `source_chunk`, `analysis_citation` (+ Feature 3 `lease`, `lease_version`, `move_in_check` 조회).
- **내부 REST API (7개)**: `DELETE /api/leases/{leaseId}/refunds/{refundId}`, `GET /api/leases/{leaseId}/consultations`, `POST /api/consultations/{caseId}/analyses`, `POST /api/leases/{leaseId}/refunds`, `POST /api/leases/{leaseId}/consultations`, `POST /api/consultations/{caseId}/answers`, `GET /api/consultations/{caseId}`. 정본은 [API 명세](../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml) `Refunds`·`Consultations` 태그다(`DEC-42`~`DEC-49`). 인증·소유권·금액 단위 등 공통 규칙은 [Feature 3·4 통합 계약](../feat3-feat4-integration/contracts/api-and-data-contracts.md).
- **외부 API**: 법제처 국가법령정보 공동활용 `GET /DRF/lawSearch.do`, `GET /DRF/lawService.do` (인증값 `OC` 서버 관리).
- 상세: [`contracts/api-and-data-contracts.md`](./contracts/api-and-data-contracts.md), [`contracts/consultation-erd.md`](./contracts/consultation-erd.md), [`contracts/ai-rag-and-tuning.md`](./contracts/ai-rag-and-tuning.md).

## 6. Requirements, Failure Defense & Waves

- **요구사항 (`REQ-25`~`REQ-29`) 및 실패 방어 (`FAIL-16`~`FAIL-19`)**: [`quality/task-success-and-test-plan.md`](./quality/task-success-and-test-plan.md).
- **구현 Wave (`WAVE-9` 2순위, `WAVE-10` 후속)**: [`delivery/implementation-waves.md`](./delivery/implementation-waves.md).
- **결정 (`DEC-28`~`DEC-36`)**: [`reasoning/decision-log.md`](./reasoning/decision-log.md). 열린 질문 `OQ-09`~`OQ-13`은 2026-12-11 해소: [README](./README.md#4-열린-질문).
