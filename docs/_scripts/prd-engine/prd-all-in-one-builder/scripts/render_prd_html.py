#!/usr/bin/env python3
"""Compile prd-deck.json into the report-builder reading report (prd.html) and, optionally, a presentation deck.

The old "Keynote stage" mode (dark 16:9 slides + Finder inspector) was retired: the reading report carries the same
diagrams (flow / states / Fork-Join waves / donuts / bars) with a cleaner, white, Medium-style narrative design.
Presentation slides now come from the same data via the shared engine (--deck-output).

Guarantees (inherited from report_engine):
- pure-white canvas, near-black text, one top bar with section chips, big-numeral section headers
- dark takeaway band per section, writing-rule narrative with ==highlight==, FEAT-* explanation cards
- animated flow / state / DAG / donut / bar visualizations with prefers-reduced-motion fallback, every font-size >= 13px
"""

from __future__ import annotations

import argparse
from copy import deepcopy
import json
import os
import re
from html import escape as _html_escape
from urllib.parse import quote


def _hesc(val: object) -> str:
    return _html_escape(str("" if val is None else val), quote=True)
import sys
from pathlib import Path
from typing import Any

sys.path.insert(0, str(Path(__file__).resolve().parent))
from validate_feature_package import MIN_FONT_PX, find_small_fonts  # noqa: E402


def _load_engine():
    here = Path(__file__).resolve()
    for cand in (here.parents[2] / "report-builder" / "scripts", here.parents[3] / "report-builder" / "scripts"):
        if (cand / "report_engine.py").is_file():
            sys.path.insert(0, str(cand))
            import report_engine  # type: ignore

            return report_engine
    raise SystemExit("report-builder skill not found next to prd-all-in-one-builder (expected skills/**/report-builder/scripts/report_engine.py)")


ENGINE = _load_engine()


