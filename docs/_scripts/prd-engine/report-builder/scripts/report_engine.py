#!/usr/bin/env python3
"""report-builder engine: report.json -> Toss/Medium-style animated data report (HTML).

Public API
    render_article(report) -> '<article class="rp">…</article>' (embeddable; needs ARTICLE_CSS + REPORT_JS)
    render_document(report, theme) -> standalone HTML file
    ARTICLE_CSS, REPORT_JS, TOKENS_CSS, BLOCK_TYPES, VISUAL_TYPES, render_block, find_small_fonts

Design contract (see references/report-design-contract.md)
    pure-white canvas · near-black text · dark takeaway band per section · Medium-style story prose ·
    visualized structure (flow / states / dag / donut / bars / ring) · scroll-linked motion with
    prefers-reduced-motion fallback · every font-size >= 13px.
"""

from __future__ import annotations

import html
import base64
import json
import re
from typing import Any
from evidence_links import link_evidence_ids, CSS as EVIDENCE_CSS
from erd_diagram import render_erd_diagram, CSS as ERD_CSS, JS as ERD_JS
from runtime_sequence import render_runtime_sequence, CSS as SEQUENCE_CSS, JS as SEQUENCE_JS
from system_scene import render_system_scene, CSS as SCENE_CSS, JS as SCENE_JS
from wireframe_showcase import render_wireframe_showcase, CSS as WIREFRAME_CSS, JS as WIREFRAME_JS

MIN_FONT_PX = 13.0
FONT_SIZE_RX = re.compile(r"""(?<![\w\[*=-])font-size\s*[:=]\s*["']?\s*([0-9]*\.?[0-9]+)\s*(px|rem|em)?""", re.IGNORECASE)

TOKENS_CSS = r"""
  :root, [data-theme="light"] {
    --bg-canvas: #f5f5f7;
    --bg-stage: #ffffff;
    --bg-surface: #f9f9fb;
    --bg-subtle: #efeff4;
    --bg-pill: #e5e5ea;
    --bg-pill-thumb: #ffffff;
    --bg-hud: rgba(255, 255, 255, 0.82);
    --ink-primary: #1d1d1f;
    --ink-secondary: #3a3a3c;
    --ink-muted: #636366;
    --line-hair: rgba(0, 0, 0, 0.08);
    --line-strong: rgba(0, 0, 0, 0.16);
    --accent: #0071e3;
    --accent-soft: rgba(0, 113, 227, 0.10);
    --state-ok: #1d7d38;
    --state-warn: #9e6700;
    --state-danger: #d70015;
    --shadow-card: 0 10px 30px rgba(0, 0, 0, 0.045), 0 1px 2px rgba(0, 0, 0, 0.03);
    --shadow-stage: 0 24px 70px rgba(0, 0, 0, 0.08), 0 0 0 1px rgba(0, 0, 0, 0.06);
    --shadow-thumb: 0 2px 6px rgba(0, 0, 0, 0.12), 0 0 0 0.5px rgba(0, 0, 0, 0.06);
  }

  [data-theme="dark"] {
    --bg-canvas: #000000;
    --bg-stage: #111113;
    --bg-surface: #18181b;
    --bg-subtle: #232326;
    --bg-pill: #27272a;
    --bg-pill-thumb: #3a3a3f;
    --bg-hud: rgba(22, 22, 24, 0.82);
    --ink-primary: #f5f5f7;
    --ink-secondary: #a1a1a6;
    --ink-muted: #86868b;
    --line-hair: rgba(255, 255, 255, 0.10);
    --line-strong: rgba(255, 255, 255, 0.20);
    --accent: #2997ff;
    --accent-soft: rgba(41, 151, 255, 0.15);
    --state-ok: #30d158;
    --state-warn: #ffd60a;
    --state-danger: #ff453a;
    --shadow-card: 0 12px 32px rgba(0, 0, 0, 0.45);
    --shadow-stage: 0 28px 80px rgba(0, 0, 0, 0.65), 0 0 0 1px rgba(255, 255, 255, 0.10);
    --shadow-thumb: 0 2px 8px rgba(0, 0, 0, 0.45);
  }
"""

