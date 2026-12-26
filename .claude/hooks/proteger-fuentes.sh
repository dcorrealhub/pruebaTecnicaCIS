#!/bin/bash
# Protege golden/ y legacy/ dentro de Claude Code.
# Claude Code envía los datos en JSON; salir con 2 bloquea y le muestra el mensaje a Claude.
set -uo pipefail

bloquear() { echo "BLOQUEADO: $1" >&2; exit 2; }

# Otro código de salida no bloquea. Sin jq o python3 no se puede revisar, así que se bloquea.
command -v jq >/dev/null && command -v python3 >/dev/null || bloquear "faltan jq o python3."

entrada=$(cat)
raiz=$(cd "$(dirname "$0")/../.." && pwd -P)
# Un dato ausente queda vacío; una entrada ilegible o vacía bloquea (jq -e).
# "|| exit 2" va en cada línea: dentro de $(...), bloquear solo termina la subshell.
dato() { jq -er "$1 // \"\"" <<< "$entrada" || bloquear "no se pudo leer la entrada del hook."; }
evento=$(dato .hook_event_name) || exit 2
comando=$(dato .tool_input.command) || exit 2
ruta=$(dato '.tool_input.file_path // .tool_input.notebook_path') || exit 2

# 1. Después de un comando: se mira el resultado real. Detecta lo que el texto no
#    deja ver, por ejemplo un script de Python que escribe en golden/.
if [ "$evento" = "PostToolUse" ]; then
  cambios=$(git -C "$raiz" status --porcelain -- golden legacy) || bloquear "git status falló."
  [ -z "$cambios" ] || bloquear "hay cambios en golden/ o legacy/. Detente y avisa al usuario; no los reviertas sin preguntar.
$cambios"
  exit 0
fi

# 2. Antes de editar: se compara la ruta real, sin "..", ni enlaces, ni mayúsculas
#    (en macOS, GOLDEN/ y golden/ son la misma carpeta).
if [ -n "$ruta" ]; then
  real=$(cd "$raiz" && python3 -c 'import os,sys
raiz, ruta = (os.path.realpath(p).lower() for p in sys.argv[1:])
print(os.path.relpath(ruta, raiz))' "$raiz" "$ruta") || bloquear "no se pudo resolver la ruta."
  case "$real" in
    golden|golden/*|legacy|legacy/*) bloquear "golden/ y legacy/ no se modifican (ver CLAUDE.md)." ;;
  esac
fi

# 3. Antes de un comando: frena las formas más comunes de escribir. Leer sí se permite.
#    No las cubre todas; para eso están el control 1 y .githooks/pre-commit.
destino='[^;&|]*(golden|legacy)(/|[[:space:]]|$)'
if grep -qiE "(^|[[:space:];&|(])(rm|mv|tee|truncate|sed +-i)[[:space:]]$destino|>[[:space:]]*[^[:space:];&|]*(golden|legacy)/" <<< "$comando"; then
  bloquear "el comando parece escribir en golden/ o legacy/."
fi
exit 0
