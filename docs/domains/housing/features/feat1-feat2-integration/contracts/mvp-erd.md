# ERD & MySQL 8.4 DDL 정본 · Feature 1·2 (17 Tables)

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `1.3.1` |
| 갱신일 | `2026-12-10` |
| 엔진 | MySQL 8.4 (`InnoDB`, `utf8mb4`, `utf8mb4_0900_ai_ci`, UTC `DATETIME(6)`) |
| 근거 | [2026-12-08 10개 외부 API 전수 감사](../evidence/2026-12-08_external-api-full-audit.md), [시스템 아키텍처](../../../../../architecture/system-architecture.md) |

> 인증 사용자(`users`) 및 Feature 3·4 테이블은 개발자 B/공통 Auth 모듈 소유이며 이 ERD에서 물리 FK를 걸지 않고 `user_id` 논리 참조만 유지한다.

> **v1.3.1 변경이력 (2026-12-10)**: 실 MySQL 8.4 인스턴스 기동 테스트로 발견된 동작 버그 4건 수정, 문서-DDL 불일치 2건 수정. 상세는 각 수정 위치의 인라인 주석 참고.
> 1. `rent_transaction.ck_rent_area_present` — `NULL OR NULL`이 CHECK를 통과하던 문제, `COALESCE` 보강.
> 2. `rag_index_job.uk_rag_target` — 실패 작업 재시도 시 UNIQUE 충돌로 막히던 문제, 재시도는 재삽입이 아닌 UPDATE로 처리하도록 주석 명시.
> 3. `home_card`/`expense_analysis`의 `idempotency_key NULL` 중복 허용 동작을 의도된 것으로 주석 명시(`ai_analysis_log`와 동일 패턴).
> 4. §3 정리용 `DELETE` 구문 — `ingest_run_id IS NULL`인 행이 안 지워지던 문제 수정.
> 5. 요약표의 `hhld_cnt` 오탈자를 실제 컬럼명 `household_cnt`로 정정.
> 6. §2 요약표에 누락됐던 `housing_notice.contact_text` 컬럼 추가.

---

## 1. 4대 도메인 경계 및 17개 테이블 관계도

```text
[Domain A · 공통 마스터·수집 (3)]
  legal_dong (PK bjd_code)              ──(UMD 대표행 논리 조인, FK 없음)──► home_card / rent_transaction / building_ledger / housing_notice
  ingest_run (PK id, UK active_source)  1 ──< N rent_transaction, rent_stat, policy_version, housing_notice
  median_income_reference (PK year+size)──(연도별 소득구간 환산)──► policy_rule 매칭

[Domain B · Feature 1 시세·건물·월지출 (5)]
  building_ledger (PK id, UK mgm_pk)    1 ──o< N home_card (FK building_ledger_id, 선택)
  home_card (PK id)                     1 ──< N expense_analysis (FK home_card_id)
  rent_transaction (PK id)              ──(배치 증분 집계)──► rent_stat (PK id)

[Domain C · Feature 2 프로필·복지로·규칙·마이홈 (6)]
  user_profile (PK user_id)             ──(조건 매칭, FK 없음)──► policy + policy_rule
  policy (PK id)                        1 ──< N policy_version (FK policy_id)
  policy                                ─── 1 active policy_version (복합 FK: (id, active_version_id) → (policy_id, id) + CAS)
  policy_version (PK id)                1 ──< N policy_resource (applmetList/basfrmList/문의/법령)
  policy_version (PK id)                1 ──< N policy_rule (메타/검수 자격 규칙)
  housing_notice (PK id)                ──(active_snapshot_json ↔ pending_snapshot_json 격리)

[Domain D · Outbox·RAG·AI 동기화 (3)]
  outbox_event (PK id, UK event_id)     ──(SKIP LOCKED + PROCESSING 5분 회수)──► rag_index_job (UK source_event_id, UK target+job_type)
  ai_analysis_log (PK id)               ──(target_id 논리 참조; idempotency_key · input_hash · 숫자 후검증)
```

---

## 2. 17개 테이블 명세 요약