ARTICLE_CSS = r"""
  /* ================= REPORT VIEW v2 (데이터 리포트) =================
     한 줄기 읽기 흐름 + 섹션마다 검정 핵심 요약 밴드 + 수치 시각화(카운트업·막대·게이지·레인·신호 흐름)
     + 핵심 문구 하이라이트. 글자는 본문 17px / 부연 15px / 메타 14px 이상. */
  .report-progress { position: absolute; left: 0; bottom: -1px; height: 3px; width: 0; background: var(--accent); z-index: 2; transition: width 0.12s linear; }
  .rp-doc, .rp-hud, .deck-bar { --rp-text: #111113; --rp-text-2: #2c2c2e; --rp-muted: #55555a; --rp-dark: #111113; --rp-dark-2: #1c1c1f; --rp-on-dark: #f5f5f7; --rp-on-dark-2: #d1d1d6;
    --rp-good: #30d158; --rp-warn: #ffd60a; --rp-bad: #ff453a; --rp-acc: #2997ff; --rp-mark: rgba(255, 150, 190, 0.45); }
  [data-theme="dark"] .rp-doc, [data-theme="dark"] .rp-hud, [data-theme="dark"] .deck-bar { --rp-text: #f5f5f7; --rp-text-2: #e5e5ea; --rp-muted: #b0b0b6; --rp-dark: #1c1c1f; --rp-dark-2: #26262a; --rp-mark: rgba(255, 120, 170, 0.38); }
  .rp { max-width: 1280px; width: 100%; margin: 0 auto; padding: 0 20px 110px; font-size: 17px; line-height: 1.8; color: var(--rp-text); letter-spacing: -0.012em; }
  .rp p { margin: 0 0 1.1em; } .rp b, .rp strong { font-weight: 700; }
  .rp mark, .rp .hl { background: linear-gradient(transparent 58%, var(--rp-mark) 58%); color: inherit; padding: 0 2px; font-weight: 700; border-radius: 2px; -webkit-box-decoration-break: clone; box-decoration-break: clone; }
  .rp .hn { font-weight: 800; color: var(--accent); font-variant-numeric: tabular-nums; }

  /* section nav (scroll-spy) */

  /* hero */
  .rp-hero { padding: 56px 0 8px; }
  .rp-kicker { display: inline-flex; gap: 8px; align-items: center; font-size: 14px; font-weight: 700; color: var(--accent); margin: 0 0 16px; }
  .rp-kicker .st { padding: 2px 10px; border-radius: 999px; background: var(--accent-soft); }
  .rp h1 { font-size: clamp(32px, 5.4vw, 46px); line-height: 1.22; letter-spacing: -0.04em; font-weight: 800; margin: 0 0 16px; }
  .rp .rp-sub { font-size: 20px; line-height: 1.6; color: var(--rp-text-2); margin: 0 0 18px; }
  .rp .rp-meta { font-size: 14px; line-height: 1.6; color: var(--rp-muted); margin: 0; }

  /* dark KPI band */
  .rp-band { margin: 28px 0 0; padding: 30px 28px 26px; border-radius: 24px; background: var(--rp-dark); color: var(--rp-on-dark); }
  .rp-band .t { font-size: 14px; font-weight: 700; color: var(--rp-on-dark-2); margin: 0 0 18px; }
  .rp-kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 22px 24px; }
  /* consistency: label / value / delta / note rows line up across KPIs even when a label wraps to two lines */
  @supports (grid-template-rows: subgrid) { .rp-kpi { display: grid; grid-row: span 5; grid-template-rows: subgrid; row-gap: 0; } }
  .rp-kpi .l { font-size: 14px; color: var(--rp-on-dark-2); font-weight: 600; margin: 0 0 4px; line-height: 1.4; }
  .rp-kpi .v { font-family: "SF Pro Display", -apple-system, BlinkMacSystemFont, "SF Pro Text", "Pretendard Variable", sans-serif; font-size: 48px; line-height: 1.05; font-weight: 700; letter-spacing: -0.04em; font-variant-numeric: tabular-nums; }
  .rp-kpi .v small { font-size: 18px; font-weight: 700; margin-left: 3px; color: var(--rp-on-dark-2); letter-spacing: 0; }
  .rp-kpi .d { font-size: 15px; font-weight: 700; margin: 6px 0 0; line-height: 1.4; }
  .rp-kpi .n { font-size: 14px; color: var(--rp-on-dark-2); margin: 3px 0 0; line-height: 1.5; }
  .rp-band .tone-ok, .rp-key .tone-ok { color: var(--rp-good); } .rp-band .tone-warn, .rp-key .tone-warn { color: var(--rp-warn); }
  .rp-band .tone-danger, .rp-key .tone-danger { color: var(--rp-bad); } .rp-band .tone-accent, .rp-key .tone-accent { color: var(--rp-acc); }
  .rp-band .tone-muted, .rp-key .tone-muted { color: var(--rp-on-dark-2); }

  /* sections */
  .rp section { margin-top: 84px; scroll-margin-top: 96px; }
  /* Netflix-style section header: giant outlined numeral + title on the right */
  .rp .sec-head { display: flex; align-items: center; gap: clamp(16px, 2.6vw, 34px); margin: 0 0 22px; }
  .rp .sec-no { flex: none; display: flex; align-items: baseline; gap: 7px; color: var(--rp-text); font-variant-numeric: tabular-nums; padding-right: clamp(14px, 2vw, 26px); border-right: 2px solid var(--line-hair); user-select: none; }
  .rp .sec-no b { font-family: "SF Pro Display", -apple-system, BlinkMacSystemFont, "SF Pro Text", "Pretendard Variable", sans-serif; font-size: clamp(48px, 6.6vw, 84px); line-height: 0.9; font-weight: 300; letter-spacing: -0.055em; font-variant-numeric: tabular-nums; }
  .rp .sec-no i { font-style: normal; font-size: clamp(15px, 1.5vw, 19px); font-weight: 700; color: var(--rp-muted); letter-spacing: 0; }
  .rp .sec-head h2 { margin: 0; }
  .rp h2 { font-size: clamp(25px, 3.6vw, 32px); line-height: 1.36; letter-spacing: -0.034em; font-weight: 800; margin: 0 0 14px; }
  .rp h3 { font-size: 20px; line-height: 1.5; font-weight: 800; margin: 40px 0 10px; letter-spacing: -0.02em; }
  .rp .rp-lead { font-size: 18px; color: var(--rp-text-2); margin: 0 0 18px; }
  .rp-key { display: flex; flex-wrap: wrap; gap: 18px 30px; align-items: flex-end; margin: 22px 0 8px; padding: 22px 26px; border-radius: 20px; background: var(--rp-dark); color: var(--rp-on-dark); }
  .rp-key .s .v { font-family: "SF Pro Display", -apple-system, BlinkMacSystemFont, "SF Pro Text", "Pretendard Variable", sans-serif; font-size: 40px; line-height: 1.05; font-weight: 700; letter-spacing: -0.035em; font-variant-numeric: tabular-nums; }
  .rp-key .s .v small { font-size: 17px; font-weight: 700; color: var(--rp-on-dark-2); margin-left: 2px; }
  .rp-key .s .l { font-size: 14px; color: var(--rp-on-dark-2); font-weight: 600; margin-top: 3px; line-height: 1.4; }
  .rp-key .msg { flex: 1 1 240px; font-size: 17px; line-height: 1.6; font-weight: 600; margin: 0; }
  .rp-key .msg b { color: var(--rp-acc); }

  /* race + gauge */
  .rp-race { display: grid; grid-template-columns: 1fr 168px; gap: 26px; align-items: center; margin: 26px 0 8px; }
  .rp-ring { position: relative; width: 168px; height: 168px; }
  .rp-ring svg { width: 100%; height: 100%; transform: rotate(-90deg); }
  .rp-ring .bg { stroke: var(--bg-subtle); } .rp-ring .fg { stroke: var(--accent); transition: stroke-dashoffset 1.3s cubic-bezier(0.22, 1, 0.36, 1); }
  .rp-ring .c { position: absolute; inset: 0; display: grid; place-content: center; text-align: center; }
  .rp-ring .c b { font-size: 34px; line-height: 1.1; font-weight: 800; letter-spacing: -0.03em; font-variant-numeric: tabular-nums; }
  .rp-ring .c b span { font-size: inherit; color: inherit; font-weight: inherit; line-height: inherit; }
  .rp-ring .c > span { font-size: 14px; color: var(--rp-muted); font-weight: 600; line-height: 1.35; }
  .rp .bar-row { margin: 0 0 22px; }
  .rp .bar-row .nm { display: flex; justify-content: space-between; gap: 12px; align-items: baseline; font-size: 16px; font-weight: 700; margin-bottom: 7px; line-height: 1.45; }
  .rp .bar-row .nm .val { font-size: 20px; font-weight: 800; font-variant-numeric: tabular-nums; white-space: nowrap; }
  .rp .track { position: relative; height: 18px; border-radius: 9px; background: var(--bg-subtle); margin: 6px 0; }
  .rp .fill { position: absolute; left: 0; top: 0; bottom: 0; border-radius: 9px; background: var(--line-strong); min-width: 6px; transition: width 1.1s cubic-bezier(0.22, 1, 0.36, 1); }
  .rp .fill.after { background: linear-gradient(90deg, var(--accent), var(--accent)); }
  .rp .target { position: absolute; top: -6px; bottom: -6px; width: 3px; border-radius: 2px; background: var(--state-danger); }
  .rp .bar-row .note { font-size: 14.5px; color: var(--rp-muted); line-height: 1.55; }
  .rp .rp-legend { display: flex; flex-wrap: wrap; gap: 6px 18px; font-size: 14px; color: var(--rp-text-2); margin-top: 4px; }
  .rp .rp-legend i { display: inline-block; width: 11px; height: 11px; border-radius: 3px; margin-right: 6px; vertical-align: -1px; background: var(--line-strong); }
  .rp .rp-legend i.a { background: var(--accent); } .rp .rp-legend i.t { background: var(--state-danger); width: 3px; border-radius: 0; }
  .rp .delta { display: inline-block; padding: 2px 10px; border-radius: 999px; font-size: 14px; font-weight: 800; background: rgba(48, 209, 88, 0.16); color: var(--state-ok); white-space: nowrap; }

  /* white canvas for the report + readable measure for prose */
  .rp p, .rp ul.plain, .rp .rp-lead, .rp .stmt { max-width: 880px; }
  .rp .stmt { margin: 26px 0; padding: 2px 0 2px 20px; border-left: 5px solid var(--rp-text); font-size: 19px; line-height: 1.65; font-weight: 700; color: var(--rp-text); }
  .rp .stmt .hn { color: var(--accent); }

  .rp .rp-chart { margin-top: 28px; }
  /* Medium-style story prose */
  .rp .story { max-width: 880px; margin: 26px 0 10px; font-size: 19.5px; line-height: 1.95; color: var(--rp-text); letter-spacing: -0.014em; }
  .rp .story p { margin: 0 0 1.5em; max-width: none; }
  .rp .story h3 { font-size: 22px; margin: 1.6em 0 0.5em; }
  .rp .story.intro { margin-top: 30px; font-size: 21px; }
  .rp .story.intro p:first-child { font-size: 23px; line-height: 1.75; font-weight: 600; }
  .rp .story.outro { margin-top: 80px; padding-top: 34px; border-top: 1px solid var(--line-hair); }
  .rp .story .hn { font-weight: 800; }
  .rp .story blockquote.pq { margin: 1.8em 0 1.9em; padding: 0 0 0 22px; border-left: 5px solid var(--accent); font-size: 28px; line-height: 1.5; font-weight: 800; letter-spacing: -0.03em; color: var(--rp-text); }
  .rp .story blockquote.pq .hn { color: var(--accent); }
  .rp .story blockquote.bq { margin: 1.4em 0 1.6em; padding: 16px 22px; border-left: 4px solid var(--rp-text); background: var(--bg-surface); border-radius: 0 14px 14px 0; font-size: 18.5px; line-height: 1.8; color: var(--rp-text); }
  .rp .story ol { margin: 0 0 1.5em; padding-left: 26px; } .rp .story ol li { margin: 0 0 0.6em; line-height: 1.85; }
  .rp .story mark.hl { padding: 0 3px; }

  /* inline code in prose */
  .rp code.ic { padding: 1px 7px; border-radius: 6px; background: #f0f1f4; color: #1d1d1f; font-family: "SF Mono", "JetBrains Mono", ui-monospace, Menlo, monospace; font-size: 15px; font-weight: 600; letter-spacing: 0; overflow-wrap: anywhere; }
  .rp .stmt code.ic, .rp .story blockquote code.ic { background: rgba(0, 0, 0, 0.07); }
  [data-theme="dark"] .rp code.ic { background: rgba(255, 255, 255, 0.12); color: #f5f5f7; }
  /* HTML/CSS flow (blog target) */
  .rp .hflow .hf { display: grid; gap: 12px; margin-top: 8px; }
  .rp .hf-row { display: flex; align-items: stretch; }
  .rp .hf-col { flex: 1 1 0; min-width: 0; display: flex; flex-direction: column; justify-content: center; gap: 12px; }
  .rp .hf-n { box-sizing: border-box; padding: 13px 12px 11px; border: 2px solid var(--line-strong); border-radius: 16px; background: var(--bg-surface); }
  .rp .hf-n.pr { border-style: dashed; }
  .rp .hf-n.act { animation-duration: var(--tt, 6s); animation-delay: var(--dl, 0s); animation-timing-function: linear; animation-iteration-count: infinite; }
  .rp .hf-n { overflow-wrap: break-word; }
  .rp .hf-n b { display: block; font-size: 17px; line-height: 1.4; font-weight: 800; color: var(--rp-text); letter-spacing: -0.02em; }
  .rp .hf-n .s { display: block; margin-top: 4px; font-size: 14.5px; line-height: 1.5; color: var(--rp-text-2); }
  .rp .hf-n .tg { display: block; margin-top: 8px; font-style: normal; font-size: 13.5px; font-weight: 700; color: var(--rp-muted); }
  /* connector: the arrow is drawn by pseudo-elements so the markup has no empty child (Tistory's editor deletes empty spans) */
  .rp .hf-e { position: relative; flex: 0 0 auto; min-width: 58px; padding: 0 3px; box-sizing: border-box; display: flex; align-items: center; justify-content: center; font-size: 13px; line-height: 0; color: transparent; }
  .rp .hf-e::after { content: ""; position: absolute; left: 3px; right: 7px; top: calc(50% - 1.5px); height: 3px; background: repeating-linear-gradient(90deg, var(--accent) 0 8px, transparent 8px 15px); background-size: 30px 3px; animation: hfm 1s linear infinite; }
  .rp .hf-e::before { content: ""; position: absolute; right: 1px; top: calc(50% - 6.5px); border-style: solid; border-width: 6.5px 0 6.5px 10px; border-color: transparent transparent transparent var(--accent); }
  .rp .hf-l { position: relative; z-index: 1; display: inline-block; transform: translateY(-17px); padding: 1px 10px; border: 1.5px solid var(--accent); border-radius: 999px; background: #fff; color: var(--accent); font-size: 13.5px; font-weight: 700; line-height: 1.5; white-space: nowrap; }
  .rp .hf-wrap { display: flex; justify-content: center; }
  .rp .hf-e.v { min-height: 54px; }
  @keyframes hfm { to { background-position: -30px 0; } } @keyframes hfmv { to { background-position: 0 30px; } }
  @media (max-width: 680px) {
    .rp .hf-row { flex-direction: column; }
    .rp .hf-e { min-width: 0; min-height: 54px; }
  }
  .rp .hf-e.v::after, .rp .hf-e.v::before { content: ""; }
  .rp .hf-e.v::after { left: calc(50% - 1.5px); right: auto; top: 3px; bottom: 8px; width: 3px; height: auto; background: repeating-linear-gradient(180deg, var(--accent) 0 8px, transparent 8px 15px); background-size: 3px 30px; animation: hfmv 1s linear infinite; }
  .rp .hf-e.v::before { right: auto; left: calc(50% - 6.5px); top: auto; bottom: 1px; border-width: 10px 6.5px 0 6.5px; border-color: var(--accent) transparent transparent transparent; }
  .rp .hf-e.v .hf-l { transform: translateX(calc(50% + 16px)); }
  @media (max-width: 680px) {
    .rp .hf-e::after { left: calc(50% - 1.5px); right: auto; top: 3px; bottom: 8px; width: 3px; height: auto; background: repeating-linear-gradient(180deg, var(--accent) 0 8px, transparent 8px 15px); background-size: 3px 30px; animation: hfmv 1s linear infinite; }
    .rp .hf-e::before { right: auto; left: calc(50% - 6.5px); top: auto; bottom: 1px; border-width: 10px 6.5px 0 6.5px; border-color: var(--accent) transparent transparent transparent; }
    .rp .hf-e .hf-l { transform: translateX(calc(50% + 16px)); }
  }
  @media (prefers-reduced-motion: reduce) { .rp .hf-e::after, .rp .hf-n.act { animation: none; } }

  /* compact feature grid (decks) */
  .rp .fgrid { margin: 10px 0 0; display: grid; grid-template-columns: repeat(auto-fit, minmax(330px, 1fr)); gap: 14px; }
  .rp .fcell { position: relative; display: grid; align-content: start; grid-auto-rows: min-content; gap: 6px; padding: 18px 20px; border: 1px solid var(--line-hair); border-radius: 18px; background: var(--bg-stage); text-decoration: none; color: var(--rp-text); transition: border-color 0.25s ease, box-shadow 0.25s ease; }
  .rp .fcell:hover { border-color: var(--rp-text); box-shadow: 0 10px 28px rgba(0, 0, 0, 0.08); }
  .rp .fcell .fid { justify-self: start; font-size: 13.5px; font-weight: 800; color: var(--bg-stage); background: var(--rp-text); border-radius: 999px; padding: 2px 11px; }
  .rp .fcell b { font-size: 18px; line-height: 1.4; } .rp .fcell .fd { font-size: 15.5px; line-height: 1.65; color: var(--rp-text-2); }
  .rp .fcell em { position: absolute; top: 16px; right: 18px; font-style: normal; font-size: 13.5px; font-weight: 700; color: var(--rp-muted); }

  /* code listing */
  .rp .codeblk { margin: 26px 0; border-radius: 16px; overflow: hidden; background: #f6f7f9; color: #1d1d1f; border: 1px solid #dfe2e8; }
  .rp .codeblk figcaption { display: flex; align-items: center; gap: 12px; padding: 10px 18px; background: #eceef2; border-bottom: 1px solid #dfe2e8; font-size: 13.5px; font-weight: 700; color: #3a3a3c; }
  .rp .codeblk .lang { padding: 1px 10px; border-radius: 999px; background: #d9dde5; color: #2c2c2e; text-transform: lowercase; letter-spacing: 0.02em; }
  .rp .codeblk .fn { font-family: "SF Mono", "JetBrains Mono", ui-monospace, Menlo, monospace; font-weight: 600; color: #1d1d1f; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .rp .codeblk pre { margin: 0; padding: 18px 22px; overflow-x: auto; font-family: "SF Mono", "JetBrains Mono", ui-monospace, Menlo, monospace; font-size: 14.5px; line-height: 1.75; tab-size: 2; white-space: pre; background: transparent; color: #1d1d1f; }
  .rp .codeblk code { font: inherit; background: none; padding: 0; color: #1d1d1f; }
  .rp .codeblk .cnote { margin: 0; padding: 12px 20px 14px; font-size: 15px; line-height: 1.7; color: #3a3a3c; border-top: 1px solid #dfe2e8; max-width: none; }
  .rp .codeblk .k { color: #0a58ca; font-weight: 600; } .rp .codeblk .s { color: #1a7f37; } .rp .codeblk .c { color: #6e6e73; font-style: italic; }
  .rp .codeblk .n { color: #b35900; } .rp .codeblk .a { color: #7a3fd1; }
  [data-theme="dark"] .rp .codeblk { background: #111113; color: #f5f5f7; border-color: #2c2c30; }
  [data-theme="dark"] .rp .codeblk figcaption { background: #1c1c1f; border-color: #2c2c30; color: #d1d1d6; }
  [data-theme="dark"] .rp .codeblk .lang { background: rgba(255,255,255,.12); color: #f5f5f7; } [data-theme="dark"] .rp .codeblk .fn, [data-theme="dark"] .rp .codeblk code, [data-theme="dark"] .rp .codeblk pre { color: #f5f5f7; }
  [data-theme="dark"] .rp .codeblk .cnote { color: #d1d1d6; border-color: rgba(255,255,255,.1); }
  [data-theme="dark"] .rp .codeblk .k { color: #7cb7ff; } [data-theme="dark"] .rp .codeblk .s { color: #8fd68f; } [data-theme="dark"] .rp .codeblk .c { color: #a1a1a6; } [data-theme="dark"] .rp .codeblk .n { color: #ffd479; } [data-theme="dark"] .rp .codeblk .a { color: #c8a6ff; }

  /* feature explanation list */
  .rp .x, .rp .y, .rp .feat, .rp .feat > *, .rp .feat dd { min-width: 0; overflow-wrap: anywhere; }
  .rp .feats { margin: 30px 0 6px; display: grid; gap: 16px; }
  .rp .feat { display: grid; grid-template-columns: 148px 1fr; gap: 24px; padding: 26px 28px; border: 0.7px solid var(--line-hair); border-radius: 22px; background: var(--bg-stage); scroll-margin-top: 130px; transition: box-shadow 0.25s ease, border-color 0.25s ease; }
  .rp .feat:target, .rp .feat:hover { border-color: var(--rp-text); box-shadow: 0 10px 34px rgba(0, 0, 0, 0.08); }
  .rp .feat .fid { align-self: start; font-size: 17px; font-weight: 800; letter-spacing: 0.01em; color: var(--bg-stage); background: var(--rp-text); border-radius: 14px; padding: 12px 10px; text-align: center; font-variant-numeric: tabular-nums; }
  .rp .feat .fid small { display: block; margin-top: 4px; font-size: 13px; font-weight: 700; opacity: 0.75; }
  .rp .feat h3 { margin: 0 0 6px; font-size: 22px; }
  .rp .feat .does { margin: 0 0 14px; font-size: 18px; line-height: 1.7; font-weight: 600; max-width: none; }
  .rp .feat dl { margin: 0; display: grid; grid-template-columns: 150px 1fr; gap: 8px 18px; }
  .rp .feat dt { font-size: 14.5px; font-weight: 800; color: var(--accent); padding-top: 3px; }
  .rp .feat dd { margin: 0; font-size: 16.5px; line-height: 1.75; color: var(--rp-text-2); }
  .rp a.fl { color: var(--accent); font-weight: 700; text-decoration: underline; text-underline-offset: 3px; text-decoration-thickness: 1.5px; }
  .rp a.tag { text-decoration: none; transition: background 0.2s ease, color 0.2s ease; }
  .rp a.tag:hover { background: var(--accent); color: #fff; }
  @media (max-width: 760px) { .rp .feat { grid-template-columns: 1fr; padding: 20px; } .rp .feat dl { grid-template-columns: 1fr; gap: 2px; } .rp .feat dt { margin-top: 8px; } .rp .sec-head { flex-direction: row; } }

  /* diagrams */
  .rp .fig { margin: 30px 0 10px; padding: 18px 18px 14px; border: 0.7px solid var(--line-hair); border-radius: 22px; background: var(--bg-stage); }
  .rp .fig figcaption { font-size: 16px; font-weight: 800; margin: 0 4px 8px; color: var(--rp-text); }
  .rp .fig svg { width: 100%; height: auto; display: block; overflow: visible; }
  .rp .fig svg text { font-family: inherit; letter-spacing: -0.01em; }
  .rp .fig-note { margin: 8px 4px 0; font-size: 14.5px; color: var(--rp-muted); max-width: none; }
  .rp .dash-flow { stroke-dasharray: 8 7; animation: rpDash 1.1s linear infinite; }
  @keyframes rpDash { to { stroke-dashoffset: -15; } }
  .rp .donuts { display: flex; flex-wrap: wrap; gap: 28px 56px; margin: 26px 0 6px; }
  .rp .donut { display: flex; align-items: flex-start; gap: 22px; }
  .rp .donut .ring { position: relative; width: 150px; height: 150px; flex: none; }
  .rp .donut .ring svg { width: 100%; height: 100%; }
  .rp .donut .seg { transition: stroke-dasharray 1.2s cubic-bezier(0.22, 1, 0.36, 1); }
  html.rp-js .rp .donut:not(.in) .seg { stroke-dasharray: 0 340 !important; }
  .rp .donut .c { position: absolute; inset: 0; display: grid; place-content: center; text-align: center; }
  .rp .donut .c b { font-size: 30px; line-height: 1.1; font-weight: 800; font-variant-numeric: tabular-nums; }
  .rp .donut .c span { font-size: 14px; color: var(--rp-muted); font-weight: 600; }
  .rp .donut ul { list-style: none; margin: 0; padding: 24px 0 0; font-size: 16px; line-height: 1.9; }
  .rp .donut li i { display: inline-block; width: 12px; height: 12px; border-radius: 50%; margin-right: 8px; vertical-align: -1px; }
  .rp .donut li b { margin-left: 4px; font-variant-numeric: tabular-nums; }

  /* before → after */
  .rp-ba { display: grid; grid-template-columns: 1fr 44px 1fr; gap: 0; align-items: stretch; margin: 24px 0 0; }
  .rp-ba .a, .rp-ba .b { padding: 22px 22px 18px; border-radius: 18px; }
  .rp-ba .a { background: var(--bg-subtle); } .rp-ba .b { background: var(--accent-soft); box-shadow: inset 0 0 0 2px var(--accent); }
  .rp-ba .arr { display: grid; place-items: center; font-size: 26px; font-weight: 800; color: var(--accent); }
  .rp-ba .lb { font-size: 14px; font-weight: 800; color: var(--rp-muted); margin: 0 0 6px; } .rp-ba .b .lb { color: var(--accent); }
  .rp-ba h3 { margin: 0 0 8px; font-size: 19px; line-height: 1.45; }
  .rp-ba p { font-size: 16px; line-height: 1.7; margin: 0; color: var(--rp-text-2); }

  /* people & journey */
  .who { margin: 26px 0 0; padding-top: 22px; border-top: 0.7px solid var(--line-hair); }
  .who .nm { font-size: 20px; font-weight: 800; letter-spacing: -0.02em; margin: 0 0 2px; }
  .who .sg { font-size: 15px; color: var(--rp-muted); margin: 0 0 12px; }
  .who .pr { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
  .who .pr > div { padding: 14px 16px; border-radius: 14px; font-size: 16px; line-height: 1.65; }
  .who .pr .p { background: rgba(215, 0, 21, 0.07); } .who .pr .r { background: var(--accent-soft); }
  .who .pr small { display: block; font-size: 14px; font-weight: 800; margin-bottom: 4px; } .who .pr .p small { color: var(--state-danger); } .who .pr .r small { color: var(--accent); }
  .rp ol.tl { list-style: none; margin: 26px 0 0; padding: 0 0 0 30px; position: relative; }
  .rp ol.tl::before { content: ""; position: absolute; left: 7px; top: 8px; bottom: 8px; width: 3px; border-radius: 2px; background: var(--line-hair); }
  .rp ol.tl .ln { position: absolute; left: 7px; top: 8px; width: 3px; height: 0; border-radius: 2px; background: var(--accent); transition: height 1.4s cubic-bezier(0.22, 1, 0.36, 1); }
  .rp ol.tl li { position: relative; padding: 0 0 26px; }
  .rp ol.tl li::before { content: ""; position: absolute; left: -30px; top: 8px; width: 17px; height: 17px; border-radius: 50%; background: var(--bg-stage); border: 4px solid var(--accent); box-sizing: border-box; }
  .rp ol.tl .st { font-size: 18px; font-weight: 800; margin: 0 0 6px; } .rp ol.tl .st em { font-style: normal; font-size: 14px; font-weight: 700; color: var(--accent); margin-left: 8px; }
  .rp ol.tl .ba { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
  .rp ol.tl .ba div { padding: 10px 14px; border-radius: 12px; font-size: 15.5px; line-height: 1.6; }
  .rp ol.tl .ba .x { background: var(--bg-subtle); color: var(--rp-text-2); } .rp ol.tl .ba .y { background: var(--accent-soft); font-weight: 600; }
  .rp ol.tl .ba small { display: block; font-size: 13.5px; font-weight: 800; margin-bottom: 2px; color: var(--rp-muted); } .rp ol.tl .ba .y small { color: var(--accent); }
  .rp ol.tl .why { font-size: 15px; color: var(--rp-muted); margin: 6px 0 0; }

  /* tables, tags */
  .tbl-wrap { overflow-x: auto; margin: 18px -4px 0; padding: 0 4px; }
  .rp table { width: 100%; border-collapse: collapse; font-size: 16px; line-height: 1.55; font-variant-numeric: tabular-nums; }
  .rp th { text-align: left; font-size: 14px; font-weight: 800; color: var(--bg-stage); background: var(--ink-primary); padding: 9px 12px; white-space: nowrap; }
  .rp th:first-child { border-radius: 10px 0 0 10px; } .rp th:last-child { border-radius: 0 10px 10px 0; }
  .rp td { padding: 14px 12px; border-bottom: 1px solid var(--line-hair); vertical-align: top; }
  .rp td:first-child { white-space: nowrap; } .rp td .mono { font-size: 14.5px; }
  .rp .tag { display: inline-block; font-size: 14px; font-weight: 700; padding: 1px 10px; border-radius: 999px; background: var(--accent-soft); color: var(--accent); line-height: 1.6; white-space: nowrap; }
  .rp .tag.ok { background: rgba(48, 209, 88, 0.16); color: var(--state-ok); } .rp .tag.warn { background: rgba(255, 214, 10, 0.2); color: var(--state-warn); }
  .rp .tag.danger { background: rgba(255, 69, 58, 0.14); color: var(--state-danger); } .rp .tag.muted { background: var(--bg-subtle); color: var(--rp-text-2); }

  /* stacked bar */
  .rp .stack { display: flex; height: 22px; border-radius: 11px; overflow: hidden; margin: 14px 0 6px; background: var(--bg-subtle); }
  .rp .stack i { display: block; height: 100%; width: 0; transition: width 1.1s cubic-bezier(0.22, 1, 0.36, 1); } .rp .stack i.ok { background: var(--state-ok); } .rp .stack i.warn { background: var(--state-warn); } .rp .stack i.muted { background: var(--line-strong); }
  .two { display: grid; grid-template-columns: 1fr 1fr; gap: 0 28px; margin-top: 8px; } .two h3 { margin-top: 18px; }
  .rp ul.plain { margin: 0; padding-left: 20px; } .rp ul.plain li { margin: 0 0 7px; line-height: 1.65; }

  /* signal flow */
  .rp ol.flow { list-style: none; margin: 26px 0 0; padding: 0 0 0 54px; position: relative; counter-reset: fl; }
  .rp ol.flow::before { content: ""; position: absolute; left: 19px; top: 14px; bottom: 30px; width: 2px; background: var(--line-strong); }
  .rp ol.flow .sig { position: absolute; left: 14px; top: 8px; width: 12px; height: 12px; border-radius: 50%; background: var(--accent); box-shadow: 0 0 0 5px var(--accent-soft); animation: rpSig 4.2s cubic-bezier(0.45, 0, 0.25, 1) infinite; }
  @keyframes rpSig { 0% { top: 8px; opacity: 0; } 8% { opacity: 1; } 92% { opacity: 1; } 100% { top: calc(100% - 44px); opacity: 0; } }
  .rp ol.flow li { counter-increment: fl; position: relative; padding: 0 0 24px; }
  .rp ol.flow li::before { content: counter(fl); position: absolute; left: -54px; top: 0; width: 40px; height: 40px; border-radius: 50%; background: var(--ink-primary); color: var(--bg-stage); font-size: 16px; font-weight: 800; display: grid; place-items: center; }
  .rp ol.flow .t { font-size: 18px; font-weight: 800; margin: 0; } .rp ol.flow .g { font-size: 14.5px; font-weight: 700; color: var(--accent); margin: 2px 0 0; }
  .rp ol.flow p.d { margin: 4px 0 0; font-size: 16px; color: var(--rp-text-2); line-height: 1.7; }

  /* wave lanes */
  .lanes { display: grid; gap: 14px; margin: 24px 0 0; align-items: stretch; }
  .lane { position: relative; padding: 12px 12px 4px; border-radius: 18px; background: var(--bg-surface); }
  .lane.par { background: var(--accent-soft); outline: 2px dashed var(--accent); outline-offset: -2px; }
  .lane > .lh { font-size: 14px; font-weight: 800; color: var(--rp-muted); margin: 0 4px 10px; } .lane.par > .lh { color: var(--accent); }
  .lane:not(:last-child)::after { content: "→"; position: absolute; right: -12px; top: 50%; transform: translateY(-50%); z-index: 2; width: 24px; height: 24px; border-radius: 50%; background: var(--ink-primary); color: var(--bg-stage); font-size: 14px; font-weight: 800; display: grid; place-items: center; }
  .wv { background: var(--bg-stage); border-radius: 14px; padding: 12px 14px; margin: 0 0 10px; box-shadow: 0 1px 2px rgba(0,0,0,.06); border-left: 4px solid var(--line-strong); }
  .wv.done { border-left-color: var(--state-ok); } .wv.run { border-left-color: var(--accent); } .wv.todo { border-left-color: var(--state-warn); }
  .wv .id { font-size: 13.5px; font-weight: 800; color: var(--rp-muted); } .wv .ti { font-size: 16px; font-weight: 700; line-height: 1.45; margin: 2px 0 6px; } .wv .mt { font-size: 14px; color: var(--rp-muted); line-height: 1.55; margin: 6px 0 0; }
  .rp-foot { margin-top: 90px; padding: 24px 26px; border-radius: 20px; background: var(--rp-dark); color: var(--rp-on-dark); font-size: 15px; line-height: 1.75; }
  .rp-foot b { color: var(--rp-acc); } .rp-foot ol { padding-left: 20px; margin: 10px 0 0; color: var(--rp-on-dark-2); }

  /* scroll reveal (progressive enhancement: visible without JS) */
  html.rp-js .rv { opacity: 0; transform: translateY(16px); transition: opacity 0.6s cubic-bezier(0.22, 1, 0.36, 1), transform 0.6s cubic-bezier(0.22, 1, 0.36, 1); transition-delay: var(--d, 0s); }
  html.rp-js .rv.in { opacity: 1; transform: none; }
  html.rp-js .rp .fill, html.rp-js .rp .stack i { width: 0 !important; }
  html.rp-js .rp .in .fill, html.rp-js .rp .fill.in, html.rp-js .rp .stack.in i { width: var(--w) !important; }
  @media (max-width: 700px) {
    .rp { padding: 0 18px 80px; font-size: 16.5px; }
    .rp-race { grid-template-columns: 1fr; } .rp-ring { margin: 0 auto; }
    .rp-ba { grid-template-columns: 1fr; gap: 8px; } .rp-ba .arr:not(.vs) { transform: rotate(90deg); padding: 4px 0; }
    .who .pr, .rp ol.tl .ba, .two { grid-template-columns: 1fr; }
    .lanes { grid-template-columns: 1fr !important; } .lane:not(:last-child)::after { content: "↓"; right: auto; left: 50%; top: auto; bottom: -14px; transform: translateX(-50%); }
    .rp-kpi .v { font-size: 40px; }
  }
  @media (prefers-reduced-motion: reduce) { .rp ol.flow .sig { animation: none; display: none; } html.rp-js .rv { opacity: 1; transform: none; transition: none; } }
  @media print {
    .report-progress, .rp-nav, .rp-hud { display: none !important; }
    html.rp-js .rv { opacity: 1 !important; transform: none !important; } html.rp-js .rp .fill, html.rp-js .rp .stack i { width: var(--w) !important; }
    .rp section { break-inside: avoid-page; } .rp-band, .rp-key, .rp-foot, .rp th { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
  }

  /* event timeline (incident / history) */
  .rp ol.evt { list-style: none; margin: 28px 0 0 96px; padding: 0; border-left: 3px solid var(--line-hair); }
  .rp ol.evt li { position: relative; padding: 0 0 26px 28px; --evc: var(--accent); }
  .rp ol.evt li.ok { --evc: var(--state-ok); } .rp ol.evt li.warn { --evc: var(--state-warn); } .rp ol.evt li.danger { --evc: var(--state-danger); }
  .rp ol.evt li::before { content: ""; position: absolute; left: -11px; top: 8px; width: 19px; height: 19px; border-radius: 50%; background: var(--bg-stage); border: 4px solid var(--evc); box-sizing: border-box; }
  .rp ol.evt .tm { position: absolute; right: calc(100% + 22px); top: 5px; width: 76px; text-align: right; font-size: 15px; font-weight: 800; color: var(--rp-text-2); font-variant-numeric: tabular-nums; }
  .rp ol.evt .t { font-size: 18px; font-weight: 800; margin: 0 0 2px; } .rp ol.evt .d { font-size: 16px; line-height: 1.7; color: var(--rp-text-2); margin: 0; max-width: 760px; }
  @media (max-width: 700px) { .rp ol.evt { margin-left: 8px; } .rp ol.evt .tm { position: static; width: auto; text-align: left; display: block; margin-bottom: 2px; } }

  /* ===== engine v2 components (blog-series review 2026-12-03) ===== */
  /* table: left-aligned, quiet header, bold first column; cards on narrow screens */
  .rp .tbl-wrap { margin: 20px 0 0; padding: 0; border: 1px solid var(--line-hair); border-radius: 16px; overflow: hidden; background: var(--bg-stage); }
  .rp table { font-size: 16px; }
  .rp th { text-align: left; background: var(--bg-subtle); color: var(--rp-text); font-size: 14px; font-weight: 800; padding: 12px 18px; border-bottom: 1px solid var(--line-hair); white-space: normal; border-radius: 0; }
  .rp th:first-child, .rp th:last-child { border-radius: 0; }
  .rp td { text-align: left; padding: 14px 18px; border-bottom: 1px solid var(--line-hair); vertical-align: top; }
  .rp tbody tr:last-child td { border-bottom: 0; }
  .rp td:first-child { font-weight: 700; white-space: normal; }
  @media (max-width: 640px) {
    .rp .tbl-wrap { border: 0; background: transparent; border-radius: 0; }
    .rp table, .rp tbody, .rp tr, .rp td { display: block; width: 100%; box-sizing: border-box; }
    .rp thead { display: none; }
    .rp tr { margin: 0 0 12px; border: 1px solid var(--line-hair); border-radius: 14px; overflow: hidden; background: var(--bg-stage); }
    .rp td { padding: 10px 16px; border-bottom: 1px solid var(--line-hair); }
    .rp td:first-child { background: var(--bg-subtle); }
    .rp td[data-l]:not(:first-child)::before { content: attr(data-l); display: block; font-size: 13px; font-weight: 800; color: var(--rp-muted); margin-bottom: 2px; }
  }
  /* figure / code captions live OUTSIDE the visual container */
  .rp .fig-cap { margin: 10px 6px 0; font-size: 14.5px; line-height: 1.65; color: var(--rp-text-2); max-width: none; }
  .rp .codeblk + .fig-cap { margin-top: 8px; }
  /* two-lists → comparison cards */
  .rp .two { gap: 16px; margin-top: 22px; }
  .rp .two > div { border: 1px solid var(--line-hair); border-radius: 16px; padding: 18px 20px 8px; background: var(--bg-stage); border-top: 4px solid var(--line-strong); }
  .rp .two > div.tone-ok { border-top-color: var(--state-ok); } .rp .two > div.tone-danger { border-top-color: var(--state-danger); } .rp .two > div.tone-accent { border-top-color: var(--accent); }
  .rp .two h3 { margin: 0 0 8px; font-size: 18px; }
  .rp .two ul.plain { list-style: none; margin: 0; padding: 0; }
  .rp .two ul.plain li { position: relative; padding: 9px 0 9px 26px; border-top: 1px solid var(--line-hair); font-size: 16px; line-height: 1.6; }
  .rp .two ul.plain li:first-child { border-top: 0; }
  .rp .two ul.plain li::before { content: "•"; position: absolute; left: 6px; top: 8px; font-weight: 800; color: var(--rp-muted); }
  .rp .two > div.tone-ok li::before { content: "✓"; color: var(--state-ok); left: 4px; } .rp .two > div.tone-danger li::before { content: "✕"; color: var(--state-danger); left: 4px; }
  @media (max-width: 640px) { .rp .two { grid-template-columns: 1fr; } }
  /* compare-ba → two equal cards; chip / title / body on one 12px rhythm; arrow (change) or VS pill (vs) between */
  .rp-ba { grid-template-columns: minmax(0, 1fr) 44px minmax(0, 1fr); margin: 24px 0 0; align-items: stretch; }
  .rp-ba .a, .rp-ba .b { display: flex; flex-direction: column; align-items: flex-start; gap: 12px; background: var(--bg-stage); border: 1px solid var(--line-hair); box-shadow: none; padding: 24px 26px 26px; border-radius: 18px; }
  .rp-ba .b { border-color: var(--line-hair); }
  .rp-ba .lb { display: inline-flex; align-items: center; height: 26px; padding: 0 12px; margin: 0; border-radius: 999px; background: var(--bg-subtle); color: var(--rp-text-2); font-size: 13px; font-weight: 800; line-height: 1; letter-spacing: 0; }
  .rp-ba .b .lb { background: var(--accent-soft); color: var(--accent); }
  .rp-ba h3 { margin: 0; font-size: 20px; line-height: 1.4; font-weight: 800; }
  .rp-ba p.tx { margin: 0; font-size: 16px; line-height: 1.75; color: var(--rp-text-2); }
  .rp-ba .arr { align-self: center; justify-self: center; display: grid; place-items: center; width: 34px; height: 34px; padding: 0; margin: 0; border-radius: 50%; background: var(--bg-stage); border: 1px solid var(--line-hair); font-size: 18px; line-height: 1; font-weight: 800; color: var(--accent); }
  .rp-ba .arr.vs { width: 36px; height: 36px; font-size: 13px; letter-spacing: 0; color: var(--rp-muted); background: var(--bg-subtle); border-color: transparent; }
  @media (max-width: 640px) { .rp-ba { grid-template-columns: minmax(0, 1fr); gap: 10px; } .rp-ba .arr { transform: rotate(90deg); } .rp-ba .arr.vs { transform: none; } .rp-ba .a, .rp-ba .b { padding: 20px 20px 22px; } }
  .rp .story.bl-lead { margin: 30px 0 0; } .rp .story.bl-lead + * { margin-top: 14px; } .rp .story.bl-after { margin: 16px 0 0; }
  /* takeaway band: one baseline, stats and sentence centred on the same axis */
  .rp-key { align-items: center; gap: 16px 34px; }
  .rp-key .s { display: flex; flex-direction: column; justify-content: center; }
  .rp-key .msg { align-self: center; }
  /* KPI band: value + small count visual instead of status badges */
  .rp-kpi .kd { display: flex; flex-wrap: wrap; gap: 2px 5px; margin: 8px 0 2px; font-size: 14px; line-height: 1.2; letter-spacing: 0; }
  .rp-kpi .kd span { opacity: 1; } .rp-kpi .kd span.off { opacity: 0.22; }
  .rp-kpi .kd.tone-accent { color: var(--rp-acc); } .rp-kpi .kd.tone-ok { color: var(--rp-good); } .rp-kpi .kd.tone-warn { color: var(--rp-warn); } .rp-kpi .kd.tone-danger { color: var(--rp-bad); }
  /* contents card */
  .rp .rp-toc { margin: 26px 0 0; padding: 20px 24px 12px; border: 1px solid var(--line-hair); border-radius: 18px; background: var(--bg-stage); }
  .rp .rp-toc .tt { margin: 0 0 8px; font-size: 14px; font-weight: 800; color: var(--rp-muted); }
  .rp .rp-toc .grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 30px; }
  .rp .rp-toc a { display: flex; gap: 14px; align-items: baseline; padding: 11px 0; border-top: 1px solid var(--line-hair); color: var(--rp-text); text-decoration: none; font-size: 16px; line-height: 1.5; font-weight: 700; }
  .rp .rp-toc .n { flex: none; width: 26px; font-size: 14px; font-weight: 800; color: var(--accent); font-variant-numeric: tabular-nums; }
  @media (max-width: 640px) { .rp .rp-toc .grid { grid-template-columns: 1fr; } }
  /* step list (signal-flow): small numbered dots on a thin line, title + chip + text */
  .rp ol.flow { padding-left: 52px; margin-top: 22px; }
  .rp ol.flow::before { left: 15px; top: 18px; bottom: 22px; width: 2px; background: var(--line-strong); }
  .rp ol.flow li { padding: 0 0 26px; }
  .rp ol.flow li::before { left: -52px; top: 0; width: 32px; height: 32px; font-size: 15px; background: var(--bg-stage); color: var(--accent); border: 2px solid var(--accent); }
  .rp ol.flow .t { display: inline; font-size: 18px; font-weight: 800; margin: 0 10px 0 0; line-height: 32px; }
  .rp ol.flow .g { display: inline-block; font-size: 13.5px; font-weight: 700; color: var(--accent); background: var(--accent-soft); padding: 1px 10px; border-radius: 999px; margin: 0; line-height: 1.6; vertical-align: 2px; }
  .rp ol.flow .d, .rp ol.flow p.d { display: block; margin: 6px 0 0; font-size: 16.5px; color: var(--rp-text); line-height: 1.75; }
  .rp ol.flow .sig { display: none; }
  /* tree flow (fan-out): root on the left, branches as lanes with a bracket */
  .rp .ht { margin: 8px 0 0; }
  .rp .ht-br { display: flex; align-items: center; gap: 0; }
  .rp .ht-kids { position: relative; margin-left: 30px; display: flex; flex-direction: column; gap: 12px; padding-left: 30px; border-left: 3px solid var(--line-strong); }
  .rp .ht-k { position: relative; }
  .rp .ht-k::before { content: ""; position: absolute; left: -33px; top: 50%; width: 30px; height: 3px; background: var(--line-strong); }
  .rp .ht-row { display: flex; align-items: center; gap: 0; }
  .rp .ht-card { box-sizing: border-box; padding: 12px 14px 10px; border: 2px solid var(--line-strong); border-radius: 14px; background: var(--bg-surface); overflow-wrap: break-word; position: relative; min-width: 0; }
  .rp .ht-card b { display: block; font-size: 17px; line-height: 1.4; font-weight: 800; color: var(--rp-text); }
  .rp .ht-card .s { display: block; margin-top: 3px; font-size: 14.5px; line-height: 1.5; color: var(--rp-text-2); }
  .rp .ht-card.act { animation-duration: var(--tt, 6s); animation-delay: var(--dl, 0s); animation-timing-function: linear; animation-iteration-count: infinite; }
  .rp .ht-row > .ht-card:not(:last-child) { margin-right: 40px; }
  .rp .ht-row > .ht-card:not(:last-child)::after { content: ""; position: absolute; left: calc(100% + 4px); top: calc(50% - 1.5px); width: 26px; height: 3px; background: repeating-linear-gradient(90deg, var(--accent) 0 8px, transparent 8px 15px); background-size: 30px 3px; animation: hfm 1s linear infinite; }
  .rp .ht-row > .ht-card:not(:last-child)::before { content: ""; position: absolute; left: calc(100% + 30px); top: calc(50% - 6.5px); border-style: solid; border-width: 6.5px 0 6.5px 10px; border-color: transparent transparent transparent var(--accent); }
  @media (max-width: 640px) {
    .rp .ht-br { flex-direction: column; align-items: stretch; }
    .rp .ht-kids { margin-left: 14px; margin-top: 12px; padding-left: 18px; }
    .rp .ht-k::before { left: -21px; width: 18px; }
    .rp .ht-row { flex-direction: column; align-items: stretch; }
    .rp .ht-row > .ht-card:not(:last-child) { margin-right: 0; margin-bottom: 36px; }
    .rp .ht-row > .ht-card:not(:last-child)::after { left: calc(50% - 1.5px); top: calc(100% + 4px); width: 3px; height: 20px; background: repeating-linear-gradient(180deg, var(--accent) 0 8px, transparent 8px 15px); background-size: 3px 30px; animation: hfmv 1s linear infinite; }
    .rp .ht-row > .ht-card:not(:last-child)::before { left: calc(50% - 6.5px); top: calc(100% + 24px); border-width: 9px 6.5px 0 6.5px; border-color: var(--accent) transparent transparent transparent; }
  }
  /* formula block (no external math library) */
  .rp .fm { margin: 24px 0 0; padding: 20px 24px 16px; border: 1px solid var(--line-hair); border-radius: 16px; background: var(--bg-stage); }
  .rp .fm-t { margin: 0 0 10px; font-size: 14px; font-weight: 800; color: var(--rp-muted); }
  .rp .fm-x { margin: 6px 0; text-align: center; font-family: "STIX Two Text", "Times New Roman", Georgia, serif; font-size: 25px; line-height: 2; color: var(--rp-text); font-variant-numeric: tabular-nums; }
  .rp .fm-x sup, .rp .fm-x sub { font-size: 15px; line-height: 0; }
  .rp .fm .fr { display: inline-flex; flex-direction: column; vertical-align: middle; align-items: center; margin: 0 4px; text-align: center; line-height: 1.35; }
  .rp .fm .fr .nu { padding: 0 6px 3px; border-bottom: 1.5px solid currentColor; } .rp .fm .fr .de { padding: 3px 6px 0; }
  .rp .fm-w { margin: 12px 0 0; padding-top: 12px; border-top: 1px solid var(--line-hair); display: grid; gap: 6px; }
  .rp .fm-r { display: flex; gap: 14px; align-items: baseline; font-size: 15.5px; line-height: 1.6; }
  .rp .fm-r .k { flex: none; min-width: 64px; font-family: "STIX Two Text", Georgia, serif; font-size: 18px; font-style: italic; color: var(--accent); }
  .rp .fm-r small { color: var(--rp-muted); font-size: 14px; }
  .rp .fm-e { margin: 12px 0 0; padding: 10px 14px; border-radius: 10px; background: var(--bg-subtle); font-size: 16px; line-height: 1.7; }
  /* layered dependency graph (SVG → image on Tistory) */
  .rp .dagwrap { max-width: 560px; margin: 0 auto; }
  .rp .dagwrap svg, .rp .dagwrap img { width: 100%; height: auto; display: block; }
  /* ===== V3 (2026-12-03): flat cards, quiet VS, navy bands, particles on connectors, code marks, mobile heads ===== */
  /* two-lists: no coloured top edge following the radius; a small tone dot in the heading instead */
  .rp .two > div, .rp .two > div.tone-ok, .rp .two > div.tone-danger, .rp .two > div.tone-accent { border: 1px solid var(--line-hair); border-top: 1px solid var(--line-hair); border-radius: 16px; padding: 20px 22px 10px; background: var(--bg-stage); }
  .rp .two h3 { display: flex; align-items: center; gap: 10px; margin: 0 0 6px; font-size: 18px; line-height: 1.4; }
  .rp .two h3::before { content: ""; flex: none; width: 10px; height: 10px; border-radius: 50%; background: var(--line-strong); }
  .rp .two > div.tone-ok h3::before { background: var(--state-ok); } .rp .two > div.tone-danger h3::before { background: var(--state-danger); } .rp .two > div.tone-accent h3::before { background: var(--accent); }
  .rp .two ul.plain li { padding: 11px 0 11px 28px; }
  .rp .two ul.plain li::before { top: 10px; }
  /* compare-ba "vs": just the letters, horizontal, no pill */
  .rp-ba .arr.vs { width: auto; height: auto; border: 0; background: none; box-shadow: none; font-size: 14px; font-weight: 800; letter-spacing: 0.06em; color: var(--rp-muted); transform: none; writing-mode: horizontal-tb; }
  /* takeaway band: stats and sentence share one vertical centre, with a hairline between */
  .rp-key { display: flex; flex-wrap: wrap; align-items: center; gap: 18px 30px; }
  .rp-key .s { align-self: center; }
  .rp-key .msg { align-self: center; margin: 0; padding-left: 30px; border-left: 1px solid rgba(255, 255, 255, 0.16); }
  .rp-key .msg b { color: var(--rp-acc); }
  .rp-band .tone-accent, .rp-key .tone-accent { color: var(--rp-acc); }
  /* KPI → section pointer */
  .rp-kpi .kref { display: inline-flex; justify-self: start; align-self: start; align-items: center; gap: 8px; margin-top: 12px; padding: 5px 12px 5px 6px; border-radius: 999px; background: rgba(255, 255, 255, 0.08); color: #cfe0ff; font-size: 13.5px; font-weight: 700; line-height: 1.4; text-decoration: none; }
  .rp-kpi .kref i { font-style: normal; min-width: 24px; padding: 1px 7px; border-radius: 999px; background: #3b7bff; color: #fff; font-size: 13px; text-align: center; font-variant-numeric: tabular-nums; }
  .rp-kpi .kref span::after { content: " →"; }
  /* connectors: thin line + small chevron + a particle travelling along it (the stream reads as direction) */
  .rp .hf-e::after { left: 3px; right: 9px; top: calc(50% - 1px); height: 2px; background: radial-gradient(circle, var(--accent) 0 3.6px, transparent 4.2px) no-repeat 0 50% / 12px 12px, linear-gradient(var(--line-strong), var(--line-strong)) center / 100% 2px no-repeat; animation: hfp 2s cubic-bezier(0.4, 0, 0.2, 1) infinite; }
  .rp .hf-e::before { right: 3px; top: calc(50% - 4.5px); width: 9px; height: 9px; border: 0; border-top: 2.4px solid var(--accent); border-right: 2.4px solid var(--accent); border-radius: 1px; transform: rotate(45deg); }
  .rp .hf-e.v::after { left: calc(50% - 1px); right: auto; top: 3px; bottom: 9px; width: 2px; height: auto; background: radial-gradient(circle, var(--accent) 0 3.6px, transparent 4.2px) no-repeat 50% 0 / 12px 12px, linear-gradient(var(--line-strong), var(--line-strong)) center / 2px 100% no-repeat; animation: hfpv 2s cubic-bezier(0.4, 0, 0.2, 1) infinite; }
  .rp .hf-e.v::before { left: calc(50% - 4.5px); right: auto; top: auto; bottom: 3px; border: 0; border-top: 2.4px solid var(--accent); border-right: 2.4px solid var(--accent); transform: rotate(135deg); }
  @keyframes hfp { 0% { background-position: 0 50%, center; } 100% { background-position: 100% 50%, center; } }
  @keyframes hfpv { 0% { background-position: 50% 0, center; } 100% { background-position: 50% 100%, center; } }
  .rp .ht-row > .ht-card:not(:last-child)::after { height: 2px; top: calc(50% - 1px); background: radial-gradient(circle, var(--accent) 0 3.6px, transparent 4.2px) no-repeat 0 50% / 12px 12px, linear-gradient(var(--line-strong), var(--line-strong)) center / 100% 2px no-repeat; animation: hfp 2s cubic-bezier(0.4, 0, 0.2, 1) infinite; }
  .rp .ht-row > .ht-card:not(:last-child)::before { content: ""; position: absolute; left: calc(100% + 25px); top: calc(50% - 4.5px); width: 9px; height: 9px; border: 0; border-top: 2.4px solid var(--accent); border-right: 2.4px solid var(--accent); transform: rotate(45deg); }
  @media (prefers-reduced-motion: reduce) { .rp .hf-e::after, .rp .hf-e.v::after, .rp .ht-row > .ht-card::after { animation: none; } }
  /* code with marks: highlighted lines + numbered notes below (one note per mark) */
  .rp .codeblk .cl { display: block; margin: 0 -22px; padding: 0 22px; min-height: 1.7em; position: relative; }
  .rp .codeblk .cl.mk { background: var(--accent-soft); box-shadow: inset 3px 0 0 var(--accent); }
  .rp .codeblk .cl.mk::after { content: attr(data-n); position: absolute; right: 14px; top: 50%; transform: translateY(-50%); width: 22px; height: 22px; border-radius: 50%; background: var(--accent); color: #fff; font: 800 13px/22px var(--font-sans, system-ui); text-align: center; }
  .rp .cnotes { margin: 12px 0 0; display: grid; gap: 10px; }
  .rp .cnote { display: flex; gap: 12px; align-items: flex-start; font-size: 16px; line-height: 1.7; }
  .rp .cnote b { flex: none; width: 22px; height: 22px; margin-top: 3px; border-radius: 50%; background: var(--accent); color: #fff; font-size: 13px; line-height: 22px; text-align: center; font-weight: 800; }
  /* mobile: section number becomes a small label above a full-width title */
  @media (max-width: 640px) {
    .rp .sec-head { flex-direction: column; align-items: flex-start; gap: 8px; margin-bottom: 18px; }
    .rp .sec-no { border-right: 0; padding-right: 0; gap: 6px; }
    .rp .sec-no b { font-size: 30px; line-height: 1; font-weight: 600; color: var(--accent); }
    .rp .sec-head h2 { font-size: 25px; line-height: 1.35; }
    .rp-key .msg { border-left: 0; padding-left: 0; }
    .rp-ba .arr.vs { padding: 0; }
    .rp .two > div { padding: 18px 18px 8px; }
  }

  /* ===== V4: stream · cells · playground ===== */
  .rp .stm-wrap { margin: 24px 0 0; }
  .rp .stm { display: flex; align-items: center; gap: 0; padding: 22px 18px; border: 1px solid var(--line-hair); border-radius: 18px; background: var(--bg-stage); }
  .rp .stm-n { box-sizing: border-box; padding: 12px 14px; border: 2px solid var(--line-strong); border-radius: 14px; background: var(--bg-surface); min-width: 0; }
  .rp .stm-n b { display: flex; align-items: center; gap: 8px; font-size: 16.5px; line-height: 1.4; font-weight: 800; }
  .rp .stm-n b em { font-style: normal; font-size: 13px; font-weight: 800; padding: 1px 8px; border-radius: 999px; background: var(--bg-subtle); color: var(--rp-text-2); }
  .rp .stm-n .s { display: block; margin-top: 3px; font-size: 14.5px; line-height: 1.5; color: var(--rp-text-2); }
  .rp .stm-n.src, .rp .stm-n.lb { flex: 0 0 auto; width: 128px; } .rp .stm-n.lb { border-color: var(--accent); background: var(--accent-soft); }
  .rp .stm-col { flex: 1 1 auto; display: flex; flex-direction: column; gap: 12px; min-width: 0; }
  .rp .stm-row { display: flex; align-items: center; } .rp .stm-row .stm-n { flex: 1 1 auto; }
  .rp .stm-n .stm-bar { margin-top: 8px; height: 8px; border-radius: 999px; background: linear-gradient(90deg, var(--accent) var(--w), var(--bg-subtle) var(--w)); font-size: 13px; line-height: 0; color: transparent; overflow: hidden; }
  .rp .stm-n.sv.slow { border-color: var(--state-warn, #d9a400); } .rp .stm-n.sv.slow .stm-bar { background: linear-gradient(90deg, var(--state-warn, #d9a400) var(--w), var(--bg-subtle) var(--w)); }
  .rp .stm-n.sv.down { border-style: dashed; opacity: 0.7; } .rp .stm-n.sv.down .stm-bar { background: var(--bg-subtle); }
  .rp .stm-ln { position: relative; flex: 0 0 56px; height: 24px; font-size: 13px; line-height: 0; color: transparent; overflow: hidden; }
  .rp .stm-ln::before { content: ""; position: absolute; left: 0; right: 6px; top: calc(50% - 1px); height: 2px; background: var(--line-strong); }
  .rp .stm-ln::after { content: ""; position: absolute; left: 0; top: calc(50% - 4px); width: 8px; height: 8px; border-radius: 50%; background: var(--accent); animation: stmp calc(var(--t, 2s) / var(--spd, 1)) cubic-bezier(0.4, 0, 0.2, 1) infinite; animation-delay: var(--d, 0s); }
  .rp .stm-ln.off::before { background: repeating-linear-gradient(90deg, var(--line-strong) 0 4px, transparent 4px 8px); } .rp .stm-ln.off::after { display: none; }
  @keyframes stmp { 0% { left: 0; opacity: 0; } 12% { opacity: 1; } 85% { opacity: 1; } 100% { left: calc(100% - 14px); opacity: 0; } }
  .rp .cells { margin: 24px 0 0; }
  .rp .clegend { display: flex; flex-wrap: wrap; gap: 8px 18px; margin: 0 0 14px; font-size: 14px; color: var(--rp-text-2); }
  .rp .clegend .lg { display: inline-flex; align-items: center; gap: 8px; }
  .rp .cfr { padding: 14px 0 6px; border-top: 1px solid var(--line-hair); } .rp .cfr:first-of-type { border-top: 0; }
  .rp .fr-t { margin: 0 0 10px; font-size: 16px; font-weight: 800; display: flex; align-items: center; gap: 10px; }
  .rp .fr-t b { width: 24px; height: 24px; border-radius: 50%; background: var(--accent); color: #fff; font-size: 13px; line-height: 24px; text-align: center; }
  .rp .fr-n { margin: 10px 0 0; font-size: 15px; line-height: 1.65; color: var(--rp-text-2); }
  .rp .cgrid { display: grid; grid-template-columns: repeat(var(--cols, 12), minmax(0, 1fr)); gap: 4px; }
  .rp .cell { display: block; box-sizing: border-box; min-width: 0; padding: 7px 0 6px; border-radius: 7px; border: 1.5px solid var(--line-strong); background: var(--bg-surface); text-align: center; font-size: 13px; line-height: 1.2; color: var(--rp-muted); font-variant-numeric: tabular-nums; }
  .rp .clegend .cell { display: inline-block; width: 26px; padding: 3px 0; }
  .rp .cell.used { background: var(--accent); border-color: var(--accent); color: #fff; }
  .rp .cell.freed { background: var(--bg-subtle); border-style: dashed; color: var(--rp-muted); }
  .rp .cell.hot { background: #ffd24a; border-color: #e0b000; color: #3a2e00; }
  .rp .cell.chg { box-shadow: 0 0 0 3px var(--accent-soft); animation: cellpulse 1.8s ease-in-out infinite; }
  @keyframes cellpulse { 0%, 100% { box-shadow: 0 0 0 0 var(--accent-soft); } 50% { box-shadow: 0 0 0 4px var(--accent-soft); } }
  .rp .pg { margin: 24px 0 0; padding: 20px 22px; border: 1px solid var(--line-hair); border-radius: 18px; background: var(--bg-stage); }
  .rp .pg-ins { display: grid; gap: 14px; margin-bottom: 18px; }
  .rp .pg-i { display: grid; grid-template-columns: 110px 1fr 84px; align-items: center; gap: 14px; font-size: 15.5px; }
  .rp .pg-i input[type=range] { width: 100%; accent-color: var(--accent); }
  .rp .pg-v { text-align: right; font-variant-numeric: tabular-nums; }
  .rp .pg-out { display: grid; grid-template-columns: auto 1fr; align-items: center; gap: 4px 16px; }
  .rp .pg-ol { font-size: 14.5px; color: var(--rp-text-2); } .rp .pg-r { font-size: 32px; font-weight: 800; letter-spacing: -0.03em; font-variant-numeric: tabular-nums; }
  .rp .pg-bar { grid-column: 1 / -1; height: 10px; border-radius: 999px; background: linear-gradient(90deg, var(--accent) var(--w), var(--bg-subtle) var(--w)); font-size: 13px; line-height: 0; color: transparent; overflow: hidden; transition: background 0.2s; }
  @media (max-width: 640px) {
    .rp .stm { flex-direction: column; align-items: stretch; }
    .rp .stm-n.src, .rp .stm-n.lb { width: auto; }
    .rp .stm > .stm-ln { flex: 0 0 34px; width: 24px; height: 34px; align-self: center; }
    .rp .stm > .stm-ln::before { left: calc(50% - 1px); right: auto; top: 0; bottom: 6px; width: 2px; height: auto; }
    .rp .stm > .stm-ln::after { left: calc(50% - 4px); top: 0; animation-name: stmpv; }
    .rp .stm-row { flex-direction: column; align-items: stretch; } .rp .stm-row .stm-ln { flex: 0 0 30px; width: 24px; height: 30px; align-self: center; }
    .rp .stm-row .stm-ln::before { left: calc(50% - 1px); right: auto; top: 0; bottom: 6px; width: 2px; height: auto; }
    .rp .stm-row .stm-ln::after { left: calc(50% - 4px); top: 0; animation-name: stmpv; }
    .rp .pg-i { grid-template-columns: 1fr 78px; } .rp .pg-i .pg-l { grid-column: 1 / -1; }
  }
  @keyframes stmpv { 0% { top: 0; opacity: 0; } 12% { opacity: 1; } 85% { opacity: 1; } 100% { top: calc(100% - 14px); opacity: 0; } }
  @media (prefers-reduced-motion: reduce) { .rp .stm-ln::after, .rp .cell.chg { animation: none; } }

  /* ===== V5: connectors at narrow widths — vertical line + chevron + particle (V3 horizontal rules must not leak into stacked layouts) ===== */
  @media (max-width: 760px) {
    .rp .hf-row { flex-direction: column; }
    .rp .hf-e { min-width: 0; min-height: 54px; }
    .rp .hf-e::after { left: calc(50% - 1px); right: auto; top: 3px; bottom: 9px; width: 2px; height: auto; background: radial-gradient(circle, var(--accent) 0 3.6px, transparent 4.2px) no-repeat 50% 0 / 12px 12px, linear-gradient(var(--line-strong), var(--line-strong)) center / 2px 100% no-repeat; animation: hfpv 2s cubic-bezier(0.4, 0, 0.2, 1) infinite; }
    .rp .hf-e::before { left: calc(50% - 4.5px); right: auto; top: auto; bottom: 3px; transform: rotate(135deg); }
    .rp .ht-br { flex-direction: column; align-items: stretch; }
    .rp .ht-kids { margin-left: 14px; margin-top: 14px; padding-left: 18px; }
    .rp .ht-k::before { left: -21px; width: 18px; }
    .rp .ht-row { flex-direction: column; align-items: stretch; }
    .rp .ht-k > .ht-row > .ht-card:first-child { width: auto !important; }
    .rp .ht-row > .ht-card:not(:last-child) { margin-right: 0; margin-bottom: 40px; }
    .rp .ht-row > .ht-card:not(:last-child)::after { left: calc(50% - 1px); top: calc(100% + 5px); width: 2px; height: 28px; background: radial-gradient(circle, var(--accent) 0 3.6px, transparent 4.2px) no-repeat 50% 0 / 12px 12px, linear-gradient(var(--line-strong), var(--line-strong)) center / 2px 100% no-repeat; animation: hfpv 2s cubic-bezier(0.4, 0, 0.2, 1) infinite; }
    .rp .ht-row > .ht-card:not(:last-child)::before { left: calc(50% - 4.5px); top: calc(100% + 28px); transform: rotate(135deg); }
  }

  .rp .hf-e::before, .rp .ht-row > .ht-card::before, .rp .ht-k > .ht-row::before { box-sizing: border-box; }
  /* ===== V6: thinner node borders, airier vertical connectors, tree branches as labelled lanes, numbered two-lists ===== */
  .rp .hf-n, .rp .ht-card, .rp .stm-n { border-width: 1px; }
  .rp .hf-e::after, .rp .ht-row > .ht-card:not(:last-child)::after { height: 1.5px; top: calc(50% - 0.75px); }
  @media (max-width: 760px) {
    .rp .hf-e { min-height: 76px; }
    .rp .hf-e::after { top: 10px; bottom: 16px; width: 1.5px; height: auto; left: calc(50% - 0.75px); right: auto; }
    .rp .hf-e::before { bottom: 10px; }
    .rp .ht-br > .ht-card { margin-bottom: 52px; position: relative; }
    .rp .ht-br > .ht-card::after, .rp .ht-row > .ht-card:not(:last-child)::after { content: ""; position: absolute; left: calc(50% - 0.75px); top: calc(100% + 10px); width: 1.5px; height: 30px; background: radial-gradient(circle, var(--accent) 0 3.6px, transparent 4.2px) no-repeat 50% 0 / 12px 12px, linear-gradient(var(--line-strong), var(--line-strong)) center / 1.5px 100% no-repeat; animation: hfpv 2s cubic-bezier(0.4, 0, 0.2, 1) infinite; }
    .rp .ht-br > .ht-card::before, .rp .ht-row > .ht-card:not(:last-child)::before { content: ""; position: absolute; left: calc(50% - 4.5px); top: calc(100% + 36px); width: 9px; height: 9px; border: 0; border-top: 2.4px solid var(--accent); border-right: 2.4px solid var(--accent); transform: rotate(135deg); }
    .rp .ht-row > .ht-card:not(:last-child) { margin-bottom: 56px; }
    /* branches: one trunk on the left, each lane hangs from it with an elbow and an arrowhead into its first card */
    .rp .ht-br > .ht-card { margin-bottom: 26px; }
    .rp .ht-br > .ht-card::after { left: 18px; top: 100%; width: 1.5px; height: 26px; background: var(--line-strong); animation: none; }
    .rp .ht-br > .ht-card::before { display: none; }
    .rp .ht-kids { margin: 0 0 0 18px; padding: 0; border-left: 0; gap: 26px; }
    .rp .ht-k { position: relative; padding-left: 26px; }
    .rp .ht-k::before { content: ""; position: absolute; left: 0; top: -26px; width: 1.5px; height: calc(100% + 26px); background: var(--line-strong); border-radius: 0; }
    .rp .ht-k:last-child::before { height: 62px; }
    .rp .ht-k::after { content: ""; position: absolute; left: 0; top: 36px; width: 22px; height: 1.5px; background: var(--line-strong); }
    .rp .ht-k > .ht-row { position: relative; }
    .rp .ht-k > .ht-row::before { content: ""; position: absolute; left: -11px; top: 31px; width: 9px; height: 9px; border-top: 2.4px solid var(--accent); border-right: 2.4px solid var(--accent); transform: rotate(45deg); }
  }
  /* two-lists: a small accent dot in the title, plain accent numerals (no circles behind them) */
  .rp .two h3::before { width: 8px; height: 8px; background: var(--accent); box-shadow: none; }
  .rp .two > div.tone-ok h3::before { background: var(--state-ok); box-shadow: none; } .rp .two > div.tone-danger h3::before { background: var(--state-danger); box-shadow: none; }
  .rp .two h3 { gap: 12px; padding: 2px 0 4px; }
  .rp .two ul.plain { counter-reset: tl; }
  .rp .two ul.plain li { counter-increment: tl; padding-left: 34px; }
  .rp .two ul.plain li::before { content: counter(tl); left: 6px; top: 11px; width: 18px; height: auto; border-radius: 0; background: none; color: var(--accent); font-size: 15px; line-height: 1.6; text-align: center; font-weight: 800; font-variant-numeric: tabular-nums; }
  .rp .two > div.tone-ok li::before { content: "✓"; background: none; color: var(--state-ok); left: 6px; } .rp .two > div.tone-danger li::before { content: "✕"; background: none; color: var(--state-danger); left: 6px; }

  /* ===== V7: wide graphs (tree / dag) swap to a compact 2-column layered SVG on narrow columns ===== */
  .rp .dw-compact { display: none; max-width: 420px; margin: 0 auto; }
  .rp .dw-compact svg { width: 100%; height: auto; display: block; }
  @media (max-width: 760px) {
    .rp .hflow .ht { display: none; }
    .rp .dw-wide { display: none; }
    .rp .dw-compact { display: block; }
  }

  /* ===== V8: one graph language — chains use the single-column SVG at every width ===== */
  .rp .dw-always { display: block !important; max-width: 420px; margin: 0 auto; }

  /* ===== V9: interaction layer (JS adds controls; without JS everything is static and complete) ===== */
  .rp .fig-ctl { display: flex; flex-wrap: wrap; align-items: center; gap: 10px 14px; margin: 10px 0 0; padding: 10px 14px; border: 1px solid var(--line-hair); border-radius: 14px; background: var(--bg-stage); font-size: 14px; color: var(--rp-text-2); }
  .rp .fig-ctl button { font: inherit; font-weight: 700; color: var(--rp-text); padding: 5px 13px; border-radius: 999px; border: 1px solid var(--line-strong); background: var(--bg-surface); cursor: pointer; }
  .rp .fig-ctl button:hover { border-color: var(--accent); color: var(--accent); }
  .rp .fig-ctl button:focus-visible, .rp .fig-ctl input:focus-visible { outline: 2px solid var(--accent); outline-offset: 2px; }
  .rp .fig-ctl label { display: inline-flex; align-items: center; gap: 8px; } .rp .fig-ctl input[type=range] { accent-color: var(--accent); width: 120px; }
  .rp .fig-ctl .hint { margin-left: auto; font-size: 13.5px; color: var(--rp-muted); }
  .rp .stm-wrap.ctl-on .stm-n.sv { cursor: pointer; } .rp .stm-wrap.ctl-on .stm-n.sv:hover { border-color: var(--accent); }
  .rp .stm-wrap.paused .stm-ln::after, .rp .stm-wrap.paused .cell.chg { animation-play-state: paused; }
  .rp .cfr[hidden] { display: none; }
  .rp .gx .gn:not(.on) { opacity: 0.3; } .rp .gx .ge:not(.on) { opacity: 0.12; } .rp .gn { transition: opacity 0.2s; } .rp .ge { transition: opacity 0.2s; }
  .rp .gn:focus-visible { outline: none; } .rp .gn:focus-visible rect { stroke: var(--accent); stroke-width: 1.68; }
  .rp .gn.on rect { stroke: var(--accent); }
  .rp .codeblk .cl.mk.hot { background: var(--accent-soft); box-shadow: inset 3px 0 0 var(--accent), inset 0 0 0 1px var(--accent); }
  .rp .cnote.hot { background: var(--accent-soft); border-radius: 10px; }
  @media (prefers-reduced-motion: reduce) { .rp .fig-ctl .hint { display: none; } }


  /* Reader UX: connectors only between markers; compact cards with fixed hierarchy. */
  .rp ol.flow { padding-left: 44px; }
  .rp ol.flow::before, .rp ol.tl::before { content: none; }
  .rp ol.flow .sig, .rp ol.tl .ln { display: none; }
  .rp ol.flow > li { position: relative; padding: 0 0 20px; }
  .rp ol.flow > li:last-child { padding-bottom: 0; }
  .rp ol.flow > li::before { left: -44px; width: 28px; height: 28px; top: 0; z-index: 1; }
  .rp ol.flow > li:not(:last-child)::after { content: ""; position: absolute; left: -31px; top: 28px; bottom: 0; width: 2px; background: var(--line-strong); }
  .rp ol.flow .t { line-height: 28px; }
  .rp ol.tl { padding-left: 44px; }
  .rp ol.tl > li { padding-bottom: 20px; }
  .rp ol.tl > li:last-child { padding-bottom: 0; }
  .rp ol.tl > li::before { left: -44px; top: 4px; width: 22px; height: 22px; border-width: 2px; z-index: 1; }
  .rp ol.tl > li:not(:last-child)::after { content: ""; position: absolute; left: -34px; top: 26px; bottom: -4px; width: 2px; background: var(--line-strong); }
  .rp ol.evt { border-left: 0; }
  .rp ol.evt > li:last-child { padding-bottom: 0; }
  .rp ol.evt > li::before { left: -10px; width: 20px; height: 20px; border-width: 2px; z-index: 1; }
  .rp ol.evt > li:not(:last-child)::after { content: ""; position: absolute; left: -1px; top: 28px; bottom: -8px; width: 2px; background: var(--line-strong); }
  .rp .two > div { padding: 18px 20px 10px; }
  .rp .two h3 { font-size: 18px; line-height: 1.5; margin: 0 0 6px; }
  .rp .two ul.plain { padding: 0; margin: 0; }
  .rp .two ul.plain > li { margin: 0; padding: 9px 0 9px 24px; }
  .rp .two ul.plain > li::before { left: 0; top: 9px; width: 16px; }
  .rp .rp-ba .a, .rp .rp-ba .b { padding: 20px 22px; gap: 10px; }
  .rp .rp-ba h3 { margin: 0; font-size: 20px; line-height: 1.4; }
  .rp .rp-ba p.tx { margin: 0; line-height: 1.65; }
  .rp .story blockquote.bq { margin: 20px 0; padding: 15px 18px; border: 0; border-left: 3px solid var(--accent); border-radius: 0 12px 12px 0; background: var(--bg-surface); font-family: inherit; font-size: 17px; font-style: normal; line-height: 1.8; text-align: left; }
  .rp .story blockquote.pq { margin: 24px 0; padding: 2px 0 2px 18px; border-left-width: 3px; font-family: inherit; font-size: 23px; line-height: 1.6; }
  .rp .story blockquote::before, .rp .story blockquote::after { content: none; }
"""

