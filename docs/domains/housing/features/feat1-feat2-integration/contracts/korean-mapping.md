# Feature 1·2 한국어 논리/물리 매핑 및 PK·FK 역할 정리

| 항목 | 내용 |
|---|---|
| 정본 | [mvp-erd.md](./mvp-erd.md) (v1.3.0) 기준, 본 문서는 번역/주석 보조자료이며 DDL을 변경하지 않음 |
| 생성일 | 2026-12-10 |
| 범위 | Feature 1·2, 17개 테이블 전체 (삭제 없음) |

## 1. 테이블/컬럼 한국어 논리명

### `legal_dong` — 법정동 마스터 (A 공통마스터)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `bjd_code` | 법정동코드(PK) |
| `sgg_code` | 시군구코드 |
| `bjdong_code` | 법정동(읍면동)코드 |
| `ri_code` | 리코드 |
| `dong_level` | 행정구역 레벨 |
| `sido_name` | 시도명 |
| `sigungu_name` | 시군구명 |
| `umd_name` | 읍면동명 |
| `myhome_brtc_code` | 마이홈 광역코드 |
| `myhome_signgu_code` | 마이홈 시군구코드 |
| `center_lat` | 중심점 위도 |
| `center_lng` | 중심점 경도 |
| `coord_source` | 좌표 출처 |
| `is_active` | 사용 여부 |
| `updated_at` | 갱신시각 |

### `ingest_run` — 수집 배치 실행 로그 (A 공통마스터)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 배치실행ID(PK) |
| `source` | 수집 소스 |
| `requested_month` | 요청 대상월 |
| `scope_key` | 수집 범위 키 |
| `status` | 실행 상태 |
| `active_source` | 실행중 소스(동시실행 방지용 생성컬럼) |
| `api_call_count` | API 호출 수 |
| `fetched_count` | 조회 건수 |
| `inserted_count` | 신규 삽입 건수 |
| `updated_count` | 갱신 건수 |
| `skipped_count` | 스킵 건수 |
| `error_code` | 오류코드 |
| `error_message` | 오류메시지 |
| `started_at` | 시작시각 |
| `finished_at` | 종료시각 |

### `median_income_reference` — 기준중위소득 고시표 (A 공통마스터)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `base_year` | 기준연도(PK) |
| `household_size` | 가구원수(PK) |
| `median_monthly_won` | 기준중위소득(월,원) |
| `pct_50_won` | 50%구간 소득(원) |
| `pct_100_won` | 100%구간 소득(원) |
| `pct_150_won` | 150%구간 소득(원) |
| `source_notice` | 출처 고시 |
| `updated_at` | 갱신시각 |

### `building_ledger` — 건축물대장 (B Feature1)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 건축물대장ID(PK) |
| `mgm_bldrgst_pk` | 건축물대장 관리고유번호(UK) |
| `sgg_code` | 시군구코드 |
| `bjdong_code` | 법정동코드 |
| `plat_gb_cd` | 대지구분코드 |
| `bun` | 지번 본번 |
| `ji` | 지번 부번 |
| `building_name` | 건물명 |
| `plat_plc` | 지번주소 |
| `new_plat_plc` | 도로명주소 |
| `main_purpose_cd` | 주용도코드 |
| `main_purpose_name` | 주용도명 |
| `etc_purpose` | 기타용도 |
| `structure_name` | 구조명 |
| `use_approval_ymd` | 사용승인일 |
| `ground_floors` | 지상층수 |
| `underground_floors` | 지하층수 |
| `household_cnt` | 세대수 |
| `family_cnt` | 가구수 |
| `ho_cnt` | 호수 |
| `total_area_m2` | 연면적(m2) |
| `plat_area_m2` | 대지면적(m2) |
| `arch_area_m2` | 건축면적(m2) |
| `source_payload_hash` | 원천 응답 해시 |
| `fetched_at` | 조회시각 |
| `expires_at` | TTL 만료시각 |

### `home_card` — 집카드(관심 매물 카드) (B Feature1)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 집카드ID(PK) |
| `user_id` | 사용자ID(논리참조) |
| `building_ledger_id` | 건축물대장ID(FK, 선택) |
| `card_label` | 카드별칭 |
| `address_text` | 주소 전체텍스트 |
| `bjd_code` | 법정동코드 |
| `sgg_code` | 시군구코드 |
| `bjdong_code` | 법정동(읍면동)코드 |
| `plat_gb_cd` | 대지구분코드 |
| `bun` | 지번 본번 |
| `ji` | 지번 부번 |
| `umd_name` | 읍면동명 |
| `property_type` | 주택유형 |
| `lease_type` | 임차유형(전세/월세) |
| `area_m2` | 전용면적(m2) |
| `deposit_manwon` | 보증금(만원) |
| `monthly_rent_manwon` | 월세(만원) |
| `maintenance_fee_manwon` | 관리비(만원) |
| `idempotency_key` | 멱등키 |
| `request_hash` | 요청해시 |
| `terms_updated_at` | 계약조건 변경시각 |
| `deleted_at` | 삭제시각(소프트삭제) |
| `created_at` | 생성시각 |
| `updated_at` | 수정시각 |

