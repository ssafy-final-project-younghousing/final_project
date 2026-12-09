# -*- coding: utf-8 -*-
from pathlib import Path
import json
import re
import unicodedata
from urllib.parse import urlsplit

root = Path(__file__).resolve().parents[1]
out = root / "청년주거안심AI비서PRD.html"
schema = json.loads((root / "domains/housing/features/feat1-feat2-integration/prd-deck.json").read_text(encoding="utf-8"))["erdSchema"]
merged_erd_text = ""  # The current unified view reads maintained feature contracts.

def card(table, owner):
    cols = [c for c in table.get("columns", []) if c.get("core", True)][:6]
    rows = "".join(f'<tr><td>{" ".join(c.get("keys", []))}</td><td>{c["name"]}</td><td>{c["type"]}</td></tr>' for c in cols)
    return f'<article class="erd-card {owner}"><h4>{table["name"]}<small>{table.get("summary", "")}</small></h4><table><tr><th>KEY</th><th>컬럼</th><th>TYPE</th></tr>{rows}</table></article>'

f34_tables = [
    ("lease", "계약", ["lease_id PK", "home_id FK", "revision", "deleted_at"]),
    ("lease_version", "계약 이력", ["lease_version_id PK", "lease_id FK", "version_no UK", "deposit", "monthly_rent", "start_date", "end_date"]),
    ("move_in_check", "입주 체크", ["check_id PK", "lease_id FK", "check_type", "confirmed_date"]),
    ("reminder", "알림 일정", ["reminder_id PK", "lease_version_id FK", "due_at", "status"]),
    ("refund", "보증금 반환", ["refund_id PK", "lease_id FK", "amount", "paid_on", "request_key UK"]),
    ("consultation_case", "상담 사건", ["case_id PK", "lease_id FK", "revision", "facts JSON"]),
    ("ai_analysis", "AI 분석 결과", ["analysis_id PK", "case_id FK", "lease_version_id FK", "case_revision", "input_snapshot JSON", "result JSON"]),
    ("source_chunk", "법령·기관 원문", ["chunk_id PK", "source_version", "locator", "source_url", "content TEXT"]),
    ("analysis_citation", "답변 인용", ["analysis_id PK/FK", "chunk_id PK/FK"]),
]
f34_cards = "".join('<article class="erd-card B"><h4>'+n+'<small>'+s+'</small></h4><table><tr><th>KEY</th><th>컬럼</th><th>TYPE</th></tr>'+''.join('<tr><td>'+('PK' if 'PK' in c else 'FK' if 'FK' in c else 'UK' if 'UK' in c else '')+'</td><td>'+c.split()[0]+'</td><td>'+('JSON' if 'JSON' in c else 'BIGINT' if 'id' in c or 'amount' in c or 'deposit' in c or 'rent' in c else 'VARCHAR')+'</td></tr>' for c in cols)+'</table></article>' for n,s,cols in f34_tables)
f1_cards = "".join(card(t, "A") for t in schema["tables"])
rel_rows = "".join(f'<tr><td>{r["from"]}</td><td>{r["to"]}</td><td>{r["kind"]}</td><td>{r.get("label", "")}</td></tr>' for r in schema["relations"])

def merged_table_cards(markdown):
    cards = []
    for line in markdown.splitlines():
        if not re.match(r'^\| [A-G] \| `', line):
            continue
        cells = [c.strip() for c in line.strip().strip('|').split('|')]
        if len(cells) < 6:
            continue
        domain, name, pk, core, constraints, indexes = cells[:6]
        name = name.strip('`')
        names = [x.strip() for x in re.split(r',\s*', core) if x.strip()][:7]
        rows = []
        for col in names:
            key = ''
            if col == pk or col.startswith(pk.split()[0]):
                key = 'PK'
            elif 'FK' in constraints and col.split('(')[0] in constraints:
                key = 'FK'
            elif 'UK' in constraints or 'UNIQUE' in constraints:
                key = 'UK'
            typ = 'BIGINT' if any(token in col.lower() for token in ['id', 'count', 'won', 'amount', 'rate', 'lat', 'lng']) else 'VARCHAR'
            rows.append(f'<tr><td>{key}</td><td>{col}</td><td>{typ}</td></tr>')
        cards.append(f'<article id="erd-{name}" class="erd-card merged domain-{domain}"><h4>{name}<small>Domain {domain} · 통합 ERD</small></h4><table><tr><th>KEY</th><th>컬럼</th><th>TYPE</th></tr>{"".join(rows)}</table></article>')
    return ''.join(cards)

f1_cards = merged_table_cards(merged_erd_text)

