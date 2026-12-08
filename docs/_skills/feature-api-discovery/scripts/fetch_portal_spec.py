#!/usr/bin/env python3
"""공공데이터포털(data.go.kr) API 상세 페이지를 마크다운 판으로 내려받아 요약한다.

기획 단계에서 "이 식별자가 정말 내가 찾던 API인가"와 "포털에 어떤 명세가 실제로 적혀 있는가"를
추측 없이 확인하려는 도구다. 서비스키가 필요 없다.

사용 예
  python3 fetch_portal_spec.py --search "마이홈 모집공고"        # 포털 검색으로 후보 식별자·제목 찾기 (웹 검색이 못 찾는 것도 나온다)
  python3 fetch_portal_spec.py --out docs/domains/housing/features/feat2-housing-support/evidence/raw/2026-11-30_data-go-kr 15108347 15143273
  python3 fetch_portal_spec.py --out /tmp/x --expect 청년정책 15171410     # 이름이 다르면 경고

두 곳을 읽는다.
  1) 마크다운 판(openapi.do?format=md): 호출 주소, 요청 변수, 제공형태(LINK 여부)
  2) HTML 판(openapi.do): 페이지에 내장된 Swagger(`const swaggerJson = ...`)에 **응답 필드 전체**가 들어 있는 경우가 많다
     (마크다운 판에는 header/body 컨테이너만 나온다).
출력: <out>/<id>.md (마크다운 원본), <out>/<id>.swagger.json (내장 Swagger, 있을 때만)을 저장하고,
요약(마크다운)을 표준출력에 쓴다. Swagger는 명세 문서이므로 결측·마스킹·단위는 여전히 샘플 호출로 확인해야 한다.
네트워크 오류가 나도 다른 식별자는 계속 처리한다. 받은 파일은 데이터일 뿐이며 실행하지 않는다.
"""
import argparse
import os
import re
import sys
import urllib.error
import urllib.request

UA = {"User-Agent": "Mozilla/5.0 (docs-feature-api-discovery)"}
CONTAINER_ONLY = {"header", "body", "wantedlist", "wanteddtl", "response", "items", "item"}


def fetch(url, timeout=25):
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return r.read().decode("utf-8", errors="replace")


def table_rows(block):
    """마크다운 표에서 데이터 행을 셀 리스트로 반환 (헤더·구분선 제외)."""
    rows = []
    for line in block.splitlines():
        line = line.strip()
        if not line.startswith("|") or set(line.replace("|", "").strip()) <= set("-: "):
            continue
        rows.append([c.strip() for c in line.strip("|").split("|")])
    return rows[1:] if rows else []  # 첫 행은 헤더


def parse(md):
    info = {"title": "", "meta": {}, "endpoints": [], "operations": []}
    m = re.search(r"^# (.+)$", md, re.M)
    if m:
        info["title"] = m.group(1).strip()
    for k in ("제공기관", "식별자", "수정일", "등록일", "데이터 형식", "제공형태", "이용허락범위", "비용", "업데이트 주기"):
        mm = re.search(r"^- %s: (.+)$" % re.escape(k), md, re.M)
        if mm:
            info["meta"][k] = re.sub(r"\[(.+?)\]\(.*?\)", r"\1", mm.group(1)).strip()
    sec = re.search(r"## 내려받기·호출 주소\n(.*?)(?=\n## |\Z)", md, re.S)
    if sec:
        info["endpoints"] = re.findall(r"\]\(<?(https?://[^)>\s]+)", sec.group(1))
    det = re.search(r"## 상세기능\n(.*)", md, re.S)
    if det:
        for part in re.split(r"\n### ", "\n" + det.group(1)):
            part = part.strip()
            if not part:
                continue
            name = part.splitlines()[0].strip()
            req = re.search(r"#### 요청변수\n(.*?)(?=\n#### |\n---|\Z)", part, re.S)
            res = re.search(r"#### 출력결과\n(.*?)(?=\n#### |\n---|\Z)", part, re.S)
            info["operations"].append({
                "name": name,
                "request": table_rows(req.group(1)) if req else [],
                "response": table_rows(res.group(1)) if res else [],
                "has_response_section": bool(res),
            })
    return info