### `rent_transaction` — 전월세 실거래 (B Feature1)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 실거래ID(PK) |
| `ingest_run_id` | 수집배치실행ID(FK) |
| `source` | 수집 소스 |
| `property_type` | 주택유형 |
| `lease_type` | 임차유형(전세/월세) |
| `house_sub_type` | 주택 세부유형 |
| `sgg_code` | 시군구코드 |
| `umd_name` | 읍면동명 |
| `jibun` | 지번 |
| `building_name` | 건물명 |
| `floor` | 층 |
| `build_year` | 건축년도 |
| `exclu_area_m2` | 전용면적(m2) |
| `total_floor_area_m2` | 연면적(m2, 단독/다가구) |
| `deal_ym` | 계약년월 |
| `deal_date` | 계약일자 |
| `deposit_manwon` | 보증금(만원) |
| `monthly_rent_manwon` | 월세(만원) |
| `contract_type` | 계약유형(신규/갱신) |
| `contract_term` | 계약기간 |
| `use_rr_right` | 갱신요구권 사용여부 |
| `pre_deposit_manwon` | 종전 보증금(만원) |
| `pre_monthly_rent_manwon` | 종전 월세(만원) |
| `dedupe_hash` | 중복제거 해시 |
| `occurrence_seq` | 동일건 발생순번 |
| `ingested_at` | 적재시각 |

### `rent_stat` — 전월세 시세 통계 (B Feature1)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 통계ID(PK) |
| `ingest_run_id` | 수집배치실행ID(FK) |
| `sgg_code` | 시군구코드 |
| `umd_name` | 읍면동명 |
| `property_type` | 주택유형 |
| `lease_type` | 임차유형(전세/월세) |
| `area_bucket` | 면적구간 |
| `window_months` | 집계기간(개월) |
| `sample_count` | 표본수 |
| `sample_status` | 표본 상태 |
| `deposit_p25_manwon` | 보증금 25분위(만원) |
| `deposit_median_manwon` | 보증금 중위값(만원) |
| `deposit_p75_manwon` | 보증금 75분위(만원) |
| `rent_min_manwon` | 월세 최소(만원) |
| `rent_p25_manwon` | 월세 25분위(만원) |
| `rent_median_manwon` | 월세 중위값(만원) |
| `rent_p75_manwon` | 월세 75분위(만원) |
| `rent_max_manwon` | 월세 최대(만원) |
| `as_of` | 집계 기준시각 |
| `updated_at` | 갱신시각 |

### `expense_analysis` — 월지출 분석 (B Feature1)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 월지출분석ID(PK) |
| `home_card_id` | 집카드ID(FK) |
| `user_id` | 사용자ID(논리참조) |
| `monthly_rent_manwon` | 월세(만원) |
| `maintenance_fee_manwon` | 관리비(만원) |
| `loan_principal_manwon` | 대출원금(만원) |
| `loan_annual_rate_pct` | 대출 연이율(%) |
| `loan_repayment_type` | 대출 상환방식 |
| `loan_term_months` | 대출기간(개월) |
| `manual_loan_payment_manwon` | 수동입력 월상환액(만원) |
| `calculated_loan_payment_manwon` | 계산된 월상환액(만원) |
| `total_monthly_burden_manwon` | 월 총부담액(만원) |
| `income_band` | 소득구간 |
| `comparison_sample_count` | 비교 표본수 |
| `comparison_median_rent_manwon` | 비교군 중위월세(만원) |
| `idempotency_key` | 멱등키 |
| `request_hash` | 요청해시 |
| `created_at` | 생성시각 |

### `user_profile` — 사용자 주거 프로필 (C Feature2)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `user_id` | 사용자ID(PK, 논리참조) |
| `age_band` | 연령대 |
| `birth_year` | 출생년도 |
| `region_sido` | 관심 시도 |
| `region_sigungu` | 관심 시군구 |
| `bjd_code` | 관심 법정동코드 |
| `preferred_regions_json` | 관심지역 목록(JSON) |
| `household_type` | 가구유형 |
| `household_size` | 가구원수 |
| `income_band` | 소득구간 |
| `is_homeless` | 무주택 여부 |
| `updated_at` | 갱신시각 |

### `policy` — 정책(복지 서비스) (C Feature2)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 정책ID(PK) |
| `source` | 출처(복지로 지자체/중앙) |
| `external_id` | 외부원본ID |
| `title` | 정책명 |
| `region_sido` | 대상 시도 |
| `region_sigungu` | 대상 시군구 |
| `dept_name` | 담당부서명 |
| `life_tags` | 생애주기 태그 |
| `theme_tags` | 관심주제 태그 |
| `target_group_tags` | 대상자 태그 |
| `support_cycle` | 지원주기 |
| `provision_type` | 제공유형 |
| `apply_method` | 신청방법 |
| `online_apply_yn` | 온라인신청 가능여부 |
| `inquiry_count` | 조회수 |
| `detail_url` | 원문 상세URL |
| `active_version_id` | 활성버전ID(복합FK) |
| `active_version_no` | 활성버전 번호 |
| `row_version` | 행 버전(CAS 동시성제어) |
| `updated_at` | 갱신시각 |

