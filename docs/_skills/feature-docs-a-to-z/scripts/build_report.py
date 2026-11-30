#!/usr/bin/env python3
"""report.json 하나로 Feature 1·2 설계 리포트와 같은 모양의 단일 HTML을 만든다.

사용
  python3 build_report.py <report.json> --out <index.html>
  python3 build_report.py <report.json> --out <index.html> --validate-only

report.json의 구조는 references/report-schema.md, 예시는 assets/report.example.json.
스타일(assets/report.css)과 스크립트(assets/report.js)는 이 스킬 안에 있고, 결과 HTML은 인터넷(폰트, Mermaid CDN) 외에는
다른 파일에 기대지 않는다. 텍스트 필드에서는 **굵게**, `코드`, [글자](링크)만 쓸 수 있고 나머지 HTML은 이스케이프된다.
('html' 섹션만 원문 HTML을 허용한다.)
"""
import argparse
import html
import json
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, '..', 'assets')
BADGE = {'P0': 'b-p0', 'P1': 'b-p1', 'P2': 'b-p2'}
LEDGER = {'A': ('제공-A', 'b-ok', '--ok', '공식 명세로 필드를 확인했고 쓰는 데 문제없는 것'),
          'Q': ('제공-?', 'b-est', '--warn', '필드는 있으나 값의 형식·건수가 미확인인 것'),
          'ALT': ('미제공→대안', 'b-p1', '--accent', 'API가 안 줘서 사용자 입력·내부 계산·기능 축소로 대체하기로 한 것'),
          'U': ('미확인', 'b-no', '--bad', '소스를 못 찾았거나 결정이 필요한 것')}


class SpecError(Exception):
    pass


def need(d, key, where):
    if not isinstance(d, dict) or key not in d:
        raise SpecError(f'{where}: "{key}" 필드가 없다')
    return d[key]


def esc(t):
    return html.escape(str(t), quote=False)


def md(t):
    """최소 마크업: **굵게**, `코드`, [글자](링크)"""
    t = esc(t)
    t = re.sub(r'`([^`]+)`', r'<code>\1</code>', t)
    t = re.sub(r'\*\*([^*]+)\*\*', r'<b>\1</b>', t)
    t = re.sub(r'\[([^\]]+)\]\(([^)\s]+)\)', r'<a href="\2">\1</a>', t)
    return t


def lines(t):
    return '<br>'.join(md(x) for x in str(t).split('\n'))


def pb(p):
    return f'<span class="badge {BADGE.get(str(p).replace("·", " ").split(" ")[0], "b-p2")}">{esc(p)}</span>'


def sec_head(label, sec):
    lead = f'<p class="lead">{md(sec["lead"])}</p>' if sec.get('lead') else ''
    return (f'<div class="sec-head" style="margin-bottom:0"><p class="eyebrow">{esc(label)}</p>'
            f'<h2 class="h-lg">{lines(need(sec, "title", sec.get("id", "section")))}</h2>{lead}</div>')


def wrap(sec, label, inner):
    cls = 'scene' + (' dark-scene' if sec.get('dark') else '') + (' alt-scene' if sec.get('alt') else '')
    return f'<section id="{esc(sec["id"])}" class="{cls}"><div class="wrap stack">{sec_head(label, sec)}{inner}</div></section>\n'


def table_html(columns, rows, widths=None, min_width=720):
    def w(i):
        return f' style="width:{widths[i]}"' if widths and i < len(widths) and widths[i] else ''
    th = ''.join(f'<th{w(i)}>{esc(c)}</th>' for i, c in enumerate(columns))
    body = ''.join('<tr>' + ''.join(f'<td>{lines(c)}</td>' for c in r) + '</tr>' for r in rows)
    return f'<div class="tbl-wrap"><table class="tbl" style="min-width:{min_width}px"><thead><tr>{th}</tr></thead><tbody>{body}</tbody></table></div>'


