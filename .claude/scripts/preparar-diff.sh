#!/bin/sh
# Deja en target/revision.diff el cambio por revisar, con el número de línea del lado nuevo.
# Uso: sh .claude/scripts/preparar-diff.sh              cambios locales, incluidos archivos nuevos
#      sh .claude/scripts/preparar-diff.sh main...rama  un rango de Git
#      gh pr diff N | sh .claude/scripts/preparar-diff.sh -   el diff de un PR
cd "$(git rev-parse --show-toplevel)" || exit 1
mkdir -p target
crudo=target/revision.crudo

case "${1:-}" in
  "")
    # Índice aparte: incluye los archivos nuevos sin tocar lo que la persona tenga preparado.
    GIT_INDEX_FILE=$(git rev-parse --absolute-git-dir)/revision.index
    export GIT_INDEX_FILE
    git read-tree HEAD && git -c core.safecrlf=false add -A . && git diff --cached HEAD >"$crudo"
    estado=$?
    rm -f "$GIT_INDEX_FILE"
    ;;
  -) cat >"$crudo"; estado=$? ;;
  -*) echo "Argumento no válido: $1" >&2; exit 2 ;;
  *) git diff "$1" -- >"$crudo"; estado=$? ;;
esac
[ "$estado" -eq 0 ] || { rm -f "$crudo"; echo "No se pudo obtener el diff." >&2; exit 1; }
[ -s "$crudo" ] || { rm -f "$crudo"; echo "No hay cambios por revisar." >&2; exit 3; }

awk '
  /^diff --git / { dentro = 0 }
  /^@@ / { split($3, a, /[+,]/); n = a[2]; dentro = 1; print; next }
  !dentro { print; next }
  /^[+ ]/ { printf "%6d %s\n", n++, $0; next }
  { printf "       %s\n", $0 }
' "$crudo" >target/revision.diff
rm -f "$crudo"
echo "target/revision.diff: $(grep -c '^diff --git ' target/revision.diff) archivos, $(wc -l <target/revision.diff | tr -d ' ') líneas"
