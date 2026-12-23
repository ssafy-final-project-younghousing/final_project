## 2026-12-23 집 찾기와 상담 연결
- 집 찾기에서 시군구와 주소를 추천하고 주변 단지 검색을 보강했습니다.
- 주거 지원 탭에서 설문을 시작하고 정책 질문에 선택한 조건을 반영합니다.
- 내 계약은 프로필에서 관리하며 반환 상담에서도 계약 상세를 열 수 있습니다.

## 2026-12-23 지역 정책 탐색과 개인별 추천
- 집 찾기에서 지역·전국 정책을 바로 보고 선택적으로 개인 조건을 추가할 수 있습니다.
- 검증된 자격 판정과 별개로 정책명·요약·지원 대상과 관련된 주제를 표시하고 추천 순서에 반영합니다.
- 지도와 정책 화면의 중복 출처 표기를 정리했습니다.

## 2026-12-23 주택 조건과 계약·상담 입력 화면 개선
- 집 찾기, 계약 등록·갱신, 반환 상담에서 한 번에 한 질문씩 답하고 이전 답변을 수정할 수 있습니다.
- 주변 실거래의 단지명, 면적, 거래일, 금액을 구분해 표시합니다.
- 로컬 앱은 실제 API를 사용하며 3분용 발표자료는 README에서 열 수 있습니다.

## 2026-12-23 집 찾기와 반환 상담 개선
- 지도 검색 시 확대율을 유지하고 주변 아파트·오피스텔을 최대 30곳까지 표시합니다. 같은 지번의 당월 전월세 신고 내역에서 조건을 가져올 수 있습니다.
- 내 계약에서 진행 중인 상담을 이어가고 같은 계약의 기존 상담 답변을 확인해 재사용할 수 있습니다. 계약 관리 메뉴와 로딩 화면, 입력창 포커스를 다듬었습니다.
- 발표 시간대에 로컬 Docker에서 실행할 수 있는 Render 상태 확인 설정을 추가했습니다.

## 2026-12-22 개발용 발표 화면
- DEV 도구 오른쪽에서 3분용 발표자료를 새 탭으로 엽니다. 발표용 목 데이터는 메모리에서만 처리하고 발표 화면과 캡처는 운영 빌드에서 제외합니다.

## 2026-12-22 프론트 로딩 상태
- 데이터 조회 화면에 카드·폼·표·상세·대화 형태의 스켈레톤을 적용합니다. 재조회는 기존 내용의 크기를 유지해 가리고, 이미지·지도·주소 검색·AI 응답에도 로딩 상태를 표시합니다.
- 로딩/오류/빈 결과를 구분하고 보조 기술 안내·모션 감소 설정을 지원합니다.

## 2026-12-22 지도 검색 개선
- 공개 검색 연결 장애 시 Nominatim·Overpass로 전환하고 실패 서버 재시도를 제한합니다. 아파트 POI는 OSM 장애 시 국내 검색으로 보완하고 실제 출처를 표시합니다.
- 도로명·단지 검색을 Photon/OSM 기반으로 전환하고 국내 법정동 코드 검증을 유지합니다.
- 지도에 주변 아파트 단지 POI와 출처를 표시합니다.
- 주소 수동 입력을 접힌 보조 기능으로 바꾸고 주택 유형·계약 형태의 중복 입력을 제거합니다.

## 2026-12-22
- Vercel에서 Render API를 같은 출처로 연결하고 Vue 하위 주소의 직접 접속을 지원합니다.
- 카카오 운영 콜백 기본 주소를 현재 프론트 출처로 설정합니다.
- `tidb` 프로필에서 상담 근거 검색을 TiDB 전문검색 함수로 실행하고 V404 이전에 컬럼형 복제본을 준비합니다. 기존 MySQL 마이그레이션은 유지합니다.

# changelog.md

## 2026-12-22 · 지도와 로그인 개선

- MapLibre와 OpenFreeMap을 적용하고 아파트 단지명 검색과 주변 시설 조회를 연결했습니다. Overpass 장애나 빈 결과에는 카카오 Local을 사용합니다.
- 카카오 인가 코드를 서버 콜백에서 처리하고 기본 닉네임 사용자의 등록 화면을 추가했습니다.
- 주거비 상담에 계약 전 체크리스트를 표시하고 HF 서비스키 미등록 오류를 구분했습니다.

## 2026-12-21 주변 생활 시설 연동

- 지도 탐색·주택 상세에 카카오 Local 기반 주변 시설, 직선 거리, 시설 상세 링크와 카테고리 전환을 추가했습니다. 카카오 SDK 실패 시 OpenStreetMap 대체 지도로 전환하고 공급자 오류와 빈 결과를 구분해 재시도를 지원합니다.

## 2026-12-21 · 로컬 통합 시연과 잔여 이슈 검증

