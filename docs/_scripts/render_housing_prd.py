#!/usr/bin/env python3
"""Repository-local PRD extension for Feature 1·2 Integration (17-Table Interactive ERD, 8 Web Screens, 14 Journeys)."""
import json
import sys
from html import escape as e
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
BASE = Path(__file__).parent / 'prd-engine'
sys.path.insert(0, str(BASE / 'prd-all-in-one-builder/scripts'))
import render_prd_html as renderer  # noqa: E402

ENGINE = renderer.ENGINE
PKG = ROOT / 'docs/domains/housing/features/feat1-feat2-integration'

ICONS = {
    'brand': '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M3 10.5L12 3l9 7.5V21a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1v-10.5z"/></svg>',
    'search': '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5"/></svg>',
    'pin': '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M12 21s-6-5.3-6-10.5a6 6 0 1 1 12 0C18 15.7 12 21 12 21z"/><circle cx="12" cy="10.5" r="2"/></svg>',
    'shield': '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M12 3l7 3v5c0 4.5-3 8.5-7 10-4-1.5-7-5.5-7-10V6l7-3z"/></svg>',
    'ext': '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M14 4h6v6M10 14L20 4M20 13v6a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1h6"/></svg>',
    'warn': '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M12 3L2 20h20L12 3z"/><path d="M12 9v5M12 17h.01"/></svg>',
    'desktop': '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><rect x="3" y="4" width="18" height="12" rx="2"/><path d="M8 20h8M12 16v4"/></svg>',
    'mobile': '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><rect x="7" y="2" width="10" height="20" rx="2"/><path d="M11 18h2"/></svg>',
    'spark': '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><path d="M12 2l2.4 7.6L22 12l-7.6 2.4L12 22l-2.4-7.6L2 12l7.6-2.4L12 2z"/></svg>',
    'file': '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6"/></svg>',
}

