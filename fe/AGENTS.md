# fe/AGENTS.md

`fe/` 디렉터리 안에서 작업할 때 적용되는 규칙입니다. 브랜치 전략, 커밋 규칙, PR 템플릿 등 전역 규칙은 루트 [`AGENTS.md`](../AGENTS.md)를 그대로 따릅니다. 여기서는 프런트엔드 전용 스택·컨벤션만 다룹니다.

---

## 1. 스택

- **프레임워크**: Vue 3 (Composition API), JavaScript (TypeScript 아님)
- **빌드 도구**: Vite
- **라우팅**: Vue Router
- **상태 관리**: Pinia
- **린트/포맷**: ESLint(+ oxlint) + Prettier

## 2. 디렉터리 구조

```
fe/
├── src/
│   ├── assets/       # 정적 리소스 (CSS, 이미지)
│   ├── components/    # 재사용 컴포넌트
│   ├── views/         # 라우트 단위 페이지
│   ├── router/         # Vue Router 설정
│   ├── stores/         # Pinia 스토어
│   ├── App.vue
│   └── main.js
├── public/
├── vite.config.js
└── eslint.config.js
```

## 3. 로컬 개발

```bash
cd fe
npm install
npm run dev       # 로컬 개발 서버 (핫리로드)
npm run lint      # oxlint + eslint --fix
npm run format    # prettier
npm run build     # 타입 체크 없이 vite build (JS 프로젝트)
```

be API는 기본적으로 `http://localhost:8080`에서 뜹니다 (`be/README.md` 참고). 로컬 개발 시 `be`를 먼저 띄워두고 `fe`에서 호출하는 구조입니다.

## 4. AI 컨벤션 스킬

`fe/.claude/skills/`에 Vue/프런트엔드 전용 스킬이 들어 있습니다.

| 스킬 | 용도 | 출처 |
|---|---|---|
| `vue-patterns` | Composition API, Pinia, Vue Router 패턴 | ECC |
| `vite-patterns` | Vite 설정 관례 | ECC |
| `frontend-patterns` | 프런트엔드 아키텍처 일반 | ECC |
| `frontend-a11y` | 접근성(a11y) 체크리스트 | ECC |
| `frontend-design-direction` | 디자인 방향성 가이드 | ECC |
| `frontend-ui-engineering` | 프로덕션 품질 UI/접근성/반응형 구현 | [addyosmani/agent-skills](https://github.com/addyosmani/agent-skills) |

출처/라이선스는 `fe/.claude/skills/THIRD_PARTY_NOTICE.md`를 참고합니다 (둘 다 MIT).

**모든 AI 어시스턴트 공통 지침**: Claude Code는 `.claude/skills/` 디렉터리를 작업 위치에 따라 자동으로 인식·적용합니다. **Codex, AGY, Gemini, Cline 등 `.claude/skills/` 자동 로딩을 지원하지 않는 에이전트는, `fe/` 안에서 UI/컴포넌트/상태관리/접근성 관련 작업을 시작하기 전에 위 표에 해당하는 `fe/.claude/skills/<스킬명>/SKILL.md`를 직접 읽고 그 지침을 따라야 합니다.** 즉 "자동 적용"은 Claude Code 한정이고, 다른 에이전트는 이 AGENTS.md를 읽는 시점에 수동으로 해당 스킬 파일을 열어 참고하는 것으로 동일한 효과를 냅니다.

## 5. 커밋/PR 시 주의

- `fe/` 범위 작업은 `feature/fe-<기능명>` / `fix/fe-<버그명>` 네이밍이 **필수**입니다 (루트 `AGENTS.md` 1장 참고).
- PR 전 `npm run lint`와 `npm run build`가 통과하는지 반드시 확인합니다.
- API 연동 변경(엔드포인트, 요청/응답 스키마)은 `be/` 쪽 변경과 같은 PR에 묶거나, PR 설명에 서로 링크를 남깁니다.


## 6. 브라우저 개발자 목 모드

Vite 개발 서버에서 로그인 화면 또는 상단 DEV 메뉴의 **개발자 모드로 시작**을 누르면 가상 로그인·집 카드 1개·계약 1개·입주 체크·반환 기록·샘플 상담 결과가 준비됩니다. 백엔드·MySQL·카카오 키·AI 서버 없이 Feat3·4 웹/모바일 화면을 개발할 수 있습니다.

- 데이터는 브라우저 localStorage에 유지하며 수정·갱신·반환금·상담 질문과 목 대화를 확인합니다. 상단 **목 데이터 초기화**로 복구합니다.
- 목 모드의 API 요청은 `src/dev/mockApi.js`에서 처리합니다. 지원하지 않는 요청도 실제 서버로 전달하지 않습니다. 실제 AI/법률 분석 완료로 표시하지 않습니다.
- 프로덕션 빌드에는 목 API·fixture·개발 메뉴를 포함하지 않습니다. `import.meta.env.DEV` 분기를 유지하고 배포 번들 제외 검사를 수행합니다.
- 기존 로컬 `.env.local`에 `VITE_DEV_USER_ID=1`이 있으면 개발 목 모드로 자동 시작합니다. 동료는 해당 환경변수 없이 버튼으로 시작할 수 있습니다.
- **실제 API로 전환**을 누르면 자동 목 로그인을 끄고 VITE_DEV_USER_ID가 설정되면 local 프로필의 활성 계정을 조회합니다. 미설정 시 로그인 화면으로 이동합니다. VITE_LOCAL_API=true는 기존 모드 선택이 없는 경우 실제 API로 시작합니다. 목 로그아웃은 서버 세션을 호출하지 않으며 새로고침해도 로그아웃 상태를 유지합니다.
- 실제 API 모드와 목 모드의 결과를 구분합니다. 목 테스트는 서버 계약·OAuth·AI 실호출 검증을 대신하지 않습니다.

기존 `be/scripts/local-development-user.sql`, `fe/scripts/seed-local-contracts.mjs`는 실제 로컬 API 검증용 별도 도구이며 목 개발 화면을 시작하는 데 필요하지 않습니다. 회귀 검증은 `npm run test`, `npm run lint`, `npm run build`입니다.
