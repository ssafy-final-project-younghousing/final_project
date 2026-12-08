# Decision Log · Feature 2 (`feat2-housing-support`)

| ID | 주제 | 채택 결정 | 통합 ID | 상태 |
|---|---|---|---|---|
| `DEC-04` | 3소스 분리 모델 | 복지로 지자체(`15108347`)·중앙(`15090532`)은 `policy*` 계열로, 마이홈(`15108420`)은 공고 모델 `housing_notice`로 분리 수용한다. | `DEC-04` | 채택 · 복지로 검증 / 마이홈 `G-2` |
| `DEC-05` | 선택 프로필·3상태·고시표 | 정확 소득 미저장, `median_income_reference` 고시표 제공, 자유 텍스트·마이홈 공고는 `REVIEW_REQUIRED` 보수 표시. | `DEC-05` | 채택 · 실응답 반영 |
| `DEC-08` | 지원금 자동 차감 보류 | 구조화된 월 지원액 필드가 없으므로 임의 차감 API를 제공하지 않는다. | `DEC-08` | 채택 · 실응답 검증 |
| `DEC-18` | Outbox + Chroma + 단조 CAS | `outbox_event(SKIP LOCKED + 5m 회수)` → Chroma 색인 → 자동규칙 `DONE` 후 단조 `active_version_no` CAS 전환 및 `RETIRE_INDEX` 발행. | `DEC-18` | 채택 · 미구현 |
| `DEC-20` | AI 원문 인용·버전 격리 | Chroma `target_id == targetVersionId` 하드 필터 기반 인용·서식 링크 반환(공고는 API 메타데이터 범위 고지 명시). | `DEC-20` | 채택 · 미구현 |