def inline(path, label, extra_class=""):
    source_path = root / path
    text = source_path.read_text(encoding="utf-8")
    styles = "".join(re.findall(r"<style[^>]*>.*?</style>", text, re.S))
    scripts = "".join(f'<script>(function(){{\n{body}\n}})();</script>' for body in re.findall(r"<script[^>]*>(.*?)</script>", text, re.S))
    body = re.search(r"<body[^>]*>(.*?)</body>", text, re.S)
    content = body.group(1) if body else text
    content = re.sub(r"<script[^>]*>.*?</script>", "", content, flags=re.S)
    content = re.sub(r"<style[^>]*>.*?</style>", "", content, flags=re.S)
    def local_href(match):
        quote, value = match.group(1), match.group(2)
        if value.startswith(("#", "/", "http:", "https:", "mailto:", "data:", "javascript:")):
            return match.group(0)
        parsed = urlsplit(value)
        if not parsed.path:
            return match.group(0)
        path_key = unicodedata.normalize("NFC", parsed.path)
        if extra_class == "source-donggeon" and unicodedata.normalize("NFC", label) == unicodedata.normalize("NFC", "동건 원본 PRD"):
            local_sections = {
                unicodedata.normalize("NFC", "01_화면정의서.html"): "#dg-screen",
                unicodedata.normalize("NFC", "02_사용자_워크플로우.html"): "#dg-flow",
                unicodedata.normalize("NFC", "03_MySQL_ERD.html"): "#dg-erd",
            }
            if path_key in local_sections:
                return 'href="' + local_sections[path_key] + '"'
        resolved = (source_path.parent / parsed.path).resolve()
        if not resolved.is_relative_to(root):
            return match.group(0)
        return 'href="' + resolved.relative_to(root).as_posix() + ("?" + parsed.query if parsed.query else "") + ("#" + parsed.fragment if parsed.fragment else "") + '"'
    content = re.sub(r'href=(["\'])([^"\']+)[1]'.replace('[1]', chr(92)+'1'), local_href, content)
    if extra_class == "source-donggeon":
        content = re.sub(r'<div class="topbar">.*?</div>(?=\s*<main)', "", content, count=1, flags=re.S)
        # Keep the original table styling (.tc/.req), but drop the outer card and scrollbox.
        content = re.sub(r'class="panel tscroll([^"]*)"', lambda m: 'class="table-plain tc' + (m.group(1).replace("tc", "")) + '"', content)
        if label != "동건 원본 PRD":
            content = re.sub(r'<header class="hero">.*?</header>', "", content, count=1, flags=re.S)
        scripts = ""  # The standalone packages reuse global IDs and would clash when concatenated.
    return f'<section class="source-doc {extra_class}" data-source="{label}">{styles}<div class="source-body">{content}</div>{scripts}</section>'

f1 = inline("domains/housing/features/feat1-feat2-integration/prd.html", "승현 Feature 1·2", "source-original")
f3 = inline("domains/housing/features/feat3-feat4-integration/feat3-feat4/00_PRD.html", "동건 원본 PRD", "source-donggeon")
f3screen = inline("domains/housing/features/feat3-feat4-integration/feat3-feat4/01_화면정의서.html", "동건 원본 화면정의서", "source-donggeon")
f3flow = inline("domains/housing/features/feat3-feat4-integration/feat3-feat4/02_사용자_워크플로우.html", "동건 원본 사용자 워크플로우", "source-donggeon")
f3erd = inline("domains/housing/features/feat3-feat4-integration/feat3-feat4/03_MySQL_ERD.html", "동건 ERD", "source-donggeon")

handoff = '''<h2>Feature 1·2 → Feature 3·4 API handoff</h2><p>정본: <code>contracts/feat3-feat4-api-handoff.md</code></p><table><tr><th>API</th><th>응답 핵심</th><th>사용 화면</th></tr><tr><td>GET /api/home-cards</td><td>homeCardId, 주소, 계약 유형, 보증금·월세</td><td>계약 대상 선택</td></tr><tr><td>GET /api/home-cards/{id}</td><td>카드·건물 요약·최신 지출</td><td>계약 등록·상세</td></tr><tr><td>GET /api/home-cards/{id}/expenses</td><td>월 부담 스냅샷</td><td>계약 기준 확인</td></tr><tr><td>GET /api/home-cards/{id}/comparison</td><td>표본 수·p25/p50/p75·기준일</td><td>시세 근거</td></tr><tr><td>GET /api/buildings/lookup</td><td>용도·면적·사용승인일·캐시 상태</td><td>건물 확인</td></tr><tr><td>GET /api/policies/{id}</td><td>정책 버전·원문·자원</td><td>지원정책 연결</td></tr><tr><td>GET /api/notices/{id}</td><td>공고 스냅샷·공식 URL</td><td>공고 연결</td></tr></table><h3>전달 envelope</h3><pre>{"schemaVersion":"1.1.0","homeCardRef":{"homeCardId":42,"buildingLedgerId":108,"expenseAnalysisId":315,"asOf":"2026-12-08T02:00:00Z","status":"NORMAL"},"policyRefs":[],"housingNoticeRefs":[]}</pre><h3>소유권</h3><p>F1·2: home_card · building_ledger · expense_analysis · policy* · housing_notice<br>F3·4: lease · lease_version · move_in_check · reminder · refund · consultation_case · ai_analysis · source_chunk · analysis_citation</p>'''

flow = """<h2>통합 사용자 흐름 · 집 탐색에서 계약·상담까지</h2>
<p>홈의 두 탐색 경로는 집 카드로 합류합니다. 정책·공고는 별도로 살펴볼 수 있으며, 선택한 집 카드의 소유권을 확인한 뒤 계약·반환·상담이 이어집니다.</p>
<div class="flow-diagram" role="img" aria-label="홈에서 지도 탐색과 시군구 검색이 집 카드로 합류하고, 계약과 보증금 반환 상담으로 이어지는 사용자 흐름">
  <div class="flow-node start"><small>시작</small><strong>홈 · 안심 홈</strong><span>집 찾기 / 지원 탐색</span></div>
  <div class="flow-arrow">↓</div>
  <div class="flow-split"><div class="flow-node"><small>F1 · 경로 A</small><strong>지도에서 직접 보기</strong><span>지역·주택 선택 → 실거래·건물 확인</span></div><div class="flow-node"><small>F1 · 경로 B</small><strong>시군구 입력해 보기</strong><span>지역 검색 → 주변 거래 비교</span></div></div>
  <div class="flow-arrow">두 경로가 같은 집으로 합류 ↓</div>
  <div class="flow-node merge"><small>F1 · 저장 결과</small><strong>집 카드 · home_card.id</strong><span>월 부담 계산과 시세 근거를 함께 확인</span></div>
  <div class="flow-side"><div class="flow-node support"><small>F2 · 홈에서 별도 진입 가능</small><strong>정책·공고 탐색</strong><span>프로필 조건 → 원문·공식 링크 확인</span></div><span class="flow-side-link">선택한 정책·공고는 집 카드와 함께 참고 가능</span></div>
  <div class="flow-arrow">home_card.id → lease.home_id · 소유권 확인 ↓</div>
  <div class="flow-node contract"><small>F3 · 계약</small><strong>계약 등록 → 내 계약 상세</strong><span>계약 이력 · 입주 체크 · 만료 일정</span></div>
  <div class="flow-arrow">lease_id · 현재 계약 이력 ↓</div>
  <div class="flow-split"><div class="flow-node"><small>F4 · 사실 기록</small><strong>보증금 반환 입금</strong><span>request_key 중복 방지 · 미반환액 계산</span></div><div class="flow-node"><small>F4 · 상담</small><strong>상담 시작 · 추가 질문</strong><span>계약 조건과 반환 내역을 사실로 사용</span></div></div>
  <div class="flow-arrow">상담 사건 · 확인된 사실 ↓</div>
  <div class="flow-node end"><small>F4 · 결과</small><strong>근거 있는 상담 결과</strong><span>법령·기관 원문 인용 · 사실 부족 시 추가 확인</span></div>
</div>
<table><tr><th>경계</th><th>전달물</th><th>검증·복구</th></tr><tr><td>F1 → F3</td><td>home_card.id → lease.home_id</td><td>인증 사용자 소유권 확인, 불일치·삭제는 404</td></tr><tr><td>F3 → F4</td><td>lease_id, 현재 lease_version, 반환 기록</td><td>같은 계약 기준으로 상담하고 사실 부족 시 추가 질문</td></tr><tr><td>F4 결과</td><td>ai_analysis → analysis_citation → source_chunk</td><td>확인한 원문과 인용을 함께 표시</td></tr></table>"""