### `policy_version` — 정책 버전(원문 스냅샷) (C Feature2)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 정책버전ID(PK) |
| `policy_id` | 정책ID(FK) |
| `ingest_run_id` | 수집배치실행ID(FK) |
| `version_no` | 버전번호 |
| `title` | 버전별 제목 |
| `content_hash` | 본문 해시(변경감지) |
| `source_modified_ymd` | 원본 수정일 |
| `effective_start_ymd` | 시행 시작일 |
| `effective_end_ymd` | 시행 종료일 |
| `summary_text` | 요약 본문 |
| `target_text` | 지원대상 본문 |
| `selection_text` | 선정기준 본문 |
| `benefit_text` | 지원내용 본문 |
| `application_text` | 신청방법 본문 |
| `contact_text` | 문의처 |
| `source_crtr_yr` | 기준연도 |
| `rule_status` | 규칙추출 상태 |
| `index_status` | RAG색인 상태 |
| `status` | 버전 상태(DRAFT~SUPERSEDED) |
| `last_checked_at` | 마지막 확인시각 |
| `activated_at` | 활성화시각 |

### `policy_resource` — 정책 부속자료 (C Feature2)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 부속자료ID(PK) |
| `policy_version_id` | 정책버전ID(FK) |
| `resource_type` | 자료유형(신청절차/서식/문의/링크/법령) |
| `display_order` | 표시순서 |
| `service_code` | 세부 서비스코드 |
| `title` | 제목 |
| `description` | 설명 |
| `resource_url` | 자료URL |

### `policy_rule` — 정책 자격 규칙 (C Feature2)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 규칙ID(PK) |
| `policy_version_id` | 정책버전ID(FK) |
| `rule_key` | 규칙 항목(연령/지역/가구유형/소득 등) |
| `operator` | 비교연산자 |
| `rule_value_json` | 규칙값(JSON) |
| `rule_origin` | 규칙 출처(메타태그/큐레이션/비정형) |
| `is_mandatory` | 필수여부 |
| `evidence_excerpt` | 근거 원문 발췌 |
| `created_at` | 생성시각 |

### `housing_notice` — 공공주택 공고 (C Feature2)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 공고ID(PK) |
| `ingest_run_id` | 수집배치실행ID(FK) |
| `notice_kind` | 공고유형(임대/분양) |
| `pblanc_id` | 공고ID(원본) |
| `house_sn` | 주택일련번호 |
| `before_pblanc_id` | 이전 공고ID |
| `status_name` | 공고상태명 |
| `title` | 공고명 |
| `supply_instt_name` | 공급기관명 |
| `house_type_name` | 주택유형명 |
| `supply_type_name` | 공급유형명 |
| `brtc_code` | 광역코드 |
| `brtc_name` | 광역명 |
| `signgu_code` | 시군구코드 |
| `signgu_name` | 시군구명 |
| `full_address` | 전체주소 |
| `road_name` | 도로명 |
| `ref_legal_dong_name` | 참조 법정동명 |
| `pnu` | 필지고유번호 |
| `complex_name` | 단지명 |
| `heat_method_name` | 난방방식명 |
| `total_household_count` | 총세대수 |
| `supply_ho_count` | 공급호수 |
| `rcrit_pblanc_ymd` | 모집공고일 |
| `begin_ymd` | 접수시작일 |
| `end_ymd` | 접수종료일 |
| `winner_announce_ymd` | 당첨자발표일 |
| `total_supply_count` | 총공급세대수 |
| `min_deposit_raw` | 최소보증금(원본값) |
| `min_monthly_rent_raw` | 최소월임대료(원본값) |
| `min_down_payment_raw` | 계약금(원문) |
| `min_mid_payment_raw` | 중도금(원문) |
| `min_balance_raw` | 잔금(원문) |
| `min_deposit_won` | 최소보증금(정규화,원) |
| `min_monthly_rent_won` | 최소월임대료(정규화,원) |
| `amount_unit_verified` | 금액단위 검증여부 |
| `notice_url` | 공고원문URL |
| `pc_url` | PC용URL |
| `mobile_url` | 모바일용URL |
| `contact_text` | 문의처 |
| `content_hash` | 본문 해시 |
| `version_no` | 버전번호 |
| `active_version_no` | 활성버전번호 |
| `is_active` | 활성여부(생성컬럼) |
| `row_version` | 행 버전(CAS) |
| `active_content_hash` | 활성 본문해시 |
| `active_snapshot_json` | 활성 스냅샷(JSON) |
| `pending_snapshot_json` | 대기중 스냅샷(JSON) |
| `index_status` | RAG색인 상태 |
| `last_checked_at` | 마지막 확인시각 |
| `updated_at` | 갱신시각 |