- FE·BE·독립 MySQL을 localhost:3088에서 실행하는 구성과 공개 자료 시드·헬스체크·로그/정지 명령을 추가했습니다. 실제 인터넷 배포는 보류합니다.
- 판례2개의 공식 원문·사건번호·선고일을 검색 근거에 추가하고 실제 GMS 인용을 확인했습니다.
- 지도 범위에 데이터가 없을 때 빈 목록을 반환하며, 수집 누락 페이지가 완전한 캐시를 덮어쓰지 않는지 검증합니다.
- GitHub CI와 F1~F4 API/DB 통합 점검 스크립트를 추가했습니다. 테스트 계정만 생성·정리하며 키나 사용자 데이터를 커밋하지 않습니다.


## 2026-12-21 · 상담 근거 검색과 대화 저장·복원

- F4 근거를 질문·계약 사실에 따라 관련도 순으로 검색하고, 관련 원문이 없으면 모델 호출 없이 명시적인 상태를 반환합니다.
- 상담 대화를 계정·사례·사실 버전별로 DB에 저장하며 새로고침 복원·이전 대화 조회·동일 키 재전송을 연결했습니다. 다른 계정 접근과 조건 변경 후 오래된 대화 혼입을 차단합니다.
- F1 설명·F2 정책 Q&A·F4 비동기 분석과 후속 대화를 실제 GMS로 확인했습니다. HF 금리는 공급자403으로 자료를 받지 못해 수동 입력을 유지합니다.


사람이 읽을 수 있는 프로젝트의 의미 있는 변경 기록입니다.
항상 **최신 날짜 항목이 맨 위(역연대순)**에 오도록 작성합니다.

## 2026-12-21 · 실제 API 전환과 주거 탐색 개선

- 개발자 목 모드에서 실제 API로 전환할 때 로컬 계정을 확인하고, 비활성 계정의 인증을 차단합니다.
- 주소 검색어가 바뀌면 이전 요청을 취소하고 지도 로딩 실패 시 선택한 좌표의 카카오맵 링크를 제공합니다.
- 지원 탐색에서 바로 결과 보기 버튼을 제거하고 최소 표시 시간을 15초로 조정했습니다. 정책 상세 조회 한도에 도달하면 요약 정보로 수집을 이어갑니다.

## 2026-12-21 · 백엔드 없이 시작하는 개발자 목 모드

- 로그인 화면과 상단 DEV 메뉴에 개발자 모드 버튼을 추가했습니다. 가상 사용자·집 카드·계약·입주 체크·반환 기록·상담 결과를 한 번에 준비합니다.
- 목 데이터는 브라우저에 저장하며 계약 수정·갱신·반환 기록·추가 질문·대화 화면을 실제 API 호출 없이 확인합니다. 초기화와 실제 API 모드 전환을 제공합니다.
- 개발 목 API와 fixture는 운영 번들에서 제외합니다. 지원하지 않는 목 요청도 서버로 전달하지 않습니다.

## 2026-12-21 · 전체 주거 여정 통합 검증

- 실거래 지도·관심 정책 저장, 계약·입주 체크·반환 기록, GMS 분석·후속 대화와 웹·모바일 화면을 PR #37로 통합했습니다.
- MySQL CHECK 테스트를 실제 오류 코드·제약 이름·미저장 여부로 검증하도록 수정했습니다. BE 전체 267개와 FE 23개 테스트, 양쪽 빌드·FE lint가 통과했습니다.
- 실제 키·IDE 개인 설정은 커밋 대상에서 제외했습니다. OAuth 실로그인·모바일 전체 시각 검수 등 남은 항목은 전달 문서에 구분했습니다.

## 2026-12-21 · 최신 Feat3·4 API 화면 연동 점검

- 최신 develop의 건물 상태 질문·계약/반환 API를 대조하고 화면 연결을 보완했습니다. 프로필에서 건물 상태·근저당 정보를 확인하고 같은 상담으로 돌아갈 수 있습니다.
- 분석 조회 일시 실패 시 자동 복구와 화면 이동 시 요청 취소를 적용했습니다. 계약 갱신·반환금 변경 뒤에는 오래된 분석 결과를 구분합니다.
- FE 23개 테스트·lint·빌드, 실제 계약 수정·갱신·반환금 삭제/재계산과 GMS 상담 완료를 확인했습니다. 전체 변경을 통합 PR로 정리합니다.

## 2026-12-21 · 모든 AI 호출 GMS Responses 통일

- F1·F2 주거비/정책 설명과 F4 반환 분석을 공통 GMS Responses 클라이언트로 통일했습니다. 기본 모델은 gpt-6-sol이며 Ollama 의존성·설정·로컬 모델 컨테이너를 제거했습니다.
- 동료의 원문 검색·인용 검증·서버 판단 보정은 보존하고 미완료/거절·공급자 장애는 실패로 처리합니다.
- 카카오 로그인 REST/secret과 지도 REST/JavaScript 키를 분리했습니다. 실제 값은 로컬 환경 파일에만 둡니다.
- [구조·환경·실호출 검증](docs/domains/housing/features/feat3-feat4-integration/delivery/2026-12-21_gms-responses-integration.md). 기존 lease CHECK 예외 타입 테스트 실패는 별도로 명시합니다.

