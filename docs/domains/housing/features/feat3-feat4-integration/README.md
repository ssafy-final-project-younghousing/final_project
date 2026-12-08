# Feature 3·4 통합 · 계약 관리와 보증금 반환 AI 상담 (`feat3-feat4-integration`)

| 항목 | 내용 |
| :--- | :--- |
| **구분** | Domain Feature Integration (`domains/housing`) |
| **패키지 경로** | `docs/domains/housing/features/feat3-feat4-integration/` |
| **문서 상태** | `review` (2026-12-08 공통 규칙 `DEC-37`~`DEC-41` 확정 · 기능 문서는 `draft` · 미구현) |
| **최종 갱신일** | `2026-12-08` |
| **근거** | [`2026-12-08_developer-b-source-review.md`](./evidence/2026-12-08_developer-b-source-review.md) |

Feature 3(실제 계약 등록과 일정 관리)과 Feature 4(보증금 반환 관리와 AI 법률 상담)가 함께 쓰는 규칙, 전체 화면 지도, 10테이블 관계, MVP 전체 시나리오, 공용 원본 자료를 둔다. 기능 하나에만 해당하는 내용은 각 기능 패키지가 원본이다.

## 1. 핵심 진입점 (Primary Artifacts)

- **통합 PRD**: [`prd.md`](./prd.md)
- **통합 시각화 PRD**: [`prd.html`](./prd.html)
- **기능 패키지**: [`feat3-lease-schedule`](../feat3-lease-schedule/README.md), [`feat4-deposit-refund-ai`](../feat4-deposit-refund-ai/README.md)

## 2. 7대 근거 폴더 정본 지도

| 순서 | 디렉터리 | 담기는 정보 | 핵심 문서 | 상태 |
| :---: | :--- | :--- | :--- | :---: |
| 1 | [`reasoning/`](./reasoning/) | 기능 사이 결정 `DEC-37`~`DEC-41`, 남은 열린 질문 | [`decision-log.md`](./reasoning/decision-log.md) | `[x]` |
| 2 | [`evidence/`](./evidence/) | 개발자 B 원본 7건과 검토 기록 (Feature 3·4 공용) | [`2026-12-08_developer-b-source-review.md`](./evidence/2026-12-08_developer-b-source-review.md), [`baseline-and-metrics.md`](./evidence/baseline-and-metrics.md), 원본 [`raw/2026-12-07_developer-b-originals/`](./evidence/raw/2026-12-07_developer-b-originals/) | `[x]` |
| 3 | [`experience/`](./experience/) | 화면 지도 `B-01`~`B-10`, MVP 전체 시나리오 | [`screen-map-and-journey.md`](./experience/screen-map-and-journey.md) | `[x]` |
| 4 | [`contracts/`](./contracts/) | 공통 규칙(경로·키·멱등·단위·소유권), API 10개 카탈로그, 10테이블 관계 | [`api-and-data-contracts.md`](./contracts/api-and-data-contracts.md), [`erd-overview.md`](./contracts/erd-overview.md) | `[x]` |
| 5 | [`quality/`](./quality/) | 통합 요구사항 `REQ-30`~`REQ-31`, `FAIL-20` | [`task-success-and-test-plan.md`](./quality/task-success-and-test-plan.md) | `[x]` |
| 6 | [`delivery/`](./delivery/) | `WAVE-8`~`WAVE-10` 순서와 의존 | [`implementation-waves.md`](./delivery/implementation-waves.md) | `[x]` |
| 참고 | [`references/`](./references/) | 원본 자료, Feature 1·2 정본 링크 | [`context-and-links.md`](./references/context-and-links.md) | `[x]` |

체크표시는 설계 문서 작성 완료를 뜻한다. 구현은 `WAVE-8`부터 시작한다.

## 3. 확정한 공통 규칙 (2026-12-08)

| ID | 항목 | 결정 |
|---|---|---|
| `DEC-37` | 집 카드 키 | `home_id` (값은 `home_card.id`) |
| `DEC-38` | API 경로 | `/leases` 등, `/api` 접두사 없음 |
| `DEC-39` | 멱등 키 | 본문 `request_key` |
| `DEC-40` | 금액 단위 | 원 단위 정수 |
| `DEC-41` | 계약 소유자 확인 | Feature 1·2 정본: `auth_user_id` → `home_card.user_id`, 타인 리소스 `404` |

## 4. ID 범위

| 종류 | Feature 3 | Feature 4 | 통합 |
|---|---|---|---|
| 결정 | `DEC-21`~`DEC-27` | `DEC-28`~`DEC-36` | `DEC-37`~`DEC-41` |
| 요구사항 | `REQ-19`~`REQ-24` | `REQ-25`~`REQ-29` | `REQ-30`~`REQ-31` |
| 실패 방어 | `FAIL-13`~`FAIL-15` | `FAIL-16`~`FAIL-19` | `FAIL-20` |
| Wave | `WAVE-8`, `WAVE-10` | `WAVE-9`, `WAVE-10` | (순서만 모음) |
| 게이트 | 없음 | `G-5`, `G-6` | |
| 열린 질문 | `OQ-06`~`OQ-08` | `OQ-09`~`OQ-13` | `OQ-01`~`OQ-05` 해소 |

Feature 1·2(`DEC-01`~`DEC-20`, `REQ-01`~`REQ-18`, `FAIL-01`~`FAIL-12`, `WAVE-1`~`WAVE-7`, `G-1`~`G-4`)에 이어 붙였다.

## 재현과 검증

- HTML 시각화 재생성: `python3 docs/_scripts/prd-engine/prd-all-in-one-builder/scripts/render_prd_html.py --package-dir docs/domains/housing/features/feat3-feat4-integration --deck-json docs/domains/housing/features/feat3-feat4-integration/prd-deck.json`
- 패키지 검사: `python3 docs/_scripts/prd-engine/prd-all-in-one-builder/scripts/validate_feature_package.py docs/domains/housing/features/feat3-feat4-integration`
- 문서 점검: `python3 docs/_skills/docs-organizer/scripts/check_docs.py docs`
