#!/usr/bin/env python3
"""Validate an enterprise feature/initiative spec package (7 subfolders + prd.md + visual prd.html)."""

from __future__ import annotations

import argparse
import html.parser
import json
import re
from pathlib import Path

REQUIRED_DIRS = ("reasoning", "evidence", "experience", "contracts", "quality", "delivery", "references")
BANNED_PATTERNS = [
    (re.compile(r"lorem\s+ipsum", re.IGNORECASE), "Contains placeholder 'Lorem ipsum'"),
]



FONT_SIZE_RX = re.compile(r"""(?<![\w\[*=-])font-size\s*[:=]\s*["']?\s*([0-9]*\.?[0-9]+)\s*(px|rem|em)?""", re.IGNORECASE)
MIN_FONT_PX = 13.0


def find_small_fonts(text: str, floor: float = MIN_FONT_PX) -> list[str]:
    """Return font-size declarations below the readable floor (default 12px). `[style*="font-size:11px"]` selectors are ignored."""
    bad: list[str] = []
    for m in FONT_SIZE_RX.finditer(text):
        val, unit = float(m.group(1)), (m.group(2) or "px").lower()
        px = val * 16 if unit in ("rem", "em") else val
        if px < floor:
            bad.append(m.group(0).strip())
    return bad

class VisualPrdParser(html.parser.HTMLParser):
    def __init__(self) -> None:
        super().__init__()
        self.has_charset = False
        self.has_title = False
        self.in_title = False
        self.nav_count = 0
        self.section_count = 0
        self.svg_count = 0
        self.table_count = 0
        self.button_count = 0
        self.external_imgs: list[str] = []

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        amap = {k.lower(): (v or "") for k, v in attrs}
        t = tag.lower()
        if t == "meta" and ("charset" in amap or "utf-8" in amap.get("content", "").lower()):
            self.has_charset = True
        elif t == "title":
            self.in_title = True
        elif t in ("nav", "aside"):
            self.nav_count += 1
        elif t == "section":
            self.section_count += 1
        elif t == "svg":
            self.svg_count += 1
        elif t == "table":
            self.table_count += 1
        elif t == "button":
            self.button_count += 1
        elif t == "img" and amap.get("src", "").startswith(("http://", "https://")):
            self.external_imgs.append(amap["src"])

    def handle_endtag(self, tag: str) -> None:
        if tag.lower() == "title":
            self.in_title = False

    def handle_data(self, data: str) -> None:
        if self.in_title and data.strip():
            self.has_title = True


