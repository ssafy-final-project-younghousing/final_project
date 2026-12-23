# 청년 주거 안심 AI 비서

> **발표 자료 (최상단)**
> - **UCC 영상:** [YouTube](https://www.youtube.com/watch?v=UZsV4yTErP0)
> - **발표 슬라이드 (Figma Slides):** [Figma Slides 열기](https://www.figma.com/deck/CDKA7IncAJ5fMYZSLHr0jW/%EC%B2%AD%EB%85%84%EC%A3%BC%EA%B1%B0-%EB%B0%9C%ED%91%9C?node-id=1-42&t=p4Tm74iGiV141Pp7-1)
> - **발표 PPTX (발표자 노트 포함):** `청년주거-발표-대본포함.pptx`. 로컬 파일이라 저장소에는 포함하지 않습니다. 필요하면 팀 공유 드라이브에서 받아 주세요.

> **발표 자료:** [Feature 1~4 통합 PDF — 화면 정의서·사용자 워크플로우·ERD](docs/1차-상담-자료/pdf/housing-safe-presentation-complete.pdf)

> 첫 독립을 준비하는 대학생과 사회초년생을 위한 원스톱 주거 안심 관리 및 법률·정책 AI 비서 서비스

---

## 📌 주요 기능

1. **관심 주택 등록과 AI 주거비 분석 (Feature 1)**: 실거래가 비교, 건축물 용도 확인, 월 지출 계산 및 AI 분석
2. **내 조건에 맞는 주거 지원 찾기 (Feature 2)**: 복지로·마이홈 공공 정책 조건 매칭 및 신청 가이드
3. **실제 계약 등록과 일정 관리 (Feature 3)**: 계약 전환, 갱신 이력, 입주 체크리스트 및 만료 알림
4. **보증금 반환 관리와 AI 법률 상담 (Feature 4)**: 미반환 잔액 계산, 주택임대차보호법·판례 기반 법률 RAG 상담

---

## 🚀 배포 및 동료 전달 사항

| 구분 | 배포 위치 | 역할 |
|---|---|---|
| 프런트엔드 | [Vercel](https://ssafy-youth-housing.vercel.app) | Vue 3 웹 앱과 `/api/*` 요청 프록시 |
| 백엔드 | [Render](https://ssafy-youth-housing-api.onrender.com) | Spring Boot API |
| 데이터베이스 | TiDB Cloud | MySQL 호환 관리형 DB, Render 백엔드에서 연결 |

웹 주소와 서비스 상태는 계정 권한 및 현재 배포 상태에 따라 확인이 필요합니다. 프런트엔드는 `fe/vercel.json`에서 API 요청을 Render로 전달합니다. 비밀키와 DB 접속 문자열은 저장소에 올리지 않고 Vercel·Render의 환경변수로 관리합니다.

- **동료 로컬 실행**: [fe/README.md](fe/README.md), [be/README.md](be/README.md)를 참고합니다. FE는 `fe/`에서 `npm install && npm run dev`, BE는 Java 21과 필요한 환경변수를 준비합니다.
- **개발용 시연**: Vite 개발 서버와 [3분용 발표자료](http://localhost:3000/presentation.html)의 조작 화면 모두 실제 /api 서버를 사용합니다. 시연 계정으로 먼저 로그인하세요. 저장과 삭제는 실제 DB에 반영됩니다.
- **배포 흐름**: GitHub `develop` 변경을 PR로 검토한 뒤 Vercel과 Render 배포 상태를 확인합니다. TiDB 스키마는 앱의 Flyway 마이그레이션이 관리합니다.
- **현재 단계**: 핵심 기능과 배포 구성을 갖췄으며 UI·API 응답과 조건별 정책 추천 순위를 개선할 예정입니다. 정책 적합도 랭킹은 향후 개선 항목입니다.
- **주의**: `deploy/README.md`에는 로컬 시연을 위한 설정과 명령이 있습니다. 실제 배포 자격 증명은 `.env` 또는 호스팅 환경변수에서만 관리합니다.

---

## 🛠 기술 스택

- **Frontend**: Vue 3 SPA (Vite, JavaScript, Pinia, Vue Router)
- **Backend**: Spring Boot 4.2, Java 21, MyBatis, TiDB Cloud (MySQL 호환 운영 DB), 로컬 MySQL 8.4
- **AI & RAG**: 서버에서 GMS Responses를 호출해 주거비 분석·정책 Q&A·법률 상담을 제공합니다. Feature 4의 원문 검색과 인용 검증을 유지합니다.
- **Cooperation & VCS**: Git, `develop` 중심 간소화 Git Flow (`AGENTS.md` 준수)

---

## 📁 리포지토리 구조

```
fe/                        # 프런트엔드 (Vue 3 SPA) — 프로젝트 스펙은 fe/README.md, fe/AGENTS.md 참고
be/                        # 백엔드 (Spring Boot) — 프로젝트 스펙은 be/README.md, be/AGENTS.md 참고
docs/                      # 기획·설계 문서 (PRD, ERD, 계약 문서, 기획서 원본 PDF)
docs/1차-상담-자료/          # 강사님과의 1차 상담에서 사용한 발표 PDF·ERD 리소스
```

---

## 📖 문서 및 설계 리포트 보기

발표와 전체 서비스 이해에는 [통합 PRD HTML](docs/청년주거안심AI비서PRD.html)을 먼저 확인합니다. 이 문서 하나에 Feature 1~4의 화면 구성, 사용자 워크플로우, 전체 통합 ERD, Feature 간 handoff 흐름이 정리되어 있습니다.

화면 정의서, 사용자 워크플로우, ERD의 역할은 다음과 같습니다.

- **화면 정의서**: 사용자가 보는 화면, 입력 항목, 버튼, 상태와 화면별 기능
- **사용자 워크플로우**: 사용자가 화면을 어떤 순서로 이동하고 기능을 사용하는지
- **ERD**: 화면과 워크플로우에서 발생한 데이터를 어떤 테이블에 저장하고 연결하는지

발표 대본은 [Feature 1~4 발표 대본](docs/feature1-4-presentation-script.md)을 참고합니다. 개별 기능의 상세 근거와 계약 문서는 `docs/` 하위 기능 패키지에서 확인할 수 있습니다.

### 통합 문서 바로가기

* **통합 PRD HTML (발표 기준)**: [docs/청년주거안심AI비서PRD.html](docs/청년주거안심AI비서PRD.html)
* **Feature 3·4 화면 정의서**: [01_화면정의서.html](docs/domains/housing/features/feat3-feat4-integration/feat3-feat4/01_화면정의서.html)
* **Feature 3·4 사용자 워크플로우**: [02_사용자_워크플로우.html](docs/domains/housing/features/feat3-feat4-integration/feat3-feat4/02_사용자_워크플로우.html)
* **Feature 3·4 MySQL ERD**: [03_MySQL_ERD.html](docs/domains/housing/features/feat3-feat4-integration/feat3-feat4/03_MySQL_ERD.html)
* **문서 포털 안내**: [docs/README.md](docs/README.md)

* **Feature 1 PRD (주거비 분석)**: [docs/domains/housing/features/feat1-market-expense/prd.html](docs/domains/housing/features/feat1-market-expense/prd.html)
* **Feature 2 PRD (주거지원 정책)**: [docs/domains/housing/features/feat2-housing-support/prd.html](docs/domains/housing/features/feat2-housing-support/prd.html)
* **Feature 1·2 통합 최종 보고서**: [docs/domains/housing/features/feat1-feat2-integration/prd.html](docs/domains/housing/features/feat1-feat2-integration/prd.html)
* 문서 포털 안내: [docs/README.md](docs/README.md)
* 문서 작성 규칙: [docs/CONVENTIONS.md](docs/CONVENTIONS.md)

---

## 🚀 협업 및 운영 가이드

본 프로젝트는 에이전트와 개발자가 일관된 방식으로 협업할 수 있도록 하네스 규칙을 따릅니다.

* **브랜치 및 작업 규칙**: [AGENTS.md](AGENTS.md)
  * 브랜치 전략: **`develop` 중심 간소화 Git Flow** (`develop` ← `feature/*`, `fix/*`, `docs/*` via PR · 릴리스만 `master`)
  * 작업 추적: **Issue 생성은 선택 사항(Optional)**. PR 하나에 충분한 맥락이 담기면 바로 PR로 진행하며, 사후 형식적 이슈 생성을 지양합니다.
* **현재 작업 진행 메모**: [handoff.md](handoff.md)
* **아이디어 보관함**: [improvements.md](improvements.md)
* **변경 이력**: [changelog.md](changelog.md)
* **마일스톤 로드맵**: [project-roadmap.md](project-roadmap.md)
