> **프로젝트 종료 안내: 아래 내용들은 읽지 않는다.**

# AGENTS.md

청년 주거 안심 AI 비서 프로젝트의 모든 AI 어시스턴트(AGY, Claude, Codex, Gemini, Cline 등)와 개발자가 준수하는 공통 운영 규칙입니다.

> **AI 컨벤션 스킬 (공통)**: `.claude/skills/git-workflow-and-versioning`(출처: [addyosmani/agent-skills](https://github.com/addyosmani/agent-skills), MIT)이 커밋 분리·메시지 작성·충돌 해결·체인지로그 작성 시 참고 대상입니다. 단, **브랜치 전략·PR 정책은 아래 1~2장이 항상 우선**이며, 이 스킬은 그와 충돌하지 않는 "어떻게"에 해당하는 부분만 보조로 씁니다. **Claude Code는 이 디렉터리를 자동으로 인식·적용하지만, Codex·AGY·Gemini·Cline 등은 자동 로딩을 지원하지 않으므로 git 작업 전에 `.claude/skills/git-workflow-and-versioning/SKILL.md`를 직접 읽고 따라야 합니다.** 자세한 내용은 `.claude/skills/THIRD_PARTY_NOTICE.md` 참고. fe/be 전용 스킬과 그 적용 방식은 각각 `fe/AGENTS.md`, `be/AGENTS.md`에 정리되어 있습니다.

---

## 1. 브랜치 전략: develop 중심 (간소화한 Git Flow)

작업 브랜치는 `develop`으로 모으고, 릴리스할 때만 `master`로 올립니다.

```text
[master]  ────────────────────────────────────────────────►  (릴리스만)
   ▲                                                           
   │ (릴리스 시 머지 + 태그)                                    
[develop] ────────────────────────────────────────────────►  (통합 브랜치)
   ▲
   └── [feature/*, fix/*, hotfix/*, docs/*] ───(PR & Review)
```

### 브랜치 및 커밋 네이밍 규칙
*혼선을 방지하기 위해 브랜치 접두사는 줄임말(`feat/`) 대신 **풀네임(`feature/`)**으로 통일합니다.*

- **통합 브랜치**: `develop`. 모든 일상 작업 브랜치는 `develop`에서 분기하고 `develop`으로 PR을 보냅니다.
- **릴리스 브랜치**: `master`. 릴리스 시에만 `develop`에서 머지하며, `v0.1.0` 형식의 시맨틱 버전 태그를 발행합니다.
- **작업 브랜치 접두사 (`develop`에서 분기)**:
  - `feature/<기능명>`: 새 기능 개발 (예: `feature/feat1-market-expense`) — *`feat/` 금지, `feature/` 사용*
  - `fix/<버그명>`: 일반 버그 수정 (예: `fix/kakao-address-null`)
  - `hotfix/<이슈명>`: 통합 브랜치 장애 또는 릴리스 긴급 패치 (예: `hotfix/calc-overflow`)
  - `docs/<문서명>`: 기획/설계/API 문서 및 가이드 작업 (예: `docs/domains/housing/features/feat1-feat2-integration`)
  - `refactor/<리팩토링명>`: 기능 변경 없는 코드/구조 개선 (예: `refactor/redis-caching`)
- **fe/be 범위 표시 (필수)**: 작업이 `fe/` 또는 `be/` 한쪽에만 영향을 주면, 위 접두사 뒤에 `fe-`/`be-`를 붙입니다. 두 명이 fe/be를 나눠서 작업하는 구조이므로, PR 목록만 보고도 담당 범위를 바로 알 수 있게 하는 게 더 안전합니다.
  - `feature/fe-<기능명>` (예: `feature/fe-market-expense-ui`), `feature/be-<기능명>` (예: `feature/be-market-expense-api`)
  - `fix/fe-<버그명>`, `fix/be-<버그명>`
  - 두 쪽 모두 바뀌는 작업(계약 변경 등)은 접두사 없이 `feature/<기능명>`으로 두고 PR 설명에 fe/be 변경을 모두 적습니다.
- **커밋 메시지 규칙 (Conventional Commits)**:
  - `feat:`, `fix:`, `docs:`, `style:`, `refactor:`, `test:`, `chore:` 접두사를 사용하며 한글로 명확히 작성합니다.

---

## 2. 작업 추적 및 PR 작성 정책 (Work Tracking & PR Template)

> **핵심 원칙: 작업마다 기계적으로 Issue 생성을 강제하지 않으며(선택 사항), PR 생성 시에는 반드시 공식 템플릿에 따라 구현 내역과 검증 결과를 구체적으로 정리합니다.**

### Issue 생성은 선택 사항 (Optional)
- **단일 PR 완결 작업**: PR 하나에 변경 범위, 검증 내역, 완료 조건이 충분히 담길 수 있는 일상 작업은 **별도 Issue 생성 없이 바로 브랜치 생성 및 PR로 직행**합니다.
- **사후 이슈 생성 금지**: 이미 코드가 완성되었거나 PR을 올리는 시점에 형식에 맞추려고 뒤늦게 이슈를 발행하지 않습니다.
- **이슈 생성을 권장하는 경우**:
  - 여러 PR에 걸쳐 진행되는 대규모 기능 개발(Epic 단위).
  - 설계 방향, 아키텍처 결정, 데이터 계약 등 팀원 간 사전 토론과 합의가 필요한 경우.
  - 추후 독립적으로 추적해야 하는 알려진 버그나 기술 부채.

### 공식 PR 및 이슈 템플릿 준수 의무화
프로젝트 루트의 공식 템플릿을 준수합니다:
- **저장소**: https://github.com/ssafy-final-project-younghousing/final_project — GitHub를 사용합니다.
- **PR 템플릿**: `.github/pull_request_template.md`
- **Issue 템플릿**: `.github/ISSUE_TEMPLATE/`
- **범위 라벨**: GitHub PR에 변경 범위에 맞는 `fe`, `be` 라벨을 사용합니다.

### AI 어시스턴트 필수 행동 지침 (PR 올리기 전/요청 시)
개발자가 **"PR 올려줘"**, **"PR 생성해줘"**라고 요청하거나 PR을 발행할 때, 에이전트는 다음 절차를 반드시 수행해야 합니다:
1. **사전 검증 확인**:
   - 문서 작업인 경우: 활성 Markdown·HTML 링크와 변경 파일을 수동 점검.
   - 코드 작업인 경우: 로컬 빌드 및 단위 테스트 정상 통과 여부 확인.
2. **구체적인 구현 내역 정리 (공식 템플릿 준수)**:
   - PR 본문을 단순 한 줄로 때우지 않고, **공식 PR 템플릿 양식에 맞춰 이번 작업에서 구현한 기능, 변경된 API/DB/UI, 검증 증빙, 관련 문서 링크를 빠짐없이 꼼꼼히 정리**하여 제공합니다.
3. **머지(Merge) 정책**:
   - `develop`, `master` 브랜치로의 직접 푸시는 금지하며 반드시 PR을 통해 머지합니다.
   - 머지 시에는 히스토리가 보존되도록 **`--no-ff` (No Fast-Forward)** 머지 전략을 사용합니다.
   - 머지 완료 후 작업 브랜치는 삭제합니다.

---

## 3. 로컬 캡처 및 기록 관리 (Local Capture Rules)

작업 도중 발생하는 즉석 아이디어나 세션 컨텍스트는 외부 Issue 대신 아래 마크다운 파일에 즉시 기록합니다. 로컬 전용 파일은 `.gitignore`에 등록되어 있어 커밋되지 않으며, 각자의 작업 폴더에서만 관리합니다.

| 파일 | 역할 | 저장소 | 라이프사이클 및 수명주기 |
|---|---|---|---|
| `handoff.md` | 현재 세션 인수인계 메모 | 로컬 전용 (gitignore) | **닫힌 수명주기**: 진행 중인 작업, 다음 액션, 열린 리스크를 기록. PR 완료 또는 머지 시 해당 블록을 즉시 삭제하여 stale 상태 방지. |
| `improvements.md` | 미분류 아이디어 Inbox | 로컬 전용 (gitignore) | 작업 중 떠오른 아이디어나 개선점을 가볍게 수집. 필요 시 추후 선별(Triage)하여 반영. |
| `project-roadmap.md` | 마일스톤 및 비전 | 로컬 전용 (gitignore) | 프로젝트의 거시적 목표와 진행 단계만 관리하며 세부 TODO를 누적하지 않음. |
| `changelog.md` | 사람용 변경 요약 | **커밋 대상** | 사용자/개발자가 읽을 수 있는 의미 있는 변경 내역을 **역연대순(최신 날짜가 맨 위)**으로 누적 기록. |

> 팀이 함께 봐야 하는 합의 사항(예: Feature 3·4 데이터 계약)은 위 로컬 파일이 아니라 `docs/`의 문서로 남깁니다.

---

## 4. 기술 스택 및 모듈 경계

- **Frontend**: Vue 3 SPA (Vite, JavaScript, Pinia, Vue Router) — `fe/`
- **Backend**: Spring Boot 4.2, Java 21, MyBatis, MySQL 8.4 — `be/`
- **AI / RAG**: Feature 1 주거비 설명·Feature 2 정책 Q&A는 GMS Responses를 서버에서 호출하고 계산/원문 근거를 주입합니다. Feature 4도 공통 GMS Responses 클라이언트를 사용하며 기존 원문 검색·인용 검증은 유지합니다. 별도 Python AI 서비스는 두지 않습니다. (`docs/` 설계 문서 일부에 남아 있는 Python FastAPI 전제는 정리 예정)
- **외부 API 연동 원칙**:
  - 공공데이터(실거래가, 건축HUB, 마이홈, 복지로, 법제처 등)는 런타임 실시간 호출을 최소화하고, 배치 및 캐싱, 사전 임베딩(Pre-indexing)을 우선 고려합니다.
  - 데이터의 출처와 Swagger 명세는 `docs/` 하위의 evidence 문서로 근거를 보존합니다.
- **fe/be 전용 규칙**: `fe/` 안에서 작업할 때는 [`fe/AGENTS.md`](fe/AGENTS.md)가, `be/` 안에서 작업할 때는 [`be/AGENTS.md`](be/AGENTS.md)가 이 문서와 함께 적용됩니다 (하네스가 작업 디렉터리에 따라 자동으로 같이 읽음). 두 파일 모두 이 문서의 브랜치 전략·PR 정책을 덮어쓰지 않고, 스택·디렉터리 구조 등 하위 전용 사항만 추가합니다.

---

## 5. 문서 및 설계 자산 구조 (`docs/`)

- 상세 설계, 결정 로그, API 카탈로그, ERD 근거는 `docs/` 내의 체계적인 디렉토리를 따릅니다. 이름·머리말·버전·근거 등급 규칙은 `docs/CONVENTIONS.md`가 기준입니다.
  - `docs/domains/housing/features/feat1-market-expense/`: Feature 1 (실거래가 비교, 월 지출 계산)
  - `docs/domains/housing/features/feat2-housing-housingsupport/`: Feature 2 (주거지원 정책 매칭, 복지로 연동)
  - `docs/domains/housing/features/feat1-feat2-integration/`: Feature 1·2 최종 통합 PRD, 화면·워크플로우·ERD
  - `docs/domains/housing/features/feat3-lease-schedule/`: Feature 3 (실제 계약 등록, 계약 이력, 입주 체크, 만료 알림)
  - `docs/domains/housing/features/feat4-deposit-refund-ai/`: Feature 4 (보증금 반환 기록, 법령·판례 RAG AI 상담)
  - `docs/domains/housing/features/feat3-feat4-integration/`: Feature 3·4 공통 규칙(경로·키·멱등·단위·소유권), 화면 지도, 10테이블 관계, MVP 전체 시나리오. 개발자 B 원본 자료는 `evidence/raw/`에 보관
  - `docs/_legacy/`: 기존 v0.1/v0.2 조사·ADR·리포트 원본 보관소 (활성 문서 아님)
- 현재 문서 생성 도구 폴더(`docs/_scripts`, `docs/_skills`)는 제거되었으며, 완성된 문서와 HTML 결과물만 보관합니다.
  - `docs/_templates/`: 문서 템플릿 (결정 로그, API 시트, 화면 정의서, 스키마, PRD 등)
  - `docs/resources/`: 기존 문서 포털·뷰어 결과물
- 통합 PRD HTML은 `docs/청년주거안심AI비서PRD.html`을 브라우저에서 직접 엽니다.
- 사실·가정·제안을 구분하고, 서비스키와 개인정보는 문서·커밋에 남기지 않습니다.

## 6. GitHub 작업 계획 · 2026-12-22 완료 목표

- 저장소는 `ssafy-final-project-younghousing/final_project`이며 이슈·마일스톤·PR을 GitHub에서 관리합니다.
- 구현 순서는 **화면·API 계약 확정 → FE 공통 디자인 시스템/API 클라이언트 → Feature별 FE·BE 구현 → 통합 검증 → 배포·시연**입니다. API 계약에는 입력·응답·단위·오류·권한·멱등·페이지네이션·출처와 화면 상태를 포함합니다.
- Feature별 `api-contract` 이슈가 선행 작업입니다. 디자인으로 발견한 추가 API는 먼저 문서와 OpenAPI에 반영하고 검토한 뒤 구현합니다. 시연값·Figma 연결을 실제 API 검증으로 간주하지 않습니다.
- 마일스톤은 `M0` 기반, `F1`~`F4` 기능, `M5` 통합 완료로 구성합니다. 계약은 12/16, 공통 기반은 12/17, 기능 구현은 12/19, 통합 검증은 12/21, 배포·시연은 **12/22(KST)**까지를 목표로 합니다.
- 이슈에 `fe`/`be`, `feat1`~`feat4`, `api-contract`/`design-system`/`integration`/`verification`, `priority:P0` 또는 `priority:P1`을 범위에 맞게 붙입니다. 선행 이슈 번호와 완료 조건을 본문에 기록합니다. 이미 구현된 인증·계약·반환 API는 대조·보완·회귀 검증하며 새 구현으로 중복 추적하지 않습니다.
- 작업 시작 전 기존 이슈·PR·최신 develop을 확인합니다. 작업 브랜치는 develop에서 분기하고 PR base도 develop입니다. PR에 관련 이슈 번호, API·UI 변경, 검증 증빙과 남은 항목을 기록합니다.
- **이슈 종료는 develop 머지와 수용 조건 확인 이후**입니다. 현재 GitHub 기본 브랜치는 master이므로 develop 대상 PR의 `Closes #번호`만으로 자동 종료된다고 가정하지 않습니다. 머지 후 실제 변경과 검증 결과를 확인하고 해당 이슈를 명시적으로 닫습니다. 부분 완료는 체크리스트만 갱신하며 상위 이슈를 닫지 않습니다.
- 기존 구현이 이미 완료된 작업은 사후 이슈를 만들지 않습니다. 기존에 열린 관련 이슈가 있다면 머지 PR과 검증 증빙을 대조한 뒤 종료합니다. 대화형 상담·정확한 지도 좌표/POI 등 기존 명세 밖의 기능은 API 가능 범위를 확정하고 일정에 맞춰 필수/확장 범위를 결정합니다.

## 7. Feature별 코드 경계

Feature 1은 `com.youthhousing.housing`의 헥사고날(Ports & Adapters), Feature 2는 `com.youthhousing.housingsupport`의 MVC/계층형 구조를 따른다. `auth`, `lease`, `refund`는 기존 코드와 구조를 유지한다. F1 core의 순수 의존 방향과 F2 Controller→Service 규칙을 혼용하지 않는다. 업무 값은 각 도메인이 소유하며, 필드 모양이 같다는 이유로 common에 공통화하거나 서로의 내부 DTO/adapter에 의존하지 않는다. 자세한 규칙은 [be/AGENTS.md](be/AGENTS.md)의 6장이 기준이다. 검토용 미구현503 상태를 실제 기능 완료로 표현하지 않으며 사용자 요청 없이 커밋·푸시하지 않는다.
