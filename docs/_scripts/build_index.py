#!/usr/bin/env python3
"""docs 폴더를 훑어 문서 포털이 쓰는 목록(resources/manifest.json)을 만든다.

사용: python3 docs/_scripts/build_index.py [docs 경로]
- 활성 기능 패키지(`domains/*/features/*`)마다 README, PRD, 7대 근거 폴더의 문서와 `prd.html`을 모은다. 기존 최상위 `featN-*` 구조도 호환하되 `_legacy`는 스캔하지 않는다.
- 제목은 각 문서의 첫 '# ' 줄, 상태·버전은 머리말 표(`| 상태 | draft |`)에서 읽는다.
- evidence/raw/ 같은 받은 원본은 목록에 넣지 않는다.
- 리포트가 있는 기능 폴더에는 `report-latest.html`(최신 리포트로 이동하는 고정 이름 파일)도 만든다.
- 결과는 날짜 같은 흔들리는 값 없이 항상 같은 순서로 쓴다 (불필요한 diff를 막기 위해).
view.sh와 Pages 배포가 실행 직전에 이 스크립트를 부른다. 문서를 추가·이름 변경한 뒤에도 직접 실행하면 된다.
"""
import json
import os
import re
import sys

GROUPS = [
    ('reasoning', '의사결정'), ('evidence', '조사 근거'), ('experience', 'UX·흐름'),
    ('contracts', 'API·ERD 계약'), ('quality', '품질·검증'), ('delivery', '구현 계획'),
    ('references', '참고 자료'), ('specs', '구버전 스펙'), ('adr', '구버전 ADR')
]
TOOLS = [
    ('README.md', '문서 소개', 'docs 폴더 구조와 보는 방법'),
    ('CONVENTIONS.md', '문서 규칙', '이름·머리말·버전·근거 등급'),
    ('_templates/README.md', '문서 템플릿', '결정 로그, API 시트, 화면 정의서, 스키마, PRD 등'),
    ('_skills/README.md', '문서 스킬과 사용법', '기능 문서를 처음부터 끝까지 만드는 a-to-z'),
]


def find_docs(arg):
    if arg:
        return os.path.abspath(arg)
    here = os.path.dirname(os.path.abspath(__file__))
    return os.path.abspath(os.path.join(here, '..'))


def read(p):
    with open(p, encoding='utf-8') as f:
        return f.read()


def title_of(text, fallback):
    m = re.search(r'^# (.+)$', text, re.M)
    return m.group(1).strip() if m else fallback


def field(text, key):
    m = re.search(r'^\|\s*%s\s*\|\s*(.+?)\s*\|\s*$' % re.escape(key), text, re.M)
    return m.group(1).strip('` ').split(' (')[0] if m else ''


def md_items(folder, root):
    items = []
    if not os.path.isdir(folder):
        return items
    for f in sorted(os.listdir(folder)):
        p = os.path.join(folder, f)
        if not (os.path.isfile(p) and f.endswith('.md')) or f == 'README.md':
            continue
        t = read(p)
        items.append({'path': os.path.relpath(p, root).replace(os.sep, '/'), 'title': title_of(t, f),
                      'status': field(t, '상태'), 'version': field(t, '버전')})
    return items


def module_candidates(root):
    """활성 정본을 먼저 찾고, 구 구조는 호환용으로만 찾는다."""
    domains = os.path.join(root, 'domains')
    found = []
    if os.path.isdir(domains):
        for domain in sorted(os.listdir(domains)):
            feature_root = os.path.join(domains, domain, 'features')
            if not os.path.isdir(feature_root):
                continue
            for slug in sorted(os.listdir(feature_root)):
                base = os.path.join(feature_root, slug)
                if os.path.isdir(base) and os.path.exists(os.path.join(base, 'README.md')):
                    found.append((slug, base))
    if found:
        return found
    return [(m, os.path.join(root, m)) for m in sorted(os.listdir(root))
            if re.match(r'^feat\d', m) and os.path.isdir(os.path.join(root, m))]


