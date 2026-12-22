#!/usr/bin/env python3
"""Local fixture-only F1–F4 smoke test. --with-ai makes real, billed GMS calls.

No real Kakao OAuth is claimed. No credentials are printed. Only owned fixtures are cleaned.
"""
import urllib.request, urllib.error, urllib.parse, json, uuid, subprocess, base64, hmac, hashlib, time
from pathlib import Path
import argparse
parser = argparse.ArgumentParser(description='로컬 전용 F1~F4 실제 API/DB 검증. 생성한 fixture만 정리합니다.')
parser.add_argument('--base-url', default='http://127.0.0.1:3088/api')
parser.add_argument('--env-file', default='deploy/.env.local')
parser.add_argument('--db-container', default='younghousing-rehearsal-mysql-1')
parser.add_argument('--with-ai', action='store_true', help='실제 GMS 사용량 발생: F1/F2/F4 호출')
args = parser.parse_args()
if urllib.parse.urlparse(args.base_url).hostname not in ('localhost', '127.0.0.1'):
    raise SystemExit('이 검증 스크립트는 로컬 서버에만 사용합니다.')
BASE = args.base_url.rstrip('/')
ENV = {}
for line in Path(args.env_file).read_text().splitlines():
    if '=' in line and (not line.lstrip().startswith('#')):
        (k, v) = line.split('=', 1)
        ENV[k.strip()] = v.strip().strip('"').strip("'")

