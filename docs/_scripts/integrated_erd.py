"""Render the housing ERD from the maintained Feature 1–4 schema documents."""

from __future__ import annotations

import html
import json
import re
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
FEATURES = ROOT / "domains/housing/features"


def _feature_tables(path: Path, domain: str) -> list[dict]:
    text = path.read_text(encoding="utf-8")
    sections = re.split(r"(?=^### `[^`]+`)", text, flags=re.M)
    result = []
    for section in sections:
        match = re.match(r"### `([^`]+)`\s*([^\n]*)", section)
        if not match:
            continue
        columns = []
        for line in section.splitlines():
            cells = [cell.strip() for cell in line.strip().strip("|").split("|")]
            if len(cells) != 4 or not re.fullmatch(r"`[^`]+`(?:\s*\*[^*]+\*)?", cells[1]):
                continue
            columns.append({
                "name": re.search(r"`([^`]+)`", cells[1]).group(1),
                "type": cells[2].strip("`"),
                "keys": [part.strip() for part in cells[0].split(",") if part.strip()],
                "core": True,
            })
        if columns:
            result.append({"name": match.group(1), "summary": match.group(2), "domain": domain, "columns": columns})
    return result


def render() -> tuple[str, str, str]:
    schema = json.loads((FEATURES / "feat1-feat2-integration/prd-deck.json").read_text(encoding="utf-8"))["erdSchema"]
    tables = list(schema["tables"])
    tables += _feature_tables(FEATURES / "feat3-lease-schedule/contracts/lease-erd.md", "F")
    tables += _feature_tables(FEATURES / "feat4-deposit-refund-ai/contracts/consultation-erd.md", "G")
    names = [table["name"] for table in tables]
    assert len(names) == 26 and len(set(names)) == 26, names

    relations = [
        (rel["from"], rel["to"], rel.get("kind", "fk"), rel.get("label", ""))
        for rel in schema["relations"]
    ]
    relations += [
        ("home_card", "lease", "fk", "lease.home_id → home_card.id"),
        ("lease", "lease_version", "fk", "lease_version.lease_id"),
        ("lease", "move_in_check", "fk", "move_in_check.lease_id"),
        ("lease_version", "reminder", "fk", "reminder.lease_version_id"),
        ("lease", "refund", "fk", "refund.lease_id"),
        ("lease", "consultation_case", "fk", "consultation_case.lease_id"),
        ("lease_version", "ai_analysis", "fk", "ai_analysis.lease_version_id"),
        ("consultation_case", "ai_analysis", "fk", "ai_analysis.case_id"),
        ("ai_analysis", "analysis_citation", "fk", "analysis_citation.analysis_id"),
        ("source_chunk", "analysis_citation", "fk", "analysis_citation.chunk_id"),
    ]
    assert all(a in names and b in names for a, b, _, _ in relations)
    relation_verbs = {
        ("home_card", "lease"): "집 카드에 계약 등록",
        ("lease", "lease_version"): "최초·갱신 이력",
        ("lease", "move_in_check"): "입주 절차 확인",
        ("lease_version", "reminder"): "계약 만료 알림",
        ("lease", "refund"): "보증금 반환 기록",
        ("lease", "consultation_case"): "상담 사건 시작",
        ("lease_version", "ai_analysis"): "분석 기준 계약",
        ("consultation_case", "ai_analysis"): "상담 사실 분석",
        ("ai_analysis", "analysis_citation"): "답변 근거 연결",
        ("source_chunk", "analysis_citation"): "원문 인용",
        ("ingest_run", "rent_transaction"): "실거래 적재",
        ("ingest_run", "rent_stat"): "시세 통계 적재",
        ("ingest_run", "policy_version"): "정책 버전 적재",
        ("ingest_run", "housing_notice"): "모집공고 적재",
        ("building_ledger", "home_card"): "건물 정보 참조",
        ("home_card", "expense_analysis"): "월 지출 계산",
        ("policy", "policy_version"): "정책 버전 관리",
        ("policy_version", "policy"): "활성 버전 지정",
        ("policy_version", "policy_resource"): "정책 원문 연결",
        ("policy_version", "policy_rule"): "지원 자격 규칙",
        ("policy_version", "outbox_event"): "정책 변경 발행",
        ("housing_notice", "outbox_event"): "공고 변경 발행",
        ("outbox_event", "rag_index_job"): "RAG 색인 요청",
        ("legal_dong", "home_card"): "법정동 조건 조회",
        ("legal_dong", "rent_transaction"): "지역 거래 집계",
        ("rent_transaction", "rent_stat"): "실거래 통계 집계",
        ("user_profile", "policy"): "지원 정책 매칭",
        ("median_income_reference", "policy_rule"): "소득 기준 환산",
        ("home_card", "ai_analysis_log"): "집 분석 기록",
        ("policy", "ai_analysis_log"): "정책 상담 기록",
    }
    assert len(relation_verbs) == len(relations) and all((a, b) in relation_verbs for a, b, _, _ in relations)

    # Keep related domains in columns. The source order within each domain is the
    # documented dependency order; users and Feature 3/4 sit on the right.
    domain_order = "ABCDFG"
    columns = {domain: [table for table in tables if table["domain"] == domain] for domain in domain_order}
    positions = {}
    cards = []
    for col, domain in enumerate(domain_order):
        # A–D form the upper band; auth and F3/F4 form the lower band.
        # Four columns fit a normal desktop viewport without shrinking text.
        x = 22 + (col if col < 4 else col - 4) * 364
        for row, table in enumerate(columns[domain]):
            y = 56 + (row if col < 4 else row + 7) * 184
            positions[table["name"]] = (x, y)
            rows = []
            for column in table["columns"]:
                if not column.get("core", True) and len(rows) >= 3:
                    continue
                key = "/".join(column.get("keys", []))
                rows.append(f'<span class="erd-field"><em>{html.escape(key)}</em><code>{html.escape(column["name"])}</code><small>{html.escape(column["type"])}</small></span>')
                if len(rows) == 4:
                    break
            cards.append(f'<button type="button" class="unified-entity domain-{domain}" data-entity="{table["name"]}" data-summary="{html.escape(table.get("summary", ""), quote=True)}" style="left:{x}px;top:{y}px"><span class="erd-domain">{domain}</span><strong>{html.escape(table["name"])}</strong>{"".join(rows)}</button>')

    domain_titles = {"A": "공통 · 배치", "B": "Feature 1 · 시세와 지출", "C": "Feature 2 · 정책과 공고", "D": "Outbox · AI", "F": "Feature 3 · 계약", "G": "Feature 4 · 반환 상담"}
    bands = []
    for col, domain in enumerate(domain_order):
        x = 12 + (col if col < 4 else col - 4) * 364
        y = 12 if col < 4 else 12 + 7 * 184
        band_height = 56 + len(columns[domain]) * 184
        bands.append(f'<div class="erd-domain-band domain-{domain}" style="left:{x}px;top:{y}px;height:{band_height}px"><strong>{html.escape(domain_titles[domain])}</strong></div>')

    lines = []
    for a, b, kind, label in relations:
        ax, ay = positions[a]
        bx, by = positions[b]
        start_x, end_x = ax + 340, bx
        start_y, end_y = ay + 83, by + 83
        if bx <= ax:
            start_x, end_x = ax + 170, bx + 170
            start_y, end_y = ay + 166, by
        mid = (start_x + end_x) / 2
        path = f"M{start_x} {start_y} H{mid} V{end_y} H{end_x}" if bx > ax else f"M{start_x} {start_y} V{(start_y + end_y) / 2} H{end_x} V{end_y}"
        verb = html.escape(relation_verbs[(a, b)], quote=True)
        key = html.escape(label, quote=True)
        lines.append(f'<path class="erd-relation {html.escape(kind)}" data-from="{a}" data-to="{b}" d="{path}"><title>{verb} · {html.escape(a)} → {html.escape(b)}</title></path><circle class="erd-particle" r="2.4" data-from="{a}" data-to="{b}"><animateMotion dur="22s" repeatCount="indefinite" path="{path}"/></circle><path class="erd-relation-hit" tabindex="0" role="button" aria-label="{verb}: {a}에서 {b}로" data-from="{a}" data-to="{b}" data-verb="{verb}" data-key="{key}" d="{path}"/>')
    relation_rows = "".join(f'<tr data-from="{a}" data-to="{b}"><td><code>{a}</code></td><td>{html.escape(relation_verbs[(a, b)])}</td><td><code>{b}</code></td><td>{html.escape(label)}</td></tr>' for a, b, kind, label in relations)
    width = 22 + 4 * 364
    height = 56 + (7 + max(len(columns[d]) for d in "FG")) * 184
    markup = f'''<div class="unified-erd">
      <h2>전체 통합 ERD · {len(tables)}개 테이블</h2>
      <p>Feature 1·2의 17개와 Feature 3·4의 9개 테이블. 연결 지점은 <code>home_card.id → lease.home_id</code>입니다.</p>
      <div class="unified-erd-toolbar"><label>영역 <select id="unified-domain"><option value="all">전체</option><option value="A">공통</option><option value="B">Feature 1</option><option value="C">Feature 2</option><option value="D">Outbox·AI</option><option value="F">Feature 3</option><option value="G">Feature 4</option></select></label><label>테이블 <input id="unified-search" type="search" placeholder="테이블 검색"></label><button id="unified-reset" type="button">초점 초기화</button><span>카드를 선택하면 연결된 관계가 강조됩니다.</span></div>
      <div class="unified-erd-viewport"><div class="unified-erd-stage" style="width:{width}px;height:{height}px">{"".join(bands)}<svg viewBox="0 0 {width} {height}" aria-label="26개 테이블 관계선">{"".join(lines)}</svg>{"".join(cards)}</div></div>
      <p id="unified-erd-detail" aria-live="polite">관계선을 클릭하면 연결 의미와 키를 볼 수 있습니다. 파랑 실선: FK · 분홍 파선: 복합 FK · 회색 점선: 논리 참조</p>
      <details class="unified-relations"><summary>관계 {len(relations)}개를 표로 보기</summary><div class="unified-relation-scroll"><table><thead><tr><th>출발</th><th>관계</th><th>도착</th><th>연결 키</th></tr></thead><tbody>{relation_rows}</tbody></table></div></details>
      <p class="unified-sources">스키마 근거: <a href="domains/housing/features/feat1-feat2-integration/contracts/mvp-erd.md">Feature 1·2 ERD</a> · <a href="domains/housing/features/feat3-lease-schedule/contracts/lease-erd.md">Feature 3 ERD</a> · <a href="domains/housing/features/feat4-deposit-refund-ai/contracts/consultation-erd.md">Feature 4 ERD</a></p>
    </div>'''
    css = '''<style>
    body>main{width:100%!important;max-width:none!important;margin:0!important;padding:0!important}
    #sy .source-original .rp{width:min(1480px,calc(100vw - 56px))!important;max-width:none!important}
    #sy .source-original .rp .story{max-width:1080px!important}
    #dg .source-donggeon main{width:min(1480px,calc(100vw - 56px))!important;max-width:none!important;padding-left:36px!important;padding-right:36px!important}
    #dg .dg-sections,#dg .source-title{width:min(1480px,calc(100vw - 56px))!important}
    #erd.panel{width:100%!important;max-width:none!important;margin:0!important;padding:32px 24px!important;border:0!important;box-shadow:none!important}
    #erd .unified-erd{width:100%!important;max-width:none!important;margin:0!important;background:#fff}
    .unified-erd h2{font-size:28px;margin:12px 0}.unified-erd>p{line-height:1.6;color:#475569;margin:8px 0 22px}
    .unified-erd-toolbar{display:flex;align-items:center;gap:14px;flex-wrap:wrap;padding:12px 0;border-bottom:1px solid #dbe4f0}
    .unified-erd-toolbar label{display:flex;align-items:center;gap:6px}.unified-erd-toolbar select,.unified-erd-toolbar input,.unified-erd-toolbar button{border:1px solid #cbd5e1;border-radius:6px;padding:8px;background:#fff;font:inherit}
    .unified-erd-toolbar span{color:#64748b;font-size:13px}
    .unified-erd-viewport{width:100%;overflow:auto;background-color:#f8fbff;background-image:radial-gradient(#cbd5e1 1px,transparent 1px);background-size:20px 20px}
    .unified-erd-stage{position:relative;margin:0 auto}.unified-erd-stage svg{position:absolute;inset:0;width:100%;height:100%;pointer-events:none}
    .erd-domain-band{position:absolute;box-sizing:border-box;width:352px;border:1px dashed #cbdced;border-radius:14px;background:rgba(226,239,255,.34);padding:12px 14px;pointer-events:none}.erd-domain-band strong{font-size:13px;color:#285991}.erd-domain-band.domain-C{background:rgba(229,246,251,.55)}.erd-domain-band.domain-D{background:rgba(255,238,247,.55);border-color:#ead3df}.erd-domain-band.domain-F,.erd-domain-band.domain-G{background:rgba(231,244,234,.55);border-color:#c8decf}.erd-domain-band.domain-D strong{color:#9d3264}.erd-domain-band.domain-F strong,.erd-domain-band.domain-G strong{color:#176448}
    .unified-erd-stage .erd-relation{fill:none;stroke:#8fb2d5;stroke-width:1.3;opacity:.32}.unified-erd-stage .erd-relation.logical{stroke:#94a3b8;stroke-dasharray:4 5}.unified-erd-stage .erd-relation.composite-fk{stroke:#c2417a;stroke-dasharray:6 4}
    .unified-erd-stage .erd-particle{fill:#0071e3;opacity:.18}.unified-erd-stage .erd-particle.active{opacity:.9}.unified-erd-stage .erd-particle.dim{opacity:0}body.presentation-no-motion .unified-erd-stage .erd-particle,body.presentation-no-effects .unified-erd-stage .erd-particle{display:none}
    .unified-erd-stage .erd-relation.active{opacity:1;stroke-width:2.2}.unified-erd-stage .erd-relation.dim{opacity:.08}
    .unified-erd-stage .erd-relation-hit{fill:none;stroke:transparent;stroke-width:16;pointer-events:stroke;cursor:pointer}.unified-erd-stage .erd-relation-hit:focus{outline:none;stroke:rgba(0,113,227,.14)}
    .unified-entity{position:absolute;box-sizing:border-box;width:340px;height:166px;text-align:left;border:1px solid #cbd5e1;border-radius:9px;background:#fff;padding:11px 13px;cursor:pointer;box-shadow:0 1px 2px #dbe4f0}
    .unified-entity strong{font:700 15px ui-monospace,monospace}.unified-entity .erd-domain{display:inline-block;color:#0071e3;font-size:13px;font-weight:800;margin-right:8px}
    .unified-entity .erd-field{display:grid;grid-template-columns:50px minmax(0,1fr) 104px;gap:4px;border-top:1px solid #edf1f6;padding:4px 0;align-items:center;font-size:13px;line-height:1.25}.unified-entity .erd-field:first-of-type{margin-top:8px}.unified-entity .erd-field em{font-style:normal;color:#c2417a;font-weight:800;font-size:12px}.unified-entity .erd-field code{background:none;border:0;padding:0;font-size:12px;white-space:nowrap}.unified-entity .erd-field small{text-align:right;color:#64748b;font-size:11px;line-height:1.1;overflow-wrap:anywhere}
    .unified-entity.active{outline:2px solid #0071e3;z-index:2}.unified-entity.dim{opacity:.32}.unified-entity.domain-F,.unified-entity.domain-G{border-color:#a9c6b4}
    #unified-erd-detail{padding:12px 0;margin:0!important}.unified-erd #unified-erd-detail.relation-picked{position:fixed;right:24px;bottom:20px;z-index:20;box-sizing:border-box;max-width:min(620px,calc(100vw - 48px));padding:14px 18px;margin:0!important;border:1px solid #90b8e7;border-radius:10px;background:#fff;box-shadow:0 8px 30px #1e3a5f24;color:#173452;font-size:14px}.unified-relations{margin:24px 0}.unified-relations summary{cursor:pointer;font-weight:700}.unified-relation-scroll{overflow-x:auto}.unified-relations table{width:100%;margin:12px 0}.unified-relations th,.unified-relations td{font-size:13px;word-break:normal}
    @media(max-width:760px){#erd.panel{padding:20px 12px!important}#sy .source-original .rp,#dg .source-donggeon main{width:calc(100vw - 24px)!important}}
    </style>'''
    js = '''<script>(function(){
      const root=document.querySelector('#erd .unified-erd');
      if(!root)return;
      const cards=[...root.querySelectorAll('.unified-entity')];
      const lines=[...root.querySelectorAll('.erd-relation')];
      const particles=[...root.querySelectorAll('.erd-particle')];
      const hits=[...root.querySelectorAll('.erd-relation-hit')];
      const detail=root.querySelector('#unified-erd-detail');
      const legend='관계선을 클릭하면 연결 의미와 키를 볼 수 있습니다. 파랑 실선: FK · 분홍 파선: 복합 FK · 회색 점선: 논리 참조';
      function focus(name){
        detail.classList.remove('relation-picked');
        const related=new Set([name]);
        lines.forEach(line=>{
          const hit=!!name&&(line.dataset.from===name||line.dataset.to===name);
          line.classList.toggle('active',hit);
          line.classList.toggle('dim',!!name&&!hit);
          if(hit){related.add(line.dataset.from);related.add(line.dataset.to)}
        });
        particles.forEach(dot=>{
          const hit=!!name&&(dot.dataset.from===name||dot.dataset.to===name);
          dot.classList.toggle('active',hit);
          dot.classList.toggle('dim',!!name&&!hit);
        });
        cards.forEach(card=>{
          card.classList.toggle('active',card.dataset.entity===name);
          card.classList.toggle('dim',!!name&&!related.has(card.dataset.entity));
        });
        const selected=cards.find(card=>card.dataset.entity===name);
        detail.textContent=selected?name+' · '+(selected.dataset.summary||'')+' · 연결: '+[...related].filter(x=>x!==name).join(', '):legend;
      }
      cards.forEach(card=>card.addEventListener('click',()=>focus(card.classList.contains('active')?'':card.dataset.entity)));
      function selectRelation(hit){
        focus('');
        lines.forEach(line=>line.classList.toggle('active',line.dataset.from===hit.dataset.from&&line.dataset.to===hit.dataset.to));
        particles.forEach(dot=>dot.classList.toggle('active',dot.dataset.from===hit.dataset.from&&dot.dataset.to===hit.dataset.to));
        cards.forEach(card=>card.classList.toggle('active',card.dataset.entity===hit.dataset.from||card.dataset.entity===hit.dataset.to));
        detail.textContent=hit.dataset.verb+' · '+hit.dataset.from+' → '+hit.dataset.to+' · '+hit.dataset.key;
        detail.classList.add('relation-picked');
      }
      hits.forEach(hit=>{
        hit.addEventListener('click',()=>selectRelation(hit));
        hit.addEventListener('keydown',event=>{if(event.key==='Enter'||event.key===' '){event.preventDefault();selectRelation(hit)}});
      });
      root.querySelector('#unified-reset').addEventListener('click',()=>{
        root.querySelector('#unified-domain').value='all';root.querySelector('#unified-search').value='';focus('');
      });
      root.querySelector('#unified-domain').addEventListener('change',event=>{
        focus('');const d=event.target.value;
        cards.forEach(card=>card.classList.toggle('dim',d!=='all'&&!card.classList.contains('domain-'+d)));
        lines.forEach(line=>{
          const a=root.querySelector('[data-entity="'+line.dataset.from+'"]');
          const b=root.querySelector('[data-entity="'+line.dataset.to+'"]');
          line.classList.toggle('dim',d!=='all'&&!a.classList.contains('domain-'+d)&&!b.classList.contains('domain-'+d));
        });
      });
      root.querySelector('#unified-search').addEventListener('input',event=>{
        const q=event.target.value.trim().toLowerCase();focus('');
        cards.forEach(card=>card.classList.toggle('dim',!!q&&!card.dataset.entity.includes(q)));
        lines.forEach(line=>line.classList.toggle('dim',!!q&&!line.dataset.from.includes(q)&&!line.dataset.to.includes(q)));
        particles.forEach(dot=>dot.classList.toggle('dim',!!q&&!dot.dataset.from.includes(q)&&!dot.dataset.to.includes(q)));
      });
    })();</script>'''
    return markup, css, js