# ------------------------------------------------------------------ 화면 미니 와이어프레임
def mini(kind):
    b = lambda w='100%', h=8, c='': f'<i class="b {c}" style="width:{w};height:{h}px"></i>'
    if kind == 'form':
        return '<div class="mini">' + b('38%', 6, 'acc') + b('78%', 12) + b('100%', 20) + b('100%', 20) + b('100%', 20) + '</div>'
    if kind == 'map':
        return ('<div class="mini two"><div class="mp"><i class="cl" style="left:12%;top:22%;width:22px;height:22px"></i><i class="cl" style="left:42%;top:46%;width:30px;height:30px"></i>'
                '<i class="cl" style="left:70%;top:18%;width:18px;height:18px"></i><i class="pn"></i></div><div class="side">'
                + b('100%', 7, 'acc') + b('70%', 6) + b('100%', 18) + b('100%', 7, 'ok') + b('85%', 6) + '</div></div>')
    if kind == 'compare':
        col = b('100%', 12) + b('80%', 7) + b('100%', 7) + b('60%', 7) + b('100%', 7)
        return f'<div class="mini cols3"><div>{col}</div><div>{col}</div><div>{col}</div></div>'
    if kind == 'cards':
        return '<div class="mini">' + b('60%', 7, 'acc') + b('100%', 20, 'okl') + b('100%', 20, 'warnl') + b('100%', 20, 'badl') + '</div>'
    if kind == 'detail':
        return '<div class="mini">' + b('64%', 12) + b('100%', 6) + b('100%', 6) + b('44%', 12, 'acc') + b('100%', 22) + '</div>'
    if kind == 'search':
        return '<div class="mini">' + b('100%', 14) + b('56%', 8, 'accl') + b('100%', 16) + b('100%', 16) + b('100%', 16) + '</div>'
    return '<div class="mini sys">' + b('30%', 7) + b('100%', 7) + b('70%', 7) + '</div>'


def fchip(fid, feats):
    f = feats.get(fid, {'name': '', 'pri': 'P1'})
    return f'<span class="fchip {str(f.get("pri", "P1")).split(" ")[0].split("·")[0].lower()}"><span class="mono">{esc(fid)}</span> {esc(f.get("name", ""))}</span>'


# ------------------------------------------------------------------ 섹션 렌더러
def r_summary(sec, label, ctx):
    out = ''
    if sec.get('ideas'):
        out += f'<h3 class="h-md" style="margin-bottom:16px">{esc(sec.get("ideas_title", "핵심 아이디어"))}</h3><div class="ideas">'
        for i, d in enumerate(sec['ideas'], 1):
            where = ''.join(f'<span class="chip">{esc(w)}</span>' for w in d.get('where', []))
            wh = f'<div class="where"><span class="lab">보이는 곳</span>{where}</div>' if where else ''
            out += f'<div class="idea"><span class="num">{i}</span><h3>{esc(d["title"])}</h3><p>{md(d["body"])}</p>{wh}</div>'

        out += '</div>'
    if sec.get('cards'):
        out += '<div class="grid g2" style="margin-top:40px">'
        for c in sec['cards']:
            steps = ''.join(f'<li>{md(s)}</li>' for s in c.get('steps', []))
            out += f'<div class="card"><span class="kicker">{esc(c.get("kicker", ""))}</span><h3>{esc(c["title"])}</h3><ol class="steps">{steps}</ol></div>'
        out += '</div>'
    if sec.get('note'):
        out += f'<p class="sub">{md(sec["note"])}</p>'
    return wrap(sec, label, out).replace('<div class="wrap stack">', '<div class="wrap">', 1)