def validate_package(pkg_dir: Path) -> dict:
    errors: list[str] = []
    warnings: list[str] = []
    passes: list[str] = []

    if not pkg_dir.is_dir():
        return {"ok": False, "errors": [f"Package directory not found: {pkg_dir}"], "warnings": [], "passes": []}

    # 1. Check README.md & 7 subfolders
    readme = pkg_dir / "README.md"
    if readme.is_file():
        passes.append("Package README.md index present")
    else:
        errors.append("Missing package README.md")

    missing_dirs = [d for d in REQUIRED_DIRS if not (pkg_dir / d).is_dir()]
    empty_dirs = [d for d in REQUIRED_DIRS if (pkg_dir / d).is_dir() and not any((pkg_dir / d).glob("*.md"))]
    if missing_dirs:
        errors.append(f"Missing semantic subfolder(s): {', '.join(missing_dirs)}")
    elif empty_dirs:
        errors.append(f"Subfolder(s) have no markdown files: {', '.join(empty_dirs)}")
    else:
        passes.append("All 7 semantic subfolders exist and contain markdown artifacts")

    # 2. Check prd.md
    prd_md = pkg_dir / "prd.md"
    if not prd_md.is_file():
        errors.append("Missing canonical prd.md")
    else:
        md_text = prd_md.read_text(encoding="utf-8")
        for rx, msg in BANNED_PATTERNS:
            if rx.search(md_text):
                errors.append(f"prd.md: {msg}")
        for prefix, label in (("REQ-", "Requirement ID"), ("WAVE-", "Implementation Wave ID")):
            if prefix in md_text:
                passes.append(f"prd.md contains {label} ({prefix}*)")
            else:
                errors.append(f"prd.md is missing {label} ({prefix}*) for downstream traceability")
        if any(k in md_text for k in ("Out of Scope", "Non-Goal", "비목표", "제외 범위")):
            passes.append("prd.md explicitly defines Out-of-Scope / Non-Goals")
        else:
            warnings.append("prd.md should explicitly state Out-of-Scope / Non-Goals")

    # 3. Check prd.html
    deck_path = pkg_dir / "prd-deck.json"
    if deck_path.is_file():
        deck = json.loads(deck_path.read_text(encoding="utf-8"))
        showcase = deck.get("wireframeShowcase") or deck.get("customerJourney", {}).get("wireframeShowcase") or {}
        for screen in showcase.get("screens", []):
            code = screen.get("id", "unknown")
            sections = screen.get("sections") or []
            if code == "S-02" and not screen.get("html") and not any(item.get("kind") == "map" for item in sections):
                errors.append("S-02 map screen has no visible map UI")
            for section in sections:
                if section.get("kind") == "cards" and any(item.get("title") in {"kind", "searchQuery", "typeFilters", "dongs", "blocks", "metaRows", "aiQa"} for item in section.get("items", [])):
                    errors.append(f"{code} exposes schema keys as wireframe cards")
    prd_html = pkg_dir / "prd.html"
    html_stats: dict[str, int] = {}
    if not prd_html.is_file():
        errors.append("Missing interactive visual prd.html")
    else:
        html_text = prd_html.read_text(encoding="utf-8")
        p = VisualPrdParser()
        p.feed(html_text)
        html_stats = {
            "bytes": len(html_text.encode("utf-8")),
            "sections": p.section_count,
            "svgs": p.svg_count,
            "tables": p.table_count,
            "buttons": p.button_count,
        }
        if not p.has_charset or not p.has_title:
            errors.append("prd.html missing UTF-8 charset or <title>")
        else:
            passes.append("prd.html has valid UTF-8 charset and <title>")

        for rx, msg in BANNED_PATTERNS:
            if rx.search(html_text):
                errors.append(f"prd.html: {msg}")

        if re.search(r"<pre[^>]*>[^<]*[├└]──", html_text):
            warnings.append("prd.html uses raw <pre> ASCII box-drawing tree (├──/└──) which wraps poorly; use structured flex rows instead")
        if "-webkit-background-clip: text" in html_text or "background-clip: text" in html_text:
            warnings.append("prd.html uses gradient clipped text (AI-slop tell); use solid high-contrast ink instead")

        if p.nav_count >= 1:
            passes.append("prd.html includes TOC / navigation container")
        else:
            errors.append("prd.html missing <nav> or <aside> TOC navigation")

        if p.section_count >= 5:
            passes.append(f"prd.html structured into {p.section_count} visual sections")
        else:
            errors.append(f"prd.html has only {p.section_count} <section> elements (expected >= 5)")

        if p.svg_count >= 2:
            passes.append(f"prd.html embeds {p.svg_count} inline SVG diagrams (C4 / Flow / Wave DAG)")
        else:
            errors.append(f"prd.html has {p.svg_count} inline SVGs (expected >= 2 for C4, Flow & Wave DAG)")

        # Enforce the report-builder engine output (reject hand-written static stubs)
        engine_gates = (
            ("rp-hud", "single top bar (identity | section chips | theme)"),
            ("rp-nav", "scroll-spy section chips (.rp-nav)"),
            ("report-progress", "reading progress bar"),
            ("sec-head", "big-numeral section headers (.sec-head)"),
            ("requestAnimationFrame", "count-up motion (requestAnimationFrame)"),
            ("data-theme", "Light/Dark theme switch (data-theme)"),
        )
        for token, desc in engine_gates:
            if token in html_text:
                passes.append(f"prd.html includes {desc}")
            else:
                errors.append(f"prd.html missing {desc} — compile via scripts/render_prd_html.py (report-builder engine) instead of writing a static stub")
        if "fig-c4" in html_text or "rp-canvas-fallback" in html_text or "data-system-scene" in html_text:
            passes.append("prd.html includes architecture scene or semantic architecture fallback")
        else:
            errors.append("prd.html missing architecture view — provide c4Nodes or architectureViews")
        if any(t in html_text for t in ("seg-glider", "miller-grid", "data-step=")) or re.search(r'<(?:main|section)[^>]+data-mode=["\'](?:stage|deck|present)["\']', html_text):
            errors.append("prd.html still contains the retired Keynote stage markup (data-mode / seg-glider / miller-grid / data-step) — recompile with the current render_prd_html.py")

        for rule, label, is_err in (
            ("prefers-reduced-motion", "prefers-reduced-motion accessibility rule", True),
            ("@media print", "@media print stylesheet", False),
            ("tabular-nums", "tabular-nums numeric alignment", False),
            ("keep-all", "Korean CJK word-break: keep-all", False),
        ):
            if rule in html_text:
                passes.append(f"prd.html includes {label}")
            elif is_err:
                errors.append(f"prd.html missing {label}")
            else:
                warnings.append(f"prd.html missing {label}")

        if p.external_imgs:
            warnings.append(f"prd.html references {len(p.external_imgs)} external image URL(s); prefer inline SVG")
        else:
            passes.append("prd.html has zero external image dependencies (100% offline self-contained)")

    return {
        "package_dir": str(pkg_dir),
        "ok": len(errors) == 0,
        "html_stats": html_stats,
        "passes": passes,
        "warnings": warnings,
        "errors": errors,
    }


def main() -> int:
    ap = argparse.ArgumentParser(description="Validate a prd-all-in-one-builder feature package.")
    ap.add_argument("package_dir", type=Path, help="Path to <feature-or-initiative> package directory")
    ap.add_argument("--json", action="store_true", help="Print JSON output")
    args = ap.parse_args()

    rep = validate_package(args.package_dir.resolve())
    if args.json:
        print(json.dumps(rep, ensure_ascii=False, indent=2))
    else:
        status = "PASS" if rep["ok"] else "FAIL"
        print(f"[{status}] {rep['package_dir']} {rep['html_stats']}")
        for item in rep["passes"]:
            print(f"  ✓ {item}")
        for item in rep["warnings"]:
            print(f"  ! {item}")
        for item in rep["errors"]:
            print(f"  ✗ {item}")
    return 0 if rep["ok"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
