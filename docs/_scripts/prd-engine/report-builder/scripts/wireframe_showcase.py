"""Interactive Editorial Blue wireframe showcase block for report-builder and PRD HTML.

Original renderer inspired by Apple Editorial minimalism, shadcn/ui component geometry,
and anti-slop receding-chrome framing. Zero external runtime dependencies.
"""
from __future__ import annotations

from html import escape
import json
import re
from typing import Any

THEME_ACCENTS: dict[str, dict[str, str]] = {
    "editorial-blue": {"accent": "#0071e3", "deep": "#1d4ed8", "soft": "#eff6ff", "mist": "#f5f9ff", "ring": "#cfe2ff"},
    "apple-minimal": {"accent": "#0066cc", "deep": "#004c99", "soft": "#f0f7ff", "mist": "#f5f8fc", "ring": "#cce0ff"},
    "linear-slate": {"accent": "#4f46e5", "deep": "#3730a3", "soft": "#eef2ff", "mist": "#f6f7ff", "ring": "#c7d2fe"},
    "stripe-indigo": {"accent": "#2563eb", "deep": "#1e40af", "soft": "#eff6ff", "mist": "#f4f8ff", "ring": "#bfdbfe"},
}

DEFAULT_STATE_DESCRIPTIONS: dict[str, str] = {
    "Normal": "정상 응답 상태 — 핵심 데이터와 주요 액션이 모두 정상적으로 표시됩니다.",
    "Empty": "빈 상태 — 아직 등록되거나 조회된 데이터가 없을 때 안내 메시지와 첫 행동(CTA)을 보여줍니다.",
    "Loading": "로딩 상태 — API 응답을 기다리는 동안 스켈레톤·진행 안내로 화면 깜빡임을 줄입니다.",
    "Degraded": "부분 장애(격리) 상태 — 일부 외부 API가 지연·실패해도 핵심 영역은 유지하고 장애 영역만 격리 안내합니다.",
    "Error": "오류 상태 — 요청이 실패했을 때 원인과 재시도(복구) 경로를 명확히 제공합니다.",
}