def r_screenmap(sec, label, ctx):
    feats, screens = ctx['features'], sec.get('screens', [])
    cards = ''
    for s in screens:
        fs = ''.join(fchip(f, feats) for f in s.get('features', []))
        cards += (f'<a href="#{esc(sec.get("link", "screens"))}" class="smcard">{mini(s.get("mini", ""))}<div class="smt"><span class="sid">{esc(s["id"])}</span><b>{esc(s["name"])}</b>{pb(s.get("pri", "P0"))}</div>'
                  f'<div class="sub smsub">{esc(s.get("sub", ""))}</div><div class="smf"><span class="lab">쓰이는 기능</span>{fs}</div></a>')
    if sec.get('system'):
        fs = ''.join(fchip(f, feats) for f in sec['system'])
        cards += f'<div class="smcard sys">{mini("sys")}<div class="smt"><span class="sid">화면 없음</span><b>시스템이 하는 일</b></div><div class="sub smsub">사용자는 보지 못하지만 필요한 것</div><div class="smf"><span class="lab">기능</span>{fs}</div></div>'
    cols = [s['id'] for s in screens] + (['시스템'] if sec.get('system') or any('시스템' in f.get('screens', {}) for f in feats.values()) else [])
    head = '<tr><th>기능</th><th>우선<br>순위</th>' + ''.join(f'<th class="mh">{esc(c)}</th>' for c in cols) + '</tr>'
    body = ''
    for fid, f in feats.items():
        sc = f.get('screens', {})
        if not sc:
            continue
        cells = ''.join('<td class="c">' + (f'<span class="dot2 acc {"d" if sc.get(c) == "p" else "i"}"></span>' if c in sc else '') + '</td>' for c in cols)
        body += f'<tr><td class="rn"><span class="mono fid">{esc(fid)}</span> {esc(f.get("name", ""))}</td><td class="pri">{esc(f.get("pri", ""))}</td>{cells}</tr>'
    inner = (f'<div class="smgrid">{cards}</div><div><h3 class="h-md" style="margin-bottom:8px">기능 × 화면</h3>'
             '<p class="sub" style="margin-bottom:12px">채워진 점은 그 화면이 기능의 주 무대, 빈 고리는 보조로 등장하는 화면입니다.</p>'
             '<div class="mxkey"><span><i class="dot2 acc d"></i> 주 화면</span><span><i class="dot2 acc i"></i> 보조 화면</span></div>'
             f'<div class="tbl-wrap"><table class="tbl mx"><thead>{head}</thead><tbody>{body}</tbody></table></div></div>')
    return wrap(sec, label, inner)


