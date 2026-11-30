# docs

청년 주거 안심 AI 비서 프로젝트 문서. 현재는 Feature 1·2 담당 범위만 정리돼 있습니다. 문서 규칙은 [CONVENTIONS.md](CONVENTIONS.md).

## 화면으로 보기 (Feature 1·2 설계 리포트)

설계 리포트는 HTML 한 장입니다. **▶ [설계 리포트 열기](feat1-feat2-integration/reports/2026-11-30_v0.1_feat1-2-design/index.html)**

Git 웹 화면(GitLab·GitHub)에서는 HTML 파일이 소스 코드로 보이고 실행되지 않습니다. 아래 중 하나로 여세요.

| 방법 | 어떻게 |
|---|---|
| **한 줄 실행 (권장)** | 저장소 루트에서 `./docs/view.sh` → 로컬 서버가 켜지고 **문서 포털**(`docs/index.html`)이 브라우저에 열립니다. 카드를 누르면 리포트가 열립니다. 종료는 `Ctrl-C` |
| 리포트로 바로 | `./docs/view.sh latest` (가장 최근 리포트로 바로 이동) |
| 파일 직접 열기 | `open feat1-feat2-integration/reports/2026-11-30_v0.1_feat1-2-design/index.html` (macOS) |
| VS Code | `docs/index.html`을 열고 **Live Server** 확장으로 실행 |
| 팀원에게 링크로 공유 | 웹 주소가 필요하면 Pages 같은 호스팅이 필요합니다 (아직 설정하지 않음) |

리포트의 폰트와 다이어그램은 인터넷에서 불러오므로 연결이 필요합니다. 새 리포트를 만드는 방법은 [_skills/README.md](_skills/README.md)에 있습니다.

## 구조

기능(모듈)마다 폴더를 하나 두고, 그 안에 같은 하위 폴더를 둡니다.

```
docs/
├── index.html                     문서 포털 (리포트 카드, ./docs/view.sh 로 열기)
├── view.sh                        포털·리포트를 로컬 서버로 여는 스크립트
├── CONVENTIONS.md
├── _templates/                    새 문서 템플릿 (결정 로그, API 시트, 화면 정의서, 스키마 등)
├── _skills/                       문서 스킬 (docs-organizer, feature-api-discovery, feature-docs-a-to-z)
├── feat1-market-expense/          Feature 1 · 주변 거래 비교 · 월 지출 분석
├── feat2-housing-support/         Feature 2 · 주거지원 매칭 · 최신 정책 관리
└── feat1-feat2-integration/       두 기능에 걸치는 문서와 합본 리포트
    └── (각 폴더 공통)
        ├── README.md              현재 최신 문서 지도
        ├── specs/                 기능 정의·결정 로그·API 카탈로그   YYYY-MM-DD_vX.Y_<slug>.md
        ├── evidence/              조사 근거 (날짜 고정)               YYYY-MM-DD_<slug>.md
        ├── references/            외부 문서·링크
        ├── reports/               시점별 리포트 스냅샷                YYYY-MM-DD_vX.Y_<slug>/
        └── adr/                   설계 결정 기록                      NNNN-<slug>.md
```

## 바로가기

| 보고 싶은 것 | 위치 |
|---|---|
| Feature 1 | [feat1-market-expense/](feat1-market-expense/README.md) |
| Feature 2 | [feat2-housing-support/](feat2-housing-support/README.md) |
| 두 기능의 접점, 통합 결정 | [feat1-feat2-integration/](feat1-feat2-integration/README.md) |
| 동료와 합의할 Feature 3·4 데이터 계약 | [handoff v0.1](feat1-feat2-integration/specs/2026-11-30_v0.1_handoff-to-feat3-4.md) |
| 데이터 필요 목록 (API 조사 완료 기준) | [통합 목록](feat1-feat2-integration/specs/2026-11-30_v0.1_data-need-ledger.md) |
| 기능·화면·컴포넌트·유스케이스 연결표 | [연결표](feat1-feat2-integration/specs/2026-11-30_v0.1_screen-component-map.md) |
| 기능·화면·API·테이블 추적표 | [integration 추적표](feat1-feat2-integration/specs/2026-11-30_v0.1_traceability.md) |
| 스키마 근거 대조표 (ERD 컬럼 출처) | [schema-evidence-map](feat1-feat2-integration/specs/2026-11-30_v0.1_schema-evidence-map.md) |
| 새 문서 템플릿 | [_templates](_templates/README.md) |
| 기능 문서를 처음부터 끝까지 만드는 스킬(a-to-z)과 사용법 | [_skills](_skills/README.md) |
| 원본 기획서와 출처 | [references](feat1-feat2-integration/references/README.md) |

## ADR 전체 목록

번호는 폴더와 관계없이 하나의 번호열입니다. 다음 번호는 0005.

| 번호 | 제목 | 위치 | 상태 |
|---|---|---|---|
| 0001 | 모듈러 모놀리스 + Python AI 서비스 | [integration](feat1-feat2-integration/adr/0001-modular-monolith-with-python-ai.md) | draft |
| 0002 | MySQL 기반 Outbox와 폴링 발행 | [feat2](feat2-housing-support/adr/0002-mysql-outbox-polling.md) | draft |
| 0003 | 정책 활성 전환은 게이트 + CAS | [feat2](feat2-housing-support/adr/0003-policy-version-activation-gate.md) | draft |
| 0004 | Redis 보류, 사전 집계 + 로컬 캐시 | [integration](feat1-feat2-integration/adr/0004-defer-redis.md) | draft |

## 아직 없는 것

화면 정의서 상세, 정식 ERD(DDL), 규칙 엔진 상세 설계, API 실측 결과. 순서는 API 활용신청과 샘플 호출(S-1~S-3) → 규칙 엔진 설계 → 화면 정의서 → ERD 확정입니다.
