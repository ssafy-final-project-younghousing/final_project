"""Compact, evidence-authored system zones and append-only worker lanes.

Original SVG renderer. No canvas editor, remote asset, graph runtime or copied artwork.
"""
from __future__ import annotations

from html import escape
import math
import re
import textwrap
from typing import Any

CSS = r'''
:is(.rp,.rpb) .system-scene{container-type:inline-size;overflow:visible;max-width:100%}
:is(.rp,.rpb) .system-scene .scene-wide{display:block;width:100%;height:auto}
:is(.rp,.rpb) .system-scene .scene-narrow{display:none;width:100%;max-width:420px;height:auto;margin:auto}
:is(.rp,.rpb) .scene-tools{display:none;justify-content:flex-end;margin:8px 0 0}
:is(.rp,.rpb) .scene-ready .scene-tools{display:flex}
:is(.rp,.rpb) .scene-tools button{font:inherit;font-size:14px;color:inherit;background:transparent;border:.7px solid #d9dde4;border-radius:7px;padding:5px 10px;cursor:pointer}
@container(max-width:759px){:is(.rp,.rpb) .system-scene .scene-wide{display:none}:is(.rp,.rpb) .system-scene .scene-narrow{display:block}}
@media print{:is(.rp,.rpb) .scene-tools,:is(.rp,.rpb) .scene-particle{display:none!important}:is(.rp,.rpb) .system-scene{break-inside:avoid}:is(.rp,.rpb) .system-scene .scene-wide{display:block}:is(.rp,.rpb) .system-scene .scene-narrow{display:none}}
'''

JS = r'''
function rpInitScenes(view){view.querySelectorAll('[data-system-scene]').forEach(host=>{
 if(host.dataset.sceneReady)return;host.dataset.sceneReady='true';host.classList.add('scene-ready');
 const svgs=[...host.querySelectorAll('svg')],button=host.querySelector('[data-scene-pause]'),media=matchMedia('(prefers-reduced-motion: reduce)');let visible=false,paused=false;
 const sync=()=>{svgs.forEach(svg=>{const running=visible&&!document.hidden&&!media.matches&&!paused&&svg.getBoundingClientRect().width>0;try{running?svg.unpauseAnimations():svg.pauseAnimations()}catch(e){}});if(button){button.textContent=paused?'다시 재생':'일시정지';button.setAttribute('aria-pressed',String(paused));}};
 if(button)button.onclick=()=>{paused=!paused;sync()};
 svgs.forEach(svg=>{try{svg.pauseAnimations()}catch(e){}});
 if('IntersectionObserver'in window){new IntersectionObserver(entries=>{visible=entries.some(e=>e.isIntersecting);sync()},{threshold:.1}).observe(host)}else visible=true;
 media.addEventListener('change',sync);document.addEventListener('visibilitychange',sync);if('ResizeObserver'in window)new ResizeObserver(sync).observe(host);sync();
});}
'''


def _e(value: Any) -> str:
    return escape(str(value or ''), quote=True)


def _wrap(text: Any, width: float, size: float = 16) -> list[str]:
    # Keep labels short in the authored scene; wrap instead of ellipsis or shrinking.
    return textwrap.wrap(str(text or ''), max(5, int((width - 22) / size)), break_long_words=False, break_on_hyphens=False) or ['']


def _text(x: float, y: float, lines: list[str], *, size: int = 16, bold: bool = False, anchor: str = 'middle', color: str = '#192330') -> str:
    return ''.join(f'<text x="{x:.1f}" y="{y+i*(size+5):.1f}" text-anchor="{anchor}" font-size="{size}" font-weight="{700 if bold else 400}" fill="{color}">{_e(line)}</text>' for i,line in enumerate(lines))


