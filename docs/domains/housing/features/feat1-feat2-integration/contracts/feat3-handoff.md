# Feature 3 전달 데이터 계약 · HousingContext v1.1.0

| 항목 | 내용 |
|---|---|
| 상태 | `review` (설계 채택 · F3 제공/소비 코드 미구현) |
| 버전 | `1.1.0` |
| 갱신일 | `2026-12-08` |
| 근거 | [API 계약 정본](api-and-data-contracts.md), [17테이블 ERD 정본](mvp-erd.md) |

## 목적과 책임 경계

Feature 3(실제 계약 등록과 일정 관리)이 계약 전환을 시작할 때 Feature 1·2에서 검토한 집, 건물 요약, 월 지출 스냅샷, 정책·공고 참조를 안전하게 이어받도록 최소 참조 envelope를 정의한다. `v1.0.0`과 하위 호환을 유지하며 선택적 참조 필드만 확장한다.

```json
{
  "schemaVersion": "1.1.0",
  "generatedAt": "2026-12-08T03:00:00Z",
  "expiresAt": "2026-12-08T03:15:00Z",
  "homeCardRef": {
    "homeCardId": 42,
    "buildingLedgerId": 108,
    "expenseAnalysisId": 315,
    "asOf": "2026-12-08T02:00:00Z",
    "status": "NORMAL"
  },
  "policyRefs": [
    { "policyId": 11, "policyVersionId": 18, "asOf": "2026-12-08T01:30:00Z", "status": "REVIEW_REQUIRED" }
  ],
  "housingNoticeRefs": [
    { "noticeId": 204, "noticeKind": "RENTAL", "pblancId": "2026000123", "asOf": "2026-12-08T01:00:00Z" }
  ]
}
```

## 전달·재검증 규칙

1. **SPA State 최소 전달**: 사용자가 "이 집으로 계약 등록"을 눌렀을 때만 같은 origin SPA navigation state로 전달한다. URL query, `localStorage`, 공개 링크에 저장하지 않는다.
2. **모듈러 모놀리스 내 In-Process 서버 재검증 필수**: F3 백엔드는 동일 Spring Boot 애플리케이션 내부의 F1/F2 공개 Java 포트(`HomeCardQueryPort`, `PolicyVersionQueryPort`, `NoticeQueryPort`)를 호출해 `auth_user_id` 기반 소유권과 고정 `policyVersionId`를 직접 재검증한다(`active_version_id`가 바뀌어도 몰래 대체하지 않으며, 불필요한 self-HTTP 왕복을 발생시키지 않는다).
3. **비전달 정보(Privacy Boundary)**: 정확 소득(원 단위), 주민등록번호, `user_profile` 원본, 카카오 좌표`(x, y)`, `ai_analysis_log` 대화 원문은 절대 전달하지 않는다.
4. **장애 격리**: F3 장애·만료(`expiresAt` 15분 초과)·미지원 스키마는 F1/F2 저장 데이터를 롤백하지 않으며 F3 단독 입력 화면으로 안전하게 전환한다.

| 오류 코드 | 처리 |
|---|---|
| `UNSUPPORTED_SCHEMA` / `INVALID_CONTEXT` | 새 계약 입력 화면 진입 |
| `CONTEXT_EXPIRED` | 최신 F1/F2 화면에서 참조 재선택 안내 |
| `401 AUTH_REQUIRED` | 로그인 후 재시도 |
| `404 HOME_CARD_NOT_FOUND` | 해당 참조 제거(타인 존재 여부 비노출) |
| `404 POLICY_VERSION_NOT_FOUND` / `410 POLICY_VERSION_UNAVAILABLE` | 해당 정책 버전 재선택 안내 |
| `F3_UNAVAILABLE` | F1/F2 화면 및 데이터 보존 |