def r_screen_detail(sec, label, ctx):
    feats, ucs = ctx['features'], sec.get('usecases', {})
    uchip = lambda u: f'<span class="fchip uc"><span class="mono">{esc(u)}</span> {esc(ucs.get(u, ""))}</span>'
    code = lambda c: f'<code>{esc(c)}</code>'
    how = {c['name']: c.get('how', '') for c in sec.get('components', [])}
    scchips = lambda xs: ''.join('<span class="fchip sc"><span class="mono">' + esc(x) + '</span></span>' for x in xs)
    chips = lambda xs: ''.join('<span class="chip">' + esc(x) + '</span>' for x in xs)
    sc = ''.join(f'<div class="scn"><span class="sid">{esc(x["id"])}</span><b>{esc(x["name"])}</b><p>{md(x.get("desc", ""))}</p><div class="smf">{"".join(uchip(u) for u in x.get("usecases", []))}</div></div>' for x in sec.get('scenarios', []))
    rows = ''
    for fu in sec.get('feature_use', []):
        uses = fu['uses']
        for k, u in enumerate(uses):
            f = feats.get(fu['id'], {})
            first = f'<td rowspan="{len(uses)}" class="fcell"><span class="mono">{esc(fu["id"])}</span><br><b>{esc(f.get("name", ""))}</b><br>{pb(f.get("pri", "P0"))}</td>' if k == 0 else ''
            last = f'<td rowspan="{len(uses)}">{"".join(uchip(x) for x in fu.get("usecases", []))}</td>' if k == 0 else ''
            comps = ''.join(f'<span class="sub">{esc(c)}</span>' if c.startswith('(') else code(c) for c in u.get('components', [])) or '<span class="sub">-</span>'
            rows += f'<tr>{first}<td class="scol"><span class="chip">{esc(u["screen"])}</span></td><td><div class="comps">{comps}</div></td><td>{md(u.get("how", ""))}</td>{last}</tr>'
    p1 = ('<div class="tbl-wrap"><table class="tbl fx" style="min-width:900px"><thead><tr><th style="width:150px">기능</th><th style="width:150px">쓰이는 화면</th><th style="width:210px">컴포넌트</th>'
          f'<th>어떻게 쓰이나</th><th style="width:230px">유스케이스</th></tr></thead><tbody>{rows}</tbody></table></div>')
    cards = ''
    for s in sec.get('screens', []):
        crows = ''.join(f'<div class="crow">{code(c)}<span>{md(how.get(c, ""))}</span></div>' for c in s.get('components', []))
        cards += (f'<div class="scrcard{" wide" if s.get("wide") else ""}"><div class="smt"><span class="sid">{esc(s["id"])}</span><b>{esc(s["name"])}</b>{pb(s.get("pri", "P0"))}</div>'
                  f'<div class="sub smsub">{esc(s.get("sub", ""))}</div><span class="lab">컴포넌트</span><div class="crows">{crows}</div>'
                  f'<span class="lab">관련 기능</span><div class="smf">{"".join(fchip(i, feats) for i in s.get("features", []))}</div>'
                  f'<span class="lab">유스케이스</span><div class="smf">{"".join(uchip(u) for u in s.get("usecases", []))}</div>'
                  f'<span class="lab">시나리오</span><div class="smf">{scchips(s.get("scenarios", []))}</div></div>')
    p2 = f'<div class="scrcards">{cards}</div>'
    crow = ''.join(f'<tr><td>{code(c["name"])}</td><td>{chips(c.get("screens", []))}</td><td>{md(c.get("how", ""))}</td>'
                   f'<td><div class="smf">{"".join(fchip(i, feats) for i in c.get("features", []))}</div></td><td><div class="smf">{"".join(uchip(u) for u in c.get("usecases", []))}</div></td></tr>'
                   for c in sec.get('components', []))
    p3 = ('<div class="tbl-wrap"><table class="tbl" style="min-width:960px"><thead><tr><th style="width:190px">컴포넌트</th><th style="width:110px">화면</th><th>어떻게 쓰이나</th>'
          f'<th style="width:230px">관련 기능</th><th style="width:230px">유스케이스</th></tr></thead><tbody>{crow}</tbody></table></div>')
    # 라디오 id는 섹션마다 유일해야 한다
    k = esc(sec['id'])
    inner = (f'<div><h3 class="h-md" style="margin-bottom:8px">대표 사용자 시나리오</h3><div class="scns">{sc}</div></div>'
             f'<div class="vtabs"><input type="radio" name="{k}-vt" id="{k}-vt1" checked><input type="radio" name="{k}-vt" id="{k}-vt2"><input type="radio" name="{k}-vt" id="{k}-vt3">'
             f'<div class="vtl"><label for="{k}-vt1">기능별로 보기</label><label for="{k}-vt2">화면별로 보기</label><label for="{k}-vt3">컴포넌트별로 보기</label></div>'
             f'<div class="tp tp1">{p1}</div><div class="tp tp2">{p2}</div><div class="tp tp3">{p3}</div></div>')
    # CSS의 #vt1 선택자를 섹션 id 기반으로 바꾸는 인라인 스타일
    style = (f'<style>#{k}-vt1:checked~.vtl label[for={k}-vt1],#{k}-vt2:checked~.vtl label[for={k}-vt2],#{k}-vt3:checked~.vtl label[for={k}-vt3]'
             '{background:var(--surface);color:var(--accent);box-shadow:0 1px 6px rgba(0,0,0,.12)}'
             f'#{k}-vt1:checked~.tp1,#{k}-vt2:checked~.tp2,#{k}-vt3:checked~.tp3{{display:block}}</style>')
    return wrap(sec, label, style + inner)


def r_screens(sec, label, ctx):
    rows = ''
    for it in sec.get('items', []):
        badges = ''.join(f'<span class="badge {BADGE.get(b, "b-p2")}">{esc(b)}</span>' for b in it.get('badges', []))
        comps = ''.join(f'<code>{esc(c)}</code>' for c in it.get('components', []))
        rows += (f'<div class="srow"><div><span class="sid">{esc(it["id"])}</span><span class="sname">{esc(it["name"])}</span><div class="meta">{badges}</div></div>'
                 f'<div><span class="lab">사용자가 하는 일</span>{md(it.get("what", ""))}</div>'
                 f'<div><span class="lab">핵심 컴포넌트</span><div class="comps">{comps}</div><div class="datas"><span class="lab" style="display:inline;margin-right:6px">데이터</span>{md(it.get("data", ""))}</div></div></div>')
    return wrap(sec, label, f'<div class="scrlist">{rows}</div>' + (f'<div class="diagram">{sec["wireframes_html"]}</div>' if sec.get('wireframes_html') else ''))