CSS = r'''
:is(.rp,.rpb) .wf-showcase{margin:28px 0 32px;--wf-accent:#0071e3;--wf-deep:#1d4ed8;--wf-soft:#eff6ff;--wf-mist:#f5f9ff;--wf-ring:#cfe2ff;--wf-ink:#0f172a;--wf-muted:#475569;--wf-line:#e2e8f0;--wf-surface:#ffffff;--wf-chrome:#f8fafc;--wf-num-font:"SF Pro Display",-apple-system,BlinkMacSystemFont,"SF Pro Text","Pretendard Variable",sans-serif;color:var(--wf-ink)}
:is(.rp,.rpb) .wf-head{display:flex;flex-wrap:wrap;align-items:flex-end;justify-content:space-between;gap:12px 20px;margin-bottom:14px}
:is(.rp,.rpb) .wf-title{margin:0;font-size:22px;font-weight:700;letter-spacing:-0.02em;color:var(--wf-ink);line-height:1.35}
:is(.rp,.rpb) .wf-sub{margin:4px 0 0;font-size:17px;color:var(--wf-muted);line-height:1.6}
:is(.rp,.rpb) .wf-glossary{display:flex;flex-wrap:wrap;gap:8px 18px;margin:0 0 18px;padding:12px 16px;border-radius:10px;background:var(--wf-chrome);color:var(--wf-muted);font-size:14.5px}
:is(.rp,.rpb) .wf-glossary strong{color:var(--wf-ink)}
:is(.rp,.rpb) .wf-controls{display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:10px 14px;margin-bottom:14px}
:is(.rp,.rpb) .wf-groups{display:flex;flex-wrap:wrap;gap:6px}
:is(.rp,.rpb) .wf-pill{appearance:none;border:0.7px solid var(--wf-line);background:var(--wf-surface);color:var(--wf-muted);font:inherit;font-size:15px;font-weight:500;padding:7px 15px;border-radius:999px;cursor:pointer;transition:background .18s ease,color .18s ease,border-color .18s ease}
:is(.rp,.rpb) .wf-pill:hover{border-color:var(--wf-ring);color:var(--wf-deep);background:var(--wf-mist)}
:is(.rp,.rpb) .wf-pill[aria-pressed="true"]{background:var(--wf-soft);color:var(--wf-deep);border-color:var(--wf-ring);font-weight:600}
:is(.rp,.rpb) .wf-right-tools{display:flex;flex-wrap:wrap;align-items:center;gap:10px}
:is(.rp,.rpb) .wf-seg{display:inline-flex;background:var(--wf-mist);border:0.7px solid var(--wf-ring);border-radius:10px;padding:3px;gap:2px}
:is(.rp,.rpb) .wf-seg button{appearance:none;border:0;background:transparent;color:var(--wf-muted);font:inherit;font-size:15px;font-weight:500;padding:6px 14px;border-radius:7px;cursor:pointer;transition:background .18s ease,color .18s ease}
:is(.rp,.rpb) .wf-seg button[aria-pressed="true"]{background:var(--wf-accent);color:#ffffff;font-weight:600}
:is(.rp,.rpb) .wf-pager{display:inline-flex;align-items:center;gap:8px;font-family:var(--wf-num-font);font-size:15px;font-weight:600;color:var(--wf-muted);font-variant-numeric:tabular-nums;letter-spacing:-0.015em}
:is(.rp,.rpb) .wf-nav-btn{appearance:none;width:36px;height:36px;border-radius:8px;border:0.7px solid var(--wf-line);background:var(--wf-surface);color:var(--wf-ink);font:inherit;font-size:16px;cursor:pointer;display:inline-flex;align-items:center;justify-content:center}
:is(.rp,.rpb) .wf-nav-btn:hover{border-color:var(--wf-ring);background:var(--wf-mist);color:var(--wf-deep)}
:is(.rp,.rpb) .wf-tabs{display:flex;flex-wrap:nowrap;overflow-x:auto;gap:6px;border-bottom:1px solid var(--wf-line);margin-bottom:18px;padding-bottom:0;scrollbar-width:thin}
:is(.rp,.rpb) .wf-tab{appearance:none;border:0;border-bottom:2.5px solid transparent;background:transparent;color:var(--wf-muted);font:inherit;font-size:16.5px;font-weight:500;padding:10px 15px 12px;cursor:pointer;white-space:nowrap;transition:color .18s ease,border-color .18s ease}
:is(.rp,.rpb) .wf-tab:hover{color:var(--wf-deep)}
:is(.rp,.rpb) .wf-tab[aria-selected="true"]{color:var(--wf-accent);border-bottom-color:var(--wf-accent);font-weight:700}
:is(.rp,.rpb) .wf-tab-code{font-family:var(--wf-num-font);font-size:15px;font-weight:600;font-variant-numeric:tabular-nums;letter-spacing:-0.015em;opacity:0.78;margin-right:6px}
:is(.rp,.rpb) .wf-stage{background:linear-gradient(180deg,var(--wf-mist) 0%,#ffffff 100%);border:0.7px solid var(--wf-ring);border-radius:20px;padding:22px 22px 18px;transition:padding .22s ease}
:is(.rp,.rpb) .wf-screen-head{display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:8px 16px;margin-bottom:14px}
:is(.rp,.rpb) .wf-screen-title{font-size:19px;font-weight:700;color:var(--wf-ink);display:flex;align-items:center;gap:10px}
:is(.rp,.rpb) .wf-screen-badge{font-size:15px;font-weight:700;color:var(--wf-deep);background:var(--wf-soft);border:0.7px solid var(--wf-ring);padding:3px 10px;border-radius:7px;font-family:var(--wf-num-font);font-variant-numeric:tabular-nums;letter-spacing:-0.015em}
:is(.rp,.rpb) .wf-screen-desc{font-size:16.5px;color:var(--wf-muted);margin:0;line-height:1.55}
:is(.rp,.rpb) .wf-state-bar{display:flex;flex-wrap:wrap;align-items:center;gap:8px;margin-bottom:10px}
:is(.rp,.rpb) .wf-state-label{font-size:15.5px;font-weight:600;color:var(--wf-muted);margin-right:4px}
:is(.rp,.rpb) .wf-state-btn{appearance:none;border:0.7px solid var(--wf-line);background:var(--wf-surface);color:var(--wf-muted);font:inherit;font-size:15.5px;font-weight:500;padding:6px 14px;border-radius:999px;cursor:pointer;transition:background .18s ease,color .18s ease,border-color .18s ease}
:is(.rp,.rpb) .wf-state-btn:hover{border-color:var(--wf-ring);color:var(--wf-deep);background:var(--wf-mist)}
:is(.rp,.rpb) .wf-state-btn[aria-pressed="true"]{background:var(--wf-accent);color:#ffffff;border-color:var(--wf-accent);font-weight:600}
:is(.rp,.rpb) .wf-state-desc{margin:0 0 16px;padding:11px 15px;border-radius:12px;background:var(--wf-surface);border:0.7px solid var(--wf-ring);font-size:15.5px;line-height:1.6;color:var(--wf-muted);display:flex;flex-wrap:wrap;align-items:baseline;gap:8px 10px}
:is(.rp,.rpb) .wf-state-desc[hidden]{display:none}
:is(.rp,.rpb) .wf-state-desc strong{font-size:15px;font-weight:700;color:var(--wf-deep);background:var(--wf-soft);padding:2px 9px;border-radius:6px;white-space:nowrap}
:is(.rp,.rpb) .wf-device{margin:0 auto;width:100%;max-width:100%;background:var(--wf-surface);border:0.8px solid #d5e0ee;border-radius:16px;overflow:hidden;box-shadow:0 16px 40px rgba(15,23,42,0.07),0 2px 6px rgba(0,113,227,0.04);transition:max-width .25s ease,border-radius .25s ease}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-device{max-width:390px;border-radius:30px;border:4px solid #1e293b;box-shadow:0 22px 48px rgba(15,23,42,0.14)}
:is(.rp,.rpb) .wf-browser-bar{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:11px 16px;background:var(--wf-chrome);border-bottom:0.8px solid var(--wf-line)}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-browser-bar{display:none}
:is(.rp,.rpb) .wf-dots{display:inline-flex;align-items:center;gap:6px;flex-shrink:0}
:is(.rp,.rpb) .wf-dot{width:10px;height:10px;border-radius:50%;background:#cbd5e1}
:is(.rp,.rpb) .wf-dot:nth-child(1){background:#93c5fd}
:is(.rp,.rpb) .wf-dot:nth-child(2){background:#bfdbfe}
:is(.rp,.rpb) .wf-dot:nth-child(3){background:#dbeafe}
:is(.rp,.rpb) .wf-url{flex:0 1 380px;min-width:0;background:var(--wf-surface);border:0.7px solid var(--wf-line);border-radius:9px;padding:5px 13px;font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:15px;color:var(--wf-ink);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
:is(.rp,.rpb) .wf-chrome-meta{font-size:15px;color:var(--wf-muted);white-space:nowrap}
:is(.rp,.rpb) .wf-viewport{padding:0;background:var(--wf-surface);position:relative}
:is(.rp,.rpb) .wf-assistant-entry{position:absolute;right:18px;bottom:18px;z-index:8;min-height:44px;padding:10px 15px;border:1px solid var(--wf-ring);border-radius:999px;background:var(--wf-ink);color:var(--wf-surface);font:inherit;font-size:14.5px;font-weight:700;box-shadow:0 6px 18px rgba(15,23,42,.16);cursor:pointer}
:is(.rp,.rpb) .wf-assistant-entry:hover{background:var(--wf-deep)}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-viewport{min-height:540px;display:flex;flex-direction:column}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-body{flex:1}
:is(.rp,.rpb) .wf-app-top{display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:10px 16px;padding:13px 22px;border-bottom:0.7px solid var(--wf-line);background:var(--wf-surface)}
:is(.rp,.rpb) .wf-brand{display:inline-flex;align-items:center;gap:8px;font-size:17px;font-weight:700;color:var(--wf-ink)}
:is(.rp,.rpb) .wf-brand-mark{width:26px;height:26px;border-radius:7px;background:var(--wf-accent);color:#ffffff;display:inline-flex;align-items:center;justify-content:center;font-size:14px;font-weight:700}
:is(.rp,.rpb) .wf-app-nav{display:flex;flex-wrap:wrap;gap:6px 16px}
:is(.rp,.rpb) .wf-app-nav span{font-size:16px;color:var(--wf-muted);padding:4px 2px;border-bottom:2px solid transparent}
:is(.rp,.rpb) .wf-app-nav span.is-active{color:var(--wf-accent);font-weight:700;border-bottom-color:var(--wf-accent)}
:is(.rp,.rpb) .wf-app-meta{font-size:15px;color:var(--wf-muted);font-variant-numeric:tabular-nums}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-app-nav{display:none}
:is(.rp,.rpb) .wf-body{padding:22px;display:flex;flex-direction:column;gap:18px}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-body{padding:16px;gap:14px}
:is(.rp,.rpb) .wf-hero h4{margin:0;font-size:21px;font-weight:700;color:var(--wf-ink);letter-spacing:-0.015em}
:is(.rp,.rpb) .wf-hero p{margin:6px 0 0;font-size:16.5px;color:var(--wf-muted);line-height:1.6}
:is(.rp,.rpb) .wf-kpis{display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:12px}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-kpis{grid-template-columns:1fr}
:is(.rp,.rpb) .wf-kpi{background:var(--wf-chrome);border:0.8px solid var(--wf-line);border-radius:12px;padding:15px 16px;transition:border-color .18s ease,box-shadow .18s ease}
:is(.rp,.rpb) .wf-kpi:hover{border-color:#b8d4f8;box-shadow:0 4px 14px rgba(0,113,227,0.06)}
:is(.rp,.rpb) .wf-kpi.is-hi{background:var(--wf-soft);border-color:var(--wf-ring)}
:is(.rp,.rpb) .wf-kpi-l{font-size:15px;color:var(--wf-muted);margin-bottom:5px}
:is(.rp,.rpb) .wf-kpi-v{font-family:var(--wf-num-font);font-size:23px;font-weight:700;letter-spacing:-0.025em;color:var(--wf-ink);font-variant-numeric:tabular-nums;line-height:1.25}
:is(.rp,.rpb) .wf-kpi.is-hi .wf-kpi-v{color:var(--wf-deep)}
:is(.rp,.rpb) .wf-kpi-s{font-size:15px;color:var(--wf-muted);margin-top:5px;line-height:1.5}
:is(.rp,.rpb) .wf-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:20px}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-split{grid-template-columns:1fr}
:is(.rp,.rpb) .wf-panel{position:relative;background:var(--wf-surface);border:0.8px solid var(--wf-line);border-radius:13px;padding:20px;display:flex;flex-direction:column;gap:16px;transition:border-color .18s ease,box-shadow .18s ease}
:is(.rp,.rpb) .wf-panel:hover{border-color:#b8d4f8;box-shadow:0 4px 16px rgba(0,113,227,0.06)}
:is(.rp,.rpb) .wf-panel.is-hi{border-color:var(--wf-accent);box-shadow:0 0 0 3px var(--wf-soft)}
:is(.rp,.rpb) .wf-panel-head{display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:6px 10px}
:is(.rp,.rpb) .wf-panel-title{font-size:17.5px;font-weight:700;color:var(--wf-ink);display:flex;align-items:center;gap:8px}
:is(.rp,.rpb) .wf-pin{appearance:none;width:25px;height:25px;border-radius:999px;border:0;background:var(--wf-accent);color:#ffffff;font-size:14px;font-weight:700;display:inline-flex;align-items:center;justify-content:center;cursor:pointer;flex-shrink:0;box-shadow:0 2px 6px rgba(0,113,227,0.3)}
:is(.rp,.rpb) .wf-status{display:inline-flex;align-items:center;gap:6px;font-size:15px;color:var(--wf-muted);font-weight:500}
:is(.rp,.rpb) .wf-status i{width:8px;height:8px;border-radius:50%;display:inline-block;background:#64748b}
:is(.rp,.rpb) .wf-status[data-tone="ok"] i{background:#16a34a}
:is(.rp,.rpb) .wf-status[data-tone="accent"] i{background:var(--wf-accent)}
:is(.rp,.rpb) .wf-status[data-tone="warn"] i{background:#d97706}
:is(.rp,.rpb) .wf-status[data-tone="danger"] i{background:#dc2626}
:is(.rp,.rpb) .wf-kv-list{display:flex;flex-direction:column;gap:0}
:is(.rp,.rpb) .wf-kv{display:flex;align-items:baseline;justify-content:space-between;gap:12px;padding:10px 0;border-bottom:0.7px solid #eef2f7;font-size:16px}
:is(.rp,.rpb) .wf-kv:last-child{border-bottom:0}
:is(.rp,.rpb) .wf-kv-k{color:var(--wf-muted)}
:is(.rp,.rpb) .wf-kv-v{font-family:var(--wf-num-font);color:var(--wf-ink);font-weight:600;text-align:right;font-variant-numeric:tabular-nums;letter-spacing:-0.01em}
:is(.rp,.rpb) .wf-kv-v[data-tone="accent"]{color:var(--wf-deep)}
:is(.rp,.rpb) .wf-cta{appearance:none;border:0;display:inline-flex;align-items:center;justify-content:center;padding:10px 18px;border-radius:10px;font:inherit;font-size:16px;font-weight:600;width:fit-content;margin-top:4px;cursor:pointer;min-height:42px}
:is(.rp,.rpb) .wf-cta.primary{background:var(--wf-accent);color:#ffffff}
:is(.rp,.rpb) .wf-cta.secondary{background:var(--wf-soft);color:var(--wf-deep);border:0.7px solid var(--wf-ring)}
:is(.rp,.rpb) .wf-map-wrap{display:grid;grid-template-columns:1.2fr 0.8fr;gap:20px;align-items:stretch}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-map-wrap{grid-template-columns:1fr}
:is(.rp,.rpb) .wf-map-top{position:relative;z-index:1;display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:8px;margin-bottom:10px}
:is(.rp,.rpb) .wf-map-search{flex:1 1 200px;background:#ffffff;border:0.8px solid var(--wf-line);border-radius:10px;padding:7px 12px;font-size:14.5px;color:var(--wf-muted)}
:is(.rp,.rpb) .wf-map-filters{display:inline-flex;gap:4px}
:is(.rp,.rpb) .wf-map-chip{font-size:13.5px;font-weight:600;padding:5px 11px;border-radius:8px;background:#ffffff;border:0.7px solid var(--wf-line);color:var(--wf-muted)}
:is(.rp,.rpb) .wf-map-chip.is-on{background:var(--wf-accent);color:#ffffff;border-color:var(--wf-accent)}
:is(.rp,.rpb) .wf-range-box{background:var(--wf-surface);border:0.8px solid var(--wf-line);border-radius:13px;padding:16px 18px;display:flex;flex-direction:column;gap:12px}
:is(.rp,.rpb) .wf-range-title{font-size:16px;font-weight:700;color:var(--wf-ink)}
:is(.rp,.rpb) .wf-range-track-wrap{position:relative;padding:26px 0 8px}
:is(.rp,.rpb) .wf-range-track{height:8px;border-radius:999px;background:#e2e8f0;position:relative}
:is(.rp,.rpb) .wf-range-fill{position:absolute;top:0;bottom:0;left:18%;right:18%;border-radius:999px;background:var(--wf-ink)}
:is(.rp,.rpb) .wf-range-dot{position:absolute;top:50%;width:16px;height:16px;border-radius:50%;background:var(--wf-accent);border:3px solid #ffffff;box-shadow:0 2px 8px rgba(0,113,227,0.35);transform:translate(-50%,-50%)}
:is(.rp,.rpb) .wf-range-tag{position:absolute;top:0;transform:translateX(-50%);font-family:var(--wf-num-font);font-size:14.5px;font-weight:700;color:var(--wf-accent);white-space:nowrap;font-variant-numeric:tabular-nums}
:is(.rp,.rpb) .wf-range-axis{display:flex;justify-content:space-between;font-family:var(--wf-num-font);font-size:14.5px;color:var(--wf-muted);font-variant-numeric:tabular-nums}
:is(.rp,.rpb) .wf-map-box{position:relative;border:0.8px solid var(--wf-ring);border-radius:14px;background:#f4f7f4;min-height:360px;padding:14px;overflow:hidden;display:flex;flex-direction:column;justify-content:space-between}
:is(.rp,.rpb) .wf-map-svg{position:absolute;inset:0;width:100%;height:100%;pointer-events:none;z-index:0}
:is(.rp,.rpb) .wf-map-canvas{position:relative;flex:1;min-height:240px;z-index:1}
:is(.rp,.rpb) .wf-map-pin-abs{position:absolute;transform:translate(-50%,-50%)}
:is(.rp,.rpb) .wf-map-landmark{position:absolute;transform:translate(-50%,-50%);background:rgba(255,255,255,0.92);border:0.7px solid #cbd5e1;border-radius:6px;padding:3px 8px;font-size:13.5px;font-weight:600;color:#475569;white-space:nowrap;pointer-events:none}
:is(.rp,.rpb) .wf-map-foot{position:relative;z-index:1;align-self:flex-start;background:rgba(255,255,255,0.92);border:0.7px solid var(--wf-line);border-radius:8px;padding:5px 10px;font-size:13px;color:var(--wf-muted)}
:is(.rp,.rpb) .wf-comp-tag{font-size:13.5px;font-weight:600;padding:3px 9px;border-radius:6px;background:var(--wf-chrome);border:0.7px solid var(--wf-line);color:var(--wf-muted)}
:is(.rp,.rpb) .wf-comp-bar{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:9px 16px;background:var(--wf-chrome);border-bottom:0.8px solid var(--wf-line);font-size:14px;color:var(--wf-muted)}
:is(.rp,.rpb) .wf-comp-bar strong{color:var(--wf-deep);font-weight:700;font-size:13.5px;background:var(--wf-soft);border:0.7px solid var(--wf-ring);padding:2px 9px;border-radius:6px}
:is(.rp,.rpb) .wf-device[data-frame="split-workspace"] .wf-body{padding:0;gap:0}
:is(.rp,.rpb) .wf-device[data-frame="component"]{background:repeating-radial-gradient(circle at 0 0,transparent 0,#f8fafc 12px),#ffffff}
:is(.rp,.rpb) .wf-device[data-frame="modal"] .wf-viewport{background:rgba(15,23,42,0.06);padding:28px 20px;display:flex;align-items:center;justify-content:center}
:is(.rp,.rpb) .wf-device[data-frame="modal"] .wf-modal-shell{width:100%;max-width:620px;background:var(--wf-surface);border:0.8px solid var(--wf-line);border-radius:18px;box-shadow:0 24px 56px rgba(15,23,42,0.14);overflow:hidden}
:is(.rp,.rpb) .wf-device[data-frame="drawer"] .wf-viewport{background:linear-gradient(90deg,#f1f5f9 0%,#f8fafc 38%,#ffffff 38%);display:grid;grid-template-columns:minmax(140px,0.42fr) minmax(0,0.58fr);min-height:420px}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-device[data-frame="drawer"] .wf-viewport{grid-template-columns:1fr;background:var(--wf-surface)}
:is(.rp,.rpb) .wf-drawer-bg{padding:20px;display:flex;flex-direction:column;justify-content:space-between;color:var(--wf-muted);font-size:14.5px;border-right:0.8px solid var(--wf-line);background:rgba(241,245,249,0.7)}
:is(.rp,.rpb) .wf-drawer-context-map{min-height:300px;border:0.8px solid var(--wf-ring);border-radius:14px;background:linear-gradient(132deg,transparent 0 42%,#fff 42% 46%,transparent 46% 100%),linear-gradient(24deg,#e8f0e8 0 38%,#eef4f7 38% 100%);padding:20px;display:flex;flex-direction:column;justify-content:space-between;gap:24px}
:is(.rp,.rpb) .wf-drawer-context-map strong{font-size:17px;color:var(--wf-ink)}
:is(.rp,.rpb) .wf-drawer-context-map .wf-cluster{align-self:center}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-drawer-bg{display:none}
:is(.rp,.rpb) .wf-drawer-pane{background:var(--wf-surface);box-shadow:-12px 0 32px rgba(15,23,42,0.06)}
:is(.rp,.rpb) .wf-drawer-close{align-self:flex-start;margin:0 0 14px;padding:8px 12px;border:1px solid var(--wf-ring);border-radius:8px;background:var(--wf-surface);color:var(--wf-ink);font:inherit;font-size:14.5px;cursor:pointer}
:is(.rp,.rpb) .wf-custom-canvas,:is(.rp,.rpb) .wf-state-canvas{width:100%;display:flex;flex-direction:column;gap:20px}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-custom-canvas{gap:16px}
:is(.rp,.rpb) .wf-custom-canvas[hidden],:is(.rp,.rpb) .wf-state-canvas[hidden],:is(.rp,.rpb) [data-wf-cluster-pane][hidden],:is(.rp,.rpb) [data-wf-subpane][hidden]{display:none!important}
:is(.rp,.rpb) .wf-num{font-family:var(--wf-num-font);font-variant-numeric:tabular-nums;letter-spacing:-0.02em}
:is(.rp,.rpb) .wf-g2{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:16px}
:is(.rp,.rpb) .wf-g3{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px}
:is(.rp,.rpb) .wf-split-58-42{display:grid;grid-template-columns:1.18fr 0.82fr;gap:0}
:is(.rp,.rpb) .wf-split-45-55{display:grid;grid-template-columns:0.88fr 1.12fr;gap:16px}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-g2,:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-g3,:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-split-58-42,:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-split-45-55{grid-template-columns:1fr}
:is(.rp,.rpb) .wf-hide-mobile{display:initial}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-hide-mobile{display:none!important}
:is(.rp,.rpb) [data-wf-jump-screen]{cursor:pointer}
:is(.rp,.rpb) .wf-subtabs{display:inline-flex;background:var(--wf-chrome);border:0.8px solid var(--wf-line);border-radius:10px;padding:3px;gap:3px}
:is(.rp,.rpb) .wf-subtab{appearance:none;border:0;background:transparent;color:var(--wf-muted);font:inherit;font-size:14.5px;font-weight:600;padding:5px 12px;border-radius:7px;cursor:pointer}
:is(.rp,.rpb) .wf-subtab[aria-selected="true"]{background:var(--wf-surface);color:var(--wf-accent);box-shadow:0 1px 3px rgba(15,23,42,0.08)}
@keyframes wfPulse{0%,100%{opacity:1}50%{opacity:0.48}}
:is(.rp,.rpb) .wf-skel{background:linear-gradient(90deg,#e2e8f0 0%,#f1f5f9 50%,#e2e8f0 100%);border-radius:8px;height:18px;animation:wfPulse 1.8s ease-in-out infinite}
[data-theme="dark"] :is(.rp,.rpb) .wf-skel{background:#273244}
[data-theme="dark"] :is(.rp,.rpb) .wf-drawer-bg{background:rgba(17,25,40,0.75)}
[data-theme="dark"] :is(.rp,.rpb) .wf-device[data-frame="drawer"] .wf-viewport{background:linear-gradient(90deg,#0f172a 0%,#111928 38%,#141821 38%)}
@media (max-width:720px){:is(.rp,.rpb) .wf-g2,:is(.rp,.rpb) .wf-g3,:is(.rp,.rpb) .wf-split-58-42,:is(.rp,.rpb) .wf-split-45-55{grid-template-columns:1fr}}
:is(.rp,.rpb) .wf-map-grid{position:absolute;inset:0;background-image:linear-gradient(to right,rgba(0,113,227,0.06) 1px,transparent 1px),linear-gradient(to bottom,rgba(0,113,227,0.06) 1px,transparent 1px);background-size:32px 32px;pointer-events:none}
:is(.rp,.rpb) .wf-map-pins{position:relative;display:flex;flex-wrap:wrap;gap:10px;padding:18px 6px 12px;z-index:1}
:is(.rp,.rpb) .wf-cluster{appearance:none;border:0;background:#ffffff;color:var(--wf-ink);border-radius:0;clip-path:polygon(25% 0,75% 0,100% 50%,75% 100%,25% 100%,0 50%);min-width:116px;min-height:72px;padding:12px 18px;font:inherit;font-size:15px;font-weight:600;cursor:pointer;display:flex;flex-direction:column;justify-content:center;align-items:center;gap:2px;box-shadow:0 4px 12px rgba(15,23,42,0.06)}
:is(.rp,.rpb) .wf-cluster[aria-pressed="true"]{background:var(--wf-accent);color:#ffffff;border-color:var(--wf-accent)}
:is(.rp,.rpb) .wf-cluster b{font-size:14.5px;padding:2px 8px;border-radius:6px;background:var(--wf-soft);color:var(--wf-deep)}
:is(.rp,.rpb) .wf-cluster[aria-pressed="true"] b{background:rgba(255,255,255,0.22);color:#ffffff}
:is(.rp,.rpb) .wf-map-detail{position:relative;z-index:1;margin-top:8px;background:rgba(255,255,255,0.95);border:0.7px solid var(--wf-ring);border-radius:11px;padding:12px 15px;font-size:15.5px;color:var(--wf-ink);display:flex;flex-wrap:wrap;justify-content:space-between;gap:6px 14px}
:is(.rp,.rpb) .wf-cards{display:grid;grid-template-columns:repeat(auto-fit,minmax(230px,1fr));gap:16px}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-cards{grid-template-columns:1fr}
:is(.rp,.rpb) .wf-card{border:0.7px solid var(--wf-line);border-radius:12px;padding:18px;background:var(--wf-surface);display:flex;flex-direction:column;gap:14px}
:is(.rp,.rpb) .wf-card-top{display:flex;align-items:center;justify-content:space-between;gap:8px}
:is(.rp,.rpb) .wf-card-title{font-size:17px;font-weight:700;color:var(--wf-ink)}
:is(.rp,.rpb) .wf-badge{font-size:14.5px;font-weight:600;padding:3px 10px;border-radius:999px;background:var(--wf-soft);color:var(--wf-deep);white-space:nowrap}
:is(.rp,.rpb) .wf-badge[data-tone="ok"]{background:#dcfce7;color:#166534}
:is(.rp,.rpb) .wf-badge[data-tone="warn"]{background:#fef3c7;color:#92400e}
:is(.rp,.rpb) .wf-card-body{font-size:16px;color:var(--wf-muted);line-height:1.55}
:is(.rp,.rpb) .wf-form{display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));column-gap:18px;row-gap:22px;background:var(--wf-chrome);border:0.7px solid var(--wf-line);border-radius:12px;padding:20px}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-form{grid-template-columns:1fr;padding:18px;row-gap:18px}
:is(.rp,.rpb) .wf-field{display:flex;flex-direction:column;gap:6px}
:is(.rp,.rpb) .wf-field label{font-size:15px;font-weight:600;color:var(--wf-muted)}
:is(.rp,.rpb) .wf-input{background:var(--wf-surface);border:0.8px solid #cbd5e1;border-radius:8px;padding:9px 12px;font-size:16px;color:var(--wf-ink)}
:is(.rp,.rpb) .wf-alert{border-radius:12px;padding:15px 17px;border:0.8px solid var(--wf-ring);background:var(--wf-soft);display:flex;flex-direction:column;gap:6px}
:is(.rp,.rpb) .wf-alert[data-tone="warn"]{background:#fffbeb;border-color:#fde68a}
:is(.rp,.rpb) .wf-alert[data-tone="danger"]{background:#fef2f2;border-color:#fecaca}
:is(.rp,.rpb) .wf-alert strong{font-size:17px;color:var(--wf-ink)}
:is(.rp,.rpb) .wf-alert span{font-size:16px;color:var(--wf-muted);line-height:1.55}
:is(.rp,.rpb) .wf-mobile-nav{display:none;justify-content:space-around;padding:10px 8px 13px;border-top:0.7px solid var(--wf-line);background:var(--wf-chrome);font-size:14.5px;color:var(--wf-muted)}
:is(.rp,.rpb) .wf-mobile-nav span.is-active{color:var(--wf-accent);font-weight:700}
:is(.rp,.rpb) .wf-showcase[data-viewport="mobile"] .wf-mobile-nav{display:flex}
:is(.rp,.rpb) .wf-meta-foot{display:flex;flex-wrap:wrap;justify-content:space-between;gap:8px 14px;margin-top:14px;padding-top:12px;border-top:0.7px solid var(--wf-ring);font-size:15px;color:var(--wf-muted)}
:is(.rp,.rpb) .wf-meta-api{font-family:ui-monospace,SFMono-Regular,Menlo,monospace;color:var(--wf-deep)}
:is(.rp,.rpb) .wf-annos{column-count:2;column-gap:14px;margin-top:16px}
:is(.rp,.rpb) .wf-anno{break-inside:avoid;margin-bottom:14px;background:var(--wf-surface);border:0.8px solid var(--wf-line);border-radius:12px;padding:14px 16px;display:flex;align-items:flex-start;gap:12px;cursor:pointer;transition:border-color .18s ease,background .18s ease}
:is(.rp,.rpb) .wf-anno:hover,:is(.rp,.rpb) .wf-anno.is-hi{border-color:#93c5fd;background:var(--wf-mist)}
@media (max-width:640px){:is(.rp,.rpb) .wf-annos{column-count:1}}
:is(.rp,.rpb) .wf-anno-body{font-size:16px;line-height:1.55;color:var(--wf-muted)}
:is(.rp,.rpb) .wf-anno-body strong{display:block;font-size:16.5px;color:var(--wf-ink);margin-bottom:3px}
:is(.rp,.rpb) .wf-screen[hidden]{display:none}
:is(.rp,.rpb) .wf-state-overlay[hidden]{display:none}
:is(.rp,.rpb) .wf-overview[hidden]{display:none}
:is(.rp,.rpb) .wf-overview{position:relative;background-color:#fafcff;background-image:radial-gradient(#cbd5e1 1px,transparent 1px);background-size:20px 20px;border:0.8px solid var(--wf-ring);border-radius:18px;padding:28px 24px;overflow:hidden}
:is(.rp,.rpb) .wf-ov-svg{position:absolute;inset:0;width:100%;height:100%;pointer-events:none;z-index:3;overflow:visible}
:is(.rp,.rpb) .wf-ov-grid{position:relative;z-index:2;display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:60px 96px}
@media (max-width:860px){:is(.rp,.rpb) .wf-ov-grid{grid-template-columns:repeat(2,minmax(0,1fr));gap:52px 76px}}
@media (max-width:560px){:is(.rp,.rpb) .wf-ov-grid{grid-template-columns:1fr;gap:44px 0}}
:is(.rp,.rpb) .wf-ov-card{background:var(--wf-surface);border:0.84px solid #cfdbe9;border-radius:13px;padding:15px 16px;cursor:pointer;display:flex;flex-direction:column;gap:8px;box-shadow:0 2px 10px rgba(15,23,42,0.04);transition:border-color .16s ease,box-shadow .16s ease}
:is(.rp,.rpb) .wf-ov-card:hover{border-color:var(--wf-accent);box-shadow:0 6px 18px rgba(0,113,227,0.10)}
:is(.rp,.rpb) .wf-flow-lanes{display:flex;flex-direction:column;gap:0}
:is(.rp,.rpb) .wf-flow-start{max-width:360px;margin:0 auto}
:is(.rp,.rpb) .wf-flow-fork{height:54px;position:relative;margin:0 25%}
:is(.rp,.rpb) .wf-flow-fork:before{content:"";position:absolute;left:0;right:0;top:25px;border-top:1.2px solid #94a3b8}
:is(.rp,.rpb) .wf-flow-fork:after{content:"";position:absolute;left:50%;top:0;height:25px;border-left:1.2px solid #94a3b8}
:is(.rp,.rpb) .wf-flow-fork span{position:absolute;top:25px;height:29px;border-left:1.2px solid #94a3b8}
:is(.rp,.rpb) .wf-flow-fork span:first-child{left:0}:is(.rp,.rpb) .wf-flow-fork span:last-child{right:0}
:is(.rp,.rpb) .wf-flow-tracks{display:grid;grid-template-columns:1fr 1fr;gap:24px}
:is(.rp,.rpb) .wf-flow-lane{min-width:0;padding:0 12px}
:is(.rp,.rpb) .wf-flow-lane-title{font-size:17px;font-weight:700;margin:0 0 14px;color:var(--wf-ink);text-align:center}
:is(.rp,.rpb) .wf-flow-steps{display:flex;flex-direction:column;align-items:stretch;gap:0}
:is(.rp,.rpb) .wf-flow-step{max-width:380px;width:100%;margin:0 auto}
:is(.rp,.rpb) .wf-flow-arrow{display:block;height:34px;width:1.2px;background:#94a3b8;margin:0 auto;position:relative}
:is(.rp,.rpb) .wf-flow-arrow:after{content:"";position:absolute;bottom:0;left:-3px;border:4px solid transparent;border-top-color:#94a3b8;transform:translateY(4px)}
:is(.rp,.rpb) .wf-flow-options{display:grid;grid-template-columns:1fr 1fr;gap:14px;position:relative;padding-top:34px}
:is(.rp,.rpb) .wf-flow-options:before{content:"";position:absolute;top:16px;left:25%;right:25%;border-top:1.2px solid #94a3b8}
:is(.rp,.rpb) .wf-flow-options:after{content:"";position:absolute;top:0;left:50%;height:16px;border-left:1.2px solid #94a3b8}
:is(.rp,.rpb) .wf-flow-option{position:relative;min-width:0}
:is(.rp,.rpb) .wf-flow-option:before{content:"";position:absolute;top:-18px;left:50%;height:18px;border-left:1.2px solid #94a3b8}
:is(.rp,.rpb) .wf-flow-option:after{content:"";position:absolute;top:-5px;left:calc(50% - 3px);border:4px solid transparent;border-top-color:#94a3b8}
:is(.rp,.rpb) .wf-overview.wf-flow-svg-ready .wf-flow-fork:before,:is(.rp,.rpb) .wf-overview.wf-flow-svg-ready .wf-flow-fork:after,:is(.rp,.rpb) .wf-overview.wf-flow-svg-ready .wf-flow-fork span,:is(.rp,.rpb) .wf-overview.wf-flow-svg-ready .wf-flow-arrow,:is(.rp,.rpb) .wf-overview.wf-flow-svg-ready .wf-flow-arrow:after,:is(.rp,.rpb) .wf-overview.wf-flow-svg-ready .wf-flow-options:before,:is(.rp,.rpb) .wf-overview.wf-flow-svg-ready .wf-flow-options:after,:is(.rp,.rpb) .wf-overview.wf-flow-svg-ready .wf-flow-option:before,:is(.rp,.rpb) .wf-overview.wf-flow-svg-ready .wf-flow-option:after{border-color:transparent;background:transparent}
:is(.rp,.rpb) .wf-flow-bridge{display:block;margin:16px auto 0;text-align:center;color:var(--wf-deep);font-size:14px;font-weight:700}
@media(max-width:800px){:is(.rp,.rpb) .wf-flow-tracks{grid-template-columns:1fr;gap:28px}:is(.rp,.rpb) .wf-flow-fork{display:none}:is(.rp,.rpb) .wf-flow-lane{border-top:1px solid var(--wf-ring);padding-top:15px}}
:is(.rp,.rpb) .wf-ov-top{display:flex;align-items:center;justify-content:space-between;gap:8px}
:is(.rp,.rpb) .wf-ov-name{font-size:16.5px;font-weight:700;color:var(--wf-ink)}
:is(.rp,.rpb) .wf-ov-thumb{width:100%;height:110px;object-fit:cover;border-radius:8px;border:0.7px solid var(--wf-line);display:block}
:is(.rp,.rpb) .wf-ov-desc{font-size:15.5px;color:var(--wf-muted);line-height:1.5;margin:0}
:is(.rp,.rpb) .wf-ov-api{font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:14.5px;color:var(--wf-deep);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
:is(.rp,.rpb) .wf-ov-pill{fill:#ffffff;stroke:#cbd5e1;stroke-width:0.8}
:is(.rp,.rpb) .wf-ov-label{font-size:14px;font-weight:500;fill:#475569;font-family:system-ui,-apple-system,sans-serif}
@media (max-width:640px){:is(.rp,.rpb) .wf-split{grid-template-columns:1fr}:is(.rp,.rpb) .wf-stage{padding:12px}}
[data-theme="dark"] :is(.rp,.rpb) .wf-showcase{--wf-accent:#3b9eff;--wf-deep:#93c5fd;--wf-soft:#172554;--wf-mist:#111928;--wf-ring:#1e3a5f;--wf-ink:#f1f5f9;--wf-muted:#94a3b8;--wf-line:#273244;--wf-surface:#141821;--wf-chrome:#1a202c}
[data-theme="dark"] :is(.rp,.rpb) .wf-stage{background:linear-gradient(180deg,#111928 0%,#141821 100%)}
[data-theme="dark"] :is(.rp,.rpb) .wf-device{border-color:#263448}
[data-theme="dark"] :is(.rp,.rpb) .wf-map-box{background:radial-gradient(circle at 22% 28%,#172554 0%,#111928 70%)}
[data-theme="dark"] :is(.rp,.rpb) .wf-cluster{background:#1a202c;color:#f1f5f9}
[data-theme="dark"] :is(.rp,.rpb) .wf-map-detail{background:rgba(20,24,33,0.94)}
@media (prefers-reduced-motion:reduce){:is(.rp,.rpb) .wf-showcase *{transition:none!important}}
@media print{:is(.rp,.rpb) .wf-controls,:is(.rp,.rpb) .wf-tabs,:is(.rp,.rpb) .wf-state-bar{display:none!important}:is(.rp,.rpb) .wf-device{box-shadow:none}}
'''

