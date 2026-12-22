# GMS Responses 공통 AI 연결

- 상태: 구현·검증 완료 (2026-12-21)
- 범위: F1 주거비 설명, F2 정책·모집공고 Q&A, F4 반환 분석·후속 대화
- 공급자 계약: 사용자 제공 GMS 안내 및 실제 호출. `POST https://gms.ssafy.io/gmsapi/api.openai.com/v1/responses`

## 호출 구조

`기능 서비스 → GmsResponsesClient → GMS Responses → 기능별 JSON 변환·원문 검증`

서버 환경변수 `GMS_API_KEY`, `GMS_MODEL`(기본 `gpt-6-sol`)을 사용한다. Bearer 인증, `instructions`/`input`, JSON 객체 출력, `store=false`, 연결 3초·응답 75초 제한을 둔다. 완료된 `message/output_text`만 읽고 추론 항목은 제외한다. 미완료·거절·비JSON·공급자 오류는 성공 답변으로 만들지 않는다. 자동 재시도와 다른 모델로의 자동 대체는 없다. 키·질문·외부 오류 본문을 기록하지 않는다.

F1·F2는 기존 DB·계산·멱등 처리와 결과 계약을 유지한다. F4는 동료의 `LegalAssessment`, `ResultGuard`, `SourceRetriever`, `CitationVerifier`를 유지한다. 초기 분석은 기존 비동기 저장 흐름, 후속 대화는 검증된 인용을 포함한 동기 응답이다. 후속 대화에도 서버 판단 보조를 주입한다. 저장 모델 버전은 `gms:<모델>`이다.

Ollama·Spring AI 모델 스타터·모델 테스트 컨테이너는 제거했다. 카카오 OAuth의 `RestClient.Builder`가 더 이상 AI 스타터에 우연히 의존하지 않도록 Spring Boot REST client 스타터를 명시했다. 테스트용 `consultation.analyzer=rule-based`는 명시적으로 선택할 때만 동작한다.

## 환경 설정

실제 값은 gitignore 대상 루트 `.env`와 FE `.env.local`에만 저장한다. 공유 예시는 빈 값만 포함한다.

| 변수 | 용도 |
|---|---|
| GMS_API_KEY | 모든 AI 기능의 서버 전용 GMS 키 |
| GMS_MODEL | Responses 모델 이름 |
| KAKAO_MAP_REST_API_KEY | 기존 지도 앱의 서버 주소·법정동 검색 키 |
| KAKAO_JAVASCRIPT_API_KEY | 지도 SDK 공개 JavaScript 키 |
| KAKAO_REST_API_KEY | 별도 카카오 로그인 앱 REST client_id |
| KAKAO_CLIENT_SECRET | 로그인 앱 서버 전용 secret |
| AUTH_JWT_SECRET | 자체 JWT 서명 키 |
| DATA_GO_KR_SERVICE_KEY | 기존 공공데이터 수집 키 (로그인·지도와 무관) |

FE의 `VITE_KAKAO_MAP_APP_KEY`는 지도 JavaScript 키, `VITE_KAKAO_REST_API_KEY`는 로그인 client_id다. secret·JWT 서명 키·GMS 키를 VITE 변수에 넣지 않는다. Spring은 저장소 루트 또는 `be/` 실행 시 루트 `.env`를 읽고 배포 환경변수가 우선한다. 공개 client_id 설정 확인은 실제 카카오 인가 코드 교환 성공과 별개다.

## develop 반영

PR #36의 건물 상태 질문·분석 품질 개선을 병합해 보존했다. 이 PR은 모델 호출 구조와 환경 설정만 변경한다. 후속 요청으로 앞선 화면·데이터 연동 작업까지 PR #37에 함께 통합한다.

## 검증

- GMS 직접 호출: gpt-6-sol, HTTP 200, status=completed.
- 통합 작업 트리 실호출: F1·F2 SUCCEEDED, F4 후속 대화 HTTP 200/인용 1개, 비동기 분석 COMPLETED/인용 3개 저장. 후속 대화 API 등 별도 미커밋 변경을 포함한 통합 확인이며 이 PR의 새 화면을 의미하지 않는다.
- JSON 모드 필수 조건을 테스트로 고정: instructions뿐 아니라 input에도 JSON을 명시한다. 공급자 400 원인을 수정해 재검증했다.
- 통합 트리 FE 18개 테스트·lint·빌드, BE 선택 36개·bootJar 통과. 전체 BE 267개 중 기존 lease CHECK 예외 타입 테스트 1개 실패.
- 키·질문·모델 원문을 로그에 남기지 않고, 모델 JSON 변환 예외도 공통 오류로 정제한다.
- 실제 카카오 OAuth 로그인과 브라우저 전체 시각 검수는 이번 검증에 포함하지 않았다.
- PR 파일만 적용한 별도 작업 트리: bootJar 통과, 전체 260개 중 259개 통과·기존 lease CHECK 예외 타입 1개 실패. 새 GMS 요청/응답 테스트와 기본 컨텍스트 기동은 통과했다. 기존 실패를 숨기지 않고 Draft PR로 제출한다.

## 최종 통합 검증 (PR #37)

전체 코드 변경을 기능별 커밋으로 통합했다. BE 전체 267개 테스트·bootJar, FE 23개 테스트·lint·프로덕션 빌드, OpenAPI YAML 구문과 신규 문서 상대 링크 검사가 모두 통과했다. 이전 lease 테스트 실패는 실제 MySQL CHECK 코드 3819/HY000·제약 이름·잘못된 이력 미저장을 검증하도록 수정했다. DB 제약과 업무 동작을 완화하지 않았다.

실제 키와 개인 IDE 설정은 포함하지 않는다. 카카오 실제 OAuth 로그인, 모바일 전체 화면 시각 검수, HF 공급자 키 승인, Chroma 유사도 검색·장기 대화 저장은 이번 완료 범위로 표현하지 않는다.