## 2026-12-21 · Feat3·4 Figma 웹·모바일 화면 통합

- 저장한 집 선택부터 계약 등록·집별 계약·입주 체크 조회/수정·갱신 전후 비교·삭제 확인까지 연결하고 계정 수정/탈퇴를 별도 화면으로 정리했습니다. 계약 금액은 선택한 집에서 불러옵니다.
- 프로필의 저장 상담 정보 조회/수정, 결과에서 대화로 이동, 추천 질문·나란한 보내기·모바일 하단 composer를 추가했습니다. 후속 대화는 공통 GMS·원문 검증을 사용하며 로그인 사용자와 상담 revision으로 분리합니다.
- 저장 후 이동과 저장 전 이탈 확인, 409 수정 보존, 모름 확인, 이전 revision 결과 숨김, 읽기/수정 날짜 입력과 공통 필드·버튼·서류 안내를 보완했습니다. 알림 탐색은 제거했고 원본 Figma 안심이 자산을 적용했습니다.
- FE 테스트 18개·lint·빌드, BE 선택 테스트 104개·빌드 및 실제 API 저장/소유권/충돌 확인을 통과했습니다. 전체 BE 회귀는 244개 중 기존 lease 테스트 1개 실패입니다. [전체 프레임 대조와 검증 한계](docs/domains/housing/features/feat3-feat4-integration/delivery/2026-12-21_figma-screen-integration.md): 로컬 Ollama 성공 응답과 전체 모바일 시각 검수는 환경 제약으로 미완료입니다.

## 2026-12-21 · 계약·반환 상담 실제 화면 진입

- Feat3·4 목록의 예시 미리보기 카드를 제거하고 계약 목록 조회의 집 카드 ID 전달 오류를 수정했습니다. 로컬 개발 데이터를 실제 API로 등록해 계약 상세·수정·체크·반환 기록·상담 화면을 열 수 있게 했습니다.
- 웹·모바일 알림 탐색과 프로필 알림 링크를 제거하고 기존 알림 URL은 내 계약으로 연결합니다. 상담 선택은 상담 시작 화면으로 직접 이동합니다. 상담 시작 입력과 버튼 배치를 Figma 기준으로 정리했습니다.
- FE lint·프로덕션 빌드와 로컬 계약/반환금/입주 체크 API 조회를 확인했습니다. 브라우저 접근 호스트 장애로 실제 시각 검수는 미완료입니다.

## 2026-12-21 · 로컬 로그인 가정 개발

- `VITE_DEV_USER_ID`를 설정한 Vite 개발 서버에서 카카오 로그인 없이 개발 사용자로 Feat3·4 화면과 기존 로컬 API를 확인할 수 있습니다. 운영 빌드는 이 설정을 무시하며, 개발용 로그아웃은 실제 카카오 세션을 호출하지 않습니다.

## 2026-12-21 · Feat1·2 FE·BE 통합 보완

- 관심 정책을 계정별 DB 저장 API로 연결하고 프로필에서 다시 열 수 있도록 했습니다. 저장 버전·중복 요청·사용자 소유권을 검증합니다.
- 월 부담 화면의 직접 진입 시 실제 집 조건을 불러오고, 다른 집의 계산 초안이나 예시 대출값이 섞이지 않도록 했습니다.
- 지도에 실제 법정동 중심과 수집된 거래 집계·거래 목록을 연결했습니다. 월세·전세 요약을 분리하고 미수집 데이터는 명시적으로 안내합니다. 정책 Q&A 화면 이동 중 이전 응답이 섞이는 문제도 방지했습니다.
- [실호출·테스트 결과와 제한](docs/domains/housing/features/feat1-feat2-integration/specs/2026-12-21_v0.1_fe-be-integration.md): FE 검사 통과, 전체 BE 239개 중 기존 lease 테스트 1개 실패. 브라우저 시각 검수는 자동화 연결 장애로 미완료입니다.

## 2026-12-18 · Feature 4 상담 답변 품질 보강, 위반건축물·전입신고 불가 건물 대응

