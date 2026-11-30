# 문서 템플릿

새 문서를 만들 때 복사해서 씁니다. 복사한 뒤 `<...>` 부분과 `YYYY-MM-DD`를 채우고, 쓰지 않는 절은 지웁니다. 이름 규칙은 [CONVENTIONS](../CONVENTIONS.md).

| 템플릿 | 복사해서 둘 곳 | 파일 이름 |
|---|---|---|
| [feature-readme.md](feature-readme.md) | `featN-<slug>/README.md` | 고정 |
| [spec-decision-log.md](spec-decision-log.md) | `<기능>/specs/` | `YYYY-MM-DD_vX.Y_decision-log.md` |
| [spec-api-sheet.md](spec-api-sheet.md) | `<기능>/specs/` | `YYYY-MM-DD_vX.Y_api-<slug>.md` (API 하나당 한 장) |
| [spec-usecase.md](spec-usecase.md) | `<기능>/specs/` | `YYYY-MM-DD_vX.Y_usecase-<slug>.md` |
| [spec-screen.md](spec-screen.md) | `<기능>/specs/` | `YYYY-MM-DD_vX.Y_screen-<화면ID>.md` (화면 정의서) |
| [spec-schema.md](spec-schema.md) | `<기능>/specs/` | `YYYY-MM-DD_vX.Y_schema-<slug>.md` (테이블 정의, ERD) |
| [prd.md](prd.md) | `<기능>/specs/` | `YYYY-MM-DD_vX.Y_prd.md` (기능별 PRD) |
| [spec-contract.md](spec-contract.md) | `<통합>/specs/` | `YYYY-MM-DD_vX.Y_contract-<상대>.md` (기능 사이·팀 사이 합의) |
| [evidence-note.md](evidence-note.md) | `<기능>/evidence/` | `YYYY-MM-DD_<slug>.md` |
| [adr.md](adr.md) | `<기능>/adr/` | `NNNN-<slug>.md` |
| [report-readme.md](report-readme.md) | `<기능>/reports/<버전폴더>/README.md` | 고정 |

## 템플릿을 쓸 때 지킬 것

- 사실, 가정, 제안을 구분해서 쓴다. 숫자와 API 필드에는 근거(evidence)를 단다.
- API 필드나 컬럼에는 근거 등급 **A**(공식 명세 확인) / **?**(추정) / **자체**(우리가 만드는 값)를 붙인다.
- 새 문서를 만들면 해당 폴더 `README.md`의 "문서 지도"에 링크를 추가한다.
