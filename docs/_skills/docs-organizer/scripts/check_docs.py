#!/usr/bin/env python3
"""docs/ 구조·이름·머리말·링크를 CONVENTIONS.md 기준으로 점검한다.

사용: python3 check_docs.py [docs 경로]    (기본: 현재 위치에서 위로 올라가며 docs 폴더 탐색)
종료 코드: 오류가 있으면 1, 경고만 있으면 0.
오류: 끊어진 링크, 필수 하위 폴더 누락, 파일 이름 규칙 위반, 종류별 필수 머리말 누락/잘못된 상태, 서비스키로 보이는 문자열
경고: 폴더 README에서 링크되지 않은 문서(고아), 같은 slug의 구버전이 superseded가 아님, 포털 목록(resources/manifest.json)이 최신이 아님
"""
import os
import re
import sys
from html.parser import HTMLParser

CANONICAL_SUBS = ["reasoning", "evidence", "experience", "contracts", "quality", "delivery", "references"]
LEGACY_SUBS = ["specs", "evidence", "references", "reports", "adr"]
STATUS = {"draft", "review", "agreed", "superseded", "accepted"}
SPEC_RE = re.compile(r"^\d{4}-\d{2}-\d{2}_v\d+\.\d+_[a-z0-9][a-z0-9-]*\.md$")
EVID_RE = re.compile(r"^\d{4}-\d{2}-\d{2}_[a-z0-9][a-z0-9-]*\.md$")
ADR_RE = re.compile(r"^\d{4}-[a-z0-9][a-z0-9-]*\.md$")
REPORT_RE = re.compile(r"^\d{4}-\d{2}-\d{2}_v\d+\.\d+_[a-z0-9][a-z0-9-]*$")
KEY_RE = re.compile(r"(?i)(servicekey|service_key|authkey|apikey)\s*[=:]\s*[A-Za-z0-9%+/=_-]{24,}")
LINK_RE = re.compile(r"\]\(([^)#:\s]+?)(?:#[^)]*)?\)|href=\"([^\"#:]+?)(?:#[^\"]*)?\"")


class HtmlLinks(HTMLParser):
    def __init__(self):
        super().__init__()
        self.links = []

    def handle_starttag(self, tag, attrs):
        if tag in {"a", "link"}:
            self.links.extend(value for key, value in attrs if key == "href" and value)


def find_docs(start):
    p = os.path.abspath(start)
    while True:
        if os.path.basename(p) == "docs" and os.path.exists(os.path.join(p, "CONVENTIONS.md")):
            return p
        cand = os.path.join(p, "docs")
        if os.path.exists(os.path.join(cand, "CONVENTIONS.md")):
            return cand
        if os.path.dirname(p) == p:
            sys.exit("docs 폴더(CONVENTIONS.md 포함)를 찾지 못했다")
        p = os.path.dirname(p)


def read(p):
    with open(p, encoding="utf-8") as f:
        return f.read()


def header_field(text, key):
    m = re.search(r"^\|\s*%s\s*\|\s*(.+?)\s*\|\s*$" % re.escape(key), text, re.M)
    return m.group(1) if m else None


def module_entries(root):
    domains = os.path.join(root, "domains")
    found = []
    if os.path.isdir(domains):
        for domain in sorted(os.listdir(domains)):
            feature_root = os.path.join(domains, domain, "features")
            if not os.path.isdir(feature_root):
                continue
            for slug in sorted(os.listdir(feature_root)):
                base = os.path.join(feature_root, slug)
                if os.path.isdir(base) and os.path.exists(os.path.join(base, "README.md")):
                    found.append((slug, base, CANONICAL_SUBS))
    if found:
        return found
    return [(d, os.path.join(root, d), LEGACY_SUBS) for d in sorted(os.listdir(root))
            if os.path.isdir(os.path.join(root, d)) and re.match(r"^feat\d", d)]


