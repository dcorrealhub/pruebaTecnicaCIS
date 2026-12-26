#!/bin/sh
# SessionStart: activa el pre-commit del repositorio en este clon.
# Lo que imprime llega al contexto de Claude. No puede bloquear la sesión;
# de negar commits sin hook se encarga guardia-claude.sh.
HOOKS=.claude/hooks/git
cd "${CLAUDE_PROJECT_DIR:-.}" || exit 0

actual=$(git config --get core.hooksPath)
if [ -z "$actual" ]; then
  git config --local core.hooksPath "$HOOKS" &&
    echo "Se activó el pre-commit del repositorio (core.hooksPath=$HOOKS)."
elif [ "$actual" != "$HOOKS" ]; then
  echo "AVISO: core.hooksPath apunta a '$actual' y no se modificó. Los commits de Claude quedan bloqueados hasta que la persona decida usar '$HOOKS'."
fi

command -v gitleaks >/dev/null 2>&1 ||
  echo "AVISO: falta gitleaks; el pre-commit bloqueará los commits. Instalación: ver CLAUDE.md."
exit 0