def r_diagram(sec, label, ctx):
    out = ''
    for b in sec.get('blocks', []):
        t = f'<h3 class="h-md" style="margin-bottom:8px">{esc(b["title"])}</h3>' if b.get('title') else ''
        cap = f'<div class="cap">{md(b["caption"])}</div>' if b.get('caption') else ''
        out += f'<div>{t}<div class="diagram"><pre class="mermaid">\n{html.escape(b["mermaid"], quote=False)}\n</pre>{cap}</div></div>'
    return wrap(sec, label, out)


def r_diff(sec, label, ctx):
    ideas = ''.join(f'<div class="card"><span class="kicker">차별점 {i}</span><h3>{esc(d["title"])}</h3><p class="sub" style="margin:0">{md(d["body"])}</p></div>' for i, d in enumerate(sec.get('ideas', []), 1))
    t = sec.get('table')
    tb = ''
    if t:
        rows = ''
        for r in t['rows']:
            style = ' style="background:var(--accent-soft)"' if r[0].startswith('**') else ''
            rows += f'<tr{style}>' + ''.join(f'<td>{lines(c)}</td>' for c in r) + '</tr>'
        heads = ''.join('<th>' + esc(c) + '</th>' for c in t['columns'])
        note = ''
        if sec.get('note'):
            note = '<p class="sub" style="margin-top:12px;font-size:.88rem">' + md(sec['note']) + '</p>'
        tb = ('<div><h3 class="h-md" style="margin-bottom:8px">' + esc(t.get('title', '기존 서비스와 비교')) + '</h3>'
              '<div class="tbl-wrap"><table class="tbl" style="min-width:760px"><thead><tr>' + heads + '</tr></thead><tbody>' + rows + '</tbody></table></div>' + note + '</div>')
    return wrap(sec, label, f'<div class="grid g2 two">{ideas}</div>{tb}')


def r_mvp(sec, label, ctx):
    titles = {'P0': '처음부터 끝까지 한 번', 'P1': '쇼케이스와 깊이', 'P2': '확장'}

    def card(p):
        items = ''.join('<li>' + md(i) + '</li>' for i in sec.get(p.lower(), []))
        return '<div class="card">' + pb(p) + '<h3 style="margin-top:12px">' + esc(sec.get(p.lower() + '_title', titles[p])) + '</h3><ul>' + items + '</ul></div>'
    cards = ''.join(card(p) for p in ('P0', 'P1', 'P2'))
    sp = ''
    if sec.get('spikes'):
        sp = ('<div><h3 class="h-md" style="margin-bottom:18px">먼저 확인할 스파이크</h3>'
              + table_html(['ID', '확인할 것', '결정에 미치는 영향'], [[x['id'], x['what'], x.get('impact', '')] for x in sec['spikes']], ['70px']) + '</div>')
    return wrap(sec, label, '<div class="grid g3">' + cards + '</div>' + sp)


def r_decisions(sec, label, ctx):
    c = table_html(['ID', '주제', '결정'], [[d['id'], d['topic'], d['text']] for d in sec.get('confirmed', [])], ['70px', '170px'], 640)
    p = ''
    if sec.get('pending'):
        p = ('<div><h3 class="h-md" style="margin-bottom:8px">결정 대기 (제안안)</h3>' + table_html(['주제', '제안', '근거'], [[d['topic'], d['proposal'], d.get('reason', '')] for d in sec['pending']], ['190px', None, '34%']) + '</div>')
    return wrap(sec, label, f'<div><h3 class="h-md" style="margin-bottom:12px">확정한 결정</h3>{c}</div>{p}')