CSS = '''
/* Keep all reading content visible regardless of deep-link threshold */
html.rp-js .rp .rv{opacity:1;transform:none}

/* Top HUD bar fix: ensure identity badge, title, and 01..08 nav pills never clip */
.rp-hud{grid-template-columns:auto minmax(0,1fr) auto !important;gap:12px;padding:0 18px}
.rp-hud .hud-l{max-width:none;min-width:0}
.rp-hud .st{max-width:none;font-size:13px}
.rp-hud .ttl{font-size:15px}
.rp-nav{-webkit-mask-image:none !important;mask-image:none !important;padding:0 4px !important;gap:2px}
.rp-nav a{padding:7px 9px !important;font-size:13.5px !important}

.rp #user-wireframes,.rp #feature-journeys,.rp #mvp-erd{scroll-margin-top:96px;opacity:1;transform:none}

/* ================================================================
   Anti-Slop Workspace Shell (92% Neutral Ink & Paper + Single Cobalt)
   ================================================================ */
.rp .wf-shell{
  margin-top:28px;padding:24px;border:1px solid #e5e5e2;border-radius:14px;
  background:#f5f5f3;color:#111318
}
.rp .wf-head-copy h3{margin:0 0 6px;font-size:21px;font-weight:700;color:#111318;letter-spacing:-0.02em}
.rp .wf-head-copy p{margin:0;font-size:15px;line-height:1.6;color:#52545c;word-break:keep-all}

.rp .wf-bar{
  display:flex;flex-wrap:wrap;gap:10px 16px;align-items:center;justify-content:space-between;
  margin:18px 0 12px;padding-bottom:12px;border-bottom:1px solid #e5e5e2
}
.rp .wf-filter-bar,.rp .wf-right-tools,.rp .wf-vp-toggle{display:flex;flex-wrap:wrap;gap:6px;align-items:center}
.rp .wf-tab,.rp .wf-tool-btn,.rp .wf-vp-btn,.rp .fj-group-btn,.rp .fj-tab,.rp .fj-nav-btn,
.rp .erd-filter-btn,.rp .erd-mode-btn,.rp .erd-jump-btn{
  display:inline-flex;align-items:center;gap:6px;font:inherit;font-size:14px;font-weight:600;line-height:1.35;
  padding:8px 13px;min-height:40px;border:1px solid #d4d4d0;border-radius:8px;
  background:#ffffff;color:#111318;cursor:pointer;word-break:keep-all;
  transition:background 160ms ease,border-color 160ms ease,color 160ms ease
}
.rp .wf-tab:hover,.rp .wf-tool-btn:hover,.rp .wf-vp-btn:hover,
.rp .fj-group-btn:hover,.rp .fj-tab:hover,.rp .fj-nav-btn:hover,
.rp .erd-filter-btn:hover,.rp .erd-mode-btn:hover,.rp .erd-jump-btn:hover{
  background:#ecece8;border-color:#111318
}
.rp .wf-tab.is-active,.rp .wf-vp-btn.is-active,.rp .fj-group-btn.is-active,.rp .fj-tab.is-active,
.rp .erd-filter-btn.is-active,.rp .erd-mode-btn.is-active{
  background:#111318;border-color:#111318;color:#ffffff
}
.rp .wf-rail-info{font-size:14px;font-weight:600;color:#52545c;font-variant-numeric:tabular-nums;padding:0 4px}

/* Horizontal Screen Switcher Strip */
.rp .wf-strip{
  display:flex;gap:4px;overflow-x:auto;border-bottom:1px solid #e5e5e2;margin:0 0 18px;padding:0 2px;scrollbar-width:thin
}
.rp .wf-strip-btn{
  flex:0 0 auto;display:inline-flex;align-items:center;gap:7px;font:inherit;font-size:14px;font-weight:500;
  padding:10px 14px;min-height:42px;border:none;border-bottom:2px solid transparent;background:transparent;
  color:#52545c;cursor:pointer;white-space:nowrap;transition:color 160ms ease,border-color 160ms ease
}
.rp .wf-strip-btn b{font-variant-numeric:tabular-nums;font-weight:700;color:#111318}
.rp .wf-strip-btn:hover{color:#111318}
.rp .wf-strip-btn.is-active{color:#111318;font-weight:700;border-bottom-color:#111318}
.rp .wf-strip-btn.is-hidden{display:none}

/* Stage Screen Visibility */
.rp .wf-stage{display:block}
.rp .wf-screen{display:block;margin-bottom:24px}
html.rp-js .rp .wf-screen{display:none;margin-bottom:0}
html.rp-js .rp .wf-screen.is-active{display:block}
.rp .wf-screen-intro{
  display:flex;flex-wrap:wrap;align-items:baseline;justify-content:space-between;gap:8px 16px;margin:0 0 12px
}
.rp .wf-screen-intro h4{margin:0;font-size:18px;font-weight:700;color:#111318}
.rp .wf-screen-intro p{margin:0;font-size:14.5px;color:#52545c;word-break:keep-all}

.rp .wf-browser{
  width:100%;max-width:100%;margin:0 auto;background:#ffffff;border:1px solid #d4d4d0;border-radius:12px;
  overflow:hidden;color:#111318;transition:max-width 220ms ease
}
.rp .wf-stage[data-wf-viewport="mobile"] .wf-browser{max-width:390px}

.rp .wf-chrome{
  display:flex;align-items:center;justify-content:space-between;gap:12px;padding:9px 16px;
  background:#f7f7f5;border-bottom:1px solid #e5e5e2;font-size:13px;color:#52545c
}
.rp .wf-chrome-l{display:flex;align-items:center;gap:12px;min-width:0}
.rp .wf-dots{display:inline-flex;gap:5px;flex:none}
.rp .wf-dots i{width:9px;height:9px;border-radius:50%;background:#d4d4d0;display:block}
.rp .wf-url{
  padding:4px 12px;border:1px solid #e5e5e2;border-radius:6px;background:#ffffff;color:#111318;
  font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:13px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis
}
.rp .wf-chrome-meta{font-size:13px;font-weight:600;color:#52545c;white-space:nowrap}

.rp .app-topbar{
  display:flex;align-items:center;justify-content:space-between;gap:16px;padding:0 20px;min-height:52px;
  border-bottom:1px solid #e5e5e2;background:#ffffff
}
.rp .app-brand{display:inline-flex;align-items:center;gap:7px;font-size:15.5px;font-weight:700;color:#111318;white-space:nowrap}
.rp .app-nav{display:flex;align-items:stretch;gap:4px;overflow-x:auto;scrollbar-width:none}
.rp .app-nav button{
  font:inherit;font-size:14px;font-weight:500;padding:14px 10px;border:none;border-bottom:2px solid transparent;
  background:transparent;color:#52545c;cursor:pointer;white-space:nowrap
}
.rp .app-nav button:hover{color:#111318}
.rp .app-nav button.is-current{color:#111318;font-weight:700;border-bottom-color:#111318}
.rp .app-asof{font-size:13px;color:#52545c;white-space:nowrap;font-variant-numeric:tabular-nums}

.rp .app-body{padding:22px 24px;background:#ffffff}
.rp .app-page-head{margin-bottom:18px;padding-bottom:14px;border-bottom:1px solid #e5e5e2}
.rp .app-page-head h5{margin:0 0 4px;font-size:19px;font-weight:700;color:#111318}
.rp .app-page-head p{margin:0;font-size:14px;color:#52545c;word-break:keep-all}

.rp .status-dot{display:inline-flex;align-items:center;gap:6px;font-size:13.5px;font-weight:600;color:#111318;white-space:nowrap}
.rp .status-dot i{width:7px;height:7px;border-radius:50%;display:inline-block;flex:none}
.rp .dot-ok{background:#15803d}
.rp .dot-accent{background:#1d4ed8}
.rp .dot-warn{background:#b45309}
.rp .dot-muted{background:#9ca3af}

.rp .btn-ink{
  display:inline-flex;align-items:center;justify-content:center;gap:7px;font:inherit;font-size:14.5px;font-weight:600;
  padding:10px 18px;min-height:42px;border:1px solid #111318;border-radius:8px;background:#111318;color:#ffffff;
  cursor:pointer;word-break:keep-all
}
.rp .btn-ink:hover{background:#272930}
.rp .btn-ghost{
  display:inline-flex;align-items:center;justify-content:center;gap:6px;font:inherit;font-size:14px;font-weight:600;
  padding:10px 14px;min-height:42px;border:1px solid #d4d4d0;border-radius:8px;background:#ffffff;color:#111318;
  cursor:pointer;word-break:keep-all
}
.rp .btn-ghost:hover{background:#f7f7f5;border-color:#111318}
.rp .inline-guard{
  display:flex;align-items:flex-start;gap:8px;padding:10px 12px;border-radius:8px;
  background:#f7f7f5;border:1px solid #e5e5e2;font-size:13.5px;line-height:1.5;color:#111318
}
.rp .inline-guard.warn{background:#fffbeb;border-color:#f5d076;color:#78350f}

/* S-01 Web Home */
.rp .home-metrics{
  display:grid;grid-template-columns:repeat(3,minmax(0,1fr));border:1px solid #e5e5e2;border-radius:10px;
  background:#fafaf9;margin-bottom:18px
}
.rp .home-metric{padding:14px 16px;min-width:0}
.rp .home-metric + .home-metric{border-left:1px solid #e5e5e2}
.rp .home-metric small{display:block;font-size:13px;font-weight:600;color:#52545c;margin-bottom:4px}
.rp .home-metric strong{display:block;font-size:20px;font-weight:700;color:#111318;font-variant-numeric:tabular-nums;margin-bottom:3px}
.rp .home-metric span{display:block;font-size:13px;color:#52545c;word-break:keep-all}
.rp .home-cols{display:grid;grid-template-columns:1fr 1fr;border-top:1px solid #e5e5e2}
.rp .home-col{padding:18px 20px 6px 0;display:flex;flex-direction:column;gap:12px}
.rp .home-col + .home-col{padding:18px 0 6px 20px;border-left:1px solid #e5e5e2}
.rp .home-col-head{display:flex;align-items:center;justify-content:space-between;gap:8px}
.rp .home-col-head h6{margin:0;font-size:16px;font-weight:700;color:#111318}
.rp .kv-list{margin:0;padding:0;list-style:none}
.rp .kv-list li{
  display:flex;justify-content:space-between;gap:12px;padding:9px 0;border-bottom:1px solid #ecece8;
  font-size:14px;font-variant-numeric:tabular-nums
}
.rp .kv-list li span{color:#52545c}
.rp .kv-list li b{color:#111318;text-align:right;word-break:keep-all}

/* S-02 Interactive Web Map Split Workspace */
.rp .map-workspace{display:grid;grid-template-columns:minmax(0,1.45fr) minmax(330px,1fr);min-height:530px}
.rp .map-pane{position:relative;background:#f2f3ef;overflow:hidden;min-height:530px}
.rp .map-base-svg{position:absolute;inset:0;width:100%;height:100%;display:block;pointer-events:none}
.rp .map-overlay-top{
  position:absolute;top:14px;left:14px;right:14px;display:flex;flex-wrap:wrap;gap:8px;align-items:center;justify-content:space-between;z-index:2
}
.rp .map-search{
  display:flex;align-items:center;gap:8px;flex:1 1 230px;max-width:350px;padding:8px 12px;min-height:40px;
  border:1px solid #d4d4d0;border-radius:8px;background:#ffffff;color:#111318;font-size:13.5px;
  box-shadow:0 2px 8px rgba(17,19,24,0.06)
}
.rp .map-type-group{
  display:inline-flex;flex-wrap:wrap;padding:3px;border:1px solid #d4d4d0;border-radius:8px;background:#ffffff;gap:2px;
  box-shadow:0 2px 8px rgba(17,19,24,0.06)
}
.rp .map-type-btn{
  font:inherit;font-size:13px;font-weight:600;padding:5px 9px;border:none;border-radius:6px;
  background:transparent;color:#52545c;cursor:pointer;white-space:nowrap
}
.rp .map-type-btn.is-active{background:#111318;color:#ffffff}
.rp .map-station{
  position:absolute;transform:translate(-50%,-50%);padding:3px 8px;border-radius:5px;
  background:rgba(255,255,255,0.92);border:1px solid #d4d4d0;color:#52545c;font-size:13px;font-weight:600;
  pointer-events:none;white-space:nowrap;z-index:1
}
.rp .map-pin{
  position:absolute;transform:translate(-50%,-50%);z-index:3;display:inline-flex;align-items:center;gap:7px;
  padding:7px 12px;min-height:38px;border-radius:999px;border:1.5px solid #111318;background:#ffffff;color:#111318;
  font:inherit;font-size:13.5px;font-weight:700;line-height:1.2;cursor:pointer;white-space:nowrap;
  box-shadow:0 3px 10px rgba(17,19,24,0.12);transition:transform 150ms ease,background 150ms ease,color 150ms ease,border-color 150ms ease
}
.rp .map-pin:hover{transform:translate(-50%,-53%);border-color:#1d4ed8}
.rp .map-pin.is-selected{background:#1d4ed8;border-color:#1d4ed8;color:#ffffff}
.rp .map-pin .pin-dot{width:7px;height:7px;border-radius:50%;background:#15803d;flex:none}
.rp .map-pin.is-insufficient .pin-dot{background:#b45309}
.rp .map-pin.is-selected .pin-dot{background:#ffffff}
.rp .map-pin .pin-cnt{font-size:13px;font-weight:600;opacity:0.82;font-variant-numeric:tabular-nums}
.rp .map-caption{
  position:absolute;left:14px;bottom:12px;z-index:2;padding:5px 10px;border-radius:6px;
  background:rgba(255,255,255,0.94);border:1px solid #d4d4d0;font-size:13px;color:#52545c;max-width:calc(100% - 28px)
}

/* S-02 Right Inspector Drawer */
.rp .map-drawer{
  border-left:1px solid #e5e5e2;padding:18px 20px;display:flex;flex-direction:column;gap:11px;background:#ffffff;min-width:0
}
.rp .drawer-head{display:flex;align-items:baseline;justify-content:space-between;gap:8px;padding-bottom:10px;border-bottom:1px solid #e5e5e2}
.rp .drawer-head h6{margin:0;font-size:17px;font-weight:700;color:#111318}
.rp .drawer-head span{font-size:13px;color:#52545c;font-variant-numeric:tabular-nums}
.rp .stat-trio{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));border-bottom:1px solid #e5e5e2;padding-bottom:10px;gap:8px}
.rp .stat-trio div small{display:block;font-size:13px;color:#52545c}
.rp .stat-trio div b{display:block;font-size:15.5px;color:#111318;font-variant-numeric:tabular-nums}
.rp .tx-click-list{display:flex;flex-direction:column;margin:0;padding:0;list-style:none}
.rp .tx-item{
  width:100%;display:flex;align-items:center;justify-content:space-between;gap:10px;padding:9px 8px;
  border:none;border-bottom:1px solid #ecece8;background:transparent;text-align:left;cursor:pointer;font:inherit;
  border-left:3px solid transparent;transition:background 140ms ease,border-color 140ms ease
}
.rp .tx-item:hover{background:#f7f7f5}
.rp .tx-item.is-selected{background:#f7f7f5;border-left-color:#1d4ed8}
.rp .tx-item-l b{display:block;font-size:14px;color:#111318}
.rp .tx-item-l span{display:block;font-size:13px;color:#52545c}
.rp .tx-item-r{font-size:14.5px;font-weight:700;color:#111318;white-space:nowrap;font-variant-numeric:tabular-nums}
.rp .bldg-strip{
  padding:8px 10px;border:1px solid #e5e5e2;border-radius:8px;background:#fafaf9;
  font-size:13px;color:#111318;display:flex;flex-direction:column;gap:2px
}
.rp .bldg-strip small{font-size:13px;color:#52545c}
.rp .quick-form{margin-top:auto;padding-top:10px;border-top:1px solid #e5e5e2;display:flex;flex-direction:column;gap:10px}
.rp .input-trio{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px}
.rp .input-cell{border:1px solid #d4d4d0;border-radius:8px;padding:7px 9px;background:#fafaf9}
.rp .input-cell small{display:block;font-size:13px;color:#52545c}
.rp .input-cell b{display:block;font-size:14.5px;color:#111318;font-variant-numeric:tabular-nums}

/* S-03 Comparison + Building Ledger Split */
.rp .cmp-grid{display:grid;grid-template-columns:minmax(280px,0.95fr) minmax(0,1.4fr);gap:24px;align-items:start}
.rp .range-panel{padding-right:16px;border-right:1px solid #e5e5e2;display:flex;flex-direction:column;gap:12px}
.rp .range-panel h6{margin:0;font-size:15px;font-weight:700;color:#111318}
.rp .range-bar{position:relative;height:8px;border-radius:999px;background:#e5e5e2;margin:28px 0 10px}
.rp .range-band{position:absolute;left:16%;right:14%;top:0;bottom:0;border-radius:999px;background:#111318}
.rp .range-marker{position:absolute;top:-4px;width:16px;height:16px;border-radius:50%;background:#1d4ed8;border:2px solid #ffffff;transform:translateX(-50%)}
.rp .range-tag{position:absolute;top:-26px;transform:translateX(-50%);font-size:13px;font-weight:700;color:#1d4ed8;white-space:nowrap;font-variant-numeric:tabular-nums}
.rp .range-ends{display:flex;justify-content:space-between;font-size:13px;color:#52545c;font-variant-numeric:tabular-nums}
.rp .ledger-box{padding:12px 14px;border:1px solid #e5e5e2;border-radius:10px;background:#fafaf9}
.rp .ledger-box h6{margin:0 0 8px;font-size:14.5px;font-weight:700;color:#111318}
.rp .web-table-wrap{overflow-x:auto}
.rp .web-table{width:100%;border-collapse:collapse;font-size:14px;font-variant-numeric:tabular-nums}
.rp .web-table th{
  text-align:left;padding:9px 10px;border-bottom:1px solid #111318;font-size:13px;font-weight:700;color:#52545c;white-space:nowrap
}
.rp .web-table td{padding:10px 10px;border-bottom:1px solid #ecece8;color:#111318}

/* S-04 Expense Preview + AI Analysis */
.rp .exp-grid{display:grid;grid-template-columns:1fr 1.2fr;gap:24px;align-items:start}
.rp .exp-inputs{display:flex;flex-direction:column;gap:10px;padding-right:20px;border-right:1px solid #e5e5e2}
.rp .exp-field{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:10px 12px;border:1px solid #d4d4d0;border-radius:8px;background:#fafaf9}
.rp .exp-field span{font-size:14px;color:#52545c}
.rp .exp-field b{font-size:15.5px;color:#111318;font-variant-numeric:tabular-nums}
.rp .exp-result{display:flex;flex-direction:column;gap:12px}
.rp .exp-total-row small{display:block;font-size:13.5px;color:#52545c}
.rp .exp-total-row strong{display:block;font-size:32px;line-height:1.15;color:#111318;font-variant-numeric:tabular-nums}
.rp .exp-bar{display:flex;height:10px;border-radius:999px;overflow:hidden;gap:2px}
.rp .exp-bar i{display:block;height:100%}
.rp .exp-leg{display:flex;flex-wrap:wrap;gap:8px 18px;font-size:13.5px;color:#52545c;font-variant-numeric:tabular-nums}
.rp .ai-box{
  padding:14px 16px;border:1px solid #d4d4d0;border-left:3px solid #1d4ed8;border-radius:10px;background:#fafaf9;
  display:flex;flex-direction:column;gap:8px
}
.rp .ai-box-head{display:flex;align-items:center;justify-content:space-between;gap:8px}
.rp .ai-box-head b{display:inline-flex;align-items:center;gap:6px;font-size:14.5px;color:#111318}
.rp .ai-box-badge{font-size:13px;font-weight:600;color:#1d4ed8;background:#eff6ff;border:1px solid #bfdbfe;padding:2px 8px;border-radius:6px}
.rp .ai-bullets{margin:0;padding-left:18px;font-size:13.5px;line-height:1.6;color:#27272a}

/* S-05 Profile Form */
.rp .prof-wrap{max-width:780px;margin:0 auto;display:flex;flex-direction:column;gap:14px}
.rp .prof-prog{height:6px;border-radius:999px;background:#e5e5e2;overflow:hidden;margin-top:6px}
.rp .prof-prog i{display:block;height:100%;background:#111318}
.rp .prof-row{display:grid;grid-template-columns:180px 1fr;gap:12px;align-items:center;padding:12px 0;border-bottom:1px solid #ecece8}
.rp .prof-row label{font-size:14px;font-weight:700;color:#111318}
.rp .prof-opts{display:flex;flex-wrap:wrap;gap:6px}
.rp .prof-opt{padding:6px 12px;border:1px solid #d4d4d0;border-radius:7px;font-size:13.5px;color:#52545c;background:#ffffff}
.rp .prof-opt.on{background:#111318;border-color:#111318;color:#ffffff;font-weight:600}

/* S-06 Policy & Notice List */
.rp .pol-toolbar{display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:10px;margin-bottom:12px}
.rp .pol-filter-btn{
  font:inherit;font-size:13.5px;font-weight:600;padding:7px 13px;border:1px solid #d4d4d0;border-radius:8px;
  background:#ffffff;color:#52545c;cursor:pointer
}
.rp .pol-filter-btn.is-active{background:#111318;border-color:#111318;color:#ffffff}
.rp .pol-row{
  display:grid;grid-template-columns:1.25fr 1.3fr auto auto;gap:12px 16px;align-items:center;
  padding:14px 4px;border-bottom:1px solid #ecece8
}
.rp .pol-row.is-hidden{display:none}
.rp .pol-name b{display:block;font-size:15px;color:#111318}
.rp .pol-name span{display:block;font-size:13px;color:#52545c}
.rp .pol-reason{font-size:14px;color:#52545c;word-break:keep-all}
.rp .pol-date{font-size:13px;color:#52545c;font-variant-numeric:tabular-nums;white-space:nowrap}

/* S-07 Policy Detail & S-08 Notice Detail */
.rp .pd-grid{display:grid;grid-template-columns:minmax(0,1.45fr) minmax(260px,0.9fr);gap:24px;align-items:start}
.rp .pd-blocks{display:flex;flex-direction:column;gap:0}
.rp .pd-block{padding:12px 0;border-bottom:1px solid #ecece8}
.rp .pd-block b{display:block;font-size:14.5px;color:#111318;margin-bottom:4px}
.rp .pd-block p{margin:0;font-size:14px;line-height:1.6;color:#52545c;word-break:keep-all}
.rp .pd-rail{padding:16px;border:1px solid #e5e5e2;border-radius:10px;background:#fafaf9;display:flex;flex-direction:column;gap:12px}
.rp .res-list{margin:0;padding:0;list-style:none;display:flex;flex-direction:column;gap:6px}
.rp .res-item{
  display:flex;align-items:center;justify-content:space-between;gap:8px;padding:7px 9px;
  border:1px solid #e5e5e2;border-radius:7px;background:#ffffff;font-size:13px;color:#111318
}

.rp .wf-meta-foot{
  display:flex;flex-wrap:wrap;justify-content:space-between;gap:8px 16px;margin-top:10px;font-size:13.5px;color:#52545c
}

/* Mobile 390px Responsive Toggle Overrides */
.rp .wf-stage[data-wf-viewport="mobile"] .app-body{padding:16px}
.rp .wf-stage[data-wf-viewport="mobile"] .home-metrics{grid-template-columns:1fr}
.rp .wf-stage[data-wf-viewport="mobile"] .home-metric + .home-metric{border-left:none;border-top:1px solid #e5e5e2}
.rp .wf-stage[data-wf-viewport="mobile"] .home-cols{grid-template-columns:1fr}
.rp .wf-stage[data-wf-viewport="mobile"] .home-col,
.rp .wf-stage[data-wf-viewport="mobile"] .home-col + .home-col{padding:14px 0;border-left:none}
.rp .wf-stage[data-wf-viewport="mobile"] .home-col + .home-col{border-top:1px solid #e5e5e2}
.rp .wf-stage[data-wf-viewport="mobile"] .map-workspace{grid-template-columns:1fr}
.rp .wf-stage[data-wf-viewport="mobile"] .map-pane{min-height:365px}
.rp .wf-stage[data-wf-viewport="mobile"] .map-pin{padding:5px 10px;font-size:13px;min-height:34px;gap:5px}
.rp .wf-stage[data-wf-viewport="mobile"] .map-station-sub{display:none}
.rp .wf-stage[data-wf-viewport="mobile"] .app-topbar{padding:0 12px;gap:6px}
.rp .wf-stage[data-wf-viewport="mobile"] .app-brand{font-size:14.5px;gap:5px}
.rp .wf-stage[data-wf-viewport="mobile"] .app-nav button{padding:12px 6px;font-size:13px}
.rp .wf-stage[data-wf-viewport="mobile"] .map-drawer{border-left:none;border-top:1px solid #e5e5e2;padding:16px}
.rp .wf-stage[data-wf-viewport="mobile"] .cmp-grid,
.rp .wf-stage[data-wf-viewport="mobile"] .exp-grid,
.rp .wf-stage[data-wf-viewport="mobile"] .pd-grid{grid-template-columns:1fr}
.rp .wf-stage[data-wf-viewport="mobile"] .range-panel,
.rp .wf-stage[data-wf-viewport="mobile"] .exp-inputs{border-right:none;padding-right:0;padding-bottom:14px;border-bottom:1px solid #e5e5e2}
.rp .wf-stage[data-wf-viewport="mobile"] .prof-row{grid-template-columns:1fr}
.rp .wf-stage[data-wf-viewport="mobile"] .pol-row{grid-template-columns:1fr;gap:6px}
.rp .wf-stage[data-wf-viewport="mobile"] .app-asof{display:none}
.rp .wf-stage[data-wf-viewport="mobile"] .wf-chrome-meta{display:none}

/* Tabbed 14-Feature Journey Inspector */
.rp #feature-journeys{margin-top:40px;padding-top:24px;border-top:1px solid var(--line-strong)}
.rp .fj-controls{display:flex;flex-wrap:wrap;gap:10px;align-items:center;justify-content:space-between;margin:16px 0 12px}
.rp .fj-groups,.rp .fj-pager{display:flex;flex-wrap:wrap;gap:8px;align-items:center}
.rp .fj-tabs{display:flex;flex-wrap:wrap;gap:6px;margin:0 0 16px}
.rp .fj-tab.is-hidden{display:none}
.rp .feature-journey{scroll-margin-top:96px;border:1px solid #d4d4d0;border-radius:12px;padding:22px;background:#ffffff;color:#111318}
html.rp-js .rp .feature-journey{display:none}
html.rp-js .rp .feature-journey.is-active{display:block}
.rp .fj-head{display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:10px;margin-bottom:12px}
.rp .fj-head h3{margin:0;font-size:20px}
.rp .fj-badge{font-size:13px;font-weight:700;padding:3px 9px;border-radius:6px;background:#f5f5f3;border:1px solid #e5e5e2;color:#111318}
.rp .journey-flow{display:flex;flex-wrap:wrap;gap:8px 22px;padding-left:20px;font-size:15px;line-height:1.65;margin:0 0 16px}
.rp .journey-flow li{padding:3px 4px}
.rp .journey-scenes{display:flex;gap:16px;overflow-x:auto;scroll-snap-type:x proximity;padding:4px 2px 12px}
.rp .journey-scene{
  flex:1 0 260px;scroll-snap-align:start;border:1px solid #e5e5e2;border-radius:10px;padding:16px;min-width:0;
  background:#fafaf9;color:#111318;display:flex;flex-direction:column;gap:8px
}
.rp .journey-scene small{font-size:13px;font-weight:700;color:#1d4ed8}
.rp .journey-scene h4{font-size:17.5px;margin:0}
.rp .journey-scene p{font-size:14.5px;line-height:1.55;margin:0}
.rp .journey-scene .wf-row{border-top:1px solid #e5e5e2;padding-top:8px;font-size:14.5px;line-height:1.55;color:#52545c}
.rp .journey-scene .scene-cta{
  margin-top:auto;padding:8px 12px;border-radius:7px;background:#111318;color:#ffffff;font-size:13.5px;font-weight:600;text-align:center
}
.rp .journey-contract{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px 24px;margin:16px 0 0;padding-top:14px;border-top:1px solid #e5e5e2;font-size:14.5px;line-height:1.6}
.rp .journey-contract div{min-width:0}
.rp .journey-contract dt{font-weight:700;color:#111318;margin:0 0 2px}
.rp .journey-contract dd{margin:0;color:#52545c;overflow-wrap:anywhere}

/* ================================================================
   Interactive 17-Table Domain ERD (Structured Entity Cards + Inspector)
   ================================================================ */
.rp .erd-shell{
  margin:24px 0;padding:22px;border:1px solid #e5e5e2;border-radius:14px;background:#fafaf9;color:#111318
}
.rp .erd-overview-wrap{width:100%;overflow-x:auto;margin:14px 0 18px}
.rp .erd-overview-svg{display:block;width:100%;min-width:860px;max-width:1020px;height:auto}
.rp .erd-toolbar{
  display:flex;flex-wrap:wrap;gap:10px 14px;align-items:center;justify-content:space-between;
  padding:12px 0;margin-bottom:14px;border-top:1px solid #e5e5e2;border-bottom:1px solid #e5e5e2
}
.rp .erd-filters,.rp .erd-modes{display:flex;flex-wrap:wrap;gap:6px;align-items:center}
.rp .erd-legend{display:flex;flex-wrap:wrap;gap:14px;font-size:13.5px;color:#52545c;margin-bottom:14px}
.rp .erd-legend span{display:inline-flex;align-items:center;gap:6px}
.rp .erd-swatch{width:14px;height:3px;border-radius:2px;display:inline-block}
.rp .erd-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(300px,1fr));gap:14px}
.rp .erd-card{
  background:#ffffff;border:1px solid #d4d4d0;border-radius:10px;overflow:hidden;cursor:pointer;text-align:left;
  transition:border-color 150ms ease,box-shadow 150ms ease,opacity 150ms ease
}
.rp .erd-card:hover{border-color:#1d4ed8}
.rp .erd-card.is-hidden{display:none}
.rp .erd-card.is-dimmed{opacity:0.38}
.rp .erd-card.is-selected{border-color:#1d4ed8;box-shadow:0 0 0 2px rgba(29,78,216,0.22)}
.rp .erd-card.is-related-fk{border-color:#1d4ed8;background:#f8fbff}
.rp .erd-card.is-related-composite{border-color:#c2417a;background:#fff8fb}
.rp .erd-card.is-related-logical{border-color:#64748b;border-style:dashed}
.rp .erd-card-head{
  display:flex;align-items:center;justify-content:space-between;gap:8px;padding:10px 12px;
  border-bottom:1px solid #e5e5e2;background:#f7f7f5
}
.rp .erd-card-title{display:inline-flex;align-items:center;gap:7px;font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:15px;font-weight:700;color:#111318}
.rp .erd-dom-dot{width:8px;height:8px;border-radius:50%;flex:none}
.rp .dom-A{background:#475569}.rp .dom-B{background:#1d4ed8}.rp .dom-C{background:#15803d}.rp .dom-D{background:#c2417a}
.rp .erd-dom-tag{font-size:13px;font-weight:600;color:#52545c;white-space:nowrap}
.rp .erd-cols{padding:6px 12px}
.rp .erd-col-row{
  display:grid;grid-template-columns:46px minmax(0,1fr) auto;gap:8px;align-items:center;
  padding:5px 0;border-bottom:1px solid #f1f1ee;font-size:13px;line-height:1.35
}
.rp .erd-col-row:last-child{border-bottom:none}
.rp .erd-shell[data-erd-density="keys"] .erd-col-row[data-core="0"]{display:none}
.rp .erd-key-badge{
  display:inline-block;text-align:center;font-family:ui-monospace,monospace;font-size:13px;font-weight:700;
  padding:1px 4px;border-radius:4px;background:#f1f5f9;color:#334155
}
.rp .erd-key-badge.k-PK{background:#111318;color:#ffffff}
.rp .erd-key-badge.k-FK{background:#dbeafe;color:#1d4ed8}
.rp .erd-key-badge.k-UK{background:#fce7f3;color:#9d174d}
.rp .erd-col-name{font-family:ui-monospace,monospace;font-size:13px;color:#111318;overflow-wrap:anywhere}
.rp .erd-col-name small{font-size:13px}
.rp .erd-col-type{font-family:ui-monospace,monospace;font-size:13px;color:#52545c;white-space:nowrap}
.rp .erd-inspector{
  margin-top:16px;padding:16px 18px;border:1px solid #d4d4d0;border-radius:10px;background:#ffffff;
  display:flex;flex-direction:column;gap:10px
}
.rp .erd-insp-head{display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:8px}
.rp .erd-insp-head h4{margin:0;font-size:17px;color:#111318}
.rp .erd-insp-jumps{display:flex;flex-wrap:wrap;gap:6px}
.rp .erd-insp-list{margin:0;padding-left:18px;font-size:14px;line-height:1.55;color:#27272a}

/* Dark theme adjustments */
[data-theme="dark"] .rp .wf-shell,[data-theme="dark"] .rp .erd-shell{background:#18181b;border-color:#2e2e32;color:#f4f4f5}
[data-theme="dark"] .rp .wf-head-copy h3,[data-theme="dark"] .rp .erd-insp-head h4{color:#f4f4f5}
[data-theme="dark"] .rp .wf-head-copy p,[data-theme="dark"] .rp .wf-rail-info,[data-theme="dark"] .rp .wf-screen-intro p,
[data-theme="dark"] .rp .wf-meta-foot,[data-theme="dark"] .rp .erd-legend,[data-theme="dark"] .rp .erd-dom-tag{color:#a1a1aa}
[data-theme="dark"] .rp .wf-screen-intro h4,[data-theme="dark"] .rp .wf-strip-btn.is-active,
[data-theme="dark"] .rp .wf-strip-btn b,[data-theme="dark"] .rp .erd-card-title,[data-theme="dark"] .rp .erd-col-name{color:#f4f4f5}
[data-theme="dark"] .rp .wf-tab,[data-theme="dark"] .rp .wf-tool-btn,[data-theme="dark"] .rp .wf-vp-btn,
[data-theme="dark"] .rp .fj-group-btn,[data-theme="dark"] .rp .fj-tab,[data-theme="dark"] .rp .fj-nav-btn,
[data-theme="dark"] .rp .erd-filter-btn,[data-theme="dark"] .rp .erd-mode-btn,[data-theme="dark"] .rp .erd-jump-btn{
  background:#27272a;border-color:#3f3f46;color:#f4f4f5
}
[data-theme="dark"] .rp .wf-tab.is-active,[data-theme="dark"] .rp .wf-vp-btn.is-active,
[data-theme="dark"] .rp .fj-group-btn.is-active,[data-theme="dark"] .rp .fj-tab.is-active,
[data-theme="dark"] .rp .erd-filter-btn.is-active,[data-theme="dark"] .rp .erd-mode-btn.is-active{
  background:#f4f4f5;border-color:#f4f4f5;color:#111318
}
[data-theme="dark"] .rp .feature-journey,[data-theme="dark"] .rp .erd-card,[data-theme="dark"] .rp .erd-inspector{
  background:#18181b;border-color:#3f3f46;color:#f4f4f5
}
[data-theme="dark"] .rp .erd-card-head{background:#27272a;border-color:#3f3f46}
[data-theme="dark"] .rp .journey-scene{background:#27272a;border-color:#3f3f46;color:#f4f4f5}
[data-theme="dark"] .rp .journey-scene .wf-row,[data-theme="dark"] .rp .journey-contract dd,[data-theme="dark"] .rp .erd-insp-list{color:#d4d4d8}
[data-theme="dark"] .rp .journey-contract dt{color:#f4f4f5}

@media(max-width:920px){
  .rp .map-workspace,.rp .cmp-grid,.rp .exp-grid,.rp .pd-grid,.rp .home-cols{grid-template-columns:1fr}
  .rp .map-pane{min-height:340px}
  .rp .map-drawer{border-left:none;border-top:1px solid #e5e5e2}
  .rp .range-panel,.rp .exp-inputs{border-right:none;padding-right:0;padding-bottom:14px;border-bottom:1px solid #e5e5e2}
  .rp .home-col,.rp .home-col + .home-col{padding:14px 0;border-left:none}
  .rp .home-col + .home-col{border-top:1px solid #e5e5e2}
}
@media(max-width:760px){
  .rp .wf-shell,.rp .erd-shell{padding:16px}
  .rp .home-metrics,.rp .prof-row,.rp .pol-row,.rp .journey-contract{grid-template-columns:1fr}
  .rp .home-metric + .home-metric{border-left:none;border-top:1px solid #e5e5e2}
}
@media print{
  .rp .wf-bar,.rp .wf-strip,.rp .fj-controls,.rp .fj-tabs,.rp .erd-toolbar{display:none !important}
  html.rp-js .rp .wf-screen{display:block !important;margin-bottom:24px;break-inside:avoid}
  html.rp-js .rp .feature-journey{display:block !important;margin-bottom:20px;break-inside:avoid}
  .rp .journey-scenes{display:grid;grid-template-columns:repeat(3,minmax(0,1fr))}
  .rp .erd-shell[data-erd-density="keys"] .erd-col-row[data-core="0"]{display:grid !important}
}
'''

