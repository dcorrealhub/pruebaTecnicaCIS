#!/bin/bash
# Impide que Claude Code haga un commit sin pasar por .githooks/pre-commit.
# No repite las revisiones: solo garantiza que git las ejecute.
set -uo pipefail

bloquear() { echo "BLOQUEADO: $1" >&2; exit 2; }

command -v jq >/dev/null || bloquear "falta jq para revisar el comando."
raiz=$(cd "$(dirname "$0")/../.." && pwd -P)
# Se une en una línea para que un salto de línea no oculte una opción.
comando=$(jq -er '.tool_input.command // ""' | tr '\n' ' ') || bloquear "no se pudo leer el comando."
tiene() { grep -qiE "$1" <<< "$comando"; }

# 1. Cambiar core.hooksPath apagaría los controles. Solo se permite activarlo o consultarlo.
resto=$(sed -E 's/git config (--get core\.hooksPath|core\.hooksPath \.githooks)([[:space:];&|)]|$)//g' <<< "$comando")
if grep -qiE '(config|-c)[^;&|]*core\.hookspath' <<< "$resto"; then
  bloquear "no se cambia core.hooksPath: desactivaría los controles del commit."
fi

# Lo que sigue solo interesa si el comando hace un commit. Se busca la palabra
# completa para no confundirla con el nombre del archivo pre-commit.
tiene 'git[[:space:]](.*[[:space:]])?commit([^a-z-]|$)' || exit 0

# 2. --no-verify (o -n) hace que git ignore pre-commit.
if tiene 'commit[^;&|]*[[:space:]](--no-v[a-z]*|-[aqsv]*n[aqsvm]*)([[:space:]]|$)'; then
  bloquear "no se permite saltarse los controles con --no-verify o -n."
fi

# 3. En un clon nuevo el hook de git viene apagado y el commit pasaría sin revisión.
if [ "$(git -C "$raiz" config core.hooksPath)" != ".githooks" ] || [ ! -x "$raiz/.githooks/pre-commit" ]; then
  bloquear "los controles no están activos. Ejecuta antes: git config core.hooksPath .githooks"
fi
exit 0