def _svg_start(uid: str, width: int, height: float, narrow: bool, caption: str) -> str:
    cls = 'scene-narrow' if narrow else 'scene-wide'
    return f'''<svg class="{cls}" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {width} {height:.0f}" role="img" aria-labelledby="{uid}-title"><title id="{uid}-title">{_e(caption)}</title><style>text{{font-family:Arial,'Apple SD Gothic Neo','Noto Sans KR',sans-serif}}.scene-particle{{pointer-events:none}}.scene-stage:focus rect:first-of-type,.scene-stage:hover rect:first-of-type{{stroke:#2478db;fill:#eaf2fd;outline:none}}@media(prefers-reduced-motion:reduce){{.scene-particle,.scene-arrival{{display:none}}}}@media print{{.scene-particle,.scene-arrival{{display:none}}}}</style><defs><marker id="{uid}-arrow" markerWidth="8" markerHeight="8" refX="7" refY="4" orient="auto" markerUnits="userSpaceOnUse"><path d="M1 1L7 4L1 7" fill="none" stroke="#8a96a5" stroke-width=".9" stroke-linecap="round" stroke-linejoin="round"/></marker></defs>'''


def _edge(path: str, uid: str, index: int, label: str = '', lx: float = 0, ly: float = 0, show_label: bool = False) -> str:
    # The arrowhead and particle follow exactly the same path geometry.
    text = ''
    if label and show_label:
        width=max(58,len(label)*15+12)
        text=f'<rect x="{lx-width/2:.1f}" y="{ly-16:.1f}" width="{width:.1f}" height="24" rx="4" fill="#fff"/>'+_text(lx,ly,[label],size=16)
    title=f'<title>{_e(label)}</title>' if label else ''
    return f'<path d="{path}" fill="none" stroke="#99a4b2" stroke-width="1" marker-end="url(#{uid}-arrow)" aria-label="{_e(label)}">{title}</path>{text}<circle class="scene-particle" r="3.2" fill="#2478db"><animateMotion path="{path}" dur="5s" begin="-{(index*.9)%5:.1f}s" repeatCount="indefinite"/></circle>'