JS = r'''
(() => {
  const stage = document.getElementById('wf-stage');
  if (stage) {
    const screens = Array.from(stage.querySelectorAll('.wf-screen'));
    const stripBtns = Array.from(document.querySelectorAll('[data-wf-select]'));
    const filterBtns = Array.from(document.querySelectorAll('[data-wf-filter]'));
    const vpBtns = Array.from(document.querySelectorAll('[data-wf-vp]'));
    const infoEl = document.getElementById('wf-rail-info');
    let activeGroup = 'ALL';
    let activeId = screens[0] ? screens[0].dataset.wfId : 'S-01';

    function visibleIds() {
      return screens.filter(sc => {
        const id = sc.dataset.wfId;
        const g = sc.dataset.wfGroup;
        return activeGroup === 'ALL' || g === activeGroup || (activeGroup === 'F1' && id === 'S-01');
      }).map(sc => sc.dataset.wfId);
    }

    function activateScreen(id) {
      const vis = visibleIds();
      if (!vis.length) return;
      activeId = vis.includes(id) ? id : vis[0];
      screens.forEach(sc => sc.classList.toggle('is-active', sc.dataset.wfId === activeId));
      stripBtns.forEach(b => b.classList.toggle('is-active', b.dataset.wfSelect === activeId));
      const pos = Math.max(0, vis.indexOf(activeId)) + 1;
      if (infoEl) infoEl.textContent = `${pos} / ${vis.length}`;
    }

    function setFilter(group) {
      activeGroup = group;
      filterBtns.forEach(b => b.classList.toggle('is-active', b.dataset.wfFilter === group));
      stripBtns.forEach(b => {
        const id = b.dataset.wfSelect;
        const g = b.dataset.wfGroup;
        const ok = group === 'ALL' || g === group || (group === 'F1' && id === 'S-01');
        b.classList.toggle('is-hidden', !ok);
      });
      activateScreen(activeId);
    }

    filterBtns.forEach(b => b.addEventListener('click', () => setFilter(b.dataset.wfFilter)));
    stripBtns.forEach(b => b.addEventListener('click', () => activateScreen(b.dataset.wfSelect)));
    document.querySelectorAll('[data-wf-nav]').forEach(b => b.addEventListener('click', () => {
      const vis = visibleIds();
      if (!vis.length) return;
      const cur = Math.max(0, vis.indexOf(activeId));
      const next = (cur + Number(b.dataset.wfNav) + vis.length) % vis.length;
      activateScreen(vis[next]);
    }));

    stage.querySelectorAll('[data-app-jump]').forEach(btn => btn.addEventListener('click', () => {
      const target = btn.dataset.appJump;
      if (activeGroup !== 'ALL') setFilter('ALL');
      activateScreen(target);
    }));

    vpBtns.forEach(b => b.addEventListener('click', () => {
      const vp = b.dataset.wfVp;
      stage.dataset.wfViewport = vp;
      vpBtns.forEach(x => x.classList.toggle('is-active', x === b));
    }));

    setFilter('ALL');

    // Interactive S-02 Map Explorer
    const mapScreen = document.getElementById('wireframe-S-02');
    const dataScript = document.getElementById('s02-dong-data');
    if (mapScreen && dataScript) {
      const dongs = JSON.parse(dataScript.textContent || '[]');
      const pins = Array.from(mapScreen.querySelectorAll('[data-dong-pin]'));
      const typeBtns = Array.from(mapScreen.querySelectorAll('[data-map-type]'));
      const dongTitleEl = mapScreen.querySelector('[data-map-dong-title]');
      const dongCodeEl = mapScreen.querySelector('[data-map-dong-code]');
      const statMinEl = mapScreen.querySelector('[data-map-min]');
      const statMedEl = mapScreen.querySelector('[data-map-med]');
      const statMaxEl = mapScreen.querySelector('[data-map-max]');
      const warnEl = mapScreen.querySelector('[data-map-guard]');
      const listEl = mapScreen.querySelector('[data-map-tx-list]');
      const bldgEl = mapScreen.querySelector('[data-map-bldg]');
      const inpAreaEl = mapScreen.querySelector('[data-map-inp-area]');
      const inpDepEl = mapScreen.querySelector('[data-map-inp-dep]');
      const inpRentEl = mapScreen.querySelector('[data-map-inp-rent]');
      let selectedType = '전체';
      let currentDong = dongs[0] ? dongs[0].bjdCode : '';

      function escHtml(str) {
        return String(str).replace(/[&<>"']/g, ch => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[ch]));
      }

      function fillInputs(tx) {
        if (!tx) return;
        if (inpAreaEl) inpAreaEl.textContent = tx.area + '㎡';
        if (inpDepEl) inpDepEl.textContent = tx.deposit + '만원';
        if (inpRentEl) inpRentEl.textContent = tx.rent + '만원';
        if (bldgEl) {
          bldgEl.innerHTML =
            `<b>건축HUB 표제부(캐시): ${escHtml(tx.building)}</b>` +
            `<small>주용도 ${escHtml(tx.purpose || tx.sub)} · 사용승인 ${escHtml(tx.approved || '2017-05')} · 위반건축물 여부 API 미제공(직접 확인)</small>`;
        }
      }

      function selectDong(bjdCode) {
        const dong = dongs.find(x => x.bjdCode === bjdCode) || dongs[0];
        if (!dong) return;
        currentDong = dong.bjdCode;
        pins.forEach(p => p.classList.toggle('is-selected', p.dataset.dongPin === currentDong));
        if (dongTitleEl) dongTitleEl.textContent = `종로구 ${dong.umdName} 실거래`;
        if (dongCodeEl) dongCodeEl.textContent = `${dong.bjdCode} · ${dong.txCount}건`;
        if (statMinEl) statMinEl.textContent = `${dong.minRent}만원`;
        if (statMedEl) statMedEl.textContent = `${dong.medianRent}만원`;
        if (statMaxEl) statMaxEl.textContent = `${dong.maxRent}만원`;
        if (warnEl) {
          warnEl.style.display = dong.sampleStatus === 'INSUFFICIENT' ? 'flex' : 'none';
          const warnSpan = warnEl.querySelector('span');
          if (warnSpan) warnSpan.textContent = `표본 ${dong.txCount}건 — 5건 미만(INSUFFICIENT)이므로 평균 시세 대신 판단 보류로 안내합니다.`;
        }
        const filteredTx = dong.transactions.filter(t => {
          if (selectedType === '전체') return true;
          if (selectedType === '오피스텔') return t.sub.includes('오피스텔');
          if (selectedType === '단독/다가구') return t.sub.includes('단독') || t.sub.includes('다가구');
          if (selectedType === '아파트') return t.sub.includes('아파트');
          return t.sub.includes('연립') || t.sub.includes('다세대');
        });
        const shownTx = filteredTx.length ? filteredTx : dong.transactions;
        if (listEl) {
          listEl.innerHTML = shownTx.map((t, idx) =>
            `<li><button type="button" class="tx-item${idx === 0 ? ' is-selected' : ''}" data-tx-idx="${idx}">` +
            `<span class="tx-item-l"><b>${escHtml(t.building)}</b><span>${escHtml(t.sub)} · ${escHtml(t.area)}㎡ · ${escHtml(t.date)}</span></span>` +
            `<span class="tx-item-r">${escHtml(t.deposit)} / ${escHtml(t.rent)}만</span></button></li>`
          ).join('');
          Array.from(listEl.querySelectorAll('.tx-item')).forEach((itemBtn, idx) => {
            itemBtn.addEventListener('click', () => {
              listEl.querySelectorAll('.tx-item').forEach(x => x.classList.remove('is-selected'));
              itemBtn.classList.add('is-selected');
              fillInputs(shownTx[idx]);
            });
          });
          fillInputs(shownTx[0]);
        }
      }

      pins.forEach(p => p.addEventListener('click', () => selectDong(p.dataset.dongPin)));
      typeBtns.forEach(b => b.addEventListener('click', () => {
        selectedType = b.dataset.mapType;
        typeBtns.forEach(x => x.classList.toggle('is-active', x === b));
        selectDong(currentDong);
      }));
      selectDong(currentDong);
    }

    // Interactive S-06 Policy & Notice Source Filter
    const polScreen = document.getElementById('wireframe-S-06');
    if (polScreen) {
      const pBtns = Array.from(polScreen.querySelectorAll('[data-pol-filter]'));
      const pRows = Array.from(polScreen.querySelectorAll('.pol-row'));
      pBtns.forEach(b => b.addEventListener('click', () => {
        const key = b.dataset.polFilter;
        pBtns.forEach(x => x.classList.toggle('is-active', x === b));
        pRows.forEach(r => r.classList.toggle('is-hidden', !(key === 'ALL' || r.dataset.polSrc === key)));
      }));
    }
  }

  // Interactive 17-Table Domain ERD Explorer
  const erdShell = document.getElementById('mvp-erd');
  const erdDataEl = document.getElementById('erd-schema-json');
  if (erdShell && erdDataEl) {
    const schema = JSON.parse(erdDataEl.textContent || '{}');
    const cards = Array.from(erdShell.querySelectorAll('.erd-card'));
    const fBtns = Array.from(erdShell.querySelectorAll('[data-erd-domain]'));
    const mBtns = Array.from(erdShell.querySelectorAll('[data-erd-mode]'));
    const inspTitle = erdShell.querySelector('[data-erd-insp-title]');
    const inspMeta = erdShell.querySelector('[data-erd-insp-meta]');
    const inspJumps = erdShell.querySelector('[data-erd-insp-jumps]');
    const inspList = erdShell.querySelector('[data-erd-insp-list]');
    const resetBtn = erdShell.querySelector('[data-erd-reset]');
    const tablesByName = Object.fromEntries((schema.tables || []).map(t => [t.name, t]));
    const rels = schema.relations || [];
    let selectedTable = (schema.tables && schema.tables[0]) ? schema.tables[0].name : '';

    function esc(s) {
      return String(s).replace(/[&<>"']/g, ch => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[ch]));
    }

    function selectTable(name) {
      selectedTable = name;
      const tbl = tablesByName[name];
      if (!tbl) return;
      const linked = {};
      const relatedRels = rels.filter(r => r.from === name || r.to === name);
      relatedRels.forEach(r => {
        const peer = r.from === name ? r.to : r.from;
        linked[peer] = r.kind;
      });
      cards.forEach(c => {
        const tn = c.dataset.erdTable;
        c.classList.remove('is-selected', 'is-related-fk', 'is-related-composite', 'is-related-logical', 'is-dimmed');
        if (tn === name) c.classList.add('is-selected');
        else if (linked[tn] === 'composite-fk') c.classList.add('is-related-composite');
        else if (linked[tn] === 'fk') c.classList.add('is-related-fk');
        else if (linked[tn] === 'logical') c.classList.add('is-related-logical');
        else c.classList.add('is-dimmed');
      });
      if (inspTitle) inspTitle.textContent = `${tbl.name} (${tbl.domainLabel})`;
      if (inspMeta) inspMeta.textContent = `${tbl.summary} · 컬럼 ${(tbl.columns || []).length}개`;
      if (inspJumps) {
        inspJumps.innerHTML = Object.keys(linked).map(peer =>
          `<button type="button" class="erd-jump-btn" data-erd-jump="${esc(peer)}">${esc(peer)} ↗</button>`
        ).join('') || '<span style="font-size:13.5px;color:#52545c">독립 참조 테이블</span>';
        Array.from(inspJumps.querySelectorAll('[data-erd-jump]')).forEach(jb => {
          jb.addEventListener('click', () => {
            const p = jb.dataset.erdJump;
            fBtns.forEach(fb => fb.classList.toggle('is-active', fb.dataset.erdDomain === 'ALL'));
            cards.forEach(c => c.classList.remove('is-hidden'));
            selectTable(p);
          });
        });
      }
      if (inspList) {
        const lines = [];
        (tbl.constraints || []).forEach(con => lines.push(`<li><b>제약:</b> ${esc(con)}</li>`));
        relatedRels.forEach(r => {
          const badge = r.kind === 'fk' ? '물리 FK' : (r.kind === 'composite-fk' ? '활성 복합 FK' : '논리/Outbox 참조');
          lines.push(`<li><b>${badge}:</b> ${esc(r.from)} → ${esc(r.to)} (${esc(r.label)})</li>`);
        });
        inspList.innerHTML = lines.join('');
      }
    }

    cards.forEach(c => c.addEventListener('click', () => selectTable(c.dataset.erdTable)));
    fBtns.forEach(b => b.addEventListener('click', () => {
      const dom = b.dataset.erdDomain;
      fBtns.forEach(x => x.classList.toggle('is-active', x === b));
      cards.forEach(c => c.classList.toggle('is-hidden', !(dom === 'ALL' || c.dataset.erdDomain === dom)));
    }));
    mBtns.forEach(b => b.addEventListener('click', () => {
      const mode = b.dataset.erdMode;
      mBtns.forEach(x => x.classList.toggle('is-active', x === b));
      erdShell.dataset.erdDensity = mode;
    }));
    if (resetBtn) {
      resetBtn.addEventListener('click', () => {
        fBtns.forEach(x => x.classList.toggle('is-active', x.dataset.erdDomain === 'ALL'));
        cards.forEach(c => c.classList.remove('is-hidden', 'is-selected', 'is-related-fk', 'is-related-composite', 'is-related-logical', 'is-dimmed'));
        if (selectedTable) selectTable(selectedTable);
      });
    }
    if (selectedTable) selectTable(selectedTable);
  }

  // Tabbed 14-feature journey inspector
  const fjSection = document.getElementById('feature-journeys');
  if (fjSection) {
    const panels = Array.from(fjSection.querySelectorAll('.feature-journey'));
    const tabs = Array.from(fjSection.querySelectorAll('[data-fj-tab]'));
    const grpBtns = Array.from(fjSection.querySelectorAll('[data-fj-group]'));
    const idxLabel = document.getElementById('fj-index-label');
    let activeGroup = 'ALL';
    let activeId = panels[0] ? panels[0].id : '';

    function visibleTabs() {
      return tabs.filter(t => activeGroup === 'ALL' || t.dataset.fjGroup === activeGroup);
    }

    function activateJourney(panelId, scrollIntoView = false) {
      const targetPanel = panels.find(p => p.id === panelId) || panels[0];
      if (!targetPanel) return;
      activeId = targetPanel.id;
      panels.forEach(p => p.classList.toggle('is-active', p.id === activeId));
      tabs.forEach(t => t.classList.toggle('is-active', t.dataset.fjTab === activeId));
      const vis = visibleTabs();
      const pos = Math.max(0, vis.findIndex(t => t.dataset.fjTab === activeId)) + 1;
      if (idxLabel) idxLabel.textContent = `${pos} / ${vis.length || panels.length}`;
      if (scrollIntoView) targetPanel.scrollIntoView({ behavior: 'instant', block: 'nearest' });
    }

    function setJourneyGroup(group) {
      activeGroup = group;
      grpBtns.forEach(b => b.classList.toggle('is-active', b.dataset.fjGroup === group));
      tabs.forEach(t => t.classList.toggle('is-hidden', !(group === 'ALL' || t.dataset.fjGroup === group)));
      const vis = visibleTabs();
      if (vis.length && !vis.some(t => t.dataset.fjTab === activeId)) {
        activateJourney(vis[0].dataset.fjTab, false);
      } else {
        activateJourney(activeId, false);
      }
    }

    grpBtns.forEach(b => b.addEventListener('click', () => setJourneyGroup(b.dataset.fjGroup)));
    tabs.forEach(t => t.addEventListener('click', () => activateJourney(t.dataset.fjTab, false)));
    fjSection.querySelectorAll('[data-fj-dir]').forEach(b => b.addEventListener('click', () => {
      const vis = visibleTabs();
      if (!vis.length) return;
      const cur = Math.max(0, vis.findIndex(t => t.dataset.fjTab === activeId));
      const next = (cur + Number(b.dataset.fjDir) + vis.length) % vis.length;
      activateJourney(vis[next].dataset.fjTab, false);
    }));

    function syncFromHash() {
      const h = decodeURIComponent(location.hash.replace(/^#/, ''));
      if (h.startsWith('journey-')) {
        if (activeGroup !== 'ALL') setJourneyGroup('ALL');
        activateJourney(h, false);
      }
    }
    addEventListener('hashchange', syncFromHash);
    setJourneyGroup('ALL');
    syncFromHash();
  }
})();
'''

