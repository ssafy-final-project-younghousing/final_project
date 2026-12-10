# 사용자 입력·데이터 출처·서비스 경계 계약

> 상태: 설계. 외부 10종 API의 21개 표본은 정상 응답을 확인했다. 아래 표는 사용자가 제공해야 하는 값과 공공 데이터가 제공하는 값을 구분한다. 구현 완료 여부는 이 문서의 판정 대상이 아니다.

## 입력값과 저장소

| 진입 화면 | 사용자 입력 | 필수성·검증 | 저장 위치 | 서버에 보내는 시점 |
|---|---|---|---|---|
| S-00A 사전 조사 | 관심 지역, 계약 형태, 주택 유형 | 모두 선택. 건너뛰기 허용 | 탐색 초기값은 React 상태. 지역 선호를 명시적으로 저장할 때만 `user_profile.preferred_regions_json` | 저장 선택 시 `PUT /api/housing-profile`; 단순 탐색은 검색 쿼리만 사용 |
| S-00B 지도·시군구 선택 | 시군구 검색어 또는 지도 선택 동 | 둘 중 하나. 주소 후보를 선택한 후 `bjdCode` 확정 | 검색어·카카오 좌표는 영속 저장하지 않음 | `GET /api/addresses/search`, `GET /api/map/dongs/{bjdCode}/transactions` |
| S-02A 관심 주택 등록 드로어 (`S-02` 지도 위) | 주소·건물 유형·전월세·전용면적·보증금·월세·관리비·카드 이름 | 주소/유형/면적/보증금 필수; 월세는 전세 0, 월세 양수. 관리비 미입력 시 0은 **사용자 확인 후** 적용 | `home_card` | `POST /api/home-cards` (`Idempotency-Key`) |
| S-03 거래 비교 | 기간·주택 유형·전월세 필터 | 기본 12개월; 3/6/12/24개월. 단독·다가구는 호실 전용면적 비교 불가 | 필터는 요청 상태; `rent_stat`은 배치 집계 | `GET /api/home-cards/{id}/comparison` |
| S-04 월 지출 | 대출원금·연금리·상환방식·기간 또는 직접 월 납입액; 필요 시 관리비 수정 | 직접입력(`MANUAL`)이면 `manualLoanPaymentManwon` 필수, 다른 방식이면 null | `expense_analysis.manual_loan_payment_manwon` 포함 스냅샷 | `POST /api/expenses/preview`, 저장 시 `POST /api/home-cards/{id}/expenses` |
| S-05 지원 프로필 | 나이 구간/출생연도, 관심 지역 최대 5개, 가구 유형·인원, 소득 구간, 무주택 여부 | 선택 입력; 정확한 소득 금액·주민등록번호는 수집하지 않음. 미입력은 `REVIEW_REQUIRED` 판정 | `user_profile` | `PUT /api/housing-profile` |
| S-07/S-08 AI 질문 | 질문(2~500자) | 선택, 개인정보 마스킹 | `ai_analysis_log`의 마스킹된 질문·처리 상태 | Spring의 정책/공고 AI Q&A 엔드포인트 |

`user_id`는 클라이언트 입력이 아니라 Spring 인증 주체에서 추출한다. 관심지역 문자열을 법정동코드로 확정하는 과정은 Spring에서 검증한다. 사용자가 입력한 임대료와 공공 실거래 임대료는 별개 출처로 유지한다.

## 출처별 소유 경계

| 출처 | 유형 | 우리 시스템의 수신자 | 저장·사용 |
|---|---|---|---|
| 국토부 전월세 4종 | 외부 공공 API, XML | Spring 배치 수집기 | `rent_transaction` 원천 정규화 → `rent_stat` 집계. 단독·다가구 `totalFloorAr`는 호실 면적과 별개 |
| 건축HUB | 외부 공공 API, JSON/XML | Spring 건물 조회/배치 | `building_ledger` 핵심 컬럼, 전유부 원본은 미저장 |
| 복지로 2종 | 외부 공공 API, XML | Spring 정책 배치 | `policy`·`policy_version`·`policy_resource`·`policy_rule` |
| 마이홈 | 외부 공공 API, JSON | Spring 공고 배치 | `housing_notice`; 금액 원/만원 변환은 근거 확인 전 보류 |
| 행안부 법정동 | 외부 공공 API, XML/JSON | Spring 지역 마스터 배치 | `legal_dong` 코드·이름. 지도 중심좌표는 별도 공공 경계 자료 필요 |
| Kakao Local REST | 외부 민간 API | Spring 프록시 | 검색 후보·법정동/지번 식별. 좌표·검색 결과 영속 저장 없음 |
| Kakao Maps JS SDK | 브라우저 지도 SDK | React | 지도 렌더링. REST 키와 별도 JavaScript 키 |
| Python FastAPI + Chroma | **우리 시스템 내부의 별도 AI 서비스** | Spring AI 게이트웨이/Outbox Worker | RAG 색인·분석·Q&A. 외부 API가 아님; 모델 공급자 호출 여부는 별도 배포 설정 |
| MySQL 8.4 | 내부 저장소 | Spring Web/Batch | 17개 테이블의 정규화 데이터·사용자 입력·버전·실행 기록 |

## React → Spring → 내부/외부 호출

1. React는 화면의 선택·입력값을 검증하고 `/api/**`로 HTTPS 요청한다. 사용자 ID나 공공 API 키를 전송하지 않는다. 인증 토큰/세션으로 Spring이 소유자를 확인한다.
2. Spring Web은 `home_card` 소유권과 요청 DTO를 검증한다. 지도·비교·추천 조회는 MySQL의 이미 정규화된 데이터에서 읽는다. 주소 검색만 Spring 프록시가 Kakao Local REST를 호출한다. 건물 조회는 30일 캐시가 없거나 만료됐을 때 건축HUB를 호출한다.
3. 외부 공공 API는 Spring Batch가 수집한다. 국토부 XML과 복지로 XML, 마이홈 JSON, 법정동 응답은 각각 파서로 정규화해 MySQL에 기록한다. React가 공공 API를 직접 호출하지 않는다.
4. 사용자가 AI 분석이나 Q&A를 누르면 React가 Spring 공개 엔드포인트를 호출한다. Spring은 표본·버전·숫자 조건을 먼저 검사하고, 통과한 요청만 내부 `/internal/v1/ai/**`로 Python FastAPI에 보낸다. Python은 필요할 때 Chroma의 고정 버전 청크를 검색해 결과·인용을 반환한다. Spring이 숫자와 인용을 재검증해 React에 반환한다.
5. 정책/공고 변경 색인은 사용자 요청과 분리된 Outbox Worker가 내부 `/internal/v1/rag/index-jobs`로 Python에 전달한다. 성공 후 Spring이 MySQL의 활성 버전을 CAS로 전환한다. Python AI 장애 때는 원문·계산 결과를 계속 보여 준다.

이 순서는 `prd-deck.json`의 시퀀스 도식과 함께 읽는다. 도식의 F1/F2는 별도 외부 서버가 아니라 **Spring Boot 애플리케이션 내부 모듈**이다.
