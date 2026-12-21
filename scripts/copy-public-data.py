#!/usr/bin/env python3
"""Copy collected public data to an empty local rehearsal DB; never copy users/contracts/chat."""
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
COMPOSE = ['docker', 'compose', '--env-file', str(ROOT / 'deploy/.env.local'), '-f',
           str(ROOT / 'docker-compose.prod.yml'), '-f', str(ROOT / 'docker-compose.rehearsal.yml')]
TARGET = COMPOSE + ['exec', '-T', 'mysql', 'sh', '-c',
                   'MYSQL_PWD="$MYSQL_PASSWORD" mysql -N -B -u"$MYSQL_USER" youth_housing']

def run(command, data=None):
    result = subprocess.run(command, input=data, capture_output=True)
    if result.returncode:
        raise SystemExit('공개 데이터 복사 실패. DB 실행·권한을 확인하세요. 비밀값/응답은 출력하지 않습니다.')
    return result.stdout

count = run(TARGET, b"SELECT (SELECT COUNT(*) FROM housing_source_cache WHERE cache_key NOT LIKE 'median-income:%')+(SELECT COUNT(*) FROM housing_support_catalog);")
if count.strip() != b'0':
    raise SystemExit('대상 공개 데이터가 이미 있습니다. 덮어쓰지 않습니다.')
for table in ['housing_source_cache', 'housing_support_catalog']:
    # Only fixed table names are interpolated. No shell/user-provided SQL is accepted.
    where = ''
    if table == 'housing_source_cache':
        where = ' --where="cache_key REGEXP \'^(rent-month:|legal-dong:|legal-dong-list:|dong-center:|building:|hf-rates:)\'"'
    command = ('MYSQL_PWD="$MYSQL_PASSWORD" mysqldump -u"$MYSQL_USER" --single-transaction '
               '--skip-lock-tables --no-tablespaces --set-gtid-purged=OFF --column-statistics=0 '
               '--no-create-info --skip-comments --skip-add-locks --complete-insert youth_housing ' + table + where)
    dump = run(['docker', 'exec', 'youth-housing-mysql', 'sh', '-c', command])
    run(TARGET, dump)
print('수집된 공개 거래/정책 자료만 복사했습니다. 사용자·계약·상담은 복사하지 않았습니다.')
