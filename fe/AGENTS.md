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

- `fe/` 범위 작업은 브랜치 접두사 `feature/fe-<기능명>` 또는 `fix/fe-<버그명>`처럼 **fe- 접두사로 be/fe 작업을 구분**하는 걸 권장합니다 (강제는 아님 — 루트 `AGENTS.md`의 네이밍 규칙이 우선).
- PR 전 `npm run lint`와 `npm run build`가 통과하는지 반드시 확인합니다.
- API 연동 변경(엔드포인트, 요청/응답 스키마)은 `be/` 쪽 변경과 같은 PR에 묶거나, PR 설명에 서로 링크를 남깁니다.