def _compile_widget_html(w: dict[str, Any], idx: int, all_ids: list[str]) -> tuple[str, str]:
    """Compile rich LLM-authored wireframes[].widgets (or w['html']) into bespoke hybrid HTML + frame mode."""
    if w.get("html"):
        return str(w["html"]), str(w.get("frame") or "browser")
    wg = w.get("widgets") or {}
    kind = str(wg.get("kind") or "")
    next_id = all_ids[idx + 1] if idx + 1 < len(all_ids) else all_ids[0]
    cta_lbl = _hesc(w.get("cta") or "다음 단계로 이동")

    if kind == "web-home":
        strips = "".join(
            f'<div class="wf-kpi{" is-hi" if i == 1 else ""}"><div class="wf-kpi-l">{_hesc(s.get("label",""))}</div>'
            f'<div class="wf-kpi-v">{_hesc(s.get("value",""))}</div><div class="wf-kpi-s">{_hesc(s.get("meta",""))}</div></div>'
            for i, s in enumerate(wg.get("summaryStrip") or [])
        )
        cols = []
        for ci, c in enumerate(wg.get("columns") or []):
            rows = "".join(
                f'<div class="wf-kv"><span class="wf-kv-k">{_hesc(r.get("k",""))}</span><span class="wf-kv-v">{_hesc(r.get("v",""))}</span></div>'
                for r in (c.get("rows") or [])
            )
            jump = "S-02" if ci == 0 else "S-06"
            cols.append(
                f'<div class="wf-panel"><div class="wf-panel-head"><span class="wf-panel-title">{_hesc(c.get("title",""))}</span>'
                f'<span class="wf-status" data-tone="{_hesc(c.get("statusTone","ok"))}"><i></i>{_hesc(c.get("statusText",""))}</span></div>'
                f'<div class="wf-kv-list">{rows}</div>'
                f'<button type="button" class="wf-cta {"primary" if ci == 0 else "secondary"}" data-wf-jump-screen="{jump}">{_hesc(c.get("actionLabel","열기"))}</button></div>'
            )
        return f'<div class="wf-kpis">{strips}</div><div class="wf-g2" style="margin-top:14px">{"".join(cols)}</div>', "browser"

    if kind == "web-map":
        flts = "".join(
            f'<button type="button" class="wf-subtab" data-wf-subtab="mf-{fi}" data-wf-subgroup="mflt" aria-selected="{"true" if fi == 0 else "false"}">{_hesc(f)}</button>'
            for fi, f in enumerate(wg.get("typeFilters") or [])
        )
        lms = "".join(
            f'<span class="wf-map-landmark" style="left:{int(lm.get("x",50))}%;top:{int(lm.get("y",50))}%">{_hesc(lm.get("name") or lm.get("label",""))}</span>'
            for lm in (wg.get("landmarks") or [])
        )
        dongs = wg.get("dongs") or []
        pins, panes = [], []
        for di, dg in enumerate(dongs):
            pid = f"dong-{di}"
            pins.append(
                f'<button type="button" class="wf-cluster wf-map-pin-abs" style="left:{int(dg.get("x",30+di*18))}%;top:{int(dg.get("y",30+di*18))}%" '
                f'data-wf-cluster="1" data-cluster-target="{pid}" aria-pressed="{"true" if di == 0 else "false"}">'
                f'{_hesc(dg.get("umdName",""))} · 월 {_hesc(dg.get("medianRent","-"))}만 <b>{_hesc(dg.get("txCount",0))}건</b></button>'
            )
            insuf = str(dg.get("sampleStatus", "")).upper() == "INSUFFICIENT" or int(dg.get("txCount") or 0) < 5
            guard = (
                '<div class="wf-alert" data-tone="warn"><strong>표본 부족 판단 보류 (INSUFFICIENT · 5건 미만)</strong>'
                '<span>표본이 적어 중위·평균 시세를 단정하지 않고 개별 실거래 원문만 표시합니다.</span></div>'
                if insuf else ""
            )
            txs = "".join(
                f'<div style="padding:10px 12px;border:0.8px solid var(--wf-line);border-radius:10px;display:flex;justify-content:space-between;align-items:center;gap:8px;background:{"var(--wf-soft)" if ti==0 else "var(--wf-surface)"}">'
                f'<div><strong style="font-size:15px;display:block">{_hesc(t.get("building",""))}</strong>'
                f'<span style="font-size:13.5px;color:var(--wf-muted)">{_hesc(t.get("purpose",""))} · {_hesc(t.get("area",""))}㎡ · {_hesc(t.get("date",""))}</span></div>'
                f'<strong class="wf-num" style="font-size:15.5px;color:var(--wf-deep)">{_hesc(t.get("deposit",""))} / {_hesc(t.get("rent",""))}만</strong></div>'
                for ti, t in enumerate((dg.get("transactions") or [])[:4])
            )
            panes.append(
                f'<div style="padding:18px;display:flex;flex-direction:column;gap:12px" data-wf-cluster-pane="{pid}"{" hidden" if di > 0 else ""}>'
                f'<div style="display:flex;justify-content:space-between;align-items:baseline"><strong style="font-size:18px">{_hesc(dg.get("umdName",""))} 실거래</strong>'
                f'<span class="wf-num" style="font-size:14px;color:var(--wf-muted)">{_hesc(dg.get("bjdCode",""))} · {_hesc(dg.get("txCount",0))}건</span></div>'
                f'<div class="wf-g3" style="padding-bottom:8px;border-bottom:0.8px solid var(--wf-line)">'
                f'<div><span style="font-size:13.5px;color:var(--wf-muted);display:block">최소</span><strong class="wf-num">{_hesc(dg.get("minRent","-"))}만</strong></div>'
                f'<div><span style="font-size:13.5px;color:var(--wf-muted);display:block">중위</span><strong class="wf-num" style="color:var(--wf-accent)">{_hesc(dg.get("medianRent","-"))}만</strong></div>'
                f'<div><span style="font-size:13.5px;color:var(--wf-muted);display:block">최대</span><strong class="wf-num">{_hesc(dg.get("maxRent","-"))}만</strong></div></div>'
                f'{guard}<div style="display:flex;flex-direction:column;gap:8px">{txs}</div>'
                f'<button type="button" class="wf-cta primary" style="width:100%" data-wf-jump-screen="{next_id}">{cta_lbl}</button></div>'
            )
        map_svg = (
            '<svg class="wf-map-svg" viewBox="0 0 640 420" preserveAspectRatio="none" aria-hidden="true">'
            '<rect width="640" height="420" fill="#eef3ee"/><rect x="24" y="26" width="136" height="96" rx="10" fill="#dcead9"/>'
            '<rect x="246" y="148" width="124" height="108" rx="10" fill="#e1ece0"/><rect x="462" y="236" width="144" height="130" rx="10" fill="#e3ebf4"/>'
            '<path d="M0,140 Q240,118 640,162" fill="none" stroke="#ffffff" stroke-width="15"/><path d="M198,0 Q216,210 258,420" fill="none" stroke="#ffffff" stroke-width="13"/>'
            '<path d="M442,0 Q422,210 460,420" fill="none" stroke="#ffffff" stroke-width="11"/>'
            '<polygon points="112,130 382,114 494,184 448,302 128,290" fill="rgba(0,113,227,0.05)" stroke="#64748b" stroke-width="1.4" stroke-dasharray="6 5"/></svg>'
        )
        html = (
            f'<div class="wf-split-58-42" data-wf-map>'
            f'<div style="position:relative;min-height:410px;padding:14px;border-right:0.8px solid var(--wf-line);display:flex;flex-direction:column;justify-content:space-between;overflow:hidden">'
            f'{map_svg}'
            f'<div style="position:relative;z-index:2;display:flex;flex-wrap:wrap;gap:8px;justify-content:space-between">'
            f'<div style="flex:1 1 200px;background:rgba(255,255,255,0.95);border:0.8px solid var(--wf-line);border-radius:10px;padding:7px 12px;font-size:14.5px;color:var(--wf-muted)">🔍 {_hesc(wg.get("searchQuery",""))}</div>'
            f'<div class="wf-subtabs">{flts}</div></div>'
            f'<div style="position:relative;z-index:2;flex:1;min-height:240px">{lms}{"".join(pins)}</div>'
            f'<div class="wf-map-foot">{_hesc(wg.get("mapCaption",""))}</div></div>'
            f'<div style="background:var(--wf-surface)">{"".join(panes)}</div></div>'
        )
        return html, "split-workspace"

    if kind == "web-comparison":
        rg = wg.get("range") or {}
        pct = max(8, min(92, int(rg.get("myPct", 50))))
        brows = "".join(f'<div class="wf-kv"><span class="wf-kv-k">{_hesc(r.get("k",""))}</span><span class="wf-kv-v">{_hesc(r.get("v",""))}</span></div>' for r in (wg.get("buildingRows") or []))
        hdrs = "".join(f'<th style="text-align:left;padding:9px 11px;font-size:14px;color:var(--wf-muted);background:var(--wf-chrome)">{_hesc(h)}</th>' for h in (wg.get("tableHeaders") or []))
        trows = "".join(
            "<tr>" + "".join(f'<td style="padding:9px 11px;border-top:0.7px solid var(--wf-line);font-size:15px" class="wf-num">{_hesc(c)}</td>' for c in row) + "</tr>"
            for row in (wg.get("tableRows") or [])
        )
        note = f'<div class="wf-alert" data-tone="warn"><span>{_hesc(wg.get("guardNote",""))}</span></div>' if wg.get("guardNote") else ""
        html = (
            f'<div style="display:flex;flex-direction:column;gap:14px">'
            f'<div style="font-size:15.5px;color:var(--wf-muted)">{_hesc(wg.get("criteriaLine",""))}</div>'
            f'<div class="wf-split-45-55">'
            f'<div style="display:flex;flex-direction:column;gap:12px">'
            f'<div class="wf-range-box"><div class="wf-range-title">동일 조건 실거래 분포</div>'
            f'<div class="wf-range-track-wrap"><div class="wf-range-tag" style="left:{pct}%">{_hesc(rg.get("myLabel",""))}</div>'
            f'<div class="wf-range-track"><div class="wf-range-fill"></div><div class="wf-range-dot" style="left:{pct}%"></div></div></div>'
            f'<div class="wf-range-axis"><span>{_hesc(rg.get("minLabel",""))}</span><span><strong>{_hesc(rg.get("medianLabel",""))}</strong></span><span>{_hesc(rg.get("maxLabel",""))}</span></div></div>'
            f'<div class="wf-panel"><div class="wf-panel-title">건축HUB 표제부 검증</div><div class="wf-kv-list">{brows}</div></div>'
            f'{note}<button type="button" class="wf-cta primary" data-wf-jump-screen="{next_id}">{cta_lbl}</button></div>'
            f'<div style="overflow-x:auto;border:0.8px solid var(--wf-line);border-radius:12px"><table style="width:100%;border-collapse:collapse"><thead><tr>{hdrs}</tr></thead><tbody>{trows}</tbody></table></div>'
            f'</div></div>'
        )
        return html, "browser"

    if kind == "web-expense":
        inps = "".join(
            f'<div class="wf-field"><label>{_hesc(inp.get("label",""))}</label><div class="wf-input wf-num">{_hesc(inp.get("val",""))} {_hesc(inp.get("unit",""))}</div></div>'
            for inp in (wg.get("inputs") or [])
        )
        bars = "".join(
            f'<div style="width:{max(6,int(b.get("pct",20)))}%;background:{"var(--wf-accent)" if bi==0 else ("#60a5fa" if bi==1 else "#93c5fd")}"></div>'
            for bi, b in enumerate(wg.get("breakdown") or [])
        )
        bmeta = " · ".join(f'{_hesc(b.get("label",""))} {_hesc(b.get("val",""))}({b.get("pct",0)}%)' for b in (wg.get("breakdown") or []))
        ai = wg.get("aiAnalysis") or {}
        pts = "".join(
            f'<div class="wf-kv"><span class="wf-badge">{_hesc(pt.get("tag",""))}</span><span style="font-size:15px;color:var(--wf-ink);flex:1;margin-left:8px">{_hesc(pt.get("text",""))}</span></div>'
            for pt in (ai.get("points") or [])
        )
        html = (
            f'<div class="wf-g2">'
            f'<div style="display:flex;flex-direction:column;gap:12px"><div class="wf-form">{inps}</div>'
            f'<div style="background:var(--wf-soft);border:0.8px solid var(--wf-ring);border-radius:14px;padding:18px">'
            f'<div style="font-size:14.5px;color:var(--wf-deep);font-weight:600">{_hesc(wg.get("totalLabel",""))}</div>'
            f'<div class="wf-num" style="font-size:32px;font-weight:700;margin:6px 0">{_hesc(wg.get("totalValue",""))}</div>'
            f'<div style="display:flex;height:10px;border-radius:999px;overflow:hidden;background:#dbeafe;margin-bottom:8px">{bars}</div>'
            f'<div style="font-size:14px;color:var(--wf-muted)">{bmeta}</div></div></div>'
            f'<div class="wf-panel"><div class="wf-panel-head"><span class="wf-panel-title">{_hesc(ai.get("title","AI 주거비 분석"))}</span>'
            f'<span class="wf-badge" data-tone="ok">{_hesc(ai.get("guardBadge",""))}</span></div>'
            f'<div class="wf-kv-list">{pts}</div>'
            f'<button type="button" class="wf-cta primary" style="margin-top:auto" data-wf-jump-screen="{next_id}">{cta_lbl}</button></div></div>'
        )
        return html, "component"

    if kind == "web-profile":
        grps = []
        for g in (wg.get("groups") or []):
            opts = "".join(
                f'<span class="wf-badge" style="padding:6px 12px;font-size:14.5px;background:{"var(--wf-accent)" if str(o).endswith("*") else "var(--wf-chrome)"};color:{"#fff" if str(o).endswith("*") else "var(--wf-ink)"}">{_hesc(str(o).rstrip("*"))}</span>'
                for o in (g.get("options") or [])
            )
            grps.append(f'<div><div style="font-size:14.5px;font-weight:600;color:var(--wf-muted);margin-bottom:6px">{_hesc(g.get("label",""))}</div><div style="display:flex;flex-wrap:wrap;gap:6px">{opts}</div></div>')
        pct = int(wg.get("progressPct") or 75)
        html = (
            f'<div style="display:flex;flex-direction:column;gap:14px">'
            f'<div><div style="display:flex;justify-content:space-between;font-size:14px;color:var(--wf-muted);margin-bottom:5px"><span>{_hesc(wg.get("progressLabel",""))}</span><strong class="wf-num">{pct}%</strong></div>'
            f'<div style="height:7px;border-radius:999px;background:var(--wf-line);overflow:hidden"><div style="width:{pct}%;height:100%;background:var(--wf-accent)"></div></div></div>'
            f'{"".join(grps)}'
            f'<div style="display:flex;justify-content:flex-end;gap:8px;padding-top:8px;border-top:0.8px solid var(--wf-line)">'
            f'<button type="button" class="wf-cta primary" data-wf-jump-screen="{next_id}">{cta_lbl}</button></div></div>'
        )
        return html, "modal"

    if kind == "web-policy-list":
        filters = wg.get("filters") or [{"key": "ALL", "label": "전체"}]
        policies = wg.get("policies") or []
        subtabs = "".join(
            f'<button type="button" class="wf-subtab" data-wf-subtab="pf-{_hesc(f.get("key","ALL"))}" data-wf-subgroup="polsrc" aria-selected="{"true" if fi==0 else "false"}">{_hesc(f.get("label",""))}</button>'
            for fi, f in enumerate(filters)
        )
        panes = []
        for fi, f in enumerate(filters):
            fk = f.get("key", "ALL")
            matched = [p for p in policies if fk == "ALL" or p.get("source") == fk] or policies
            cards = "".join(
                f'<div class="wf-card"><div class="wf-card-top"><span class="wf-card-title">{_hesc(p.get("title",""))}</span>'
                f'<span class="wf-badge" data-tone="{_hesc(p.get("tone","accent"))}">{_hesc(p.get("status",""))}</span></div>'
                f'<div style="font-size:14px;color:var(--wf-deep);font-weight:600">{_hesc(p.get("org",""))}</div>'
                f'<div class="wf-card-body">{_hesc(p.get("reason",""))}</div>'
                f'<button type="button" class="wf-cta secondary" style="margin-top:auto" data-wf-jump-screen="{next_id}">원문 · AI Q&amp;A 열기</button></div>'
                for p in matched
            )
            panes.append(f'<div class="wf-cards" data-wf-subpane="pf-{_hesc(fk)}" data-wf-subgroup="polsrc"{" hidden" if fi > 0 else ""}>{cards}</div>')
        return f'<div style="display:flex;flex-direction:column;gap:14px"><div class="wf-subtabs" style="width:fit-content">{subtabs}</div>{"".join(panes)}</div>', "browser"

    if kind in ("web-policy-detail", "web-notice-detail"):
        ttl = wg.get("policyTitle") or wg.get("noticeTitle") or w.get("title", "")
        blks = "".join(
            f'<div class="wf-kv" style="flex-direction:column;gap:4px"><strong style="font-size:14.5px;color:var(--wf-deep)">{_hesc(b.get("label",""))}</strong>'
            f'<span style="font-size:15.5px;color:var(--wf-ink);line-height:1.55">{_hesc(b.get("text",""))}</span></div>'
            for b in (wg.get("blocks") or [])
        )
        mrows = "".join(f'<div class="wf-kv"><span class="wf-kv-k">{_hesc(m.get("k",""))}</span><span class="wf-kv-v">{_hesc(m.get("v",""))}</span></div>' for m in (wg.get("metaRows") or []))
        qa = wg.get("aiQa") or {}
        qa_html = (
            f'<div class="wf-alert"><strong>RAG 근거 Q&amp;A · {_hesc(qa.get("citationTag",""))}</strong>'
            f'<span>Q. {_hesc(qa.get("q",""))}<br>A. {_hesc(qa.get("a",""))}</span></div>'
            if qa else ""
        )
        guard = f'<div class="wf-alert" data-tone="warn"><span>{_hesc(wg.get("unitGuard",""))}</span></div>' if wg.get("unitGuard") else ""
        html = (
            f'<div style="display:flex;flex-direction:column;gap:12px">'
            f'<h4 style="margin:0;font-size:19.5px;font-weight:700">{_hesc(ttl)}</h4>'
            f'<div class="wf-kv-list" style="background:var(--wf-chrome);border-radius:12px;padding:6px 14px;border:0.8px solid var(--wf-line)">{blks}</div>'
            f'<div class="wf-kv-list">{mrows}</div>{guard}{qa_html}'
            f'<button type="button" class="wf-cta primary" data-wf-jump-screen="{next_id}">{cta_lbl}</button></div>'
        )
        return html, "drawer"

    # Generic rich fallback for any future LLM-invented widget schema (never drop!)
    rows = "".join(
        f'<div class="wf-kv"><span class="wf-kv-k">{_hesc(k)}</span><span class="wf-kv-v">{_hesc(str(v)[:140])}</span></div>'
        for k, v in wg.items() if k != "kind"
    )
    return f'<div class="wf-panel"><div class="wf-kv-list">{rows}</div></div>', "browser"


