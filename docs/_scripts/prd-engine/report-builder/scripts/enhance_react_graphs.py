#!/usr/bin/env python3
"""Opt in generated flow figures to React without changing article text or static fallback."""
import argparse,base64,json,re,xml.etree.ElementTree as ET
from pathlib import Path
import report_engine as eng

ATTR={'class':'className','stroke-width':'strokeWidth','stroke-linecap':'strokeLinecap','stroke-linejoin':'strokeLinejoin','stroke-dasharray':'strokeDasharray','font-size':'fontSize','font-weight':'fontWeight','font-family':'fontFamily','text-anchor':'textAnchor','dominant-baseline':'dominantBaseline','fill-opacity':'fillOpacity','stroke-opacity':'strokeOpacity','marker-end':'markerEnd'}
def tree(el):
 tag=el.tag.split('}')[-1]
 if tag=='style':return None
 attrs={ATTR.get(k,k):v for k,v in el.attrib.items() if k not in ('style','id') and not k.startswith('on')}
 children=[]
 if el.text and el.text.strip():children.append(el.text)
 for child in el:
  c=tree(child)
  if c is not None:children.append(c)
  if child.tail and child.tail.strip():children.append(child.tail)
 return [tag,attrs,children]
def payloads(report, target="blog", show_badges=False):
 previous=(eng.TARGET,eng.SHOW_BADGES,eng.HTML_FLOWS)
 eng.TARGET=target;eng.SHOW_BADGES=show_badges;eng.HTML_FLOWS=True
 out={}
 try:
  for section in report.get('sections',[]):
   for b in section.get('blocks',[]):
    if b.get('type') == 'graph-canvas' and b.get('kind') in ('c4','architecture','pipeline'):
     continue  # C4 uses a fixed clustered structure, never XYFlow.
    if b.get('type') == 'graph-canvas':
     eng._graph_canvas_block(b)  # validate before emitting runtime data
     data={'version':2, **{k:v for k,v in b.items() if k != 'type'}}
     out[b['id']]=base64.b64encode(json.dumps(data,ensure_ascii=False,separators=(',',':')).encode()).decode()
     continue
    if b.get('type')!='flow' or not b.get('id'):continue
    svg=eng._dag_svg(b.get('nodes',[]),b.get('edges',[]),None,b.get('caption',''),'',b['id']+'-react')
    xml=ET.fromstring(re.search(r'<svg\b.*?</svg>',svg,re.S).group())
    data={'version':1,'caption':b.get('caption',''),'nodes':b.get('nodes',[]),'edges':b.get('edges',[]),'width':float(xml.attrib['viewBox'].split()[2]),'tree':tree(xml)}
    out[b['id']]=base64.b64encode(json.dumps(data,ensure_ascii=False,separators=(',',':')).encode()).decode()
 finally:
  eng.TARGET,eng.SHOW_BADGES,eng.HTML_FLOWS=previous
 return out

def enhance_document(html_text, report):
 """Embed the runtime and flow data in a standalone file; no CDN/server needed."""
 assets=Path(__file__).resolve().parents[1]/'assets'
 runtime=(assets/'react-graphs.min.js').read_text()
 data=payloads(report,target="report",show_badges=True)
 html_text=re.sub(r'\sdata-rp-graph="[^"]*"','',html_text)
 for fid,value in data.items():
  pattern=r'(<(?:div|figure)\b[^>]*\bid="'+re.escape(fid)+r'")'
  html_text=re.sub(pattern,lambda m:m.group(1)+' data-rp-graph="'+value+'"',html_text,count=1)
 html_text=re.sub(r'<script data-rp-react-runtime>.*?</script>','',html_text,flags=re.S)
 return html_text.replace('</body>','<script data-rp-react-runtime>'+runtime.replace('</script','<\\/script')+'</script></body>')

def enhance(workspace):
 workspace=Path(workspace);out=workspace/'out';assets=Path(__file__).resolve().parents[1]/'assets'
 runtime=(assets/'react-graphs.min.js').read_text()
 report=json.loads((workspace/'report.json').read_text());data=payloads(report)
 for name in ['post.body.html','post.html','post.preview.html']:
  p=out/name
  if not p.exists():continue
  html=p.read_text()
  html=re.sub(r'\sdata-rp-graph="[^"]*"','',html)
  for fid,value in data.items():
   pattern=r'(<(?:div|figure)\b[^>]*\bid="'+re.escape(fid)+r'")'
   html=re.sub(pattern,lambda m:m.group(1)+' data-rp-graph="'+value+'"',html,count=1)
  if name=='post.preview.html':
   html=re.sub(r'<script data-rp-react-runtime>.*?</script>','',html,flags=re.S)
   html=html.replace('</body>','<script data-rp-react-runtime>'+runtime.replace('</script','<\\/script')+'</script></body>')
  p.write_text(html)
 skin=out/'skin';skin.mkdir(exist_ok=True)
 (skin/'react-graphs.min.js').write_text(runtime)
 # Append within the publisher's existing marked skin section, avoiding a second global install.
 script=skin/'rpb.js';old=script.read_text() if script.exists() else ''
 old=old.split('\n/* rp-react-runtime:start */')[0]
 script.write_text(old+'\n/* rp-react-runtime:start */\n'+runtime+'\n/* rp-react-runtime:end */\n')
 snippet=skin/'rpb-skin-snippet.html'
 if snippet.exists():
  text=snippet.read_text();text=re.sub(r'<script data-rp-react-runtime>.*?</script>','',text,flags=re.S)
  snippet.write_text(text.replace('<!-- rpb:end -->','<script data-rp-react-runtime>'+runtime.replace('</script','<\\/script')+'</script>\n<!-- rpb:end -->'))
 (out/'react-graphs-manifest.json').write_text(json.dumps({'runtime':'2.0.0','figures':list(data),'fallback':'static original retained'},ensure_ascii=False,indent=2)+'\n')
 print(workspace.name+': '+str(len(data))+' React graph islands prepared')
 return len(data)
if __name__=='__main__':
 ap=argparse.ArgumentParser();ap.add_argument('workspaces',nargs='+',type=Path);a=ap.parse_args()
 for workspace in a.workspaces:enhance(workspace)