JS = r'''
function rpInitWireframes(view){
  if(!view)return;
  view.querySelectorAll('[data-wf-showcase]').forEach(root=>{
    if(root.dataset.wfReady)return;
    root.dataset.wfReady='1';
    const tabs=[...root.querySelectorAll('[data-wf-tab]')];
    const screens=[...root.querySelectorAll('[data-wf-screen]')];
    const groupBtns=[...root.querySelectorAll('[data-wf-group]')];
    const vpBtns=[...root.querySelectorAll('[data-wf-vp]')];
    const pager=root.querySelector('[data-wf-count]');
    const prevBtn=root.querySelector('[data-wf-prev]');
    const nextBtn=root.querySelector('[data-wf-next]');
    const ovBtn=root.querySelector('[data-wf-overview-toggle]');
    const ovBox=root.querySelector('[data-wf-overview]');
    const ovSvg=root.querySelector('[data-wf-ov-svg]');
    const flowPauseBtn=root.querySelector('[data-wf-flow-pause]');
    const stageBox=root.querySelector('.wf-stage');
    const flows=JSON.parse(root.dataset.wfFlows||'[]');
    const reduced=matchMedia('(prefers-reduced-motion: reduce)').matches;
    const esc=s=>String(s||'').replace(/[&<>"']/g,m=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[m]));
    let activeGroup='all';
    let currentIdx=0;
    let previousIdx=0;
    let flowPaused=false;
    let flowInView=true;
    const isFlowOnly=root.dataset.wfMode==='user-flow';
    let overviewOn=isFlowOnly;
    const syncFlowMotion=()=>{
      if(!ovSvg||!ovSvg.pauseAnimations)return;
      if(flowPaused||reduced||document.hidden||!flowInView)ovSvg.pauseAnimations();
      else if(ovSvg.unpauseAnimations)ovSvg.unpauseAnimations();
    };
    const drawOverviewFlows=()=>{
      if(!ovBox||!ovSvg||ovBox.hidden)return;
      const br=ovBox.getBoundingClientRect();
      if(br.width<10)return;
      ovSvg.setAttribute('viewBox',`0 0 ${br.width} ${br.height}`);
      const uid=root.id||'wf';
      const parts=[`<defs><marker id="${uid}-arr" markerWidth="7" markerHeight="7" refX="6" refY="3.5" orient="auto"><path d="M1,1 L6,3.5 L1,6" fill="none" stroke="#94a3b8" stroke-width="1.2" stroke-linecap="round" stroke-linejoin="round"/></marker></defs>`];
      if(ovBox.querySelector('.wf-flow-lanes')){
        const cards=[...ovBox.querySelectorAll('[data-wf-ov-card]')];
        const mobile=ovBox.querySelector('.wf-flow-tracks')?.getBoundingClientRect().width<800;
        flows.forEach((fl,idx)=>{
          const a=cards.find(el=>el.dataset.wfOvCard===fl.from);
          const b=cards.find(el=>el.dataset.wfOvCard===fl.to);
          if(!a||!b)return;
          const ar=a.getBoundingClientRect(),tr=b.getBoundingClientRect();
          const cx=r=>r.left+r.width/2-br.left,top=r=>r.top-br.top,bottom=r=>r.bottom-br.top;
          const point=(x,y)=>`${x.toFixed(1)},${y.toFixed(1)}`;
          let d;
          if(tr.top<ar.top){
            // A return/merge edge uses the clear gutter between the two tracks.
            const left=ar.right-br.left+3,right=tr.left-br.left-5;
            const gutter=(left+right)/2;
            d=`M${point(left,ar.top+ar.height/2-br.top)} L${point(gutter,ar.top+ar.height/2-br.top)} L${point(gutter,tr.top+tr.height/2-br.top)} L${point(right,tr.top+tr.height/2-br.top)}`;
          }else if(mobile&&tr.top-ar.bottom>250){
            const gutter=br.width-15;
            d=`M${point(ar.right-br.left,ar.top+ar.height/2-br.top)} L${point(gutter,ar.top+ar.height/2-br.top)} L${point(gutter,tr.top+tr.height/2-br.top)} L${point(tr.right-br.left+4,tr.top+tr.height/2-br.top)}`;
          }else{
            const sx=cx(ar),sy=bottom(ar),tx=cx(tr),ty=top(tr)-5;
            const midY=(sy+ty)/2;
            d=Math.abs(tx-sx)<8?`M${point(sx,sy)} L${point(tx,ty)}`:
              `M${point(sx,sy)} L${point(sx,midY)} L${point(tx,midY)} L${point(tx,ty)}`;
          }
          parts.push(`<path d="${d}" fill="none" stroke="#94a3b8" stroke-width="1.2" stroke-linecap="round" stroke-linejoin="round" marker-end="url(#${uid}-arr)"/>`);
          if(!reduced)parts.push(`<circle r="2.4" fill="#3b82f6" opacity="0.7"><animateMotion path="${d}" dur="6.4s" begin="-${((idx*1.6)%6.4).toFixed(1)}s" repeatCount="indefinite" calcMode="linear" keyTimes="0;0.18;0.82;1" keyPoints="0;0.28;0.72;1"/></circle>`);
        });
        ovSvg.innerHTML=parts.join('');ovBox.classList.add('wf-flow-svg-ready');syncFlowMotion();return;
      }
      const rowLanes={};
      flows.forEach((fl,idx)=>{
        const a=ovBox.querySelector('[data-wf-ov-card="'+fl.from+'"]');
        const b=ovBox.querySelector('[data-wf-ov-card="'+fl.to+'"]');
        if(!a||!b||a.hidden||b.hidden)return;
        const ar=a.getBoundingClientRect(),br2=b.getBoundingClientRect();
        const sameRow=Math.abs(ar.top-br2.top)<40;
        let sx,sy,tx,ty,d,mx,my;
        if(sameRow){
          const right=br2.left>=ar.left;
          const gap=right?(br2.left-ar.right):(ar.left-br2.right);
          if(gap<160){
            sx=(right?ar.right+2:ar.left-2)-br.left;sy=ar.top+ar.height/2-br.top;
            tx=(right?br2.left-4:br2.right+4)-br.left;ty=br2.top+br2.height/2-br.top;
            d=`M${sx.toFixed(1)},${sy.toFixed(1)} L${tx.toFixed(1)},${ty.toFixed(1)}`;
            mx=(sx+tx)/2;my=sy-18;
          }else{
            sx=ar.left+ar.width/2-br.left;sy=ar.top-2-br.top;
            tx=br2.left+br2.width/2-br.left;ty=br2.top-4-br.top;
            const topY=Math.min(sy,ty)-22;
            d=`M${sx.toFixed(1)},${sy.toFixed(1)} L${sx.toFixed(1)},${topY.toFixed(1)} L${tx.toFixed(1)},${topY.toFixed(1)} L${tx.toFixed(1)},${ty.toFixed(1)}`;
            mx=(sx+tx)/2;my=topY;
          }
        }else{
          const rk=Math.round(ar.bottom/40)+'-'+Math.round(br2.top/40);
          const ln=rowLanes[rk]||0;rowLanes[rk]=ln+1;
          const off=(ln===0?-14:(ln===1?14:(ln%2===0?-22:22)));
          sx=ar.left+ar.width/2-br.left;sy=ar.bottom+2-br.top;
          tx=br2.left+br2.width/2-br.left;ty=br2.top-4-br.top;
          const midY=(sy+ty)/2+off;
          d=`M${sx.toFixed(1)},${sy.toFixed(1)} L${sx.toFixed(1)},${midY.toFixed(1)} L${tx.toFixed(1)},${midY.toFixed(1)} L${tx.toFixed(1)},${ty.toFixed(1)}`;
          mx=(sx+tx)/2;my=midY;
        }
        parts.push(`<path d="${d}" fill="none" stroke="#94a3b8" stroke-width="1.2" marker-end="url(#${uid}-arr)"/>`);
        if(fl.label){
          const lb=esc(fl.label),pw=Math.max(48,fl.label.length*11+16);
          parts.push(`<rect class="wf-ov-pill" x="${(mx-pw/2).toFixed(1)}" y="${(my-11.5).toFixed(1)}" width="${pw}" height="23" rx="6"/>`);
          parts.push(`<text class="wf-ov-label" x="${mx.toFixed(1)}" y="${(my+4.5).toFixed(1)}" text-anchor="middle">${lb}</text>`);
        }
        if(!reduced){
          parts.push(`<circle r="2.4" fill="#3b82f6" opacity="0.7"><animateMotion path="${d}" dur="6.4s" begin="-${((idx*1.6)%6.4).toFixed(1)}s" repeatCount="indefinite" calcMode="linear" keyTimes="0;0.18;0.82;1" keyPoints="0;0.28;0.72;1"/></circle>`);
        }
      });
      ovSvg.innerHTML=parts.join('');
      syncFlowMotion();
    };
    if(flowPauseBtn){
      flowPauseBtn.addEventListener('click',()=>{
        flowPaused=!flowPaused;
        flowPauseBtn.setAttribute('aria-pressed',String(flowPaused));
        flowPauseBtn.textContent=flowPaused?'흐름 재생':'흐름 일시정지';
        syncFlowMotion();
      });
    }
    const setOverview=on=>{
      if(isFlowOnly)return;
      overviewOn=Boolean(on);
      if(ovBtn)ovBtn.setAttribute('aria-pressed',String(overviewOn));
      if(ovBox)ovBox.hidden=!overviewOn;
      if(stageBox)stageBox.hidden=overviewOn;
      if(overviewOn)requestAnimationFrame(drawOverviewFlows);
    };
    if(ovBtn)ovBtn.addEventListener('click',()=>setOverview(!overviewOn));
    if(ovBox){
      if('IntersectionObserver'in window)new IntersectionObserver(entries=>{
        flowInView=entries[0]?.isIntersecting??true;syncFlowMotion();
      },{threshold:0.05}).observe(ovBox);
      document.addEventListener('visibilitychange',syncFlowMotion);
      ovBox.querySelectorAll('[data-wf-ov-idx]').forEach(c=>{
        c.addEventListener('click',()=>{
          const idx=parseInt(c.dataset.wfOvIdx,10)||0;
          if(isFlowOnly){
            const tid=root.dataset.wfTarget;
            const target=(tid?document.getElementById(tid):null)||document.querySelector('[data-wf-showcase][data-wf-mode="wireframe"]');
            if(target){
              const code=c.dataset.wfOvCard||'';
              const tab=[...target.querySelectorAll('[data-wf-tab]')].find(t=>(t.textContent||'').includes(code));
              if(tab)tab.click();
              target.scrollIntoView({behavior:reduced?'auto':'smooth',block:'start'});
            }
          }else{
            showScreen(idx);setOverview(false);
          }
        });
      });
      if('ResizeObserver'in window)new ResizeObserver(()=>requestAnimationFrame(drawOverviewFlows)).observe(ovBox);
      if(isFlowOnly)requestAnimationFrame(drawOverviewFlows);
    }
    const visibleIndices=()=>tabs.map((t,i)=>({t,i})).filter(x=>activeGroup==='all'||x.t.dataset.group===activeGroup).map(x=>x.i);
    const showScreen=idx=>{
      let vis=visibleIndices();
      if(!vis.length){
        activeGroup='all';
        groupBtns.forEach(b=>b.setAttribute('aria-pressed',String((b.dataset.wfGroup||'all')==='all')));
        vis=visibleIndices();
      }
      if(!vis.length)return;
      if(!vis.includes(idx)){
        activeGroup='all';
        groupBtns.forEach(b=>b.setAttribute('aria-pressed',String((b.dataset.wfGroup||'all')==='all')));
      }
      const activeVis=visibleIndices();
      if(currentIdx!==idx)previousIdx=currentIdx;
      currentIdx=idx;
      tabs.forEach((t,i)=>{
        const ok=activeVis.includes(i);
        t.hidden=!ok;
        t.setAttribute('aria-selected',String(i===idx));
      });
      screens.forEach((s,i)=>{s.hidden=(i!==idx);});
      if(pager)pager.textContent=(activeVis.indexOf(idx)+1)+' / '+activeVis.length;
    };
    const jumpToCode=code=>{
      const idx=tabs.findIndex((t,i)=>String(i)===code||(t.textContent||'').includes(code));
      if(idx>=0)showScreen(idx);
    };
    tabs.forEach((t,i)=>{t.addEventListener('click',()=>showScreen(i));});
    groupBtns.forEach(btn=>{
      btn.addEventListener('click',()=>{
        activeGroup=(btn.dataset.wfGroup||'all').toLowerCase();
        groupBtns.forEach(b=>b.setAttribute('aria-pressed',String(b===btn)));
        showScreen(visibleIndices()[0]??0);
      });
    });
    vpBtns.forEach(btn=>{
      btn.addEventListener('click',()=>{
        const vp=btn.dataset.wfVp||'desktop';
        root.dataset.viewport=vp;
        vpBtns.forEach(b=>b.setAttribute('aria-pressed',String(b===btn)));
      });
    });
    if(prevBtn)prevBtn.addEventListener('click',()=>{
      const vis=visibleIndices();if(!vis.length)return;
      const pos=vis.indexOf(currentIdx);
      showScreen(vis[(pos-1+vis.length)%vis.length]);
    });
    if(nextBtn)nextBtn.addEventListener('click',()=>{
      const vis=visibleIndices();if(!vis.length)return;
      const pos=vis.indexOf(currentIdx);
      showScreen(vis[(pos+1)%vis.length]);
    });
    screens.forEach(scr=>{
      const closeDrawer=()=>scr.dataset.wfReturnScreen==='previous'?showScreen(previousIdx):jumpToCode(scr.dataset.wfReturnScreen||'');
      scr.querySelectorAll('[data-wf-close-drawer]').forEach(btn=>btn.addEventListener('click',closeDrawer));
      const drawerBackdrop=scr.querySelector('.wf-drawer-bg');
      if(drawerBackdrop)drawerBackdrop.addEventListener('click',closeDrawer);
      const stateBtns=[...scr.querySelectorAll('[data-wf-state-btn]')];
      const overlays=[...scr.querySelectorAll('[data-wf-state-overlay]')];
      const stateDescs=[...scr.querySelectorAll('[data-wf-state-desc]')];
      const stateCanvases=[...scr.querySelectorAll('[data-wf-state-canvas]')];
      const normalCanvases=[...scr.querySelectorAll('[data-wf-normal-canvas]')];
      stateBtns.forEach(btn=>{
        btn.addEventListener('click',()=>{
          const st=btn.dataset.wfStateBtn;
          stateBtns.forEach(b=>b.setAttribute('aria-pressed',String(b===btn)));
          stateDescs.forEach(d=>{d.hidden=(d.dataset.wfStateDesc!==st);});
          const hasCustomState=stateCanvases.some(c=>c.dataset.wfStateCanvas===st);
          stateCanvases.forEach(c=>{c.hidden=(c.dataset.wfStateCanvas!==st);});
          normalCanvases.forEach(nc=>{nc.hidden=hasCustomState;});
          overlays.forEach(ov=>{ov.hidden=hasCustomState||(ov.dataset.wfStateOverlay!==st);});
        });
      });
      const pins=[...scr.querySelectorAll('[data-wf-pin]')];
      const annos=[...scr.querySelectorAll('[data-wf-anno]')];
      const highlightPin=p=>{
        pins.forEach(el=>{
          const panel=el.closest('.wf-panel,.wf-card,[data-wf-zone]');
          if(panel)panel.classList.toggle('is-hi',el.dataset.wfPin===p);
        });
        annos.forEach(el=>el.classList.toggle('is-hi',el.dataset.wfAnno===p));
      };
      pins.forEach(p=>p.addEventListener('click',()=>highlightPin(p.dataset.wfPin)));
      annos.forEach(a=>a.addEventListener('click',()=>highlightPin(a.dataset.wfAnno)));
      scr.querySelectorAll('[data-wf-map]').forEach(mapEl=>{
        const clusters=[...mapEl.querySelectorAll('[data-wf-cluster]')];
        const detail=mapEl.querySelector('[data-wf-map-detail]');
        const panes=[...scr.querySelectorAll('[data-wf-cluster-pane]')];
        clusters.forEach(c=>{
          c.addEventListener('click',()=>{
            clusters.forEach(x=>x.setAttribute('aria-pressed',String(x===c)));
            if(detail&&c.dataset.label){
              detail.innerHTML='<strong>'+esc(c.dataset.label)+'</strong><span>'+esc(c.dataset.detail||'')+'</span><strong>'+esc(c.dataset.metric||'')+'</strong>';
            }
            const targetPane=c.dataset.clusterTarget;
            if(targetPane&&panes.length){
              panes.forEach(pn=>{pn.hidden=(pn.dataset.wfClusterPane!==targetPane);});
            }
          });
        });
      });
      const subtabGroups=new Map();
      scr.querySelectorAll('[data-wf-subtab]').forEach(stBtn=>{
        const grp=stBtn.dataset.wfSubgroup||'default';
        if(!subtabGroups.has(grp))subtabGroups.set(grp,[]);
        subtabGroups.get(grp).push(stBtn);
      });
      subtabGroups.forEach((btns,grp)=>{
        btns.forEach(b=>{
          b.addEventListener('click',()=>{
            const target=b.dataset.wfSubtab;
            btns.forEach(x=>x.setAttribute('aria-selected',String(x===b)));
            scr.querySelectorAll('[data-wf-subpane]').forEach(pn=>{
              if((pn.dataset.wfSubgroup||'default')===grp){
                pn.hidden=(pn.dataset.wfSubpane!==target);
              }
            });
          });
        });
      });
      scr.querySelectorAll('[data-wf-jump-screen]').forEach(jb=>{
        jb.addEventListener('click',()=>{
          const targetCode=jb.dataset.wfJumpScreen;
          jumpToCode(targetCode);
        });
      });
    });
    root.addEventListener('keydown',e=>{
      if(e.key==='Escape'){
        const active=screens[currentIdx];
        if(active&&active.querySelector('.wf-drawer-pane')&&active.dataset.wfReturnScreen){
          if(active.dataset.wfReturnScreen==='previous')showScreen(previousIdx);
          else jumpToCode(active.dataset.wfReturnScreen);
          e.preventDefault();
        }
      }
    });
    showScreen(0);
  });
}
'''


