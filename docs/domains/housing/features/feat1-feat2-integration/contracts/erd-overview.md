# Feature 1·2 ERD 개요 — 테이블별 역할 요약

> 이 문서는 "이 테이블이 뭐 하는 테이블인지"를 빠르게 훑어보기 위한 요약본입니다.
> 상세 DDL은 `mvp-erd.md`, 한글 컬럼 전체 매핑은 `korean-mapping.md`, FK 없는 관계의 근거는 `non-fk-relations.md`를 참고하세요.
> Workbench 모델 파일: `docs/1차-상담-자료/erd/feature_all.mwb` (최신본, FK 20개·레이어 6개로 정리 완료).

## 공통 마스터 · 배치 (3개)

| 테이블 | 역할 |
|---|---|
| `legal_dong` | 법정동 코드 ↔ 주소명 ↔ 좌표 변환용 참조 테이블. 공공데이터 주소 표기 오차를 흡수하기 위해 FK 없이 둠. |
| `ingest_run` | 외부 공공 API(실거래가, 공고 등) 수집 배치 1회 실행 기록. 몇 건 가져왔는지, 성공/실패 상태 추적. |
| `median_income_reference` | 연도·가구원수별 기준중위소득 고시표. 정책 자격요건(중위소득 150% 이하 등) 판정 시 참고. |

## Feature 1 · 시세 · 지출 (5개)

| 테이블 | 역할 |
|---|---|
| `building_ledger` | 건축물대장 원자료(공공데이터). 건물 면적, 세대수, 준공일 등. |
| `home_card` | 사용자가 등록한 "내 집/관심 매물" 카드. 주소, 임대 유형, 보증금/월세를 담음. |
| `rent_transaction` | 실거래가 원자료(국토부 공공데이터). 지역별 전월세 실거래 내역. |
| `rent_stat` | `rent_transaction`을 지역·면적·기간 단위로 집계한 통계(중앙값, 사분위 등) — 시세 비교용. |
| `expense_analysis` | `home_card` 기준으로 월 지출(월세+관리비+대출상환액)을 계산한 분석 결과. |

**PK/FK 설계 요점**: `home_card.building_ledger_id → building_ledger.id`, `expense_analysis.home_card_id → home_card.id`만 물리 FK. 원자료(`rent_transaction`/`rent_stat`)는 `ingest_run_id`로 "어느 배치가 수집했는지"만 FK로 연결하고, 지역 매칭은 `legal_dong`과 비-FK로 처리(허용오차 때문).

## Feature 2 · 정책 · 공고 (6개)

| 테이블 | 역할 |
|---|---|
| `user_profile` | 정책 매칭에 쓰이는 사용자 속성(나이, 지역, 소득, 가구유형). Auth의 `users`와는 별도 모듈, FK 없음. |
| `policy` | 정책 마스터. 여러 버전(`policy_version`) 중 "현재 유효한 버전"을 가리킴(복합 FK). |
| `policy_version` | 정책 내용의 버전별 스냅샷(제목, 요약, 대상, 혜택 등). 공공 API가 갱신될 때마다 새 버전 생성. |
| `policy_resource` | 정책 버전에 딸린 첨부자료(링크, 서류 등). |
| `policy_rule` | 정책 버전의 자격요건을 기계가 읽을 수 있는 규칙(JSON)으로 구조화. |
| `housing_notice` | 청약/임대주택 공고 원자료 + 버전 관리(정책과 비슷한 구조, 별도 테이블). |

**PK/FK 설계 요점**: `policy_version.policy_id → policy.id`, `policy ↔ policy_version`은 "현재 활성 버전" 복합 FK(`policy.(id, active_version_id) → policy_version.(policy_id, id)`), `policy_resource`/`policy_rule`은 전부 `policy_version_id`로 연결. `user_profile → policy` 매칭은 지역/소득 등 다중 조건 동적 평가라 FK 없음(상세: `non-fk-relations.md`).

## Outbox · RAG · AI (3개)

| 테이블 | 역할 |
|---|---|
| `outbox_event` | **범용 이벤트 아웃박스.** 정책/공고가 바뀌면 같은 트랜잭션 안에서 "바뀌었다"는 이벤트를 기록. AI 전용이 아니라, 지금은 그 소비자가 RAG 색인 갱신뿐이라서 이 영역에 있음. |
| `rag_index_job` | `outbox_event`를 소비해서 **RAG(벡터 검색) 색인을 갱신하는 작업 큐**. 진행상태(대기/처리중/완료/실패) 추적. |
| `ai_analysis_log` | 사용자가 AI에게 요청한 질의응답 로그(지출 분석, 정책 QA, 공고 QA). 멱등키로 중복 호출 방지. |

**PK/FK 설계 요점**: 셋 다 서로 FK로 안 엮임 — `outbox_event`의 `aggregate_id`와 `ai_analysis_log`의 `target_id`는 **폴리모픽 참조**(여러 테이블 중 하나를 가리킴)라 MySQL FK로 표현 자체가 불가능. `rag_index_job.source_event_id`는 `outbox_event.event_id`를 UUID로 매칭하지만, 이벤트가 삭제된 뒤에도 색인 이력은 남아야 해서 FK 대신 `UNIQUE` 제약만 둠. 파이프라인 순서: **정책/공고 변경 → outbox_event 발행 → rag_index_job 색인 → (별도) ai_analysis_log 질의응답**.

## 전체 요약

- 17개 테이블, 물리 FK 10개(Feature1: 2개, Feature2: 6개, 공통 경유: 0개, Outbox/RAG/AI: 0개)
- FK가 없는 건 설계 결함이 아니라 ①주소 매칭 허용오차, ②폴리모픽 참조, ③동적 다중조건 매칭, ④집계(원자료→요약) 중 하나의 이유가 있는 의도된 설계 — 근거는 `non-fk-relations.md` 참고
- 전체 컬럼 한글명: `korean-mapping.md`
- DDL 정본: `mvp-erd.md`
- Workbench 모델: `docs/1차-상담-자료/erd/feature_all.mwb`