def _zones_svg(b: dict[str, Any], narrow: bool) -> str:
    zones=b['zones']; width=360 if narrow else 900; cols=1 if narrow else min(3,len(zones)); gap=18 if narrow else 22; margin=12 if narrow else 16
    zonew=(width-margin*2-gap*(cols-1))/cols
    nodew=zonew-32
    zone_heights=[]
    for z in zones:
        total=58
        for n in z['nodes']:
            total += max(62, len(_wrap(n['title'],nodew,16))*21 + (len(_wrap(n['subtitle'],nodew,16))*21+4 if n.get('subtitle') else 0) + 24) + 24
        zone_heights.append(total+10)
    row_heights=[max(zone_heights[i:i+cols]) for i in range(0,len(zones),cols)]
    height=sum(row_heights)+gap*(len(row_heights)-1)+margin*2
    uid=_safe_id(b['id'])+('-m' if narrow else '-w')
    out=[_svg_start(uid,width,height,narrow,b.get('caption','시스템 경계와 데이터 흐름'))]
    boxes={}; nodes_markup=[]; zone_top=margin
    for i,z in enumerate(zones):
        row,col=divmod(i,cols)
        zone_top=margin+sum(row_heights[:row])+row*gap; x=margin+col*(zonew+gap); zh=row_heights[row]
        out.append(f'<rect x="{x:.1f}" y="{zone_top:.1f}" width="{zonew:.1f}" height="{zh:.1f}" rx="12" fill="#fcfcfd" stroke="#b8c1cd" stroke-width=".7" stroke-dasharray="4 4"/>')
        out.append(_text(x+zonew/2,zone_top+28,_wrap(z.get('title',z['id']),zonew-12,16),bold=True))
        y=zone_top+58
        for n in z['nodes']:
            lines=_wrap(n['title'],nodew,16); nh=max(62,len(lines)*21+(len(_wrap(n['subtitle'],nodew,16))*21+4 if n.get('subtitle') else 0)+24)
            nx=x+16;boxes[n['id']]=(nx,y,nodew,nh,row,col)
            nodes_markup.append(f'<rect x="{nx:.1f}" y="{y:.1f}" width="{nodew:.1f}" height="{nh:.1f}" rx="9" fill="#f1f5fa" stroke="#9eacbd" stroke-width=".7"/>')
            nodes_markup.append(_text(nx+nodew/2,y+25,lines,bold=True))
            if n.get('subtitle'):nodes_markup.append(_text(nx+nodew/2,y+nh-14-(len(_wrap(n['subtitle'],nodew,16))-1)*21,_wrap(n['subtitle'],nodew,16),size=16,color='#526173'))
            y+=nh+24
    edges_markup=[]
    for i,e in enumerate(b.get('edges',[])):
        a,c=boxes[e['from']],boxes[e['to']]; ax,ay,aw,ah,ar,ac=a; bx,by,bw,bh,br,bc=c
        if ar==br and ac!=bc:
            forward=bc>ac;sx=ax+aw if forward else ax;sy=ay+ah/2;tx=bx if forward else bx+bw;ty=by+bh/2
            dx=(tx-sx)*.45;path=f'M{sx:.1f},{sy:.1f} C{sx+dx:.1f},{sy:.1f} {tx-dx:.1f},{ty:.1f} {tx:.1f},{ty:.1f}'
        elif (ar,ac)==(br,bc):
            forward=by>ay;sx=ax+aw/2;sy=ay+ah if forward else ay;tx=bx+bw/2;ty=by if forward else by+bh
            path=f'M{sx:.1f},{sy:.1f} L{tx:.1f},{ty:.1f}'
        elif narrow:
            # Cross-zone edges use the side gutter, never pierce intervening nodes.
            sx=ax+aw;sy=ay+ah/2;tx=bx+bw;ty=by+bh/2;route=min(width-8,sx+9+(i%3)*3)
            path=f'M{sx:.1f},{sy:.1f} L{route:.1f},{sy:.1f} L{route:.1f},{ty:.1f} L{tx:.1f},{ty:.1f}'
        else:
            sx=ax+aw/2;sy=ay+ah;tx=bx+bw/2;ty=by;mid=(sy+ty)/2
            path=f'M{sx:.1f},{sy:.1f} C{sx:.1f},{mid:.1f} {tx:.1f},{mid:.1f} {tx:.1f},{ty:.1f}'
        # Full edge labels remain in reader prose; avoid drawing prose over tiny gaps.
        label=str(e.get('label','')); label_width=max(58,len(label)*15+12)
        enough_gap=(abs(tx-sx)>=label_width+20 and abs(ty-sy)<40)
        edges_markup.append(_edge(path,uid,i,label,(sx+tx)/2,(sy+ty)/2-7,show_label=bool(label and len(label)<=12 and enough_gap)))
    out+=edges_markup+nodes_markup
    return ''.join(out)+'</svg>'


def _word_width(value: str, size: float = 16) -> float:
    """Conservative font estimate: English words stay intact; Korean uses full em."""
    return sum(size * (.60 if ord(c) < 128 and not c.isspace() else .34 if c.isspace() else 1.0) for c in value)


def _stage_animation(start: float, end: float, *, completed: bool = False) -> str:
    # Each overlay shares one clock. Discrete transitions never flash adjacent stages.
    if completed:
        points = [(0,0), (end, .20), (.98,.20), (1,0)]
    else:
        points = [(0, 1 if start == 0 else 0)]
        if start > 0: points.append((start,1))
        points += [(end,0), (1,0)]
    times=';'.join(f'{time:.4f}' for time,_ in points)
    values=';'.join(str(value) for _,value in points)
    return f'<animate attributeName="opacity" values="{values}" keyTimes="{times}" calcMode="discrete" dur="8s" repeatCount="indefinite"/>'


