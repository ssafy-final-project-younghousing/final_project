"""Interactive table-first ERD visualizer for report-builder, PRD HTML, and standalone site embeds.

Unified MIT-clean engine combining:
- D2 sql_table 90-degree orthogonal column-port routing & diverse soft module backdrops
- drawDB / ChartDB dot-grid 2D pan/zoom canvas, draggable cards with auto-expanding domain boxes, and search
- Liam ERD click-to-focus relationship jump navigation and Crow's Foot optional-circle markers (||, o|, |<, o<)
- Built-in client-side Export (SVG, PNG 2x, Mermaid, DBML, SQL DDL, Standalone Embed HTML)
- Editorial Blue (#0071e3) & Soft Rose-Pink (#c2417a) restrained palette (no neon, no thick top borders).
"""
from __future__ import annotations

from html import escape
import json
import re
from typing import Any

DOMAIN_TONE_CYCLE = ("slate", "sky", "blue", "pink", "indigo")

CSS = r'''
:is(.rp,.rpb,.erd-standalone) .erd-wrap{margin:28px 0 32px;--erd-blue:#0071e3;--erd-deep:#1d4ed8;--erd-soft:#eff6ff;--erd-mist:#f6faff;--erd-ring:#cfe2ff;--erd-pink:#c2417a;--erd-pink-soft:#fdf2f7;--erd-pink-ring:#ecc8da;--erd-ink:#0f172a;--erd-muted:#475569;--erd-line:#dce4ef;--erd-card:#ffffff;color:var(--erd-ink)}
:is(.rp,.rpb,.erd-standalone) .erd-wrap.is-fs{position:fixed;inset:0;z-index:9999;margin:0;padding:16px 20px;background:var(--erd-card);display:flex;flex-direction:column;overflow:hidden}
:is(.rp,.rpb,.erd-standalone) .erd-wrap.is-fs .erd-stage{flex:1 1 auto;height:auto;min-height:0}
:is(.rp,.rpb,.erd-standalone) .erd-wrap.is-fs .erd-head{display:none}
:is(.rp,.rpb,.erd-standalone) .erd-wrap.is-fs .erd-inspector{margin-top:10px;max-height:130px;overflow:auto}
:is(.rp,.rpb,.erd-standalone) .erd-head{margin-bottom:14px}
:is(.rp,.rpb,.erd-standalone) .erd-title{margin:0;font-size:20px;font-weight:700;letter-spacing:-0.02em;color:var(--erd-ink);line-height:1.35}
:is(.rp,.rpb,.erd-standalone) .erd-sub{margin:4px 0 0;font-size:14.5px;color:var(--erd-muted);line-height:1.6}
:is(.rp,.rpb,.erd-standalone) .erd-toolbar{display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:8px 12px;margin-bottom:10px}
:is(.rp,.rpb,.erd-standalone) .erd-tool-group{display:flex;flex-wrap:wrap;align-items:center;gap:6px}
:is(.rp,.rpb,.erd-standalone) .erd-seg{display:inline-flex;background:var(--erd-mist);border:0.8px solid var(--erd-ring);border-radius:10px;padding:3px;gap:2px}
:is(.rp,.rpb,.erd-standalone) .erd-seg button{appearance:none;border:0;background:transparent;color:var(--erd-muted);font:inherit;font-size:13.5px;font-weight:500;padding:5px 12px;border-radius:7px;cursor:pointer}
:is(.rp,.rpb,.erd-standalone) .erd-seg button[aria-pressed="true"]{background:var(--erd-blue);color:#ffffff;font-weight:600}
:is(.rp,.rpb,.erd-standalone) .erd-chip{appearance:none;border:0.8px solid var(--erd-line);background:var(--erd-card);color:var(--erd-muted);font:inherit;font-size:13px;font-weight:500;padding:5px 11px;border-radius:999px;cursor:pointer;transition:background .15s ease,border-color .15s ease,color .15s ease}
:is(.rp,.rpb,.erd-standalone) .erd-chip:hover{border-color:var(--erd-ring);color:var(--erd-deep);background:var(--erd-mist)}
:is(.rp,.rpb,.erd-standalone) .erd-chip[aria-pressed="true"]{background:var(--erd-soft);color:var(--erd-deep);border-color:var(--erd-ring);font-weight:600}
:is(.rp,.rpb,.erd-standalone) .erd-search{border:0.8px solid var(--erd-line);background:var(--erd-card);color:var(--erd-ink);font:inherit;font-size:13px;padding:5px 11px;border-radius:999px;width:185px;outline:none}
:is(.rp,.rpb,.erd-standalone) .erd-search:focus{border-color:var(--erd-blue);box-shadow:0 0 0 2px var(--erd-soft)}
:is(.rp,.rpb,.erd-standalone) .erd-export-wrap{position:relative;display:inline-flex}
:is(.rp,.rpb,.erd-standalone) .erd-export-menu{position:absolute;right:0;top:calc(100% + 6px);min-width:190px;background:var(--erd-card);border:0.84px solid var(--erd-line);border-radius:12px;box-shadow:0 12px 30px rgba(15,23,42,0.12);padding:6px;display:flex;flex-direction:column;gap:2px;z-index:20}
:is(.rp,.rpb,.erd-standalone) .erd-export-menu[hidden]{display:none}
:is(.rp,.rpb,.erd-standalone) .erd-export-menu button{appearance:none;border:0;background:transparent;color:var(--erd-ink);font:inherit;font-size:13px;font-weight:500;padding:7px 10px;border-radius:8px;text-align:left;cursor:pointer;display:flex;justify-content:space-between;align-items:center}
:is(.rp,.rpb,.erd-standalone) .erd-export-menu button:hover{background:var(--erd-soft);color:var(--erd-deep)}
:is(.rp,.rpb,.erd-standalone) .erd-stage{position:relative;width:100%;height:560px;min-height:420px;background-color:#fafcff;background-image:radial-gradient(#cbd5e1 1px,transparent 1px);background-size:20px 20px;border:0.84px solid var(--erd-line);border-radius:16px;overflow:hidden;cursor:default;touch-action:none}
:is(.rp,.rpb,.erd-standalone) .erd-stage[data-tool="hand"]{cursor:grab}
:is(.rp,.rpb,.erd-standalone) .erd-stage[data-tool="hand"]:active{cursor:grabbing}
:is(.rp,.rpb,.erd-standalone) .erd-stage[data-tool="hand"] .erd-table,:is(.rp,.rpb,.erd-standalone) .erd-stage[data-tool="hand"] .erd-domain-title{cursor:grab}
:is(.rp,.rpb,.erd-standalone) .erd-world{position:absolute;left:0;top:0;transform-origin:0 0}
:is(.rp,.rpb,.erd-standalone) .erd-svg{position:absolute;left:0;top:0;pointer-events:none;z-index:2;overflow:visible}
:is(.rp,.rpb,.erd-standalone) .erd-domains-layer{position:absolute;left:0;top:0;z-index:1}
:is(.rp,.rpb,.erd-standalone) .erd-tables-layer{position:absolute;left:0;top:0;z-index:3}
:is(.rp,.rpb,.erd-standalone) .erd-tool-hud{position:absolute;left:12px;bottom:12px;z-index:10;display:inline-flex;align-items:center;gap:4px;background:rgba(255,255,255,0.94);backdrop-filter:blur(6px);border:0.8px solid var(--erd-line);border-radius:10px;padding:4px;box-shadow:0 4px 12px rgba(15,23,42,0.06)}
:is(.rp,.rpb,.erd-standalone) .erd-tool-hud button{appearance:none;border:0;background:transparent;color:var(--erd-muted);font:inherit;font-size:13px;font-weight:600;padding:5px 10px;border-radius:7px;cursor:pointer;display:inline-flex;align-items:center;gap:5px;transition:background .15s ease,color .15s ease}
:is(.rp,.rpb,.erd-standalone) .erd-tool-hud button:hover{background:var(--erd-mist);color:var(--erd-deep)}
:is(.rp,.rpb,.erd-standalone) .erd-tool-hud button[aria-pressed="true"]{background:var(--erd-blue);color:#ffffff}
:is(.rp,.rpb,.erd-standalone) .erd-tool-hud svg{width:15px;height:15px;flex-shrink:0}
:is(.rp,.rpb,.erd-standalone) .erd-zoom-hud{position:absolute;right:12px;bottom:12px;z-index:10;display:inline-flex;align-items:center;gap:4px;background:rgba(255,255,255,0.92);backdrop-filter:blur(6px);border:0.8px solid var(--erd-line);border-radius:10px;padding:4px 6px;box-shadow:0 4px 12px rgba(15,23,42,0.06)}
:is(.rp,.rpb,.erd-standalone) .erd-zoom-hud button{appearance:none;border:0;background:transparent;color:var(--erd-ink);font:inherit;font-size:13px;font-weight:600;padding:4px 8px;border-radius:6px;cursor:pointer}
:is(.rp,.rpb,.erd-standalone) .erd-zoom-hud button:hover{background:var(--erd-soft);color:var(--erd-deep)}
:is(.rp,.rpb,.erd-standalone) .erd-zoom-pct{font-size:13px;font-family:ui-monospace,SFMono-Regular,Menlo,monospace;color:var(--erd-muted);padding:0 4px;min-width:46px;text-align:center}
:is(.rp,.rpb,.erd-standalone) .erd-domain-box{position:absolute;border-radius:16px;border:0.9px dashed #c2daf9;background:rgba(243,248,255,0.88);transition:opacity .18s ease}
:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="blue"]{background:rgba(243,248,255,0.90);border-color:#c2daf9}
:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="pink"],:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="rose"]{background:rgba(253,245,249,0.92);border-color:#ecc8da}
:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="sky"],:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="mint"]{background:rgba(241,250,255,0.92);border-color:#bae0f5}
:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="slate"]{background:rgba(246,248,252,0.92);border-color:#d2dce8}
:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="indigo"]{background:rgba(246,245,255,0.92);border-color:#d6d2f8}
:is(.rp,.rpb,.erd-standalone) .erd-domain-box[hidden]{display:none}
:is(.rp,.rpb,.erd-standalone) .erd-domain-title{padding:10px 14px 8px;font-size:13.5px;font-weight:700;color:var(--erd-deep);letter-spacing:-0.01em;display:flex;align-items:center;justify-content:space-between;gap:8px;white-space:nowrap;cursor:grab;user-select:none}
:is(.rp,.rpb,.erd-standalone) .erd-domain-title:active{cursor:grabbing}
:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="pink"] .erd-domain-title,:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="rose"] .erd-domain-title{color:#a83268}
:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="sky"] .erd-domain-title,:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="mint"] .erd-domain-title{color:#0369a1}
:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="slate"] .erd-domain-title{color:#334155}
:is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="indigo"] .erd-domain-title{color:#4338ca}
:is(.rp,.rpb,.erd-standalone) .erd-table{position:absolute;min-width:292px;width:max-content;max-width:380px;background:var(--erd-card);border:0.84px solid #cfdbe9;border-radius:12px;overflow:hidden;box-shadow:0 2px 10px rgba(15,23,42,0.045);cursor:grab;user-select:none;transition:border-color .16s ease,box-shadow .16s ease,opacity .18s ease}
:is(.rp,.rpb,.erd-standalone) .erd-table:active{cursor:grabbing}
:is(.rp,.rpb,.erd-standalone) .erd-table:hover{border-color:#93c5fd;box-shadow:0 6px 18px rgba(0,113,227,0.08)}
:is(.rp,.rpb,.erd-standalone) .erd-table.is-selected{border-color:var(--erd-blue);box-shadow:0 0 0 2.5px rgba(0,113,227,0.18),0 8px 22px rgba(0,113,227,0.12)}
:is(.rp,.rpb,.erd-standalone) .erd-table.is-related{border-color:#60a5fa;box-shadow:0 4px 14px rgba(0,113,227,0.08)}
:is(.rp,.rpb,.erd-standalone) .erd-table.is-dim{opacity:0.25}
:is(.rp,.rpb,.erd-standalone) .erd-table[hidden]{display:none}
:is(.rp,.rpb,.erd-standalone) .erd-t-head{background:#f8fbff;border-bottom:0.8px solid #e4ecf6;padding:9px 11px;display:flex;align-items:center;justify-content:space-between;gap:6px;flex-wrap:wrap}
:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="pink"] .erd-t-head,:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="rose"] .erd-t-head{background:#fdf7fa;border-bottom-color:#f2dbe6}
:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="slate"] .erd-t-head{background:#f8fafc;border-bottom-color:#e5eaf1}
:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="sky"] .erd-t-head,:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="mint"] .erd-t-head{background:#f4fbff;border-bottom-color:#dcf0fa}
:is(.rp,.rpb,.erd-standalone) .erd-t-title{display:inline-flex;align-items:center;gap:7px}
:is(.rp,.rpb,.erd-standalone) .erd-t-dot{width:8px;height:8px;border-radius:50%;background:var(--erd-blue);flex-shrink:0}
:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="pink"] .erd-t-dot,:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="rose"] .erd-t-dot{background:var(--erd-pink)}
:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="sky"] .erd-t-dot,:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="mint"] .erd-t-dot{background:#0284c7}
:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="slate"] .erd-t-dot{background:#64748b}
:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="indigo"] .erd-t-dot{background:#4f46e5}
:is(.rp,.rpb,.erd-standalone) .erd-t-name{font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:14.5px;font-weight:700;color:#0f172a;letter-spacing:-0.01em}
:is(.rp,.rpb,.erd-standalone) .erd-t-badge{font-size:13px;font-weight:600;color:var(--erd-deep)}
:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="pink"] .erd-t-badge,:is(.rp,.rpb,.erd-standalone) .erd-table[data-tone="rose"] .erd-t-badge{color:#a83268}
:is(.rp,.rpb,.erd-standalone) .erd-col-table{width:100%;border-collapse:collapse;table-layout:auto}
:is(.rp,.rpb,.erd-standalone) .erd-col-table tr{border-bottom:0.7px solid #eef2f7;transition:background .14s ease}
:is(.rp,.rpb,.erd-standalone) .erd-col-table tr:last-child{border-bottom:0}
:is(.rp,.rpb,.erd-standalone) .erd-col-table tr.is-col-hi{background:var(--erd-soft)}
:is(.rp,.rpb,.erd-standalone) .erd-col-table tr.is-col-pink{background:var(--erd-pink-soft)}
:is(.rp,.rpb,.erd-standalone) .erd-wrap[data-mode="core"] .erd-col-table tr[data-core="false"]{display:none}
:is(.rp,.rpb,.erd-standalone) .erd-col-table td{padding:6px 10px;font-size:13.5px;vertical-align:middle;line-height:1.4;white-space:nowrap}
:is(.rp,.rpb,.erd-standalone) .erd-c-keys{width:1%;padding-right:4px}
:is(.rp,.rpb,.erd-standalone) .erd-c-name{font-family:ui-monospace,SFMono-Regular,Menlo,monospace;color:#0f172a;font-weight:500;padding-right:16px}
:is(.rp,.rpb,.erd-standalone) .erd-c-name.is-key{font-weight:700}
:is(.rp,.rpb,.erd-standalone) .erd-c-type{width:1%;text-align:right;font-family:ui-monospace,SFMono-Regular,Menlo,monospace;color:#334155;font-variant-numeric:tabular-nums}
:is(.rp,.rpb,.erd-standalone) .erd-k{display:inline-block;font-size:13px;font-weight:700;line-height:1.1;padding:1px 4px;border-radius:4px;margin-right:2px;font-family:ui-monospace,SFMono-Regular,Menlo,monospace}
:is(.rp,.rpb,.erd-standalone) .erd-k-pk{background:#dbeafe;color:#1d4ed8}
:is(.rp,.rpb,.erd-standalone) .erd-k-fk{background:#fce7f3;color:#be185d}
:is(.rp,.rpb,.erd-standalone) .erd-k-uk{background:#e0f2fe;color:#0369a1}
:is(.rp,.rpb,.erd-standalone) .erd-k-ix{background:#f1f5f9;color:#475569}
:is(.rp,.rpb,.erd-standalone) .erd-nn{font-size:13px;color:#94a3b8;margin-left:3px;font-family:inherit}
:is(.rp,.rpb,.erd-standalone) .erd-t-cons{padding:7px 9px;background:#fafcff;border-top:0.7px solid #e2eaf4;display:flex;flex-wrap:wrap;gap:4px}
:is(.rp,.rpb,.erd-standalone) .erd-wrap[data-mode="core"] .erd-t-cons{display:none}
:is(.rp,.rpb,.erd-standalone) .erd-con-chip{font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:13px;color:var(--erd-deep);background:var(--erd-soft);border:0.7px solid var(--erd-ring);border-radius:6px;padding:1px 6px}
:is(.rp,.rpb,.erd-standalone) .erd-legend{display:flex;flex-wrap:wrap;align-items:center;gap:10px 18px;margin-top:12px;font-size:13.5px;color:var(--erd-muted)}
:is(.rp,.rpb,.erd-standalone) .erd-leg-item{display:inline-flex;align-items:center;gap:6px}
:is(.rp,.rpb,.erd-standalone) .erd-leg-line{width:26px;height:0;border-top:2px solid #0071e3;display:inline-block}
:is(.rp,.rpb,.erd-standalone) .erd-leg-line.composite{border-top:2px dashed #c2417a}
:is(.rp,.rpb,.erd-standalone) .erd-leg-line.logical{border-top:2px dotted #94a3b8}
:is(.rp,.rpb,.erd-standalone) .erd-inspector{margin-top:14px;background:var(--erd-mist);border:0.8px solid var(--erd-ring);border-radius:14px;padding:14px 16px;display:flex;flex-direction:column;gap:9px}
:is(.rp,.rpb,.erd-standalone) .erd-ins-head{display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:8px}
:is(.rp,.rpb,.erd-standalone) .erd-ins-title{font-size:15.5px;font-weight:700;color:var(--erd-ink);font-family:ui-monospace,SFMono-Regular,Menlo,monospace}
:is(.rp,.rpb,.erd-standalone) .erd-ins-desc{margin:0;font-size:14px;color:var(--erd-muted);line-height:1.55}
:is(.rp,.rpb,.erd-standalone) .erd-ins-rels{display:flex;flex-wrap:wrap;gap:7px}
:is(.rp,.rpb,.erd-standalone) .erd-jump{appearance:none;font:inherit;font-size:13px;color:var(--erd-ink);background:var(--erd-card);border:0.8px solid var(--erd-ring);border-radius:9px;padding:5px 11px;cursor:pointer;display:inline-flex;align-items:center;gap:5px;transition:background .15s ease,border-color .15s ease}
:is(.rp,.rpb,.erd-standalone) .erd-jump:hover{background:var(--erd-soft);border-color:var(--erd-blue);color:var(--erd-deep)}
:is(.rp,.rpb,.erd-standalone) .erd-jump strong{color:var(--erd-deep);font-family:ui-monospace,SFMono-Regular,Menlo,monospace}
:is(.rp,.rpb,.erd-standalone) .erd-jump[data-kind="composite-fk"] strong{color:var(--erd-pink)}
:is(.rp,.rpb,.erd-standalone) .erd-edge{fill:none;transition:stroke .16s ease,stroke-width .16s ease,opacity .16s ease}
:is(.rp,.rpb,.erd-standalone) .erd-edge.is-dim{opacity:0.15}
:is(.rp,.rpb,.erd-standalone) .erd-edge.is-active{stroke-width:2.3!important;opacity:1!important}
:is(.rp,.rpb,.erd-standalone) .erd-edge-label{font-size:13px;font-weight:600;fill:#334155;font-family:ui-monospace,SFMono-Regular,Menlo,monospace}
:is(.rp,.rpb,.erd-standalone) .erd-edge-pill{fill:#ffffff;stroke:#cbd5e1;stroke-width:0.8}
:is(.rp,.rpb,.erd-standalone) .erd-particle{pointer-events:none}
[data-theme="dark"] :is(.rp,.rpb,.erd-standalone) .erd-wrap{--erd-blue:#3b9eff;--erd-deep:#93c5fd;--erd-soft:#172554;--erd-mist:#111928;--erd-ring:#1e3a5f;--erd-pink:#e879a9;--erd-pink-soft:#3b1829;--erd-pink-ring:#6e2849;--erd-ink:#f1f5f9;--erd-muted:#94a3b8;--erd-line:#273244;--erd-card:#141821}
[data-theme="dark"] :is(.rp,.rpb,.erd-standalone) .erd-stage{background-color:#0f141d;background-image:radial-gradient(#263245 1px,transparent 1px)}
[data-theme="dark"] :is(.rp,.rpb,.erd-standalone) .erd-domain-box{background:rgba(20,29,44,0.88);border-color:#263854}
[data-theme="dark"] :is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="pink"],[data-theme="dark"] :is(.rp,.rpb,.erd-standalone) .erd-domain-box[data-tone="rose"]{background:rgba(38,20,32,0.86);border-color:#592a43}
[data-theme="dark"] :is(.rp,.rpb,.erd-standalone) .erd-t-head{background:#182234;border-bottom-color:#26354d}
[data-theme="dark"] :is(.rp,.rpb,.erd-standalone) .erd-t-cons{background:#111722;border-top-color:#222c3d}
[data-theme="dark"] :is(.rp,.rpb,.erd-standalone) .erd-zoom-hud,[data-theme="dark"] :is(.rp,.rpb,.erd-standalone) .erd-tool-hud{background:rgba(20,24,33,0.92)}
[data-theme="dark"] :is(.rp,.rpb,.erd-standalone) .erd-edge-pill{fill:#141821;stroke:#334155}
[data-theme="dark"] :is(.rp,.rpb,.erd-standalone) .erd-edge-label{fill:#cbd5e1}
@media (prefers-reduced-motion:reduce){:is(.rp,.rpb,.erd-standalone) .erd-particle{display:none!important}:is(.rp,.rpb,.erd-standalone) .erd-wrap *{transition:none!important}}
@media print{:is(.rp,.rpb,.erd-standalone) .erd-toolbar,:is(.rp,.rpb,.erd-standalone) .erd-zoom-hud,:is(.rp,.rpb,.erd-standalone) .erd-tool-hud,:is(.rp,.rpb,.erd-standalone) .erd-particle{display:none!important}:is(.rp,.rpb,.erd-standalone) .erd-stage{height:auto;overflow:visible}:is(.rp,.rpb,.erd-standalone) .erd-wrap[data-mode="core"] .erd-col-table tr[data-core="false"]{display:table-row}:is(.rp,.rpb,.erd-standalone) .erd-wrap[data-mode="core"] .erd-t-cons{display:flex}}
'''

