# Feature 2 응답 필드·식별자 확인: 포털 내장 Swagger와 코드표 (2026-11-30)

| 항목 | 값 |
|---|---|
| 방법 | 포털 자체 검색, 상세 페이지(HTML)에 내장된 Swagger 2.0 추출, 참고문서 첨부(코드표) 내려받기. 서비스키 없음, API 호출 없음 |
| 최고 등급 | **A (공식 명세).** Swagger는 명세이지 실제 응답이 아니라 값의 형식·결측·건수는 샘플 호출 전까지 미확인 |
| 범위 | 마이홈 모집공고, 복지로 지자체·중앙부처, LH, 온통청년 |
| 용도 | 스키마 컬럼의 근거, 스파이크 S-3·S-6 해소 |
| 원본 보관 | [raw/2026-11-30_data-go-kr-swagger/](raw/2026-11-30_data-go-kr-swagger/) (Swagger JSON, 코드표) |
| 선행 기록 | [명세 직접 확인](2026-11-30_data-go-kr-spec-fetch.md)의 "마이홈 식별자 미확인", "복지로 중앙부처 응답 필드 미확인"은 이 기록으로 해소됨 |

## 마이홈 공공주택 모집공고 — 식별자 **15108420** (새로 확인)

- 제목 `국토교통부_마이홈포털 공공주택 모집공고 조회 서비스`, 제공기관 국토교통부 (청년주거정책과), REST·JSON, 무료, 수정일 2026-07-14
- 호출 주소 `https://apis.data.go.kr/1613000/HWSPR02`
  - 공공임대 `/rsdtRcritNtcList`: 요청 `serviceKey`(필수), `brtcCode`, `signguCode`, `numOfRows`, `pageNo`, `suplyTy`, `lfstsTyAt`, `bassMtRntchrgSe` (+ `houseTy`, `yearMtBegin`, `yearMtEnd`는 Swagger 기준), 응답 item 32개 필드
  - 공공분양 `/ltRsdtRcritNtcList`: 요청 `serviceKey`, `brtcCode`, `signguCode`, `numOfRows`, `pageNo`, `houseTy`, 응답 item 27개 필드
- 응답 item 주요 필드: `pblancId`(공고ID), `houseSn`(주택 일련번호), `sttusNm`(상태), `pblancNm`(공고명), `suplyInsttNm`(공급기관), `houseTyNm`(주택유형), `suplyTyNm`(공급유형, 임대), `rcritPblancDe`(모집공고일자), `przwnerPresnatnDe`(당첨자 발표일자), `refrnc`(문의처), `url`·`pcUrl`·`mobileUrl`(공고 URL), `hsmpNm`(단지명), `brtcNm`(광역시도명), `signguNm`(시군구명), `fullAdres`(전체주소), `pnu`(PNU), `sumSuplyCo`(공급호수), `beforePblancId`(이전 공고 ID)
- **신청 자격(소득·자산·나이·무주택) 필드는 없다.** 변경 일자(수정일) 필드도 없다.
- 코드표(참고문서 첨부 `붙임1. 요청 파라미터 코드(공공주택 모집공고)_260701.xlsx`)는 [원본 텍스트](raw/2026-11-30_data-go-kr-swagger/15108420_code-table_260701.txt)로 보관했다.

### 마이홈 코드표의 지역 체계 (우리 8개 지역과 대조)

| 마이홈 광역시도 코드 | 이름 | 시군구 수 | 우리 8개 지역과의 관계 |
|---|---|---|---|
| 11 | 서울특별시 | 25 | 일치 |
| 26 | 부산광역시 | 16 | 일치 |
| 27 | 대구광역시 | 9 | 일치 |
| 28 | 인천광역시 | 11 | 일치. 제물포구·영종구 등 신설 구가 포함됨 |
| 30 | 대전광역시 | 5 | 일치 |
| 31 | 울산광역시 | 5 | 일치 |
| 36 | 세종특별자치시 | 1 | 일치 |
| **12** | **전남광주통합특별시** | **27** | **"광주"가 독립 코드로 없다.** 전남 시군과 합쳐진 하나의 광역시도로 나온다 |

## 복지로 지자체복지서비스 15108347 (응답 필드 전부 확인)