def _compile_wireframes_list(wireframes: list[dict[str, Any]], spec: dict[str, Any] | None = None) -> tuple[dict[str, Any], dict[str, Any]]:
    """Build both user-flow and hybrid wireframe showcase blocks from spec['wireframes'] without domain hardcoding."""
    spec = spec or {}
    chrome_cfg = spec.get("appChrome") or {}
    brand_default = str(chrome_cfg.get("brand") or (spec.get("title") or "웹 서비스").split()[0][:10])
    host_default = str(chrome_cfg.get("host") or "app.service.local")
    seen_navs: list[str] = []
    for w in wireframes:
        lbl = str(w.get("navLabel") or w.get("groupLabel") or w.get("title") or "").strip()
        if lbl and lbl not in seen_navs:
            seen_navs.append(lbl)
    nav_labels = list(chrome_cfg.get("nav") or seen_navs[:5] or ["홈"])
    all_ids = [str(w.get("id") or f"S-{i+1:02d}") for i, w in enumerate(wireframes)]
    screens = []
    groups_seen: dict[str, str] = {}
    for i, w in enumerate(wireframes):
        sid = all_ids[i]
        grp = str(w.get("group") or "all")
        if grp not in groups_seen and w.get("groupLabel"):
            groups_seen[grp] = str(w["groupLabel"])
        raw_states = [s.strip() for s in re.split(r"[/,|]", str(w.get("state") or "Normal")) if s.strip()] or ["Normal"]
        if "Normal" in raw_states:
            raw_states = ["Normal"] + [s for s in raw_states if s != "Normal"]
        html_payload, frame_mode = _compile_widget_html(w, i, all_ids)
        active_nav = str(w.get("navLabel") or w.get("groupLabel") or w.get("title") or nav_labels[0])
        if active_nav not in nav_labels:
            active_nav = nav_labels[0]
        tb_cfg = w.get("topbar") if isinstance(w.get("topbar"), dict) else {
            "brand": str(w.get("brand") or brand_default),
            "nav": nav_labels,
            "active": active_nav,
            "meta": w.get("asOfBadge") or "",
        }
        screens.append({
            "id": sid,
            "code": sid,
            "name": w.get("title") or sid,
            "group": grp,
            "frame": frame_mode,
            "surface": str(w.get("surface") or {"browser": "웹 앱 페이지", "split-workspace": "분할 작업공간 + 드로어", "component": "인라인 컴포넌트", "modal": "모달 다이얼로그", "drawer": "슬라이드오버 드로어"}.get(frame_mode, "화면")),
            "url": str(w.get("url") or f'{host_default}{w.get("urlPath") or "/"}'),
            "chromeMeta": w.get("asOfBadge") or "",
            "summary": w.get("scene") or "",
            "api": w.get("api") or "",
            "states": raw_states,
            "topbar": tb_cfg,
            "html": html_payload,
        })
    groups = [{"id": "all", "label": f"전체 {len(screens)}화면"}] + [{"id": k, "label": v} for k, v in groups_seen.items()]
    flows = [{"from": all_ids[i], "to": all_ids[i + 1], "label": "다음 과업"} for i in range(len(all_ids) - 1)]
    uf_block = {
        "type": "wireframe-showcase",
        "id": "prd-user-flow",
        "mode": "user-flow",
        "target_wireframe_id": "prd-wireframes",
        "title": "",
        "screens": screens,
        "flows": flows,
    }
    wf_block = {
        "type": "wireframe-showcase",
        "id": "prd-wireframes",
        "mode": "wireframe",
        "title": "핵심 화면 · 컴포넌트 인터랙티브 와이어프레임",
        "subtitle": "웹 16:10 / 모바일 390px 전환, 상태별 동작 해설, 지도 동 클러스터·서브탭·화면 간 점프를 직접 조작해 확인할 수 있습니다.",
        "groups": groups if len(groups) > 1 else [],
        "screens": screens,
        "flows": flows,
    }
    return uf_block, wf_block


