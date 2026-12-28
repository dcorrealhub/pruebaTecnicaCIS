#!/usr/bin/env bash
# Puerta de commit (hook PreToolUse de Claude Code).
#
# Bloquea `git commit` si lo que se va a confirmar contiene secretos o terminos vetados,
# o si toca service/ y las pruebas no pasan. Solo necesita bash, git, sed, awk y grep.
#
#   exit 0  no opina: el comando sigue su curso normal
#   exit 2  bloquea y muestra el motivo a Claude
#
# Es una red de seguridad, no una frontera: no ve los commits hechos fuera de Claude Code
# ni dentro de otros scripts. El CI repite las pruebas y la deteccion de secretos.

set -uo pipefail
export LC_ALL=C.UTF-8 2>/dev/null

bloquear() {
  printf 'COMMIT BLOQUEADO: %s\n' "$1" >&2
  exit 2
}

entrada="$(cat)"
case "$entrada" in *commit*) ;; *) exit 0 ;; esac

raiz="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)" || bloquear "no se encontro la raiz del repositorio."
cd "$raiz" || bloquear "no se pudo entrar a $raiz."

# --- Comando solicitado: se extrae tool_input.command y se deshacen los escapes de JSON.
# Si el formato no es el esperado, se analiza toda la entrada: ante la duda, se revisa.
orden="$(printf '%s' "$entrada" | tr -d '\r\n' |
  sed -nE 's/.*"command"[[:space:]]*:[[:space:]]*"(([^"\\]|\\.)*)".*/\1/p')"
[ -n "$orden" ] || orden="$entrada"
orden="$(printf '%s\n' "$orden" | awk '{ gsub(/\\n/, "\n"); gsub(/\\t/, " "); gsub(/\\"/, "\""); print }')"

prefijo='(^|[;&|({"'\''])[[:space:]]*((if|then|do|else|time|command|exec|env|!|[A-Za-z_][A-Za-z0-9_]*=[^[:space:]]*)[[:space:]]+)*'
git_cmd="${prefijo}"'git(\.exe)?([[:space:]]+(-[Cc][[:space:]]+("[^"]*"|[^[:space:]]+)|--?[^[:space:]]+))*[[:space:]]+'

contiene_git() { grep -qE -e "${git_cmd}($1)([[:space:];&|)\"']|\$)" <<<"$orden"; }

contiene_git 'commit' || exit 0

if contiene_git 'add|stage|rm|mv|apply|update-index'; then
  bloquear "prepara y confirma en llamadas separadas (primero git add, luego git commit); asi se revisa lo que realmente entra."
fi

# --- Alcance: el stage. Con -a, o sin nada en stage, git puede tomar cambios ya rastreados.
alcance='--cached'
if git diff --cached --quiet || grep -qE -e 'commit[^;&|]*[[:space:]](-[A-Za-z]*a[A-Za-z]*|--all)([[:space:]]|$)' <<<"$orden"; then
  alcance='HEAD'
fi
cambios() { git -c core.quotepath=off diff "$alcance" --no-color --no-ext-diff --no-renames "$@"; }

archivos="$(cambios --name-only --diff-filter=d)" || bloquear "no se pudieron leer los cambios."
# Lineas agregadas, con el formato: archivo<TAB>contenido
agregado="$(cambios -U0 --diff-filter=d | awk '
  /^\+\+\+ / { archivo = substr($0, 7); next }
  /^\+/      { print archivo "\t" substr($0, 2) }')" || bloquear "no se pudo leer el contenido de los cambios."

# --- (a) Secretos. Se informa el archivo, nunca el valor.
sensibles="$(grep -E -e '(^|/)(\.env(\.[^/]*)?|id_(rsa|ed25519|ecdsa)|credentials\.json|[^/]*\.(pem|key|p12|pfx|jks|keystore))$' <<<"$archivos" |
  grep -vE -e '(^|/)\.env\.example$')"
[ -z "$sensibles" ] || bloquear "archivo que no debe versionarse: $(tr '\n' ' ' <<<"$sensibles")"

tab=$'\t'
nombre='(password|passwd|pwd|secret|token|api[_-]?key|contrase|clave[_-])[A-Za-z0-9_.-]*'
conocidos='-----BEGIN [A-Z ]*PRIVATE KEY|(AKIA|ASIA)[0-9A-Z]{16}|gh[pousr]_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{30,}|AIza[0-9A-Za-z_-]{30,}|(^|[^A-Za-z0-9])sk-[A-Za-z0-9_-]{20,}|xox[baprs]-[A-Za-z0-9-]{10,}|eyJ[A-Za-z0-9_-]{10,}\.eyJ[A-Za-z0-9_-]{10,}|://[^/[:space:]:@$]+:[^/[:space:]@$]+@'
literal="${nombre}[\"']?[[:space:]]*[:=][[:space:]]*[\"'][^\"'\${<[:space:]]{6,}[\"']"
config="${tab}[[:space:]]*(export |- )?[A-Za-z0-9_.-]*${nombre}[[:space:]]*[:=][[:space:]]*[^[:space:]\"'\${<(;]{6,}[[:space:]]*\$"

hallados="$({ grep -E -e "$conocidos" <<<"$agregado"
              grep -iE -e "$literal" -e "$config" <<<"$agregado" | grep -v 'cambia-esto'; } | cut -f1 | sort -u)"
[ -z "$hallados" ] || bloquear "posible secreto en: $(tr '\n' ' ' <<<"$hallados"). Usa variables de entorno."
if grep -qE -e "$conocidos" <<<"$orden"; then bloquear "posible secreto en el mensaje del commit."; fi

# --- (a) Terminos vetados de cada persona: una expresion regular por linea, archivo sin versionar.
vetados="$raiz/.claude/hooks/terminos-privados.local"
if [ -f "$vetados" ]; then
  patrones="$(tr -d '\r' <"$vetados" | grep -vE '^[[:space:]]*(#|$)')"
  if [ -n "$patrones" ]; then
    hallados="$({ grep -E -e "$patrones" <<<"$agregado" | cut -f1; grep -E -e "$patrones" <<<"$archivos"; } | sort -u)"
    [ -z "$hallados" ] || bloquear "informacion ajena al reto en: $(tr '\n' ' ' <<<"$hallados")"
    if grep -qE -e "$patrones" <<<"$orden"; then bloquear "informacion ajena al reto en el mensaje del commit."; fi
  fi
fi

# --- (b) Pruebas, solo si cambia service/ (incluye archivos borrados).
if cambios --name-only | grep -q '^service/'; then
  mvn="${MAVEN_CMD:-$(command -v mvn)}"
  [ -n "$mvn" ] || bloquear "hay cambios en service/ y no se encontro Maven. Agregalo al PATH o define MAVEN_CMD."
  if ! salida="$(cd service && "$mvn" -B -q test 2>&1)"; then
    grep -E '^\[ERROR\]' <<<"$salida" | head -n 15 >&2
    bloquear "las pruebas de service/ no pasan."
  fi
fi

exit 0
