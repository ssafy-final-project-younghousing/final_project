# docs-organizer 레시피

각 레시피는 "무엇을 하나 → 어떻게 확인하나" 순서다. 경로의 `<기능>`은 `feat1-market-expense` 같은 모듈 폴더다.

## 1. 조사 기록(evidence) 추가

1. `docs/_templates/evidence-note.md`를 `<기능>/evidence/YYYY-MM-DD_<slug>.md`로 복사한다. 날짜는 조사한 날이다.
2. 방법, 등급(A/B/C), 범위, 용도를 채운다. 질의·대상별로 관찰과 출처 링크를 표로 적는다.
3. 받은 원본(포털 페이지, 샘플 응답)이 있으면 `<기능>/evidence/raw/YYYY-MM-DD_<slug>/`에 그대로 저장한다. 키와 개인정보가 없는지 확인한다.
4. `<기능>/evidence/README.md` 표에 한 줄 추가한다.
5. 이 조사가 기존 기록의 내용을 뒤집으면 기존 파일 맨 위에 `> **정정 (YYYY-MM-DD):** ... 새 기록 링크` 배너만 넣는다. 본문은 건드리지 않는다.
6. 이 조사로 스펙(API 카탈로그, 결정 로그의 열린 질문 등)이 달라지면 그 문서도 갱신하고 변경 기록 표에 한 줄 남긴다.

## 2. 스펙·리포트 새 버전

1. 문서를 만든 날과 같은 날이고 팀에 공유하기 전인지 판단한다. 그렇다면 갱신일만 바꾸고 변경 기록 표에 줄을 추가한다.
2. 다른 날이거나 이미 공유했다면 새 파일 `YYYY-MM-DD_v<다음>_<slug>.md`를 만든다. 내용은 이전 파일을 복사해 고친다.
3. 이전 파일의 상태를 `superseded`로 바꾼다.
4. 폴더 `README.md` 문서 지도의 "최신" 칸 링크를 새 파일로 바꾼다. 리포트는 `reports/README.md` 표와 마지막에 `python3 docs/_scripts/build_index.py`로 포털 목록(`resources/manifest.json`)도 갱신한다.
5. 이 파일을 가리키던 다른 문서의 링크가 최신을 가리켜야 하는지 확인한다 (과거 시점을 인용하는 링크는 그대로 둔다).
6. `check_docs.py`로 구버전이 `superseded`인지 확인한다.

## 3. ADR 추가

1. `docs/README.md`의 ADR 전체 목록에서 마지막 번호를 확인하고 다음 번호를 쓴다.
2. `docs/_templates/adr.md`를 `<기능>/adr/NNNN-<slug>.md`로 복사한다. 두 기능에 걸치면 integration 폴더에 둔다.
3. 맥락, 선택지(2~3개), 결정, 결과, 재검토 조건, 검증을 채운다. 재검토 조건은 측정 가능하게 쓴다.
4. 해당 폴더 `adr/README.md`와 `docs/README.md` ADR 전체 목록에 추가한다.
5. 기존 ADR을 대체한다면 기존 ADR 상태를 `superseded`로 바꾸고 "대체: ADR-NNNN"을 적는다.

## 4. 새 기능(모듈) 폴더

1. `python3 docs/_skills/docs-organizer/scripts/scaffold_feature.py feat3-<slug> "Feature 3 · <이름>"` 실행. README와 하위 폴더 5개, 색인 README가 생긴다.
2. 두 기능 이상이 만나면 `featA-featB-integration` 이름으로 같은 방식으로 만든다.
3. `docs/README.md`의 구조 트리와 바로가기 표에 추가한다.
4. 기능 README의 범위, 우선순위, 열린 질문을 채운다. 첫 문서는 보통 결정 로그(`spec-decision-log`)다.
5. `check_docs.py`로 확인한다.

## 5. 구조 점검 후 정리

1. `check_docs.py docs`를 실행하고 오류부터 고친다.
   - 이름 규칙 위반: 파일을 규칙대로 바꾸고 링크를 같이 고친다.
   - 머리말 누락: 템플릿의 머리말 표를 추가한다. 작성일을 모르면 파일 수정일(`git log`)을 근거로 쓰고 추정했다고 적는다.
   - 끊어진 링크: 대상 파일을 찾아 상대 경로를 고친다. 대상이 없어졌다면 링크를 지우지 말고 사용자에게 알린다.
2. 경고(고아 문서, 구버전)를 처리한다. 고아 문서는 폴더 README 문서 지도에 링크를 추가한다.
3. 같은 정보가 두 문서에 있으면 하나를 원본으로 정하고 다른 쪽은 링크로 바꾼다. 어긋난 숫자는 근거(evidence)가 있는 쪽을 따른다.
4. 다시 점검해 오류 0을 확인하고, 옮기거나 지운 것이 있으면 목록으로 보고한다.

## 6. 규칙 자체를 바꿔야 할 때

- `CONVENTIONS.md`와 해당 템플릿, `check_docs.py`를 한 번에 같이 고친다. 셋이 어긋나면 점검기가 정상 문서를 오류로 잡거나 나쁜 문서를 통과시킨다.
- 바꾼 뒤 기존 문서 전체에 `check_docs.py`를 돌려 영향을 확인한다.