erd = '''<h2>전체 통합 ERD</h2><p>승현의 Feature 1·2 ERD와 동건의 Feature 3·4 ERD를 하나의 도메인 경계로 합친다. 동건 ERD의 <code>home</code>은 새 테이블이 아니라 승현의 <code>home_card</code>로 매핑한다.</p><div class="erd-map"><div><b>A · 승현 Feature 1·2</b><br><small>home_card · building_ledger · expense_analysis<br>rent_* · policy* · housing_notice</small></div><strong>homeCardId<br>···→</strong><div><b>B · 동건 Feature 3·4</b><br><small>lease → lease_version → reminder<br>refund · consultation_case → ai_analysis</small></div></div><div class="source-title">승현 Feature 1·2 ERD 원본</div>''' + f1 + '<div class="source-title">동건 Feature 3·4 ERD 원본</div>' + f3erd + '''<table><tr><th>관계</th><th>종류</th><th>정합성 규칙</th></tr><tr><td>home_card → lease.home_id</td><td>논리 참조</td><td>계약 생성 시 소유권·존재 재검증</td></tr><tr><td>lease → lease_version → reminder</td><td>물리 FK 1:N</td><td>조건 이력별 알림 기준 고정</td></tr><tr><td>lease → refund</td><td>물리 FK 1:N</td><td>request_key 멱등·미반환액 서버 계산</td></tr><tr><td>consultation_case → ai_analysis → analysis_citation</td><td>물리 FK</td><td>사건 revision·계약 버전·원문 인용 고정</td></tr></table>'''