APP_NAV_ITEMS = [
    ('home', '홈', 'S-01'),
    ('map', '지도·시세', 'S-02'),
    ('compare', '비교·건물', 'S-03'),
    ('expense', '월지출·AI', 'S-04'),
    ('policy', '주거지원·공고', 'S-06'),
]


def _status_dot(tone, text):
    cls = {'ok': 'dot-ok', 'accent': 'dot-accent', 'warn': 'dot-warn'}.get(tone, 'dot-muted')
    return f'<span class="status-dot"><i class="{cls}" aria-hidden="true"></i>{e(text)}</span>'


def _app_topbar(active_key):
    nav_html = ''.join(
        f'<button type="button" class="{"is-current" if key == active_key else ""}" data-app-jump="{target}">{label}</button>'
        for key, label, target in APP_NAV_ITEMS
    )
    return (
        '<div class="app-topbar">'
        f'<span class="app-brand">{ICONS["brand"]}<span>주거안심 AI</span></span>'
        f'<nav class="app-nav" aria-label="웹 앱 메뉴">{nav_html}</nav>'
        '<span class="app-asof">2026-12-08 기준</span>'
        '</div>'
    )


def _map_base_svg():
    return (
        '<svg class="map-base-svg" viewBox="0 0 740 500" preserveAspectRatio="xMidYMid slice" aria-hidden="true">'
        '<rect x="0" y="0" width="740" height="500" fill="#f1f2ee"/>'
        '<path d="M0 0 L230 0 L190 120 L110 175 L0 160 Z" fill="#e4ece2"/>'
        '<path d="M570 0 L740 0 L740 190 L640 165 L585 95 Z" fill="#e4ece2"/>'
        '<rect x="260" y="210" width="120" height="75" rx="6" fill="#e7ece6"/>'
        '<g stroke="#e3e4df" stroke-width="5" fill="none">'
        '<path d="M60 220 L340 245 L510 195 L720 210"/><path d="M120 355 L420 330 L680 375"/>'
        '<path d="M235 40 L210 470"/><path d="M465 30 L485 480"/><path d="M615 70 L590 475"/></g>'
        '<g stroke="#d5d6d0" stroke-width="14" stroke-linecap="round" fill="none">'
        '<path d="M0 310 Q210 295 390 250 T740 265"/><path d="M175 0 Q205 220 275 500"/><path d="M415 0 L435 500"/></g>'
        '<g stroke="#ffffff" stroke-width="10" stroke-linecap="round" fill="none">'
        '<path d="M0 310 Q210 295 390 250 T740 265"/><path d="M175 0 Q205 220 275 500"/><path d="M415 0 L435 500"/></g>'
        '<g stroke="#a3a6ad" stroke-width="1.5" stroke-dasharray="5 5" fill="none">'
        '<path d="M135 165 L350 185 L370 390 L125 385 Z"/><path d="M350 185 L575 155 L585 370 L370 390"/></g>'
        '</svg>'
    )


