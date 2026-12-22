# 실거래·정책 수집 및 GMS 실행 근거

| 항목 | 내용 |
|---|---|
| 방법 | 공식 API 명세·GMS 공식 가이드·로컬 서버 실호출·MySQL 조회 |
| 등급 | A — 공식 응답 직접 확인 |
| 범위 | 관악구 12개월 4종 주택 실거래, 복지로 중앙·지자체, 마이홈 임대 공고, F1·2 Gemini |
| 용도 | 수집 필드·단위·출처·AI 연결의 구현 근거. 서비스키·사용자 식별정보·원본 오류/요청 URL 미보관 |

## 확인한 공급자

- [국토부 오피스텔 전월세](https://www.data.go.kr/data/15126475/openapi.do): `RTMSDataSvcOffiRent/getRTMSDataSvcOffiRent`. 아파트·연립다세대·단독다가구는 기존 [전수 감사](2026-12-08_external-api-full-audit.md)의 대응 서비스 사용.
- 복지로 `NationalWelfareInformationsV001/NationalWelfarelistV001`, `NationalWelfaredetailedV001`, `LocalGovernmentWelfareInformations/LcgvWelfarelist`, `LcgvWelfaredetailed`: 목록뿐 아니라 서비스 ID가 일치하는 상세도 수집. 주거 테마/명시적 주거 제목을 필터링.
- 마이홈 `HWSPR02/rsdtRcritNtcList`: 임대 모집 메타데이터의 목록·상세 연결. 원문 URL을 그대로 보존하며 공급 단위별 금액은 검증 전 원 단위로 변환하지 않음.
- 행안부 `StanReginCd/getStanReginCdList`: 시군구 이름으로 조회한 결과 중 정확한 시군구 코드 prefix를 대조해 법정동 코드와 동 이름 연결. `region_cd` 쿼리는 필터로 동작하지 않음을 확인했으므로 사용하지 않음.
- [GMS 공식 Gemini 가이드](https://gms.ssafy.io/api/v1/guides/gemini-2.5-flash): `https://gms.ssafy.io/gmsapi/generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent`, `x-goog-api-key` 헤더를 실호출 HTTP 200으로 확인. [GMS 웹 가이드](https://gms.ssafy.io/web/guide/gemini-2.5-flash).

## 실행 결과

- 관악구 12개월·아파트/오피스텔/연립다세대/단독다가구 31,240건. 페이지 누락 없는 48개 월별 배치 수집 성공.
- 봉천동·오피스텔·월세·24㎡±10% 조건: 319건, 월세 중앙값 65만원. 가격이 아닌 조건/기간에 따라 변하는 실제 통계이며 고정 시연값이 아님.
- 중앙 정책 21건·지자체 정책 134건 수집. 마이홈 응답 206행은 공고 ID·주택 순번 조합의 중복을 정리해 카탈로그에 저장한다.
- F1 AI: 집 소유권 검증 후 계산·거래 표본을 전달해 실제 응답 200. 숫자 응답은 서버 GroundedNumbers와 분리.
- F2 AI: 수집된 정책 상세의 지원 대상 원문을 실제 인용해 응답 200. 동일 멱등키 재요청은 같은 응답 200, 다른 질문은 409. 모집공고 기간 Q&A도 인용 포함 응답 200.
- 정책 원문에 없던 신청 방법은 AI가 확인 필요로 안내했다. 최종 자격·대출·계약 안전을 확정하지 않도록 시스템 지시와 원문 인용 검증을 적용한다. 인용 검증은 생성된 모든 문장의 정확성을 증명하지 않으며, 기관 최종 확인 UX를 유지한다.

## 정규화 한계

- 시장 원본에는 거래 PK가 없어 내용 fingerprint를 ID로 쓴다. 외부 ID는 JavaScript 정수 안전 범위 이내로 생성한다. 표본은 원본 행 수를 유지한다.
- 모집공고 원천의 같은 공고·주택 순번 중복행은 최신 조회행으로 통합한다. 금액/기관 자격을 임의로 합산하지 않는다.
- 정책의 자유 서술 자격을 자동 확정 규칙으로 바꾸지 않는다. 사람이 검증한 규칙이 없는 정책은 REVIEW_REQUIRED를 유지한다.
- 문서 ID에 지정된 원문을 직접 검색·전달하는 방식이다. 이번 구현은 Chroma 기반의 전역 의미 검색·첨부 PDF RAG까지 구현한 것으로 보지 않는다. F4의 기존 AI 코드는 변경하지 않는다.
