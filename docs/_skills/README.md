# 문서 스킬

기능(Feature)을 기획 단계에서 문서화하는 스킬 모음입니다. 규칙의 원본은 [CONVENTIONS.md](../CONVENTIONS.md)와 [_templates/](../_templates/README.md)이고, 스킬은 그 규칙을 따라 일하는 절차를 담습니다.

| 스킬 | 언제 쓰나 | 한 줄 요약 |
|---|---|---|
| [**feature-docs-a-to-z**](feature-docs-a-to-z/SKILL.md) | 기능 하나를 처음부터 끝까지 문서화하고 시각화 리포트까지 만들 때 | grill-me로 결정 → 기능·화면 → 데이터·API 확정 → 설계 → PRD → HTML 리포트 |
| [docs-viewer](docs-viewer/SKILL.md) | "리포트 열어줘", "문서 보여줘"처럼 문서를 웹 화면으로 보고 싶을 때 | AI가 `view.sh`를 대신 실행해 브라우저로 연다 |
| [feature-api-discovery](feature-api-discovery/SKILL.md) | 스키마·ERD 전에 기능이 쓸 API와 데이터를 확정할 때 | 데이터 필요 목록 → 포털 명세 직접 확인 → 모든 항목을 4개 종결 상태로 |
| [docs-organizer](docs-organizer/SKILL.md) | 문서 하나를 추가·이동·갱신·점검할 때 | 요청을 폴더·템플릿으로 분류 → 작성 → 색인 갱신 → `check_docs.py` |

`feature-docs-a-to-z`가 api-discovery와 docs-organizer를 단계 안에서 불러 씁니다. 처음부터 끝까지 필요하면 a-to-z, 일부만 필요하면 해당 스킬을 직접 쓰세요. `docs-viewer`는 문서를 만드는 스킬이 아니라 보여 주기만 합니다.

---

## feature-docs-a-to-z 사용법 (Feature 1·2와 같은 방식으로 문서화하기)

### 이렇게 말하면 됩니다

Claude Code에서 아래처럼 요청합니다. 스킬 이름을 말하거나 "a-to-z"라고 해도 되고, 아래 문장처럼 하려는 일을 말해도 됩니다.

```text
feature-docs-a-to-z 스킬로 Feature 3(계약 등록과 일정 관리)을 문서화해줘.
기획서는 저장소 루트의 PDF야. 어떤 API를 더 수집해야 하는지부터 파악해서
PRD와 시각화 HTML까지 만들어줘.
```

```text
docs/_skills/feature-docs-a-to-z/SKILL.md 대로 feat4를 a-to-z로 정리해줘.
이미 있는 문서는 건드리지 말고 비어 있는 단계만 채워줘.
```

### 무슨 일이 일어나나 (6단계)

| 단계 | Claude가 하는 일 | 사용자가 하는 일 |
|---|---|---|
| 0 준비 | 기능 폴더(`docs/featN-<slug>/`) 생성, 입력 자료 확인 | 기획서·담당 범위를 알려 줌 |
| 1 질문 | **grill-me**로 결정과 빈틈을 질문한다. 질문마다 추천 답이 붙는다 | 라운드마다 답한다("예"는 추천 답 수락). 이해 일치를 확인한다 |
| 2 기능·화면 | 기능 목록(P0~P2), 유스케이스, 대표 시나리오, 화면·컴포넌트, 차별점 | 결과를 검토·승인한다 |
| 3 데이터·API | 필요한 데이터를 한 줄씩 적고 **API를 직접 조사**해 종결 상태를 부여한다. 서비스키 목록과 "남은 API" 표를 만든다 | 서비스키를 신청하고, 선택이 필요한 결정(대체 방식 등)을 한다 |
| 4 설계 | 스키마(근거 등급), 서버 워크플로우, 구조·ADR, 추적표 | 결정 대기 항목을 확정한다 |
| 5 PRD | 위 결정을 기능별 PRD 한 장으로 묶는다 | 수용 조건을 검토한다 |
| 6 리포트 | `report.json`을 만들고 시각화 HTML을 생성한다. README와 포털 목록(`build_index.py`)을 갱신한다 | `./docs/_scripts/view.sh`로 열어 본다 |

### 결과물 (기능 `featN-<slug>` 기준)

