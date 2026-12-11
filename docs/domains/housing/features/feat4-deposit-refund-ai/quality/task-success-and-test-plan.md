# Task Success & Test Plan · Feature 4 (`REQ-25` ~ `REQ-29`)

요구사항 ID는 Feature 3(`REQ-19`~`REQ-24`)에 이어 붙였다. 검증은 모두 미실행이다.

## MVP 완료 기준 (원본)

한 계약을 등록한 사용자가 부분 반환을 기록하고 근거가 있는 상담 결과까지 확인한다. Feature 4의 몫: 반환 입력, 잔액 계산, 추가 질문, 조건별 보호 범위와 회수 절차·출처 표시. **같은 입금을 재전송해도 잔액이 같고, 판단 자료가 부족한 사례에서는 필요한 질문이 나와야 한다.**

## 요구사항

| ID | 우선순위 | 요구사항 | API / 테이블 | 검증 방식 |
|---|---|---|---|---|
| `REQ-25` | P0 | 반환금 기록, 누적 반환액·미반환액 서버 계산, `Idempotency-Key` 멱등(처음 결과 재생/`409`), 미반환액 초과 `400` | `POST /api/leases/{leaseId}/refunds`, `refund` | unit + integration · 미실행 |
| `REQ-26` | P0 | 상담 시작: 계약·반환·입주 체크 자동 반영, 퇴거일·등기 권리·보증 가입 보완, 트랜잭션 밖 외부 호출 | `POST /api/leases/{leaseId}/consultations`, `consultation_case` | integration · 미실행 |
| `REQ-27` | P0 | 추가 질문: 빠진 사실만 하나씩, 답변 `facts` 반영·`revision` 증가, "모름" → 추가 확인 필요 | `POST /api/consultations/{caseId}/answers` | integration + AI 평가 · 미실행 |
| `REQ-28` | P0 | 상담 결과: 3종 판단, 사실·조건, 법령·판례, 회수 절차·준비 서류, 판례와의 차이. 원문 일치 인용만 표시, 결과와 인용 한 트랜잭션 저장 | `GET /api/consultations/{caseId}`, `ai_analysis`, `analysis_citation`, `source_chunk` | contract + AI 평가 · 미실행 |
| `REQ-29` | P1 | 법령·판례 RAG 적재(시행일·선고일·원문 링크)와 파인튜닝 평가(사건 단위 분리, 질문 누락·근거 없는 결론) | `source_chunk`, 법제처 API, AI Hub | 평가 세트 · 미실행 · `G-5`/`G-6` |

## 실패 방어

| ID | 실패 | 위험 | 방어 | 결정 |
|---|---|---|---|---|
| `FAIL-16` | 반환금 중복 기록 | 같은 입금이 두 번 쌓여 미반환액이 줄어듦 | `UNIQUE(lease_id, request_key)`(헤더 값 저장), 같은 본문은 처음 결과 재생 | `DEC-29` |
| `FAIL-17` | 외부 API·AI 지연·장애 | DB 트랜잭션이 길게 잡히거나 입력이 롤백됨 | 입력 확정 후 트랜잭션 종료, 그 뒤 호출. 결과는 별도 트랜잭션 저장 | `DEC-30` |
| `FAIL-18` | 근거 없는 인용 | 없는 조문·판례를 근거로 표시 | 인용을 `source_chunk.content` 원문과 대조, 일치할 때만 표시 | `DEC-32` |
| `FAIL-19` | 사실 부족에도 단정 | 확인 안 된 사실로 "청구 가능" 안내 | 추가 질문, "모름"은 "추가 확인 필요"로 남김, 법적 확정 판단 미제공 | `DEC-31`, `DEC-34` |