def r_todo(sec, label, ctx):
    cls = {'높음': 'b-no', '중간': 'b-est', '낮음': 'b-p2'}
    rows = ''.join(f'<tr><td><span class="badge {cls.get(r.get("pri"), "b-p2")}">{esc(r.get("pri", ""))}</span></td><td><b>{esc(r["target"])}</b></td><td>{md(r.get("source", ""))}</td><td>{md(r.get("need", ""))}</td><td>{md(r.get("known", ""))}</td><td>{md(r.get("next", ""))}</td></tr>' for r in sec.get('rows', []))
    t = ('<div class="tbl-wrap"><table class="tbl" style="min-width:980px"><thead><tr><th style="width:64px">급함</th><th style="width:170px">대상</th><th style="width:200px">후보 소스</th><th style="width:200px">필요한 곳</th><th>지금까지 아는 것</th><th>다음 행동</th></tr></thead>'
         f'<tbody>{rows}</tbody></table></div>')
    return wrap(sec, label, t)


def r_ledger(sec, label, ctx):
    items = sec.get('items', [])
    cnt = {k: sum(1 for i in items if i.get('status') == k) for k in LEDGER}
    for i in items:
        if i.get('status') not in LEDGER:
            raise SpecError(f'ledger {i.get("id")}: status는 A/Q/ALT/U 중 하나여야 한다 (현재 {i.get("status")!r})')
    tiles = ''.join(f'<div class="card"><span class="kicker">{LEDGER[k][0]}</span><div class="big-num" style="color:var({LEDGER[k][2]})">{cnt[k]}</div><p class="sub" style="margin:10px 0 0;font-size:.9rem">{LEDGER[k][3]}</p></div>' for k in LEDGER)
    groups = {}
    for i in items:
        groups.setdefault(i.get('group', '전체'), []).append(i)
    grows = ''.join(f'<tr><td>{esc(g)}</td><td>{len(v)}</td>' + ''.join(f'<td>{sum(1 for i in v if i["status"] == k)}</td>' for k in LEDGER) + '</tr>' for g, v in groups.items())
    gt = ('<div class="tbl-wrap"><table class="tbl" style="min-width:560px"><thead><tr><th>구분</th><th>합계</th>' + ''.join(f'<th>{LEDGER[k][0]}</th>' for k in LEDGER)
          + f'</tr></thead><tbody>{grows}<tr><td><b>전체</b></td><td><b>{len(items)}</b></td>' + ''.join(f'<td><b>{cnt[k]}</b></td>' for k in LEDGER) + '</tr></tbody></table></div>')
    opn = [i for k in ('U', 'Q') for i in items if i['status'] == k]
    orows = ''.join(f'<tr><td class="mono">{esc(i["id"])}</td><td>{md(i["data"])}</td><td><span class="badge {LEDGER[i["status"]][1]}">{LEDGER[i["status"]][0]}</span></td><td>{md(i.get("plan") or i.get("evidence", ""))}</td></tr>' for i in opn)
    ot = (f'<div><h3 class="h-md" style="margin-bottom:8px">아직 막혀 있는 항목 ({len(opn)}개)</h3><div class="tbl-wrap"><table class="tbl" style="min-width:760px"><thead><tr><th style="width:72px">ID</th><th>데이터</th><th style="width:110px">상태</th><th>다음 행동</th></tr></thead><tbody>{orows}</tbody></table></div></div>') if opn else ''
    keys = ''
    if sec.get('keys'):
        keys = '<div><h3 class="h-md" style="margin-bottom:8px">필요한 서비스키</h3>' + table_html(['서비스', '식별자', '키 종류', '한도', '쓰는 곳'], sec['keys']) + '</div>'
    return wrap(sec, label, f'<div class="grid g4">{tiles}</div>{gt}{ot}{keys}')


def r_matrix(sec, label, ctx):
    head = '<tr><th>' + esc(sec.get('corner', '')) + '</th>' + ''.join(f'<th class="mh">{lines(c)}</th>' for c in sec['cols']) + '</tr>'
    body = ''
    for r in sec['rows']:
        cells = ''.join('<td class="c">' + (f'<span class="dot2 acc {"d" if v == "p" else "i"}"></span>' if v in ('p', 's') else (f'<span class="rw k-derived {"w" if "W" in v else "r"}">{esc(v)}</span>' if v else '')) + '</td>' for v in r['cells'])
        body += f'<tr><td class="rn">{md(r["label"])}</td>{cells}</tr>'
    return wrap(sec, label, f'<div class="tbl-wrap"><table class="tbl mx"><thead>{head}</thead><tbody>{body}</tbody></table></div>')


