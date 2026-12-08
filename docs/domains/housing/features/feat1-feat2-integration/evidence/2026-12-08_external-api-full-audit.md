# Feature 1·2 전체 외부 API 전수 조사 및 기획서 대비 데이터 갭 감사 (2026-12-08)

> **재검증 정정 (2026-12-08):** `.env` 인증으로 21개 호출 표본 모두 HTTP 200·업무 정상(`SUCCESS`) 확인. 이전의 5종 활용신청 대기/403 표기는 당시 기록이며 현재 상태가 아니다. 건축HUB는 삼성동 159 표제부 9건·총괄표제부 1건, 잠실동 40 전유공용면적 10,502건을 확인했다. 마이홈 임대 243건·분양 72건은 JSON `response.header.resultCode=00`, 법정동 88건은 XML `INFO-0`이다. 상세 필드 존재 여부는 동봉 JSON을 따른다. 실제 DB 배치 적재 및 전체 지역·기간 커버리지는 별도 검증 대상이다.

| 항목 | 내용 |
|---|---|
| 방법 | 루트 `.env` 인증키로 10개 외부 API(15개 오퍼레이션, 총 21개 표본) 직접 호출(`verify_housing_api_fields.py`) + 포털 내장 Swagger 2.0 정본 전수 대조 + `청년주거안심AI비서_기획서_초안.pdf` 대조 |
| 최고 등급 | A (21개 표본 전부 HTTP 200·업무 정상; Swagger 2.0 정본 8종 대조) |
| 범위 | Feature 1·2 전 범위 10개 API (`15126473`, `15126475`, `15126472`, `15126474`, `15134735`, `15108347`, `15090532`, `15108420`, `15077871`, Kakao Local 3종) |
| 용도 | 17테이블 ERD(`contracts/mvp-erd.md`), 24개 사용자/공개 REST + 4개 내부 서비스 API 계약(`contracts/api-and-data-contracts.md`), 기획서 갭 해소 정본 근거 |

> 키·서명된 요청 URL·원본 응답 본문·원본 오류 본문은 일절 저장하지 않는다. 재현 기록은 [`2026-12-08_external-api-full-audit.json`](./2026-12-08_external-api-full-audit.json)이다.

---

## 1. 10개 외부 API 전수 검증 결과 (실응답 + Swagger)