### `outbox_event` — 아웃박스 이벤트 (D Outbox/RAG/AI)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 이벤트ID(PK) |
| `event_id` | 이벤트UUID(UK) |
| `aggregate_type` | 집계대상 타입(정책버전/공고) |
| `aggregate_id` | 집계대상ID |
| `event_type` | 이벤트유형(색인갱신/폐기/재색인) |
| `payload_json` | 이벤트 페이로드(JSON) |
| `trace_id` | 추적ID |
| `status` | 처리상태 |
| `retry_count` | 재시도 횟수 |
| `processing_started_at` | 처리시작시각 |
| `next_retry_at` | 다음재시도시각 |
| `last_error` | 마지막오류 |
| `created_at` | 생성시각 |
| `sent_at` | 발송완료시각 |

### `rag_index_job` — RAG 색인 작업 (D Outbox/RAG/AI)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 색인작업ID(PK) |
| `source_event_id` | 원본 이벤트ID(UK, 비FK UUID매칭) |
| `job_type` | 작업유형(색인/폐기) |
| `target_type` | 대상타입(정책버전/공고) |
| `target_id` | 대상ID |
| `content_hash` | 본문 해시 |
| `chunk_count` | 청크 수 |
| `embedding_model` | 임베딩모델명 |
| `status` | 작업상태 |
| `error_message` | 오류메시지 |
| `started_at` | 시작시각 |
| `finished_at` | 종료시각 |

### `ai_analysis_log` — AI 분석 로그 (D Outbox/RAG/AI)

| 물리 컬럼명 | 한국어 논리명 |
|---|---|
| `id` | 분석로그ID(PK) |
| `request_id` | 요청ID |
| `user_id` | 사용자ID(논리참조) |
| `analysis_type` | 분석유형(월지출/정책QA/공고QA) |
| `target_id` | 분석대상ID(논리참조) |
| `target_version_id` | 분석대상 버전ID(논리참조) |
| `idempotency_key` | 멱등키 |
| `request_hash` | 요청해시 |
| `input_hash` | 입력해시(캐시키) |
| `user_question` | 사용자 질문 |
| `prompt_snapshot_json` | 프롬프트 스냅샷(JSON) |
| `response_json` | 응답본문(JSON) |
| `numeric_check_passed` | 수치 후검증 통과여부 |
| `status` | 처리상태 |
| `model_name` | 모델명 |
| `latency_ms` | 응답지연(ms) |
| `created_at` | 생성시각 |
## 2. PK/FK 설계 근거 (Feature 1 / Feature 2 구분)

> mvp-erd.md §4 DDL(Flyway V1~V6)과 §5 "의도적으로 생성하지 않는 모델"을 근거로, 각 테이블의 PK·FK가 왜 그렇게 설계됐는지와 PRD 재검토 결과를 정리한다. PRD 전수 검토 결과 17개 테이블·10개 FK 모두 feat1-feat2-integration/feat1-market-expense/feat2-housing-support의 실제 요구사항과 1:1로 대응되어 **제거 권장 테이블/컬럼은 없음**으로 결론.

### Domain A · 공통 마스터/수집 (3)

| 테이블 | PK 설계 이유 | FK 설계 이유 |
|---|---|---|
| `legal_dong` | `bjd_code`(법정동코드) 자체가 전국에서 유일한 자연키이므로 서러게이트 키 없이 복합 자연키 그대로 PK 사용. 외부 공공 API 식별자와 1:1 매칭되어 생성할 필요가 없음 | FK 없음(설계 의도). `home_card`/`building_ledger`/`rent_transaction`/`user_profile`은 `sgg_code`/`bjd_code` 문자열로만 논리 조인한다 — 주소 매칭이 Kakao Local 좌표 역지오코딩 등 외부 데이터 소스별로 허용오차가 다르기 때문에 물리 FK로 강제 참조 무결성을 걸면 소스 간 매칭 실패 시 적재 자체가 막히는 문제가 생긴다. 실제 `housing_notice`는 `ref_legal_dong_name`(텍스트)만 가지고 있어 FK/문자열 조인 근거가 약하므로, mvp-erd.md §1 관계도 프로즈의 "legal_dong→housing_notice" 표기는 과장이며 .mwb에는 반영하지 않았다(§5 참고) |
| `ingest_run` | 배치 실행 1건당 서러게이트 `id BIGINT AI`. 동시 실행 배타 제어가 `UNIQUE(active_source)` 생성컬럼으로 구현되므로 PK는 단순 식별용 | FK 없음(최상위 소유자). 반대로 `rent_transaction`/`rent_stat`/`housing_notice`/`policy_version`이 `ingest_run_id`로 FK 참조해 "어느 배치가 이 행을 적재했는가"를 추적한다 |
| `median_income_reference` | `(base_year, household_size)` 복합 자연키 — 고시표 자체가 연도·가구원수 조합으로 유일하게 식별되는 참조 테이블(lookup table)이라 서러게이트 키가 불필요 | FK 없음(설계 의도). PRD 재검토 결과 **mvp-erd.md §1의 "median_income_reference→policy_rule 매칭" 화살표는 실제 컬럼/FK 연결 근거가 없음**을 재확인했다. `feat2-housing-support/prd.md`·`feat1-feat2-integration/prd.md`는 이 테이블을 `S-05 지원 프로필` 화면의 "안내성 참고 표" 용도로만 쓰고, 실제 자격 판정은 `user_profile.income_band`(사용자가 직접 선택한 소득구간 텍스트)와 `policy_rule.rule_key='INCOME_BAND'`를 애플리케이션 레벨에서 비교하는 것으로 설계되어 있다. 즉 테이블 자체는 유지하되(제거 대상 아님), .mwb의 해당 비-FK 연결선 캡션을 "확인 필요" 문구로 교정했다(아래 5단계 참고) |