- 호출 주소 `.../B554287/LocalGovernmentWelfareInformations`, 오퍼레이션 `/LcgvWelfarelist`(목록), `/LcgvWelfaredetailed`(상세)
- **목록 응답에도** `servId`, `servNm`, `servDgst`, `servDtlLink`, `lifeNmArray`, `trgterIndvdlNmArray`, `intrsThemaNmArray`, `sprtCycNm`, `srvPvsnNm`, `aplyMtdNm`, `inqNum`, **`lastModYmd`**, `bizChrDeptNm`, `ctpvNm`, `sggNm`이 있다 → 상세를 부르지 않고 목록만으로 변경 감지가 가능하다
- 상세 응답: 위 필드 + `enfcBgngYmd`·`enfcEndYmd`(시행기간), `sprtTrgtCn`(지원대상 내용), `slctCritCn`(선정기준 내용), `alwServCn`, `aplyMtdCn`, 그리고 문의처·사이트·근거법령·서식 목록(`inqplCtadrList`, `inqplHmpgReldList`, `baslawList`, `basfrmList`)

## 복지로 중앙부처복지서비스 15090532 (응답 필드 확인, 이전 기록 정정)

- 호출 주소 `.../B554287/NationalWelfareInformationsV001`, 오퍼레이션 `/NationalWelfarelistV001`, `/NationalWelfaredetailedV001`
- 목록 `wantedList.servList`: `servId`, `servNm`, `servDgst`, `servDtlLink`, `jurMnofNm`(소관부처), `jurOrgNm`, `lifeArray`, `trgterIndvdlArray`, `intrsThemaArray`, `onapPsbltYn`(온라인신청 가능), `rprsCtadr`, `sprtCycNm`, `srvPvsnNm`, `svcfrstRegTs`(서비스 등록일), `inqNum`
- 상세 `wantedDtl`: `tgtrDtlCn`(대상자 상세내용), `slctCritCn`(선정기준 내용), `alwServCn`(급여서비스 내용), `crtrYr`(기준연도), `wlfareInfoOutlCn`(요약), `applmetList`(이용·신청방법), 문의처·사이트·서식·근거법령 목록
- **수정일 필드가 없고 등록일(`svcfrstRegTs`)만 있다** → 변경 감지는 해시로

## LH 분양임대공고별 공급정보 15056765 (이전 확인과 동일)

- 응답 `SS_CODE`, `RS_DTTM`, `LND_US_DS_CD_NM`, `LGDN_DTL_ADR`, `LNO`, `AR`, `SPL_XPC_AMT`. 내장 Swagger 없음(마크다운 판에 응답 필드가 있었음)
- 입력 코드는 별도 "분양임대공고문조회" API 응답에서 얻어야 하며 그 식별자는 아직 찾지 못했다

## 온통청년 청년정책 15143273 (이전 확인과 동일)

- 제공형태 LINK, 포털에 호출 주소·Swagger 없음. 요청 변수와 키 발급은 온통청년 사이트에서 확인해야 한다

## 확인한 것 (종합)

1. **마이홈 모집공고 API가 확정됐다 (S-6의 일부 해소).** 자격 조건은 응답에 없다.
2. **정책의 자격 조건이 자유 텍스트라는 것이 두 복지로 API에서 모두 확인됐다** (`sprtTrgtCn`/`tgtrDtlCn`, `slctCritCn`). 구조화된 값은 생애주기·가구상황·관심주제 코드와 나이 필터뿐이다.
3. 변경 감지: 지자체복지서비스는 `lastModYmd`(목록에도 있음), 중앙부처는 등록일만, 마이홈·LH는 없음. 소스별로 방식이 다르다.
4. **광주가 독립 지역 코드가 아니다.** D-01의 "8개 지역" 정의를 확정해야 한다.

## 확인하지 못한 것

- 값의 형식·결측·단위(금액 `rentGtn`, `mtRntchrg` 등 마이홈 금액 필드), 실제 건수, 호출 한도
- LH 공고문조회 API 식별자, 온통청년 요청 변수·키 발급
- 마이홈 공공임대 Swagger에 샘플 값이 없는 필드들의 실제 허용값
