#!/usr/bin/env bash
# Hook SessionEnd: copia el transcript a sessions/ sin datos personales (sanear.py). Si el saneo falla, no copia. Siempre exit 0.
input=$(cat)
if command -v jq >/dev/null 2>&1; then
  tp=$(printf '%s' "$input" | jq -r '.transcript_path // empty'); sid=$(printf '%s' "$input" | jq -r '.session_id // empty')
else
  tp=$(printf '%s' "$input" | python3 -I -c 'import sys,json;print(json.load(sys.stdin).get("transcript_path",""))')
  sid=$(printf '%s' "$input" | python3 -I -c 'import sys,json;print(json.load(sys.stdin).get("session_id",""))')
fi
d="${CLAUDE_PROJECT_DIR:-.}/sessions"
if [ -f "$tp" ]; then mkdir -p "$d" && python3 "$(dirname "$0")/sanear.py" "$tp" "$d/$(date +%Y%m%d-%H%M%S)-${sid:0:8}.jsonl"; fi
exit 0
