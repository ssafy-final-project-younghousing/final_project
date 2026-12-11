# Feature 4 · 보증금 반환 관리와 AI 법률 상담 (`feat4-deposit-refund-ai`)

| 항목 | 내용 |
| :--- | :--- |
| **구분** | Domain Feature (`domains/housing`) |
| **패키지 경로** | `docs/domains/housing/features/feat4-deposit-refund-ai/` |
| **문서 상태** | `draft` (2026-12-07 개발자 B 원본 설계안을 패키지 형식으로 정리 · 팀 합의 전 · 미구현) |
| **최종 갱신일** | `2026-12-08` |
| **근거** | [`2026-12-08_developer-b-source-review.md`](../feat3-feat4-integration/evidence/2026-12-08_developer-b-source-review.md) (Feature 3·4 통합 패키지) |

기획서 기준: 반환받은 금액을 기록하면 남은 보증금을 계산하고 중복 기록을 방지한다. AI는 반환 요청, 보증기관 청구, 분쟁조정 등 상황에 맞는 절차와 필요 서류를 안내한다. 계약 내용·전입신고·확정일자·등기부 권리관계·반환 보증 가입 여부를 바탕으로 AI가 법령과 공식 자료를 찾아 예상 보호 범위와 추가 확인 사항을 설명한다. 법적 확정 판단은 제공하지 않는다.

## 1. 핵심 진입점 (Primary Artifacts)

- **Feature 4 PRD**: [`prd.md`](./prd.md)
- **Feature 4 시각화 PRD**: [`prd.html`](./prd.html)
- **짝 기능 (계약 등록과 일정 관리)**: [`../feat3-lease-schedule/README.md`](../feat3-lease-schedule/README.md)
- **Feature 3·4 통합 (공통 규칙 · 화면 지도 · 10테이블 · 원본 자료)**: [`../feat3-feat4-integration/README.md`](../feat3-feat4-integration/README.md)

## 2. 하위 근거 문서 지도

| 순서 | 디렉터리 | 핵심 문서 | 상태 |
| :---: | :--- | :--- | :---: |
| 1 | [`reasoning/`](./reasoning/) | [`decision-log.md`](./reasoning/decision-log.md) (`DEC-28`~`DEC-36`) | `[x]` |
| 2 | [`evidence/`](./evidence/) | [`baseline-and-metrics.md`](./evidence/baseline-and-metrics.md) (외부 데이터 출처·게이트 `G-5`·`G-6`) | `[x]` |
| 3 | [`experience/`](./experience/) | [`screen-definition.md`](./experience/screen-definition.md) (`B-07`~`B-10`), [`user-workflow.md`](./experience/user-workflow.md) | `[x]` |
| 4 | [`contracts/`](./contracts/) | [`api-and-data-contracts.md`](./contracts/api-and-data-contracts.md) (내부 API 4개 + 법제처), [`consultation-erd.md`](./contracts/consultation-erd.md) (테이블 5개), [`ai-rag-and-tuning.md`](./contracts/ai-rag-and-tuning.md) | `[x]` |
| 5 | [`quality/`](./quality/) | [`task-success-and-test-plan.md`](./quality/task-success-and-test-plan.md) (`REQ-25`~`REQ-29`) | `[x]` |
| 6 | [`delivery/`](./delivery/) | [`implementation-waves.md`](./delivery/implementation-waves.md) (`WAVE-9`, `WAVE-10`) | `[x]` |
| 참고 | [`references/`](./references/) | [`context-and-links.md`](./references/context-and-links.md) | `[x]` |

체크표시는 설계 문서 작성 완료를 뜻한다. 원본은 개발자 B의 구현 전 설계안이다. 공통 규칙(`DEC-37`~`DEC-41`)은 확정했고 기능 결정(`DEC-28`~`DEC-36`)은 초안이며, 구현은 아직이다. 원본 7건은 통합 패키지의 [`evidence/raw/`](../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/)에 보관한다.

## 3. 범위와 우선순위

| ID | 기능 | 화면 | 우선순위 |
|---|---|---|---|
| `F4-FEAT-01` | 반환금 기록과 미반환액 | `B-07` | 2순위 · MVP |
| `F4-FEAT-02` | 상담 시작 (저장된 사실 불러오기 + 보완) | `B-08` | 2순위 · MVP |
| `F4-FEAT-03` | 추가 질문 | `B-09` | 2순위 · MVP |
| `F4-FEAT-04` | 법령·판례 RAG와 출처 확인 | (`B-10` 근거) | 2순위 · MVP |
| `F4-FEAT-05` | 상담 결과 (3종 판단·회수 절차·근거) | `B-10` | 2순위 · MVP |
| `F4-FEAT-06` | 상담 모델 파인튜닝과 효과 검증 | (화면 없음) | 3순위 · 후속 |

## 4. 열린 질문

Feature 3과 공용이던 `OQ-01`~`OQ-05`는 2026-12-08 확정했다: 집 카드 키 `home_id`(`DEC-37`), 경로(`DEC-38`), 멱등 키(`DEC-39`), 금액 원 단위(`DEC-40`), 소유권은 Feature 1·2 정본(`DEC-41`). 이 중 경로와 멱등 키는 2026-12-11 `/api` 접두사(`DEC-42`)와 `Idempotency-Key` 헤더(`DEC-43`)로 대체되었다. 상세는 [통합 결정 로그](../feat3-feat4-integration/reasoning/decision-log.md). 아래 Feature 4 질문도 2026-12-11 모두 해소했다.

| ID | 질문 | 해소 (2026-12-11) |
|---|---|---|
| `OQ-09` | 반환 누계가 보증금을 넘는 입력을 막을까? 계약 행을 잠글까? | `400 REFUND_EXCEEDS_REMAINING`, 계약 행 `SELECT … FOR UPDATE` 후 검증 |
| `OQ-10` | `consultation_case.status`, `ai_analysis.model_version` 컬럼을 추가할까? | 추가 (+ `failure_code`, `source_chunk.source_type`·`title`) — [ERD 0.2.0](./contracts/consultation-erd.md) |
| `OQ-11` | 상담 API 동기/비동기 | 질문은 동기, 분석은 비동기 + `GET` 폴링 (`DEC-47`) |
| `OQ-12` | Feature 1·2의 AI 가드레일을 상담에도 적용할까? | 사실·금액만 전달(실명·주소·계좌 제외), 분석 시작 요청 사용자당 분당 10회, 원문 일치 인용만 |
| `OQ-13` | `source_chunk` 검색 색인 저장소 | MySQL `source_chunk`가 원본, 임베딩은 Chroma 별도 컬렉션 `deposit_legal_chunks` |

## 5. 다른 기능과의 접점

- **Feature 3 → 4**: `B-03` 내 계약 상세에서 들어온다. `leaseId`를 유지해 주소·보증금을 다시 묻지 않고, 현재 보증금(`lease_version` 최대 `version_no`)과 입주 체크(`move_in_check`)를 상담 `facts`에 자동 반영한다. 미반환액은 Feature 3 상세 화면에도 표시된다.
- **Feature 2와의 비교**: Feature 2의 AI Q&A도 원문 인용을 쓰지만 대상(정책·공고)과 저장소가 다르다. Chroma 인스턴스는 같이 쓰되 컬렉션은 분리한다(`OQ-13` 해소).