```
docs/featN-<slug>/
├── README.md                          현재 최신 문서 지도
├── specs/
│   ├── ..._decision-log.md            확정·제안·열린 질문
│   ├── ..._data-need-ledger.md        데이터 필요 목록 (종결 상태)
│   ├── ..._api-catalog.md             API 카탈로그, 서비스키 목록
│   ├── ..._schema-*.md, ..._traceability.md
│   └── ..._prd.md                     기능별 PRD
├── evidence/ (+ raw/)                 조사 근거와 받은 원본
├── adr/                               설계 결정 기록
└── reports/YYYY-MM-DD_vX.Y_<slug>/
    ├── index.html                     시각화 리포트 (A 무엇을 만드나 → B 지금 어디까지 → C 상세 설계 → D 부록)
    └── README.md
```

리포트는 **핵심 아이디어 → 기능별 화면 지도 → 플로우 → 차별점 → MVP → 남은 API → 결정 → 데이터 필요 목록** 순서로 중요한 것부터 보여 줍니다. 처음 보는 사람이 A만 읽어도 무엇을 만드는지 알 수 있습니다.

### 리포트만 다시 만들고 싶을 때

문서를 고친 뒤 시각화만 새로 만들려면 `report.json`을 고치고 생성기를 다시 돌립니다.

```bash
# 데이터 검증 (어느 섹션의 어느 필드가 문제인지 알려 줌)
python3 docs/_skills/feature-docs-a-to-z/scripts/build_report.py report.json --validate-only

# 생성
python3 docs/_skills/feature-docs-a-to-z/scripts/build_report.py report.json \
  --out docs/featN-<slug>/reports/YYYY-MM-DD_vX.Y_<slug>/index.html
```

- `report.json`의 구조와 섹션 종류: [report-schema.md](feature-docs-a-to-z/references/report-schema.md)
- 모든 섹션을 쓰는 작은 예시(가상의 서비스): [report.example.json](feature-docs-a-to-z/assets/report.example.json). 이 파일로 생성기가 어떤 모양을 만드는지 먼저 볼 수 있습니다.
- 문서나 리포트를 추가·이름 변경하면 `python3 docs/_scripts/build_index.py`로 포털 목록을 갱신합니다 (`view.sh`는 자동 실행, `check_docs.py`가 오래된 목록을 경고).

### 알아 둘 것

- **grill-me 스킬이 필요합니다.** 전역으로 설치된 `grill-me`를 호출합니다. 설치되어 있지 않으면 같은 규칙(프론티어 질문, 추천 답, 사실은 직접 조사)으로 진행하고 그 사실을 알려 줍니다.
- **사실은 Claude가 조사하고 결정은 사용자가 합니다.** API 제공 여부는 포털 명세를 직접 읽어 확인하고, 확인하지 못한 것은 "미확인"으로 둡니다.
- 확정된 결정과 결정 대기(제안안)를 문서에서 구분하며, 사용자가 승인하지 않은 제안은 확정으로 쓰지 않습니다.
- 서비스키와 개인정보는 문서에 남기지 않습니다. 키가 필요한 호출은 사용자가 신청·승인한 뒤에만 합니다.
- 이 스킬은 **아직 평가를 돌리지 않았습니다.** 평가 질문은 [evals.json](feature-docs-a-to-z/evals/evals.json)에 있고, 처음 새 기능에 쓸 때 같은 질문으로 비교하세요. 생성기(`build_report.py`)는 예시 데이터로 렌더링까지 확인했습니다.

---

## 구성

```
_skills/
├── feature-docs-a-to-z/
│   ├── SKILL.md                         파이프라인 6단계, grill-me 사용, 점검
│   ├── references/grill-agenda.md       단계 1의 질문 의제와 추천 기본값
│   ├── references/pipeline.md           단계별 산출물 위치·템플릿 대응표
│   ├── references/report-schema.md      report.json 구조
│   ├── assets/report.css, report.js     리포트 스타일·스크립트 (Feature 1·2 리포트와 같은 모양)
│   ├── assets/report.example.json       예시 데이터
│   ├── scripts/build_report.py          report.json → 단일 HTML
│   └── evals/evals.json
├── feature-api-discovery/
│   ├── SKILL.md
│   ├── references/ambiguity-checklist.md, data-go-kr-notes.md
│   ├── assets/data-need-ledger.md
│   ├── scripts/fetch_portal_spec.py     포털 검색·명세·내장 Swagger 확인
│   └── evals/evals.json
└── docs-organizer/
    ├── SKILL.md
    ├── references/recipes.md
    ├── scripts/check_docs.py            구조·이름·머리말·링크·포털 목록·서비스키 점검
    ├── scripts/scaffold_feature.py      새 기능 폴더 생성
    └── evals/evals.json
```

## 스크립트 사용