def _e(value: Any) -> str:
    return escape(str(value or ""), quote=True)


def _safe_id(value: str) -> str:
    return re.sub(r"[^a-zA-Z0-9_-]", "-", str(value or "wf")).strip("-") or "wf"


_FORBIDDEN_TAG_RE = re.compile(
    r"<\s*(?:script|iframe|object|embed|applet|meta|link|base)\b[^>]*>.*?<\s*/\s*(?:script|iframe|object|embed|applet|meta|link|base)\s*>|"
    r"<\s*/?\s*(?:script|iframe|object|embed|applet|meta|link|base)\b[^>]*>",
    re.IGNORECASE | re.DOTALL,
)
_INLINE_EVENT_RE = re.compile(r"""\s+on[a-zA-Z]+\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)""", re.IGNORECASE)
_UNSAFE_URL_RE = re.compile(r"""((?:href|src|xlink:href)\s*=\s*["'])\s*(?:javascript:|vbscript:|data:text/html)[^"']*""", re.IGNORECASE)


def _sanitize_wireframe_html(raw: Any) -> str:
    """Allow expressive LLM-authored HTML/SVG/CSS payload while enforcing XSS/script safety invariants."""
    text = str(raw or "")
    if not text.strip():
        return ""
    text = _FORBIDDEN_TAG_RE.sub("", text)
    text = _INLINE_EVENT_RE.sub("", text)
    text = _UNSAFE_URL_RE.sub(r"\1#", text)
    return text