- **AI 연결**: SSAFY GMS(OpenAI 호환, `gpt-4o-mini`)를 쓸 수 있게 했다. `AI_CHAT_PROVIDER=openai`와 `.env`의 `GMS_API_KEY`로 켜고, 기본값은 지금처럼 Ollama다. 결과의 모델 버전은 `gms:gpt-4o-mini`로 남는다.
- **새 질문 `BUILDING_STATUS`**: 건축물대장 기준으로 건물 상태(주거용·위반 없음 / 위반건축물 / 주거용 아닌 용도 / 전입신고 불가)를 가장 먼저 묻는다. 전입신고가 안 되는 곳이면 전입신고일·확정일자는 묻지 않는다. Flyway `V402`로 주택임대차보호법 제2조(적용 범위) 원문을 근거에 추가했다.
- **서버 판단 보조 (`LegalAssessment`)**: 대항력 발생일(전입 다음 날), 우선변제 순위 기준일, 근저당과의 선후, 건물 상태, 소액임차인(제8조) 주의, 퇴거 전 임차권등기명령 안내를 서버가 계산해 프롬프트에 넣는다. 근저당이 순위 기준일과 같은 날이면 접수 시각을 확인해야 해서 단정하지 않는다.
- **프롬프트 개편**: 조건은 보호 요건 기준으로 쓰고, 미가입·모름을 충족으로 쓰지 않으며, 절차 설명이 제목을 반복하지 않고, 확인할 사항을 반드시 채우도록 규칙을 다시 썼다.
- **결과 보정 (`ResultGuard`)**: 인용 검증 뒤 사실과 어긋난 충족은 미충족으로, "모름"에 기댄 충족은 확인 필요로 바꾼다. 근저당이 앞서거나 전입신고가 안 되는데 반환보증도 없으면 "청구 가능"을 "회수 어려움"으로, 주거용이 아닌 건물이면 "추가 확인 필요"로 낮춘다. 전입신고가 안 되는 집이면 임차권등기명령 절차 설명을 "등기한 날부터 효력이 생기고 먼저 등기된 근저당보다 뒤 순위"라는 고정 문구로 바꾼다(제3조의3 제5항).
- 규칙 기반 분석기(`rule-based:v2`)도 같은 판단을 쓴다. fe 사실표에 건물 상태 값 이름을 추가했고, `feat3-feat4.yaml`에 `BUILDING_STATUS`·`BuildingStatus`와 보정 규칙을 적었다.

## 2026-12-17 · 부분 완료 이슈 마무리 (#5·#17·#18·#20·#22·#24)

- **만료 알림 (`DEC-52`, `OQ-07` 해소)**: 앱 안 알림만 둔다. 계약 등록·갱신·종료일 수정 때 종료일 60·30·7일 전 오전 9시(한국 시각) 알림을 잡고, 1분마다 도착(`SENT`)으로 바꾼다. 새 API `GET /api/reminders`. 알림 기능 전에 등록한 계약은 앱 시작 때 채운다.
- **계정 (`DEC-53`)**: `PATCH /api/users/me`(닉네임 1~20자), `DELETE /api/users/me`(개인 정보 삭제, 토큰 전부 무효화, 쿠키 삭제). 탈퇴 이벤트는 같은 트랜잭션에서 Feature 3 계약 논리 삭제와 대기 알림 취소를 한다. 닉네임은 가입 때만 카카오 값을 쓰고 이후 로그인에서 덮어쓰지 않는다. 카카오 unlink는 Admin 키가 없어 아직 호출하지 않는다.
- **fe**: 상담 시작·질문·분석 중(2초 폴링)·결과(조건·절차·근거·안내 문구)·실패 재분석 화면을 실제 API로 연결하고 개발용 데모를 지웠다. 계약 갱신 화면, 일정·알림 화면(상단·하단 메뉴 '알림'), 계약 상세의 D-day·상담 기록, 프로필의 닉네임 변경·회원 탈퇴를 추가했다. 쓰지 않는 Vue 템플릿 파일(HelloWorld, TheWelcome, icons, counter store, AboutView, base.css, logo.svg)을 지웠다.
- **문서**: `feat3-feat4.yaml`에 Users `PATCH`, Reminders, 재분석 규칙을 반영했다. `auth-erd.md` 탈퇴 구현 상태, F3 README 열린 질문을 갱신했다.
- 테스트: 백엔드 219개 중 215개 통과. 실패 4개는 이전부터 있던 것이다(Testcontainers 컨텍스트, Windows 경로 아키텍처 테스트 2개, lease CHECK 예외 타입). fe `npm run lint`·`npm run build` 통과.

## 2026-12-17 · Feature 4 상담 API 구현 (B-03, B-08~B-10)

