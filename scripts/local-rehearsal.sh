#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
ENV_PATH=deploy/.env.local
init_environment() {
  python3 - <<'PY'
from pathlib import Path
import os, secrets
path = Path('deploy/.env.local')
if path.exists():
    print('기존 로컬 시연 환경 파일을 유지합니다.')
    raise SystemExit(0)
values = {}
root = Path('.env')
if root.exists():
    for line in root.read_text().splitlines():
        if '=' in line and not line.lstrip().startswith('#'):
            key, value = line.split('=', 1)
            values[key.strip()] = value.strip().strip('"').strip("'")
required = ['KAKAO_REST_API_KEY', 'KAKAO_MAP_REST_API_KEY', 'DATA_GO_KR_SERVICE_KEY', 'GMS_API_KEY']
missing = [key for key in required if not values.get(key)]
if missing:
    raise SystemExit('루트 .env에 필요한 설정: ' + ', '.join(missing))
local = {key: values.get(key, '') for key in required + ['KAKAO_CLIENT_SECRET']}
local.update(DB_USER='youthhousing', DB_PASSWORD=secrets.token_hex(24), DB_ROOT_PASSWORD=secrets.token_hex(24),
    AUTH_JWT_SECRET=secrets.token_hex(32), GMS_MODEL=values.get('GMS_MODEL') or 'gpt-6-sol',
    KAKAO_ALLOWED_REDIRECT_URIS='http://localhost:3088/api/auth/kakao/callback',
    AUTH_FRONTEND_BASE_URL='http://localhost:3088',
    HOUSING_COLLECTION_ENABLED='false', APP_HTTP_PORT='3088')
fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
with os.fdopen(fd, 'w') as file:
    file.write('# 로컬 시연 전용. 비밀값을 출력하거나 커밋하지 마세요.\n')
    for key, value in local.items():
        if '\n' in value or '\r' in value:
            raise SystemExit('환경 변수 개행은 허용하지 않습니다: ' + key)
        file.write(key + '=' + value.replace('$', '$$') + '\n')
print('deploy/.env.local 생성 완료 (값 출력 없음). 기존 개발 DB와 분리합니다.')
PY
}
compose() {
  docker compose --env-file "$ENV_PATH" -f docker-compose.prod.yml -f docker-compose.rehearsal.yml "$@"
}
case "${1:-help}" in
  init) init_environment ;;
  up) init_environment; compose config --quiet; compose up --build -d --wait --wait-timeout 180 ;;
  seed-public) python3 scripts/copy-public-data.py ;;
  status) compose ps ;;
  logs) compose logs --tail=100 ;;
  down) compose down ;;
  *) echo '사용법: scripts/local-rehearsal.sh {init|up|seed-public|status|logs|down}'; echo '주소: http://localhost:3088 · down은 DB 볼륨을 삭제하지 않습니다.' ;;
esac