```bash
# docs 구조 점검 (오류가 있으면 종료 코드 1)
python3 docs/_skills/docs-organizer/scripts/check_docs.py docs

# 새 기능 폴더
python3 docs/_skills/docs-organizer/scripts/scaffold_feature.py feat3-contract-schedule "Feature 3 · 계약 등록과 일정 관리"

# 포털에서 API 후보 찾기 / 명세 확인 (서비스키 불필요, --expect로 식별자 오인을 잡는다)
python3 docs/_skills/feature-api-discovery/scripts/fetch_portal_spec.py --search "마이홈 모집공고"
python3 docs/_skills/feature-api-discovery/scripts/fetch_portal_spec.py \
  --out docs/featN-<slug>/evidence/raw/YYYY-MM-DD_data-go-kr --expect 청년정책 15143273

# 리포트 보기
./docs/_scripts/view.sh            # 문서 포털 (목록 갱신 포함)
./docs/_scripts/a-to-z.sh feat3-<slug> "설명"   # 새 기능 문서화 시작
./docs/_scripts/view.sh latest     # 가장 최근 리포트
```

## Claude Code에서 자동으로 쓰이게 하려면

Claude Code는 `.claude/skills/<이름>/SKILL.md`를 읽습니다. 이 폴더의 스킬이 자동으로 호출되게 하려면 저장소 루트에서 연결합니다. 원본은 docs/에 하나만 두고 링크로 연결하는 방식입니다.

```bash
mkdir -p .claude/skills
ln -s ../../docs/_skills/feature-docs-a-to-z .claude/skills/feature-docs-a-to-z
ln -s ../../docs/_skills/feature-api-discovery .claude/skills/feature-api-discovery
ln -s ../../docs/_skills/docs-organizer .claude/skills/docs-organizer
```

연결하지 않아도 `SKILL.md`를 열어 따르거나, 요청할 때 "docs/_skills/<이름>/SKILL.md대로"라고 말하면 됩니다.

## 평가 기록 (iteration 1, 2026-11-30)

`feature-api-discovery`와 `docs-organizer`를 스킬이 있을 때와 없을 때 같은 질문으로 한 번씩 돌려 비교했습니다. 표본이 작아서(질문 2개 × 2) 통계가 아니라 방향을 보는 용도입니다. 정식 벤치마크, 평가 뷰어, description 트리거 최적화는 하지 않았습니다.

| 평가 | 스킬 있음 | 스킬 없음 | 차이 |
|---|---|---|---|
| feature-api-discovery: 마이홈 API 확정 (7개 기준) | 7/7 | 6/7 | 스킬 쪽만 데이터 필요 목록을 종결 상태로 정리하고 코드표까지 받아 광주 통합 코드 문제를 찾음. 시간·토큰 약 2배 (193초·115k vs 96초·79k) |
| docs-organizer: 조사 기록 추가·문서 동기화 (7개 기준) | 7/7 | 7/7 | 기준으로는 차이 없음. 사본에 규칙 문서와 템플릿이 있어 스킬 없이도 규칙을 따름 |

평가에서 배운 것 (스킬에 반영함):
- 두 실행 모두 포털 HTML에 **내장된 Swagger**에서 응답 필드를 얻었고, 처음 스킬 스크립트는 마크다운 판만 읽어 이를 놓쳤다 → 스크립트가 Swagger를 읽도록 수정, 포털 검색 모드(`--search`) 추가
- 버전 규칙이 "같은 날"로만 적혀 있어 두 실행이 다르게 해석했다 → "만든 날과 같은 날이고 공유 전이면 제자리, 아니면 새 버전"으로 명확히 함
- `docs-organizer`는 이 평가에서 변별력이 낮다. 규칙 문서가 사본에 있으면 스킬 없이도 되기 때문이다. 스킬의 실제 가치는 점검기(`check_docs.py`)와 새 기능 생성 스크립트에 있다

## 스킬을 고칠 때

- 문서 규칙이 바뀌면 `CONVENTIONS.md`, 해당 템플릿, `check_docs.py`를 같이 고칩니다. 스킬 본문에는 규칙을 복사하지 않습니다.
- 리포트 모양을 바꾸려면 `assets/report.css`와 `scripts/build_report.py`를 고칩니다. 현재 Feature 1·2 리포트와 모양이 어긋나지 않도록 먼저 예시 데이터로 생성해서 확인합니다.
- 평가 질문은 각 스킬의 `evals/evals.json`에 있습니다. 스킬을 고친 뒤 같은 질문으로 다시 돌려 비교합니다.