def _sanitize_wireframe_css(raw: Any) -> str:
    text = str(raw or "")
    if not text.strip():
        return ""
    text = re.sub(r"</?\s*style[^>]*>|<\s*script[^>]*>", "", text, flags=re.IGNORECASE)
    text = re.sub(r"@import\b[^;]*;", "", text, flags=re.IGNORECASE)
    text = re.sub(r"expression\s*\(|javascript\s*:", "", text, flags=re.IGNORECASE)
    return text


def _render_cta(cta: dict[str, Any] | None) -> str:
    if not isinstance(cta, dict):
        return ""
    label = _e(cta.get("label", ""))
    variant = _e(cta.get("variant", "primary"))
    target = cta.get("targetScreen")
    if target:
        return f'<button type="button" class="wf-cta {variant}" data-wf-jump-screen="{_e(target)}">{label}</button>'
    return f'<span class="wf-cta {variant}">{label}</span>'


def _render_section_part(sec: dict[str, Any]) -> str:
    kind = sec.get("kind") or sec.get("type") or "split"
    if kind == "split":
        cols_html = []
        for col in sec.get("columns", []):
            pin = col.get("pin")
            pin_html = f'<button type="button" class="wf-pin" data-wf-pin="{_e(pin)}" title="주석 #{_e(pin)} 보기">{_e(pin)}</button>' if pin is not None else ""
            st = col.get("status")
            st_html = f'<span class="wf-status" data-tone="{_e(st.get("tone", "muted"))}"><i></i>{_e(st.get("label", ""))}</span>' if isinstance(st, dict) else ""
            rows_html = "".join(
                f'<div class="wf-kv"><span class="wf-kv-k">{_e(r.get("label", ""))}</span><span class="wf-kv-v" data-tone="{_e(r.get("tone", ""))}">{_e(r.get("value", ""))}</span></div>'
                for r in col.get("rows", [])
            )
            cta = col.get("cta")
            cta_html = _render_cta(cta)
            cols_html.append(
                f'<div class="wf-panel"><div class="wf-panel-head"><span class="wf-panel-title">{pin_html}{_e(col.get("title", ""))}</span>{st_html}</div>'
                f'<div class="wf-kv-list">{rows_html}</div>{cta_html}</div>'
            )
        return f'<div class="wf-split">{"".join(cols_html)}</div>'

    if kind == "map":
        clusters = sec.get("clusters", [])
        active_c = next((c for c in clusters if c.get("active")), clusters[0] if clusters else None)
        has_xy = any("x" in c and "y" in c for c in clusters)
        default_xy = [(28, 72), (68, 56), (72, 26), (26, 26), (50, 42)]
        pins_html = "".join(
            f'<button type="button" class="wf-cluster{" wf-map-pin-abs" if has_xy or True else ""}" '
            f'style="left:{int(c.get("x", default_xy[idx % len(default_xy)][0]))}%;top:{int(c.get("y", default_xy[idx % len(default_xy)][1]))}%" '
            f'data-wf-cluster="1" aria-pressed="{"true" if c is active_c else "false"}" '
            f'data-label="{_e(c.get("label", ""))}" data-detail="{_e(c.get("detail", ""))}" data-metric="{_e(c.get("metric", ""))}">'
            f'{_e(c.get("label", ""))}<b>{_e(c.get("count", ""))}</b></button>'
            for idx, c in enumerate(clusters)
        )
        landmarks_html = "".join(
            f'<span class="wf-map-landmark" style="left:{int(lm.get("x", 50))}%;top:{int(lm.get("y", 50))}%">{_e(lm.get("label", ""))}</span>'
            for lm in (sec.get("landmarks") or [])
        )
        det_html = ""
        if active_c:
            det_html = f'<div class="wf-map-detail" data-wf-map-detail><strong>{_e(active_c.get("label", ""))}</strong><span>{_e(active_c.get("detail", ""))}</span><strong>{_e(active_c.get("metric", ""))}</strong></div>'
        top_html = ""
        if sec.get("searchPlaceholder") or sec.get("filters"):
            srch = f'<div class="wf-map-search">🔍 {_e(sec.get("searchPlaceholder", ""))}</div>' if sec.get("searchPlaceholder") else ""
            flts = "".join(f'<span class="wf-map-chip{" is-on" if idx == 0 else ""}">{_e(f)}</span>' for idx, f in enumerate(sec.get("filters") or []))
            top_html = f'<div class="wf-map-top">{srch}<div class="wf-map-filters">{flts}</div></div>'
        map_svg = (
            '<svg class="wf-map-svg" viewBox="0 0 600 360" preserveAspectRatio="none" aria-hidden="true">'
            '<rect width="600" height="360" fill="#f3f6f4"/>'
            '<polygon points="95,18 170,58 170,142 95,182 20,142 20,58" fill="#e6efe6"/>'
            '<polygon points="315,112 390,152 390,236 315,276 240,236 240,152" fill="#e6efe6"/>'
            '<polygon points="505,168 580,208 580,292 505,332 430,292 430,208" fill="#e8eef5"/>'
            '<path d="M0,125 Q220,105 600,145" fill="none" stroke="#ffffff" stroke-width="14"/>'
            '<path d="M0,125 Q220,105 600,145" fill="none" stroke="#dde4e0" stroke-width="1.5"/>'
            '<path d="M185,0 Q200,180 245,360" fill="none" stroke="#ffffff" stroke-width="12"/>'
            '<path d="M415,0 Q395,180 430,360" fill="none" stroke="#ffffff" stroke-width="10"/>'
            '<path d="M0,255 Q310,235 600,275" fill="none" stroke="#ffffff" stroke-width="9"/>'
            '<polygon points="105,120 355,105 465,165 420,265 120,255" fill="rgba(0,113,227,0.04)" stroke="#94a3b8" stroke-width="1.4" stroke-dasharray="5 5"/>'
            '</svg>'
        )
        foot_html = f'<div class="wf-map-foot">{_e(sec.get("footnote", ""))}</div>' if sec.get("footnote") else ""
        map_box = f'<div class="wf-map-box" data-wf-map>{map_svg}{top_html}<div class="wf-map-canvas">{landmarks_html}{pins_html}</div>{det_html}{foot_html}</div>'
        side = sec.get("sidePanel")
        if isinstance(side, dict):
            s_rows = "".join(
                f'<div class="wf-kv"><span class="wf-kv-k">{_e(r.get("label", ""))}</span><span class="wf-kv-v" data-tone="{_e(r.get("tone", ""))}">{_e(r.get("value", ""))}</span></div>'
                for r in side.get("rows", [])
            )
            s_cta = side.get("cta")
            s_cta_html = _render_cta(s_cta)
            s_meta = f'<span class="wf-status" data-tone="accent"><i></i>{_e(side.get("meta", ""))}</span>' if side.get("meta") else ""
            side_html = f'<div class="wf-panel"><div class="wf-panel-head"><span class="wf-panel-title">{_e(side.get("title", ""))}</span>{s_meta}</div><div class="wf-kv-list">{s_rows}</div>{s_cta_html}</div>'
            return f'<div class="wf-map-wrap">{map_box}{side_html}</div>'
        return map_box

    if kind == "range":
        pct = max(5, min(95, int(sec.get("markerPct", 55))))
        note_html = f'<div class="wf-alert" data-tone="warn"><span>{_e(sec["note"])}</span></div>' if sec.get("note") else ""
        cta = sec.get("cta")
        cta_html = _render_cta(cta)
        return (
            f'<div class="wf-range-box">'
            f'<div class="wf-range-title">{_e(sec.get("title", "분포 비교"))}</div>'
            f'<div class="wf-range-track-wrap">'
            f'<div class="wf-range-tag" style="left:{pct}%">{_e(sec.get("markerLabel", ""))}</div>'
            f'<div class="wf-range-track"><div class="wf-range-fill"></div><div class="wf-range-dot" style="left:{pct}%"></div></div>'
            f'</div>'
            f'<div class="wf-range-axis"><span>{_e(sec.get("minLabel", ""))}</span><span>{_e(sec.get("midLabel", ""))}</span><span>{_e(sec.get("maxLabel", ""))}</span></div>'
            f'{note_html}{cta_html}'
            f'</div>'
        )

    if kind == "cards":
        cards = []
        for it in sec.get("items", []):
            pin = it.get("pin")
            pin_html = f'<button type="button" class="wf-pin" data-wf-pin="{_e(pin)}">{_e(pin)}</button>' if pin is not None else ""
            badge = f'<span class="wf-badge" data-tone="{_e(it.get("tone", "accent"))}">{_e(it.get("badge", ""))}</span>' if it.get("badge") else ""
            meta = f'<div style="font-size:15px;color:var(--wf-muted)">{_e(it.get("meta", ""))}</div>' if it.get("meta") else ""
            card_cta = _render_cta(it.get("cta"))
            cards.append(
                f'<div class="wf-card"><div class="wf-card-top"><span class="wf-card-title">{pin_html} {_e(it.get("title", ""))}</span>{badge}</div>'
                f'<div class="wf-card-body">{_e(it.get("summary", ""))}</div>{meta}{card_cta}</div>'
            )
        return f'<div class="wf-cards">{"".join(cards)}</div>'

    if kind == "form":
        fields = "".join(
            f'<div class="wf-field"><label>{_e(f.get("label", ""))}</label><div class="wf-input">{_e(f.get("value") or f.get("placeholder") or "")}</div></div>'
            for f in sec.get("fields", [])
        )
        cta = sec.get("cta")
        cta_html = f'<div style="grid-column:1/-1">{_render_cta(cta)}</div>' if isinstance(cta, dict) else ""
        return f'<div class="wf-form">{fields}{cta_html}</div>'

    if kind == "table":
        hdr = "".join(f'<th style="text-align:left;padding:9px 12px;border-bottom:1px solid var(--wf-line);font-size:15px;color:var(--wf-muted)">{_e(h)}</th>' for h in sec.get("headers", []))
        rows = "".join(
            "<tr>" + "".join(f'<td style="padding:9px 12px;border-bottom:0.7px solid var(--wf-line);font-size:16px">{_e(c)}</td>' for c in r) + "</tr>"
            for r in sec.get("rows", [])
        )
        return f'<div style="overflow-x:auto"><table style="width:100%;border-collapse:collapse"><thead><tr>{hdr}</tr></thead><tbody>{rows}</tbody></table></div>'

    if kind == "alert":
        return f'<div class="wf-alert" data-tone="{_e(sec.get("tone", "info"))}"><strong>{_e(sec.get("title", ""))}</strong><span>{_e(sec.get("text", ""))}</span></div>'

    if sec.get("html"):
        return _sanitize_wireframe_html(sec["html"])

    # Never silently drop unknown section schemas
    fallback_rows = "".join(
        f'<div class="wf-kv"><span class="wf-kv-k">{_e(k)}</span><span class="wf-kv-v">{_e(str(v)[:140])}</span></div>'
        for k, v in sec.items() if k not in ("kind", "type")
    )
    return f'<div class="wf-panel"><div class="wf-kv-list">{fallback_rows}</div></div>' if fallback_rows else ""


