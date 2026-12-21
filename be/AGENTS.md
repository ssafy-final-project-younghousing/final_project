# be/AGENTS.md

`be/` 디렉터리 안에서 작업할 때 적용되는 규칙입니다. 브랜치 전략, 커밋 규칙, PR 템플릿 등 전역 규칙은 루트 [`AGENTS.md`](../AGENTS.md)를 그대로 따릅니다. 여기서는 백엔드 전용 스택·컨벤션만 다룹니다.

---

## 1. 스택

- **언어/빌드**: Java 21, Gradle(Groovy)
- **프레임워크**: Spring Boot 4.2.0
- **영속성**: MyBatis 4.1.0 (Spring Data JPA 사용 안 함), MySQL 8.4
- **마이그레이션**: Flyway (`src/main/resources/db/migration/V{n}__*.sql`)
- **AI**: F1·2는 GMS Gemini 프록시의 서버 전용 `GMS_API_KEY`로 원문·계산 근거를 전달한다. 기존 F4 Spring AI(Ollama)·Chroma 구성과 코드는 유지한다. 금액·자격 판정은 서버 규칙이 소유하고 LLM이 새 수치나 자격을 확정하지 않는다. 질문·키·외부 오류 본문을 로그에 남기지 않는다.
- **그룹/패키지**: `com.youthhousing` (사내 조직명 등 노출 금지)

## 2. 로컬 개발 환경

앱 자체는 컨테이너화하지 않고 로컬 JVM(IntelliJ Run/Debug 또는 `./gradlew bootRun`)에서 직접 돌립니다. MySQL·Ollama만 레포 루트의 `docker-compose.dev.yml`로 띄웁니다.

```bash
# 레포 루트에서
docker compose -f docker-compose.dev.yml up -d

# be/ 에서
cd be
./gradlew bootRun      # 앱 직접 실행 (application.yml 기본값으로 바로 붙음)
./gradlew test         # Testcontainers가 자체 MySQL/Ollama를 띄워 통합 테스트 (Docker 데몬 필요)
```

Docker를 쓰는 이유, dev/prod 구분, `be/Dockerfile`이 prod 전용인 이유는 `be/README.md`를 참고합니다.

## 3. 디렉터리 구조

```
be/
├── src/main/java/com/youthhousing/      # 애플리케이션 코드
├── src/main/resources/
│   ├── application.yml                   # datasource/flyway/mybatis/ollama 설정
│   ├── db/migration/                      # Flyway DDL (V1, V2, ...)
│   └── mapper/                            # MyBatis XML 매퍼
├── src/test/java/com/youthhousing/       # 테스트 (Testcontainers 전제)
├── build.gradle
└── Dockerfile                             # prod 배포 전용, dev에서는 안 씀
```

## 4. AI 컨벤션 스킬

`be/.claude/skills/`에 Spring Boot/MyBatis/MySQL/Docker 전용 스킬이 들어 있습니다.

| 스킬 | 용도 |
|---|---|
| `springboot-patterns` | REST API, 레이어드 아키텍처, 캐싱, 비동기 |
| `springboot-security` | 인증/인가, 시큐리티 설정 |
| `springboot-tdd` / `springboot-verification` | TDD, 검증 체크리스트 |
| `mybatis-patterns` | 매퍼 설계, 동적 SQL, 트랜잭션 |
| `mysql-patterns` | 쿼리 성능, 인덱스 |
| `java-coding-standards` | 자바 코드 스타일 |
| `backend-patterns` / `api-design` | 백엔드 아키텍처, API 설계 일반 |
| `database-migrations` | Flyway 등 마이그레이션 관례 |
| `docker-patterns` | Dockerfile/compose 관례 |

