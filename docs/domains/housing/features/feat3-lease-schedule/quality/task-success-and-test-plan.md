# Task Success & Test Plan · Feature 3 (`REQ-19` ~ `REQ-24`)

요구사항 ID는 Feature 1·2(`REQ-01`~`REQ-18`)에 이어 붙였다. 검증은 모두 미실행이다.

## MVP 완료 기준 (원본)

한 계약을 등록한 사용자가 부분 반환을 기록하고 근거가 있는 상담 결과까지 확인하는 것이 MVP다. Feature 3의 몫은 **저장 후 다시 열어도 보증금·기간·확인 날짜가 유지되는 것**이다. 상담이 이 값을 쓰므로 먼저 구현한다.

## 요구사항

| ID | 우선순위 | 요구사항 | API / 테이블 | 검증 방식 |
|---|---|---|---|---|
| `REQ-19` | P0 | 집 카드별 계약 조회와 등록/상세 분기 | `GET /api/homes/{homeCardId}/leases`, `lease` | integration · 미실행 |
| `REQ-20` | P0 | 계약 등록: 계약 + 첫 이력 한 트랜잭션, 종료일 < 시작일 `400` | `POST /api/leases`, `lease`, `lease_version` | unit + integration · 미실행 |
| `REQ-21` | P0 | 계약 상세: 현재 조건·이력·입주 체크·반환 내역·미반환액·`revision`, 재조회 시 값 유지 | `GET /api/leases/{leaseId}` | integration + E2E · 미실행 |
| `REQ-22` | P0 | 입주 체크 저장(항목 하나가 한 행)과 상담 `facts` 자동 반영 | `PUT /api/leases/{leaseId}/checks/{checkType}`, `move_in_check` | integration · 미실행 |
| `REQ-23` | P0 | 계약 논리 삭제 + 대기 알림 취소, 목록에서 숨김 | `DELETE /api/leases/{leaseId}`, `lease.deleted_at`, `reminder` | integration · 미실행 |
| `REQ-24` | P2 | 계약 갱신: `revision` 확인, 새 이력 + 알림 취소·등록 한 트랜잭션, 불일치 `409` | `POST /api/leases/{leaseId}/versions`, `lease_version`, `reminder` | integration + 동시성 · 미실행 |

## 실패 방어

| ID | 실패 | 위험 | 방어 | 결정 |
|---|---|---|---|---|
| `FAIL-13` | 동시 수정 덮어쓰기 | 나중 요청이 먼저 반영된 갱신을 지움 | `revision` 조건부 `UPDATE`, 영향 0행이면 `409` → 재조회 | `DEC-22` |
| `FAIL-14` | 갱신 중 알림 불일치 | 옛 만료일 알림이 발송되거나 새 알림이 빠짐 | 새 이력·알림 취소·알림 등록을 한 트랜잭션으로 | `DEC-26` |
| `FAIL-15` | 삭제된 계약의 알림 발송 | 숨긴 계약에 알림이 감 | 논리 삭제와 대기 알림 취소를 한 트랜잭션으로. 발송 직전 계약 상태 재확인은 **제안** | `DEC-23` |
