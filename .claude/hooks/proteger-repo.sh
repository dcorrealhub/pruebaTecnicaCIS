#!/usr/bin/env bash
# Hook PreToolUse de Claude Code. Recibe por stdin el JSON de la herramienta.
# Salir con 2 bloquea la acción y le muestra el motivo al agente.
#
# Impide: 1) editar las fuentes de paridad y las migraciones ya versionadas;
#         2) hacer commits saltándose los hooks de Git o sin tenerlos activos.
#
# Es una barrera contra descuidos, no un control de seguridad: un script puede
# rodearla. Por eso .githooks/pre-commit repite la validación de archivos.
set -u

entrada=$(cat)
raiz=${CLAUDE_PROJECT_DIR:-$(pwd)}
cd "$raiz" 2>/dev/null || { echo "BLOQUEADO: no se encontró el repositorio en $raiz." >&2; exit 2; }

bloquear() {
  echo "BLOQUEADO: $1" >&2
  exit 2
}

# Valor de un campo de texto del JSON, con las barras de Windows normalizadas
# y cada salto de línea convertido en separador de comandos.
campo() {
  printf '%s' "$entrada" | tr '\n' ' ' \
    | sed -nE "s/.*\"$1\"[[:space:]]*:[[:space:]]*\"(([^\"\\\\]|\\\\.)*)\".*/\1/p" \
    | sed -E 's#\\\\#/#g; s#\\[nr]#;#g; s#\\t# #g'
}

revisar_archivo() {
  local ruta
  ruta=$(printf '%s' "$1" | tr '[:upper:]' '[:lower:]')
  case "$ruta" in
    */golden/*|golden/*|*/legacy/*|legacy/*|*docs/reglas-negocio.md|*docs/festivos-colombia-*.csv)
      bloquear "$1 es una fuente de paridad y es de solo lectura." ;;
    *db/migration/v*.sql)
      if git ls-files --error-unmatch "service/src/main/resources/db/migration/${1##*/}" >/dev/null 2>&1; then
        bloquear "${1##*/} ya está versionada. Crea una migración nueva."
      fi ;;
  esac
}

revisar_comando() {
  # Quita los textos entre comillas para no confundir el mensaje del commit con opciones.
  local sin_textos
  sin_textos=$(printf '%s' "$1" | sed -E "s/\\\\\"[^\"]*\\\\\"//g; s/'[^']*'//g")
  printf '%s' "$sin_textos" | grep -qE '(^|[^[:alnum:]_-])git([[:space:]]|[[:space:]].*[[:space:]])commit([[:space:]]|$|[;&|\\])' || return 0

  # Las opciones se buscan solo dentro del propio commit, sin pasar al comando siguiente.
  if printf '%s' "$sin_textos" | grep -qE 'commit[^;&|]*[[:space:]](--no-verify|-[a-zA-Z]*n[a-zA-Z]*)([[:space:]]|$|[;&|\\])' \
    || printf '%s' "$sin_textos" | grep -qiE -e '-c[[:space:]]*core\.hookspath'; then
    bloquear "no se permite saltarse los hooks de Git. Corrige lo que reportan."
  fi
  if [ "$(git config --get core.hooksPath)" != ".githooks" ]; then
    bloquear "los hooks de Git no están activos. Ejecuta: git config core.hooksPath .githooks"
  fi
}

archivo=$(campo file_path)
[ -n "$archivo" ] || archivo=$(campo notebook_path)
if [ -n "$archivo" ]; then
  revisar_archivo "$archivo"
else
  revisar_comando "$(campo command)"
fi
exit 0