REPORT_JS = r"""
  // ---------------- Report view: scroll-linked motion (count-up, bars, ring, timeline, scroll-spy) ----------------
function rpInit(view) {
    const root = document.documentElement;
    const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    root.classList.add('rp-js');
    if (!view) return;
    const fmt = (n, dec) => n.toLocaleString('ko-KR', { minimumFractionDigits: dec, maximumFractionDigits: dec });
    const ease = (t) => 1 - Math.pow(1 - t, 3);
    rpHydrateDiagrams(view);
    rpInitSequences(view);
    rpInitScenes(view);
    rpInitWireframes(view);
    rpInitErds(view);
    // playground: range inputs recompute the result (product | compound)
    view.querySelectorAll('.pg').forEach((pg) => {
      const model = pg.dataset.model, mx = parseFloat(pg.dataset.max) || 1, dec = parseInt(pg.dataset.dec || '0', 10), unit = pg.dataset.unit || '';
      const calc = (v) => model === 'compound' ? (v.base || 0) * Math.pow(1 + (v.rate || 0) / 100, v.years || 0) : (v.a || 0) * (v.b || 0);
      const update = () => {
        const v = {};
        pg.querySelectorAll('input[type=range]').forEach((r) => { v[r.dataset.k] = parseFloat(r.value); const o = r.parentNode.querySelector('.pg-v'); if (o) o.textContent = fmt(parseFloat(r.value), 0) + (o.dataset.unit || ''); });
        const res = calc(v);
        pg.querySelector('.pg-r').textContent = fmt(res, dec) + unit;
        pg.querySelector('.pg-bar').style.setProperty('--w', Math.min(100, res / mx * 100).toFixed(1) + '%');
      };
      pg.querySelectorAll('input[type=range]').forEach((r) => r.addEventListener('input', update));
    });
    // ---- interaction layer (progressive enhancement; every visual is complete without it) ----
    const mk = (tag, cls, html) => { const e = document.createElement(tag); if (cls) e.className = cls; if (html) e.innerHTML = html; return e; };
    // stream: play/pause, speed, reset, click a server to break/restore it
    view.querySelectorAll('.stm-wrap').forEach((w) => {
      const box = w.querySelector('.stm'); if (!box || w.dataset.ctl) return; w.dataset.ctl = '1'; w.classList.add('ctl-on');
      const bar = mk('div', 'fig-ctl', '<button type="button" data-a="play">⏸ 멈춤</button><label>속도 <input type="range" min="0.5" max="3" step="0.5" value="1" aria-label="입자 속도"></label><button type="button" data-a="reset">처음으로</button><span class="hint">서버를 눌러 장애를 일으켜 보세요</span>');
      box.after(bar);
      const lanes = () => [...w.querySelectorAll('.stm-ln')];
      bar.querySelector('[data-a=play]').onclick = (ev) => { const p = w.classList.toggle('paused'); ev.target.textContent = p ? '▶ 재생' : '⏸ 멈춤'; };
      bar.querySelector('input').oninput = (ev) => w.style.setProperty('--spd', ev.target.value);
      bar.querySelector('[data-a=reset]').onclick = () => { lanes().forEach((l) => { l.style.animation = 'none'; void l.offsetWidth; l.style.animation = ''; }); w.classList.remove('paused'); bar.querySelector('[data-a=play]').textContent = '⏸ 멈춤'; w.querySelectorAll('.stm-n.sv').forEach((n) => { if (n.dataset.was) setSv(n, n.dataset.was); }); };
      const setSv = (n, st) => { n.classList.remove('ok', 'slow', 'down'); n.classList.add(st); const em = n.querySelector('em'); if (em) em.textContent = { ok: '정상', slow: '느림', down: '중단' }[st]; const ln = n.parentNode.querySelector('.stm-ln'); if (ln) ln.classList.toggle('off', st === 'down'); };
      w.querySelectorAll('.stm-n.sv').forEach((n) => {
        n.dataset.was = n.classList.contains('down') ? 'down' : n.classList.contains('slow') ? 'slow' : 'ok'; n.tabIndex = 0; n.setAttribute('role', 'button');
        const flip = () => setSv(n, n.classList.contains('down') ? (n.dataset.was === 'down' ? 'ok' : n.dataset.was) : 'down');
        n.addEventListener('click', flip); n.addEventListener('keydown', (e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); flip(); } });
      });
    });
    // cells: scrub through the frames (prev / slider / next / auto-play)
    view.querySelectorAll('.cells').forEach((c) => {
      const fr = [...c.querySelectorAll('.cfr')]; if (fr.length < 2 || c.dataset.ctl) return; c.dataset.ctl = '1';
      const bar = mk('div', 'fig-ctl', '<button type="button" data-a="prev" aria-label="이전 단계">←</button><label>단계 <input type="range" min="1" max="' + fr.length + '" step="1" value="1" aria-label="단계"></label><button type="button" data-a="next" aria-label="다음 단계">→</button><button type="button" data-a="auto">▶ 자동 재생</button><span class="hint">슬라이더를 끌어 시간을 앞뒤로 움직여 보세요</span>');
      c.querySelector('.clegend').after(bar);
      const rng = bar.querySelector('input'); let k = 0, timer = null;
      const show = (i) => { k = Math.max(0, Math.min(fr.length - 1, i)); fr.forEach((f, j) => { f.hidden = j !== k; }); rng.value = String(k + 1); };
      const stop = () => { if (timer) { clearInterval(timer); timer = null; bar.querySelector('[data-a=auto]').textContent = '▶ 자동 재생'; } };
      bar.querySelector('[data-a=prev]').onclick = () => { stop(); show(k - 1); }; bar.querySelector('[data-a=next]').onclick = () => { stop(); show(k + 1); };
      rng.oninput = () => { stop(); show(parseInt(rng.value, 10) - 1); };
      bar.querySelector('[data-a=auto]').onclick = (ev) => { if (timer) { stop(); return; } ev.target.textContent = '⏸ 멈춤'; timer = setInterval(() => { if (k >= fr.length - 1) { stop(); return; } show(k + 1); }, 1600); };
      show(0);
    });
    // graphs: hover/focus a node → its neighbours and edges stay lit; click pins the FULL dependency path (all ancestors + descendants, like Nx "focus"); click again or Esc clears
    view.querySelectorAll('.dagwrap svg').forEach((svg) => {
      const nodes = [...svg.querySelectorAll('.gn')], edges = [...svg.querySelectorAll('.ge')]; if (!nodes.length) return;
      let pinned = null;
      const walk = (id, dir) => { const seen = new Set([id]), q = [id]; while (q.length) { const c = q.shift(); edges.forEach((e) => { const a = dir === 'down' ? e.dataset.f : e.dataset.t, b = dir === 'down' ? e.dataset.t : e.dataset.f; if (a === c && !seen.has(b)) { seen.add(b); q.push(b); } }); } return seen; };
      const lit = (id, deep) => {
        svg.classList.add('gx'); let keep;
        if (deep) { keep = new Set([...walk(id, 'down'), ...walk(id, 'up')]); }
        else { keep = new Set([id]); edges.forEach((e) => { if (e.dataset.f === id || e.dataset.t === id) { keep.add(e.dataset.f); keep.add(e.dataset.t); } }); }
        edges.forEach((e) => e.classList.toggle('on', keep.has(e.dataset.f) && keep.has(e.dataset.t) && (deep ? true : (e.dataset.f === id || e.dataset.t === id))));
        nodes.forEach((n) => n.classList.toggle('on', keep.has(n.dataset.n)));
      };
      const off = () => { svg.classList.remove('gx'); nodes.concat(edges).forEach((x) => x.classList.remove('on')); };
      const restore = () => { if (pinned) lit(pinned, true); else off(); };
      nodes.forEach((n) => {
        n.tabIndex = 0; n.style.cursor = 'pointer';
        n.addEventListener('mouseenter', () => { if (!pinned) lit(n.dataset.n, false); }); n.addEventListener('mouseleave', restore);
        n.addEventListener('focus', () => { if (!pinned) lit(n.dataset.n, false); }); n.addEventListener('blur', restore);
        const pin = () => { pinned = pinned === n.dataset.n ? null : n.dataset.n; restore(); };
        n.addEventListener('click', pin); n.addEventListener('keydown', (ev) => { if (ev.key === 'Enter' || ev.key === ' ') { ev.preventDefault(); pin(); } else if (ev.key === 'Escape') { pinned = null; restore(); } });
      });
    });
    // Editors flatten nested code spans. Restore only safe, generated span markup.
    view.querySelectorAll('.codeblk[data-rp-code]').forEach((block) => {
      if(block.dataset.rpCodeReady)return;
      try {
        const bytes=Uint8Array.from(atob(block.dataset.rpCode),c=>c.charCodeAt(0));
        const data=JSON.parse(new TextDecoder().decode(bytes));
        if(data.version!==1||typeof data.text!=='string'||typeof data.html!=='string')return;
        const pre=block.querySelector('pre');if(!pre)return;
        let code=pre.querySelector('code');if(!code){code=document.createElement('code');pre.replaceChildren(code);}
        const template=document.createElement('template');template.innerHTML=data.html;
        const safe=node=>{
          if(node.nodeType===3)return document.createTextNode(node.textContent);
          if(node.nodeType!==1)return document.createTextNode('');
          if(node.tagName!=='SPAN')return document.createTextNode(node.textContent);
          const span=document.createElement('span');
          span.className=[...node.classList].filter(c=>['cl','mk','k','s','c','n','a'].includes(c)).join(' ');
          if(/^\d+$/.test(node.dataset.n||''))span.dataset.n=node.dataset.n;
          node.childNodes.forEach(child=>span.appendChild(safe(child)));return span;
        };
        code.replaceChildren(...[...template.content.childNodes].map(safe));
        block.dataset.rpCodeReady='1';
      } catch(error) { /* literal source code remains readable without enhancement */ }
    });
    // code: hover a numbered note ↔ its highlighted lines
    view.querySelectorAll('.cnotes').forEach((nb) => {
      const fig = nb.previousElementSibling; if (!fig || !fig.classList.contains('codeblk')) return;
      nb.querySelectorAll('.cnote').forEach((note, i) => {
        const lines = () => [...fig.querySelectorAll('.cl.mk[data-n="' + (i + 1) + '"]')];
        const on = (v) => { note.classList.toggle('hot', v); lines().forEach((l) => l.classList.toggle('hot', v)); };
        note.addEventListener('mouseenter', () => on(true)); note.addEventListener('mouseleave', () => on(false));
        lines().forEach((l) => { l.addEventListener('mouseenter', () => on(true)); l.addEventListener('mouseleave', () => on(false)); });
      });
    });
    const counters = [...view.querySelectorAll('[data-count]')];
    const rings = [...view.querySelectorAll('.rp-ring .fg')];
    const lines = [...view.querySelectorAll('ol.tl')];
    if (!reducedMotion) {
      counters.forEach((el) => { el.textContent = fmt(0, parseInt(el.dataset.dec || '0', 10)); });
      rings.forEach((c) => { c.style.strokeDashoffset = '314.16'; });
    }
    function count(el) {
      if (el.dataset.done) return;
      el.dataset.done = '1';
      const to = parseFloat(el.dataset.count), dec = parseInt(el.dataset.dec || '0', 10);
      if (reducedMotion) { el.textContent = fmt(to, dec); return; }
      const t0 = performance.now();
      const step = (now) => {
        const p = Math.min(1, (now - t0) / 1100);
        el.textContent = fmt(to * ease(p), dec);
        if (p < 1) requestAnimationFrame(step);
      };
      requestAnimationFrame(step);
    }
    const reveal = (el) => {
      el.classList.add('in');
      el.querySelectorAll('[data-count]').forEach(count);
      el.querySelectorAll('.rp-ring .fg').forEach((c) => { c.style.strokeDashoffset = c.dataset.off; });
      if (el.matches('[data-count]')) count(el);
    };
    const io = new IntersectionObserver((entries) => {
      entries.forEach((e) => { if (e.isIntersecting) { reveal(e.target); io.unobserve(e.target); } });
    }, { threshold: 0.12, rootMargin: '0px 0px -6% 0px' });
    view.querySelectorAll('.rv').forEach((el) => io.observe(el));
    const lineIo = new IntersectionObserver((entries) => {
      entries.forEach((e) => {
        if (!e.isIntersecting) return;
        const ln = e.target.querySelector('.ln');
        if (ln) ln.style.height = Math.max(0, e.target.offsetHeight - 24) + 'px';
        lineIo.unobserve(e.target);
      });
    }, { threshold: 0.08 });
    lines.forEach((ol) => lineIo.observe(ol));
    if (reducedMotion) {
      // motion off: show the final state of every visual immediately
      view.querySelectorAll('.rv').forEach(reveal);
      view.querySelectorAll('animateMotion').forEach((m) => m.parentNode.remove());
      lines.forEach((ol) => { const ln = ol.querySelector('.ln'); if (ln) ln.style.height = '100%'; });
    }
    // scroll-spy for the section nav inside the top bar
    const nav = document.getElementById('rp-nav');
    const links = nav ? [...nav.querySelectorAll('a')] : [];
    const center = (a) => { if (nav) nav.scrollTo({ left: a.offsetLeft - (nav.clientWidth - a.offsetWidth) / 2, behavior: reducedMotion ? 'auto' : 'smooth' }); };
    const spy = new IntersectionObserver((entries) => {
      entries.forEach((e) => {
        if (!e.isIntersecting) return;
        links.forEach((a) => { const on = a.getAttribute('href') === '#' + e.target.id; a.classList.toggle('on', on); if (on) center(a); });
      });
    }, { rootMargin: '-30% 0px -60% 0px' });
    view.querySelectorAll('section[id]').forEach((sec) => spy.observe(sec));
    links.forEach((a) => a.addEventListener('click', (ev) => {
      const t = document.querySelector(a.getAttribute('href'));
      if (!t) return;
      ev.preventDefault();
      const hud = document.querySelector('.rp-hud');
      window.scrollTo({ top: t.getBoundingClientRect().top + window.scrollY - (hud ? hud.offsetHeight : 0) - 12, behavior: reducedMotion ? 'auto' : 'smooth' });
    }));
  }
"""




