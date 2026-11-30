#!/usr/bin/env bash
# docs 포털(index.html)을 로컬 서버로 열어 브라우저로 보여 준다.
#   ./docs/_scripts/view.sh            문서 포털(docs/resources/index.html)을 연다
#   ./docs/_scripts/view.sh latest     가장 최근 리포트로 바로 간다
#   (실행할 때마다 문서 목록 resources/manifest.json을 새로 만든다)
#   ./docs/_scripts/view.sh <경로>     docs 기준 경로를 연다 (예: feat1-feat2-integration/reports/.../index.html)
# 환경변수: PORT(기본 8000), NO_OPEN=1(브라우저를 열지 않음)
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"   # docs 폴더
PORT="${PORT:-8000}"
python3 "$DIR/_scripts/build_index.py" || echo "목록 갱신에 실패했습니다 (이전 목록을 씁니다)" >&2
TARGET="${1:-resources/index.html}"
if [ "$TARGET" = "latest" ]; then
  TARGET="$(cd "$DIR" && ls -d */reports/*/index.html 2>/dev/null | sort -t/ -k3 | tail -1)"
  [ -n "$TARGET" ] || { echo "리포트를 찾지 못했습니다" >&2; exit 1; }
fi
[ -f "$DIR/$TARGET" ] || { echo "파일이 없습니다: $DIR/$TARGET" >&2; exit 1; }
# 사용 중인 포트면 다음 포트로
while (echo >"/dev/tcp/127.0.0.1/$PORT") 2>/dev/null; do PORT=$((PORT + 1)); done
python3 -m http.server "$PORT" --bind 127.0.0.1 --directory "$DIR" >/dev/null 2>&1 &
PID=$!
trap 'kill "$PID" 2>/dev/null || true' EXIT INT TERM
sleep 1
URL="http://localhost:$PORT/$TARGET"
if [ "${NO_OPEN:-}" != "1" ]; then
  if command -v open >/dev/null 2>&1; then open "$URL"
  elif command -v xdg-open >/dev/null 2>&1; then xdg-open "$URL"
  else echo "브라우저에서 직접 여세요."; fi
fi
echo "열었습니다: $URL  (종료: Ctrl-C)"
wait "$PID"
