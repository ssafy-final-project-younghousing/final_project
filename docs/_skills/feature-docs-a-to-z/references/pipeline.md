# 파이프라인 산출물 위치

기능 `featN-<slug>`의 문서는 모두 `docs/featN-<slug>/` 아래에 둡니다. 둘 이상의 기능에 걸치면 `docs/featA-featB-integration/`입니다. 이름 규칙은 `docs/CONVENTIONS.md`.

| 단계 | 산출물 | 위치 | 템플릿 | 만드는 방법 |
|---|---|---|---|---|
| 0 | 기능 폴더, README | `featN-<slug>/README.md`, 하위 폴더 5개 | `feature-readme` | `docs-organizer/scripts/scaffold_feature.py` |
| 1 | 결정 로그 | `specs/YYYY-MM-DD_v0.1_decision-log.md` | `spec-decision-log` | grill-me 결과 정리 |
| 1 | 팀 합의 필요 사항 | `<통합>/specs/..._contract-<상대>.md` | `spec-contract` | 다른 담당과 주고받는 데이터 |
| 2 | 유스케이스 | `specs/..._usecase-<slug>.md` (또는 리포트 데이터) | `spec-usecase` | 기능별 정상·예외 흐름 |
| 2 | 화면 정의서 | `specs/..._screen-<ID>.md` | `spec-screen` | 화면별 상태·컴포넌트 |
| 2 | 경쟁 서비스 조사 | `evidence/YYYY-MM-DD_competitor-research.md` | `evidence-note` | 웹 조사, 근거 등급 C 명시 |
| 3 | 데이터 필요 목록 | `specs/..._data-need-ledger.md` | `feature-api-discovery/assets/data-need-ledger.md` | 종결 상태 4가지 |
| 3 | API 조사 원본 | `evidence/raw/YYYY-MM-DD_<slug>/` | - | `fetch_portal_spec.py` |
| 3 | API 조사 기록 | `evidence/YYYY-MM-DD_<slug>.md` | `evidence-note` | 확인한 것·못 한 것 |
| 3 | API 카탈로그·시트 | `specs/..._api-catalog.md` | `spec-api-sheet` | API마다 |
| 4 | 스키마·근거 대조표 | `specs/..._schema-<slug>.md` | `spec-schema` | 컬럼 출처와 근거 등급 |
| 4 | 설계 결정 | `adr/NNNN-<slug>.md` | `adr` | 번호는 전체에서 하나의 번호열 |
| 4 | 추적표 | `specs/..._traceability.md` | - | 기능×화면×API×테이블 |
| 5 | **PRD** | `featN-<slug>/YYYY-MM-DD_v0.1_prd.md` (기능 루트) | `prd` | 위 결정을 한 장으로 (날짜·버전 명시) |
| 6 | HTML 리포트 | `reports/YYYY-MM-DD_vX.Y_<slug>/index.html` | - | `build_report.py` |
| 6 | 리포트 README | `reports/<버전폴더>/README.md` | `report-readme` | 구성·한계·변경 기록 |

## 색인 갱신

- 해당 폴더 `README.md`의 "문서 지도"
- 하위 폴더 `README.md` 표 (`evidence/`, `adr/`, `reports/`)
- `docs/README.md`의 ADR 전체 목록, 새 기능 폴더
- 포털 목록은 `python3 docs/_scripts/build_index.py`가 자동으로 만든다 (새 문서·리포트를 추가한 뒤 실행)

## 점검

```bash
python3 docs/_skills/docs-organizer/scripts/check_docs.py docs
python3 docs/_skills/feature-docs-a-to-z/scripts/build_report.py <report.json> --validate-only
```
