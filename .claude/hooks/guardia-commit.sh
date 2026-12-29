#!/usr/bin/env bash
# Hook PreToolUse: revisa el repositorio antes de cada "git commit" que lance Claude Code.
# Bloquea (código 2) ramas o archivos protegidos, secretos y pruebas fallidas.
# Revisa todo lo pendiente, no solo lo preparado, porque un mismo comando puede hacer "git add" y "git commit".
set -uo pipefail

bloquear() {
  printf 'COMMIT BLOQUEADO: %s\n' "$1" >&2
  exit 2
}

# Extrae el comando del JSON de entrada sin depender de jq.
comando=$(tr '\n' ' ' | sed -e 's/\\\\/\//g' -e 's/\\"/ /g' -e 's/\\n/;/g' |
  grep -oE '"command"[[:space:]]*:[[:space:]]*"[^"]*"' | head -n 1)
grep -qE '(^|[^[:alnum:]_-])git(\.exe)?[[:space:]]([^|;&]*[[:space:]])?commit([^[:alnum:]_-]|$)' <<<"$comando" || exit 0

cd "${CLAUDE_PROJECT_DIR:-.}" || bloquear "no se encontró la carpeta del proyecto."
git rev-parse --verify -q HEAD >/dev/null || exit 0

# 1. Ramas protegidas
rama=$(git branch --show-current)
case "$rama" in
  main | master | feature/auditoria-simulaciones) bloquear "la rama '$rama' está protegida." ;;
esac

nuevos() { git -c core.quotepath=off ls-files --others --exclude-standard; }
cambiados=$({
  git -c core.quotepath=off diff --name-only --no-renames HEAD
  git -c core.quotepath=off diff --name-only --no-renames --cached
  nuevos
} 2>/dev/null | sort -u)
[ -n "$cambiados" ] || exit 0

# 2. Archivos protegidos
protegidos=$(grep -E '^(legacy|golden)/|^docs/(reglas-negocio\.md|festivos-colombia-2025-2027\.csv)$' <<<"$cambiados")
[ -z "$protegidos" ] || bloquear "hay cambios en archivos protegidos:
$protegidos"

# 3. Secretos: nombres de archivo y líneas agregadas. Nunca se muestra el valor encontrado.
sensibles=$(grep -E '(^|/)(\.env(\..+)?|credentials\.json|secrets\.json|[^/]+\.(pem|key|p12|pfx|jks|keystore))$' <<<"$cambiados" |
  grep -vE '(^|/)\.env\.example$')
[ -z "$sensibles" ] || bloquear "hay archivos sensibles:
$sensibles"

agregadas=$({
  git -c core.quotepath=off diff --no-ext-diff --no-color -U0 HEAD
  git -c core.quotepath=off diff --no-ext-diff --no-color -U0 --cached
  nuevos | while IFS= read -r archivo; do
    git -c core.quotepath=off diff --no-ext-diff --no-color -U0 --no-index -- /dev/null "$archivo"
  done
} 2>/dev/null | tr -d '\r' | awk '
  /^\+\+\+ / { archivo = substr($0, 7); next }
  /^\+/      { print archivo "\t" substr($0, 2) }' | sort -u)

nombre='(password|passwd|pwd|contrasena|secret|token|api[_-]?key)'
hallazgos=$({
  grep -E -- '-----BEGIN [A-Z ]*PRIVATE KEY-----' <<<"$agregadas" | sed 's/\t.*/: llave privada/'
  grep -E '(AKIA[0-9A-Z]{16}|gh[pousr]_[A-Za-z0-9]{36}|github_pat_[A-Za-z0-9_]{40}|sk-ant-[A-Za-z0-9_-]{20}|eyJ[A-Za-z0-9_-]{10,}\.eyJ[A-Za-z0-9_-]{10,}\.)' \
    <<<"$agregadas" | sed 's/\t.*/: token o llave de acceso/'
  grep -iE "${nombre}[\"']?[[:space:]]*[:=][[:space:]]*[\"'][^\"'\$<{[:space:]]{6,}[\"']" <<<"$agregadas" |
    sed 's/\t.*/: credencial escrita en el archivo/'
  grep -iE "^[^	]*\.(ya?ml|properties|env|example)	.*${nombre}[[:space:]]*[:=][[:space:]]*[^\"'\$<{#[:space:]]{6,}" <<<"$agregadas" |
    sed 's/\t.*/: credencial escrita en la configuración/'
  grep -iE 'jdbc[:][^[:space:]]*(password=[^$&[:space:]]+|//[^/@[:space:]]+:[^$/@[:space:]]+@)' <<<"$agregadas" |
    sed 's/\t.*/: credencial en una URL de conexión/'
} | sort -u)
[ -z "$hallazgos" ] || bloquear "posibles secretos (se omite el valor). Usa variables de entorno:
$hallazgos"

# 4. Pruebas: solo si cambió el servicio.
if grep -q '^service/' <<<"$cambiados"; then
  registro=$(mktemp)
  trap 'rm -f "$registro"' EXIT
  if ! (cd service && mvn -B verify) >"$registro" 2>&1; then
    bloquear "'mvn -B verify' falló:
$(grep -E '^\[ERROR\]|Tests run:.*(Failures: [1-9]|Errors: [1-9])' "$registro" | head -n 20)"
  fi
fi
exit 0
