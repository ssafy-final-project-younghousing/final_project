# changelog.md

사람이 읽을 수 있는 프로젝트의 의미 있는 변경 기록입니다.
항상 **최신 날짜 항목이 맨 위(역연대순)**에 오도록 작성합니다.

## 2026-11-30

- **프로젝트 운영 하네스 및 GitHub Flow 정책 수립**
  - `AGENTS.md`로 GitHub Flow(`master` 중심 브랜치 전략)와 Issue 선택적 생성 원칙 수립.
  - 다중 에이전트 엔트리 파일(`CODEX.md`, `CLAUDE.md`, `GEMINI.md`, `CLINE.md`) 추가.
  - 세션·아이디어 관리용 로컬 파일(`handoff.md`, `improvements.md`, `project-roadmap.md`)은 `.gitignore`로 제외.
- **Feature 1·2 설계와 API 근거 문서 정리** (`docs/`)
  - 국토교통부 실거래가, 건축물대장, 복지로, 마이홈 등 공공 API 명세를 확인하고 근거를 보관.
  - 데이터 필요 목록(55개 항목), 스키마 근거 대조표, 추적표, 결정 로그, ADR 0001~0004 작성.
  - Feature 3·4 연계용 데이터 계약 제안서(`handoff-to-feat3-4`) 작성.
  - 설계 리포트(HTML) 작성.
- **문서 도구 추가**
  - 문서 스킬 3종: `docs-organizer`, `feature-api-discovery`, `feature-docs-a-to-z`와 PRD 템플릿.
  - 문서 포털(`docs/resources/index.html`)과 md 뷰어(`viewer.html`), 목록 생성(`build_index.py`), 실행 스크립트(`view.sh`, `a-to-z.sh`).