def _compile_erd_schema(schema: dict[str, Any]) -> dict[str, Any]:
    """Normalize spec['erdSchema'] into an erd-diagram block for erd-visualization-designer."""
    tones = ["slate", "blue", "sky", "pink", "indigo"]
    dom_map: dict[str, dict[str, str]] = {}
    tables = []
    for t in (schema.get("tables") or []):
        did = str(t.get("domain") or "core")
        if did not in dom_map:
            dom_map[did] = {"id": did, "title": str(t.get("domainLabel") or did), "tone": tones[len(dom_map) % len(tones)]}
        tname = str(t.get("name") or t.get("id") or "table")
        tables.append({
            "id": str(t.get("id") or tname),
            "name": tname,
            "domain": did,
            "badge": str(t.get("domainLabel") or ""),
            "summary": str(t.get("summary") or ""),
            "columns": list(t.get("columns") or []),
            "constraints": list(t.get("constraints") or []),
        })
    relations = []
    for rel in (schema.get("relations") or []):
        lbl = str(rel.get("label") or rel.get("detail") or "")
        from_col = str(rel.get("fromColumn") or "id")
        to_col = str(rel.get("toColumn") or "")
        if not to_col and "→" in lbl:
            left = lbl.split("→", 1)[0].strip()
            to_col = left.split(".")[-1].strip()
        relations.append({
            "from": rel.get("from"),
            "fromColumn": from_col,
            "to": rel.get("to"),
            "toColumn": to_col or "id",
            "cardinality": rel.get("cardinality") or "1:N",
            "kind": rel.get("kind") or "fk",
            "detail": lbl,
        })
    return {
        "type": "erd-diagram",
        "id": "prd-erd-diagram",
        "title": f"{len(tables)}테이블 데이터 모델 & 관계 (ERD)",
        "subtitle": "핵심 키 / 전체 컬럼 토글, 도메인 모듈 필터, 테이블 클릭 시 직교 까치발(Crow's Foot) 경로 추적을 지원합니다.",
        "domains": list(dom_map.values()),
        "tables": tables,
        "relations": relations,
    }

