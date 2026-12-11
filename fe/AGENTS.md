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

## 4. 커밋/PR 시 주의

- `fe/` 범위 작업은 브랜치 접두사 `feature/fe-<기능명>` 또는 `fix/fe-<버그명>`처럼 **fe- 접두사로 be/fe 작업을 구분**하는 걸 권장합니다 (강제는 아님 — 루트 `AGENTS.md`의 네이밍 규칙이 우선).
- PR 전 `npm run lint`와 `npm run build`가 통과하는지 반드시 확인합니다.
- API 연동 변경(엔드포인트, 요청/응답 스키마)은 `be/` 쪽 변경과 같은 PR에 묶거나, PR 설명에 서로 링크를 남깁니다.