def _screen_inner(s):
    w = s.get('widgets') or {}
    kind = w.get('kind', '')
    head = _app_topbar(s.get('navKey', 'home'))

    if kind == 'web-home':
        metrics = ''.join(
            f'<div class="home-metric"><small>{e(m["label"])}</small><strong>{e(m["value"])}</strong><span>{e(m["meta"])}</span></div>'
            for m in w.get('summaryStrip', [])
        )
        cols = []
        for idx, col in enumerate(w.get('columns', [])):
            rows_html = ''.join(f'<li><span>{e(r["k"])}</span><b>{e(r["v"])}</b></li>' for r in col['rows'])
            btn_cls = 'btn-ink' if idx == 0 else 'btn-ghost'
            cols.append(
                f'<div class="home-col">'
                f'<div class="home-col-head"><h6>{e(col["title"])}</h6>{_status_dot(col["statusTone"], col["statusText"])}</div>'
                f'<ul class="kv-list">{rows_html}</ul>'
                f'<div><button type="button" class="{btn_cls}" data-app-jump="{"S-02" if idx == 0 else "S-06"}">{e(col["actionLabel"])}</button></div>'
                '</div>'
            )
        return (
            head
            + '<div class="app-body">'
            + '<div class="app-page-head"><h5>안심 주거 판단 통합 홈</h5><p>Feature 1(실거래·건물·월지출 AI)과 Feature 2(복지로·마이홈·RAG Q&A)는 서로 장애를 전파하지 않습니다.</p></div>'
            + f'<div class="home-metrics">{metrics}</div>'
            + f'<div class="home-cols">{"".join(cols)}</div>'
            + '</div>'
        )

    if kind == 'web-map':
        dongs = w['dongs']
        default_dong = dongs[0]
        type_btns = ''.join(
            f'<button type="button" class="map-type-btn{" is-active" if i == 0 else ""}" data-map-type="{e(t)}">{e(t)}</button>'
            for i, t in enumerate(w['typeFilters'])
        )
        pins = ''.join(
            f'<button type="button" class="map-pin{" is-selected" if i == 0 else ""}{" is-insufficient" if d["sampleStatus"] == "INSUFFICIENT" else ""}" '
            f'data-dong-pin="{e(d["bjdCode"])}" style="left:{d["x"]}%;top:{d["y"]}%">'
            f'<span class="pin-dot" aria-hidden="true"></span>'
            f'<span>{e(d["umdName"])} · 월 {e(d["medianRent"])}만</span>'
            f'<span class="pin-cnt">({d["txCount"]})</span></button>'
            for i, d in enumerate(dongs)
        )
        stations = ''.join(
            f'<span class="map-station map-station-sub" style="left:{st["x"]}%;top:{st["y"]}%">{e(st["name"])}</span>'
            for st in w.get('landmarks', [])
        )
        tx_init = default_dong['transactions']
        tx_li = ''.join(
            f'<li><button type="button" class="tx-item{" is-selected" if i == 0 else ""}" data-tx-idx="{i}">'
            f'<span class="tx-item-l"><b>{e(t["building"])}</b><span>{e(t["sub"])} · {e(t["area"])}㎡ · {e(t["date"])}</span></span>'
            f'<span class="tx-item-r">{e(t["deposit"])} / {e(t["rent"])}만</span></button></li>'
            for i, t in enumerate(tx_init)
        )
        return (
            head
            + '<div class="map-workspace">'
            + '<div class="map-pane">'
            + _map_base_svg()
            + '<div class="map-overlay-top">'
            + f'<div class="map-search">{ICONS["search"]}<span>{e(w["searchQuery"])}</span></div>'
            + f'<div class="map-type-group" role="group" aria-label="주택 유형 필터">{type_btns}</div>'
            + '</div>'
            + stations + pins
            + f'<div class="map-caption">{ICONS["pin"]} {e(w["mapCaption"])}</div>'
            + '</div>'
            + '<div class="map-drawer">'
            + f'<div class="drawer-head"><h6 data-map-dong-title>종로구 {e(default_dong["umdName"])} 실거래</h6><span data-map-dong-code>{e(default_dong["bjdCode"])} · {default_dong["txCount"]}건</span></div>'
            + f'<div class="stat-trio"><div><small>최소 월세</small><b data-map-min>{e(default_dong["minRent"])}만원</b></div><div><small>중위 월세</small><b data-map-med>{e(default_dong["medianRent"])}만원</b></div><div><small>최대 월세</small><b data-map-max>{e(default_dong["maxRent"])}만원</b></div></div>'
            + f'<div class="inline-guard warn" data-map-guard style="display:{"flex" if default_dong["sampleStatus"] == "INSUFFICIENT" else "none"}">{ICONS["warn"]}<span>표본 {default_dong["txCount"]}건 — 5건 미만 판단 보류</span></div>'
            + f'<ul class="tx-click-list" data-map-tx-list>{tx_li}</ul>'
            + f'<div class="bldg-strip" data-map-bldg><b>건축HUB 표제부(캐시): {e(tx_init[0]["building"])}</b><small>주용도 {e(tx_init[0].get("purpose", tx_init[0]["sub"]))} · 사용승인 {e(tx_init[0].get("approved", "2017-05"))}</small></div>'
            + '<div class="quick-form">'
            + f'<div class="input-trio"><div class="input-cell"><small>면적</small><b data-map-inp-area>{e(tx_init[0]["area"])}㎡</b></div>'
            + f'<div class="input-cell"><small>보증금</small><b data-map-inp-dep>{e(tx_init[0]["deposit"])}만원</b></div>'
            + f'<div class="input-cell"><small>월세</small><b data-map-inp-rent>{e(tx_init[0]["rent"])}만원</b></div></div>'
            + f'<button type="button" class="btn-ink" style="width:100%" data-app-jump="S-03">{e(s["cta"])}</button>'
            + '</div>'
            + f'<script type="application/json" id="s02-dong-data">{json.dumps(dongs, ensure_ascii=False)}</script>'
            + '</div></div>'
        )

    if kind == 'web-comparison':
        rng = w['range']
        th = ''.join(f'<th>{e(h)}</th>' for h in w['tableHeaders'])
        trs = ''.join('<tr>' + ''.join(f'<td>{e(c)}</td>' for c in row) + '</tr>' for row in w['tableRows'])
        bldg_rows = ''.join(f'<li><span>{e(b["k"])}</span><b>{e(b["v"])}</b></li>' for b in w.get('buildingRows', []))
        return (
            head
            + '<div class="app-body">'
            + f'<div class="app-page-head"><h5>주변 실거래 비교 & 건축물대장 요약</h5><p>{e(w["criteriaLine"])}</p></div>'
            + '<div class="cmp-grid"><div class="range-panel">'
            + '<h6>동일 조건 월세 분포 (단위: 만원)</h6>'
            + '<div class="range-bar"><div class="range-band"></div>'
            + f'<span class="range-tag" style="left:{rng["myPct"]}%">{e(rng["myLabel"])}</span>'
            + f'<span class="range-marker" style="left:{rng["myPct"]}%"></span></div>'
            + f'<div class="range-ends"><span>{e(rng["minLabel"])}</span><b>{e(rng["medianLabel"])}</b><span>{e(rng["maxLabel"])}</span></div>'
            + f'<div class="ledger-box"><h6>건축HUB 표제부 (15134735 · 30일 캐시)</h6><ul class="kv-list">{bldg_rows}</ul></div>'
            + f'<div class="inline-guard warn">{ICONS["warn"]}<span>{e(w["guardNote"])}</span></div>'
            + f'<button type="button" class="btn-ink" style="width:100%" data-app-jump="S-04">{e(s["cta"])}</button>'
            + '</div><div class="web-table-wrap">'
            + f'<table class="web-table"><thead><tr>{th}</tr></thead><tbody>{trs}</tbody></table>'
            + '</div></div></div>'
        )

    if kind == 'web-expense':
        inps = ''.join(
            f'<div class="exp-field"><span>{e(i["label"])}</span><b>{e(i["val"])} {e(i["unit"])}</b></div>'
            for i in w['inputs']
        )
        bars = ''.join(f'<i style="width:{b["pct"]}%;background:{b["color"]}"></i>' for b in w['breakdown'])
        legs = ''.join(f'<span>{e(b["label"])} <b>{e(b["val"])}</b> ({b["pct"]}%)</span>' for b in w['breakdown'])
        ai = w.get('aiAnalysis') or {}
        ai_bullets = ''.join(f'<li><b>{e(x["tag"])}:</b> {e(x["text"])}</li>' for x in ai.get('points', []))
        return (
            head
            + '<div class="app-body">'
            + '<div class="app-page-head"><h5>월 고정 지출 계산 & AI 주거비 분석</h5><p>월세·관리비·대출원금·연금리를 BigDecimal 공식으로 합산한 뒤, 검증된 수치만 AI에 전달합니다.</p></div>'
            + '<div class="exp-grid">'
            + f'<div class="exp-inputs">{inps}</div>'
            + '<div class="exp-result">'
            + f'<div class="exp-total-row"><small>{e(w["totalLabel"])}</small><strong>{e(w["totalValue"])}</strong></div>'
            + f'<div class="exp-bar">{bars}</div>'
            + f'<div class="exp-leg">{legs}</div>'
            + f'<div class="ai-box"><div class="ai-box-head"><b>{ICONS["spark"]}<span>{e(ai.get("title", "AI 주거비 분석"))}</span></b><span class="ai-box-badge">{e(ai.get("guardBadge", "AiNumericGuard 통과"))}</span></div>'
            + f'<ul class="ai-bullets">{ai_bullets}</ul></div>'
            + f'<div class="inline-guard">{ICONS["shield"]}<span>{e(w["notice"])}</span></div>'
            + f'<div><button type="button" class="btn-ink" data-app-jump="S-05">{e(s["cta"])}</button></div>'
            + '</div></div></div>'
        )

    if kind == 'web-profile':
        rows = []
        for grp in w['groups']:
            opts = ''.join(
                f'<span class="prof-opt{" on" if opt.endswith("*") else ""}">{e(opt.rstrip("*"))}</span>'
                for opt in grp['options']
            )
            rows.append(f'<div class="prof-row"><label>{e(grp["label"])}</label><div class="prof-opts">{opts}</div></div>')
        return (
            head
            + '<div class="app-body"><div class="prof-wrap">'
            + f'<div class="app-page-head"><h5>주거지원 정책 조건 선택</h5><p>{e(w["progressLabel"])}</p>'
            + f'<div class="prof-prog"><i style="width:{w["progressPct"]}%"></i></div></div>'
            + ''.join(rows)
            + f'<div class="inline-guard">{ICONS["shield"]}<span>{e(w["notice"])}</span></div>'
            + f'<div style="display:flex;flex-wrap:wrap;gap:10px"><button type="button" class="btn-ink" data-app-jump="S-06">{e(s["cta"])}</button>'
            + f'<button type="button" class="btn-ghost" data-app-jump="S-06">{e(s["secondary"])}</button></div>'
            + '</div></div>'
        )

    if kind == 'web-policy-list':
        fbtns = ''.join(
            f'<button type="button" class="pol-filter-btn{" is-active" if i == 0 else ""}" data-pol-filter="{e(f["key"])}">{e(f["label"])}</button>'
            for i, f in enumerate(w['filters'])
        )
        rows = ''.join(
            f'<div class="pol-row" data-pol-src="{e(p["source"])}">'
            f'<div class="pol-name"><b>{e(p["title"])}</b><span>{e(p["org"])}</span></div>'
            f'<div class="pol-reason">{e(p["reason"])}</div>'
            f'<div>{_status_dot(p["tone"], p["status"])}</div>'
            f'<div class="pol-date">{e(p["checked"])} · <button type="button" class="btn-ghost" style="min-height:34px;padding:4px 10px" data-app-jump="{e(p.get("jump", "S-07"))}">상세</button></div>'
            '</div>'
            for p in w['policies']
        )
        return (
            head
            + '<div class="app-body">'
            + '<div class="pol-toolbar"><div><h5 style="margin:0;font-size:18px">복지로 정책 · 마이홈 모집공고 통합 추천</h5></div>'
            + f'<div style="display:flex;flex-wrap:wrap;gap:6px">{fbtns}</div></div>'
            + f'<div>{rows}</div>'
            + '</div>'
        )

    if kind == 'web-notice-detail':
        metas = ''.join(f'<li><span>{e(m["k"])}</span><b>{e(m["v"])}</b></li>' for m in w['metaRows'])
        qa = w.get('aiQa') or {}
        return (
            head
            + '<div class="app-body">'
            + f'<div class="app-page-head"><h5>{e(w["noticeTitle"])}</h5><p>마이홈 공공주택 모집공고(15108420) 원문 메타와 RAG 인용 Q&A를 제공합니다.</p></div>'
            + '<div class="pd-grid"><div class="pd-blocks">'
            + ''.join(f'<div class="pd-block"><b>{e(b["label"])}</b><p>{e(b["text"])}</p></div>' for b in w['blocks'])
            + f'<div class="ai-box" style="margin-top:14px"><div class="ai-box-head"><b>{ICONS["spark"]}<span>AI 모집공고 Q&A</span></b><span class="ai-box-badge">{e(qa.get("citationTag", "원문 인용"))}</span></div>'
            + f'<p style="margin:0;font-size:13.5px"><b>Q.</b> {e(qa.get("q", ""))}</p>'
            + f'<p style="margin:0;font-size:13.5px;color:#27272a"><b>A.</b> {e(qa.get("a", ""))}</p></div>'
            + '</div>'
            + f'<aside class="pd-rail"><ul class="kv-list">{metas}</ul>'
            + f'<div class="inline-guard warn">{ICONS["warn"]}<span>{e(w["unitGuard"])}</span></div>'
            + f'<button type="button" class="btn-ink" style="width:100%">{e(s["cta"])} {ICONS["ext"]}</button>'
            + '</aside></div></div>'
        )

    # web-policy-detail
    blks = ''.join(
        f'<div class="pd-block"><b>{e(b["label"])}</b><p>{e(b["text"])}</p></div>'
        for b in w['blocks']
    )
    metas = ''.join(f'<li><span>{e(m["k"])}</span><b>{e(m["v"])}</b></li>' for m in w['metaRows'])
    forms = ''.join(
        f'<li class="res-item"><span>{ICONS["file"]} {e(f_item["title"])}</span><b>{e(f_item["kind"])}</b></li>'
        for f_item in w.get('requiredForms', [])
    )
    qa = w.get('aiQa') or {}
    return (
        head
        + '<div class="app-body">'
        + f'<div class="app-page-head"><h5>{e(w["policyTitle"])}</h5><p>복지로 목록 servDtlLink · 신청단계(applmetList) · 필요 서식(basfrmList)과 고정 버전 원문을 대조합니다.</p></div>'
        + f'<div class="pd-grid"><div class="pd-blocks">{blks}'
        + f'<div class="ai-box" style="margin-top:14px"><div class="ai-box-head"><b>{ICONS["spark"]}<span>AI 정책 원문 Q&A</span></b><span class="ai-box-badge">{e(qa.get("citationTag", "RAG 인용"))}</span></div>'
        + f'<p style="margin:0;font-size:13.5px"><b>Q.</b> {e(qa.get("q", ""))}</p>'
        + f'<p style="margin:0;font-size:13.5px;color:#27272a"><b>A.</b> {e(qa.get("a", ""))}</p></div>'
        + '</div>'
        + f'<aside class="pd-rail"><ul class="kv-list">{metas}</ul>'
        + f'<div><b style="display:block;font-size:13.5px;margin-bottom:6px">필요 서류 · 서식 (basfrmList)</b><ul class="res-list">{forms}</ul></div>'
        + f'<button type="button" class="btn-ink" style="width:100%">{e(s["cta"])} {ICONS["ext"]}</button>'
        + '</aside></div></div>'
    )