def r_usecases(sec, label, ctx):
    out = ''
    for i, u in enumerate(sec.get('items', [])):
        flow = ''.join(f'<li>{md(x)}</li>' for x in u.get('flow', []))
        alt = ''.join(f'<li>{md(x)}</li>' for x in u.get('alt', []))
        out += (f'<details class="uc"{" open" if i == 0 else ""}><summary><span class="ucid">{esc(u["id"])}</span>{esc(u["name"])} {pb(u.get("pri", "P0"))}</summary><div class="body">'
                f'<div><h4>행위자 · 전제</h4><p>{md(u.get("actor", ""))}</p><h4>데이터 · API</h4><p>{md(u.get("data", ""))}</p></div>'
                f'<div><h4>기본 흐름</h4><ol>{flow}</ol></div><div><h4>예외 흐름</h4><ul>{alt}</ul></div></div></details>')
    return wrap(sec, label, out)


def r_cards(sec, label, ctx):
    cols = sec.get('cols', 3)
    cs = ''
    for c in sec.get('cards', []):
        body = f'<ul>{"".join(f"<li>{md(x)}</li>" for x in c["list"])}</ul>' if c.get('list') else f'<p class="sub" style="margin:0">{md(c.get("body", ""))}</p>'
        cs += f'<div class="card"><span class="kicker">{esc(c.get("kicker", ""))}</span><h3>{esc(c["title"])}</h3>{body}</div>'
    return wrap(sec, label, f'<div class="grid g{cols}">{cs}</div>')


def r_table(sec, label, ctx):
    extra = f'<p class="sub" style="margin-top:12px;font-size:.88rem">{md(sec["note"])}</p>' if sec.get('note') else ''
    return wrap(sec, label, table_html(sec['columns'], sec['rows'], sec.get('widths')) + extra)


def r_html(sec, label, ctx):
    return wrap(sec, label, sec.get('html', ''))


RENDER = {'summary': r_summary, 'screenmap': r_screenmap, 'screen-detail': r_screen_detail, 'screens': r_screens, 'diagram': r_diagram,
          'diff': r_diff, 'mvp': r_mvp, 'decisions': r_decisions, 'todo': r_todo, 'ledger': r_ledger, 'matrix': r_matrix,
          'usecases': r_usecases, 'cards': r_cards, 'table': r_table, 'html': r_html}


