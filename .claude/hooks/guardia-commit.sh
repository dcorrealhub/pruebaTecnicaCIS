#!/usr/bin/env bash
# Hook PreToolUse (Bash): impide que Claude haga "git commit" si
#   1) hay archivos sensibles en el área de staging (.env, llaves, certificados),
#   2) las líneas agregadas contienen secretos (contraseñas, tokens, hosts internos), o
#   3) los cambios tocan service/ y "mvn verify" no está en verde.
# Código de salida 2 = bloquear; el mensaje de stderr le llega a Claude para que corrija.

entrada="$(cat)"

# Solo actúa sobre comandos que contienen "git commit"
echo "$entrada" | grep -Eq '"command"[[:space:]]*:[[:space:]]*"[^"]*git[[:space:]]+commit' || exit 0

cd "${CLAUDE_PROJECT_DIR:-.}" || exit 0

# 1. Archivos sensibles
sensibles="$(git diff --cached --name-only | grep -Ei '(^|/)\.env$|\.pem$|\.key$|\.p12$|\.jks$|id_rsa')"
if [ -n "$sensibles" ]; then
  echo "BLOQUEADO: el commit incluye archivos sensibles: $sensibles. Quítalos del staging (git restore --staged)." >&2
  exit 2
fi

# 2. Secretos en las líneas agregadas (se permiten referencias a variables: \${DB_PASSWORD})
agregadas="$(git diff --cached -U0 | grep -E '^\+[^+]')"
secretos="$(echo "$agregadas" \
  | grep -Ei '(password|passwd|pwd|secret|token|api[_-]?key)[\"]?[[:space:]]*[:=][[:space:]]*[\"]?[^$[:space:]{\"]' \
  | grep -Ev '\.env\.example')"
hosts="$(echo "$agregadas" | grep -Ei 'jdbc:[a-z]+://[^$/{]*\.(interno|internal|corp|local)[:/]')"
if [ -n "$secretos$hosts" ]; then
  echo "BLOQUEADO: posibles secretos o hosts internos en el commit:" >&2
  printf '%s\n%s\n' "$secretos" "$hosts" | grep -v '^$' | sed -E 's/((password|passwd|pwd|secret|token|api[_-]?key|url)[\"]?[[:space:]]*[:=][[:space:]]*).*/\1****/I' >&2
  echo "Usa variables de entorno (ver .env.example) y vuelve a intentar." >&2
  exit 2
fi

# Si gitleaks está instalado, se usa como segunda capa (el CI también lo corre)
if command -v gitleaks >/dev/null 2>&1; then
  if ! gitleaks protect --staged --redact --no-banner >/dev/null 2>&1; then
    echo "BLOQUEADO: gitleaks detectó secretos en el staging. Ejecuta 'gitleaks protect --staged -v' para ver el detalle." >&2
    exit 2
  fi
fi

# 3. Pruebas en verde si se toca el servicio
if git diff --cached --name-only | grep -q '^service/'; then
  if ! (cd service && mvn -B -q verify >/tmp/verify-hook.log 2>&1); then
    echo "BLOQUEADO: 'mvn verify' falló. No se permite commit con pruebas en rojo. Últimas líneas:" >&2
    tail -n 30 /tmp/verify-hook.log >&2
    exit 2
  fi
fi

exit 0
