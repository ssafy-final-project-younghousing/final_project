# 시뮬레이터·조건 비교를 위한 외부 API 확인

| 항목 | 내용 |
|---|---|
| 방법 | 2026-12-14 공식 공공데이터포털 3개 API 페이지 직접 열람, 기존 저장소 명세 대조 |
| 등급 | A — 공식 페이지와 요청·응답 필드 확인. 인증 호출 실측은 미수행 |
| 범위 | HF 참고 금리, 복지로 중앙·지자체 정책 정보 |
| 용도 | [추가 API·UX 설계](../specs/2026-12-14_v1.0_simulation-comparison.md)의 데이터 경계 |

| 공식 API | 확인한 내용 | 사용 경계 |
|---|---|---|
| [한국주택금융공사 전세자금대출 고객 특성별 금리 정보 / 15082044](https://www.data.go.kr/data/15082044/openapi.do) | 무료 REST, JSON/XML, serviceKey 필요. loanYm 필수. jobCd/houseTycd/age/income/debt/cbGrd 선택. avgLoanRat/avgLoanRat2/minLoanRat/maxLoanRat/bankNm/cnt/loanAmt 제공 | 개인 심사 금리가 아닌 대출 실행 통계. 데이터 공급원일 뿐 월 부담 계산 API가 아님 |
| [중앙부처복지서비스 / 15090532](https://www.data.go.kr/data/15090532/openapi.do) | 무료 XML REST, 목록·상세, 서비스키 필요. 지원대상·선정기준·신청방법 안내 | 확정 자격·전후 비교를 반환하지 않음 |
| [지자체복지서비스 / 15108347](https://www.data.go.kr/data/15108347/openapi.do) | 무료 XML REST, 시도·시군구 필터. 상세 sprtTrgtCn/slctCritCn/alwServCn/aplyMtdCn 등 | 지역·가구 조건 비교의 원문 근거. 자유 텍스트를 확정 규칙으로 간주하지 않음 |

HF 포털에 게시된 base URL은 `https://apis.data.go.kr/B551408/rent-loan-rate-multi-dimensional-info`이다. 정확한 operation 경로·인증 성공·최근 표본 유무·쿼터·캐시 정책은 키를 사용한 구현 게이트에서 검증해야 한다. 포털의 업데이트 주기 표기가 개별 은행·조건의 최신 관측을 보장하지 않는다.

HF 주택유형 코드: 다세대 01, 다가구 02, 단독 03, 연립 05, 아파트 06, 오피스텔 10. 서비스의 MULTI_FAMILY와 SINGLE_FAMILY는 각각 여러 HF 코드에 걸치므로 원문 코드를 보존한다. HF 연소득 구간을 우리 기준중위소득 비율로 변환할 근거는 없다.

**사실:** 기존 명세에 `/api/expenses/preview`, `/api/policies/recommendations`와 ruleChecks가 정의되어 있다. **제안:** 일괄 시뮬레이션·동일 버전 전후 비교·HF 정규화 API를 추가한다. **미검증:** 신규 API 구현, 실제 서비스키 호출, 운영 성능, 실제 이용자 자격·적용 금리.

등급 세분: 제공기관·인증 필요·형식·공식 페이지 존재는 A(직접 열람), 응답 필드의 실제 존재·단위·결측 보장은 B(공식 문서에 게시된 스키마만 확인)로 취급한다. 실응답 A 등급은 인증 호출 표본 확보 후 별도 evidence로 기록한다.