| 도메인 | 테이블 | PK | 핵심 컬럼 | UNIQUE / FK | 주요 인덱스 |
|---|---|---|---|---|---|
| A | `legal_dong` | `bjd_code CHAR(10)` | `sgg_code`, `bjdong_code`, `ri_code`, `dong_level`, `sido_name`, `sigungu_name`, `umd_name`, `myhome_brtc_code`, `myhome_signgu_code`, `center_lat/lng` | FK 없음 (SGIS/VWorld 경계 중심점 정적 시드) | `(sgg_code, umd_name, dong_level)`, `(center_lat, center_lng)` |
| A | `ingest_run` | `id BIGINT AI` | `source`, `requested_month`, `scope_key`, `status`, `active_source` (생성컬럼), `api_call_count`, `fetched/inserted/updated/skipped_count`, `error_code` | UK `(active_source)` (배치 동시 실행 배타 락) | `(source, requested_month, status)`, `(status, started_at)` |
| A | `median_income_reference` | `(base_year, household_size)` | `median_monthly_won`, `pct_50_won`, `pct_100_won`, `pct_150_won`, `source_notice` | 복합 PK | 없음 |
| B | `building_ledger` | `id BIGINT AI` | `mgm_bldrgst_pk`, `sgg_code`, `bjdong_code`, `plat_gb_cd`, `bun`, `ji`, `building_name`, `main_purpose_name`, `use_approval_ymd`, `ground_floors`, `household_cnt`, `total_area_m2`, `expires_at` | UK `(mgm_bldrgst_pk)` (`ON DUPLICATE KEY UPDATE`) | `(sgg_code, bjdong_code, plat_gb_cd, bun, ji)`, `(expires_at)` |
| B | `home_card` | `id BIGINT AI` | `user_id`, `building_ledger_id`, `card_label`, `address_text`, `bjd_code`, `sgg_code`, `bjdong_code`, `plat_gb_cd`, `bun`, `ji`, `umd_name`, `property_type`, `lease_type`, `area_m2`, `deposit_manwon`, `monthly_rent_manwon`, `maintenance_fee_manwon`, `idempotency_key`, `request_hash`, `terms_updated_at`, `deleted_at` | UK `(user_id, idempotency_key)`; FK `building_ledger_id` | `(user_id, deleted_at, created_at DESC)` |
| B | `rent_transaction` | `id BIGINT AI` | `ingest_run_id`, `source`, `property_type`, `lease_type` (`JEONSE`/`WOLSE`), `house_sub_type`, `sgg_code`, `umd_name`, `jibun`, `building_name`, `floor`, `build_year`, `exclu_area_m2`, `total_floor_area_m2`, `deal_ym`, `deal_date`, `deposit_manwon`, `monthly_rent_manwon`, `use_rr_right`, `pre_deposit_manwon`, `pre_monthly_rent_manwon`, `dedupe_hash`, `occurrence_seq` | UK `(source, sgg_code, deal_ym, dedupe_hash, occurrence_seq)`; FK `ingest_run_id` | `(sgg_code, umd_name, deal_date, property_type, lease_type)`, `(property_type, lease_type, sgg_code, umd_name, deal_date, exclu_area_m2)` |
| B | `rent_stat` | `id BIGINT AI` | `ingest_run_id`, `sgg_code`, `umd_name`, `property_type`, `lease_type` (`JEONSE`/`WOLSE`), `area_bucket` (`ALL`/`UNDER_20`/`20_40`/`40_60`/`OVER_60`), `window_months` (`3/6/12/24`), `sample_count`, `sample_status`, `deposit_p25/median/p75_manwon`, `rent_min/p25/median/p75/max_manwon`, `as_of` | UK `(sgg_code, umd_name, property_type, lease_type, area_bucket, window_months)`; FK `ingest_run_id` | `(sgg_code, property_type, lease_type, window_months)` |
| B | `expense_analysis` | `id BIGINT AI` | `home_card_id`, `user_id`, `monthly_rent_manwon`, `maintenance_fee_manwon`, `loan_principal_manwon`, `loan_annual_rate_pct`, `loan_repayment_type`, `loan_term_months`, `manual_loan_payment_manwon`, `calculated_loan_payment_manwon`, `total_monthly_burden_manwon`, `income_band`, `comparison_sample_count`, `comparison_median_rent_manwon`, `idempotency_key`, `request_hash` | UK `(user_id, idempotency_key)`; FK `home_card_id` | `(home_card_id, created_at DESC)` |
| C | `user_profile` | `user_id BIGINT` | `age_band`, `birth_year`, `region_sido`, `region_sigungu`, `bjd_code`, `preferred_regions_json`, `household_type`, `household_size`, `income_band`, `is_homeless`, `updated_at` | PK `user_id` | `(region_sido, region_sigungu, updated_at)` |
| C | `policy` | `id BIGINT AI` | `source`, `external_id`, `title`, `region_sido`, `region_sigungu`, `dept_name`, `life_tags`, `theme_tags`, `target_group_tags`, `support_cycle`, `provision_type`, `apply_method`, `online_apply_yn`, `inquiry_count`, `detail_url`, `active_version_id`, `active_version_no`, `row_version` | UK `(source, external_id)`; 복합 FK `(id, active_version_id) → policy_version(policy_id, id)` | `(region_sido, region_sigungu, source)`, `FULLTEXT(title) WITH PARSER ngram` |
| C | `policy_version` | `id BIGINT AI` | `policy_id`, `ingest_run_id`, `version_no`, `title`, `content_hash`, `source_modified_ymd`, `effective_start_ymd`, `effective_end_ymd`, `summary_text`, `target_text`, `selection_text`, `benefit_text`, `application_text`, `contact_text`, `source_crtr_yr`, `rule_status`, `index_status`, `status`, `last_checked_at`, `activated_at` | UK `(policy_id, version_no)`, `(policy_id, id)`; KEY `(policy_id, content_hash)`; FK `policy_id`, `ingest_run_id` | `(policy_id, status, last_checked_at)`, `FULLTEXT(title, summary_text, target_text, benefit_text) WITH PARSER ngram` |
| C | `policy_resource` | `id BIGINT AI` | `policy_version_id`, `resource_type`, `display_order`, `service_code`, `title`, `description`, `resource_url` | FK `policy_version_id` | `(policy_version_id, resource_type, display_order)` |
| C | `policy_rule` | `id BIGINT AI` | `policy_version_id`, `rule_key`, `operator`, `rule_value_json`, `rule_origin`, `is_mandatory`, `evidence_excerpt` | FK `policy_version_id` | `(policy_version_id, rule_key)` |
| C | `housing_notice` | `id BIGINT AI` | `ingest_run_id`, `notice_kind`, `pblanc_id`, `house_sn`, `before_pblanc_id`, `status_name`, `title`, `supply_instt_name`, `house_type_name`, `supply_type_name`, `brtc_code/name`, `signgu_code/name`, `full_address`, `road_name`, `ref_legal_dong_name`, `pnu`, `complex_name`, `heat_method_name`, `total_household_count`, `supply_ho_count`, `rcrit_pblanc_ymd`, `begin_ymd`, `end_ymd`, `winner_announce_ymd`, `total_supply_count`, `min_deposit_raw`, `min_monthly_rent_raw`, `min_down/mid/balance_raw(VARCHAR)`, `min_deposit_won`, `min_monthly_rent_won`, `amount_unit_verified`, `notice_url`, `pc_url`, `mobile_url`, `contact_text`, `content_hash`, `version_no`, `active_version_no`, `is_active` (생성컬럼), `row_version`, `active_content_hash`, `active_snapshot_json`, `pending_snapshot_json`, `index_status` | UK `(notice_kind, pblanc_id, house_sn)`; FK `ingest_run_id` | `(is_active, notice_kind, status_name, end_ymd)`, `(brtc_code, signgu_code, status_name)`, `(pblanc_id, house_sn)`, `(end_ymd)`, `FULLTEXT(title, complex_name, full_address) WITH PARSER ngram` |
| D | `outbox_event` | `id BIGINT AI` | `event_id`, `aggregate_type`, `aggregate_id`, `event_type` (`UPSERT_INDEX`/`RETIRE_INDEX`/`REBUILD_INDEX`), `payload_json`, `trace_id`, `status`, `retry_count`, `processing_started_at`, `next_retry_at`, `last_error`, `created_at`, `sent_at` | UK `(event_id)` | `(status, next_retry_at, id)`, `(status, processing_started_at)` |
| D | `rag_index_job` | `id BIGINT AI` | `source_event_id`, `job_type` (`UPSERT`/`RETIRE`), `target_type`, `target_id`, `content_hash`, `chunk_count`, `embedding_model`, `status`, `error_message`, `started_at`, `finished_at` | UK `(source_event_id)`, UK `(target_type, target_id, content_hash, job_type)` | `(target_type, target_id, status)` |
| D | `ai_analysis_log` | `id BIGINT AI` | `request_id`, `user_id`, `analysis_type`, `target_id`, `target_version_id`, `idempotency_key`, `request_hash`, `input_hash`, `user_question`, `prompt_snapshot_json`, `response_json`, `numeric_check_passed`, `status`, `model_name`, `latency_ms` | UK `(user_id, analysis_type, idempotency_key)` | `(user_id, analysis_type, target_id, input_hash, created_at DESC)`, `(request_id)` |

---

## 3. 10개 외부 API ↔ MySQL 17테이블 매핑표 및 파싱 세칙

> 2026-12-08 실응답 재대조: 10종·21개 표본이 모두 HTTP 200·업무 정상이다. 17테이블 설계는 영속 저장 필드만 수용한다. `rent_transaction`은 전월세 4종의 공통 거래 값과 단독·다가구 `totalFloorAr`를 분리한다. `building_ledger`는 표제부·총괄표제부의 핵심값만 수용한다. `housing_notice`의 원 단위 정규화는 `rentGtn`·`mtRntchrg`의 단위 확정 전까지 보류한다. `legal_dong`의 좌표는 별도 출처가 필요하다. 지자체 상세의 `basfrmList`와 Kakao 주소의 `sub_address_no`는 정상 표본에서도 없을 수 있으므로 필수값으로 강제하지 않는다. 근거: [실응답 감사](../evidence/2026-12-08_external-api-full-audit.json).

