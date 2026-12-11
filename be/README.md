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
- Spring AI Ollama 스타터 (`spring-ai-starter-model-ollama`)
- Lombok
- DevTools, Actuator
- Testcontainers (테스트 전용)

## 주요 기능 (Feature 1~4 API)

1. **관심 주택 등록과 AI 주거비 분석 (Feature 1)**: 실거래가 비교, 건축물 용도 확인, 월 지출 계산 및 AI 분석
2. **내 조건에 맞는 주거 지원 찾기 (Feature 2)**: 복지로·마이홈 공공 정책 조건 매칭 및 신청 가이드
3. **실제 계약 등록과 일정 관리 (Feature 3)**: 계약 전환, 갱신 이력, 입주 체크리스트 및 만료 알림
4. **보증금 반환 관리와 AI 법률 상담 (Feature 4)**: 미반환 잔액 계산, 주택임대차보호법·판례 기반 법률 RAG 상담

DB 설계 근거(PK/FK/UK, ERD)는 `docs/domains/housing/features/feat1-feat2-integration/contracts/`, `docs/domains/housing/features/feat3-feat4-integration/`를 참고합니다.

## 로컬 개발 환경 — Docker를 쓰는 이유

이 프로젝트는 **MySQL**과 **Ollama**(Feature 4 AI 상담 모델 서버)가 필요합니다. 앱(Spring Boot) 자체는 컨테이너화하지 않고 로컬 JVM에서 직접 돌리며, Docker는 MySQL·Ollama 두 개를 띄우는 용도로만 씁니다.

### Docker를 쓰는 경우 (추천)

| | 내용 |
|---|---|
| 설치 | Docker Desktop (Mac/Windows 설치 과정 동일) |
| 띄우는 것 | MySQL 8.4, Ollama |
| 테스트 | `./gradlew test` 실행 시 Testcontainers가 테스트 중에만 자동으로 컨테이너를 띄우고 끝나면 정리 (코드 수정 불필요) |
| 상시 개발 DB | 레포 루트의 `docker-compose.dev.yml`로 MySQL(+Ollama)을 띄워두고 `bootRun` |

**장점**: Mac/Windows 설치 과정 동일, MySQL/Ollama 버전 통일, 로컬 OS를 더럽히지 않음, `./gradlew test`만 돌려도 Testcontainers가 끝까지 통합 검증.
**단점**: Docker Desktop 설치 자체가 처음엔 번거로움(Windows는 WSL2 필요), 리소스 추가 사용.

### Docker를 안 쓰는 경우

로컬에 MySQL 8.4를 직접 설치하고 `youth_housing` 스키마를 만든 뒤 `DB_USER`/`DB_PASSWORD` 환경변수를 설정합니다. Ollama도 [ollama.com](https://ollama.com)에서 직접 설치합니다. 이 경우 `YouthHousingApplicationTests`의 `@Import(TestcontainersConfiguration.class)`를 지우거나 로컬 DB로 붙게 테스트 설정을 바꿔야 합니다 (현재 코드는 Testcontainers 전제).

**장점**: Docker Desktop 설치 불필요, 기존에 MySQL 써봤으면 익숙함.
**단점**: Mac/Windows마다 설치 방법이 다름, 팀원 간 버전이 어긋날 수 있음, 테스트 코드도 같이 손봐야 함.

## 로컬 실행

```bash
# 레포 루트에서 MySQL·Ollama 기동 (로컬 네이티브 MySQL과 충돌 방지를 위해 호스트 포트 3307 사용)
docker compose -f docker-compose.dev.yml up -d

# be/ 에서
cd be
./gradlew bootRun      # http://localhost:8080, application.yml 기본값(DB_USER/PASSWORD=youthhousing)으로 바로 붙음
./gradlew test         # Testcontainers 통합 테스트 (Docker 데몬 필요)
./gradlew compileJava  # 컴파일만 빠르게 확인
```

IntelliJ에서 실행해도 동일합니다 — Docker Desktop만 켜두면 `YouthHousingApplication`을 평소처럼 Run/Debug 하면 됩니다.

## fe ↔ be 연동 (CORS)

fe(Vite 개발 서버)는 개발자마다 포트가 3000~3007 사이에서 달라질 수 있어서, `WebConfig`(`src/main/java/com/youthhousing/config/WebConfig.java`)가 `http://localhost:300[0-7]` 패턴을 전부 허용하도록 CORS를 설정해뒀습니다. fe 쪽에서는 `vite.config.js`의 `server.proxy`가 `/api` 요청을 이 서버(`:8080`)로 전달해주므로, 로컬 개발에서는 보통 CORS를 직접 신경 쓸 일이 없습니다.

## 배포 (prod)

`be/Dockerfile`은 **prod 배포 전용**입니다 (멀티스테이지: Gradle 빌드 → JRE 실행). dev 루프에서는 쓰지 않습니다.

## 작업 규칙

be 전용 작업 규칙은 [`AGENTS.md`](./AGENTS.md)를 참고합니다. 전역 규칙(브랜치 전략, PR 템플릿 등)은 [루트 AGENTS.md](../AGENTS.md)가 기준입니다.
