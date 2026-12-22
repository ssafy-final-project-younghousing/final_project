# be — 백엔드

청년 주거 안심 AI 비서의 백엔드. Spring Boot 기반 REST API.

## 프로젝트 스펙

| 항목 | 선택 | 비고 |
|---|---|---|
| Project | Gradle - Groovy | |
| Language | Java | |
| Spring Boot | 4.2.0 | mybatis-spring-boot-starter가 Boot 4.x를 지원하는 4.1.0을 수동 추가 (Initializr 메타데이터가 아직 반영 전) |
| Java | 21 | Spring AI 2.x 개발 기준 |
| Packaging | Jar | |
| Configuration | YAML | |
| Group / Package | `com.youthhousing` | |
| Spring AI | 2.1.0 (Boot 4.2 대응 버전) | |

### 의존성

- Spring Web, Validation
- MyBatis Framework (`mybatis-spring-boot-starter:4.1.0`)
- MySQL Driver
- Flyway Migration
- 서버 공통 GMS Responses API (`GMS_API_KEY`, `GMS_MODEL`)
- Lombok
- DevTools, Actuator
- Testcontainers (테스트 전용)

## 주요 기능 (Feature 1~4 API)

1. **관심 주택 등록과 AI 주거비 분석 (Feature 1)**: 실거래가 비교, 건축물 용도 확인, 월 지출 계산 및 AI 분석
2. **내 조건에 맞는 주거 지원 찾기 (Feature 2)**: 복지로·마이홈 공공 정책 조건 매칭 및 신청 가이드
3. **실제 계약 등록과 일정 관리 (Feature 3)**: 계약 전환, 갱신 이력, 입주 체크리스트 및 만료 알림
4. **보증금 반환 관리와 AI 법률 상담 (Feature 4)**: 미반환 잔액 계산, 주택임대차보호법·판례 기반 법률 RAG 상담

DB 설계 근거(PK/FK/UK, ERD)는 `docs/domains/housing/features/feat1-feat2-integration/contracts/`, `docs/domains/housing/features/feat3-feat4-integration/`를 참고합니다.

## 로컬 개발 환경 — Docker

이 프로젝트는 **MySQL**과 **GMS API 키**가 필요합니다. 앱(Spring Boot) 자체는 컨테이너화하지 않고 로컬 JVM에서 직접 돌리며, Docker는 MySQL을 띄우는 용도로만 씁니다.

| | 내용 |
|---|---|
| 설치 | Docker Desktop (Mac/Windows 설치 과정 동일) |
| 띄우는 것 | MySQL 8.4 |
| 테스트 | `./gradlew test` 실행 시 Testcontainers가 테스트 중에만 자동으로 컨테이너를 띄우고 끝나면 정리 (코드 수정 불필요) |
| 상시 개발 DB | 레포 루트의 `docker-compose.dev.yml`로 MySQL을 띄워두고 `bootRun` |

## 로컬 실행

```bash
# 레포 루트에서 MySQL 기동 (로컬 네이티브 MySQL과 충돌 방지를 위해 호스트 포트 3307 사용)
docker compose -f docker-compose.dev.yml up -d

# be/ 에서
cd be
./gradlew bootRun      # http://localhost:8080, application.yml 기본값(DB_USER/PASSWORD=youthhousing)으로 바로 붙음
./gradlew test         # Testcontainers 통합 테스트 (Docker 데몬 필요)
./gradlew compileJava  # 컴파일만 빠르게 확인
```

IntelliJ에서 실행해도 동일합니다 — Docker Desktop만 켜두면 `YouthHousingApplication`을 평소처럼 Run/Debug 하면 됩니다.

## fe ↔ be 연동 (CORS)

fe(Vite 개발 서버)는 개발자마다 포트가 3000~3007 사이에서 달라질 수 있어서, `WebConfig`(`src/main/java/com/youthhousing/config/WebConfig.java`)가 `http://localhost:[3000,3001,…,3007]` 포트 목록을 허용하도록 CORS를 설정해뒀습니다. fe 쪽에서는 `vite.config.js`의 `server.proxy`가 `/api` 요청을 이 서버(`:8080`)로 전달해주므로, 로컬 개발에서는 보통 CORS를 직접 신경 쓸 일이 없습니다.

## 배포 (prod)

`be/Dockerfile`은 **prod 배포 전용**입니다 (멀티스테이지: Gradle 빌드 → JRE 실행). dev 루프에서는 쓰지 않습니다.