- **상담 API 5개**: 목록(`GET /api/leases/{leaseId}/consultations`), 시작(`POST …/consultations`), 조회(`GET /api/consultations/{caseId}`), 답변(`POST …/answers`), 재분석(`POST …/analyses`, `202`). 질문은 서버 규칙(`QuestionPlanner`)으로 하나씩 묻고, 분석은 커밋 뒤 전용 스레드에서 돌며 fe는 `GET`으로 폴링한다.
- **분석 안전장치**: 결과 저장·실패 표시는 `ANALYZING`이 된 시각까지 맞을 때만 반영한다(재분석·시간 초과와의 경쟁 방지). AI 인용은 `source_chunk` 원문에 그대로 있을 때만 저장하고(DEC-32), 없으면 `FAILED`(`CITATION_UNVERIFIED`). 5분 넘게 멈춘 분석은 `AI_TIMEOUT`으로 정리하고, 분석 시작 요청은 사용자당 분당 10회(`429 AI_RATE_LIMITED`)로 제한한다.
- **분석기 2종**: `consultation.analyzer=ollama`(기본, Spring AI 구조화 출력)와 `rule-based`(모델 없이 규칙으로 예비 판단, fe 연동·시연 대비). 근거 검색은 지금 DB에서 가져오고, Chroma 검색은 #23에서 같은 인터페이스로 바꾼다.
- **DB**: Flyway `V400`(상담 테이블 4개), `V401`(주택임대차보호법 제3조·제3조의3·제4조·제8조 원문 시드, 2026. 1. 2. 시행본). 제3조의2(우선변제)는 원문을 글자 단위로 확인하지 못해 넣지 않았다.
- **설계와 다른 점**: 질문이 더 남지 않은 `NEEDS_INFO`(상담 중 입주 체크가 채워진 경우)도 재분석 API로 분석을 시작할 수 있다. 설계 YAML은 이 경우를 `409`로 적었다.
- 테스트: 상담 테스트 58개(DB 통합 7개 포함)와 Docker 없이 도는 기존 테스트를 합친 133개가 통과했다. 실제 Ollama 모델로 끝까지 저장하는 확인은 Docker가 중간에 멈춰 끝내지 못했다.

## 2026-12-16 · Swagger 명세 운영 규칙 정렬

- 최종 전체 테스트는 132개 중 131개 통과했습니다. 기존 lease DB 테스트 1개는 CHECK 위반 예외 타입 차이로 실패했으며, 동료 담당 코드는 수정하지 않았습니다. Feat1·2 관련 테스트와 Java 컴파일·실행 JAR 생성은 통과했습니다.

- 최종 구조는 Feat1 housing 헥사고날 / Feat2 housingsupport MVC입니다. IncomeBand는 각 업무 도메인이 소유하며 common/domain은 제거했습니다. 관련 Java 전체의 포맷과 명명 규칙도 통일했습니다.

- 담당 범위에 맞춰 Feat1(housing)만 헥사고날로 유지하고 Feat2(housingsupport)를 Controller→Service MVC로 전환했습니다. F2 포트·어댑터·중복 Command를 제거하고 소득 구간 소유권과 문서·테스트를 정리했습니다.
- 헥사고날 경계를 housing 단일 모듈로 모으고 주거 전용 설정·페이지 DTO도 내부로 이동했습니다. auth/lease/refund는 기존 MVC 코드를 유지하며 최상위 F1·2 패키지 재생성을 경계 테스트로 막습니다.
- Feat1·2 HTTP DTO를 request/response 폴더로 구분하고 내부 command/result와 분리했습니다. 월세 코드는 MONTHLY_RENT로 정리하고 기존 WOLSE 입력 호환을 유지했습니다. 선택 테스트47개가 통과했습니다.
- Feat1·2 Models 컨테이너를 제거하고 입력/출력 포트·순수 application/domain·web DTO·검토용 출력 어댑터로 분리했습니다. Swagger 실기동에서27개 API 렌더링과503 응답을 확인하고 경계/회귀 테스트46개를 통과했습니다.
- Feat1·2 설계를 Feature3·4와 같은 YAML 경로/목록 규칙으로 제공하고, api-contract 프로필의 미구현 API를 구현 정본에서 제외했습니다. 선택 컨트롤러 테스트41개를 통과했습니다.

## 2026-12-15

- Feat1·2 27개 설계 API 컨트롤러와 Swagger, 원/만원 결과 계약·정책 부분변경 DTO를 추가했습니다. 설계 프로필은 미구현503을 반환합니다.
- 기존 이슈를 총괄 #28과 네이티브 선행 관계로 연결하고 API→구현→화면 통합 순서를 기록했습니다.

## 2026-12-15 · 프런트엔드 카카오 로그인·계약·보증금 반환

- 카카오 로그인, 새로고침 시 세션 복원, Access 토큰 자동 재발급, 프로필 확인과 로그아웃을 연결했다.
- 내 계약 목록·등록·조건 수정·입주 체크·삭제와 보증금 반환 기록·삭제를 기존 API에 연결했다.
- 상담 시작, 추가 질문, 분석 중·결과·재시도 화면은 개발 모드 예시로 확인할 수 있다.

## 2026-12-15 · 공통 Auth: 카카오 로그인·토큰 재발급·로그아웃·내 정보 API 구현