def _e(v: Any) -> str:
    return html.escape("" if v is None else str(v).replace(chr(167), " "))


_NUM_RX = re.compile(r"([−+\-]?\d[\d,]*(?:\.\d+)?\s?(?:%|초|s|ms|분|회|개|배|건|MB|GB|x|×)(?![\w가-힣]))")


_FEAT_INLINE = re.compile(r"(?<![A-Za-z0-9-])FEAT-\d+(?!\d)")


def _rich_plain(v: Any) -> str:
    """Escape, then wrap quantities (919초, −46.7%, 55개 …) so numbers pop out of sentences."""
    t = _NUM_RX.sub(r'<span class="hn">\1</span>', _e(v))
    return _FEAT_INLINE.sub(lambda m: f'<a class="fl" href="#feat-{m.group(0)}">{m.group(0)}</a>', t)


def _num(v: Any) -> float | None:
    try:
        return float(v)
    except (TypeError, ValueError):
        return None


def _fmt(v: Any, decimals: int | None = None) -> str:
    n = _num(v)
    if n is None:
        return _e(v)
    if decimals is not None:
        return f"{n:,.{decimals}f}"
    return f"{int(n):,}" if n.is_integer() else f"{n:,}"


def _tone(t: Any) -> str:
    return t if t in {"ok", "warn", "danger", "accent", "muted"} else "accent"


def _tag_class(text: str) -> str:
    if "✓" in text or "확인" in text or "완료" in text:
        return "ok"
    if "!" in text or "미달" in text or "미검증" in text:
        return "warn"
    if "⏸" in text or "미지정" in text:
        return "muted"
    return ""


def _is_done(text: str) -> bool:
    return "완료" in text or "병합" in text and "미병합" not in text


def _story_html(items: list[Any] | str | None, cls: str = "") -> str:
    """Medium-style prose written by the author in prd-deck.json -> narrative.<key>.
    Items: str -> paragraph, {"h": ...} -> small heading, {"pull": ...} -> large pull quote.
    A raw string is split on blank lines (and ### headings) rather than iterated char-by-char."""
    if not items:
        return ""
    if isinstance(items, str):
        parsed: list[Any] = []
        for chunk in re.split(r"\n\s*\n", items.strip()):
            chunk = chunk.strip()
            if not chunk:
                continue
            if chunk.startswith("### "):
                parsed.append({"h": chunk[4:].strip()})
            elif chunk.startswith("## "):
                parsed.append({"h": chunk[3:].strip()})
            else:
                parsed.append(chunk)
        items = parsed
    out = []
    for it in items:
        if isinstance(it, dict) and it.get("quote"):
            out.append(f'<blockquote class="bq">{_rich(it["quote"])}</blockquote>')
        elif isinstance(it, dict) and it.get("ol"):
            out.append("<ol>" + "".join(f"<li>{_rich(x)}</li>" for x in it["ol"]) + "</ol>")
        elif isinstance(it, dict) and it.get("pull"):
            out.append(f'<blockquote class="pq">{_rich(it["pull"])}</blockquote>')
        elif isinstance(it, dict) and it.get("h"):
            out.append(f'<h3>{_e(it["h"])}</h3>')
        else:
            out.append(f"<p>{_rich(it)}</p>")
    return f'<div class="story rv {cls}">{"".join(out)}</div>'


def _ins_story(parts: list[str], story: str) -> None:
    if story:
        parts.insert(1 if parts and parts[0].startswith('<div class="rp-key') else 0, story)


def _table(headers: list[str], rows: list[list[str]]) -> str:
    if not rows:
        return ""
    head = "".join(f"<th>{_e(h)}</th>" for h in headers)
    labels = [_e(h) for h in headers]
    body = "".join("<tr>" + "".join(f'<td data-l="{labels[i] if i < len(labels) else ""}">{c}</td>' for i, c in enumerate(r)) + "</tr>" for r in rows)
    return f'<div class="tbl-wrap rv"><table><thead><tr>{head}</tr></thead><tbody>{body}</tbody></table></div>'


def _stat(value: Any, label: str, unit: str = "", decimals: int | None = None) -> str:
    n = _num(value)
    attrs = f' data-count="{n}" data-dec="{decimals or 0}"' if n is not None else ""
    u = f"<small>{_e(unit)}</small>" if unit else ""
    return f'<div class="s"><div class="v"><span{attrs}>{_fmt(value, decimals)}</span>{u}</div><div class="l">{_e(label)}</div></div>'


def _key(msg: str, stats: list[str]) -> str:
    # Blue is reserved for short meaningful phrases, never a whole sentence.
    msg = re.sub(r'<b>(.*?)</b>', lambda m: m.group(0) if len(html.unescape(re.sub(r'<[^>]+>', '', m.group(1)))) <= 32 else m.group(1), msg, flags=re.S)
    return f'<div class="rp-key rv">{"".join(stats)}<p class="msg">{msg}</p></div>'


def _section(idx: int, sid: str, title: str, body: str, lead: str = "", total: int = 0) -> str:
    lead_html = f'<p class="rp-lead rv">{lead}</p>' if lead else ""
    return f'<section id="{sid}" data-nav="{_e(title)}"><header class="sec-head rv"><span class="sec-no" aria-hidden="true"><b>{idx:02d}</b>{f"<i>/{total:02d}</i>" if total else ""}</span><h2>{_e(title)}</h2></header>{lead_html}{body}</section>'



# ---------------------------------------------------------------------------
# Report diagrams (inline SVG, server-rendered; SMIL/CSS animation for flow)
# viewBox width is 980 and the report column is ~1040px, so on-screen scale >= 1.
# ---------------------------------------------------------------------------

def _est(t: str, fs: float) -> float:
    return sum(fs * 0.96 if ord(c) > 127 else (fs * 0.64 if (c.isupper() or c.isdigit()) else fs * 0.54) for c in t)


def _wrap(t: str, maxw: float, fs: float, maxlines: int = 2) -> list[str]:
    lines: list[str] = []
    cur = ""
    for w in str(t).split(" "):
        trial = (cur + " " + w).strip()
        if _est(trial, fs) <= maxw or not cur:
            cur = trial
        else:
            lines.append(cur)
            cur = w
    if cur:
        lines.append(cur)
    out: list[str] = []
    for ln in lines:
        while _est(ln, fs) > maxw and len(ln) > 1:
            k = len(ln)
            while k > 1 and _est(ln[:k], fs) > maxw:
                k -= 1
            cands = [i + 1 for i in range(2, k) if ln[i] in "-:./_"] + [i for i in range(3, k) if ln[i - 1].islower() and ln[i].isupper()]
            if cands:  # prefer breaking a long identifier after a separator or at a camelCase boundary
                k = max(cands)
            out.append(ln[:k])
            ln = ln[k:]
        out.append(ln)
    if len(out) > maxlines:
        out = out[:maxlines]
        out[-1] = out[-1][:-1] + "…"
    return out


def _txt(x: float, y: float, lines: list[str], fs: float, weight: int = 600, anchor: str = "start", fill: str = "var(--rp-text)") -> str:
    lh = fs * 1.32
    return "".join(
        f'<text x="{x:.1f}" y="{y + i * lh:.1f}" font-size="{fs}" font-weight="{weight}" text-anchor="{anchor}" fill="{fill}">{_e(l)}</text>'
        for i, l in enumerate(lines)
    )


def _tone_color(t: str) -> str:
    return {"ok": "var(--state-ok)", "warn": "var(--state-warn)", "danger": "var(--state-danger)", "accent": "var(--accent)", "muted": "var(--line-strong)"}.get(t, "var(--accent)")


def _fig(fid: str, caption: str, vb_h: float, body: str, note: str = "") -> str:
    marker = (
        f'<defs><marker id="{fid}-ar" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto-start-reverse">'
        '<path d="M0 0L10 5L0 10z" fill="var(--accent)"/></marker></defs>'
    ) if "marker-end" in body else ""
    note_html = f'<p class="fig-cap">{_e(note)}</p>' if note else ""
    return (
        f'<figure class="fig rv"><figcaption>{_cap(caption)}</figcaption>'
        f'<svg id="{fid}" viewBox="0 0 980 {vb_h:.0f}" role="img" aria-label="{_e(caption)}">{marker}{body}</svg></figure>{note_html}'
    )


def _bez(x1: float, y1: float, x2: float, y2: float) -> str:
    if x2 >= x1:
        mx = (x1 + x2) / 2
        return f"M{x1:.1f} {y1:.1f} C{mx:.1f} {y1:.1f} {mx:.1f} {y2:.1f} {x2:.1f} {y2:.1f}"
    my = (y1 + y2) / 2
    return f"M{x1:.1f} {y1:.1f} C{x1:.1f} {my:.1f} {x2:.1f} {my:.1f} {x2:.1f} {y2:.1f}"


def _pulse_css(fid: str, n: int) -> str:
    p = 100.0 / max(1, n)
    return (
        f"<style>@keyframes {fid}k{{0%,{p:.1f}%{{stroke:var(--accent);fill:var(--accent-soft)}}{p + 1:.1f}%,100%{{stroke:var(--line-strong);fill:var(--bg-surface)}}}}</style>"
    )


def _packet(path: str, n: int, i: int, total: float) -> str:
    t0, t1 = i / n, min(0.999, (i + 0.85) / n)
    e = min(1.0, t1 + 0.001)
    return (
        f'<circle r="6" fill="var(--accent)" opacity="0"><animateMotion dur="{total:.1f}s" repeatCount="indefinite" calcMode="linear" '
        f'keyPoints="0;0;1;1" keyTimes="0;{t0:.3f};{t1:.3f};1" path="{path}"/>'
        f'<animate attributeName="opacity" dur="{total:.1f}s" repeatCount="indefinite" values="0;1;1;0;0" keyTimes="0;{t0 + 0.001:.3f};{t1:.3f};{e:.3f};1"/></circle>'
    )


def _columns(nodes: list[dict[str, Any]], edges: list[dict[str, Any]]) -> list[list[dict[str, Any]]]:
    """Group nodes into columns: by explicit x (clustered), by explicit col, else by dependency depth."""
    if all("x" in n for n in nodes):
        groups: list[list[dict[str, Any]]] = []
        for n in sorted(nodes, key=lambda n: n["x"]):
            if groups and abs(groups[-1][0]["x"] - n["x"]) < 70:
                groups[-1].append(n)
            else:
                groups.append([n])
        return groups
    if all("col" in n for n in nodes):
        keys = sorted({n["col"] for n in nodes})
        return [[n for n in nodes if n["col"] == k] for k in keys]
    depth = {n["id"]: 0 for n in nodes}
    for _ in range(len(nodes)):
        changed = False
        for e in edges:
            a, b = e.get("from"), e.get("to")
            if a in depth and b in depth and depth[b] < depth[a] + 1 and depth[a] + 1 < len(nodes):
                depth[b] = depth[a] + 1
                changed = True
        if not changed:
            break
    levels = sorted(set(depth.values()))
    return [[n for n in nodes if depth[n["id"]] == lv] for lv in levels]


def _fig_flow(nodes: list[dict[str, Any]], edges: list[dict[str, Any]], steps: list[dict[str, Any]] | None = None, caption: str = "구성요소와 요청이 흐르는 경로", note: str = "", fid: str = "fig-flow") -> str:
    nodes = _graph_display_nodes(nodes)
    steps = steps or []
    if not nodes:
        return ""
    groups = _columns(nodes, edges)
    ncol = len(groups)
    if ncol <= 1:
        nw, gapx = 380.0, 0.0
    else:
        gapx = 120.0 if ncol <= 3 else (60.0 if ncol <= 5 else 48.0)
        nw = (940 - (ncol - 1) * gapx) / ncol
    colw = nw + gapx
    byid: dict[str, dict[str, Any]] = {}
    col_h: list[float] = []
    for ci, g in enumerate(groups):
        y = 24.0
        for n in (sorted(g, key=lambda n: n["y"]) if all("y" in n for n in g) else g):
            inner = nw - 28
            longest = max(_est(w, 1) for w in (str(n.get("title", "")).split() or ["a"]))
            fs = round(max(13.5, min(16.0, inner / max(longest, 1))), 1)
            tl, sl = _wrap(n.get("title", ""), inner, fs, 2), _wrap(n.get("sub", ""), inner, 14, 2)
            h = 22 + len(tl) * 21 + len(sl) * 18 + 10 + 26
            byid[n["id"]] = {**n, "x": 20 + ci * colw, "y": y, "w": nw, "h": h, "_t": tl, "_s": sl, "_fs": fs}
            y += h + 44
        col_h.append(y - 44)
    top = max(col_h)
    for ci, g in enumerate(groups):
        for n in g:
            byid[n["id"]]["y"] += (top - col_h[ci]) / 2
    vb_h = top + 70
    nsteps = max(1, len(steps))
    total = nsteps * 1.5
    first: dict[str, int] = {}
    for i, st in enumerate(steps):
        for nid in st.get("activeNodes", []):
            first.setdefault(nid, i)
    parts = [_pulse_css(fid, nsteps)]
    paths: list[str] = []
    labels: list[tuple[float, float, str]] = []
    for e in edges:
        a, b = byid.get(e.get("from")), byid.get(e.get("to"))
        if not a or not b:
            paths.append("")
            continue
        x1, y1 = a["x"] + a["w"], a["y"] + a["h"] / 2
        x2, y2 = b["x"], b["y"] + b["h"] / 2
        if b["x"] < a["x"] + a["w"] - 4:  # same column or backwards: use vertical hand-off
            x1, x2 = a["x"] + a["w"] / 2, b["x"] + b["w"] / 2
            y1, y2 = (a["y"] + a["h"], b["y"]) if b["y"] > a["y"] else (a["y"], b["y"] + b["h"])
        d = _bez(x1, y1, x2, y2)
        paths.append(d)
        parts.append(f'<path d="{d}" fill="none" stroke="var(--line-strong)" stroke-width="2.4"/>')
        parts.append(f'<path d="{d}" fill="none" stroke="var(--accent)" stroke-width="2.4" class="dash-flow" marker-end="url(#{fid}-ar)" opacity=".75"/>')
        labels.append(((x1 + x2) / 2, (y1 + y2) / 2, e.get("label", "")))
    for nid, n in byid.items():
        w, h = n["w"], n["h"]
        dash = ' stroke-dasharray="7 5"' if n.get("proposed") else ""
        anim = f' style="animation:{fid}k {total:.1f}s linear infinite;animation-delay:{first.get(nid, 0) * 1.5:.1f}s"' if nid in first else ""
        parts.append(f'<rect class="nd" x="{n["x"]}" y="{n["y"]:.1f}" width="{w}" height="{h:.1f}" rx="16" fill="var(--bg-surface)" stroke="var(--line-strong)" stroke-width="2"{dash}{anim}/>')
        t_lines, s_lines, tfs = n["_t"], n["_s"], n["_fs"]
        y0 = n["y"] + 30
        parts.append(_txt(n["x"] + 14, y0, t_lines, tfs, 800))
        y0 += len(t_lines) * 21 + 4
        parts.append(_txt(n["x"] + 14, y0, s_lines, 14, 500, fill="var(--rp-text-2)"))
        tag = n.get("tag") or ("[제안 · 후보]" if n.get("proposed") else ("[✓ 확인됨 · 현행]" if "proposed" in n else ""))
        if tag:
            parts.append(_txt(n["x"] + 14, n["y"] + h - 14, [tag], 13, 700, fill="var(--accent)" if n.get("proposed") else "var(--rp-muted)"))
    placed: list[tuple[float, float, float, float]] = []
    rects = [(n["x"] - 2, n["y"] - 2, n["x"] + n["w"] + 2, n["y"] + n["h"] + 2) for n in byid.values()]
    pills = []
    for lx, ly, lab in labels:
        if not lab:
            continue
        pw, ph = _est(lab, 13) + 18, 26
        for dy in (0, -34, 34, -68, 68, -102, 102):
            cx, cy = lx, min(max(ly + dy, 16), vb_h - 16)
            box = (cx - pw / 2, cy - ph / 2, cx + pw / 2, cy + ph / 2)
            if not any(box[0] < r[2] and box[2] > r[0] and box[1] < r[3] and box[3] > r[1] for r in rects + placed):
                break
        placed.append(box)
        pills.append(f'<rect x="{box[0]:.1f}" y="{box[1]:.1f}" width="{pw:.1f}" height="{ph}" rx="13" fill="var(--bg-stage)" stroke="var(--accent)" stroke-width="1.4"/>' + _txt((box[0] + box[2]) / 2, box[1] + 18, [lab], 13, 700, "middle", "var(--accent)"))
    parts.extend(pills)
    for i, st in enumerate(steps):
        ei = st.get("activeEdge")
        if isinstance(ei, int) and 0 <= ei < len(paths) and paths[ei]:
            parts.append(_packet(paths[ei], nsteps, i, total))
    return _fig(fid, caption, vb_h, "".join(parts), note or "파란 신호가 단계 순서대로 경로를 따라 이동합니다. 점선 상자는 제안·후보 단계예요.")


def _fig_journey(steps: list[dict[str, Any]], caption: str = "사용자가 거치는 여정 흐름") -> str:
    n = len(steps)
    if not n:
        return ""
    gap = 40
    bw = (980 - 40 - (n - 1) * gap) / n
    h = 128
    total = n * 1.5
    fid = "fig-journey"
    parts = [_pulse_css(fid, n)]
    for i, st in enumerate(steps):
        x = 20 + i * (bw + gap)
        parts.append(f'<rect class="nd" x="{x:.1f}" y="30" width="{bw:.1f}" height="{h}" rx="18" fill="var(--bg-surface)" stroke="var(--line-strong)" stroke-width="2" style="animation:{fid}k {total:.1f}s linear infinite;animation-delay:{i * 1.5:.1f}s"/>')
        parts.append(f'<circle cx="{x + 26:.1f}" cy="30" r="15" fill="var(--rp-text)"/>' + _txt(x + 26, 36, [str(i + 1)], 14, 800, "middle", "var(--bg-stage)"))
        parts.append(_txt(x + 16, 80, _wrap(st.get("label") or st.get("stage", ""), bw - 32, 17, 2), 17, 800))
        parts.append(_txt(x + 16, 30 + h - 16, [st.get("sub") or st.get("featureId", "")], 14, 700, fill="var(--accent)"))
        if i < n - 1:
            x1, x2 = x + bw, x + bw + gap
            parts.append(f'<path d="M{x1:.1f} {30 + h / 2} L{x2:.1f} {30 + h / 2}" stroke="var(--accent)" stroke-width="2.6" class="dash-flow" marker-end="url(#{fid}-ar)"/>')
            parts.append(_packet(f"M{x1:.1f} {30 + h / 2} L{x2:.1f} {30 + h / 2}", n, i, total))
    return _fig(fid, caption, 30 + h + 30, "".join(parts))


def _fig_states(states: list[dict[str, Any]], caption: str = "상태가 바뀌는 순서", note: str = "원 테두리 색은 상태의 성격을 뜻해요: 회색 대기 · 파랑 진행 · 초록 정상 · 노랑 주의 · 적색 오류.") -> str:
    n = len(states)
    if not n:
        return ""
    colw = 980 / n
    rx = min(112, colw / 2 - 34)
    title_lines = [_wrap(st.get("title", ""), rx * 1.6, 15, 99) for st in states]
    metric_lines = [_wrap(str(st.get("metric", "")), colw - 24, 14, 99) for st in states]
    ry = max(56, max(map(len, title_lines)) * 10 + 18)
    cy = ry + 32
    total = n * 1.5
    fid = "fig-states"
    parts = [_pulse_css(fid, n)]
    for i, st in enumerate(states):
        cx = colw * (i + 0.5)
        col = _tone_color(st.get("tone", "accent"))
        parts.append(f'<ellipse class="nd" cx="{cx:.1f}" cy="{cy}" rx="{rx:.1f}" ry="{ry}" fill="var(--bg-surface)" stroke="{col}" stroke-width="1.2" style="animation:{fid}k {total:.1f}s linear infinite;animation-delay:{i * 1.5:.1f}s"/>')
        parts.append(_txt(cx, cy - (len(title_lines[i]) - 1) * 10, title_lines[i], 15, 800, "middle"))
        parts.append(_txt(cx, cy + ry + 28, metric_lines[i], 14, 700, "middle", "var(--rp-text-2)"))
        if i < n - 1:
            x1, x2 = cx + rx, colw * (i + 1.5) - rx
            d = f"M{x1:.1f} {cy} L{x2:.1f} {cy}"
            parts.append(f'<path d="{d}" fill="none" stroke="var(--line-strong)" stroke-width="1.6" stroke-linecap="round"/>' + _arrowhead(x2, cy, "right") + _packet(d, n, i, total))
    return _fig(fid, caption, cy + ry + 48 + (max(map(len, metric_lines)) - 1) * 19, "".join(parts), note)


