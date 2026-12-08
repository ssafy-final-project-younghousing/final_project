"""Turn feature evidence IDs into links to real definitions, never guessed anchors."""
import html
import re
from urllib.parse import urlsplit

ID_RX = re.compile(r'(?<![A-Za-z0-9_-])(?:REQ-\d+|DEC-\d+|WAVE-\d+[A-Z]?|FAIL-\d+)(?![A-Za-z0-9_-])')
CSS = '''
:is(.rp,.rpb) .reference-link{color:var(--accent,#0071e3);text-decoration:underline;text-underline-offset:3px}
:is(.rp,.rpb) .reference-target{scroll-margin-top:130px}
:is(.rp,.rpb) .reference-target:target{background:#e8f1ff;outline:1px solid #5b91d5;outline-offset:4px;border-radius:2px}
:is(.rp,.rpb) .reference-source{display:inline-block;font-family:inherit;font-size:13px;margin-left:8px;text-decoration:underline;text-underline-offset:3px}
'''

def _safe_href(value):
    value=str(value or '')
    if not value or any(c in value for c in '\r\n') or value.startswith('//') or urlsplit(value).scheme not in ('','http','https'):return ''
    return value

def link_evidence_ids(markup, report):
    sources=report.get('referenceSources',{})
    targets={}
    # Only first-column mono IDs define a row; incidental mentions are not definitions.
    pattern=r'(<tr><td\b[^>]*>)<span class="mono">((?:REQ-\d+|DEC-\d+|WAVE-\d+[A-Z]?|FAIL-\d+))</span>'
    def define(match):
        ref=match[2]
        if ref in targets:return match[0]
        target='ref-'+ref;targets[ref]='#'+target
        source=sources.get(ref,{})
        href=_safe_href(source.get('href'))
        original=(f'<a class="reference-source" href="{html.escape(href,quote=True)}" title="{html.escape(str(source.get("label","근거 원문")),quote=True)}" target="_blank" rel="noopener">원문</a>' if href else '')
        return match[1]+f'<span class="mono reference-target" id="{target}" tabindex="-1">{ref}</span>'+original
    markup=re.sub(pattern,define,markup)
    for ref,source in sources.items():
        href=_safe_href(source.get('href'))
        if href:targets.setdefault(ref,href)
    def evidence(match):
        parts=re.split(r'(<[^>]+>)',match[2]);in_anchor=0
        for i,part in enumerate(parts):
            if part.startswith('<'):
                if re.match(r'<a\b',part):in_anchor+=1
                elif part.startswith('</a'):in_anchor=max(0,in_anchor-1)
            elif not in_anchor:
                def link(m):
                    ref=m[0];href=targets.get(ref)
                    if not href:return ref
                    label=ref+(' 본문 근거로 이동' if href.startswith('#') else ' 근거 원문 열기')
                    return f'<a class="reference-link" href="{html.escape(href,quote=True)}" title="{label}">{ref}</a>'
                parts[i]=ID_RX.sub(link,part)
        return match[1]+''.join(parts)+match[3]
    return re.sub(r'(<dd class="feature-evidence">)(.*?)(</dd>)',evidence,markup,flags=re.S)