- **카카오 로그인** (`POST /api/auth/kakao/login`): 인가 코드로 카카오 사용자를 확인해 가입·갱신하고, Access JWT(1시간)를 본문으로, Refresh 토큰(14일)을 HttpOnly 쿠키로 준다. DB에는 Refresh 토큰의 SHA-256 해시만 저장한다.
- **토큰 재발급** (`POST /api/auth/refresh`): 쓸 때마다 같은 family의 새 토큰으로 교체한다. 이미 교체된 토큰이 다시 오면 탈취로 보고 그 사용자의 토큰을 모두 무효화한다(엄격). fe는 재발급을 한 번에 하나만 보내야 한다.
- **로그아웃** (`POST /api/auth/logout`)은 항상 `204`로 쿠키를 지우고, **내 정보** (`GET /api/users/me`)는 탈퇴한 사용자면 토큰이 남아 있어도 `401`이다.
- **인증 연결**: `@AuthUserId`가 Bearer 토큰을 먼저 보고, `local` 프로필에서만 `X-Dev-User-Id`를 받는다. 테이블은 Flyway `V300`이며 [`auth-erd.md`](docs/domains/housing/features/feat3-feat4-integration/contracts/auth-erd.md)를 0.2.0(`review`)으로 올렸다.
- **환경변수**: `AUTH_JWT_SECRET`, `KAKAO_CLIENT_SECRET`을 `.env.example`에 추가했다. 회원 탈퇴(`DELETE /api/users/me`)와 fe 연동은 후속 작업이다.

## 2026-12-14 · F1 월 부담 시뮬레이션·F2 조건 변경 비교 설계

- HF 참고 금리 API의 공식 필드·주택유형·인증 필요 여부를 확인하고 실호출 미검증 경계를 기록했다.
- 기존 계산·정책 추천 엔진을 재사용하는 일괄 시뮬레이션, 참고 금리, 동일 버전 정책 전후 비교 REST 3개를 추가 설계했다.
- 임시 조건과 저장 프로필을 분리하고 웹·모바일 진입·취소·근거 확인·복귀 흐름 및 실패 상태를 정의했다.
- Figma 웹·모바일 16개 화면을 공통 원본으로 구성하고 기존 계산·추천·주거 여정에 연결했다. 네이티브 액션 분기 30개와 금액 예시를 검증했으며 실제 API 연동은 수행 전이다.

## 2026-12-11 · 인증·Feature 3·4 API 명세(Swagger)와 ERD 보완

- **OpenAPI 3.1 명세 신설**: `be/src/main/resources/static/openapi/feat3-feat4.yaml`에 인증 5개, Feature 3 계약 8개, Feature 4 반환·상담 7개 등 API 20개를 design-first로 정의했다. springdoc으로 `/swagger-ui.html`에서 볼 수 있고, 다른 기능 명세는 `springdoc.swagger-ui.urls`에 파일을 추가하면 함께 보인다.
- **Feature 3·4 규약을 Feature 1·2에 맞춤**: `/api` 접두사(`DEC-42`, `DEC-38` 대체), `Idempotency-Key` 헤더(`DEC-43`, `DEC-39` 대체), camelCase JSON과 `{data, meta}`·`{error}` 봉투(`DEC-44`)로 통일했다. Feature 1·2 문서는 바꾸지 않았다.
- **인증 설계**: 카카오 로그인 + 자체 JWT, Refresh 토큰 HttpOnly 쿠키 교체 방식(`DEC-45`)과 `users`·`refresh_token` 테이블([`auth-erd.md`](docs/domains/housing/features/feat3-feat4-integration/contracts/auth-erd.md))을 새로 정의했다.
- **상담 방식 확정**: 빠진 사실 질문은 서버가 동기로, AI 분석은 비동기 + 폴링으로 처리한다(`DEC-47`). 반환금 초과 입력 거부·계약 행 잠금, 상담 상태·모델 버전 컬럼, Chroma 컬렉션 분리로 `OQ-08`~`OQ-13`을 해소했다.
- **ERD 0.2.0**: Feature 3·4 ERD에 멱등 컬럼, `UNIQUE(lease_id, check_type)` 확정, `BIGINT UNSIGNED`, 타임스탬프, CHECK 제약, Flyway용 DDL 초안을 추가했다. `lease.home_id`는 물리 FK 없는 논리 참조로 정리했다.
- **프런트 표기 Vue 3로 정정**: Feature 3·4 문서와 공용 md(`docs/README.md`, `architecture/`, `infrastructure/`)의 React 표기를 Vue 3로 바꿨다(`DEC-46`).
- **Feature 1 협의 필요**: 삭제된 집 카드 포함 조회와 사용자별 집 카드 목록을 위한 `HomeCardQueryPort` 메서드 2개를 [`erd-overview.md`](docs/domains/housing/features/feat3-feat4-integration/contracts/erd-overview.md)에 요청 사항으로 정리했다.

## 2026-12-11 · 스택·운영 규칙 불일치 정리

