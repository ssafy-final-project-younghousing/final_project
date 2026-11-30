# changelog.md

사람이 읽을 수 있는 프로젝트의 의미 있는 변경 기록입니다.
항상 **최신 날짜 항목이 맨 위(역연대순)**에 오도록 작성합니다.

## 2026-11-30

- **프로젝트 운영 하네스 및 브랜치/PR 정책 수립**
  - `AGENTS.md`에 develop 중심 Git Flow 전략, `feature/` 접두사 통일, Issue 선택적 생성 원칙 수립.
  - 공식 PR/MR 템플릿(`.gitlab/merge_request_templates/`, `.github/pull_request_template.md`) 및 이슈 템플릿(`.gitlab/issue_templates/`, `.github/ISSUE_TEMPLATE/`) 추가.
  - PR 생성 시 공식 템플릿을 준수하여 구체적 구현 내역과 검증 결과를 정리하도록 AI 및 개발자 지침 명시.
  - 다중 에이전트 엔트리 파일(`CODEX.md`, `CLAUDE.md`, `GEMINI.md`, `CLINE.md`) 추가.
  - 세션·아이디어 관리용 로컬 파일(`handoff.md`, `improvements.md`, `project-roadmap.md`)은 `.gitignore`로 제외.
- **Feature 1·2 설계와 API 근거 문서 정리** (`docs/`)
  - **Feature별 버전 명시 PRD v0.1 작성 (`YYYY-MM-DD_vX.Y_prd.md`)**:
    - [Feature 1 PRD](docs/feat1-market-expense/2026-11-30_v0.1_prd.md): 관심 주택 등록, 실거래가 백분위 비교, 건축물대장 매칭, 월 지출 계산 및 AI 해설.
    - [Feature 2 PRD](docs/feat2-housing-support/2026-11-30_v0.1_prd.md): 점진적 프로필 입력, 복지로/마이홈 정책 수집, 3단계 조건 매칭, Outbox/RAG 색인 게이트.
    - 기획 변경 및 마이그레이션 이력 추적을 위해 기능 루트에 날짜와 버전을 명시하는 규칙으로 통일하고, `CONVENTIONS.md` 및 `feature-docs-a-to-z` 스킬과 포털 인덱서(`build_index.py`)에 반영.
  - 국토교통부 실거래가, 건축물대장, 복지로, 마이홈 등 공공 API 명세를 확인하고 근거를 보관.
  - 데이터 필요 목록(55개 항목), 스키마 근거 대조표, 추적표, 결정 로그, ADR 0001~0004 작성.
  - Feature 3·4 연계용 데이터 계약 제안서(`handoff-to-feat3-4`) 작성.
  - 설계 리포트(HTML) 작성.
- **문서 도구 추가**
  - 문서 스킬 3종: `docs-organizer`, `feature-api-discovery`, `feature-docs-a-to-z`와 PRD 템플릿.
  - 문서 포털(`docs/resources/index.html`)과 md 뷰어(`viewer.html`), 목록 생성(`build_index.py`), 실행 스크립트(`view.sh`, `a-to-z.sh`).
- **CI/CD 파이프라인 비활성화**: SSAFY GitLab 러너(Runner) 미지원으로 인한 팬딩 방지를 위해 `.gitlab-ci.yml` 제거. 로컬 뷰어(`view.sh`) 전용으로 운용.
