# 문서 스킬

docs/를 규칙대로 정리하고, 기획 단계에서 API·데이터를 모호함 없이 확정하기 위한 스킬 모음입니다. 규칙의 원본은 [CONVENTIONS.md](../CONVENTIONS.md)와 [_templates/](../_templates/README.md)이고, 스킬은 그 규칙을 따라 작업하는 절차를 담습니다.

| 스킬 | 언제 쓰나 | 핵심 |
|---|---|---|
| [docs-organizer](docs-organizer/SKILL.md) | 문서 추가·이동·갱신, 새 버전, ADR, 새 기능 폴더, README 문서 지도 맞추기, 구조 점검 | 요청을 폴더·템플릿으로 분류 → 작성 → 색인 갱신 → `check_docs.py`로 점검 |
| [feature-api-discovery](feature-api-discovery/SKILL.md) | 스키마·ERD·화면 정의서 전에 기능이 쓸 API와 데이터를 확정 | 데이터 필요 목록 → 후보 → 포털 명세 직접 확인 → 모든 항목을 4개 종결 상태로 |

## 구성

```
_skills/
├── docs-organizer/
│   ├── SKILL.md
│   ├── references/recipes.md          단계별 레시피
│   ├── scripts/check_docs.py          구조·이름·머리말·링크·서비스키 점검
│   ├── scripts/scaffold_feature.py    새 기능 폴더 생성
│   └── evals/evals.json
└── feature-api-discovery/
    ├── SKILL.md
    ├── references/ambiguity-checklist.md   모호함 제거 점검표
    ├── references/data-go-kr-notes.md      포털 동작과 함정
    ├── assets/data-need-ledger.md          데이터 필요 목록 템플릿
    ├── scripts/fetch_portal_spec.py        포털 명세 내려받기·요약·식별자 대조
    └── evals/evals.json
```

## 스크립트 사용

```bash
# docs 구조 점검 (오류가 있으면 종료 코드 1)
python3 docs/_skills/docs-organizer/scripts/check_docs.py docs

# 새 기능 폴더
python3 docs/_skills/docs-organizer/scripts/scaffold_feature.py feat3-contract-schedule "Feature 3 · 계약 등록과 일정 관리"

# 포털 API 명세 확인 (서비스키 불필요). --expect로 식별자 오인을 잡는다
python3 docs/_skills/feature-api-discovery/scripts/fetch_portal_spec.py \
  --out docs/feat2-housing-support/evidence/raw/2026-11-30_data-go-kr --expect 청년정책 15143273
```

## Claude Code에서 자동으로 쓰이게 하려면

Claude Code는 `.claude/skills/<이름>/SKILL.md`를 읽습니다. 이 폴더의 스킬이 자동으로 호출되게 하려면 저장소 루트에서 연결합니다. 원본은 docs/에 하나만 두고 링크로 연결하는 방식입니다.

```bash
mkdir -p .claude/skills
ln -s ../../docs/_skills/docs-organizer .claude/skills/docs-organizer
ln -s ../../docs/_skills/feature-api-discovery .claude/skills/feature-api-discovery
```

연결하지 않아도 `SKILL.md`를 열어 따르거나, 요청할 때 "docs/_skills/<이름>/SKILL.md대로"라고 말하면 됩니다.

## 평가 기록 (iteration 1, 2026-11-30)

스킬이 있을 때와 없을 때를 같은 질문으로 한 번씩 돌려 비교했습니다. 표본이 작아서(질문 2개 × 2) 통계가 아니라 방향을 보는 용도입니다. 정식 벤치마크, 평가 뷰어, description 트리거 최적화는 하지 않았습니다.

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
- 평가 질문은 각 스킬의 `evals/evals.json`에 있습니다. 스킬을 고친 뒤 같은 질문으로 다시 돌려 비교합니다.
