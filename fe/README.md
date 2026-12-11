# fe — 프런트엔드

청년 주거 안심 AI 비서의 프런트엔드. Vue 3 + Vite 기반 SPA.

## 프로젝트 스펙

| 항목 | 선택 |
|---|---|
| 프레임워크 | Vue 3 (Composition API) |
| 언어 | JavaScript (TypeScript 아님) |
| 빌드 도구 | Vite |
| 라우팅 | Vue Router |
| 상태 관리 | Pinia |
| 린트/포맷 | ESLint + oxlint / Prettier |

## 주요 기능 (Feature 1~4 화면)

1. **관심 주택 등록과 AI 주거비 분석 (Feature 1)**: 실거래가 비교, 건축물 용도 확인, 월 지출 계산 및 AI 분석
2. **내 조건에 맞는 주거 지원 찾기 (Feature 2)**: 복지로·마이홈 공공 정책 조건 매칭 및 신청 가이드
3. **실제 계약 등록과 일정 관리 (Feature 3)**: 계약 전환, 갱신 이력, 입주 체크리스트 및 만료 알림
4. **보증금 반환 관리와 AI 법률 상담 (Feature 4)**: 미반환 잔액 계산, 주택임대차보호법·판례 기반 법률 RAG 상담

각 기능의 화면 정의서·워크플로우는 `docs/domains/housing/features/`를 참고합니다.

## 로컬 개발

```bash
cd fe
npm install
npm run dev       # http://localhost:5173
```

API 서버(`be/`)는 기본적으로 `http://localhost:8080`에서 뜹니다. `be/README.md`를 참고해 먼저 띄워둡니다.

## 빌드/린트

```bash
npm run build     # dist/ 산출
npm run lint       # oxlint + eslint --fix
npm run format     # prettier
```

## 작업 규칙

fe 전용 작업 규칙은 [`AGENTS.md`](./AGENTS.md)를 참고합니다. 전역 규칙(브랜치 전략, PR 템플릿 등)은 [루트 AGENTS.md](../AGENTS.md)가 기준입니다.