def main():
    root = find_docs(sys.argv[1] if len(sys.argv) > 1 else '')
    modules, reports = [], []
    for m, base in module_candidates(root):
        readme = os.path.join(base, 'README.md')
        rt = read(readme) if os.path.exists(readme) else ''
        groups = []
        prd_items = []
        for f in sorted(os.listdir(base)):
            if f.endswith('_prd.md') or f == 'prd.md':
                p = os.path.join(base, f)
                pt = read(p)
                prd_items.append({
                    'path': os.path.relpath(p, root).replace(os.sep, '/'),
                    'title': title_of(pt, 'PRD'),
                    'status': field(pt, '상태'),
                    'version': field(pt, '버전')
                })
        if prd_items:
            groups.append({'name': 'prd', 'label': 'PRD', 'items': prd_items})
        for g, label in GROUPS:
            items = md_items(os.path.join(base, g), root)
            if items:
                groups.append({'name': g, 'label': label, 'items': items})
        rdir = os.path.join(base, 'reports')
        ritems = []
        final_prd = os.path.join(base, 'prd.html')
        if os.path.exists(final_prd):
            html = read(final_prd)
            title = re.search(r'<title>(.*?)</title>', html, re.I | re.S)
            rep = {'title': (title.group(1).strip() if title else m),
                   'path': os.path.relpath(final_prd, root).replace(os.sep, '/'),
                   'readme': '', 'module': m, 'version': 'MVP',
                   'status': field(rt, '상태'), 'date': '2026-12-08'}
            reports.append(rep)
            ritems.append(rep)
        if os.path.isdir(rdir):
            for f in sorted(os.listdir(rdir)):
                idx = os.path.join(rdir, f, 'index.html')
                if os.path.exists(idx):
                    rr = os.path.join(rdir, f, 'README.md')
                    t = read(rr) if os.path.exists(rr) else ''
                    ver = re.search(r'_v(\d+\.\d+)_', f)
                    rep = {'title': title_of(t, f), 'path': os.path.relpath(idx, root).replace(os.sep, '/'),
                           'readme': os.path.relpath(rr, root).replace(os.sep, '/') if t else '',
                           'module': m, 'version': ver.group(1) if ver else '', 'status': field(t, '상태'),
                           'date': f[:10]}
                    reports.append(rep)
                    ritems.append(rep)
        if ritems and os.path.isdir(rdir):  # 구 구조 리포트용 고정 이름 파일
            latest = sorted(ritems, key=lambda r: r['date'])[-1]['path'].split('/', 1)[1]
            page = ('<!doctype html><html lang="ko"><meta charset="utf-8"><title>최신 설계 리포트</title>'
                    '<meta http-equiv="refresh" content="0; url=%s"><p><a href="%s">최신 설계 리포트 열기</a></p></html>\n' % (latest, latest))
            dest_p = os.path.join(base, 'report-latest.html')
            if not os.path.exists(dest_p) or read(dest_p) != page:
                with open(dest_p, 'w', encoding='utf-8') as f:
                    f.write(page)
        modules.append({'id': m, 'title': title_of(rt, m), 'readme': os.path.relpath(readme, root).replace(os.sep, '/') if rt else '',
                        'status': field(rt, '상태'), 'groups': groups, 'reports': [r['path'] for r in ritems]})
    tools = [{'path': p, 'label': l, 'desc': d} for p, l, d in TOOLS if os.path.exists(os.path.join(root, p))]
    out = {'modules': modules, 'reports': sorted(reports, key=lambda r: r['date'], reverse=True), 'tools': tools}
    os.makedirs(os.path.join(root, 'resources'), exist_ok=True)
    dest = os.path.join(root, 'resources', 'manifest.json')
    new = json.dumps(out, ensure_ascii=False, indent=1) + '\n'
    old = read(dest) if os.path.exists(dest) else ''
    if new != old:
        with open(dest, 'w', encoding='utf-8') as f:
            f.write(new)
    n = sum(len(g['items']) for m in modules for g in m['groups'])
    print('목록 %s: 기능 %d개, 문서 %d개, 리포트 %d개' % ('갱신' if new != old else '최신', len(modules), n, len(reports)))


if __name__ == '__main__':
    main()