| API 식별자 | 서비스 / 오퍼레이션 | 호출 상태 (2026-12-08) | Swagger 근거 | 핵심 검증 결과 및 스키마 반영 |
|---|---|---|---|---|
| `15126473` | 국토부 연립다세대 전월세 (`getRTMSDataSvcRHRent`) | **HTTP 200 · SUCCESS** (종로 `11110` 130건, 전남광주 `12210`/`12300`/`12330` 16/13/30건) | A (`15126473.swagger.json`) | 18개 태그 전부 확인. `externalId` 없음(`dedupe_hash+occurrence_seq`), `deposit` 쉼표 포함, `dealMonth`/`dealDay` 비패딩, `useRRRight`/`preDeposit`/`preMonthlyRent` 확인. |
| `15126475` | 국토부 오피스텔 전월세 (`getRTMSDataSvcOffiRent`) | **HTTP 200 · SUCCESS** (종로 `11110` 130건) | A (`15126475.swagger.json`) | 18개 태그 전부 확인. `offiNm`·`sggNm` 사용, 나머지 규칙 `15126473`과 동일. |
| `15108347` | 복지로 지자체 복지서비스 (`LcgvWelfarelist`, `LcgvWelfaredetailed`) | **HTTP 200 · SUCCESS** (주거 `040` 목록 54건, 상세 `WLF00005420`) | A (`15108347.swagger.json`) | 목록 15태그 + 상세 24태그. `servDtlLink`는 목록 전용. `ctpvNm="전남광주통합특별시"` 실관찰. 상세 하위 목록 `inqplCtadrList`·`baslawList`·`basfrmList` 확인. |
| `15090532` | 복지로 중앙부처 복지서비스 (`NationalWelfarelistV001`, `NationalWelfaredetailedV001`) | **HTTP 200 · SUCCESS** (주거 `040` 목록 36건, 상세 `WLF00004661 청년월세 지원사업`) | A (`15090532.swagger.json`) | 목록 15태그 + 상세 21태그. `청년월세 지원사업` 포함 확인. 상세에서 반복 `<applmetList>`(7건)·`<basfrmList>`(매뉴얼 PDF·신청서식 HWP 2건)·`<inqplCtadrList>`·`<inqplHmpgReldList>`·`<baslawList>`, `onapPsbltYn`, `crtrYr` 확인. 수정일 필드 없음 → `content_hash` 비교. |
| `Kakao Local` | `address.json` / `keyword.json` / `coord2regioncode.json` | **HTTP 200 · SUCCESS** (3개 오퍼레이션 전부 통과) | 공식 REST 가이드 A | 강남구·전남광주 북구 주소 검색 모두 `b_code`, `region_3depth_name`, `main_address_no`, `sub_address_no`, `mountain_yn` 반환 확인 → 건축HUB `15134735` 5개 조회키 직접 생성 가능. `coord2regioncode`는 `region_type="B"`로 법정동 판별. 좌표(`x`,`y`) DB 미저장. |
| `15134735` | 국토부 건축HUB 건축물대장 (3개 오퍼레이션) | **HTTP 200 · SUCCESS** (삼성동 159 표제부 9·총괄 1건, 잠실동 40 전유공용면적 10,502건) | A (`15134735.swagger.json`) | 요구 핵심 필드 모두 관찰. 위반건축물 여부 필드는 명세에 없음. |
| `15108420` | 국토부 마이홈 공공주택 모집공고 (임대·분양) | **HTTP 200 · SUCCESS** (JSON 임대 243·분양 72건) | A (`15108420.swagger.json` + 코드표) | 요청 필드 모두 표본에 관찰. 금액 원/만원 단위는 표본 수치와 공식 근거 추가 대조 필요. |
| `15126472` | 국토부 단독/다가구 전월세 (`getRTMSDataSvcSHRent`) | **HTTP 200 · SUCCESS** (종로 159건) | A (`15126472.swagger.json`) | 전용면적·지번·층·건물명 없음; 연면적(`totalFloorAr`)을 별도 컬럼에 수용. |
| `15126474` | 국토부 아파트 전월세 (`getRTMSDataSvcAptRent`) | **HTTP 200 · SUCCESS** (종로 145건) | A (`15126474.swagger.json`) | `aptNm` 포함 요구 필드 관찰; `rent_transaction`의 `APARTMENT`에 매핑. |
| `15077871` | 행안부 행정표준코드 법정동코드 (`getStanReginCdList`) | **HTTP 200 · SUCCESS** (`INFO-0`, 종로 검색 88건) | 포털 명세 A | 요구 6필드 확인. 중심좌표는 API에 없으므로 별도 자료 필요. |

---

## 2. 이전 잘못된 가정의 공식 정정 (Retraction of Stale Findings)

1. **카카오 `region_3depth_name` 누락 오진 정정**:
   - 이전 2026-12-08 검증(`2026-12-08_external-api-validation.md` 폐기)은 시군구 단위 질의 `"서울특별시 종로구"`로 호출해 `region_3depth_name`이 비어 있었던 것을 API 결함으로 오인했다.
   - 금번 전체 주소 질의(`"서울특별시 강남구 테헤란로 212"`, `"광주 북구 용봉로 77"`)로 `b_code`, `region_3depth_name`, `main_address_no`, `sub_address_no`, `mountain_yn`이 정상 반환됨을 확인했다. 단, 사용자가 시/구까지만 검색해 동/번지가 비어 있는 후보를 선택할 경우에는 서버와 UI에서 상세 지번/도로명 재선택을 안내한다.
2. **광주 `29110`/`29170` 0건 원인 확정**:
   - 이전 기록의 "광주 구코드 0건 원인 미확인"은 2026년 행정개편(`전남광주통합특별시`, 광역시도 코드 `12`)으로 시군구 코드가 `29xxx`에서 `12210`(동구), `12240`(서구), `12270`(남구), `12300`(북구), `12330`(광산구)으로 변경되었기 때문임을 국토부 실거래 실응답(`16/28/11/13/30`건)과 카카오 주소 `b_code=1230010700` 동시 실증으로 확정했다.