JS = r'''
function rpInitErds(view){
  if(!view)return;
  view.querySelectorAll('[data-erd-wrap]').forEach(root=>{
    if(root.dataset.erdReady)return;
    root.dataset.erdReady='1';
    const stage=root.querySelector('[data-erd-stage]');
    const world=root.querySelector('[data-erd-world]');
    const svg=root.querySelector('[data-erd-svg]');
    const inspector=root.querySelector('[data-erd-inspector]');
    const schema=JSON.parse(root.dataset.erdSchema||'{}');
    const rels=schema.relations||[];
    const tablesList=schema.tables||[];
    const domainsList=schema.domains||[];
    const tablesMeta={};
    tablesList.forEach(t=>{tablesMeta[t.id||t.name]=t;});
    const tableEls=[...root.querySelectorAll('[data-erd-table]')];
    const domainEls=[...root.querySelectorAll('[data-erd-domain-box]')];
    const modeBtns=[...root.querySelectorAll('[data-erd-mode]')];
    const domainBtns=[...root.querySelectorAll('[data-erd-domain-filter]')];
    const resetBtn=root.querySelector('[data-erd-reset]');
    const fsBtn=root.querySelector('[data-erd-fullscreen]');
    const newTabBtn=root.querySelector('[data-erd-newtab]');
    const searchInput=root.querySelector('[data-erd-search]');
    const zoomPct=root.querySelector('[data-erd-zoom-pct]');
    const exportBtn=root.querySelector('[data-erd-export-toggle]');
    const exportMenu=root.querySelector('[data-erd-export-menu]');
    const reduced=matchMedia('(prefers-reduced-motion: reduce)').matches;
    const esc=s=>String(s||'').replace(/[&<>"']/g,m=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[m]));
    const uid=root.id||'erd';
    let lockedId=null,hoverId=null,domainFilter='all',searchQ='',toolMode='select';
    let scale=1,panX=16,panY=16;
    const pos={};
    const initPos={};
    const toolBtns=[...root.querySelectorAll('[data-erd-tool]')];
    const setTool=m=>{
      toolMode=m==='hand'?'hand':'select';
      if(stage)stage.dataset.tool=toolMode;
      toolBtns.forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.erdTool===toolMode)));
    };
    toolBtns.forEach(b=>b.addEventListener('click',()=>setTool(b.dataset.erdTool)));

    const applyTransform=()=>{
      if(world){
        const tx=Math.round(panX),ty=Math.round(panY);
        world.style.transform=Math.abs(scale-1)<0.01?`translate(${tx}px,${ty}px)`:`translate(${tx}px,${ty}px) scale(${scale.toFixed(3)})`;
      }
      if(zoomPct)zoomPct.textContent=Math.round(scale*100)+'%';
    };

    const computeInitialLayout=()=>{
      const padX=22,padTop=44,padBot=20,gapX=54,gapY=48,domGap=54;
      let cursorX=18,cursorY=18,rowMaxH=0,colCount=0;
      const maxDomCols=domainsList.length>=3?2:Math.max(1,domainsList.length);
      domainsList.forEach(d=>{
        const members=tableEls.filter(el=>el.dataset.erdDomain===d.id);
        if(!members.length)return;
        const innerCols=members.length>=3?2:1;
        const cardW=Math.max(296,...members.map(el=>el.offsetWidth||296));
        const colY=new Array(innerCols).fill(cursorY+padTop);
        members.forEach((el,i)=>{
          const c=i%innerCols;
          const x=cursorX+padX+c*(cardW+gapX);
          const y=colY[c];
          const tid=el.dataset.erdTable;
          pos[tid]={x,y};
          initPos[tid]={x,y};
          el.style.left=x+'px';
          el.style.top=y+'px';
          colY[c]+=Math.max(118,el.offsetHeight)+gapY;
        });
        const domW=padX*2+innerCols*cardW+(innerCols-1)*gapX;
        const domH=Math.max(...colY)-cursorY-gapY+padBot;
        rowMaxH=Math.max(rowMaxH,domH);
        colCount++;
        if(colCount>=maxDomCols){
          colCount=0;cursorX=18;cursorY+=rowMaxH+domGap;rowMaxH=0;
        }else{
          cursorX+=domW+domGap;
        }
      });
    };

    const updateDomainBoxes=()=>{
      const padX=18,padTop=42,padBot=18;
      let maxRight=900,maxBottom=520;
      domainEls.forEach(box=>{
        const did=box.dataset.erdDomainBox;
        const members=tableEls.filter(el=>!el.hidden&&el.dataset.erdDomain===did);
        if(!members.length){box.hidden=true;return;}
        box.hidden=false;
        let minX=Infinity,minY=Infinity,maxX=-Infinity,maxY=-Infinity;
        members.forEach(el=>{
          const p=pos[el.dataset.erdTable]||{x:0,y:0};
          const w=el.offsetWidth||254,h=el.offsetHeight||120;
          minX=Math.min(minX,p.x);minY=Math.min(minY,p.y);
          maxX=Math.max(maxX,p.x+w);maxY=Math.max(maxY,p.y+h);
        });
        const bx=minX-padX,by=minY-padTop,bw=(maxX-minX)+padX*2,bh=(maxY-minY)+padTop+padBot;
        box.style.left=bx.toFixed(1)+'px';
        box.style.top=by.toFixed(1)+'px';
        box.style.width=bw.toFixed(1)+'px';
        box.style.height=bh.toFixed(1)+'px';
        maxRight=Math.max(maxRight,bx+bw+60);
        maxBottom=Math.max(maxBottom,by+bh+60);
      });
      if(svg){
        svg.setAttribute('width',String(Math.ceil(maxRight)));
        svg.setAttribute('height',String(Math.ceil(maxBottom)));
        svg.setAttribute('viewBox',`0 0 ${Math.ceil(maxRight)} ${Math.ceil(maxBottom)}`);
      }
      return {w:maxRight,h:maxBottom};
    };

    const fitToView=(allowShrink=true)=>{
      if(!stage)return;
      const b=updateDomainBoxes();
      let minX=Infinity,minY=Infinity,maxX=-Infinity,maxY=-Infinity;
      domainEls.forEach(box=>{
        if(box.hidden)return;
        const x=parseFloat(box.style.left)||0,y=parseFloat(box.style.top)||0;
        const w=parseFloat(box.style.width)||0,h=parseFloat(box.style.height)||0;
        minX=Math.min(minX,x);minY=Math.min(minY,y);maxX=Math.max(maxX,x+w);maxY=Math.max(maxY,y+h);
      });
      if(!isFinite(minX))return;
      const cw=maxX-minX,ch=maxY-minY;
      const sw=stage.clientWidth||800,sh=stage.clientHeight||540;
      if(!allowShrink){
        scale=1;
        panX=Math.round(Math.max(16,(sw-cw)/2)-minX);
        panY=Math.round(16-minY);
      }else{
        const raw=Math.min((sw-32)/Math.max(1,cw),(sh-32)/Math.max(1,ch));
        scale=raw>=0.85?1:Math.max(0.45,Math.min(1,raw));
        panX=Math.round((sw-cw*scale)/2-minX*scale);
        panY=Math.round(Math.max(16,(sh-ch*scale)/2)-minY*scale);
      }
      applyTransform();
    };

    const markerDefs=()=>{
      const mk=(id,col,body)=>`<marker id="${uid}-${id}" markerWidth="20" markerHeight="14" refX="18" refY="7" orient="auto" markerUnits="userSpaceOnUse">${body.replaceAll('COL',col)}</marker>`;
      const mkStart=(id,col,body)=>`<marker id="${uid}-${id}" markerWidth="20" markerHeight="14" refX="2" refY="7" orient="auto" markerUnits="userSpaceOnUse">${body.replaceAll('COL',col)}</marker>`;
      const one='<path d="M5,2 L5,12 M9,2 L9,12" stroke="COL" stroke-width="1.5" fill="none"/>';
      const optOne='<circle cx="12" cy="7" r="3.4" fill="#ffffff" stroke="COL" stroke-width="1.5"/><path d="M5,2 L5,12" stroke="COL" stroke-width="1.5" fill="none"/>';
      const many='<path d="M6,2 L6,12 M8,7 L18,2 M8,7 L18,7 M8,7 L18,12" stroke="COL" stroke-width="1.5" fill="none" stroke-linecap="round"/>';
      const optMany='<circle cx="5.5" cy="7" r="3.4" fill="#ffffff" stroke="COL" stroke-width="1.5"/><path d="M9,7 L18,2 M9,7 L18,7 M9,7 L18,12" stroke="COL" stroke-width="1.5" fill="none" stroke-linecap="round"/>';
      let s='<defs>';
      [['base','#64748b'],['blue','#0071e3'],['pink','#c2417a']].forEach(([n,c])=>{
        s+=mkStart('one-'+n,c,one)+mkStart('opt-one-'+n,c,optOne)+mk('many-'+n,c,many)+mk('opt-many-'+n,c,optMany)+mk('end-one-'+n,c,one)+mk('end-opt-one-'+n,c,optOne);
      });
      return s+'</defs>';
    };

    const parseEndMarkers=(r,tone)=>{
      if(r.kind==='logical')return ['',''];
      const card=String(r.cardinality||'1:N').toUpperCase();
      const optStart=Boolean(r.optionalFrom)||card.startsWith('0');
      const optEnd=Boolean(r.optional)||card.includes('0..N')||card.includes('0..*')||card.includes(':0');
      const isMany=card.includes('N')||card.includes('*')||card.includes('M');
      return [
        ` marker-start="url(#${uid}-${optStart?'opt-one':'one'}-${tone})"`,
        ` marker-end="url(#${uid}-${isMany?(optEnd?'opt-many':'many'):(optEnd?'end-opt-one':'end-one')}-${tone})"`
      ];
    };

    const rowCenterY=(el,colName)=>{
      const p=pos[el.dataset.erdTable]||{x:0,y:0};
      const row=colName?el.querySelector('[data-erd-col="'+colName+'"]'):null;
      if(row&&row.offsetHeight>0){
        let y=row.offsetTop+row.offsetHeight/2,cur=row.offsetParent;
        while(cur&&cur!==el){y+=cur.offsetTop;cur=cur.offsetParent;}
        return p.y+y;
      }
      return p.y+(el.offsetHeight||120)/2;
    };

    const drawEdges=()=>{
      if(!svg)return;
      updateDomainBoxes();
      const activeId=lockedId||hoverId;
      const parts=[markerDefs()];
      const pairTotals={},pairSeen={};
      rels.forEach(r=>{
        const key=[r.from,r.to].sort().join('|');
        pairTotals[key]=(pairTotals[key]||0)+1;
      });
      const placedLabels=[];
      const placeLabel=(mx,my,pw,ph)=>{
        let x=mx,y=my;
        for(let step=0;step<8;step++){
          const hit=placedLabels.some(b=>Math.abs(x-b.x)<(pw+b.w)/2+6&&Math.abs(y-b.y)<(ph+b.h)/2+4);
          if(!hit)break;
          y+=(step%2===0?1:-1)*(ph+8)*Math.ceil((step+1)/2);
        }
        placedLabels.push({x,y,w:pw,h:ph});
        return [x,y];
      };
      rels.forEach((r,idx)=>{
        const fromEl=root.querySelector('[data-erd-table="'+r.from+'"]');
        const toEl=root.querySelector('[data-erd-table="'+r.to+'"]');
        if(!fromEl||!toEl||fromEl.hidden||toEl.hidden)return;
        const fp=pos[r.from]||{x:0,y:0},tp=pos[r.to]||{x:0,y:0};
        const fw=fromEl.offsetWidth||292,fh=fromEl.offsetHeight||120;
        const tw=toEl.offsetWidth||292,th=toEl.offsetHeight||120;
        const fy=rowCenterY(fromEl,r.fromColumn),ty=rowCenterY(toEl,r.toColumn);
        const fcx=fp.x+fw/2,tcx=tp.x+tw/2;
        const sameCol=Math.abs(fcx-tcx)<Math.min(fw,tw)*0.6;
        const pairKey=[r.from,r.to].sort().join('|');
        const pCount=pairTotals[pairKey]||1;
        const pIdx=pairSeen[pairKey]||0;
        pairSeen[pairKey]=pIdx+1;
        const spread=(pIdx-(pCount-1)/2)*(sameCol?54:32);
        let sx,sy,tx,ty2,d,mx,my;
        if(sameCol){
          const down=tp.y>=fp.y;
          sx=fcx+spread;sy=down?(fp.y+fh):fp.y;
          tx=tcx+spread;ty2=down?tp.y:(tp.y+th);
          const midY=sy+(ty2-sy)*(pCount>1?(pIdx===0?0.36:0.64):0.5);
          d=`M${sx.toFixed(1)},${sy.toFixed(1)} L${sx.toFixed(1)},${midY.toFixed(1)} L${tx.toFixed(1)},${midY.toFixed(1)} L${tx.toFixed(1)},${ty2.toFixed(1)}`;
          mx=(sx+tx)/2;my=midY;
        }else{
          const right=tcx>=fcx;
          sx=right?(fp.x+fw):fp.x;sy=fy;
          tx=right?tp.x:(tp.x+tw);ty2=ty;
          const midX=(sx+tx)/2+spread;
          d=`M${sx.toFixed(1)},${sy.toFixed(1)} L${midX.toFixed(1)},${sy.toFixed(1)} L${midX.toFixed(1)},${ty2.toFixed(1)} L${tx.toFixed(1)},${ty2.toFixed(1)}`;
          mx=midX;my=sy+(ty2-sy)*(pCount>1?(pIdx===0?0.34:0.66):0.5);
        }
        const kind=r.kind||'fk';
        const isRel=activeId&&(r.from===activeId||r.to===activeId);
        const dim=activeId&&!isRel;
        const tone=kind==='composite-fk'?'pink':isRel?'blue':'base';
        const stroke=tone==='pink'?'#c2417a':tone==='blue'?'#0071e3':kind==='logical'?'#94a3b8':'#64748b';
        const dash=kind==='composite-fk'?' stroke-dasharray="6 4"':kind==='logical'?' stroke-dasharray="3 4"':'';
        const [mS,mE]=parseEndMarkers(r,tone);
        parts.push(`<path class="erd-edge${isRel?' is-active':''}${dim?' is-dim':''}" d="${d}" stroke="${stroke}" stroke-width="${isRel?'2.1':kind==='composite-fk'?'1.7':'1.4'}"${dash}${mS}${mE}/>`);
        if(!dim&&r.cardinality){
          const card=esc(r.cardinality);
          const pw=Math.max(44,String(r.cardinality).length*9.5+16),ph=22;
          const [lx,ly]=placeLabel(mx,my,pw,ph);
          parts.push(`<rect class="erd-edge-pill" x="${(lx-pw/2).toFixed(1)}" y="${(ly-ph/2).toFixed(1)}" width="${pw.toFixed(1)}" height="${ph}" rx="6"/>`);
          parts.push(`<text class="erd-edge-label" x="${lx.toFixed(1)}" y="${(ly+4.5).toFixed(1)}" text-anchor="middle">${card}</text>`);
        }
        if(!reduced&&isRel){
          parts.push(`<circle class="erd-particle" r="3.6" fill="${tone==='pink'?'#c2417a':'#0071e3'}"><animateMotion path="${d}" dur="2.4s" begin="-${((idx*0.6)%2.4).toFixed(1)}s" repeatCount="indefinite"/></circle>`);
        }
      });
      svg.innerHTML=parts.join('');
    };

    const focusTable=tid=>{
      lockedId=tid;
      syncFocus();
      const el=tid?root.querySelector('[data-erd-table="'+tid+'"]'):null;
      if(el&&stage){
        const p=pos[tid]||{x:0,y:0};
        const cx=p.x+(el.offsetWidth||254)/2,cy=p.y+(el.offsetHeight||120)/2;
        panX=stage.clientWidth/2-cx*scale;
        panY=stage.clientHeight/2-cy*scale;
        applyTransform();
      }
    };

    const renderInspector=tid=>{
      if(!inspector)return;
      if(!tid||!tablesMeta[tid]){
        inspector.innerHTML='<div class="erd-ins-head"><span class="erd-ins-title">테이블을 드래그하거나 클릭해 탐색하세요 (모듈 자동 확장 · 팬/줌 지원)</span></div><p class="erd-ins-desc">테이블을 모듈 밖으로 드래그하면 소속 도메인 모듈이 자동으로 커집니다. 테이블을 클릭하면 직교 까치발(o&lt; · |&lt; · ||) 경로가 강조되고 연결 테이블로 바로 이동할 수 있습니다.</p>';
        return;
      }
      const t=tablesMeta[tid];
      const conn=rels.filter(r=>r.from===tid||r.to===tid);
      const cons=(t.constraints||[]).map(c=>`<span class="erd-con-chip">${esc(c)}</span>`).join('');
      const jumps=conn.map(r=>{
        const other=r.from===tid?r.to:r.from;
        return `<button type="button" class="erd-jump" data-erd-jump="${esc(other)}" data-kind="${esc(r.kind||'fk')}"><strong>${esc(r.from)}</strong> → <strong>${esc(r.to)}</strong> (${esc(r.cardinality||'1:N')}) · ${esc(other)}로 이동 ↗</button>`;
      }).join('');
      inspector.innerHTML=`<div class="erd-ins-head"><span class="erd-ins-title">${esc(t.name||tid)}</span><span class="erd-t-badge">${esc(t.badge||'')}</span></div><p class="erd-ins-desc">${esc(t.summary||'')}</p>${cons?`<div style="display:flex;flex-wrap:wrap;gap:6px">${cons}</div>`:''}${jumps?`<div class="erd-ins-rels">${jumps}</div>`:''}`;
      inspector.querySelectorAll('[data-erd-jump]').forEach(btn=>btn.addEventListener('click',()=>focusTable(btn.dataset.erdJump)));
    };

    const syncFocus=()=>{
      const activeId=lockedId||hoverId;
      const connected=new Set();
      const hiCols={},pinkCols={};
      if(activeId){
        connected.add(activeId);
        rels.forEach(r=>{
          if(r.from===activeId||r.to===activeId){
            connected.add(r.from);connected.add(r.to);
            const bag=r.kind==='composite-fk'?pinkCols:hiCols;
            if(r.fromColumn)(bag[r.from]=bag[r.from]||new Set()).add(r.fromColumn);
            if(r.toColumn)(bag[r.to]=bag[r.to]||new Set()).add(r.toColumn);
          }
        });
      }
      const q=searchQ.trim().toLowerCase();
      tableEls.forEach(el=>{
        const tid=el.dataset.erdTable;
        const domOk=domainFilter==='all'||el.dataset.erdDomain===domainFilter;
        const meta=tablesMeta[tid]||{};
        const matchQ=!q||tid.toLowerCase().includes(q)||(meta.badge||'').toLowerCase().includes(q)||(meta.columns||[]).some(c=>String(c.name||'').toLowerCase().includes(q));
        el.hidden=!(domOk&&matchQ);
        el.classList.toggle('is-selected',tid===lockedId);
        el.classList.toggle('is-related',Boolean(activeId&&tid!==lockedId&&connected.has(tid)));
        el.classList.toggle('is-dim',Boolean(activeId&&!connected.has(tid)));
        el.querySelectorAll('[data-erd-col]').forEach(row=>{
          const c=row.dataset.erdCol;
          row.classList.toggle('is-col-hi',Boolean(hiCols[tid]&&hiCols[tid].has(c)));
          row.classList.toggle('is-col-pink',Boolean(pinkCols[tid]&&pinkCols[tid].has(c)));
        });
      });
      renderInspector(lockedId||hoverId);
      requestAnimationFrame(drawEdges);
    };

    // Domain module drag (moves entire module + all its tables together in select mode!)
    domainEls.forEach(box=>{
      const did=box.dataset.erdDomainBox;
      const handle=box.querySelector('.erd-domain-title')||box;
      let drag=false,sx=0,sy=0,snap={};
      handle.addEventListener('pointerdown',ev=>{
        if(ev.button!==0||toolMode==='hand')return;
        ev.stopPropagation();
        drag=true;sx=ev.clientX;sy=ev.clientY;snap={};
        tableEls.filter(el=>el.dataset.erdDomain===did).forEach(el=>{
          const tid=el.dataset.erdTable;snap[tid]={...pos[tid]};
        });
        handle.setPointerCapture(ev.pointerId);
      });
      handle.addEventListener('pointermove',ev=>{
        if(!drag)return;
        const dx=(ev.clientX-sx)/scale,dy=(ev.clientY-sy)/scale;
        Object.keys(snap).forEach(tid=>{
          pos[tid]={x:snap[tid].x+dx,y:snap[tid].y+dy};
          const el=root.querySelector('[data-erd-table="'+tid+'"]');
          if(el){el.style.left=pos[tid].x.toFixed(1)+'px';el.style.top=pos[tid].y.toFixed(1)+'px';}
        });
        requestAnimationFrame(drawEdges);
      });
      handle.addEventListener('pointerup',()=>{drag=false;});
    });

    // Table drag (auto-expands parent domain box in select mode!)
    tableEls.forEach(el=>{
      const tid=el.dataset.erdTable;
      let drag=false,sx=0,sy=0,ox=0,oy=0,moved=false;
      el.addEventListener('pointerdown',ev=>{
        if(ev.button!==0||toolMode==='hand')return;
        ev.stopPropagation();
        drag=true;moved=false;sx=ev.clientX;sy=ev.clientY;
        ox=pos[tid].x;oy=pos[tid].y;
        el.setPointerCapture(ev.pointerId);
      });
      el.addEventListener('pointermove',ev=>{
        if(!drag)return;
        const dx=(ev.clientX-sx)/scale,dy=(ev.clientY-sy)/scale;
        if(Math.abs(dx)>3||Math.abs(dy)>3)moved=true;
        if(moved){
          pos[tid]={x:ox+dx,y:oy+dy};
          el.style.left=pos[tid].x.toFixed(1)+'px';
          el.style.top=pos[tid].y.toFixed(1)+'px';
          requestAnimationFrame(drawEdges);
        }
      });
      el.addEventListener('pointerup',()=>{
        drag=false;
        if(!moved){lockedId=(lockedId===tid?null:tid);syncFocus();}
      });
      el.addEventListener('mouseenter',()=>{hoverId=tid;syncFocus();});
      el.addEventListener('mouseleave',()=>{hoverId=null;syncFocus();});
      el.addEventListener('keydown',ev=>{if(ev.key==='Enter'||ev.key===' '){ev.preventDefault();lockedId=(lockedId===tid?null:tid);syncFocus();}});
    });

    // Canvas pan & wheel zoom (works anywhere in hand mode, or on background in select mode)
    if(stage){
      let panning=false,px=0,py=0,opx=0,opy=0,pmoved=false;
      stage.addEventListener('pointerdown',ev=>{
        if(ev.button!==0||ev.target.closest('[data-erd-zoom-hud],[data-erd-tool-hud]'))return;
        if(toolMode!=='hand'&&ev.target.closest('[data-erd-table],.erd-domain-title'))return;
        panning=true;pmoved=false;px=ev.clientX;py=ev.clientY;opx=panX;opy=panY;
        stage.setPointerCapture(ev.pointerId);
      });
      stage.addEventListener('pointermove',ev=>{
        if(!panning)return;
        const dx=ev.clientX-px,dy=ev.clientY-py;
        if(Math.abs(dx)>3||Math.abs(dy)>3)pmoved=true;
        panX=opx+dx;panY=opy+dy;applyTransform();
      });
      stage.addEventListener('pointerup',()=>{
        panning=false;
        if(!pmoved&&lockedId&&toolMode==='select'){lockedId=null;syncFocus();}
      });
      stage.addEventListener('wheel',ev=>{
        if(!ev.ctrlKey&&!ev.metaKey&&Math.abs(ev.deltaY)<4)return;
        ev.preventDefault();
        const r=stage.getBoundingClientRect();
        const mx=ev.clientX-r.left,my=ev.clientY-r.top;
        const factor=ev.deltaY<0?1.1:0.91;
        const next=Math.max(0.35,Math.min(2.0,scale*factor));
        panX=mx-(mx-panX)*(next/scale);
        panY=my-(my-panY)*(next/scale);
        scale=next;applyTransform();
      },{passive:false});
    }

    // Zoom HUD buttons
    root.querySelectorAll('[data-erd-zoom]').forEach(btn=>{
      btn.addEventListener('click',()=>{
        const act=btn.dataset.erdZoom;
        if(act==='fit'){fitToView();return;}
        const factor=act==='in'?1.18:0.85;
        const sw=stage?stage.clientWidth/2:400,sh=stage?stage.clientHeight/2:260;
        const next=Math.max(0.35,Math.min(2.0,scale*factor));
        panX=sw-(sw-panX)*(next/scale);panY=sh-(sh-panY)*(next/scale);
        scale=next;applyTransform();
      });
    });

    // Export utilities (SVG, PNG 2x, Mermaid, DBML, SQL, Standalone HTML)
    const download=(name,content,mime)=>{
      const blob=content instanceof Blob?content:new Blob([content],{type:mime});
      const url=URL.createObjectURL(blob);
      const a=document.createElement('a');a.href=url;a.download=name;a.click();
      setTimeout(()=>URL.revokeObjectURL(url),1500);
    };
    const buildStandaloneSvg=()=>{
      const b=updateDomainBoxes();
      let minX=Infinity,minY=Infinity,maxX=-Infinity,maxY=-Infinity;
      domainEls.forEach(box=>{
        if(box.hidden)return;
        const x=parseFloat(box.style.left)||0,y=parseFloat(box.style.top)||0,w=parseFloat(box.style.width)||0,h=parseFloat(box.style.height)||0;
        minX=Math.min(minX,x);minY=Math.min(minY,y);maxX=Math.max(maxX,x+w);maxY=Math.max(maxY,y+h);
      });
      if(!isFinite(minX)){minX=0;minY=0;maxX=900;maxY=520;}
      const vx=minX-24,vy=minY-24,vw=(maxX-minX)+48,vh=(maxY-minY)+48;
      const toneFill={blue:'#f3f8ff',pink:'#fdf5f9',rose:'#fdf5f9',sky:'#f1faff',mint:'#f1faff',slate:'#f6f8fc',indigo:'#f6f5ff'};
      const toneStroke={blue:'#c2daf9',pink:'#ecc8da',rose:'#ecc8da',sky:'#bae0f5',mint:'#bae0f5',slate:'#d2dce8',indigo:'#d6d2f8'};
      let body=`<rect x="${vx}" y="${vy}" width="${vw}" height="${vh}" fill="#fafcff"/>`;
      domainEls.forEach(box=>{
        if(box.hidden)return;
        const t=box.dataset.tone||'blue',x=parseFloat(box.style.left),y=parseFloat(box.style.top),w=parseFloat(box.style.width),h=parseFloat(box.style.height);
        body+=`<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="14" fill="${toneFill[t]||'#f3f8ff'}" stroke="${toneStroke[t]||'#c2daf9'}" stroke-dasharray="4 4"/>`;
        body+=`<text x="${x+14}" y="${y+24}" font-size="13.5" font-weight="700" fill="#1d4ed8">${esc(box.dataset.title||'')}</text>`;
      });
      body+=svg.innerHTML;
      tableEls.forEach(el=>{
        if(el.hidden)return;
        const tid=el.dataset.erdTable,p=pos[tid],w=el.offsetWidth||254,h=el.offsetHeight||120,m=tablesMeta[tid]||{};
        body+=`<rect x="${p.x}" y="${p.y}" width="${w}" height="${h}" rx="10" fill="#ffffff" stroke="#cfdbe9"/>`;
        body+=`<rect x="${p.x}" y="${p.y}" width="${w}" height="32" rx="10" fill="#f8fbff"/><line x1="${p.x}" y1="${p.y+32}" x2="${p.x+w}" y2="${p.y+32}" stroke="#e4ecf6"/>`;
        body+=`<text x="${p.x+12}" y="${p.y+21}" font-size="13.5" font-weight="700" font-family="ui-monospace,Menlo,monospace" fill="#0f172a">${esc(m.name||tid)}</text>`;
        const cols=(m.columns||[]).filter(c=>root.dataset.mode==='full'||c.core!==false);
        cols.forEach((c,i)=>{
          const ry=p.y+32+i*24;
          body+=`<text x="${p.x+12}" y="${ry+16}" font-size="13" font-family="ui-monospace,Menlo,monospace" fill="#0f172a">${esc((c.keys&&c.keys.length?c.keys.join(',')+' ':'')+c.name)}</text>`;
          body+=`<text x="${p.x+w-10}" y="${ry+16}" text-anchor="end" font-size="13" font-family="ui-monospace,Menlo,monospace" fill="#64748b">${esc(c.type||'')}</text>`;
        });
      });
      return `<svg xmlns="http://www.w3.org/2000/svg" width="${Math.ceil(vw)}" height="${Math.ceil(vh)}" viewBox="${vx} ${vy} ${vw} ${vh}" style="font-family:system-ui,-apple-system,sans-serif">${body}</svg>`;
    };
    const buildMermaid=()=>{
      const lines=['erDiagram'];
      rels.forEach(r=>{
        const sym=r.kind==='logical'?'}o..o{':r.optional?'||--o{':String(r.cardinality||'1:N').includes('N')?'||--|{':'||--||';
        lines.push(`    ${r.from} ${sym} ${r.to} : "${r.cardinality||'1:N'}"`);
      });
      tablesList.forEach(t=>{
        lines.push(`    ${t.name||t.id} {`);
        (t.columns||[]).forEach(c=>{
          const tp=String(c.type||'TEXT').replace(/[^A-Za-z0-9_]/g,'_');
          const ks=(c.keys||[]).filter(k=>['PK','FK','UK'].includes(k)).join(',');
          lines.push(`        ${tp} ${c.name}${ks?' '+ks:''}`);
        });
        lines.push('    }');
      });
      return lines.join('\n')+'\n';
    };
    const buildDbml=()=>{
      const out=[];
      tablesList.forEach(t=>{
        out.push(`Table ${t.name||t.id} {`);
        (t.columns||[]).forEach(c=>{
          const attrs=[];
          if((c.keys||[]).includes('PK'))attrs.push('pk');
          if((c.keys||[]).includes('UK'))attrs.push('unique');
          if(c.nullable===false)attrs.push('not null');
          out.push(`  ${c.name} ${c.type||'varchar'}${attrs.length?' ['+attrs.join(', ')+']':''}`);
        });
        out.push('}\n');
      });
      rels.filter(r=>r.kind!=='logical').forEach(r=>{
        out.push(`Ref: ${r.to}.${r.toColumn||'id'} > ${r.from}.${r.fromColumn||'id'}`);
      });
      return out.join('\n')+'\n';
    };
    const buildSql=()=>{
      const out=[];
      tablesList.forEach(t=>{
        const cols=(t.columns||[]).map(c=>`  ${c.name} ${c.type||'VARCHAR(255)'}${c.nullable===false?' NOT NULL':''}`);
        const pks=(t.columns||[]).filter(c=>(c.keys||[]).includes('PK')).map(c=>c.name);
        if(pks.length)cols.push(`  PRIMARY KEY (${pks.join(', ')})`);
        out.push(`CREATE TABLE ${t.name||t.id} (\n${cols.join(',\n')}\n);\n`);
      });
      return out.join('\n');
    };

    if(exportBtn&&exportMenu){
      exportBtn.addEventListener('click',ev=>{ev.stopPropagation();exportMenu.hidden=!exportMenu.hidden;});
      document.addEventListener('click',()=>{exportMenu.hidden=true;});
      exportMenu.querySelectorAll('[data-erd-export]').forEach(btn=>{
        btn.addEventListener('click',()=>{
          const fmt=btn.dataset.erdExport;exportMenu.hidden=true;
          if(fmt==='svg')download(uid+'.svg',buildStandaloneSvg(),'image/svg+xml');
          else if(fmt==='mermaid')download(uid+'.mmd',buildMermaid(),'text/plain');
          else if(fmt==='dbml')download(uid+'.dbml',buildDbml(),'text/plain');
          else if(fmt==='sql')download(uid+'.sql',buildSql(),'text/sql');
          else if(fmt==='png'){
            const s=buildStandaloneSvg();const img=new Image();
            const url=URL.createObjectURL(new Blob([s],{type:'image/svg+xml'}));
            img.onload=()=>{
              const c=document.createElement('canvas');c.width=img.width*2;c.height=img.height*2;
              const ctx=c.getContext('2d');ctx.scale(2,2);ctx.drawImage(img,0,0);
              URL.revokeObjectURL(url);
              c.toBlob(b=>{if(b)download(uid+'.png',b,'image/png');},'image/png');
            };
            img.src=url;
          }
        });
      });
    }

    modeBtns.forEach(btn=>btn.addEventListener('click',()=>{
      root.dataset.mode=btn.dataset.erdMode||'core';
      modeBtns.forEach(b=>b.setAttribute('aria-pressed',String(b===btn)));
      computeInitialLayout();fitToView();drawEdges();
    }));
    domainBtns.forEach(btn=>btn.addEventListener('click',()=>{
      domainFilter=btn.dataset.erdDomainFilter||'all';
      domainBtns.forEach(b=>b.setAttribute('aria-pressed',String(b===btn)));
      syncFocus();fitToView();
    }));
    if(searchInput)searchInput.addEventListener('input',()=>{searchQ=searchInput.value;syncFocus();});
    if(fsBtn){
      const toggleFs=force=>{
        const on=typeof force==='boolean'?force:!root.classList.contains('is-fs');
        root.classList.toggle('is-fs',on);
        document.body.style.overflow=on?'hidden':'';
        fsBtn.textContent=on?'닫기 ✕':'전체 화면';
        fsBtn.setAttribute('aria-pressed',String(on));
        requestAnimationFrame(()=>{fitToView(true);drawEdges();});
      };
      fsBtn.addEventListener('click',()=>toggleFs());
      document.addEventListener('keydown',ev=>{if(ev.key==='Escape'&&root.classList.contains('is-fs'))toggleFs(false);});
    }
    if(newTabBtn){
      newTabBtn.addEventListener('click',()=>{
        const clone=root.cloneNode(true);
        clone.classList.remove('is-fs');
        delete clone.dataset.erdReady;
        const styles=[...document.querySelectorAll('style')].map(s=>s.textContent).join('\n');
        const theme=document.documentElement.getAttribute('data-theme')||'light';
        const titleText=(root.querySelector('.erd-title')?.textContent||'Interactive ERD').replace(/</g,'&lt;');
        const page=`<!doctype html>\\x3chtml lang="ko" data-theme="${theme}">\\x3chead><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>${titleText}</title><style>${styles}\\n.erd-page-body{margin:0;padding:18px 22px;background:${theme==='dark'?'#0d1117':'#ffffff'}}.erd-standalone{max-width:none}.erd-stage{height:calc(100vh - 210px)!important}<\\/style>\\x3c/head>\\x3cbody class="erd-page-body"><main class="erd-standalone" id="erd-root">${clone.outerHTML}</main><script>${rpInitErds.toString()}\\nrpInitErds(document.getElementById('erd-root'));<\\/script>\\x3c/body>\\x3c/html>`;
        const url=URL.createObjectURL(new Blob([page],{type:'text/html;charset=utf-8'}));
        window.open(url,'_blank','noopener');
      });
    }
    if(resetBtn)resetBtn.addEventListener('click',()=>{
      lockedId=null;hoverId=null;domainFilter='all';searchQ='';
      if(searchInput)searchInput.value='';
      tableEls.forEach(el=>{const tid=el.dataset.erdTable;pos[tid]={...initPos[tid]};el.style.left=pos[tid].x+'px';el.style.top=pos[tid].y+'px';});
      domainBtns.forEach((b,i)=>b.setAttribute('aria-pressed',String(i===0)));
      syncFocus();fitToView();
    });

    let layoutPending=!!stage&&stage.clientWidth===0;
    computeInitialLayout();
    syncFocus();
    requestAnimationFrame(()=>{fitToView(false);drawEdges();});
    if('ResizeObserver'in window&&stage)new ResizeObserver(()=>requestAnimationFrame(()=>{
      if(layoutPending&&stage.clientWidth>0){computeInitialLayout();layoutPending=false;fitToView(false);}
      drawEdges();
    })).observe(stage);
  });
}
'''


