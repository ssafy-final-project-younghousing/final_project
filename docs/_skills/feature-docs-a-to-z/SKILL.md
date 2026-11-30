---
name: feature-docs-a-to-z
description: 기능(Feature)을 기획 단계에서 처음부터 끝까지 문서화하는 범용 스킬. "a-to-z", "이 기능 문서 전부 만들어줘", "feat3 문서화해줘", "PRD부터 리포트까지", "우리 Feature 1·2처럼 정리해줘", "어떤 API를 더 수집해야 하는지부터 파악해줘", "설계 문서와 HTML 리포트 만들어줘"처럼 기능 하나를 grill-me로 결정을 끌어내고, 필요한 데이터·API를 모호함 없이 확정하고, 화면·유스케이스·스키마·PRD를 템플릿대로 만들고, 시각화 HTML 리포트까지 내야 할 때 반드시 사용한다. 개별 문서 하나만 추가·정리하는 요청이면 docs-organizer, API 하나를 조사하는 요청이면 feature-api-discovery를 쓴다.
---

# feature-docs-a-to-z

이 프로젝트의 Feature 1·2 문서는 같은 흐름으로 만들어졌다: **질문으로 결정을 끌어내고 → 기능·화면을 정하고 → 데이터와 API를 확정하고 → 설계하고 → PRD로 묶고 → 한 장의 HTML로 시각화한다.** 이 스킬은 그 흐름을 다른 기능(Feature 3, 4 등)에도 같은 형식으로 반복하게 한다. 처음부터 끝까지 한 번에 하지 말고, 단계마다 사용자에게 결과를 보여 주고 다음으로 간다.

## 시작 전에 읽을 것

- `docs/CONVENTIONS.md`: 폴더·이름·머리말·버전·근거 등급. 이 스킬은 규칙을 다시 쓰지 않고 따른다.
- `docs/_templates/`: 만들 문서의 틀.
- 완성된 사례: `docs/feat1-feat2-integration/reports/.../index.html`, `docs/feat1-market-expense/`, `docs/feat2-housing-support/`. 새 문서의 깊이와 어조를 이 사례에 맞춘다.
- 결정과 사실을 구분하는 이유는 문서를 읽는 동료가 "이건 정해졌나, 제안인가, 확인했나"를 한눈에 알아야 하기 때문이다.

## 입력과 결과

| 입력 | 결과 |
|---|---|
| 기능 이름과 담당 범위, 원본 기획서·요구사항(있으면), 이미 정해진 결정 | `docs/<기능>/` 아래 specs·evidence·adr·reports 문서 묶음, 기능별 PRD, 시각화 HTML 리포트, 남은 결정·API 목록 |

## 파이프라인 (단계마다 사용자에게 보여 주고 승인받는다)

| 단계 | 하는 일 | 쓰는 것 | 산출물 | 끝났다고 보는 기준 |
|---|---|---|---|---|
| 0 준비 | 기능 폴더 만들기, 입력 자료 수집 | `docs-organizer/scripts/scaffold_feature.py` | `docs/featN-<slug>/` + README | `check_docs.py` 오류 0 |
| 1 질문 | 결정과 빈틈을 질문으로 끌어낸다 | **grill-me 스킬**, `references/grill-agenda.md` | 결정 로그(확정·제안·열린 질문), 범위, **수집할 API 후보 목록** | 질문 프론티어가 비고 사용자가 이해 일치를 확인함 |
| 2 기능·화면 | 기능 목록(P0~P2), 유스케이스, 대표 시나리오, 화면·컴포넌트, 차별점 | `brainstorming` 스킬(킬러 아이디어), `spec-usecase`·`spec-screen` 템플릿, 경쟁 조사는 evidence로 | specs(유스케이스·화면), evidence(경쟁 조사) | 모든 기능이 화면 또는 "화면 없음"에 연결됨 |
| 3 데이터·API | 필요한 데이터를 한 줄씩 적고 종결 상태를 부여 | **feature-api-discovery 스킬** | 데이터 필요 목록, API 시트·카탈로그, 서비스키 목록, 스파이크, "남은 API" 표 | 모든 항목이 제공-A / 제공-? / 미제공→대안 / 미확인 중 하나 |
| 4 설계 | 스키마(근거 등급 포함), 서버 워크플로우, 구조·ADR, 추적표 | `spec-schema`·`adr` 템플릿 | specs(스키마·추적), adr | 컬럼마다 출처(API/사용자/계산/운영)와 근거 등급 |
| 5 PRD | 위 결정을 기능별 PRD 한 장으로 묶는다 (기능 루트에 날짜·버전 명시) | `_templates/prd.md` | `<기능>/YYYY-MM-DD_vX.Y_prd.md` | 수용 조건이 측정 가능하고 열린 질문이 담당과 함께 적힘 |
| 6 리포트 | 시각화 HTML 생성 | `scripts/build_report.py`, `references/report-schema.md` | `reports/<날짜_vX.Y_slug>/index.html` + README + 포털 목록 갱신 | 헤드리스 렌더 오류 0, 모든 앵커 존재, `check_docs.py` 오류 0 |