| 외부 API (검증 상태) | 외부 응답 필드 / 구조 | 대상 테이블 · 컬럼 | 파싱 및 정합성 규칙 |
|---|---|---|---|
| `15126473` 연립다세대 (`HTTP 200`) | `sggCd`, `umdNm`, `jibun`, `mhouseNm`, `houseType`, `excluUseAr`, `floor`, `buildYear`, `dealYear/Month/Day`, `deposit`, `monthlyRent`, `contractType`, `contractTerm`, `useRRRight`, `preDeposit`, `preMonthlyRent` | `rent_transaction.*` (`property_type='MULTI_FAMILY'`) | `monthlyRent=0` → `lease_type='JEONSE'`, `>0` → `'WOLSE'`. `deposit`/`preDeposit` 쉼표 제거 정수; 월/일 zero-padding; `dedupe_hash` 12속성 + `occurrence_seq` |
| `15126475` 오피스텔 (`HTTP 200`) | `sggCd`, `sggNm`, `umdNm`, `jibun`, `offiNm`, `excluUseAr`, `floor`, `buildYear`, `dealYear/Month/Day`, `deposit`, `monthlyRent`, `contractType`, `contractTerm`, `useRRRight`, `preDeposit`, `preMonthlyRent` | `rent_transaction.*` (`property_type='OFFICETEL'`) | `offiNm → building_name`; `house_sub_type=NULL` |
| `15126472` 단독/다가구 (`Swagger A · G-3`) | `sggCd`, `umdNm`, **`totalFloorAr`**(옵션), `buildYear`, `dealYear/Month/Day`, `deposit`, `monthlyRent`, `contractType`, `contractTerm`, `useRRRight`, `preDeposit`, `preMonthlyRent` | `rent_transaction.*` (`property_type='SINGLE_FAMILY'`, `total_floor_area_m2`) | `exclu_area_m2`, `jibun`, `floor`, `building_name`은 `NULL`; `totalFloorAr` 결측/0 행은 insert 전 `ingest_run.skipped_count`로 격리 스킵; 비교 시 `(sgg_code, umd_name, SINGLE_FAMILY, lease_type)` 동 전체 분포로 비교 |
| `15126474` 아파트 (`Swagger A · G-3`) | `sggCd`, `umdNm`, `jibun`, `aptNm`, `excluUseAr`, `floor`, `buildYear`, `dealYear/Month/Day`, `deposit`, `monthlyRent`, `contractType`, `contractTerm`, `useRRRight`, `preDeposit`, `preMonthlyRent` | `rent_transaction.*` (`property_type='APARTMENT'`) | `aptNm → building_name` |
| `15134735` 건축HUB (`Swagger A · G-1`) | `getBrRecapTitleInfo`/`getBrTitleInfo` (표제부/총괄표제부 22개 핵심 컬럼; `getBrExposPubuseAreaInfo` 전유부는 영속 저장 제외) | `building_ledger.*` | `INSERT ... ON DUPLICATE KEY UPDATE`; 다중 동 시 총괄 우선→최대 연면적 주건물 선택; **필지 조회(`ix_building_parcel`)는 `ORDER BY fetched_at DESC LIMIT 1`**; 30일 TTL; 위반건축물 컬럼 없음 |
| `Kakao Local` (`HTTP 200`) | `address.b_code`, `region_3depth_name`, `main_address_no`, `sub_address_no`, `mountain_yn`, `road_address.building_name` / `coord2regioncode` (`region_type='B'`) | `home_card.(bjd_code, sgg_code, bjdong_code, plat_gb_cd, bun, ji, umd_name)` | `ri` 코드(`b_code[8:10] != '00'`)는 `LEFT(b_code,8)+'00'`으로 읍면 집계 매핑; **`(x, y)` 좌표 DB 저장 금지** |
| `15077871` 법정동 (`Swagger A · G-3`) + **SGIS/VWorld 경계 중심점** | `region_cd`, `sido_cd`, `sgg_cd`, `umd_cd`, `locatadd_nm` + 통계청 SGIS/국토부 VWorld 읍면동 폴리곤 중심점 | `legal_dong.*` | `15077871`은 좌표 미제공이므로 행정경계 도형 중심점 파일로 `center_lat/lng`(`coord_source='SGIS_VWORLD_CENTROID'`) 정적 시드; `dong_level='UMD'`만 핀 노출 |
| `15108347` 복지로 지자체 (`HTTP 200`) | 목록 `servId`, `servNm`, `servDtlLink`, `ctpvNm`, `sggNm`, `bizChrDeptNm`, `lifeNmArray`, `intrsThemaNmArray`, `trgterIndvdlNmArray`, `sprtCycNm`, `srvPvsnNm`, `aplyMtdNm`, `lastModYmd` / 상세 `enfcBgng/EndYmd`, `servDgst`, `sprtTrgtCn`, `slctCritCn`, `alwServCn`, `aplyMtdCn`, **`inqplCtadrList`/`baslawList`/`basfrmList`(`wlfareInfoDtlCd`, `wlfareInfoReldNm`, `wlfareInfoReldCn`)** | `policy.*`, `policy_version.*`, `policy_resource.*`, `policy_rule.*` | **`servDtlLink` 목록 전용**; `<applmetList>` 없음(`<aplyMtdCn>` 텍스트 사용); 하위 태그는 `<wlfareInfoDtlCd>`·`<wlfareInfoReldNm>`·`<wlfareInfoReldCn>`으로 파싱 |
| `15090532` 복지로 중앙부처 (`HTTP 200`) | 목록 `servId`, `servNm`, `servDtlLink`, `jurMnofNm`, `jurOrgNm`, `lifeArray`, `trgterIndvdlArray`, `intrsThemaArray`, `onapPsbltYn`, `rprsCtadr`, `svcfrstRegTs`, `inqNum` / 상세 `wlfareInfoOutlCn`, `tgtrDtlCn`, `slctCritCn`, `alwServCn`, `crtrYr`, **`applmetList[]`/`basfrmList[]`/`inqplCtadrList[]`/`inqplHmpgReldList[]`/`baslawList[]`(`servSeCode`, `servSeDetailNm`, `servSeDetailLink`)** | `policy.*`, `policy_version.*`, `policy_resource.*`, `policy_rule.*` | 주거(`040`) 36건 일 1회 상세 순회해 `content_hash` 비교(`ingest_run.api_call_count` 누적 추적); 하위 태그는 `<servSeCode>`·`<servSeDetailNm>`·`<servSeDetailLink>`로 파싱 |
| `15108420` 마이홈 (`Swagger A · G-2`) | 임대 32필드·분양 27필드 전체 (`pblancId`, `houseSn`, `beforePblancId`, `sttusNm`, `pblancNm`, `suplyInsttNm`, `houseTyNm`, `suplyTyNm`, `hsmpNm`, `brtcNm`, `signguNm`, `fullAdres`, `rnCodeNm`, `refrnLegaldongNm`, `pnu`, `heatMthdNm`, `totHshldCo`, `suplyHoCo`, `rcritPblancDe`, `beginDe`, `endDe`, `przwnerPresnatnDe`, `sumSuplyCo`, `rentGtn`, `mtRntchrg`, `enty`, `prtpay`, `surlus`, `url`, `pcUrl`, `mobileUrl`, `refrnc`) | `housing_notice.*` | `brtc_code`/`signgu_code`는 `legal_dong`(`sido_name=brtcNm`, `sigungu_name=signguNm`, 폴백 `LEFT(pnu,5)→sgg_code`) 및 `15108420_code-table`에서 파생. 변경 시 `pending_snapshot_json` 적재→TX2에서 `row_version`·`content_hash`·`active_version_no` CAS로 `active_snapshot_json` 및 스칼라 필터 컬럼 원자 교체(밀린 `v1`은 `RETIRE_INDEX`). `min_deposit_won`은 `G-2` 후 채움 |

