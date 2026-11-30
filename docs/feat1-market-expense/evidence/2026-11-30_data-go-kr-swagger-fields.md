# Feature 1 응답 필드 확인: 포털 내장 Swagger (2026-11-30)

| 항목 | 값 |
|---|---|
| 방법 | 데이터포털 API 상세 페이지(HTML)에 내장된 Swagger 2.0 JSON을 추출해 읽음. 서비스키 없음, API 호출 없음 |
| 최고 등급 | **A (공식 명세).** 단, Swagger는 명세이지 실제 응답이 아니라 값의 형식·결측·건수는 샘플 호출 전까지 미확인 |
| 범위 | 국토부 전월세 4종, 건축HUB 건축물대장 |
| 용도 | 스키마 컬럼의 근거 ([스키마 근거 대조표](../../feat1-feat2-integration/specs/2026-11-30_v0.1_schema-evidence-map.md)) |
| 원본 보관 | [raw/2026-11-30_data-go-kr-swagger/](raw/2026-11-30_data-go-kr-swagger/) |
| 선행 기록 | [명세 직접 확인](2026-11-30_data-go-kr-spec-fetch.md)의 "응답 필드가 포털에 없다"는 이 기록으로 정정됨 |

## 국토부 전월세 4종 (요청: `LAWD_CD`, `DEAL_YMD`, `serviceKey`)

공통 응답 구조: `header(resultCode, resultMsg)`, `body(items.item, totalCount, numOfRows, pageNo)`

| 필드 | 설명 | 연립다세대 15126473 | 오피스텔 15126475 | 단독/다가구 15126472 | 아파트 15126474 |
|---|---|---|---|---|---|
| `sggCd` | 지역코드 (시군구 5자리) | O | O | O | O |
| `sggNm` | 시군구 이름 | - | O | - | - |
| `umdNm` | 법정동 **이름** | O | O | O | O |
| `jibun` | 지번 | O | O | **-** | O |
| `mhouseNm` / `offiNm` / `aptNm` | 건물(단지)명 | O (연립다세대명) | O (단지명) | **-** | O (단지명) |
| `excluUseAr` | 전용면적 | O | O | **-** | O |
| `totalFloorAr` | 연면적 | - | - | **O** | - |
| `floor` | 층 | O | O | **-** | O |
| `dealYear`, `dealMonth`, `dealDay` | 계약 연·월·일 | O | O | O | O |
| `deposit` | 보증금액 (**만원**) | O | O | O | O |
| `monthlyRent` | 월세금액 (**만원**) | O | O | O | O |
| `buildYear` | 건축년도 | O | O | O | O |
| `contractTerm` | 계약기간 | O | O | O | O |
| `contractType` | 계약구분 | O | O | O | O |
| `useRRRight` | 갱신요구권사용 | O | O | O | O |
| `preDeposit`, `preMonthlyRent` | 종전계약 보증금·월세 | O | O | O | O |

모든 필드의 타입은 Swagger상 문자열(`string`)이고 `totalCount`, `numOfRows`, `pageNo`만 숫자다.

## 건축HUB 건축물대장 (`BldRgstHubService`, 오퍼레이션 10개)

요청 변수: `sigunguCd`, `bjdongCd`(필수), `platGbCd`, `bun`, `ji`, `startDate`, `endDate`, `_type`, `numOfRows`, `pageNo`

| 오퍼레이션 | 경로 | 응답 필드 수 |
|---|---|---|
| 표제부 | `getBrTitleInfo` | 78 |
| 기본개요 | `getBrBasisOulnInfo` | 32 |
| 층별개요 | `getBrFlrOulnInfo` | 34 |
| 전유공용면적 | `getBrExposPubuseAreaInfo` | 40 |
| 주택가격 | `getBrHsprcInfo` | 26 |
| 전유부 | `getBrExposInfo` | 28 |
| 오수정화시설 | `getBrWclfInfo` | 30 |
| 총괄표제부 | `getBrRecapTitleInfo` | 65 |
| 부속지번 | `getBrAtchJibunInfo` | 34 |
| 지역지구구역 | `getBrJijiguInfo` | 19 |

표제부(`getBrTitleInfo`)에서 이 프로젝트와 관련 있는 필드:

| 필드 | 설명 |
|---|---|
| `sigunguCd`, `bjdongCd`, `bun`, `ji`, `platGbCd` | 시군구·법정동코드, 번, 지, 대지구분 (조회 키가 응답에도 있음) |
| `mgmBldrgstPk` | 관리건축물대장 PK |
| `platPlc`, `newPlatPlc` | 지번 대지위치, 도로명 대지위치 |
| `bldNm`, `dongNm` | 건물명, 동 명칭 |
| `mainPurpsCd`, `mainPurpsCdNm`, `etcPurps` | 주용도 코드·이름, 기타 용도 |
| `useAprDay` | **사용승인일** |
| `grndFlrCnt`, `ugrndFlrCnt` | 지상·지하 층수 |
| `hhldCnt`, `fmlyCnt`, `hoCnt` | 세대수, 가구수, 호수 |
| `totArea`, `platArea`, `archArea` | 연면적, 대지면적, 건축면적 |
| `strctCd`, `strctCdNm` | 구조 |
| `regstrKindCdNm`, `regstrGbCdNm` | 대장 종류·구분 |

## 확인한 것

1. 응답 필드가 **A 등급으로 확인**된다 (이름, 설명, 단위 표기). 이전 기록의 "응답 필드는 포털에 없다"는 마크다운 판만 본 한계였다.
2. **연립다세대(15126473)는 우리 비교 기준에 필요한 필드(`jibun`, `excluUseAr`, `floor`, 계약일, 보증금, 월세)를 모두 준다.**
3. **단독/다가구(15126472)에는 `jibun`, `floor`, `excluUseAr`, 건물명이 없고 연면적(`totalFloorAr`)만 있다.** D-04의 "전용면적 ±5㎡" 기준을 그대로 적용할 수 없고, 건축물대장과 지번으로 매칭할 수도 없다.
4. 법정동은 **이름(`umdNm`)** 으로만 온다. 건축물대장 조회에는 법정동코드(`bjdongCd`)가 필요하므로 이름 → 코드 변환 마스터가 필요하다.
5. 금액은 만원 단위라고 필드 설명에 적혀 있다. 계약일은 연·월·일이 따로 온다.
6. 건축물대장에는 **사용승인일(`useAprDay`)과 주용도가 있다.** 건물 관리 키(`mgmBldrgstPk`)도 있다.
7. **건축HUB Swagger 전체에 "위반"이 들어간 필드나 설명이 없다.** "위반건축물 여부"는 이 API가 주지 않는 것으로 보인다 (다른 API나 대장 종류에 있을 가능성은 별도 확인).

## 확인하지 못한 것

- 값의 형식(날짜·숫자 문자열 형태), 빈 값 표현, 지번 마스킹, 실제 건수, 시차
- 응답이 XML로만 오는지, `item`이 단일이면 배열이 아닌지(Swagger는 `item`을 객체로 표기)
- `sggCd`가 2026년 행정구역 개편 후 어떤 코드를 쓰는지 (광주권·인천 등). 마이홈 코드표는 개편된 체계를 쓰므로 실거래 API와 같은지 확인 필요
- 호출 한도의 정확한 값, 운영 승인 절차

## 후속 확인

[Feature 1 API 카탈로그](../specs/2026-11-30_v0.1_api-catalog.md)의 스파이크 S-1, S-2에 위 항목을 반영했다.