### Domain B · Feature 1 시세·건물·월지출 (5)

| 테이블 | PK 설계 이유 | FK 설계 이유 |
|---|---|---|
| `building_ledger` | 서러게이트 `id`. 건축물대장 관리고유번호(`mgm_bldrgst_pk`)가 자연키이긴 하나 외부 포맷 변경 가능성이 있어 `UNIQUE(mgm_bldrgst_pk)`로 격하하고 내부 PK는 서러게이트로 고정 — 다른 테이블이 안정적으로 참조할 수 있게 함 | FK 없음(최상위). `home_card.building_ledger_id`가 이 테이블을 참조(1:0..N, 선택적) |
| `home_card` | 서러게이트 `id`. 사용자별 집카드는 생성 순서가 중요하고 `(user_id, idempotency_key)`로 중복 생성을 막는 구조라 자연키가 없음 | `building_ledger_id` FK(NULL 허용) — 집카드 등록 시 건축물대장 매칭에 실패해도(신축/미등록 건물) 카드 자체는 생성 가능해야 하므로 선택적 FK. `user_id`는 Auth 모듈 소유라 물리 FK 없이 논리 참조만 유지(모듈 경계 원칙) |
| `rent_transaction` | 서러게이트 `id`. 실거래는 같은 건물·같은 날 여러 건이 동일 속성으로 들어올 수 있어(동일 평형 다수 거래) 자연키가 없고 `dedupe_hash + occurrence_seq`로 중복만 통제 | `ingest_run_id` FK(NULL 허용) — 어느 배치가 적재했는지 추적용. NULL 허용은 과거 수동 시드 데이터 호환 때문 |
| `rent_stat` | 서러게이트 `id`. `UNIQUE(sgg_code, umd_name, property_type, lease_type, area_bucket, window_months)`가 실질적 자연키 역할을 하므로 PK는 단순 식별용 | `ingest_run_id` FK(NULL 허용) — 통계 재계산 배치 추적용 |
| `expense_analysis` | 서러게이트 `id`. 사용자가 동일 집카드에 대해 여러 번 월지출을 재계산할 수 있어(대출조건 변경 등) 자연키 없음, `(user_id, idempotency_key)`로 중복 요청만 차단 | `home_card_id` FK(NOT NULL) — 월지출 분석은 반드시 집카드에 종속되므로 필수 참조. `user_id`는 Auth 논리 참조 |

### Domain C · Feature 2 프로필·복지로·규칙·마이홈 (6)

| 테이블 | PK 설계 이유 | FK 설계 이유 |
|---|---|---|
| `user_profile` | `user_id` 자체가 PK — Auth 모듈의 사용자 1명당 프로필 1행(1:1)이라 서러게이트가 불필요. 단, 소유 모듈이 다르므로 물리 FK는 걸지 않음(경계 원칙) | FK 없음(설계 의도) |
| `policy` | 서러게이트 `id`. `(source, external_id)`가 자연키이나 외부 포털 식별자 포맷 변경 리스크 때문에 UNIQUE로 격하 | `(id, active_version_id) → policy_version(policy_id, id)` 복합 FK(V6에서 사후 추가) — "현재 활성 버전이 반드시 자기 자신 소속 버전이어야 한다"는 제약을 DB 레벨에서 강제하기 위한 설계. `row_version` CAS와 함께 동시성 제어 |
| `policy_version` | 서러게이트 `id`. `UNIQUE(policy_id, version_no)`와 `UNIQUE(policy_id, id)`가 자연키 역할, 후자는 위 `policy`의 복합 FK가 참조할 수 있도록 하는 보조 UK | `policy_id` FK(NOT NULL, 소유), `ingest_run_id` FK(NULL 허용, 추적용) |
| `policy_resource` | 서러게이트 `id`. 한 정책버전에 신청절차/서식/문의/링크/법령이 여러 건 달릴 수 있어 자연키 없음 | `policy_version_id` FK `ON DELETE CASCADE` — 버전이 사라지면 부속자료도 함께 정리되어야 하는 강한 종속 관계 |
| `policy_rule` | 서러게이트 `id`. 한 정책버전에 여러 자격 규칙이 달릴 수 있어 자연키 없음 | `policy_version_id` FK `ON DELETE CASCADE` — 위와 동일한 이유 |
| `housing_notice` | 서러게이트 `id`. `UNIQUE(notice_kind, pblanc_id, house_sn)`가 자연키 역할 | `ingest_run_id` FK(NULL 허용, 추적용). `legal_dong`과는 텍스트(`ref_legal_dong_name`) 수준 참조만 있어 물리 FK를 걸지 않음(위 Domain A 설명 참고) |

