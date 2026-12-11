# be/AGENTS.md

`be/` 디렉터리 안에서 작업할 때 적용되는 규칙입니다. 브랜치 전략, 커밋 규칙, PR 템플릿 등 전역 규칙은 루트 [`AGENTS.md`](../AGENTS.md)를 그대로 따릅니다. 여기서는 백엔드 전용 스택·컨벤션만 다룹니다.

---

## 1. 스택

- **언어/빌드**: Java 21, Gradle(Groovy)
- **프레임워크**: Spring Boot 4.2.0
- **영속성**: MyBatis 4.1.0 (Spring Data JPA 사용 안 함), MySQL 8.4
- **마이그레이션**: Flyway (`src/main/resources/db/migration/V{n}__*.sql`)
- **AI**: Spring AI (Ollama) — Feature 4 보증금 반환 법률 상담용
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

## 4. 커밋/PR 시 주의

- `be/` 범위 작업은 브랜치 접두사 `feature/be-<기능명>` 또는 `fix/be-<버그명>`처럼 **be- 접두사로 fe/be 작업을 구분**하는 걸 권장합니다 (강제는 아님 — 루트 `AGENTS.md`의 네이밍 규칙이 우선).
- PR 전 `./gradlew compileJava`/`test`가 통과하는지 반드시 확인합니다. Docker가 없는 환경이면 최소 `compileJava`/`compileTestJava`라도 확인합니다.
- DDL 변경은 기존 Flyway 버전 파일을 수정하지 않고 **새 버전 파일을 추가**합니다 (이미 적용된 마이그레이션은 불변).
- ERD/DB 설계 근거는 `docs/domains/housing/features/feat1-feat2-integration/contracts/`, `docs/domains/housing/features/feat3-feat4-integration/`를 참고합니다.
