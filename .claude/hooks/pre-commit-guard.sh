#!/usr/bin/env bash
# Hook PreToolUse (Bash): valida git commit (prefijo R1-R4, sin secretos, sin --no-verify).
input=$(cat)
if command -v jq >/dev/null 2>&1; then
  cmd=$(printf '%s' "$input" | jq -r '.tool_input.command // empty')
else
  cmd=$(printf '%s' "$input" | python3 -I -c 'import sys,json;print(json.load(sys.stdin).get("tool_input",{}).get("command",""))')
fi
block() { echo "BLOQUEADO: $1" >&2; exit 2; }

case "$cmd" in *"git commit"*) ;; *) exit 0 ;; esac
case "$cmd" in *--no-verify*) block "no se permite --no-verify." ;; esac

# (a) mensaje: valida el PRIMER -m/--message; sin mensaje (amend --no-edit, -F, heredoc) no valida prefijo.
res=$(CMD="$cmd" python3 -I -c '
import os, re, shlex
c = os.environ["CMD"]
try:
    if "<<" in c: raise ValueError
    t = shlex.split(c)
    i = t.index("commit") + 1
    msg = None
    while i < len(t) and t[i] not in ("&&", "||", ";", "|"):
        x = t[i]; i += 1
        if x in ("-F", "--file") or x.startswith("--file="): msg = None; break
        if x == "--message": msg = t[i] if i < len(t) else ""; break
        if x.startswith("--message="): msg = x[10:]; break
        m = re.match(r"^-[A-Za-z]*?m(.*)$", x) if not x.startswith("--") else None
        if m:
            msg = m.group(1) if m.group(1) else (t[i] if i < len(t) else ""); break
    print("NONE" if msg is None else ("OK" if re.match(r"R[1-4]: ", msg) else "BAD:" + msg))
except Exception:
    print("NONE")
')
case "$res" in
  BAD:*) block "el mensaje de commit debe empezar por 'R1: ', 'R2: ', 'R3: ' o 'R4: ' (obtenido: '${res#BAD:}')." ;;
esac

# (b) secretos
staged=$(git diff --cached --name-only 2>/dev/null)
if printf '%s\n' "$staged" | grep -qE '(^|/)\.env$'; then
  block "se está stageando un archivo .env (usa .env.example)."
fi
added=$(git diff --cached -U0 2>/dev/null | grep -E '^\+' | grep -vE '^\+\+\+')
hit=$(printf '%s\n' "$added" | grep -vE '\$\{|cambia-esto|changeme|example' \
  | grep -iE "(password|passwd|secret|api[_-]?key|token)[[:space:]]*[:=][[:space:]]*['\"]?[A-Za-z0-9/+_-]{8,}" | head -1)
[ -z "$hit" ] && hit=$(printf '%s\n' "$added" | grep -E 'AKIA[0-9A-Z]{16}|-----BEGIN [A-Z ]*PRIVATE KEY-----|ghp_[A-Za-z0-9]{30,}' | head -1)
[ -n "$hit" ] && block "posible secreto en el diff staged; usa variables de entorno."
exit 0
