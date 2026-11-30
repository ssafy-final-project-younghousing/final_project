#!/usr/bin/env bash
# 새 기능 문서화(feature-docs-a-to-z)를 시작한다.
#   ./docs/_scripts/a-to-z.sh feat3-<slug> "한 줄 설명" ["담당 범위 메모"]
# 하는 일: 기능 폴더 뼈대를 만들고(이미 있으면 건너뜀), Claude Code를 a-to-z 프롬프트와 함께 연다.
#         Claude가 질문(grill-me)부터 PRD, HTML 리포트까지 단계마다 확인받으며 진행한다.
# 환경변수: PRINT_ONLY=1  Claude를 실행하지 않고 프롬프트만 출력 (claude CLI가 없을 때도 이 모드)
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ROOT="$(cd "$DIR/.." && pwd)"
[ $# -ge 2 ] || { echo "사용법: $0 feat3-<slug> \"한 줄 설명\" [\"담당 범위 메모\"]" >&2; exit 1; }
SLUG="$1"; DESC="$2"; NOTE="${3:-}"
echo "$SLUG" | grep -Eq '^feat[0-9]+(-[a-z0-9]+)+$' || { echo "폴더 이름은 feat3-market-trend 처럼 소문자·하이픈이어야 합니다: $SLUG" >&2; exit 1; }
if [ ! -d "$DIR/$SLUG" ]; then
  python3 "$DIR/_skills/docs-organizer/scripts/scaffold_feature.py" "$SLUG" "$DESC" --docs "$DIR"
else
  echo "기능 폴더가 이미 있습니다: docs/$SLUG (뼈대 생성은 건너뜁니다)"
fi
PROMPT="docs/_skills/feature-docs-a-to-z 스킬을 사용해서 docs/$SLUG 기능을 처음부터 끝까지 문서화해줘.
- 기능: $DESC
- 담당 범위 메모: ${NOTE:-없음 (질문하면서 정하자)}
- 1단계는 grill-me 방식으로 질문부터 해줘. 단계마다 결과를 보여주고 내가 승인하면 다음으로 가.
- 끝나면 PRD와 HTML 리포트까지 만들고, 마지막에 docs/_scripts/view.sh latest로 볼 수 있다고 알려줘."
if [ "${PRINT_ONLY:-}" = "1" ] || ! command -v claude >/dev/null 2>&1; then
  [ "${PRINT_ONLY:-}" = "1" ] || echo "claude CLI를 찾지 못했습니다. 아래 프롬프트를 Claude Code에 붙여넣으세요." >&2
  echo "-----"; echo "$PROMPT"; exit 0
fi
cd "$ROOT"
exec claude "$PROMPT"