3. **카카오 REST 401 대기 상태 폐기**:
   - `.env`의 `KAKAO_REST_API_KEY`로 `address.json`, `keyword.json`, `coord2regioncode.json` 3개 엔드포인트가 모두 HTTP 200 `SUCCESS`를 반환했다.

---

## 3. 실응답 확인 후 남은 데이터 품질 게이트 (Wave 1 착수 조건)

활용신청과 인증 검수는 완료했다. 아래 게이트는 표본·단위·지역 커버리지의 추가 확인 사항이다.

| 게이트 ID | API | 명세 URL | 추가 확인할 항목 |
|---|---|---|---|
| `G-1` | 건축HUB 건축물대장 (`15134735`) | https://www.data.go.kr/data/15134735/openapi.do | `getBrTitleInfo`·`getBrRecapTitleInfo`·`getBrExposPubuseAreaInfo` XML/JSON 포맷, `useAprDay` 8자리 형식, `bun`/`ji` 4자리 zero-pad 조회 매칭률 |
| `G-2` | 마이홈 공공주택 모집공고 (`15108420`) | https://www.data.go.kr/data/15108420/openapi.do | `rentGtn`(최소 임대보증금)·`mtRntchrg`(최소 월임대료) **실제 화폐 단위(원 vs 만원)** 실측, `pblancId`+`houseSn` 중복 여부, `beforePblancId` 이력 연결 |
| `G-3` | 단독/다가구(`15126472`) · 아파트(`15126474`) · 법정동(`15077871`) | `.../15126472/openapi.do`, `15126474`, `15077871` | `15126472`의 `totalFloorAr` 표본 분포, `15126474` `aptNm` 결측 여부, `15077871`의 개편 `12xxx` 코드 수록 범위 |
| `G-4` | Kakao Map Web JS SDK | https://developers.kakao.com/console/app | 앱 설정 → 플랫폼(Web)에 로컬/운영 도메인 등록 및 JavaScript 키 로드 테스트 |

---

## 4. 기획서(`청년주거안심AI비서_기획서_초안.pdf`) 대비 데이터 갭 및 해결 설계 (11대 항목)

