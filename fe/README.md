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
npm run dev       # http://localhost:3000 (포트가 사용 중이면 3001~3007까지 자동 증가)
```

기본 개발 서버는 Render API를 사용합니다. 저장·삭제는 실제 배포 DB에 반영됩니다. 로컬 백엔드 테스트에만 `VITE_API_TARGET=http://localhost:8080 npm run dev`를 사용하세요.

### API 호출

프런트엔드는 상대경로 `/api/...`를 사용합니다. Vite 개발 프록시와 Vercel 모두 기본적으로 Render에 연결됩니다.

개발자별로 포트가 3000~3007 범위에서 달라질 수 있는데, be 쪽 CORS 설정(`be/src/main/java/com/youthhousing/config/WebConfig.java`)이 이 범위를 패턴으로 허용해두었으니 직접 브라우저에서 접속해 테스트할 때도 이 범위 안의 포트만 쓰면 됩니다.

## 빌드/린트

```bash
npm run build     # dist/ 산출
npm run lint       # oxlint + eslint --fix
npm run format     # prettier
```

## 작업 규칙

fe 전용 작업 규칙은 [`AGENTS.md`](./AGENTS.md)를 참고합니다. 전역 규칙(브랜치 전략, PR 템플릿 등)은 [루트 AGENTS.md](../AGENTS.md)가 기준입니다.

### 로컬 발표와 API 연결

[지도 최적화 발표 모드](http://localhost:3000/homes/new?debugMap=1) · 개발 서버에서 **구역 나누기**를 켜고 지도를 옆으로 이동합니다. 파란색은 브라우저 캐시에서 재사용한 구역, 주황색은 이번에 서버에 요청한 구역입니다. 단지까지 확대하면 구역 표시는 사라집니다. 일반 지도에서는 경계 없이 같은 집계 결과를 표시합니다.

[3분용 발표자료 열기](http://localhost:3000/presentation.html) · Vite 개발 서버에서만 사용할 수 있습니다. 시연 중 저장과 삭제는 서버에 반영됩니다.

카카오 로그인은 GET `/api/auth/kakao/start?state={UUID}`로 시작합니다. 서버는 302로 카카오 인가 URL을 반환하고 등록된 첫 번째 콜백 URI로 코드를 교환합니다. 로컬에서는 카카오 콘솔과 서버의 KAKAO_ALLOWED_REDIRECT_URIS 첫 항목에 `http://localhost:3000/api/auth/kakao/callback`을 동일하게 등록합니다.

GET `/api/places/nearby`의 trades는 같은 법정동·지번·주택 유형의 당월 신고 거래 중 계약 형태와 전용면적별 최신 거래를 제공합니다. 거래가 없으면 빈 배열, 자료 조회 실패 시 null입니다.

### Render 연결 시 카카오 로그인
개발 서버는 `http://localhost:3000`에서 실행합니다. `fe/.env.local`의 `VITE_KAKAO_REST_API_KEY`에 앱의 REST API 키를 설정하세요. 클라이언트 시크릿은 Render에서만 관리합니다.

Render v0.1.2에는 로그인 시작 경로가 없어 개발 중에는 Vite가 카카오로 이동하고 콜백의 state를 확인합니다. Render의 POST /api/auth/kakao/login이 코드 교환과 세션 발급을 수행합니다. 카카오와 Render 양쪽에 `http://localhost:3000/api/auth/kakao/callback` 등록이 필요하며 운영 Vercel 주소를 허용 목록 첫 항목으로 유지합니다.
