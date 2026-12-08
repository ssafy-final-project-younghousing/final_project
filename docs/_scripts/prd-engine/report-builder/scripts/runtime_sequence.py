"""Persistent request map: keep participants in place while the active transfer changes."""
from html import escape
import math
import re
import textwrap

CSS = r'''
:is(.rp,.rpb) .rs-canvas-footer{margin-top:16px;padding-top:12px;border-top:.7px solid var(--line-hair,#e3e7ed)}
:is(.rp,.rpb) .rs-canvas-footer .rs-controls{margin:0 0 10px}

:is(.rp,.rpb) .runtime-story{margin:30px 0}
:is(.rp,.rpb) .runtime-story>.rs-caption{margin:0 0 16px;font-size:20px;font-weight:600;line-height:1.6;letter-spacing:0}
:is(.rp,.rpb) .runtime-story>.rs-canvas{margin:0 0 20px;padding:18px;border:.7px solid var(--line-hair,#e3e7ed);border-radius:16px}
:is(.rp,.rpb) .rs-step-reader{margin:0}

:is(.rp,.rpb) [data-runtime-sequence]{container-type:inline-size}
:is(.rp,.rpb) [data-runtime-sequence] .rs-network{display:block;width:100%;max-width:900px;height:auto;margin:12px auto}
:is(.rp,.rpb) [data-runtime-sequence] .rs-arrow-mobile{display:none;max-width:420px}
@container(max-width:679px){:is(.rp,.rpb) [data-runtime-sequence] .rs-arrow-wide{display:none}:is(.rp,.rpb) [data-runtime-sequence] .rs-arrow-mobile{display:block}}
:is(.rp,.rpb) .rs-event-edge{opacity:1;transition:opacity .35s}
:is(.rp,.rpb) .rs-ready .rs-event-edge{opacity:.24}
:is(.rp,.rpb) .rs-event-edge .rs-packet{display:none}
:is(.rp,.rpb) .rs-event-edge.rs-path-active{opacity:1}
:is(.rp,.rpb) .rs-path-active .rs-link{stroke:#2478db;stroke-width:1.3}
:is(.rp,.rpb) .rs-path-active .rs-packet{display:block}
:is(.rp,.rpb) .rs-actor rect{fill:#f5f7fb;stroke:#aeb9c8;stroke-width:.7;transition:fill .35s}
:is(.rp,.rpb) .rs-actor.rs-actor-active rect{fill:#eaf2ff;stroke:#669add}
:is(.rp,.rpb) .rs-actor-key{display:flex;flex-wrap:wrap;gap:8px 20px;padding:0;margin:12px 0;list-style:none}
:is(.rp,.rpb) .rs-actor-key li{font-size:13px;margin:0;line-height:1.6;word-break:keep-all}
:is(.rp,.rpb) .rs-actor-key b{display:inline-block;color:#2478db;margin-right:5px}
:is(.rp,.rpb) .rs-row{position:relative;padding:20px 24px;border:0;border-radius:12px;overflow:hidden;box-shadow:none;background:#f8faff;min-height:140px;box-sizing:border-box;margin:0 0 12px}
:is(.rp,.rpb) .rs-ready .rs-row{display:none}
:is(.rp,.rpb) .rs-ready .rs-row[aria-current=true]{display:block}
:is(.rp,.rpb) .rs-event-title{font-size:17px;font-weight:650;margin:0 0 12px}
:is(.rp,.rpb) .rs-explain{font-size:16px;line-height:1.8;margin:0;word-break:keep-all}
:is(.rp,.rpb) .rs-controls{display:none;gap:8px;align-items:center;flex-wrap:wrap;margin:12px 0}
:is(.rp,.rpb) .rs-ready .rs-controls{display:flex}
:is(.rp,.rpb) .rs-controls button{font:inherit;font-size:13px;border:.7px solid #d9dde4;border-radius:6px;background:var(--bg-stage,#fff);color:inherit;padding:5px 10px}
:is(.rp,.rpb) .rs-note{font-size:13px;line-height:1.6}
@media(prefers-reduced-motion:reduce){.rs-packet{display:none!important}.rs-event-edge,.rs-actor rect{transition:none!important}}
@media print{:is(.rp,.rpb) .rs-row{display:block!important;min-height:0}:is(.rp,.rpb) .rs-controls{display:none}:is(.rp,.rpb) .rs-event-edge{opacity:1!important}:is(.rp,.rpb) .rs-packet{display:none!important}}
'''
JS = r'''

function rpHydrateDiagrams(view){view.querySelectorAll('.system-scene img[src^="data:image/svg+xml;base64,"], [data-runtime-sequence] img[src^="data:image/svg+xml;base64,"]').forEach(img=>{try{const xml=new TextDecoder().decode(Uint8Array.from(atob(img.src.split(',')[1]),c=>c.charCodeAt(0)));const doc=new DOMParser().parseFromString(xml,'image/svg+xml'),svg=doc.documentElement;if(svg.localName!=='svg'||svg.querySelector('script,foreignObject'))return;if([...svg.querySelectorAll('*')].some(el=>[...el.attributes].some(a=>a.name.startsWith('on'))))return;const replacement=document.importNode(svg,true);if(img.className)replacement.setAttribute('class',img.className);img.replaceWith(replacement);}catch(e){}});}

function rpInitSequences(view){view.querySelectorAll('[data-runtime-sequence]').forEach(host=>{
 if(host.dataset.sequenceReady)return;host.dataset.sequenceReady='true';host.classList.add('rs-ready','rs-paused');
 const rows=[...host.querySelectorAll('.rs-row')],status=host.querySelector('[role=status]'),media=matchMedia('(prefers-reduced-motion: reduce)');let index=0,timer=null,visible=false,userPaused=false;
 const syncSVG=()=>host.querySelectorAll('svg').forEach(s=>{const running=!host.classList.contains('rs-paused')&&!media.matches&&s.getBoundingClientRect().width>0;running?s.unpauseAnimations?.():s.pauseAnimations?.()});
 const stop=()=>{clearInterval(timer);timer=null;host.classList.add('rs-paused');host.querySelector('[data-rs-play]').textContent='계속 보기';syncSVG()};
 const show=n=>{index=(n+rows.length)%rows.length;rows.forEach((r,i)=>r.setAttribute('aria-current',String(i===index)));const row=rows[index];host.querySelectorAll('[data-rs-edge]').forEach(e=>e.classList.toggle('rs-path-active',Number(e.dataset.rsEdge)===index));host.querySelectorAll('[data-rs-actor]').forEach(e=>e.classList.toggle('rs-actor-active',e.dataset.rsActor===row.dataset.from||e.dataset.rsActor===row.dataset.to));host.querySelectorAll('svg').forEach(s=>s.setCurrentTime?.(0));syncSVG();status.textContent=`${index+1}/${rows.length}`;};
 const start=()=>{if(timer||!visible||document.hidden||media.matches||userPaused)return;host.classList.remove('rs-paused');host.querySelector('[data-rs-play]').textContent='잠시 멈춤';syncSVG();timer=setInterval(()=>show(index+1),6000)};
 host.querySelector('[data-rs-play]').onclick=()=>{if(timer){userPaused=true;stop()}else{userPaused=false;start()}};
 host.querySelector('[data-rs-next]').onclick=()=>{userPaused=true;stop();show(index+1)};
 host.querySelector('[data-rs-reset]').onclick=()=>{show(0);userPaused=false;start()};
 media.addEventListener('change',()=>{stop();start()});document.addEventListener('visibilitychange',()=>{if(document.hidden)stop();else start()});if('ResizeObserver'in window)new ResizeObserver(syncSVG).observe(host);
 show(0);if('IntersectionObserver'in window)new IntersectionObserver(es=>es.forEach(e=>{visible=e.isIntersecting;if(visible)start();else stop()}),{threshold:.15}).observe(host);else{visible=true;start()}
});}

'''