def build(spec):
    meta = need(spec, 'meta', 'root')
    feats = {f['id']: f for f in spec.get('features', [])}
    ctx = {'features': feats}
    parts = need(spec, 'parts', 'root')
    ids = set()
    toc, body, tabs = '', '', ''
    for pi, part in enumerate(parts):
        letter = chr(ord('A') + pi)
        pid = f'part-{letter.lower()}'
        tabs += f'      <li><a href="#{pid}" data-part="{letter.lower()}">{letter} {esc(part["title"])}</a></li>\n'
        body += (f'<div class="part{" ref" if part.get("ref") else ""}" id="{pid}"><div class="wrap"><span class="pl">PART {letter}</span><h2>{esc(part["title"])}</h2>'
                 f'<p>{md(part.get("desc", ""))}</p></div></div>\n')
        items = ''
        for si, sec in enumerate(part.get('sections', []), 1):
            t = need(sec, 'type', f'part {letter} section {si}')
            if t not in RENDER:
                raise SpecError(f'part {letter} section {si}: 알 수 없는 type {t!r} (가능: {", ".join(sorted(RENDER))})')
            sid = need(sec, 'id', f'part {letter} section {si}')
            if sid in ids:
                raise SpecError(f'section id 중복: {sid}')
            ids.add(sid)
            label = f'{letter}{si} · {sec.get("eyebrow", sec.get("nav", sid))}'
            body += RENDER[t](sec, label, ctx)
            items += f'<a href="#{esc(sid)}">{esc(sec.get("nav", sec.get("eyebrow", sid)))}</a>'
        toc += f'<div><b>{letter} {esc(part["title"])}</b>{items}</div>'
    h = spec.get('hero', {})
    def hl(line):
        return re.sub(r'\[\[(.+?)\]\]', lambda m: '<span class="grad">' + m.group(1) + '</span>', esc(line))
    head_lines = '<br>'.join(hl(x) for x in h.get('headline', [meta['title']]))
    stats = ''.join(f'<div class="stat"><div class="big-num">{esc(s["num"])}</div><small>{lines(s["label"])}</small></div>' for s in h.get('stats', []))
    first_letter = 'a'
    hero = (f'<!-- HERO --><header class="scene dark-scene" style="padding-block:clamp(90px,14vw,190px) clamp(60px,9vw,120px)"><div class="wrap">'
            f'<p class="eyebrow">{esc(h.get("eyebrow", meta["title"]))}</p><h1 class="h-xl">{head_lines}</h1>'
            f'<p class="lead" style="margin-top:34px;color:#a1a1a6">{md(h.get("lead", meta.get("description", "")))}</p>'
            f'<div class="grid g4" style="margin-top:64px">{stats}</div>'
            f'<p class="sub" style="margin-top:36px;font-size:.88rem">{esc(meta.get("footer", ""))}</p>'
            '<div class="readguide"><span>읽는 순서</span>' + ''.join(f'<a href="#part-{chr(97 + i)}"><b>{chr(65 + i)}</b> {esc(p["title"])}</a>' for i, p in enumerate(parts)) + '</div>'
            '</div></header>\n')
    nav = (f'<nav class="nav" aria-label="리포트 목차"><div class="wrap"><b>{esc(meta.get("nav_title", meta["title"]))}</b><ul id="navlist">\n{tabs}    </ul>'
           f'<details class="toc"><summary>전체 목차</summary><div class="tocpanel">{toc}</div></details></div></nav>\n')
    src = ''.join(f'<li>{md(s)}</li>' for s in spec.get('sources', []))
    footer = (f'<footer class="scene alt-scene" style="padding-top:0"><div class="wrap"><p><b style="color:var(--fg)">출처</b></p><ul>{src}</ul></div></footer>\n') if src else ''
    css = open(os.path.join(ASSETS, 'report.css'), encoding='utf-8').read()
    js = open(os.path.join(ASSETS, 'report.js'), encoding='utf-8').read()
    return ('<!doctype html>\n<html lang="ko">\n<head>\n<meta charset="utf-8">\n<meta name="viewport" content="width=device-width, initial-scale=1">\n'
            f'<title>{esc(meta.get("html_title", meta["title"]))}</title>\n<meta name="description" content="{html.escape(meta.get("description", ""), quote=True)}">\n'
            '<link rel="preconnect" href="https://fonts.googleapis.com">\n<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>\n'
            '<link href="https://fonts.googleapis.com/css2?family=Noto+Sans+KR:wght@300;400;500;700;900&family=JetBrains+Mono:wght@400;500&display=swap" rel="stylesheet">\n'
            f'<style>\n{css}</style>\n</head>\n<body>\n{nav}{hero}{body}{footer}'
            f'<script src="https://cdn.jsdelivr.net/npm/mermaid@10.9.1/dist/mermaid.min.js"></script>\n<script>\n{js}</script>\n</body>\n</html>\n')


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('spec')
    ap.add_argument('--out')
    ap.add_argument('--validate-only', action='store_true')
    a = ap.parse_args()
    try:
        spec = json.load(open(a.spec, encoding='utf-8'))
        out = build(spec)
    except (SpecError, KeyError, json.JSONDecodeError) as e:
        sys.exit(f'리포트 데이터 오류: {e}')
    if a.validate_only:
        print('데이터 검증 통과')
        return
    if not a.out:
        sys.exit('--out이 필요하다')
    os.makedirs(os.path.dirname(os.path.abspath(a.out)), exist_ok=True)
    open(a.out, 'w', encoding='utf-8').write(out)
    print(f'생성: {a.out} ({len(out):,} bytes)')


if __name__ == '__main__':
    main()
