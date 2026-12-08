# 개발자 B 기능 3·4 원본 설계 자료 검토 (2026-12-08)

| 항목 | 값 |
|---|---|
| 방법 | 원본 문서 직접 읽기 (PDF 3건, HTML 4건) |
| 최고 등급 | B (팀 내부 설계안. 법제처·AI Hub 공식 명세는 원본이 링크만 인용, 이 검토에서 직접 열지 않음) |
| 범위 | Feature 3 계약·일정 관리, Feature 4 보증금 반환 AI 상담의 API·화면·워크플로우·ERD·AI 계획 |
| 용도 | [Feature 3 PRD](../../feat3-lease-schedule/prd.md), [Feature 4 PRD](../../feat4-deposit-refund-ai/prd.md)와 두 패키지의 결정 로그·계약 문서 |
| 원본 보관 | [`raw/2026-12-07_developer-b-originals/`](raw/2026-12-07_developer-b-originals/) (받은 그대로, 파일 이름만 영문으로 바꿈) |

## 원본 목록과 기준 우선순위

같은 내용이 여러 파일에 있으면 **가장 늦게 만든 HTML 3종(17:52)을 기준**으로 삼고, 초기기능서와 다르면 초기기능서를 근거로 표시한다. 설계요약 PDF는 이전 안이라 차이만 기록한다.

| 파일 (보관 이름) | 원래 이름 | 만든 시각 (파일 기준) | 내용 | 기준 여부 |
|---|---|---|---|---|
| [`00-project-plan-one-page.pdf`](raw/2026-12-07_developer-b-originals/00-project-plan-one-page.pdf) | 청년_주거_안심_AI_비서_기획서_최종_1페이지222.pdf | 2026-12-07 15:42 | 프로젝트 전체 1쪽 기획서 (기능 1~4) | 기능 문장 기준 |
| [`01-initial-feature-spec.pdf`](raw/2026-12-07_developer-b-originals/01-initial-feature-spec.pdf) | final_project_초기기능서.pdf | 2026-12-07 15:42 | 개발자 B 초기기능서: API 4개, 법제처 API, AI 계획, 트랜잭션, 화면 흐름, 우선순위, ERD | **명세 기준** |
| [`02-feature-spec-draft.html`](raw/2026-12-07_developer-b-originals/02-feature-spec-draft.html) | 청년주거_기능서_초안 (1).html | 2026-12-07 15:44 | 기능서 웹판: API 5개(삭제 제안 포함), 외부 API, RAG·파인튜닝 데이터 링크, 우선순위 | 데이터 출처 기준 |
| [`03-screen-definition.html`](raw/2026-12-07_developer-b-originals/03-screen-definition.html) | 01_화면정의서 (1).html | 2026-12-07 17:52 | 화면 10개(`B-01`~`B-10`)와 화면별 API 10개 | **화면 기준** |
| [`04-user-workflow.html`](raw/2026-12-07_developer-b-originals/04-user-workflow.html) | 02_사용자_워크플로우 (1).html | 2026-12-07 17:52 | 흐름, AI 처리 순서, 대표 시나리오, 트랜잭션 | **흐름 기준** |
| [`05-mysql-erd.html`](raw/2026-12-07_developer-b-originals/05-mysql-erd.html) | 03_MySQL_ERD (1).html | 2026-12-07 17:52 | 10개 테이블 논리 ERD, 보완 컬럼 2개, 제약 | **ERD 기준** |
| [`06-design-summary-earlier.pdf`](raw/2026-12-07_developer-b-originals/06-design-summary-earlier.pdf) | 청년주거_AI비서_설계요약.pdf | 2026-12-07 13:57 | 3쪽 설계 요약 (이전 화면 번호·ERD) | 참고 (이전 안) |

## 질의와 결과