def deck_to_report(spec: dict[str, Any]) -> dict[str, Any]:
    """Map the PRD deck schema onto the generic report schema (sections of blocks)."""
    num, fmt, is_done, tagc = ENGINE._num, ENGINE._fmt, ENGINE._is_done, ENGINE._tag_class
    nar = spec.get("narrative") or {}
    asis, tobe, race = spec.get("asIs") or {}, spec.get("toBe") or {}, spec.get("raceSimulator") or {}
    sections: list[dict[str, Any]] = []
    before_after = spec.get("beforeAfter") or {}
    selected_comparison = bool(before_after)

    # 01 numbers
    blocks: list[dict[str, Any]] = []
    takeaway = None
    if not selected_comparison and race.get("asIs") and race.get("toBe"):
        a_sec, b_sec = num(race["asIs"].get("sec")) or 0, num(race["toBe"].get("sec")) or 0
        tgt = num(race.get("targetSec"))
        ring = None
        if tgt is not None and a_sec > tgt:
            ring = {"pct": max(0.0, min(1.0, (a_sec - b_sec) / (a_sec - tgt))) * 100, "label": "목표까지\n도달".replace("\n", " ")}
        rows = [
            {"label": race["asIs"].get("label"), "value": a_sec, "unit": "초", "note": f'{race["asIs"].get("units", "")} — {race["asIs"].get("detail", "")}', "kind": "before"},
            {"label": race["toBe"].get("label"), "value": b_sec, "unit": "초", "note": f'{race["toBe"].get("units", "")} — {race["toBe"].get("detail", "")}', "kind": "after"},
        ]
        blocks.append({"type": "compare-bars", "rows": rows, "max": num(race.get("maxSec")) or a_sec or 1,
                       "target": {"value": tgt, "label": f"목표 {fmt(tgt)}초"} if tgt else None, "ring": ring})
        gain = (a_sec - b_sec) / a_sec * 100 if a_sec else 0
        takeaway = {"msg": f"**{race.get('deltaLabel', '')}** — {race.get('title', '')}",
                    "stats": [{"value": f"{gain:.1f}", "label": "개선 전 대비 단축", "unit": "%", "decimals": 1}, {"value": a_sec, "label": "개선 전", "unit": "초"}, {"value": b_sec, "label": "개선 후", "unit": "초"}]}
    if race.get("caption") or spec.get("calibrationNote"):
        blocks.append({"type": "statement", "text": f'{race.get("caption", "")} {spec.get("calibrationNote", "")}'.strip()})
    if blocks:
        sections.append({"id": "rp-numbers", "nav": "숫자로 보기", "title": "먼저, 숫자로 보면", "takeaway": takeaway, "story": nar.get("numbers"), "blocks": blocks})

    # 02 problem -> solution
    if not selected_comparison and (asis or tobe):
        sections.append({"id": "rp-problem", "nav": "왜 바꾸나", "title": "왜 바꾸는가",
                         "takeaway": {"msg": spec.get("problemTakeaway", "현재의 불편과 **바꿀 동작**을 함께 살펴봅니다."), "stats": []},
                         "story": nar.get("problem"),
                         "blocks": [{"type": "compare-ba", "before": {"badge": asis.get("badge", "AS-IS"), "title": asis.get("title"), "text": asis.get("summary")},
                                     "after": {"badge": tobe.get("badge", "TO-BE"), "title": tobe.get("title"), "text": tobe.get("summary")}}]})

    # 03 users
    cj = spec.get("customerJourney") or {}
    if cj:
        personas, steps = cj.get("personas", []), cj.get("journeySteps", [])
        blocks = [{"type": "people", "items": [{"name": p.get("name"), "sub": f'{p.get("segment", "")} · {p.get("context", "")}', "pain": p.get("pain"), "relief": p.get("relief"), "tags": p.get("features", [])} for p in personas]}]
        if steps and cj.get("showJourneyDiagram"):
            blocks.append({"type": "journey", "steps": [{"label": s.get("stage"), "sub": s.get("featureId")} for s in steps]})
        if steps and cj.get("showBeforeAfterTimeline") and not selected_comparison:
            blocks.append({"type": "timeline-ba", "title": "요청부터 결과까지, 단계별로",
                           "items": [{"title": s.get("stage"), "tag": s.get("featureId", ""), "before": s.get("beforePain"), "after": s.get("afterRelief"), "why": s.get("whyExists", "")} for s in steps]})
        wf = spec.get("wireframeShowcase") or cj.get("wireframeShowcase")
        uf_block = None
        wf_block = None
        if isinstance(wf, dict):
            wf_block = deepcopy(wf)
            wf_block.setdefault("type", "wireframe-showcase")
            wf_block["mode"] = "wireframe"
            wf_block["id"] = "prd-wireframes"
            uf_block = deepcopy(wf_block)
            uf_block.update({"id": "prd-user-flow", "mode": "user-flow", "target_wireframe_id": "prd-wireframes", "title": ""})
            uf_block.pop("subtitle", None)
            flow_ids = set(wf.get("flowScreenIds") or [])
            if flow_ids:
                uf_block["screens"] = [screen for screen in uf_block.get("screens", []) if screen.get("id") in flow_ids]
                uf_block["flows"] = [edge for edge in uf_block.get("flows", []) if edge.get("from") in flow_ids and edge.get("to") in flow_ids]
        elif isinstance(spec.get("wireframes"), list) and spec["wireframes"]:
            uf_block, wf_block = _compile_wireframes_list(spec["wireframes"], spec)
        sections.append({"id": "rp-users", "nav": "사용자와 사용 장면", "title": cj.get("title", "누가 어떤 상황에서 사용하는가"),
                         "takeaway": {"msg": cj.get("takeaway", cj.get("subtitle", "사용 장면에 따라 **필요한 근거**가 달라집니다.")), "stats": [{"value": len(personas), "label": "영향받는 사용자 유형", "unit": "유형"}] + ([{"value": len(steps), "label": "여정 단계", "unit": "단계"}] if steps and cj.get("showJourneyDiagram") else [])},
                         "story": nar.get("users"), "blocks": blocks})
        if uf_block and wf_block:
            sections.append({"id": "rp-user-flow", "nav": "화면 이동", "title": "어떤 순서로 집과 지원을 살펴보는가",
                             "blocks": [uf_block]})
            sections.append({"id": "rp-wireframes", "nav": "화면 설계", "title": "각 단계에서 무엇을 보고 조작하는가",
                             "blocks": [wf_block]})

    # Explicit, selectable before/after visualization. Omit the whole section when absent.
    if selected_comparison:
        comparison_style = before_after.get("style")
        comparison_title = before_after.get("title") or "전·후 변화"
        if comparison_style == "timeline":
            items = before_after.get("items") or []
            if not items or any(not item.get("before") or not item.get("after") for item in items):
                raise ValueError("beforeAfter timeline requires items with before and after")
            comparison_block = {"type": "timeline-ba", "title": comparison_title, "items": items}
        elif comparison_style == "cards":
            before, after = before_after.get("before") or {}, before_after.get("after") or {}
            if not before.get("title") or not after.get("title"):
                raise ValueError("beforeAfter cards requires before.title and after.title")
            comparison_block = {"type": "compare-ba", "before": before, "after": after}
        elif comparison_style == "metric-bars":
            metrics = before_after.get("metrics") or []
            if not metrics or any(num(item.get("before")) is None or num(item.get("after")) is None for item in metrics):
                raise ValueError("beforeAfter metric-bars requires numeric before and after for each metric")
            rows = [row for item in metrics for row in (
                {"label": f'{item.get("label", "지표")} · 전', "value": num(item["before"]), "unit": item.get("unit", ""), "kind": "before"},
                {"label": f'{item.get("label", "지표")} · 후', "value": num(item["after"]), "unit": item.get("unit", ""), "kind": "after"},
            )]
            max_value = max(float(row["value"]) for row in rows) or 1
            comparison_block = {"type": "compare-bars", "rows": rows, "max": max_value}
        else:
            raise ValueError("beforeAfter.style must be timeline, cards, or metric-bars")
        sections.append({"id": "rp-before-after", "nav": "변화 비교", "title": comparison_title,
                         "story": before_after.get("context"), "blocks": [comparison_block]})

    # 03b features: what each FEAT-* actually does
    feats = spec.get("features", [])
    if feats:
        pending = sum(1 for f in feats if not is_done(f.get("status", "")))
        sections.append({"id": "rp-features", "nav": "기능별 동작과 효과", "title": "각 기능은 어떻게 불편을 줄이는가",
                         "lead": "코드 읽는 법: F1은 지도·실거래·월 지출, F2는 정책·공고, INT는 두 영역의 연결입니다. FEAT는 기능(Feature), 마지막 숫자는 해당 영역의 기능 순번입니다. 예를 들어 F2-FEAT-02는 정책·공고 영역의 두 번째 기능입니다.",
                         "takeaway": {"msg": f"불편은 **{len(feats)}개 기능**으로 나뉘어 풀리고, 기능마다 **무엇을 하고 어떻게 동작하는지** 정리했습니다", "stats": [{"value": len(feats), "label": "기능(FEAT)", "unit": "개"}, {"value": pending, "label": "진행 중·제안", "unit": "개"}]},
                         "story": nar.get("features"), "blocks": [{"type": "features", "items": feats}]})

    # 04 benchmarks
    bms = spec.get("benchmarks", [])
    if bms:
        benchmark_mode = str(spec.get("benchmarkMode") or "measured").lower()
        if benchmark_mode not in {"measured", "planned", "draft"}:
            raise ValueError("benchmarkMode must be measured, planned, or draft")
        def gain_of(x: dict[str, Any]) -> float:
            return 1 - (num(x.get("after")) or 0) / (num(x.get("before")) or 1)
        if benchmark_mode == "measured":
            best = max(bms, key=gain_of)
            sections.append({"id": "rp-bench", "nav": "실측 변화", "title": "실측으로 확인한 변화",
                             "lead": "동일 조건의 측정 전·후 데이터를 비교한 결과입니다. 대조 조건·기간·표본은 각 항목의 근거를 확인하세요.",
                             "takeaway": {"msg": f"가장 크게 줄어든 항목은 **{best.get('name')}**", "stats": [{"value": f"{gain_of(best) * 100:.1f}", "label": "최대 변화", "unit": "%", "decimals": 1}, {"value": len(bms), "label": "측정 항목", "unit": "개"}]},
                             "story": nar.get("bench"), "blocks": [{"type": "paired-bars", "rows": bms, "mode": "measured"}]})
        else:
            sections.append({"id": "rp-bench", "nav": "측정 계획", "title": "측정 전 계획",
                             "lead": "현재 값은 설계 범위와 목표를 설명하기 위한 값입니다. 대조군·동일 조건의 운영 측정 전에는 변화율을 계산하지 않습니다.",
                             "takeaway": {"msg": "운영 데이터가 쌓인 뒤 동일 조건으로 비교합니다.", "stats": [{"value": len(bms), "label": "측정 예정 항목", "unit": "개"}]},
                             "story": nar.get("bench"), "blocks": [{"type": "paired-bars", "rows": bms, "mode": benchmark_mode}]})

    # 05 states & scope
    states, ucs = spec.get("states", []), spec.get("useCases", [])
    if states or spec.get("inScope"):
        blocks = []
        if spec.get("stateView"):
            blocks.append(deepcopy(spec["stateView"]))
        elif states:
            blocks.append({"type": "states", "items": states})
            blocks.append({"type": "table", "headers": ["상태", "의미와 처리"], "rows": [[{"tag": st.get("badge", "")}, st.get("desc", "")] for st in states]})
        if ucs:
            blocks.append({"type": "table", "title": "주요 사용 시나리오", "headers": ["ID", "누가", "흐름", "결과"], "rows": [[{"mono": u.get("id")}, u.get("actor"), u.get("flow"), u.get("outcome")] for u in ucs]})
        if spec.get("inScope") or spec.get("outOfScope"):
            blocks.append({"type": "two-lists", "left": {"title": "이번에 하는 것", "items": spec.get("inScope", [])}, "right": {"title": "이번에 하지 않는 것", "items": spec.get("outOfScope", [])}})
        sections.append({"id": "rp-scope", "nav": "판정 기준", "title": "어떤 상태를 어떻게 판정하는가",
                         "takeaway": {"msg": "표본과 실행 상태에 따라 **성공으로 보지 않는 경우**를 먼저 정해 두었습니다", "stats": [{"value": len(states), "label": "판정 상태", "unit": "개"}, {"value": len(ucs), "label": "사용 시나리오", "unit": "개"}]},
                         "story": nar.get("scope"), "blocks": blocks})

    # 06 architecture
    seq, contracts = spec.get("sequenceSteps", []), spec.get("contracts", [])
    views = spec.get("architectureViews", [])
    if not isinstance(views, list):
        raise ValueError("architectureViews must be a list of graph-canvas blocks")
    for view in views:
        if not isinstance(view, dict) or view.get("type") not in ("graph-canvas", "runtime-sequence", "system-scene", "erd-diagram", "wireframe-showcase"):
            raise ValueError("architectureViews entries must be graph-canvas, runtime-sequence, system-scene, erd-diagram, or wireframe-showcase blocks")
    erd = spec.get("erdDiagram")
    if not isinstance(erd, dict) and isinstance(spec.get("erdSchema"), dict) and spec["erdSchema"].get("tables"):
        erd = _compile_erd_schema(spec["erdSchema"])
    has_erd_diagram = isinstance(erd, dict) or any(v.get("type") == "erd-diagram" for v in views)
    if seq or contracts or spec.get("c4Nodes") or views or erd:
        blocks = []
        # Preserve authored boundaries, evidence, labels and steps without flattening.
        # When an erd-diagram (erd-visualization-designer) is present, drop legacy graph-canvas ERD duplicates.
        for view in views:
            if has_erd_diagram and view.get("type") == "graph-canvas":
                vid = str(view.get("id") or "").lower()
                vtitle = str(view.get("title") or "").lower()
                if "erd" in vid or "erd" in vtitle:
                    continue
            blocks.append(deepcopy(view))
        if isinstance(erd, dict):
            erd_block = deepcopy(erd)
            erd_block.setdefault("type", "erd-diagram")
            blocks.append(erd_block)
        if spec.get("c4Nodes") and not views:
            blocks.append({"type": "flow", "id": "fig-c4", "nodes": spec["c4Nodes"], "edges": spec.get("c4Edges", []), "steps": seq,
                           "caption": "구성요소와 요청이 흐르는 경로", "note": "실선은 현행, 점선 상자는 제안한 후보 계층이에요. 파란 신호가 단계 순서대로 경로를 따라 이동합니다."})
        if seq:
            blocks.append({"type": "signal-flow", "steps": [{"title": s.get("title"), "meta": f'{s.get("boundary", "")} · {s.get("guard", "")}', "text": s.get("detail")} for s in seq]})
        if contracts:
            blocks.append({"type": "table", "title": "지켜야 할 계약", "headers": ["ID", "계약", "보장", "실패 시"],
                           "rows": [[{"mono": c.get("id")}, {"bold": c.get("name"), "text": c.get("kind")}, c.get("guarantee"), c.get("errorRule")] for c in contracts]})
        sections.append({"id": "rp-arch", "nav": "동작 방식", "title": "시스템은 이렇게 움직입니다",
                         "takeaway": {"msg": "요청 하나가 **단계마다 가드를 통과**하며 흐러갑니다".replace("흐러", "흘러"), "stats": [{"value": len(seq), "label": "실행 단계", "unit": "단계"}, {"value": len(contracts), "label": "지켜야 할 계약", "unit": "개"}]},
                         "story": nar.get("arch"), "blocks": blocks})

    # 07 risks
    fails, reqs = spec.get("failures", []), spec.get("requirements", [])
    if fails or reqs:
        okc = sum(1 for f in fails if tagc(f.get("status", "")) == "ok")
        warnc = sum(1 for f in fails if tagc(f.get("status", "")) == "warn")
        pr: dict[str, int] = {}
        for r in reqs:
            pr[r.get("priority", "-")] = pr.get(r.get("priority", "-"), 0) + 1
        ptone = {"P0": "danger", "P1": "accent", "P2": "warn"}
        items = [{"parts": [{"value": okc, "tone": "ok", "label": "방어 확인"}, {"value": warnc, "tone": "warn", "label": "미검증"}, {"value": len(fails) - okc - warnc, "tone": "muted", "label": "제안·기타"}], "big": f"{okc}/{len(fails)}", "small": "위험 방어"}]
        if reqs:
            items.append({"parts": [{"value": v, "tone": ptone.get(k, "muted"), "label": k} for k, v in sorted(pr.items())], "big": str(len(reqs)), "small": "요구사항"})
        blocks = [{"type": "donuts", "items": items},
                  {"type": "table", "headers": ["ID", "위험", "방어 설계", "상태"], "rows": [[{"mono": f.get("id")}, {"bold": f.get("title"), "text": f.get("risk")}, f.get("defense"), {"tag": f.get("status", "")}] for f in fails]}]
        if reqs:
            blocks.append({"type": "table", "title": "요구사항과 검증 방법", "headers": ["ID", "우선순위", "요구사항", "검증"],
                           "rows": [[{"mono": r.get("id")}, {"tag": r.get("priority", ""), "cls": "danger" if r.get("priority") == "P0" else ""}, r.get("title"), {"mono": r.get("verify")}] for r in reqs]})
        sections.append({"id": "rp-risk", "nav": "위험과 방어", "title": "무엇이 잘못될 수 있고, 어떻게 막는가",
                         "takeaway": {"msg": f"위험 **{len(fails)}건** 중 **{okc}건**은 방어가 확인됐습니다", "stats": [{"value": len(fails), "label": "식별한 위험", "unit": "건"}, {"value": okc, "label": "방어 확인", "unit": "건"}, {"value": len(reqs), "label": "요구사항", "unit": "개"}]},
                         "story": nar.get("risk"), "blocks": blocks})

    # 08 plan
    decs, waves = spec.get("decisions", []), spec.get("waves", [])
    if decs or waves:
        done = sum(1 for w in waves if is_done(w.get("status", "")))
        lane_count: dict[str, int] = {}
        for w in waves:
            lane_count[w.get("lane", "w1")] = lane_count.get(w.get("lane", "w1"), 0) + 1
        par = sum(v for v in lane_count.values() if v > 1)
        pct = done / len(waves) * 100 if waves else 0
        blocks = [{"type": "progress", "value": pct, "label": "구현 진행률"}]
        if waves:
            blocks.append({"type": "dag", "nodes": waves})
            blocks.append({"type": "table", "headers": ["Wave", "상태", "선행", "독립 검증", "즉시 롤백"],
                           "rows": [[{"mono": w.get("id")}, {"tag": w.get("status", "")}, ", ".join(w.get("dependsOn") or []) or "없음", w.get("gate"), w.get("rollback")] for w in waves]})
        if decs:
            blocks.append({"type": "table", "title": "확정한 결정", "headers": ["ID", "주제", "결정", "근거 상태"],
                           "rows": [[{"mono": d.get("id")}, {"bold": d.get("topic")}, d.get("chosen"), {"tag": d.get("status", "")}] for d in decs]})
        sections.append({"id": "rp-plan", "nav": "실행 계획", "title": "결정한 것과 실행 순서",
                         "takeaway": {"msg": f"구현은 **{len(waves)}개 Wave**로 나뉘고 지금 **{done}개**가 끝났어요", "stats": [{"value": f"{pct:.0f}", "label": "구현 진행률", "unit": "%"}, {"value": par, "label": "동시에 진행 가능", "unit": "개"}, {"value": len(decs), "label": "확정한 결정", "unit": "개"}]},
                         "story": nar.get("plan"), "blocks": blocks})

    return {
        "meta": {"eyebrow": spec.get("eyebrow", "PRD REPORT"), "status": spec.get("status", ""), "title": spec.get("title", ""), "subtitle": spec.get("subtitle", ""),
                 "path": spec.get("packagePath"), "source": spec.get("sourceRef")},
        "intro": nar.get("intro"), "kpis": spec.get("kpis", []), "sections": sections, "outro": nar.get("outro"), "notes": spec.get("speakerNotes", []),
        "footer": "",
    }