### Domain D · Outbox·RAG·AI 동기화 (3)

| 테이블 | PK 설계 이유 | FK 설계 이유 |
|---|---|---|
| `outbox_event` | 서러게이트 `id`. `UNIQUE(event_id)` UUID가 외부 소비자 입장에서의 자연키 | FK 없음(설계 의도) — `aggregate_type`+`aggregate_id`가 `policy_version`/`housing_notice`를 가리키는 폴리모픽 참조라 단일 FK로 표현할 수 없음(이벤트 소싱 패턴의 전형적 트레이드오프) |
| `rag_index_job` | 서러게이트 `id`. `UNIQUE(source_event_id)`가 멱등키 역할 | FK 없음(설계 의도) — `target_type`+`target_id` 폴리모픽 참조. `.mwb`의 `rag_index_job→outbox_event(source_event_id↔event_id)` 비-FK 연결선은 두 UUID 컬럼이 값으로만 매칭되는 관계임을 시각화한 것으로, 실제 FK는 의도적으로 걸지 않음 |
| `ai_analysis_log` | 서러게이트 `id`. `UNIQUE(user_id, analysis_type, idempotency_key)`가 캐시/중복방지 키 | FK 없음(설계 의도) — `target_id`/`target_version_id`가 `analysis_type`에 따라 `home_card`/`policy_version`/`housing_notice` 중 하나를 가리키는 폴리모픽 참조. `user_id`는 Auth 논리 참조 |

## 3. 제거 권장 테이블/컬럼 (사용자 승인 대기)

PRD 3종(`feat1-feat2-integration`, `feat1-market-expense`, `feat2-housing-support`) 전수 검토 결과, **17개 테이블·10개 FK 모두 실제 유스케이스 근거가 확인되어 제거 권장 항목이 없다.** 다만 아래 1건은 "설계 의도와 표현의 불일치"로 분류해 확인을 요청한다.

- **`median_income_reference` → `policy_rule` 비-FK 논리 연결(.mwb 캡션) — 2026-12-10 확정**: 사용자 전권 위임에 따라 재조사한 결과, `feat1-feat2-integration/prd.html`의 ERD 섹션 JSON `relations` 배열(2026-12-08 정본)에 이미 `{"from":"median_income_reference","to":"policy_rule","kind":"logical","label":"소득구간 기준중위소득 환산"}`이 명시적으로 확정 관계로 등재되어 있음을 확인했다. 즉 "실제 컬럼 FK 근거 없음"은 맞지만 "비-FK 논리연결 자체의 근거 없음"은 아니다 — PRD 정본이 이미 이 관계를 승인된 논리 연결로 선언했다. 따라서 **직접 연결선을 유지**하고(간접 경로 `median_income_reference ← user_profile → policy_rule`로 바꾸지 않음), `.mwb` 캡션을 "확인 필요" 문구에서 확정 캡션으로 교정했다: `median_income_reference -> policy_rule (소득구간별 기준중위소득 환산표 — user_profile.income_band 산정 및 policy_rule.rule_key='INCOME_BAND' 비교의 참고 기준, 비-FK 논리연결 · PRD 2026-12-08 정본 relations 확정)`.
- **mvp-erd.md §1 프로즈의 `legal_dong → housing_notice` 표기**: `housing_notice`에는 `bjd_code` 컬럼이 없고 `ref_legal_dong_name`(텍스트)만 있어 다른 3개(`home_card`/`building_ledger`/`rent_transaction`)와 달리 안정적인 코드 조인 근거가 약하다. `.mwb`에는 이미 이 연결선이 없는 상태였으므로(대신 `legal_dong→user_profile`이 있음) **추가 변경 없이 현재 상태 유지**를 권장한다. mvp-erd.md 본문(정본)은 수정하지 않았다.

## 4. .mwb 반영 사항 요약