def wireframes(block):
    screens = block['screens']
    strip_btns = ''.join(
        f'<button type="button" class="wf-strip-btn{" is-active" if i == 0 else ""}" data-wf-select="{e(s["id"])}" data-wf-group="{e(s["group"])}">'
        f'<b>{e(s["id"])}</b><span>{e(s["title"])}</span></button>'
        for i, s in enumerate(screens)
    )
    cards = []
    for i, s in enumerate(screens):
        cards.append(
            f'<div class="wf-screen{" is-active" if i == 0 else ""}" id="wireframe-{e(s["id"])}" data-wf-id="{e(s["id"])}" data-wf-group="{e(s["group"])}">'
            f'<div class="wf-screen-intro"><h4>{e(s["id"])} · {e(s["title"])}</h4><p>{e(s["scene"])}</p></div>'
            '<div class="wf-browser">'
            '<div class="wf-chrome">'
            f'<div class="wf-chrome-l"><span class="wf-dots" aria-hidden="true"><i></i><i></i><i></i></span>'
            f'<span class="wf-url">app.housing-safe.kr{e(s.get("urlPath", "/"))}</span></div>'
            f'<span class="wf-chrome-meta">{e(s["groupLabel"])} · {e(s["asOfBadge"])}</span>'
            '</div>'
            f'{_screen_inner(s)}'
            '</div>'
            f'<div class="wf-meta-foot"><span>상태: {e(s["state"])}</span><span>API: {e(s["api"])}</span></div>'
            '</div>'
        )
    return (
        '<div id="user-wireframes" class="wf-shell">'
        '<div class="wf-head-copy">'
        '<h3>여덟 화면 웹 앱 작업공간 · S-01~S-08 전체 흐름</h3>'
        '<p>실제 React SPA 웹 작업공간을 중심으로 <b>웹 16:10 / 모바일 390px</b> 전환과 <b>S-02 지도 핀·건축HUB·S-04 AI 주거비 분석·S-07 서식/Q&A·S-08 마이홈 공고</b>를 직접 확인할 수 있습니다. 모든 수치·정책 예시는 가상 예시다.</p>'
        '</div>'
        '<div class="wf-bar">'
        '<div class="wf-filter-bar" role="group" aria-label="와이어프레임 기능 필터">'
        '<button type="button" class="wf-tab is-active" data-wf-filter="ALL">전체 8화면</button>'
        '<button type="button" class="wf-tab" data-wf-filter="F1">Feature 1 · 지도·건물·월지출·AI</button>'
        '<button type="button" class="wf-tab" data-wf-filter="F2">Feature 2 · 프로필·정책·공고·Q&A</button>'
        '</div>'
        '<div class="wf-right-tools">'
        '<div class="wf-vp-toggle" role="group" aria-label="화면 폭 전환">'
        f'<button type="button" class="wf-vp-btn is-active" data-wf-vp="desktop">{ICONS["desktop"]}<span>웹 16:10</span></button>'
        f'<button type="button" class="wf-vp-btn" data-wf-vp="mobile">{ICONS["mobile"]}<span>모바일 390px</span></button>'
        '</div>'
        '<span class="wf-rail-info" id="wf-rail-info">1 / 8</span>'
        '<button type="button" class="wf-tool-btn" data-wf-nav="-1" aria-label="이전 화면">←</button>'
        '<button type="button" class="wf-tool-btn" data-wf-nav="1" aria-label="다음 화면">→</button>'
        '</div>'
        '</div>'
        f'<div class="wf-strip" role="tablist" aria-label="8개 웹 화면 전환">{strip_btns}</div>'
        f'<div class="wf-stage" id="wf-stage" data-wf-viewport="desktop">{"".join(cards)}</div>'
        '</div>'
    )