erd_edges = '''<div class="erd-graph"><div class="graph-head"><b>통합 관계 그래프</b><span>실선: 물리 FK · 점선: 논리 handoff · 분홍 점선: 복합/활성 FK</span></div><svg viewBox="0 0 1200 620" role="img" aria-label="Feature 1·2와 Feature 3·4 통합 관계 그래프"><defs><marker id="arrow-blue" markerWidth="8" markerHeight="8" refX="7" refY="3" orient="auto"><path d="M0,0 L8,3 L0,6 Z" fill="#0071e3"/></marker><marker id="arrow-rose" markerWidth="8" markerHeight="8" refX="7" refY="3" orient="auto"><path d="M0,0 L8,3 L0,6 Z" fill="#c2417a"/></marker></defs><g class="edge logical"><path d="M260 95 H470 V310 H730"/><text x="430" y="82">home_card.id → lease.home_id</text></g><g class="edge fk"><path d="M800 95 V175"/><text x="815" y="145">1:N</text></g><g class="edge fk"><path d="M800 245 V325"/><text x="815" y="290">1:N</text></g><g class="edge fk"><path d="M800 395 V475"/><text x="815" y="440">1:N</text></g><g class="edge fk"><path d="M970 395 V475 H1020"/><text x="980" y="455">1:N</text></g><g class="edge rose"><path d="M260 255 H520 V520 H730"/><text x="415" y="245">policy / notice refs</text></g><g class="edge logical"><path d="M260 415 H470 V560 H730"/><text x="430" y="405">expense snapshot</text></g><g class="node a"><rect x="60" y="55" width="200" height="80" rx="10"/><b x="78" y="88">home_card</b><small x="78" y="112">집 카드 · F1</small></g><g class="node a"><rect x="60" y="215" width="200" height="80" rx="10"/><b x="78" y="248">policy / housing_notice</b><small x="78" y="272">정책·공고 · F2</small></g><g class="node a"><rect x="60" y="375" width="200" height="80" rx="10"/><b x="78" y="408">expense_analysis</b><small x="78" y="432">월 지출 스냅샷 · F1</small></g><g class="node b"><rect x="730" y="55" width="200" height="80" rx="10"/><b x="748" y="88">lease</b><small x="748" y="112">계약 · F3</small></g><g class="node b"><rect x="730" y="205" width="200" height="80" rx="10"/><b x="748" y="238">lease_version</b><small x="748" y="262">계약 이력</small></g><g class="node b"><rect x="730" y="355" width="200" height="80" rx="10"/><b x="748" y="388">refund / move_in_check</b><small x="748" y="412">반환·입주 체크</small></g><g class="node b"><rect x="970" y="355" width="170" height="80" rx="10"/><b x="988" y="388">consultation_case</b><small x="988" y="412">상담 사건 · F4</small></g><g class="node b"><rect x="730" y="505" width="200" height="80" rx="10"/><b x="748" y="538">ai_analysis</b><small x="748" y="562">AI 결과·인용</small></g><g class="node b"><rect x="970" y="505" width="170" height="80" rx="10"/><b x="988" y="538">source_chunk</b><small x="988" y="562">공식 원문</small></g></svg></div>'''
merged_relations = '''<tr><td>legal_dong</td><td>home_card / rent_transaction / building_ledger / housing_notice</td><td>logical</td><td>행정동 조건 조회 · FK 없음</td></tr><tr><td>ingest_run</td><td>rent_transaction / rent_stat / policy_version / housing_notice</td><td>fk</td><td>배치 실행 1:N</td></tr><tr><td>building_ledger</td><td>home_card</td><td>fk</td><td>건축물 캐시 선택 참조</td></tr><tr><td>home_card</td><td>expense_analysis</td><td>fk</td><td>월 지출 분석 1:N</td></tr><tr><td>policy</td><td>policy_version</td><td>fk + composite</td><td>활성 버전 포인터 CAS</td></tr><tr><td>policy_version</td><td>policy_resource / policy_rule</td><td>fk</td><td>정책 원문·자격 규칙</td></tr><tr><td>users</td><td>lease</td><td>fk</td><td>계정 소유 계약</td></tr><tr><td>home_card</td><td>lease</td><td>logical handoff</td><td>lease.home_id → home_card.id</td></tr><tr><td>lease</td><td>lease_version / move_in_check / refund / consultation_case</td><td>fk</td><td>계약 생명주기 하위 기록</td></tr><tr><td>lease_version</td><td>reminder / consultation_analysis</td><td>fk</td><td>조건 이력 기준 알림·분석</td></tr><tr><td>consultation_case</td><td>consultation_analysis</td><td>fk</td><td>상담 사건별 분석</td></tr><tr><td>consultation_analysis</td><td>consultation_citation</td><td>fk</td><td>분석 답변 인용</td></tr><tr><td>consultation_citation</td><td>legal_source_chunk</td><td>fk</td><td>법령·기관 원문</td></tr>'''
erd = '<h2>전체 통합 ERD · 27 테이블</h2><p>정본: <code>erd-feat1-4-merged.md</code>. Feature 1·2의 17개 테이블, 공통 Auth 1개, Feature 3·4의 9개 테이블을 하나의 스키마로 표시한다. 동건 ERD의 <code>home</code>은 중복 테이블이 아니라 <code>home_card</code>로 연결한다.</p>'+erd_edges+'<div class="integrated-erd merged-grid"><div class="erd-lane"><h3>A–G · 통합 테이블 카드</h3>'+f1_cards+'</div><div class="handoff-rail"><b>handoff 경계</b><span>home_card.id → lease.home_id</span><span>HousingContext v1.1.0</span><span>policyRefs / housingNoticeRefs</span><span>leaseId → 상담 기준</span></div></div><h3>정본 관계표 · 27개 테이블</h3><table><tr><th>FROM</th><th>TO</th><th>종류</th><th>근거·규칙</th></tr>'+merged_relations+rel_rows+'</table>'