def build_report_html(spec: dict[str, Any]) -> str:
    return ENGINE.render_article(deck_to_report(spec))


def collect_reference_sources(package_dir: Path, output_dir: Path) -> dict[str, Any]:
    """Only link IDs actually defined in the package's canonical source tables."""
    result = {}
    candidates = [
        ("REQ-", "quality/task-success-and-test-plan.md", "수용 기준 원문"),
        ("DEC-", "reasoning/decision-log.md", "결정 근거 원문"),
        ("WAVE-", "delivery/implementation-waves.md", "구현 계획 원문"),
        ("FAIL-", "quality/task-success-and-test-plan.md", "실패 방어 원문"),
    ]
    for prefix, relative, label in candidates:
        path = package_dir / relative
        if not path.is_file():
            continue
        for line_no, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
            if not line.lstrip().startswith("|"):
                continue
            first = line.split("|", 2)[1].strip().strip("*` ")
            if first.startswith(prefix) and re.fullmatch(r"(?:REQ-|DEC-|WAVE-|FAIL-)\d+[A-Z]?", first):
                result[first] = {"href": quote(Path(os.path.relpath(path, output_dir)).as_posix(), safe="/"), "label": f"{label}: {relative} ({line_no}행)"}
    return result


def render_prd_html(pkg_dir: Path, deck_json_path: Path, output_path: Path, theme: str = "light", deck_output: Path | None = None, deck_profile: str = "talk", react: bool = False) -> dict[str, Any]:
    spec: dict[str, Any] = json.loads(deck_json_path.read_text(encoding="utf-8"))
    report = deck_to_report(spec)
    report["referenceSources"] = collect_reference_sources(pkg_dir, output_path.parent)
    rendered = ENGINE.render_document(report, theme)
    if react:
        from enhance_react_graphs import enhance_document
        rendered = enhance_document(rendered, report)
    output_path.write_text(rendered, encoding="utf-8")
    small = find_small_fonts(rendered)
    res: dict[str, Any] = {
        "small_fonts": small,
        "output": str(output_path),
        "bytes": len(rendered.encode("utf-8")),
        "lines": len(rendered.splitlines()),
        "sections": len(report["sections"]),
    }
    if deck_output is not None:
        deck_html = ENGINE.render_deck_document(report, theme, deck_profile)
        deck_output.write_text(deck_html, encoding="utf-8")
        res["deck_output"] = str(deck_output)
        res["small_fonts_deck"] = find_small_fonts(deck_html)
    return res


