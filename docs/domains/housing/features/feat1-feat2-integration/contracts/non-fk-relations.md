# Feature 1·2 비-FK(논리) 관계 — Workbench에 선이 없는 이유

> 이 문서는 `mvp-erd.md`(DDL 정본), `korean-mapping.md`(한글 매핑)와 짝을 이루는 보조 문서입니다.
> MySQL Workbench의 `.mwb` 다이어그램(`feature all.mwb` > Feature 1-2 ERD)에는 **물리 FK 10개만** 선으로 남겨둡니다.
> 아래 관계들은 실제 서비스 로직상 연관은 있지만 DB 레벨 FK 제약으로 걸 수 없거나 걸면 안 되는 것들이라, Workbench에는 그리지 않고 이 문서로만 관리합니다.

## 왜 Workbench에 안 그리는가

MySQL Workbench의 관계선(식별/비식별 관계 모두)은 **실제 `FOREIGN KEY` 제약조건**이 있어야만 그려집니다. FK가 없는 두 테이블 사이를 "그냥 선으로만" 잇는 기능은 Workbench에 없습니다. 그래서 아래 관계들을 억지로 Connection 객체로 그려 넣어도 캔버스에 선이 보이지 않거나(렌더링 안 됨), 폰트 캐시 문제까지 겹쳐 라벨이 깨지는 등 계속 문제가 생겼습니다 → **결론: Workbench는 FK 10개만, 나머지는 이 문서로 관리.**

FK가 없어도 애플리케이션 코드에서 `JOIN`이나 서비스 간 호출은 똑같이 동작합니다 — FK는 "참조 무결성을 DB가 강제로 검사해주는 것"일 뿐, SQL 조인 가능 여부와는 무관합니다.

## 관계별 상세

### 1. `legal_dong` → `home_card` / `building_ledger` / `rent_transaction` / `user_profile`
- **연결 컬럼**: `bjd_code`(법정동코드) 또는 `sgg_code`+`bjdong_code` 조합
- **FK를 안 거는 이유**: 공공데이터(실거래가, 건축물대장, 마이홈 API 등)에서 넘어오는 주소 표기가 소스마다 미세하게 다르거나 갱신 시점이 어긋나는 경우가 있습니다. FK로 엄격하게 묶으면 `legal_dong`에 아직 없는 코드가 들어오는 순간 INSERT 자체가 막혀서 데이터 적재가 실패합니다. 주소 매칭에는 **허용오차(fuzzy matching)** 가 필요해서 FK 대신 애플리케이션 레벨 매칭으로 둡니다.
- **실제 사용처**: 지도 좌표 표시(`center_lat`/`center_lng`), 행정구역명 표시(`sido_name`/`sigungu_name`/`umd_name`) 조회용 참조 테이블.

### 2. `median_income_reference` → `policy_rule`
- **연결 컬럼 없음** (직접 FK 불가 — 수치 비교 로직)
- **실제 관계**: `policy_rule.rule_key = 'INCOME_BAND'`인 규칙을 평가할 때, `user_profile.income_band`(사용자 소득 구간)를 계산하는 과정에서 `median_income_reference`의 `base_year`+`household_size`별 중위소득 퍼센트 구간(`pct_50_won`/`pct_100_won`/`pct_150_won`)을 참고합니다. 즉 **`median_income_reference` → (소득 구간 환산) → `user_profile.income_band` → (규칙 매칭) → `policy_rule`** 순서의 간접 경로입니다.
- **FK를 안 거는 이유**: 컬럼 대 컬럼으로 1:1 대응되는 관계가 아니라, "값을 구간으로 환산해서 비교"하는 계산 로직이라 FK 자체가 성립하지 않습니다.

### 3. `user_profile` → `policy`
- **연결 컬럼 없음** (지역/연령/소득 등 다중 조건 매칭)
- **실제 관계**: 정책 추천 시 `user_profile`의 지역(`region_sido`/`region_sigungu`/`bjd_code`), 소득(`income_band`), 가구유형(`household_type`) 등을 `policy`/`policy_rule`의 조건과 비교해 "적합/부적합/확인필요" 3상태로 매칭합니다.
- **FK를 안 거는 이유**: 한 사용자가 여러 정책에 매칭될 수 있고, 매칭 결과가 사용자 프로필이 바뀔 때마다 재계산되는 **동적 평가**라서 고정된 FK 관계가 아닙니다.