html = '''<!doctype html><html lang="ko"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>청년 주거 안심 AI 비서 통합 PRD</title><style>body{margin:0;font-family:Pretendard,Arial;color:#0f172a;background:#fff}header{position:sticky;top:0;background:#fff;padding:20px 28px 0;border-bottom:1px solid #dbe4f0;z-index:3}h1{margin:0 0 6px;font-size:22px}header p{margin:0 0 14px;color:#475569}.tabs{display:flex;gap:8px;overflow:auto}.tabs button{border:0;background:#fff;padding:10px 14px;border-bottom:3px solid transparent;font-weight:700;white-space:nowrap;cursor:pointer}.tabs button.active{color:#0071e3;border-color:#0071e3}main{padding:0}.panel{display:none}.panel.active{display:block}.panel>h2,.panel>p,.panel>table,.panel>pre,.panel>.journey,.panel>.erd-map,.panel>.source-title,.panel>.integrated-erd{margin-left:28px;margin-right:28px}.source-doc{width:100%;overflow:visible}.source-body{width:100%}.source-doc main{max-width:none!important;margin:0!important;padding-left:28px!important;padding-right:28px!important}.source-doc .topbar .in,.source-doc .subnav{max-width:none!important;margin-left:0!important;margin-right:0!important}.source-title{font-size:20px;font-weight:800;margin-top:28px;margin-bottom:12px}.journey{display:grid;grid-template-columns:repeat(4,1fr);gap:12px;margin-top:20px}.journey article{border:1px solid #dbe4f0;border-radius:12px;padding:20px;color:#0071e3;background:#f8fbff;line-height:1.7}.journey small{display:block;color:#475569}.erd-map{display:grid;grid-template-columns:1fr 140px 1fr;gap:14px;align-items:center;margin-top:20px}.erd-map>div{border:1px solid #dbe4f0;border-radius:12px;padding:18px;background:#f8fbff;line-height:1.7}.erd-map strong{text-align:center;color:#0071e3}.integrated-erd{display:grid;grid-template-columns:minmax(0,1fr) 190px minmax(0,1fr);gap:16px;align-items:start;margin-top:22px}.erd-lane{background:#f8fbff;border:1px solid #dbe4f0;border-radius:16px;padding:16px}.erd-lane h3{margin:0 0 12px;color:#1d4ed8}.erd-card{background:#fff;border:1px solid #dbe4f0;border-radius:10px;margin:10px 0;overflow:hidden}.erd-card h4{margin:0;padding:10px 12px;font-family:ui-monospace,monospace;background:#eff6ff}.erd-card h4 small{display:block;font-family:Pretendard,Arial;color:#64748b;font-weight:500;margin-top:4px}.erd-card table{width:100%;margin:0;font-size:12px}.erd-card th,.erd-card td{padding:6px 8px}.handoff-rail{position:sticky;top:130px;display:grid;gap:10px;padding-top:120px;text-align:center;color:#0071e3}.handoff-rail span{border:1px dashed #0071e3;border-radius:10px;padding:9px;font-size:12px;background:#f5f9ff}pre{padding:18px;background:#0f172a;color:#dbeafe;border-radius:12px;overflow:auto;margin-top:18px}table{border-collapse:collapse;width:calc(100% - 56px);margin-top:18px}th,td{padding:11px;border:1px solid #dbe4f0;text-align:left}th{background:#eff6ff;color:#1d4ed8}@media(max-width:900px){header{padding-left:16px;padding-right:16px}.panel>h2,.panel>p,.panel>table,.panel>pre,.panel>.journey,.panel>.erd-map,.panel>.source-title,.panel>.integrated-erd{margin-left:16px;margin-right:16px}.source-doc main{padding-left:16px!important;padding-right:16px!important}.journey,.integrated-erd{grid-template-columns:1fr}.handoff-rail{position:static;padding:0}.erd-map{grid-template-columns:1fr}.erd-map strong{transform:rotate(90deg)}} </style></head><body><header><h1>청년 주거 안심 AI 비서 · Feature 1·2·3·4 통합 PRD</h1><p>승현: 집을 찾고 판단한다 · 동건: 계약을 관리하고 보증금 반환을 준비한다</p><nav class="tabs"><button data-p="sy">승현 · Feature 1·2</button><button data-p="dg">동건 · Feature 3·4</button><button data-p="erd">전체 ERD</button><button data-p="flow">통합 흐름</button><button data-p="handoff">handoff 계약</button></nav></header><main><section id="sy" class="panel">''' + f1 + '''</section><section id="dg" class="panel"><h2>동건 · Feature 3·4</h2><p>세 원본 문서를 하나의 세로 흐름으로 이어 붙였다. 내부 iframe과 별도 스크롤은 사용하지 않는다.</p>''' + '<nav class="dg-sections" aria-label="동건 원본 목차"><a href="#dg-prd">PRD</a><a href="#dg-screen">화면정의서</a><a href="#dg-flow">사용자 흐름</a><a href="#dg-erd">MySQL ERD</a></nav><div id="dg-prd" class="dg-part">' + f3 + '</div><div id="dg-screen" class="dg-part">' + f3screen + '</div><div id="dg-flow" class="dg-part">' + f3flow + '</div><div id="dg-erd" class="dg-part">' + f3erd + '</div>' + '''</section><section id="erd" class="panel">''' + erd + '''</section><section id="flow" class="panel">''' + flow + '''</section><section id="handoff" class="panel">''' + handoff + '''</section></main><script>document.querySelectorAll(".tabs button").forEach(function(b){b.onclick=function(){document.querySelectorAll(".tabs button").forEach(function(x){x.classList.remove("active")});document.querySelectorAll(".panel").forEach(function(x){x.classList.remove("active")});b.classList.add("active");document.getElementById(b.dataset.p).classList.add("active");window.scrollTo(0,0)}});document.querySelector(".tabs button").click();</script></body></html>'''
html = html.replace('</head>', '<style>.source-original{background:#f6f8f7}.source-original main{max-width:1180px!important;margin:0 auto!important;padding-left:0!important;padding-right:0!important}.source-original .rp-hud,.source-original .deck-bar,.source-donggeon .rp-hud,.source-donggeon .deck-bar{position:relative!important;top:auto!important;bottom:auto!important}.source-donggeon{background:#f6f8f7}.source-donggeon .source-body{zoom:1.08;width:92.6%}.source-donggeon main{max-width:none!important;margin:0!important;padding-left:28px!important;padding-right:28px!important}.source-donggeon .topbar .in,.source-donggeon .subnav{max-width:none!important;margin-left:0!important;margin-right:0!important}.erd-graph{margin:24px 28px;border:1px solid #dbe4f0;border-radius:16px;background:#fff;overflow:auto}.graph-head{display:flex;justify-content:space-between;gap:16px;padding:14px 18px;border-bottom:1px solid #dbe4f0;color:#0f172a}.graph-head span{color:#64748b;font-size:13px}.erd-graph svg{display:block;min-width:900px;width:100%;height:auto;background-image:radial-gradient(#dbeafe 1px,transparent 1px);background-size:18px 18px}.erd-graph .node rect{fill:#fff;stroke:#cbd5e1;stroke-width:1.2}.erd-graph .node.a rect{stroke:#93c5fd}.erd-graph .node.b rect{stroke:#86efac}.erd-graph .node b{font:700 16px ui-monospace,monospace;fill:#0f172a}.erd-graph .node small{font:13px Pretendard,Arial;fill:#475569}.erd-graph .edge path{fill:none;stroke-width:2;marker-end:url(#arrow-blue)}.erd-graph .edge.logical path{stroke:#64748b;stroke-dasharray:4 5}.erd-graph .edge.rose path{stroke:#c2417a;stroke-dasharray:7 5;marker-end:url(#arrow-rose)}.erd-graph .edge text{font:12px Pretendard,Arial;fill:#475569}.erd-card{scroll-margin-top:120px}.erd-card:hover{outline:2px solid #93c5fd;outline-offset:2px}.merged-grid{display:block}.merged-grid .erd-lane{display:grid;grid-template-columns:repeat(3,minmax(220px,1fr));gap:12px}.merged-grid .erd-lane h3{grid-column:1/-1}.merged-grid .erd-card{margin:0}@media(max-width:900px){.source-donggeon .source-body{zoom:1;width:100%}.graph-head{display:block}.graph-head span{display:block;margin-top:6px}.merged-grid .erd-lane{grid-template-columns:1fr}}</style></head>')
html = html.replace('<section id="dg" class="panel"><h2>동건 · Feature 3·4</h2><p>세 원본 문서를 하나의 세로 흐름으로 이어 붙였다. 내부 iframe과 별도 스크롤은 사용하지 않는다.</p>', '<section id="dg" class="panel">')
html = html.replace('<h1>청년 주거 안심 AI 비서 · Feature 1·2·3·4 통합 PRD</h1>', '').replace('<p>승현: 집을 찾고 판단한다 · 동건: 계약을 관리하고 보증금 반환을 준비한다</p>', '')
html = html.replace('</head>', '<style>body{background:#fff!important}header{padding:0 28px!important}header h1,header>p{display:none!important}header .tabs{min-height:54px;align-items:end}.panel#sy,.panel#dg,.panel#sy .source-doc,.panel#dg .source-doc,.panel#sy .source-body,.panel#dg .source-body,.panel#sy .rp-doc,.panel#dg main{background:#fff!important;border:0!important;border-radius:0!important;box-shadow:none!important}.source-original,.source-original .source-body,.source-donggeon,.source-donggeon .source-body{display:contents!important}.source-original .rp-doc,.source-original .deck,.source-original .slide{background:#fff!important;border:0!important;border-radius:0!important;box-shadow:none!important}.source-original .rp-doc{width:100%!important;max-width:none!important;margin:0!important}.source-original .rp{width:min(1280px,calc(100vw - 80px))!important;max-width:none!important;margin:0 auto!important}.source-original .rp-hud{position:sticky!important;top:55px!important;z-index:20!important;background:#fff!important}.source-original .deck-bar{position:sticky!important;bottom:0!important;z-index:20!important;background:#fff!important}.source-donggeon main{max-width:none!important;width:min(1280px,calc(100vw - 80px))!important;margin:0 auto!important;padding-left:0!important;padding-right:0!important;border:0!important;box-shadow:none!important}.source-donggeon .topbar .in,.source-donggeon .subnav{max-width:none!important;width:100%!important;margin-left:auto!important;margin-right:auto!important}.source-donggeon .topbar{position:sticky!important;top:55px!important;z-index:20!important;background:#fff!important}.source-donggeon .subnav{position:sticky!important;top:115px!important;z-index:19!important;background:#fff!important}</style></head>')
html = html.replace('</head>', '<style>.flow-board{margin:24px 28px;padding:28px;border:1px solid #dbe4f0;border-radius:16px;background:#f8fbff}.flow-start,.flow-merge{text-align:center;border:1px solid #93c5fd;background:#fff;border-radius:12px;padding:18px;max-width:460px;margin:0 auto}.flow-start span,.flow-branch span,.flow-branch strong{display:block}.flow-start span{color:#475569;margin-top:6px}.flow-branches{display:grid;grid-template-columns:1fr 1fr;gap:18px;max-width:820px;margin:18px auto}.flow-branch{padding:18px;border:1px solid #93c5fd;border-radius:12px;background:#fff;line-height:1.7}.flow-branch.rose{border-color:#e9a9c5}.flow-branch span{color:#475569;margin:8px 0}.flow-branch strong{font-size:13px;color:#0071e3}.flow-branch.rose strong{color:#c2417a}.flow-merge{max-width:620px;margin-bottom:18px;background:#eff6ff;color:#1d4ed8}.flow-rail{display:grid;grid-template-columns:repeat(4,1fr);gap:12px;position:relative}.flow-rail:before{content:"";position:absolute;left:5%;right:5%;top:22px;border-top:1px solid #93c5fd;z-index:0}.flow-rail article{position:relative;z-index:1;background:#fff;border:1px solid #cbd5e1;border-radius:12px;padding:18px;line-height:1.6}.flow-rail article.last{border-color:#e9a9c5}.flow-rail i{display:block;font-style:normal;color:#0071e3;font:700 12px ui-monospace,monospace}.flow-rail b,.flow-rail small{display:block}.flow-rail small{color:#475569;margin-top:8px}@media(max-width:900px){.flow-board{margin:20px 16px;padding:18px}.flow-branches,.flow-rail{grid-template-columns:1fr}.flow-rail:before{left:20px;right:auto;top:22px;bottom:22px;border-top:0;border-left:1px solid #93c5fd}}</style></head>')
html = html.replace('</head>', '<style>#dg .source-donggeon main,#dg .source-donggeon .topbar .in,#dg .source-donggeon .subnav{width:min(1180px,calc(100% - 40px))!important;max-width:1180px!important;margin-left:auto!important;margin-right:auto!important;box-sizing:border-box!important}#dg .source-donggeon main{padding-left:40px!important;padding-right:40px!important}#erd .erd-graph .node b,#erd .erd-graph .node small{font-family:Arial,sans-serif}#erd .erd-graph .node text{fill:#0f172a;font-size:16px}#erd .erd-graph .node text.sub{font-size:13px;fill:#475569}</style></head>')
# SVG의 b/small은 SVG 텍스트 요소가 아니므로 표준 text/tspan으로 변환한다.
html = html.replace('<b x=', '<text x=').replace('</b><small x=', '</text><text class="sub" x=').replace('</small></g>', '</text></g>')
# 원본 목차는 탭 아래에 두되, 스크롤 시 제목과 겹치지 않게 문서 흐름에 둔다.
html = html.replace('</head>', '<style>#sy .rp-hud,#dg .topbar,#dg .subnav{position:relative!important;top:auto!important;z-index:1!important;background:#fff!important}body>header{z-index:100!important;background:#fff!important}#sy .rp-doc section{scroll-margin-top:65px!important}#dg .source-donggeon .panel{display:block!important}#dg .source-donggeon main{display:block!important}#dg .source-donggeon .hero{display:block!important}</style></head>')
html = html.replace('<div class="full-erd-tools"><strong>27개 테이블 · 관계선 탐색</strong>', '<div class="full-erd-tools"><strong>27개 테이블 · 관계선 탐색</strong><label>도메인 <select id="erd-domain"><option value="all">전체</option><option value="A">A 공통 수집</option><option value="B">B 시세·건물</option><option value="C">C 정책·공고</option><option value="D">D Outbox·AI</option><option value="E">E 인증</option><option value="F">F 계약·일정</option><option value="G">G 반환 상담</option></select></label>')
html = html.replace('</body></html>', '<script>const erdGroups={A:["legal_dong","ingest_run","median_income_reference"],B:["building_ledger","home_card","rent_transaction","rent_stat","expense_analysis"],C:["user_profile","policy","policy_version","policy_resource","policy_rule","housing_notice"],D:["outbox_event","rag_index_job","ai_analysis_log"],E:["users"],F:["lease","lease_version","move_in_check","refund","reminder"],G:["consultation_case","ai_analysis","analysis_citation","source_chunk"]};document.getElementById("erd-domain").onchange=function(){const group=this.value;document.querySelectorAll("#full-erd-nodes .graph-node").forEach(n=>n.classList.toggle("dim",group!=="all"&&!erdGroups[group].includes(n.dataset.node)));document.querySelectorAll("#full-erd-lines path").forEach(p=>p.classList.toggle("dim",group!=="all"&&!erdGroups[group].includes(p.dataset.from)&&!erdGroups[group].includes(p.dataset.to)));document.getElementById("erd-detail").textContent=group==="all"?"전체 관계를 표시합니다.":"선택한 도메인과 연결된 관계를 강조합니다."};</script></body></html>')
html = html.replace('</head>', '<style>#erd-domain{font:inherit;padding:6px;border:1px solid #cbd5e1;border-radius:6px;background:#fff}#dg .source-donggeon .panel{border:1px solid #d7e0da!important;border-radius:14px!important;box-shadow:none!important;background:#fff!important}</style></head>')
html = html.replace('</body></html>', '<script>document.querySelectorAll("#dg figure.dia").forEach(f=>{const svg=f.querySelector("svg");if(!svg)return;const nat=parseFloat(f.dataset.nat||800);f.querySelectorAll("[data-z]").forEach(b=>b.addEventListener("click",()=>{const z=b.dataset.z;if(z==="fit"){svg.style.width="";svg.style.minWidth=""}else{svg.style.width=(nat*Number(z)/100)+"px";svg.style.minWidth=svg.style.width}f.querySelectorAll("[data-z]").forEach(x=>x.classList.toggle("on",x===b))}))});</script></body></html>')
out.write_text(html, encoding="utf-8")
print(out)