## 작업 규칙

be 전용 작업 규칙은 [`AGENTS.md`](./AGENTS.md)를 참고합니다. 전역 규칙(브랜치 전략, PR 템플릿 등)은 [루트 AGENTS.md](../AGENTS.md)가 기준입니다.

## Feature 1·2 API 계약 검토

기본 Swagger의 `설계 · Feature 1·2 (YAML)`에서 신규 27개 API 스키마를 확인합니다. 동적 문서는 `local,api-contract` 프로필로 실행한 뒤 `/v3/api-docs/feat1-feat2-contract`를 봅니다. 업무 구현 전이므로 설계 요청은 503을 반환합니다. [실행·화면 매핑·구현 순서](../docs/domains/housing/features/feat1-feat2-integration/specs/2026-12-15_v1.1_controller-openapi-contract.md)를 확인하세요.

구현 명세는 `/v3/api-docs`, 구현 전 설계는 `/openapi/feat1-feat2.yaml`·`/openapi/feat3-feat4.yaml`로 구분합니다. `api-contract`에서도 설계 스텁은 구현 명세에서 제외되며 별도 검토 그룹에만 나타납니다.

## Feature별 코드 구조 (2026-12-16)

**Feat1은 housing의 헥사고날, Feat2는 support의 MVC**입니다. auth/lease/refund는 기존 MVC/계층형 코드를 유지합니다. [상세 규칙](AGENTS.md#6-feat1은-헥사고날-feat2는-mvc)을 따릅니다.

| 구분 | 위치 (com/youthhousing 기준) |
|---|---|
| F1 요청·응답 | housing/adapter/in/web/{market,homecard,expense}/dto/{request,response} |
| F1 입력/출력 포트 | housing/application/port/{in,out} |
| F1 서비스·순수 결과·규칙 | housing/application/service, result, housing/domain |
| F1 출력 어댑터·조립 | housing/adapter/out, housing/config/HousingContractConfig |
| F2 Controller | housingsupport/api/HousingSupportController.java |
| F2 요청·응답 | housingsupport/api/dto/{request,response} |
| F2 Service | housingsupport/application/HousingSupportService.java |
| F2 값·실제 영속성 | housingsupport/domain, housingsupport/persistence(실제 구현 시) |
| F1 월 부담 분석 소득 구간 | housing/domain/expense/IncomeBand.java |
| F2 주거 지원 자격 소득 구간 | housingsupport/domain/IncomeBand.java |
| Swagger 집계 | config/ContractOpenApiConfig.java |

F2의 UseCase/port/Command/unavailable 어댑터는 제거했습니다. 실제 DB/정책 매칭/AI는 아직 미구현이라 검토 프로필의 서비스가503을 반환합니다. 구조 정리가 실제 업무 구현 완료를 뜻하지 않습니다.

### AI·카카오 환경변수

루트 `.env.example`을 `.env`로 복사해 채웁니다. `be/` 또는 저장소 루트에서 실행하면 Spring이 루트 `.env`를 읽습니다. 배포 환경변수가 우선하며 실제 값은 커밋하지 않습니다.

- `GMS_API_KEY` / `GMS_MODEL=gpt-6-sol`: F1·F2·F4 공통 GMS Responses API. Ollama와 별도 Python 서버는 사용하지 않습니다.
- `KAKAO_MAP_REST_API_KEY`: 기존 지도 앱의 주소·법정동 검색용 REST 키(서버).
- 지도는 MapLibre + OpenFreeMap, 대체 지도는 Leaflet + OpenStreetMap을 사용합니다. 주변 시설은 Overpass에서 조회하며 장애 또는 빈 결과일 때 카카오 Local을 사용합니다. 주소·단지명과 법정동 코드 확인에는 서버의 카카오 Local 키가 필요합니다.
- `KAKAO_REST_API_KEY` / `KAKAO_CLIENT_SECRET`: 동료의 로그인 앱 OAuth 키(서버). 지도 앱 키와 섞지 않습니다.
- `AUTH_JWT_SECRET`: 우리 서비스 JWT 서명 키. `DATA_GO_KR_SERVICE_KEY`는 공공데이터 수집 키이며 별도로 유지합니다.

상담은 기존 원문 검색·서버 계산·인용 검증을 유지하고 모델 호출만 공통 클라이언트로 교체했습니다. 키가 없거나 공급자 응답이 거절/미완료이면 503 또는 분석 실패를 표시하며 다른 모델로 자동 대체하지 않습니다.
