"""Compile C4 to a fixed, clustered Graphviz SVG; no browser graph editor."""
import base64
import json
import re
import shutil
import subprocess
import textwrap


def render_c4_structure(block):
    if not shutil.which('dot'):
        raise ValueError('System structure rendering requires Graphviz dot at build time. Install Graphviz; generated HTML needs no runtime dependency.')
    q = lambda value: json.dumps(str(value), ensure_ascii=False)
    nodes = block['nodes']
    indexes = {n['id']: f'n{i}' for i, n in enumerate(nodes)}
    rankdir = str(block.get('layout', 'LR')).upper()
    if rankdir not in ('LR', 'TB'):
        rankdir = 'LR'
    lines = ['digraph C4 {', f'graph [rankdir={rankdir}, bgcolor="transparent", pad="0.35", nodesep="0.55", ranksep="1.1", compound=true, splines=polyline, fontname="Arial", fontsize=18];', 'node [penwidth=0.75, shape=box, style="rounded,filled", fillcolor="#f3f6fa", color="#6b7d93", fontcolor="#17263a", fontname="Arial", fontsize=16, margin="0.22,0.18", width=2.8];', 'edge [penwidth=0.9, fontname="Arial", fontsize=14, color="#64748b", fontcolor="#334155", arrowsize=0.7];']
    def emit(n):
        meta = ' · '.join(str(n[k]) for k in ('kind','technology') if n.get(k))
        title = '\n'.join(textwrap.wrap(n.get('title', n['id']), 24))
        detail = '\n'.join(textwrap.wrap(n.get('detail', ''), 32))
        label = '\n\n'.join(x for x in (title, meta, detail) if x)
        fill = '#ffffff' if n.get('kind') in ('person','external') else '#edf3fa'
        return f'{indexes[n["id"]]} [label={q(label)}, fillcolor={q(fill)}];'
    for i, group in enumerate(block.get('boundaries', [])):
        lines += [f'subgraph cluster_{i} {{', f'label={q(group.get("title", group["id"]))}; labelloc="t"; labeljust="l"; color="#7b8ca3"; style="rounded,dashed"; margin=28;']
        lines += [emit(n) for n in nodes if n.get('parent') == group['id']]
        lines.append('}')
    lines += [emit(n) for n in nodes if not n.get('parent')]
    for edge in block.get('edges', []):
        label = '\n'.join(textwrap.wrap(edge['label'], 22))
        lines.append(f'{indexes[edge["from"]]} -> {indexes[edge["to"]]} [label={q(label)}];')
    lines.append('}')
    svg = subprocess.run(['dot','-Tsvg'], input='\n'.join(lines), text=True, capture_output=True, check=True, timeout=30).stdout
    width = float(re.search(r'viewBox="[\d.]+ [\d.]+ ([\d.]+)', svg).group(1))
    # Native diagram size is retained inside a scroll region, never shrink text to fit.
    data = base64.b64encode(svg.encode()).decode()
    from html import escape
    return f'<div class="c4-structure" style="overflow-x:auto;max-width:100%" tabindex="0" aria-label="시스템 구조도. 넓은 그림은 좌우로 스크롤할 수 있습니다"><img alt="{escape(block.get("caption", "시스템 경계와 관계"), quote=True)}" src="data:image/svg+xml;base64,{data}" style="display:block;width:{width:.0f}px;min-width:{width:.0f}px;max-width:none;height:auto"/></div>'