def _lane_layout(lane: dict[str,Any], width: int, narrow: bool):
    items=[str(item) for item in lane['items']]
    start=12 if narrow else 176;gap=12 if narrow else 18;tail=22 if narrow else 100
    available=width-start-tail-gap*(len(items)-1)
    desired=[max(62, max((_word_width(word) for word in item.split()), default=0)+22) for item in items]
    compact=sum(desired)>available
    widths=[available/len(items)]*len(items) if compact else desired
    labels=[];legend=[]
    for j,(item,w) in enumerate(zip(items,widths)):
        if max((_word_width(word) for word in item.split()), default=0)>w-22:
            label=chr(65+j);legend.append(f'{label} · {item}')
        else:label=item
        labels.append(label)
    return start,gap,widths,labels,legend


def _lanes_svg(b: dict[str,Any],narrow:bool)->str:
    lanes=b['lanes'];width=360 if narrow else 900;uid=_safe_id(b['id'])+('-m' if narrow else '-w')
    plans=[];height=20
    for lane in lanes:
        start,gap,widths,labels,legend=_lane_layout(lane,width,narrow)
        tokenh=max(50,max(len(_wrap(label,w,16)) for label,w in zip(labels,widths))*21+18)
        legend_lines=[line for entry in legend for line in _wrap(entry,width-28,16)] if legend else []
        rowh=(38 if narrow else 10)+tokenh+24+len(legend_lines)*21
        plans.append((start,gap,widths,labels,legend_lines,tokenh,rowh));height+=rowh
    out=[_svg_start(uid,width,height,narrow,b.get('caption','워커 사이 데이터 이동'))]
    y=16
    for i,(lane,plan) in enumerate(zip(lanes,plans)):
        start,gap,widths,labels,legend_lines,tokenh,rowh=plan
        sloty=y+30 if narrow else y
        out.append(_text(16,y+20,[lane['title']],anchor='start',bold=True))
        x=start;boxes=[];count=len(labels);period_slots=count+1
        for j,(item,label,tokenw) in enumerate(zip(lane['items'],labels,widths)):
            a=j/period_slots;z=(j+.72)/period_slots
            stage=f'{uid}-lane-{i}-stage-{j}'
            out.append(f'<g class="scene-stage" id="{stage}" data-lane="{_e(lane["id"])}" data-stage="{j}" data-phase-start="{a:.4f}" data-phase-end="{z:.4f}" tabindex="0" role="group" aria-label="{_e(lane["title"])} · {j+1}단계 · {_e(item)}"><title>{_e(item)}</title>')
            out.append(f'<rect x="{x:.1f}" y="{sloty:.1f}" width="{tokenw:.1f}" height="{tokenh}" rx="6" fill="#f1f5fa" stroke="#a0adbd" stroke-width=".7"/>')
            for completed in [True,False]:
                cls='scene-stage-complete' if completed else 'scene-stage-active'
                out.append(f'<rect class="{cls} scene-arrival" x="{x:.1f}" y="{sloty:.1f}" width="{tokenw:.1f}" height="{tokenh}" rx="6" fill="#82b5f0" opacity="0" pointer-events="none">{_stage_animation(a,z,completed=completed)}</rect>')
            lines=_wrap(label,tokenw,16)
            out.append(_text(x+tokenw/2,sloty+(tokenh-len(lines)*21)/2+16,lines,size=16))
            out.append('</g>');boxes.append((x,tokenw));x+=tokenw+gap
        cy=sloty+tokenh/2
        # A hand-off leaves the active tile and lands at the next tile on the same path.
        for j in range(count-1):
            sx=boxes[j][0]+boxes[j][1];tx=boxes[j+1][0];path=f'M{sx:.1f},{cy:.1f} L{tx:.1f},{cy:.1f}'
            a=(j+.72)/period_slots;z=(j+1)/period_slots
            times=f'0;{a:.4f};{z:.4f};1'
            out.append(f'<path class="scene-stage-link" data-lane="{_e(lane["id"])}" data-from-stage="{j}" data-to-stage="{j+1}" d="{path}" fill="none" stroke="#99a4b2" stroke-width="1" marker-end="url(#{uid}-arrow)"/>')
            out.append(f'<circle class="scene-particle scene-stage-packet" data-lane="{_e(lane["id"])}" data-transfer="{j}" r="3" fill="#2478db" opacity="0"><animateMotion path="{path}" dur="8s" keyPoints="0;0;1;1" keyTimes="{times}" calcMode="linear" repeatCount="indefinite"/><animate attributeName="opacity" values="0;1;0;0" keyTimes="{times}" calcMode="discrete" dur="8s" repeatCount="indefinite"/></circle>')
        # Keep the accepted lane continuation; it now leaves revision instead of feeding it alone.
        end=boxes[-1][0]+boxes[-1][1]
        if width-18-end>12:
            path=f'M{end:.1f},{cy:.1f} L{width-18:.1f},{cy:.1f}'
            a=(count-.28)/period_slots;z=count/period_slots;times=f'0;{a:.4f};{z:.4f};1'
            out.append(f'<path d="{path}" fill="none" stroke="#99a4b2" stroke-width="1" marker-end="url(#{uid}-arrow)"/>')
            out.append(f'<circle class="scene-particle" r="3" fill="#2478db" opacity="0"><animateMotion path="{path}" dur="8s" keyPoints="0;0;1;1" keyTimes="{times}" calcMode="linear" repeatCount="indefinite"/><animate attributeName="opacity" values="0;1;0;0" keyTimes="{times}" calcMode="discrete" dur="8s" repeatCount="indefinite"/></circle>')
        if legend_lines:out.append(_text(16,sloty+tokenh+20,legend_lines,anchor='start',size=16,color='#526173'))
        y+=rowh
    return ''.join(out)+'</svg>'