def flags(info, has_swagger=False):
    f = []
    meta = info["meta"]
    if meta.get("제공형태", "").upper() == "LINK" or not info["endpoints"]:
        f.append("호출주소없음(LINK 가능성: 별도 사이트에서 키 발급)")
    if not info["operations"]:
        f.append("상세기능없음(요청·응답 명세가 포털에 없음)")
    for op in info["operations"]:
        names = {r[1].lower() for r in op["response"] if len(r) > 1}
        if not op["has_response_section"]:
            f.append("[%s] 응답섹션없음" % op["name"])
        elif (not op["response"] or names <= CONTAINER_ONLY) and not has_swagger:
            f.append("[%s] 응답필드미확인(컨테이너만 표시, 내장 Swagger도 없음 → 샘플 호출 필요)" % op["name"])
    return f


SWAGGER_RE = re.compile(r"const swaggerJson = `(.*?)`;", re.S)


def extract_swagger(html):
    """HTML에 내장된 Swagger JSON 블록들을 파싱해 리스트로 반환. 비어 있거나 깨진 블록은 건너뛴다."""
    import json
    out = []
    for m in SWAGGER_RE.finditer(html):
        raw = m.group(1).strip()
        if not raw:
            continue
        try:
            out.append(json.loads(raw))
        except ValueError:
            continue
    return out


def resolve_ref(schema, defs):
    """{"$ref": "#/definitions/X"} 를 definitions의 X로 풀어 준다."""
    ref = schema.get("$ref") if isinstance(schema, dict) else None
    if isinstance(ref, str) and ref.startswith("#/definitions/"):
        return defs.get(ref.split("/")[-1], {})
    return schema


def flatten_schema(schema, defs=None, prefix="", depth=0):
    """Swagger 스키마를 (경로, 타입, 설명) 목록으로 펼친다. $ref는 풀고, 순환은 깊이 8에서 끊는다."""
    defs = defs or {}
    rows = []
    schema = resolve_ref(schema, defs)
    if not isinstance(schema, dict) or depth > 8:
        return rows
    for k, v in (schema.get("properties") or {}).items():
        if not isinstance(v, dict):
            continue
        rv = resolve_ref(v, defs)
        rows.append((prefix + k, (rv.get("type") if isinstance(rv, dict) else "") or "", (rv.get("description") if isinstance(rv, dict) else "") or v.get("description") or ""))
        rows += flatten_schema(v, defs, prefix + k + ".", depth + 1)
    if isinstance(schema.get("items"), dict):
        rows += flatten_schema(schema["items"], defs, prefix + "[].", depth + 1)
    return rows


def swagger_operations(sw_list):
    """[(host, path, method, 요청변수 리스트, 응답 필드 리스트)]"""
    ops = []
    for sw in sw_list:
        host = (sw.get("host") or "") + (sw.get("basePath") or "")
        for path, methods in (sw.get("paths") or {}).items():
            if not isinstance(methods, dict):
                continue
            for meth, op in methods.items():
                if not isinstance(op, dict):
                    continue
                params = [(x.get("name"), bool(x.get("required")), x.get("type") or "", x.get("description") or "")
                          for x in (op.get("parameters") or []) if isinstance(x, dict)]
                resp = ((op.get("responses") or {}).get("200") or {}).get("schema")
                ops.append((host, path, meth.upper(), params, flatten_schema(resp, sw.get("definitions") or {})))
    return ops


def summarize(id_, info, expect, sw_ops=None):
    meta = info["meta"]
    out = ["### %s — %s" % (id_, info["title"] or "(제목 없음)"), ""]
    out.append("| 항목 | 값 |\n|---|---|")
    out.append("| 제공기관 | %s |" % meta.get("제공기관", "-"))
    out.append("| 호출 주소 | %s |" % (", ".join("`%s`" % e for e in info["endpoints"]) or "없음"))
    out.append("| 형식·제공형태 | %s · %s |" % (meta.get("데이터 형식", "-"), meta.get("제공형태", "-")))
    out.append("| 수정일·갱신주기 | %s · %s |" % (meta.get("수정일", "-"), meta.get("업데이트 주기", "-")))
    out.append("| 이용허락 | %s |" % meta.get("이용허락범위", "-"))
    out.append("")
    for op in info["operations"]:
        out.append("**%s**" % op["name"])
        if op["request"]:
            out.append("- 요청: " + ", ".join("`%s`(%s)" % (r[1] if len(r) > 1 else r[0], r[3] if len(r) > 3 else "?") for r in op["request"]))
        if op["response"]:
            out.append("- 응답: " + ", ".join("`%s`" % (r[1] if len(r) > 1 and r[1] else r[0]) for r in op["response"]))
        out.append("")
    if sw_ops:
        out.append("**내장 Swagger (포털 페이지에 포함된 공식 명세 · 등급 A, 샘플 호출 전)**")
        for host, path, meth, params, resp in sw_ops:
            out.append("- `%s %s%s`" % (meth, host, path))
            if params:
                out.append("  - 요청: " + ", ".join("`%s`%s" % (n, "(필수)" if r else "") for n, r, t, d in params))
            leaf = [r for r in resp if not r[1] == "object"]
            if leaf:
                out.append("  - 응답 필드: " + ", ".join("`%s`(%s)" % (n, d) if d else "`%s`" % n for n, t, d in leaf))
        out.append("")
    if expect and expect not in info["title"]:
        out.append("> 경고: 제목에 '%s'가 없다. 식별자를 잘못 짚었을 수 있다 (제목: %s)" % (expect, info["title"]))
    for fl in flags(info, bool(sw_ops)):
        out.append("> 주의: " + fl)
    out.append("")
    return "\n".join(out)