출처는 `be/.claude/skills/THIRD_PARTY_NOTICE.md`를 참고합니다 (MIT, [affaan-m/ECC](https://github.com/affaan-m/ECC)에서 선별).

**모든 AI 어시스턴트 공통 지침**: Claude Code는 `.claude/skills/` 디렉터리를 작업 위치에 따라 자동으로 인식·적용합니다. **Codex, AGY, Gemini, Cline 등 `.claude/skills/` 자동 로딩을 지원하지 않는 에이전트는, `be/` 안에서 REST API/MyBatis/DDL/Docker 관련 작업을 시작하기 전에 위 표에 해당하는 `be/.claude/skills/<스킬명>/SKILL.md`를 직접 읽고 그 지침을 따라야 합니다.** 즉 "자동 적용"은 Claude Code 한정이고, 다른 에이전트는 이 AGENTS.md를 읽는 시점에 수동으로 해당 스킬 파일을 열어 참고하는 것으로 동일한 효과를 냅니다.

## 5. 커밋/PR 시 주의

- `be/` 범위 작업은 `feature/be-<기능명>` / `fix/be-<버그명>` 네이밍이 **필수**입니다 (루트 `AGENTS.md` 1장 참고).
- PR 전 `./gradlew compileJava`/`test`가 통과하는지 반드시 확인합니다. Docker가 없는 환경이면 최소 `compileJava`/`compileTestJava`라도 확인합니다.
- DDL 변경은 기존 Flyway 버전 파일을 수정하지 않고 **새 버전 파일을 추가**합니다 (이미 적용된 마이그레이션은 불변).
- ERD/DB 설계 근거는 `docs/domains/housing/features/feat1-feat2-integration/contracts/`, `docs/domains/housing/features/feat3-feat4-integration/`를 참고합니다.

## 6. Feat1은 헥사고날, Feat2는 MVC

아키텍처는 담당 범위에 맞춘다. **Feature 1은 `housing`의 Ports & Adapters**, **Feature 2는 `housingsupport`의 MVC/계층형**이다. `auth`, `lease`, `refund`는 기존 코드를 유지한다. 동료가 담당하는 모듈에 헥사고날 전환을 전파하지 않는다.

```text
com/youthhousing/
├── housing/                       # Feature 1만 헥사고날
│   ├── adapter/in/web/
│   │   ├── market/                # 지도·거래·주소·건물
│   │   ├── homecard/              # 관심 주택·이력
│   │   └── expense/               # 월 부담·시뮬레이션
│   ├── adapter/out/               # F1 출력 포트 구현
│   ├── application/
│   │   ├── port/in/               # 입력 포트·command
│   │   ├── port/out/              # 외부 데이터 접근 계약
│   │   ├── service/               # 유스케이스 구현
│   │   ├── result/                # 순수 결과
│   │   ├── query/
│   │   └── exception/
│   ├── domain/
│   └── config/HousingContractConfig
├── housingsupport/                       # Feature 2 MVC/계층형
│   ├── api/HousingSupportController
│   ├── api/profile/dto/{request,response}/
│   ├── api/policy/dto/{request,response}/
│   ├── api/notice/dto/{request,response}/
│   ├── api/reference/dto/response/
│   └── api/common/dto/response/ # 업무별 HTTP 입력·출력
│   ├── application/HousingSupportService
│   └── domain/                    # 지원 조건 enum 등
├── config/ContractOpenApiConfig    # F1·2 Swagger 문서 집계
├── auth/                          # 기존 MVC/계층형 유지
├── lease/                         # 기존 MVC/계층형 유지
└── refund/                        # 기존 MVC/계층형 유지
```

### Feature 1: housing의 의존 방향

- `adapter/in → application/port/in ← application/service → application/port/out ← adapter/out` 방향을 지킨다. Domain은 JDK·housing/domain만, Application은 JDK·housing/application·housing/domain만 의존한다.
- core에 Spring/Jakarta/Jackson/Swagger/MyBatis, common/api, housingsupport, Controller, web DTO, DB Row를 import하지 않는다. domain이 application을 참조하지 않는다.
- Controller는 입력 포트만 주입받고 Request.toCommand()와 Response.from(...)을 통해 HTTP 경계를 변환한다. HTTP 타입을 입력/출력 포트에 전달하지 않는다.
- 실제 I/O 어댑터가 출력 포트를 구현한다. DB Row·공급자·AI 클라이언트 타입과 변환은 adapter/out에 둔다. 계산·소유권 등 실제 규칙은 application/domain에서 독립 검증한다.
- Bean 조립은 housing/config/HousingContractConfig가 담당한다. core는 Spring 애너테이션을 사용하지 않는다. 현재 api-contract의 unavailable 출력 어댑터는 미구현503을 명시하며 가짜 성공 데이터를 만들지 않는다.

### Feature 2: housingsupport의 MVC 책임

- `housingsupport/api/HousingSupportController → housingsupport/application/HousingSupportService → persistence(MyBatis, 실제 DB 구현 시)`의 기존 팀 계층형 규칙을 따른다.
- Controller는 구체 HousingSupportService를 생성자 주입받고 요청 DTO를 전달한다. 서비스에서 API 응답 DTO를 반환할 수 있다. 이는 F2의 합의된 MVC 규칙이며 F1 core에 적용하지 않는다.
- housingsupport에는 UseCase/port/in/port/out/adapter/unavailable/Command를 만들지 않는다. HTTP DTO와 동일한 command/result 계층을 형식적으로 중복하지 않는다.
- HTTP DTO는 housingsupport/api/{profile,policy,notice,reference,common}/dto/{request,response}에 업무 영역별로 둔다. 응답 조건 스냅샷은 profile 응답 DTO인 HousingProfileConditionsResponse이며 요청 타입을 응답 타입으로 재사용하지 않는다.
- 현재 HousingSupportService는 api-contract 검토용이며 미구현 업무에 공통 BusinessException(SERVICE_UNAVAILABLE)을 반환한다. DB/추천/AI가 구현되지 않은 상태에서 빈 Repository/Mapper나 가짜 응답을 추가하지 않는다. 실제 영속성 구현 시 housingsupport/persistence에 Mapper·Row·XML을 추가한다.
- 정책 조건 변경의 생략/null/false 의미는 HousingProfileChangesRequest.providedFields()로 보존한다. 포트를 제거해도 해당 계약을 유지한다.

### 공유 값·문서화·검증

- IncomeBand는 housing/domain/expense와 housingsupport/domain이 각각 소유한다. 업무 의미가 있는 값은 모양이 같아도 common에 모으지 않는다. 기능 간 전달이 필요하면 경계에서 명시적으로 변환한다. F1/F2는 서로의 내부 DTO·adapter·application을 참조하지 않는다.
- 요청·응답을 거대한 Models/Dtos 컨테이너에 묶지 않는다. 책임·계약은 Javadoc, 내부 구현 이유는 //, HTTP 명세는 Swagger로 적는다.
- 월세 MONTHLY_RENT·전세 JEONSE를 쓰고 기존 WOLSE 입력은 웹 경계에서 호환한다. 공급자/DB 원본 코드는 외곽 계층에서 매핑한다.
- Swagger 구현 정본은 /v3/api-docs, 구현 전 설계는 Feature별 YAML이다. F1 헥사고날/F2 MVC 양쪽의27개 계약은 전역 ContractOpenApiConfig가 집계하고 미구현 operation은 구현 정본에서 제외한다.
- `./gradlew test --tests '*HousingContractControllerTest' --tests '*Feature12ArchitectureTest'`로 F1 inward 경계, F2 직접 Service 호출, DTO 의미와 HTTP 계약을 검증한다. 실제 I/O는 별도 통합 테스트로 검증한다.
- auth/lease/refund의 Java·매퍼·테스트를 일괄 수정하지 않는다. 기존 모듈 간 포트 계약은 해당 소유자와 조율한다.
- PR29는 develop에 머지되었으며 후속 컨벤션 PR 브랜치는 refactor/be-feat12-conventions다. 사용자 검토 중인 파일은 U/M 상태를 유지하고 요청 없이 커밋·푸시하지 않는다. 다른 worktree의 이전 구조로 현재 변경을 덮어쓰지 않는다.

### 도메인 명명

- 패키지는 업무 대상과 책임이 드러나는 이름을 쓴다. 주거 지원은 housingsupport(HousingSupport)로 명명하고, support처럼 대상이 불분명한 범용 이름은 피한다.
- 기존 auth/lease/refund 및 외부 API 경로·필드명은 패키지 이름 정리만으로 변경하지 않는다.

### Java 줄바꿈과 가독성

- Feat1·2 Java 코드는 기본·연속 줄·중첩 인자 모두 단계당 4칸 들여쓴다. google-java-format AOSP의 8칸 continuation을 그대로 적용하지 않는다. `content = @Content(`, `examples = @ExampleObject(`처럼 명명 인자와 값을 같은 줄에 두고, 중첩 인자는 다음 줄에서 4칸 추가한다. 컨트롤러·DTO·포트·서비스·설정·테스트 모두 같은 기준을 적용한다.
- 생성자·메서드 본문을 선언과 한 줄에 압축하지 않는다. 짧은 대입문도 본문 안에서 줄바꿈한다. 문자열 값에 개행 문자를 삽입하는 것이 아니라 소스 코드 줄바꿈으로 정리한다.

- 람다 본문이 길거나 중첩될 때는 `.forEach(path -> {`처럼 호출과 매개변수를 같은 줄에 두고, 본문을 다음 줄로 내린다. 중간 결과를 지역 변수로 분리해 과도한 연속 들여쓰기를 피한다. 이 가독성 규칙은 자동 formatter 결과보다 우선한다.


### Java 클래스 구역 주석

- 구역 주석은 Spring 표준이 아닌 팀 가독성 규칙이며 일반 `//`를 사용한다. `/// Entry`처럼 모호한 표시는 쓰지 않는다.
- 짧고 구조가 명확한 클래스·단순 record·enum에는 구역 주석을 생략한다. 긴 클래스에서 여러 멤버를 묶어 탐색하는 데 도움이 될 때만 사용하며 빈 구역을 만들지 않는다.
- 의존성은 `// Dependencies`, 생성자는 `// Constructor`, Controller 요청 처리는 `// API endpoints`, Service 업무 메서드는 `// Business methods`, 설정은 `// Bean definitions`, 변환은 `// Mapping`, 검증은 `// Validation`, private 보조 메서드는 `// Private helpers`로 표시한다.
- 메서드마다 반복하지 않고 해당 멤버 묶음 앞에 한 번 둔다. 주석과 멤버 사이의 불필요한 빈 줄은 생략한다. 메서드 애너테이션·Javadoc 앞에 놓아 선언을 끊지 않는다.
- 계약·타입·공개 메서드 문서화는 `/** ... */` Javadoc, HTTP 명세는 Swagger를 유지한다. 구역 주석이 설명을 대체하지 않는다.
- IDE 접기가 실제 필요할 때만 `//region API endpoints` / `//endregion`을 선택적으로 사용한다. 전 클래스에 region을 강제하지 않는다.

```java
public class HousingSupportController {

    // Dependencies
    private final HousingSupportService service;

    // Constructor
    public HousingSupportController(HousingSupportService service) {
        this.service = service;
    }

    // API endpoints
    // 요청 처리 메서드들
}
```


### Java import 컨벤션

- 타입·애너테이션·생성자·클래스 리터럴은 명시적 import 후 짧은 이름으로 쓴다. 본문에 `java.util.Set`, `@com.fasterxml.jackson.annotation.JsonIgnore` 같은 전체 패키지명을 반복하지 않는다.
- wildcard import는 피하고 사용하지 않는 import는 제거한다. 기존 프로젝트의 import 그룹·정렬 규칙을 유지한다.
- 같은 단순 이름의 타입이 충돌할 때만 한쪽의 전체 이름을 허용한다. 예: Spring `RequestBody`와 Swagger `RequestBody`. 어설픈 치환으로 잘못된 애너테이션을 import하지 않는다.
- 문자열 속 패키지명, reflection/컴포넌트 스캔 대상, 문서 예시는 타입 참조가 아니므로 변경하지 않는다.
- import 정리 후 컴파일·관련 테스트로 타입 충돌과 누락을 확인한다. 이미 사용자가 정리한 코드는 보존한다.


### Java record 선언

- record는 필드가 적더라도 여는 괄호 다음 줄부터 컴포넌트를 한 줄에 하나씩 배치한다. 기본 들여쓰기는 4칸이며 마지막 필드 뒤에 닫는 괄호를 붙인다.
- 본문이 비어 있으면 마지막 필드 줄에서 `) {}`로 닫는다. 변환·검증 메서드가 있으면 기존 본문을 유지한다.
- 컴포넌트의 애너테이션·타입·순서·이름과 JSON 계약은 포맷 정리만으로 변경하지 않는다.

```java
public record Citation(
    Long resourceId,
    String sectionLabel,
    String excerpt,
    String sourceUrl) {}
```