### `rent_stat.area_bucket` 구간 및 일일 쿼터(`ingest_run.api_call_count`) 규칙
- **`rent_stat.area_bucket` 허용 구간 (`ENUM CHECK`)**: `ALL` (법정동 전체 요약 및 `SINGLE_FAMILY` 동 전체 분포), `UNDER_20` (`exclu_area_m2 < 20`), `20_40` (`20 <= exclu_area_m2 < 40`), `40_60` (`40 <= exclu_area_m2 < 60`), `OVER_60` (`exclu_area_m2 >= 60`).
- **배치 호출 횟수(`ingest_run.api_call_count`)**: 시군구/정책 단위 청크 커밋 TX마다 DB에 누적 갱신하며, 공공데이터포털 쿼터 리셋 시각인 **KST 자정(`+09:00`, UTC 전일 `15:00`)** 기준으로 일일 합계를 조회해 `DAILY_QUOTA_<SOURCE>` 상한과 대조한다.

### `rent_transaction.dedupe_hash` 12개 정규화 속성 및 페이지네이션 규칙
- **12개 정규화 속성** (SHA-256 hex 64자): `source | property_type | sgg_code | umd_name | coalesce(jibun,'') | coalesce(building_name,'') | coalesce(floor,0) | coalesce(exclu_area_m2, total_floor_area_m2, 0.00) | deal_date | deposit_manwon | monthly_rent_manwon | coalesce(contract_type,'')`
- **배치 페이지네이션 및 `occurrence_seq` 일관성**: `numOfRows=1000`, `pageNo=1..N` (`pageNo * numOfRows >= totalCount`까지 API 오류 0건 완주) 전체 월/시군구 데이터를 수집한 뒤 결정적 순서로 그룹별 `occurrence_seq = 1, 2, ...`를 부여해 업서트(`ingest_run_id = :runId` 갱신)한다. 해당 `(source, sgg_code, deal_ym)` 전체 페이지가 무오류 완료된 직후 동일 로컬 TX에서 **`DELETE FROM rent_transaction WHERE source = :src AND sgg_code = :sgg AND deal_ym = :ym AND (ingest_run_id IS NULL OR ingest_run_id <> :runId)`** 를 실행해 신고 취소·삭제된 구 거래 및 축소된 `occurrence_seq` 잔여 행을 안전하게 정리한다. (v1.3.1: SQL에서 `NULL <> :runId`는 NULL로 평가되어 삭제 대상에서 빠지므로, `ingest_run_id IS NULL` 조건을 추가해 과거 배치 이전에 `NULL`로 적재된 행도 정리 대상에 포함한다.)

---

## 4. MySQL 8.4 DDL 정본 (Flyway `V1` ~ `V6` 실행 순서)