# Last-pass integration fixes: show the maintained F3/F4 packages without nested panels.
html = html.replace('</head>', '''<style>
#dg .source-donggeon .rv{opacity:1!important;transform:none!important;visibility:visible!important;animation:none!important}
#dg header.hero{position:static!important;top:auto!important;padding:0!important;border:0!important;background:transparent!important;z-index:auto!important}#dg header.hero h1,#dg header.hero>p{display:block!important}#dg .source-donggeon .table-plain{display:block;width:100%;padding:0;margin:14px 0;border:0;border-radius:0;box-shadow:none;overflow:visible}#dg .source-donggeon .table-plain table{width:100%;min-width:0;table-layout:auto}#dg .source-donggeon .table-plain th,#dg .source-donggeon .table-plain td{white-space:normal;overflow-wrap:break-word}#dg .dg-sections{position:relative;display:flex;gap:8px;flex-wrap:wrap;width:min(1280px,calc(100% - 48px));margin:18px auto 24px}#dg .dg-sections a{padding:9px 14px;border:1px solid #d7e0da;border-radius:7px;color:#146c42;text-decoration:none;font-weight:700}#dg .dg-part{scroll-margin-top:70px}#dg .dg-part+.dg-part{margin-top:24px;padding-top:0;border-top:0}#dg .source-donggeon .rp-doc{display:block!important;width:100%!important;max-width:none!important;border:0!important;background:#fff!important}
#dg .source-donggeon .rp{width:min(1280px,calc(100% - 48px))!important;max-width:none!important;margin:0 auto!important}
#dg .source-donggeon .rp-hud{position:relative!important;top:auto!important;z-index:1!important}
#dg .source-donggeon .tbl-wrap{max-width:100%!important;overflow-x:auto!important}
#dg .source-donggeon .tbl-wrap table{width:100%!important;min-width:0!important;table-layout:auto!important}
#dg .source-donggeon .tbl-wrap th,#dg .source-donggeon .tbl-wrap td{min-width:0!important;white-space:normal!important;overflow-wrap:anywhere!important;font-size:13px!important;line-height:1.55!important}
#dg .source-link{width:min(1280px,calc(100% - 48px));margin:18px auto}#dg .source-link a,#dg .source-title a{color:#0071e3;font-size:14px}#dg .source-title{width:min(1280px,calc(100% - 48px));margin:64px auto 24px!important;padding-top:24px;border-top:1px solid #dbe4f0}
#erd .full-erd-canvas{max-height:none!important;overflow:auto!important}#erd .graph-node{color:#17221b!important;min-height:70px!important;z-index:2}
#erd .full-erd{overflow:auto!important}#erd .full-erd-tools{position:sticky;top:0;background:#fff;z-index:4}
@media(max-width:760px){#dg .source-donggeon .tbl-wrap table{min-width:700px!important}}
#erd.panel,#flow.panel{border:0!important;border-radius:0!important;box-shadow:none!important;background:#fff!important;padding:36px max(24px,calc((100vw - 1500px)/2))!important;max-width:none!important;margin:0!important;overflow:visible!important}
#erd.panel>h2,#erd.panel>p,#erd.panel>table,#flow.panel>h2,#flow.panel>p,#flow.panel>table{margin-left:0!important;margin-right:0!important}
#erd .full-erd{width:100%!important;margin:24px 0!important;border:0!important;border-radius:0!important;box-shadow:none!important}
#erd .full-erd-canvas{width:100%!important;max-height:none!important;overflow:visible!important}
#erd #full-erd-nodes,#erd #full-erd-lines{width:1380px!important}
#erd .integrated-erd{margin-left:0!important;margin-right:0!important}
#flow .flow-diagram{max-width:1100px;margin:32px auto 40px;padding:0 12px;background:#fff;border:0;display:flex;flex-direction:column;align-items:center}
#flow .flow-node{box-sizing:border-box;width:100%;padding:18px 22px;border:1px solid #cbd5e1;border-radius:10px;background:#fff;line-height:1.5}
#flow .flow-node small,#flow .flow-node strong,#flow .flow-node span{display:block}
#flow .flow-node small{color:#0071e3;font-weight:800;font-size:13px}
#flow .flow-node strong{font-size:18px;margin:4px 0}
#flow .flow-node span{color:#475569;font-size:14px}
#flow .flow-node.start,#flow .flow-node.merge,#flow .flow-node.contract,#flow .flow-node.end{max-width:620px}
#flow .flow-node.merge{background:#eff6ff;border-color:#93c5fd}
#flow .flow-node.contract{background:#f3f8f5;border-color:#9db9a6}
#flow .flow-node.end{background:#f5f8ff;border-color:#a8bde7}
#flow .flow-split{display:grid;grid-template-columns:1fr 1fr;gap:16px;width:100%}
#flow .flow-arrow{min-height:40px;display:flex;align-items:center;justify-content:center;color:#64748b;font-size:13px;font-weight:700;text-align:center}
#flow .flow-side{width:100%;display:flex;align-items:center;gap:18px;margin:18px 0}
#flow .flow-side .flow-node{max-width:430px}
#flow .flow-side-link{color:#64748b;font-size:13px;border-top:1px dashed #94a3b8;padding-top:8px}
@media(max-width:760px){#erd.panel,#flow.panel{padding:24px 16px!important}#flow .flow-split{grid-template-columns:1fr}#flow .flow-side{display:block}#flow .flow-side-link{display:block;margin-top:14px}}
</style></head>''')
# Package scripts reuse global IDs and collide when combined.
html = html.replace('data-source="동건 통합 PRD"', 'data-source="동건 통합 PRD"')
html = html.replace('</body></html>', '<script>document.querySelectorAll("#dg figure.dia").forEach(f=>{const svg=f.querySelector("svg");if(!svg)return;const nat=parseFloat(f.dataset.nat||800);f.querySelectorAll("[data-z]").forEach(b=>b.addEventListener("click",()=>{const z=b.dataset.z;if(z==="fit"){svg.style.width="";svg.style.minWidth=""}else{svg.style.width=(nat*Number(z)/100)+"px";svg.style.minWidth=svg.style.width}f.querySelectorAll("[data-z]").forEach(x=>x.classList.toggle("on",x===b))}))});</script></body></html>')
from integrated_erd import render as render_integrated_erd, render_donggeon

