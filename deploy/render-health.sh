#!/bin/sh
url=https://ssafy-youth-housing-api.onrender.com/actuator/health/readiness
if result=$(wget -T 120 -qO- "$url") && echo "$result" | grep -q '"status":"UP"'; then
  echo "$(date -u) Render ready"
else
  echo "$(date -u) Render unavailable" >&2
  exit 1
fi