```sql
-- ============================================================================
-- V1__init_common_master.sql
-- ============================================================================
CREATE TABLE legal_dong (
  bjd_code CHAR(10) NOT NULL,
  sgg_code CHAR(5) NOT NULL,
  bjdong_code CHAR(5) NOT NULL,
  ri_code CHAR(2) NOT NULL DEFAULT '00',
  dong_level VARCHAR(10) NOT NULL DEFAULT 'UMD',
  sido_name VARCHAR(60) NOT NULL,
  sigungu_name VARCHAR(60) NOT NULL,
  umd_name VARCHAR(80) NOT NULL,
  myhome_brtc_code VARCHAR(10) NULL,
  myhome_signgu_code VARCHAR(10) NULL,
  center_lat DECIMAL(9,6) NULL,
  center_lng DECIMAL(9,6) NULL,
  coord_source VARCHAR(80) NOT NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (bjd_code),
  KEY ix_legal_dong_sgg_umd (sgg_code, umd_name, dong_level),
  KEY ix_legal_dong_bounds (dong_level, center_lat, center_lng),
  KEY ix_legal_dong_myhome (myhome_brtc_code, myhome_signgu_code),
  CONSTRAINT ck_legal_dong_bjd CHECK (bjd_code REGEXP '^[0-9]{10}$'),
  CONSTRAINT ck_legal_dong_sgg CHECK (sgg_code REGEXP '^[0-9]{5}$'),
  CONSTRAINT ck_legal_dong_umd_cd CHECK (bjdong_code REGEXP '^[0-9]{5}$'),
  CONSTRAINT ck_legal_dong_level CHECK (dong_level IN ('SIDO','SGG','UMD','RI')),
  CONSTRAINT ck_legal_dong_umd_coords CHECK (dong_level <> 'UMD' OR (center_lat IS NOT NULL AND center_lng IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE ingest_run (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  source VARCHAR(40) NOT NULL,
  requested_month CHAR(6) NULL,
  scope_key VARCHAR(160) NOT NULL,
  status VARCHAR(20) NOT NULL,
  active_source VARCHAR(40) GENERATED ALWAYS AS (IF(status = 'RUNNING', source, NULL)) STORED,
  api_call_count INT UNSIGNED NOT NULL DEFAULT 0,
  fetched_count INT UNSIGNED NOT NULL DEFAULT 0,
  inserted_count INT UNSIGNED NOT NULL DEFAULT 0,
  updated_count INT UNSIGNED NOT NULL DEFAULT 0,
  skipped_count INT UNSIGNED NOT NULL DEFAULT 0,
  error_code VARCHAR(60) NULL,
  error_message TEXT NULL,
  started_at DATETIME(6) NOT NULL,
  finished_at DATETIME(6) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_ingest_running_source (active_source),
  KEY ix_ingest_run_source_month (source, requested_month, status),
  KEY ix_ingest_run_status_started (status, started_at),
  CONSTRAINT ck_ingest_run_source CHECK (source IN ('RTMS_RH_RENT','RTMS_OFFI_RENT','RTMS_SH_RENT','RTMS_APT_RENT','BOKJIRO_LOCAL','BOKJIRO_NATIONAL','MYHOME_RENTAL','MYHOME_SALE','LEGAL_DONG_MASTER')),
  CONSTRAINT ck_ingest_run_status CHECK (status IN ('RUNNING','SUCCEEDED','PARTIAL_FAILED','FAILED')),
  CONSTRAINT ck_ingest_run_month CHECK (requested_month IS NULL OR (requested_month REGEXP '^[0-9]{4}(0[1-9]|1[0-2])$'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE median_income_reference (
  base_year SMALLINT UNSIGNED NOT NULL,
  household_size TINYINT UNSIGNED NOT NULL,
  median_monthly_won INT UNSIGNED NOT NULL,
  pct_50_won INT UNSIGNED NOT NULL,
  pct_100_won INT UNSIGNED NOT NULL,
  pct_150_won INT UNSIGNED NOT NULL,
  source_notice VARCHAR(160) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (base_year, household_size),
  CONSTRAINT ck_median_income_size CHECK (household_size BETWEEN 1 AND 10)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- V2__init_feat1_tables.sql
-- ============================================================================
CREATE TABLE building_ledger (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  mgm_bldrgst_pk VARCHAR(40) NOT NULL,
  sgg_code CHAR(5) NOT NULL,
  bjdong_code CHAR(5) NOT NULL,
  plat_gb_cd CHAR(1) NOT NULL DEFAULT '0',
  bun CHAR(4) NOT NULL,
  ji CHAR(4) NOT NULL DEFAULT '0000',
  building_name VARCHAR(120) NULL,
  plat_plc VARCHAR(255) NULL,
  new_plat_plc VARCHAR(255) NULL,
  main_purpose_cd VARCHAR(10) NULL,
  main_purpose_name VARCHAR(100) NULL,
  etc_purpose VARCHAR(200) NULL,
  structure_name VARCHAR(100) NULL,
  use_approval_ymd CHAR(8) NULL,
  ground_floors SMALLINT NULL,
  underground_floors SMALLINT NULL,
  household_cnt INT UNSIGNED NULL,
  family_cnt INT UNSIGNED NULL,
  ho_cnt INT UNSIGNED NULL,
  total_area_m2 DECIMAL(10,2) NULL,
  plat_area_m2 DECIMAL(10,2) NULL,
  arch_area_m2 DECIMAL(10,2) NULL,
  source_payload_hash CHAR(64) NOT NULL,
  fetched_at DATETIME(6) NOT NULL,
  expires_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_building_mgm_pk (mgm_bldrgst_pk),
  KEY ix_building_parcel (sgg_code, bjdong_code, plat_gb_cd, bun, ji),
  KEY ix_building_expires (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE home_card (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id BIGINT UNSIGNED NOT NULL,
  building_ledger_id BIGINT UNSIGNED NULL,
  card_label VARCHAR(80) NULL,
  address_text VARCHAR(255) NOT NULL,
  bjd_code CHAR(10) NOT NULL,
  sgg_code CHAR(5) NOT NULL,
  bjdong_code CHAR(5) NOT NULL,
  plat_gb_cd CHAR(1) NULL,
  bun CHAR(4) NULL,
  ji CHAR(4) NULL,
  umd_name VARCHAR(80) NOT NULL,
  property_type VARCHAR(20) NOT NULL,
  lease_type VARCHAR(10) NOT NULL,
  area_m2 DECIMAL(8,2) NOT NULL,
  deposit_manwon INT UNSIGNED NOT NULL,
  monthly_rent_manwon INT UNSIGNED NOT NULL,
  maintenance_fee_manwon INT UNSIGNED NOT NULL DEFAULT 0,
  idempotency_key VARCHAR(80) NULL,
  request_hash CHAR(64) NULL,
  -- card_label만 변경 시 갱신하지 않고 유형/임차유형/면적/보증금/월세/관리비 변경 시에만 갱신해 isStaleComparedToCard를 판정
  terms_updated_at DATETIME(6) NOT NULL,
  deleted_at DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  -- v1.3.1: MySQL UNIQUE는 NULL을 중복으로 보지 않는다. idempotency_key=NULL로 여러 번 호출하면 중복 카드가 여러 개 생길 수 있다 — 의도된 동작(멱등키를 안 보낸 호출은 매번 새 카드로 취급)이며, 중복 방지가 필요하면 클라이언트가 반드시 idempotency_key를 채워 보내야 한다.
  UNIQUE KEY uk_home_card_idem (user_id, idempotency_key),
  KEY ix_home_card_user_active (user_id, deleted_at, created_at DESC),
  CONSTRAINT fk_home_card_building FOREIGN KEY (building_ledger_id) REFERENCES building_ledger(id),
  CONSTRAINT ck_home_card_type CHECK (property_type IN ('MULTI_FAMILY','OFFICETEL','SINGLE_FAMILY','APARTMENT')),
  CONSTRAINT ck_home_card_lease_type CHECK (lease_type IN ('JEONSE','WOLSE')),
  CONSTRAINT ck_home_card_lease_consistency CHECK ((lease_type = 'JEONSE' AND monthly_rent_manwon = 0) OR (lease_type = 'WOLSE' AND monthly_rent_manwon > 0)),
  CONSTRAINT ck_home_card_area CHECK (area_m2 > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE rent_transaction (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  ingest_run_id BIGINT UNSIGNED NULL,
  source VARCHAR(40) NOT NULL,
  property_type VARCHAR(20) NOT NULL,
  lease_type VARCHAR(10) NOT NULL,
  house_sub_type VARCHAR(20) NULL,
  sgg_code CHAR(5) NOT NULL,
  umd_name VARCHAR(80) NOT NULL,
  jibun VARCHAR(40) NULL,
  building_name VARCHAR(120) NULL,
  floor SMALLINT NULL,
  build_year SMALLINT UNSIGNED NULL,
  exclu_area_m2 DECIMAL(8,2) NULL,
  total_floor_area_m2 DECIMAL(8,2) NULL,
  deal_ym CHAR(6) NOT NULL,
  deal_date DATE NOT NULL,
  deposit_manwon INT UNSIGNED NOT NULL,
  monthly_rent_manwon INT UNSIGNED NOT NULL,
  contract_type VARCHAR(20) NULL,
  contract_term VARCHAR(40) NULL,
  use_rr_right VARCHAR(20) NULL,
  pre_deposit_manwon INT UNSIGNED NULL,
  pre_monthly_rent_manwon INT UNSIGNED NULL,
  dedupe_hash CHAR(64) NOT NULL,
  occurrence_seq SMALLINT UNSIGNED NOT NULL DEFAULT 1,
  ingested_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_rent_dedupe (source, sgg_code, deal_ym, dedupe_hash, occurrence_seq),
  KEY ix_rent_dong_date (sgg_code, umd_name, deal_date, property_type, lease_type),
  KEY ix_rent_compare (property_type, lease_type, sgg_code, umd_name, deal_date, exclu_area_m2),
  KEY ix_rent_sh_compare (property_type, lease_type, sgg_code, umd_name, deal_date, total_floor_area_m2),
  CONSTRAINT fk_rent_ingest_run FOREIGN KEY (ingest_run_id) REFERENCES ingest_run(id),
  CONSTRAINT ck_rent_source CHECK (source IN ('RTMS_RH_RENT','RTMS_OFFI_RENT','RTMS_SH_RENT','RTMS_APT_RENT')),
  CONSTRAINT ck_rent_type CHECK (property_type IN ('MULTI_FAMILY','OFFICETEL','SINGLE_FAMILY','APARTMENT')),
  CONSTRAINT ck_rent_lease_type CHECK (lease_type IN ('JEONSE','WOLSE')),
  CONSTRAINT ck_rent_lease_consistency CHECK ((lease_type = 'JEONSE' AND monthly_rent_manwon = 0) OR (lease_type = 'WOLSE' AND monthly_rent_manwon > 0)),
  -- v1.3.1: MySQL CHECK에서 NULL 비교는 "통과"로 취급되므로, 두 컬럼이 전부 NULL이면 기존 식은 막지 못했다(COALESCE로 보강).
  CONSTRAINT ck_rent_area_present CHECK (COALESCE(exclu_area_m2, 0) > 0 OR COALESCE(total_floor_area_m2, 0) > 0),
  CONSTRAINT ck_rent_occ CHECK (occurrence_seq >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE rent_stat (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  ingest_run_id BIGINT UNSIGNED NULL,
  sgg_code CHAR(5) NOT NULL,
  umd_name VARCHAR(80) NOT NULL,
  property_type VARCHAR(20) NOT NULL,
  lease_type VARCHAR(10) NOT NULL,
  area_bucket VARCHAR(20) NOT NULL,
  window_months TINYINT UNSIGNED NOT NULL DEFAULT 12,
  sample_count INT UNSIGNED NOT NULL DEFAULT 0,
  sample_status VARCHAR(20) NOT NULL,
  deposit_p25_manwon INT UNSIGNED NULL,
  deposit_median_manwon INT UNSIGNED NULL,
  deposit_p75_manwon INT UNSIGNED NULL,
  rent_min_manwon INT UNSIGNED NULL,
  rent_p25_manwon INT UNSIGNED NULL,
  rent_median_manwon INT UNSIGNED NULL,
  rent_p75_manwon INT UNSIGNED NULL,
  rent_max_manwon INT UNSIGNED NULL,
  as_of DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_rent_stat_key (sgg_code, umd_name, property_type, lease_type, area_bucket, window_months),
  KEY ix_rent_stat_lookup (sgg_code, property_type, lease_type, window_months),
  CONSTRAINT fk_rent_stat_ingest_run FOREIGN KEY (ingest_run_id) REFERENCES ingest_run(id),
  CONSTRAINT ck_rent_stat_type CHECK (property_type IN ('MULTI_FAMILY','OFFICETEL','SINGLE_FAMILY','APARTMENT','ALL')),
  CONSTRAINT ck_rent_stat_lease CHECK (lease_type IN ('JEONSE','WOLSE')),
  CONSTRAINT ck_rent_stat_window CHECK (window_months IN (3,6,12,24)),
  CONSTRAINT ck_rent_stat_area_bucket CHECK (area_bucket IN ('ALL','UNDER_20','20_40','40_60','OVER_60')),
  CONSTRAINT ck_rent_stat_status CHECK (sample_status IN ('NORMAL','INSUFFICIENT','EMPTY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE expense_analysis (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  home_card_id BIGINT UNSIGNED NOT NULL,
  user_id BIGINT UNSIGNED NOT NULL,
  monthly_rent_manwon INT UNSIGNED NOT NULL,
  maintenance_fee_manwon INT UNSIGNED NOT NULL,
  loan_principal_manwon INT UNSIGNED NOT NULL DEFAULT 0,
  loan_annual_rate_pct DECIMAL(5,3) NOT NULL DEFAULT 0.000,
  loan_repayment_type VARCHAR(20) NOT NULL DEFAULT 'INTEREST_ONLY',
  loan_term_months SMALLINT UNSIGNED NULL,
  manual_loan_payment_manwon INT UNSIGNED NULL,
  calculated_loan_payment_manwon INT UNSIGNED NOT NULL DEFAULT 0,
  total_monthly_burden_manwon INT UNSIGNED NOT NULL,
  income_band VARCHAR(30) NULL,
  comparison_sample_count INT UNSIGNED NOT NULL DEFAULT 0,
  comparison_median_rent_manwon INT UNSIGNED NULL,
  idempotency_key VARCHAR(80) NULL,
  request_hash CHAR(64) NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  -- v1.3.1: home_card와 동일하게 idempotency_key=NULL은 중복으로 취급되지 않는다(의도된 동작) — 중복 방지가 필요하면 클라이언트가 idempotency_key를 채워 보내야 한다.
  UNIQUE KEY uk_expense_idem (user_id, idempotency_key),
  KEY ix_expense_card_created (home_card_id, created_at DESC),
  CONSTRAINT fk_expense_home_card FOREIGN KEY (home_card_id) REFERENCES home_card(id),
  CONSTRAINT ck_expense_repayment CHECK (loan_repayment_type IN ('INTEREST_ONLY','EQUAL_P_I','MANUAL')),
  CONSTRAINT ck_expense_manual_payment CHECK ((loan_repayment_type = 'MANUAL' AND manual_loan_payment_manwon IS NOT NULL) OR (loan_repayment_type <> 'MANUAL' AND manual_loan_payment_manwon IS NULL)),
  CONSTRAINT ck_expense_rate CHECK (loan_annual_rate_pct >= 0 AND loan_annual_rate_pct <= 50.000)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- V3__init_feat2_policy_tables.sql
-- ============================================================================
CREATE TABLE user_profile (
  user_id BIGINT UNSIGNED NOT NULL,
  age_band VARCHAR(20) NULL,
  birth_year SMALLINT UNSIGNED NULL,
  region_sido VARCHAR(60) NULL,
  region_sigungu VARCHAR(60) NULL,
  bjd_code CHAR(10) NULL,
  preferred_regions_json JSON NULL,
  household_type VARCHAR(30) NULL,
  household_size TINYINT UNSIGNED NULL,
  income_band VARCHAR(30) NULL,
  is_homeless TINYINT(1) NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (user_id),
  KEY ix_profile_region_updated (region_sido, region_sigungu, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE policy (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  source VARCHAR(40) NOT NULL,
  external_id VARCHAR(160) NOT NULL,
  title VARCHAR(255) NOT NULL,
  region_sido VARCHAR(60) NULL,
  region_sigungu VARCHAR(60) NULL,
  dept_name VARCHAR(160) NULL,
  life_tags VARCHAR(200) NULL,
  theme_tags VARCHAR(255) NULL,
  target_group_tags VARCHAR(255) NULL,
  support_cycle VARCHAR(40) NULL,
  provision_type VARCHAR(60) NULL,
  apply_method VARCHAR(80) NULL,
  online_apply_yn CHAR(1) NULL,
  inquiry_count INT UNSIGNED NOT NULL DEFAULT 0,
  detail_url VARCHAR(1000) NOT NULL,
  active_version_id BIGINT UNSIGNED NULL,
  active_version_no INT UNSIGNED NOT NULL DEFAULT 0,
  row_version INT UNSIGNED NOT NULL DEFAULT 0,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_policy_source_external (source, external_id),
  KEY ix_policy_region_source (region_sido, region_sigungu, source),
  FULLTEXT KEY fx_policy_title (title) WITH PARSER ngram,
  CONSTRAINT ck_policy_source CHECK (source IN ('BOKJIRO_LOCAL','BOKJIRO_NATIONAL'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE policy_version (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  policy_id BIGINT UNSIGNED NOT NULL,
  ingest_run_id BIGINT UNSIGNED NULL,
  version_no INT UNSIGNED NOT NULL,
  title VARCHAR(255) NOT NULL,
  content_hash CHAR(64) NOT NULL,
  source_modified_ymd CHAR(8) NULL,
  effective_start_ymd CHAR(8) NULL,
  effective_end_ymd CHAR(8) NULL,
  summary_text TEXT NULL,
  target_text TEXT NULL,
  selection_text TEXT NULL,
  benefit_text TEXT NULL,
  application_text TEXT NULL,
  contact_text VARCHAR(255) NULL,
  source_crtr_yr CHAR(4) NULL,
  rule_status VARCHAR(20) NOT NULL DEFAULT 'DONE',
  index_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  status VARCHAR(20) NOT NULL,
  last_checked_at DATETIME(6) NOT NULL,
  activated_at DATETIME(6) NULL,
  PRIMARY KEY (id),
  -- 비고유 인덱스: Runbook #5 긴급 롤백(version_no = MAX+1) 및 CURATED_RULE 재발행 허용 (중복 억제는 앱에서 직전 ACTIVE/최신 버전 해시만 비교)
  KEY ix_policy_version_hash (policy_id, content_hash),
  UNIQUE KEY uk_policy_version_no (policy_id, version_no),
  UNIQUE KEY uk_policy_version_owner (policy_id, id),
  KEY ix_policy_version_active (policy_id, status, last_checked_at),
  FULLTEXT KEY fx_pv_search (title, summary_text, target_text, benefit_text) WITH PARSER ngram,
  CONSTRAINT fk_policy_version_policy FOREIGN KEY (policy_id) REFERENCES policy(id),
  CONSTRAINT fk_policy_version_ingest_run FOREIGN KEY (ingest_run_id) REFERENCES ingest_run(id),
  CONSTRAINT ck_pv_rule_status CHECK (rule_status IN ('PENDING','DONE','FAILED')),
  CONSTRAINT ck_pv_index_status CHECK (index_status IN ('PENDING','DONE','FAILED')),
  CONSTRAINT ck_pv_status CHECK (status IN ('DRAFT','INDEXING','READY','ACTIVE','SUPERSEDED','SOURCE_MISSING','FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE policy_resource (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  policy_version_id BIGINT UNSIGNED NOT NULL,
  resource_type VARCHAR(20) NOT NULL,
  display_order SMALLINT UNSIGNED NOT NULL DEFAULT 1,
  service_code VARCHAR(20) NULL,
  title VARCHAR(255) NOT NULL,
  description TEXT NULL,
  resource_url VARCHAR(1000) NULL,
  PRIMARY KEY (id),
  KEY ix_policy_res_ver_type (policy_version_id, resource_type, display_order),
  CONSTRAINT fk_policy_res_version FOREIGN KEY (policy_version_id) REFERENCES policy_version(id) ON DELETE CASCADE,
  CONSTRAINT ck_policy_res_type CHECK (resource_type IN ('APPLY_STEP','REQUIRED_FORM','CONTACT','WEBSITE','BASE_LAW'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE policy_rule (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  policy_version_id BIGINT UNSIGNED NOT NULL,
  rule_key VARCHAR(40) NOT NULL,
  operator VARCHAR(20) NOT NULL,
  rule_value_json JSON NOT NULL,
  rule_origin VARCHAR(20) NOT NULL,
  is_mandatory TINYINT(1) NOT NULL DEFAULT 1,
  evidence_excerpt VARCHAR(500) NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  KEY ix_policy_rule_ver_key (policy_version_id, rule_key),
  CONSTRAINT fk_policy_rule_version FOREIGN KEY (policy_version_id) REFERENCES policy_version(id) ON DELETE CASCADE,
  CONSTRAINT ck_policy_rule_key CHECK (rule_key IN ('AGE_RANGE','REGION_SIDO','REGION_SIGUNGU','HOUSEHOLD_TYPE','INCOME_BAND','HOMELESS_ONLY','TEXT_ONLY')),
  CONSTRAINT ck_policy_rule_op CHECK (operator IN ('BETWEEN','IN','EQ','LTE','REVIEW_ONLY')),
  CONSTRAINT ck_policy_rule_origin CHECK (rule_origin IN ('META_TAG','CURATED_RULE','UNSTRUCTURED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- V4__init_feat2_notice_table.sql
-- ============================================================================
CREATE TABLE housing_notice (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  ingest_run_id BIGINT UNSIGNED NULL,
  notice_kind VARCHAR(20) NOT NULL,
  pblanc_id VARCHAR(60) NOT NULL,
  house_sn INT UNSIGNED NOT NULL DEFAULT 0,
  before_pblanc_id VARCHAR(60) NULL,
  status_name VARCHAR(40) NULL,
  title VARCHAR(300) NOT NULL,
  supply_instt_name VARCHAR(120) NULL,
  house_type_name VARCHAR(80) NULL,
  supply_type_name VARCHAR(80) NULL,
  brtc_code VARCHAR(10) NULL,
  brtc_name VARCHAR(60) NULL,
  signgu_code VARCHAR(10) NULL,
  signgu_name VARCHAR(60) NULL,
  full_address VARCHAR(300) NULL,
  road_name VARCHAR(120) NULL,
  ref_legal_dong_name VARCHAR(80) NULL,
  pnu VARCHAR(30) NULL,
  complex_name VARCHAR(160) NULL,
  heat_method_name VARCHAR(60) NULL,
  total_household_count INT UNSIGNED NULL,
  supply_ho_count VARCHAR(40) NULL,
  rcrit_pblanc_ymd CHAR(8) NULL,
  begin_ymd CHAR(8) NULL,
  end_ymd CHAR(8) NULL,
  winner_announce_ymd CHAR(8) NULL,
  total_supply_count INT UNSIGNED NULL,
  min_deposit_raw BIGINT NULL,
  min_monthly_rent_raw BIGINT NULL,
  min_down_payment_raw VARCHAR(120) NULL,
  min_mid_payment_raw VARCHAR(120) NULL,
  min_balance_raw VARCHAR(120) NULL,
  min_deposit_won BIGINT UNSIGNED NULL,
  min_monthly_rent_won BIGINT UNSIGNED NULL,
  amount_unit_verified TINYINT(1) NOT NULL DEFAULT 0,
  notice_url VARCHAR(1000) NULL,
  pc_url VARCHAR(1000) NULL,
  mobile_url VARCHAR(1000) NULL,
  contact_text VARCHAR(255) NULL,
  content_hash CHAR(64) NOT NULL,
  version_no INT UNSIGNED NOT NULL DEFAULT 1,
  active_version_no INT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) GENERATED ALWAYS AS (IF(active_version_no > 0, 1, 0)) STORED,
  row_version INT UNSIGNED NOT NULL DEFAULT 0,
  active_content_hash CHAR(64) NULL,
  active_snapshot_json JSON NULL,
  pending_snapshot_json JSON NULL,
  index_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  last_checked_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_housing_notice_ext (notice_kind, pblanc_id, house_sn),
  KEY ix_housing_notice_active_end (is_active, notice_kind, status_name, end_ymd),
  KEY ix_housing_notice_region (brtc_code, signgu_code, status_name),
  KEY ix_housing_notice_pblanc (pblanc_id, house_sn),
  KEY ix_housing_notice_end (end_ymd),
  FULLTEXT KEY fx_notice_search (title, complex_name, full_address) WITH PARSER ngram,
  CONSTRAINT fk_housing_notice_ingest FOREIGN KEY (ingest_run_id) REFERENCES ingest_run(id),
  CONSTRAINT ck_housing_notice_kind CHECK (notice_kind IN ('RENTAL','SALE')),
  CONSTRAINT ck_housing_notice_idx CHECK (index_status IN ('PENDING','DONE','FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- V5__init_outbox_rag_ai_tables.sql
-- ============================================================================
CREATE TABLE outbox_event (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  event_id CHAR(36) NOT NULL,
  aggregate_type VARCHAR(30) NOT NULL,
  aggregate_id BIGINT UNSIGNED NOT NULL,
  event_type VARCHAR(40) NOT NULL,
  payload_json JSON NOT NULL,
  trace_id VARCHAR(64) NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'NEW',
  retry_count SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  processing_started_at DATETIME(6) NULL,
  next_retry_at DATETIME(6) NOT NULL,
  last_error VARCHAR(500) NULL,
  created_at DATETIME(6) NOT NULL,
  sent_at DATETIME(6) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_outbox_event_id (event_id),
  KEY ix_outbox_poll (status, next_retry_at, id),
  KEY ix_outbox_processing (status, processing_started_at),
  CONSTRAINT ck_outbox_agg CHECK (aggregate_type IN ('POLICY_VERSION','HOUSING_NOTICE')),
  CONSTRAINT ck_outbox_type CHECK (event_type IN ('UPSERT_INDEX','RETIRE_INDEX','REBUILD_INDEX')),
  CONSTRAINT ck_outbox_status CHECK (status IN ('NEW','PROCESSING','SENT','RETRY','DEAD_LETTER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE rag_index_job (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  source_event_id CHAR(36) NOT NULL,
  job_type VARCHAR(10) NOT NULL DEFAULT 'UPSERT',
  target_type VARCHAR(30) NOT NULL,
  target_id BIGINT UNSIGNED NOT NULL,
  content_hash CHAR(64) NOT NULL,
  chunk_count INT UNSIGNED NOT NULL DEFAULT 0,
  embedding_model VARCHAR(80) NULL,
  status VARCHAR(20) NOT NULL,
  error_message VARCHAR(500) NULL,
  started_at DATETIME(6) NOT NULL,
  finished_at DATETIME(6) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_rag_job_idempotency (source_event_id),
  -- v1.3.1: FAILED 상태였던 작업을 동일 content_hash로 재시도할 때 이 UK가 재삽입(INSERT)을 막는다.
  -- 재시도는 반드시 기존 행을 UPDATE(status/started_at/finished_at 갱신)해야 하며, 새 행을 INSERT하면 안 된다.
  -- REBUILD_INDEX(outbox_event.event_type)는 색인을 다시 만드는 것이므로 job_type='UPSERT'로 매핑한다(ck_rag_job_type에 별도 값 없음).
  UNIQUE KEY uk_rag_target (target_type, target_id, content_hash, job_type),
  KEY ix_rag_target_status (target_type, target_id, status),
  CONSTRAINT ck_rag_job_type CHECK (job_type IN ('UPSERT','RETIRE')),
  CONSTRAINT ck_rag_target_type CHECK (target_type IN ('POLICY_VERSION','HOUSING_NOTICE')),
  CONSTRAINT ck_rag_job_status CHECK (status IN ('RUNNING','SUCCEEDED','FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE ai_analysis_log (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  request_id VARCHAR(64) NOT NULL,
  user_id BIGINT UNSIGNED NULL,
  analysis_type VARCHAR(30) NOT NULL,
  target_id BIGINT UNSIGNED NOT NULL,
  target_version_id BIGINT UNSIGNED NULL,
  idempotency_key VARCHAR(80) NULL,
  request_hash CHAR(64) NULL,
  input_hash CHAR(64) NOT NULL,
  user_question VARCHAR(500) NULL,
  prompt_snapshot_json JSON NOT NULL,
  response_json JSON NULL,
  numeric_check_passed TINYINT(1) NULL,
  status VARCHAR(30) NOT NULL,
  model_name VARCHAR(80) NULL,
  latency_ms INT UNSIGNED NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  -- 일시 AI 장애(status='PROVIDER_FAILED')는 idempotency_key=NULL로 저장해 사용자 수동 재시도를 차단하지 않는다.
  UNIQUE KEY uk_ai_log_idem (user_id, analysis_type, idempotency_key),
  KEY ix_ai_log_cache (user_id, analysis_type, target_id, input_hash, created_at DESC),
  KEY ix_ai_log_req (request_id),
  CONSTRAINT ck_ai_type CHECK (analysis_type IN ('F1_HOUSING_EXPENSE','F2_POLICY_QA','F2_NOTICE_QA')),
  CONSTRAINT ck_ai_status CHECK (status IN ('SUCCEEDED','DEFERRED_INSUFFICIENT_DATA','GUARDRAIL_BLOCKED','PROVIDER_FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- V6__add_policy_active_version_fk.sql
-- ============================================================================
ALTER TABLE policy
  ADD CONSTRAINT fk_policy_active_version
  FOREIGN KEY (id, active_version_id) REFERENCES policy_version(policy_id, id);
```

---

## 5. 의도적으로 생성하지 않는 모델 (Overengineering 방지)

- **`geo_cache`**: 카카오 API `(x, y)` 좌표 DB 저장 약관 제한을 준수하기 위해 생성하지 않으며 공공 SGIS/VWorld 중심점 마스터 `legal_dong`으로 대체한다.
- **`processed_event`**: Outbox 소비 멱등키 역할을 `rag_index_job.uk_rag_job_idempotency(source_event_id)`가 직접 겸하므로 별도 중복 테이블을 두지 않는다.
- **`eligibility_result`**: 사용자 프로필과 `policy_rule` 매칭 판정은 항상 최신 활성 버전 기준 read-only 계산으로 유지한다.
- **임베딩 벡터(`policy_chunk`) MySQL 저장**: 벡터 임베딩과 청크 검색은 Python Chroma 영구 볼륨에 두고 MySQL `rag_index_job`에는 작업·`content_hash`·상태만 기록한다.