def render_wireframe_showcase(block: dict[str, Any]) -> str:
    uid = _safe_id(block.get("id", "wireframe"))
    theme_key = str(block.get("theme", "editorial-blue"))
    palette = dict(THEME_ACCENTS.get(theme_key, THEME_ACCENTS["editorial-blue"]))
    if block.get("accent") and re.fullmatch(r"#[0-9a-fA-F]{3,8}", str(block["accent"]).strip()):
        palette["accent"] = str(block["accent"]).strip()
    style_vars = f"--wf-accent:{palette['accent']};--wf-deep:{palette['deep']};--wf-soft:{palette['soft']};--wf-mist:{palette['mist']};--wf-ring:{palette['ring']}"
    default_vp = "mobile" if block.get("defaultViewport") == "mobile" else "desktop"

    screens = list(block.get("screens") or [])
    if not screens:
        return ""
    assistant_entry = block.get("assistantEntry") if isinstance(block.get("assistantEntry"), dict) else {}

    groups = list(block.get("groups") or [])
    groups_html = ""
    if groups:
        groups_html = '<div class="wf-groups">' + "".join(
            f'<button type="button" class="wf-pill" data-wf-group="{_e(str(g.get("id", "all")).lower())}" aria-pressed="{"true" if idx == 0 else "false"}">{_e(g.get("label", ""))}</button>'
            for idx, g in enumerate(groups)
        ) + "</div>"

    tabs_html = '<div class="wf-tabs" role="tablist">' + "".join(
        f'<button type="button" class="wf-tab" role="tab" data-wf-tab="{i}" data-group="{_e(str(s.get("group", "all")).lower())}" aria-selected="{"true" if i == 0 else "false"}">'
        f'<span class="wf-tab-code">{_e(s.get("code") or s.get("id") or f"S-{i+1:02d}")}</span>{_e(s.get("name", ""))}</button>'
        for i, s in enumerate(screens)
    ) + "</div>"

    screens_html = []
    for i, s in enumerate(screens):
        code = s.get("code") or s.get("id") or f"S-{i+1:02d}"
        states = list(s.get("states") or ["Normal"])
        variants = s.get("stateVariants") or {}
        state_descs_cfg = s.get("stateDescriptions") or {}

        state_bar = ""
        state_desc_html = ""
        if len(states) > 1:
            state_bar = '<div class="wf-state-bar"><span class="wf-state-label">화면 상태</span>' + "".join(
                f'<button type="button" class="wf-state-btn" data-wf-state-btn="{_e(st)}" aria-pressed="{"true" if j == 0 else "false"}">{_e(st)}</button>'
                for j, st in enumerate(states)
            ) + "</div>"
            desc_items = []
            for j, st in enumerate(states):
                desc_text = state_descs_cfg.get(st)
                if not desc_text and isinstance(variants.get(st), dict):
                    bn = variants[st].get("banner") or {}
                    desc_text = bn.get("text") or bn.get("title")
                if not desc_text:
                    desc_text = DEFAULT_STATE_DESCRIPTIONS.get(st, f"{st} 상태 화면을 표시합니다.")
                desc_items.append(
                    f'<div class="wf-state-desc" data-wf-state-desc="{_e(st)}"{" hidden" if j > 0 else ""}>'
                    f'<strong>{_e(st)}</strong><span>{_e(desc_text)}</span></div>'
                )
            state_desc_html = "".join(desc_items)

        overlays = []
        for st_name, st_cfg in variants.items():
            if not isinstance(st_cfg, dict):
                continue
            bn = st_cfg.get("banner") or {}
            cta_s = f'<span class="wf-cta primary" style="margin-top:8px">{_e(st_cfg["cta"])}</span>' if st_cfg.get("cta") else ""
            overlays.append(
                f'<div class="wf-state-overlay" data-wf-state-overlay="{_e(st_name)}" hidden>'
                f'<div class="wf-alert" data-tone="{_e(bn.get("tone", "info"))}"><strong>{_e(bn.get("title", st_name))}</strong>'
                f'<span>{_e(bn.get("text", ""))}</span>{cta_s}</div></div>'
            )

        tb = s.get("topbar") or {}
        nav_items = list(tb.get("nav") or [])
        active_nav = tb.get("active") or (nav_items[0] if nav_items else "")
        brand_name = tb.get("brand") or s.get("name") or "App"
        brand_mark = brand_name[:1]
        topbar_html = ""
        if tb:
            nav_spans = "".join(
                f'<span class="{"is-active" if n == active_nav else ""}">{_e(n)}</span>'
                for n in nav_items
            )
            topbar_html = (
                f'<div class="wf-app-top"><span class="wf-brand"><i class="wf-brand-mark">{_e(brand_mark)}</i>{_e(brand_name)}</span>'
                f'<div class="wf-app-nav">{nav_spans}</div>'
                f'<span class="wf-app-meta">{_e(tb.get("meta", ""))}</span></div>'
            )
        mobile_nav_html = ""
        if nav_items:
            mobile_nav_html = '<div class="wf-mobile-nav">' + "".join(
                f'<span class="{"is-active" if n == active_nav else ""}">{_e(n)}</span>'
                for n in nav_items[:4]
            ) + "</div>"

        hero = s.get("hero") or {}
        hero_html = f'<div class="wf-hero"><h4>{_e(hero.get("title", ""))}</h4><p>{_e(hero.get("subtitle", ""))}</p></div>' if hero else ""

        kpis = s.get("kpis") or []
        kpis_html = ""
        if kpis:
            kpis_html = '<div class="wf-kpis">' + "".join(
                f'<div class="wf-kpi{" is-hi" if k.get("highlight") else ""}"><div class="wf-kpi-l">{_e(k.get("label", ""))}</div>'
                f'<div class="wf-kpi-v">{_e(k.get("value", ""))}</div>'
                f'<div class="wf-kpi-s">{_e(k.get("sub", ""))}</div></div>'
                for k in kpis
            ) + "</div>"

        sec_parts = "".join(_render_section_part(p) for p in s.get("sections", []))
        custom_html = _sanitize_wireframe_html(s.get("html") or s.get("componentHtml") or "")
        state_html_cfg = s.get("stateHtml") if isinstance(s.get("stateHtml"), dict) else {}
        state_canvases_html = "".join(
            f'<div class="wf-state-canvas" data-wf-state-canvas="{_e(st_k)}" hidden>{_sanitize_wireframe_html(st_v)}</div>'
            for st_k, st_v in state_html_cfg.items()
            if str(st_v or "").strip()
        )

        frame = str(s.get("frame") or "browser").strip().lower()
        if frame not in ("browser", "split-workspace", "component", "modal", "drawer"):
            frame = "browser"

        normal_inner = custom_html if custom_html else f"{hero_html}{kpis_html}{sec_parts}"
        if custom_html and frame == "split-workspace":
            body_inner = f'{"".join(overlays)}<div class="wf-custom-canvas" data-wf-normal-canvas>{normal_inner}</div>{state_canvases_html}'
            viewport_content = f'{topbar_html}<div class="wf-body">{body_inner}</div>{mobile_nav_html}'
        elif frame == "modal":
            modal_body = f'<div class="wf-body">{"".join(overlays)}<div class="wf-custom-canvas" data-wf-normal-canvas>{normal_inner}</div>{state_canvases_html}</div>'
            viewport_content = f'<div class="wf-modal-shell">{modal_body}</div>'
        elif frame == "drawer":
            bg_hint = _e(s.get("backdropHint") or "좌측 기본 작업 화면 위에 우측 슬라이드오버 드로어가 열려 즉시 입력·상세 확인을 처리합니다.")
            bg_content = _sanitize_wireframe_html(s.get("backdropHtml")) if s.get("backdropHtml") else f'<div><strong style="color:var(--wf-ink);display:block;margin-bottom:6px">배경 작업공간 컨텍스트</strong>{bg_hint}</div>'
            close_label = _e(s.get("closeLabel") or "닫고 돌아가기")
            drawer_body = f'<div class="wf-body"><button type="button" class="wf-drawer-close" data-wf-close-drawer="1" aria-label="{close_label}">← {close_label}</button>{"".join(overlays)}<div class="wf-custom-canvas" data-wf-normal-canvas>{normal_inner}</div>{state_canvases_html}</div>'
            viewport_content = (
                f'<div class="wf-drawer-bg">{bg_content}'
                f'<span style="font-size:13.5px">배경을 클릭하면 지도로 돌아갑니다.</span></div>'
                f'<div class="wf-drawer-pane">{drawer_body}</div>'
            )
        else:
            body_inner = f'{"".join(overlays)}<div class="wf-custom-canvas" data-wf-normal-canvas>{normal_inner}</div>{state_canvases_html}'
            viewport_content = f'{topbar_html}<div class="wf-body">{body_inner}</div>{mobile_nav_html}'

        if frame in ("component", "modal", "drawer"):
            frame_label = {"component": "Component Canvas", "modal": "Modal Dialog", "drawer": "Slide-Over Drawer"}[frame]
            chrome_header = (
                f'<div class="wf-comp-bar"><span><strong>{_e(frame_label)}</strong> {_e(s.get("surface") or s.get("name") or "")}</span>'
                f'<span class="wf-chrome-meta">{_e(s.get("chromeMeta", ""))}</span></div>'
            )
        else:
            chrome_header = (
                f'<div class="wf-browser-bar"><div class="wf-dots"><i class="wf-dot"></i><i class="wf-dot"></i><i class="wf-dot"></i></div>'
                f'<div class="wf-url">{_e(s.get("url", "app.example.kr/"))}</div>'
                f'<div class="wf-chrome-meta">{_e(s.get("chromeMeta", ""))}</div></div>'
            )

        annos = s.get("annotations") or []
        annos_html = ""
        if annos:
            annos_html = '<div class="wf-annos">' + "".join(
                f'<div class="wf-anno" data-wf-anno="{_e(a.get("pin", idx+1))}" tabindex="0">'
                f'<span class="wf-pin">{_e(a.get("pin", idx+1))}</span>'
                f'<div class="wf-anno-body"><strong>{_e(a.get("title", ""))}{(" · " + _e(a["feat"])) if a.get("feat") else ""}</strong>{_e(a.get("text", ""))}</div></div>'
                for idx, a in enumerate(annos)
            ) + "</div>"

        meta_foot = (
            f'<div class="wf-meta-foot">'
            f'<span>상태: {_e(" / ".join(states))}</span>'
            f'<span class="wf-meta-api">{_e(s.get("api", ""))}</span>'
            f'</div>'
        )

        surface_html = f'<span class="wf-comp-tag">{_e(s["surface"])}</span>' if s.get("surface") else ""
        assistant_html = (
            f'<button type="button" class="wf-assistant-entry" data-wf-jump-screen="{_e(assistant_entry.get("targetScreen"))}" aria-label="{_e(assistant_entry.get("label") or "주거 상담 열기")}">{_e(assistant_entry.get("label") or "주거 상담")}</button>'
            if assistant_entry.get("targetScreen") and code != assistant_entry.get("targetScreen") else ""
        )
        screens_html.append(
            f'<div class="wf-screen" data-wf-screen="{i}" data-wf-return-screen="{_e(s.get("returnScreen", ""))}"{" hidden" if i > 0 else ""}>'
            f'<div class="wf-screen-head"><div class="wf-screen-title"><span class="wf-screen-badge">{_e(code)}</span>{_e(s.get("name", ""))}{surface_html}</div>'
            f'<p class="wf-screen-desc">{_e(s.get("summary", ""))}</p></div>'
            f'{state_bar}{state_desc_html}'
            f'<div class="wf-device" data-frame="{_e(frame)}">'
            f'{chrome_header}'
            f'<div class="wf-viewport">{viewport_content}{assistant_html}</div>'
            f'</div>'
            f'{meta_foot}{annos_html}'
            f'</div>'
        )

    mode = str(block.get("mode") or "wireframe").strip().lower()
    if mode not in ("user-flow", "wireframe", "both"):
        mode = "wireframe"
    flows = list(block.get("flows") or [])
    if not flows and len(screens) > 1:
        flows = [
            {"from": str(screens[i].get("id") or screens[i].get("code") or f"S-{i+1:02d}"),
             "to": str(screens[i + 1].get("id") or screens[i + 1].get("code") or f"S-{i+2:02d}"),
             "label": "이동"}
            for i in range(len(screens) - 1)
        ]
    flows_json = escape(json.dumps(flows, ensure_ascii=False), quote=True)
    ov_cards = []
    for i, s in enumerate(screens):
        sid = str(s.get("id") or s.get("code") or f"S-{i+1:02d}")
        code = s.get("code") or sid
        thumb_html = f'<img class="wf-ov-thumb" src="{_e(s["thumbnail"])}" alt="{_e(s.get("name", code))}">' if s.get("thumbnail") else ""
        ov_api_html = "" if mode == "user-flow" else f'<div class="wf-ov-api">{_e(s.get("api", ""))}</div>'
        ov_cards.append(
            f'<div class="wf-ov-card" data-wf-ov-card="{_e(sid)}" data-wf-ov-idx="{i}" tabindex="0" role="button">'
            f'<div class="wf-ov-top"><span class="wf-screen-badge">{_e(code)}</span><span class="wf-ov-name">{_e(s.get("name", ""))}</span></div>'
            f'{thumb_html}'
            f'<p class="wf-ov-desc">{_e(s.get("flowSummary") if mode == "user-flow" and s.get("flowSummary") else s.get("summary", ""))}</p>'
            f'{ov_api_html}'
            f'</div>'
        )
    target_wf = _e(block.get("target_wireframe_id", ""))
    target_attr = f' data-wf-target="{target_wf}"' if target_wf else ""

    title_html = f'<h3 class="wf-title">{_e(block.get("title", "화면 와이어프레임"))}</h3>' if block.get("title") else ""
    sub_html = f'<p class="wf-sub">{_e(block.get("subtitle", ""))}</p>' if block.get("subtitle") else ""
    glossary_html = '<div class="wf-glossary" aria-label="화면 코드 설명">' + ''.join(
        f'<span><strong>{_e(item.get("term", ""))}</strong> {_e(item.get("meaning", ""))}</span>'
        for item in (block.get("glossary") or []) if isinstance(item, dict)
    ) + '</div>' if block.get("glossary") else ''
    cards_by_id = {str(s.get("id") or s.get("code")): card for s, card in zip(screens, ov_cards)}
    lanes = block.get("lanes") if mode == "user-flow" else None
    lanes_html = ""
    if isinstance(lanes, list) and lanes:
        home_id = str(block.get("flowStart") or "")
        home_html = f'<div class="wf-flow-start">{cards_by_id.get(home_id, "")}</div>' if home_id else ""
        lane_parts = []
        for lane in lanes:
            ids = [str(sid) for sid in lane.get("screens", []) if str(sid) in cards_by_id]
            step_parts = []
            alternatives_from = lane.get('alternativesFrom')
            if alternatives_from == 0 and len(ids) > 1:
                step_parts.append(f'<div class="wf-flow-step">{cards_by_id[ids[0]]}</div>')
                options = ''.join(f'<div class="wf-flow-option">{cards_by_id[sid]}</div>' for sid in ids[1:])
                step_parts.append(f'<div class="wf-flow-options" aria-label="다음 화면 선택">{options}</div>')
            else:
                for step_index, sid in enumerate(ids):
                    if step_index:
                        step_parts.append('<span class="wf-flow-arrow" aria-hidden="true"></span>')
                    step_parts.append(f'<div class="wf-flow-step">{cards_by_id[sid]}</div>')
            steps = ''.join(step_parts)
            bridge = f'<span class="wf-flow-bridge">{_e(lane.get("bridgeLabel"))}</span>' if lane.get('bridgeLabel') else ''
            lane_parts.append(f'<div class="wf-flow-lane"><h4 class="wf-flow-lane-title">{_e(lane.get("title", ""))}</h4><div class="wf-flow-steps">{steps}</div>{bridge}</div>')
        fork = '<div class="wf-flow-fork" aria-hidden="true"><span></span><span></span></div>' if home_html and len(lane_parts) == 2 else ''
        lanes_html = f'<div class="wf-flow-lanes">{home_html}{fork}<div class="wf-flow-tracks">{"".join(lane_parts)}</div></div>'

    if mode == "user-flow":
        flow_pause_html = '<div class="wf-right-tools"><button type="button" class="wf-pill" data-wf-flow-pause="1" aria-pressed="false">흐름 일시정지</button></div>'
        overview_body = '<svg class="wf-ov-svg" data-wf-ov-svg="1" aria-hidden="true"></svg>' + lanes_html if lanes_html else '<svg class="wf-ov-svg" data-wf-ov-svg="1" aria-hidden="true"></svg><div class="wf-ov-grid">' + ''.join(ov_cards) + '</div>'
        return (
            f'<section class="wf-showcase" id="{uid}" data-wf-showcase="1" data-wf-mode="user-flow"{target_attr} data-wf-flows="{flows_json}" style="{style_vars}" aria-label="{_e(block.get("title", "사용자 화면 이동 흐름"))}">'
            f'<div class="wf-head"><div>{title_html}{sub_html}</div>'
            f'{flow_pause_html}</div>'
            f'{glossary_html}'
            f'<div class="wf-overview" data-wf-overview="1">{overview_body}</div>'
            f'</section>'
        )

    ov_toggle_btn = '<button type="button" class="wf-pill" data-wf-overview-toggle="1" aria-pressed="false">전체보기 (User Flow)</button>' if mode == "both" else ""
    ov_box_html = f'<div class="wf-overview" data-wf-overview="1" hidden><svg class="wf-ov-svg" data-wf-ov-svg="1" aria-hidden="true"></svg><div class="wf-ov-grid">{"".join(ov_cards)}</div></div>' if mode == "both" else ""

    custom_css = _sanitize_wireframe_css(block.get("customCss") or "")
    custom_css_tag = f"<style>{custom_css}</style>" if custom_css else ""

    return (
        f'<section class="wf-showcase" id="{uid}" data-wf-showcase="1" data-wf-mode="{mode}" data-viewport="{default_vp}" data-wf-flows="{flows_json}" style="{style_vars}" aria-label="{_e(block.get("title", "인터랙티브 와이어프레임"))}">'
        f'{custom_css_tag}'
        f'<div class="wf-head"><div>{title_html}{sub_html}</div></div>'
        f'{glossary_html}'
        f'<div class="wf-controls">{groups_html}'
        f'<div class="wf-right-tools">'
        f'{ov_toggle_btn}'
        f'<div class="wf-seg" role="group" aria-label="뷰포트 전환">'
        f'<button type="button" data-wf-vp="desktop" aria-pressed="{"true" if default_vp == "desktop" else "false"}">웹 16:10</button>'
        f'<button type="button" data-wf-vp="mobile" aria-pressed="{"true" if default_vp == "mobile" else "false"}">모바일 390px</button>'
        f'</div>'
        f'<div class="wf-pager"><span data-wf-count>1 / {len(screens)}</span>'
        f'<button type="button" class="wf-nav-btn" data-wf-prev aria-label="이전 화면">←</button>'
        f'<button type="button" class="wf-nav-btn" data-wf-next aria-label="다음 화면">→</button></div>'
        f'</div></div>'
        f'{tabs_html}'
        f'{ov_box_html}'
        f'<div class="wf-stage">{"".join(screens_html)}</div>'
        f'</section>'
    )