### 4. `outbox_event` ← `policy_version` / `housing_notice`
- **연결 컬럼**: `aggregate_id` ↔ 각 테이블의 PK (`aggregate_type`으로 구분되는 폴리모픽 참조)
- **FK를 안 거는 이유**: `aggregate_type`이 `'POLICY_VERSION'`일 때도 있고 `'HOUSING_NOTICE'`일 때도 있어서, `aggregate_id` 하나로 **두 개의 서로 다른 테이블 중 하나**를 가리킵니다. MySQL FK는 반드시 한 테이블만 가리켜야 해서, 폴리모픽 참조는 FK로 표현할 수 없습니다. (트랜잭셔널 아웃박스 패턴의 표준적인 제약입니다.)

### 5. `outbox_event` → `rag_index_job`
- **연결 컬럼**: `rag_index_job.source_event_id`(CHAR(36) UUID) ↔ `outbox_event.event_id`(CHAR(36) UUID)
- **FK를 안 거는 이유**: `rag_index_job`에는 `UNIQUE(source_event_id)`만 걸려 있고 `outbox_event.event_id`를 직접 FK로 참조하지 않습니다. 이벤트가 이미 삭제/보관(archive)된 뒤에도 색인 작업 기록은 남아있어야 하므로(이력 보존), FK로 묶어서 부모가 지워지면 자식도 막히는 구조를 피했습니다.

### 6. `home_card` / `policy` → `ai_analysis_log`
- **연결 컬럼**: `ai_analysis_log.target_id` ↔ 각 테이블의 PK (`analysis_type`으로 구분되는 폴리모픽 참조)
- **FK를 안 거는 이유**: `analysis_type`이 "월지출 분석"이면 `target_id`가 `home_card.id`를, "정책 QA"면 `policy.id`를, "공고 QA"면 `housing_notice.id`를 가리킵니다. `aggregate_id`와 동일하게 폴리모픽이라 FK 불가.

### 7. `rent_transaction` → `rent_stat`
- **연결 컬럼 없음** (집계 관계)
- **실제 관계**: `rent_transaction`(실거래 원자료)를 지역·면적·기간 단위로 묶어서 `rent_stat`(통계 요약)으로 집계합니다. 배치 작업이 원자료를 읽어서 통계 테이블에 새로 INSERT하는 구조라, "참조"가 아니라 "가공·요약" 관계입니다. FK로 표현할 성격이 아닙니다.

## 요약 표

| 관계 | 유형 | FK 불가 사유 |
|---|---|---|
| legal_dong → home_card/building_ledger/rent_transaction/user_profile | 주소 코드 매칭 | 소스 간 주소 표기 오차 허용 필요 |
| median_income_reference → policy_rule (경유: user_profile) | 값 환산·비교 | 컬럼 1:1 대응 아님, 간접 경로 |
| user_profile → policy | 다중조건 동적 매칭 | 1:N 동적 평가, 고정관계 아님 |
| outbox_event ← policy_version / housing_notice | 폴리모픽(aggregate_type) | 한 컬럼이 테이블 2개 중 하나를 가리킴 |
| outbox_event → rag_index_job | UUID 매칭 | 이벤트 보관 후에도 색인기록 보존 필요 |
| home_card / policy → ai_analysis_log | 폴리모픽(analysis_type) | 한 컬럼이 테이블 여러 개 중 하나를 가리킴 |
| rent_transaction → rent_stat | 집계(원자료→요약) | 참조가 아니라 배치 집계 |

## `.mwb` 반영 방침

`feature all.mwb`의 "Feature 1-2 ERD" 다이어그램에는 위 7개 비-FK 관계를 더 이상 Connection 객체로 그리지 않습니다(렌더링 안 되거나 폰트 문제만 생겨서 제거 예정). 실제 물리 FK 10개만 선으로 남깁니다. 이 문서가 비-FK 관계의 단일 정본입니다.