def _safe_id(value: str)->str:
    return 'scene-'+re.sub(r'[^a-zA-Z0-9_-]','-',str(value))


def render_system_scene(b:dict[str,Any])->str:
    if not b.get('id'):raise ValueError('system-scene requires a unique id')
    mode=b.get('mode','zones')
    if mode=='zones':
        zones=b.get('zones',[])
        if not zones or len(zones)>6:raise ValueError('system-scene zones requires 1–6 focused zones; split larger views')
        ids=[n.get('id') for z in zones for n in z.get('nodes',[])]
        if not ids or len(ids)>12 or any(not x for x in ids) or len(ids)!=len(set(ids)):raise ValueError('system-scene requires 1–12 unique node ids')
        if any(not z.get('id') or not z.get('nodes') for z in zones):raise ValueError('system-scene zones need id and nodes')
        if any(e.get('from') not in ids or e.get('to') not in ids for e in b.get('edges',[])):raise ValueError('system-scene edge endpoint not found')
        render=_zones_svg
    elif mode=='message-lanes':
        lanes=b.get('lanes',[]);ids=[l.get('id') for l in lanes]
        if not lanes or len(lanes)>5 or any(not x for x in ids) or len(ids)!=len(set(ids)):raise ValueError('message-lanes needs 1–5 unique lanes')
        if any(not l.get('title') or not 1<=len(l.get('items',[]))<=5 for l in lanes):raise ValueError('message-lanes requires title and 1–5 short tokens per lane')
        render=_lanes_svg
    else:raise ValueError('system-scene mode must be zones or message-lanes')
    caption=_e(b.get('caption','데이터 흐름'))
    return f'<figure class="fig rv system-scene" id="{_e(b["id"])}" data-system-scene="true"><figcaption>{caption}</figcaption>{render(b,False)}{render(b,True)}<div class="scene-tools"><button type="button" data-scene-pause aria-pressed="false">일시정지</button></div></figure>'
