#!/usr/bin/env bash
set -euo pipefail
URL="${1:?health URL required}"
for attempt in $(seq 1 30); do
  if curl --fail --silent --show-error --max-time 5 "$URL" >/dev/null; then
    echo "Health check passed: $URL"; exit 0
  fi
  sleep 5
done
echo "Health check failed: $URL" >&2
exit 1