def _e(value: Any) -> str:
    return escape(str(value or ""), quote=True)


def _safe_id(value: str) -> str:
    return re.sub(r"[^a-zA-Z0-9_-]", "-", str(value or "erd")).strip("-") or "erd"


def _render_table_card(t: dict[str, Any], domain_id: str, tone: str) -> str:
    tid = str(t.get("id") or t.get("name") or "table")
    name = str(t.get("name") or tid)
    badge = str(t.get("badge") or "")
    rows_html = []
    for col in t.get("columns", []):
        keys = [str(k).upper() for k in (col.get("keys") or [])]
        is_core = col.get("core")
        if is_core is None:
            is_core = bool(keys)
        key_badges = "".join(
            f'<span class="erd-k erd-k-{k.lower()}">{_e(k)}</span>'
            for k in keys if k in ("PK", "FK", "UK", "IX")
        )
        nn = '<span class="erd-nn" title="NOT NULL">NN</span>' if col.get("nullable") is False else ""
        cname = str(col.get("name", ""))
        ctype = str(col.get("type", ""))
        rows_html.append(
            f'<tr data-erd-col="{_e(cname)}" data-core="{"true" if is_core else "false"}">'
            f'<td class="erd-c-keys">{key_badges}</td>'
            f'<td class="erd-c-name{" is-key" if keys else ""}">{_e(cname)}{nn}</td>'
            f'<td class="erd-c-type">{_e(ctype)}</td>'
            f'</tr>'
        )
    cons_html = ""
    cons = list(t.get("constraints") or [])
    if cons:
        cons_html = '<div class="erd-t-cons">' + "".join(
            f'<span class="erd-con-chip">{_e(c)}</span>' for c in cons
        ) + "</div>"
    return (
        f'<div class="erd-table" data-erd-table="{_e(tid)}" data-erd-domain="{_e(domain_id)}" data-tone="{_e(tone)}" tabindex="0" role="button" aria-label="{_e(name)} 테이블 관계 보기">'
        f'<div class="erd-t-head"><span class="erd-t-title"><i class="erd-t-dot"></i><span class="erd-t-name">{_e(name)}</span></span>'
        f'{f"""<span class="erd-t-badge">{_e(badge)}</span>""" if badge else ""}</div>'
        f'<table class="erd-col-table"><tbody>{"".join(rows_html)}</tbody></table>'
        f'{cons_html}'
        f'</div>'
    )