| 질의·대상 | 관찰 | 등급 | 출처 |
|---|---|---|---|
| 기획서의 기능 3 문장 | 관심 주택에서 계약 등록 시 주소 자동 입력, 보증금·월세·시작일·만료일 저장, 갱신 시 이전 계약 확인, 전입신고·확정일자 체크, 만료일 변경 시 미발송 알림 취소 후 새 일정 등록, 중복·동시 수정 방어 | B | `00` |
| 기획서의 기능 4 문장 | 반환 금액 기록 → 남은 보증금 계산·중복 방지, 반환 요청·보증기관 청구·분쟁조정 절차와 서류 안내, 계약·전입·확정일자·등기 권리·반환보증 가입 여부로 예상 보호 범위 설명, **법적 확정 판단은 제공하지 않음** | B | `00` |
| 내부 API (기능서 명세) | `POST /leases`, `POST /leases/{id}/versions`, `POST /leases/{id}/refunds`, `POST /leases/{id}/consultations` 4개. 금액은 원 단위 정수, 날짜 `YYYY-MM-DD` | B | `01` |
| 내부 API (화면 연결 제안) | `GET /homes/{id}/leases`, `GET /leases/{id}`, `PUT /leases/{id}/checks/{type}`, `DELETE /leases/{id}`, `POST /consultations/{id}/answers`, `GET /consultations/{id}` 6개 | B | `03` |
| 공통 오류 | `400` 입력값, `404` 계약 없음, `409` 버전 충돌 또는 같은 요청 키에 다른 본문 | B | `01`, `03` |
| 반환금 검증 예시 | 48,000,000 − 40,000,000 = remaining 8,000,000. 같은 `request_key`·본문 재전송은 `200` + 기존 결과 | B | `01` |
| 외부 API (법제처) | `GET /DRF/lawSearch.do` (`target=lsHistory`, `type=HTML`, `query`), `GET /DRF/lawService.do` (`target=eflawjosub`, `type=JSON`, `MST`, `efYd`, `JO` 6자리). 호스트 `www.law.go.kr`, 인증값 `OC`는 서버 관리 | B | `01`, `02` |
| RAG 출처 후보 | 법령 본문·조항호목, 판례 목록·본문(법제처 가이드), HUG 보증이행 절차 안내 페이지 | B | `02` |
| 파인튜닝 데이터 후보 | AI Hub `71723`(상황에 따른 판례 데이터), `580`(법률·규정 텍스트 분석, 임대차계약 666건). 보증금 사례 수는 파일 확인 후 집계 | B | `02`, `06` |
| 모델 후보 | Qwen3-8B, QLoRA 4비트, 입력 2,048~4,096 토큰, 배치 1부터, RTX 5060 Ti 16GB 기준 | B | `01` |
| AI 판단 결과 | 청구 가능 / 청구가 어려움 / 추가 확인 필요 3종 | B | `01`, `04` |
| ERD | `home`(F1 소유) → `lease` → `lease_version`. `move_in_check`·`refund`·`consultation_case`는 `lease_id`, `reminder`는 `lease_version_id`, `ai_analysis`는 `case_id`+`lease_version_id`, `analysis_citation`은 `analysis_id`+`chunk_id`. 보완 컬럼 `lease.deleted_at`, `source_chunk.content` | B | `01`, `05` |
| 우선순위 | 1순위 MVP 계약(집 카드 연결·등록·상세·입주 체크), 2순위 MVP 상담(반환·잔액·추가 질문·보호 범위·회수 절차·출처), 3순위 후속(갱신 이력·알림) | B | `01`, `02`, `03` |

## 원본 사이의 차이 (이전 안 → 기준 안)

| 항목 | 설계요약 PDF (`06`, 이전 안) | 기준 안 (`01`·`03`·`05`) | 정리 결과 |
|---|---|---|---|
| 화면 수와 번호 | 9개. `B-04` 갱신·삭제, `B-05` 권리 확인, `B-06` 반환금, `B-07` 상담, `B-08` 추가 질문, `B-09` 결과 | 10개. `B-04` 입주 체크, `B-05` 갱신, `B-06` 삭제, `B-07` 반환금, `B-08` 상담, `B-09` 추가 질문, `B-10` 결과 | 기준 안 사용 |
| 입주 체크 API | `PUT /leases/{id}/move-in-check` (권리 정보 저장) | `PUT /leases/{id}/checks/{type}` (항목 하나가 한 행) | 기준 안 사용 |
| `move_in_check` | 계약당 0..1행, `move_in_date`, `fixed_date`, `rights`, `guarantee_status` | 계약당 N행, `check_type`, `confirmed_date`. 등기 권리·보증 가입은 상담 `facts`로 이동 | 기준 안 사용 |
| `consultation_case` | FK `version_id`, `facts_snapshot`, `remaining_snapshot`, `status` | FK `lease_id`, `revision`, `facts`. 스냅샷은 `ai_analysis.input_snapshot` | 기준 안 사용. `status` 컬럼 필요 여부는 열린 질문 |
| `ai_analysis` | `result`, `model_version` | `case_revision`, `input_snapshot`, `result`, FK `lease_version_id` | 기준 안 사용. `model_version` 추가 여부는 열린 질문 |
| `source_chunk` | `source_type`, `reference`, `effective_date`, `content` | `source_version`, `locator`, `source_url`, `content`(보완) | 기준 안 사용 |
| `reminder` | `scheduled_at` | `due_at` | 기준 안 사용 |
| 반환금 잔액 검증 | "계약 행을 잠근 뒤 잔액을 검증" | 잠금 언급 없음. `(lease_id, request_key)` 고유로 중복만 방지 | 열린 질문 (과다 반환 입력 처리) |
| 3순위 범위 | 갱신 이력·알림 + **모델 튜닝 효과 검증** | 갱신 이력·알림 | 튜닝 효과 검증은 Feature 4 후속 Wave에 둠 |

