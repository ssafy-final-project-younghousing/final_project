# report.json 구조

`scripts/build_report.py`가 읽는 데이터 파일입니다. 예시는 `assets/report.example.json`(가상의 서비스, 모든 섹션 종류 포함)입니다. 모르는 값은 지어내지 말고 "확인 필요"처럼 드러내서 적습니다.

텍스트 필드에서는 `**굵게**`, `` `코드` ``, `[글자](링크)`만 쓸 수 있고 나머지 HTML은 이스케이프됩니다. 줄바꿈은 `\n`입니다. 원문 HTML은 `html` 섹션만 허용합니다.

## 최상위

```json
{
  "meta":    { "title": "", "nav_title": "", "html_title": "", "description": "", "footer": "작성일 · 상태" },
  "hero":    { "eyebrow": "", "headline": ["첫 줄", "[[강조할 줄]]", "셋째 줄"], "lead": "", "stats": [{"num": "8", "label": "지원 지역<br>설명"}] },
  "features": [ { "id": "F1-1", "name": "지역 지도 탐색", "pri": "P0", "screens": { "S2": "p", "S3": "s" } } ],
  "sources": [ "[이름](링크)" ],
  "parts":   [ { "title": "무엇을 만드나", "desc": "", "ref": false, "sections": [ ... ] } ]
}
```

- `features`는 화면 지도·상세 섹션이 공유하는 기능 목록입니다. `screens`는 화면 ID → `"p"`(주 화면) 또는 `"s"`(보조). 화면 없이 도는 기능은 `"시스템": "p"`.
- `parts`는 위에서 아래 순서의 큰 묶음입니다. **중요한 순서**대로 두세요(권장: A 무엇을 만드나, B 지금 어디까지, C 상세 설계 `ref: true`, D 부록 `ref: true`). 묶음 이름과 섹션 이름은 자동으로 상단 내비와 "전체 목차"가 됩니다.

## 섹션 공통 필드

| 필드 | 설명 |
|---|---|
| `id` | 앵커 id. 리포트 안에서 유일 |
| `type` | 아래 종류 중 하나 |
| `eyebrow` | 제목 위 작은 글자. 앞에 `A1 ·` 같은 번호가 자동으로 붙음 |
| `nav` | 전체 목차에 표시할 짧은 이름 |
| `title`, `lead` | 큰 제목(`\n` 줄바꿈)과 설명 |
| `alt`, `dark` | 배경 변주(옅은 회색 / 어두운 장면) |

## 섹션 종류

| type | 용도 | 필드 |
|---|---|---|
| `summary` | 한눈에 보기 | `ideas[{title, body, where[]}]`, `cards[{kicker, title, steps[]}]`, `note` |
| `screenmap` | 화면 지도(미니 와이어프레임 카드 + 기능×화면 표) | `screens[{id, name, pri, sub, mini, features[]}]`, `system[]`(화면 없는 기능 ID). `mini`: `form` `map` `compare` `cards` `detail` `search` |
| `screen-detail` | 기능·화면·컴포넌트·유스케이스 3방향 탭 | `usecases{UC-01: 이름}`, `scenarios[{id, name, desc, usecases[]}]`, `feature_use[{id, uses[{screen, components[], how}], usecases[]}]`, `screens[{id, name, pri, sub, components[], features[], usecases[], scenarios[], wide}]`, `components[{name, screens[], how, features[], usecases[]}]` |
| `screens` | 화면 목록 카드 행 | `items[{id, name, badges[], what, components[], data}]` |
| `diagram` | Mermaid 다이어그램(플로우, 구조, ERD) | `blocks[{title, mermaid, caption}]` |
| `diff` | 차별점 | `ideas[{title, body}]`, `table{columns, rows}`(첫 칸이 `**`로 시작하는 행은 강조), `note` |
| `mvp` | 우선순위 | `p0[]`, `p1[]`, `p2[]`, `spikes[{id, what, impact}]` |
| `todo` | 아직 파악해야 할 API | `rows[{pri(높음·중간·낮음), target, source, need, known, next}]` |
| `decisions` | 결정 현황 | `confirmed[{id, topic, text}]`, `pending[{topic, proposal, reason}]` |
| `ledger` | 데이터 필요 목록 | `items[{id, group, data, status(A/Q/ALT/U), evidence, plan}]`, `keys[[서비스, 식별자, 키 종류, 한도, 쓰는 곳]]` — 종결 상태별 개수와 막힌 항목은 **자동 계산** |
| `usecases` | 유스케이스 아코디언 | `items[{id, name, pri, actor, data, flow[], alt[]}]` |
| `matrix` | 일반 매트릭스(점 또는 R/W) | `corner`, `cols[]`, `rows[{label, cells[]}]` (`p`/`s` 점, 그 외 문자열은 R/W 칩) |
| `cards` | 카드 묶음 | `cols`(2·3·4), `cards[{kicker, title, body | list[]}]` |
| `table` | 일반 표 | `columns[]`, `rows[[]]`, `widths[]`, `note` |
| `html` | 원문 HTML | `html` |

## ledger 상태 값

| 값 | 의미 |
|---|---|
| `A` | 제공-A: 공식 명세로 필드를 확인했고 쓰는 데 문제없음 |
| `Q` | 제공-?: 필드는 있으나 값의 형식·건수가 미확인 |
| `ALT` | 미제공→대안: API가 안 줘서 사용자 입력·내부 계산·기능 축소로 대체 |
| `U` | 미확인: 소스를 못 찾았거나 결정이 필요 |

## 만들기

```bash
python3 docs/_skills/feature-docs-a-to-z/scripts/build_report.py report.json --validate-only
python3 docs/_skills/feature-docs-a-to-z/scripts/build_report.py report.json --out docs/<기능>/reports/YYYY-MM-DD_vX.Y_<slug>/index.html
```

데이터가 잘못되면 어떤 섹션의 어떤 필드가 문제인지 알려 주고 멈춥니다. 결과 HTML은 폰트와 Mermaid만 인터넷에서 받고, 나머지는 한 파일에 들어 있습니다.