new_erd, new_erd_css, new_erd_js = render_integrated_erd()
html, count = re.subn(r'<section id="erd" class="panel">.*?</section>(?=<section id="flow")', '<section id="erd" class="panel">' + new_erd + '</section>', html, count=1, flags=re.S)
assert count == 1
html = html.replace('</head>', new_erd_css + '</head>')
html = html.replace('</body></html>', new_erd_js + '</body></html>')
dg_erd, dg_erd_css, dg_erd_js = render_donggeon()
old_dg_end = '</div></section><section id="erd" class="panel">'
assert html.count(old_dg_end) == 1
html = html.replace(old_dg_end, '</div>' + dg_erd + '</section><section id="erd" class="panel">', 1)
html = html.replace('<a href="#dg-erd">MySQL ERD</a>', '<a href="#dg-erd">MySQL ERD</a><a href="#dg-feature-erd">Feature 3·4 ERD</a>', 1)
html = html.replace('</head>', dg_erd_css + '</head>')
html = html.replace('</body></html>', dg_erd_js + '</body></html>')
html = html.replace('<button data-p="handoff">handoff 계약</button></nav>', '<button data-p="handoff">handoff 계약</button><button type="button" id="motion-toggle" class="presentation-toggle" aria-pressed="false">노 애니메이션</button><button type="button" id="effects-toggle" class="presentation-toggle" aria-pressed="false">No effect</button></nav>')
html = html.replace('document.querySelectorAll(".tabs button")', 'document.querySelectorAll(".tabs button[data-p]")')
html = html.replace('document.querySelector(".tabs button")', 'document.querySelector(".tabs button[data-p]")')
presentation_css = '''<style>
.tabs .presentation-toggle{border:1px solid #cbd5e1;border-radius:6px;padding:7px 10px;margin:3px 0;color:#334155;background:#fff;font-size:12px}
.tabs #motion-toggle{margin-left:auto}.tabs .presentation-toggle[aria-pressed="true"]{background:#e8f1ff;color:#0758bd;border-color:#75aaff}
body.presentation-no-motion *,body.presentation-no-motion *::before,body.presentation-no-motion *::after{animation:none!important;scroll-behavior:auto!important}
body.presentation-no-motion svg animate,body.presentation-no-motion svg animateTransform,body.presentation-no-motion svg animateMotion{display:none!important}
body.presentation-no-effects *,body.presentation-no-effects *::before,body.presentation-no-effects *::after{transition:none!important;box-shadow:none!important;filter:none!important;backdrop-filter:none!important;text-shadow:none!important}
</style>'''
presentation_js = '''<script>(function(){
function toggle(id,cls){const button=document.getElementById(id);button.addEventListener('click',function(){const enabled=document.body.classList.toggle(cls);button.setAttribute('aria-pressed',String(enabled));if(id==='motion-toggle'){document.querySelectorAll('svg').forEach(function(svg){try{if(enabled&&svg.pauseAnimations)svg.pauseAnimations();else if(!enabled&&svg.unpauseAnimations)svg.unpauseAnimations()}catch(e){}})}})}
toggle('motion-toggle','presentation-no-motion');toggle('effects-toggle','presentation-no-effects');
})();</script>'''
html = html.replace('</head>', presentation_css + '</head>')
html = html.replace('</body></html>', presentation_js + '</body></html>')
out.write_text(html, encoding="utf-8")