def feature_journeys(block):
    journeys = block['journeys']
    parts = [
        '<section id="feature-journeys">',
        '<h3>14개 기능 세부 흐름 · 42장면 탭 탐색기</h3>',
        '<p>기능 탭을 눌러 한 기능의 흐름과 3장면(입력·결과·예외)을 가로로 확인합니다. 인쇄 시에는 전체 14개 기능이 펼쳐집니다.</p>',
        '<div class="fj-controls">',
        '<div class="fj-groups" role="group" aria-label="기능 영역 필터">',
        '<button type="button" class="fj-group-btn is-active" data-fj-group="ALL">전체 (14)</button>',
        '<button type="button" class="fj-group-btn" data-fj-group="F1">Feature 1 (6)</button>',
        '<button type="button" class="fj-group-btn" data-fj-group="F2">Feature 2 (6)</button>',
        '<button type="button" class="fj-group-btn" data-fj-group="INT">통합 (2)</button>',
        '</div>',
        '<div class="fj-pager">',
        '<span class="wf-rail-info" id="fj-index-label">1 / 14</span>',
        '<button type="button" class="fj-nav-btn" data-fj-dir="-1">← 이전 기능</button>',
        '<button type="button" class="fj-nav-btn" data-fj-dir="1">다음 기능 →</button>',
        '</div>',
        '</div>',
        '<nav class="fj-tabs" aria-label="기능별 세부 설계 탭">',
    ]
    for i, j in enumerate(journeys):
        pid = f'journey-{e(j["id"])}'
        grp = e(j.get('group', 'INT'))
        parts.append(
            f'<button type="button" class="fj-tab{" is-active" if i == 0 else ""}" '
            f'data-fj-tab="{pid}" data-fj-group="{grp}">{e(j["id"])} · {e(j["name"])}</button>'
        )
    parts.append('</nav>')
    for i, j in enumerate(journeys):
        pid = f'journey-{e(j["id"])}'
        grp = e(j.get('group', 'INT'))
        parts.append(
            f'<section class="feature-journey{" is-active" if i == 0 else ""}" id="{pid}" data-fj-group="{grp}">'
            f'<div class="fj-head"><h3>{e(j["id"])} · {e(j["name"])}</h3><span class="fj-badge">{grp}</span></div>'
            '<ol class="journey-flow">'
        )
        parts.extend(f'<li>{e(step)}</li>' for step in j['flow'])
        parts.append('</ol><div class="journey-scenes">')
        for state in j['states']:
            parts.append(
                f'<article class="journey-scene"><small>{e(state["id"])}</small>'
                f'<h4>{e(state["title"])}</h4><p><strong>{e(state["heading"])}</strong></p>'
                f'<div class="wf-row">{e(state["body"])}</div>'
                f'<div class="scene-cta">{e(state["cta"])}</div></article>'
            )
        parts.append('</div><dl class="journey-contract">')
        for key, label in [('inputs', '입력'), ('api', 'API'), ('storage', '저장·트랜잭션'), ('mapping', '외부 응답 → DB'), ('next', '후속 흐름')]:
            parts.append(f'<div><dt>{label}</dt><dd>{e(j[key])}</dd></div>')
        parts.append('</dl></section>')
    return ''.join(parts) + '</section>'


def _erd_domain_overview_svg():
    return (
        '<div class="erd-overview-wrap">'
        '<svg class="erd-overview-svg" viewBox="0 0 980 410" role="img" aria-labelledby="erd-ov-title">'
        '<title id="erd-ov-title">4대 도메인 17테이블 아키텍처 관계도</title>'
        '<defs>'
        '<marker id="erd-arr-ink" markerWidth="8" markerHeight="8" refX="7" refY="3" orient="auto"><path d="M0 0 L7 3 L0 6" fill="#111318"/></marker>'
        '<marker id="erd-arr-rose" markerWidth="8" markerHeight="8" refX="7" refY="3" orient="auto"><path d="M0 0 L7 3 L0 6" fill="#c2417a"/></marker>'
        '</defs>'
        # Domain A
        '<rect x="16" y="16" width="215" height="240" rx="12" fill="#ffffff" stroke="#cbd5e1" stroke-width="1.5"/>'
        '<text x="30" y="42" fill="#334155" font-size="14" font-weight="bold">Domain A · 공통 마스터 (3)</text>'
        '<rect x="30" y="58" width="187" height="44" rx="7" fill="#f8fafc" stroke="#94a3b8"/><text x="42" y="85" fill="#111318" font-size="14" font-weight="bold">legal_dong (PK bjd)</text>'
        '<rect x="30" y="114" width="187" height="44" rx="7" fill="#f8fafc" stroke="#94a3b8"/><text x="42" y="141" fill="#111318" font-size="14" font-weight="bold">ingest_run (배치 이력)</text>'
        '<rect x="30" y="170" width="187" height="44" rx="7" fill="#f8fafc" stroke="#94a3b8"/><text x="42" y="197" fill="#111318" font-size="14" font-weight="bold">median_income_ref</text>'
        # Domain B
        '<rect x="258" y="16" width="335" height="240" rx="12" fill="#eff6ff" stroke="#93c5fd" stroke-width="1.5"/>'
        '<text x="274" y="42" fill="#1d4ed8" font-size="14" font-weight="bold">Domain B · Feature 1 (5)</text>'
        '<rect x="274" y="58" width="146" height="44" rx="7" fill="#ffffff" stroke="#60a5fa"/><text x="284" y="85" fill="#111318" font-size="13.5" font-weight="bold">building_ledger</text>'
        '<rect x="434" y="58" width="144" height="44" rx="7" fill="#ffffff" stroke="#60a5fa"/><text x="448" y="85" fill="#111318" font-size="13.5" font-weight="bold">home_card</text>'
        '<rect x="274" y="116" width="146" height="44" rx="7" fill="#ffffff" stroke="#60a5fa"/><text x="284" y="143" fill="#111318" font-size="13.5" font-weight="bold">rent_transaction</text>'
        '<rect x="434" y="116" width="144" height="44" rx="7" fill="#ffffff" stroke="#60a5fa"/><text x="454" y="143" fill="#111318" font-size="13.5" font-weight="bold">rent_stat</text>'
        '<rect x="274" y="176" width="304" height="44" rx="7" fill="#ffffff" stroke="#60a5fa"/><text x="288" y="203" fill="#111318" font-size="13.5" font-weight="bold">expense_analysis (대출금·금리 스냅샷)</text>'
        # Domain C
        '<rect x="618" y="16" width="346" height="240" rx="12" fill="#f0fdf4" stroke="#86efac" stroke-width="1.5"/>'
        '<text x="634" y="42" fill="#15803d" font-size="14" font-weight="bold">Domain C · Feature 2 (6)</text>'
        '<rect x="634" y="58" width="150" height="44" rx="7" fill="#ffffff" stroke="#4ade80"/><text x="646" y="85" fill="#111318" font-size="13.5" font-weight="bold">user_profile</text>'
        '<rect x="798" y="58" width="150" height="44" rx="7" fill="#ffffff" stroke="#4ade80"/><text x="810" y="85" fill="#111318" font-size="13.5" font-weight="bold">policy (CAS)</text>'
        '<rect x="634" y="116" width="150" height="44" rx="7" fill="#ffffff" stroke="#4ade80"/><text x="646" y="143" fill="#111318" font-size="13.5" font-weight="bold">policy_version</text>'
        '<rect x="798" y="116" width="150" height="44" rx="7" fill="#ffffff" stroke="#4ade80"/><text x="810" y="143" fill="#111318" font-size="13.5" font-weight="bold">policy_resource</text>'
        '<rect x="634" y="176" width="150" height="44" rx="7" fill="#ffffff" stroke="#4ade80"/><text x="646" y="203" fill="#111318" font-size="13.5" font-weight="bold">policy_rule</text>'
        '<rect x="798" y="176" width="150" height="44" rx="7" fill="#ffffff" stroke="#4ade80"/><text x="810" y="203" fill="#111318" font-size="13.5" font-weight="bold">housing_notice</text>'
        # Domain D
        '<rect x="16" y="278" width="948" height="114" rx="12" fill="#fdf2f8" stroke="#f9a8d4" stroke-width="1.5"/>'
        '<text x="32" y="304" fill="#9d174d" font-size="14" font-weight="bold">Domain D · Outbox · Python RAG · AI 가드레일 (3)</text>'
        '<rect x="32" y="320" width="286" height="52" rx="8" fill="#ffffff" stroke="#f472b6"/><text x="46" y="351" fill="#111318" font-size="14" font-weight="bold">outbox_event (SKIP LOCKED)</text>'
        '<rect x="346" y="320" width="286" height="52" rx="8" fill="#ffffff" stroke="#f472b6"/><text x="360" y="351" fill="#111318" font-size="14" font-weight="bold">rag_index_job (source_event UK)</text>'
        '<rect x="660" y="320" width="288" height="52" rx="8" fill="#ffffff" stroke="#f472b6"/><text x="674" y="351" fill="#111318" font-size="14" font-weight="bold">ai_analysis_log (NumericGuard)</text>'
        # Key Orthogonal Arrows
        '<path d="M217 136 L270 136" stroke="#111318" stroke-width="1.6" fill="none" marker-end="url(#erd-arr-ink)"/>'
        '<path d="M420 80 L432 80" stroke="#111318" stroke-width="1.6" fill="none" marker-end="url(#erd-arr-ink)"/>'
        '<path d="M873 102 L873 114" stroke="#c2417a" stroke-width="1.6" stroke-dasharray="5 3" fill="none" marker-end="url(#erd-arr-rose)"/>'
        '<path d="M709 220 L709 266 L175 266 L175 318" stroke="#c2417a" stroke-width="1.5" stroke-dasharray="5 3" fill="none" marker-end="url(#erd-arr-rose)"/>'
        '<path d="M318 346 L344 346" stroke="#111318" stroke-width="1.6" fill="none" marker-end="url(#erd-arr-ink)"/>'
        '</svg></div>'
    )