| # | 기획서 요구사항 | API 실측·명세 검증에서 발견된 갭 | 백엔드·DB·UX 해결 설계 |
|---|---|---|---|
| 1 | 건축물대장 건물 용도·면적·계약 전 확인 (`1-1`) | `15134735` Swagger 10종 오퍼레이션 어디에도 **위반건축물 여부 필드가 없음** | `building_ledger`에 용도·연면적·사용승인일·구조·층수·세대수 정식 저장. 위반건축물 여부는 임의 추정/배지 생성 금지, 계약 전 등기부·건축물대장 직접 확인 체크 안내 제공. |
| 2 | 실거래 주변 비교 (`1-1`) | `15126472`(단독/다가구)는 `excluUseAr`·`jibun`·`floor`가 없고 **`totalFloorAr`만 존재** | `rent_transaction`에 `exclu_area_m2`, `total_floor_area_m2`, `lease_type`(`JEONSE`/`WOLSE`) 분리 저장. 연립다세대·오피스텔·아파트는 전용면적(`±10%`), 단독/다가구는 **`(sgg_code, umd_name, SINGLE_FAMILY, lease_type)` 전체 동 분포**로 비교 로직 분리(`±20%` 자의 필터 금지). |
| 3 | 실거래 중복 적재 방지 (`1-1`) | 국토부 4종 XML 모두 **고유 거래 ID가 없고** `deposit`에 쉼표, `dealMonth`/`dealDay` 비패딩 | 정규화 12속성 SHA-256 `dedupe_hash` + 동일 월·시군구 배치 순번 `occurrence_seq` 복합 고유키 `uk_rent_dedupe`로 멱등 upsert와 동 조건 별개 계약 보존 동시 달성. |
| 4 | 월 지출 계산: 월세·관리비·대출금·금리 (`1-2`) | 기존 PRD가 `대출금`과 `금리`를 누락하고 단순 납입액만 입력받았음 | `expense_analysis`에 `loan_principal_manwon`, `loan_annual_rate_pct`, `loan_repayment_type`(거치이자만/원리금균등/직접입력), `loan_term_months` 도입 및 서버 `BigDecimal` 표준 계산식 적용. |
| 5 | AI 주거비 분석 및 자료 부족 시 판단 보류 (`1-2`) | LLM 환각(없는 시세 수치·금리 생성) 위험 | `rent_stat`·`building_ledger`·`expense_analysis` 서버 산출 DTO만 AI에 전달. **표본 5건 미만이면 LLM 호출을 스킵(`DEFERRED_INSUFFICIENT_DATA`)**하고, 호출 시 출력 숫자가 서버 입력 숫자 집합과 대조되는 **숫자 후검증** 실패 시 `GUARDRAIL_BLOCKED` 처리. |
| 6 | 마이홈 + 복지로 조건별 매칭 (`2-1`) | 복지로 자격조건은 자유 텍스트(`sprtTrgtCn`/`tgtrDtlCn`/`slctCritCn`)이고, **마이홈은 자격조건 필드 자체가 없음** | `policy_rule` 테이블에 API 메타태그 추출(`META_TAG`)과 검수된 구조화 규칙(`CURATED_RULE`)을 분리 저장. 자유 텍스트/마이홈 공고는 탈락 단정 금지 → `REVIEW_REQUIRED` 보수적 표시. |
| 7 | 소득 구간 입력과 기준중위소득 (`2-1`) | API가 기준중위소득 표를 주지 않음 | 보건복지부 고시 기준 **`median_income_reference`** 마스터 테이블(`base_year`, `household_size`, `median_monthly_won`)을 두고 연도별 관리, 사용자 정확 소득 미저장 원칙 유지. |
| 8 | AI 공고 원문 기반 신청 방법과 필요 서류 안내 (`2-1`) | `servDtlLink`는 복지로 목록에만 존재, `applmetList`(신청단계)와 `basfrmList`(PDF/HWP 필요 서식)는 **1:N 반복 자식 태그** | 목록 수집 시 `policy.detail_url` 선점. `policy_resource` 1:N 자식 테이블에 `APPLY_STEP`, `REQUIRED_FORM`, `CONTACT`, `WEBSITE`, `BASE_LAW` 구조화 저장. RAG 청크에 `source_resource_id` 인용 강제. |
| 9 | 변경 감지·이력·원자적 AI 검색 반영 (`2-2`) | 지자체(`lastModYmd`)만 수정일 제공; 중앙부처(`svcfrstRegTs` 등록일만)·마이홈(날짜 없음)은 수정일 없음. `15090532` 일 100건 한도 및 지자체(`wlfareInfoReld*`) vs 중앙(`servSe*`) 이종 XML 구조 | 이종 XML 파서를 분리 적용하고 `15090532` 주거 카테고리(36건)는 일 `<= 37 calls` 내 전수 점검 + `ingest_run.api_call_count` 추적. `content_hash` 변경 시 자동 `rule_status='DONE'` 확정 후 `policy_version(INDEXING)` + `outbox_event(UPSERT_INDEX)` 커밋 → Chroma 색인 후 **단조 `active_version_no < :newVersionNo` CAS 전환 + 구버전 `RETIRE_INDEX` 발행**. |
| 10 | 카카오 좌표 저장 금지 제약 (`1-1`) | 카카오 로컬 API 약관상 좌표·검색 결과 영구 저장 제한 | `legal_dong`은 공공 행정경계 중심좌표·법정동 코드 정적 마스터로 별도 유지. 카카오 `address.json`에서는 `b_code`/`bun`/`ji` 등 행정 식별키만 추출해 `home_card`·`building_ledger` 조회 키로 쓰고 카카오 `(x,y)`는 DB 미저장. |
| 11 | 마이홈 임대보증금·월임대료 단위 미확인 (`2-1`) | `15108420` Swagger상 `rentGtn`/`mtRntchrg` 타입은 `number`이나 원/만원 단위 설명 없음 | `housing_notice`에 단위 정규화 컬럼(`min_deposit_won`, `min_monthly_rent_won`)과 원천 보존 정책을 두고 게이트 `G-2` 실응답 1건 확인 후 파서 배수 확정. |