def _e(value):return escape(str(value or '').replace(chr(167),' '),quote=True)
def _safe_id(value):return re.sub(r'[^a-zA-Z0-9_-]','-',str(value))
def _label_lines(text,width):
    # Preserve English words; the full original name is always in the visible key.
    lines=textwrap.wrap(str(text),width=width,break_long_words=False,break_on_hyphens=False)
    return lines if len(lines)<=2 else []

def _map_svg(b,mobile=False):
    actors=b['participants'];events=b['events'];width,height=(360,440) if mobile else (900,380)
    if len(actors)<=5:
        positions=([(90,65),(270,65),(270,210),(270,365),(90,365)] if mobile else [(120,85),(450,85),(780,85),(780,285),(450,285)])[:len(actors)]
    else:
        # Larger scenarios should be authored as focused views, not shrunk to unreadable labels.
        cols=2 if mobile else 3;step=145 if mobile else 180
        positions=[((90+180*(i%2)) if mobile else (150+300*(i%3)),65+step*(i//cols)) for i in range(len(actors))]
        height=65+step*((len(actors)-1)//cols)+75
    w,h=(130,70) if mobile else (190,76);boxes={a['id']:(x,y) for a,(x,y) in zip(actors,positions)}
    uid=_safe_id(b['id'])+('-m' if mobile else '-w');cls='rs-arrow-mobile' if mobile else 'rs-arrow-wide'
    out=[f'<svg class="rs-network {cls}" viewBox="0 0 {width} {height}" role="img" aria-label="전체 참여자와 요청 전달 경로"><defs><marker id="{uid}-arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M1 1 L9 5 L1 9" fill="none" stroke="#728094" stroke-width="1"/></marker></defs>']
    pairs={}
    for i,event in enumerate(events):
        source,target=boxes[event['from']],boxes[event['to']];ax,ay=source;bx,by=target;pair=tuple(sorted((event['from'],event['to'])));offset=9 if pairs.get(pair,0) else -9;pairs[pair]=pairs.get(pair,0)+1
        if mobile and abs(ax-bx)<1 and abs(ay-by)>200:
            sx=ax+w/2;sy=ay;tx=bx+w/2;ty=by;route=width-7
            path=f'M{sx},{sy} L{route},{sy} L{route},{ty} L{tx},{ty}'
        elif abs(ay-by)<1:
            sign=1 if bx>ax else -1;sx=ax+sign*w/2;sy=ay+offset;tx=bx-sign*w/2;ty=by+offset
            path=f'M{sx},{sy} L{tx},{ty}'
        elif abs(ax-bx)<1:
            sign=1 if by>ay else -1;sx=ax+offset;sy=ay+sign*h/2;tx=bx+offset;ty=by-sign*h/2
            path=f'M{sx},{sy} L{tx},{ty}'
        else:
            sign=1 if bx>ax else -1;sx=ax+sign*w/2;sy=ay;tx=bx-sign*w/2;ty=by;mid=(sx+tx)/2
            path=f'M{sx},{sy} C{mid},{sy} {mid},{ty} {tx},{ty}'
        out.append(f'<g class="rs-event-edge" data-rs-edge="{i}"><title>{_e(event["title"])}</title><path class="rs-link" d="{path}" stroke="#8e9cad" stroke-width="1" fill="none" marker-end="url(#{uid}-arrow)"/><circle class="rs-packet" r="3" fill="#2478db"><animateMotion path="{path}" dur="5.5s" repeatCount="indefinite"/></circle></g>')
    for i,actor in enumerate(actors):
        x,y=boxes[actor['id']];label=actor.get('shortTitle',actor.get('title',actor['id']));lines=_label_lines(label,8 if mobile else 20)
        if lines and any(sum(8 if ord(c)<128 else 16 for c in line)>w-18 for line in lines):lines=[]
        if not lines:lines=['P'+str(i+1)]
        out.append(f'<g class="rs-actor" data-rs-actor="{_e(actor["id"])}"><title>{_e(actor.get("title",actor["id"]))}</title><rect x="{x-w/2}" y="{y-h/2}" width="{w}" height="{h}" rx="10"/>')
        for j,line in enumerate(lines):out.append(f'<text x="{x}" y="{y-5+(j-(len(lines)-1)/2)*20}" text-anchor="middle" font-size="16" font-weight="600">{_e(line)}</text>')
        out.append(f'<text x="{x}" y="{y+24}" text-anchor="middle" font-size="16" fill="#59708c">P{i+1}</text></g>')
    return ''.join(out)+'</svg>'

def render_runtime_sequence(b):
    actors,events=b.get('participants',[]),b.get('events',[]);ids=[p.get('id') for p in actors]
    if not b.get('id') or len(ids)<2 or len(ids)>9 or len(set(ids))!=len(ids) or not all(ids) or not events:raise ValueError('runtime-sequence needs id, 2–9 unique participants, events')
    if any(v.get('from') not in ids or v.get('to') not in ids or v.get('from')==v.get('to') or not v.get('title') for v in events):raise ValueError('runtime-sequence events need distinct known endpoints and title')
    caption = _e(b.get("caption","요청과 데이터가 이동하는 과정"))
    out=[f'<section class="runtime-story rv" id="{_e(b["id"])}" data-runtime-sequence="true"><h3 class="rs-caption">{caption}</h3><figure class="fig rs-canvas" aria-label="{caption}">',_map_svg(b),_map_svg(b,True),'<ul class="rs-actor-key">']
    for i,actor in enumerate(actors):out.append(f'<li><b>P{i+1}</b>{_e(actor.get("title",actor["id"]))}</li>')
    out.append('</ul><div class="rs-canvas-footer">')
    out.append('<div class="rs-controls"><button type="button" data-rs-play>잠시 멈춤</button><button type="button" data-rs-next>다음</button><button type="button" data-rs-reset>처음부터</button><span role="status" aria-live="off"></span></div><details class="rs-note"><summary>입출력 계약과 설계 근거</summary><p>설계의 처리 순서를 설명하는 재생이며 실제 처리 시간을 뜻하지 않습니다.</p>')
    for event in events:
        out.append('<p><strong>'+_e(event['title'])+'</strong><br>')
        for key,label in [('input','입력'),('output','출력'),('guard','조건'),('failure','실패'),('evidence','근거'),('status','상태')]:
            if event.get(key):out.append(label+': '+_e(event[key])+'<br>')
        out.append('</p>')
    out.append('</details></div></figure><div class="rs-step-reader">')
    for i,event in enumerate(events):
        description=event.get('description') or f'{actors[ids.index(event["from"])].get("title",event["from"])}에서 {actors[ids.index(event["to"])].get("title",event["to"])}로 요청과 결과를 전달합니다.'
        out.append(f'<div class="rs-row" data-summary="{_e(event["title"])}" data-from="{_e(event["from"])}" data-to="{_e(event["to"])}"><p class="rs-event-title">{i+1}. {_e(event["title"])}</p><p class="rs-explain">{_e(description)}</p></div>')
    return ''.join(out)+'</div></section>'