def _fig_waves(waves: list[dict[str, Any]], caption: str = "병렬로 나눈 구현 단계와 선후 관계", note: str = "테두리 색: 초록 완료 · 파랑 진행 중 · 노랑 대기. 점선 영역은 서로 파일이 겹치지 않아 동시에 구현할 수 있는 단계예요.") -> str:
    waves = _graph_display_nodes(waves)
    if not waves:
        return ""
    lanes: dict[str, list[dict[str, Any]]] = {}
    if all("lane" in w for w in waves):
        for w in waves:
            lanes.setdefault(w["lane"], []).append(w)
    else:  # derive lanes from dependency depth
        depth = {w["id"]: 0 for w in waves}
        for _ in range(len(waves)):
            for w in waves:
                for dep in w.get("dependsOn") or []:
                    if dep in depth and depth[w["id"]] <= depth[dep]:
                        depth[w["id"]] = depth[dep] + 1
        for w in waves:
            lanes.setdefault(f"d{depth[w['id']]}", []).append(w)
    cols = len(lanes)
    colw = (980 - 40) / cols
    nw = colw - 84
    pos: dict[str, tuple[float, float, float, float]] = {}
    col_h: list[float] = []
    for ci, ws in enumerate(lanes.values()):
        y = 56.0
        for w in ws:
            t_lines = _wrap(w.get("title", ""), nw - 28, 15, 2)
            h = 22 + 20 + len(t_lines) * 20 + 30
            pos[w["id"]] = (20 + ci * colw + 2, y, nw, h)
            y += h + 22
        col_h.append(y)
    vb_h = max(col_h) + 16
    fid = "fig-waves"
    parts = []
    for ci, ws in enumerate(lanes.values()):
        if len(ws) > 1:
            x0 = 20 + ci * colw - 12
            parts.append(f'<rect x="{x0:.1f}" y="14" width="{nw + 28:.1f}" height="{col_h[ci] - 8:.1f}" rx="22" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="2" stroke-dasharray="8 6"/>')
            parts.append(_txt(x0 + 16, 38, ["동시 진행 · 충돌 파일 없음"], 13, 800, fill="var(--accent)"))
    for w in waves:
        for dep in w.get("dependsOn") or []:
            if dep in pos:
                ax, ay, aw, ah = pos[dep]
                bx, by, bw_, bh = pos[w["id"]]
                d = _bez(ax + aw, ay + ah / 2, bx, by + bh / 2)
                parts.append(f'<path d="{d}" fill="none" stroke="var(--line-strong)" stroke-width="2.4"/><path d="{d}" fill="none" stroke="var(--accent)" stroke-width="2.4" class="dash-flow" marker-end="url(#{fid}-ar)" opacity=".8"/>')
    for w in waves:
        x, y, ww, h = pos[w["id"]]
        stt = w.get("status", "")
        col = "var(--state-ok)" if _is_done(stt) else ("var(--accent)" if "진행" in stt else "var(--state-warn)")
        parts.append(f'<rect x="{x:.1f}" y="{y:.1f}" width="{ww:.1f}" height="{h:.1f}" rx="14" fill="var(--bg-stage)" stroke="{col}" stroke-width="2.6"/>')
        parts.append(_txt(x + 14, y + 24, [w["id"]], 13, 800, fill=col))
        parts.append(_txt(x + 14, y + 46, _wrap(w.get("title", ""), ww - 28, 15, 2), 15, 800))
        lines_n = len(_wrap(w.get("title", ""), ww - 28, 15, 2))
        parts.append(_txt(x + 14, y + 46 + lines_n * 20 + 8, _wrap(stt, ww - 28, 13, 1), 13, 700, fill="var(--rp-text-2)"))
    return _graph_with_title_legend(_fig(fid, caption, vb_h, "".join(parts), note), waves)


def _donut(parts: list[tuple[float, str, str]], big: str, small: str) -> str:
    total = sum(v for v, _, _ in parts) or 1
    c = 2 * 3.14159265 * 54
    acc = 0.0
    segs = []
    for v, col, _ in parts:
        frac = v / total
        segs.append(f'<circle class="seg" cx="70" cy="70" r="54" fill="none" stroke="{col}" stroke-width="22" stroke-dasharray="{frac * c:.1f} {c:.1f}" stroke-dashoffset="{-acc * c:.1f}" transform="rotate(-90 70 70)"/>')
        acc += frac
    legend = "".join(f'<li><i style="background:{col}"></i>{_e(lab)} <b>{int(v)}</b></li>' for v, col, lab in parts)
    return (
        f'<div class="donut rv"><div class="ring"><svg viewBox="0 0 140 140" aria-hidden="true"><circle cx="70" cy="70" r="54" fill="none" stroke="var(--bg-subtle)" stroke-width="22"/>{"".join(segs)}</svg>'
        f'<div class="c"><b>{_e(big)}</b><span>{_e(small)}</span></div></div><ul>{legend}</ul></div>'
    )




# ---------------------------------------------------------------------------
# Generic layer: report.json -> article HTML
# ---------------------------------------------------------------------------

_TOKEN_RX = re.compile(r"(`[^`\n]+?`|\*\*.+?\*\*|==.+?==)")


def _with_code(text: str, plain: Any) -> str:
    """Render `inline code` inside **bold** / ==highlight== spans; everything else goes through `plain`."""
    return "".join(
        f'<code class="ic">{_e(seg[1:-1])}</code>' if len(seg) > 2 and seg.startswith("`") and seg.endswith("`") else plain(seg)
        for seg in re.split(r"(`[^`\n]+?`)", text)
    )


def _rich(v: Any) -> str:
    """Escape; **bold**, ==highlight== (marker pen) and auto-highlighted quantities (919초, −46.7%, 55개 …)."""
    out = []
    for part in _TOKEN_RX.split("" if v is None else str(v)):
        if part.startswith("`") and part.endswith("`") and len(part) > 2:
            out.append(f'<code class="ic">{_e(part[1:-1])}</code>')
        elif part.startswith("**") and part.endswith("**") and len(part) > 4:
            out.append(f"<b>{_with_code(part[2:-2], _rich_plain)}</b>")
        elif part.startswith("==") and part.endswith("==") and len(part) > 4:
            out.append(f'<mark class="hl">{_with_code(part[2:-2], _e)}</mark>')
        else:
            out.append(_rich_plain(part))
    return "".join(out)


def _cell(c: Any) -> str:
    if isinstance(c, dict):
        if c.get("tag"):
            return f'<span class="tag {c.get("cls") or _tag_class(str(c["tag"]))}">{_e(c["tag"])}</span>'
        if c.get("mono"):
            return f'<span class="mono">{_e(c["mono"])}</span>'
        if c.get("bold"):
            return f'<b>{_e(c["bold"])}</b>' + (f'<br>{_rich(c["text"])}' if c.get("text") else "")
        return _rich(c.get("text", ""))
    return _rich(c)


def _heading(text: str) -> str:
    return f'<h3 class="rv">{_e(text)}</h3>' if text else ""


SECTION_INDEX: dict[str, tuple[int, str]] = {}  # section id -> (number, short name); filled by render_article so KPIs can point at their section


def _kref(ref: Any) -> str:
    """A KPI may name the section that explains it: `ref: "rp-model"` → small link "02 · 줄이는 방법 →"."""
    hit = SECTION_INDEX.get(str(ref or ""))
    if not hit:
        return ""
    no, name = hit
    return f'<a class="kref" href="#{_e(ref)}"><i>{no:02d}</i><span>{_e(name)}</span></a>'


def _b_kpi_band(b: dict[str, Any]) -> str:
    kp = []
    for k in b.get("items", []):
        n = _num(k.get("value"))
        attrs = f' data-count="{n}" data-dec="{k.get("decimals") or 0}"' if n is not None else ""
        unit = f'<small>{_e(k.get("unit"))}</small>' if k.get("unit") else ""
        badge = f'{_e(k.get("badge", ""))} ' if SHOW_BADGES else ""
        tone = _tone(k.get("tone"))
        cnt = int(n) if (n is not None and float(n).is_integer() and 1 <= n <= 12 and not k.get("delta")) else None
        if cnt and not SHOW_BADGES:  # blog: small count visual instead of an empty delta row (filled dots = the count)
            mid = f'<p class="d kd tone-{tone}" aria-hidden="true">{"".join("<span>●</span>" for _ in range(cnt))}</p>'
        else:
            mid = f'<p class="d tone-{tone}">{_e(k.get("delta", ""))}</p>'
        kp.append(
            '<div class="rp-kpi">'
            f'<p class="l">{_e(k.get("label"))}</p><div class="v"><span{attrs}>{_fmt(k.get("value"), k.get("decimals"))}</span>{unit}</div>'
            f'{mid}<p class="n">{badge}{_e(k.get("note", ""))}</p>{_kref(k.get("ref"))}</div>'
        )
    return f'<div class="rp-band rv"><p class="t">{_e(b.get("title", "핵심 지표"))}</p><div class="rp-kpis">{"".join(kp)}</div></div>' if kp else ""


def _b_compare_bars(b: dict[str, Any]) -> str:
    rows = b.get("rows", [])
    if not rows:
        return ""
    mx = _num(b.get("max")) or max((_num(r.get("value")) or 0) for r in rows) or 1
    tg = b.get("target") or {}
    tgt = _num(tg.get("value"))
    unit_default = b.get("unit", "")
    out = []
    for r in rows:
        v = _num(r.get("value")) or 0
        pct = max(1.0, min(100.0, v / mx * 100))
        cls = "after" if r.get("kind") == "after" else ""
        tm = f'<span class="target" style="left:{tgt / mx * 100:.1f}%"></span>' if tgt else ""
        u = _e(r.get("unit", unit_default))
        out.append(
            f'<div class="bar-row rv"><div class="nm"><span>{_e(r.get("label"))}</span><span class="val"><span data-count="{v}" data-dec="0">{_fmt(v)}</span>{u}</span></div>'
            f'<div class="track"><div class="fill {cls}" style="--w:{pct:.1f}%;width:{pct:.1f}%"></div>{tm}</div>'
            f'<div class="note">{_e(r.get("note", ""))}</div></div>'
        )
    legend = '<span><i></i>개선 전·기준</span><span><i class="a"></i>개선 후·결과</span>' + (f'<span><i class="t"></i>{_e(tg.get("label", "목표"))}</span>' if tgt else "")
    ring = ""
    rg = b.get("ring")
    if rg and _num(rg.get("pct")) is not None:
        prog = max(0.0, min(1.0, _num(rg["pct"]) / 100))
        ring = (
            f'<div class="rp-ring rv"><svg viewBox="0 0 120 120" aria-hidden="true"><circle class="bg" cx="60" cy="60" r="50" fill="none" stroke-width="12"/>'
            f'<circle class="fg" cx="60" cy="60" r="50" fill="none" stroke-width="12" stroke-linecap="round" stroke-dasharray="314.16" stroke-dashoffset="{314.16 * (1 - prog):.1f}" data-off="{314.16 * (1 - prog):.1f}"/></svg>'
            f'<div class="c"><b><span data-count="{prog * 100:.0f}" data-dec="0">{prog * 100:.0f}</span>%</b><span>{_e(rg.get("label", "달성"))}</span></div></div>'
        )
    cap = f'<p class="fig-note" style="margin:0 0 6px">{_e(b["title"])}</p>' if b.get("title") else ""
    return f'{cap}<div class="rp-race"><div>{"".join(out)}<div class="rp-legend">{legend}</div></div>{ring}</div>'


def _b_paired_bars(b: dict[str, Any]) -> str:
    out = ['<div class="rp-chart">']
    measured = str(b.get("mode") or "measured") == "measured"
    for x in b.get("rows", []):
        bef, aft = _num(x.get("before")) or 0, _num(x.get("after")) or 0
        ap = max(1.0, min(100.0, aft / bef * 100)) if bef else 1
        u = _e(x.get("unit", b.get("unit", "")))
        delta = f'<span class="delta">{_e(x["delta"])}</span>' if measured and x.get("delta") else ""
        out.append(
            f'<div class="bar-row rv"><div class="nm"><span>{_e(x.get("name"))}</span>{delta}</div>'
            '<div class="track"><div class="fill" style="--w:100%;width:100%"></div></div>'
            f'<div class="track"><div class="fill after" style="--w:{ap:.1f}%;width:{ap:.1f}%"></div></div>'
            f'<div class="note"><b>{_fmt(x.get("before"))}{u}</b> → <b>{_fmt(x.get("after"))}{u}</b> · {_e(x.get("note", ""))}{" · 측정 전 계획" if not measured else ""}</div></div>'
        )
    out.append(f'<div class="rp-legend"><span><i></i>{"개선 전·기준" if measured else "현재 기준값"}</span><span><i class="a"></i>{"개선 후·결과" if measured else "목표/설계 범위"}</span></div></div>')
    return "".join(out)


_FEAT_RX = re.compile(r"^FEAT-\d+$")


def _tag_link(t: Any) -> str:
    t = str(t)
    if _FEAT_RX.match(t):
        return f'<a class="tag" href="#feat-{_e(t)}">{_e(t)}</a>'
    return f'<span class="tag">{_e(t)}</span>'


def _b_features(b: dict[str, Any]) -> str:
    """What each feature (FEAT-*) actually does: name, one-line role, how it works, which pain it solves, evidence."""
    out = []
    for f in b.get("items", []):
        rows = []
        for key, label in (("how", "처리 과정"), ("solves", "사용자가 얻는 변화"), ("evidence", "근거와 상태")):
            if f.get(key):
                evidence_class = ' class="feature-evidence"' if key == "evidence" else ""
                rows.append(f"<dt>{label}</dt><dd{evidence_class}>{_rich(f[key])}</dd>")
        status = f'<small>{_e(f["status"])}</small>' if f.get("status") else ""
        out.append(
            f'<article class="feat rv" id="feat-{_e(f.get("id"))}"><div class="fid">{_e(f.get("id"))}{status}</div>'
            f'<div><h3>{_e(f.get("readerTitle", f.get("name")))}</h3><p class="does">{_rich(f.get("does"))}</p><dl>{"".join(rows)}</dl></div></article>'
        )
    return f'<div class="feats">{"".join(out)}</div>' if out else ""


def _b_features_compact(b: dict[str, Any]) -> str:
    """Deck-friendly feature grid: ID chip + name + one-line role (details stay in the report / speaker notes)."""
    cells = "".join(
        f'<a class="fcell rv" href="#feat-{_e(f.get("id"))}"><span class="fid">{_e(f.get("id"))}</span><b>{_e(f.get("readerTitle", f.get("name")))}</b><span class="fd">{_rich(f.get("does"))}</span>'
        + (f'<em>{_e(f["status"])}</em>' if f.get("status") else "")
        + "</a>"
        for f in b.get("items", [])
    )
    return f'<div class="fgrid">{cells}</div>'


_CLIKE = {"java", "kotlin", "kt", "js", "ts", "tsx", "jsx", "javascript", "typescript", "go", "rust", "c", "cpp", "csharp", "swift", "scala", "groovy"}
_HASH = {"python", "py", "bash", "sh", "shell", "yaml", "yml", "toml", "ruby", "dockerfile", "properties"}
_KEYWORDS = {
    "java": "abstract assert boolean break byte case catch char class const continue default do double else enum extends final finally float for if implements import instanceof int interface long new package private protected public record return short static super switch synchronized this throw throws try var void volatile while null true false",
    "kotlin": "abstract class companion const continue data do else enum fun if import in interface is lateinit object override package private protected public return sealed super this throw try typealias val var when while null true false suspend inline open",
    "js": "async await break case catch class const continue default delete do else export extends finally for from function if import in instanceof let new of return static super switch this throw try typeof var void while yield null undefined true false interface type enum implements readonly",
    "go": "break case chan const continue default defer else fallthrough for func go goto if import interface map package range return select struct switch type var nil true false",
    "rust": "as async await break const continue crate else enum fn for if impl in let loop match mod move mut pub ref return self Self static struct trait type unsafe use where while true false",
    "python": "and as assert async await break class continue def del elif else except finally for from global if import in is lambda None nonlocal not or pass raise return try while with yield True False self",
    "bash": "if then else elif fi for while do done case esac function in echo export cd ls cat grep sed awk git docker npm npx python3 curl",
    "yaml": "true false null yes no",
    "sql": "select from where group by order having join left right inner outer on as and or not in is null insert into values update set delete create table index primary key foreign references drop alter add column limit offset distinct union all case when then else end begin commit rollback database template",
}
_ALIAS = {"ts": "js", "tsx": "js", "jsx": "js", "javascript": "js", "typescript": "js", "kt": "kotlin", "py": "python", "sh": "bash", "shell": "bash", "yml": "yaml", "toml": "yaml", "properties": "yaml", "dockerfile": "bash"}


def highlight_code(code: str, lang: str = "") -> str:
    """Tiny regex tokenizer -> <span class=k|s|c|n|a>. Keeps working (as plain monospace) if the platform strips <style>."""
    lang = (lang or "").lower()
    key = _ALIAS.get(lang, lang)
    parts = []
    if lang in _CLIKE or key == "js":
        parts.append(r"(?P<c>//[^\n]*|/\*.*?\*/)")
    elif lang in _HASH or key in ("python", "bash", "yaml"):
        parts.append(r"(?P<c>#[^\n]*)")
    elif key == "sql":
        parts.append(r"(?P<c>--[^\n]*|/\*.*?\*/)")
    else:
        parts.append(r"(?P<c>(?!x)x)")
    parts += [r'(?P<s>"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])*\'|`[^`]*`)', r"(?P<a>@[A-Za-z_]\w*)", r"(?P<n>\b\d+(?:\.\d+)?\b)"]
    kw = _KEYWORDS.get(key, "")
    if kw:
        flags = re.IGNORECASE if key == "sql" else 0
        parts.append(r"(?P<k>\b(?:" + "|".join(kw.split()) + r")\b)")
    else:
        flags = 0
    rx = re.compile("|".join(parts), re.DOTALL | (re.IGNORECASE if key == "sql" else 0))
    out, last = [], 0
    for m in rx.finditer(code):
        out.append(_e(code[last:m.start()]))
        cls = m.lastgroup
        out.append(f'<span class="{cls}">{_e(m.group(0))}</span>')
        last = m.end()
    out.append(_e(code[last:]))
    return "".join(out)


def _code_marked(code: str, lang: str, marks: list[dict[str, Any]]) -> tuple[str, str]:
    """Highlighted lines + numbered notes. marks: [{"lines": [1,2] | "1-2", "note": "…"}]; a mark's lines share its number."""
    lines = code.split("\n")
    num: dict[int, int] = {}
    notes = []
    for n, m in enumerate(marks, 1):
        ls = m.get("lines")
        if isinstance(ls, str):
            a, _, z = ls.partition("-")
            ls = list(range(int(a), int(z or a) + 1))
        for ln in ls or []:
            num[int(ln)] = n
        notes.append(f'<div class="cnote"><b>{n}</b><span>{_rich(m.get("note", ""))}</span></div>')
    body = "".join(
        f'<span class="cl{" mk" if i in num else ""}"' + (f' data-n="{num[i]}"' if i in num else "") + f'>{highlight_code(l, lang) or " "}</span>'
        for i, l in enumerate(lines, 1)
    )
    return body, f'<div class="cnotes">{"".join(notes)}</div>' if notes else ""


def _b_code(b: dict[str, Any]) -> str:
    """Preserve literal code newlines, with optional editor-safe restoration data for blogs."""
    lang, title, note = str(b.get("lang", "")), b.get("title", ""), b.get("note", "")
    cap = f'<figcaption><span class="lang">{_e(lang or "code")}</span>' + (f'<span class="fn">{_e(title)}</span>' if title else "") + "</figcaption>"
    note_html = f'<p class="fig-cap">{_rich(note)}</p>' if note else ""
    raw = str(b.get("code", "")).rstrip(chr(10))
    body, notes = _code_marked(raw, lang, b["marks"]) if b.get("marks") else (highlight_code(raw, lang), "")
    data = ""
    if TARGET == "blog":
        payload = base64.b64encode(json.dumps({"version": 1, "text": raw, "html": body}, ensure_ascii=False).encode()).decode()
        data = f' data-rp-code="{payload}"'
    return f'<figure class="codeblk rv"{data}>{cap}<pre><code>{body}</code></pre></figure>{notes}{note_html}'


def _b_people(b: dict[str, Any]) -> str:
    out = []
    for p in b.get("items", []):
        tags = " ".join(_tag_link(f) for f in p.get("tags", []))
        out.append(
            f'<div class="who rv"><p class="nm">{_e(p.get("name"))}</p><p class="sg">{_e(p.get("sub", ""))}</p>'
            f'<div class="pr"><div class="p"><small>{_e(b.get("painLabel", "겪던 불편"))}</small>{_e(p.get("pain"))}</div><div class="r"><small>{_e(b.get("reliefLabel", "달라지는 점"))}</small>{_e(p.get("relief"))}</div></div>'
            f'<p style="margin:10px 0 0">{tags}</p></div>'
        )
    return "".join(out)


def _b_timeline_ba(b: dict[str, Any]) -> str:
    items = b.get("items", [])
    if not items:
        return ""
    out = [_heading(b.get("title", "")), '<ol class="tl"><i class="ln" aria-hidden="true"></i>']
    for i, st in enumerate(items):
        why = f'<p class="why">{_e(st["why"])}</p>' if st.get("why") else ""
        out.append(
            f'<li class="rv" style="--d:{i * 0.08:.2f}s"><p class="st">{_e(st.get("title"))}<em>{_tag_link(st.get("tag", "")) if st.get("tag") else ""}</em></p>'
            f'<div class="ba"><div class="x"><small>{_e(b.get("beforeLabel", "전"))}</small>{_e(st.get("before"))}</div><div class="y"><small>{_e(b.get("afterLabel", "후"))}</small>{_e(st.get("after"))}</div></div>{why}</li>'
        )
    out.append("</ol>")
    return "".join(out)


def _b_compare_ba(b: dict[str, Any]) -> str:
    """Two cards. relation="change" (default, before→after) draws an arrow; relation="vs" (parallel alternatives) draws a quiet "VS" pill."""
    a, c = b.get("before") or {}, b.get("after") or {}
    vs = b.get("relation") == "vs"
    mid = '<div class="arr vs" aria-hidden="true">VS</div>' if vs else '<div class="arr" aria-hidden="true">→</div>'
    def card(k: str, d: dict[str, Any], dflt: str) -> str:
        return f'<div class="{k}"><p class="lb">{_e(d.get("badge", dflt))}</p><h3>{_e(d.get("title"))}</h3><p class="tx">{_rich(d.get("text"))}</p></div>'
    return f'<div class="rp-ba rv{" is-vs" if vs else ""}">{card("a", a, "BEFORE")}{mid}{card("b", c, "AFTER")}</div>'


def _b_table(b: dict[str, Any]) -> str:
    rows = [[_cell(c) for c in r] for r in b.get("rows", [])]
    return _heading(b.get("title", "")) + _table(b.get("headers", []), rows)


def _b_two_lists(b: dict[str, Any]) -> str:
    def col(c: dict[str, Any]) -> str:
        tone = f' class="tone-{_tone(c.get("tone"))}"' if c.get("tone") else ""
        return f'<div{tone}><h3>{_e(c.get("title", ""))}</h3><ul class="plain">{"".join(f"<li>{_rich(x)}</li>" for x in c.get("items", []))}</ul></div>'
    return f'<div class="two rv">{col(b.get("left") or {})}{col(b.get("right") or {})}</div>'


def _wbr(text: Any) -> str:
    """Escape, then allow line breaks inside long identifiers (camelCase boundaries, after . : / _ -) so narrow nodes never split mid-word."""
    t = _e("" if text is None else str(text))
    t = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "<wbr>", t)
    return re.sub(r"(?<=[.:/_\-])(?=[A-Za-z0-9])", "<wbr>", t)


def _cap(text: Any) -> str:
    """Caption text: escape, with `inline code` support."""
    return re.sub(r"`([^`\n]+)`", lambda m: f'<code class="ic">{m.group(1)}</code>', _e("" if text is None else str(text)))


HTML_FLOWS = False  # True while rendering the scrolling reading report: graphs use the same HTML/SVG layouts as the blog (decks keep the fixed-stage SVG)
SHOW_BADGES = True  # blog target hides evidence badges like "[✓ 확인됨]" (kept in PRD / reports)
TARGET = "report"  # "blog" makes diagrams HTML/CSS instead of fixed-width SVG (wraps, stays selectable, survives editors that strip <svg>)
HF_MAX_COLS = 4


def _graph_display_nodes(nodes: list[dict[str, Any]]) -> list[dict[str, Any]]:
    """Keep a readable display label while retaining the exact authored title.

    The conservative width is shared by wide, compact and React graph paths.
    A shortTitle is an authoring choice; it is never manufactured by chopping a word.
    If no complete label fits, the stable node ID is the label and the full name
    remains in the immediately adjacent legend.
    """
    def fits(label: str) -> bool:
        if not label or "…" in label or "..." in label:
            return False
        if any(_est(word, 17) > 142 for word in re.findall(r"[A-Za-z0-9_:/.-]+", label)):
            return False
        return not any("…" in line for line in _wrap(label, 142, 17, 2))

    out = []
    for i, original in enumerate(nodes):
        n = dict(original)
        full = str(n.get("fullTitle") or n.get("title") or n.get("id", ""))
        requested = str(n.get("shortTitle") or full)
        label = requested if fits(requested) else str(n.get("id") or f"N{i + 1:02d}")
        if not fits(label):
            label = f"N{i + 1:02d}"
        n.update(title=label, fullTitle=full, _labelShortened=(label != full))
        if label == str(n.get("id")) and n.get("sub") == label:
            n["sub"] = ""
        out.append(n)
    return out


def _full_title_html(value: Any) -> str:
    return re.sub(r"([/·,:])", r"\1<wbr>", _e(value))


def _graph_title_legend(nodes: list[dict[str, Any]]) -> str:
    """Visible ID-to-full-title key, not a tooltip or a duplicate relationship table."""
    changed = [n for n in nodes if n.get("_labelShortened")]
    if not changed:
        return ""
    rows = []
    for n in changed:
        tone = n.get("tone") or n.get("_tone")
        color = _TONE_STROKE.get(tone, "var(--line-strong)")
        rows.append(
            f'<li data-graph-label="{_e(n["id"])}"><span class="graph-title-dot" aria-hidden="true" style="background:{color}"></span>'
            f'<span class="graph-title-id">{_e(n["id"])}</span><span class="graph-title-full">{_full_title_html(n["fullTitle"])}</span></li>'
        )
    return '<div class="graph-title-key"><p>그림의 짧은 이름과 전체 제목</p><ul>' + ''.join(rows) + '</ul></div>'


def _graph_with_title_legend(markup: str, nodes: list[dict[str, Any]]) -> str:
    legend = _graph_title_legend(nodes)
    if not legend:
        return markup
    return markup.replace('</figure>', legend + '</figure>', 1) if '</figure>' in markup else markup + legend


ARTICLE_CSS += r'''
:is(.rp,.rpb) .graph-title-key{margin:18px 0 0;font-size:14px;line-height:1.65}
:is(.rp,.rpb) .graph-title-key>p{font-size:14px;font-weight:650;margin:0 0 8px}
:is(.rp,.rpb) .graph-title-key ul{list-style:none;margin:0;padding:0;display:grid;gap:8px}
:is(.rp,.rpb) .graph-title-key li{display:grid;grid-template-columns:8px minmax(70px,auto) 1fr;gap:8px 10px;align-items:baseline;margin:0;padding:0}
:is(.rp,.rpb) .graph-title-dot{width:7px;height:7px;border-radius:50%;align-self:center}
:is(.rp,.rpb) .graph-title-id{font-size:13px;font-weight:700;font-variant-numeric:tabular-nums;overflow-wrap:anywhere}
:is(.rp,.rpb) .graph-title-full{min-width:0;overflow-wrap:break-word}
'''


