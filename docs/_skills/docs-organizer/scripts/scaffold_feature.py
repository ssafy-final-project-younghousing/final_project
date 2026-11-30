#!/usr/bin/env python3
"""새 기능(모듈) 폴더를 규칙대로 만든다: featN-<slug>/ + README + 하위 폴더 5개와 색인 README.

사용: python3 scaffold_feature.py feat3-contract-schedule "Feature 3 · 계약 등록과 일정 관리" [--docs <docs 경로>]
통합 폴더도 같은 방식 (이름이 featA-featB-integration 형태).
이미 있는 파일은 덮어쓰지 않는다.
"""
import argparse
import datetime
import os
import re
import sys

SUBS = {
    "specs": ("스펙", "기능 정의, 결정 로그, API 카탈로그, 화면 정의서, 스키마. 파일 이름은 `YYYY-MM-DD_vX.Y_<slug>.md`."),
    "evidence": ("조사 근거", "날짜 고정 기록. 수정하지 않고 새 파일을 추가한다. 원본은 `raw/`에 둔다."),
    "references": ("참고 자료", "이 모듈에서만 쓰는 외부 문서·명세 링크."),
    "reports": ("리포트", "시점별 스냅샷. 버전 폴더(`YYYY-MM-DD_vX.Y_<slug>/`)로 보존한다."),
    "adr": ("설계 결정 기록", "ADR 번호는 모든 폴더에서 하나의 번호열을 쓴다. 전체 목록은 `docs/README.md`."),
}


def find_docs(start):
    p = os.path.abspath(start)
    while True:
        if os.path.exists(os.path.join(p, "docs", "CONVENTIONS.md")):
            return os.path.join(p, "docs")
        if os.path.basename(p) == "docs" and os.path.exists(os.path.join(p, "CONVENTIONS.md")):
            return p
        if os.path.dirname(p) == p:
            sys.exit("docs 폴더를 찾지 못했다 (--docs로 지정)")
        p = os.path.dirname(p)


def write_new(path, text):
    if os.path.exists(path):
        print("유지:", path)
        return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)
    print("생성:", path)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("slug")
    ap.add_argument("title")
    ap.add_argument("--docs")
    a = ap.parse_args()
    if not re.match(r"^feat\d[a-z0-9-]*$", a.slug):
        sys.exit("slug는 feat<번호>-<이름> 형태의 소문자 영문·하이픈이어야 한다")
    docs = a.docs or find_docs(".")
    today = datetime.date.today().isoformat()
    base = os.path.join(docs, a.slug)
    tpl = os.path.join(docs, "_templates", "feature-readme.md")
    if os.path.exists(tpl):
        with open(tpl, encoding="utf-8") as f:
            text = f.read().replace("# Feature N · <기능 이름>", "# " + a.title).replace("YYYY-MM-DD", today)
    else:
        text = "# %s\n\n| 항목 | 값 |\n|---|---|\n| 상태 | draft |\n| 작성일 | %s |\n| 갱신일 | %s |\n| 근거 | 없음 |\n" % (a.title, today, today)
    write_new(os.path.join(base, "README.md"), text)
    for sub, (name, desc) in SUBS.items():
        os.makedirs(os.path.join(base, sub), exist_ok=True)
        write_new(os.path.join(base, sub, "README.md"),
                  "# %s %s\n\n%s\n\n| 날짜 · 번호 | 파일 | 내용 |\n|---|---|---|\n| - | (아직 없음) | |\n" % (a.title, name, desc))
    print("\n다음 할 일: docs/README.md의 구조·바로가기 표에 %s를 추가하고, python3 check_docs.py로 점검한다." % a.slug)


if __name__ == "__main__":
    main()