def erd(block):
    schema = block['schema']
    tables = schema.get('tables', [])
    cards_html = []
    for t in tables:
        cols_html = []
        for c in t.get('columns', []):
            k = (c.get('keys') or [''])[0]
            k_cls = f' k-{k}' if k in ('PK', 'FK', 'UK') else ''
            k_txt = '/'.join(c.get('keys') or ['-'])
            nn = 'NN' if not c.get('nullable', True) else 'NULL'
            core = '1' if c.get('core') else '0'
            cols_html.append(
                f'<div class="erd-col-row" data-core="{core}">'
                f'<span class="erd-key-badge{k_cls}">{e(k_txt)}</span>'
                f'<span class="erd-col-name">{e(c["name"])} <small style="color:#64748b">({nn})</small></span>'
                f'<span class="erd-col-type">{e(c["type"])}</span>'
                '</div>'
            )
        cards_html.append(
            f'<div class="erd-card" tabindex="0" role="button" data-erd-table="{e(t["name"])}" data-erd-domain="{e(t["domain"])}">'
            f'<div class="erd-card-head"><span class="erd-card-title"><i class="erd-dom-dot dom-{e(t["domain"])}" aria-hidden="true"></i>{e(t["name"])}</span>'
            f'<span class="erd-dom-tag">{e(t["domainLabel"])} · {len(t.get("columns", []))}col</span></div>'
            f'<div class="erd-cols">{"".join(cols_html)}</div>'
            '</div>'
        )
    return (
        '<figure class="fig erd-shell" id="mvp-erd" data-erd-density="keys">'
        '<figcaption>10개 외부 API 기반 4대 도메인 17테이블 인터랙티브 ERD</figcaption>'
        '<p class="erd-note">테이블 카드를 클릭하면 연결된 부모·자식 테이블과 물리 FK / 활성 복합 FK / 논리·Outbox 경계가 즉시 강조되며 하단 인스펙터에 DDL 제약과 점프 버튼이 표시됩니다.</p>'
        + _erd_domain_overview_svg()
        + '<div class="erd-toolbar">'
        + '<div class="erd-filters" role="group" aria-label="도메인 필터">'
        + '<button type="button" class="erd-filter-btn is-active" data-erd-domain="ALL">전체 (17)</button>'
        + '<button type="button" class="erd-filter-btn" data-erd-domain="A">공통 마스터 (3)</button>'
        + '<button type="button" class="erd-filter-btn" data-erd-domain="B">Feature 1 (5)</button>'
        + '<button type="button" class="erd-filter-btn" data-erd-domain="C">Feature 2 (6)</button>'
        + '<button type="button" class="erd-filter-btn" data-erd-domain="D">Outbox·RAG·AI (3)</button>'
        + '</div>'
        + '<div class="erd-modes">'
        + '<button type="button" class="erd-mode-btn is-active" data-erd-mode="keys">핵심 키 보기</button>'
        + '<button type="button" class="erd-mode-btn" data-erd-mode="full">전체 컬럼 보기</button>'
        + '<button type="button" class="erd-mode-btn" data-erd-reset>초기화</button>'
        + '</div>'
        + '</div>'
        + '<div class="erd-legend">'
        + '<span><i class="erd-swatch" style="background:#1d4ed8"></i>물리 1:N FK</span>'
        + '<span><i class="erd-swatch" style="background:#c2417a"></i>활성 포인터 복합 FK / Outbox</span>'
        + '<span><i class="erd-swatch" style="background:#64748b"></i>논리 조건 조인(FK 없음)</span>'
        + '</div>'
        + f'<div class="erd-grid">{"".join(cards_html)}</div>'
        + '<div class="erd-inspector">'
        + '<div class="erd-insp-head"><h4 data-erd-insp-title>테이블 선택</h4><span style="font-size:13.5px;color:#52545c" data-erd-insp-meta></span></div>'
        + '<div class="erd-insp-jumps" data-erd-insp-jumps></div>'
        + '<ul class="erd-insp-list" data-erd-insp-list></ul>'
        + '</div>'
        + f'<script type="application/json" id="erd-schema-json">{json.dumps(schema, ensure_ascii=False)}</script>'
        + '<p class="erd-note" style="margin-top:14px">전체 MySQL 8.4 DDL(Flyway V1~V6): <a href="contracts/mvp-erd.md">contracts/mvp-erd.md</a></p>'
        + '</figure>'
    )


ENGINE._BLOCKS['housing-wireframes'] = wireframes
ENGINE._BLOCKS['housing-journeys'] = feature_journeys
ENGINE._BLOCKS['housing-erd'] = erd
ENGINE.ARTICLE_CSS += CSS
ENGINE.REPORT_JS += '\n' + JS
ENGINE.REPORT_JS += r"""
window.addEventListener('load', async () => {
  if (!location.hash) return;
  const hashAtLoad = location.hash;
  await Promise.all(Array.from(document.images, img => img.decode ? img.decode().catch(() => {}) : Promise.resolve()));
  if (document.fonts && document.fonts.ready) await document.fonts.ready;
  requestAnimationFrame(() => requestAnimationFrame(() => {
    if (location.hash !== hashAtLoad) return;
    const target = document.getElementById(decodeURIComponent(hashAtLoad.slice(1)));
    if (target) target.scrollIntoView({block:'start', behavior:'instant'});
  }));
});
"""


def build():
    spec = json.loads((PKG / 'prd-deck.json').read_text(encoding='utf-8'))
    report = renderer.deck_to_report(spec)

    for section in report['sections']:
        if section['id'] == 'rp-users':
            section['blocks'].append({'type': 'housing-wireframes', 'screens': spec['wireframes']})
            section['blocks'].append({'type': 'housing-journeys', 'journeys': spec['featureJourneys']})
        elif section['id'] == 'rp-features':
            section['takeaway']['msg'] = '이 절은 기능 선택 UI가 아닙니다. **14개 기능 모두 채택된 설계이며 애플리케이션은 미구현**입니다.'
        elif section['id'] == 'rp-arch':
            section['blocks'].insert(0, {'type': 'housing-erd', 'schema': spec['erdSchema']})
            section['blocks'].insert(1, {
                'type': 'table',
                'title': '4대 도메인 17개 테이블 소유권 및 관계',
                'headers': ['도메인 · 관계', '종류', '보장 사항'],
                'rows': [
                    ['ingest_run → rent_transaction / rent_stat / policy_version / housing_notice', '실제 1:N FK', 'active_source 락 · api_call_count · 부분 실패 격리'],
                    ['building_ledger → home_card → expense_analysis', '실제 1:N FK', '다중 표제부 LIMIT 1 upsert(30d) · home_card.lease_type · request_hash'],
                    ['policy → policy_version → policy_resource / policy_rule', '실제 1:N FK', 'title 비정규화 ngram · ix_policy_version_hash 비고유 롤백 지원'],
                    ['policy → active_version_id', '복합 FK (V6)', '(id, active_version_id) → (policy_id, id) + 단조 active_version_no CAS'],
                    ['outbox_event → rag_index_job', 'SKIP LOCKED(+5m) · UK', 'Sweeper retry_count+1 · job_type(UPSERT/RETIRE) · 5회 DEAD_LETTER'],
                    ['legal_dong ↔ home_card / rent_transaction / housing_notice', '논리 조인 (FK 없음)', 'SGIS/VWorld 중심점(ri→umd) · brtcNm/pnu 파생 · 카카오 좌표 미저장'],
                ],
            })
            section['blocks'].insert(2, {
                'type': 'table',
                'title': '10개 외부 API → MySQL 17테이블 정규화 매핑',
                'headers': ['외부 API (2026-12-08 상태)', '핵심 응답 필드', '대상 테이블 및 정규화 규칙'],
                'rows': [
                    ['15126473 연립다세대 · 15126475 오피스텔 (HTTP 200)', '18태그 · useRRRight · preDeposit · deposit 쉼표', 'rent_transaction · lease_type/area_bucket 분리 · dedupe_hash+seq'],
                    ['15126472 단독/다가구 · 15126474 아파트 (Swagger A · G-3)', 'totalFloorAr(단독 · 결측 skipped) · aptNm', 'rent_transaction · lease_type · 단독 동 전체 분포(ALL) 비교'],
                    ['15134735 건축HUB 표제부 (Swagger A · G-1)', 'mgmBldrgstPk · mainPurpsCdNm · useAprDay · totArea', 'building_ledger LIMIT 1 upsert 30일 TTL · 위반 없음'],
                    ['Kakao Local REST 3종 (HTTP 200)', 'b_code · region_3depth_name · bun · ji · mountain_yn', 'home_card(lease_type) · 건축HUB 5키 추출 · (x,y) 좌표 미저장'],
                    ['15077871 행안부 법정동코드 (Swagger A · G-3)', 'region_cd · sgg_cd · locatadd_nm', 'legal_dong · SGIS/VWorld 중심점 · ri→umd · 12210~12330'],
                    ['15108347 지자체 · 15090532 중앙부처 (HTTP 200)', '이종 XML(wlfareInfoReld* vs servSe*) · basfrmList', 'policy* · 36건<=37/일 KST api_call_count · Chroma RAG'],
                    ['15108420 마이홈 임대·분양 (Swagger A · G-2)', '32/27필드(pblancId·houseSn·VARCHAR raw·url)', 'housing_notice · row_version CAS 격리 · fx_notice_search ngram'],
                ],
            })

    risk_sec = next((s for s in report['sections'] if s['id'] == 'rp-risk'), report['sections'][-2])
    audit = json.loads((PKG / 'evidence/2026-12-08_external-api-full-audit.json').read_text(encoding='utf-8'))['results']
    live_rows = [r for r in audit if r.get('businessStatus') == 'SUCCESS']
    gate_rows = [r for r in audit if r.get('businessStatus') != 'SUCCESS']

    risk_sec['blocks'].append({
        'type': 'table',
        'title': '2026-12-08 실응답 HTTP 200 검증 완료 (5종 · 13개 표본)',
        'headers': ['API · 오퍼레이션 (표본)', 'HTTP · 상태', '확인 건수 및 구조 메모'],
        'rows': [
            [
                f'{r["id"]} · {r["operation"]} ({r.get("sample", "")})',
                f'{r.get("httpStatus")} · {r.get("businessStatus")}',
                (
                    f'total {r.get("totalCount")}건 · 18태그 / 외부ID 없음 / 쉼표·패딩 확인'
                    if r['id'] in ('15126473', '15126475')
                    else f'total {r.get("totalCount")}건 · servDtlLink 목록 전용 확인'
                    if 'list' in r['operation'].lower()
                    else f'applmet={r.get("schemaNotes", {}).get("applmetListCount", 0)} · basfrm={r.get("schemaNotes", {}).get("basfrmListCount", 0)} 확인'
                    if r['id'] in ('15108347', '15090532')
                    else f'total {r.get("totalCount")}건 · b_code/bun/ji 추출 · 좌표 미저장'
                ),
            ]
            for r in live_rows
        ],
    })
    risk_sec['blocks'].append({
        'type': 'table',
        'title': 'Swagger 2.0 정본 A 검증 · 1-Click 활용신청 게이트 (5종 · 8개 오퍼레이션)',
        'headers': ['API · 오퍼레이션', 'HTTP · 상태', 'Swagger 정본 및 Wave 1 게이트'],
        'rows': [
            [
                f'{r["id"]} · {r["operation"]}',
                f'{r.get("httpStatus")} · {r.get("businessStatus")}',
                ('Swagger A·실응답 확인 · ' + ('G-1 건축물 조회 매칭률' if r['id'] == '15134735' else 'G-2 금액단위 교차 확인' if r['id'] == '15108420' else 'G-3 법정동 코드·표본 범위')),
            ]
            for r in gate_rows
        ],
    })
    risk_sec['blocks'].append({
        'type': 'custom',
        'framed': False,
        'html': (
            '<p><a href="evidence/2026-12-08_external-api-full-audit.md">2026-12-08 10개 API 전수 감사 및 기획서 11대 갭 매트릭스</a> · '
            '<a href="contracts/mvp-erd.md">17테이블 DDL 정본</a> · '
            '<a href="contracts/feat3-handoff.md">Feature 3 전달 계약 v1.1.0</a></p>'
        ),
    })

    report['referenceSources'] = renderer.collect_reference_sources(PKG, PKG)
    html = ENGINE.render_document(report)
    bad = renderer.find_small_fonts(html)
    if bad:
        raise SystemExit(f'Small fonts detected (<13px): {bad}')
    (PKG / 'prd.html').write_text(html, encoding='utf-8')
    print(json.dumps({
        'output': str(PKG / 'prd.html'),
        'screens': len(spec['wireframes']),
        'featureJourneys': len(spec['featureJourneys']),
        'detailScenes': sum(len(j['states']) for j in spec['featureJourneys']),
        'erdTables': len(spec['erdSchema']['tables']),
        'smallFonts': len(bad),
    }, ensure_ascii=False))


if __name__ == '__main__':
    build()