def _html_flow(nodes: list[dict[str, Any]], edges: list[dict[str, Any]], steps: list[dict[str, Any]] | None = None, caption: str = "구성요소와 요청이 흐르는 경로", note: str = "", fid: str = "fig-flow", labels: bool = False) -> str:
    """Flow diagram as HTML/CSS: columns left→right, ≤4 columns per row (longer flows wrap with a hand-off arrow), edge labels sit above the
    arrow instead of on it, and the whole thing stacks vertically in a narrow column."""
    steps = steps or []
    if not nodes:
        return ""
    groups = _columns(nodes, edges)
    where = {n["id"]: ci for ci, g in enumerate(groups) for n in g}
    nsteps = max(1, len(steps))
    total = nsteps * 1.5
    first: dict[str, int] = {}
    for i, st in enumerate(steps):
        for nid in st.get("activeNodes", []):
            first.setdefault(nid, i)
    pct = max(8.0, 100.0 / nsteps - 2)
    css = (f'<style>@keyframes {fid}k{{0%,{pct:.1f}%{{border-color:var(--accent);background:var(--accent-soft)}}'
           f'{pct + 1:.1f}%,100%{{border-color:var(--line-strong);background:var(--bg-surface)}}}}</style>') if first else ""

    def labels_between(ci: int) -> str:
        if not labels:
            return ""
        labs = []
        for e in edges:
            if where.get(e.get("from")) == ci and where.get(e.get("to")) == ci + 1 and e.get("label") and e["label"] not in labs:
                labs.append(e["label"])
        return " · ".join(labs)

    def node(n: dict[str, Any]) -> str:
        tag = n.get("tag") or ("[제안 · 후보]" if n.get("proposed") else ("[✓ 확인됨 · 현행]" if "proposed" in n else ""))
        cls = "hf-n" + (" pr" if n.get("proposed") else "") + (" act" if n["id"] in first else "")
        sty = f' style="--tt:{total:.1f}s;--dl:{first[n["id"]] * 1.5:.1f}s;animation-name:{fid}k"' if n["id"] in first else ""
        sub = f'<span class="s">{_wbr(n.get("sub", ""))}</span>' if n.get("sub") else ""
        tg = f'<span class="tg">{_e(tag)}</span>' if tag else ""
        return f'<div class="{cls}"{sty}><b>{_wbr(n.get("title", ""))}</b>{sub}{tg}</div>'

    def conn(label: str, vertical: bool = False) -> str:
        lab = f'<span class="hf-l">{_e(label)}</span>' if label else ""
        return f'<div class="hf-e{" v" if vertical else ""}" aria-hidden="true">{lab}</div>'

    rows = [groups[i:i + HF_MAX_COLS] for i in range(0, len(groups), HF_MAX_COLS)]
    out: list[str] = []
    ci0 = 0
    for ri, row in enumerate(rows):
        parts = []
        for k, g in enumerate(row):
            ci = ci0 + k
            parts.append('<div class="hf-col">' + "".join(node(n) for n in (sorted(g, key=lambda n: n["y"]) if all("y" in n for n in g) else g)) + "</div>")
            if k < len(row) - 1:
                parts.append(conn(labels_between(ci)))
        out.append('<div class="hf-row">' + "".join(parts) + "</div>")
        ci0 += len(row)
        if ri < len(rows) - 1:
            out.append(f'<div class="hf-wrap">{conn(labels_between(ci0 - 1), True)}</div>')
    note_html = f'<p class="fig-cap">{_e(note)}</p>' if note else ""
    return f'<figure class="fig rv hflow" id="{fid}">{css}<figcaption>{_cap(caption)}</figcaption><div class="hf">{"".join(out)}</div></figure>{note_html}'


def _graph_kind(nodes: list[dict[str, Any]], edges: list[dict[str, Any]]) -> str:
    """chain: every node has ≤1 in and ≤1 out · tree: fan-out only · dag: any join (a node with ≥2 incoming edges)."""
    ids = {n["id"] for n in nodes}
    indeg = {i: 0 for i in ids}
    outdeg = {i: 0 for i in ids}
    for e in edges:
        if e.get("from") in ids and e.get("to") in ids:
            outdeg[e["from"]] += 1
            indeg[e["to"]] += 1
    if any(v > 1 for v in indeg.values()):
        return "dag"
    return "tree" if any(v > 1 for v in outdeg.values()) else "chain"


def _pulse_html_css(fid: str, nsteps: int) -> str:
    pct = max(8.0, 100.0 / max(1, nsteps) - 2)
    return (f'<style>@keyframes {fid}k{{0%,{pct:.1f}%{{border-color:var(--accent);background:var(--accent-soft)}}'
            f'{pct + 1:.1f}%,100%{{border-color:var(--line-strong);background:var(--bg-surface)}}}}</style>')


def _html_tree(nodes: list[dict[str, Any]], edges: list[dict[str, Any]], steps: list[dict[str, Any]] | None = None, caption: str = "", note: str = "", fid: str = "fig-tree") -> str:
    """Fan-out graph as a left-to-right tree: single-child runs stay on one row with arrows, branches become lanes on a bracket."""
    steps = steps or []
    byid = {n["id"]: n for n in nodes}
    children: dict[str, list[str]] = {n["id"]: [] for n in nodes}
    has_parent: set[str] = set()
    for e in edges:
        a, b = e.get("from"), e.get("to")
        if a in byid and b in byid:
            children[a].append(b)
            has_parent.add(b)
    nsteps = max(1, len(steps))
    first: dict[str, int] = {}
    for i, st in enumerate(steps):
        for nid in st.get("activeNodes", []):
            first.setdefault(nid, i)
    css = _pulse_html_css(fid, nsteps) if first else ""

    def card(nid: str) -> str:
        n = byid[nid]
        sty = f' style="--tt:{nsteps * 1.5:.1f}s;--dl:{first[nid] * 1.5:.1f}s;animation-name:{fid}k"' if nid in first else ""
        sub = f'<span class="s">{_wbr(n.get("sub", ""))}</span>' if n.get("sub") else ""
        return f'<div class="ht-card{" act" if nid in first else ""}"{sty}><b>{_wbr(n.get("title", ""))}</b>{sub}</div>'

    def lane(nid: str) -> str:
        chain = [nid]
        while len(children[chain[-1]]) == 1:
            chain.append(children[chain[-1]][0])
        kids = children[chain[-1]]
        if not kids:
            return '<div class="ht-row">' + "".join(card(c) for c in chain) + "</div>"
        head = "".join(card(c) for c in chain[:-1])
        br = '<div class="ht-br">' + card(chain[-1]) + '<div class="ht-kids">' + "".join(f'<div class="ht-k">{lane(k)}</div>' for k in kids) + "</div></div>"
        return f'<div class="ht-row">{head}{br}</div>' if head else br

    roots = [n["id"] for n in nodes if n["id"] not in has_parent]
    note_html = f'<p class="fig-cap">{_e(note)}</p>' if note else ""
    return f'<figure class="fig rv hflow" id="{fid}">{css}<figcaption>{_cap(caption)}</figcaption><div class="ht">{"".join(lane(r) for r in roots)}</div></figure>{note_html}'


def _dag_svg(nodes: list[dict[str, Any]], edges: list[dict[str, Any]], steps: list[dict[str, Any]] | None = None, caption: str = "", note: str = "", fid: str = "fig-dag") -> str:
    """Layered (Sugiyama-style) graph, the same family as Graphviz dot / ELK layered / dagre:
    1) rank nodes by longest path, 2) an edge that skips layers gets an invisible dummy node in every layer it crosses (so the layout reserves a channel
    for it — ELK's long-edge dummy nodes), 3) reorder each layer by neighbour barycenters to cut crossings, 4) pull nodes toward their neighbours' centres,
    5) draw each edge as one smooth curve through its dummy channel. Narrow viewBox so text keeps its size on a column."""
    nodes = _graph_display_nodes(nodes)
    steps = steps or []
    byid = {n["id"]: n for n in nodes}
    depth = {n["id"]: 0 for n in nodes}
    for _ in range(len(nodes)):
        changed = False
        for e in edges:
            a_, b_ = e.get("from"), e.get("to")
            if a_ in depth and b_ in depth and depth[b_] < depth[a_] + 1:
                depth[b_] = depth[a_] + 1
                changed = True
        if not changed:
            break
    nl = max(depth.values()) + 1
    NW, DW, GAP, PAD, VGAP = 210.0, 16.0, 34.0, 22.0, 56.0
    layers: list[list[str]] = [[] for _ in range(nl)]
    for n in nodes:
        layers[depth[n["id"]]].append(n["id"])
    # dummy chains for edges that skip layers
    chains: dict[int, list[str]] = {}
    links: list[tuple[str, str]] = []  # consecutive-layer links over real + dummy items
    valid = [(i, e) for i, e in enumerate(edges) if e.get("from") in depth and e.get("to") in depth and depth[e["to"]] > depth[e["from"]]]
    for i, e in valid:
        la, lb = depth[e["from"]], depth[e["to"]]
        chain = [e["from"]]
        for lv in range(la + 1, lb):
            did = f"~{i}:{lv}"
            layers[lv].append(did)
            chain.append(did)
        chain.append(e["to"])
        chains[i] = chain
        links += list(zip(chain, chain[1:]))
    up: dict[str, list[str]] = {}
    down: dict[str, list[str]] = {}
    for u, v in links:
        down.setdefault(u, []).append(v)
        up.setdefault(v, []).append(u)
    # barycenter sweeps (down, up, down, up)
    order = {it: k for lay in layers for k, it in enumerate(lay)}
    for sweep in range(4):
        rng = range(1, nl) if sweep % 2 == 0 else range(nl - 2, -1, -1)
        nb = up if sweep % 2 == 0 else down
        for lv in rng:
            def bary(it: str) -> float:
                ns = nb.get(it, [])
                return sum(order[x] for x in ns) / len(ns) if ns else order[it]
            layers[lv].sort(key=lambda it: (bary(it), order[it]))
            for k, it in enumerate(layers[lv]):
                order[it] = k
    # sizes
    size: dict[str, dict[str, Any]] = {}
    for lay in layers:
        for it in lay:
            if it.startswith("~"):
                size[it] = {"w": DW, "h": 0.0}
            else:
                n = byid[it]
                tl, sl = _wrap(n.get("title", ""), NW - 28, 17, 2), _wrap(n.get("sub", ""), NW - 28, 15, 2)
                tg = _node_tag(n)
                size[it] = {"w": NW, "h": max(58.0, 18 + len(tl) * 23 + len(sl) * 20 + 12) + (22 if tg else 0), "_t": tl, "_s": sl, "_tag": tg, "_prop": bool(n.get("proposed")), "_tone": n.get("tone")}
    sep = lambda l, r: (size[l]["w"] + size[r]["w"]) / 2 + (GAP if not (l.startswith("~") or r.startswith("~")) else 22.0)
    cx: dict[str, float] = {}
    for lay in layers:
        x = 0.0
        for k, it in enumerate(lay):
            x += 0 if k == 0 else sep(lay[k - 1], it)
            cx[it] = x
        mid = (cx[lay[0]] + cx[lay[-1]]) / 2 if lay else 0.0
        for it in lay:
            cx[it] -= mid
    for it_ in range(8):  # pull toward neighbours, keep order and spacing
        for lv in (range(1, nl) if it_ % 2 == 0 else range(nl - 2, -1, -1)):
            nb = up if it_ % 2 == 0 else down
            lay = layers[lv]
            want = [(sum(cx[x] for x in nb[it]) / len(nb[it]) if nb.get(it) else cx[it]) for it in lay]
            pos_ = list(want)
            for k in range(1, len(lay)):
                pos_[k] = max(pos_[k], pos_[k - 1] + sep(lay[k - 1], lay[k]))
            shift = (sum(want) - sum(pos_)) / max(1, len(lay))  # re-centre the layer on what it wanted
            for k in range(len(lay) - 1, 0, -1):
                pass
            pos_ = [p + shift for p in pos_]
            for k in range(1, len(lay)):
                pos_[k] = max(pos_[k], pos_[k - 1] + sep(lay[k - 1], lay[k]))
            for it, pv in zip(lay, pos_):
                cx[it] = pv
    left = min(cx[it] - size[it]["w"] / 2 for it in cx)
    right = max(cx[it] + size[it]["w"] / 2 for it in cx)
    W = max(460.0, right - left + 2 * PAD)
    off = (W - (right - left)) / 2 - left
    for it in cx:
        cx[it] += off
    # y
    row_top: list[float] = []
    row_h: list[float] = []
    y = 20.0
    for lay in layers:
        h = max([size[it]["h"] for it in lay] + [34.0])
        row_top.append(y)
        row_h.append(h)
        y += h + VGAP
    H = y - VGAP + 24
    pos: dict[str, dict[str, Any]] = {}
    for lv, lay in enumerate(layers):
        for it in lay:
            if it.startswith("~"):
                continue
            q = size[it]
            pos[it] = {**q, "x": cx[it] - q["w"] / 2, "y": row_top[lv] + (row_h[lv] - q["h"]) / 2}
    nsteps = max(1, len(steps))
    first: dict[str, int] = {}
    for i, st in enumerate(steps):
        for nid in st.get("activeNodes", []):
            first.setdefault(nid, i)
    total = nsteps * 1.5
    parts = [_pulse_css(fid, nsteps)] if first else []
    outs: dict[str, list[int]] = {}
    ins: dict[str, list[int]] = {}
    for i, e in valid:
        outs.setdefault(e["from"], []).append(i)
        ins.setdefault(e["to"], []).append(i)

    def port(nid: str, lst: list[int], i: int) -> float:
        q = pos[nid]
        k, j = len(lst), lst.index(i)
        span = min(q["w"] * 0.5, 70.0 * (k - 1))
        return q["x"] + q["w"] / 2 + (0 if k == 1 else -span / 2 + span * j / (k - 1))

    for ei, (i, e) in enumerate(valid):
        chain = chains[i]
        a_, b_ = pos[e["from"]], pos[e["to"]]
        x1, y1 = port(e["from"], outs[e["from"]], i), a_["y"] + a_["h"]
        x2, y2 = port(e["to"], ins[e["to"]], i), b_["y"] - 1
        d = f"M{x1:.1f} {y1:.1f}"
        px, py = x1, y1
        for it in chain[1:-1]:  # through the reserved channel of each skipped layer
            lv = depth[e["from"]] + chain.index(it)
            tx, ty, by = cx[it], row_top[lv], row_top[lv] + row_h[lv]
            dy = max(18.0, (ty - py) * 0.5)
            d += f" C{px:.1f} {py + dy:.1f} {tx:.1f} {ty - dy:.1f} {tx:.1f} {ty:.1f} L{tx:.1f} {by:.1f}"
            px, py = tx, by
        dy = max(18.0, (y2 - 7 - py) * 0.5)
        d += f" C{px:.1f} {py + dy:.1f} {x2:.1f} {y2 - 7 - dy:.1f} {x2:.1f} {y2 - 7:.1f}"
        head = _arrowhead(x2, y2, "down")
        parts.append(f'<g class="ge" data-f="{_e(e["from"])}" data-t="{_e(e["to"])}"><path d="{d}" fill="none" stroke="var(--line-strong)" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/>')
        parts.append(head)
        dur = (2.6 + 0.5 * (len(chain) - 2)) / 0.6
        parts.append(f'<circle r="4.2" fill="var(--accent)" opacity="0"><animateMotion dur="{dur}s" begin="{ei * 0.45:.2f}s" repeatCount="indefinite" path="{d}" keyTimes="0;1" keySplines="0.4 0 0.2 1" calcMode="spline"/><animate attributeName="opacity" values="0;1;1;0" keyTimes="0;0.12;0.85;1" dur="{dur}s" begin="{ei * 0.45:.2f}s" repeatCount="indefinite"/></circle>')
        parts.append('</g>')
    for nid, q in pos.items():
        anim = f' style="animation:{fid}k {total:.1f}s linear infinite;animation-delay:{first.get(nid, 0) * 1.5:.1f}s"' if nid in first else ""
        dash = ' stroke-dasharray="7 5"' if q.get("_prop") else ""
        parts.append(f'<g class="gn" data-n="{_e(nid)}">')
        parts.append(f'<rect x="{q["x"]:.1f}" y="{q["y"]:.1f}" width="{q["w"]:.0f}" height="{q["h"]:.1f}" rx="14" fill="var(--bg-surface)" stroke="{_node_stroke(q)[0]}" stroke-width="{_node_stroke(q)[1]}"{dash}{anim}/>')
        ty = q["y"] + 26
        parts.append(_txt(q["x"] + 14, ty, q["_t"], 17, 800))
        ty += len(q["_t"]) * 23 - 2
        parts.append(_txt(q["x"] + 14, ty, q["_s"], 15, 500, fill="var(--rp-text-2)"))
        if q.get("_tag"):
            parts.append(_txt(q["x"] + 14, q["y"] + q["h"] - 12, [q["_tag"]], 14, 700, fill=_TONE_STROKE.get(q.get("_tone")) or ("var(--accent)" if q.get("_prop") else "var(--rp-muted)")))
        parts.append('</g>')
    note_html = f'<p class="fig-cap">{_e(note)}</p>' if note else ""
    svg = f'<svg id="{fid}" viewBox="0 0 {W:.0f} {H:.0f}" role="img" aria-label="{_e(caption)}">{"".join(parts)}</svg>'
    return f'<figure class="fig rv" id="{fid}"><figcaption>{_cap(caption)}</figcaption><div class="dagwrap" style="max-width:{W:.0f}px">{svg}</div></figure>{note_html}'


_TONE_STROKE = {"ok": "var(--state-ok)", "accent": "var(--accent)", "warn": "var(--state-warn)", "danger": "var(--state-danger)"}


def _node_stroke(q: dict[str, Any]) -> tuple[str, str]:
    """(stroke colour, width) of a graph node: `tone` colours the border (status), otherwise the quiet default."""
    t = q.get("_tone")
    return (_TONE_STROKE[t], "1.68") if t in _TONE_STROKE else ("var(--line-strong)", "0.84")


def _node_tag(n: dict[str, Any]) -> str:
    """Small status line under a node: explicit `tag`, or [제안 · 후보] for proposed nodes (dashed border), [✓ 확인됨 · 현행] for confirmed ones (reports only)."""
    if n.get("tag"):
        return str(n["tag"])
    if n.get("proposed"):
        return "[제안 · 후보]"
    if "proposed" in n and SHOW_BADGES:
        return "[✓ 확인됨 · 현행]"
    return ""


def _arrowhead(x: float, y: float, d: str) -> str:
    """Small open chevron whose tip sits at (x, y); d = direction the arrow points (down | right | left)."""
    pts = {"down": f"M{x - 5:.1f} {y - 6:.1f} L{x:.1f} {y:.1f} L{x + 5:.1f} {y - 6:.1f}",
           "right": f"M{x - 6:.1f} {y - 5:.1f} L{x:.1f} {y:.1f} L{x - 6:.1f} {y + 5:.1f}",
           "left": f"M{x + 6:.1f} {y - 5:.1f} L{x:.1f} {y:.1f} L{x + 6:.1f} {y + 5:.1f}"}[d]
    return f'<path d="{pts}" fill="none" stroke="var(--accent)" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>'


def _lane_rows(nodes: list[dict[str, Any]], edges: list[dict[str, Any]]) -> list[list[Any]] | None:
    """Pipelines that fan out into parallel chains (mvn package → compile/test/package chains): keep each chain in ONE column, pair the chains
    two by two, so a lane reads straight down and the parent→lane edges are the only long lines. None when the graph is not that shape."""
    ids = [n["id"] for n in nodes]
    kids: dict[str, list[str]] = {i: [] for i in ids}
    has_parent: set[str] = set()
    for e in edges:
        if e.get("from") in kids and e.get("to") in kids:
            kids[e["from"]].append(e["to"])
            has_parent.add(e["to"])
    roots = [i for i in ids if i not in has_parent]
    if len(roots) != 1:
        return None
    prefix = [roots[0]]
    while len(kids[prefix[-1]]) == 1:
        prefix.append(kids[prefix[-1]][0])
    fan = kids[prefix[-1]]
    if len(fan) < 2:
        return None
    lanes: list[list[str]] = []
    for h in fan:
        chain = [h]
        while len(kids[chain[-1]]) == 1:
            chain.append(kids[chain[-1]][0])
        if kids[chain[-1]]:  # a lane that fans out again → not a pure chain
            return None
        lanes.append(chain)
    rows: list[list[Any]] = [[i] for i in prefix]
    for k in range(0, len(lanes), 2):
        grp = lanes[k:k + 2]
        for r in range(max(len(c) for c in grp)):
            rows.append([c[r] if r < len(c) else None for c in grp] if len(grp) == 2 else [grp[0][r] if r < len(grp[0]) else None])
    return rows


def _compact_svg(nodes: list[dict[str, Any]], edges: list[dict[str, Any]], steps: list[dict[str, Any]] | None, caption: str, fid: str, always: bool = False) -> str:
    """Narrow-column layered graph: <= 2 nodes per row, nodes keep their size (viewBox 400 wide, so text stays ~15px on a phone).
    Edges to the next row are smooth curves; an edge that would run through other nodes (to a later row of the same layer, or skipping a row)
    leaves its parent, runs down a side gutter and enters the child from the side with an arrowhead — so every line has one start and one arrow."""
    nodes = _graph_display_nodes(nodes)
    steps = steps or []
    byid = {n["id"]: n for n in nodes}
    depth = {n["id"]: 0 for n in nodes}
    for _ in range(len(nodes)):
        ch = False
        for e in edges:
            a, b = e.get("from"), e.get("to")
            if a in depth and b in depth and depth[b] < depth[a] + 1:
                depth[b] = depth[a] + 1
                ch = True
        if not ch:
            break
    parents: dict[str, list[str]] = {n["id"]: [] for n in nodes}
    for e in edges:
        if e.get("from") in byid and e.get("to") in byid:
            parents[e["to"]].append(e["from"])
    W, PAD, NW, GAP, VGAP = 400.0, 24.0, 166.0, 24.0, 58.0
    if always:  # a pure chain: one column of wide nodes
        NW = 330.0
    rows: list[list[Any]] = _lane_rows(nodes, edges) or []
    if not rows:
        order: dict[str, float] = {}
        for lv in sorted(set(depth.values())):
            ids = [n["id"] for n in nodes if depth[n["id"]] == lv]
            ids.sort(key=lambda i: sum(order.get(p, 0) for p in parents[i]) / max(1, len(parents[i])))
            for k in range(0, len(ids), 2):
                chunk = ids[k:k + 2]
                rows.append(chunk)
                for j, i in enumerate(chunk):
                    order[i] = j if len(chunk) > 1 else 0.5
    pos: dict[str, dict[str, Any]] = {}
    y = 16.0
    for ri, chunk in enumerate(rows):
        hs = {}
        for i in chunk:
            if i is None:
                continue
            n = byid[i]
            tl, sl = _wrap(n.get("title", ""), NW - 26, 17, 2), _wrap(n.get("sub", ""), NW - 26, 15, 3)
            tg = _node_tag(n)
            hs[i] = (tl, sl, max(58.0, 18 + len(tl) * 23 + len(sl) * 20 + 12) + (22 if tg else 0), tg, bool(n.get("proposed")), n.get("tone"))
        rh = max(v[2] for v in hs.values())
        for j, i in enumerate(chunk):
            if i is None:
                continue
            if len(chunk) == 2:
                x = PAD + j * (NW + GAP)
            else:
                ps = [pos[p] for p in parents[i] if p in pos]
                cx = sum(q["x"] + NW / 2 for q in ps) / len(ps) if ps else W / 2
                x = min(max(cx - NW / 2, PAD), W - PAD - NW)
            tl, sl, h, tg, prop, tone = hs[i]
            pos[i] = {"x": x, "y": y + (rh - h) / 2, "h": h, "w": NW, "row": ri, "_t": tl, "_s": sl, "_tag": tg, "_prop": prop, "_tone": tone}
        y += rh + VGAP
    H = y - VGAP + 20
    nsteps = max(1, len(steps))
    first: dict[str, int] = {}
    for i, st in enumerate(steps):
        for nid in st.get("activeNodes", []):
            first.setdefault(nid, i)
    total = nsteps * 1.5
    parts = [_pulse_css(fid, nsteps)] if first else []
    outs: dict[str, list] = {}
    ins: dict[str, list] = {}
    for e in edges:
        if e.get("from") in pos and e.get("to") in pos:
            outs.setdefault(e["from"], []).append(e)
            ins.setdefault(e["to"], []).append(e)

    def port(nid: str, lst: list, e: dict, bias: float = 0.0) -> float:
        q = pos[nid]
        k, i = len(lst), lst.index(e)
        span = min(q["w"] * 0.5, 56.0 * (k - 1))
        return q["x"] + q["w"] / 2 + (0 if k == 1 else -span / 2 + span * i / (k - 1))

    def blocked(u: str, v: str, xa: float, xb: float) -> bool:
        """True when the curve u→v (spanning xa..xb) would pass through a node in a row between them."""
        lo, hi = min(xa, xb) - 8, max(xa, xb) + 8
        for nid, q in pos.items():
            if pos[u]["row"] < q["row"] < pos[v]["row"] and q["x"] < hi and q["x"] + q["w"] > lo:
                return True
        return False

    for ei, e in enumerate(edges):
        a, b = pos.get(e.get("from")), pos.get(e.get("to"))
        if not a or not b:
            continue
        x1, y1 = port(e["from"], outs[e["from"]], e), a["y"] + a["h"]
        x2, y2 = port(e["to"], ins[e["to"]], e), b["y"] - 1
        next_row = b["row"] == a["row"] + 1
        straight_ok = (next_row and not (b["row"] - a["row"] == 1 and abs(x1 - x2) > NW + GAP + 40)) or (not next_row and not blocked(e["from"], e["to"], x1, x2))
        if straight_ok and b["row"] > a["row"]:
            dy = max(24.0, (y2 - y1) * 0.5)
            d = f"M{x1:.1f} {y1:.1f} C{x1:.1f} {y1 + dy:.1f} {x2:.1f} {y2 - dy:.1f} {x2:.1f} {y2 - 7:.1f}"
            head = _arrowhead(x2, y2, "down")
        else:  # side-gutter route
            left = (b["x"] + NW / 2) < W / 2
            gx = 10.0 if left else W - 10.0
            ym = y1 + 18
            vm = b["y"] + b["h"] / 2
            r = 8.0
            sgn = -1 if left else 1
            ex = b["x"] - 1 if left else b["x"] + NW + 1
            d = (f"M{x1:.1f} {y1:.1f} V{ym - r:.1f} Q{x1:.1f} {ym:.1f} {x1 + sgn * r:.1f} {ym:.1f} H{gx - sgn * r:.1f} Q{gx:.1f} {ym:.1f} {gx:.1f} {ym + r:.1f} "
                 f"V{vm - r:.1f} Q{gx:.1f} {vm:.1f} {gx - sgn * r:.1f} {vm:.1f} H{ex + (-sgn) * 7:.1f}")
            head = _arrowhead(ex, vm, "right" if left else "left")
        parts.append(f'<g class="ge" data-f="{_e(e["from"])}" data-t="{_e(e["to"])}"><path d="{d}" fill="none" stroke="var(--line-strong)" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/>')
        parts.append(head)
        dur = 2.8 / 0.6
        parts.append(f'<circle r="4.2" fill="var(--accent)" opacity="0"><animateMotion dur="{dur}s" begin="{ei * 0.45:.2f}s" repeatCount="indefinite" path="{d}"/><animate attributeName="opacity" values="0;1;1;0" keyTimes="0;0.12;0.85;1" dur="{dur}s" begin="{ei * 0.45:.2f}s" repeatCount="indefinite"/></circle>')
        parts.append('</g>')
    for nid, q in pos.items():
        anim = f' style="animation:{fid}k {total:.1f}s linear infinite;animation-delay:{first.get(nid, 0) * 1.5:.1f}s"' if nid in first else ""
        dash = ' stroke-dasharray="7 5"' if q.get("_prop") else ""
        parts.append(f'<g class="gn" data-n="{_e(nid)}">')
        parts.append(f'<rect x="{q["x"]:.1f}" y="{q["y"]:.1f}" width="{NW:.0f}" height="{q["h"]:.1f}" rx="14" fill="var(--bg-surface)" stroke="{_node_stroke(q)[0]}" stroke-width="{_node_stroke(q)[1]}"{dash}{anim}/>')
        ty = q["y"] + 26
        parts.append(_txt(q["x"] + 13, ty, q["_t"], 17, 800))
        ty += len(q["_t"]) * 23 - 2
        parts.append(_txt(q["x"] + 13, ty, q["_s"], 15, 500, fill="var(--rp-text-2)"))
        if q.get("_tag"):
            parts.append(_txt(q["x"] + 13, q["y"] + q["h"] - 12, [q["_tag"]], 14, 700, fill=_TONE_STROKE.get(q.get("_tone")) or ("var(--accent)" if q.get("_prop") else "var(--rp-muted)")))
        parts.append('</g>')
    svg = f'<svg id="{fid}" viewBox="0 0 {W:.0f} {H:.0f}" role="img" aria-label="{_e(caption)}">{"".join(parts)}</svg>'
    return f'<div class="dagwrap dw-compact{" dw-always" if always else ""}" style="max-width:{W:.0f}px">{svg}</div>'


def _with_compact(fig_html: str, nodes, edges, steps, caption, fid) -> str:
    """Add the narrow-column variant to a wide graph figure (CSS shows one of them)."""
    comp = _compact_svg(nodes, edges, steps, caption, fid + "-c")
    fig_html = fig_html.replace('class="dagwrap"', 'class="dagwrap dw-wide"')
    return fig_html.replace("</figure>", comp + "</figure>", 1)


def _waves_as_flow(b: dict[str, Any]) -> dict[str, Any]:
    """`dag` block (parallel implementation waves: id/title/status/dependsOn) expressed as a `flow` graph: status colours the border, id is the sub line, status the tag."""
    nodes, edges = [], []
    for w in b.get("nodes", []):
        st = str(w.get("status", ""))
        tone = "ok" if _is_done(st) else ("accent" if "진행" in st else "warn")
        nodes.append({"id": w["id"], "title": w.get("title", ""), "fullTitle": w.get("fullTitle") or w.get("title", ""), "shortTitle": w.get("shortTitle", ""), "sub": w["id"] if w.get("title") != w["id"] else "", "tag": st, "tone": tone})
        edges += [{"from": d, "to": w["id"]} for d in (w.get("dependsOn") or [])]
    return {"type": "flow", "id": b.get("id", "fig-waves"), "nodes": nodes, "edges": edges, "caption": b.get("caption", "병렬로 나눈 구현 단계와 선후 관계"),
            "note": b.get("note", "테두리 색: 초록 완료 · 파랑 진행 중 · 노랑 대기. 같은 줄의 단계는 서로 파일이 겹치지 않아 동시에 구현할 수 있어요.")}


