# 통합 PRD 브라우저 렌더링 · 인터랙션 · 무결성 검증 (2026-12-08 최종 재검증)

| 항목 | 내용 |
|---|---|
| 방법 | Chrome DevTools MCP 실렌더링 검사(`prd.html` 3종) + `render_housing_prd.py` + `validate_feature_package.py` + `build_index.py` + `check_docs.py` |
| 등급 | A · 실제 브라우저 DOM/JS 실행 및 계산 스타일(Computed Style) 실측 (Round 3 보완 반영 후 재검증) |
| 범위 | `feat1-feat2-integration/prd.html` (17테이블 ERD · 8화면 · 14기능 42장면) 및 `feat1-market-expense`, `feat2-housing-support` |
| 용도 | 정적/동적 렌더링 무결성, 13px 이상 가독성, 인터랙티브 제어 동작 증빙 |

## 1. 정적 · 패키지 · 문서 무결성 검증

| 검사 도구 | 대상 | 결과 |
|---|---|---|
| `render_housing_prd.py` | `feat1-feat2-integration/prd.html` | `screens=8`, `featureJourneys=14`, `detailScenes=42`, `erdTables=17`, `smallFonts=0` |
| `render_prd_html.py` | `feat1-market-expense/prd.html`, `feat2-housing-support/prd.html` | 각 `bytes=169260` / `169776`, `small_fonts=[]` |
| `validate_feature_package.py` | 3개 패키지 전부 (`integration`, `feat1`, `feat2`) | Round 3 재생성 후 일괄 `[PASS]` 검증 |
| `build_index.py` + `check_docs.py docs` | 전체 활성 문서 (`docs/`) | **오류 0 · 경고 0** |

## 2. Chrome DevTools 실브라우저 검증 결과 (1440×900 데스크톱 + 인터랙션)

- **콘솔 오류·경고 (`feat1-feat2-integration/prd.html`)**: `0건` (`<no console messages found>`).
- **실효 글자 크기 (`getComputedStyle`)**:
  - `feat1-feat2-integration/prd.html`: **`13px` 미만 가시 텍스트 `0건`** (`smallComputedCount=0`), 가로 스크롤 초과 **`overflowX=false`**.
  - `feat1-market-expense/prd.html`, `feat2-housing-support/prd.html`: Round 3 재렌더링 시 `render_prd_html.py` 폰트 감사 **`small_fonts=[]`** 확인 (Round 2 Chrome 1440×900 검사에서도 `smallComputedCount=0`, `overflowX=false`, 콘솔 0건 확인).
- **인터랙션 및 최신 스키마 반영 동작 확인 (`feat1-feat2-integration/prd.html`)**:
  - `#mvp-erd`: `erdCards=17`, `전체 컬럼 보기` 전환 시 `visibleColsAll=315`개 컬럼 row(`home_card.terms_updated_at`, `housing_notice.is_active`, `housing_notice.row_version`, `policy_version.title`, `REBUILD_INDEX` 포함, `hasPostgreTypo=false`) 정상 렌더링.
  - `#user-wireframes`: `screenCount=8` (`S-01`~`S-08`), `WOLSE` 임차유형 반영 확인.
  - `#feature-journeys`: `journeyCount=14`, `sceneCount=42` 정상 확인.
