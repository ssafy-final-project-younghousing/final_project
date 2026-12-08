# 청년 주거 안심 AI 비서

> 첫 독립을 준비하는 대학생과 사회초년생을 위한 원스톱 주거 안심 관리 및 법률·정책 AI 비서 서비스

---

## 📌 주요 기능

1. **관심 주택 등록과 AI 주거비 분석 (Feature 1)**: 실거래가 비교, 건축물 용도 확인, 월 지출 계산 및 AI 분석
2. **내 조건에 맞는 주거 지원 찾기 (Feature 2)**: 복지로·마이홈 공공 정책 조건 매칭 및 신청 가이드
3. **실제 계약 등록과 일정 관리 (Feature 3)**: 계약 전환, 갱신 이력, 입주 체크리스트 및 만료 알림
4. **보증금 반환 관리와 AI 법률 상담 (Feature 4)**: 미반환 잔액 계산, 주택임대차보호법·판례 기반 법률 RAG 상담

---

## 🛠 기술 스택

- **Frontend**: React SPA
- **Backend**: Spring Boot 3.x, Java 21, MyBatis, MySQL 8.4
- **AI & Data Engine**: Python, FastAPI, RAG (임대차보호법 및 판례 벡터 스토어)
- **Cooperation & VCS**: Git, `develop` 중심 간소화 Git Flow (`AGENTS.md` 준수)

---

## 📖 문서 및 설계 리포트 보기

프로젝트의 모든 상세 설계 문서, API 근거표, 화면 정의서, 데이터 모델은 `docs/` 디렉토리에 관리되며, 내장 웹 포털을 통해 브라우저에서 편리하게 열람할 수 있습니다.

```bash
# 로컬 문서 포털 열기 (Python 3 필요)
./docs/_scripts/view.sh

# 가장 최근 설계 리포트 바로 열기
./docs/_scripts/view.sh latest
```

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