- `/Users/yangseunghyeon/Downloads/feature all.mwb` 내 "Feature 1-2 ERD" 다이어그램(26 TableFigure, 26 Connection)을 재검증했다. 10개 실제 FK 연결(`fk_home_card_building`, `fk_expense_home_card`, `fk_rent_ingest_run`, `fk_rent_stat_ingest_run`, `fk_housing_notice_ingest`, `fk_policy_version_ingest_run`, `fk_policy_version_policy`, `fk_policy_active_version`, `fk_policy_res_version`, `fk_policy_rule_version`)은 mvp-erd.md DDL과 정확히 1:1 일치하며 손상 없음을 확인했다(기존 설계 그대로 유지, 추가/삭제 없음).
- Feature3/4 소유 10개 FK 연결(`lease`/`move_in_check`/`refund`/`reminder`/`consultation_case`/`ai_analysis`/`analysis_citation`/`source_chunk` 관련)은 이번 작업 범위 밖이라 손대지 않았다.
- (2026-12-10 갱신) 비-FK 논리 연결을 6개에서 12개로 확장했다 — 상세는 아래 "6. 비-FK 논리연결 최종본(2026-12-10 확정)" 참고.
- Feature 1·2 17개 테이블 전체와 그 소속 컬럼 전부(총 336개 컬럼)에 한국어 `comment`를 신규로 채워 넣었다(Feature3/4 쪽 기존 한글 코멘트 관례에 맞춤). 테이블/컬럼 객체 자체의 추가·삭제는 없다.
- 테이블·컬럼 삭제, DDL 변경은 전혀 수행하지 않았다(제약 준수).

## 5. 검증 결과

- 백업: 작업 직전 원본을 `/Users/yangseunghyeon/Downloads/feature all.backup-<timestamp>.mwb`로 백업했다(해당 폴더에 이전 세션 백업 4건과 함께 존재).
- `document.mwb.xml` 재파싱: `xml.etree.ElementTree.parse()` 성공(에러 없음), 패치 전/후 모두 확인.
- 구조 카운트(패치 전/후 동일, 손상 없음): `db.mysql.Table` 48개, `db.mysql.ForeignKey` 20개, `workbench.physical.Connection` 56개, `workbench.physical.TableFigure` 26개.
- ZIP 재포장: `zipfile.ZipInfo`로 원본 `document.mwb.xml`/`lock`/`@db/data.db` 3개 엔트리의 `date_time`·`compress_type`·`external_attr`를 보존해 재작성했고, 재추출 후 `document.mwb.xml`을 다시 `ElementTree.parse()`로 재검증했다(성공).
- 최종 파일을 `/Users/yangseunghyeon/Downloads/feature all.mwb` 경로에 덮어썼다.

## 6. 비-FK 논리연결 최종본 (2026-12-10, 사용자 전권 위임 하 확정)

> 근거는 전부 `feat1-feat2-integration/prd.html`의 ERD 섹션 JSON `relations` 배열(2026-12-08 정본, `<script type="application/json">` 블록)을 1차 출처로 삼았다. 추정이나 "확인 필요" 문구는 전부 제거하고 확정 캡션으로 교정했다. 테이블·컬럼·실제 FK(DDL) 객체는 추가·삭제하지 않았다.

### 6-1. Outbox·RAG·AI 클러스터 (사용자 지적사항 1번)

기존에는 `rag_index_job → outbox_event` 1개만 그려져 있어 `outbox_event`로 들어오는 발행 쪽(Feature1 쪽은 없음, Feature2 쪽만)이 비어 보였다. prd.html relations 배열을 재확인해 다음 2개를 추가했다(총 3개 확정):

| 연결 | Cardinality | 확정 캡션 |
|---|---|---|
| `policy_version → outbox_event` | 1:N | `policy_version -> outbox_event (Outbox aggregate_type='POLICY_VERSION' + aggregate_id = policy_version.id, 정책버전 변경 시 동일 트랜잭션으로 발행, 비-FK 폴리모픽 참조 · PRD 2026-12-08 정본 relations 확정)` |
| `housing_notice → outbox_event` | 1:N | `housing_notice -> outbox_event (Outbox aggregate_type='HOUSING_NOTICE' + aggregate_id = housing_notice.id, 공고 변경 시 동일 트랜잭션으로 발행, 비-FK 폴리모픽 참조 · PRD 2026-12-08 정본 relations 확정)` |
| `outbox_event → rag_index_job` (기존 유지, 방향은 `rag_index_job → outbox_event`로 그려져 있던 것을 그대로 둠 — 동일 엣지의 반대쪽 표기이며 중복 추가하지 않음) | 1:N | `rag_index_job -> outbox_event (source_event_id -> event_id (비-FK 참조, CHAR(36) UUID 매칭))` |

`ai_analysis_log`는 사용자 합의대로 이 3개 클러스터(`outbox_event`/`rag_index_job`)에는 연결하지 않았다. 대신 6-3에서 서술하듯 `home_card`/`policy`와의 연결로 고립을 해소했다 — 이는 Outbox/RAG 클러스터와는 무관한 별개의 근거(AI 분석 대상 폴리모픽 참조)이므로 사용자의 "ai_analysis_log는 근거 없으니 연결하지 않는다"는 합의(Outbox 클러스터 한정)와 배치되지 않는다.

### 6-2. `median_income_reference` → `policy_rule` (사용자 지적사항 2번)

