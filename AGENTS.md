# AGENTS.md

청년 주거 안심 AI 비서 프로젝트의 모든 AI 어시스턴트(AGY, Claude, Codex, Gemini, Cline 등)와 개발자가 준수하는 공통 운영 규칙입니다.

---

## 1. 브랜치 전략: develop 중심 (간소화한 Git Flow)

작업 브랜치는 `develop`으로 모으고, 릴리스할 때만 `master`로 올립니다.

```text
[master]  ────────────────────────────────────────────────►  (릴리스만)
   ▲                                                           
   │ (릴리스 시 머지 + 태그)                                    
[develop] ────────────────────────────────────────────────►  (통합 브랜치)
   ▲
   └── [feature/*, fix/*, docs/*] ───(PR & Review)
```

### 브랜치 운영 규칙
- **통합 브랜치**: `develop`. 모든 작업 브랜치는 `develop`에서 만들고 `develop`으로 PR을 보냅니다. 항상 정상 빌드 및 테스트 통과 상태를 유지합니다.
- **릴리스 브랜치**: `master`. 릴리스할 때만 `develop`에서 올립니다. `release/*` 브랜치 운영은 필요해질 때 정해서 이 문서에 추가합니다.
- **작업 브랜치** (`develop`에서 분기):
  - `feature/<기능명>`: 새 기능 개발 (예: `feature/feat1-market-expense`)
  - `fix/<버그명>`: 버그 수정
  - `docs/<문서명>`: 기획/설계/API 문서 작업 (예: `docs/feat1-2-planning`)
- **머지(Merge) 정책**:
  - `develop`, `master` 브랜치로의 직접 푸시(Direct push)는 금지하며, 반드시 **Pull Request (PR)**를 통해 머지합니다.
  - PR 생성 시 변경 범위, 자체 검증 결과, 화면/기능 스크린샷 또는 테스트 증빙을 본문에 명시합니다.
  - CI 빌드/테스트가 설정되어 있는 경우 통과해야 머지할 수 있습니다.
  - 머지 완료 후 작업 브랜치는 삭제합니다.
- **릴리스 태그**: 의미 있는 릴리스 단위마다 `master` 브랜치에서 `v0.1.0`과 같은 Semantic Versioning 태그를 생성합니다.

---

## 2. 작업 추적 정책 (Work Tracking: Issue는 선택 사항)

> **핵심 원칙: 작업마다 기계적으로 Issue를 강제하지 않으며, 작업 완료 후 형식적인 사후 Issue 생성(뒤늦게 이슈 만들기)을 엄격히 지양합니다.**

- **Issue 생성은 선택 사항(Optional)**:
  - PR 하나에 변경 범위, 검증 내역, 완료 조건이 충분히 담길 수 있는 일상 작업은 **별도 Issue 생성 없이 바로 브랜치 생성 및 PR로 진행**합니다.
  - 이미 코드가 완성되었거나 PR을 올리는 시점에 맞춰 형식적으로 Issue를 뒤늦게 발행하지 않습니다.
- **Issue 생성을 권장하는 경우**:
  - 여러 PR에 걸쳐 진행되는 대규모 기능 개발(Epic 단위).
  - 설계 방향, 아키텍처 결정, 데이터 계약 등 팀원 간 사전 토론과 합의가 필요한 경우.
  - 지금 당장 해결하지 않고 추후 독립적으로 추적해야 하는 알려진 버그나 기술 부채.
- **PR 작성 시 연결**:
  - 관련된 Issue가 이미 존재하는 경우에만 PR 본문에 `Closes #번호` 또는 `Relates to #번호`로 연결합니다.
  - 없으면 이슈 번호 없이 PR 자체의 설명만 충실히 작성합니다.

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

- **Frontend**: React SPA
- **Backend**: Spring Boot 3.x, Java 21, MyBatis, MySQL 8.4
- **AI / RAG**: Python (FastAPI / vLLM / LangChain / Chroma or pgvector)
- **외부 API 연동 원칙**:
  - 공공데이터(실거래가, 건축HUB, 마이홈, 복지로, 법제처 등)는 런타임 실시간 호출을 최소화하고, 배치 및 캐싱, 사전 임베딩(Pre-indexing)을 우선 고려합니다.
  - 데이터의 출처와 Swagger 명세는 `docs/` 하위의 evidence 문서로 근거를 보존합니다.

---

## 5. 문서 및 설계 자산 구조 (`docs/`)

- 상세 설계, 결정 로그, API 카탈로그, ERD 근거는 `docs/` 내의 체계적인 디렉토리를 따릅니다. 이름·머리말·버전·근거 등급 규칙은 `docs/CONVENTIONS.md`가 기준입니다.
  - `docs/feat1-market-expense/`: Feature 1 (실거래가 비교, 건물정보, 월 지출 계산)
  - `docs/feat2-housing-support/`: Feature 2 (주거지원 정책 매칭, 복지로/마이홈 연동)
  - `docs/feat1-feat2-integration/`: 통합 데이터 계약, 핸드오프, 리포트
- 도구 폴더(`_` 시작)는 문서가 아니라 문서를 만드는 도구입니다.
  - `docs/_templates/`: 문서 템플릿 (결정 로그, API 시트, 화면 정의서, 스키마, PRD 등)
  - `docs/_skills/`: 문서 스킬 (`docs-organizer`, `feature-api-discovery`, `feature-docs-a-to-z`)
  - `docs/_scripts/`: `view.sh`(포털 열기), `build_index.py`(포털 목록 생성), `a-to-z.sh`(새 기능 문서화 시작)
  - `docs/resources/`: 문서 포털(`index.html`), md 뷰어(`viewer.html`), 목록(`manifest.json`, 자동 생성)
- 문서 뷰어 실행: 루트에서 `./docs/_scripts/view.sh` 실행 시 로컬 포털 제공. 설계 리포트와 기능별 문서를 웹 화면으로 볼 수 있습니다.
- 새 기능 문서화: `./docs/_scripts/a-to-z.sh feat3-<slug> "설명"` 또는 `feature-docs-a-to-z` 스킬. 질문(grill-me)부터 PRD, HTML 리포트까지 같은 형식으로 만듭니다.
- 문서를 추가·이름 변경한 뒤에는 `python3 docs/_skills/docs-organizer/scripts/check_docs.py docs`로 점검하고(오류 0), `python3 docs/_scripts/build_index.py`로 포털 목록을 갱신해 함께 커밋합니다.
- 사실·가정·제안을 구분하고, 서비스키와 개인정보는 문서·커밋에 남기지 않습니다.