## Feature 1·2 정본과 어긋나는 점

원본은 Feature 1·2 통합 정본(2026-12-08)보다 먼저 쓰여서 아래가 맞지 않는다. 결정하지 않고 두 패키지의 열린 질문으로 넘긴다.

| 항목 | 원본 (개발자 B) | Feature 1·2 정본 | 출처 |
|---|---|---|---|
| 집 카드 테이블 | `home.home_id` | `home_card.id` (`user_id`, `deposit_manwon` 등) | [`mvp-erd.md`](../../feat1-feat2-integration/contracts/mvp-erd.md) |
| API 경로 접두사 | `/leases`, `/homes/{id}/leases` | `/api/...` (`/api/home-cards` 등) | [`api-and-data-contracts.md`](../../feat1-feat2-integration/contracts/api-and-data-contracts.md) |
| 멱등 키 | 본문 `request_key` (반환금만) | 헤더 `Idempotency-Key` + `request_hash` | 같은 문서 |
| 금액 단위 | 원 단위 정수 (`bigint`) | 집 카드 금액은 만원 단위 (`*_manwon`) | [`mvp-erd.md`](../../feat1-feat2-integration/contracts/mvp-erd.md) |
| 소유권 확인 | 컬럼 없음 (설계요약에 "본인 계약 확인"만 언급) | `auth_user_id` 기반, 타인 리소스는 `404` | [`feat3-handoff.md`](../../feat1-feat2-integration/contracts/feat3-handoff.md) |
| 계약 전환 진입 | 집 카드에서 `home_id`로 진입 | `HousingContext v1.1.0` SPA state 전달 + 서버 재검증 | 같은 문서 |
| AI 기록 테이블 | `ai_analysis` (상담 결과) | `ai_analysis_log` (F1·F2 AI 호출 기록) | [`mvp-erd.md`](../../feat1-feat2-integration/contracts/mvp-erd.md) |

## 확인한 것

- 7개 원본 모두 서비스키, 인증값 `OC`, 개인정보가 들어 있지 않다.
- 기준 안 3종(`03`·`04`·`05`)의 API·테이블·예시 금액(4,800만 원 중 4,000만 원 반환, 미반환 800만 원)은 서로 일치한다.

## 확인하지 못한 것

- 법제처 `lawSearch.do`·`lawService.do`의 실제 응답 필드와 `OC` 발급 조건 (원본은 공식 가이드 링크만 인용) → 게이트 `G-5`
- AI Hub `71723`·`580`의 이용 조건과 보증금 관련 사례 수 → 게이트 `G-6`
- HUG 보증이행 절차 페이지의 현재 내용

## 이 조사가 바꾼 것

- 두 기능을 [`feat3-lease-schedule`](../../feat3-lease-schedule/README.md), [`feat4-deposit-refund-ai`](../../feat4-deposit-refund-ai/README.md) 패키지로 나누고, 결정 `DEC-21`~`DEC-36`, 요구사항 `REQ-19`~`REQ-29`, 실패 방어 `FAIL-13`~`FAIL-19`, Wave `WAVE-8`~`WAVE-10`, 게이트 `G-5`·`G-6`을 Feature 1·2와 겹치지 않게 이어서 붙였다.

## 후속 확인

- 위 "Feature 1·2 정본과 어긋나는 점" 7개를 팀이 합의하면 결정 로그에 새 ID로 추가한다.
- `G-5`, `G-6` 확인 결과는 각 패키지 `evidence/`에 날짜 파일로 추가한다.

---

이 파일은 수정하지 않고 새 파일을 추가합니다. 틀린 내용이 있으면 맨 위에 `> **정정 (YYYY-MM-DD):** ...` 배너만 추가하고, 새 근거는 새 파일에 적습니다.
