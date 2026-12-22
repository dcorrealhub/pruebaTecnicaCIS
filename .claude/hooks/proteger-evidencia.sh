#!/usr/bin/env bash
# Hook PreToolUse (Edit|Write|MultiEdit): impide modificar la evidencia del legado y el archivo .env.
# legacy/, golden/, el calendario de festivos y el documento funcional son de solo lectura:
# si Claude "arregla" un caso dorado para que coincida, la paridad deja de demostrar algo.

entrada="$(cat)"
ruta="$(echo "$entrada" | grep -Eo '"file_path"[[:space:]]*:[[:space:]]*"[^"]*"' | head -1 \
        | sed -E 's/.*:[[:space:]]*"(.*)"/\1/' | sed 's#\\\\#/#g; s#\\#/#g')"

[ -z "$ruta" ] && exit 0

if echo "$ruta" | grep -Eq '(^|/)(legacy|golden)/|(^|/)docs/festivos-[^/]*\.csv$|(^|/)docs/reglas-negocio\.md$'; then
  echo "BLOQUEADO: '$ruta' es evidencia del sistema legado y es de solo lectura. Si crees que está mal, repórtalo en spec/spec.md y pregunta." >&2
  exit 2
fi

if echo "$ruta" | grep -Eq '(^|/)\.env$'; then
  echo "BLOQUEADO: no se crea ni se modifica .env desde Claude Code. Los valores locales los define la persona." >&2
  exit 2
fi

exit 0