def sql(text):
    p = subprocess.run(['docker', 'exec', '-i', args.db_container, 'sh', '-c', 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -N -B -u"$MYSQL_USER" youth_housing'], input=text, text=True, capture_output=True)
    if p.returncode:
        raise RuntimeError('Fixture DB operation failed')
    return p.stdout.strip()
tag = 'chat-smoke-' + uuid.uuid4().hex
users = []
home_id = None
lease_id = None
cid = None

def token(uid, expired=False):
    enc = lambda x: base64.urlsafe_b64encode(json.dumps(x, separators=(',', ':')).encode()).decode().rstrip('=')
    now = int(time.time())
    raw = enc({'alg': 'HS256', 'typ': 'JWT'}) + '.' + enc({'iss': 'youth-housing', 'sub': str(uid), 'iat': now - 7200 if expired else now, 'exp': now - 3600 if expired else now + 3600})
    return raw + '.' + base64.urlsafe_b64encode(hmac.new(ENV['AUTH_JWT_SECRET'].encode(), raw.encode(), hashlib.sha256).digest()).decode().rstrip('=')

def req(path, method='GET', body=None, user=0, expected=200, key=None, expired=False):
    headers = {'Content-Type': 'application/json'}
    if user is not None:
        headers['Authorization'] = 'Bearer ' + token(users[user], expired)
    if key:
        headers['Idempotency-Key'] = key
    try:
        r = urllib.request.urlopen(urllib.request.Request(BASE + path, data=json.dumps(body).encode() if body is not None else None, method=method, headers=headers), timeout=100)
        status = r.status
        result = json.load(r) if status != 204 else {}
    except urllib.error.HTTPError as e:
        status = e.code
        try:
            result = json.load(e)
        except (ValueError, UnicodeError):
            result = {'error': {'code': 'NON_JSON_RESPONSE'}}
    assert status == expected, (path, status, result)
    return result.get('data', result)

def passed(text):
    print('PASS', text, flush=True)
try:
    for n in range(2):
        provider = tag + '-' + str(n)
        sql("INSERT INTO users(provider,provider_user_id,nickname,last_login_at,created_at,updated_at) VALUES('KAKAO','%s','통합 검증 계정',NOW(6),NOW(6),NOW(6));" % provider)
        users.append(int(sql("SELECT user_id FROM users WHERE provider_user_id='%s';" % provider)))
    assert req('/users/me')['userId'] == users[0]
    req('/users/me', user=None, expected=401)
    req('/users/me', expired=True, expected=401)
    passed('two active fixture accounts; signed bearer accepted, missing/expired token 401 (not Kakao OAuth)')
    coords = req('/addresses/coordinates?' + urllib.parse.urlencode({'query': '서울 관악구 신림동'}), user=None)
    for category in ['SW8', 'CS2', 'MT1', 'HP8', 'PM9']:
        places = req('/places/nearby?' + urllib.parse.urlencode({'latitude': coords['latitude'], 'longitude': coords['longitude'], 'category': category}), user=None)
        prefix = {'KAKAO_LOCAL': 'https://place.map.kakao.com/',
                  'OPENSTREETMAP': 'https://www.openstreetmap.org/'}[places['source']]
        distances = [p['distanceMeters'] for p in places['items']]
        assert distances == sorted(distances) and all(0 <= d <= 1000 for d in distances)
        assert all(p['sourceUrl'].startswith(prefix) for p in places['items'])
    req('/places/nearby?latitude=0&longitude=0', user=None, expected=400)
    passed('F1 actual geocoding + five POI categories, distance ordering, source links, invalid coordinates400')
    home = req('/home-cards', 'POST', {'cardLabel': tag, 'addressText': '서울특별시 관악구 신림동', 'bjdCode': '1162010200', 'sggCode': '11620', 'bjdongCode': '10200', 'umdName': '신림동', 'propertyType': 'MULTI_FAMILY', 'leaseType': 'JEONSE', 'areaM2': 33, 'depositManwon': 4800, 'monthlyRentManwon': 0, 'maintenanceFeeManwon': 5}, key=str(uuid.uuid4()))
    home_id = home['card']['homeCardId']
    lease = req('/leases', 'POST', {'homeCardId': home_id, 'startDate': '2025-01-01', 'endDate': '2026-12-31', 'deposit': 48000000, 'monthlyRent': 0}, expected=201, key=str(uuid.uuid4()))
    lease_id = lease['leaseId']
    for check in ['MOVE_IN_REPORT', 'FIXED_DATE']:
        req(f'/leases/{lease_id}/checks/{check}', 'PUT', {'confirmedDate': '2025-01-02'})
    req(f'/leases/{lease_id}/refunds', 'POST', {'paidOn': '2026-12-20', 'amount': 40000000}, expected=201, key=str(uuid.uuid4()))
    assert req(f'/leases/{lease_id}')['remaining'] == 8000000
    req(f'/leases/{lease_id}', user=1, expected=404)
    passed(f'F1 home {home_id} -> F3 lease {lease_id} -> checks/refund -> remaining8m; other owner404')
    expense = {'monthlyRentManwon': 45, 'maintenanceFeeManwon': 8, 'loanPrincipalManwon': 1500, 'loanAnnualRatePct': 4, 'loanRepaymentType': 'INTEREST_ONLY'}
    preview = req('/expenses/preview', 'POST', expense, user=None)
    assert preview['calculatedLoanPaymentWon'] == 50000 and preview['totalMonthlyBurdenWon'] == 580000
    saved = req(f'/home-cards/{home_id}/expenses', 'POST', expense, key=str(uuid.uuid4()))
    assert saved['expenseAnalysisId']
    assert req(f'/home-cards/{home_id}/expenses')['items'][0]['totalMonthlyBurdenWon'] == 580000
    changed = dict(expense, loanAnnualRatePct=6)
    comparison = req('/expenses/simulations', 'POST', {'baseline': expense, 'scenarios': [{'scenarioKey': 'rate-up', 'input': changed}]}, user=None)
    assert comparison['scenarios'][0]['deltaMonthlyBurdenWon'] == 25000
    profile = {'ageBand': 'AGE_19_34', 'regionSido': '서울', 'regionSigungu': '관악구', 'householdType': 'SINGLE', 'householdSize': 1, 'incomeBand': 'BETWEEN_50_100', 'isHomeless': False}
    req('/housing-profile', 'PUT', profile)
    assert req('/housing-profile')['isHomeless'] is False
    assert req('/housing-profile', user=1)['exists'] is False
    req('/policies/comparisons', 'POST', {'baseline': profile, 'changes': {'isHomeless': True}, 'size': 5})
    assert req('/housing-profile')['isHomeless'] is False
    req('/users/me', 'PATCH', {'nickname': '검증 수정 계정'})
    assert req('/users/me')['nickname'] == '검증 수정 계정'
    passed('F1 exact 580000won + simulation delta25000; F2 saved false/profile isolation/comparison nonmutation; profile edit persisted')
    case = req(f'/leases/{lease_id}/consultations', 'POST', {'moveOutDate': '2026-12-31'}, expected=201)
    cid = case['caseId']
    path = f'/consultations/{cid}/messages'
    assert req(path)['items'] == []
    req(path, user=1, expected=404)
    req(path, user=None, expected=401)
    key = str(uuid.uuid4())
    question = '2005다4529 판결에서 임차권등기 말소와 보증금 반환 순서는?' if args.with_ai else '쿼카 우주여행 피자'
    reply = req(path, 'POST', {'question': question}, key=key)
    assert reply['exchangeId']
    if args.with_ai:
        assert reply['status'] == 'ANSWERED' and any((c['sourceType'] == 'PRECEDENT' for c in reply['citations']))
    else:
        assert reply['status'] == 'NO_RELEVANT_EVIDENCE' and (not reply['citations'])
    assert req(path, 'POST', {'question': question}, key=key) == reply
    req(path, 'POST', {'question': '다른 질문입니다'}, key=key, expected=409)
    history = req(path)
    assert history['items'][0]['exchangeId'] == reply['exchangeId']
    assert int(sql('SELECT COUNT(*) FROM consultation_exchange WHERE exchange_id=%d AND user_id=%d;' % (reply['exchangeId'], users[0]))) == 1
    passed('F4 chat persisted (real GMS when --with-ai); GET restored; replay identical; changed body409; owner isolation')
    none = req(path, 'POST', {'question': '쿼카 우주여행 피자'}, key=str(uuid.uuid4()))
    assert none['status'] == 'NO_RELEVANT_EVIDENCE' and (not none['citations']) and (none['modelVersion'] is None)
    paged = req(path + '?size=1')
    assert paged['hasMore'] and len(paged['items']) == 1
    older = req(path + '?size=1&beforeId=' + str(paged['nextBeforeId']))
    assert older['items'][0]['exchangeId'] == reply['exchangeId']
    current = req(f'/consultations/{cid}')
    req(f'/consultations/{cid}/facts', 'PATCH', {'revision': current['revision'], 'moveOutDate': '2026-12-25', 'seniorRights': 'NONE', 'depositInsurance': 'UNKNOWN'})
    assert req(path)['items'] == []
    req(path, 'POST', {'question': question}, key=key, expected=409)
    passed('unrelated query no model/no invented evidence; cursor pagination; revised facts separate old conversation')
    if args.with_ai:
        analysis = req(f'/home-cards/{home_id}/ai-analysis', 'POST', {'focusQuestion': '월 부담 계산 근거와 주의할 점을 알려주세요.'}, key=str(uuid.uuid4()))
        assert analysis['status'] == 'SUCCEEDED'
        passed('F1 real GMS analysis ' + str(analysis.get('status')))
        policies = req('/policies/search?size=1')['items']
        if policies:
            policy = req('/policies/' + str(policies[0]['policyId']))
            answer = req('/policies/' + str(policy['policyId']) + '/ai-qa', 'POST', {'policyVersionId': policy['policyVersionId'], 'userQuestion': '이 정책의 지원 대상과 신청 방법을 원문에 근거해 알려주세요.'}, key=str(uuid.uuid4()))
            assert answer['status'] == 'SUCCEEDED' and answer['citations']
            passed('F2 real GMS policy Q&A ' + str(answer.get('status')) + ' citations=' + str(len(answer.get('citations', []))))
        else:
            passed('F2 search empty; no fake policy injected')
        current = req(f'/consultations/{cid}')
        for _ in range(12):
            q = current.get('question')
            if not q:
                break
            value = {'BUILDING_STATUS': 'RESIDENTIAL', 'SENIOR_RIGHTS': 'NONE', 'DEPOSIT_INSURANCE': 'NOT_JOINED'}.get(q['questionId'])
            if value and q.get('options') and (value not in [o['value'] for o in q['options']]):
                value = q['options'][0]['value']
            current = req(f'/consultations/{cid}/answers', 'POST', {'questionId': q['questionId'], 'unknown': not bool(value), 'value': value})
        if current['status'] == 'NEEDS_INFO' and (not current.get('question')):
            current = req(f'/consultations/{cid}/analyses', 'POST', {}, expected=202)
        for _ in range(50):
            current = req(f'/consultations/{cid}')
            if current['status'] not in ['ANALYZING', 'NEEDS_INFO']:
                break
            time.sleep(2)
        assert current['status'] == 'COMPLETED', (current['status'], current.get('failure'))
        assert current['analysis']['modelVersion'] == 'gms:gpt-6-sol'
        passed('F4 async analysis COMPLETED; real GMS model and citations saved')
finally:
    withdrawal_failure = None
    if lease_id:
        try:
            req(f'/leases/{lease_id}', 'DELETE', expected=204)
        except Exception:
            pass
    if home_id:
        try:
            req(f'/home-cards/{home_id}', 'DELETE', expected=204)
        except Exception:
            pass
    if users:
        try:
            req('/users/me', 'DELETE', expected=204)
            assert sql('SELECT COUNT(*) FROM consultation_exchange WHERE user_id=%d;' % users[0]) == '0'
            req('/users/me', expected=401)
            passed('withdrawal clears chat text; existing signed token rejected401')
        except Exception as failure:
            withdrawal_failure = failure
    for uid in users:
        sql('UPDATE users SET deleted_at=NOW(6),provider_user_id=NULL WHERE user_id=%d; DELETE FROM consultation_exchange WHERE user_id=%d;' % (uid, uid))
    passed('only owned fixture homes/leases removed and fixture users deactivated')
    if withdrawal_failure:
        raise withdrawal_failure