SEARCH_RE = re.compile(r"fn_preview\('(\d+)',\s*'(\w+)'\)\"\s*title=\"(.+?) 미리보기\"", re.S)


def portal_search(keyword, kind="API", per_page=20):
    """공공데이터포털 자체 검색 결과에서 (식별자, 유형, 제목) 후보를 뽑는다.
    일반 웹 검색보다 포털 안의 정확한 제목이 나온다. 후보일 뿐이므로 반드시 fetch로 상세를 확인한다."""
    import urllib.parse
    q = urllib.parse.urlencode({"dType": kind, "keyword": keyword, "operator": "AND",
                                "currentPage": 1, "perPage": per_page})
    html_page = fetch("https://www.data.go.kr/tcs/dss/selectDataSetList.do?" + q)
    seen, out = set(), []
    for m in SEARCH_RE.finditer(html_page):
        if m.group(1) in seen:
            continue
        seen.add(m.group(1))
        out.append((m.group(1), m.group(2), re.sub(r"\s+", " ", m.group(3)).strip()))
    return out


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("ids", nargs="*", help="data.go.kr 식별자 (예: 15108347)")
    ap.add_argument("--search", help="포털 검색어. 후보 식별자와 제목만 출력하고 끝낸다")
    ap.add_argument("--out", help="원본을 저장할 폴더 (evidence/raw/<날짜>_data-go-kr). 식별자를 줄 때 필수")
    ap.add_argument("--expect", help="제목에 들어 있어야 하는 키워드 (식별자 오인 방지)")
    a = ap.parse_args()
    if a.search:
        try:
            rows = portal_search(a.search)
        except (urllib.error.URLError, TimeoutError) as e:
            sys.exit("포털 검색 실패: %s" % e)
        print("| 식별자 | 유형 | 제목 |\n|---|---|---|")
        for i, k, t in rows:
            print("| %s | %s | %s |" % (i, k, t))
        if not rows:
            print("(결과 없음: 검색어를 바꿔 본다. 파싱 실패일 수 있으니 포털 페이지 구조가 바뀌었는지도 확인)")
        print("\n후보일 뿐이다. 식별자를 골라 --out과 함께 다시 실행해 제목·명세를 직접 확인한다.")
        return
    if not a.ids or not a.out:
        ap.error("식별자와 --out이 필요하다 (또는 --search 사용)")
    os.makedirs(a.out, exist_ok=True)
    bad = 0
    for id_ in a.ids:
        if not re.fullmatch(r"\d{6,10}", id_):
            print("건너뜀: 식별자 형식이 아님 → %s" % id_, file=sys.stderr)
            bad += 1
            continue
        url = "https://www.data.go.kr/data/%s/openapi.do?format=md" % id_
        try:
            md = fetch(url)
        except (urllib.error.URLError, TimeoutError) as e:
            print("### %s\n> 실패: %s (%s)\n" % (id_, e, url))
            bad += 1
            continue
        with open(os.path.join(a.out, id_ + ".md"), "w", encoding="utf-8") as fh:
            fh.write(md)
        sw_list = []
        try:
            html_page = fetch("https://www.data.go.kr/data/%s/openapi.do" % id_)
            sw_list = extract_swagger(html_page)
        except (urllib.error.URLError, TimeoutError) as e:
            print("> 주의: HTML 판을 받지 못해 내장 Swagger를 확인하지 못함 (%s)" % e, file=sys.stderr)
        if sw_list:
            import json
            with open(os.path.join(a.out, id_ + ".swagger.json"), "w", encoding="utf-8") as fh:
                json.dump(sw_list, fh, ensure_ascii=False, indent=1)
        print(summarize(id_, parse(md), a.expect, swagger_operations(sw_list)))
    sys.exit(1 if bad else 0)


if __name__ == "__main__":
    main()