def main():
    root = find_docs(sys.argv[1] if len(sys.argv) > 1 else ".")
    errors, warns = [], []
    entries = module_entries(root)
    modules = [m for m, _, _ in entries]

    for m, base, subs in entries:
        if not os.path.exists(os.path.join(base, "README.md")):
            errors.append("%s: README.md 없음" % m)
        for s in subs:
            if not os.path.isdir(os.path.join(base, s)):
                errors.append("%s: 하위 폴더 %s/ 없음" % (m, s))
        readme_text = read(os.path.join(base, "README.md")) if os.path.exists(os.path.join(base, "README.md")) else ""
        sub_readmes = ""
        for s in subs:
            rp = os.path.join(base, s, "README.md")
            if os.path.exists(rp):
                sub_readmes += read(rp)
        linked_text = readme_text + sub_readmes

        # 구 구조의 이름·머리말·고아 점검. 활성 패키지는 전용 validator가 검사한다.
        if subs == LEGACY_SUBS:
          for sub, rx in (("specs", SPEC_RE), ("evidence", EVID_RE), ("adr", ADR_RE)):
            d = os.path.join(base, sub)
            if not os.path.isdir(d):
                continue
            for f in sorted(os.listdir(d)):
                fp = os.path.join(d, f)
                if os.path.isdir(fp) or f == "README.md":
                    continue
                rel = os.path.relpath(fp, root)
                if not rx.match(f):
                    errors.append("%s: 이름 규칙 위반 (%s)" % (rel, rx.pattern))
                    continue
                t = read(fp)
                if sub == "evidence":
                    if header_field(t, "방법") is None:
                        errors.append("%s: evidence 머리말에 '방법'이 없음" % rel)
                    if header_field(t, "최고 등급") is None and header_field(t, "등급") is None:
                        errors.append("%s: evidence 머리말에 '등급'이 없음" % rel)
                else:
                    need = ["상태", "작성일"] + (["갱신일", "버전"] if sub == "specs" else [])
                    for k in need:
                        if header_field(t, k) is None:
                            errors.append("%s: 머리말에 %s 없음" % (rel, k))
                    st = header_field(t, "상태")
                    if st is not None:
                        word = re.split(r"[\s(]", st.strip("` "))[0].strip("`")
                        if word not in STATUS:
                            errors.append("%s: 상태 값이 올바르지 않음 → %s" % (rel, st))
                if f not in linked_text and f not in read(os.path.join(root, "README.md")):
                    warns.append("%s: 폴더 README의 문서 지도에서 링크되지 않음 (고아)" % rel)
          # reports 폴더 이름
          d = os.path.join(base, "reports")
          if os.path.isdir(d):
              for f in sorted(os.listdir(d)):
                  if os.path.isdir(os.path.join(d, f)) and not REPORT_RE.match(f):
                      errors.append("%s/reports/%s: 폴더 이름 규칙 위반 (YYYY-MM-DD_vX.Y_slug)" % (m, f))

          # 같은 slug의 구버전이 superseded인지
          d = os.path.join(base, "specs")
          if os.path.isdir(d):
              groups = {}
              for f in os.listdir(d):
                  mm = re.match(r"^(\d{4}-\d{2}-\d{2})_v(\d+)\.(\d+)_(.+)\.md$", f)
                  if mm:
                      groups.setdefault(mm.group(4), []).append((int(mm.group(2)), int(mm.group(3)), f))
              for slug, items in groups.items():
                  items.sort()
                  for it in items[:-1]:
                      st = header_field(read(os.path.join(d, it[2])), "상태") or ""
                      if "superseded" not in st:
                          warns.append("%s/specs/%s: 더 새 버전이 있는데 superseded가 아님" % (m, it[2]))

    # 문서 포털 목록(resources/manifest.json)이 현재 폴더 상태와 같은지
    mpath = os.path.join(root, "resources", "manifest.json")
    bi = os.path.join(root, "_scripts", "build_index.py")
    if os.path.exists(bi):
        import subprocess, tempfile, shutil
        tmp = tempfile.mkdtemp()
        try:
            shutil.copytree(root, os.path.join(tmp, "d"), ignore=shutil.ignore_patterns(".git", "node_modules"))
            subprocess.run([sys.executable, "-I", bi, os.path.join(tmp, "d")], capture_output=True)
            fresh = read(os.path.join(tmp, "d", "resources", "manifest.json"))
        except Exception:
            fresh = None
        finally:
            shutil.rmtree(tmp, ignore_errors=True)
        cur = read(mpath) if os.path.exists(mpath) else ""
        if fresh is not None and fresh != cur:
            warns.append("docs/resources/manifest.json이 최신이 아님: python3 docs/_scripts/build_index.py 실행")

    # 전체 파일: 링크, 비밀 문자열
    for dp, dn, fn in os.walk(root):
        if "_legacy" in dp.split(os.sep):
            continue
        if "_templates" in dp.split(os.sep) or "node_modules" in dp:
            continue
        for f in fn:
            if not f.endswith((".md", ".html")):
                continue
            if dp == os.path.join(root, "resources") or f == "prd.html":
                continue  # 포털·뷰어는 목록을 스크립트로 그려서 정적 링크 점검 대상이 아님
            fp = os.path.join(dp, f)
            rel = os.path.relpath(fp, root)
            t = read(fp)
            if KEY_RE.search(t):
                errors.append("%s: 서비스키로 보이는 문자열이 있음 (삭제 필요)" % rel)
            if "/raw/" in fp.replace(os.sep, "/"):
                continue  # 받은 원본은 링크를 검사하지 않는다
            scan = t
            if f.endswith(".md"):  # 코드 블록·인라인 코드 속 예시는 링크로 보지 않는다
                scan = re.sub(r"```.*?```", "", scan, flags=re.S)
                scan = re.sub(r"`[^`\n]*`", "", scan)
            if f.endswith(".html"):
                parser = HtmlLinks()
                parser.feed(scan)
                links = parser.links
            else:
                links = [a or b for a, b in LINK_RE.findall(scan)]
            for l in links:
                l = l.split("#", 1)[0].split("?", 1)[0]
                if not l or l.startswith(("http", "mailto")):
                    continue
                if not os.path.exists(os.path.normpath(os.path.join(os.path.dirname(fp), l))):
                    errors.append("%s: 끊어진 링크 → %s" % (rel, l))

    for w in warns:
        print("경고:", w)
    for e in errors:
        print("오류:", e)
    print("\n점검 완료: 모듈 %d개, 오류 %d, 경고 %d" % (len(modules), len(errors), len(warns)))
    sys.exit(1 if errors else 0)


if __name__ == "__main__":
    main()
