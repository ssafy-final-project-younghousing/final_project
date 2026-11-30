# Feature 2 데이터포털 명세 직접 확인 (2026-11-30)

> **정정 (2026-11-30):** "마이홈 식별자 미확인", "중앙부처 응답 필드 미확인"은 해소됐다 (마이홈 15108420, 중앙부처 응답 필드 확인) → [2026-11-30_data-go-kr-swagger-fields.md](2026-11-30_data-go-kr-swagger-fields.md)

| 항목 | 값 |
|---|---|
| 방법 | 데이터포털 API 상세 페이지의 마크다운 판(`openapi.do?format=md`)과 카탈로그 JSON을 내려받아 읽음 |
| 등급 | 요청·응답 필드가 포털에 적힌 API는 A, 그 외는 아래에 구분 |
| 원본 보관 | [raw/2026-11-30_data-go-kr/](raw/2026-11-30_data-go-kr/) (받은 그대로 저장) |
| 선행 조사 | [2026-11-30_data-go-kr-api-survey.md](2026-11-30_data-go-kr-api-survey.md) (검색 기반, 일부 정정됨) |

## 확인한 것

### 한국사회보장정보원 지자체복지서비스 (15108347) — 등급 A

- 호출 주소 `https://apis.data.go.kr/B554287/LocalGovernmentWelfareInformations`, XML, 수정일 2026-04-13
- 목록 요청: `serviceKey`(필), `pageNo`, `numOfRows`, `lifeArray`(생애주기), `trgterIndvdlArray`(가구상황), `intrsThemaArray`(관심주제), `age`, `ctpvNm`(시도명), `sggNm`(시군구명), `srchKeyCode`, `searchWrd`, `arrgOrd`
- 목록 응답: `resultCode`, `resultMessage`, `numOfRows`, `pageNo`, `totalCount` (목록 항목 필드는 페이지에 없음)
- **상세 응답 필드(전부 확인됨):** `servId`, `servNm`, `enfcBgngYmd`(시행시작일), `enfcEndYmd`(시행종료일), `bizChrDeptNm`, `ctpvNm`, `sggNm`, `servDgst`(요약), `lifeNmArray`, `trgterIndvdlNmArray`, `intrsThemaNmArray`, `sprtCycNm`, `srvPvsnNm`, `aplyMtdNm`, `sprtTrgtCn`(지원대상 내용), `slctCritCn`(선정기준 내용), `alwServCn`(급여서비스 내용), `aplyMtdCn`(신청방법 내용), `inqNum`, `lastModYmd`(최종수정일자)

### 한국사회보장정보원 중앙부처복지서비스 (15090532) — 요청 A, 응답 필드 미확인

- 호출 주소 `https://apis.data.go.kr/B554287/NationalWelfareInformationsV001`, XML, 수정일 2026-01-26
- 오퍼레이션: 목록조회(`callTp=L`), 상세조회(`callTp=D`, `servId`)
- 목록 요청: `callTp`, `pageNo`(최대 1000), `numOfRows`(최대 500), `srchKeyCode`(001 제목/002 내용/003 제목+내용), `searchWrd`, `lifeArray`, `trgterIndvdlArray`, `intrsThemaArray`, `age`, `onapPsbltYn`(온라인신청 가능), `orderBy`
- 응답은 `wantedList`, `wantedDtl` 컨테이너만 표시. 필드는 첨부 '활용가이드'와 코드표에 있다고 안내됨

### LH 분양임대공고별 공급정보 (15056765) — 등급 A

- 호출 주소 `https://apis.data.go.kr/B552555/lhLeaseNoticeSplInfo1`, JSON, 수정일 2026-09-01
- 요청 필수: `ServiceKey`, `SPL_INF_TP_CD`, `CCR_CNNT_SYS_DS_CD`, `PAN_ID`, `UPP_AIS_TP_CD` / 옵션 `AIS_TP_CD`. **모든 코드 값은 별도의 "분양임대공고문조회" API 응답에서 가져와야 한다** (그 API의 식별자는 이번에 찾지 못함)
- 응답: `SS_CODE`, `RS_DTTM`, `LND_US_DS_CD_NM`(공급용도), `LGDN_DTL_ADR`(소재지), `LNO`(지번), `AR`(면적), `SPL_XPC_AMT`(예정가격)
- 설명상 다루는 유형: 공공분양, 공공임대, 행복주택, 청년매입임대, 청년전세임대, 신혼부부 매입임대 등 31종 유형 (토지·상가 포함)
- **응답에 소득·자산·나이 같은 자격 조건 필드가 없다.**

### 온통청년 청년정책 (15143273) — 등급 B (상세 변수 미확인)

- **제공형태가 `LINK`** 이다. `apis.data.go.kr` 호출 주소가 포털에 없고, 다른 사이트(온통청년)에서 별도로 키를 받아 쓰는 구조로 보인다. 형식 JSON+XML, 수정일 2026-10-12
- 설명상 입력: 정책키워드, 정책설명, 정책명, 법정시군구코드, 정책대분류명, 정책중분류명
- 설명상 출력: 정책정보, 기본계획 차수, 기본계획정책방향번호, 중점과제 번호, 정책명, 정책키워드, 주관기관코드, 주관기관담당자명 등
- 요청 변수 이름·키 발급 절차는 확인하지 못함

### 확인하지 못한 것

- **마이홈 공공주택 모집공고 API**: 포털에서 식별자를 찾지 못함
- LH "분양임대공고문조회" API 식별자
- 온통청년 오픈API의 키 발급 방법

## 이 확인이 바꾼 것 (스파이크 S-3의 답 일부)

1. **정책의 자격 조건은 구조화돼 있지 않다.** 지자체복지서비스 상세는 지원대상(`sprtTrgtCn`)·선정기준(`slctCritCn`)을 **자유 텍스트**로 주고, 구조화된 값은 코드 태그(생애주기·가구상황·관심주제)와 `age` 필터뿐이다. LH 공급정보에는 자격 조건 자체가 없다. → 규칙(`policy_condition`)은 우리가 만들어야 하고, 만들 때까지 대부분 "확인 필요"가 된다.
2. **변경 감지에 쓸 필드가 있다.** 지자체복지서비스의 `lastModYmd`, 시행기간 `enfcBgngYmd`/`enfcEndYmd`. `content_hash`와 함께 쓸 수 있다.
3. 온통청년 청년정책은 **포털 REST와 다른 접근 방식(LINK)** 이라 수집기 구성이 달라질 수 있다.
4. 선행 조사에서 온통청년 "청년정책"으로 적은 15171410은 실제로 **청년센터** API였다(정정). 청년정책은 15143273.
