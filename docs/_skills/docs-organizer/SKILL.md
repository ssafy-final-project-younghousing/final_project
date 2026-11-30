---
name: docs-organizer
description: 이 프로젝트의 docs/ 폴더에 문서를 추가·이동·갱신·정리할 때 쓰는 스킬. 조사 결과나 API 확인 기록을 남길 때, 결정을 기록할 때, 스펙·리포트의 새 버전을 만들 때, ADR을 추가할 때, 새 기능(모듈) 폴더를 만들 때, README 문서 지도를 맞출 때, docs 구조가 흐트러졌는지 점검할 때 반드시 사용한다. 사용자가 "docs에 정리해줘", "문서 추가", "버전 올려", "evidence에 남겨", "ADR 써줘", "새 기능 문서 폴더", "README 갱신", "템플릿대로", "docs 점검"처럼 말하면 문서라는 단어를 직접 쓰지 않아도 이 스킬을 따른다.
---

# docs-organizer

docs/는 기능(모듈) 폴더마다 같은 구조(`README.md`, `specs/`, `evidence/`, `references/`, `reports/`, `adr/`)를 갖고, 둘 이상의 기능에 걸치는 것은 `featA-featB-integration/`에 둔다. 규칙의 원본은 두 곳이다.

- `docs/CONVENTIONS.md` — 폴더 역할, 이름, 머리말, 버전, 근거 등급
- `docs/_templates/` — 문서 종류별 템플릿

이 스킬은 그 규칙을 **다시 쓰지 않는다.** 규칙이 둘로 갈라지면 문서가 중구난방이 되기 때문에, 작업 전에 두 곳을 읽고 그대로 따른다. 규칙을 바꿔야 하면 CONVENTIONS.md를 먼저 고친다.

## 작업 순서

1. `docs/CONVENTIONS.md`와 `docs/README.md`를 읽는다. 새로 만들 문서와 비슷한 기존 문서도 하나 열어 어조와 깊이를 맞춘다.
2. 요청을 아래 표로 분류해서 **어느 폴더에 무슨 템플릿으로** 둘지 정한다.
3. 템플릿을 복사해 채운다. 사실, 가정, 제안을 구분해 쓰고, 숫자·API 필드에는 근거 링크와 등급(A/B/C)을 단다.
4. 색인을 갱신한다: 해당 폴더 `README.md`의 문서 지도, 하위 폴더 `README.md`의 표, ADR이면 `docs/README.md`의 ADR 전체 목록.
5. `python3 docs/_skills/docs-organizer/scripts/check_docs.py docs`를 돌려 오류 0을 확인한다. 경고(고아 문서, 구버전 상태)도 가능하면 해결한다.
6. 무엇을 어디에 만들거나 바꿨는지, 점검 결과, 사용자가 결정할 것을 짧게 보고한다.

## 어디에 둘까

| 요청 | 위치 | 템플릿 | 주의 |
|---|---|---|---|
| 조사·검색·API 확인 기록 | `<기능>/evidence/YYYY-MM-DD_<slug>.md` | evidence-note | 받은 원본은 `evidence/raw/<날짜>_<slug>/`. 서비스키·개인정보 제거 |
| 틀린 조사 내용 발견 | 기존 evidence 맨 위에 정정 배너만 | - | evidence는 고치지 않는다. 새 근거는 새 파일로 |
| 결정 | `<기능>/specs/..._decision-log.md`에 D-xx 행 추가 | spec-decision-log | ID는 전체에서 유일. 되돌리기 어려우면 ADR도 |
| 설계 결정(ADR) | `<기능>/adr/NNNN-<slug>.md` | adr | 번호는 `docs/README.md` ADR 표의 다음 번호 |
| 기능 정의·API·화면·스키마 | `<기능>/specs/YYYY-MM-DD_vX.Y_<slug>.md` | spec-* | 새 버전 규칙은 아래 |
| 팀 간 합의 | `<통합>/specs/..._contract-<상대>.md` | spec-contract | 합의 전에는 `draft`, 합의일·참석자 기록 |
| 리포트·발표 자료 | `<기능>/reports/YYYY-MM-DD_vX.Y_<slug>/` | report-readme | 이전 버전 폴더는 지우지 않는다. 추가한 뒤 `python3 docs/_scripts/build_index.py`로 포털 목록 갱신 |
| 기능 하나를 처음부터 끝까지 문서화 | (여러 폴더) | - | **`feature-docs-a-to-z` 스킬**을 쓴다 |
| 새 기능 | `scripts/scaffold_feature.py` | feature-readme | 만든 뒤 `docs/README.md` 표에 추가 |

두 기능에 걸치면 어느 한쪽에 억지로 넣지 말고 `featA-featB-integration/`에 둔다. 한 기능에만 해당하는데 합본 폴더에 있으면 그 기능 폴더로 옮긴다.

## 새 버전을 만들 때 (specs, reports)

새 버전을 만들면 이전 버전을 지우는 대신 상태를 `superseded`로 바꾸는 이유는, 팀원이 옛 링크로 들어와도 무엇이 최신인지 알 수 있어야 하기 때문이다.

- **언제 올리나:** 문서를 만든 날과 같은 날이고 아직 팀에 공유하기 전이면 파일은 그대로 두고 갱신일과 변경 기록만 바꾼다. 다른 날에 고치거나 이미 공유했다면 새 버전을 만든다. 애매하면 새 버전이 안전하다(이전 버전은 보존되므로 잃는 것이 없다).
- 올릴 때: 새 파일 `YYYY-MM-DD_v(X.Y+1)_<slug>.md` 작성 → 이전 파일 상태를 `superseded`로 → 폴더 README 문서 지도의 "최신" 링크를 새 파일로 → 리포트면 `reports/README.md` 표에 한 줄 추가.
- 마이너는 같은 결정 위의 보강, 메이저는 결정이 바뀐 경우다.

## 놓치기 쉬운 것

- 머리말은 종류마다 필수 항목이 다르다(specs·evidence·adr·reports). CONVENTIONS의 표를 따른다.
- 파일 이름은 소문자 영문 slug와 하이픈. 한글 이름의 파일은 `check_docs.py`가 오류로 잡는다.
- 결정 ID `D-xx`와 ADR 번호는 폴더가 달라도 겹치면 안 된다. 만들기 전에 `grep -rn "D-[0-9]" docs`와 ADR 표로 다음 번호를 확인한다.
- 문서에 API 서비스키를 쓰지 않는다. 샘플 응답을 저장할 때도 키와 개인정보를 지운다.
- 링크는 상대 경로다. 파일을 옮기면 그 파일을 가리키던 링크를 모두 고친다 (`check_docs.py`가 끊어진 링크를 찾아 준다).
- 사용자가 "정리해줘"라고만 했으면 새 규칙을 만들기 전에 기존 규칙으로 해결되는지 먼저 본다. 규칙이 정말 부족할 때만 CONVENTIONS와 템플릿을 같이 고친다.

## 더 자세한 절차

단계별 레시피(evidence 추가, 버전 올리기, ADR 추가, 새 기능 만들기, 구조 점검 후 정리)는 `references/recipes.md`를 읽는다.
