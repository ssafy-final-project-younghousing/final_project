# Feature 4 화면 정의서 (`B-07` ~ `B-10`)

| 항목 | 내용 |
|---|---|
| 상태 | `draft` |
| 버전 | `0.1.0` |
| 갱신일 | `2026-12-08` |
| 근거 | 원본 [`03-screen-definition.html`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/03-screen-definition.html), [원본 검토 기록](../../feat3-feat4-integration/evidence/2026-12-08_developer-b-source-review.md) |

화면 번호는 개발자 B 원본의 `B-xx`를 그대로 쓴다. 출발점인 `B-03` 내 계약 상세와 `B-01`~`B-06`은 [Feature 3 화면 정의서](../../feat3-lease-schedule/experience/screen-definition.md)에 있다. 예시 값은 보증금 4,800만 원 중 4,000만 원을 받아 800만 원이 남은 경우다.

## 화면 지도

| 화면 | API | API 근거 | 우선순위 |
|---|---|---|---|
| `B-07` 반환금 기록 | `POST /api/leases/{leaseId}/refunds` | 기능서 명세 | 2순위 · MVP |
| `B-08` 상담 시작 | `POST /api/leases/{leaseId}/consultations` | 기능서 명세 | 2순위 · MVP |
| `B-09` 추가 질문 | `POST /api/consultations/{caseId}/answers` | 연결 제안 | 2순위 · MVP |
| `B-10` 상담 결과 | `GET /api/consultations/{caseId}` | 연결 제안 | 2순위 · MVP |

## 화면별 정의

### `B-07` 반환금 기록

| 구분 | 내용 |
|---|---|
| 목적 | 입금일·금액을 기록하고 미반환액을 확인한다. |
| 입력 | `paidOn` (예: 2026-12-20), `amount` 원 (예: 40,000,000), `Idempotency-Key` 헤더 (숨김 · 화면에서 UUID 생성) |
| 표시 | 미반환액 8,000,000원 |
| API | `POST /api/leases/{leaseId}/refunds` → `201 · refundId, totalRefunded, remaining` |
| 규칙 | 48,000,000 − 40,000,000 = `remaining` 8,000,000 (`DEC-28`). 같은 키·본문 재전송 → `201` + 처음 결과, 다른 본문 → `409` (`DEC-29`, `DEC-43`). 미반환액보다 큰 금액은 `400 REFUND_EXCEEDS_REMAINING`. |
| 이동 | 미반환액 확인 → `B-03`, 상담 → `B-08` |

### `B-08` 상담 시작

| 구분 | 내용 |
|---|---|
| 목적 | 저장된 계약·반환·입주 체크를 불러오고, 퇴거일·등기 권리·보증 가입만 보완한다. |
| 표시 | 미반환액 800만 원, 전입·확정일자 (`B-04`에서 불러옴) |
| 입력 | `facts.퇴거일` 날짜 (예: 2026-12-31), `facts.전입·확정일자` 자동, `facts.등기 권리` 선택 또는 모름, `facts.보증 가입` 선택 또는 모름 |
| API | `POST /api/leases/{leaseId}/consultations` → `201 · caseId, status` + 첫 `question`(정보 부족) 또는 `status=ANALYZING`(분석 시작) |
| 규칙 | 입력을 확정해 DB 트랜잭션을 끝낸 뒤 법제처 API·AI 호출 (`DEC-30`). 빠진 사실 질문은 바로 돌려주고, 분석은 비동기로 돌린 뒤 `GET`으로 폴링한다 (`DEC-47`). |
| 이동 | 정보 부족 → `B-09`, 완료 → `B-10` |

### `B-09` 추가 질문

| 구분 | 내용 |
|---|---|
| 목적 | 결론에 꼭 필요한데 빠진 사실만 하나씩 묻는다. |
| 표시 | 질문 (예: 선순위 근저당 설정일은?), 확인 자료 (예: 등기사항증명서) |
| 입력 | `questionId` (숨김), `value` 또는 `unknown=true`("모름") |
| API | `POST /api/consultations/{caseId}/answers` → `200` 다음 질문 또는 `result` |
| 규칙 | 답변은 상담 사건 `facts`에 반영, `revision` 증가. "모름"이면 해당 조건은 "추가 확인 필요"로 남김 (`DEC-34`). |
| 이동 | 다음 질문 → `B-09`, 완료 → `B-10` |

### `B-10` 상담 결과

| 구분 | 내용 |
|---|---|
| 목적 | 판단 결과를 근거와 함께 보여 준다. |
| 표시 | 판단 (예: 추가 확인 필요), 미반환액 800만 원, 근거 (예: 주택임대차보호법 조문), 다음 행동 (예: 등기사항증명서 확인) |
| API | `GET /api/consultations/{caseId}` → `200 · status, result, citations` |
| 규칙 | 표시 항목: 미반환액 · 판단 결과 · 판단에 쓴 사실과 조건 · 관련 법령·판례 · 회수 절차와 준비 서류 · 판례와의 차이. 인용 조문·판례가 검색된 원문과 일치할 때만 표시 (`DEC-32`). |
| 이동 | 원문 → 근거 원문, 돌아가기 → `B-03` |

## 상담 결과 예시 (설계요약 원본)

> 미반환 잔액: 800만 원 / 배당을 통한 회수 예상액: 산정 보류
> 선순위 권리와 배당 재원이 확인되지 않았다면 필요한 자료를 먼저 알려 준다. 보증 가입이 확인되면 해당 기관의 청구 절차와 준비 서류를 안내한다.