- **AI 스택 확정**: 별도 Python FastAPI AI 서비스 없이 **Spring AI(Ollama) + Chroma 벡터 스토어**로 통일했다. `README.md`, `AGENTS.md`, `be/AGENTS.md` 표기를 맞췄고, `docs/` 설계 문서(아키텍처·계약·PRD)에 남은 Python 서비스 전제는 후속 PR에서 정리한다.
- **CI 현황 정정**: 2026-12-08 항목의 "정본 CI/CD는 GitHub Actions" 서술은 현재와 다르다. 원격 저장소는 SSAFY GitLab이며, CI 파이프라인은 러너 미연결로 제거되어 **현재 CI는 없다**.
- **에이전트 포인터 파일 정정**: `CLAUDE.md`·`CODEX.md`·`GEMINI.md`·`CLINE.md`의 "GitHub Flow" 표기를 `AGENTS.md` 기준인 develop 중심 간소화 Git Flow로 고쳤다.
- **PR/MR 템플릿**: 삭제된 `docs/_skills/.../check_docs.py` 체크 항목을 변경 파일·활성 링크 수동 점검으로 교체했다.
- **테스트 MySQL 버전 고정**: Testcontainers 이미지를 `mysql:latest`에서 개발 환경과 같은 `mysql:8.4`로 고정했다.

## 2026-12-09 · Feature 1~4 통합 발표 PDF 정리

- 화면 정의서, 사용자 워크플로우, Feature별·전체 ERD를 하나의 발표 PDF로 묶고 README 최상단에서 바로 열 수 있게 했다.
- `output/pdf/`의 중간 산출 PDF를 제거해 최종 통합 PDF만 남겼다.

## 2026-12-08 · Feature 1·2·3·4 통합 PRD와 handoff 계약 확정

- `feat1234.prd.md`로 집 탐색(F1)·정책 매칭(F2)·계약 관리(F3)·보증금 반환 상담(F4)을 하나의 발표 흐름으로 묶고, 전환 경계를 `home_card.id → lease.home_id` 논리 참조로 고정했다.
- `contracts/feat3-feat4-api-handoff.md`로 home-cards·buildings·policies·notices API 전달 계약을 정본화하고 HousingContext v1.1.0 envelope을 정의했다.
- `청년주거안심AI비서PRD.html` 탭형 통합 PRD와 생성 스크립트를 추가하고, 동건 원본 패키지 파일명의 다운로드 접미사를 정리해 끊어진 링크 34건을 해소했다(`check_docs.py` 오류 0).

## 2026-12-08 · Feature 1·2 화면 흐름 및 와이어프레임 개선

- 홈의 집 탐색·정책 추천 분기를 User Flow로 표시하고 지도 등록을 `S-02A` 드로어로 분리했다. 경쟁 서비스 근거, 화면 간격, 육각형 지도 클러스터, 코드 범례를 정본 문서와 `prd.html`에 반영했다.

## 2026-12-08 · Feature 1·2 10개 외부 API 전수 감사 · 17테이블 DDL · 3대 기둥 정합 완료

- **10개 외부 API 실측/Swagger 전수 감사**: `.env` 인증키 기반 공공 API 4종 + Kakao Local 3종(`address`/`keyword`/`coord2regioncode`) 총 13개 표본 HTTP 200 검증, 전남광주 개편 코드(`12210`~`12330`) 실증 및 구버전 오진 정정, 미신청 5종(`15134735`, `15108420`, `15126472`, `15126474`, `15077871`) Wave 1 1-click 게이트 분리.
- **17테이블 MySQL 8.4 DDL (`V1`~`V6`) · 24+4 API 계약 정본**: 건축물대장(`building_ledger`), 4종 실거래(`lease_type` 분리 · `SINGLE_FAMILY` 동 전체 분포), 대출금·금리 월지출(`expense_analysis`), 다중 관심지역 프로필(`preferred_regions_json`) 및 `region_sido IS NULL` 전국 매칭, 복지로 이종 XML(`15108347` vs `15090532` 36건<=37/일), 마이홈 공고(`active_snapshot_json`/`pending_snapshot_json` 격리), `Outbox SKIP LOCKED(+5m) → Chroma(/data/chroma) → 단조 active_version_no CAS + RETIRE_INDEX` 완성.
- **엔지니어링 3대 기둥 (`architecture/`·`engineering/`·`infrastructure/`) 신설 및 보완**: Bearer JWT·CSRF/CORS·프록시 신뢰 경계·탈퇴 파기, `ai-gateway` PII 마스킹 + 본문 파싱 `AiNumericGuard`, `ingest_run.active_source` 락 + Batch→Web `/internal/v1/cache/evict` + 30s 워터마크, Python FastAPI JSON 로그/`/metrics`, Chroma/Flyway 런북 완비.
- **CI/CD 및 브랜치 정책 정정**: 초기 `.gitlab-ci.yml` 폐기 이후 현재 정본 CI/CD 파이프라인은 GitHub Actions (`.github/workflows/`)이며, `AGENTS.md` 기준 `develop` 중심 간소화 Git Flow를 따름.
- **구버전 증거 정리 및 시각화 재검증**: 중복/오진 12-07~08 증거 9건 삭제, `feat1-feat2-integration` · `feat1` · `feat2` `prd.html` 재생성 및 Chrome DevTools 검증(`smallComputedCount=0`, 콘솔 오류 0), `check_docs.py` 오류/경고 0 통과.
- **`backend-prd-reviewer` 4차 최종 감사 통과 (`94 / 100 · READY TO IMPLEMENT`, `P0` 0 · `P1` 0)**: 1차(`68점`)→2차(`83점`)→3차(`88점`) 지적 사항(Outbox CAS·Sweeper `SET` 순서·`REBUILD_INDEX`·`housing_notice` `is_active`/13종 스칼라·`rent_stat` `3/6/12/24`·ErrorCode/`PROVIDER_FAILED` `503` 단일화)을 전량 해소하고 [`2026-12-08_backend-prd-review.md`](docs/domains/housing/features/feat1-feat2-integration/evidence/2026-12-08_backend-prd-review.md) 발행.

