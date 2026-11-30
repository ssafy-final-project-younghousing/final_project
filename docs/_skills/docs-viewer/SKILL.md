---
name: docs-viewer
description: 프로젝트 문서 포털이나 설계 리포트(HTML)를 브라우저로 열어 주는 스킬. "문서 보여줘", "리포트 열어줘", "feat1·2 설계 리포트 보고 싶어", "문서 사이트 띄워줘", "docs 웹으로 보고 싶어", "view.sh 실행해줘"처럼 사용자가 docs의 HTML 리포트나 md 문서를 웹 화면으로 보려 할 때 반드시 사용한다. 사용자가 터미널 명령을 몰라도 대신 실행해 주는 것이 목적이다.
---

# docs-viewer

사용자는 터미널 명령을 모를 수 있다. 명령을 알려 주지 말고 **대신 실행**하고, 결과만 쉬운 말로 알려 준다.

## 하는 일

1. 저장소 루트(`docs/`가 있는 폴더)에서 실행한다. `docs/_scripts/view.sh`가 없으면 "문서 도구가 들어 있는 브랜치를 먼저 받아야 해요(`git checkout feature/feat1-2-api-research-docs` 또는 master 최신화)"라고 알려 주고 멈춘다.
2. 사용자의 요청에 맞게 고른다.

| 사용자가 원하는 것 | 실행 |
|---|---|
| 문서 전체, 기능별 문서 | `./docs/_scripts/view.sh` |
| 가장 최근 설계 리포트 | `./docs/_scripts/view.sh latest` |
| 특정 리포트 | `./docs/_scripts/view.sh <docs 기준 경로>` |

3. view.sh는 종료될 때까지 계속 도는 서버이므로 **백그라운드로 실행**한다 (Bash의 `run_in_background`). 브라우저는 스크립트가 자동으로 연다.
4. 사용자에게 알린다: 브라우저가 열렸다는 것, 화면에서 누를 곳(리포트 카드 / 기능별 문서), 끝내고 싶으면 "문서 서버 꺼줘"라고 말하면 된다는 것.
5. 사용자가 끄고 싶다고 하면 백그라운드 작업을 중지한다.

## 안 열릴 때

- `python3`가 없다는 오류: 설치가 필요하다고 알려 준다 (Python 3).
- 브라우저가 안 열리면 출력된 주소(`http://localhost:포트/...`)를 사용자에게 전해 준다.
- Windows 등 bash가 없는 환경: `python3 docs/_scripts/build_index.py && python3 -m http.server 8000 --directory docs`를 실행하고 `http://localhost:8000/resources/index.html`을 안내한다.
- 인터넷이 없으면 폰트와 다이어그램이 깨질 수 있다고 알린다.

## 하지 않는 것

- 문서 내용을 수정하거나 커밋·푸시하지 않는다. 보여 주기만 한다.