def render_erd_diagram(block: dict[str, Any]) -> str:
    uid = _safe_id(block.get("id", "erd"))
    default_mode = "full" if block.get("defaultMode") == "full" else "core"
    tables = list(block.get("tables") or [])
    if not tables:
        return ""
    relations = list(block.get("relations") or [])
    domains = list(block.get("domains") or [])
    if not domains:
        domains = [{"id": "default", "title": "데이터 모델", "tone": "blue"}]

    domain_map: dict[str, list[dict[str, Any]]] = {str(d["id"]): [] for d in domains}
    fallback_dom = str(domains[0]["id"])
    for t in tables:
        did = str(t.get("domain") or fallback_dom)
        if did not in domain_map:
            domain_map[did] = []
            domains.append({"id": did, "title": did})
        domain_map[did].append(t)

    in_deg: dict[str, int] = {str(t.get("id") or t.get("name")): 0 for t in tables}
    for r in relations:
        to_id = str(r.get("to", ""))
        if to_id in in_deg and str(r.get("from", "")) != to_id:
            in_deg[to_id] += 1

    domain_boxes_html = []
    table_cards_html = []
    norm_domains = []
    for idx, d in enumerate(domains):
        did = str(d["id"])
        dtables = sorted(domain_map.get(did, []), key=lambda x: in_deg.get(str(x.get("id") or x.get("name")), 0))
        if not dtables:
            continue
        tone = str(d.get("tone") or DOMAIN_TONE_CYCLE[idx % len(DOMAIN_TONE_CYCLE)])
        norm_domains.append({"id": did, "title": str(d.get("title", did)), "tone": tone})
        domain_boxes_html.append(
            f'<div class="erd-domain-box" data-erd-domain-box="{_e(did)}" data-tone="{_e(tone)}" data-title="{_e(d.get("title", did))}">'
            f'<div class="erd-domain-title"><span>{_e(d.get("title", did))}</span><span style="font-size:13px;font-weight:500;opacity:0.78">{len(dtables)}개</span></div>'
            f'</div>'
        )
        for t in dtables:
            table_cards_html.append(_render_table_card(t, did, tone))

    domain_chips = ""
    if len(norm_domains) > 1:
        domain_chips = (
            '<button type="button" class="erd-chip" data-erd-domain-filter="all" aria-pressed="true">전체 모듈</button>'
            + "".join(
                f'<button type="button" class="erd-chip" data-erd-domain-filter="{_e(d["id"])}" aria-pressed="false">{_e(next((x.get("shortTitle") or x.get("title") for x in domains if str(x["id"]) == d["id"]), d["id"]))}</button>'
                for d in norm_domains
            )
        )

    schema_payload = escape(json.dumps({"domains": norm_domains, "tables": tables, "relations": relations}, ensure_ascii=False), quote=True)
    title_html = f'<h3 class="erd-title">{_e(block.get("title", "데이터베이스 ERD"))}</h3>' if block.get("title") else ""
    sub_html = f'<p class="erd-sub">{_e(block.get("subtitle", ""))}</p>' if block.get("subtitle") else ""

    return (
        f'<section class="erd-wrap" id="{uid}" data-erd-wrap="1" data-mode="{default_mode}" '
        f'data-erd-schema="{schema_payload}" aria-label="{_e(block.get("title", "데이터베이스 ERD"))}">'
        f'<div class="erd-head">{title_html}{sub_html}</div>'
        f'<div class="erd-toolbar">'
        f'<div class="erd-tool-group">'
        f'<div class="erd-seg" role="group" aria-label="컬럼 표시 밀도">'
        f'<button type="button" data-erd-mode="core" aria-pressed="{"true" if default_mode == "core" else "false"}">핵심 키 보기</button>'
        f'<button type="button" data-erd-mode="full" aria-pressed="{"true" if default_mode == "full" else "false"}">전체 컬럼·제약</button>'
        f'</div>'
        f'<input type="search" class="erd-search" data-erd-search="1" placeholder="테이블·컬럼 검색..." aria-label="테이블 또는 컬럼 검색">'
        f'</div>'
        f'<div class="erd-tool-group">{domain_chips}'
        f'<button type="button" class="erd-chip" data-erd-reset="1">초기화</button>'
        f'<button type="button" class="erd-chip" data-erd-fullscreen="1" aria-pressed="false">전체 화면</button>'
        f'<button type="button" class="erd-chip" data-erd-newtab="1">새 창 ↗</button>'
        f'<div class="erd-export-wrap">'
        f'<button type="button" class="erd-chip" data-erd-export-toggle="1">내보내기 ▾</button>'
        f'<div class="erd-export-menu" data-erd-export-menu="1" hidden>'
        f'<button type="button" data-erd-export="svg">SVG 벡터 <span>.svg</span></button>'
        f'<button type="button" data-erd-export="png">PNG 고해상도 <span>@2x</span></button>'
        f'<button type="button" data-erd-export="mermaid">Mermaid erDiagram <span>.mmd</span></button>'
        f'<button type="button" data-erd-export="dbml">DBML 스키마 <span>.dbml</span></button>'
        f'<button type="button" data-erd-export="sql">SQL DDL <span>.sql</span></button>'
        f'</div></div>'
        f'</div></div>'
        f'<div class="erd-stage" data-erd-stage="1" data-tool="select">'
        f'<div class="erd-world" data-erd-world="1">'
        f'<div class="erd-domains-layer">{"".join(domain_boxes_html)}</div>'
        f'<svg class="erd-svg" data-erd-svg="1" aria-hidden="true"></svg>'
        f'<div class="erd-tables-layer">{"".join(table_cards_html)}</div>'
        f'</div>'
        f'<div class="erd-tool-hud" data-erd-tool-hud="1" role="group" aria-label="캔버스 도구">'
        f'<button type="button" data-erd-tool="select" aria-pressed="true" title="모듈·테이블 선택 및 이동">'
        f'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 3l14 9-6.5 1.5L10 20z"/></svg>선택·이동</button>'
        f'<button type="button" data-erd-tool="hand" aria-pressed="false" title="화면 드래그 이동 (손바닥)">'
        f'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 11V6a2 2 0 0 0-4 0v4"/><path d="M14 10V4a2 2 0 0 0-4 0v6"/><path d="M10 10V5a2 2 0 0 0-4 0v9"/><path d="M6 14a2 2 0 0 0-2 2v1a5 5 0 0 0 5 5h5a6 6 0 0 0 6-6v-5a2 2 0 0 0-4 0"/></svg>손바닥 이동</button>'
        f'</div>'
        f'<div class="erd-zoom-hud" data-erd-zoom-hud="1">'
        f'<button type="button" data-erd-zoom="out" aria-label="축소">−</button>'
        f'<span class="erd-zoom-pct" data-erd-zoom-pct="1">100%</span>'
        f'<button type="button" data-erd-zoom="in" aria-label="확대">+</button>'
        f'<button type="button" data-erd-zoom="fit">맞춤</button>'
        f'</div>'
        f'</div>'
        f'<div class="erd-legend">'
        f'<span class="erd-leg-item"><i class="erd-leg-line"></i>직교 실선 + || / |&lt; / o&lt;: 물리 FK</span>'
        f'<span class="erd-leg-item"><i class="erd-leg-line composite"></i>로즈 핑크 파선: 복합·활성 FK</span>'
        f'<span class="erd-leg-item"><i class="erd-leg-line logical"></i>회색 점선: 조건 조회(FK 없음)</span>'
        f'</div>'
        f'<div class="erd-inspector" data-erd-inspector="1">'
        f'<div class="erd-ins-head"><span class="erd-ins-title">테이블을 드래그하거나 클릭해 탐색하세요 (모듈 자동 확장 · 팬/줌 지원)</span></div>'
        f'<p class="erd-ins-desc">테이블을 모듈 밖으로 드래그하면 소속 도메인 모듈이 자동으로 커집니다. 테이블을 클릭하면 직교 까치발(o&lt; · |&lt; · ||) 경로가 강조되고 연결 테이블로 바로 이동할 수 있습니다.</p>'
        f'</div>'
        f'</section>'
    )