def _journey_as_flow(b: dict[str, Any]) -> dict[str, Any]:
    steps = b.get("steps", [])
    nodes = [{"id": f"j{i}", "title": x.get("label", ""), "sub": x.get("sub", "")} for i, x in enumerate(steps)]
    return {"type": "flow", "id": b.get("id", "fig-journey"), "nodes": nodes, "edges": [{"from": f"j{i}", "to": f"j{i + 1}"} for i in range(len(nodes) - 1)], "caption": b.get("caption", "사용자가 거치는 여정 흐름")}


def _unified(b: dict[str, Any]) -> bool:
    return TARGET == "blog" or HTML_FLOWS


def _has_directed_cycle(nodes, edges):
    ids = {n["id"] for n in nodes}
    outgoing = {i: [] for i in ids}
    indegree = dict.fromkeys(ids, 0)
    for edge in edges:
        a, b = edge.get("from"), edge.get("to")
        if a in ids and b in ids:
            outgoing[a].append(b)
            indegree[b] += 1
    ready = [i for i in ids if indegree[i] == 0]
    visited = 0
    while ready:
        a = ready.pop()
        visited += 1
        for b in outgoing[a]:
            indegree[b] -= 1
            if indegree[b] == 0:
                ready.append(b)
    return visited != len(ids)


def _flow_block(b: dict[str, Any]) -> str:
    nodes, edges = _graph_display_nodes(b.get("nodes", [])), b.get("edges", [])
    if _has_directed_cycle(nodes, edges):
        if not 2 <= len(nodes) <= 6:
            raise ValueError("Cyclic flow requires an authored system-scene/runtime-sequence; DAG layering cannot represent return calls")
        # Preserve every directed edge, including returns, on a bounded fixed scene.
        scene = {"id": b.get("id", "fig-flow-cycle"), "caption": b.get("caption", "왕복 요청과 데이터 흐름"), "mode": "zones",
                 "zones": [{"id": "zone-" + str(i), "title": n.get("sub") or n.get("kind") or "구성요소", "nodes": [dict(n, title=n.get("title", n["id"]) + (" · 제안" if n.get("proposed") else ""))]} for i, n in enumerate(nodes)], "edges": edges}
        return render_system_scene(scene) + (f'<p class="fig-cap">{_e(b["note"])}</p>' if b.get("note") else "")
    args = (nodes, edges, b.get("steps"), b.get("caption", "구성요소와 요청이 흐르는 경로"), b.get("note", ""), b.get("id", "fig-flow"))
    if TARGET != "blog" and not HTML_FLOWS:
        return _graph_with_title_legend(_fig_flow(*args), nodes)
    # One graph language (author-approved 2026-12-03): layered top→down, thin curved edges, chevron heads, particles.
    if b.get("layout") == "layered-dependency":
        html = _dag_svg(*args)
        # Keep labels readable in this explicitly selected layout without changing defaults.
        def readable(m):
            width = float(m.group(1))
            return f'<div class="dagwrap" style="max-width:{width:.0f}px;overflow-x:auto"><div style="min-width:{width * 0.9:.0f}px">{m.group(2)}</div></div>'
        return _graph_with_title_legend(re.sub(r'<div class="dagwrap" style="max-width:([0-9.]+)px">(.*?)</div>', readable, html, flags=re.DOTALL), nodes)
    kind = _graph_kind(nodes, edges)
    fid, caption, note = args[5], args[3], args[4]
    if kind == "chain":
        note_html = f'<p class="fig-cap">{_cap(note)}</p>' if note else ""
        return _graph_with_title_legend(f'<figure class="fig rv hflow" id="{fid}"><figcaption>{_cap(caption)}</figcaption>{_compact_svg(nodes, edges, b.get("steps"), caption, fid + "-c", always=True)}</figure>{note_html}', nodes)
    return _graph_with_title_legend(_with_compact(_dag_svg(*args), nodes, edges, b.get("steps"), caption, fid), nodes)


def _graph_canvas_block(b: dict[str, Any]) -> str:
    """Semantic first: a canvas never becomes the only source of architecture facts."""
    nodes, edges = b.get("nodes", []), b.get("edges", [])
    ids = [n.get("id") for n in nodes]
    groups = [g.get("id") for g in b.get("boundaries", [])]
    if not b.get("id") or b.get("kind") not in ("c4", "architecture", "pipeline", "knowledge", "dependency"):
        raise ValueError("graph-canvas requires id and kind c4/pipeline/knowledge/dependency")
    if not nodes or len(set(ids + groups)) != len(ids + groups) or any(not x for x in ids + groups):
        raise ValueError("graph-canvas needs unique nonempty node/boundary ids")
    if any(n.get("parent") and n["parent"] not in groups for n in nodes):
        raise ValueError("graph-canvas node parent must name a boundary")
    if any(e.get("from") not in ids or e.get("to") not in ids or not e.get("label") for e in edges):
        raise ValueError("graph-canvas edges need known endpoints and relationship labels")
    for step in b.get("steps", []):
        if any(not isinstance(x, int) or isinstance(x, bool) or x < 0 or x >= len(edges) for x in step.get("edges", [])):
            raise ValueError("graph-canvas step references an unknown edge index")
    names = {n["id"]: n.get("title", n["id"]) for n in nodes}
    out = [f'<figure class="fig rv" id="{_e(b["id"])}"><figcaption>{_cap(b.get("caption", "구조와 관계"))}</figcaption><div class="rp-canvas-fallback">']
    if b['kind'] in ('c4', 'architecture', 'pipeline'):
        from c4_structure import render_c4_structure
        out.append(render_c4_structure(b))
    else:
        # This readable paragraph remains when the optional network runtime cannot load.
        out.append('<p>' + ' '.join(_e(n.get('title', n['id'])) + ': ' + _e(n.get('detail', '')) + '.' for n in nodes) + '</p>')
    if b.get('explanation'):
        out.append('<p>' + _rich(b['explanation']) + '</p>')
    return ''.join(out) + '</div></figure>'


def _formula_html(expr: Any) -> str:
    """Tiny math notation without any library: frac{a}{b}, x^{2}, x_{i}. Everything else is escaped text."""
    t = _e("" if expr is None else str(expr))
    for k, v in {"\\times": "×", "\\div": "÷", "\\le": "≤", "\\ge": "≥", "\\neq": "≠", "\\approx": "≈", "\\sum": "∑", "\\cdot": "·", "\\pm": "±", "\\to": "→", "\\sqrt": "√"}.items():
        t = t.replace(k, v)
    t = re.sub(r"frac\{([^{}]+)\}\{([^{}]+)\}", r'<span class="fr"><span class="nu">\1</span><span class="de">\2</span></span>', t)
    t = re.sub(r"\^\{([^{}]+)\}", r"<sup>\1</sup>", t)
    return re.sub(r"_\{([^{}]+)\}", r"<sub>\1</sub>", t)


def _b_formula(b: dict[str, Any]) -> str:
    """formula block: lines[] (math notation), where[] ({sym, meaning, unit?}), example (a worked line with numbers), source (caption below)."""
    lines = b.get("lines") or ([b["expr"]] if b.get("expr") else [])
    if not lines:
        return ""
    head = f'<p class="fm-t">{_e(b["title"])}</p>' if b.get("title") else ""
    body = "".join(f'<div class="fm-x">{_formula_html(x)}</div>' for x in lines)
    where = "".join(
        f'<div class="fm-r"><span class="k">{_formula_html(w.get("sym"))}</span><span class="v">{_e(w.get("meaning", ""))}'
        + (f' <small>({_e(w["unit"])})</small>' if w.get("unit") else "")
        + "</span></div>"
        for w in b.get("where", [])
    )
    where_html = f'<div class="fm-w">{where}</div>' if where else ""
    ex = f'<p class="fm-e"><b>계산 예</b> {_formula_html(b["example"])}</p>' if b.get("example") else ""
    cap = f'<p class="fig-cap">{_e(b["source"])}</p>' if b.get("source") else ""
    return f'<div class="fm rv">{head}{body}{where_html}{ex}</div>{cap}'


def _b_signal_flow(b: dict[str, Any]) -> str:
    out = [_heading(b.get("title", "")), '<ol class="flow"><i class="sig" aria-hidden="true"></i>']
    for st in b.get("steps", []):
        out.append(f'<li class="rv"><p class="t">{_e(st.get("title"))}</p><p class="g">{_e(st.get("meta", ""))}</p><p class="d">{_rich(st.get("text"))}</p></li>')
    out.append("</ol>")
    return "".join(out)


def _b_event_timeline(b: dict[str, Any]) -> str:
    out = [_heading(b.get("title", "")), '<ol class="evt">']
    for ev in b.get("events", []):
        out.append(f'<li class="rv {_e(ev.get("tone", ""))}"><span class="tm">{_e(ev.get("time"))}</span><p class="t">{_e(ev.get("title"))}</p><p class="d">{_rich(ev.get("text", ""))}</p></li>')
    out.append("</ol>")
    return "".join(out)


def _b_donuts(b: dict[str, Any]) -> str:
    col = {"ok": "var(--state-ok)", "warn": "var(--state-warn)", "danger": "var(--state-danger)", "accent": "var(--accent)", "muted": "var(--line-strong)"}
    ds = []
    for it in b.get("items", []):
        parts = [(_num(p.get("value")) or 0, col.get(p.get("tone"), p.get("color", "var(--line-strong)")), p.get("label", "")) for p in it.get("parts", [])]
        ds.append(_donut(parts, str(it.get("big", "")), str(it.get("small", ""))))
    return f'<div class="donuts">{"".join(ds)}</div>' if ds else ""


def _b_progress(b: dict[str, Any]) -> str:
    pct = max(0.0, min(100.0, _num(b.get("value")) or 0))
    return f'<div class="stack rv" aria-label="{_e(b.get("label", "진행률"))}"><i class="ok" style="--w:{pct:.1f}%;width:{pct:.1f}%"></i></div>'


# ---------------------------------------------------------------------------
# Visual library additions (2026-12-03): stream · cells · playground  (see references/visual-catalog.md)
# ---------------------------------------------------------------------------

def _b_stream(b: dict[str, Any]) -> str:
    """Requests as particles: source → balancer → servers. Each server has a load bar; busier lanes carry faster particles; a down server gets a still, dashed lane.
    HTML/CSS only (no empty elements, no SVG) so it survives the Tistory editor. b: {title?, source:{title,sub}, balancer:{title,sub}, servers:[{title, load 0-100, state ok|slow|down, sub?}], caption?, note?}"""
    src, lb = b.get("source") or {}, b.get("balancer") or {}
    rows = []
    for k, sv in enumerate(b.get("servers", [])):
        load = max(0, min(100, int(_num(sv.get("load")) or 0)))
        st = sv.get("state") if sv.get("state") in ("ok", "slow", "down") else "ok"
        dur = 2.8 - 1.8 * load / 100 if st != "down" else 0
        chip = {"ok": "정상", "slow": "느림", "down": "중단"}[st]
        rows.append(
            f'<div class="stm-row"><div class="stm-ln{" off" if st == "down" else ""}" style="--t:{dur:.2f}s;--d:{k * 0.37:.2f}s">{_e(sv.get("title"))}로 전달</div>'
            f'<div class="stm-n sv {st}"><b>{_e(sv.get("title"))}<em>{chip}</em></b><span class="s">{_e(sv.get("sub") or f"부하 {load}%")}</span><div class="stm-bar" style="--w:{load}%">부하 {load}%</div></div></div>'
        )
    cap = f'<figcaption>{_cap(b.get("caption", "요청이 서버로 흘러가는 모습"))}</figcaption>'
    note = f'<p class="fig-cap">{_cap(b["note"])}</p>' if b.get("note") else ""
    return (
        f'<div class="fig stm-wrap rv">{cap}<div class="stm"><div class="stm-n src"><b>{_e(src.get("title", "요청"))}</b><span class="s">{_e(src.get("sub", ""))}</span></div>'
        f'<div class="stm-ln" style="--t:1.6s;--d:0s">요청이 들어옴</div>'
        f'<div class="stm-n lb"><b>{_e(lb.get("title", "로드 밸런서"))}</b><span class="s">{_e(lb.get("sub", ""))}</span></div>'
        f'<div class="stm-col">{"".join(rows)}</div></div></div>{note}'
    )


_CELL_STATES = {"free": "비어 있음", "used": "사용 중", "freed": "해제됨", "hot": "방금 바뀜"}


def _b_cells(b: dict[str, Any]) -> str:
    """State-bearing cell grid shown as small multiples (one grid per step): memory blocks, cache lines, buffers, pages, slots.
    b: {frames:[{title, cells:["free"|"used"|"freed"|"hot"|{state,label}], changed?:[idx], note?}], legend?:{state:label}, cols?:int, caption?}"""
    legend = {**_CELL_STATES, **(b.get("legend") or {})}
    used = set()
    frames = []
    for fi, fr in enumerate(b.get("frames", []), 1):
        cells = []
        ch = set(fr.get("changed") or [])
        for i, c in enumerate(fr.get("cells", [])):
            stt, lab = (c.get("state"), c.get("label")) if isinstance(c, dict) else (c, None)
            stt = stt if stt in legend else "free"
            used.add(stt)
            cells.append(f'<span class="cell {stt}{" chg" if i in ch else ""}">{_e(lab if lab is not None else i)}</span>')
        note = f'<p class="fr-n">{_rich(fr["note"])}</p>' if fr.get("note") else ""
        frames.append(f'<div class="cfr"><p class="fr-t"><b>{fi}</b>{_e(fr.get("title"))}</p><div class="cgrid" style="--cols:{int(b.get("cols") or 12)}">{"".join(cells)}</div>{note}</div>')
    keys = [k for k in legend if k in used]
    lg = "".join(f'<span class="lg"><span class="cell {k}">{"" if False else "·"}</span>{_e(legend[k])}</span>' for k in keys)
    cap = f'<figcaption>{_cap(b.get("caption", "단계별 상태 변화"))}</figcaption>'
    return f'<div class="fig cells rv">{cap}<div class="clegend">{lg}</div>{"".join(frames)}</div>'


def _pg_calc(model: str, v: dict[str, float]) -> float:
    if model == "compound":  # base × (1 + rate%)^years
        return v.get("base", 0) * (1 + v.get("rate", 0) / 100) ** v.get("years", 0)
    return v.get("a", 0) * v.get("b", 0)  # product


def _b_playground(b: dict[str, Any]) -> str:
    """Slider-driven result (report/deck only — the Tistory editor strips <input>; the blog gets a sample table instead).
    b: {title?, model:"product"|"compound", inputs:[{id,label,min,max,step?,value,unit?}], output:{label,unit?,decimals?}, formula?, caption?}
    product ids a,b · compound ids base,rate,years."""
    model = b.get("model", "product")
    ins = b.get("inputs", [])
    out = b.get("output") or {}
    dec = int(out.get("decimals") or 0)
    unit = _e(out.get("unit", ""))
    vals = {i["id"]: float(i.get("value", 0)) for i in ins}
    cap = f'<figcaption>{_cap(b.get("caption", "값을 바꿔 보기"))}</figcaption>'
    formula = f'<p class="fig-cap">{_cap(b["formula"])}</p>' if b.get("formula") else ""
    if TARGET == "blog":  # static fallback: result at min / value / max of the first input
        first = ins[0]
        pts = [float(first.get("min", 0)), float(first.get("value", 0)), float(first.get("max", 0))]
        rows = []
        for pv in pts:
            vv = dict(vals); vv[first["id"]] = pv
            rows.append([_e(f'{_fmt(pv)}{first.get("unit", "")}'), f'{_fmt(_pg_calc(model, vv), dec)}{unit}'])
        return f'<div class="fig rv">{cap}{_table([first.get("label", "입력"), out.get("label", "결과")], rows)}</div>{formula}'
    mx = 0.0
    import itertools
    corners = list(itertools.product(*[(float(i.get("min", 0)), float(i.get("max", 0))) for i in ins]))
    for cn in corners:
        mx = max(mx, _pg_calc(model, {i["id"]: x for i, x in zip(ins, cn)}))
    sl = "".join(
        f'<label class="pg-i"><span class="pg-l">{_e(i.get("label"))}</span><input type="range" data-k="{_e(i["id"])}" min="{i.get("min", 0)}" max="{i.get("max", 100)}" step="{i.get("step", 1)}" value="{i.get("value", 0)}" aria-label="{_e(i.get("label"))}"><b class="pg-v" data-unit="{_e(i.get("unit", ""))}">{_fmt(i.get("value", 0))}{_e(i.get("unit", ""))}</b></label>'
        for i in ins
    )
    res = _pg_calc(model, vals)
    return (
        f'<div class="fig pg rv" data-model="{_e(model)}" data-max="{mx}" data-dec="{dec}" data-unit="{unit}">{cap}<div class="pg-ins">{sl}</div>'
        f'<div class="pg-out"><span class="pg-ol">{_e(out.get("label", "결과"))}</span><b class="pg-r">{_fmt(res, dec)}{unit}</b><div class="pg-bar" style="--w:{min(100, res / mx * 100 if mx else 0):.1f}%">결과 크기</div></div></div>{formula}'
    )


def _b_statement(b: dict[str, Any]) -> str:
    if b.get("tone") != "warning":
        return f'<p class="stmt rv">{_rich(b.get("text", ""))}</p>'
    title = _e(b.get("title") or "확인할 사항")
    paragraphs = b.get("paragraphs") or [b.get("text", "")]
    body = "".join(f'<p>{_rich(text)}</p>' for text in paragraphs)
    appearance = "dark" if b.get("appearance") == "dark" else "auto"
    return f'<aside class="reader-notice rv" data-notice-appearance="{appearance}" aria-label="주의 안내"><div class="reader-notice-heading"><svg class="reader-notice-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false"><path fill="#b77916" d="M10.27 3.95a2 2 0 0 1 3.46 0l8.02 13.9a2 2 0 0 1-1.73 3H3.98a2 2 0 0 1-1.73-3Z"/><path d="M12 8v5" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round"/><circle cx="12" cy="16.5" r="1.1" fill="#fff"/></svg><h3>{title}</h3></div>{body}</aside>'


_CUSTOM_BAN = re.compile(r"<\s*(script|svg|iframe|style|input|form|object|embed|link|meta)\b|\son[a-z]+\s*=|javascript:", re.I)


def _b_custom(b: dict[str, Any]) -> str:
    """Escape hatch for a one-off visual the catalog lacks: author-written, editor-safe HTML that reuses engine classes / tokens.
    No <script>/<svg>/<style>/<input>/<iframe>/event handlers (the Tistory editor strips them and they are unsafe). Repeated use → promote to a real block."""
    html = str(b.get("html", ""))
    if _CUSTOM_BAN.search(html):
        raise ValueError("custom block: forbidden tag or attribute (script/svg/style/input/iframe/on*=); use engine classes and CSS tokens instead")
    cap = f'<figcaption>{_cap(b["caption"])}</figcaption>' if b.get("caption") else ""
    frame = " custom-unframed" if b.get("framed") is False else ""
    return f'<div class="fig custom{frame} rv">{cap}{html}</div>'


# Opt-in source-link collection; leaves editorial blue emphasis unchanged.
ARTICLE_CSS += """
.skill-reference-links h3{margin:0 0 8px}
.skill-reference-links>p{margin:0 0 22px;color:var(--muted,#555);font-size:15px}
.skill-reference-links ul{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,280px),1fr));gap:10px;margin:0;padding:0;list-style:none}
.skill-reference-links li{margin:0;padding:0;min-width:0}
.skill-reference-links a,.skill-reference-links a:visited{display:flex;align-items:center;justify-content:space-between;gap:14px;min-height:52px;box-sizing:border-box;padding:13px 16px;border:.7px solid #ead5e0;border-radius:12px;background:#fcf7fa;color:#87566e;text-decoration:none;font-size:15px;font-weight:600;line-height:1.55;transition:background .18s ease,border-color .18s ease,box-shadow .18s ease,color .18s ease;-webkit-tap-highlight-color:#efdae6}
.skill-reference-links a span{min-width:0;word-break:normal;overflow-wrap:normal}
.skill-reference-links a::after{content:'↗';flex:none;color:#c18ba7;font-size:18px;font-weight:400}
.skill-reference-links a:hover{background:#f8edf3;border-color:#d8b3c8;color:#73475e;box-shadow:0 3px 12px #87566e0d}
.skill-reference-links a:focus-visible{outline:2px solid #b77c99;outline-offset:3px;background:#f8edf3}
.skill-reference-links a:active{background:#efdae6;border-color:#b77c99;box-shadow:inset 0 1px 3px #87566e1a}
@media(prefers-reduced-motion:reduce){.skill-reference-links a{transition:none}}
"""

ARTICLE_CSS += """
.reader-notice{position:relative;margin:40px 0 30px 18px;padding:26px 30px 26px 32px;border:0;border-radius:5px;background:#272119;color:#eee9e1}.reader-notice::before{content:"";position:absolute;left:0;top:46px;bottom:0;width:2px;background:#efbb54;border-radius:2px}
.reader-notice .reader-notice-icon{position:absolute;left:-24px;top:-18px;width:56px!important;height:64px!important;max-width:none!important;display:block;margin:0;fill:none;stroke:#efbb54;stroke-width:2;stroke-linecap:round;stroke-linejoin:round;overflow:visible}
.reader-notice h3{margin:0 0 10px;font-size:18px;font-weight:650;line-height:1.6;color:inherit}
.reader-notice p{margin:0 0 18px;font-size:16px;line-height:1.85;color:inherit}.reader-notice p:last-child{margin-bottom:0}
.resource-links{margin:18px 0}.resource-links ul{list-style:none;margin:0;padding:0;display:grid;gap:12px}.resource-links li{margin:0;padding:0}
.resource-link,.resource-link:visited{display:inline-flex;align-items:baseline;gap:10px;max-width:100%;padding:5px 2px;color:var(--rp-text,#202126);text-decoration:none;font-size:16px;font-weight:600;line-height:1.65}
.resource-link::before{content:'→';flex:none;color:#c18ba7;display:inline-block;transition:transform .2s ease}
.resource-link span{text-decoration:underline;text-decoration-color:#e5c4d5;text-decoration-thickness:1px;text-underline-offset:5px;min-width:0;overflow-wrap:normal;word-break:normal}
.resource-link::after{content:"";width:12px;height:12px;flex:none;align-self:center;background:#c18ba7;mask:url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16'%3E%3Cpath fill='none' stroke='black' stroke-width='1.4' stroke-linecap='round' stroke-linejoin='round' d='M9 2h5v5M14 2 7 9M6 3H3a1 1 0 0 0-1 1v9a1 1 0 0 0 1 1h9a1 1 0 0 0 1-1v-3'/%3E%3C/svg%3E") center/contain no-repeat;transition:transform .2s ease}
.resource-link:hover::before,.resource-link:focus-visible::before{transform:translateX(4px)}
.resource-link:hover::after,.resource-link:focus-visible::after{transform:translate(2px,-2px)}
.resource-link:hover span{ text-decoration-color:#c18ba7}.resource-link:focus-visible{outline:2px solid #b77c99;outline-offset:4px;border-radius:3px}.resource-link:active{color:#87566e}
[data-theme="dark"] .reader-notice{background:#272119;color:#eee9e1}
[data-theme="dark"] .reader-notice .reader-notice-icon{background:transparent;stroke:#efbb54}
[data-theme="dark"] .resource-link::before{color:#dfb2c9}[data-theme="dark"] .resource-link::after{background:#dfb2c9}
@media(max-width:480px){.reader-notice{margin-left:18px;padding:24px 20px 24px 26px}.reader-notice p{font-size:16px}}
@media(prefers-reduced-motion:reduce){.resource-link::before,.resource-link::after{transition:none!important;transform:none!important}}
@media print{.reader-notice{background:transparent;color:#111}.reader-notice .reader-notice-icon{stroke:#111!important;background:transparent!important}.resource-link{color:#111}}
"""

# Reading components share one Korean/Latin face and never animate text geometry.
ARTICLE_CSS += """
.reader-notice,.resource-links,.skill-reference-links{font-family:"Pretendard Variable","Pretendard","Apple SD Gothic Neo","Noto Sans KR",system-ui,sans-serif;font-synthesis:none;letter-spacing:0;text-shadow:none;-webkit-text-stroke:0;-webkit-font-smoothing:auto}
.reader-notice{background:#242220;color:#f1eeea;padding:30px 36px 32px;margin-top:44px;border-radius:4px}
.reader-notice h3{font-family:inherit;font-size:20px;line-height:1.55;font-weight:600;letter-spacing:0;margin:0 0 16px;text-wrap:balance}
.reader-notice p{max-width:70ch;font-family:inherit;font-size:17px;line-height:1.9;font-weight:400;letter-spacing:0;word-break:keep-all;overflow-wrap:break-word;text-wrap:pretty;margin:0 0 18px}
.reader-notice::before{background:#dfbb72;width:1.5px}
.reader-notice .reader-notice-icon{stroke:#dfbb72;stroke-width:1.5}
.rp .custom-unframed{border:0;border-radius:0;background:transparent;padding:8px 0;box-shadow:none}
.resource-links{margin:14px 0 18px;padding:0 0 0 18px}
.resource-links h3{font-family:inherit;font-size:18px;font-weight:600;line-height:1.6;letter-spacing:0;margin:0 0 12px}
.resource-links ul{gap:6px}
.resource-link,.resource-link:visited{font-family:inherit;font-size:17px;font-weight:500;letter-spacing:0;line-height:1.8;gap:12px;min-height:44px;padding:7px 0;color:var(--rp-text,#252426)}
.resource-link span{text-decoration-color:#e3c7d6;text-underline-offset:6px;text-decoration-skip-ink:auto;word-break:keep-all;overflow-wrap:break-word}
.resource-link::before{color:#c79bb2;font-family:system-ui,sans-serif;font-size:18px;font-weight:400}
.resource-link::after{background:#c79bb2;width:13px;height:13px}
.skill-reference-links a,.skill-reference-links a:visited{font-family:inherit;font-weight:500;letter-spacing:0;font-size:16px}
.skill-reference-links h3{font-family:inherit;font-weight:600;letter-spacing:0}
[data-theme="dark"] .reader-notice{background:#242220;color:#f1eeea}
[data-theme="dark"] .reader-notice .reader-notice-icon{stroke:#dfbb72}
html.rp-js .reader-notice.rv,html.rp-js .custom:has(>.resource-links),html.rp-js .custom:has(>.skill-reference-links){opacity:1;transform:none;transition:none}
@media(max-width:480px){.reader-notice{padding:26px 22px 28px;margin-top:40px}.reader-notice h3{font-size:19px}.reader-notice p{font-size:17px}.resource-links{padding-left:4px}.resource-link{font-size:17px}}
@media print{.reader-notice{color:#111;background:white}.reader-notice::before{background:#111}}
"""

ARTICLE_CSS += """
.resource-link::after{content:none;display:none}
.reader-notice{max-width:880px;margin:30px 0;padding:24px 28px;background:#faf8f4;color:#38342f;border:.7px solid #eae4da;border-radius:12px}
.reader-notice::before{content:none;display:none}
.reader-notice-heading{display:flex;align-items:center;gap:10px;margin:0 0 12px}
.reader-notice .reader-notice-icon{position:static;flex:0 0 20px;width:20px!important;height:20px!important;max-width:20px!important;stroke:#987844;stroke-width:1.5;overflow:visible}
.reader-notice h3{margin:0;font-size:18px;line-height:1.6;font-weight:600;text-wrap:pretty}
.reader-notice p{max-width:none;margin:0 0 12px;font-size:17px;line-height:1.85;color:#575148}
.reader-notice p:last-child{margin-bottom:0}
[data-theme="dark"] .reader-notice{background:#252422;color:#edeae5;border-color:#3c3934}
[data-theme="dark"] .reader-notice p{color:#cec8bf}
[data-theme="dark"] .reader-notice .reader-notice-icon{stroke:#c4ad84}
@media(max-width:480px){.reader-notice{margin:26px 0;padding:20px}.reader-notice h3{font-size:18px}.reader-notice p{font-size:17px}}
@media print{.reader-notice{background:white;border-color:#bbb;color:#111}.reader-notice p{color:#111}}
"""

ARTICLE_CSS += """
.reader-notice{padding:24px 28px 24px 62px}
.reader-notice-heading{display:block;margin-bottom:10px}
.reader-notice .reader-notice-icon{position:absolute;left:26px;top:28px;width:20px!important;height:20px!important}
.reader-notice::before{content:"";display:block;position:absolute;left:0;top:26px;bottom:26px;width:2px;border-radius:0 2px 2px 0;background:#c1a375}
.reader-notice[data-notice-appearance="dark"]{background:#252422;color:#edeae5;border-color:#35332f}
.reader-notice[data-notice-appearance="dark"] p{color:#d7d2ca}
.reader-notice[data-notice-appearance="dark"] .reader-notice-icon{stroke:#cbb58f}
@media(max-width:480px){.reader-notice{padding:22px 20px 22px 50px}.reader-notice .reader-notice-icon{left:19px;top:26px;width:18px!important;height:18px!important}.reader-notice::before{top:24px;bottom:24px}}
@media print{.reader-notice[data-notice-appearance="dark"]{background:white;color:#111;border-color:#bbb}.reader-notice[data-notice-appearance="dark"] p{color:#111}}
"""