## 2026-12-07 · F1/F2 기능별 상세 설계 보완

- 채택 10개 기능의 입력·결과·예외 30장면과 후속 흐름, API·저장·외부 필드 매핑을 통합 PRD에 반영.
- 필수 공공 API 4개 발급 안내, Kakao 인증 실패 상태, 키·원본 오류를 출력하지 않는 목록→상세 검증 도구 추가.

## 2026-12-07

- 통합 PRD의 기능 채택/미구현 상태를 구분하고 최소 참조 통합·실패 격리를 명시.
- 실제 FK를 구분한 ERD, 한 섹션의 가로 스크롤 7화면, F3 전달 계약과 그림 추가.
- 주소 지역 식별자, 정책 활성 버전 복합 FK, 프로필 생략·버전 고정 조회·서버 주소 검색 계약 보완.
- 외부 API 28개 작업의 키 없는 검증 기록 추가. 인증 데이터 호출 성공은 미검증.
- 저장소 내부 HTML 생성 엔진과 브라우저 캡처 증빙 추가.

## 2026-11-30

- **프로젝트 운영 하네스 및 브랜치/PR 정책 수립**
  - `AGENTS.md`에 develop 중심 Git Flow 전략, `feature/` 접두사 통일, Issue 선택적 생성 원칙 수립.
  - 공식 PR/MR 템플릿(`.gitlab/merge_request_templates/`, `.github/pull_request_template.md`) 및 이슈 템플릿(`.gitlab/issue_templates/`, `.github/ISSUE_TEMPLATE/`) 추가.
  - PR 생성 시 공식 템플릿을 준수하여 구체적 구현 내역과 검증 결과를 정리하도록 AI 및 개발자 지침 명시.
  - 다중 에이전트 엔트리 파일(`CODEX.md`, `CLAUDE.md`, `GEMINI.md`, `CLINE.md`) 추가.
  - 세션·아이디어 관리용 로컬 파일(`handoff.md`, `improvements.md`, `project-roadmap.md`)은 `.gitignore`로 제외.
- **Feature 1·2 설계와 API 근거 문서 정리** (`docs/`)
  - **Feature별 버전 명시 PRD v0.1 작성 (`YYYY-MM-DD_vX.Y_prd.md`)**:
    - Feature 1 PRD (당시 문서, 현재 파일 미보존): 관심 주택 등록, 실거래가 백분위 비교, 건축물대장 매칭, 월 지출 계산 및 AI 해설.
    - Feature 2 PRD (당시 문서, 현재 파일 미보존): 점진적 프로필 입력, 복지로/마이홈 정책 수집, 3단계 조건 매칭, Outbox/RAG 색인 게이트.
    - 기획 변경 및 마이그레이션 이력 추적을 위해 기능 루트에 날짜와 버전을 명시하는 규칙으로 통일하고, `CONVENTIONS.md` 및 `feature-docs-a-to-z` 스킬과 포털 인덱서(`build_index.py`)에 반영.
  - 국토교통부 실거래가, 건축물대장, 복지로, 마이홈 등 공공 API 명세를 확인하고 근거를 보관.
  - 데이터 필요 목록(55개 항목), 스키마 근거 대조표, 추적표, 결정 로그, ADR 0001~0004 작성.
  - Feature 3·4 연계용 데이터 계약 제안서(`handoff-to-feat3-4`) 작성.
  - 설계 리포트(HTML) 작성.
- **문서 도구 추가**
  - 문서 스킬 3종: `docs-organizer`, `feature-api-discovery`, `feature-docs-a-to-z`와 PRD 템플릿.
  - 문서 포털(`docs/resources/index.html`)과 md 뷰어(`viewer.html`), 목록 생성(`build_index.py`), 실행 스크립트(`view.sh`, `a-to-z.sh`).
- **CI/CD 파이프라인 비활성화**: SSAFY GitLab 러너(Runner) 미지원으로 인한 팬딩 방지를 위해 `.gitlab-ci.yml` 제거. 로컬 뷰어(`view.sh`) 전용으로 운용.
