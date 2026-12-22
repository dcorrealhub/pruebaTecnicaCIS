#!/usr/bin/env bash
# Hook PreToolUse: bloquea "git commit" si hay secretos o si las pruebas fallan.
# Salida 0 = permite, salida 2 = bloquea. Ante cualquier duda, bloquea.
set -uo pipefail
export LC_ALL=C

LIMITE_PRUEBAS=240 # segundos; menor que el timeout del hook en settings.json

bloquear() {
  printf 'COMMIT BLOQUEADO: %s\n' "$1" >&2
  exit 2
}

# 1. ¿Es un git commit? Se busca en el JSON completo: no depende de jq.
entrada=$(cat | sed -E "s/\\\\[nrt]/ /g; s/[\\\\\"'\`]/ /g")
grep -Eiq '(^|[^a-z0-9_-])git(\.exe)?[[:space:]]+(-[^;&|]*[[:space:]])?commit([^a-z0-9_-]|$)' <<<"$entrada" || exit 0

cd "${CLAUDE_PROJECT_DIR:-.}" || bloquear "no se pudo entrar al proyecto."
tmp=$(mktemp -d) || bloquear "no se pudo crear la carpeta temporal."
trap 'rm -rf "$tmp"' EXIT

# 2. Archivos .env
if grep -Eiq '[[:space:]]add[[:space:]][^;&|]*\.env([^.a-z0-9_-]|$)' <<<"$entrada"; then
  bloquear "el comando agrega un archivo .env."
fi
{
  git -c core.quotepath=false -c core.safecrlf=false diff HEAD --name-only --diff-filter=d &&
  git -c core.quotepath=false -c core.safecrlf=false diff --cached --name-only --diff-filter=d &&
  git -c core.quotepath=false ls-files --others --exclude-standard
} > "$tmp/archivos" || bloquear "git no pudo listar los cambios."
envs=$(grep -E '(^|/)\.env(\..+)?$' "$tmp/archivos" | grep -Ev '\.env\.example$' | sort -u)
[ -z "$envs" ] || bloquear "archivo .env en los cambios: $envs"

# 3. Secretos en líneas agregadas y archivos nuevos. Formato: archivo TAB línea TAB texto.
# Se revisa todo el árbol, no solo el stage: en "git add . && git commit" el stage aún está vacío.
lineas_agregadas() {
  git -c core.quotepath=false -c core.safecrlf=false diff "$1" -U0 --no-color --no-ext-diff --src-prefix=a/ --dst-prefix=b/ |
    awk -v OFS='\t' '
      /^diff --git / { cuerpo = 0; next }
      !cuerpo && /^\+\+\+ / { archivo = substr($0, 7); next }
      /^@@ / { cuerpo = 1; split($3, r, ","); n = substr(r[1], 2) + 0; next }
      cuerpo && /^\+/ { print archivo, n++, substr($0, 2) }'
}
{
  lineas_agregadas HEAD &&
  lineas_agregadas --cached &&
  git ls-files --others --exclude-standard -z |
    xargs -0 -r awk -v OFS='\t' '{ print FILENAME, FNR, $0 }'
} > "$tmp/lineas" || bloquear "git no pudo leer los cambios."

T=$'\t'
NOMBRE='(password|passwd|pwd|contrase(n|ñ)a|secret|secret[_-]?key|token|api[_-]?key)'
TOKENS='-----BEGIN [A-Z ]*PRIVATE KEY|AKIA[0-9A-Z]{16}|gh[pousr]_[A-Za-z0-9]{36}|github_pat_[A-Za-z0-9_]{20}|sk-[A-Za-z0-9_-]{20}|xox[abprs]-[A-Za-z0-9-]{10}|AIza[A-Za-z0-9_-]{35}|eyJ[A-Za-z0-9_-]{10,}\.eyJ[A-Za-z0-9_-]{10,}|://[^/:@[:space:]]+:[^$<{@/[:space:]][^@/[:space:]]*@'
# Literal entre comillas en cualquier archivo; sin comillas solo en archivos de configuración.
LITERAL="${NOMBRE}[\"']?[[:space:]]*[:=][[:space:]]*(\"[^\"\$<{][^\"]{3,}\"|'[^'\$<{][^']{3,}')"
CONFIG="^[^${T}]*\\.(ya?ml|properties|ini|conf|cfg|toml)${T}.*${NOMBRE}[[:space:]]*[:=][[:space:]]*[^\"'\$<{#[:space:]][^[:space:]]{3,}"
XML="<${NOMBRE}>[^\$<]{4,}<"

grep -aE -e "$TOKENS" "$tmp/lineas" > "$tmp/secretos"
[ $? -le 1 ] || bloquear "falló la búsqueda de secretos."
grep -av "^[^${T}]*\.env\.example${T}" "$tmp/lineas" | grep -aiE -e "$LITERAL|$CONFIG|$XML" >> "$tmp/secretos"
[ "${PIPESTATUS[1]}" -le 1 ] || bloquear "falló la búsqueda de secretos."

if [ -s "$tmp/secretos" ]; then
  # Solo archivo y línea: el valor nunca se imprime.
  bloquear "posible secreto en:
$(cut -f1,2 "$tmp/secretos" | tr '\t' ':' | sort -u)
Usa una variable de entorno, por ejemplo \${DB_PASSWORD}."
fi

# 4. Pruebas
if command -v mvn > /dev/null; then
  mvn=mvn
elif [ -n "${MAVEN_HOME:-}" ] && [ -f "$MAVEN_HOME/bin/mvn" ]; then
  mvn="$MAVEN_HOME/bin/mvn"
else
  bloquear "no se encontró Maven. Agrégalo al PATH o define MAVEN_HOME en .claude/settings.local.json."
fi
cd service || bloquear "no existe la carpeta service/."
timeout "$LIMITE_PRUEBAS" "$mvn" -B -q verify > "$tmp/mvn.log" 2>&1 < /dev/null
codigo=$?
[ "$codigo" -ne 124 ] || bloquear "las pruebas superaron ${LIMITE_PRUEBAS}s."
[ "$codigo" -eq 0 ] || bloquear "mvn verify falló.
$(grep -a '^\[ERROR\]' "$tmp/mvn.log" | head -6)"
exit 0