def render_donggeon() -> tuple[str, str, str]:
    """Render the maintained Feature 3/4 contracts after Donggeon's source ERD."""
    feature3 = _feature_tables(FEATURES / "feat3-lease-schedule/contracts/lease-erd.md", "F")
    feature4 = _feature_tables(FEATURES / "feat4-deposit-refund-ai/contracts/consultation-erd.md", "G")
    home = next(t for t in json.loads((FEATURES / "feat1-feat2-integration/prd-deck.json").read_text())["erdSchema"]["tables"] if t["name"] == "home_card")
    home = {**home, "domain": "B"}
    tables = [home, *feature3, *feature4]
    assert len(tables) == 10
    coordinates = {
        "home_card": (24, 96), "lease": (516, 96),
        "lease_version": (516, 294), "move_in_check": (516, 492), "reminder": (516, 690),
        "refund": (1008, 96), "consultation_case": (1008, 294),
        "ai_analysis": (1008, 492), "source_chunk": (1008, 690),
        "analysis_citation": (1008, 888),
    }
    relations = [
        ("home_card", "lease", "집 카드에 계약 등록", "lease.home_id → home_card.id"),
        ("lease", "lease_version", "최초·갱신 이력", "lease_version.lease_id"),
        ("lease", "move_in_check", "입주 절차 확인", "move_in_check.lease_id"),
        ("lease_version", "reminder", "계약 만료 알림", "reminder.lease_version_id"),
        ("lease", "refund", "보증금 반환 기록", "refund.lease_id"),
        ("lease", "consultation_case", "상담 사건 시작", "consultation_case.lease_id"),
        ("lease_version", "ai_analysis", "분석 기준 계약", "ai_analysis.lease_version_id"),
        ("consultation_case", "ai_analysis", "상담 사실 분석", "ai_analysis.case_id"),
        ("ai_analysis", "analysis_citation", "답변 근거 연결", "analysis_citation.analysis_id"),
        ("source_chunk", "analysis_citation", "원문 인용", "analysis_citation.chunk_id"),
    ]
    cards = []
    for table in tables:
        x, y = coordinates[table["name"]]
        rows = []
        for column in table["columns"][:4]:
            keys = "/".join(column.get("keys", []))
            rows.append(f'<span class="erd-field"><em>{html.escape(keys)}</em><code>{html.escape(column["name"])}</code><small>{html.escape(column["type"])}</small></span>')
        cards.append(f'<button type="button" class="unified-entity domain-{table["domain"]}" data-entity="{table["name"]}" style="left:{x}px;top:{y}px"><span class="erd-domain">{table["domain"]}</span><strong>{html.escape(table["name"])}</strong>{"".join(rows)}</button>')
    edges = []
    for edge_index, (source, target, verb, key) in enumerate(relations):
        ax, ay = coordinates[source]
        bx, by = coordinates[target]
        if bx > ax:
            sx, sy, tx, ty = ax + 440, ay + 83, bx, by + 83
            gutter = 490 if ax == 24 else 982
            path = f"M{sx} {sy} H{gutter} V{ty} H{tx}"
        else:
            # Same-column relationships travel through the outside gutter.
            # They never cross an intervening table (for example lease_version).
            gutter = 482 + (edge_index % 3) * 6 if ax == 516 else 1458 + (edge_index % 3) * 6
            sx, sy, tx, ty = ax, ay + 83, bx, by + 83
            path = f"M{sx} {sy} H{gutter} V{ty} H{tx}"
        label = html.escape(verb, quote=True)
        edges.append(f'<path class="dg-edge" data-from="{source}" data-to="{target}" d="{path}"/><circle class="erd-particle" r="2.4"><animateMotion dur="22s" repeatCount="indefinite" path="{path}"/></circle><path class="dg-edge-hit" role="button" tabindex="0" aria-label="{label}" data-from="{source}" data-to="{target}" data-verb="{label}" data-key="{html.escape(key, quote=True)}" d="{path}"/>')
    bands = '<div class="dg-erd-band home">집 카드 · Feature 1</div><div class="dg-erd-band lease">계약·일정 · Feature 3</div><div class="dg-erd-band counsel">반환·상담 · Feature 4</div>'
    markup = f'''<section id="dg-feature-erd" aria-label="Feature 3·4 인터랙티브 ERD"><h2>Feature 3·4 인터랙티브 ERD</h2><p>집 카드에서 계약·입주·반환·상담으로 이어지는 10개 테이블과 10개 FK 관계입니다. 선이나 테이블을 선택해 연결을 확인하세요.</p><div class="dg-erd-canvas"><div class="dg-erd-stage">{bands}<svg viewBox="0 0 1480 1090" aria-label="Feature 3·4 테이블 관계">{"".join(edges)}</svg>{"".join(cards)}</div></div><p class="dg-erd-detail" aria-live="polite">집 카드 → 계약 → 계약 이력·입주 체크·반환·상담</p></section>'''
    css = '''<style>
    #dg-feature-erd{width:100%;max-width:none;margin:28px 0 72px;color:#0f172a}
    #dg-feature-erd h2{font-size:26px;margin:0 0 10px}#dg-feature-erd>p{color:#475569;line-height:1.6;margin:0 0 18px}
    .dg-erd-canvas{overflow:auto;border:1px solid #dbe4f0;border-radius:14px;background:#f8fbff;background-image:radial-gradient(#cbd5e1 1px,transparent 1px);background-size:20px 20px}
    .dg-erd-stage{position:relative;width:1480px;height:1090px;margin:0 auto}.dg-erd-stage svg{position:absolute;inset:0;width:1480px;height:1090px;pointer-events:none}
    .dg-erd-band{position:absolute;box-sizing:border-box;top:48px;padding:12px 14px;border:1px dashed #c5d9ec;border-radius:12px;background:#eef6ff;font-size:14px;font-weight:700;color:#225d99}.dg-erd-band.home{left:14px;width:460px;height:224px}.dg-erd-band.lease{left:506px;width:460px;height:828px;background:#eef8f1;color:#176448;border-color:#c9dfd0}.dg-erd-band.counsel{left:998px;width:460px;height:1026px;background:#f3f6fc;color:#365b8b}
    .dg-erd-stage .unified-entity{z-index:1;width:440px}.dg-erd-stage .erd-field code{font-size:13px}.dg-erd-stage .erd-field small{font-size:12px}.dg-erd-stage .dg-edge{fill:none;stroke:#94a3b8;stroke-width:1.5;opacity:.6}.dg-erd-stage .dg-edge.active{stroke:#0071e3;stroke-width:2.5;opacity:1}.dg-erd-stage .dg-edge-hit{fill:none;stroke:transparent;stroke-width:18;pointer-events:stroke;cursor:pointer}.dg-erd-stage .dg-edge-hit:focus{stroke:#0071e333;outline:none}
    .dg-erd-stage .erd-particle{fill:#0071e3;opacity:.24}.dg-erd-stage .unified-entity.active{outline:2px solid #0071e3}.dg-erd-detail{padding:14px 0!important;margin:0!important;font-size:14px}.dg-erd-detail.picked{position:fixed;right:24px;bottom:20px;z-index:20;max-width:min(620px,calc(100vw - 48px));padding:14px 18px!important;border:1px solid #90b8e7;border-radius:10px;background:#fff;box-shadow:0 8px 30px #1e3a5f24}
    body.presentation-no-motion .dg-erd-stage .erd-particle,body.presentation-no-effects .dg-erd-stage .erd-particle{display:none}
    </style>'''
    js = '''<script>(function(){const root=document.getElementById('dg-feature-erd');if(!root)return;const cards=[...root.querySelectorAll('.unified-entity')],lines=[...root.querySelectorAll('.dg-edge')],hits=[...root.querySelectorAll('.dg-edge-hit')],detail=root.querySelector('.dg-erd-detail');function show(hit){const a=hit.dataset.from,b=hit.dataset.to;lines.forEach(line=>line.classList.toggle('active',line.dataset.from===a&&line.dataset.to===b));cards.forEach(card=>card.classList.toggle('active',card.dataset.entity===a||card.dataset.entity===b));detail.textContent=hit.dataset.verb+' · '+a+' → '+b+' · '+hit.dataset.key;detail.classList.add('picked')}hits.forEach(hit=>{hit.addEventListener('click',()=>show(hit));hit.addEventListener('keydown',e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();show(hit)}})});cards.forEach(card=>card.addEventListener('click',()=>{const name=card.dataset.entity;lines.forEach(line=>line.classList.toggle('active',line.dataset.from===name||line.dataset.to===name));cards.forEach(other=>other.classList.toggle('active',other===card));detail.textContent=name+' · 연결된 관계 '+lines.filter(line=>line.classList.contains('active')).length+'개';detail.classList.add('picked')}))})();</script>'''
    return markup, css, js
