# docs

청년 주거 안심 AI 비서 프로젝트 문서입니다. 현재는 Feature 1·2 담당 범위가 정리돼 있습니다. 문서 규칙은 [CONVENTIONS.md](CONVENTIONS.md)에 있습니다.

## 처음 오셨다면

1. **리포트부터 봅니다.** 저장소 루트에서 `./docs/_scripts/view.sh`를 실행하면 브라우저에 문서 포털이 열립니다. 카드를 눌러 Feature 1·2 설계 리포트를 보세요. 맨 위 **A 무엇을 만드나**만 읽어도 무엇을 만들고 어떤 화면이 필요한지 알 수 있습니다. (자세한 방법은 아래)
2. **내 기능의 문서를 봅니다.** [Feature 1](feat1-market-expense/README.md), [Feature 2](feat2-housing-support/README.md)의 README에 "문서 지도"가 있습니다. 결정은 `specs/`의 결정 로그, 조사 근거는 `evidence/`에 있습니다.
3. **새 기능을 문서화하려면** [_skills/README.md](_skills/README.md)의 `feature-docs-a-to-z`를 씁니다. 질문(grill-me)에서 PRD, 시각화 리포트까지 같은 형식으로 만들어 줍니다.

## 화면으로 보기 (설계 리포트)

설계 리포트는 HTML 한 장이고 **▶ [Feature 1·2 설계 리포트](feat1-feat2-integration/reports/2026-11-30_v0.1_feat1-2-design/index.html)**입니다. Git 웹 화면(GitLab·GitHub)에서는 HTML이 소스 코드로 보이고 실행되지 않으므로 아래 방법으로 엽니다.

```bash
./docs/_scripts/view.sh            # 문서 포털 (docs/resources/index.html) 열기
./docs/_scripts/view.sh latest     # 가장 최근 리포트로 바로 열기
```

`view.sh`는 로컬 서버를 켜고 브라우저를 엽니다. 종료는 `Ctrl-C`입니다. 필요한 것은 Python 3와 bash(macOS·Linux)입니다.

| 상황 | 방법 |
|---|---|
| 스크립트를 쓸 수 없을 때 (Windows 등) | `python3 -m http.server 8000 --directory docs` 실행 후 브라우저에서 `http://localhost:8000/resources/index.html` |
| 서버 없이 파일만 열고 싶을 때 | `open docs/feat1-feat2-integration/reports/2026-11-30_v0.1_feat1-2-design/index.html` (macOS) |
| VS Code | `docs/resources/index.html`을 열고 **Live Server** 확장으로 실행 |
| 팀원에게 웹 링크로 공유 | Pages 같은 호스팅이 필요합니다 (아직 설정하지 않음) |

리포트의 폰트와 다이어그램은 인터넷에서 불러오므로 연결이 필요합니다.

## 구조

기능(모듈)마다 폴더를 하나 두고 그 안에 같은 하위 폴더를 둡니다. 도구와 보기용 파일은 별도 폴더에 모았습니다.

```
docs/
├── feat1-market-expense/          Feature 1 · 주변 거래 비교 · 월 지출 분석
├── feat2-housing-support/         Feature 2 · 주거지원 매칭 · 최신 정책 관리
├── feat1-feat2-integration/       두 기능에 걸치는 문서와 합본 리포트
│   └── (기능 폴더 공통 구조)
│       ├── README.md              현재 최신 문서 지도
│       ├── specs/                 기능 정의·결정 로그·API 카탈로그·PRD   YYYY-MM-DD_vX.Y_<slug>.md
│       ├── evidence/              조사 근거 (날짜 고정)                  YYYY-MM-DD_<slug>.md
│       ├── references/            외부 문서·링크
│       ├── reports/               시점별 리포트 스냅샷                   YYYY-MM-DD_vX.Y_<slug>/
│       └── adr/                   설계 결정 기록                         NNNN-<slug>.md
│
├── resources/                     문서 보기용 리소스 (문서 포털 index.html)
├── _scripts/                      도구 스크립트 (view.sh: 포털·리포트를 로컬에서 열기)
├── _templates/                    새 문서 템플릿 (결정 로그, API 시트, 화면 정의서, 스키마, PRD 등)
├── _skills/                       문서 스킬 (docs-organizer, feature-api-discovery, feature-docs-a-to-z)
└── CONVENTIONS.md                 문서 규칙 (이름, 머리말, 버전, 근거 등급)
```

`_`로 시작하는 폴더는 문서가 아니라 문서를 만들거나 다루는 도구입니다.

## 바로가기

**내용**

| 보고 싶은 것 | 위치 |
|---|---|
| Feature 1 | [feat1-market-expense/](feat1-market-expense/README.md) |
| Feature 2 | [feat2-housing-support/](feat2-housing-support/README.md) |
| 두 기능의 접점, 통합 결정 | [feat1-feat2-integration/](feat1-feat2-integration/README.md) |
| 동료와 합의할 Feature 3·4 데이터 계약 | [handoff v0.1](feat1-feat2-integration/specs/2026-11-30_v0.1_handoff-to-feat3-4.md) |
| 데이터 필요 목록 (API 조사 완료 기준) | [통합 목록](feat1-feat2-integration/specs/2026-11-30_v0.1_data-need-ledger.md) |
| 기능·화면·컴포넌트·유스케이스 연결표 | [연결표](feat1-feat2-integration/specs/2026-11-30_v0.1_screen-component-map.md) |
| 기능·화면·API·테이블 추적표 | [통합 추적표](feat1-feat2-integration/specs/2026-11-30_v0.1_traceability.md) |
| 스키마 근거 대조표 (ERD 컬럼 출처) | [schema-evidence-map](feat1-feat2-integration/specs/2026-11-30_v0.1_schema-evidence-map.md) |
| 원본 기획서와 출처 | [references](feat1-feat2-integration/references/README.md) |

**도구**

| 하고 싶은 것 | 위치 |
|---|---|
| 새 문서를 만든다 | [_templates](_templates/README.md) |
| 기능 문서를 처음부터 끝까지 만든다 (a-to-z) | [_skills](_skills/README.md) |
| 문서 구조를 점검한다 | `python3 docs/_skills/docs-organizer/scripts/check_docs.py docs` |

## ADR 전체 목록

번호는 폴더와 관계없이 하나의 번호열입니다. 다음 번호는 0005입니다.

| 번호 | 제목 | 위치 | 상태 |
|---|---|---|---|
| 0001 | 모듈러 모놀리스 + Python AI 서비스 | [integration](feat1-feat2-integration/adr/0001-modular-monolith-with-python-ai.md) | draft |
| 0002 | MySQL 기반 Outbox와 폴링 발행 | [feat2](feat2-housing-support/adr/0002-mysql-outbox-polling.md) | draft |
| 0003 | 정책 활성 전환은 게이트 + CAS | [feat2](feat2-housing-support/adr/0003-policy-version-activation-gate.md) | draft |
| 0004 | Redis 보류, 사전 집계 + 로컬 캐시 | [integration](feat1-feat2-integration/adr/0004-defer-redis.md) | draft |

## 아직 없는 것

- Feature 1·2의 **PRD** (템플릿은 [_templates/prd.md](_templates/prd.md), `feature-docs-a-to-z`로 만듭니다)
- 화면 정의서 상세, 정식 ERD(DDL), 규칙 엔진 상세 설계
- API 샘플 호출 결과 (서비스키 신청 후)

순서는 서비스키 신청과 샘플 호출 → 결정 대기 항목 확정 → PRD → 규칙 엔진 설계 → 화면 정의서 → ERD 확정입니다.