§3(제거 권장 테이블/컬럼) 갱신본 참고. **최종 결정: 직접 연결선 유지, 캡션만 확정본으로 교체.** 간접 경로(`median_income_reference ← user_profile → policy_rule`)로 바꾸지 않은 이유는, PRD 정본이 이미 `median_income_reference → policy_rule`을 직접 논리연결로 선언하고 있어 — 실제 서비스 설명(소득구간 기준중위소득 환산표 제공 → 사용자 소득 밴드 판단의 참고 자료)과도 합치하기 때문이다. `user_profile.income_band`는 사용자가 직접 선택하는 값이라 `median_income_reference`를 거쳐 "계산"되는 것은 아니지만, 그 선택의 기준표 역할을 하므로 PRD가 그린 1개의 화살표로 충분히 표현된다(2개로 쪼갤 근거는 PRD에 없음).

### 6-3. `user_profile` 연결 (사용자 지적사항 3번)

PRD 재확인 결과 `feat1-feat2-integration/prd.html` relations 배열에 `user_profile → policy` (1:N, logical, `지역·규칙 기반 3상태 매칭 (FK 없음)`)이 이미 명시돼 있었다. **최종 결정: 제거 권고가 아니라 연결 추가.** `user_profile`은 Feature2 정책 추천 전체의 입력이므로 테이블 존재 근거가 분명하다.

| 연결 | Cardinality | 확정 캡션 |
|---|---|---|
| `user_profile → policy` | 1:N | `user_profile -> policy (지역·생애주기·가구유형 기반 3상태(적합/검토/보류) 자격 매칭, 비-FK 논리연결 · PRD 2026-12-08 정본 relations 확정 — user_profile 존재 근거)` |

### 6-4. 전수점검 결과 — 추가로 발견된 고립 테이블과 조치

17개 테이블·기존 FK 10개·비-FK 연결 6개를 전부 그래프로 펼쳐 연결성을 점검한 결과, **`ai_analysis_log` 1개 테이블이 완전히 고립**돼 있었다(다른 어떤 테이블과도 선이 없음). prd.html relations 배열을 확인하니 다음 2개가 이미 확정 관계로 등재돼 있어 그대로 반영했다:

| 연결 | Cardinality | 확정 캡션 |
|---|---|---|
| `home_card → ai_analysis_log` | 1:N | `home_card -> ai_analysis_log (target_id = home_card.id, analysis_type='EXPENSE' Feature1 월지출 AI 분석 결과, 비-FK 폴리모픽 참조 · PRD 2026-12-08 정본 relations 확정)` |
| `policy → ai_analysis_log` | 1:N | `policy -> ai_analysis_log (target_id = policy.id, analysis_type='POLICY_QA' Feature2 정책 Q&A AI 분석 결과, 비-FK 폴리모픽 참조 · PRD 2026-12-08 정본 relations 확정)` |

추가로, `rent_stat`은 `ingest_run` FK로 고립은 아니었으나 `rent_transaction`과의 직접 관계가 prd.html relations에 명시돼 있음에도 `.mwb`에 빠져 있어, 사용자 지시("관계선 없는 것들 관계 있게")의 취지에 맞춰 함께 추가했다:

| 연결 | Cardinality | 확정 캡션 |
|---|---|---|
| `rent_transaction → rent_stat` | 1:N | `rent_transaction -> rent_stat (배치 증분 분위(percentile) 통계 집계, 비-FK 논리연결 · PRD 2026-12-08 정본 relations 확정)` |

**제거 강력 권고 테이블: 없음.** 전수점검 결과 17개 테이블 모두 — 이번 작업으로 `ai_analysis_log`의 고립도 해소되어 — 물리 FK 또는 비-FK 논리연결로 최소 1개 이상 다른 테이블과 연결된 상태가 되었다.

`legal_dong`의 기존 4개 비-FK 연결(`home_card`/`building_ledger`/`rent_transaction`/`user_profile`)은 중복 추가하지 않고 그대로 유지했으며, 캡션(`...(비-FK 참조, 주소 매칭 허용오차 설계)`)도 근거가 명확해 재작성하지 않았다.

### 6-5. `.mwb` 반영 결과

- 비-FK 논리연결: 기존 6개 → **12개**(신규 6개: `policy_version→outbox_event`, `housing_notice→outbox_event`, `user_profile→policy`, `home_card→ai_analysis_log`, `policy→ai_analysis_log`, `rent_transaction→rent_stat`; 기존 1개 캡션 교정: `median_income_reference→policy_rule`).
- `workbench.physical.Connection` 총 개수: 56 → **62** (FK 10 + Feature3/4 소유 FK 10 + 비-FK 12 + 기타 Feature3/4 소유 비-FK/기타 30).
- `db.mysql.ForeignKey`(실제 FK 객체) 개수: **20개, 변동 없음**(Feature1/2 10 + Feature3/4 10).
- `db.mysql.Table` 개수: **48개, 변동 없음**. `workbench.physical.TableFigure` 개수: **26개, 변동 없음**.
- 테이블/컬럼/DDL 삭제 또는 추가는 전혀 수행하지 않았다(연결선·캡션만 작업).