단계 번호는 순서이지만 되돌아가도 된다. 예를 들어 3단계에서 API가 안 주는 데이터가 나오면 2단계의 기능 범위나 1단계 결정으로 돌아가 사용자에게 다시 묻는다.

## 1단계: grill-me로 질문하기

grill-me 스킬(설치되어 있으면 `/grill-me`)을 호출해서 그 절차를 따른다. 핵심 규칙은 이렇다.

- 결정 트리의 **프론티어**(선행 결정이 끝나 지금 물을 수 있는 질문)를 한 라운드에 한꺼번에 묻는다. 질문마다 **추천 답**을 붙이고, "예"가 추천 답을 수락하도록 문장을 쓴다.
- 사용자가 답할 때까지 기다린다. 답이 트리를 바꾸므로 다음 라운드의 프론티어를 다시 계산한다.
- **사실은 내가 찾고, 결정은 사용자가 한다.** API가 실제로 제공하는지, 경쟁 서비스가 무엇을 하는지 같은 것은 묻지 말고 조사한다(`feature-api-discovery`, 웹 조사). 조사 결과는 근거 등급과 함께 다음 라운드의 질문에 반영한다.
- 질문 의제는 `references/grill-agenda.md`에서 시작한다. 이미 확정된 결정은 다시 묻지 않는다.
- grill-me가 설치되어 있지 않으면 같은 규칙으로 직접 진행하고, 설치되어 있지 않았다고 보고한다.
- 끝나기 전에는 결과를 문서로 만들지 않는다. 사용자가 이해 일치를 확인하면 결정 로그와 spec 문서로 옮긴다.

**이 단계에서 반드시 나와야 하는 것:** 확정 결정, 결정 대기(제안안), 열린 질문, 그리고 **"어떤 API·데이터를 더 구체적으로 수집해야 하는가"** 목록. 이 목록이 3단계의 입력이다.

## 단계마다 지킬 것

- 사실, 가정, 제안을 문서에서 구분한다. 숫자와 API 필드에는 근거 링크와 등급(A/B/C)을 단다.
- 확정된 것과 결정 대기를 섞지 않는다. 사용자가 승인하지 않은 제안을 확정처럼 쓰지 않는다.
- 서비스키·개인정보를 문서와 명령 기록에 남기지 않는다. 키가 필요한 호출은 사용자가 신청하고 승인한 뒤에 한다.
- 약관을 모르는 사이트를 자동으로 긁지 않는다. 공개된 명세와 공식 문서를 읽는 것으로 한정한다.
- 새로 만든 문서는 해당 폴더 README의 문서 지도와 `docs/README.md`에 연결한다.

## 6단계: 리포트 만들기

1. 위 문서들의 내용을 `report.json`으로 옮긴다. 구조와 섹션 종류는 `references/report-schema.md`, 예시는 `assets/report.example.json`. 문서에 없는 내용을 지어내서 채우지 않는다. 빈 곳은 "확인 필요"로 드러낸다.
2. `python3 docs/_skills/feature-docs-a-to-z/scripts/build_report.py <report.json> --validate-only`로 데이터를 검증한 뒤, `--out docs/<기능>/reports/<날짜_vX.Y_slug>/index.html`로 만든다.
3. 리포트 폴더 README(`_templates/report-readme.md`)를 쓰고, `reports/README.md` 표에 추가한 뒤 `python3 docs/_scripts/build_index.py`로 포털 목록을 갱신한다.
4. 헤드리스 Chrome 등으로 렌더링해 다이어그램 오류와 끊어진 앵커가 없는지 확인한다. 가능하면 화면을 한 번 눈으로 본다.
5. 리포트 구성은 **중요한 순서**로 한다: A 무엇을 만드나(핵심 아이디어, 화면 지도, 플로우, 차별점, MVP) → B 지금 어디까지(남은 API, 결정, 데이터 필요 목록) → C 상세 설계 → D 부록. 읽는 사람이 A만 읽어도 무엇을 만드는지 알게 한다.

## 끝내기 전 점검과 보고

- `python3 docs/_skills/docs-organizer/scripts/check_docs.py docs` 오류 0
- 데이터 필요 목록의 종결 상태별 개수 (손으로 세지 말고 데이터에서 계산)
- 기능별 PRD가 있고 수용 조건이 측정 가능한지
- 리포트가 렌더링되고 앵커가 모두 존재하는지
- 사용자에게 보고: 만든 것, **결정 대기·열린 질문**, **아직 파악하지 못한 API**, 사용자가 해야 할 일(서비스키 신청 등), 확인하지 못한 한계

## 더 자세한 자료

- `references/grill-agenda.md`: 단계 1의 질문 의제와 추천 기본값
- `references/pipeline.md`: 단계별 산출물의 위치와 이름, 템플릿 대응표
- `references/report-schema.md`: report.json 구조와 섹션 종류
- `assets/report.example.json`: 모든 섹션 종류를 쓰는 작은 예시 (가상의 서비스)