def main() -> int:
    ap = argparse.ArgumentParser(description="Compile prd-deck.json into the animated white reading report (prd.html), optionally also a slide deck.")
    ap.add_argument("--package-dir", type=Path, required=True, help="Feature or engineering package directory")
    ap.add_argument("--deck-json", type=Path, required=True, help="Structured prd-deck.json specification file")
    ap.add_argument("--output", type=Path, default=None, help="Output HTML file path (defaults to <package-dir>/prd.html)")
    ap.add_argument("--deck-output", type=Path, default=None, help="Also write a presentation deck (same content as slides), e.g. <package-dir>/prd.deck.html")
    ap.add_argument("--deck-profile", choices=("talk", "full"), default="talk", help="deck density: talk (default) = section opener + one headline visual per section, full = every visual/table")
    ap.add_argument("--theme", choices=("light", "dark"), default="light", help="Initial theme")
    ap.add_argument("--react", action="store_true", help="Embed React graph islands in the standalone reading report; deck output remains unchanged")
    ap.add_argument("--mode", default=None, help="DEPRECATED: the Keynote stage mode was removed; ignored")
    args = ap.parse_args()
    if args.mode:
        print("note: --mode is deprecated and ignored (the reading report is the only prd.html view; use --deck-output for slides).", file=sys.stderr)

    pkg_dir = args.package_dir.resolve()
    out = args.output.resolve() if args.output else (pkg_dir / "prd.html")
    deck_out = args.deck_output.resolve() if args.deck_output else None
    res = render_prd_html(pkg_dir, args.deck_json.resolve(), out, theme=args.theme, deck_output=deck_out, deck_profile=args.deck_profile, react=args.react)
    print(json.dumps(res, ensure_ascii=False, indent=2))
    bad = res["small_fonts"] + res.get("small_fonts_deck", [])
    if bad:
        print(f"ERROR: {len(bad)} font-size declaration(s) below {MIN_FONT_PX:g}px were generated — fix the engine, do not ship.", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