ARTICLE_CSS += """
.reader-notice{padding:22px 26px 22px 60px;background:#fffbeb;border:1px solid #f0dbab;border-radius:10px;color:#49371d}
.reader-notice::before{content:none;display:none}
.reader-notice .reader-notice-icon{left:24px;top:26px;width:22px!important;height:22px!important;max-width:22px!important;stroke:none;fill:none}
.reader-notice p{color:#62523b}
.reader-notice[data-notice-appearance="dark"],[data-theme="dark"] .reader-notice{background:#2d281e;color:#f6ead3;border-color:#655235}
.reader-notice[data-notice-appearance="dark"] p,[data-theme="dark"] .reader-notice p{color:#ddcfb7}
.reader-notice[data-notice-appearance="dark"] .reader-notice-icon,[data-theme="dark"] .reader-notice .reader-notice-icon{stroke:none}
@media(max-width:480px){.reader-notice{padding:20px 20px 20px 54px}.reader-notice .reader-notice-icon{left:20px;top:24px;width:22px!important;height:22px!important}}
@media print{.reader-notice,.reader-notice[data-notice-appearance="dark"]{background:white;color:#111;border-color:#aaa}.reader-notice p,.reader-notice[data-notice-appearance="dark"] p{color:#111}}
"""

ARTICLE_CSS += """
.reader-steps-toggle{margin:10px 0 28px;border-top:.7px solid var(--line-hair,#e3e7ed);border-bottom:.7px solid var(--line-hair,#e3e7ed)}
.reader-steps-toggle>summary{display:flex;align-items:center;gap:12px;min-height:54px;padding:10px 4px;list-style:none;cursor:pointer;font-size:16px;font-weight:500;line-height:1.6}
.reader-steps-toggle>summary::-webkit-details-marker{display:none}
.reader-steps-meta{margin-left:auto;font-size:13px;color:var(--rp-muted,#666)}
.reader-steps-toggle>summary::after{content:"";width:7px;height:7px;flex:none;margin:0 6px;border-right:1.5px solid currentColor;border-bottom:1.5px solid currentColor;transform:rotate(45deg);transition:transform .18s ease}
.reader-steps-toggle[open]>summary::after{transform:rotate(225deg)}
.reader-steps-toggle>summary:hover{color:var(--rp-text,#111);background:var(--bg-surface,#fafafa)}
.reader-steps-toggle>summary:focus-visible{outline:2px solid #b77c99;outline-offset:3px;border-radius:4px}
.reader-steps-toggle>.reader-steps-body{margin:10px 0 24px}
@media(prefers-reduced-motion:reduce){.reader-steps-toggle>summary::after{transition:none}}
@media print{.reader-steps-toggle>.reader-steps-body{display:block!important}.reader-steps-toggle>summary::after{display:none}}
"""

ARTICLE_CSS += """
.skill-reference-links a,.skill-reference-links a:visited{background:#f7f9fc;border-color:#dce3ed;color:#405773;-webkit-tap-highlight-color:#e1e8f2}
.skill-reference-links a::after{color:#7c91ad}
.skill-reference-links a:hover{background:#edf2f8;border-color:#afbed1;color:#2f4662;box-shadow:0 3px 12px #4057730a}
.skill-reference-links a:active{background:#e1e8f2;border-color:#8a9fb9;box-shadow:inset 0 1px 3px #40577312}
.skill-reference-links a:focus-visible{outline:2px solid #6480a4;outline-offset:3px;background:#edf2f8}
[data-theme="dark"] .skill-reference-links a,[data-theme="dark"] .skill-reference-links a:visited{background:#202731;border-color:#394554;color:#d0dbea}
[data-theme="dark"] .skill-reference-links a::after{color:#9bb0cc}
[data-theme="dark"] .skill-reference-links a:hover{background:#2a3543;border-color:#617995;color:#edf2fa}
[data-theme="dark"] .skill-reference-links a:active{background:#344254}
[data-theme="dark"] .skill-reference-links a:focus-visible{background:#2a3543;outline-color:#9bb0cc}
"""

ARTICLE_CSS += SEQUENCE_CSS + SCENE_CSS + EVIDENCE_CSS + WIREFRAME_CSS + ERD_CSS
REPORT_JS += SEQUENCE_JS + SCENE_JS + WIREFRAME_JS + ERD_JS

_BLOCKS = {
    "wireframe-showcase": render_wireframe_showcase,
    "erd-diagram": render_erd_diagram,
    "runtime-sequence": render_runtime_sequence,
    "system-scene": render_system_scene,
    "kpi-band": _b_kpi_band,
    "custom": _b_custom,
    "stream": _b_stream,
    "cells": _b_cells,
    "playground": _b_playground,
    "compare-bars": _b_compare_bars,
    "paired-bars": _b_paired_bars,
    "people": _b_people,
    "code": _b_code,
    "features": _b_features,
    "timeline-ba": _b_timeline_ba,
    "compare-ba": _b_compare_ba,
    "table": _b_table,
    "two-lists": _b_two_lists,
    "signal-flow": _b_signal_flow,
    "event-timeline": _b_event_timeline,
    "donuts": _b_donuts,
    "progress": _b_progress,
    "heading": lambda b: _heading(b.get("text", "")),
    "statement": _b_statement,
    "flow": _flow_block,
    "graph-canvas": _graph_canvas_block,
    "formula": _b_formula,
    "journey": lambda b: _flow_block(_journey_as_flow(b)) if _unified(b) else _fig_journey(b.get("steps", []), b.get("caption", "사용자가 거치는 여정 흐름")),
    "states": lambda b: _fig_states(b.get("items", []), b.get("caption", "상태가 바뀌는 순서"), b.get("note", "원 테두리 색은 상태의 성격을 뜻해요: 회색 대기 · 파랑 진행 · 초록 정상 · 노랑 주의 · 적색 오류.")),
    "dag": lambda b: _flow_block(_waves_as_flow(b)) if _unified(b) else _fig_waves(b.get("nodes", []), b.get("caption", "단계와 선후 관계"), b.get("note", "테두리 색: 초록 완료 · 파랑 진행 중 · 노랑 대기. 점선 영역은 동시에 진행할 수 있는 단계예요.")),
}

BLOCK_TYPES = tuple(_BLOCKS)
VISUAL_TYPES = ("wireframe-showcase", "erd-diagram", "system-scene", "runtime-sequence", "graph-canvas", "custom", "stream", "cells", "playground", "formula", "features", "compare-bars", "paired-bars", "flow", "journey", "states", "dag", "donuts", "timeline-ba", "event-timeline", "signal-flow", "compare-ba", "progress")


def _prose(v: Any, cls: str) -> str:
    if not v:
        return ""
    items = [v] if isinstance(v, (str, dict)) else list(v)
    return _story_html(items, cls)


def render_block(b: dict[str, Any]) -> str:
    """Render one block. Any block may carry `lead` (prose before: what to look at) and `follow` (prose after: what it means).
    Visual/table/code blocks should not sit alone — validate_report warns when neither is present."""
    fn = _BLOCKS.get(b.get("type", ""))
    if fn is None:
        raise ValueError(f"unknown block type: {b.get('type')!r} (available: {', '.join(BLOCK_TYPES)})")
    out = fn(b)
    if b.get("description"):  # screen-reader text for the whole visual (samwho-style `description`)
        out = f'<div role="group" aria-label="{_e(b["description"])}">{out}</div>'
    return _prose(b.get("lead"), "bl-lead") + out + _prose(b.get("follow"), "bl-after")


def _render_section(idx: int, sec: dict[str, Any], total: int = 0) -> str:
    parts: list[str] = []
    tk = sec.get("takeaway")
    if tk:
        parts.append(_key(_rich(tk.get("msg", "")), [_stat(s.get("value"), s.get("label", ""), s.get("unit", ""), s.get("decimals")) for s in tk.get("stats", [])]))
    parts.append(_story_html(sec.get("story")))
    parts.extend(render_block(b) for b in sec.get("blocks", []))
    return _section(idx, sec["id"], sec["title"], "".join(parts), _rich(sec["lead"]) if sec.get("lead") else "", total)


def _sections(report: dict[str, Any]) -> list[dict[str, Any]]:
    return [s for s in report.get("sections", []) if s.get("blocks") or s.get("story") or s.get("takeaway")]


def render_nav(report: dict[str, Any]) -> str:
    """Section chips for the top bar: small number + label, scroll-spy highlights the current one."""
    secs = _sections(report)
    return '<nav class="rp-nav" id="rp-nav" aria-label="리포트 목차">' + "".join(
        f'<a href="#{_e(s["id"])}"><i>{i:02d}</i>{_e(s.get("nav") or s["title"])}</a>' for i, s in enumerate(secs, 1)
    ) + "</nav>"


def render_article(report: dict[str, Any]) -> str:
    global HTML_FLOWS
    prev, HTML_FLOWS = HTML_FLOWS, True
    try:
        return link_evidence_ids(_render_article(report), report)
    finally:
        HTML_FLOWS = prev


def _render_article(report: dict[str, Any]) -> str:
    meta = report.get("meta", {})
    secs = [s for s in report.get("sections", []) if s.get("blocks") or s.get("story") or s.get("takeaway")]
    SECTION_INDEX.clear()
    SECTION_INDEX.update({s["id"]: (i, s.get("nav") or s["title"]) for i, s in enumerate(secs, 1)})
    meta_line = " · ".join(x for x in [meta.get("path"), meta.get("source"), meta.get("status")] if x)
    hero = (
        '<div class="rp-hero">'
        f'<h1 class="rv">{_e(meta.get("title", ""))}</h1><p class="rp-sub rv">{_e(meta.get("subtitle", ""))}</p><p class="rp-meta rv">{_e(meta_line)}</p>'
        + _story_html(report.get("intro"), "intro")
        + (_b_kpi_band({"items": report["kpis"], "title": report.get("kpiTitle", "핵심 지표")}) if report.get("kpis") else "")
        + "</div>"
    )
    body = "".join(_render_section(i, s, len(secs)) for i, s in enumerate(secs, 1))
    outro = _story_html(report.get("outro"), "outro")
    foot = f'<div class="rp-foot rv"><b>출처</b> {_e(meta.get("source", ""))}'
    if report.get("notes"):
        foot += "<br><b>작성자 해설</b><ol>" + "".join(f"<li>{_e(n)}</li>" for n in report["notes"]) + "</ol>"
    if report.get("references"):
        foot += "<br><b>참고 자료</b><ol>" + "".join(
            f'<li><a href="{_e(r.get("url", "#"))}" rel="noopener" style="color:inherit;text-decoration:underline">{_e(r.get("title", r.get("url", "")))}</a>' + (f' — {_e(r["note"])}' if r.get("note") else "") + "</li>"
            for r in report["references"]
        ) + "</ol>"
    if report.get("footer"):
        foot += f'<br>{_e(report["footer"])}'
    foot += "</div>"
    return '<article class="rp">' + hero + body + outro + foot + "</article>"


DOC_CSS = """
  :root { --ease: cubic-bezier(0.22, 1, 0.36, 1); }
  *, *::before, *::after { box-sizing: border-box; -webkit-font-smoothing: antialiased; }
  html, body { margin: 0; padding: 0; background: var(--bg-stage); color: var(--ink-primary);
    font-family: -apple-system, BlinkMacSystemFont, "SF Pro Text", "Pretendard Variable", "Pretendard", "Apple SD Gothic Neo", "Noto Sans KR", sans-serif;
    word-break: keep-all; overflow-wrap: break-word; font-variant-numeric: tabular-nums; }
  html { scroll-behavior: smooth; }
  button { font: inherit; color: inherit; cursor: pointer; border: 0; background: none; }
  code, .mono { font-family: "SF Mono", "JetBrains Mono", ui-monospace, Menlo, monospace; }

  /* ---- one top bar: identity | section chips | theme ---- */
  .rp-hud { position: sticky; top: 0; z-index: 40; display: grid; grid-template-columns: minmax(0, 300px) minmax(0, 1fr) auto; align-items: center; gap: 16px;
    height: 60px; padding: 0 24px; background: var(--bg-hud); backdrop-filter: saturate(180%) blur(22px); -webkit-backdrop-filter: saturate(180%) blur(22px); border-bottom: 1px solid var(--line-hair); }
  .rp-hud .hud-l { display: flex; align-items: center; gap: 10px; min-width: 0; }
  .rp-hud .ttl { font-size: 15px; font-weight: 800; letter-spacing: -0.02em; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; color: var(--rp-text); }
  .rp-hud .st { flex: none; font-size: 13px; font-weight: 800; padding: 3px 10px; border-radius: 999px; background: var(--accent-soft); color: var(--accent); white-space: nowrap; }
  .rp-nav { display: flex; gap: 4px; overflow-x: auto; scrollbar-width: none; padding: 0 14px; min-width: 0;
    -webkit-mask-image: linear-gradient(90deg, transparent 0, #000 18px, #000 calc(100% - 18px), transparent 100%); mask-image: linear-gradient(90deg, transparent 0, #000 18px, #000 calc(100% - 18px), transparent 100%); }
  .rp-nav::-webkit-scrollbar { display: none; }
  .rp-nav a:first-child { margin-left: auto; } .rp-nav a:last-child { margin-right: auto; }
  .rp-nav a { flex: none; display: inline-flex; align-items: center; gap: 7px; padding: 8px 14px; border-radius: 999px; font-size: 14px; font-weight: 600; color: var(--rp-muted); text-decoration: none; white-space: nowrap;
    transition: background 0.28s var(--ease), color 0.28s var(--ease), transform 0.2s var(--ease); }
  .rp-nav a i { font-style: normal; font-size: 13px; font-weight: 800; opacity: 0.55; font-variant-numeric: tabular-nums; }
  .rp-nav a:hover { background: var(--bg-subtle); color: var(--rp-text); }
  .rp-nav a:active { transform: scale(0.97); }
  .rp-nav a.on { background: var(--rp-text); color: var(--bg-stage); } .rp-nav a.on i { opacity: 0.7; }
  .rp-btn { padding: 8px 15px; border-radius: 999px; font-size: 14px; font-weight: 700; background: var(--bg-surface); border: 1px solid var(--line-hair); color: var(--rp-text); transition: background 0.2s ease, transform 0.15s ease; }
  .rp-btn:hover { background: var(--bg-subtle); } .rp-btn:active { transform: scale(0.97); }
  @media (max-width: 960px) {
    .rp-hud { grid-template-columns: minmax(0, 1fr) auto; height: auto; padding: 10px 16px 8px; row-gap: 6px; }
    .rp-hud .rp-nav { grid-column: 1 / -1; grid-row: 2; padding: 0 4px; }
    .rp section { scroll-margin-top: 140px; }
  }

  /* ---- deck (presentation) ---- */
  .deck { position: relative; height: calc(100vh - 60px - 64px); min-height: 520px; overflow: hidden; }
  .slide { display: none; position: absolute; inset: 0; overflow-y: auto; padding: 28px 0 16px; }
  .slide.on { display: block; animation: slideIn 0.5s var(--ease); }
  .slide.back.on { animation-name: slideBack; }
  @keyframes slideIn { from { opacity: 0; transform: translateX(34px); } to { opacity: 1; transform: none; } }
  @keyframes slideBack { from { opacity: 0; transform: translateX(-34px); } to { opacity: 1; transform: none; } }
  .slide .rp { padding: 0 48px 24px; min-height: 100%; display: flex; flex-direction: column; justify-content: center; }
  .slide .rp > * { margin-top: 0; }
  .slide .sec-head { margin-bottom: 18px; }
  .slide .sec-no b { font-size: clamp(38px, 4.4vw, 58px); }
  .slide .rp-key { margin-top: 6px; }
  .slide .rp-hero.deck-title { padding-top: 0; } .slide .deck-title h1 { font-size: clamp(36px, 5.6vw, 64px); }
  .slide .story { margin: 18px 0 0; } .slide .story blockquote.pq { font-size: clamp(24px, 2.8vw, 34px); }
  .slide .tbl-wrap { margin-top: 8px; } .slide .rp-race { margin-top: 10px; }
  .slide .fig { margin-top: 8px; }
  .slide .dagwrap.dw-wide { max-width: 980px !important; } .slide .dw-always { max-width: 600px !important; } .slide .rp h3 { margin-top: 18px; }
  .slide .cap { font-size: 15px; font-weight: 700; color: var(--rp-muted); margin: 0 0 8px; }
  .deck .notes { display: none; }
  body.show-notes .slide.on .notes { display: block; position: fixed; right: 24px; bottom: 84px; z-index: 50; width: min(560px, calc(100vw - 48px)); max-height: 52vh; overflow: auto;
    background: var(--bg-stage); border: 1px solid var(--line-hair); border-radius: 20px; box-shadow: 0 18px 60px rgba(0, 0, 0, 0.16); padding: 20px 24px; max-width: none; }
  body.show-notes .slide.on .notes .story { font-size: 16.5px; line-height: 1.8; margin: 0; max-width: none; }
  .deck-bar { position: sticky; bottom: 0; z-index: 40; height: 64px; display: grid; grid-template-columns: auto 1fr auto auto auto; align-items: center; gap: 16px; padding: 0 24px;
    background: var(--bg-hud); backdrop-filter: saturate(180%) blur(22px); -webkit-backdrop-filter: saturate(180%) blur(22px); border-top: 1px solid var(--line-hair); }
  .deck-bar .dsec { font-size: 14px; font-weight: 700; color: var(--rp-muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 38vw; }
  .deck-prog { height: 4px; border-radius: 2px; background: var(--bg-subtle); overflow: hidden; } .deck-prog b { display: block; height: 100%; width: 0; background: var(--accent); transition: width 0.4s var(--ease); }
  .deck-bar .dcount { font-size: 14px; font-weight: 800; color: var(--rp-text); font-variant-numeric: tabular-nums; min-width: 64px; text-align: right; }
  .deck-bar .rp-btn.nx { background: var(--rp-text); color: var(--bg-stage); border-color: var(--rp-text); }
  @media (max-width: 700px) { .slide .rp { padding: 0 20px 20px; } .deck-bar { grid-template-columns: auto 1fr auto auto; } .deck-bar .dsec { display: none; } }
  @media print {
    .deck { height: auto; overflow: visible; } .slide { display: block !important; position: static; break-after: page; animation: none; } .deck-bar { display: none !important; }
  }
"""

DOC_JS = """
(function () {
  const root = document.documentElement;
  document.getElementById('rp-theme').addEventListener('click', (e) => {
    const next = root.dataset.theme === 'dark' ? 'light' : 'dark';
    root.dataset.theme = next;
    e.currentTarget.textContent = next === 'dark' ? '라이트' : '다크';
  });
  const bar = document.getElementById('report-progress');
  const upd = () => { const h = document.documentElement.scrollHeight - innerHeight; bar.style.width = (h > 0 ? Math.min(100, scrollY / h * 100) : 0) + '%'; };
  addEventListener('scroll', upd, { passive: true });
  rpInit(document.getElementById('report-view'));
  upd();
})();
"""

DECK_JS = """
(function () {
  const root = document.documentElement;
  const slides = [...document.querySelectorAll('.slide')];
  const prog = document.getElementById('dprog'), count = document.getElementById('dcount'), secLabel = document.getElementById('dsec');
  let cur = 0;
  function go(n, back) {
    n = Math.max(0, Math.min(slides.length - 1, n));
    slides[cur].classList.remove('on', 'back');
    cur = n;
    slides[cur].classList.toggle('back', !!back);
    slides[cur].classList.add('on');
    slides[cur].scrollTop = 0;
    prog.style.width = ((cur + 1) / slides.length * 100) + '%';
    count.textContent = (cur + 1) + ' / ' + slides.length;
    secLabel.textContent = slides[cur].dataset.label || '';
    history.replaceState(null, '', '#' + (cur + 1));
  }
  const next = () => go(cur + 1, false), prev = () => go(cur - 1, true);
  document.getElementById('dnext').addEventListener('click', next);
  document.getElementById('dprev').addEventListener('click', prev);
  document.getElementById('dnotes').addEventListener('click', () => document.body.classList.toggle('show-notes'));
  document.getElementById('rp-theme').addEventListener('click', (e) => {
    const nx = root.dataset.theme === 'dark' ? 'light' : 'dark';
    root.dataset.theme = nx; e.currentTarget.textContent = nx === 'dark' ? '라이트' : '다크';
  });
  document.addEventListener('keydown', (e) => {
    if (e.key === 'ArrowRight' || e.key === ' ' || e.key === 'PageDown') { e.preventDefault(); next(); }
    else if (e.key === 'ArrowLeft' || e.key === 'PageUp') { e.preventDefault(); prev(); }
    else if (e.key === 'Home') go(0, true); else if (e.key === 'End') go(slides.length - 1, false);
    else if (e.key.toLowerCase() === 'n') document.body.classList.toggle('show-notes');
  });
  let x0 = null;
  document.addEventListener('touchstart', (e) => { x0 = e.touches[0].clientX; }, { passive: true });
  document.addEventListener('touchend', (e) => { if (x0 === null) return; const dx = e.changedTouches[0].clientX - x0; if (Math.abs(dx) > 60) (dx < 0 ? next : prev)(); x0 = null; });
  rpInit(document.getElementById('deck'));
  const h = parseInt(location.hash.slice(1), 10);
  go(Number.isFinite(h) ? h - 1 : 0, false);
})();
"""


def _hud(report: dict[str, Any], nav_html: str = "", right: str = "") -> str:
    meta = report.get("meta", {})
    style = "" if nav_html else ' style="grid-template-columns:minmax(0,1fr) auto"'
    return (
        f'<header class="rp-hud"{style}><div class="hud-l">'
        f'<span class="st">{_e(meta.get("status", ""))}</span><span class="ttl">{_e(meta.get("title", "Report"))}</span></div>'
        f'{nav_html}<div>{right}<button class="rp-btn" id="rp-theme" type="button">다크</button></div>'
        '<div class="report-progress" id="report-progress"></div></header>'
    )


def render_document(report: dict[str, Any], theme: str = "light") -> str:
    meta = report.get("meta", {})
    title = _e(meta.get("title", "Report"))
    return (
        f'<!DOCTYPE html>\n<html lang="ko" data-theme="{_e(theme)}">\n<head>\n<meta charset="UTF-8">\n'
        '<meta name="viewport" content="width=device-width, initial-scale=1.0">\n'
        f"<title>{title} — Report</title>\n<style>\n{TOKENS_CSS}\n{DOC_CSS}\n{ARTICLE_CSS}\n</style>\n</head>\n<body>\n"
        f'{_hud(report, render_nav(report))}\n'
        f'<main class="rp-doc" id="report-view">{render_article(report)}</main>\n'
        f"<script>\n{REPORT_JS}\n{DOC_JS}\n</script>\n</body>\n</html>\n"
    )


TALK_PRIORITY = ("compare-bars", "flow", "dag", "paired-bars", "donuts", "states", "journey", "features", "compare-ba", "event-timeline", "signal-flow", "timeline-ba", "people")


def build_slides(report: dict[str, Any], profile: str = "full") -> list[dict[str, str]]:
    global HTML_FLOWS
    prev, HTML_FLOWS = HTML_FLOWS, True  # decks use the same graph language as the reading report and the blog
    try:
        return _build_slides(report, profile)
    finally:
        HTML_FLOWS = prev


def _build_slides(report: dict[str, Any], profile: str = "full") -> list[dict[str, str]]:
    """Turn the same report.json into presentation slides: title, per-section opener, one slide per visual block, closing."""
    meta = report.get("meta", {})
    secs = _sections(report)
    total = len(secs)
    slides: list[dict[str, str]] = []
    meta_line = " · ".join(x for x in [meta.get("path"), meta.get("source"), meta.get("status")] if x)
    kpi = _b_kpi_band({"items": report["kpis"], "title": report.get("kpiTitle", "핵심 지표")}) if report.get("kpis") else ""
    slides.append({
        "label": "표지",
        "html": (f'<div class="rp-hero deck-title">'
                 f'<h1 class="rv">{_e(meta.get("title", ""))}</h1><p class="rp-sub rv">{_e(meta.get("subtitle", ""))}</p><p class="rp-meta rv">{_e(meta_line)}</p>{kpi}</div>'),
        "notes": _story_html(report.get("intro"), "intro"),
    })
    for i, sec in enumerate(secs, 1):
        label = f"{i:02d} · {sec.get('nav') or sec['title']}"
        head = f'<header class="sec-head rv"><span class="sec-no" aria-hidden="true"><b>{i:02d}</b><i>/{total:02d}</i></span><h2>{_e(sec["title"])}</h2></header>'
        notes = _story_html(sec.get("story"))
        tk = sec.get("takeaway")
        key = _key(_rich(tk.get("msg", "")), [_stat(x.get("value"), x.get("label", ""), x.get("unit", ""), x.get("decimals")) for x in tk.get("stats", [])]) if tk else ""
        pulls = [it["pull"] for it in (sec.get("story") or []) if isinstance(it, dict) and it.get("pull")]
        first = next((x for x in (sec.get("story") or []) if isinstance(x, str)), "")
        lead = re.split(r"(?<=[.!?다요])\s", first.strip(), maxsplit=1)[0] if first else ""
        pull = (f'<div class="story rv"><blockquote class="pq">{_rich(pulls[0])}</blockquote></div>' if pulls
                else (f'<p class="rp-lead rv" style="font-size:22px;margin-top:22px;max-width:960px">{_rich(lead)}</p>' if lead else ""))
        slides.append({"label": label, "html": f"<div>{head}{key}{pull}</div>", "notes": notes})
        pending = ""
        blocks = sec.get("blocks", [])
        if profile == "talk":
            # one headline visual per section (tables, lists and detail live in the speaker notes); statements/progress ride along
            vis = next((b for t in TALK_PRIORITY for b in blocks if b.get("type") == t), None)
            blocks = ([vis] if vis else []) + [b for b in blocks if b.get("type") in ("statement", "progress")]
        for b in blocks:
            if b.get("type") == "heading":
                pending = b.get("text", "")
                continue
            if b.get("type") == "statement" and slides and slides[-1]["label"] == label and len(slides) > 1:
                slides[-1]["html"] += render_block(b)
                continue
            if b.get("type") == "progress" and slides and slides[-1]["label"] == label and len(slides) > 1:
                slides[-1]["html"] += render_block(b)
                continue
            cap = f'<p class="cap rv">{_e(pending)}</p>' if pending else ""
            pending = ""
            body_html = _b_features_compact(b) if (profile == "talk" and b.get("type") == "features") else render_block(b)
            slides.append({"label": label, "html": f"<div>{head}{cap}{body_html}</div>", "notes": notes})
    slides.append({"label": "마무리", "html": f'<div>{_story_html(report.get("outro"), "outro")}<div class="rp-foot rv"><b>출처</b> {_e(meta.get("source", ""))}</div></div>', "notes": ""})
    return slides


def render_deck_document(report: dict[str, Any], theme: str = "light", profile: str = "full") -> str:
    meta = report.get("meta", {})
    title = _e(meta.get("title", "Report"))
    sl = build_slides(report, profile)
    body = "".join(
        f'<section class="slide" data-label="{_e(s["label"])}"><article class="rp">{s["html"]}</article>' + (f'<aside class="notes rp"><b style="font-size:14px;color:var(--accent)">발표자 노트 (N)</b>{s["notes"]}</aside>' if s["notes"] else "") + "</section>"
        for s in sl
    )
    bar = ('<footer class="deck-bar"><button class="rp-btn" id="dprev" type="button">← 이전</button>'
           '<div style="display:flex;align-items:center;gap:14px;min-width:0"><div class="deck-prog" style="flex:1"><b id="dprog"></b></div><span class="dsec" id="dsec"></span></div>'
           '<span class="dcount" id="dcount">1</span><button class="rp-btn" id="dnotes" type="button">노트 (N)</button><button class="rp-btn nx" id="dnext" type="button">다음 →</button></footer>')
    return (
        f'<!DOCTYPE html>\n<html lang="ko" data-theme="{_e(theme)}">\n<head>\n<meta charset="UTF-8">\n'
        '<meta name="viewport" content="width=device-width, initial-scale=1.0">\n'
        f"<title>{title} — Deck</title>\n<style>\n{TOKENS_CSS}\n{DOC_CSS}\n{ARTICLE_CSS}\n</style>\n</head>\n<body>\n"
        f'{_hud(report)}\n<main class="deck rp-doc" id="deck">{body}</main>\n{bar}\n'
        f"<script>\n{REPORT_JS}\n{DECK_JS}\n</script>\n</body>\n</html>\n"
    )


def find_small_fonts(text: str, floor: float = MIN_FONT_PX) -> list[str]:
    bad = []
    for m in FONT_SIZE_RX.finditer(text):
        val, unit = float(m.group(1)), (m.group(2) or "px").lower()
        if (val * 16 if unit in ("rem", "em") else val) < floor:
            bad.append(m.group(0).strip())
    return bad
